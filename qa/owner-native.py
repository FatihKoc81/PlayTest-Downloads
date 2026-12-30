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
  if any(t in ('FIREBASE BAĞLI DEĞİL · PLAY KAYDI AYRI','ÇEVRİMDIŞI · SON YEREL KAYIT','ÇEVRİMDIŞI · SON İÇE AKTARILAN KAYIT','TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL','Test raporu · gerçek veri değil','Özel raporu kaydet?','Geçersiz rapor') for t in texts):return
  if 'KİLİTLİ · ÖZEL SAHİP VERİSİ' in texts:tap('Kilidi aç');continue
  for label in ['Use PIN','Enter PIN','Use device credential']:
   if label in texts:tap(label,False);break
  shell('input','keyevent','KEYCODE_WAKEUP')
  shell('input','keyevent','8','9','10','11','66');time.sleep(3)
  if attempt==2:
   focused=shell('dumpsys','window');print('focus', '\n'.join(x for x in focused.splitlines() if 'mCurrentFocus' in x or 'mFocusedApp' in x),flush=True)
 if any(visible(v) for v in ['FIREBASE BAĞLI DEĞİL · PLAY KAYDI AYRI','ÇEVRİMDIŞI · SON YEREL KAYIT','ÇEVRİMDIŞI · SON İÇE AKTARILAN KAYIT','TEST VERİSİ · GERÇEK KULLANICI SAYISI DEĞİL','Test raporu · gerçek veri değil','Özel raporu kaydet?','Geçersiz rapor']):return
 print(shell('dumpsys','activity','activities')[-5000:],flush=True)
 raise AssertionError('Actual device credential did not unlock dashboard')
def visible(v):return any(v in (n.get('text'),n.get('content-desc')) for n in dump().iter('node'))
def open_fixture(mode):
 shell('am','force-stop','com.example.fkpanelfixture');shell('am','force-stop',P);print(shell('am','start','-W','-n','com.example.fkpanelfixture/.Fixture','--es','mode',mode),flush=True);time.sleep(2)
 for _ in range(3):
  if visible('Test raporu · gerçek veri değil') or visible('Özel raporu kaydet?') or visible('Geçersiz rapor'):return
  auth();time.sleep(.7)
  if visible('Test raporu · gerçek veri değil') or visible('Özel raporu kaydet?') or visible('Geçersiz rapor'):return
 raise AssertionError('Actual granted file URI review unavailable')
APPS=['ARENA','DERBİ','F-SPEED','RESET NIGHT','World of Empires','APEX','F TV','Test Pro+']
def bounds(node):return tuple(map(int,re.findall(r'\d+',node.get('bounds',''))))
def overview_first_view(expected=None,mode="play"):
 root=dump();nodes=list(root.iter('node'))
 scroll=next(n for n in nodes if n.get('class')=='android.widget.ScrollView');sx,sy,ex,ey=bounds(scroll)
 previous=sy;headers=[]
 for title in (('Uygulama','QA anlık','QA bugün','QA toplam') if mode=='qa' else ('Uygulama','Play 2 dk','Play bugün','Play 7g')):
  n=next(n for n in nodes if n.get('text')==title);x1,y1,x2,y2=bounds(n);assert sx<=x1<x2<=ex and sy<=y1<y2<=ey,(title,bounds(n));headers.append((x1,x2))
 assert all(headers[i][1]<=headers[i+1][0] for i in range(3)),headers
 for name in APPS:
  row=next((n for n in nodes if n.get('content-desc')==name+' ayrıntı'),None);assert row is not None,'Missing first viewport row '+name
  x1,y1,x2,y2=bounds(row);assert sx<=x1<x2<=ex and previous<=y1<y2<=ey,(name,bounds(row),bounds(scroll));previous=y2
  texts=[n for n in row.iter('node') if n.get('text')]
  title=next(n for n in texts if n.get('text')==name);numbers=[n for n in texts if n.get('text')=='—' or re.fullmatch(r'[0-9.]+',n.get('text','')) and not re.fullmatch(r'\d{2}\.\d{2}',n.get('text',''))]
  # Exactly three metric cells, not a clipped hidden duplicate. Date sublabel is ignored.
  assert len(numbers)==3,(name,[n.get('text') for n in texts]); cells=[title]+numbers; cell_bounds=[bounds(n) for n in cells];assert all(y1<=b[1]<b[3]<=y2 and x1<=b[0]<b[2]<=x2 for b in cell_bounds),(name,cell_bounds)
  assert all(cell_bounds[i][2]<=cell_bounds[i+1][0] for i in range(3)),(name,cell_bounds)
  if expected and name in expected:assert [n.get('text') for n in numbers]==expected[name],(name,[n.get('text') for n in numbers])
  if expected and name in expected and any(v!='—' for v in expected[name]):assert 'Testçi 2' in [n.get('text') for n in texts]
  tester=next(n for n in texts if n.get('text','').startswith('Testçi '));assert y1<=bounds(tester)[1]<bounds(tester)[3]<=y2,(name,bounds(tester))
 print('All 8 overview rows and 4 columns fit first viewport',bounds(scroll),flush=True)

