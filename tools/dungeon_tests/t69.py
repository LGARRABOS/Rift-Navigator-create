"""Health of both Guardians with 1, 4 and 5 players, without the cap of 1,024; other creatures unchanged. t69.py <cx> <cz>"""
import re, sys, time
from t4lib import R
X, Z = sys.argv[1:3]; r = R(25575); IN = f'execute in therift:rift positioned {X} 100 {Z} run '
def local(x, y, z): return re.search(r'(-?\d+ -?\d+ -?\d+)', r(IN + f'dbot local {x} {y} {z}'))[1]
A, B = local(168, 1, 168), local(146, 8, 20); lev = local(127, 9, 20)
def sel(at): return f'execute in therift:rift positioned {at} run data get entity @e[type=therift:sylvan_guardian,distance=..40,limit=1] '
def life(at):
    m = re.search(r'data: ([\d.]+)f', r(sel(at) + 'Health')); return float(m[1]) if m else 0
def set_(at, v): r(f'execute in therift:rift positioned {at} run data modify entity @e[type=therift:sylvan_guardian,distance=..40,limit=1] Health set value {v}f')
def check(name, got, want): print('BON ' if abs(got - want) < max(6, want * .02) else 'FAUX', name, got, 'attendu', want, flush=True)
def bots(n):
    while r('list').count('Testeur') < n: r('dbot join'); time.sleep(.5)
    for i in range(5):
        r(f'gamemode {"survival" if i < n else "spectator"} Testeur{i}')
    r('effect give @a resistance infinite 4 true')
def go(at, n):
    for i in range(n): r(f'execute in therift:rift run tp Testeur{i} {at}')
r('dbot fight 0 0'); bots(1); time.sleep(1); r('rift biome unlock all @a quiet'); r('dbot skipall')
for n in (1, 4, 5):
    bots(n); r('rift biome unlock all @a quiet'); r('dbot skipall'); go(local(168, 1, 160), n); time.sleep(1); r(IN + 'rift dungeon reset')
    for _ in range(60):
        if life(A): break
        time.sleep(.3)
    time.sleep(5); set_(A, 99999); check(f'premier Gardien, {n} joueur(s)', life(A), 250 * (1 + .5 * (min(n, 4) - 1)))
    r('dbot skipall'); go(local(130, 8, 18), n); time.sleep(.5)
    r(f'execute in therift:rift positioned {X} 100 {Z} as Testeur0 run rift dungeon skip'); time.sleep(1.5); go(local(130, 8, 18), n); time.sleep(.7)
    r('dbot use ' + lev); time.sleep(.5); r('dbot use ' + lev); time.sleep(6); set_(B, 99999); top = 500 * (1 + .5 * (min(n, 4) - 1))
    check(f'second Gardien, {n} joueur(s)', life(B), top)
    print('  attribut', r(sel(B).replace('data get entity', 'attribute').strip() + ' minecraft:generic.max_health get')[-60:].strip())
for kind in ('minecraft:warden', 'minecraft:zombie', 'therift:sky_whale', 'therift:petrified_sentinel'):
    r(f'execute in therift:rift positioned {local(168, 1, 168)} run summon {kind} ~ ~ ~ {{Tags:["vie"],NoAI:1b,Health:99999f}}')
    print('  temoin', kind, r('execute in therift:rift run data get entity @e[tag=vie,limit=1] Health')[-12:].strip()); r('kill @e[tag=vie]')
