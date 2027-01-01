"""Lesson rooms. usage: t46.py dg.log cx cz [rebuild]"""
import sys,time,re
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); LOG,CX,CZ=sys.argv[1:4]; E='execute in therift:rift run '; N='Testeur0'; C=f'{CX} 100 {CZ}'
P=lambda c:r(f'execute in therift:rift positioned {C} run dbot {c}')
trio=lambda s:(re.search(r'(-?\d+ -?\d+ -?\d+)',s) or [None,None])[1]
w=lambda p:trio(P('local %d %d %d'%p))
ok=lambda p,b:'passed' in r(f'execute in therift:rift if block {w(p)} {b}')
def at(k,u,h,v):
    x,z,y=((171,61,42),(179,97,21))[k//2]; x+=u; z+=v; return (z,y+h,x) if k%2 else (x,y+h,z)
tp=lambda p:r(E+f'tp {N} '+' '.join(str(float(a)+(.5 if i!=1 else 0)) for i,a in enumerate(w(p).split())))
'Testeur0' in r('list') or r('dbot join'); time.sleep(.5); ' 0.0f' in r(f'data get entity {N} Health') and r('dbot respawn'); r('gamerule doImmediateRespawn true'); r(f'gamemode survival {N}')
if len(sys.argv)>4:
    print(r(f'execute in therift:rift positioned {C} run rift dungeon rebuild')); t=time.time()
    while time.time()-t<100 and 'refait' not in open(LOG,encoding='utf8',errors='replace').read().split('Lecon')[-1]: time.sleep(1)
    print('rebuild',round(time.time()-t),'s')
for k in range(4):
    tp(at(k,0,0,-3)); r(f'effect give {N} minecraft:instant_health 1 4'); time.sleep(1.2)
    shut='therift:petrified_log'
    a=[ok(at(k,0,1,13),shut),ok(at(k,0,2,18),'minecraft:lever')]
    r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_pickaxe'); b=r('dbot break '+w(at(k,0,1,13)))[-30:]; r(f'item replace entity {N} weapon.mainhand with air')
    tp(at(k,0,0,3)); time.sleep(1.5)
    print(k,'porte, levier',a,'casse',b)
    if k==0:
        good=P('lesson 0'); bad=[at(0,u,2,9) for u in (-4,0,4) if w(at(0,u,2,9))!=trio(good)][0]; r('dbot use '+w(bad)); print('  fausse note, suite',good==P('lesson 0'))
    n=0
    if k<3:
        while n<90:
            p=trio(P(f'lesson {k}'))
            if not p: break
            r('dbot use '+p); n+=1
    else:
        g='@e[type=therift:bark_golem,limit=1,sort=nearest]'
        r(E+f'damage {g} 50'); r(E+f'execute as {N} at @s run damage {g} 50 minecraft:player_attack by {N}')
        print('  golem',r(E+f'execute as {N} at @s run data get entity {g} Health'))
        door=lambda:[ok(at(3,u,1,0),shut) for u in(-2,0,2)]; print('  entree fermee',door())
        # still in the middle: the charge hurts and pushes back
        tp(at(3,0,0,3)); low=20; t=time.time()
        while time.time()-t<8:
            low=min(low,float(re.search(r'([\d.]+)f',r(f'data get entity {N} Health'))[1])); time.sleep(.05)
        print('  vie la plus basse',low); t=time.time()
        while time.time()-t<70 and not ok(at(3,0,1,13),'air'):
            up=[(u,v) for u,v in((-7,3),(6,3),(-7,8),(6,8)) if ok(at(3,u,0,v),'therift:forest_dungeon_pillar')]
            tp(at(3,up[0][0]+(-1 if up[0][0]<0 else 2),0,up[0][1])); time.sleep(.6)
        time.sleep(.6); print('  piliers restants',up,'entree fermee',door())
        print('  temps',round(time.time()-t,1),'vie',r(f'data get entity {N} Health')[-6:])
    time.sleep(.6); print('  clics',n,'ouverte',[ok(at(k,u,h,13),'air') for u in(-1,1) for h in(0,3)])
    tp(at(k,0,1,16)); time.sleep(.5); r('dbot use '+w(at(k,0,2,18))); print('  levier tire',ok(at(k,0,2,18),'minecraft:lever[powered=true]'))
time.sleep(1.5); print('golems restants',r(E+'execute if entity @e[type=therift:bark_golem]')); print(r('save-all flush'))
