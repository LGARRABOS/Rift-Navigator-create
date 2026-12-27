import sys,math
sys.path.insert(0,'C:/Users/garra/Desktop/Rift-Navigator-create/blockbench/creatures/outil')
from bbent import *
D=(18,14,26);W=(245,245,250)
def eye(x,y,w=2,h=2):return[(x,y,w,h,D),(x,y,1,1,W)]
M={}
# 1. brouteur des marees : limace de mer en troupeau, branchies en panache
def grazer():
    m=Model('tide_grazer');A=(232,176,120);AL=(250,214,168);B=(196,84,120);T=(60,190,190);TL=(150,245,235)
    b=m.bone('body',(0,6,0))
    b.cube((-6,2,-9),(12,8,18),A,var=.06,grad=AL,speck=(B,.10))
    b.cube((-5,10,-7),(10,2,13),A,name='back',var=.06,speck=(B,.22))
    b.cube((-8,0,-10),(16,2,21),AL,name='skirt',var=.05,edge=B)
    b.cube((-4,1,11),(8,2,5),AL,name='tail',var=.05,edge=B)
    g=b.bone('gills',(0,12,3))
    for i,(x,z,h) in enumerate([(-4,2,6),(-1,1,8),(2,2,6),(-3,5,5),(1,5,5)]):
        g.cube((x,12,z),(2,h,1),T,name='gill',grad=TL,glow=True,var=.05)
    h=m.bone('head',(0,6,-9))
    h.cube((-5,2,-14),(10,8,5),A,var=.05,grad=AL,paint={'east':eye(1,2),'west':eye(2,2),'north':[(3,6,4,1,B)]})
    for x in(-4,2):h.cube((x,10,-13),(2,5,2),B,name='horn',grad=(255,150,180),var=.04)
    h.cube((-6,2,-16),(12,2,2),AL,name='lip',var=.04)
    return m
# 2. argentine d'air : petit poisson en banc
def minnow():
    m=Model('air_minnow');S=(190,214,232);SL=(240,250,255);B=(96,130,190);C=(150,240,255)
    b=m.bone('body',(0,8,0));p=[(0,1,7,1,C,True)]
    b.cube((-1,6,-4),(2,4,7),S,var=.04,grad=B,paint={'east':p,'west':p,'down':[(0,0,2,7,SL)]})
    b.cube((-1,7,-6),(2,2,2),S,name='head',var=.04,paint={'east':[(0,0,1,1,D)],'west':[(1,0,1,1,D)]})
    b.cube((0,10,-2),(0,2,4),B,name='fin')
    for x,r in((-1,35),(1,-35)):
        f=b.bone('wing',(x,8,-2),(0,0,r));f.cube((x-5 if x<0 else x,8,-2),(5,0,4),C,name='wing',alpha=190,var=.04)
    t=b.bone('tail',(0,8,3));t.cube((0,5,3),(0,6,4),B,name='tail_fin',grad=C)
    return m
