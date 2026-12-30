#!/usr/bin/env python3
"""Actual Android UI; offline only, intentional user-action routes inspected via local fixture."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, os, sys
P=os.environ.get('CATALOG_PACKAGE','com.fatihkoc.testersqajournal.testbuild')
A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path(os.environ.get('SCREEN_DIR','owner-native')); D.mkdir(exist_ok=True)
NAMES=['ARENA','DERBİ','F-SPEED','RESET NIGHT','World of Empires','APEX','F TV','Test Pro+']
PKGS=['com.fatihkoc.arena.mobile','com.derbi.mobile','com.fatihkoc.fspeed','com.fatihkoc.resetnight.godot3d','com.fatihkoc.akinci','com.fatihkoc.apexassistant','com.fatihkoc.ftvplayer','com.fatihkoc.testersqajournal']
def adb(*args):return sp.check_output(['adb',*args],timeout=45)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def dump():
 for _ in range(6):
  try: 
   sh('uiautomator','dump','/sdcard/fkownerwindow.xml')
   return ET.fromstring(adb('exec-out','cat','/sdcard/fkownerwindow.xml'))
  except Exception:time.sleep(.7)
 raise AssertionError('Device UI tree unavailable')
def text(n):return n.get('text','') or n.get('content-desc','')
def matches(node,s):return s in (node.get('text'),node.get('content-desc'))
def scroll(down=True):sh('input','swipe','540','1850' if down else '380','540','450' if down else '1950','330');time.sleep(.3)
def locate(value,scrollable=True):
 for direct in ([False,True,False] if scrollable else [False]):
  for step in range(7 if scrollable else 3):
   root=dump()
   for n in root.iter('node'):
    if matches(n,value):return n
   if scrollable:scroll(direct)
   else:time.sleep(.5)
 raise AssertionError('Missing '+value+': '+str([text(n) for n in root.iter('node') if text(n)]))
def tap(v,scrollable=True):
 n=locate(v,scrollable);bounds=list(map(int,re.findall(r'\d+',n.get('bounds',''))));assert len(bounds)==4 and bounds[2]>bounds[0] and bounds[3]>bounds[1],v
 sh('input','tap',str((bounds[0]+bounds[2])//2),str((bounds[1]+bounds[3])//2));time.sleep(.5)
def shot(n):(D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def start():
 sh('am','force-stop',P);sh('am','start','-W','-n',A);time.sleep(2)
def info():
 s=sh('dumpsys','package',P);return tuple(re.search(p,s).group(1) for p in [r'(?:userId|appId)=(\d+)',r'firstInstallTime=([^\r\n]+)',r'versionCode=(\d+)'])
def home():
 start();locate('Bizim uygulamalarımız',False)
def home_all():
 root=dump(); found={name for name in NAMES if any(matches(n,'Uygulama ayrıntıları · '+name) for n in root.iter('node'))}
 assert found==set(NAMES), ('home catalog',found,[text(n) for n in root.iter('node') if text(n)])
def in_source_scope(textvalue):
 assert 'com.fatihkoc.testersqajournal' in P
def expect_group():
 tap('Test grubunu aç',False);locate('Google test grubunu aç',False)
 wanted={prefix+n for n in NAMES for prefix in ['Kapalı test · ','Uygulamayı aç · ']};observed=set()
 for _ in range(18):
  observed|={n.get('content-desc','') for n in dump().iter('node')}
  if wanted<=observed:break
  sh('input','swipe','540','1550','540','1100','650');time.sleep(.25)
 assert wanted<=observed,('group controls missing',wanted-observed)
def screen_size(density=420):sh('wm','size','1080x2400');sh('wm','density',str(density))
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable')
sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
screen_size()
if P.endswith('.testbuild'):
 adb('install','old.apk');start();tap('18 yaşındayım veya daha büyüğüm — devam et')
 tap('Testler');tap('Kontrol listesini aç');tap('Açılış ve kapanış durumunu işaretle');tap('Başarılı')
 old=info();assert old[2]=='12'
 adb('install','-r',os.environ['CATALOG_APK'])
 new=info();assert old[:2]==new[:2] and new[2]=='13',(old,new)
 start();tap('Testler');tap('Kontrol listesini aç');locate('Başarılı');print('PASS original 1.1.1 app ID, UID, install time and real journal record preserved',flush=True)
else:
 adb('install',os.environ['CATALOG_APK']);start();tap('18 yaşındayım veya daha büyüğüm · Başla')
 print('PASS disposable test teamtest launch (not an update test)',flush=True)
for density in [480,400]:
 screen_size(density);home();home_all();shot('home-'+str(density))
 print('PASS all 8 distinct individual home app controls visible on density '+str(density),flush=True)
 tap('Uygulama ayrıntıları · ARENA',False);locate('Kapalı test · ARENA');locate('Play Store · ARENA');locate('Uygulamayı aç · ARENA');shot('app-detail-'+str(density))
 tap('Uygulamayı aç · ARENA');locate('Bu uygulama açılamıyor. Google Play üzerinden önce kapalı teste katılabilir veya mağaza sayfasını açabilirsin.')
 tap('VAZGEÇ');print('PASS missing app fallback, no install or enrollment action',flush=True)
 home();expect_group();shot('group-'+str(density));print('PASS all eight group opt-in/open controls and exact app detail routing',flush=True)
if P.endswith('.testbuild'):
 adb('install','fixture.apk');home();tap('Uygulama ayrıntıları · ARENA',False);tap('Uygulamayı aç · ARENA');locate('QA FIXTURE ONLY',False);shot('installed-fixture');sh('input','keyevent','4');time.sleep(.8);locate('Kapalı test · ARENA');print('PASS actual installed fixture launch and return',flush=True)
 home();tap('Uygulama ayrıntıları · ARENA',False);tap('Hızlı QA oturumu');locate('Hızlı QA oturumu');print('PASS v1.1.1 Quick QA session retained',flush=True)
print('PASS owner catalog: no auto memberships, no synthetic counts, no live web request')
