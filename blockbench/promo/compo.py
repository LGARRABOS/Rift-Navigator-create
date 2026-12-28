from elem import *
from PIL import ImageFilter,ImageDraw
SKY=Image.open(R+'sky.png').convert('RGB'); RAYS=Image.open(R+'rays.png').convert('RGB'); HALO=Image.open(R+'halo.png').convert('RGB')
C={}
def spr(n,h,flip=False,rot=0):
    """element a la hauteur h, premultiplie"""
    k=(n,h,flip,rot)
    if k in C:return C[k]
    a=load(n) if (n,) not in C else C[(n,)]; C[(n,)]=a
    w=round(a.shape[1]*h/a.shape[0]); fil=Image.LANCZOS if h<a.shape[0] else Image.BICUBIC
    ch=[np.asarray(Image.fromarray(a[...,i]).resize((w,h),Image.BOX if h*2<a.shape[0] and 0 else fil).rotate(rot,Image.BICUBIC,expand=True)) for i in range(4)]
    o=np.stack(ch,-1); o=np.clip(o,0,[255.]*3+[1.]); C[k]=o[:,::-1] if flip else o; return C[k]
class Toile:
    def __init__(s,w,h,ax=.5,ay=.5,dark=1.):
        k=max(w/SKY.width,h/SKY.height)*1.02; i=SKY.resize((round(SKY.width*k),round(SKY.height*k)),Image.BICUBIC); x,y=int((i.width-w)*ax),int((i.height-h)*ay)
        s.w,s.h=w,h; s.a=np.asarray(i.crop((x,y,x+w,y+h))).astype(np.float32)*dark
    def _clip(s,o,x,y):
        x,y=int(x),int(y);x0,y0=max(0,x),max(0,y);x1,y1=min(s.w,x+o.shape[1]),min(s.h,y+o.shape[0])
        return (None if x0>=x1 or y0>=y1 else (o[y0-y:y1-y,x0-x:x1-x],slice(y0,y1),slice(x0,x1)))
    def glow(s,img,cx,cy,w,h,k=1):
        o=np.asarray(img.resize((int(w),int(h)),Image.BICUBIC)).astype(np.float32)*k; q=s._clip(o,cx-w/2,cy-h/2)
        if q:o,Y,X=q; b=s.a[Y,X]; s.a[Y,X]=b+o*(1-b/255*.8)
    def put(s,n,cx,cy,h,flip=False,rot=0,haze=0,light=1.,flou=0,ombre=0):
        o=spr(n,int(h),flip,rot)
        if flou:
            from numpy import pad
            p=int(flou*3);o=np.stack([np.asarray(Image.fromarray(np.pad(o[...,i],p)).filter(ImageFilter.GaussianBlur(flou))) for i in range(4)],-1)
        x,y=cx-o.shape[1]/2,cy-o.shape[0]/2
        if ombre: # halo sombre pour detacher la silhouette
            p=int(h*.12);sm=Image.fromarray((np.pad(o[...,3],p)*255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(h*.035));q=s._clip(np.asarray(sm)/255.,x-p,y-p)
            if q:a,Y,X=q;s.a[Y,X]*=1-a[...,None]*ombre
        q=s._clip(o,x,y)
        if q:
            o,Y,X=q;c=o[...,:3]*light;al=o[...,3:]
            if haze:c=c*(1-haze)+np.array([120,70,185],np.float32)*haze*al
            s.a[Y,X]=s.a[Y,X]*(1-al)+c
    def etoiles(s,n,seed,g=3,haut=1.,logo=None):
        """logo=(cx,cy,w) : aucune etoile derriere ni autour du logo"""
        r=np.random.RandomState(seed)
        for _ in range(n):
            x,y=int(r.randint(0,s.w)//g*g),int(r.rand()**1.3*s.h*haut//g*g);k=r.choice([.35,.6,.9]);d=g if r.rand()<.8 else g*2
            if logo and abs(x-logo[0])<logo[2]*.54 and abs(y-logo[1])<logo[2]*.31:continue
            s.a[y:y+d,x:x+d]+=(np.array([255,235,255])-s.a[y:y+d,x:x+d])*k
    def ombre_lin(s,x0,x1,k):
        """assombrit de x0 (fort) a x1 (rien)"""
        t=np.clip((np.arange(s.w)-x0)/(x1-x0),0,1);t=t*t*(3-2*t);s.a*=(1-k*(1-t))[None,:,None]
    def vignette(s,k=.35):
        y,x=np.mgrid[-1:1:s.h*1j,-1:1:s.w*1j];s.a*=(1-k*np.clip((x*x*.7+y*y*.8)-.35,0,1))[...,None]
    def logo(s,cx,cy,w):
        l=Image.open('sp/logotype.png');l=l.resize((int(w),int(l.height*w/l.width)),Image.LANCZOS if w<l.width else Image.NEAREST)
        a=np.asarray(l).astype(np.float32);al=a[...,3:]/255;x,y=cx-l.width/2,cy-l.height/2
        p=int(w*.15);sm=np.asarray(Image.fromarray(np.pad(a[...,3],p).astype(np.uint8)).filter(ImageFilter.GaussianBlur(w*.03)))/255.
        q=s._clip(sm,x-p,y-p)
        if q:m,Y,X=q;s.a[Y,X]*=1-m[...,None]*.6
        q=s._clip(np.concatenate([a[...,:3],al],-1),x,y);o,Y,X=q;s.a[Y,X]=s.a[Y,X]*(1-o[...,3:])+o[...,:3]*o[...,3:]
    def rift(s,n,cx,cy,h,rays=1.):
        s.glow(RAYS,cx,cy,h*2.1,h*2.1,.9*rays);s.glow(HALO,cx,cy,h*.8,h*1.0,.75*rays);s.put(n,cx,cy,h)
    def img(s):return Image.fromarray(np.clip(s.a,0,255).astype(np.uint8))
