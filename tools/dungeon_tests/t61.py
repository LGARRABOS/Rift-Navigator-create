"""Pillars growing back (first Guardian). usage: t61.py <cx> <cz>: everything but 1 pillar is razed, 4 must come back, without walling anyone in."""
import re,sys,time,math
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
r=R(25575); X,Z=sys.argv[1:3]; IN=f'execute in therift:rift positioned {X} 100 {Z} run '; E='execute in therift:rift run '
w=lambda x,y,z:re.search(r'(-?\d+ -?\d+ -?\d+)',r(IN+f'dbot local {x} {y} {z}'))[1]
P=[(math.floor(168+22*math.cos(i*math.pi/6+.26)+.5),math.floor(168+22*math.sin(i*math.pi/6+.26)+.5)) for i in range(12)]
r('tick rate 20'); r('dbot fight 0 0')
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
r('gamemode survival Testeur0'); r('effect give Testeur0 minecraft:regeneration infinite 9 true'); r('effect give Testeur0 minecraft:resistance infinite 3 true')
r(E+f'tp Testeur0 {w(168,1,160)}'); time.sleep(2); r(IN+'rift dungeon reset')
for _ in range(40):
    time.sleep(.5)
    if 'following' in r(E+'execute as @e[type=therift:sylvan_guardian] run data get entity @s Health'): break
print('avant',r(IN+'dbot piliers')); r('damage @e[type=therift:sylvan_guardian,limit=1] 1 minecraft:player_attack by Testeur0'); time.sleep(4)
up=[p for p in P if 'passed' not in r(E.replace(' run ',' if block ')+w(p[0],11,p[1])+' air')]; print('entiers',len(up))
def raze(p): r(E+f'fill {w(p[0],1,p[1])} {w(p[0]+1,16,p[1]+1)} air')
for p in up[1:]: raze(p)
t=time.time(); last=None; low=9
while time.time()-t<16:
    s=r(IN+'dbot piliers').split()[0]
    if s!=last: print(f'{time.time()-t:.1f}s {s}',end=' | '); last=s
    time.sleep(.1)
n=int(last.split('/')[0]); print('\nBON ' if n==4 else '\nFAUX','debout a la fin',n)
print('joueur',r('data get entity Testeur0 Health')[-10:],r(IN+'dbot scene')[:60])
