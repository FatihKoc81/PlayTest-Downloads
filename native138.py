#!/usr/bin/env python3
"""Disposable Android UI fixtures only: exact signed 1.3.7 -> 1.3.8; no external Play action."""
import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, sys, os
P='com.fatihkoc.testersqajournal.testbuild'; A=P+'/com.fatihkoc.testersqajournal.MainActivity'
NAMES=['ARENA','DERBİ','F-SPEED','RESET NIGHT','World of Empires','APEX','F TV','Test Pro+']
D=pathlib.Path('native138'); D.mkdir(exist_ok=True)
def adb(*args): return sp.check_output(['adb',*args],timeout=55)
def sh(*args): return adb('shell',*args).decode(errors='replace')
def txt(n): return n.get('text','') or n.get('content-desc','')
def match(n,v):return any((x or '').casefold()==v.casefold() for x in (n.get('text'),n.get('content-desc')))
def nodes():
 for i in range(7):
  try:
   sh('uiautomator','dump','/sdcard/native138.xml');root=ET.fromstring(adb('exec-out','cat','/sdcard/native138.xml'))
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
 start();time.sleep(2);locate('Uygulamanı ekle')
def info():
 s=sh('dumpsys','package',P);return tuple(re.search(x,s).group(1) for x in [r'(?:userId|appId)=(\d+)',r'firstInstallTime=([^\r\n]+)',r'versionCode=(\d+)'])
def display(density):
 sh('wm','size','1080x2400');sh('wm','density',str(density));time.sleep(.8)
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable')
sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');sh('am','force-stop','com.google.android.apps.nexuslauncher')
display(480)
adb('install','old.apk');start();tap('18 yaşındayım veya daha büyüğüm · Başla');time.sleep(3);locate('Uygulamanı ekle')
# Existing sustained native package/records fixture.
tap('Günlük');tap('Testlerim');tap('Kontrol listesini aç',True);tap('Açılış ve kapanış durumunu işaretle',True);tap('Başarılı');home()
tap('Paketler');tap('Paketi başlat  →',True);tap('Başlat');locate('Gün 1 / 16 (14+2)');home()
# Create a genuinely local signed team record, entirely offline, no invited account.
tap('Ekipler');tap('Grup kur');locate('QA ekip kuralları');tap('Kabul et');locate('Grup adı')
fill('Grup adı','Offline%sQA%sfixture');fill('Takma adın','Tester');tap('Listemden seç',True);tap('DERBİ');fill('Örn. profil fotoğrafını değiştirip kaydet.','Check%ssettings%sopening')
tap('Takma adım, uygulamam ve görevim ekiple paylaşılsın.',True);tap('Oluştur ve davet et',True);locate('Dosya hazır');home()
old=info();assert old[2]=='20',old
adb('install','-r','new.apk');new=info();assert new[:2]==old[:2] and new[2]=='21',(old,new)
for density in (480,400):
 display(density);home()
 locate('Uygulamam · DERBİ');locate('0 / 12 testçi');locate('Yerel onaylı QA · Offline QA fixture');locate('Uygulamanı ekle');locate('+20 Nova');locate('Testçi: —');locate('Kişisel Nova: 0')
 root=nodes();all_words=[txt(n) for n in root.iter('node')]
 assert all(v not in all_words for v in ('Uygulama ara','Uygulamalar','Uygulamalarım','Puan kazanmak için bu uygulamaları test edin.')),all_words
 def bounds(n):return list(map(int,re.findall(r'\d+',n.get('bounds'))))
 own,bell,nova,choose,add=[next(n for n in root.iter('node') if match(n,v)) for v in ('Uygulamam · DERBİ','Bildirimler · 0','Kişisel Nova: 0','Uygulama seç','Uygulamanı ekle')]
 ob,bb,nb,ch,ab=map(bounds,(own,bell,nova,choose,add))
 assert ob[2]<=bb[0] and bb[2]<=ab[2] and ob[2]<=nb[0],(ob,bb,nb,ab)
 assert bb[3]<=nb[1] and max(ob[3],ch[3],nb[3])<ab[1],(bb,nb,ob,ch,ab)
 # All right controls and left progress must occupy the same compact header, before the dashed Add card.
 parents={child:parent for parent in root.iter() for child in parent}
 def lineage(n):
  out=[]
  while n in parents:n=parents[n];out.append(n)
  return out
 common=next((x for x in lineage(own) if x in lineage(bell) and x in lineage(nova)),None)
 assert common is not None
 hb=bounds(common);assert hb[3]<=ab[1] and hb[3]-hb[1]<=density/160*160,(hb,ab)
 tester=locate('Testçi: —');cta=locate('Test et · ARENA');tb=bounds(tester);cb=bounds(cta);assert tb[2]<=cb[0] and cb[3]-cb[1]>=density/160*50,(tb,cb)
 shot('home-'+str(density))
 tap('Bildirimler · 0');locate('Bildirimler');tap('Kapat');tap('Kişisel Nova: 0');locate('QA Paketleri');home()
 wanted={'Uygulama ayrıntıları · '+n for n in NAMES};actions={'Test et · '+n for n in NAMES};seen=set()
 for _ in range(12):
  seen|={n.get('content-desc','') for n in nodes().iter('node')}
  if wanted|actions<=seen:break
  swipe()
 assert wanted<=seen and actions<=seen,((wanted|actions)-seen)
 home();tap('Uygulama seç');tap('F-SPEED');locate('Uygulamam · F-SPEED');locate('— / — testçi');locate('Aktif ekip verisi yok');shot('unknown-'+str(density));home();locate('Uygulamam · F-SPEED');tap('Uygulama seç');tap('DERBİ');locate('0 / 12 testçi')
 home();tap('Test et · F-SPEED',True);locate('Hızlı QA oturumu');locate('F-SPEED',True);locate('Oturumu hazırla',True)
 home();tap('Paketler');locate('Paketlerim');tap('Detayları gör  →',True);locate('Gün 1 / 16 (14+2)');shot('packs-'+str(density))
print('PASS exact 1.3.7->1.3.8 retained UID and first install time, persisted user-selected app; actual active 13-member signed local team 0/12, no-team unknown, pinned compact own-app card with same-card independently tappable stacked bell and Nova before dashed add, all 8 CTA and packs retained at 360/432dp',flush=True)
home();tap('Günlük');tap('Testlerim');tap('Kontrol listesini aç',True);locate('Başarılı',True)
home();tap('Profil');locate('Yüklü sürüm: 1.3.8-test',True);locate('Güncellemeleri denetle',True)
print('PASS prior checklist and profile/update preserved',flush=True)
