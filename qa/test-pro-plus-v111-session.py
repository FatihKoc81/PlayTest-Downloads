#!/usr/bin/env python3
import subprocess as sp, xml.etree.ElementTree as ET, re,time,pathlib,sys
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('signed-native');D.mkdir(exist_ok=True)
def adb(*args):return sp.check_output(['adb',*args],timeout=40)
def shell(*args):return adb('shell',*args).decode(errors='replace')
def dump():
 for _ in range(5):
  try:
   shell('uiautomator','dump','/sdcard/window.xml');return ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
  except Exception:time.sleep(1)
 raise RuntimeError('Cannot inspect device screen')
def locate(value,scroll=True):
 for direction in ([False,True,False] if scroll else [False]):
  for step in range(7 if scroll else 2):
   root=dump()
   for n in root.iter('node'):
    if value in (n.get('text'),n.get('content-desc')):return n
   # Dismiss only known Android tutorial/launcher pop-up, never app errors.
   if any('Pixel Launcher isn' in (n.get('text') or '') for n in root.iter('node')):
    for n in root.iter('node'):
     if n.get('text')=='Close app':
      x,y,z,w=map(int,re.findall(r'\d+',n.get('bounds')));shell('input','tap',str((x+z)//2),str((y+w)//2));shell('am','start','-W','-n',A);time.sleep(.8)
   if scroll:shell('input','swipe','540','1890' if direction else '420','540','420' if direction else '1890','380')
   time.sleep(.3)
 raise AssertionError('Missing '+value+': '+str([n.get('text') or n.get('content-desc') for n in root.iter('node') if n.get('text') or n.get('content-desc')]))
def tap(v,scroll=True):
 n=locate(v,scroll);assert n.get('enabled')=='true',v
 x,y,z,w=map(int,re.findall(r'\d+',n.get('bounds')));shell('input','tap',str((x+z)//2),str((y+w)//2));time.sleep(.5)
def expect(v,scroll=True):locate(v,scroll)
def shot(n):
 if n not in ('03-native-search-tr','10-native-external-play'):
  time.sleep(.6); assert not any('inputmethod' in n.get('package','') for n in dump().iter('node')), 'Keyboard still visible on '+n
 (D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def start():shell('am','force-stop',P);shell('am','start','-W','-n',A);time.sleep(1.5)
def info():
 d=shell('dumpsys','package',P)
 return tuple(re.search(k,d).group(1) for k in (r'(?:userId|appId)=(\d+)',r'firstInstallTime=([^\r\n]+)',r'versionCode=(\d+)'))


import pathlib,base64
def edit(hint,value):
 for z in range(8):
  for n in dump().iter('node'):
   if n.get('class')=='android.widget.EditText' and hint in (n.get('text'),n.get('content-desc'),n.get('hint')):
    x,y,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')));shell('input','tap',str((x+x2)//2),str((y+y2)//2));shell('input','text',value.replace(' ','%s'));shell('input','keyevent','4');time.sleep(.6);return
  shell('input','swipe','540','1870','540','500','400')
 raise AssertionError('Missing field '+hint)
def visible(v):return any(v in (n.get('text'),n.get('content-desc')) for n in dump().iter('node'))
def pick_image(filename):
 tap('İsteğe bağlı görsel seç');tap('GÖRSEL SEÇ');time.sleep(2)
 for _ in range(5):
  root=dump();nodes=list(root.iter('node'));print('photo picker',[(n.get('text'),n.get('content-desc'),n.get('class'),n.get('bounds')) for n in nodes if n.get('text') or n.get('content-desc')][:25],flush=True)
  for n in nodes:
   title=n.get('text','')+' '+n.get('content-desc','')
   if filename in title or 'Photo taken' in title or 'Image taken' in title or ('Photo' in title and n.get('clickable')=='true' and n.get('class')=='android.widget.ImageView'):
    x,y,z,w=map(int,re.findall(r'\d+',n.get('bounds')));shell('input','tap',str((x+z)//2),str((y+w)//2));time.sleep(1.3);break
  if visible('Seçtiğin yerel görsel kanıt'):return
  for label in ['Add','ADD','Done','DONE','Select','SELECT']:
   if visible(label):tap(label,False);time.sleep(.8);break
  if visible('Seçtiğin yerel görsel kanıt'):return
  time.sleep(1)
 raise AssertionError('Actual photo picker did not return fixture image')
shell('cmd','connectivity','airplane-mode','enable');shell('svc','wifi','disable');shell('svc','data','disable')
shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher');shell('wm','size','1080x2400');shell('wm','density','420')
adb('install','old.apk');start();expect('Başlamadan önce');tap('18 yaşındayım veya daha büyüğüm — devam et');tap('Testler');tap('Kontrol listesini aç');tap('Açılış ve kapanış durumunu işaretle');tap('Başarılı');tap('‹ Günlük ana sayfası')
old=info();assert old[2]=='10';adb('install','-r','downloads/Test-Pro-Plus-Test-1.1.1.apk');new=info();assert old[:2]==new[:2] and new[2]=='12',(old,new)
start();expect('Merhaba!');tap('Testler');tap('Kontrol listesini aç');expect('Başarılı');tap('‹ Günlük ana sayfası');tap('Ana Sayfa');tap('Hızlı QA oturumu');expect('Hızlı QA oturumu')
edit('Test senaryosu ve adımlar','Check native fixture screen flow');edit('Beklenen sonuç','Expected fixture page display');tap('Oturumu hazırla');expect('Aktif QA oturumu');shot('01-prepared-session')
# No installation points, missing app only offers explicit official Play path.
tap('Testi başlat');expect('Uygulama yüklü değil');tap('VAZGEÇ');expect('Aktif QA oturumu')
# This disposable fixture app has the exact catalog package and a prominent fixture-only label.
adb('install','fixture.apk');edit('Gözlenen gerçek sonuç','Draft detail before external launch');tap('Testi başlat');expect('QA FIXTURE ONLY');shot('02-external-fixture');shell('input','keyevent','4');time.sleep(1);expect('Aktif QA oturumu');expect('Draft detail before external launch');shot('03-return-persist')
start();expect('Aktif QA oturumu');expect('Draft detail before external launch')
# User-selected local image only; disposable installed QA fixture added one synthetic image to MediaStore.
pick_image('QA-Fixture-Evidence.png');expect('Seçtiğin yerel görsel kanıt');shot('04-local-image')
tap('Bu senaryoyu gerçekten test ettim; sonucu kendim gözlemledim.');tap('Gerçek sonucu kaydet • 20 QA puanı');expect('QA oturum geçmişi');expect('Yerel görsel kanıt mevcut');shot('05-completed-session')
tap('‹ QA Paketleri');expect('20 QA puanı');tap('‹ Ana Sayfa');tap('Keşfet');expect('8 uygulama');tap('Profil');expect('Güncellemeleri Denetle')
print('PASS exact signed upgrade, existing journal, scoped installed native fixture launch and missing app path, draft persisted on return/restart, actual image picker local evidence, substantive QA result and 20 informational points (no launch reward), eight apps')
