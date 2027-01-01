"""Charge into the frame of a room: the Guardian is dazed, but without damage. usage: t42.py <dg.log> <cx> <cz>"""
import re, sys, time
from t4lib import R
LOG, X, Z = sys.argv[1:4]
r = R(25575); IN = f'execute in therift:rift positioned {X} 100 {Z} run '
def log(): return open(LOG, encoding='utf8', errors='replace').read().split('\n')
def local(x, y, z): return re.search(r'(-?\d+ -?\d+ -?\d+)', r(IN + f'dbot local {x} {y} {z}'))[1]
frame = local(171, 3, 139)
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
r('gamemode survival Testeur0'); r('dbot fight 0 0')
r(f'execute in therift:rift run tp Testeur0 {local(168, 1, 160)}'); time.sleep(2)
# a frame damaged by the old version must be restored with the arena
print('trou :', r(f'execute in therift:rift run setblock {frame} minecraft:air'))
r(IN + 'rift dungeon reset'); time.sleep(3)
print('releve :', r(f'execute in therift:rift if block {frame} therift:forest_dungeon_pillar'))
r('execute as @e[type=therift:sylvan_guardian] run data merge entity @s {Health:60f}')
n = len(log()); r('dbot wall true'); r('dbot fight 5 0.004'); r('tick rate 60')
time.sleep(25); r('dbot wall false')
print('encadrement intact :', r(f'execute in therift:rift if block {frame} therift:forest_dungeon_pillar'))
print('--- puis les piliers'); m = len(log())
time.sleep(25); r('dbot fight 0 0'); r('tick rate 20')
for a, b in ((n, m), (m, None)):
    for l in log()[a:b]:
        if re.search(r'STUNNED|vaincu|Exception', l): print(l[l.find(']: ') + 3:][:160])
    print('---')
