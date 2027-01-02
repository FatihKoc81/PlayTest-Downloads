#!/usr/bin/env python3
"""Faithful store icon from ic_panel.xml geometry and original feature graphic."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
OUT=Path("fk-panel-review-assets/out"); OUT.mkdir(parents=True,exist_ok=True)
S=2048
icon=Image.new("RGB",(S,S),"#0C1728");d=ImageDraw.Draw(icon)
def pt(x,y):return round(x*S/108),round(y*S/108)
def thick(points,color,width):
    p=[pt(*x) for x in points];w=round(width*S/108)
    d.line(p,fill=color,width=w,joint="curve")
    for x,y in p: d.ellipse((x-w//2,y-w//2,x+w//2,y+w//2),fill=color)
thick([(22,80),(22,32)],"#1AD7B7",5)
thick([(22,80),(86,80)],"#1AD7B7",5)
for a,b,c,e in [(31,61,44,75),(50,48,63,75),(69,32,82,75)]:
    d.rectangle((*pt(a,b),*pt(c,e)), fill="#1AD7B7")
thick([(31,48),(49,40),(66,30),(82,17)],"#71A7FF",3)
icon=icon.resize((512,512),Image.Resampling.LANCZOS)
icon.save(OUT/"FK-Panel-icon-512.png")
# Feature graphic: no numbers, metrics, or screenshot simulation.
W,H=1024,500
f=Image.new("RGB",(W,H)); p=f.load()
for y in range(H):
    for x in range(W):
        glow=max(0,1-(((x-778)/620)**2+((y-230)/450)**2)**.5)
        p[x,y]=(round(7+8*glow),round(17+25*glow),round(30+35*glow))
d=ImageDraw.Draw(f)
d.rounded_rectangle((640,86,968,414),radius=48,fill="#0C1728",outline="#264964",width=3)
f.paste(icon.resize((276,276),Image.Resampling.LANCZOS),(666,112))
reg="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf";bold="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
def ft(path,size):return ImageFont.truetype(path,size)
d.rounded_rectangle((62,105,114,112),radius=3,fill="#1AD7B7")
d.text((62,132),"FK Panel",font=ft(bold,83),fill="#f3f7ff")
d.text((66,253),"Özel sahip kontrol merkezi",font=ft(reg,28),fill="#b7c7db")
d.text((66,308),"Uygulama ölçümleri ve raporlar",font=ft(reg,25),fill="#71A7FF")
f.save(OUT/"FK-Panel-feature-1024x500.png")
print("Store icon and feature graphic rendered, no metric values.",flush=True)
