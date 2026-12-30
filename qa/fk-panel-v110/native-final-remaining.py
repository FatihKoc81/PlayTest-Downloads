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

def click_match(v,kind):
    # Select precisely the visible button or bottom-nav content description, not duplicate header text.
    for _ in range(8):
        root=dump()
        found=[]
        for n in root.iter('node'):
            if n.get('clickable')!='true':continue
            if kind=='filter' and n.get('class')=='android.widget.Button' and (n.get('text') or '').casefold()==v.casefold():found.append(n)
            if kind=='nav' and n.get('content-desc')==v and n.get('class')!='android.widget.Button':found.append(n)
        if len(found)==1:
            x,y,z,w=map(int,re.findall(r'\d+',found[0].get('bounds')))
            shell('input','tap',str((x+z)//2),str((y+w)//2));time.sleep(.6);return
        if kind=='filter':shell('input','swipe','540','450','540','1920','350')
        time.sleep(.4)
    raise AssertionError('Unambiguous '+kind+' not found: '+v)
def nav(v):click_match(v,'nav')
def filter_button(v):click_match(v,'filter')
shell('cmd','connectivity','airplane-mode','enable');shell('svc','wifi','disable');shell('svc','data','disable')
shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher')
shell('wm','size','1080x2400');shell('wm','density','400')
print(shell('locksettings','set-pin','1234'),flush=True);time.sleep(3);shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard')
adb('install','fixture.apk')
adb('install','downloads/FK-Play-Panel-Test-1.1.0.apk');start();auth()
expect('ÇEVRİMDIŞI · SON YEREL KAYIT');expect('Son veri: —')
assert not visible('Bağlantı ekle') and not visible('Canlı ölçüm sunucusu')
open_fixture('valid');expect('Test raporu · gerçek veri değil');tap('KAYDET')
expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');expect('2/8 veri kaydı')
expect_under('Anlık bağlı','—');expect_under('Etkin kullanıcı','0');expect_under('İlk edinim','7');shot('09-final-dashboard-432dp')
nav('Uygulamalar');expect('8 kayıt');filter_button('Oyunlar');expect('5 kayıt')
expect('ARENA ayrıntı');filter_button('Uygulamalar');expect('3 kayıt');expect('APEX ayrıntı');shot('10-final-applications-filter-432dp')
filter_button('Tümü');expect('8 kayıt');assert not visible('Bağlantı ekle') and not visible('Canlı ölçüm sunucusu')
nav('Özet');expect('2/8 veri kaydı')
start();auth();expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');expect('2/8 veri kaydı')
open_fixture('invalid');expect('Geçersiz rapor');tap('TAMAM');expect('2/8 veri kaydı')
nav('Ayarlar');expect('Sahip gizliliği');shot('11-final-settings-432dp');expect('Canlı ölçüm sunucusu');shot('12-final-bottom-connection-432dp')
tap('Kilitle');expect('KİLİTLİ · ÖZEL SAHİP VERİSİ');expect('Son veri: —');shot('13-final-locked-432dp')
tap('Kilidi aç');auth();expect('2/8 veri kaydı');expect_under('İlk edinim','7')
print('PASS exact final native 432dp, separate filter selectors, no top connection card, historical fixture persistence, invalid file refusal and true device credential relock')
