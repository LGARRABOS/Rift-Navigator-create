"""Room of the golem: closed door, pillars, death and departure. usage: t50.py dg.log cx cz [rebuild]"""
import sys,time,re
from t4lib import R
r=R(25575); LOG,CX,CZ=sys.argv[1:4]; E='execute in therift:rift run '; N='Testeur0'; C=f'{CX} 100 {CZ}'
P=lambda c:r(f'execute in therift:rift positioned {C} run dbot {c}')
trio=lambda s:(re.search(r'(-?\d+ -?\d+ -?\d+)',s) or [None,None])[1]
w=lambda p:trio(P('local %d %d %d'%p)); ok=lambda p,b:'passed' in r(f'execute in therift:rift if block {w(p)} {b}')
at=lambda u,h,v:(97+v,21+h,179+u)
tp=lambda p:r(E+f'tp {N} '+' '.join(str(float(a)+(.5 if i!=1 else 0)) for i,a in enumerate(w(p).split())))
g='@e[type=therift:bark_golem,limit=1,sort=nearest]'; ROOT='therift:petrified_log'; PIL='therift:forest_dungeon_pillar'
P4=[(-7,3),(6,3),(-7,8),(6,8)]; shut=lambda:[ok(at(u,1,0),ROOT) for u in(-2,0,2)]; piles=lambda:[ok(at(u,0,v),PIL) for u,v in P4]
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(.5)
r(f'gamemode survival {N}')
if len(sys.argv)>4:
    n=open(LOG,encoding='utf8',errors='replace').read().count('refait'); P('nop'); print(r(f'execute in therift:rift positioned {C} run rift dungeon rebuild')); t=time.time()
    while time.time()-t<100 and open(LOG,encoding='utf8',errors='replace').read().count('refait')==n: time.sleep(1)
    print('rebuild',round(time.time()-t),'s')
heal=lambda:r(f'effect give {N} minecraft:instant_health 1 4')
r(E+f'tp {N} '+' '.join(map(str,[float(w(at(0,0,-5)).split()[0]),float(w(at(0,0,-5)).split()[1]),float(w(at(0,0,-5)).split()[2])]))); time.sleep(1)
print('couloir : porte',shut(),'piliers',piles(),'alcove',ok(at(0,1,13),ROOT))
tp(at(0,0,1)); time.sleep(1.5); print('sur le seuil : porte',shut())
tp(at(0,0,3)); time.sleep(1.5); print('entre : porte',shut(),'golem','passed' in r(E+'execute if entity '+g))
r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_pickaxe'); print('casse racine',r('dbot break '+w(at(0,1,0)))[-40:],'pilier',r('dbot break '+w(at(-7,1,3)))[-40:]); r(f'item replace entity {N} weapon.mainhand with air')
print('racine, pilier encore la',ok(at(0,1,0),ROOT),ok(at(-7,1,3),PIL))
r(f'kill {N}'); time.sleep(1); print(r('dbot respawn')); time.sleep(6); print('apres mort : porte',shut(),'golem','passed' in r(E+'execute if entity '+g)); heal(); tp(at(0,0,3)); time.sleep(1.5); print('revient : porte',shut())
tp(at(0,0,-12)); time.sleep(6.5); print('apres depart : porte',shut(),'golem','passed' in r(E+'execute if entity '+g))
heal(); tp(at(0,0,3)); time.sleep(1.5); print('revient : porte',shut())
low=20.0; t=time.time(); hist=[]
while time.time()-t<70 and not ok(at(0,1,13),'air'):
    up=[p for p,s in zip(P4,piles()) if s]
    if not hist or hist[-1][1]!=len(up): hist.append((round(time.time()-t),len(up)))
    gp=r(f'data get entity {g} Pos'); m=re.findall(r'(-?[\d.]+)d',gp)
    # stand against a pillar, on the side opposite the golem
    best=None
    for u,v in up:
        for a,b in((u+(-1 if u<0 else 2),v),(u+(-1 if u<0 else 2),v+1)):
            best=best or (a,b)
    tp(at(best[0],0,best[1])); time.sleep(.6)
    h=re.search(r'([\d.]+)f',r(f'data get entity {N} Health')); low=min(low,float(h[1]) if h else 0)
print('piliers debout (s, n)',hist,'fin',round(time.time()-t),'s vie la plus basse',low)
time.sleep(1); print('gagne : porte',shut(),'alcove ouverte',ok(at(0,1,13),'air'),'piliers',piles()); time.sleep(2); print('golem','passed' in r(E+'execute if entity '+g)); print(r('save-all flush')[-30:])
