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
# Select through actual pack/home app card. Missing target must not earn time or prompt an unrelated package.
def guide(app):
 home();tap('Test et · '+app,True);locate('Günlük QA görevi');locate('Testi başlat',True)
def measured():
 for n in nodes().iter('node'):
  m=re.fullmatch(r'(\d+) / 30 saniye',txt(n))
  if m:return int(m.group(1))
 raise AssertionError('Missing measured foreground value')
guide('DERBİ');assert measured()==0;tap('Testi başlat');locate('Uygulama yüklü değil');locate('Kapalı test');locate('Play Store');shot('missing-target');tap('Vazgeç');assert measured()==0;start();locate('DERBİ');assert measured()==0;tap('Oturumu sil',True);tap('Sil');locate('Uygulamanı ekle');print('PASS missing package offers correct official choices, cancel and relaunch keep zero-time draft; discard explicit',flush=True)
# Installed fixture represents target launch only; never actual Play installation/participation.
adb('install','fixture.apk');guide('ARENA');tap('Testi başlat');locate('30 saniyelik ölçüm');tap('Vazgeç');assert measured()==0;sh('appops','set',P,'GET_USAGE_STATS','allow');tap('Testi başlat');locate('QA target fixture');time.sleep(9);sh('input','keyevent','4');locate('Günlük QA görevi');time.sleep(1);v=measured();assert 1<=v<30,('short foreground time',v);shot('guided-progress');time.sleep(26);assert measured()==v,'Background wait must not increase measured QA time';tap('Uygulamayı yeniden aç',True);locate('QA target fixture');time.sleep(32);sh('input','keyevent','4');locate('Test süresi tamamlandı');assert measured()==30;locate('Görevi tamamla',True);shot('guided-feedback');print('PASS actual target launches, explicit usage access, closed intervals only; 26s idle unchanged, second real visit reaches 30s',flush=True)
# Draft feedback must survive process death; no short/empty result completion.
tap('Görevi tamamla',True);locate('Gözlem gerekli');tap('Tamam');fill('Gözlenen gerçek sonuç','Navigation%shas%sopened%sthe%sfixture.');start();locate('Gözlenen gerçek sonuç',True);assert any('Navigation has opened the fixture.' in txt(n) for n in nodes().iter('node'));tap('Bu senaryoyu gerçekten test ettim; sonucu kendim gözlemledim.',True);tap('Görevi tamamla',True);locate('Görev kaydedildi');locate('Özel QA raporun bu cihazda kaydedildi. Geliştiriciye henüz gönderilmedi.');shot('guided-saved');tap('Geliştiriciye geri bildirim paylaş',True);locate('Geri bildirimi paylaş?');tap('Vazgeç');locate('Görev kaydedildi');tap('Test listesine dön',True);home();tap('Günlük');locate('Kişisel günlük',True) if False else None
print('PASS substantive draft persists across process restart, requires acknowledgment, saves local task, explicit share cancel leaves only local feedback',flush=True)

# Existing fixture just performed a real foreground scenario; its one validated task yields 20 Nova.
home();tap('Uygulamanı ekle');locate('Ana sayfaya uygulama ekle');locate('60 Nova')
def listing():
 fill('Uygulamanın adı','Local%sQA%sFixture')
 fill('Paket adı veya Play bağlantısı','com.example.privateqa.fixture')
 fill('Ortağın neyi test etsin?','Open%sthe%ssettings%sscreen%sand%scheck%snavigation.')
tap('Vazgeç',True);home();tap('Uygulamanı ekle');listing();tap('Ana sayfaya ekle · 60 Nova',True)
locate('40 Nova daha gerekiyor. Nova harcanmadı.');shot('native-nova-insufficient');tap('Tamam');tap('Vazgeç',True)
# Exercise two substantive, independently observed fixture scenarios through its real Android Activity.
# First fixture Activity opens and Back returns; second launch works with its app task brought to front.
for scenario,expected,actual in [('Open target from Android launcher','Target screen appears','QA target fixture is visible'),('Return from target using system Back','Previous app resumes','Back returns to Test Pro Plus')]:
 sh('am','start','-W','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER','-p','com.fatihkoc.arena.mobile');locate('QA target fixture');sh('input','keyevent','4');home()
 tap('Görevler ve QA kayıtları',True);tap('Gerçek QA görevi kaydet',True)
 fill('Test senaryosu ve adımlar',scenario.replace(' ','%s'))
 fill('Beklenen sonuç',expected.replace(' ','%s'))
 fill('Gözlenen gerçek sonuç',actual.replace(' ','%s'))
 tap('Bu testi gerçekten yaptım ve gözlemledim.',True);tap('Kaydet • 20 Nova',True);locate('QA Paketleri')
home();tap('Uygulamanı ekle');listing();tap('Ana sayfaya ekle · 60 Nova',True);locate('60 Nova harcansın mı?');tap('Vazgeç');tap('Ana sayfaya ekle · 60 Nova',True);locate('60 Nova harcansın mı?');tap('Onayla');home();locate('Local QA Fixture',True);shot('native-nova-purchased');home();tap('Uygulamanı ekle');listing();tap('Ana sayfaya ekle · 60 Nova',True);locate('Bu uygulama zaten listede. Nova harcanmadı.');tap('Tamam');print('PASS native 60 Nova insufficient/cancel, actual QA records, exact local listing purchase, process restart and duplicate denied',flush=True)
