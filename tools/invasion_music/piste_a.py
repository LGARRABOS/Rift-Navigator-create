"""Piste A, « Le territoire avance » : lourde, re mineur, 96 a la noire."""
from moteur import *
s=Score(96)
CH={'Dm':(38,41,45),'Bb':(34,38,41),'F':(41,45,48),'Eb':(39,43,46),'A':(33,37,40),'Gm':(43,46,50),'D':(38,42,45)}
PROG=['Dm','Dm','Bb','F','Dm','Eb','A','Dm']; TURN=PROG[:7]+['A']
TH=[(0,3,62),(3,1,63),(4,2,62),(6,2,57),(8,3,58),(11,1,60),(12,4,57),(16,3,62),(19,1,65),(20,2,67),(22,1,65),(23,1,63),(24,3,62),(27,1,61)]
def osti(b,ch,v,oct2=False,dens=1):
    R,T,F=CH[ch]; R2=R-12 if R>40 else R; acc=dict(zip((0,3,6,8,11,14),(R+12,T+12,R+13 if ch=='Dm' else R+14,R+12,F,T)))
    for i in range(16):
        a=i in acc
        if not a and dens<1 and i%2: continue
        s.note('vc',b+i/4,.2,acc.get(i,R),v+(18 if a else -8))
        if a: s.note('cb',b+i/4,.22,R2,v+10); 
        if a and i in(0,6,8,14): s.note('pizz',b+i/4,.3,R,v+8)
        if oct2: s.note('vla',b+i/4,.18,acc.get(i,R+12)+(12 if a else 0),v-6+(14 if a else 0))
