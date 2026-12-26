# Membuat sprite sheet pixel art: 8 frame 192x128 per adegan. Jalankan: python3 tools/pixel.py
from PIL import Image, ImageDraw
import random, math
W,H=96,64
INK=(34,24,40,255); SKIN=(242,188,140); SHADE=(204,138,100); HAIR=(122,62,38); HAIR2=(166,92,48)
TUNIC=(52,126,96); TUNIC2=(34,92,74); PANTS=(74,66,112); BOOT=(96,58,40); GOLD=(244,190,60)

def mix(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))
def terang(c,n): return tuple(max(0,min(255,v+n)) for v in c[:3])+(255,)

class S:
    """Menggambar properti dengan koordinat 96x64 pada kanvas 192x128."""
    def __init__(s,d): s.d=d
    def __getattr__(s,nama):
        def g(xy,*a,**k):
            if isinstance(xy[0],(tuple,list)): xy=[(x*2,y*2) for x,y in xy]
            else: xy=[v*2 for v in xy]
            if nama=="point": x,y=xy; return s.d.rectangle([x,y,x+1,y+1],**k)
            if "width" in k: k["width"]*=2
            if nama=="rounded_rectangle": a=(a[0]*2,)
            return getattr(s.d,nama)(xy,*a,**k)
        return g

