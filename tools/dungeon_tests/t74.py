"""Attacks of the Hermits and the watcher on small monsters (dbot blows). t74.py <first|deep|watcher> <duration s>"""
import re,sys,time,math,random

sys.path[:0]=[__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R
KIND,MAX=sys.argv[1],int(sys.argv[2]); r=R(25575); E='execute in therift:rift positioned -1232 60 3664 run '
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
r('rift biome unlock all @a quiet'); r('gamemode survival Testeur0'); r('effect give Testeur0 minecraft:resistance 9999 3 true'); r('effect give Testeur0 minecraft:regeneration 9999 4 true'); r('dbot fight 0 0')
pos=lambda sel: [float(v) for v in re.findall(r'(-?\d+\.\d+)d',r(f'execute in therift:rift run data get entity {sel} Pos'))]
if KIND=='watcher':
    r('execute in therift:rift run forceload add -315 285 -285 315'); time.sleep(4); print(r('execute in therift:rift run fill -315 129 285 -285 129 315 minecraft:stone'))
    r('execute in therift:rift run tp Testeur0 -300 130.1 300'); r('execute in therift:rift run kill @e[type=therift:stone_watcher]'); time.sleep(2); print(r('execute in therift:rift run summon therift:stone_watcher -296 130 300')); mob,boss='therift:bark_larva','therift:stone_watcher'
else:
    print(r('execute in therift:rift run tp Testeur0 -1232 60 3664')); time.sleep(2)
    print(r(f'execute as Testeur0 at @s run rift reef boss {KIND}')); mob,boss='therift:moss_crab','therift:'+('reef_hermit' if KIND=='first' else 'deep_hermit'); time.sleep(3)
time.sleep(2)
near='@e[type=%s,limit=1,sort=nearest]'%boss
for _ in range(90):
    if len(pos(near))==3: break
    time.sleep(1)
if KIND!='watcher':
    b=pos(near); r(f'execute in therift:rift run tp Testeur0 {b[0]+8} {b[1]+.1} {b[2]}'); time.sleep(1)
r(f'execute in therift:rift run damage {near} 1 minecraft:player_attack by Testeur0'); r('dbot blows'); b=pos(near) or None; print('boss',b); t=time.time(); stage=0; k=0
while time.time()-t<MAX:
    b=pos(near)
    if len(b)!=3: print('plus de boss',r(f'execute as {near} run data get entity @s Health'),r('data get entity Testeur0 Pos')); break
    if KIND=='watcher' and k%5==0: r('execute in therift:rift run tp Testeur0 -300 130.1 300')
    k+=1; a=random.random()*6.28; d=random.choice([4,7,13]) if KIND!='watcher' else 2.5
    if KIND!='watcher': r(f'execute in therift:rift run tp Testeur0 {b[0]+math.cos(a)*d:.2f} {b[1]+.1:.2f} {b[2]+math.sin(a)*d:.2f}')
    n=len(re.findall('has the following',r(f'execute in therift:rift positioned {b[0]} {b[1]} {b[2]} as @e[type={mob},distance=..30] run data get entity @s Health')))
    for i in range(6-n): a=random.random()*6.28; d=random.uniform(3,12) if KIND!='watcher' else 2.5; r(f'execute in therift:rift run summon {mob} {b[0]+math.cos(a)*d:.2f} {b[1]+.2:.2f} {b[2]+math.sin(a)*d:.2f}')
    f=(time.time()-t)/MAX
    if KIND!='watcher' and len(sys.argv)<4 and f>.25*(stage+1) and stage<2:
        stage+=1; h=float(re.search(r'([\d.]+)f',r(f'execute in therift:rift run data get entity {near} Health'))[1]); print('vie avant',h,'->',{1:.62,2:.3}[stage]); r(f'execute in therift:rift run data modify entity {near} Health set value {h*({1:.5,2:.5}[stage]):.0f}f')
    if KIND=='first' and k%8==0: print(r('dbot valves')[-12:],end=' ')
    time.sleep(1)
print(); print(r('dbot blows')); r(f'execute in therift:rift run kill @e[type={mob}]')
if KIND=='watcher': r(f'execute in therift:rift run kill {near}'); r('execute in therift:rift run fill -315 129 285 -285 129 315 minecraft:air')
