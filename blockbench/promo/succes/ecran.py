import sys,json,math,numpy as np;sys.path.insert(0,'/tmp/maq')
import icons
from PIL import Image,ImageFilter,ImageDraw,ImageEnhance
A=icons.A;MC='/tmp/maq/mc/assets/minecraft/';PR='/home/user/Rift-Navigator-create/docs/promo/';G=A+'textures/gui/title/'
D=json.load(open('/mnt/project-files/progres/progres.json'))
N,L=Image.NEAREST,Image.LANCZOS
# polices
FT={}
def addf(f,rows,h,asc,k):
    im=Image.open(f).convert('RGBA');cw=im.width//max(len(r) for r in rows);ch=im.height//len(rows);a=np.array(im)[...,3]
    for j,r in enumerate(rows):
        for i,c in enumerate(r):
            if c in'\0 ' or (k,c) in FT:continue
            g=a[j*ch:(j+1)*ch,i*cw:(i+1)*cw]>0;w=np.where(g.any(0))[0];FT[k,c]=(g[:,:(w[-1]+1 if len(w) else 1)],asc)
for p in json.load(open(MC+'font/include/default.json'))['providers']:addf(MC+'textures/'+p['file'].split(':')[1],p['chars'],p.get('height',8),p['ascent'],'m')
for p in json.load(open(A+'font/title.json'))['providers']:
    if p['type']=='bitmap':addf(A+'textures/font/title.png',p['chars'],12,11,'t')
def glyphs(s,f):
    o=[]
    for c in s:
        g=FT.get((f,c)) or FT.get(('m',c));o.append((None,4) if c==' ' or g is None else (g,g[0].shape[1]+1))
    return o
def tw(s,k=2,f='m'):return sum(w for _,w in glyphs(s,f))*k-k
def text(im,x,y,s,col=(255,255,255),k=2,f='m',al='l',sh=(24,10,44)):
    if al=='c':x-=tw(s,k,f)/2
    if al=='r':x-=tw(s,k,f)
    x=round(x);d=ImageDraw.Draw(im)
    for off,c in((k,sh),(0,col)):
        cx=x+off
        for g,w in glyphs(s,f):
            if g:
                b,asc=g
                for j,i in zip(*np.where(b)):d.rectangle((cx+i*k,y+off+(int(j)+ (11 if f=='t' else 7)-asc)*k,cx+i*k+k-1,y+off+(int(j)+(11 if f=='t' else 7)-asc)*k+k-1),fill=c)
            cx+=w*k
def wrap(s,w,k=2,f='m'):
    o=[''];
    for t in s.split(' '):
        n=(o[-1]+' '+t).strip()
        if tw(n,k,f)>w:o.append(t)
        else:o[-1]=n
    return o
def glow(im,cx,cy,r,col,a=.8):
    r=int(r);y,x=np.mgrid[-1:1:2j*r,-1:1:2j*r];v=np.clip(1-np.hypot(x,y),0,1)**2*255*a
    paste(im,Image.merge('RGBA',[Image.new('L',(v.shape[1],v.shape[0]),c) for c in col]+[Image.fromarray(v.astype('uint8'))]),cx,cy)
def paste(im,s,cx,cy):
    x,y=round(cx-s.width/2),round(cy-s.height/2);l=Image.new('RGBA',im.size);l.paste(s,(x,y));im.alpha_composite(l)
def panel(im,x,y,w,h,gold=(228,183,99),a=225):
    l=Image.new('RGBA',im.size);d=ImageDraw.Draw(l);d.rectangle((x,y,x+w-1,y+h-1),fill=(27,14,52,a));d.rectangle((x+2,y+2,x+w-3,y+h-3),outline=(74,46,120,255),width=2);d.rectangle((x,y,x+w-1,y+h-1),outline=(14,6,30,255),width=2)
    for a_,b_ in((0,0),(1,0),(0,1),(1,1)):
        X=x+a_*(w-2);Y=y+b_*(h-2)
        for q in range(0,14,2):
            for px,py in((X+(-q if a_ else q),Y),(X,Y+(-q if b_ else q))):d.rectangle((px,py,px+1,py+1),fill=gold)
    im.alpha_composite(l)
