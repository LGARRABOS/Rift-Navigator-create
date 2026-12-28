"""Salles d'apprentissage des recifs : la progression reste quand on sort. usage: t73.py cx cz [apres]"""
import sys,time,re
from t4lib import R,ok
r=R(25575); CX,CZ=sys.argv[1:3]; E='execute in therift:rift run '; A=f'execute in therift:rift positioned {CX} 100 {CZ} run '
for i in range(3):
    if f'Testeur{i}' not in r('list'): r('dbot join'); time.sleep(.5)
    r(f'gamemode survival Testeur{i}'); r(f'effect give Testeur{i} minecraft:resistance infinite 4'); r(f'effect give Testeur{i} minecraft:water_breathing infinite'); r(E+f'tp Testeur{i} {CX} 200 {CZ}')
r('rift biome unlock all @a quiet'); time.sleep(4)
L=[[tuple(map(int,p.split(', '))) for p in l.split(';')] for l in r(A+'dbot reef').strip().strip('|').split('|')]
S=lambda p:' '.join(map(str,p)); has=lambda p,b:'passed' in r(E+f'execute if block {S(p)} {b}')
tp=lambda i,p:r(E+f'tp Testeur{i} {p[0]+.5} {p[1]} {p[2]+.5}')
def mid(k): a,b=L[k][:2]; return ((a[0]+b[0])//2,a[1],(a[2]+b[2])//2)
OUT=(int(CX),200,int(CZ)) # hors des salles : pres de la porte, les creatures repoussent le joueur dedans
def lessons(): return int(re.search(r'lessons (\d+)',r(A+'rift reef'))[1],2)
def depth(k):
    y=L[k][0][1]; best=0; m=mid(k)
    for d in range(4):
        if any(has((m[0]+dx,y+d,m[2]+dz),'therift:rift_water') for dx in(0,2) for dz in(0,2)): best=d+1
    return best
turn=lambda v:next(t for t in range(4) if has(v,f'therift:{VALVE}[turn={t}]'))
VALVE=next((n for n in('tide_valve','reef_valve','valve') if has(L[0][3],'therift:'+n)),None); print('vanne',VALVE,'salles',lessons())
C='@e[type=therift:moss_crab,x=%d,y=%d,z=%d,dx=%d,dy=%d,dz=%d]'
def crabs(kind='moss_crab'):
    a,b=L[3][:2]; m=[min(a[i],b[i]) for i in range(3)]; d=[abs(a[i]-b[i]) for i in range(3)]
    s=(C.replace('moss_crab',kind))%(m[0],m[1]-3,m[2],d[0],d[1],d[2]); n=re.search(r'count: (\d+)',r(E+f'execute if entity {s}').lower()); return int(n[1]) if n else 0
if len(sys.argv)>3:
    tp(0,mid(3)); time.sleep(5); ok('redemarrage : ni crabes ni coquilles en double',crabs()==2 and crabs('reef_shell')==4,(crabs(),crabs('reef_shell')))
    tp(0,mid(1)); time.sleep(1.5); ok('redemarrage : eau restee videe',depth(1)==0,depth(1)); sys.exit()
for k in(0,1):
    v=L[k][3]; tp(0,mid(k)); time.sleep(5 if k==0 else 7); r('dbot useby 0 '+S(v)); r('dbot useby 0 '+S(v)); a=(depth(k),turn(v))
    tp(0,OUT); time.sleep(1); b=(depth(k),turn(v)); time.sleep(12); c=(depth(k),turn(v)); tp(1,mid(k)); time.sleep(.5); d=(depth(k),turn(v)); ok(f'salle {k} : eau et vanne gardees, personne puis un autre joueur',a[0]>0 and a==b==c==d,(a,b,c,d))
    tp(0,mid(k)); time.sleep(.3); r('dbot useby 1 '+S(v)); r('dbot useby 0 '+S(v))
    if k:
        ok('une seule vanne ne suffit pas',not lessons()>>k&1); tp(0,OUT); tp(1,OUT); time.sleep(6); tp(1,mid(k)); time.sleep(.3)
        for _ in range(4): r('dbot useby 1 '+S(L[k][4]))
    time.sleep(.5); ok(f'salle {k} finie avec les tours d\'avant',lessons()>>k&1 and depth(k)==0,(bin(lessons()),depth(k))); tp(0,OUT); tp(1,OUT)
# crabes
tp(0,mid(3)); time.sleep(2); n=(crabs(),crabs('reef_shell')); a,b=L[3][:2]
r(E+f'execute positioned {S(L[3][7])} run kill @e[type=therift:moss_crab,limit=1,sort=nearest,distance=..8]'); time.sleep(2); tp(0,OUT); time.sleep(14); tp(1,mid(3)); time.sleep(4); m=(crabs(),crabs('reef_shell')); ok('crabe battu reste battu',n==(2,4) and m==(1,4) and not lessons()>>3&1,(n,m))
for i in range(3): r(E+f'tp Testeur{i} {int(CX)+2500} 200 {CZ}')
time.sleep(20); tp(0,mid(3)); time.sleep(8); ok('parti tres loin puis revenu : pas de victoire offerte',crabs()==1 and not lessons()>>3&1,(crabs(),bin(lessons())))
tp(1,mid(1)) if not lessons()>>1&1 else None
print('fini',bin(lessons()))
