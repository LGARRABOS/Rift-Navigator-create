# Textures : arcs (4 images), fleche, boucliers (face de 14 x 22 px)
from PIL import Image
from pathlib import Path
OUT=str(Path(__file__).resolve().parent.parent/'textures')+'/'
def c(h): return tuple(int(h[i:i+2],16) for i in(0,2,4))+(255,)
DK=c('180e24'); W1,W2=c('64487c'),c('46305a')
CR=[c('e6ffff'),c('a0f0fa'),c('6ed2e6'),c('46a0be')]; BK=[c('b0aec0'),c('8c8a9c'),c('6e6c7e'),c('4e4c5c')]
PINK,PINK2,CY=c('ff78f0'),c('b84cc8'),c('8cf0ff'); STR=c('c9b2e8')
AL=[c('d9b0ff'),c('9a6ad0'),c('5f3d8c')]
def outline(px):
    o=dict(px)
    for (x,y) in px:
        for d in((1,0),(-1,0),(0,1),(0,-1)):
            q=(x+d[0],y+d[1])
            if q not in px and 0<=q[0]<16 and 0<=q[1]<16:o[q]=DK
    return o
def save(px,n):
    im=Image.new('RGBA',(16,16))
    for p,v in px.items():
        if 0<=p[0]<16 and 0<=p[1]<16: im.putpixel(p,v)
    im.save(OUT+n+'.png')
def line(a,b):
    n=max(abs(a[0]-b[0]),abs(a[1]-b[1]));return [(round(a[0]+(b[0]-a[0])*i/max(n,1)),round(a[1]+(b[1]-a[1])*i/max(n,1))) for i in range(n+1)]
# branche du haut (l'autre est son reflet par la diagonale) : liste (x, y, teinte 0 clair .. 3 sombre), bout, encoche
CRYS={0:([(7,3,1),(7,4,2),(8,2,0),(8,3,1),(9,2,0),(9,3,2),(10,1,0),(10,2,1),(11,2,1),(12,2,2),(11,1,0),(12,1,1),(13,2,3)],(13,3)),
      1:([(7,3,1),(7,4,2),(8,2,0),(8,3,1),(9,2,0),(9,3,2),(10,1,0),(10,2,1),(11,2,1),(12,2,2),(12,3,3),(11,1,0)],(12,4)),
      2:([(7,3,1),(7,4,2),(8,2,0),(8,3,1),(9,2,0),(9,3,2),(10,1,0),(10,2,1),(11,2,1),(11,3,2),(12,3,3)],(12,4)),
      3:([(7,3,1),(7,4,2),(8,2,0),(8,3,1),(9,2,0),(9,3,2),(10,2,1),(10,1,0),(11,3,2),(11,2,1),(11,4,3)],(11,5))}
BARK={0:([(7,3,0),(7,4,2),(8,3,1),(8,2,0),(8,4,3),(9,2,1),(9,3,2),(10,2,0),(10,3,2),(11,2,1),(12,1,0),(12,2,2),(13,1,1),(14,1,2),(13,2,3)],(13,3)),
      1:([(7,3,0),(7,4,2),(8,3,1),(8,2,0),(8,4,3),(9,2,1),(9,3,2),(10,2,0),(10,3,2),(11,2,1),(11,3,2),(12,2,0),(13,2,2),(12,3,3)],(12,4)),
      2:([(7,3,0),(7,4,2),(8,3,1),(8,2,0),(8,4,3),(9,2,1),(9,3,2),(10,2,0),(10,3,2),(11,3,1),(11,2,1),(12,3,2),(12,2,2),(12,4,3)],(12,5)),
      3:([(7,3,0),(7,4,2),(8,3,1),(8,2,0),(8,4,3),(9,2,1),(9,3,2),(10,3,1),(10,2,0),(11,3,1),(11,4,2),(12,3,2),(12,4,3)],(11,5))}
NOCK={1:(9,9),2:(10,10),3:(11,11)}
def bow(kind,f,arrow=True):
    P,R=(CRYS,CR) if kind=='cristal' else (BARK,BK)
    px={}
    pts,tip=P[f]
    for x,y,t in pts:
        px[(x,y)]=R[t]; px[(y,x)]=R[min(3,t+1)] if t<3 else R[3]
    # poignee
    for p in((6,4),(5,5),(4,6)):px[p]=W1
    for p in((6,5),(5,6),(6,6)):px[p]=W2
    if kind=='cristal':
        px[(5,5)]=PINK;px[(6,6)]=PINK2
        px[(6,3)]=R[0];px[(3,6)]=R[1]
        for p,t in(((8,1),0),((7,2),0),((1,8),1),((2,7),1)): px[p]=R[t]
        if f<2: px[(13,1)]=PINK;px[(1,13)]=PINK
    else:
        px[(9,3)]=CY;px[(3,9)]=CY
        px[(6,3)]=R[1];px[(3,6)]=R[2]
        for p,t in(((10,1),1),((11,0),0),((1,10),2),((0,11),1)): px[p]=R[t]
    o=outline(px)
    # corde
    tb=(tip[1],tip[0]); s=line(tip,tb) if f==0 else line(tip,NOCK[f])+line(tb,NOCK[f])
    for p in s: o[p]=STR
    if f and arrow:
        n=NOCK[f][0]; a={3:1,2:0,1:0}[f]; h=n-9
        for i in range(h,n+1):
            if i>=0:
                o[(i,i)]=W1
                if (i+1,i) in o and o[(i+1,i)]==DK or (i+1,i) not in o: o[(i+1,i)]=W2
        h=max(h,0)
        for d,t in(((0,0),0),((1,1),1),((1,0),1),((0,1),1),((2,1),2),((1,2),2),((2,2),1)):
            o[(h+d[0],h+d[1])]=CR[t]
        o[(n,n)]=PINK
    return o
