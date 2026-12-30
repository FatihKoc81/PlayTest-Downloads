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
sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
screen_size(480)
adb('install','old.apk');start();tap('18 yaşındayım veya daha büyüğüm — devam et')
tap('Testler');tap('Kontrol listesini aç');tap('Açılış ve kapanış durumunu işaretle');tap('Başarılı')
old=info();assert old[2]=='14',old
adb('install','-r',os.environ['CATALOG_APK'])
new=info();assert old[:2]==new[:2] and new[2]=='18',(old,new)
home();tap('Günlük',False);tap('Testlerim');tap('Kontrol listesini aç');locate('Başarılı')
print('PASS stable 1.2.1 -> 1.3.5 same UID/install time and journal persisted',flush=True)
home()
for density in (480,400):
 screen_size(density);home()
 # eight individual cards on home, at each viewport
 wanted={'Uygulama ayrıntıları · '+n for n in NAMES};seen=set()
 for i in range(13):
  seen|={n.get('content-desc','') for n in dump().iter('node')}
  if wanted<=seen:break
  sh('input','swipe','540','1550','540','1100','650');time.sleep(.25)
 assert wanted<=seen,wanted-seen
 home();shot('home-'+str(density));expect_group();shot('group-'+str(density))
print('PASS all eight home and FK group routes at 360 / 432dp',flush=True)
home();tap('Hızlı QA oturumu');locate('Oturumu hazırla');shot('quick-qa')
home();tap('Ekipler',False);tap('Teke tek');locate('QA ekip kuralları');tap('Kabul et');locate('Teke tek test');shot('one-to-one')
home();tap('Ekipler',False);tap('Puanlı test');locate('Rapor başına +20 puan');shot('points')
home();tap('Ekipler',False);tap('Grup kur');locate('Grup adı')
fill('Grup adı','Local% sQA'.replace('% s','%s'));fill('Takma adın','Tester');fill('Uygulamanın adı','Fixture');fill('com.ornek.uygulama','com.fixture.app');fill('Örn. profil fotoğrafını değiştirip kaydet.','Check%ssettings%sopening')
tap('Takma adım, uygulamam ve görevim ekiple paylaşılsın.');tap('Oluştur ve davet et');locate('Dosya hazır');shot('actual-group-invitation');print('PASS actual group created, invitation file-ready dialog',flush=True)
home();tap('Ekipler',False);locate('Local QA');shot('persisted-group')
print('PASS individual QA, duo, voluntary points, actual local group creation + restart',flush=True)
home();tap('Profil',False);locate('Yüklü sürüm: 1.3.5-test');shot('settings-version')
print('PASS Settings version and retained update entry',flush=True)
home();tap('Ekipler',False);tap('Davet veya dosya al')
fill('TPRO2.…','TPRO2.p.MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAmS7cmJtWOA5RDTznjKpOazT-dcHJtKjoDuPVlY_efMxqmdakiFKDAwXKgQ8M5RsCTCsBktOaOODlGCxlQRqYur9iu2cPB5aoKZGTQe7x9Jk32MeqroinAHvbZv9ugdzdyXNHnM8KUNP50CRoCRSTLKtKbGr_qLvymAphMNnXyc4A0-1p_ifg-OnhSvnIydHY5oGAr_d6e58iUtCLjwl6Cl2KJJuUYuNHyu1Y-ZOVzzSy5-xrpc80MIk2-GLueSWe5L7Qw-ynfFEC1hCIdC3SQXjeJRVJrgrhNv-Tbi31tdpD3lL_H7iPjhfHGx-1e63Au2PHlNuvr5k-JDz8oKtb6QIDAQAB.SIodC3VygxwXPkPjUJP6ax51ehrVrvfc1jzjEEJ_x9Mic1Ke5dI52DQUGnRgej1vOyKx1eYPf-PDzoYwUI_ULO69mbWZEs56_oD2FtFiCZSrmYHRrheG4iPiG9u7C53jDf6vWJwxeQdapM1IHTvHuUnyI2YWIEkYML2KRkLdTOq5AM0x0etRkCSOViDp3LhBMD8G5NfNWOFS3IOEfPVA67OArmnJVVuTKj0WoOtmX7tLJ-f7lZNR8TX88m-h70j3AKRvYMZMQehdwftW05bnKb5DGz_1gpjWDmx9ts3lVN0Dj-IslivHYRQ5EjimsJKvrQHx1jh3X41zFNLziSMSdg.eyJvd25lciI6eyJhcHAiOiJBcHAgc291cmNlIiwidGFzayI6IkNoZWNrIGEgZm9ybSBhbmQgaXRzIHN1Ym1pdCBidXR0b24iLCJuYW1lIjoiVXNlciBzb3VyY2UiLCJpZCI6ImtoSnFjMzZFa190dHNwQlo1eW5henRpUyIsInB1YiI6Ik1JSUJJakFOQmdrcWhraUc5dzBCQVFFRkFBT0NBUThBTUlJQkNnS0NBUUVBbVM3Y21KdFdPQTVSRFR6bmpLcE9helQtZGNISnRLam9EdVBWbFlfZWZNeHFtZGFraUZLREF3WEtnUThNNVJzQ1RDc0JrdE9hT09EbEdDeGxRUnFZdXI5aXUyY1BCNWFvS1pHVFFlN3g5SmszMk1lcXJvaW5BSHZiWnY5dWdkemR5WE5Ibk04S1VOUDUwQ1JvQ1JTVExLdEtiR3JfcUx2eW1BcGhNTm5YeWM0QTAtMXBfaWZnLU9uaFN2bkl5ZEhZNW9HQXJfZDZlNThpVXRDTGp3bDZDbDJLSkp1VVl1Tkh5dTFZLVpPVnp6U3k1LXhycGM4ME1JazItR0x1ZVNXZTVMN1F3LXluZkZFQzFoQ0lkQzNTUVhqZUpSVkpyZ3JoTnYtVGJpMzF0ZHBEM2xMX0g3aVBqaGZIR3gtMWU2M0F1MlBIbE51dnI1ay1KRHo4b0t0YjZRSURBUUFCIiwicGtnIjoiY29tLmdyb3VwLnNvdXJjZSIsInNpbmNlIjoyMDAwMH0sImNhcCI6Miwia2luZCI6Imludml0ZSIsImJvdW50eSI6ZmFsc2UsIm5hbWUiOiJTYWZldHkgZml4dHVyZSIsInVudGlsIjowLCJmcm9tIjoia2hKcWMzNkVrX3R0c3BCWjV5bmF6dGlTIiwidG8iOiJhbGwiLCJyb29tIjoib290WGRHUzJIb19oTXJiX05RQ0JaRVVxIn0');tap('Kodu aç');locate('Ekibe katıl')
tap('Engelle / kötüye kullanımı bildir');tap('Kötüye kullanımı bildir');tap('Taciz veya tehdit');locate('Yerel bildirim kaydedildi');shot('local-report-confirmation');sh('input','keyevent','4');time.sleep(.4);tap('Engelle / kötüye kullanımı bildir');tap('Kişiyi engelle');tap('Engelle');shot('blocked-peer')
home();tap('Ekipler',False);tap('Davet veya dosya al');fill('TPRO2.…','TPRO2.p.MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAmS7cmJtWOA5RDTznjKpOazT-dcHJtKjoDuPVlY_efMxqmdakiFKDAwXKgQ8M5RsCTCsBktOaOODlGCxlQRqYur9iu2cPB5aoKZGTQe7x9Jk32MeqroinAHvbZv9ugdzdyXNHnM8KUNP50CRoCRSTLKtKbGr_qLvymAphMNnXyc4A0-1p_ifg-OnhSvnIydHY5oGAr_d6e58iUtCLjwl6Cl2KJJuUYuNHyu1Y-ZOVzzSy5-xrpc80MIk2-GLueSWe5L7Qw-ynfFEC1hCIdC3SQXjeJRVJrgrhNv-Tbi31tdpD3lL_H7iPjhfHGx-1e63Au2PHlNuvr5k-JDz8oKtb6QIDAQAB.SIodC3VygxwXPkPjUJP6ax51ehrVrvfc1jzjEEJ_x9Mic1Ke5dI52DQUGnRgej1vOyKx1eYPf-PDzoYwUI_ULO69mbWZEs56_oD2FtFiCZSrmYHRrheG4iPiG9u7C53jDf6vWJwxeQdapM1IHTvHuUnyI2YWIEkYML2KRkLdTOq5AM0x0etRkCSOViDp3LhBMD8G5NfNWOFS3IOEfPVA67OArmnJVVuTKj0WoOtmX7tLJ-f7lZNR8TX88m-h70j3AKRvYMZMQehdwftW05bnKb5DGz_1gpjWDmx9ts3lVN0Dj-IslivHYRQ5EjimsJKvrQHx1jh3X41zFNLziSMSdg.eyJvd25lciI6eyJhcHAiOiJBcHAgc291cmNlIiwidGFzayI6IkNoZWNrIGEgZm9ybSBhbmQgaXRzIHN1Ym1pdCBidXR0b24iLCJuYW1lIjoiVXNlciBzb3VyY2UiLCJpZCI6ImtoSnFjMzZFa190dHNwQlo1eW5henRpUyIsInB1YiI6Ik1JSUJJakFOQmdrcWhraUc5dzBCQVFFRkFBT0NBUThBTUlJQkNnS0NBUUVBbVM3Y21KdFdPQTVSRFR6bmpLcE9helQtZGNISnRLam9EdVBWbFlfZWZNeHFtZGFraUZLREF3WEtnUThNNVJzQ1RDc0JrdE9hT09EbEdDeGxRUnFZdXI5aXUyY1BCNWFvS1pHVFFlN3g5SmszMk1lcXJvaW5BSHZiWnY5dWdkemR5WE5Ibk04S1VOUDUwQ1JvQ1JTVExLdEtiR3JfcUx2eW1BcGhNTm5YeWM0QTAtMXBfaWZnLU9uaFN2bkl5ZEhZNW9HQXJfZDZlNThpVXRDTGp3bDZDbDJLSkp1VVl1Tkh5dTFZLVpPVnp6U3k1LXhycGM4ME1JazItR0x1ZVNXZTVMN1F3LXluZkZFQzFoQ0lkQzNTUVhqZUpSVkpyZ3JoTnYtVGJpMzF0ZHBEM2xMX0g3aVBqaGZIR3gtMWU2M0F1MlBIbE51dnI1ay1KRHo4b0t0YjZRSURBUUFCIiwicGtnIjoiY29tLmdyb3VwLnNvdXJjZSIsInNpbmNlIjoyMDAwMH0sImNhcCI6Miwia2luZCI6Imludml0ZSIsImJvdW50eSI6ZmFsc2UsIm5hbWUiOiJTYWZldHkgZml4dHVyZSIsInVudGlsIjowLCJmcm9tIjoia2hKcWMzNkVrX3R0c3BCWjV5bmF6dGlTIiwidG8iOiJhbGwiLCJyb29tIjoib290WGRHUzJIb19oTXJiX05RQ0JaRVVxIn0');tap('Kodu aç');locate('Engellenen kişiden dosya reddedildi.');shot('blocked-reimport')
print('PASS native signed peer invitation, persistent block and repeat import rejected',flush=True)

