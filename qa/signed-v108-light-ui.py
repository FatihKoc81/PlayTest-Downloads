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
shell('cmd','connectivity','airplane-mode','enable');shell('svc','wifi','disable');shell('svc','data','disable')
shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher');shell('wm','size','1080x2400');shell('wm','density','420')
adb('install','old.apk');start()
expect('Başlamadan önce');tap('18 yaşındayım veya daha büyüğüm — devam et');tap('Kontrol listesini aç');tap('Açılış ve kapanış durumunu işaretle');tap('Başarılı');tap('‹ Günlük ana sayfası');tap('Uygulamalarımız');tap('Kişisel günlüğü aç · ARENA');tap('Kontrol listesini aç');tap('Ekran düzeni durumunu işaretle');tap('Başarısız');tap('‹ Günlük ana sayfası')
old=info();assert old[2]=='7',old
adb('install','-r','v107.apk');previous=info();assert old[:2]==previous[:2] and previous[2]=='8',(old,previous)
adb('install','-r','downloads/Test-Pro-Plus-Test-1.0.8.apk');new=info();assert previous[:2]==new[:2] and new[2]=='9',(previous,new)
start();expect('Merhaba!');shot('01-native-home-tr')
tap('Keşfet');expect('Uygulamaları keşfet');expect('8 uygulama');shot('02-native-discover-tr')
tap('Uygulama ara');shell('input','text','ARENA');time.sleep(.6);expect('1 uygulama');shot('03-native-search-tr');tap('Uygulama detayı · ARENA');expect('Uygulama detayı');shot('04-native-app-detail-tr')
tap('Kişisel günlüğü aç · ARENA');expect('Test günlüğün');shot('05-native-journal-arena-tr')
tap('Testler');expect('Testlerim');shot('06-native-tests-tr');tap('Kontrol listesini aç');expect('Başarısız');tap('‹ Günlük ana sayfası');tap('Geçmiş');expect('Henüz geçmiş test kaydı yok');tap('Devam eden')
tap('Profil');expect('Güncellemeleri Denetle');shot('07-native-profile-tr');tap('Güncellemeleri Denetle');time.sleep(12);expect('Güncelleme denetlenemedi');tap('TAMAM')
tap('Dil / Language');tap('English');expect('Hello!');tap('Discover');expect('Discover apps');shot('08-native-discover-en');tap('Profile');tap('Language / Dil');tap('Türkçe');expect('Merhaba!')
start();expect('Merhaba!');tap('Testler');None
# Restart begins with General; old actual general progress must survive.
tap('Kontrol listesini aç');expect('Başarılı');tap('‹ Günlük ana sayfası')
tap('Keşfet');tap('Uygulama ara');shell('input','text','Test%sPro+');time.sleep(.6);tap('Uygulama detayı · Test Pro+');expect('Uygulama detayı');shot('09-native-self-detail-tr');tap('Resmî test sayfasını aç · Test Pro+');time.sleep(1);shot('10-native-external-play');shell('input','keyevent','4')
print('PASS exact signed upgrade, same UID/firstInstallTime; approved five tabs, search, app detail, old general and ARENA records, actual settings error, bilingual and preserved original Test link')
shell('pm','clear',P);start();expect('Başlamadan önce');shot('11-native-fresh-admission-tr');print('PASS Turkish-only first entry')
