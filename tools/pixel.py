# Membuat sprite sheet pixel art: 4 frame 96x64 per adegan. Jalankan: python3 tools/pixel.py
from PIL import Image, ImageDraw
import random
W,H=96,64
INK=(34,24,40,255); SKIN=(242,188,140); SHADE=(204,138,100); HAIR=(122,62,38); HAIR2=(166,92,48)
TUNIC=(52,126,96); TUNIC2=(34,92,74); PANTS=(74,66,112); BOOT=(96,58,40); GOLD=(244,190,60)

def latar(malam,f):
    im=Image.new("RGBA",(W,H)); d=ImageDraw.Draw(im); r=random.Random(7)
    a,b=((26,24,66),(74,60,118)) if malam else ((96,164,224),(198,232,240))
    for y in range(H):
        t=min(1,(y//4*4)/44); d.line([(0,y),(W,y)],fill=tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3)))
    if malam:
        for i in range(22): d.point((r.randrange(W),r.randrange(28)),fill=(255,244,190) if (i+f)%4 else (150,140,190))
        d.ellipse([76,5,86,15],fill=(250,236,180)); d.ellipse([73,3,82,12],fill=a)
    else:
        for x,y in ((12,9),(62,15)):
            x+=f
            d.ellipse([x,y,x+12,y+5],fill="white"); d.ellipse([x+5,y-3,x+16,y+4],fill="white")
    for px,py,c in ((18,22,(100,112,150)),(56,16,(84,96,138)),(88,26,(108,120,158))):
        d.polygon([(px-30,48),(px,py),(px+30,48)],fill=c)
        d.polygon([(px-7,py+6),(px,py),(px+7,py+6),(px+3,py+5),(px,py+8),(px-3,py+5)],fill=(236,242,250))
    for x in (3,11,19,77,85,93):
        top=28+r.randrange(7)
        for k in range(4):
            y=top+k*5; d.polygon([(x-3-k,y+7),(x,y),(x+3+k,y+7)],fill=(38,96,70) if k%2 else (30,80,62))
    d.rectangle([0,50,W,H],fill=(96,158,70)); d.rectangle([0,50,W,51],fill=(148,200,86))
    for _ in range(90): d.point((r.randrange(W),r.randrange(52,H)),fill=r.choice([(70,128,58),(132,186,80),(70,128,58),(240,226,120)]))
    return im

def garis(layer):
    a=layer.split()[3]; o=Image.new("RGBA",layer.size)
    for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
        s=Image.new("L",layer.size); s.paste(a,(dx,dy)); o.paste(INK,(0,0),s)
    o.alpha_composite(layer); return o

def hero(d,x,y,tangan,kaki=0,tutup=False,mulut=False):
    # x = tengah badan, y = puncak kepala
    for s,geser in ((-1,kaki),(1,-kaki)):
        fx=x+s*3+geser
        d.line([(x+s*2,y+23),(fx,y+29)],fill=PANTS,width=3); d.rectangle([fx-2,y+29,fx+2,y+31],fill=BOOT)
    d.polygon([(x-5,y+13),(x+5,y+13),(x+6,y+24),(x-6,y+24)],fill=TUNIC)
    d.rectangle([x+2,y+14,x+4,y+23],fill=TUNIC2); d.line([(x-5,y+20),(x+5,y+20)],fill=BOOT); d.point((x,y+20),fill=GOLD)
    d.ellipse([x-7,y,x+7,y+13],fill=SKIN)
    d.pieslice([x-8,y-2,x+8,y+12],180,360,fill=HAIR); d.rectangle([x-8,y+4,x-6,y+8],fill=HAIR); d.rectangle([x+6,y+4,x+8,y+8],fill=HAIR)
    d.line([(x-4,y),(x+1,y-1)],fill=HAIR2); d.polygon([(x-6,y+4),(x+1,y+4),(x-3,y+6)],fill=HAIR)
    for e in (-3,3):
        if tutup: d.line([(x+e-1,y+8),(x+e+1,y+8)],fill=INK)
        else: d.rectangle([x+e,y+7,x+e,y+8],fill=INK)
    d.line([(x-1,y+11),(x+1,y+11)],fill=SHADE)
    if mulut: d.rectangle([x-1,y+10,x+1,y+12],fill=(130,50,60))
    for s,(hx,hy) in zip((-1,1),tangan):
        d.line([(x+s*5,y+15),(x+hx,y+hy)],fill=TUNIC2,width=3); d.ellipse([x+hx-1,y+hy-1,x+hx+1,y+hy+1],fill=SKIN)

def adegan(n,f):
    bg=latar(n=="tidur",f); c=Image.new("RGBA",(W,H)); d=ImageDraw.Draw(c)
    b=(0,1,0,1)[f]; x,y=48,23+b; samping=[(-9,22),(9,22)]
    if n=="angkat":
        h=(14,6,-5,6)[f]; hero(d,x,23,[(-11,h),(11,h)],mulut=f==2)
        d.line([(x-22,23+h),(x+22,23+h)],fill=(190,196,210),width=2)
        for px in (x-22,x+22): d.ellipse([px-4,17+h,px+4,29+h],fill=(70,74,92)); d.point((px-1,20+h),fill="white")
    elif n=="jalan":
        k=(3,0,-3,0)[f]; hero(d,x,y,[(-8-k,21),(8+k,21)],kaki=k)
        for i in range(3): d.ellipse([30-i*7-f*2,52,33-i*7-f*2,54],fill=(214,196,150))
    elif n=="baca":
        hero(d,x,y,[(-7,20),(7,20)],tutup=f==3)
        d.polygon([(x-10,y+16),(x,y+19),(x+10,y+16),(x+10,y+24),(x,y+26),(x-10,y+24)],fill=(250,240,210))
        d.line([(x,y+19),(x,y+26)],fill=(150,70,60))
        for k in (20,22): d.line([(x-8,y+k-1),(x-3,y+k)],fill=SHADE); d.line([(x+3,y+k),(x+8,y+k-1)],fill=SHADE)
        if f==1: d.polygon([(x,y+19),(x+4,y+13),(x+2,y+20)],fill="white")
    elif n=="minum":
        up=f in (1,2); hero(d,x,23,[(-9,22),(4,11) if up else (9,19)],tutup=up)
        cx,cy=(x+4,31) if up else (x+10,39)
        d.polygon([(cx-3,cy),(cx+3,cy),(cx+2,cy+7),(cx-2,cy+7)],fill=(120,200,240)); d.line([(cx-3,cy),(cx+3,cy)],fill="white")
    elif n=="sapu":
        k=(-6,0,6,0)[f]; hero(d,x,y,[(2+k//2,18),(8+k//2,21)])
        d.line([(x+k//2,y+14),(x+16+k,53)],fill=BOOT,width=2)
        d.polygon([(x+13+k,51),(x+19+k,51),(x+23+k,57),(x+10+k,57)],fill=GOLD)
        for i in range(3): d.point((x+25+k+i*3,55-(i+f)%3*2),fill=(230,220,190))
    elif n=="sapa":
        hero(d,30,y,[(-9,22),((11,8),(13,5))[f%2]],mulut=f%2==0)
        hero(d,68,24-b,[((-11,10),(-13,7))[f%2],(9,22)],mulut=f%2==1)
        hx,hy=49,14-b
        d.ellipse([hx-4,hy,hx,hy+4],fill=(232,80,104)); d.ellipse([hx,hy,hx+4,hy+4],fill=(232,80,104)); d.polygon([(hx-4,hy+2),(hx+4,hy+2),(hx,hy+7)],fill=(232,80,104))
    elif n=="napas":
        yy=27-b*2; hero(d,x,yy,[(-12,21),(12,21)],tutup=True)
        d.rectangle([x-9,yy+24,x+9,yy+32],fill=(0,0,0,0)); d.ellipse([x-13,yy+23,x+13,yy+30],fill=PANTS)
        r=f*3
        for dx,dy in ((-16-r,8),(16+r,8),(0,-6-r)): d.point((x+dx,yy+dy),fill=(255,250,190)); d.point((x+dx+1,yy+dy),fill=(255,250,190))
    elif n=="koin":
        hero(d,40,y,[(-9,21),(12,18)])
        d.rounded_rectangle([58,42,74,55],5,fill=(226,128,150)); d.line([(63,42),(69,42)],fill=INK); d.ellipse([71,46,77,51],fill=(240,160,176))
        cy=18+f*6; d.ellipse([62,cy,70,cy+8],fill=GOLD); d.line([(66,cy+2),(66,cy+6)],fill=(170,120,30))
    else:
        d.rounded_rectangle([20,42,76,56],3,fill=(150,98,60)); d.ellipse([23,34,41,46],fill="white")
        d.ellipse([26,30,40,44],fill=SKIN); d.pieslice([24,28,42,44],150,330,fill=HAIR)
        d.line([(31,38),(33,38)],fill=INK); d.line([(36,38),(38,38)],fill=INK)
        d.rounded_rectangle([38,38-b,76,53],6,fill=TUNIC); d.line([(40,43-b),(73,43-b)],fill=(226,236,200),width=2)
        for i in range(3):
            if i<=f: zx,zy=44+i*9,27-i*8; d.line([(zx,zy),(zx+4,zy),(zx,zy+4),(zx+4,zy+4)],fill="white")
    bg.alpha_composite(garis(c)); return bg

NAMA=["angkat","jalan","baca","minum","sapu","sapa","napas","koin","tidur"]
for n in NAMA:
    s=Image.new("RGBA",(W*4,H))
    for f in range(4): s.paste(adegan(n,f),(W*f,0))
    s.save(f"app/src/main/assets/pixel/{n}.png")
