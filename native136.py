#!/usr/bin/env python3
"""Disposable Android UI fixtures only: exact signed 1.3.5 -> 1.3.6; no external Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
NAMES=['ARENA','DERBİ','F-SPEED','RESET NIGHT','World of Empires','APEX','F TV','Test Pro+']
D=pathlib.Path('native136'); D.mkdir(exist_ok=True)
def adb(*args): return sp.check_output(['adb',*args],timeout=55)
def sh(*args): return adb('shell',*args).decode(errors='replace')
def txt(n): return n.get('text','') or n.get('content-desc','')
def match(n,v):return any((x or '').casefold()==v.casefold() for x in (n.get('text'),n.get('content-desc')))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native136.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native136.xml'))
   words=[txt(n) for n in root.iter('node')]
   # The emulator can show a host Launcher ANR independent of the product. Close only this exact dialog if observed.
   if any("Pixel Launcher isn't responding" in w or 'Pixel Launcher keeps stopping' in w for w in words):
    close=next((n for n in root.iter('node') if txt(n) in ('Close app','Close')),None)
    if close is not None: press(close);sh('am','force-stop','com.google.android.apps.nexuslauncher');sh('am','start','-W','-n',A);time.sleep(1);continue
   return root
  except Exception:time.sleep(.5)
 raise AssertionError("UI tree unavailable")
def press(n):
 b=list(map(int,re.findall(r'\d+',n.get('bounds',''))));assert len(b)==4 and b[2]>b[0] and b[3]>b[1],n.attrib
 sh('input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2));time.sleep(.45)
def swipe(up=True):
 sh('input','swipe','540','1850' if up else '410','540','570' if up else '1800','500'); time.sleep(.25)
def locate(v,scroll=False,clazz=None):
 for attempt in range(3 if not scroll else 17):
  root=nodes()
  for n in root.iter('node'):
   if match(n,v) and (clazz is None or n.get('class')==clazz):return n
  if scroll:swipe(attempt<9)
  else:time.sleep(.5)
 raise AssertionError('Missing '+v+': '+str([txt(n) for n in root.iter('node') if txt(n)]))
def tap(v,scroll=False):press(locate(v,scroll))
def fill(v,value):
 n=locate(v,True,'android.widget.EditText');press(n);sh('input','text',value);sh('input','keyevent','4');time.sleep(.4)
def shot(n): (D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def start():
 sh('am','force-stop',P);sh('am','start','-W','-n',A);time.sleep(2)
def home():
 start();time.sleep(2);locate('Uygulamalar')
def info():
 s=sh('dumpsys','package',P);return tuple(re.search(x,s).group(1) for x in [r'(?:userId|appId)=(\d+)',r'firstInstallTime=([^\r\n]+)',r'versionCode=(\d+)'])
def display(density):
 sh('wm','size','1080x2400');sh('wm','density',str(density));time.sleep(.8)
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable')
sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
display(480)
adb('install','old.apk');start();tap('18 yaşındayım veya daha büyüğüm · Başla');time.sleep(3);locate('Uygulamalarım',True)
# Persist an old checklist using the actual previous app.
tap('Günlük');tap('Testlerim');tap('Kontrol listesini aç',True);tap('Açılış ve kapanış durumunu işaretle',True);tap('Başarılı');start();time.sleep(3)
# Actual old UI creates an isolated fixture QA result; it never leaves emulator.
tap('Görevler ve paketler',True);tap('Gerçek QA görevi kaydet',True)
fill('Test senaryosu ve adımlar','Disposable%sQA%sfixture%sold%sapp%slaunch')
fill('Beklenen sonuç','Fixture%smenu%sopens%swithout%serror')
fill('Gözlenen gerçek sonuç','Disposable%semulator%sQA%sfixture%srecord%sfor%stest')
tap('Bu testi gerçekten yaptım ve gözlemledim.',True);tap('Kaydet • 20 QA puanı',True);locate('20 QA puanı',True)
old=info();assert old[2]=='18',old
adb('install','-r','new.apk');new=info();assert new[:2]==old[:2] and new[2]=='19',(old,new)
home();locate('Kişisel QA puanı: 20');tap('Günlük');tap('Testlerim');tap('Kontrol listesini aç',True);locate('Başarılı',True)
print('PASS exact stable 1.3.5 → 1.3.6 same UID/install time and checklist + actual QA 20 points retained',flush=True)
for density in (480,400):
 display(density);home()
 locate('Uygulama ara');locate('Uygulamanı ekle');locate('+20 QA puanı');locate('Testçi: —')
 shot('home-'+str(density))
 wanted={'Uygulama ayrıntıları · '+n for n in NAMES};actions={'Test et · '+n for n in NAMES};seen=set()
 for _ in range(9):
  seen|={n.get('content-desc','') for n in nodes().iter('node')}
  if wanted|actions<=seen:break
  swipe()
 assert wanted<=seen and actions<=seen,((wanted|actions)-seen)
 home();fill('Uygulama ara','F-SPEED');root=nodes();observed={n.get('content-desc','') for n in root.iter('node')}
 assert 'Test et · F-SPEED' in observed and not any('Test et · '+n in observed for n in NAMES if n!='F-SPEED'),observed
 shot('search-'+str(density));tap('Test et · F-SPEED');locate('Hızlı QA oturumu');locate('F-SPEED',True);locate('Oturumu hazırla',True)
 home();tap('Paketler');locate('Mevcut');locate('Paketlerim');locate('Paketi başlat  →',True);shot('available-'+str(density))
print('PASS 360/432dp actual dark home cards, search and selected-app Test action; second nav dark packs',flush=True)
home();tap('Bildirimler · 0');locate('İnceleme bekleyen QA raporları · 0');tap('Kapat')
home();tap('Paketler');tap('Paketi başlat  →',True);tap('Başlat');locate('Gün 1 / 16 (14+2)');locate('1 / 8 uygulama');locate('Bugün Test Edildi',True);shot('daily-400-before')
# Past/future days do not pretend to have completion or allow QA backdating.
tap('Gün 2');locate('Bu gün henüz başlamadı.');assert not any(n.get('content-desc','').startswith('Test et · ') for n in nodes().iter('node'))
tap('Gün 1')
# Complete a second fixture real-result workflow from the actual daily action.
tap('Test et · DERBİ',True);locate('DERBİ',True)
fill('Test senaryosu ve adımlar','Disposable%sfixture%sDERBI%ssettings%stest')
fill('Beklenen sonuç','Fixture%ssettings%sopen%snormally')
tap('Oturumu hazırla',True)
fill('Gözlenen gerçek sonuç','Disposable%semulator%sQA%sobserved%sfixture%sresult')
tap('Bu senaryoyu gerçekten test ettim; sonucu kendim gözlemledim.',True);tap('Gerçek sonucu kaydet • 20 QA puanı',True)
home();locate('Kişisel QA puanı: 40')
for density in (480,400):
 display(density);home();tap('Paketler');locate('Paketlerim');locate('Detayları gör  →',True);shot('active-'+str(density));tap('Detayları gör  →',True);locate('2 / 8 uygulama');locate('Bugün Test Edildi',True);shot('daily-'+str(density))
print('PASS actual 16-day local plan: starts explicit day1, dated old QA=1, new genuine fixture result=2, persists across restart and future day not falsely checked',flush=True)
home();tap('Ekipler');locate('FK Game test grubu · 8 uygulama',True);locate('Teke tek',True);locate('Grup kur',True)
home();tap('Günlük');locate('Testlerim',True)
home();tap('Profil');locate('Yüklü sürüm: 1.3.6-test',True);locate('Güncellemeleri denetle',True);shot('settings')
print('PASS existing Teams/Journal/Profile/settings/update entry still accessible',flush=True)
