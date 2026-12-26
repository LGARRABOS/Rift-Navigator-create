"""Derniere phase du Gardien, souffle et enigmes chronometrees. A lancer depuis ce dossier.
usage: t41.py <dg.log> <cx> <cz> <distance> <enigmes resolues 0/1> <duree max s> [joueurs] [distance apres la premiere enigme]"""
import collections, re, sys, time
from t4lib import R
LOG, X, Z, KEEP, SOLVE, MAX = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4], sys.argv[5] == '1', int(sys.argv[6])
CROWD = int(sys.argv[7]) if len(sys.argv) > 7 else 1
FAR = sys.argv[8] if len(sys.argv) > 8 else None
r = R(25575); IN = f'execute in therift:rift positioned {X} 100 {Z} run '
def lines(): return open(LOG, encoding='utf8', errors='replace').read().split('\n')
def local(x, y, z): return re.search(r'(-?\d+ -?\d+ -?\d+)', r(IN + f'dbot local {x} {y} {z}'))[1]
online = r('list')
for i in range(CROWD):
    if f'Testeur{i}' not in online: r('dbot join'); time.sleep(1)
    r(f'gamemode survival Testeur{i}')
r('dbot fight 0 0'); r(f'dbot mode {str(SOLVE).lower()} true')
for i in range(CROWD): r(f'execute in therift:rift run tp Testeur{i} {local(168 + i, 1, 160)}')
time.sleep(2); r(IN + 'rift dungeon reset')
for _ in range(60):
    time.sleep(1)
    if 'following entity data' in r('execute in therift:rift as @e[type=therift:sylvan_guardian] run data get entity @s Health'): break
else: sys.exit('gardien absent')
n = len(lines()); r(f'dbot fight {KEEP} 0.004'); t = time.time()
while time.time() - t < MAX:
    time.sleep(1); L = lines()[n:]
    if FAR and any("fin d'enigme" in l for l in L): r(f'dbot fight {FAR} 0.004'); FAR = None
    if any('vaincu' in l for l in L): time.sleep(6); break
L = lines()[n:]; print('duree', round(time.time() - t), 's')
acts = collections.Counter(); before = None
for l in L:
    m = re.search(r't=(\d+) (\w+) p(\d)( COEUR)? vie (\d+)/(\d+)', l)
    if m:
        acts[f'p{m[3]} {m[2]}'] += 1
        if before != m[5] or m[2] in ('IMMORTAL', 'GATHER'): print(m[1], f'p{m[3]}', m[2], m[5] + '/' + m[6])
        before = m[5]
    elif re.search('Enigme|enigme :|vaincu|abris|masque|degats recus|Exception|ERROR', l): print('  ', l[l.find(']: ') + 3:][:400])
print(dict(acts)); r('dbot fight 0 0')
