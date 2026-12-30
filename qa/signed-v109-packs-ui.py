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

import json,base64,uuid
def edit(hint,value):
 for z in range(8):
  root=dump()
  for n in root.iter('node'):
   if n.get('class')=='android.widget.EditText' and hint in (n.get('text'),n.get('content-desc'),n.get('hint')):
    x,y,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')));shell('input','tap',str((x+x2)//2),str((y+y2)//2));
    if hint=='İstek veya sonuç kodu':
     for start in range(0,len(value),48):shell('input','text',value[start:start+48]);time.sleep(.15)
    else:shell('input','text',value.replace(' ','%s'))
    shell('input','keyevent','4');time.sleep(.6);return
  shell('input','swipe','540','1870','540','500','400')
 raise AssertionError('Missing field '+hint)
def code(v):return 'TPQA1:'+base64.urlsafe_b64encode(json.dumps(v,separators=(',',':')).encode()).decode()
def parsecode():
 for _ in range(7):
  for n in dump().iter('node'):
   t=n.get('text','')
   if t.startswith('TPQA1:'):return json.loads(base64.urlsafe_b64decode(t[6:]).decode())
  shell('input','swipe','540','1850','540','500','350')
 raise AssertionError('Missing generated code')
def qaHome():tap('‹ QA Paketleri')
def import_code(v):
 tap('İstek ve sonuç kodu al');edit('İstek veya sonuç kodu',code(v));tap('Kodu incele ve kaydet');time.sleep(.8);expect('Kodu kaydet?');tap('KAYDET');time.sleep(.5)
shell('cmd','connectivity','airplane-mode','enable');shell('svc','wifi','disable');shell('svc','data','disable')
shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher');shell('wm','size','1080x2400');shell('wm','density','420')
adb('install','old.apk');start();expect('Başlamadan önce');tap('18 yaşındayım veya daha büyüğüm — devam et');expect('Merhaba!');tap('Testler');tap('Kontrol listesini aç');tap('Açılış ve kapanış durumunu işaretle');tap('Başarılı');tap('‹ Günlük ana sayfası');old=info();assert old[2]=='9'
adb('install','-r','downloads/Test-Pro-Plus-Test-1.0.9.apk');new=info();assert old[:2]==new[:2] and new[2]=='10',(old,new)
start();expect('Merhaba!');tap('Testler');tap('Kontrol listesini aç');expect('Başarılı');tap('‹ Günlük ana sayfası');tap('Ana Sayfa');tap('Görevler ve paketler');expect('0 QA puanı');shot('01-qa-empty')
for i in range(5):
 tap('Gerçek QA görevi kaydet');edit('Test senaryosu ve adımlar','Scenario number '+str(i)+' launch behavior');edit('Beklenen sonuç','Expected visible content');edit('Gözlenen gerçek sonuç','Observed detailed screen flow '+str(i));tap('Bu testi gerçekten yaptım ve gözlemledim.');tap('Kaydet • 20 QA puanı');expect(str((i+1)*20)+' QA puanı')
expect('0 / 100 · 1 tamamlanan paket');shot('02-qa-pack-complete')
tap('Gerçek QA görevi kaydet');edit('Test senaryosu ve adımlar','Scenario number 0 launch behavior');edit('Beklenen sonuç','Expected visible content');edit('Gözlenen gerçek sonuç','Observed duplicated test result');tap('Bu testi gerçekten yaptım ve gözlemledim.');tap('Kaydet • 20 QA puanı');expect('İşlem tamamlanamadı');tap('TAMAM');tap('‹ Ana Sayfa');tap('Görevler ve paketler');expect('100 QA puanı')
tap('Paket ayrıntıları');expect('Paket 1 · Görev 5 · 20');shot('03-qa-pack-detail');qaHome()
tap('Gönüllü test isteği oluştur');edit('Test senaryosu ve adımlar','Review navigation edge behavior');edit('Beklenen sonuç','Expected page remains readable');tap('İstek kodu oluştur');own=parsecode();assert own['kind']=='request';shot('04-peer-request-code');tap('‹ Karşılıklı QA kayıtları');expect('Sonuç henüz alınmadı');qaHome()
# A simulated volunteer code for an actual on-device import path, no real user or network.
incoming={'v':1,'kind':'request','id':str(uuid.uuid4()),'app':'com.example.peerqa','scenario':'Check test page navigation steps','expected':'Expected correct interface state'}
import_code(incoming);expect('com.example.peerqa');tap('Gönüllü sonucu hazırla');edit('Gözlenen gerçek sonuç','Observed interface navigation works');tap('Bu senaryoyu gönüllü olarak gerçekten test ettim.');tap('Sonuç kodu oluştur');reply=parsecode();assert reply['kind']=='response' and reply['id']==incoming['id'] and 'Observed' in reply['actual'];shot('05-peer-response-code');tap('‹ Karşılıklı QA kayıtları');expect('Sonuç hazırlandı');qaHome()
own['kind']='response';own['actual']='Peer reported a specific observed behavior';import_code(own);expect('Sonuç alındı');expect('Alınan sonuçlar');shot('06-peer-records');qaHome();expect('100 QA puanı')
start();expect('Merhaba!');tap('Görevler ve paketler');expect('100 QA puanı');expect('0 / 100 · 1 tamamlanan paket')
tap('‹ Ana Sayfa');tap('Keşfet');expect('8 uygulama');tap('Profil');expect('Güncellemeleri Denetle');tap('Dil / Language');tap('English');expect('Hello!');tap('Tasks and packs');expect('100 QA points');shot('07-qa-en')
print('PASS exact signed 1.0.8->1.0.9 upgrade same UID and install time, old journal, eight app links, five actual task entries 20 points each 100 total, duplicate blocked, local voluntary request and response export/import, persistent bilingual state, no network')
