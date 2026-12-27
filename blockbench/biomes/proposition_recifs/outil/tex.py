import random,json,os
from PIL import Image
R='assets/therift/'
def cl(c):return tuple(max(0,min(255,int(v))) for v in c)
def save(n,im):im.save(R+f'textures/block/{n}.png')
def noise(seed,k):
    r=random.Random(seed);g=[[r.random() for _ in range(k)] for _ in range(k)]
    def f(x,y):
        a=x*k/16;b=y*k/16;i=int(a);j=int(b);u=a-i;v=b-j;s=lambda t:t*t*(3-2*t);u=s(u);v=s(v)
        q=lambda p,o:g[o%k][p%k]
        return (q(i,j)*(1-u)+q(i+1,j)*u)*(1-v)+(q(i,j+1)*(1-u)+q(i+1,j+1)*u)*v
    return f
def ramp(cols,t):
    t=max(0,min(.999,t));return cols[int(t*len(cols))]
def cube(n,cols,seed,k=5,fn=None,top=None):
    f=noise(seed,k);h=noise(seed+9,8);r=random.Random(seed);im=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16):
            t=.6*f(x,y)+.4*h(x,y)
            if fn:t=fn(x,y,t,r)
            im.putpixel((x,y),cl(ramp(cols,t+r.uniform(-.06,.06)))+(255,))
    save(n,im);model(n,{'parent':'minecraft:block/cube_all','textures':{'all':f'therift:block/{n}'}})
def model(n,m):
    json.dump(m,open(R+f'models/block/{n}.json','w'));json.dump({'variants':{'':{'model':f'therift:block/{n}'}}},open(R+f'blockstates/{n}.json','w'))
import math
SAND=[(196,160,124),(210,176,136),(222,190,148),(231,202,160),(240,215,176)]
cube('reef_sand',SAND,3,4,lambda x,y,t,r:.42*t+.29+.29*math.sin((y+1.6*math.sin(x*math.pi/8))*math.pi/4)*.9)
def shells(x,y,t,r):return t*.75
cube('shell_gravel',[(150,120,112),(176,144,128),(202,172,148),(222,196,168)],7,6,shells)
im=Image.open(R+'textures/block/shell_gravel.png')
for (x,y,c) in ((2,3,(246,214,214)),(9,1,(250,240,226)),(12,7,(240,190,200)),(5,10,(250,236,210)),(11,13,(246,220,236)),(1,13,(238,206,170))):
    for dx,dy,k in ((0,0,1),(1,0,.95),(0,1,.86),(1,1,.78),(2,0,.86),(1,-1,1.02)):
        im.putpixel(((x+dx)%16,(y+dy)%16),cl([v*k for v in c])+(255,))
save('shell_gravel',im)
cube('reef_sandstone',[(168,134,110),(186,152,122),(204,170,136),(218,186,150)],11,4,lambda x,y,t,r:.35*t+(.1 if y%5==4 else .5)+(.1 if y%5==0 else 0))
CORAL={'rose':[(150,38,84),(196,58,108),(228,92,136),(250,140,170),(255,190,204)],'amber':[(168,84,22),(206,116,30),(236,152,48),(252,190,84),(255,224,150)],
'turquoise':[(16,92,104),(24,132,140),(42,172,172),(96,212,200),(176,244,226)],'bleached':[(150,140,146),(178,168,170),(204,196,192),(224,218,210),(242,238,228)]}
def brain(seed):
    f=noise(seed,4);
    return lambda x,y,t,r:.5+.5*math.sin((x+3.2*f(y,x)*2+y*.35)*math.pi/2.6+5*f(x,y))
