"""Piste B, « Trois vagues » : nerveuse, mi mineur, 144 a la noire ; trois parties de seize mesures, chacune plus forte."""
from moteur import *
s=Score(144)
CH={'Em':(40,43,47),'C':(36,40,43),'D':(38,42,45),'G':(43,47,50),'Am':(45,48,52),'B':(35,39,42),'E':(40,44,47)}
PROG=['Em','Em','C','D','Em','G','Am','B']
TH=[(0,1.5,59),(1.5,1.5,64),(3,1,67),(4,4,66),(8,1.5,64),(9.5,1.5,66),(11,1,62),(12,4,59),(16,1.5,60),(17.5,1.5,64),(19,1,69),(20,4,67),
(24,1.5,66),(25.5,1.5,67),(27,1,64),(28,2,66),(30,2,62),(32,1.5,59),(33.5,1.5,64),(35,1,71),(36,2,69),(38,2,67),(40,1.5,62),(41.5,1.5,67),(43,1,71),(44,4,74),
(48,1.5,72),(49.5,1.5,71),(51,1,69),(52,4,64),(56,1.5,66),(57.5,1.5,64),(59,1,63),(60,2,66),(62,2,63)]
def low(R): return R-12 if R>40 else R
def pad(p,b,d,ks,x0,x1,v=90): s.note(p,b,d,ks,v,.01); s.curve(p,b,b+d*.6,x0,x1); s.curve(p,b+d*.6,b+d,x1,x0*.7+x1*.3)
def bar(b,ch,v,basses=1,hi=0,bright=700):
    R,T,F=CH[ch]; L=low(R); acc=(0,3,6)
    for i in range(8):
        a=i in acc; s.fx(b+i/2,pulse,L,.17,(.95 if a else .6)*basses,bright+(300 if a else 0))
        k={0:R+12,3:T+12,6:F+(0 if F>42 else 12)}.get(i,R if R>38 else R+12); s.note('vc',b+i/2,.3,k,v+(18 if a else -6))
        if a: s.note('cb',b+i/2,.35,L,v+10); s.note('pizz',b+i/2,.4,R,v)
        if hi: 
            q=(R,F,R+12,T+12,R+12,F,T+12,F)[i]+(24 if R<40 else 12); s.note('vln2',b+i/2,.26,q,v-4+(14 if a else 0))
        if hi>1: s.note('vla',b+i/2,.26,(T,R)[i%2]+(24 if R<40 else 12),v-8+(14 if a else 0))
