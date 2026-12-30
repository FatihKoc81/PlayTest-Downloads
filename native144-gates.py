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
# Genuine fixture observations already earned 20; observe Back and force-stop/relaunch independently.
def record(scenario,expected,actual):
 home();tap('Görevler ve QA kayıtları',True);tap('Gerçek QA görevi kaydet',True)
 fill('Test senaryosu ve adımlar',scenario.replace(' ','%s'));fill('Beklenen sonuç',expected.replace(' ','%s'));fill('Gözlenen gerçek sonuç',actual.replace(' ','%s'))
 tap('Bu testi gerçekten yaptım ve gözlemledim.',True);tap('Kaydet • 20 Nova',True);locate('QA Paketleri')
def open_fixture():
 sh('am','start','-W','-n','com.fatihkoc.arena.mobile/.Fixture');locate('QA target fixture')
home();open_fixture();sh('input','keyevent','4');locate('Uygulamanı ekle');record('Return from fixture using system Back','Previous Test Pro home resumes','Back returned to the Test Pro home screen')
home();sh('am','force-stop','com.fatihkoc.arena.mobile');open_fixture();record('Relaunch fixture after force stop','Fixture Activity draws its label','Fixture label reappeared after force stop and launch')
longname='International Application Experience Verification'
home();tap('Uygulamanı ekle');locate('Kalan Nova: 60');fill('Uygulamanın adı',longname.replace(' ','%s'));fill('Paket adı veya Play bağlantısı','com.example.privateqa.fixture');fill('Ortağın neyi test etsin?','Open%sthe%ssettings%sscreen%sand%scheck%snavigation.')
tap('Ana sayfaya ekle · 60 Nova',True);locate('60 Nova harcansın mı?');shot('nova-confirm-rounded-360dp');tap('Vazgeç');tap('Ana sayfaya ekle · 60 Nova',True);tap('Onayla');home()
def bounds(n):return list(map(int,re.findall(r"\d+",n.get("bounds",""))))
def custom(density,shotname):
 locate(longname,True)
 for _ in range(7):
  tree=nodes(); candidates=[]
  for n in tree.iter('node'):
   ns=list(n.iter('node'))
   if any(q.get('text')==longname for q in ns) and any(q.get('text')=='com.example.privateqa.fixture' for q in ns) and any(match(q,'Test et') for q in ns):candidates.append((len(ns),n))
  if candidates:
   c=min(candidates,key=lambda x:x[0])[1];b=bounds(c)
   if b[1]>460 and b[3]<2140 and b[3]>b[1]:
    for q in c.iter('node'):
     if q.get('text') in (longname,'com.example.privateqa.fixture') or match(q,'Test et'):
      z=bounds(q);assert z[3]>z[1] and z[1]>=b[1] and z[3]<=b[3]
    shot(shotname);return
  sh('input','swipe','540','1780','540','1260','450');time.sleep(.3)
 raise AssertionError('Long custom card not fully visible')
custom(480,'long-custom-name-360dp');sh('settings','put','system','font_scale','1.3');display(540);home();custom(540,'long-custom-name-320dp-large-font');sh('settings','put','system','font_scale','1.0');display(480)
home();tap('Uygulamanı ekle');locate('Kalan Nova: 0');tap('Vazgeç',True);print('PASS long custom listing bounds and Test action at default and narrow/accessibility font, exact 60 debit and cancel regression',flush=True)

# Group local UI and its real signed roster eligibility guard (model covers 14/15 and insufficient100).
home();tap('Ekipler');tap('＋  Grup oluştur',True)
tree=nodes()
if any(match(n,'QA ekip kuralları') for n in tree.iter('node')):tap('Kabul et')
locate('Grup kur');fill('Grup adı','Nova%sQA%sFixture');fill('Takma adın','Local%sTester')
tap('Listemden seç',True);tap('ARENA')
fill('Örn. profil fotoğrafını değiştirip kaydet.','Check%ssettings%snavigation%sand%srecord%sactual%sresult.')
tap('Takma adım, uygulamam ve görevim ekiple paylaşılsın.',True);tap('Oluştur ve davet et',True);locate('Dosya hazır');tap('Kapat');locate('0 / 15 onaylı farklı uygulama testi',True)
tap('Gruba ekle · 100 Nova',True);locate('15 gerçek onaylı test kaldı; 16 kişilik imzalı ekip listesi gerekli. Nova harcanmadı.')
shot('nova-group-gate-360dp');tap('Tamam');locate('0 / 15 onaylı farklı uygulama testi',True)
home();tap('Uygulamanı ekle');locate('Kalan Nova: 0');print('PASS group warning actual free local roster, 15-test gate and unchanged Nova',flush=True)
