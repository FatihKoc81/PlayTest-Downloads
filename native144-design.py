#!/usr/bin/env python3
"""Exact signed Test upgrade and guided QA; device-local fixture only, no external account or Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os, json, zipfile, urllib.request, urllib.error, secrets
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('native144');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=55)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def txt(n):return n.get('text','') or n.get('content-desc','')
def norm(v):return (v or "").casefold().replace("ı","i").replace("\u0307","")
def match(n,v):return any(norm(x)==norm(v) for x in (n.get("text"),n.get("content-desc")))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native144.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native144.xml'))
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

# No public store action or external account during native regression.
with zipfile.ZipFile('new.apk') as z:
 cfg=json.loads(z.read('assets/testpro-google-services.json'));assert cfg['project_info']['project_id']=='test-pro-plus-qa-auth'
 metric=json.loads(z.read('assets/fk-presence-test.json'));assert metric['namespace']=='test' and metric['packageName']==P and metric['projectId']=='fk-play-panel-metrics'
 langs={i:json.loads(z.read('assets/languages/'+i+'.json')) for i in ('de','fr','es','it','pt')};assert all(len(i)==853 and 'Back to test list' in i for i in langs.values())
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable');sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
display(480);adb('install','old139.apk');start();tap('Yerel kayıtlarımla devam et',True);tap('18 yaşındayım veya daha büyüğüm · Başla',True);locate('Uygulamanı ekle');tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA');adb('install','-r','old.apk');home();old=info();assert old[2]=='26';adb('install','-r','new.apk');home();new=info();assert new[:2]==old[:2] and new[2]=='27';locate('Uygulamam · ARENA')
profile_login();locate('Giriş yap');locate('Türkçe');locate('Gizlilik ve koşullar');shot('fixed-login-after-upgrade');sh('input','keyevent','4');locate('Uygulamam · ARENA');print('PASS signed 1.4.3→1.4.4 preserves UID, first install, existing adult consent and selected app, fixed white login',flush=True)


# Genuine device-local fixture observation produces precisely 20 Nova. No external network.
adb('install','fixture.apk');home();sh('am','start','-W','-n','com.fatihkoc.arena.mobile/.Fixture');locate('QA target fixture');home();tap('Görevler ve QA kayıtları',True);tap('Gerçek QA görevi kaydet',True)
fill('Test senaryosu ve adımlar','Launch%starget%sfrom%semulator%sshell.')
fill('Beklenen sonuç','QA%starget%sfixture%sis%svisible.')
fill('Gözlenen gerçek sonuç','QA%starget%sfixture%stext%sappeared%son%sscreen.')
tap('Bu testi gerçekten yaptım ve gözlemledim.',True);tap('Kaydet • 20 Nova',True);locate('QA Paketleri')
def listing():
 home();tap('Uygulamanı ekle');locate('Kalan Nova: 20')
 fill('Uygulamanın adı','Local%sQA%sFixture')
 fill('Paket adı veya Play bağlantısı','com.example.privateqa.fixture')
 fill('Ortağın neyi test etsin?','Open%sthe%ssettings%sscreen%sand%scheck%snavigation.')
 tap('Ana sayfaya ekle · 60 Nova',True)
 locate('40 Nova daha gerekiyor. Nova harcanmadı.')
 button=locate('Tamam',False,'android.widget.Button');bounds=list(map(int,re.findall(r'\d+',button.get('bounds'))));assert bounds[2]-bounds[0]>200 and bounds[3]-bounds[1]>=120
 return button
for density,label in [(480,'nova-40-360dp'),(400,'nova-40-432dp')]:
 display(density);button=listing();shot(label);press(button);locate('Kalan Nova: 20');tap('Vazgeç',True)
print('PASS exact 40 Nova short modal in 360/432dp, native outlined button accessible, dismiss without debit and no listing',flush=True)

# Actual local QA Pack confirm/cancel/start. Preserve exact disclaimer, no external enrollment.
display(480);home();tap('Paketler');tap('Paketi başlat  →',True);locate('16 günlük yerel QA paketi')
locate('8 uygulamanın her günkü gerçek test kayıtları tutulur. Bugün ilk gün olarak kaydedilir. Bu plan, Play kapalı test onayı veya katılımı değildir.')
for name in ('Vazgeç','Başlat'):
 n=locate(name,False,'android.widget.Button');b=list(map(int,re.findall(r'\d+',n.get('bounds'))));assert b[3]-b[1]>=144 and b[2]-b[0]>=100
shot('pack-start-rounded-dark-360dp');tap('Vazgeç');locate('Paketi başlat  →',True);tap('Paketi başlat  →',True);tap('Başlat');locate('Gün 1 / 16 (14+2)');home();tap('Paketler');locate('Detayları gör  →',True);print('PASS actual dark rounded package confirmation, original disclaimer, cancel unchanged, confirm starts day1 and persists',flush=True)
# Check built-in home card exact child bounds. Typical 360 and 432dp, then narrow 320dp with larger fonts.
def bounds(n):return list(map(int,re.findall(r'\d+',n.get('bounds',''))))
def card(app,density,require_one=False):
 home()
 for _ in range(12):
  r=nodes();item=next((n for n in r.iter('node') if match(n,'Uygulama ayrıntıları · '+app)),None)
  if item is not None:
   b=bounds(item);children=list(item.iter('node'))
   title=next((n for n in children if n.get('text')==app),None)
   developer=next((n for n in children if n.get('text')=='FK Game'),None)
   reward=next((n for n in children if n.get('text')=='+20 Nova'),None)
   test=next((n for n in children if match(n,'Test et · '+app)),None)
   tester=next((n for n in children if n.get('content-desc','').startswith('Testçi:') or n.get('content-desc','').startswith('Kayıtlı testçi:')),None)
   if all(n is not None for n in (title,developer,reward,test,tester)) and b[3]-b[1]>=int(92*density/160) and b[1]>350 and b[3]<2100:
    for n in (title,developer,reward,test,tester):
     z=bounds(n);assert z[2]>z[0] and z[3]>z[1] and z[0]>=b[0] and z[1]>=b[1] and z[2]<=b[2] and z[3]<=b[3],(app,b,z,txt(n))
    if require_one: assert bounds(title)[3]-bounds(title)[1]<int(24*density/160),('Title unexpectedly wraps',app,bounds(title))
    return
  sh('input','swipe','540','1800','540','1120','450');time.sleep(.3)
 raise AssertionError('Could not locate complete card in viewport: '+app)
for density,label,one in [(480,'360dp',True),(400,'432dp',True)]:
 display(density);card('World of Empires',density,one);shot('world-empires-'+label);card('RESET NIGHT',density,True);shot('reset-night-'+label)
sh('settings','put','system','font_scale','1.3');display(540);card('World of Empires',540,False);shot('world-empires-320dp-large-font');card('RESET NIGHT',540,False)
sh('settings','put','system','font_scale','1.0');display(480)
print('PASS home card full title/developer/+20 Nova/tester/Test button bounds at 360/432dp and narrow 320dp larger font',flush=True)
