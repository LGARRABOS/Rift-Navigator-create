import sys
from compo import *
def decor(t,k,cx,cy,gauche=False):
    """scene principale : faille, dirigeable, baleine ; k = hauteur de reference, (cx,cy) = centre de la faille"""
    p=lambda n,x,y,h,**o:t.put(n,cx+x*k,cy+y*k,h*k,**o)
    t.rift('rift_monde',cx,cy,1.06*k)
    p('isle_d',-.36,-.2,.12,haze=.55); p('isle_c',.80,-.03,.2,haze=.45); p('isle_d',1.05,-.3,.12,flip=True,haze=.6)
    if gauche:p('ship',-.43,-.09,.36,flip=True,haze=.03)
    else:p('ship',.40,-.31,.26,flip=True,haze=.05)
    p('isle_b',-.33,.42,.36,haze=.06); p('isle_a',.72,.47,.5)
    p('w_troisq',.36,.17,.6,ombre=.4)
def banniere(texte=True):
    t=Toile(1920,1080,.6,.5); t.etoiles(150,4,4,.8,logo=(400,500,620) if texte else None); t.put('isle_b',170,850,250,haze=.4)
    decor(t,1080,1130 if texte else 960,490,not texte)
    if texte:t.ombre_lin(0,800,.4)
    t.vignette()
    if texte:t.logo(400,500,620)
    return t.img()
def social():
    t=Toile(1280,640,.6,.5); t.etoiles(110,5,3,.8,logo=(285,300,450)); decor(t,640,810,300); t.ombre_lin(0,560,.4); t.vignette(); t.logo(285,300,450); return t.img()
def entete():
    t=Toile(1500,500,.6,.45); t.etoiles(120,6,3,.9,logo=(400,235,440)); t.put('isle_b',90,430,150,haze=.4); decor(t,500,960,240); t.ombre_lin(0,700,.35); t.vignette(); t.logo(400,235,440); return t.img()
def page():
    t=Toile(1920,480,.6,.45); t.etoiles(130,7,4,.9,logo=(520,225,440)); t.put('isle_b',120,420,170,haze=.4); t.put('isle_a',1800,410,250,haze=.3); decor(t,480,1230,228); t.ombre_lin(0,800,.35); t.vignette(); t.logo(520,225,440); return t.img()
def youtube():
    # seule la bande centrale 1546 x 423 est visible partout
    t=Toile(2560,1440,.55,.5); t.etoiles(220,8,4,.9,logo=(765,705,480)); cx,cy=1560,700
    t.rift('rift_monde',cx,cy,1240); p=t.put
    p('isle_d',960,330,150,haze=.55); p('isle_c',2310,380,330,haze=.4); p('isle_b',330,1010,380,haze=.3); p('isle_a',2250,1210,760); p('isle_b',980,1290,480,haze=.05); p('ship',1195,690,175,flip=True,haze=.03)
    p('w_troisq',1790,745,440,ombre=.4); t.vignette(.45); t.logo(765,705,480); return t.img()
def miniature():
    t=Toile(1280,720,.7,.5); t.etoiles(70,9,4,.8,logo=(255,565,430)); cx,cy=600,330
    t.rift('rift_monde',cx,cy,860); t.put('ship',262,190,245,flip=True,haze=.03); t.put('isle_a',1180,640,430)
    t.put('w_troisq',858,375,640,ombre=.45); t.vignette(.4); t.logo(255,565,430); return t.img()
# --- logo rond : anneau de laiton du logo d'origine, faille dedans, baleine qui en sort
def anneau(N,dedans):
    S=2;n=N*S;c=n/2;m=Image.new('L',(n,n));d=ImageDraw.Draw(m);T=20;ro,ri,rt=.435,.36,.478
    pts=[]
    for i in range(T):
        for f,r in((-.5,ro),(-.27,ro),(-.17,rt),(.17,rt),(.27,ro)):
            a=(i+f)/T*2*math.pi-math.pi/2;pts.append((c+math.cos(a)*r*n,c+math.sin(a)*r*n))
    return pts,ri,S
