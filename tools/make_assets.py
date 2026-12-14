#!/usr/bin/env python3
import sys
from pathlib import Path
from PIL import Image, ImageDraw
import qrcode

S = 1024
def lerp(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))
def gradient(size, c1=(139,92,246), c2=(217,70,239)):
    img = Image.new("RGB",(size,size)); px=img.load()
    for y in range(size):
        for x in range(size):
            px[x,y]=lerp(c1,c2,(x+y)/(2*size))
    return img

def gamepad(d, size, scale=1.0, body=(255,255,255,255), detail=(124,58,237,255)):
    # centered gamepad occupying scale fraction
    def X(v): return (0.5+(v-0.5)*scale)*size
    def Y(v): return (0.5+(v-0.5)*scale)*size
    # handles
    d.ellipse([X(0.10),Y(0.42),X(0.38),Y(0.78)], fill=body)
    d.ellipse([X(0.62),Y(0.42),X(0.90),Y(0.78)], fill=body)
    # body
    d.rounded_rectangle([X(0.14),Y(0.30),X(0.86),Y(0.68)], radius=int(0.16*scale*size), fill=body)
    # d-pad cross
    cx,cy=X(0.32),Y(0.49); a=0.045*scale*size; l=0.11*scale*size
    d.rounded_rectangle([cx-a,cy-l,cx+a,cy+l], radius=int(a*0.5), fill=detail)
    d.rounded_rectangle([cx-l,cy-a,cx+l,cy+a], radius=int(a*0.5), fill=detail)
    # buttons
    for bx,by in [(0.68,0.40),(0.77,0.49),(0.68,0.58),(0.59,0.49)]:
        r=0.035*scale*size
        d.ellipse([X(bx)-r,Y(by)-r,X(bx)+r,Y(by)+r], fill=detail)
    # center dot
    r=0.022*scale*size
    d.ellipse([X(0.5)-r,Y(0.49)-r,X(0.5)+r,Y(0.49)+r], fill=detail)

ROOT = Path(__file__).resolve().parent.parent
ctrl_res = ROOT/"lil-controller/app/res"
legacy = Image.new("RGBA",(S,S),(0,0,0,0))
mask = Image.new("L",(S,S),0)
ImageDraw.Draw(mask).rounded_rectangle([0,0,S,S],radius=S//5,fill=255)
legacy.paste(gradient(S),(0,0),mask)
gamepad(ImageDraw.Draw(legacy),S,scale=0.92)
dens={"mdpi":48,"hdpi":72,"xhdpi":96,"xxhdpi":144,"xxxhdpi":192}
for n,px in dens.items():
    d=ctrl_res/f"mipmap-{n}"; d.mkdir(parents=True,exist_ok=True)
    legacy.resize((px,px),Image.LANCZOS).save(d/"ic_launcher.png")
    legacy.resize((px,px),Image.LANCZOS).save(d/"ic_launcher_round.png")
fg=Image.new("RGBA",(432,432),(0,0,0,0)); gamepad(ImageDraw.Draw(fg),432,scale=0.78)
bg=gradient(432).convert("RGBA")
for n in dens:
    fg.save(ctrl_res/f"mipmap-{n}"/"ic_launcher_foreground.png")
    bg.save(ctrl_res/f"mipmap-{n}"/"ic_launcher_background.png")
anydpi=ctrl_res/"mipmap-anydpi-v26"; anydpi.mkdir(parents=True,exist_ok=True)
xml='''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
'''
(anydpi/"ic_launcher.xml").write_text(xml)
(anydpi/"ic_launcher_round.xml").write_text(xml)
legacy.resize((512,512),Image.LANCZOS).save(ROOT/"lil-controller/icon-512.png")

# QR para o Lil TV
url="https://github.com/robyy2k/lil-tv/releases/latest/download/LilController.apk"
qr=qrcode.QRCode(error_correction=qrcode.constants.ERROR_CORRECT_M, border=2, box_size=20)
qr.add_data(url); qr.make(fit=True)
img=qr.make_image(fill_color="black",back_color="white").convert("RGB")
img=img.resize((1024,1024),Image.NEAREST)
out=ROOT/"lil-tv/res/drawable-nodpi"
out.mkdir(parents=True,exist_ok=True)
img.save(out/"qr_lil_controller.png")
print("assets ok", img.size)

# Icone do Lil TV (so gera se nao existir, ex.: checkout limpo do CI)
tv_icon = ROOT/"lil-tv/res/drawable/icon.png"
if not tv_icon.exists():
    tv = Image.new("RGBA",(512,512),(0,0,0,0))
    m = Image.new("L",(512,512),0)
    ImageDraw.Draw(m).rounded_rectangle([0,0,512,512],radius=100,fill=255)
    tv.paste(gradient(512,(30,41,59),(124,58,237)),(0,0),m)
    d = ImageDraw.Draw(tv)
    d.rounded_rectangle([96,150,416,362],radius=36,outline=(255,255,255,255),width=28)
    d.polygon([(226,205),(226,307),(322,256)],fill=(255,255,255,255))
    tv.save(tv_icon)

# Lil TV Lite: icone + QR (checkout limpo do CI)
lite_icon = ROOT/"lil-tv-lite/res/drawable/icon.png"
if not lite_icon.exists():
    lite_icon.parent.mkdir(parents=True, exist_ok=True)
    tv = Image.new("RGBA",(512,512),(0,0,0,0))
    m = Image.new("L",(512,512),0)
    ImageDraw.Draw(m).rounded_rectangle([0,0,512,512],radius=100,fill=255)
    tv.paste(gradient(512,(30,27,75),(124,58,237)),(0,0),m)
    d = ImageDraw.Draw(tv)
    d.rounded_rectangle([96,150,416,362],radius=28,fill=(255,255,255,255))
    d.polygon([(226,205),(226,307),(316,256)],fill=(124,58,237,255))
    tv.save(lite_icon)
lite_qr = ROOT/"lil-tv-lite/res/drawable-nodpi/qr_lil_controller.png"
if not lite_qr.exists():
    lite_qr.parent.mkdir(parents=True, exist_ok=True)
    img.save(lite_qr)

# TV ao vivo: icone + banner
tvv_icon = ROOT/"tv-ao-vivo/res/drawable-xhdpi/icon.png"
if not tvv_icon.exists():
    tvv_icon.parent.mkdir(parents=True, exist_ok=True)
    tv = Image.new("RGBA",(512,512),(0,0,0,0))
    m = Image.new("L",(512,512),0)
    ImageDraw.Draw(m).rounded_rectangle([0,0,512,512],radius=100,fill=255)
    tv.paste(gradient(512,(185,28,28),(239,68,68)),(0,0),m)
    d = ImageDraw.Draw(tv)
    d.rounded_rectangle([96,150,416,362],radius=28,fill=(255,255,255,255))
    d.polygon([(226,205),(226,307),(316,256)],fill=(220,38,38,255))
    tv.resize((96,96),Image.LANCZOS).save(tvv_icon)
    banner = Image.new("RGB",(320,180),(10,10,14))
    bd = ImageDraw.Draw(banner)
    bd.rounded_rectangle([60,40,260,140],radius=16,fill=(220,38,38))
    bd.polygon([(145,70),(145,110),(180,90)],fill=(255,255,255))
    banner.save(ROOT/"tv-ao-vivo/res/drawable-xhdpi/banner.png")
print("lite/tv assets ok")
