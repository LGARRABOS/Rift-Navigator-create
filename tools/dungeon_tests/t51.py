"""Tombeau apres la victoire : il ne s'ouvre pas seul, seulement au clic. usage: t51.py cx cz (premier Gardien pas encore vaincu)"""
import sys,time,re
from t4lib import R
r=R(25575); CX,CZ=sys.argv[1:3]; N='Testeur0'; C=f'{CX} 100 {CZ}'; I=f'execute in therift:rift positioned {C} run '
L=lambda *p:re.search(r'(-?\d+ -?\d+ -?\d+)',r(I+'dbot local %d %d %d'%p))[1]
shut=lambda:'passed' not in r(f'execute in therift:rift if block {L(108,41,14)} air')
if N not in r('list'): r('dbot join')
if re.search(r'data: 0.0f',r(f'data get entity {N} Health')): r('dbot respawn')
r(I+'rift dungeon reset'); r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance 60 4 true')
r(f'execute in therift:rift run tp {N} {L(110,42,8)}'); time.sleep(4); r('dbot use '+L(110,42,13)); print('avant la victoire, clic : ferme',shut())
r(f'execute in therift:rift run tp {N} {L(168,1,160)}'); k=''
time.sleep(3)
for _ in range(40):
    time.sleep(.5); k=r(f'execute in therift:rift positioned {L(168,2,168)} run kill @e[type=therift:sylvan_guardian,distance=..30]')
    if 'Killed' in k: break
time.sleep(4); print(k.strip()); 
r(f'item replace entity {N} weapon.mainhand with air'); r(f'execute in therift:rift run tp {N} {L(110,42,11)}'); time.sleep(8); print('huit secondes devant : ferme',shut())
r('dbot use '+L(110,42,13)); time.sleep(.5); print('apres un clic : ouvert',not shut()); print(r('save-all flush')[-24:])
