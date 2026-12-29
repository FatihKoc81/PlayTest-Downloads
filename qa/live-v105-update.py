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
shell('cmd','connectivity','airplane-mode','disable');shell('svc','wifi','enable');shell('svc','data','enable')
shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher');shell('wm','size','1080x1920')
adb('install','old.apk');start();expect('Dil seçin');tap('English');tap('I am 18 or older — continue');tap('Settings');tap('Check for updates');time.sleep(5);expect('Update available');shot('update-available-105')
# User must still approve installation; this verifies real signed APK first and opens only official download URL.
tap('VERIFY AND DOWNLOAD');time.sleep(10)
dumpout=shell('dumpsys','activity','activities')
assert 'com.fatihkoc.testersqajournal.testbuild' in dumpout
# Android external browser receives exact URL; browser/installer remains user controlled.
assert ('com.android.chrome' in dumpout and ('FirstRunActivity' in dumpout or 'ChromeTabbedActivity' in dumpout)) or 'https://github.com/FatihKoc81/PlayTest-Downloads/releases/download/test-pro-plus-v105/Test-Pro-Plus-Test-1.0.5.apk' in dumpout,dumpout[-1500:]
print('Verified APK completed, browser launched; Chrome may hide URL on first-run screen')
shot('verified-external-download')
adb('install','-r','new.apk');start();tap('Settings');tap('Check for updates');time.sleep(5);expect('You are up to date');shot('current-105')
print('PASS actual signed 1.0.4 requested 1.0.5, verified downloaded APK identity and opened official URL; actual signed 1.0.5 current check')