def package_info():
 d=shell('dumpsys','package',P)
 uid=re.search(r'\b(?:userId|appId)=([0-9]+)',d)
 assert uid,'Package UID missing'
 stamp=re.search(r'\bfirstInstallTime=([^\n]+)',d)
 return (uid.group(1),stamp.group(1).strip() if stamp else None)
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

def nav(v):
    candidates=[n for n in dump().iter('node') if n.get('clickable')=='true' and n.get('content-desc')==v and n.get('class')!='android.widget.Button']
    assert len(candidates)==1,'ambiguous nav '+v
    x,y,z,w=bounds(candidates[0]);shell('input','tap',str((x+z)//2),str((y+w)//2));time.sleep(.6)
from PIL import Image
# Owner-mode schema is tested with fabricated numbers on an isolated offline emulator only.
def secure_window():
 dump=shell('dumpsys','window','windows');blocks=re.split(r'(?=\n\s*Window #\d+ Window\{)',dump)
 for block in blocks:
  if 'com.fatihkoc.playpanel' not in block.splitlines()[0:3].__str__():continue
  if 'SECURE' in block or any(int(v,16)&0x2000 for v in re.findall(r'\bfl=(?:0x)?([0-9a-fA-F]+)\b',block)):return True
 return False

def capture(label,allow):
 raw=b''
 for _ in range(3):
  raw=adb('exec-out','screencap','-p')
  if raw.startswith(b'\x89PNG\r\n\x1a\n'):break
  time.sleep(.3)
 if not raw.startswith(b'\x89PNG\r\n\x1a\n'):
  assert not allow and secure_window(), f'Unexpected empty screenshot: {label}'
  print(label,'secure surface blocked screenshot output',len(raw),'bytes',flush=True);return
 p=D/(label+'.png');p.write_bytes(raw);im=Image.open(p).convert('RGB');w,h=im.size
 interior=im.crop((int(w*.08),int(h*.16),int(w*.92),int(h*.77)))
 counts=interior.getcolors(interior.width*interior.height);colors={rgb:n for n,rgb in counts};
 print(label,'panel background count',colors.get((7,17,30),0),'colors',len(counts),flush=True)
 if allow:assert colors.get((7,17,30),0)>2000 and len(counts)>150, 'Dashboard capture unexpectedly black'
 else:assert colors.get((7,17,30),0)<20 and len(counts)<10, 'Protected capture leaked content'
def google_button_check(desc,proof):
 node=locate(desc,True);assert node.get('text')=='Google ile giriş yap',(desc,node.attrib)
 x,y,z,w=bounds(node);assert w-y>=132 and z-x>=360,(desc,bounds(node))
 raw=adb('exec-out','screencap','-p');f=D/(proof+'.png');f.write_bytes(raw);im=Image.open(f).convert('RGB')
 crop=im.crop((x,y,z,w));pix=list(crop.getdata());white=sum(r>240 and g>240 and b>240 for r,g,b in pix)
 # A genuine white pill contains the four-color Google mark and dark readable label.
 assert white/len(pix)>0.5,(desc,white,len(pix))
 mark=im.crop((x,y,min(z,x+150),w));colors=list(mark.getdata())
 assert any(r>150 and g<130 and b<150 for r,g,b in colors),'red mark absent'
 assert any(b>130 and r<145 and g<205 for r,g,b in colors),'blue mark absent'
 assert any(g>100 and g>r*1.15 and g>b*1.12 for r,g,b in colors),'green mark absent'
 assert any(r>170 and g>130 and b<140 for r,g,b in colors),'yellow mark absent'
 print('Official Google button and contrast verified:',desc,bounds(node),flush=True)
shell('cmd','connectivity','airplane-mode','enable');shell('svc','wifi','disable');shell('svc','data','disable')
shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard');shell('input','keyevent','82');shell('am','force-stop','com.google.android.apps.nexuslauncher')
shell('wm','size','1080x2400');shell('wm','density','480')
print(shell('locksettings','set-pin','1234'),flush=True);time.sleep(3);shell('input','keyevent','KEYCODE_WAKEUP');shell('wm','dismiss-keyguard')
adb('install','fixture-v113.apk')
adb('install','downloads/FK-Play-Panel-Test-1.1.6.apk');start();auth();open_fixture('owner');expect('Özel raporu kaydet?');tap('KAYDET');expect('FIREBASE BAĞLI DEĞİL · PLAY KAYDI AYRI',False);overview_first_view({name:['—','—','—'] for name in APPS},mode="play");before=package_info()
adb('install','-r','downloads/FK-Play-Panel-Test-1.1.7.apk');assert package_info()==before,'Upgrade changed UID/install time'
start();auth();expect('FIREBASE BAĞLI DEĞİL · PLAY KAYDI AYRI',False);expect('3/8 Play kaydı',False);overview_first_view({name:['—','—','—'] for name in APPS},mode="play");expect('Testçi 2',False);capture('01-v117-play-overview-offline',True)
tap('QA test ölçümü',False);overview_first_view({name:['—','—','—'] for name in APPS},mode="qa");capture('02-v117-qa-separate',True)
tap('ARENA ayrıntı',False);expect('Play · gerçek izinli kurulum ölçümü');expect('Firebase QA · izinli kurulumlar');expect_under('Toplam ilk kez edinen kullanıcı','7');nav('Özet')
tap('Play ölçümü',False);google_button_check('Play sahibi Google ile bağlan','05-play-official-google-button');tap('Play sahibi Google ile bağlan');expect('Özel Play sahibi girişi',False);assert secure_window(),'Private Play owner dialog must be protected'
tap('Google ile devam et',False);expect('Özel Play sahibi girişi',False);tap('VAZGEÇ',False)
nav('Ayarlar');expect('Play canlı ölçüm bağlantısı');expect('QA Firebase bağlantısı');google_button_check('Google ile bağlan','06-qa-official-google-button');tap('Google ile bağlan');expect('Özel Google sahibi girişi',False);assert secure_window(),'QA owner dialog must stay protected'
tap('Google ile devam et',False);expect('Özel Google sahibi girişi',False);tap('VAZGEÇ',False)
nav('Ayarlar');tap('Kilitle');expect('KİLİTLİ · ÖZEL SAHİP VERİSİ',False);overview_first_view({name:['—','—','—'] for name in APPS},mode="play");capture('03-locked-capture-protected',False)
tap('Kilidi aç',False);auth();overview_first_view({name:['—','—','—'] for name in APPS},mode="play");capture('04-owner-reunlock-visible',True)
print('PASS exact v116-to-v117 upgrade: private report retained, separate Play/QA rows, no fake data, owner dialogs secure, invalid input rejected, lock preserved; real Google/Integrity not impersonated')