def bg(dark=.62,ax=.35):
    s=Image.open(G+'sky.png').convert('RGB').resize((1958,1102),Image.BICUBIC).crop((19,11,1939,1091))
    a=np.asarray(s).astype(float)*dark;y,x=np.mgrid[-1:1:1080j,-1:1:1920j];a*=(1-.35*np.clip(x*x*.6+y*y*.7-.3,0,1))[...,None]
    r=np.random.RandomState(4)
    for _ in range(110):
        i,j=r.randint(0,480)*4,r.randint(0,270)*4;a[j:j+4,i:i+4]+=(np.array([235,215,255])-a[j:j+4,i:i+4])*r.choice([.25,.5,.8])
    return Image.fromarray(a.clip(0,255).astype('uint8')).convert('RGBA')
def isl(n,dim=0,haze=0):
    im=Image.open(f'sp/{n}.png');a=np.asarray(im).astype(float)
    if dim:g=a[...,:3].mean(-1,keepdims=True);a[...,:3]=(a[...,:3]*(1-dim)+g*dim*np.array([.72,.6,1.]))*(1-.42*dim)
    if haze:a[...,:3]=a[...,:3]*(1-haze)+np.array([98,56,158])*haze;a[...,3]*=.9
    return Image.fromarray(a.clip(0,255).astype('uint8'))
IC={}
def icon(n,S):
    if n not in IC:IC[n]=icons.icon(n)
    return IC[n].resize((S,S),N if S in(64,) and 0 else L) if IC[n].width!=S else IC[n]
def item(n,S):
    import os
    p=A+'textures/item/'+n+'.png'
    if os.path.exists(p) and n!='whale':
        t=Image.fromarray(icons.tex('item/'+n)); 
        if t.width==16:return t.resize((S,S),N)
        return t.resize((S,S),L)
    return icon(n,S)
def shape(kind,k,big):
    n=12 if big else 10;pts=[]
    m=np.zeros((2*n+1,2*n+1),bool)
    for j in range(-n,n+1):
        for i in range(-n,n+1):
            a,b=abs(i),abs(j)
            m[j+n,i+n]= a+b<=n*1.55 if kind=='t' else (math.hypot(a,b)<=n+.3 if kind=='g' else (a+b<=n*1.45 or (min(a,b)<=2 and a+b<=n+1) or (abs(a-b)<=1 and a<=n-2)))
    return m
