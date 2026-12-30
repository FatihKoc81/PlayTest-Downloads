import subprocess as s,time,xml.etree.ElementTree as E,re,pathlib
D=pathlib.Path('preview141');D.mkdir(exist_ok=True)
def adb(*x):return s.check_output(['adb',*x],timeout=50)
def sh(*x):return adb('shell',*x)
def view(v):
 for _ in range(12):
  sh('uiautomator','dump','/sdcard/preview141.xml');root=E.fromstring(adb('exec-out','cat','/sdcard/preview141.xml'))
  for n in root.iter('node'):
   if n.get('text')==v or n.get('content-desc')==v:return n
  time.sleep(.5)
 raise AssertionError('Missing '+v)
def tap(v):
 p=list(map(int,re.findall(r'\d+',view(v).get('bounds'))));sh('input','tap',str((p[0]+p[2])//2),str((p[1]+p[3])//2));time.sleep(1)
def shot(n):(D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
P='com.fatihkoc.testersqajournal.testbuild';A=P+'/com.fatihkoc.testersqajournal.MainActivity';CHECK='18 yaşımdayım veya daha büyüğüm · Koşulları kabul ediyorum'
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable');sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');adb('install','new.apk')
for density in (480,400):
 sh('wm','size','1080x2400');sh('wm','density',str(density));sh('pm','clear',P);sh('am','start','-W','-n',A);time.sleep(2);shot('fresh-signin-'+str(density));view('Hesabını oluştur');view('Türkçe');view('Gizlilik ve koşullar');assert view(CHECK).get('checked')=='false';tap('Kayıt ol');time.sleep(1);shot('fresh-register-'+str(density));view('Şifreyi doğrula');view('Gizlilik ve koşullar')
print('PASS actual fixed fresh sign-in/register native 360/432 previews; zero network')
