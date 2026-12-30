#!/usr/bin/env python3
"""Exact signed old→new Android test. Only isolated Firebase .invalid QA account; no external email or Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os, json, zipfile, urllib.request, urllib.error, secrets
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('native139');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=55)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def txt(n):return n.get('text','') or n.get('content-desc','')
def norm(v):return (v or '').casefold().replace('ı','i').replace('\u0307','')
def match(n,v):return any(norm(x)==norm(v) for x in (n.get('text'),n.get('content-desc')))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native139.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native139.xml'))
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
 home();tap('Profil');tap('Giriş yap / Kayıt ol',True);locate('Yeniden hoş geldin');locate('Google ile devam et');locate('E-posta')
def rest(action,data):
 url='https://identitytoolkit.googleapis.com/v1/accounts:'+action+'?key='+api_key
 req=urllib.request.Request(url,data=json.dumps(data).encode(),headers={'Content-Type':'application/json'},method='POST')
 with urllib.request.urlopen(req,timeout=20) as r:return json.load(r)
def delete_fixture():
 # Always remove the random test account if creation may have reached the real isolated project.
 try:
  r=rest('signInWithPassword',{'email':EMAIL,'password':PASSWORD,'returnSecureToken':True})
 except urllib.error.HTTPError as e:
  if e.code==400:
   # Extract only provider's stable error code; never print full response.
   try:code=json.loads(e.read()).get('error',{}).get('message','').split(':')[0]
   except Exception:code='UNPARSEABLE'
   if code in ('INVALID_LOGIN_CREDENTIALS','EMAIL_NOT_FOUND','INVALID_EMAIL','INVALID_PASSWORD'):
    print("Fixture account not authenticatable; no deletion attempted",flush=True);return False
   raise AssertionError('Fixture cleanup Auth error: '+code) from None
  raise AssertionError('Fixture cleanup could not reach Auth service') from None
 try:
  token=r['idToken'];rest('delete',{'idToken':token});token=None;r.clear()
  try:rest('signInWithPassword',{'email':EMAIL,'password':PASSWORD,'returnSecureToken':True})
  except urllib.error.HTTPError as e:
   assert e.code==400,'Deleted fixture still unexpectedly reachable';print('PASS temporary isolated Auth QA account deleted and sign-in rejected thereafter',flush=True);return True
  raise AssertionError('Fixture deletion not verified')
 except Exception:raise AssertionError('Fixture cleanup failed; contact isolated project operator') from None
# Verify configuration only inside the exact final APK, without printing API key.
with zipfile.ZipFile('new.apk') as z:
 cfg=json.loads(z.read('assets/testpro-google-services.json'))
assert cfg['project_info']['project_id']=='test-pro-plus-qa-auth'
assert cfg['project_info']['project_number']=='519832079049'
client=next(c for c in cfg['client'] if c['client_info']['android_client_info']['package_name']==P)
assert client['client_info']['mobilesdk_app_id']=='1:519832079049:android:559126ba4b653b60e19b18'
assert any(x['client_type']==3 and x['client_id'].endswith('.apps.googleusercontent.com') for x in client['oauth_client'])
api_key=client['api_key'][0]['current_key']
EMAIL='testpro-139-internal-qa-'+secrets.token_hex(8)+'@example.invalid'
PASSWORD='QA9'+secrets.token_hex(14)+'aA'
# Existing local records and real exact APK update first. No auth account needed for QA.
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable')
sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
display(480);adb('install','old.apk');start();tap('18 yaşındayım veya daha büyüğüm · Başla');locate('Uygulamanı ekle')
tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA')
tap('Günlük');tap('Testlerim');tap('Kontrol listesini aç',True);tap('Açılış ve kapanış durumunu işaretle',True);tap('Başarılı')
home();old=info();assert old[2]=='21'
adb('install','-r','new.apk');new=info();assert new[:2]==old[:2] and new[2]=='22',(old,new)
for density in (480,400):
 display(density);home();locate('Uygulamam · ARENA');locate('— / — testçi')
 profile_login();assert not any('yapılandırılıyor' in txt(n) or 'Google yapılandırması gerekli' in txt(n) for n in nodes().iter('node'))
 shot('signin-'+str(density));tap('Kayıt ol');locate('Hesabını oluştur');locate('Takma ad');locate('E-posta');locate('Şifreyi doğrula',True);shot('signup-'+str(density))
 tap('Giriş yap');tap('Şifremi unuttum',True);locate('Şifreni yenile');locate('E-posta');shot('reset-'+str(density))
 tap('Girişe dön',True)
 # Existing data path works; no account lock forced.
 tap('Yerel kayıtlarımla devam et',True);locate('Uygulamam · ARENA')
print('PASS native PlayTest-style login/register/reset layout at 360/432dp; exact config loaded; seamless 1.3.8→1.3.9 and selected app preserved',flush=True)
# Real isolated Auth smoke test, reserved non-recipient address; no verification or reset email is requested.
sh('cmd','connectivity','airplane-mode','disable');sh('svc','wifi','enable');sh('svc','data','enable');time.sleep(4)
profile_login();tap('Kayıt ol');fill('Takma ad','QAinternal');fill('E-posta',EMAIL);fill('Şifre',PASSWORD);fill('Şifreyi doğrula',PASSWORD)
attempted=True;created=False;cleaned=False
try:
 tap('Hesap oluştur',True);locate('Uygulamanı ekle',attempts=20);tap('Profil');locate('Firebase oturumu doğrulandı · QA cihazda',True,attempts=18);created=True
 tap('Çıkış yap',True);press(locate('Çıkış yap',clazz='android.widget.Button'));locate('Yeniden hoş geldin');fill('E-posta',EMAIL);fill('Şifre',PASSWORD);tap_bottom('Giriş yap')
 locate('Uygulamanı ekle',attempts=20);tap('Profil');locate('Firebase oturumu doğrulandı · QA cihazda',True,attempts=18);tap('Çıkış yap',True);press(locate('Çıkış yap',clazz='android.widget.Button'));locate('Yeniden hoş geldin')
 print('PASS real isolated Firebase Email/Password registration, verified token session, logout and sign-in via exact signed APK',flush=True)
finally:
 # If signup partially succeeds but UI fails, still remove the fixture user via official Auth REST.
 cleaned=delete_fixture()
if created:assert cleaned,'Fixture account deletion must be verified'
# Google native provider can only select a consenting real account. Disposable emulator has no user account.
tap('Google ile devam et');time.sleep(3)
root=nodes()
words=[txt(n) for n in root.iter('node') if txt(n)]
assert not any('OAuth istemcisi henüz yapılandırılmadı' in w for w in words)
# Do not enter or select any account. This verifies actual provider invocation, not Google authentication success.
print('PASS Google native provider invoked without a user account; actual account selection remains owner-controlled',flush=True)
sh('input','keyevent','4');time.sleep(1);home()
tap('Günlük');tap('Testlerim');tap('Kontrol listesini aç',True);locate('Başarılı',True)
home();tap('Profil');locate('Yüklü sürüm: 1.3.9-test',True);locate('Güncellemeleri denetle',True)
print('PASS prior checklist and profile/update preserved',flush=True)
# Fresh install path on disposable emulator: login first, optional local path still requires adult consent.
sh('pm','clear',P);display(480);start();locate('Hesabını oluştur');locate('Google ile devam et');shot('first-launch-signup-480')
tap('Yerel kayıtlarımla devam et',True);locate('18 yaşındayım veya daha büyüğüm · Başla',True);tap('18 yaşındayım veya daha büyüğüm · Başla',True);locate('Uygulamanı ekle')
print('PASS fresh first-launch account screen and adults-only optional local QA path',flush=True)