def latar(waktu,f):
    malam=waktu=="malam"
    im=Image.new("RGBA",(192,128)); d=ImageDraw.Draw(im); r=random.Random(7)
    atas,bawah=((20,18,56),(96,70,128)) if malam else ((78,142,214),(214,238,236))
    if waktu=="senja": atas,bawah=(84,62,132),(255,172,112)
    for y in range(92):
        for x in range(192):
            t=y/92*9; i=int(t)+((t%1)>[0.2,0.7,0.95,0.45][(x%2)+(y%2)*2])
            im.putpixel((x,y),mix(atas,bawah,min(1,i/9))+(255,))
    if malam:
        for i in range(60):
            x,y=r.randrange(192),r.randrange(54); c=(255,244,190) if (i+f)%4 else (140,130,185)
            d.point((x,y),fill=c)
            if i%11==0: d.line([(x-2,y),(x+2,y)],fill=c); d.line([(x,y-2),(x,y+2)],fill=c)
        d.ellipse([150,8,174,32],fill=(250,236,180))
        for x,y,q in ((158,14,4),(165,23,3),(155,24,2)): d.ellipse([x,y,x+q,y+q],fill=(222,204,150))
    else:
        d.ellipse([158,8,176,26],fill=(255,236,150))
        for x,y in ((20,18),(112,30),(76,8)):
            x+=f
            for dx,dy,w,h,c in ((0,4,24,11,(208,226,244)),(8,-3,20,15,(244,250,255)),(18,3,22,12,(244,250,255)),(5,3,26,9,(255,255,255))):
                d.ellipse([x+dx,y+dy,x+dx+w,y+dy+h],fill=c)
    for px,py,lebar,c in ((34,44,60,(128,140,180)),(150,50,56,(122,134,174)),(108,30,68,(96,108,152))):
        if malam: c=mix(c,(30,24,70),0.45)
        d.polygon([(px-lebar,96),(px,py),(px+lebar,96)],fill=c)
        d.polygon([(px,py),(px+lebar,96),(px+lebar//4,96),(px+4,py+22),(px-3,py+12)],fill=mix(c,(30,30,70),0.28))
        salju=(200,206,232) if malam else (240,246,252)
        d.polygon([(px-13,py+13),(px,py),(px+13,py+13),(px+7,py+11),(px+3,py+18),(px-2,py+12),(px-7,py+16)],fill=salju)
        for _ in range(45):
            y=r.randrange(py+18,92); x=px+r.randrange(-(y-py),(y-py))*lebar//70
            d.line([(x,y),(x+2,y+1)],fill=mix(c,(255,255,255),0.16))
    for x in range(-4,200,11): d.ellipse([x-9,82+r.randrange(6),x+9,104],fill=(46,104,92))
    for x,top in ((8,50),(24,62),(3,70),(40,74),(154,72),(170,54),(188,64)):
        d.rectangle([x-2,92,x+1,101],fill=(84,56,44))
        for k in range(5):
            y=top+k*8; w=6+k*3
            d.polygon([(x-w,y+13),(x,y),(x+w,y+13),(x+w//2,y+11),(x,y+14),(x-w//2,y+11)],fill=(40,108,74))
            d.polygon([(x,y),(x+w,y+13),(x+w//2,y+11),(x,y+14)],fill=(26,78,66))
            d.line([(x-w+3,y+11),(x-2,y+3)],fill=(84,150,82))
    d.rectangle([0,99,192,128],fill=(92,154,68)); d.rectangle([0,99,192,101],fill=(160,210,90))
    d.ellipse([34,100,158,122],fill=(178,146,98)); d.ellipse([42,101,150,117],fill=(198,168,114))
    for _ in range(330):
        x,y=r.randrange(192),r.randrange(102,128); c=im.getpixel((x,y))
        d.line([(x,y),(x+r.choice((-1,0,1)),y-r.randrange(1,4))],fill=terang(c,r.choice((-28,24))))
    for _ in range(16):
        x,y=r.choice((r.randrange(4,36),r.randrange(156,188))),r.randrange(106,124)
        d.line([(x,y),(x,y+3)],fill=(54,110,54))
        for dx,dy in ((-1,0),(1,0),(0,-1),(0,1)): d.point((x+dx,y+dy),fill=r.choice(((250,250,250),(244,130,150),(250,210,70))))
        d.point((x,y),fill=(250,190,50))
    for x,y in ((30,112),(164,104),(140,122)):
        d.ellipse([x,y,x+11,y+7],fill=(120,122,136)); d.ellipse([x+2,y+1,x+7,y+3],fill=(174,178,190))
    if malam: im=Image.blend(im,Image.new("RGBA",im.size,(16,14,52,255)),0.2)
    return im

def garis(layer):
    p=layer.load(); hasil=layer.copy(); q=hasil.load(); w,h=layer.size
    ada=lambda x,y: 0<=x<w and 0<=y<h and p[x,y][3]>0
    for y in range(h):
        for x in range(w):
            if not p[x,y][3]: continue
            if not ada(x-2,y-2): q[x,y]=terang(p[x,y],30)
            elif not ada(x+2,y+2) or not ada(x+3,y): q[x,y]=terang(p[x,y],-34)
    a=hasil.split()[3]; o=Image.new("RGBA",layer.size)
    for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
        s=Image.new("L",layer.size); s.paste(a,(dx,dy)); o.paste(INK,(0,0),s)
    o.alpha_composite(hasil); return o

def hero(prop,x,y,tangan,kaki=0,tutup=False,mulut=False):
    d=prop.d; X,Y=x*2,y*2
    for s,geser in ((-1,kaki*2),(1,-kaki*2)):
        fx=X+s*6+geser
        d.line([(X+s*4,Y+46),(fx,Y+58)],fill=PANTS,width=7); d.line([(X+s*4+2,Y+47),(fx+2,Y+56)],fill=(54,42,86),width=2)
        d.rounded_rectangle([fx-5,Y+56,fx+5,Y+64],3,fill=BOOT); d.line([(fx-4,Y+57),(fx+4,Y+57)],fill=(190,140,90),width=2)
        d.line([(fx-5,Y+63),(fx+5,Y+63)],fill=(50,30,24))
    d.polygon([(X-10,Y+26),(X+10,Y+26),(X+13,Y+49),(X+4,Y+47),(X,Y+50),(X-4,Y+47),(X-13,Y+49)],fill=TUNIC)
    d.polygon([(X+4,Y+28),(X+10,Y+27),(X+13,Y+48),(X+6,Y+47)],fill=TUNIC2)
    d.line([(X-6,Y+42),(X-7,Y+47)],fill=TUNIC2); d.line([(X,Y+32),(X,Y+39)],fill=TUNIC2)
    d.polygon([(X-5,Y+26),(X,Y+32),(X+5,Y+26)],fill=(232,226,200))
    d.rectangle([X-11,Y+39,X+11,Y+42],fill=BOOT); d.rectangle([X-3,Y+38,X+3,Y+43],fill=GOLD); d.rectangle([X-1,Y+40,X+1,Y+41],fill=BOOT)
    for e in (-15,15): d.ellipse([X+e-3,Y+13,X+e+3,Y+21],fill=SKIN); d.point((X+e,Y+17),fill=SHADE)
    d.ellipse([X-14,Y,X+14,Y+27],fill=SKIN)
    d.pieslice([X-17,Y-5,X+17,Y+24],180,360,fill=HAIR)
    for s in (-1,1): d.polygon([(X+s*16,Y+8),(X+s*10,Y+9),(X+s*13,Y+19),(X+s*16,Y+16)],fill=HAIR)
    d.polygon([(X-13,Y+8),(X-9,Y+14),(X-6,Y+9),(X-2,Y+13),(X+2,Y+8),(X+9,Y+12),(X+13,Y+8),(X+8,Y+5),(X-8,Y+5)],fill=HAIR)
    d.polygon([(X-3,Y-3),(X+3,Y-9),(X+4,Y-3)],fill=HAIR)
    for gx,gy in ((-11,3),(-4,-1),(3,1),(9,4)): d.line([(X+gx,Y+gy+4),(X+gx+5,Y+gy)],fill=HAIR2)
    for e in (-6,6):
        d.line([(X+e-3,Y+13),(X+e+2,Y+13)],fill=HAIR)
        if tutup: d.line([(X+e-3,Y+17),(X+e,Y+18),(X+e+2,Y+17)],fill=INK)
        else:
            d.rectangle([X+e-2,Y+15,X+e+2,Y+19],fill="white"); d.rectangle([X+e-1,Y+15,X+e+1,Y+19],fill=(70,100,140))
            d.rectangle([X+e-1,Y+16,X+e,Y+18],fill=INK); d.point((X+e-1,Y+15),fill="white")
        d.rectangle([X+e+(-4 if e<0 else 1),Y+20,X+e+(-1 if e<0 else 4),Y+21],fill=(240,140,120))
    d.point((X,Y+20),fill=SHADE)
    if mulut: d.ellipse([X-3,Y+21,X+3,Y+26],fill=(130,50,60)); d.line([(X-1,Y+25),(X+1,Y+25)],fill=(230,120,120))
    else: d.line([(X-3,Y+22),(X-1,Y+23),(X+1,Y+23),(X+3,Y+22)],fill=(150,80,70))
    for s,(hx,hy) in zip((-1,1),tangan):
        bahu=(X+s*9,Y+30); ujung=(X+hx*2,Y+hy*2); siku=((bahu[0]+ujung[0])//2+s*3,(bahu[1]+ujung[1])//2)
        d.line([bahu,siku],fill=TUNIC2,width=7); d.line([siku,ujung],fill=SKIN,width=5); d.ellipse([siku[0]-3,siku[1]-3,siku[0]+3,siku[1]+3],fill=TUNIC2)
        d.ellipse([ujung[0]-4,ujung[1]-4,ujung[0]+4,ujung[1]+4],fill=SKIN); d.line([(ujung[0]-2,ujung[1]+1),(ujung[0]+2,ujung[1]+1)],fill=SHADE)

def kucing(d,x,y,f):
    bulu=(238,150,70); e=(0,1,2,3,3,2,1,0)[f]
    d.line([(x+4,y+6),(x+8,y+4),(x+8,y+1-e)],fill=bulu,width=2)
    d.ellipse([x-5,y+1,x+5,y+9],fill=bulu); d.ellipse([x-5,y-6,x+3,y+2],fill=bulu)
    for a in (-5,0): d.polygon([(x+a,y-3),(x+a+1,y-8),(x+a+3,y-4)],fill=bulu)
    for a in (-3,1):
        if f!=5: d.point((x+a,y-3),fill=INK)
    d.point((x-1,y-1),fill=(244,130,150)); d.ellipse([x-3,y+3,x+1,y+8],fill=(255,232,200))

def hiasan(im,waktu,f):
    d=ImageDraw.Draw(im); t=f/8*2*math.pi
    for i,(x,y) in enumerate(((24,66),(160,58),(140,86),(48,92),(178,96))):
        px=int(x+6*math.cos(t+i*2)); py=int(y+4*math.sin(t+i))
        if waktu=="pagi":
            if i<3:
                s=4 if (f+i)%2 else 2; c=((255,214,70),(244,130,180),(250,250,255))[i]
                d.polygon([(px,py),(px-s,py-3),(px-s,py+3)],fill=c); d.polygon([(px,py),(px+s,py-3),(px+s,py+3)],fill=c)
                d.line([(px,py-2),(px,py+2)],fill=INK)
        else:
            if (f+i*3)%8<5: d.rectangle([px-2,py,px+3,py+1],fill=(255,236,120,255)); d.rectangle([px,py-2,px+1,py+3],fill=(255,236,120,255))

def adegan(n,f,waktu):
    if n=="tidur": waktu="malam"
    bg=latar(waktu,f); g=f//2; c=Image.new("RGBA",(192,128)); d=S(ImageDraw.Draw(c))
    if n!="tidur": ImageDraw.Draw(bg).ellipse([70,112,122,122],fill=(120,100,70))
    b=(0,0,1,1,1,0,0,0)[f]; x,y=48,23+b; samping=[(-9,22),(9,22)]
    if n=="angkat":
        h=(14,6,-5,6)[g]; hero(d,x,23,[(-11,h),(11,h)],mulut=g==2)
        d.line([(x-22,23+h),(x+22,23+h)],fill=(190,196,210),width=2)
        for px in (x-22,x+22): d.ellipse([px-4,17+h,px+4,29+h],fill=(70,74,92)); d.point((px-1,20+h),fill="white")
    elif n=="jalan":
        k=(3,0,-3,0)[g]; hero(d,x,y,[(-8-k,21),(8+k,21)],kaki=k)
        for i in range(3): d.ellipse([30-i*7-f*2,52,33-i*7-f*2,54],fill=(214,196,150))
    elif n=="baca":
        hero(d,x,y,[(-7,20),(7,20)],tutup=g==3)
        d.polygon([(x-10,y+16),(x,y+19),(x+10,y+16),(x+10,y+24),(x,y+26),(x-10,y+24)],fill=(250,240,210))
        d.line([(x,y+19),(x,y+26)],fill=(150,70,60))
        for k in (20,22): d.line([(x-8,y+k-1),(x-3,y+k)],fill=SHADE); d.line([(x+3,y+k),(x+8,y+k-1)],fill=SHADE)
        if g==1: d.polygon([(x,y+19),(x+4,y+13),(x+2,y+20)],fill="white")
    elif n=="minum":
        up=g in (1,2); hero(d,x,23,[(-9,22),(4,11) if up else (9,19)],tutup=up)
        cx,cy=(x+4,31) if up else (x+10,39)
        d.polygon([(cx-3,cy),(cx+3,cy),(cx+2,cy+7),(cx-2,cy+7)],fill=(120,200,240)); d.line([(cx-3,cy),(cx+3,cy)],fill="white")
    elif n=="sapu":
        k=(-6,0,6,0)[g]; hero(d,x,y,[(2+k//2,18),(8+k//2,21)])
        d.line([(x+k//2,y+14),(x+16+k,53)],fill=BOOT,width=2)
        d.polygon([(x+13+k,51),(x+19+k,51),(x+23+k,57),(x+10+k,57)],fill=GOLD)
        for i in range(3): d.point((x+25+k+i*3,55-(i+f)%3*2),fill=(230,220,190))
    elif n=="sapa":
        hero(d,30,y,[(-9,22),((11,8),(13,5))[g%2]],mulut=g%2==0)
        hero(d,68,24-b,[((-11,10),(-13,7))[g%2],(9,22)],mulut=g%2==1)
        hx,hy=49,14-b
        d.ellipse([hx-4,hy,hx,hy+4],fill=(232,80,104)); d.ellipse([hx,hy,hx+4,hy+4],fill=(232,80,104)); d.polygon([(hx-4,hy+2),(hx+4,hy+2),(hx,hy+7)],fill=(232,80,104))
    elif n=="napas":
        yy=27-b*2; hero(d,x,yy,[(-12,21),(12,21)],tutup=True)
        d.rectangle([x-9,yy+24,x+9,yy+32],fill=(0,0,0,0)); d.ellipse([x-13,yy+23,x+13,yy+30],fill=PANTS)
        r=g*3
        for dx,dy in ((-16-r,8),(16+r,8),(0,-6-r)): d.point((x+dx,yy+dy),fill=(255,250,190)); d.point((x+dx+1,yy+dy),fill=(255,250,190))
    elif n=="koin":
        hero(d,40,y,[(-9,21),(12,18)])
        d.rounded_rectangle([58,42,74,55],5,fill=(226,128,150)); d.line([(63,42),(69,42)],fill=INK); d.ellipse([71,46,77,51],fill=(240,160,176))
        cy=18+f*3; d.ellipse([62,cy,70,cy+8],fill=GOLD); d.line([(66,cy+2),(66,cy+6)],fill=(170,120,30))
    else:
        d.rounded_rectangle([20,42,76,56],3,fill=(150,98,60)); d.ellipse([23,34,41,46],fill="white")
        d.ellipse([26,30,40,44],fill=SKIN); d.pieslice([24,28,42,44],150,330,fill=HAIR)
        d.line([(31,38),(33,38)],fill=INK); d.line([(36,38),(38,38)],fill=INK)
        d.rounded_rectangle([38,38-b,76,53],6,fill=TUNIC); d.line([(40,43-b),(73,43-b)],fill=(226,236,200),width=2)
        for i in range(3):
            if i<=g: zx,zy=44+i*9,27-i*8; d.line([(zx,zy),(zx+4,zy),(zx,zy+4),(zx+4,zy+4)],fill="white")
    kucing(d,84 if n in ("tidur","sapu") else 14,50,f)
    bg.alpha_composite(garis(c)); hiasan(bg,waktu,f); return bg

NAMA=["angkat","jalan","baca","minum","sapu","sapa","napas","koin","tidur"]
for n in NAMA:
    for waktu in ("pagi","senja","malam"):
        s=Image.new("RGBA",(192*8,128))
        for f in range(8): s.paste(adegan(n,f,waktu),(192*f,0))
        s.save(f"app/src/main/assets/pixel/{n}_{waktu}.png",optimize=True)