def logo(N=1024,plein=False):
    pts,ri,S=anneau(N,0);n=N*S;c=n/2
    t=Toile(N,N,.75,.45,.75)
    if not plein:
        t.etoiles(40,3,max(2,N//256)); t.rift('rift_monde',N*.395,N*.485,N*1.06,.9)
        a=t.a;disc=Image.new('L',(n,n));ImageDraw.Draw(disc).ellipse([c-n*.375]*2+[c+n*.375]*2,fill=255)
        dk=np.asarray(disc.resize((N,N),Image.LANCZOS))/255.
        # ombre interieure
        yy,xx=np.mgrid[-.5:.5:N*1j,-.5:.5:N*1j];rr=np.hypot(xx,yy);a*=(1-.6*np.clip((rr-.27)/.1,0,1))[...,None]
        g=Image.new('L',(n,n));gd=ImageDraw.Draw(g);gd.polygon(pts,fill=255);gd.ellipse([c-n*ri]*2+[c+n*ri]*2,fill=0)
        def out(im,k):return np.asarray(im.filter(ImageFilter.MaxFilter(3)).resize((N,N),Image.LANCZOS))/255.
        ga=np.asarray(g.resize((N,N),Image.LANCZOS))/255.
        w=max(3,int(N*.0085))//2*2+1;bord=np.asarray(g.resize((N,N),Image.LANCZOS).filter(ImageFilter.MaxFilter(w)))/255.
        lum=np.clip(.5-(xx+yy)*.75,0,1)[...,None];br=np.array([146,92,40.])*(1-lum)+np.array([246,204,120.])*lum
        # biseaux et rivets
        br*=(1+.22*np.clip(1-abs(rr-.425)/.006,0,1)-.25*np.clip(1-abs(rr-.372)/.008,0,1))[...,None]
        for i in range(10):
            q=(i+.5)/10*2*math.pi-math.pi/2;dx,dy=xx-math.cos(q)*.398,yy-math.sin(q)*.398;e=np.hypot(dx,dy);k=np.clip((.0125-e)*N,0,1)[...,None];kk=np.clip((.0155-e)*N,0,1)[...,None]
            br=br*(1-kk)+np.array([92,52,20.])*kk;br=br*(1-k)+np.array([255,232,160.])*k
        rgb=a*(1-bord[...,None])+np.array([58,30,14.])*bord[...,None];rgb=rgb*(1-ga[...,None])+br*ga[...,None];al=np.maximum(dk,bord)
        t.a=rgb*al[...,None];t.al=al
        o=spr('w_troisq',int(N*.54));cx,cy=N*.575,N*.62;bateau=N*.45,N*.205
    else:
        t.etoiles(40,3,max(2,N//256));t.rift('rift_monde',N*.40,N*.48,N*1.08,.9);t.vignette(.5);t.al=np.ones((N,N));o=spr('w_troisq',int(N*.54));cx,cy=N*.54,N*.60;bateau=N*.44,N*.235
    # contour sombre pour les petites tailles
    def colle(o,cx,cy):
        p=int(N*.03);op=np.pad(o,((p,p),(p,p),(0,0)));m=Image.fromarray((np.clip(op[...,3],0,1)*255).astype(np.uint8));r=max(3,int(N*.011))//2*2+1
        m=np.asarray(m.filter(ImageFilter.MaxFilter(r)).filter(ImageFilter.GaussianBlur(N/900)))/255.
        z,Y,X=t._clip(np.dstack([op,m]),cx-op.shape[1]/2,cy-op.shape[0]/2);m=z[...,4:]
        t.a[Y,X]=t.a[Y,X]*(1-m)+np.array([24,12,48.])*m;t.a[Y,X]=t.a[Y,X]*(1-z[...,3:4])+z[...,:3]
        t.al[Y,X]=1-(1-t.al[Y,X])*(1-np.maximum(m[...,0],z[...,3]))
    colle(spr('ship',int(N*.25)),*bateau);colle(o,cx,cy)
    if plein:return t.img()
    al=t.al[...,None];return Image.fromarray(np.dstack([np.clip(np.where(al>0,t.a/np.maximum(al,1e-3),0),0,255),al[...,0]*255]).astype(np.uint8))
def fond(n,h,contour=0):
    """element seul, transparent ; contour blanc pour les autocollants"""
    o=spr(n,h);p=int(h*.06);o=np.pad(o,((p,p),(p,p),(0,0)));al=np.clip(np.maximum(o[...,3],o[...,:3].max(-1)/255*1.0),0,1)[...,None];c=o[...,:3]/np.maximum(al,1e-3)
    if contour:
        m=Image.fromarray((o[...,3]*255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(contour*.6)).point(lambda v:min(255,int(v*14))).filter(ImageFilter.GaussianBlur(1.2));m=np.asarray(m)[...,None]/255.
        c2=o[...,:3]+255*m*(1-o[...,3:]);a2=np.maximum(m,o[...,3:]);c=c2/np.maximum(a2,1e-3);al=a2
    i=Image.fromarray(np.dstack([np.clip(c,0,255),al[...,0]*255]).astype(np.uint8));return i.crop(i.getchannel('A').point(lambda v:255 if v>8 else 0).getbbox())
F={'banniere_1920x1080':banniere,'fond_sans_texte_1920x1080':lambda:banniere(False),'social_1280x640':social,'entete_1500x500':entete,'page_1920x480':page,'youtube_2560x1440':youtube,'miniature_1280x720':miniature,'logo_1024':logo,'avatar_1024':lambda:logo(1024,True)}
for n in('profil','troisq','saut','face'):F['baleine_'+n]=lambda n=n:fond('w_'+n,1100);F['autocollant_'+n]=lambda n=n:fond('w_'+n,700,16);F['emoji_'+n]=lambda n=n:carre(fond('w_'+n,700,22),128)
F['autocollant_dirigeable']=lambda:fond('ship',600,16);F['emoji_dirigeable']=lambda:carre(fond('ship',600,22),128)
for n in('rift_monde','rift_nu','ship','isle_a','isle_b','isle_c'):F['element_'+n]=lambda n=n:fond(n,1000)
def carre(i,k):
    m=max(i.size);o=Image.new('RGBA',(m,m));o.paste(i,((m-i.width)//2,(m-i.height)//2));return o.resize((k,k),Image.LANCZOS)
if __name__=='__main__':[F[n]().save('out/'+n+'.png') for n in sys.argv[1:]]
