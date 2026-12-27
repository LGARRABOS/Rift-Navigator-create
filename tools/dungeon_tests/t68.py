"""Rythme des renforts dans les deux combats. t68.py <cx> <cz> <joueurs> ; chaque renfort est tue peu apres son arrivee, comme par un joueur."""
import re, sys, time
from t4lib import R
X, Z, CROWD = sys.argv[1], sys.argv[2], int(sys.argv[3])
r = R(25575); IN = f'execute in therift:rift positioned {X} 100 {Z} run '
def local(x, y, z): return re.search(r'(-?\d+ -?\d+ -?\d+)', r(IN + f'dbot local {x} {y} {z}'))[1]
def now(): return int(re.search(r'(\d+)$', r('time query gametime').strip())[1])
def ids(kind, at): return set(re.findall(r'\[I;[^\]]+\]', r(f'execute in therift:rift positioned {at} as @e[type=therift:{kind},distance=..60] run data get entity @s UUID')))
def kill(uuid, kind, at):
    a = [int(v) & 0xffffffff for v in re.findall(r'-?\d+', uuid[3:])]; h = ''.join(f'{v:08x}' for v in a)
    r(f'execute in therift:rift run kill {h[:8]}-{h[8:12]}-{h[12:16]}-{h[16:20]}-{h[20:]}')
def health(at, v): return r(f'execute in therift:rift positioned {at} run data modify entity @e[type=therift:sylvan_guardian,distance=..40,limit=1] Health set value {v}f')
def life(at):
    m = re.search(r'data: ([\d.]+)f', r(f'execute in therift:rift positioned {at} run data get entity @e[type=therift:sylvan_guardian,distance=..40,limit=1] Health')); return float(m[1]) if m else 0
def follow(name, kind, at, ticks, keep=60):
    """Note chaque arrivee ; tue le renfort `keep` ticks apres."""
    seen, came, start = {}, [], now()
    while (t := now()) - start < ticks:
        for u in ids(kind, at):
            if u not in seen: seen[u] = t; came.append(t - start)
            elif seen[u] and t - seen[u] >= keep: kill(u, kind, at); seen[u] = 0
        time.sleep(.05)
    waves = [came[0]] if came else []
    for c in came:
        if c - waves[-1] > 20: waves.append(c)
    print(f'{CROWD} joueur(s), {name} : {len(came)} venus, arrivees (s) {[round(c / 20, 1) for c in came]}, ecarts {[round((b - a) / 20, 1) for a, b in zip(waves, waves[1:])]}', flush=True)
on = r('list')
for i in range(5):
    if i < CROWD and f'Testeur{i}' not in on: r('dbot join'); time.sleep(.6)
    if i >= CROWD and f'Testeur{i}' in on: r(f'kick Testeur{i}')
time.sleep(1); r('rift biome unlock all @a quiet'); r('dbot skipall'); r('gamemode survival @a'); r('dbot fight 0 0'); r('dbot mode false true'); r('execute as @a[nbt={Health:0f}] run dbot respawn'); r('effect give @a resistance infinite 4 true')
for i in range(CROWD): r(f'execute in therift:rift run tp Testeur{i} {local(168 + i, 1, 160)}')
time.sleep(1); r(IN + 'rift dungeon reset'); A = local(168, 1, 168)
for _ in range(60):
    if life(A): break
    time.sleep(.5)
r('tick rate 60'); r('dbot fight 4.5 0.004'); time.sleep(2); mx = 250 * (1 + .5 * (min(CROWD, 4) - 1)); print(health(A, mx * .755)[-60:])
if len(sys.argv) < 5:  # un quatrieme argument : second combat seulement
    for _ in range(400):
        if ids('bark_golem', A): break
        time.sleep(.1)
    follow('golems des enigmes', 'bark_golem', A, 820)
r('tick rate 20'); r('dbot fight 0 0')
for i in range(CROWD): r(f'execute in therift:rift run tp Testeur{i} {local(130, 8, 18 + i)}')
time.sleep(1); print(r(f'execute in therift:rift positioned {X} 100 {Z} as Testeur0 run rift dungeon skip')[:90]); time.sleep(2)
for i in range(CROWD): r(f'execute in therift:rift run tp Testeur{i} {local(130, 8, 18 + i)}')
time.sleep(1); lev, B = local(127, 9, 20), local(146, 8, 20); r('dbot use ' + lev); time.sleep(.5); r('dbot use ' + lev); time.sleep(5)
r('tick rate 60'); r('dbot fight 4.5 0.004'); mx = 500 * (1 + .5 * (min(CROWD, 4) - 1)); print(health(B, mx * .59)[-60:])
# le reveil recalcule la vie : la baisser jusqu'a ce que la deuxieme phase commence
for _ in range(60):
    if len(ids('bark_larva', B)) > 1: break
    if life(B) > mx * .6: health(B, mx * .59)
    time.sleep(.5)
follow('larves', 'bark_larva', B, 2400 if CROWD == 1 else 1700)
health(B, mx * .262)
for _ in range(500):
    if ids('bark_golem', B): break
    time.sleep(.1)
follow('golems charges', 'bark_golem', B, 1000)
r('tick rate 20'); r('dbot fight 0 0')
