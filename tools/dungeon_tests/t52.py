"""Library behind the arena: closed before, open at the victory, closed again if replayed. usage: t52.py cx cz [skip] [garde: stops after the victory]"""
import sys,time,re
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); CX,CZ=sys.argv[1:3]; N='Testeur0'; I=f'execute in therift:rift positioned {CX} 100 {CZ} run '; D='execute in therift:rift '
L=lambda *p:re.search(r'(-?\d+ -?\d+ -?\d+)',r(I+'dbot local %d %d %d'%p))[1]
gate=[L(198,y,z) for y in(1,3,5) for z in(166,168,170)]; G='therift:'+'forest_workshop_grate'
bars=lambda:sum('passed' not in r(D+f'if block {p} air') for p in gate)
r('gamerule doImmediateRespawn true')
if N not in r('list'): r('dbot join'); time.sleep(1)
if re.search(r'data: 0.0f',r(f'data get entity {N} Health')): r('dbot respawn')
r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance 120 4 true'); r(I+'rift dungeon reset'); r(D+f'run tp {N} {L(168,1,150)}'); time.sleep(4)
print('avant : barreaux',bars(),'/ 9')
r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_pickaxe'); print('casse :',r('dbot break '+gate[4]).strip()[-70:]); r(f'item replace entity {N} weapon.mainhand with air')
if 'skip' in sys.argv: print(r(I+'rift dungeon skip').strip())
else: print(r(D+f'positioned {L(168,2,168)} run kill @e[type=therift:sylvan_guardian,distance=..30]').strip())
time.sleep(1); print('victoire : barreaux',bars(),'/ 9 | table',r(D+f'if block {L(208,2,168)} minecraft:enchanting_table').strip())
r(D+f'run tp {N} {L(201,1,168)}'); time.sleep(5); print('dedans, vie',r(f'data get entity {N} Health').strip()[-6:])
if 'garde' in sys.argv: sys.exit(r('save-all flush'))
r(I+'rift dungeon reset'); r(D+f'run tp {N} {L(168,1,150)}'); time.sleep(4); print('rejoue : barreaux',bars(),'/ 9')