for i,(n,c) in enumerate(CORAL.items()):
    cube(n+'_coral_block',c,20+i,5,brain(30+i) if n in('rose','bleached') else (lambda x,y,t,r:.12+.8*max(0,1-math.hypot((x%4)-1.5+(y//4%2)*0,(y%4)-1.5)/2.3)*.9+.15*t) if n=='turquoise' else (lambda x,y,t,r:.25+.35*t+(.35 if (x*3+y*5)%7==0 else 0)))
def cross(n):model(n,{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':f'therift:block/{n}'}})
def blank():return Image.new('RGBA',(16,16),(0,0,0,0))
def branch(n,c,seed,glow=None):
    r=random.Random(seed);im=blank()
    def grow(x,y,a,l,w):
        for _ in range(l):
            for k in range(w):
                X=int(round(x))+k;Y=int(round(y))
                if 0<=X<16 and 0<=Y<16:im.putpixel((X,Y),c[min(4,int((15-Y)/15*3.4+(k==0)*.9))]+(255,))
            x+=math.sin(a);y-=math.cos(a);a+=r.uniform(-.15,.15)
        if l>2:
            grow(x,y,a-.55,l-1,1);grow(x,y,a+.55,l-2,1)
        else:
            X=int(round(x));Y=int(round(y))
            if 0<=X<16 and 0<=Y<16:im.putpixel((X,Y),c[4]+(255,))
    grow(7,15,0,5,2);save(n,im);cross(n)
branch('rose_coral',CORAL['rose'],4);branch('bleached_coral',CORAL['bleached'],8)
def fan(n,c,seed):
    im=blank();r=random.Random(seed)
    for y in range(16):
        for x in range(16):
            d=math.hypot(x-7.5,y-14.5);a=math.atan2(x-7.5,14.6-y)
            if d<2 or(d<13.5+math.sin(a*7)*1 and abs(a)<1.05 and (int(a*9+20)%2==0 or int(d)%4==0)):im.putpixel((x,y),c[min(4,int(d/3.2))]+(255,))
    save(n,im);cross(n)
fan('amber_coral',CORAL['amber'],2)
im=blank();c=CORAL['turquoise']
for x0,h,w in((1,8,3),(5,13,3),(9,10,3),(13,6,2)):
    for y in range(16-h,16):
        for k in range(w):im.putpixel((x0+k,y),(c[4] if y==16-h else c[0] if y==17-h and k==1 else c[3-k] if k<3 else c[1])+(255,))
save('turquoise_coral',im);cross('turquoise_coral')
# anemone
im=blank()
for i,x in enumerate((2,4,6,8,10,12,14)):
    h=7+(i*5)%4
    for y in range(16-h,16):im.putpixel((max(0,min(15,int(x+math.sin(y*.8+i)*1.1))),y),((255,232,190) if y<18-h else (232,112,190) if y<12 else (170,60,140))+(255,))
save('sea_anemone',im);cross('sea_anemone')
# algue geante : tige et feuilles, bulbe lumineux
def kelp(n,bulb,top=False):
    im=blank();G=[(70,58,20),(112,92,28),(154,128,36),(196,166,56)]
    for y in range(3 if top else 0,16):
        x=7+int(round(math.sin(y*math.pi/8)));im.putpixel((x,y),G[1]+(255,));im.putpixel((x+1,y),G[0]+(255,))
    for y0,s in((2,1),(6,-1),(10,1),(14,-1)):
        for k in range(1,7):
            y=y0-k//2;x=(8 if s>0 else 7)+s*k
            for j in range(2 if k<5 else 1):
                Y=y+j
                if 0<=Y<16 and 0<=x<16:im.putpixel((x,Y),G[3 if j==0 else 2]+(255,))
    if bulb:
        for x in range(5,10):
            for y in range(5,11):
                if abs(x-7)+abs(y-7.5)<4:im.putpixel((x,y),((255,246,190) if abs(x-7)+abs(y-7)<2 else (255,206,84))+(255,))
    save(n,im);cross(n)
kelp('rift_kelp',False);kelp('rift_kelp_bulb',True);kelp('rift_kelp_top',False,True)
# eponge tube
cube('tube_sponge',[(120,70,150),(150,92,178),(182,122,206),(214,164,232)],50,5,lambda x,y,t,r:.4*t+(.5 if x%4 in(1,2) else .1))
# vieux bois de bateau : bordage
cube('hull',[(74,56,66),(92,70,78),(112,88,92),(134,108,106)],61,5,lambda x,y,t,r:(.02 if y%4==3 else .3+.6*t))
