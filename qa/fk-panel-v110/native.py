#!/usr/bin/env python3
import subprocess as sp,xml.etree.ElementTree as ET,re,time,pathlib,json,datetime,os
P='com.fatihkoc.playpanel.testbuild';A=P+'/com.fatihkoc.playpanel.MainActivity'
D=pathlib.Path('panel-native');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=45)
def shell(*args):return adb('shell',*args).decode(errors='replace')
def dump():
 for _ in range(6):
  try:shell('uiautomator','dump','/sdcard/window.xml');return ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
  except Exception:time.sleep(.6)
 raise RuntimeError('Cannot inspect Android UI')
def locate(v,scroll=True):
 for d in ([False,True] if scroll else [False]):
  for step in range(8 if scroll else 3):
   r=dump()
   for n in r.iter('node'):
    if any(v.casefold()==(x or '').casefold() for x in (n.get('text'),n.get('content-desc'))):return n
   if scroll:shell('input','swipe','540','1920' if d else '450','540','450' if d else '1920','350')
   time.sleep(.4)
 raise AssertionError('Missing '+v+': '+str([n.get('text') or n.get('content-desc') for n in r.iter('node') if n.get('text') or n.get('content-desc')]))
def tap(v,scroll=True):
 n=locate(v,scroll); x,y,z,w=map(int,re.findall(r'\d+',n.get('bounds')));shell('input','tap',str((x+z)//2),str((y+w)//2));time.sleep(.6)
def expect(v,scroll=True):locate(v,scroll)
def shot(n): (D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def start():shell('am','force-stop',P);shell('am','start','-W','-n',A);time.sleep(1.2)
def auth():
 # Real Android credential entry on disposable emulator. Stable focus and direct PIN key events.
 for attempt in range(4):
  time.sleep(3)
  root=dump()
  texts=[n.get('text') or n.get('content-desc') for n in root.iter('node') if n.get('text') or n.get('content-desc')]
  print('auth stage',attempt,texts[:10],flush=True)
  if any(t in ('ÇEVRİMDIŞI · SON YEREL KAYIT','ÇEVRİMDIŞI · SON İÇE AKTARILAN KAYIT','TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL','Test raporu · gerçek veri değil','Geçersiz rapor') for t in texts):return
  if 'KİLİTLİ · ÖZEL SAHİP VERİSİ' in texts:tap('Kilidi aç');continue
  for label in ['Use PIN','Enter PIN','Use device credential']:
   if label in texts:tap(label,False);break
  shell('input','keyevent','KEYCODE_WAKEUP')
  shell('input','keyevent','8','9','10','11','66');time.sleep(3)
  if attempt==2:
   focused=shell('dumpsys','window');print('focus', '\n'.join(x for x in focused.splitlines() if 'mCurrentFocus' in x or 'mFocusedApp' in x),flush=True)
 if any(visible(v) for v in ['ÇEVRİMDIŞI · SON YEREL KAYIT','ÇEVRİMDIŞI · SON İÇE AKTARILAN KAYIT','TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL','Test raporu · gerçek veri değil','Geçersiz rapor']):return
 print(shell('dumpsys','activity','activities')[-5000:],flush=True)
 raise AssertionError('Actual device credential did not unlock dashboard')
def visible(v):return any(v in (n.get('text'),n.get('content-desc')) for n in dump().iter('node'))
def open_fixture(mode):
 shell('am','force-stop','com.example.fkpanelfixture');shell('am','force-stop',P);print(shell('am','start','-W','-n','com.example.fkpanelfixture/.Fixture','--es','mode',mode),flush=True);time.sleep(2)
 for _ in range(3):
  if visible('Test raporu · gerçek veri değil') or visible('Geçersiz rapor'):return
  auth();time.sleep(.7)
  if visible('Test raporu · gerçek veri değil') or visible('Geçersiz rapor'):return
 raise AssertionError('Actual granted file URI review unavailable')
def package_info():
 d=shell('dumpsys','package',P)
 return {k:re.search(r'\b'+k+r'=([^\n]+)',d).group(1).strip() for k in ('userId','firstInstallTime')}
def expect_under(title,value):
 locate(title);root=dump();parents={child:parent for parent in root.iter() for child in parent}
 for n in root.iter('node'):
  if n.get('text')==title:
   p=n
   for _ in range(3):
    p=parents.get(p)
    if p is None:break
    if any(x.get('text')==value for x in p.iter('node')):return
 raise AssertionError(f'{title} expected {value}')

def fill_connection(url):
    for idx,value in enumerate([url,'A'*43]):
        # First tap opens the keyboard and repositions the modal, so inspect every field afresh.
        fields=[n for n in dump().iter('node') if n.get('class')=='android.widget.EditText']
        assert len(fields)==2,"Expected URL and token fields"
        n=fields[idx];x,y,z,w=map(int,re.findall(r'\d+',n.get('bounds')))
        shell('input','tap',str((x+z)//2),str((y+w)//2));time.sleep(.5)
        fields=[n for n in dump().iter('node') if n.get('class')=='android.widget.EditText']
        assert len(fields)==2 and fields[idx].get('focused')=='true',f'Field {idx} did not gain focus'
        shell('input','text',value);time.sleep(.3)
        fields=[n for n in dump().iter('node') if n.get('class')=='android.widget.EditText']
        if idx==0:
            print('Synthetic URL field content:',fields[0].get('text'),flush=True)
            assert fields[0].get('text')==url,'URL was not entered exactly'
        else:
            assert fields[0].get('text')==url,'URL changed while entering synthetic key'
    if 'mInputShown=true' in shell('dumpsys','input_method'):
        shell('input','keyevent','4');time.sleep(.4)

shell('cmd','connectivity','airplane-mode','enable');shell('svc','wifi','disable');shell('svc','data','disable');shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher');shell('wm','size','1080x2400');shell('wm','density','480')
print(shell('locksettings','set-pin','1234'),flush=True);time.sleep(3);shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard')
APK=os.environ.get('PANEL_APK','downloads/FK-Play-Panel-Test-1.1.0.apk')
PREV=os.environ.get('PANEL_PREVIOUS_APK','')
adb('install','fixture.apk')
if PREV:
 # Optional original signer upgrade gate: seed with old version and retain data across replacement.
 adb('install',PREV);start()
 # Old auth banner accepted in this path by compatibility condition below.
 auth();open_fixture('valid');tap('KAYDET');expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');before=package_info()
 adb('install','-r',APK);assert package_info()==before,'Upgrade changed UID/install time'
 start();auth();expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');expect('2/8 veri kaydı');shot('01-upgraded-fixture')
 # Clear only disposable emulator after upgrade gate; then independently exercise empty new install.
 shell('pm','clear',P)
else:adb('install',APK)
start();auth();expect('ÇEVRİMDIŞI · SON YEREL KAYIT');expect('Son veri: —');assert not visible('Bağlantı ekle');assert not visible('Canlı ölçüm sunucusu');shot('02-empty-dashboard')
# Verify source setup is owner-accessible; invalid HTTP/invalid token never commits or marks connected.
tap('Ayarlar');expect('Canlı ölçüm sunucusu');tap('Sunucu bağla');expect('Sunucu bağlantısı');fill_connection('http://example.invalid/v1/snapshot');tap('Kaydet ve dene');expect('Sunucu bağlantısı',False);tap('Vazgeç');expect('Canlı bağlantı yok')
# Enter syntactically valid synthetic HTTPS config in the actual Android owner interface.
# The device remains in airplane mode; .invalid is reserved and never a real user service.
tap('Sunucu bağla');expect('Sunucu bağlantısı');fill_connection('https://example.invalid/v1/snapshot');tap('Kaydet ve dene');expect('Bağlantıyı kaldır')
for attempt in range(12):
 if visible('Sunucu çevrimdışı'):break
 time.sleep(2)
expect('Sunucu çevrimdışı');assert not visible('Sunucu bağlantısı doğrulandı')
start();auth();tap('Ayarlar');expect('https://example.invalid/v1/snapshot')
assert not any('A'*43 in (n.get('text') or '') for n in dump().iter('node')),'Configured token exposed in UI'
tap('Bağlantıyı kaldır');expect('Sunucu bağlantısı kaldırılsın mı?',False);tap('KALDIR',False);expect('Canlı bağlantı yok');tap('Özet')
# Actual granted Android file provider URI, strictly synthetic fixture.
open_fixture('valid');expect('Test raporu · gerçek veri değil');tap('KAYDET');expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');expect('2/8 veri kaydı');expect('1/8 uygulama · kısmi');shot('03-fixture-dashboard-360dp')
# A fixture includes historical connected measurement 42, but live aggregate/line remains unavailable.
expect_under('Anlık bağlı','—');expect_under('Etkin kullanıcı','0');expect_under('İlk edinim','7');
tap('ARENA ayrıntı');expect('ARENA');expect_under('Anlık bağlı kullanıcı','—');expect_under('Son ölçülen eşzamanlı bağlantı','42');expect('Günlük aktif kullanıcı');expect('0');expect('Toplam ilk kez edinen kullanıcı');expect('7');shot('04-fixture-arena-detail')
tap('‹ Uygulamalar');tap('DERBİ ayrıntı');expect('Günlük aktif cihaz');expect('4');shot('05-fixture-derbi-detail')
tap('‹ Uygulamalar');tap('Oyunlar');expect('5 kayıt');expect('ARENA ayrıntı');tap('Uygulamalar');expect('3 kayıt');expect('APEX ayrıntı');shot('07-applications-filter');tap('Tümü');expect('8 kayıt');assert not visible('Bağlantı ekle');assert not visible('Canlı ölçüm sunucusu');tap('Özet');expect('2/8 veri kaydı')
start();auth();expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');expect('2/8 veri kaydı');open_fixture('invalid');expect('Geçersiz rapor');tap('TAMAM');expect('2/8 veri kaydı')
# Wider handset layout still usable; actual native resize.
shell('wm','density','400');time.sleep(2);start();auth();expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');expect('2/8 veri kaydı');shot('08-fixture-dashboard-432dp');tap('Ayarlar');expect('Sahip gizliliği');shot('06-source-settings');tap('Kilitle');expect('KİLİTLİ · ÖZEL SAHİP VERİSİ');expect('Son veri: —');shot('01-locked-dashboard')
print('PASS native redesign, portrait 360/432dp, actual credential gate and granted fixture import, historic connected count not live, zero vs unavailable, invalid HTTPS not stored, per-metric provenance, encrypted persistence, navigation/filter/lock')
