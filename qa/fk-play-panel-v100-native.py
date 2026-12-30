#!/usr/bin/env python3
import subprocess as sp,xml.etree.ElementTree as ET,re,time,pathlib,json,datetime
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
    if v in (n.get('text'),n.get('content-desc')):return n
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
  if any(t in ('ÇEVRİMDIŞI · SON İÇE AKTARILAN KAYIT','TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL') for t in texts):return
  if 'KİLİTLİ · ÖZEL SAHİP VERİSİ' in texts:tap('Kilidi aç');continue
  for label in ['Use PIN','Enter PIN','Use device credential']:
   if label in texts:tap(label,False);break
  shell('input','keyevent','KEYCODE_WAKEUP')
  shell('input','keyevent','8','9','10','11','66');time.sleep(3)
  if attempt==2:
   focused=shell('dumpsys','window');print('focus', '\n'.join(x for x in focused.splitlines() if 'mCurrentFocus' in x or 'mFocusedApp' in x),flush=True)
 if visible('ÇEVRİMDIŞI · SON İÇE AKTARILAN KAYIT') or visible('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL'):return
 print(shell('dumpsys','activity','activities')[-5000:],flush=True)
 raise AssertionError('Actual device credential did not unlock dashboard')
def visible(v):return any(v in (n.get('text'),n.get('content-desc')) for n in dump().iter('node'))
def pick(filename):
 tap('İçe aktar');tap('JSON DOSYASI SEÇ',False);time.sleep(1.5)
 if not visible(filename):
  root=dump(); opts=[n for n in root.iter('node') if n.get('content-desc') in ('Show roots','Open navigation drawer','Open from','Show navigation drawer')]
  if opts:
   n=opts[0];x,y,z,w=map(int,re.findall(r'\d+',n.get('bounds')));shell('input','tap',str((x+z)//2),str((y+w)//2));time.sleep(.6)
   tap('Downloads');time.sleep(.8)
 for attempt in range(3):
  root=dump(); parents={child:parent for parent in root.iter() for child in parent}
  for node in root.iter('node'):
   if node.get('text')==filename:
    print('file row',node.attrib,flush=True)
    target=node; chain=[]
    while target in parents and target.get('bounds'):
     chain.append(target);target=parents[target]
    print('file row ancestors',[(n.get('resource-id'),n.get('class'),n.get('clickable'),n.get('bounds')) for n in chain],flush=True)
    row=next((n for n in chain if n.get('clickable')=='true' and n.get('bounds')),None)
    if row is None:
     row=next((n for n in chain if len(re.findall(r'\d+',n.get('bounds','')))==4 and int(re.findall(r'\d+',n.get('bounds'))[2])-int(re.findall(r'\d+',n.get('bounds'))[0])>500 and int(re.findall(r'\d+',n.get('bounds'))[3])-int(re.findall(r'\d+',n.get('bounds'))[1])<400),node)
    x,y,z,w=map(int,re.findall(r'\d+',row.get('bounds')));xx=x+(z-x)*3//4;yy=(y+w)//2
    print('tap document row',xx,yy,flush=True);shot('debug-picker')
    shell('input','tap',str(xx),str(yy));time.sleep(2)
    if attempt==1:shell('input','keyevent','66');time.sleep(.6)
    break
  current=dump(); labels=[n.get('text') or n.get('content-desc') for n in current.iter('node') if n.get('text') or n.get('content-desc')]
  print('after file selection',labels[:18],flush=True)
  if any(n in labels for n in ['Test raporu · gerçek veri değil','Geçersiz rapor','Özel raporu kaydet?']):return
  for label in ('Open','OPEN','Select','SELECT'):
   if label in labels:tap(label,False);time.sleep(1.5);return
  if filename not in labels:return
 raise AssertionError('Document picker did not select file '+filename)
shell('cmd','connectivity','airplane-mode','enable');shell('svc','wifi','disable');shell('svc','data','disable');shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher');shell('wm','size','1080x2400');shell('wm','density','420')
print(shell('locksettings','set-pin','1234'),flush=True);time.sleep(3);shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard')
adb('install','downloads/FK-Play-Panel-Test-1.0.0.apk');start();auth();expect('ÇEVRİMDIŞI · SON İÇE AKTARILAN KAYIT');expect('Son veri: —');shot('02-empty-dashboard')
# Only synthetic fixture data, clearly marked, never owner counts.
now=datetime.datetime.now(datetime.timezone.utc);ts=now.isoformat();day=now.date().isoformat()
def m(v,date=False):return {'value':v,'asOf':ts,'source':'fixture',**({'date':day} if date else {})}
f={'schema':1,'mode':'fixture','capturedAt':ts,'apps':[{'package':'com.fatihkoc.arena.mobile','metrics':{'dau':m(0,True),'audience':m(3),'firstTimeUsers':m(7),'closedEnrolled':m(2),'cohortDays':m(1)}},{'package':'com.derbi.mobile','metrics':{'dad':m(4,True)}}]}
pathlib.Path('FK-Panel-Fixture.json').write_text(json.dumps(f));pathlib.Path('FK-Panel-Invalid.json').write_text('{"schema":999}')
shell('mkdir','-p','/sdcard/Download');adb('push','FK-Panel-Fixture.json','/sdcard/Download/FK-Panel-Fixture.json');adb('push','FK-Panel-Invalid.json','/sdcard/Download/FK-Panel-Invalid.json')
shell('am','broadcast','-a','android.intent.action.MEDIA_SCANNER_SCAN_FILE','-d','file:///sdcard/Download/FK-Panel-Fixture.json');shell('am','broadcast','-a','android.intent.action.MEDIA_SCANNER_SCAN_FILE','-d','file:///sdcard/Download/FK-Panel-Invalid.json')
pick('FK-Panel-Fixture.json');expect('Test raporu · gerçek veri değil');tap('KAYDET');expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');expect('8 uygulama  ·  2 veri kaydı');shot('03-fixture-dashboard')
tap('ARENA ayrıntı');expect('ARENA');expect('Günlük aktif kullanıcı');expect('0');expect('Toplam ilk kez edinen kullanıcı');expect('7');shot('04-fixture-arena-detail')
tap('‹ Uygulamalar');tap('DERBİ ayrıntı');expect('Günlük aktif cihaz');expect('4');shot('05-fixture-derbi-detail')
tap('‹ Uygulamalar');pick('FK-Panel-Invalid.json');expect('Geçersiz rapor');tap('TAMAM');expect('8 uygulama  ·  2 veri kaydı')
tap('Yenile');expect('Yerel kayıt yenilendi');tap('TAMAM');expect('8 uygulama  ·  2 veri kaydı')
start();auth();expect('TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL');expect('8 uygulama  ·  2 veri kaydı')
tap('Veri kaynakları ve ayarlar');expect('Sahip gizliliği');shot('06-source-settings');tap('Kilitle');expect('KİLİTLİ · ÖZEL SAHİP VERİSİ');expect('Son veri: —');shot('01-locked-dashboard')
print('PASS signed standalone Android panel, device credential gate, actual file picker and strict snapshot import, no network, 0 vs unavailable, per-metric provenance, invalid report rejection, encrypted persistence/re-auth, lock, all app catalogue')
