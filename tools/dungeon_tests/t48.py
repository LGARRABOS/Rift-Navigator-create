"""Reconnection in the middle of a fight, with both Guardians. usage: t48.py <dg.log> <cx> <cz>
Prints the cell of the return (local and world), whether feet and head are free and the floor solid, then the health after 8 s."""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
LOG,X,Z=sys.argv[1:4]
r=R(25575); D='execute in therift:rift '; IN=D+f'positioned {X} 100 {Z} run '
def local(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(IN+f'dbot local {x} {y} {z}'))[1]
def lines(): return open(LOG,encoding='utf8',errors='replace').read().split('\n')
def is_air(p): return 'passed' in r(D+f'if block {p} minecraft:air').lower()
def health(): return re.search(r'([\d.]+)f',r('data get entity Testeur0 Health'))[1]
def back(name):
    out=r('dbot rejoin'); x,y,z=map(int,re.findall(r'-?\d+',out.split('rift ')[1])[:3])
    print(name,'retour',out.strip(),'| pieds libres',is_air(f'{x} {y} {z}'),'tete libre',is_air(f'{x} {y+1} {z}'),'sol plein',not is_air(f'{x} {y-1} {z}'),end=' ')
    a=health(); time.sleep(8); print('| vie',a,'->',health(),'| 8 s apres',r('data get entity Testeur0 Pos').split('data: ')[1].strip())
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
print(r('dbot spots').strip())
r('dbot fight 0 0'); r('gamemode survival Testeur0'); r('effect give Testeur0 minecraft:resistance infinite 3 true')
print(r(IN+'rift dungeon reset').strip()); r(D+f'run tp Testeur0 {local(168,1,150)}')
time.sleep(34); print('premier : ferme',[l[-90:] for l in lines() if 'ferme' in l.lower()][-1:]); back('premier')
r('effect clear Testeur0'); r('effect give Testeur0 minecraft:resistance infinite 3 true')
print(r(IN+'rift dungeon skip').strip()); r(D+f'run tp Testeur0 {local(130,8,20)}'); time.sleep(3)
lev=local(127,9,20); r('dbot use '+lev); time.sleep(.5); r('dbot use '+lev); time.sleep(25); back('deuxieme')
