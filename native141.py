#!/usr/bin/env python3
"""Exact signed old→new Android test. Only isolated Firebase .invalid QA account; no external email or Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os, json, zipfile, urllib.request, urllib.error, secrets
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('native141');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=55)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def txt(n):return n.get('text','') or n.get('content-desc','')
def norm(v):return (v or "").casefold().replace("ı","i").replace("\u0307","")
def match(n,v):return any(norm(x)==norm(v) for x in (n.get("text"),n.get("content-desc")))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native141.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native141.xml'))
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
EMAIL='testpro-141-internal-qa-'+secrets.token_hex(8)+'@example.invalid'
PASSWORD='QA9'+secrets.token_hex(14)+'aA'
# Exact signed 1.4.1 and isolated configs; fixture account only after explicit consent.
with zipfile.ZipFile('new.apk') as z:
 metrics=json.loads(z.read('assets/fk-presence-test.json'))
 assert metrics['projectId']=='fk-play-panel-metrics' and metrics['namespace']=='test' and metrics['packageName']==P
 assert metrics['applicationId']!=client['client_info']['mobilesdk_app_id']
 langs={code:json.loads(z.read('assets/languages/'+code+'.json')) for code in ('de','fr','es','it','pt')}
 assert all(len(v)==797 for v in langs.values()) and all('I am 18 or older · I accept the terms' in v for v in langs.values())
print('PASS exact package isolated auth/metrics and full seven-language inline acceptance catalogs',flush=True)
CHECK='18 yaşımdayım veya daha büyüğüm · Koşulları kabul ediyorum'
def bounds(v):
 n=locate(v);return tuple(map(int,re.findall(r'\d+',n.get('bounds'))))
def fixed(label,need_check=False):
 # Fixed normal-height viewport: privacy and all controls must be visible before any scroll.
 heading=bounds('Hesabını oluştur');privacy=bounds('Gizlilik ve koşullar');turk=bounds('Türkçe');assert privacy[3]>privacy[1] and turk[3]>turk[1]
 if need_check:assert locate(CHECK).get('checked')=='false'
 shot(label)
 sh('input','swipe','540','1780','540','420','450');time.sleep(.6)
 assert bounds('Hesabını oluştur')==heading and bounds('Gizlilik ve koşullar')==privacy and bounds('Türkçe')==turk,'Unexpected vertical login scroll'
 sh('input','swipe','540','430','540','1780','450');time.sleep(.6)
 assert bounds('Hesabını oluştur')==heading and bounds('Gizlilik ve koşullar')==privacy,'Unexpected reverse vertical login scroll'
def swipe_picker():
 x=bounds('Türkçe');y=bounds('English')
 sh('input','swipe',str((x[0]+x[2])//2),str((x[1]+x[3])//2),str((y[0]+y[2])//2),str((y[1]+y[3])//2),'350');time.sleep(1.2)
def fresh():sh('pm','clear',P);start();locate('Hesabını oluştur')
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable');sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
display(480);adb('install','old139.apk');start();tap('Yerel kayıtlarımla devam et',True);tap('18 yaşındayım veya daha büyüğüm · Başla',True);locate('Uygulamanı ekle');tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA')
adb('install','-r','old.apk');home();old=info();assert old[2]=='23';adb('install','-r','new.apk');new=info();assert new[:2]==old[:2] and new[2]=='24'
for density in (480,400):
 display(density);home();locate('Uygulamam · ARENA');tap('Profil');tap('Giriş yap / Kayıt ol',True);locate('Hesabını oluştur');assert not any(match(n,CHECK) for n in nodes().iter('node'))
 fixed('existing-signin-'+str(density));tap('Kayıt ol');locate('Şifreyi doğrula');fixed('existing-register-'+str(density));tap('Giriş yap');tap('E-posta');sh('input','text','localkeyboard');time.sleep(.5);sh('input','keyevent','4');time.sleep(.8);fixed('existing-keyboard-restored-'+str(density));sh('input','keyevent','4');locate('Uygulamam · ARENA')
print('PASS admitted existing 1.4.0→1.4.1 UID/install time/data preservation, fixed 360/432 login/register and keyboard restoration, no repeated consent',flush=True)
home();tap('Ekipler');locate('Karşılıklı Test');home();tap('Profil');tap('Test ölçümü',True);locate('Test ölçümüne izin ver?');press(locate('İzin verme',clazz='android.widget.Button'))
# Fresh user default sign-in, inline consent unchecked, never an automatic modal.
for density in (480,400):
 display(density);fresh();locate(CHECK);fixed('fresh-signin-'+str(density),True);tap('Kayıt ol');locate('Şifreyi doğrula');fixed('fresh-register-'+str(density),True);tap('Giriş yap');locate('Hesabını oluştur');tap('Google ile devam et');locate('Hesabını oluştur');assert locate(CHECK).get('checked')=='false';assert not any('18+ ve veri koşulları' in txt(n) for n in nodes().iter('node'));shot('blocked-unchecked-'+str(density))
 tap('Şifremi unuttum');locate('Şifreni yenile');locate('Gizlilik ve koşullar');tap('Girişe dön');locate('Hesabını oluştur')
print('PASS fresh nonmodal unchecked adult consent and Google action blocked, reset navigation, privacy visible at both densities',flush=True)
# Horizontal gesture still works in the fixed normal viewport and locale choice persists.
swipe_picker();locate(langs['de']['Create your account']);locate(langs['de']['I am 18 or older · I accept the terms']);start();locate(langs['de']['Create your account']);tap('Türkçe');locate('Hesabını oluştur')
# Valid format but no explicit acceptance: even with valid entries, actual register is blocked.
tap('Kayıt ol');fill('E-posta',EMAIL);fill('Şifre',PASSWORD);fill('Şifreyi doğrula',PASSWORD);tap_bottom('Hesap oluştur');locate('Hesabını oluştur');assert locate(CHECK).get('checked')=='false';assert not any('18+ ve veri koşulları' in txt(n) for n in nodes().iter('node'));shot('valid-fields-blocked')
start();locate('Hesabını oluştur');assert locate(CHECK).get('checked')=='false'
print('PASS horizontal locale swipe and persist; valid registration blocked without inline check; no admission persisted',flush=True)
# Owner-authorized single disposable nonrecipient auth fixture, explicit acceptance before network.
sh('cmd','connectivity','airplane-mode','disable');sh('svc','wifi','enable');sh('svc','data','enable');time.sleep(4)
tap('Kayıt ol');fill('E-posta',EMAIL);fill('Şifre',PASSWORD);fill('Şifreyi doğrula',PASSWORD);tap(CHECK);assert locate(CHECK).get('checked')=='true'
created=False;cleaned=False
try:
 tap_bottom('Hesap oluştur');locate('Uygulamanı ekle',attempts=25);tap('Profil');locate('Firebase oturumu doğrulandı · QA cihazda',True,attempts=18);created=True
 tap('Çıkış yap',True);press(locate('Çıkış yap',clazz='android.widget.Button'));locate('Hesabını oluştur');assert not any(match(n,CHECK) for n in nodes().iter('node'))
 fill('E-posta',EMAIL);fill('Şifre',PASSWORD);tap_bottom('Giriş yap');locate('Uygulamanı ekle',attempts=25);tap('Profil');locate('Firebase oturumu doğrulandı · QA cihazda',True,attempts=18)
 tap('Çıkış yap',True);press(locate('Çıkış yap',clazz='android.widget.Button'));locate('Hesabını oluştur')
 print('PASS real isolated Auth signup only after explicit new inline check; verified session, logout and real signin; no repeated consent',flush=True)
finally:cleaned=delete_fixture()
if created:assert cleaned,'Fixture deletion must be verified'
print('PASS all exact native 1.4.1 fixed viewport and adult acceptance gates',flush=True)
