import io, subprocess, time, pathlib, re, unicodedata, xml.etree.ElementTree as ET, csv
from PIL import Image, ImageChops, ImageStat
P='com.fkgame.quarryworks.test'
out=pathlib.Path('evidence');out.mkdir(exist_ok=True)
def adb(*args):return subprocess.check_output(['adb',*map(str,args)],stderr=subprocess.STDOUT)
def shot(path=None):
    im=Image.open(io.BytesIO(adb('exec-out','screencap','-p'))).convert('RGB')
    if path: im.save(out/path)
    return im
def normalized(s):
    return ''.join(c for c in unicodedata.normalize('NFKD',s).upper() if not unicodedata.combining(c)).replace('İ','I')
def ocr(im,box=None):
    if box: im=im.crop(box)
    im=im.resize((int(im.width*1.45),int(im.height*1.45)))
    im.save(out/'ocr-current.png')
    return normalized(subprocess.check_output(['tesseract',str(out/'ocr-current.png'),'stdout','-l','eng+tur','--psm','11'],stderr=subprocess.DEVNULL,timeout=18).decode(errors='ignore'))
def d(im,x,y):
    return int(x*im.width/1280),int(y*im.height/576)
def tap(im,x,y):adb('shell','input','tap',*d(im,x,y))
def hold(im,x,y,ms=1200):
    a,b=d(im,x,y)
    adb('shell','input','swipe',a,b,a,b,ms)
def visual(im):
    assert im.width>im.height and im.width/im.height>1.85, f'not landscape {im.size}'
    small=im.resize((96,54))
    assert sum(ImageStat.Stat(small).stddev)/3>12, 'blank screenshot'
def dismiss_visible_immersive_tutorial(im):
    # Disposable emulator only: explicitly click the visible first-run SystemUI
    # tutorial acknowledgment. Never alter real user settings or bypass permission.
    try:
        text=ocr(im)
    except subprocess.TimeoutExpired:
        return False
    if 'VIEWING' not in text or not ('FULL' in text or 'TO EXIT' in text):
        return False
    im.save(out/'android-system-immersive-tutorial.png')
    try:
        adb('shell','uiautomator','dump','/sdcard/quarry-fixture-window.xml')
        xml=adb('shell','cat','/sdcard/quarry-fixture-window.xml').decode(errors='ignore')
        for n in ET.fromstring(xml).iter('node'):
            label=normalized(n.get('text','')+' '+n.get('content-desc','')).strip()
            package=n.get('package','')
            if package=='com.android.systemui' and (label in ['GOT IT','OK','CONTINUE'] or 'GOT IT' in label):
                coords=list(map(int,re.findall(r'\d+',n.get('bounds',''))))
                if len(coords)==4:
                    adb('shell','input','tap',(coords[0]+coords[2])//2,(coords[1]+coords[3])//2)
                    print('Dismissed actual visible Android SystemUI tutorial:',label,flush=True)
                    return True
    except (subprocess.CalledProcessError,ET.ParseError):
        pass
    # Accessibility overlay can be absent from dump; use its actual visible OCR box.
    image=out/'android-system-immersive-tutorial.png'
    rows=list(csv.DictReader(io.StringIO(subprocess.check_output(['tesseract',str(image),'stdout','-l','eng','--psm','11','tsv'],stderr=subprocess.DEVNULL,timeout=18).decode(errors='ignore')),delimiter='\t'))
    for i,row in enumerate(rows):
        if normalized(row.get('text','')).strip()!='GOT':continue
        for n in rows[i+1:i+4]:
            if normalized(n.get('text','')).strip()=='IT' and n.get('line_num')==row.get('line_num') and n.get('block_num')==row.get('block_num'):
                x1,y1=int(row['left']),int(row['top'])
                x2,y2=int(n['left'])+int(n['width']),int(n['top'])+int(n['height'])
                adb('shell','input','tap',(x1+x2)//2,(y1+y2)//2)
                print('Dismissed on-screen Android fullscreen GOT IT OCR button',flush=True)
                return True
    return False
def wait_home():
    adb('shell','am','force-stop',P)
    adb('shell','monkey','-p',P,'1')
    for n in range(12):
        time.sleep(2)
        im=shot("launcher-latest.png")
        if im.width<im.height:continue
        if dismiss_visible_immersive_tutorial(im):
            time.sleep(1.0);continue
        try:
            text=ocr(im,(0,0,im.width//2,im.height))
        except subprocess.TimeoutExpired:continue
        if 'QUARRY' in text and 'WORKS' in text:
            visual(im);return im
    raise RuntimeError('normal launcher/menu failed')
def diff(a,b):
    assert a.size==b.size
    w,h=a.size
    crop=(int(w*.31),int(h*.22),int(w*.68),int(h*.78))
    return sum(ImageStat.Stat(ImageChops.difference(a.crop(crop),b.crop(crop))).mean)/3
adb('shell','wm','size','576x1280')
adb('shell','wm','density','160')
adb('shell','settings','put','global','window_animation_scale','0')
adb('shell','settings','put','global','transition_animation_scale','0')
adb('shell','logcat','-c')
home=wait_home();home.save(out/'home.png')
modes=[
 ('excavator','EKSKAVAT',716,161,1170,44,145,403),
 ('loader','YUKLEY',923,161,1170,44,145,403),
 ('dozer','BULDOZER',1130,161,1170,44,145,403),
 ('grader','GREYDER',716,290,1170,44,145,403),
 ('truck','TIR',923,290,1194,136,1200,504),
 ('forklift','FORKL',1130,290,1194,136,1200,504),
 ('mobile-crane','MOBIL',716,419,1071,36,90,462),
 ('tower-crane','KULE',923,419,1071,36,90,462),
 ('ship-crane','GEMI',1130,419,1071,36,90,462)]
for name,wanted,x,y,cx,cy,mx,my in modes:
    home=wait_home()
    tap(home,x,y)
    im=None
    for _ in range(10):
        time.sleep(1.5);frame=shot('mode-latest.png')
        try:
            t=ocr(frame,(0,0,frame.width//2,int(frame.height*.23)))
        except subprocess.TimeoutExpired:continue
        if wanted in t:
            im=frame;break
    assert im is not None,f'{name} actual mode not visible'
    visual(im);im.save(out/f'{name}.png')
    tap(im,cx,cy);time.sleep(1.2)
    cam=shot();visual(cam)
    assert diff(im,cam)>1.8,f'{name} camera did not change scene: {diff(im,cam)}'
    cam.save(out/f'{name}-camera.png')
    hold(cam,mx,my,1500);time.sleep(.5)
    moved=shot();visual(moved)
    assert diff(cam,moved)>0.22,f'{name} hold did not produce world change: {diff(cam,moved)}'
    print(name,'PASS actual menu launch/camera/hold pixels',round(diff(im,cam),2),round(diff(cam,moved),2),flush=True)
    moved.save(out/f'{name}-control.png')
logs=adb('logcat','-d','-s','godot').decode(errors='replace');(out/'godot.log').write_text(logs)
assert not re.search(r'SCRIPT ERROR|Parse Error|Failed to load script',logs),logs[-2000:]
(out/'ocr-current.png').unlink(missing_ok=True)
(out/'launcher-latest.png').unlink(missing_ok=True)
(out/'mode-latest.png').unlink(missing_ok=True)
print('ALL NINE ACTUAL ANDROID MODES PASS',flush=True)