def drums(b,v,lvl,fill=False):
    for i,a in((0,1),(3,.78),(6,.88)): s.note('taiko',b+i/2,.5,45 if i==0 else 48,v*a)
    s.fx(b,boom,.8,110,42,.3); s.note('gc',b,1,43,v*.9)
    if lvl>1:
        s.note('taiko',b+1,.3,57,v*.45); s.note('taiko',b+2,.3,55,v*.6); s.fx(b+1.5,boom,.45,110,42,.25); s.note('kit',b+2,.5,38,v*.62)
        for i in(1,2,5,7): s.note('taiko',b+i/2+.25,.2,60,v*.3)
    if lvl>2: s.note('timb',b,.8,40,v*.8); s.note('timb',b+3,.5,35,v*.75); s.fx(b+3,boom,.5,110,42,.25); s.note('kit',b+3.5,.4,38,v*.4)
    if fill:
        for i in range(8): s.note('taiko',b+2+i/4,.2,55-(i//2)*3,v*(.45+.07*i))
def theme(p,b,tr,v,x,part=(0,64)):
    for t,d,k in TH:
        if part[0]<=t<part[1]: s.note(p,b+t,d*.95,k+tr,v,.007)
    for q in range(int(part[0]//8),int(part[1]//8)): s.curve(p,b+q*8,b+q*8+5,x*.8,x); s.curve(p,b+q*8+5,b+q*8+8,x,x*.8)
def spark(b,ch,v):  # eclats de cristal en doubles croches
    R,T,F=CH[ch]; r=(R+48 if R<40 else R+36)
    for i,k in enumerate((r,r+7,r+12,r+7+ (T-R),r+12,r+7)): s.note('cel',b+i*.5,.6,k,v-3*i)
def alerte(o,name='al'):
    s.section(name,o); s.note('cloche',0,6,40,85); s.fx(0,boom,1.); s.fx(0,drone,(28,40),30.,.2,1.,280)
    for m in range(18):
        b=m*4; ch='Em' if m<8 else 'C' if m<12 else 'Am' if m<14 else 'B'; R=low(CH[ch][0])
        for i in range(8):
            if m>=4: s.fx(b+i/2,pulse,R,.17,(.35+.035*m)*(1 if i in(0,3,6) else .6),220+45*m)
        if m%2==0 and m<14: spark(b,ch,58)
        s.note('gc',b,1,43,55+3*m); s.note('gc',b+1.5,1,43,40+3*m)
        if m>=8: s.note('taiko',b,.4,45,50+3*m); s.note('taiko',b+1.5,.4,48,40+3*m); s.note('taiko',b+3,.4,48,45+3*m)
        if m>=10:
            for i in range(8): s.note('vc',b+i/2,.3,CH[ch][0]+(12 if i in(0,3,6) else 0),40+3*m+(12 if i in(0,3,6) else 0))
    s.curve('vc',0,72,100,100); s.curve('vlaT',16,72,20,118); s.note('vlaT',16,16,(59,64),80); s.note('vlaT',32,16,(60,64),85); s.note('vlaT',48,8,(60,69),90); s.note('vlaT',56,16,(59,63,66),95)
    s.curve('vlnT',40,72,20,118); s.note('vlnT',40,16,(76,79),85); s.note('vlnT',56,16,(75,83),95)
    s.curve('cor',24,72,45,115); 
    for t,d,k in((24,1.5,59),(25.5,1.5,64),(27,1,67),(28,8,66),(40,1.5,60),(41.5,1.5,64),(43,1,69),(44,8,67),(56,16,(59,66))): s.note('cor',t,d*.97,k,90)
    for i in range(32): s.note('taiko',64+i/4,.2,57-(i//8)*3,40+2.3*i)
    s.fx(72-9.6,riser,4.,1.1)
def boucle(o,name='bo'):
    s.section(name,o)
    for p in('vc','cb','vla','vln2','vln'): s.curve(p,0,192,102,102)
    s.fx(0,crash,1.); s.note('kit',0,3,49,75)
    for w in range(3):
        O=w*64
        if w: s.fx(O,crash,.8+.3*w); s.note('kit',O,3,57,70+12*w)
        for i,ch in enumerate(PROG):
            R,T,F=CH[ch]; b=O+i*8
            for m in(0,4):
                bar(b+m,ch,(66,74,84)[w],(.8,.9,1.)[w],0 if w==0 and i<4 else 1 if w<2 else 2,(550,750,1000)[w]); drums(b+m,(84,94,108)[w],1+w if i or w else 1,fill=m==4 and i in(3,7))
            if w==0: 
                pad('tbn',b,3.2,(low(R),low(R)+12),55,112); spark(b+4,ch,62)
                if i>3: pad('aah',b,7.8,(R+24 if R<40 else R+12,F+12),40,75)
            else:
                hi=24 if R<40 else 12; pad('aah',b,7.9,(R+hi,T+hi,F+hi) if w==2 else (R+hi,F+hi-12),(45,80)[w-1],(80,112)[w-1]); pad('tuba',b,7.6,low(R),70,(95,115)[w-1])
            if w==2:
                for q in(0,1.5,3,4,5.5,7): pad('tpt',b+q,.4,(R+hi,F+hi),100,114,104)
            if w==1: spark(b+4,ch,48)
        s.fx(O+64-6,riser,2.5,.8)
    theme('cor',64,0,102,112); theme('tbn',64,-12,82,85,(32,64))
    theme('cor',128,0,112,122); theme('tbn',128,-12,105,112); theme('vlnL',128,12,108,118); theme('vcL',128,-12,90,100)
def fin(o,win):
    s.section('fw' if win else 'fl',o); s.note('gc',0,2,43,112); s.fx(0,boom,1.3); s.fx(0,crash,1.2); s.note('timb',0,2,40,112)
    if win:
        seq=((0,1.5,59),(1.5,1.5,64),(3,1,68),(4,3.9,71),(8,1.5,69),(9.5,1.5,68),(11,1,66),(12,14,68))
        for t,d,k in seq: s.note('cor',t,d*.97,k,110); s.note('vlnL',t,d*.97,k+12,104)
        for p,v in(('tbn',(40,47)),('tuba',(28,)),('vcL',(52,56)),('cbL',(28,)),('aah',(64,68,71))):
            s.note(p,0,7.9,v,100); s.note(p,8,3.9,[k+{'tbn':-7 if k==40 else -2,'tuba':5,'cbL':5}.get(p,(0 if k in(52,64,68) and k!=68 else 1 if k in(56,68) else -2)) if p in('vcL','aah','tuba','cbL') else k+5 for k in v],100); s.note(p,12,14,v,100)
        for p in('cor','vlnL','tbn','tuba','vcL','cbL','aah'): s.curve(p,0,10,95,118); s.curve(p,12,16,118,105); s.curve(p,16,26,105,12)
        s.fx(12,boom,1.); s.note('gc',12,2,43,100); s.note('timb',12,2,40,100)
        for i,k in enumerate((88,92,95,100,104,100,95,92,88)): s.note('cel',13+i,3,k,74-4*i); s.note('cris',13+i,4,k-12,52-3*i)
    else:
        s.note('cloche',0,8,40,90); s.fx(0,drone,(28,40,41),12.,1.,.25,240)
        for t,d,k in((0,3,64),(3,3,62),(6,2,60),(8,8,59),(16,3,53),(19,7,52)): s.note('cor',t,d*.98,k,98); s.note('vcL',t,d*.98,k-12,95)
        for p in('cor','vcL'): s.curve(p,0,12,108,80); s.curve(p,12,26,80,12)
        s.note('tbn',0,5,(40,41),102); s.curve('tbn',0,5,112,15); s.note('ooh',6,10,(52,59,65),85); s.note('ooh',16,10,(52,59,64),80); s.curve('ooh',6,12,40,92); s.curve('ooh',12,26,92,10)
        s.note('cbL',6,20,40,92); s.curve('cbL',6,26,95,15)
        for i,b in enumerate((6,12,18,23)): s.note('gc',b,1,43,82-14*i); s.note('gc',b+.9,1,43,62-12*i); s.fx(b,boom,.6-.12*i)
        s.note('cel',20,4,89,45); s.note('cel',22,4,88,38)
PIECE=dict(nom='B_trois_vagues',al=72,bo=192,s=s,f=(alerte,boucle,lambda o:fin(o,True),lambda o:fin(o,False)))
