#!/usr/bin/env python3
"""Exact signed Test upgrade and guided QA; device-local fixture only, no external account or Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os, json, zipfile, urllib.request, urllib.error, secrets
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('native148');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=55)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def txt(n):return n.get('text','') or n.get('content-desc','')
def norm(v):return (v or "").casefold().replace("ı","i").replace("\u0307","")
def match(n,v):return any(norm(x)==norm(v) for x in (n.get("text"),n.get("content-desc")))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native148.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native148.xml'))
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



def launcher(cold=False):
 if cold:sh('am','force-stop',P)
 sh('am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-n',A)
 time.sleep(1.5)
def confirm_home():
 locate('Uygulamanı ekle')
 r=nodes()
 assert not any(match(n,'Günlük QA görevi') for n in r.iter('node')),'Unexpected guided screen on normal app entry'
 assert any(match(n,'Ana sayfa') for n in r.iter('node'))
 return r
def qa_seconds():
 r=nodes()
 for n in r.iter('node'):
  m=re.fullmatch(r'(\d+) / 30 saniye',n.get('text',''))
  if m:return int(m.group(1))
 raise AssertionError('Timer not shown')
def bounds(n):return list(map(int,re.findall(r'\d+',n.get('bounds',''))))
apps=['ARENA','DERBİ','F-SPEED','RESET NIGHT','World of Empires']
def preview(density,label):
 display(density);launcher();r=confirm_home()
 sc=next(n for n in r.iter('node') if n.get('class')=='android.widget.ScrollView');v=bounds(sc)
 cards=[]
 for app in apps:
  c=next(n for n in r.iter('node') if match(n,'Uygulama ayrıntıları · '+app))
  b=bounds(c);cards.append(b)
  icon=next(n for n in c.iter('node') if match(n,app+' logosu'));title=next(n for n in c.iter('node') if n.get('text')==app);button=next(n for n in c.iter('node') if match(n,'Test et · '+app))
  dev=next(n for n in c.iter('node') if n.get('text')=='FK Game');nova=next(n for n in c.iter('node') if n.get('text')=='+20 Nova')
  assert b[1]>=v[1] and b[3]<=v[3],('Incomplete card',app,b,v)
  for child in (icon,title,button,dev,nova):
   z=bounds(child);assert z[2]>z[0] and z[3]>z[1] and z[0]>=b[0] and z[1]>=b[1] and z[2]<=b[2] and z[3]<=b[3]
  i,t,k,d,n=map(bounds,(icon,title,button,dev,nova));assert i[2]<=t[0] and t[2]<=k[0] and t[3]<=d[1] and d[3]<=n[1]
  assert i[3]-i[1]>=int(79*density/160) and k[3]-k[1]>=int(48*density/160)
 for a,b in zip(cards,cards[1:]):assert a[3]<=b[1]
 gap=(v[3]-cards[-1][3])*160/density
 assert 3.0<=gap<=5.5,('Fifth border not close to navigation',label,gap,cards[-1],v)
 sixth=next((n for n in r.iter('node') if match(n,'Uygulama ayrıntıları · APEX')),None)
 if sixth is not None:
  s=bounds(sixth);assert s[1]>=v[3] or s[3]<=s[1],('Sixth card peeks into viewport',s,v)
 shot('preview-aligned-own-arena-'+label)
 print('PREVIEW '+label+' five fully visible; fifth border-navigation gap '+str(gap)+'dp; sixth not visible',flush=True)
with zipfile.ZipFile('old.apk') as old,zipfile.ZipFile('new.apk') as new:
 for n in ('assets/testpro-google-services.json','assets/fk-presence-test.json'):
  assert new.read(n)==old.read(n)
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable');sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
display(480);adb('install','old139.apk');launcher(True)
tap('Yerel kayıtlarımla devam et',True);tap('18 yaşındayım veya daha büyüğüm · Başla',True);confirm_home()
tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA');adb('install','-r','old.apk');launcher(True);confirm_home();locate('Uygulamam · ARENA');oldinfo=info();assert oldinfo[2]=='30'
tap('Test et · ARENA');locate('Günlük QA görevi');assert qa_seconds()==0
launcher(True);locate('Günlük QA görevi');assert qa_seconds()==0;shot('old147-reproduced-wrong-start')
print('REPRO 1.4.7 actual cold start with existing saved guided QA incorrectly opens QA view',flush=True)
adb('install','-r','new.apk');launcher(True);confirm_home();assert info()[:2]==oldinfo[:2] and info()[2]=='31';locate('Uygulamam · ARENA')
shot('new148-home-after-upgrade')
for d,label in ((480,'360dp'),(400,'432dp')):preview(d,label)
if '--preview-only' in sys.argv:
 print('PREVIEW_ONLY completed, no release decision',flush=True);sys.exit(0)
display(480);launcher();confirm_home()
# Preserve the existing unfinished session; explicit app selection opens exactly the original target.
tap('Test et · ARENA');locate('Günlük QA görevi');assert qa_seconds()==0
# No external target launched. Home + normal icon/relaunch must reopen home, without deleting QA.
sh('input','keyevent','KEYCODE_HOME');time.sleep(1);launcher();confirm_home()
tap('Test et · ARENA');locate('Günlük QA görevi');assert qa_seconds()==0
sh('input','keyevent','KEYCODE_HOME');time.sleep(1);sh('am','start','-W','-n',A);time.sleep(1);confirm_home()
tap('Test et · ARENA');locate('Günlük QA görevi');assert qa_seconds()==0
print('PASS upgrade, cold start, launcher re-entry and non-target foreground resume land home; saved task still explicitly accessible',flush=True)
# Real local emulator target fixture only. Grant test-only OS usage permission on synthetic emulator;
# no Play installation, enrollment, real user activity or external account. Measure actual foreground.
adb('install','fixture.apk');sh('appops','set',P,'GET_USAGE_STATS','allow')
tap('Testi başlat');locate('QA target fixture',attempts=10);time.sleep(6)
sh('input','keyevent','KEYCODE_BACK');time.sleep(1.5);locate('Günlük QA görevi',attempts=10)
elapsed=qa_seconds();assert 1<=elapsed<=30,('Actual target foreground duration did not count',elapsed);shot('explicit-target-return')
sh('input','keyevent','KEYCODE_HOME');time.sleep(1);launcher();confirm_home()
tap('Test et · ARENA');locate('Günlük QA görevi');assert qa_seconds()==elapsed,('Unexpected double count after reopening',elapsed,qa_seconds())
launcher(True);confirm_home();tap('Test et · ARENA');locate('Günlük QA görevi');assert qa_seconds()==elapsed
print('PASS real fixture target return: actual '+str(elapsed)+' seconds preserved exactly once, explicit reopen works and normal launch returns home',flush=True)
tap('Kapat');confirm_home()
# Unadmitted fresh installation still retains the existing sign-in gate.
sh('pm','clear',P);launcher(True);locate('Google ile devam et',True);assert not any(match(n,'Uygulamanı ekle') for n in nodes().iter('node'))
shot('fresh-login-unchanged')
print('PASS unchanged unauthenticated login, no real account or Play actions',flush=True)
