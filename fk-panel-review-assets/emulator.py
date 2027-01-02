#!/usr/bin/env python3
"""Run real FK Panel debug APK on an ephemeral emulator, no live account or data."""
from pathlib import Path
import io, re, shlex, subprocess as sp, time, unicodedata, xml.etree.ElementTree as ET
from PIL import Image
ROOT=Path("fk-panel-review-assets/out")
ROOT.mkdir(parents=True, exist_ok=True)
PKG="com.fatihkoc.fkpanel"
ACT=PKG+"/com.fatihkoc.playpanel.MainActivity"
PIN="2468" # synthetic emulator-only device PIN; not an app credential or real account.
def adb(*args,check=True,timeout=40):
    return sp.run(["adb",*args],check=check,stdout=sp.PIPE,stderr=sp.PIPE,timeout=timeout).stdout
def shell(command,check=True):
    return adb("shell",command,check=check).decode(errors="replace")
def nodes():
    try:
        shell("uiautomator dump /sdcard/fkpanel-ui.xml")
        return list(ET.fromstring(adb("exec-out","cat","/sdcard/fkpanel-ui.xml")).iter("node"))
    except (sp.SubprocessError,ET.ParseError,ValueError):
        return []
def visible_text(ns):
    return " ".join(n.get("text","") for n in ns)
def norm(value):
    return "".join(c for c in unicodedata.normalize("NFKD",value.casefold().replace("ı","i")) if not unicodedata.combining(c)).strip()
def matches(n,label):
    return norm(n.get("text",""))==norm(label) or norm(n.get("content-desc",""))==norm(label)
def wait_node(label, timeout=50):
    end=time.monotonic()+timeout
    while time.monotonic()<end:
        for n in nodes():
            if matches(n,label):
                return n
        time.sleep(1)
    raise AssertionError("Visible control missing: "+label+"; current labels: "+visible_text(nodes())[:1000])
def wait_text(needle, timeout=50):
    end=time.monotonic()+timeout
    while time.monotonic()<end:
        s=visible_text(nodes())
        if needle in s:
            return s
        time.sleep(1)
    raise AssertionError("Expected UI text missing: "+needle)
def tap_node(n):
    x1,y1,x2,y2=map(int,re.findall(r"[0-9]+",n.get("bounds")))
    shell(f"input tap {(x1+x2)//2} {(y1+y2)//2}")
def tap(label):
    tap_node(wait_node(label))
def scroll_for(label):
    for _ in range(7):
        for n in nodes():
            if matches(n,label):
                b=n.get("bounds","")
                coords=list(map(int,re.findall(r"[0-9]+",b)))
                if len(coords)==4 and coords[3]-coords[1]>20 and 60<(coords[1]+coords[3])/2<2260:
                    return n
        shell("input swipe 500 1720 500 600 450")
        time.sleep(.6)
    raise AssertionError("Scrollable control missing: "+label)