for k in('cristal','ecorce'):
    for f in range(4): save(bow(k,f),f'arc_{k}'+(f'_tir_{f-1}' if f else ''))
# fleche de cristal, meme sens que celle du jeu (pointe en haut a droite)
px={}
for i in range(4,11): px[(i,15-i)]=W1
for p,t in{(13,1):0,(12,1):0,(13,2):1,(14,1):0,(12,2):1,(11,3):1,(12,3):2,(11,2):0,(13,3):2,(12,4):3,(10,3):0,(14,2):2}.items(): px[p]=CR[t]
for p,v in{(3,12):PINK,(2,12):PINK,(2,13):PINK2,(3,13):PINK2,(3,11):c('ffc4f8'),(4,12):PINK2,(1,13):PINK,(2,14):PINK2}.items(): px[p]=v
save(outline(px),'fleche_cristal')
# ---- boucliers : face avant, y vers le bas
def shield_crystal():
    w,h=14,22; im=Image.new('RGBA',(w,h))
    half=[2,4,6,7,7,7,7,7,7,7,7,7,7,6,6,6,5,5,4,3,2,1]
    for y in range(h):
        for x in range(w):
            d=abs(x-6.5)+.5
            if d>half[y]: continue
            left=x<7
            # quatre grandes facettes autour de l'axe, plus une arete centrale claire
            band=(d+abs(y-9)*.45)
            t=(1 if left else 2) if y<9 else (2 if left else 3)
            if band<4.2: t=(0 if left else 1) if y<9 else (1 if left else 2)
            if d<1 : t=max(0,t-1)
            if d>half[y]-1: t=0 if (left and y<9) else 3 if not left or y>13 else 1
            im.putpixel((x,y),CR[t])
    for (x,y) in((3,4),(4,3),(2,6),(10,12),(9,14)): im.putpixel((x,y),CR[0])
    # monture d'alliage : bandes en biais + coeur rose
    for x in range(14):
        for y,t in((8,0),(9,1),(10,2)):
            yy=y+ (1 if x in(0,1,12,13) else 0)
            if im.getpixel((x,yy))[3]: im.putpixel((x,yy),AL[t])
    return im
def shield_bark():
    w,h=14,22; im=Image.new('RGBA',(w,h))
    import random; r=random.Random(7)
    # quatre lames d'ecorce : x0, x1, haut, bas
    for x0,x1,a,b in((0,2,3,17),(3,6,0,20),(7,10,1,21),(11,13,2,18)):
        for x in range(x0,x1+1):
            for y in range(a,b+1):
                t=1 if x==x0+1 else 2 if x<x1 else 3
                if x==x0: t=0
                if (y*5+x*3)%11==0 or r.random()<.10: t=min(3,t+1)
                if y==a: t=0
                if y==b: t=3
                im.putpixel((x,y),BK[t])
    for p in((5,3),(5,4),(4,5),(4,6),(9,13),(9,14),(8,15),(8,16),(9,17),(1,12),(1,13),(12,5),(12,6)): im.putpixel(p,CY)
    for p in((4,4),(8,14),(4,7),(9,18)): im.putpixel(p,c('4fb4cc'))
    for y0 in(8,):
        for x in range(14):
            for k in range(3): im.putpixel((x,y0+k),AL[k])
    for x in(1,5,8,12): im.putpixel((x,9),AL[0])
    return im
shield_crystal().save(OUT+'bouclier_cristal_face.png'); shield_bark().save(OUT+'bouclier_ecorce_face.png')
if False:
    import glob
    L=sorted(glob.glob(OUT+'*.png')); s=Image.new('RGBA',(200*6,200*2+50),(56,40,80,255))
    for i,p in enumerate(L):
        im=Image.open(p); k=8 if 'face' in p else 11; im=im.resize((im.width*k,im.height*k),0); s.paste(im,(200*(i%6)+8,225*(i//6)+8),im)
    s.save('/tmp/w/sheet.png'); print(L)
