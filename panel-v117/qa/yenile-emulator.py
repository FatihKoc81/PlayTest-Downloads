#!/usr/bin/env python3
# Sanal telefon: 1.1.9 örnek sayılarla açılır; Yenile düğmesi ekranda ve alt menünün üstünde mi?
import subprocess as sp,xml.etree.ElementTree as ET,re,time,pathlib,sys
P='com.fatihkoc.playpanel.testbuild';A=P+'/com.fatihkoc.playpanel.MainActivity'
D=pathlib.Path('panel-native');D.mkdir(exist_ok=True)
def adb(*a):return sp.check_output(['adb',*a],timeout=60)
def sh(*a):return adb('shell',*a).decode(errors='replace')
def dump():
  for _ in range(8):
    try:
      sh('uiautomator','dump','/sdcard/w.xml');return ET.fromstring(adb('exec-out','cat','/sdcard/w.xml'))
    except Exception:time.sleep(.8)
  raise RuntimeError('ui dump')
def b(n):return tuple(map(int,re.findall(r'\d+',n.get('bounds'))))
def shot(n):(D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def find(root,text):return [n for n in root.iter('node') if text in ((n.get('text') or '')+'|'+(n.get('content-desc') or ''))]
def check(size):
  sh('wm','size',size);time.sleep(2)
  sh('am','force-stop',P);print(sh('am','start','-W','-n',A,'--ez','qa_demo','true'));time.sleep(3)
  r=dump();W,H=map(int,re.findall(r'\d+',sh('wm','size'))[-2:])
  btn=[n for n in find(r,'Yenile') if n.get('class')=='android.widget.Button'];assert btn,'Yenile yok: '+str([n.get('text') for n in r.iter('node') if n.get('text')][:40])
  nav=find(r,'Özet');assert nav,'alt menü yok'
  by=b(btn[0]);ny=min(b(n)[1] for n in find(r,'Özet')+find(r,'Ayarlar'))
  print(size,'Yenile',by,'menü üstü',ny,'ekran',W,H)
  assert by[3]<=ny and by[1]>0 and by[3]<=H,'Yenile kesik'
  for t in ['SANAL TELEFON DENEMESİ · ÖRNEK SAYILAR','Son açılış kaydı:','Şimdi','Bugün','7 gün','Son açılış','Kayıt yok']:assert find(r,t),'eksik: '+t
  arena=[n for n in r.iter('node') if n.get('content-desc')=='ARENA ayrıntı'][0];vals=[n.get('text') for n in arena.iter('node') if n.get('text')]
  print('ARENA satırı',vals);assert vals[-6:]==['1','1 tel.','5','1 tel.','9','1 tel.'],vals
  shot('ozet-'+size.replace('x','_'))
  # Kaydırınca düğme yerinde kalmalı
  sh('input','swipe',str(W//2),str(H*2//3),str(W//2),str(H//4),'300');time.sleep(1.2)
  r=dump()
  for _ in range(4):
    if find(r,'Büyük sayı: açılış. Her açılış ayrı sayılır'):break
    sh('input','swipe',str(W//2),str(H*2//3),str(W//2),str(H//4),'300');time.sleep(1.2);r=dump()
  assert find(r,'Büyük sayı: açılış. Her açılış ayrı sayılır'),'açıklama yok'
  btn2=[n for n in find(r,'Yenile') if n.get('class')=='android.widget.Button'];assert btn2 and b(btn2[0])==by,('kaydırınca kaydı',b(btn2[0]) if btn2 else None)
  shot('ozet-kaydirilmis-'+size.replace('x','_'))
  x1,y1,x2,y2=by;sh('input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(1.5)
  r=dump();assert find(r,'Son yenileme'),'yenile notu yok'
  print('ok',size)
sh('settings','put','global','window_animation_scale','0')
for s in ['1080x2400','720x1280']:check(s)
sh('wm','size','reset')
print('Sanal telefon: Yenile her iki ekran boyunda görünür, kaydırınca sabit kalır')