def snap(name,screen,review=False):
    text=wait_text(screen)
    assert "SANAL TELEFON DENEMESİ" not in text and "TEST VERİSİ" not in text
    assert ("VERİ YOK · BAĞLANTI AYRI" if review else "FIREBASE BAĞLI DEĞİL") in text, "No-data state must remain visible"
    image=Image.open(io.BytesIO(adb("exec-out","screencap","-p"))).convert("RGB")
    assert min(image.size)>=720, image.size
    assert len(image.getcolors(maxcolors=1000000) or [])>=100, "Black/blank secure screenshot"
    image.save(ROOT/(name+"-raw.png"))
    w,h=image.size
    want=max(w,round(h*9/16))
    if want>w:
        canvas=Image.new("RGB",(want,h),"#07111e")
        canvas.paste(image,((want-w)//2,0))
        image=canvas
    image.save(ROOT/(name+".png"))
    print(name, "real emulator UI",w,h,"store size",image.size,flush=True)
def enter_pin():
    for _ in range(12):
        ns=nodes()
        for n in ns:
            if n.get("class")=="android.widget.EditText":
                tap_node(n)
                shell("input text "+PIN)
                shell("input keyevent KEYCODE_ENTER")
                time.sleep(2)
                return
        time.sleep(1)
    shell("input text "+PIN)
    shell("input keyevent KEYCODE_ENTER")
def setup():
    shell("settings put system screen_off_timeout 1800000")
    shell("wm size 1080x2400")
    shell("wm density 420")
    shell("input keyevent KEYCODE_WAKEUP",check=False)
    shell("wm dismiss-keyguard",check=False)
    print(shell("locksettings set-pin "+PIN).strip(),flush=True)
    shell("am force-stop com.google.android.apps.nexuslauncher",check=False)
    shell("am start -W -n "+ACT)
    time.sleep(3)
    # onCreate automatically invokes real Android credential confirmation.
    enter_pin()
    try:
        wait_text("FIREBASE BAĞLI DEĞİL",15)
    except AssertionError:
        current=visible_text(nodes())
        if "Pixel Launcher" in current and "responding" in current:
            tap("Close app")
            shell("am force-stop com.google.android.apps.nexuslauncher",check=False)
            shell("am start -W -n "+ACT)
            time.sleep(3)
            enter_pin()
        else:
            tap("Kilidi aç")
            time.sleep(1)
            enter_pin()
        wait_text("FIREBASE BAĞLI DEĞİL")
    wait_text("FK PANEL")
setup()
snap("01-ozet","FK PANEL")
tap("Uygulamalar")
snap("02-uygulamalar","Uygulama listesi")
tap("ARENA ayrıntı")
snap("03-ayrinti","com.fatihkoc.arena.mobile")
tap("Ayarlar")
snap("04-ayarlar","Veri kaynakları")
scroll_for("Gizlilik politikası")
scroll_for("Hesap ve veri silme isteği")
# Both public request links are in the real settings view; no external site is opened.
print("Privacy and account/data-deletion request controls found",flush=True)
# Isolated real review UI. No QA fixture numbers or account credential in CI.
tap("İnceleme")
snap("05-inceleme","İnceleme çalışma alanı",review=True)
tap("İnceleme hesabıyla giriş")
wait_text("Ayrı inceleme hesabı")
tap("Vazgeç")
wait_text("VERİ YOK · BAĞLANTI AYRI")
# Use actual document picker: the only input is a genuinely empty labelled JSON.
empty='{"schema":1,"mode":"fixture","capturedAt":"2026-01-01T00:00:00Z","apps":[]}'
shell("mkdir -p /sdcard/Download")
shell("printf %s "+shlex.quote(empty)+" > /sdcard/Download/fk-panel-empty.json")
tap_node(scroll_for("Boş rapor içe aktar"))
tap("JSON dosyası seç")
try:
    tap_node(wait_node("fk-panel-empty.json",8))
except AssertionError:
    try:
        tap_node(wait_node("Downloads",8))
    except AssertionError:
        for title in ("Show roots","Open from","Open navigation drawer"):
            try:
                tap_node(wait_node(title,5))
                break
            except AssertionError:
                continue
        tap("Downloads")
    tap("fk-panel-empty.json")
wait_text("Bu dosya ölçüm, kişi ve sahip verisi içermez")
tap("Kaydet")
wait_text("Boş inceleme raporu kayıtlı")
# Switching back to normal owner summary must not import review-local data.
tap("Özet")
text=wait_text("FIREBASE BAĞLI DEĞİL")
assert "TEST VERİSİ" not in text, "Review file leaked into owner display"
tap("İnceleme")
wait_text("Boş inceleme raporu kayıtlı")
tap_node(scroll_for("Yerel inceleme raporunu sil"))
tap("Sil")
wait_text("Yerel inceleme raporu yok")
print("Real emulator passed: Android PIN gate, owner navigation, isolated review UI, credential dialog, actual empty JSON import/deletion, no cross-workspace local data. Live review sign-in not attempted because source-only CI has no private credentials/config.",flush=True)
