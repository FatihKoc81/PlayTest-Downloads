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
adb('install',os.environ['COMPLIANCE_APK']);adb('install','qa/privacy-fixture.apk')
# Disposable CI emulator only: avoid flaky role-holder service; remove competing URI handlers.
url='https://github.com/FatihKoc81/PlayTest-Downloads/blob/65ba7ae19f1d66e3f79f154ebe851af32b6337ee/privacy/test-pro-plus-1.3.5.md'
opts=['-a','android.intent.action.VIEW','-c','android.intent.category.BROWSABLE','-d',url]
candidates=sh('cmd','package','query-activities','--brief',*opts)
print('URI candidate handlers:',candidates,flush=True)
for pkg in set(re.findall(r'([a-zA-Z0-9_.]+)/[.a-zA-Z0-9_$]+',candidates)):
 if pkg!='com.fixture.policy' and pkg!='android' and pkg!='com.android.systemui':
  try:print(sh('pm','disable-user','--user','0',pkg),flush=True)
  except Exception as e: print('Non-fixture handler already unavailable:',pkg,flush=True)
resolved=sh('cmd','package','resolve-activity','--brief',*opts)
print('Resolved privacy URI:',resolved,flush=True)
assert 'com.fixture.policy' in resolved,resolved
# Pixel Launcher is unrelated to the test; avoid its occasional pre-launch ANR.
sh('am','force-stop','com.google.android.apps.nexuslauncher')
for attempt in range(4):
 start()
 root=dump()
 if any("isn't responding" in text(n) for n in root.iter('node')):
  if any(matches(n,'Close app') for n in root.iter('node')):tap('Close app',False)
  elif any(matches(n,'Wait') for n in root.iter('node')):tap('Wait',False)
  sh('am','force-stop','com.google.android.apps.nexuslauncher');time.sleep(2);continue
 if any(matches(n,'18 yaşındayım veya daha büyüğüm · Başla') for n in root.iter('node')):break
 time.sleep(2)
tap('18 yaşındayım veya daha büyüğüm · Başla');time.sleep(5)
locate('Uygulamalarım');tap('Profil',False);tap('Gizlilik');locate('Gizlilik',False)
root=dump()
body=' '.join(text(n) for n in root.iter('node'))
assert 'Davet ve ekip listesi imzalıdır' in body and 'şifreli değildir' in body and 'otomatik gönderilmez' in body,body
shot('privacy-dialog')
tap('GIZLILIK POLITIKASINI AÇ',False)
time.sleep(2)
root=dump();body=' '.join(text(n) for n in root.iter('node'))
if 'Captured ACTION_VIEW' not in body:
 for opt in ('Disposable URL verifier','Disposable URL verifier.','Disposable URL verifier,') :
  if any(matches(n,opt) for n in root.iter('node')):
   tap(opt,False);break
 root=dump()
 for opt in ('Just once','Always','Bu kez','Yalnızca bir kez'):
  if any(matches(n,opt) for n in root.iter('node')):
   tap(opt,False);break
 time.sleep(1);root=dump();body=' '.join(text(n) for n in root.iter('node'))
expected='https://github.com/FatihKoc81/PlayTest-Downloads/blob/65ba7ae19f1d66e3f79f154ebe851af32b6337ee/privacy/test-pro-plus-1.3.5.md'
assert 'Captured ACTION_VIEW' in body and expected in body,body
shot('privacy-exact-action-view')
print('PASS native Settings privacy dialog clear and exact pinned URL ACTION_VIEW captured by local fixture, no network',flush=True)
sh('input','keyevent','4');time.sleep(.5);home()
locate('Uygulamalarım');shot('rest-unaffected')
print('PASS native app returned to existing dashboard',flush=True)