def drums(b,v,full=False,fill=False):
    for i,a in((0,1),(3,.62),(6,.75),(8,.92),(10,.5),(11,.6),(14,.78)): s.note('taiko',b+i/4,.5,45 if i in(0,8) else 50,v*a)
    s.note('gc',b,1,40,v); s.fx(b,boom,1.0)
    if full:
        s.note('gc',b+1.5,1,43,v*.7); s.note('gc',b+2,1,40,v*.9); s.fx(b+2,boom,.6)
        for i in range(16):
            if i%2 or i in(4,12): s.note('taiko',b+i/4,.3,57,v*(.62 if i in(4,12) else .33))
        s.note('timb',b,1,38,v*.8); s.note('timb',b+3,.5,45,v*.7); s.note('timb',b+3.5,.5,38,v*.7)
    if fill:
        for i in range(8): s.note('taiko',b+2+i/4,.3,52-(i//2)*2,v*(.45+.07*i))
def pad(p,b,d,ks,x0,x1,v=90): s.note(p,b,d,ks,v,.01); s.curve(p,b,b+d*.6,x0,x1); s.curve(p,b+d*.6,b+d,x1,x0*.7+x1*.3)
def theme(p,b,tr,v,x,end=61):
    for t,d,k in TH+[(28,4,end)]: s.note(p,b+t,d*.97,k+tr,v,.008)
    for q in range(4): s.curve(p,b+q*8,b+q*8+5,x*.75,x); s.curve(p,b+q*8+5,b+q*8+8,x,x*.75)
def crystals(b,bars,v,seed):
    r=np.random.default_rng(seed); ks=[86,87,93,89,86,81,82,87]
    t=0;i=0
    while t<bars*4-2: s.note('cel',b+t,2,ks[i%8],v); s.note('cris',b+t,3,ks[i%8]-12,v*.8); s.note('cel',b+t+.75,1,ks[i%8],v*.45); t+=[2.5,1.5,3,1][i%4]; i+=1
def alerte(o,name='al'):
    s.section(name,o)
    s.fx(0,drone,(26,38),30.,.15,1.0,260); s.note('cloche',0,4,38,80); s.note('gc',0,2,40,70); s.fx(0,boom,.8)
    crystals(1,5,50,1)
    for b in range(4,48,4): # battement qui se rapproche
        for q in ([0,.5] if b<16 else [0,.5,2,2.5]): s.note('gc',b+q,1,40,45+b if q%1==0 else 30+b*.8)
        s.fx(b,boom,min(1,.4+b/60))
    s.curve('ooh',8,32,30,90); s.note('ooh',8,12,(50,57),80); s.note('ooh',20,12,(51,58),80)
    s.curve('vlaT',12,48,20,120); s.note('vlaT',12,12,(62,65),80); s.note('vlaT',24,12,(63,67),85); s.note('vlaT',36,12,(61,64,69),95)
    s.curve('vlnT',24,48,20,120); s.note('vlnT',24,12,(74,75),80); s.note('vlnT',36,12,(73,81),95)
    s.curve('tbn',16,24,25,95); s.note('tbn',16,7.5,(38,45),85); s.curve('tbn',24,32,30,105); s.note('tbn',24,7.5,(39,46),90)
    s.curve('cor',32,48,45,115); s.note('cor',32,3,62,85); s.note('cor',35,1,63,85); s.note('cor',36,11.5,(57,61),95)
    s.curve('vc',0,99,95,95); s.curve('cb',0,99,95,95)
    for i,ch in enumerate(['Dm','Dm','Eb','Eb','A','A']): osti(24+i*4,ch,44+8*i,dens=.5 if i<3 else 1)
    for i in range(32): s.note('taiko',40+i/4,.3,50-(i//8)*2,40+2.2*i)
    s.fx(48-6.4,riser,4.,1.1)
def boucle(o,name='bo'):
    s.section(name,o)
    for p in('vc','cb','vla'): s.curve(p,0,128,100,100)
    # 1. la marche
    s.fx(0,crash,1.); s.note('kit',0,3,49,70)
    for i,ch in enumerate(PROG):
        osti(i*4,ch,72); drums(i*4,92,fill=i in(3,7))
    for b,k in((0,(38,50)),(8,(34,46)),(16,(38,50)),(20,(39,51)),(24,(33,45))): pad('tbn',b,3.6,k,50,112)
    for b,k in((4,(57,63)),(12,(57,60)),(20,(58,63)),(28,(57,62))): pad('cor',b+2,1.9,k,60,108)
    # 2. le theme aux cors
    for i,ch in enumerate(PROG):
        osti(32+i*4,ch,76,oct2=i>3); drums(32+i*4,98,full=i%2==1,fill=i in(3,7)); R,T,F=CH[ch]
        pad('aah',32+i*4,3.95,(R+24,F+12) if R<40 else (R+12,F+12),45,80); pad('tuba',32+i*4,3.6,R-12 if R>40 else R,60,95)
    theme('cor',32,0,100,112); theme('tbn',32,-12,80,80)
    # 3. le creux : cristaux, choeur bas, tremolos
    s.note('gc',64,2,40,100); s.fx(64,boom,1.1); s.fx(64,crash,.7); s.fx(64,drone,(26,38),20.,.7,.9,280)
    crystals(65,6,66,2)
    for i,(c,k) in enumerate(zip(('Dm','Dm','Eb','Eb','Gm','Gm','A','A'),((50,57),(50,57),(51,58),(51,58),(50,55),(50,55),(49,57),(49,57)))):
        b=64+i*4
        if i%2==0: pad('ooh',b,7.9,k,55,95); pad('vlaT',b,7.9,tuple(x+12 for x in k),30+i*8,60+i*8)
        for q in(0,.5,2.5): s.note('gc',b+q,1,40,62+3*i); 
        s.note('taiko',b+3,.4,45,50+4*i); s.note('taiko',b+3.5,.4,50,45+4*i)
        if i>3: osti(b,c,46+6*(i-4),dens=.5 if i<6 else 1); pad('cor',b,3.8,k[1],40+i*6,60+i*7)
    s.curve('vlnT',80,96,20,118); s.note('vlnT',80,8,(74,79),85); s.note('vlnT',88,8,(73,81),95)
    for i in range(24): s.note('taiko',90+i/4,.3,50-(i//8)*2,42+2.6*i)
    s.fx(96-6.4,riser,4.,1.2)
    # 4. l'assaut
    s.fx(96,crash,1.3); s.note('kit',96,3,57,90); s.fx(112,crash,.9)
    for i,ch in enumerate(TURN):
        b=96+i*4; osti(b,ch,84,oct2=True); drums(b,108,full=True,fill=i in(3,7)); R,T,F=CH[ch]; lo=R-12 if R>40 else R
        pad('aah',b,3.95,tuple(x+24 for x in(R,T,F)) if R<40 else tuple(x+12 for x in(R,T,F)),80,112); pad('tuba',b,3.7,lo,85,115)
        for q in(0,1.5,3): pad('tpt',b+q,.45,(R+24 if R<40 else R+12,F+12),105,115,105)
    theme('cor',96,0,112,122); theme('tbn',96,-12,105,112); theme('vlnL',96,12,105,118); theme('vcL',96,-12,90,100)
    s.fx(128-3.2,riser,2.,.7)
def victoire(o):
    s.section('vi',o); s.note('gc',0,2,40,110); s.fx(0,boom,1.2); s.fx(0,crash,1.1); s.note('timb',0,2,38,110)
    for p,ks in(('cor',(57,62)),('tbn',(38,50)),('tuba',(38,)),('vlnL',(74,78)),('vcL',(50,54)),('cbL',(38,))):
        s.curve(p,0,1.5,115,80); s.curve(p,1.5,6,80,118); s.curve(p,8,15,115,15)
        if p not in('cor','vlnL'): s.note(p,0,3.8,ks,100); s.note(p,4,3.9,[k-7 if k<45 else k+(1 if k==54 else 5 if k==50 else 0) for k in ks] if p!='tbn' else (43,50),100); s.note(p,8,7,ks,100)
    for t,d,k in((0,1.5,62),(1.5,.5,64),(2,2,66),(4,1.5,67),(5.5,.5,66),(6,2,64),(8,7,62)): s.note('cor',t,d*.98,k,108); s.note('vlnL',t,d*.98,k+12,100)
    s.note('cor',8,7,(57,66),95); s.note('aah',0,7.9,(62,69),95); s.note('aah',8,7,(62,66,69),100); s.curve('aah',0,8,80,112); s.curve('aah',8,15,112,15)
    s.note('timb',8,3,38,95); s.fx(8,boom,.9); s.note('gc',8,2,40,90)
    for i,k in enumerate((86,90,93,98,102,98,93,90,86)): s.note('cel',9+i*.5,2,k,70-4*i); s.note('cris',9+i*.5,3,k-12,55-3*i)
def defaite(o):
    s.section('de',o); s.note('gc',0,2,40,112); s.fx(0,boom,1.3); s.fx(0,crash,.9); s.note('cloche',0,6,38,85)
    s.fx(0,drone,(26,38,39),12.,1.,.25,240)
    for p in('cor','vcL'): s.curve(p,0,8,105,75); s.curve(p,8,17,75,12)
    for t,d,k in((0,3,62),(3,1,63),(4,3,62),(7,1,60),(8,3,58),(11,1,57),(12,5,50)): s.note('cor',t,d*.98,k,95); s.note('vcL',t,d*.98,k-12,95)
    s.note('ooh',4,6,(50,57,63),85); s.note('ooh',10,7,(50,57,62),80); s.curve('ooh',4,8,40,90); s.curve('ooh',8,17,90,10)
    s.note('tbn',0,4,(38,39),100); s.curve('tbn',0,4,110,20); s.note('cbL',4,13,38,90); s.curve('cbL',4,17,95,15)
    for i,b in enumerate((4,8,12,15)): s.note('gc',b,1,40,80-14*i); s.note('gc',b+.6,1,40,60-12*i); s.fx(b,boom,.6-.12*i)
    s.note('cel',13,3,87,45); s.note('cel',14.5,3,86,38)
PIECE=dict(nom='A_le_territoire_avance',al=48,bo=128,s=s,f=(alerte,boucle,victoire,defaite))
