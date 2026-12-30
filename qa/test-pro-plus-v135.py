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
def matches(node,s):return any((v or '').casefold()==s.casefold() for v in (node.get('text'),node.get('content-desc')))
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
 start();time.sleep(4);locate('Uygulamalarım',True)
def home_all():
 root=dump(); found={name for name in NAMES if any(matches(n,'Uygulama ayrıntıları · '+name) for n in root.iter('node'))}
 assert found==set(NAMES), ('home catalog',found,[text(n) for n in root.iter('node') if text(n)])
def in_source_scope(textvalue):
 assert 'com.fatihkoc.testersqajournal' in P
def expect_group():
 tap('FK Game grubu ›');locate('Google test grubunu aç')
 wanted={prefix+n for n in NAMES for prefix in ['Kapalı test · ','Uygulamayı aç · ']};observed=set()
 for _ in range(18):
  observed|={n.get('content-desc','') for n in dump().iter('node')}
  if wanted<=observed:break
  sh('input','swipe','540','1550','540','1100','650');time.sleep(.25)
 assert wanted<=observed,('group controls missing',wanted-observed)
def screen_size(density=420):sh('wm','size','1080x2400');sh('wm','density',str(density))


def fill(value,content):
 for direction in (False,True,False):
  for step in range(7):
   node=next((n for n in dump().iter('node') if n.get('class')=='android.widget.EditText' and matches(n,value)),None)
   if node is not None:
    b=list(map(int,re.findall(r'\d+',node.get('bounds',''))))
    sh('input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2));time.sleep(.2);sh('input','text',content);sh('input','keyevent','4');time.sleep(.3);return
   scroll(direction)
 raise AssertionError('Missing text field '+value)

sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable')
sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82')
screen_size(400)
adb('install','old.apk');start();tap('18 yaşındayım veya daha büyüğüm — devam et')
tap('Testler');tap('Kontrol listesini aç');tap('Açılış ve kapanış durumunu işaretle');tap('Başarılı')
old=info();assert old[2]=='14',old
adb('install','-r',os.environ['CATALOG_APK']);new=info();assert old[:2]==new[:2] and new[2]=='18',(old,new)
home();tap('Günlük',False);tap('Testlerim');tap('Kontrol listesini aç');locate('Başarılı')
print('PASS stable 1.2.1 -> 1.3.5 same UID and journal retained',flush=True)
home();tap('Ekipler',False);tap('Teke tek');locate('QA ekip kuralları');tap('Kabul et');locate('Teke tek test');shot('terms-accepted')
home();adb('install','qa/safety-fixture.apk')
def fixture():
 sh('am','start','-W','-n','com.fixture.safetyproof/.Send');time.sleep(2)
 locate('Ekip dosyasını aç');tap('Aç',False)
fixture();locate('Ekibe katıl');shot('complete-signed-packet')
tap('Engelle / kötüye kullanımı bildir');tap('Kötüye kullanımı bildir');tap('Taciz veya tehdit')
locate('Yerel bildirim kaydedildi');shot('local-report-confirmation');sh('input','keyevent','4');time.sleep(.4)
tap('Engelle / kötüye kullanımı bildir');tap('Kişiyi engelle');tap('Engelle');shot('blocked-peer')
home();fixture();locate('Engellenen kişiden dosya reddedildi.');shot('blocked-reimport')
print('PASS native full signed file, consent, report confirmation no automatic external share, block persist/reject reimport',flush=True)
