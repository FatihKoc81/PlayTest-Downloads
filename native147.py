#!/usr/bin/env python3
"""Exact signed Test upgrade and guided QA; device-local fixture only, no external account or Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os, json, zipfile, urllib.request, urllib.error, secrets
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('native147');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=55)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def txt(n):return n.get('text','') or n.get('content-desc','')
def norm(v):return (v or "").casefold().replace("ı","i").replace("\u0307","")
def match(n,v):return any(norm(x)==norm(v) for x in (n.get("text"),n.get("content-desc")))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native147.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native147.xml'))
   words=[txt(n) for n in root.iter('node')]
   if any("Pixel Launcher isn't responding" in w or 'Pixel Launcher keeps stopping' in w for w in words):
    close=next((n for n in root.iter('node') if txt(n) in ('Close app','Close')),None)
    if close is not None:press(close);sh('am','force-stop','com.google.android.apps.nexuslauncher');sh('am','start','-W','-n',A);time.sleep(1);continue
   return root
  except Exception:time.sleep(.5)
 raise AssertionError("UI tree unavailable")
def press(n):
 b=list(map(int,re.findall(r'\d+',n.get('bounds',''))));assert len(b)==4 and b[2]>b[0] and b[3]>b[1]
 sh('input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2));time.sleep(.4)
def swipe(up=True):sh('input','swipe','540','1850' if up else '410','540','570' if up else '1800','500');time.sleep(.25)
def locate(v,scroll=False,clazz=None,attempts=5):
 for attempt in range(attempts if not scroll else max(15,attempts)):
  root=nodes()
  for n in root.iter('node'):
   if match(n,v) and (clazz is None or n.get('class')==clazz):return n
  if scroll:swipe(attempt<9)
  else:time.sleep(.6)
 raise AssertionError('Missing control: '+v)
def tap(v,scroll=False):press(locate(v,scroll))
def tap_bottom(v):
 for _ in range(12):
  root=nodes();found=[n for n in root.iter('node') if match(n,v)]
  if len(found)>=2:
   press(max(found,key=lambda n:int(re.findall(r'\d+',n.get('bounds'))[1])));return
  if len(found)==1 and int(re.findall(r'\d+',found[0].get('bounds'))[1])>850:
   press(found[0]);return
  swipe()
 raise AssertionError('Bottom action missing: '+v)
def fill(v,value,which=None):
 try:
  root=nodes();found=[n for n in root.iter('node') if match(n,v) and n.get('class')=='android.widget.EditText']
  n=found[0] if found else locate(v,True,'android.widget.EditText')
  press(n);sh('input','text',value);sh('input','keyevent','4');time.sleep(.25)
 except Exception:raise AssertionError('Fixture field entry failed: '+v) from None
def shot(n):(D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def start():
 sh('am','force-stop',P);sh('am','start','-W','-n',A);time.sleep(2)
def home():
 start();locate('Uygulamanı ekle')
def info():
 s=sh('dumpsys','package',P);return tuple(re.search(x,s).group(1) for x in [r'(?:userId|appId)=(\d+)',r'firstInstallTime=([^\r\n]+)',r'versionCode=(\d+)'])
def display(density):sh('wm','size','1080x2400');sh('wm','density',str(density));time.sleep(.8)
def profile_login():
 home();tap('Profil');tap('Giriş yap / Kayıt ol',True);locate('Hesabını oluştur');locate('Google ile devam et');locate('E-posta')



with zipfile.ZipFile('new.apk') as z:
 cfg=json.loads(z.read('assets/testpro-google-services.json'));assert cfg['project_info']['project_id']=='test-pro-plus-qa-auth'
 metric=json.loads(z.read('assets/fk-presence-test.json'));assert metric['namespace']=='test' and metric['packageName']==P and metric['projectId']=='fk-play-panel-metrics'
 langs={i:json.loads(z.read('assets/languages/'+i+'.json')) for i in ('de','fr','es','it','pt')};assert all(len(i)==853 for i in langs.values())
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable');sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
display(480);adb('install','old139.apk');start();tap('Yerel kayıtlarımla devam et',True);tap('18 yaşındayım veya daha büyüğüm · Başla',True);locate('Uygulamanı ekle');tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA');adb('install','-r','old.apk');home();old=info();assert old[2]=='29'
def bounds(n):return list(map(int,re.findall(r'\d+',n.get('bounds',''))))
names=['ARENA','DERBİ','F-SPEED','RESET NIGHT','World of Empires','APEX','F TV','Test Pro+']
def viewport(r):
 sc=[n for n in r.iter('node') if n.get('class')=='android.widget.ScrollView'];assert len(sc)==1
 nav=next(n for n in r.iter('node') if match(n,'Ana sayfa'))
 return bounds(sc[0]),bounds(nav)
def complete(r,app,density,require=True):
 v,nav=viewport(r);item=next((n for n in r.iter('node') if match(n,'Uygulama ayrıntıları · '+app)),None)
 if item is None:return None
 b=bounds(item);ch=list(item.iter('node'))
 title=next((n for n in ch if n.get('text')==app),None)
 dev=next((n for n in ch if n.get('text')=='FK Game'),None)
 reward=next((n for n in ch if n.get('text')=='+20 Nova'),None)
 test=next((n for n in ch if match(n,'Test et · '+app)),None)
 icon=next((n for n in ch if match(n,app+' logosu')),None)
 tester=next((n for n in ch if n.get('content-desc','').startswith(('Testçi:','Kayıtlı testçi:'))),None)
 if not all(n is not None for n in (title,dev,reward,test,icon,tester)):return None
 if not (b[1]>=v[1] and b[3]<=v[3]-int(12*density/160)-1 and b[3]-b[1]>=int(69*density/160) and v[3]<=nav[1]):return None
 for n in (title,dev,reward,test,icon,tester):
  z=bounds(n)
  if not(z[2]>z[0] and z[3]>z[1] and z[0]>=b[0] and z[1]>=b[1] and z[2]<=b[2] and z[3]<=b[3]):return None
 z=bounds(test)
 if z[3]-z[1]<int(48*density/160) or z[2]-z[0]<int(48*density/160):return None
 return (test,b)
def firstfive(density):
 home();time.sleep(1.5);r=nodes();locate('Uygulamanı ekle');r=nodes()
 results=[complete(r,app,density) for app in names[:5]]
 assert all(results),('Five full cards not reachable on initial home without scroll',[(n,bool(x)) for n,x in zip(names,results)])
 for a,b in zip(results,results[1:]):assert a[1][3]<=b[1][1]
 for tab in ('Ana sayfa','Paketler','Ekipler','Günlük','Profil'):locate(tab)
 return results[-1][0]
def dimensions(r,density):
 result={}
 for n in names[:5]:
  c=next(k for k in r.iter('node') if match(k,'Uygulama ayrıntıları · '+n));ic=next(k for k in c.iter('node') if match(k,n+' logosu'));title=next(k for k in c.iter('node') if k.get('text')==n)
  reward=next(k for k in c.iter('node') if k.get('text')=='+20 Nova');dev=next(k for k in c.iter('node') if k.get('text')=='FK Game');test=next(k for k in c.iter('node') if match(k,'Test et · '+n))
  b,i,t,d,a,k=map(bounds,(c,ic,title,dev,reward,test))
  assert i[2]<=t[0] and t[2]<=k[0] and t[3]<=d[1] and d[3]<=a[1],('Overlapping content',n,i,t,d,a,k)
  result[n]=(round((b[3]-b[1])*160/density,2),round((i[3]-i[1])*160/density,2),round((k[3]-k[1])*160/density,2))
 return result
baseline={}
for density,label in [(480,'360dp'),(400,'432dp')]:
 display(density);firstfive(density);baseline[density]=dimensions(nodes(),density);shot('baseline-146-'+label)
 print('BASELINE '+label,baseline[density],flush=True)
display(480);home()
adb('install','-r','new.apk');home();new=info();assert new[:2]==old[:2] and new[2]=='30';locate('Uygulamam · ARENA')
profile_login();locate('Giriş yap');locate('Türkçe');locate('Gizlilik ve koşullar');sh('input','keyevent','4')
for density,label in [(480,'360dp'),(400,'432dp')]:
 display(density);test=firstfive(density);new_dimensions=dimensions(nodes(),density);shot('larger-five-cards-'+label)
 print('NEW '+label,new_dimensions,flush=True)
 for name in names[:5]:
  a,b,c=baseline[density][name];x,y,z=new_dimensions[name]
  assert x>=a+5 and y>=b+6 and z>=48,('Card or icon not meaningfully larger',label,name,(a,b,c),(x,y,z))
 # User's actual video shows Test Pro+ as chosen own app. Verify same fit for that state.
 tap('Uygulama seç');tap('Test Pro+');locate('Uygulamam · Test Pro+');firstfive(density);shot('larger-five-own-testpro-'+label)
 tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA');test=firstfive(density)
 if density==480:
  press(test);locate('Günlük QA görevi');locate('World of Empires',True);locate('Testi başlat',True)
  tap('Oturumu sil',True);tap('Sil');locate('Uygulamanı ekle')
print('PASS 5 full initial app cards at 360 and 432dp without scroll, real icons/developer/Nova/testers/Test action intact, actual fifth World of Empires action opens guided test',flush=True)
# Accessibility fallback: keep readable cards and scroll instead of clipping on very narrow/larger text.
sh('settings','put','system','font_scale','1.3');display(540);home()
for i in range(14):
 r=nodes();last=complete(r,'Test Pro+',540)
 if last:break
 sh('input','swipe','540','1790','540','1110','450');time.sleep(.2)
else:raise AssertionError('Last card inaccessible at 320dp enlarged font')
shot('accessibility-last-card-320dp');press(last[0]);locate('Günlük QA görevi');tap('Oturumu sil',True);tap('Sil')
sh('settings','put','system','font_scale','1.0');display(480);home()
# Existing Nova warning and zero balance unchanged after fit; actual click triggers unchanged rounded alert.
tap('Uygulamanı ekle');locate('Kalan Nova: 0')
fill('Uygulamanın adı','Local%sQA%sFixture');fill('Paket adı veya Play bağlantısı','com.example.privateqa.fixture');fill('Ortağın neyi test etsin?','Open%sthe%ssettings%sscreen%sand%scheck%snavigation.')
tap('Ana sayfaya ekle · 60 Nova',True);locate('60 Nova daha gerekiyor. Nova harcanmadı.');tap('Tamam');locate('Kalan Nova: 0');tap('Vazgeç',True)
print('PASS accessibility fallback and unchanged Nova warning/ledger, same UID/selection and fixed login',flush=True)
