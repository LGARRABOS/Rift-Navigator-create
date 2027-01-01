"""Whole fight of the EX boss (dungeon skip), three times faster: attacks seen, coils, victory. t66.py <dg.log> <cx> <cz> <s> [starting health]"""
import collections,re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils'),__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R
LOG,X,Z,MAX=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4]); r=R(25575); IN=f'execute in therift:rift positioned {X} 100 {Z} run '
lines=lambda: open(LOG,encoding='utf8',errors='replace').read().split('\n')
local=lambda x,y,z: re.search(r'(-?\d+ -?\d+ -?\d+)',r(IN+f'dbot local {x} {y} {z}'))[1]
r('tick rate 20'); r('dbot fight 0 0'); r('dbot mode true true')
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
r('gamemode survival Testeur0'); r('effect clear Testeur0'); at=local(130,8,18)
print(r(f'execute in therift:rift positioned {X} 100 {Z} as Testeur0 run rift dungeon skip')[:90]); time.sleep(2)
r(f'execute in therift:rift run tp Testeur0 {at}'); time.sleep(1); n=len(lines()); lev=local(127,9,20)
r('dbot use '+lev); time.sleep(.5); r('dbot use '+lev); r('dbot fight 4.5 0.004'); r('tick rate 60'); t=time.time()
while time.time()-t<MAX:
    time.sleep(1)
    if any('plus de gardien' in l or 'Match retour gagne' in l for l in lines()[n:]): break
r('dbot fight 0 0'); r('tick rate 20'); acts=collections.Counter(); last=''
for l in lines()[n:]:
    m=re.search(r't=\d+ (\w+) p(\d).*? vie (\d+)/',l)
    if m: acts[f'p{m[2]} {m[1]}']+=1; last=l
    if re.search('gagne|Exception|plus de gardien',l): print(l[l.find(']: ')+3:][:200])
print('duree',round(time.time()-t),dict(acts)); print(last[-110:])
