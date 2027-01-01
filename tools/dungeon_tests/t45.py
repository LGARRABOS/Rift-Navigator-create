"""Second puzzle failed then solved. usage: t45.py <dg.log> cx cz"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R,ok
LOG,X,Z=sys.argv[1:4]; r=R(25575); IN=f'execute in therift:rift positioned {X} 100 {Z} run '
L=lambda:open(LOG,encoding='utf8',errors='replace').read().split('\n')
loc=lambda *p:re.search(r'(-?\d+ -?\d+ -?\d+)',r(IN+'dbot local %d %d %d'%p))[1]
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
r('gamemode survival Testeur0'); r('dbot fight 0 0'); r('dbot mode true true')
r('execute in therift:rift run tp Testeur0 '+loc(168,1,160)); time.sleep(2); r(IN+'rift dungeon reset')
for _ in range(40):
    time.sleep(1)
    if 'following entity data' in r('execute in therift:rift as @e[type=therift:sylvan_guardian] run data get entity @s Health'): break
n=len(L()); r('dbot fight 4.5 0.004'); t=time.time(); off=on=False; prev=None
while time.time()-t<110:
    time.sleep(.5); new=L()[n:]
    st=[re.search(r't=(\d+) (\w+) p(\d)( COEUR)? vie (\d+)',l) for l in new]; st=[m for m in st if m]
    if st and st[-1][3]=='3' and not off: r('dbot mode false true'); off=True
    enig=sum('Enigme' in l for l in new)
    if off and not on and st and st[-1][3]=='2' and st[-1][2] not in('IMMORTAL','RETREAT'): on=True; r('dbot mode true true')
    if any('vaincu' in l for l in new): break
for m in st:
    k=(m[2],m[3],m[5])
    if m[2] in('IMMORTAL','ROAR','EXHAUSTED','STUNNED') and k!=prev: print(m[1],m[2],'p'+m[3],m[4] or '',m[5]); prev=k
print('enigmes',enig,'duree',round(time.time()-t)); ok('vaincu',any('vaincu' in l for l in new)); r('dbot fight 0 0')
