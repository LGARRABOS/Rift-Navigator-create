"""Tuyaux du temple : leviers puis quatre grilles, jusqu'a la porte. usage: t56.py cx cz"""
import re, sys, time
from t4lib import R
r = R(25575); C = f'{sys.argv[1]} 100 {sys.argv[2]}'; P = lambda c: r(f'execute in therift:rift positioned {C} run {c}')
w = lambda x, y, z: re.search(r'(-?\d+ -?\d+ -?\d+)', P(f'dbot local {x} {y} {z}'))[1]
'Testeur0' in r('list') or r('dbot join'); time.sleep(.5); r('gamemode survival Testeur0')
r(f'execute in therift:rift run tp Testeur0 {w(105, 21, 105)}'); time.sleep(1)
block = lambda p, b: 'passed' in r(f'execute in therift:rift if block {w(*p)} {b}')
print('bouts fixes et lampes eteintes', block((113, 20, 100), 'therift:chiseled_forest_dungeon_bricks'), 'conduit', block((113, 21, 107), 'therift:rift_conduit_t1'))
seen = []; n = 0
while n < 300:
    p = re.search(r'(-?\d+ -?\d+ -?\d+)', P('dbot next'))
    if not p: break
    r('dbot use ' + p[1]); n += 1; seen.append(p[1])
time.sleep(1); print('clics', n, 'pieces differentes', len(set(seen)))
print('coeur alimente', block((113, 21, 113), 'therift:dungeon_mechanism[state=powered]'), 'lampes allumees', block((113, 20, 100), 'therift:crystal_dungeon_lamp'), block((113, 20, 111), 'therift:crystal_dungeon_lamp'))