# 3. tortue porte-corail
def turtle():
    m=Model('coralback_turtle');G=(88,128,118);GL=(140,178,152);SH=(150,104,70);SL=(206,160,104);R=(222,84,120);AM=(238,150,44);TU=(60,190,190)
    b=m.bone('body',(0,12,0))
    b.cube((-16,8,-18),(32,8,36),SH,var=.08,speck=(SL,.14),faces={'down':(220,196,150)})
    b.cube((-13,16,-15),(26,6,30),SH,name='shell2',var=.08,speck=(SL,.2))
    b.cube((-9,22,-11),(18,4,22),(206,164,70),name='moss',var=.12,speck=(238,196,92))if 0 else b.cube((-9,22,-11),(18,4,22),(206,154,50),name='moss',var=.12,speck=((240,196,92),.3))
    b.cube((-18,8,-20),(36,3,40),SL,name='rim',var=.06,edge=SH)
    c=b.bone('coral',(0,24,0))
    for x,z,w,h,k in[(-8,-8,3,12,R),(-11,-6,3,5,R),(-6,-10,2,7,R),(5,3,3,9,TU),(8,5,3,6,TU),(3,7,2,5,TU),(-7,6,2,6,AM),(4,-9,3,5,AM)]:
        c.cube((x,24,z),(w,h,w),k,name='branch',grad=tuple(min(255,v+50) for v in k),var=.08)
    c.cube((-12,34,-12),(11,2,11),R,name='table',grad=(255,170,190),var=.08,speck=((255,180,200),.2))
    c.cube((-10,26,2),(6,5,6),AM,name='dome',var=.1,speck=((255,206,120),.3))
    h=m.bone('head',(0,12,-18))
    h.cube((-4,9,-26),(8,6,9),G,name='neck',var=.06,speck=(GL,.2))
    h.cube((-6,8,-37),(12,10,12),G,var=.06,speck=(GL,.2),paint={'east':eye(3,3,2,3),'west':eye(7,3,2,3),'north':[(0,7,12,1,(60,86,82))]})
    h.cube((-4,8,-39),(8,5,2),GL,name='beak',var=.05)
    for n,x,z,rx in[('fl',16,-14,0),('fr',-28,-14,0)]:
        l=m.bone(n,(16 if x>0 else -16,10,-9),(0,(22 if x>0 else -22),(-24 if x>0 else 24)));l.cube((x,8,-15),(14 if x>0 else 12,4,11),G,name=n,var=.06,speck=(GL,.22))
    for n,x in(('ffl',10),('ffr',-17)):
        l=m.bone(n,(x+3,9,-8));l.cube((x,0,-13),(7,9,8),G,name=n,var=.06,speck=(GL,.2))
    for n,x in(('bl',10),('br',-17)):
        l=m.bone(n,(x+3,9,12));l.cube((x,0,9),(7,9,8),G,name=n,var=.06,speck=(GL,.2))
    t=m.bone('tail',(0,9,18));t.cube((-2,8,18),(4,4,7),G,var=.06)
    return m
# 4. hippocampe des brumes
def seahorse():
    m=Model('mist_seahorse');P=(168,120,220);PL=(224,190,250);PD=(112,70,176);Y=(250,206,110);C=(150,240,255)
    b=m.bone('body',(0,18,0),(-8,0,0))
    b.cube((-4,14,-4),(8,13,9),P,var=.05,grad=PL,paint={'north':[(1,2+3*i,6,1,Y) for i in range(4)]})
    for i in range(4):b.cube((-1,16+i*3,5),(2,2,2),PD,name='spine')
    n=b.bone('neck',(0,26,-1),(18,0,0));n.cube((-3,25,-3),(6,9,6),P,var=.05,grad=PL)
    h=n.bone('head',(0,33,-1),(-6,0,0));h.cube((-4,31,-7),(8,7,9),P,var=.05,grad=PL,paint={'east':eye(4,2),'west':eye(3,2)})
    h.cube((-2,31,-14),(4,4,7),PL,name='snout',var=.05);h.cube((-3,30,-16),(6,5,2),PD,name='mouth')
    for x,z,q in((-1,-4,5),(-1,-1,6),(-1,2,4)):h.cube((x,38,z),(2,q,2),C,name='crown',glow=True,grad=W,var=.04)
    d=b.bone('fin',(0,20,6));d.cube((0,16,6),(0,10,7),C,name='dorsal',alpha=200,grad=PL)
    for s in(-1,1):
        f=b.bone('side',(4*s,21,-1),(0,-30*s,0));f.cube((4 if s>0 else -9,18,-1),(5,7,0),C,name='side',alpha=200,grad=PL)
    t=m.bone('tail',(0,15,0),(14,0,0));t.cube((-3,7,-2),(6,8,7),P,name='tail1',var=.05)
    t2=t.bone('tail2',(0,8,1),(-30,0,0));t2.cube((-2,1,-1),(4,8,5),P,name='tail2',var=.05)
    t3=t2.bone('tail3',(0,1,1),(-60,0,0));t3.cube((-1,-5,-1),(3,7,4),PD,name='tail3',var=.05)
    t4=t3.bone('tail4',(0,-4,1),(-75,0,0));t4.cube((-1,-9,-1),(2,6,3),PD,name='tail4',var=.05)
    return m
