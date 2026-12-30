#!/usr/bin/env python3
"""Exact signed Test upgrade and guided QA; device-local fixture only, no external account or Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os, json, zipfile, urllib.request, urllib.error, secrets
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('native143');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=55)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def txt(n):return n.get('text','') or n.get('content-desc','')
def norm(v):return (v or "").casefold().replace("ı","i").replace("\u0307","")
def match(n,v):return any(norm(x)==norm(v) for x in (n.get("text"),n.get("content-desc")))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native143.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native143.xml'))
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
display(480);adb('install','old139.apk');start();tap('Yerel kayıtlarımla devam et',True);tap('18 yaşındayım veya daha büyüğüm · Başla',True);locate('Uygulamanı ekle');tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA');adb('install','-r','old.apk');home();old=info();assert old[2]=='25';adb('install','-r','new.apk');home();new=info();assert new[:2]==old[:2] and new[2]=='26';locate('Uygulamam · ARENA')
profile_login();locate('Giriş yap');locate('Türkçe');locate('Gizlilik ve koşullar');shot('fixed-login-after-upgrade');sh('input','keyevent','4');locate('Uygulamam · ARENA');print('PASS signed 1.4.2→1.4.3 preserves UID, first install, existing adult consent and selected app, fixed white login',flush=True)

# The prior exact signed binary already passed guided-app timing/feedback. This second
# emulator gate focuses on Nova through normal UI. Observe three distinct real fixture behaviors.
adb('install','fixture.apk')
def record(scenario,expected,actual):
 home();tap('Görevler ve QA kayıtları',True);tap('Gerçek QA görevi kaydet',True)
 fill('Test senaryosu ve adımlar',scenario.replace(' ','%s'))
 fill('Beklenen sonuç',expected.replace(' ','%s'))
 fill('Gözlenen gerçek sonuç',actual.replace(' ','%s'))
 tap('Bu testi gerçekten yaptım ve gözlemledim.',True);tap('Kaydet • 20 Nova',True);locate('QA Paketleri')
def open_fixture():
 sh('am','start','-W','-n','com.fatihkoc.arena.mobile/.Fixture');locate('QA target fixture')
home();open_fixture();record('Launch target from emulator shell','QA target fixture is visible','QA target fixture text appeared on screen')
home();tap('Uygulamanı ekle');locate('Ana sayfaya uygulama ekle');locate('Kalan Nova: 20')
def listing():
 fill('Uygulamanın adı','Local%sQA%sFixture')
 fill('Paket adı veya Play bağlantısı','com.example.privateqa.fixture')
 fill('Ortağın neyi test etsin?','Open%sthe%ssettings%sscreen%sand%scheck%snavigation.')
listing();tap('Ana sayfaya ekle · 60 Nova',True);locate('40 Nova daha gerekiyor. Nova harcanmadı.');shot('native-nova-insufficient');tap('Tamam');tap('Vazgeç',True);print('PASS 20 earned, 60 listing correctly blocked without debit',flush=True)
# Actual Back restores Test Pro home.
home();open_fixture();sh('input','keyevent','4');locate('Uygulamanı ekle')
record('Return from fixture using system Back','Previous Test Pro home resumes','Back returned to the Test Pro home screen')
# Actual force-stop/relaunch of fixture redraws its text (independent scenario).
home();sh('am','force-stop','com.fatihkoc.arena.mobile');open_fixture()
record('Relaunch fixture after force stop','Fixture Activity draws its label','Fixture label reappeared after force stop and launch')
home();tap('Uygulamanı ekle');locate('Kalan Nova: 60');listing();tap('Ana sayfaya ekle · 60 Nova',True);locate('60 Nova harcansın mı?');tap('Vazgeç');tap('Ana sayfaya ekle · 60 Nova',True);locate('60 Nova harcansın mı?');tap('Onayla');home();locate('Local QA Fixture',True);shot('native-nova-purchased');home();tap('Uygulamanı ekle');locate('Kalan Nova: 0');listing();tap('Ana sayfaya ekle · 60 Nova',True);locate('Bu uygulama zaten listede. Nova harcanmadı.');tap('Tamam');print('PASS native 60 Nova actual QA records, cancel free, exact debit, local listing persists after restart, duplicate denied',flush=True)
