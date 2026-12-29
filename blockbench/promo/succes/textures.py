# Images de l'ecran des succes : iles (iles.js puis prev.py, dans sp/), baleine, dirigeable, cadres, lueurs.
import sys,os,numpy as np
from PIL import Image
R=sys.argv[1]+'/';PR=R+'docs/promo/';O=R+'src/main/resources/assets/therift/textures/gui/journey/';os.makedirs(O,exist_ok=True)
def save(im,n,w=None):
    im=im.convert('RGBA');im=im.crop(im.getbbox())
    if w:
        a=np.asarray(im).astype(np.float32);p=a.copy();p[...,:3]*=p[...,3:]/255;h=round(im.height*w/im.width)
        p=np.stack([np.asarray(Image.fromarray(p[...,i]).resize((w,h),Image.LANCZOS)) for i in range(4)],-1);al=np.clip(p[...,3:],0,255);p[...,:3]/=np.maximum(al,1)/255;p[...,3:]=al;im=Image.fromarray(p.clip(0,255).astype('uint8'))
    im.save(O+n+'.png',optimize=True);print(n,im.size,os.path.getsize(O+n+'.png')//1024,'ko')
for n,w in dict(village=1150,temple=1040,reef=1200,forest=1000).items():save(Image.open(f'sp/{n}.png'),n,w)
c=np.asarray(Image.open('sp/crystal.png')).astype(float);c[...,:3]=c[...,:3]*.38+np.array([98,56,158])*.62;c[...,3]*=.9;save(Image.fromarray(c.astype('uint8')),'unknown',400)
save(Image.open(PR+'baleine_profil.png'),'whale',620);save(Image.open(PR+'baleine_troisq.png'),'whale_close',900);save(Image.open(PR+'element_ship.png'),'ship',900)
# cadres : colonnes etape, objectif, defi (petit puis grand) ; lignes obtenu, prochain, a faire
C=[((40,18,8),(255,214,120),(196,134,58),(70,38,116)),((40,10,60),(255,240,255),(232,140,255),(104,48,170)),((18,9,34),(96,78,134),(66,50,100),(34,20,60))]
A=np.zeros((84,168,4),'uint8')
for col in range(6):
    kind,n='tgc'[col//2],12 if col%2 else 10;j,i=np.abs(np.mgrid[-n:n+1,-n:n+1]);s=i+j
    m=s<=n*1.55 if kind=='t' else np.hypot(i,j)<=n+.3 if kind=='g' else (s<=n*1.45)|((np.minimum(i,j)<=2)&(s<=n+1))|((np.abs(i-j)<=1)&(i<=n-2))
    er=lambda q:q&np.roll(q,1,0)&np.roll(q,-1,0)&np.roll(q,1,1)&np.roll(q,-1,1)
    q=np.pad(m,1);e1=er(q);e2=er(e1);e3=er(e2);z=q.shape[0];o=13-z//2
    for r in range(3):
        c=A[r*28+o:r*28+o+z,col*28+o:col*28+o+z]
        for mk,k in zip((q,e1,e2,e3),C[r]):c[mk]=k+(255,)
        if r==0:h=z//2;c[:h][e1[:h]&~e2[:h]]=(255,238,170,255)
Image.fromarray(A).save(O+'frames.png',optimize=True)
y,x=np.mgrid[-1:1:128j,-1:1:128j];v=np.clip(1-np.hypot(x,y),0,1)**2*255
Image.merge('RGB',[Image.fromarray(v.astype('uint8'))]*3).save(O+'glow.png',optimize=True)
def dark(n,k):Image.fromarray((np.clip(k,0,1)[...,None]*np.array([1,.97,1])*255).clip(0,255).astype('uint8')).save(O+n+'.png',optimize=True)
y,x=np.mgrid[-1:1:64j,-1:1:128j];dark('shadow',1-.72*np.clip(1-np.hypot(np.maximum(np.abs(x)-.6,0)/.4,y),0,1)**1.3)
y,x=np.mgrid[-1:1:135j,-1:1:240j];dark('vignette',1-.35*np.clip(x*x*.6+y*y*.7-.3,0,1))
