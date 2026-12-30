
import subprocess as s,time,xml.etree.ElementTree as E,re,pathlib
D=pathlib.Path('preview');D.mkdir(exist_ok=True)
def adb(*x):return s.check_output(['adb',*x],timeout=50)
def sh(*x):return adb('shell',*x)
def view(v):
 for _ in range(10):
  sh('uiautomator','dump','/sdcard/preview.xml');root=E.fromstring(adb('exec-out','cat','/sdcard/preview.xml'))
  for n in root.iter('node'):
   if n.get('text')==v or n.get('content-desc')==v:return n
  time.sleep(.5)
 raise AssertionError('Missing '+v)
def tap(v):
 p=list(map(int,re.findall(r'\d+',view(v).get('bounds'))));sh('input','tap',str((p[0]+p[2])//2),str((p[1]+p[3])//2));time.sleep(1)
def shot(n):(D/(n+'.png')).write_bytes(adb('exec-out','screencap','-p'))
P='com.fatihkoc.testersqajournal.testbuild';A=P+'/com.fatihkoc.testersqajournal.MainActivity'
import glob
apk=glob.glob('code/app/build/outputs/apk/debug/*.apk')[0]
sh('cmd','connectivity','airplane-mode','enable');sh('svc','wifi','disable');sh('svc','data','disable');sh('input','keyevent','KEYCODE_WAKEUP');sh('wm','dismiss-keyguard');sh('input','keyevent','82');adb('install',apk)
for density in (480,400):
 sh('wm','size','1080x2400');sh('wm','density',str(density));sh('pm','clear',P);sh('am','start','-W','-n',A);time.sleep(2)
 view('Hesabını oluştur');view('Giriş yap');shot('default-signin-'+str(density));view('Deutsch');view('Türkçe');view('English');tap('Kayıt ol');view('Hesabını oluştur');shot('register-'+str(density))
 tap('Deutsch');view('Erstelle dein Konto');view('Mit Google fortfahren');shot('register-german-'+str(density));sh('am','force-stop',P);sh('am','start','-W','-n',A);time.sleep(2);view('Erstelle dein Konto')
print('PASS real language selector preview TR DE and persisted German choice, offline only')
