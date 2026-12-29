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
expect('Dil seçin');tap('English');tap('I am 18 or older — continue');tap('Open checklist');tap('Mark Launch and close');tap('Pass');tap('‹ Journal home')
expect('1/8 checked • 0 open defects • 0/14 days logged')
old=info();assert old[2]=='4',old
adb('install','-r','downloads/Test-Pro-Plus-Test-1.0.4.apk');new=info();assert new[:2]==old[:2] and new[2]=='5',(old,new)
start();expect('Your QA workspace');expect('1/8 checked • 0 open defects • 0/14 days logged');shot('signed-upgrade-en')
expect('14-day personal schedule');assert locate('Day 2 • Future day').get('enabled')=='false'
tap('Day 1 • No observation');expect('Record observation');shot('signed-observation')
shell('input','keyevent','4');tap('‹ Journal home');tap('Preview report');expect('Report preview');shot('signed-report')
tap('‹ Journal home');tap('Settings');expect('Check for updates');shot('signed-update-settings-en');tap('Check for updates');time.sleep(15);expect('Update check failed');expect('Check your internet connection and try again.');tap('OK');tap('Language / Dil');tap('Türkçe');expect('QA çalışma alanınız');expect('1/8 işaretlendi • 0 açık hata • 0/14 gün kaydedildi');start();expect('QA çalışma alanınız');shot('signed-turkish-dashboard');tap('Ayarlar');expect('Güncellemeleri Denetle');shot('signed-update-settings-tr')
print('PASS signed APK upgrade, same UID/firstInstallTime, real checklist data, dashboard, future date disabled, report preview, persistent Turkish')
# On fresh install check actual first-launch Turkish and language choice on exact signed new binary.
shell('pm','clear',P);start();expect('Dil seçin');expect('English');shot('signed-fresh-language')
print('PASS exact signed 1.0.4 first launch Turkish and English option')
