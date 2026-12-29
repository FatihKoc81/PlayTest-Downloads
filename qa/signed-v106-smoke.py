#!/usr/bin/env python3
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib
P='com.fatihkoc.testersqajournal.testbuild'
A=P+'/com.fatihkoc.testersqajournal.MainActivity'
D=pathlib.Path('signed-native');D.mkdir(exist_ok=True)
def adb(*args): return sp.check_output(['adb',*args])
def shell(*args): return adb('shell',*args).decode(errors='replace')
def dump():
 for attempt in range(4):
  try:
   shell('uiautomator','dump','/sdcard/window.xml')
   return ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
  except Exception: time.sleep(1)
 raise RuntimeError('Cannot inspect device screen')
def locate(value, scroll=True):
 for direction in ([False,True,False] if scroll else [False]):
  for step in range(8 if scroll else 2):
   root=dump()
   for n in root.iter('node'):
    if value in (n.get('text'),n.get('content-desc')): return n
   if scroll:
    shell('input','swipe','500', '1550' if direction else '360','500','360' if direction else '1550','440')
   time.sleep(.3)
 raise AssertionError('Missing '+value+': '+str([n.get('text') for n in root.iter('node') if n.get('text')]))
def tap(value):
 n=locate(value);assert n.get('enabled')=='true',value
 x,y,z,w=map(int,re.findall(r'\d+',n.get('bounds')))
 shell('input','tap',str((x+z)//2),str((y+w)//2));time.sleep(.6)
def expect(v): locate(v)
def shot(n): (D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def start():
 shell('am','force-stop',P)
 shell('am','start','-W','-n',A);time.sleep(1.5)
def info():
 d=shell('dumpsys','package',P)
 return tuple(re.search(k,d).group(1) for k in (r'(?:userId|appId)=(\d+)',r'firstInstallTime=([^\r\n]+)',r'versionCode=(\d+)'))
shell('cmd','connectivity','airplane-mode','enable');shell('svc','wifi','disable');shell('svc','data','disable')
shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher')
shell('wm','size','1080x1920')
adb('install','old.apk');start()
expect('Başlamadan önce');tap('18 yaşındayım veya daha büyüğüm — devam et');tap('Kontrol listesini aç');tap('Açılış ve kapanış durumunu işaretle');tap('Başarılı');tap('‹ Günlük ana sayfası')
expect('1/8 işaretlendi • 0 açık hata • 0/14 gün kaydedildi')
tap('Uygulamalarımız');tap('Kişisel günlüğü aç · ARENA');tap('Kontrol listesini aç');tap('Ekran düzeni durumunu işaretle');tap('Başarısız');tap('‹ Günlük ana sayfası')
old=info();assert old[2]=='6',old
adb('install','-r','downloads/Test-Pro-Plus-Test-1.0.6.apk');new=info();assert new[:2]==old[:2] and new[2]=='7',(old,new)
start();expect('QA çalışma alanınız');expect('1/8 işaretlendi • 0 açık hata • 0/14 gün kaydedildi')
tap('Uygulamalarımız');expect('Sekiz resmî Google Play test bağlantısı ve ayrı kişisel QA günlükleri.');tap('Kişisel günlüğü aç · ARENA');tap('Kontrol listesini aç');expect('Başarısız');tap('‹ Günlük ana sayfası')
tap('Uygulamalarımız');expect('Resmî test sayfasını aç · Test Pro+');shot('signed-eight-card-tr');tap('Kişisel günlüğü aç · Test Pro+');expect('Kişisel günlük: Test Pro+');expect('0/8 işaretlendi • 0 açık hata • 0/14 gün kaydedildi')
tap('Kontrol listesini aç');tap('Ekran düzeni durumunu işaretle');tap('Atlandı');tap('‹ Günlük ana sayfası');shot('signed-self-journal')
tap('Genel günlük');expect('1/8 işaretlendi • 0 açık hata • 0/14 gün kaydedildi');tap('Kontrol listesini aç');expect('Başarılı');tap('‹ Günlük ana sayfası');tap('Ayarlar');tap('Dil / Language');tap('English');tap('Our apps');expect('Eight official Google Play testing links and separate personal QA journals.');tap('Open personal journal · Test Pro+');expect('Personal journal for: Test Pro+');tap('Open checklist');expect('Skipped')
start();expect('Your QA workspace');expect('1/8 checked • 0 open defects • 0/14 days logged');print('PASS exact signed 1.0.5 to 1.0.6 upgrade, same UID/firstInstallTime and general/ARENA records, separate eighth Test Pro+ journal and optional English')
shell('pm','clear',P);start();expect('Başlamadan önce');shot('signed-fresh-turkish')
print('PASS exact signed 1.0.6 Turkish-only fresh entry')
