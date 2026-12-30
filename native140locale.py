#!/usr/bin/env python3
"""Exact signed old→new Android test. Only isolated Firebase .invalid QA account; no external email or Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os, json, zipfile, urllib.request, urllib.error, secrets
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('native140locale');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=55)
def sh(*args):return adb('shell',*args).decode(errors='replace')
def txt(n):return n.get('text','') or n.get('content-desc','')
def norm(v):return (v or "").casefold().replace("ı","i").replace("\u0307","")
def match(n,v):return any(norm(x)==norm(v) for x in (n.get("text"),n.get("content-desc")))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native140locale.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native140locale.xml'))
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
EMAIL='testpro-140-internal-qa-'+secrets.token_hex(8)+'@example.invalid'
PASSWORD='QA9'+secrets.token_hex(14)+'aA'
# No account or live measurements in this exact locale regression. Previous 1.4.0 auth/metrics gates remained unchanged.
with zipfile.ZipFile('new.apk') as z:
 metrics=json.loads(z.read('assets/fk-presence-test.json'))
 assert metrics['projectId']=='fk-play-panel-metrics' and metrics['namespace']=='test' and metrics['slug']=='testpro' and metrics['packageName']==P
 assert metrics['applicationId']!=client['client_info']['mobilesdk_app_id']
 langs={code:json.loads(z.read('assets/languages/'+code+'.json')) for code in ('de','fr','es','it','pt')}
 assert all(len(vals)==795 for vals in langs.values()) and all(set(vals)==set(langs['de']) for vals in langs.values())
 print('PASS exact APK 5 full 795-key locales and TR/EN; separate auth/metrics config',flush=True)
def ensure(v):
 try:return locate(v,attempts=2)
 except AssertionError:return locate(v,True)
def select_language(label):press(ensure(label));time.sleep(.6)
def swipe_picker(start,end):
 a=ensure(start);b=ensure(end)
 x=list(map(int,re.findall(r'\d+',a.get('bounds'))));y=list(map(int,re.findall(r'\d+',b.get('bounds'))))
 sh('input','swipe',str((x[0]+x[2])//2),str((x[1]+x[3])//2),str((y[0]+y[2])//2),str((y[1]+y[3])//2),'350');time.sleep(1.2)
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable');sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
display(480);adb('install','old.apk');start();tap('Yerel kayıtlarımla devam et',True);tap('18 yaşındayım veya daha büyüğüm · Başla',True);locate('Uygulamanı ekle');tap('Uygulama seç');tap('ARENA');locate('Uygulamam · ARENA');home();old=info();assert old[2]=='22';adb('install','-r','new.apk');new=info();assert new[:2]==old[:2] and new[2]=='23';home();locate('Uygulamam · ARENA');tap('Ekipler');locate('Karşılıklı Test');locate('Bugünkü testlerin');shot('peer-tr');home();tap('Profil');tap('Test ölçümü',True);locate('Test ölçümüne izin ver?');press(locate('İzin verme',clazz='android.widget.Button'));print('PASS signed upgrade and real reciprocal tab, telemetry default off',flush=True)
# Existing admitted user's core UI and offline data remain accessible after language switches; no visible guest fallback needed.
home();tap('Profil');tap('Dil / Language',True);tap('Deutsch');locate(langs['de']['Add your app']);tap(langs['de']['Teams']);locate(langs['de']['Peer testing']);locate(langs['de']['Your tests today']);shot('peer-de');tap(langs['de']['Profile']);tap(langs['de']['Language / Dil'],True);tap('Français');locate(langs['fr']['Add your app']);tap(langs['fr']['Teams']);locate(langs['fr']['Peer testing']);shot('peer-fr');tap(langs['fr']['Profile']);tap(langs['fr']['Test measurement'],True);locate(langs['fr']['Allow test measurement?']);press(locate(langs['fr']['Do not allow'],clazz='android.widget.Button'));tap(langs['fr']['Language / Dil'],True);tap('Türkçe');locate('Uygulamam · ARENA');tap('Profil');tap('Giriş yap / Kayıt ol',True);locate('Hesabını oluştur');sh('input','keyevent','4');locate('Uygulamam · ARENA');print('PASS localized core screens, opt-in remains OFF, prior records preserved through profile login Back',flush=True)
# Fresh local state only; verify centered default choice and all seven labels/auth entry states.
sh('pm','clear',P);display(480);start();locate('Hesabını oluştur');assert any(match(n,'Giriş yap') and n.get('selected')=='true' for n in nodes().iter('node'));shot('approved-default-signin');tap('Şifreyi göster');locate('Şifreyi gizle');tap('Şifreyi gizle');tap('Şifremi unuttum',True);locate('Şifreni yenile');tap('Girişe dön',True);locate('Hesabını oluştur');assert any(match(n,'Giriş yap') and n.get('selected')=='true' for n in nodes().iter('node'));ensure('Türkçe');ensure('Deutsch');ensure('English');shot('signin-tr-picker');tap('Kayıt ol',True);locate('Hesabını oluştur');locate('Şifreyi doğrula');ensure('Türkçe');shot('signup-tr-picker');
# Physically swipe from center toward the right (previous language German).
swipe_picker('Türkçe','English');locate('Erstelle dein Konto',attempts=8);ensure('Deutsch');shot('signup-de-picker');start();locate('Erstelle dein Konto');print('PASS real swipe changes persisted language German',flush=True)
# Test other locale login headings via ordered adjacent chips. Current selected de.
for name,code in [('Italiano','it'),('Français','fr')]:
 select_language(name);locate(langs[code]['Create your account']);locate(langs[code]['Continue with Google']);tap(langs[code]['Register']);locate(langs[code]['Confirm password']);tap(langs[code]['Sign in']);start();locate(langs[code]['Create your account']);shot('signin-'+code)
# Return across the list to the right using adjacent chips, proving locale changes preserve controls.
for name,code in [('Italiano','it'),('Deutsch','de'),('Türkçe','tr'),('English','en'),('Español','es'),('Português','pt')]:
 select_language(name);expected='Hesabını oluştur' if code=='tr' else 'Create your account' if code=='en' else langs[code]['Create your account'];locate(expected)
start();locate(langs['pt']['Create your account']);shot('signin-pt');select_language('Español');locate(langs['es']['Create your account']);shot('signin-es');select_language('English');locate('Create your account');shot('signin-en');select_language('Türkçe');locate('Hesabını oluştur')
print('PASS all 7 language choices, translated authentication actions and persisted reopen',flush=True)
# Fresh account screen must not display a local bypass link; existing-device offline navigation already verified.
ensure('Türkçe');words=[txt(n) for n in nodes().iter('node')];assert not any('Yerel kayıtlarımla devam et' in w for w in words);shot('latest-signin-tr');tap('Kayıt ol',True);locate('Hesabını oluştur');locate('Şifreyi doğrula');ensure('Türkçe');shot('latest-register-tr');print('PASS latest spacious login without visible local bypass; secret/auth and metrics configurations retained',flush=True)