def node(im,cx,cy,a,st,k=3,main=False,sel=False):
    m=shape(a['k'],k,main or a['k']!='t');n=m.shape[0]
    er=lambda q:q&np.roll(q,1,0)&np.roll(q,-1,0)&np.roll(q,1,1)&np.roll(q,-1,1)
    q=np.pad(m,1);e1=er(q);e2=er(e1);e3=er(e2)
    C={'done':((40,18,8),(255,214,120),(196,134,58),(70,38,116)),'next':((40,10,60),(255,240,255),(232,140,255),(104,48,170)),'lock':((18,9,34),(96,78,134),(66,50,100),(34,20,60)),'secret':((18,9,34),(96,78,134),(66,50,100),(34,20,60))}[st]
    o=np.zeros(q.shape+(4,),'uint8')
    for mk,c in((q,C[0]),(e1,C[1]),(e2,C[2]),(e3,C[3])):o[mk]=c+(255,)
    if st=='done':
        h=o.shape[0]//2;o[:h][e1[:h]&~e2[:h]]=(255,238,170,255)
    fr=Image.fromarray(o).resize((o.shape[1]*k,o.shape[0]*k),N)
    if st=='done':glow(im,cx,cy,k*20,(255,190,110),.35)
    if st=='next':glow(im,cx,cy,k*42,(236,150,255),.95);glow(im,cx,cy,k*24,(255,235,255),.8)
    if sel:
        s=q.shape[0]*k/2+k*3;d=ImageDraw.Draw(im)
        for sx in(-1,1):
            for sy in(-1,1):
                X,Y=cx+sx*s,cy+sy*s;d.rectangle(sorted_box(X,Y,X-sx*k*5,Y-sy*k),fill=(255,235,255));d.rectangle(sorted_box(X,Y,X-sx*k,Y-sy*k*5),fill=(255,235,255))
    paste(im,fr,cx,cy)
    if st=='secret':text(im,cx,cy-4*k+k//2,'?',(170,148,214),k,'m','c')
    else:
        i=item(a['i'],16*k)
        if st=='lock':
            z=np.asarray(i).astype(float);g=z[...,:3].mean(-1,keepdims=True);z[...,:3]=(g*.6+34)*np.array([.85,.72,1.15]);i=Image.fromarray(z.clip(0,255).astype('uint8'))
        paste(im,i,cx,cy)
def sorted_box(a,b,c,d):return(min(a,c),min(b,d),max(a,c),max(b,d))
def curve(P,n=60):
    P=[np.array(p,float) for p in P];Q=[2*P[0]-P[1]]+P+[2*P[-1]-P[-2]];o=[]
    for i in range(1,len(Q)-2):
        a,b,c,d=Q[i-1:i+3]
        for t in np.linspace(0,1,n,endpoint=False):o.append(.5*((2*b)+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    return o+[P[-1]]
def trail(im,P,lit,k=3,big=True):
    pts=curve(P) if len(P)>2 else [np.array(P[0])+(np.array(P[1])-P[0])*t for t in np.linspace(0,1,200)]
    st=(k*5 if big else k*4);acc=st;last=pts[0];d=ImageDraw.Draw(im);B=[]
    for p in pts[1:]:
        while True:
            l=np.hypot(*(p-last))
            if acc+l<st:acc+=l;last=p;break
            t=(st-acc)/max(l,1e-6);last=last+(p-last)*t;B.append(last);acc=0
    if lit:
        gl=Image.new('RGBA',im.size);g=ImageDraw.Draw(gl)
        for x,y in B:g.ellipse((x-k*4,y-k*4,x+k*4,y+k*4),fill=(238,150,255,150) if big else (238,150,255,80))
        im.alpha_composite(gl.filter(ImageFilter.GaussianBlur(k*2.5)));d=ImageDraw.Draw(im)
    for x,y in B:
        r=(k if big else k*.67) ;x,y=round(x/k)*k,round(y/k)*k;r=k if big else 2
        d.rectangle((x-r-2,y-r-2,x+r+1,y+r+1),fill=(28,12,48));d.rectangle((x-r,y-r,x+r-1,y+r-1),fill=((255,226,150) if big else (214,170,235)) if lit else ((112,92,156) if big else (88,70,130)))
        if lit and big:d.rectangle((x-r,y-r,x-1,y-1),fill=(255,250,225))
def bar(im,sel,done,tot,sub,zoom=0):
    g=np.zeros((1080,1920,4),'uint8');g[...,:3]=(20,8,40);g[:150,:,3]=(225*np.clip((150-np.arange(150))/110,0,1))[:,None];im.alpha_composite(Image.fromarray(g)) if zoom else 0
    x=40
    for i,t in enumerate(('AVENTURE','VIE SUR PLACE','NAVIGATION')):
        w=tw(t,2,'t')+76;s=i==sel;panel(im,x,28,w,50,a=250 if s else 190,gold=(255,214,120) if s else (120,96,150))
        if s:ImageDraw.Draw(im).rectangle((x+16,80,x+w-17,83),fill=(255,214,120))
        c=(238,150,255) if s else (120,90,160);d=ImageDraw.Draw(im);X,Y=x+24,53
        for q in range(-10,11,2):
            r=2 if abs(q)<6 else 0;d.rectangle((X-r,Y+q,X+r+1,Y+q+1),fill=c)
        text(im,x+42,42,t,(255,246,255) if s else (178,158,214),2,'t');x+=w+14
    b=Image.open(G+'button_menu.png').convert('RGBA').crop((0,0,18,18)).resize((50,50),N);im.alpha_composite(b,(1830,28))
    X=1800;text(im,X,34,f'{done} / {tot}',(255,226,150),3,'m','r');d=ImageDraw.Draw(im);d.rectangle((X-300,66,X-1,75),fill=(20,8,38));d.rectangle((X-298,68,X-3,73),fill=(62,40,100));d.rectangle((X-298,68,X-298+int(295*done/tot),73),fill=(236,160,255));d.rectangle((X-298,68,X-298+int(295*done/tot),69),fill=(255,226,255))
    text(im,X-300,42,sub,(214,196,240),2)
AD={a['id']:a for a in D[0]['a']}
DONE='root castaway death temple ember_heart forge glider grapple reefs'.split();NEXT='reef_dungeon'
ISL=[('crystal',1812,905,230,.0,.62),('village',385,735,600,0,0),('temple',790,370,330,0,0),('reef',1130,735,545,0,0),('forest',1560,455,410,.75,0)]
POS=dict(root=(225,455),castaway=(80,500),death=(85,590),temple=(725,520),ember_heart=(855,520),islet=(790,625),forge=(500,835),glider=(410,945),grapple=(500,955),sling=(590,945),
 reefs=(985,830),gaze=(985,940),reef_dungeon=(1115,850),lagoon_hermit=(1250,830),hermit_shield=(1195,950),deep_hermit=(1305,950),
 forest=(1440,640),forest_dungeon=(1560,660),guardian=(1690,640),bark_set=(1810,560),flawless=(1815,655),reactivated=(1740,745),power_cut=(1640,770))
POS['rift']=(115,360)
MAIN='root temple ember_heart forge reefs reef_dungeon lagoon_hermit forest forest_dungeon guardian'.split()
SEG=[('rift','root',[]),('root','temple',[(380,405),(560,425)]),('temple','ember_heart',[]),('ember_heart','forge',[(925,590),(840,690),(690,730),(590,800)]),('forge','reefs',[(620,860),(760,900),(890,870)]),('reefs','reef_dungeon',[]),('reef_dungeon','lagoon_hermit',[]),('lagoon_hermit','forest',[(1345,790),(1385,700)]),('forest','forest_dungeon',[]),('forest_dungeon','guardian',[])]
NAMES=dict(village=('LE VILLAGE',430,462),temple=('LE TEMPLE',790,88),reef=('LES RÉCIFS',1130,500),forest=('LA FORÊT PÉTRIFIÉE',1560,122))
def st(i):return 'done' if i in DONE else 'next' if i==NEXT else 'secret' if AD[i]['s'] else 'lock'
def carte(z=1,ox=0,oy=0,sel=None,dark=.62):
    im=bg(dark);T=lambda p:((p[0]-ox)*z,(p[1]-oy)*z)
    # faille d'arrivee et baleine
    r=Image.open(PR+'element_rift_monde.png').convert('RGBA');h=int(250*z);r=r.resize((r.width*h//r.height,h),L);x,y=T((105,265));glow(im,x,y,230*z,(226,130,255),.75);paste(im,r,x,y)
    w=Image.open(PR+'baleine_profil.png').convert('RGBA');W=int(330*z);w=w.resize((W,w.height*W//w.width),L);x,y=T((1165,255));paste(im,w,x,y)
    for n,x,y,W,dm,hz in ISL:
        s=isl(n,dm,hz);W=int(W*z);s=s.resize((W,s.height*W//s.width),L);x,y=T((x,y));glow(im,x,y,W*.75,(150,84,220) if not dm else (70,44,110),.45);paste(im,s,x,y)
    k=3 if z==1 else 4
    for a,b,m in SEG:trail(im,[T(POS[a]),*map(T,m),T(POS[b])],b in DONE or b==NEXT,k)
    for i,a in AD.items():
        if i not in MAIN:trail(im,[T(POS[i]),T(POS['root' if i=='castaway' else a['p']])],i in DONE,k,False)
    for i in AD:node(im,*T(POS[i]),AD[i],st(i),k,i in MAIN,i==sel)
    for n,(t,x,y) in NAMES.items():
        x,y=T((x,y));lit=n!='forest';kk=2 if z==1 else 3
        w=tw(t,kk,'t');l=Image.new('RGBA',im.size);ImageDraw.Draw(l).rectangle((x-w/2-40,y+2,x+w/2+40,y+12*kk+2),fill=(18,6,36,170));im.alpha_composite(l.filter(ImageFilter.GaussianBlur(16)));text(im,x,y,t,(255,226,150) if lit else (164,144,204),kk,'t','c')
        w=w/2+16;d=ImageDraw.Draw(im);c=(228,183,99) if lit else (110,90,150)
        for sg in(-1,1):d.rectangle(sorted_box(x+sg*w,y+7*kk,x+sg*(w+34),y+7*kk+1),fill=c)
    x,y=T((1812,925));text(im,x,y-20,'?',(214,190,250),5 if z==1 else 7,'m','c',(52,22,92))
    return im
def mapmain():
    im=carte();x,y=POS[NEXT];t='Prochaine étape';n=AD[NEXT]['fr'];w=max(tw(n),tw(t))+36;panel(im,x-w//2,y-128,w,64);text(im,x,y-118,t,(236,170,255),2,'m','c');text(im,x,y-94,n,(255,255,255),2,'m','c')
    bar(im,0,9,23,'Le voyage');text(im,44,1034,'Clic : ouvrir la fiche     Molette : approcher     Glisser : se déplacer',(190,170,224));im.convert('RGB').save('1_carte.png')
def fiche():
    im=carte(1.62,690,375,NEXT,.55);l=Image.new('RGBA',im.size);im.alpha_composite(l)
    a=AD[NEXT];X,Y,W,H=1300,110,570,920;panel(im,X,Y,W,H,a=240);glow(im,X+W/2,Y+130,190,(214,120,255),.6);node(im,X+W/2,Y+135,a,'next',6,True)
    y=Y+250;text(im,X+W/2,y,a['fr'],(255,255,255),4,'m','c');y+=52;text(im,X+W/2,y,'LES RÉCIFS',(228,183,99),2,'t','c');y+=50
    d=ImageDraw.Draw(im);d.rectangle((X+60,y,X+W-61,y+1),fill=(110,78,160));y+=28
    for s in wrap(a['d'],W-110,3):text(im,X+W/2,y,s,(226,212,246),3,'m','c');y+=34
    y+=16;s='Prochaine étape du voyage';w=tw(s)+40;panel(im,int(X+W/2-w/2),y,w,38,(238,150,255));text(im,X+W/2,y+12,s,(255,220,255),2,'m','c');y+=72
    d=ImageDraw.Draw(im);d.rectangle((X+60,y,X+W-61,y+1),fill=(110,78,160));y+=24;text(im,X+44,y,'Dans les récifs',(255,226,150));text(im,X+W-44,y,'1 / 6',(255,226,150),2,'m','r');y+=34
    for i in 'reefs reef_dungeon lagoon_hermit hermit_shield deep_hermit gaze'.split():
        s=st(i);node(im,X+66,y+20,{**AD[i],'k':'t'},s,2,False);text(im,X+104,y+13,'Succès secret' if s=='secret' else AD[i]['fr'],{'done':(255,240,205),'next':(255,190,255)}.get(s,(150,132,188)))
        if s=='done':text(im,X+W-44,y+13,'Obtenu',(170,220,150),2,'m','r')
        y+=48
    bar(im,0,9,23,'Le voyage',1);text(im,44,1034,'Échap : revenir à la carte entière',(190,170,224));im.convert('RGB').save('2_fiche.png')
def vie():
    im=bg(.6);V={a['id']:a for a in D[1]['a']};dn='life_root platter waking journal condenser ray ride'.split();nx=[i for i in V if i not in dn and V[i]['p'] in dn]
    w=Image.open(PR+'baleine_troisq.png').convert('RGBA');W=760;w=w.resize((W,w.height*W//w.width),L);glow(im,1530,560,470,(170,96,235),.6);paste(im,w,1535,560)
    P={i:(150+a['x']*225,200+a['y']*185) for i,a in V.items()}
    P['life_root']=(150,570)
    for i,a in V.items():
        if a['p']:
            p,q=P[a['p']],P[i]
            trail(im,[p,q] if p[1]==q[1] or a['p']!='life_root' else [p,(p[0]+80,p[1]+(q[1]-p[1])*.13),(q[0]-88,p[1]+(q[1]-p[1])*.8),q],i in dn,3,i in dn)
    for i,a in V.items():
        s='done' if i in dn else 'lock';node(im,*P[i],a,s,3,True,i=='sleep')
        x,y=P[i];ls=wrap(a['fr'],200)
        for j,t in enumerate(ls):text(im,x,y+48+j*20,t,(255,240,205) if s=='done' else (172,154,208),2,'m','c')
    a=V['sleep'];x,y=P['sleep'];ls=wrap(a['d'],300);y-=22;panel(im,x+60,y-46,350,100);text(im,x+78,y-30,a['fr'],(224,206,250));
    for j,t in enumerate(ls):text(im,x+78,y-10+j*22,t,(226,212,246))
    bar(im,1,len(dn),16,'Vie sur place');text(im,44,1044,'Aucun ordre imposé ici : chacun suit la branche qui lui plaît.',(190,170,224));im.convert('RGB').save('3_vie.png')
for f in sys.argv[1:] or['mapmain','fiche','vie']:globals()[f]()