# 5. meduse lanterne
def jelly():
    m=Model('lantern_jelly');A=(255,190,96);AL=(255,238,180);R=(240,120,120)
    b=m.bone('bell',(0,14,0))
    b.cube((-3,12,-3),(6,4,6),AL,name='heart',glow=True,var=.03)
    b.cube((-5,11,-5),(10,7,10),A,name='bell',alpha=165,glow=True,grad=AL,var=.05,edge=(255,214,140))
    b.cube((-6,10,-6),(12,2,12),R,name='rim',alpha=190,var=.05,glow=True)
    t=m.bone('tentacles',(0,10,0))
    for x,z,l in[(-4,-4,8),(3,-4,10),(-4,3,10),(3,3,7),(-1,-1,12),(-4,0,6),(3,-1,7),(0,-4,9),(-1,3,8)]:t.cube((x,10-l,z),(1,l,1),A,name='t',grad=R,glow=True,var=.05)
    return m
# 6. murene de faille
def moray():
    m=Model('rift_moray');G=(70,96,74);Y=(196,190,90);D2=(44,60,56);C=(160,255,210)
    def seg(par,n,z,w,h,l,ry):
        b=(par or m).bone(n,(0,6,z),(0,ry,0)) if par else m.bone(n,(0,6,z),(0,ry,0))
        b.cube((-w/2 if w%2==0 else -w//2,6-h//2,z),(w,h,l),G,name=n,var=.07,speck=(Y,.2),faces={'down':Y});b.cube((0,6+h//2,z),(0,3,l),D2,name='fin',var=.05,grad=C);return b
    a=seg(None,'s1',-6,6,8,14,8);b=seg(a,'s2',8,6,8,14,-34);c=seg(b,'s3',22,4,6,14,-20);d=seg(c,'s4',36,4,4,12,42);e=seg(d,'s5',48,2,4,10,34)
    h=a.bone('head',(0,6,-6),(-6,-10,0));h.cube((-4,3,-16),(8,7,10),G,var=.06,speck=(Y,.15),paint={'east':[(5,1,2,2,C,True)],'west':[(3,1,2,2,C,True)]})
    j=h.bone('jaw',(0,3,-7),(-20,0,0));j.cube((-3,1,-15),(6,2,9),Y,name='jaw',var=.05)
    for x in(-3,2):
        h.cube((x,1,-16),(1,2,1),W,name='tooth');h.cube((x,1,-13),(1,2,1),W,name='tooth')
    return m
# 7. ange des recifs, trois robes
def angel(k):
    P=[((250,196,60),(40,60,150),(120,230,255)),((240,96,130),(255,224,190),(255,170,110)),((60,190,190),(28,60,96),(220,255,170))][k]
    m=Model('reef_angelfish_%d'%(k+1));a,s,c=P;b=m.bone('body',(0,7,0));st=[(1,0,1,8,s),(4,0,2,8,s)]
    b.cube((-1,3,-4),(3,8,7),a,var=.05,paint={'east':st,'west':[(5,0,1,8,s),(1,0,2,8,s)]})
    b.cube((-1,5,-6),(3,4,2),a,name='head',var=.05,paint={'east':[(0,1,1,1,D)],'west':[(1,1,1,1,D)]})
    b.cube((0,5,-7),(1,2,1),s,name='mouth')
    b.cube((0,11,-2),(0,4,6),c,name='dorsal',grad=a);b.cube((0,-1,-2),(0,4,6),c,name='anal')
    t=b.bone('tail',(0,7,3));t.cube((0,4,3),(0,6,4),s,name='tail',grad=c)
    return m
L=[('Tide Grazer',grazer,9,40),('Air Minnow',minnow,16,40),('Coralback Turtle',turtle,4,38),('Mist Seahorse',seahorse,8,48),('Lantern Jelly',jelly,14,35),('Rift Moray',moray,6,52),('Reef Angelfish',None,14,60)]
for n,f,S,y in L:
    if f:m=f();m.save('mob')
    else:
        for k in range(3):angel(k).save('mob')
