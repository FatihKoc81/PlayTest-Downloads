#!/usr/bin/env python3
"""Exact signed Test upgrade and guided QA; device-local fixture only, no external account or Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os, json, zipfile, urllib.request, urllib.error, secrets
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('native145');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=55)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def txt(n):return n.get('text','') or n.get('content-desc','')
def norm(v):return (v or "").casefold().replace("ı","i").replace("\u0307","")
def match(n,v):return any(norm(x)==norm(v) for x in (n.get("text"),n.get("content-desc")))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native145.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native145.xml'))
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
display(480);adb('install','old139.apk');start();tap('Yerel kayıtlarımla devam et',True);tap('18 yaşındayım veya daha büyüğüm · Başla',True);locate('Uygulamanı ekle');tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA');adb('install','-r','old.apk');home();old=info();assert old[2]=='27'
def bounds(n):return list(map(int,re.findall(r'\d+',n.get('bounds',''))))
def listviewport():
 r=nodes();scroll=[n for n in r.iter('node') if n.get('class')=='android.widget.ScrollView'];assert len(scroll)==1
 nav=[n for n in r.iter('node') if match(n,'Ana sayfa')];assert nav
 return r,bounds(scroll[0]),bounds(nav[0])
def lastcard(density, inset):
 home()
 for _ in range(14):
  r,viewport,nav=listviewport();item=next((n for n in r.iter('node') if match(n,'Uygulama ayrıntıları · Test Pro+')),None)
  if item is not None:
   b=bounds(item);ch=list(item.iter('node'));title=next((n for n in ch if n.get('text')=='Test Pro+'),None);dev=next((n for n in ch if n.get('text')=='FK Game'),None);reward=next((n for n in ch if n.get('text')=='+20 Nova'),None);test=next((n for n in ch if match(n,'Test et · Test Pro+')),None)
   if all(n is not None for n in (title,dev,reward,test)) and b[3]-b[1]>=int(92*density/160) and b[1]>=viewport[1] and b[3]<=viewport[3]-int(inset*density/160):
    for n in (title,dev,reward,test):
     z=bounds(n);assert z[2]>z[0] and z[3]>z[1] and z[0]>=b[0] and z[1]>=b[1] and z[2]<=b[2] and z[3]<=b[3]
    assert viewport[3]<=nav[1];return test,b,viewport
  sh('input','swipe','540','1820','540','1170','450');time.sleep(.25)
 raise AssertionError('Full last card could not be placed above fixed nav')
_,_,_=lastcard(480,0);shot('baseline-final-card-360dp')
adb('install','-r','new.apk');home();new=info();assert new[:2]==old[:2] and new[2]=='28';locate('Uygulamam · ARENA')
profile_login();locate('Giriş yap');locate('Türkçe');locate('Gizlilik ve koşullar');sh('input','keyevent','4');locate('Uygulamam · ARENA')
for density,label in [(480,'360dp'),(400,'432dp')]:
 display(density);test,b,v=lastcard(density,12);shot('final-card-visible-'+label)
 for tab in ('Ana sayfa','Paketler','Ekipler','Günlük','Profil'):locate(tab)
 if density==480:
  press(test);locate('Günlük QA görevi');locate('Testi başlat',True)
  tap('Oturumu sil',True);tap('Sil');locate('Uygulamanı ekle')
# Bottom-most actual content and action must remain visible and operable above nav after scrolling.
home();locate('Görevler ve QA kayıtları',True)
for i in range(4):
 sh('input','swipe','540','1800','540','800','450');time.sleep(.2)
r,v,nav=listviewport();button=next(n for n in r.iter('node') if match(n,'Görevler ve QA kayıtları'));b=bounds(button)
assert b[3]<=v[3]-int(12*400/160) and b[3]>b[1];shot('bottom-content-432dp');press(button);locate('QA Paketleri')
print('PASS signed 1.4.4→1.4.5 same UID/local selection and fixed login; complete last built-in card/developer/Nova/Test action above protected viewport and fixed navigation at 360/432dp, actual last-card action and bottom QA shortcut reachable',flush=True)
