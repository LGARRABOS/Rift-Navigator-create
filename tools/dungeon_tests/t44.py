"""Rematch in the forgotten workshop (stairs already opened by t43.py apres). To be run from rift-donjons.
usage: t44.py <dg.log> <cx> <cz> <distance> <cuts the coils 0/1> <max duration s> [players] [refaire]"""
import collections,re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils'),__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R
LOG,X,Z,KEEP,SOLVE,MAX=sys.argv[1],sys.argv[2],sys.argv[3],sys.argv[4],sys.argv[5]=='1',int(sys.argv[6]); CROWD=int(sys.argv[7]) if len(sys.argv)>7 and sys.argv[7].isdigit() else 1
r=R(25575); IN=f'execute in therift:rift positioned {X} 100 {Z} run '
def lines(): return open(LOG,encoding='utf8',errors='replace').read().split('\n')
def local(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(IN+f'dbot local {x} {y} {z}'))[1]
online=r('list'); r('dbot fight 0 0'); r(f'dbot mode {str(SOLVE).lower()} true')
for i in range(CROWD):
    if f'Testeur{i}' not in online: r('dbot join'); time.sleep(1)
    r(f'gamemode survival Testeur{i}'); r(f'effect clear Testeur{i}'); r(f'execute in therift:rift run tp Testeur{i} {local(130,8,18+i)}')
if 'refaire' in sys.argv:
    # first guardian put back then killed, to replay the rematch
    r(IN+'rift dungeon reset'); r(f'execute in therift:rift run tp Testeur0 {local(168,1,160)}')
    for _ in range(60):
        time.sleep(.5); k=r(f'execute in therift:rift positioned {local(168,2,168)} run kill @e[type=therift:sylvan_guardian,distance=..30]')
        if 'Killed' in k: break
    time.sleep(2); r(f'execute in therift:rift run tp Testeur0 {local(130,8,18)}')
time.sleep(3); n=len(lines())
lev=local(127,9,20); r('dbot use '+lev); time.sleep(.5); r('dbot use '+lev); r(f'dbot fight {KEEP} 0.004'); t=time.time()
while time.time()-t<MAX:
    time.sleep(1); L=lines()[n:]
    if any('Match retour gagne' in l for l in L): time.sleep(5); break
L=lines()[n:]; print('duree',round(time.time()-t),'s'); acts=collections.Counter(); before=None
for l in L:
    m=re.search(r't=(\d+) (\w+) p(\d)( COEUR)? vie (\d+)/(\d+).*',l)
    if m:
        acts[f'p{m[3]} {m[2]}']+=1
        if before!=m[5] or m[2] in('RECHARGE','STUNNED'): print(m[1],f'p{m[3]}',m[2],m[5]+'/'+m[6],m[0].split('centre')[1])
        before=m[5]
    elif re.search('gagne|masque|degats recus|Exception|ERROR',l): print('  ',l[l.find(']: ')+3:][:500])
print(dict(acts)); print('barres',collections.Counter(re.findall(r"key='message\.therift\.([^']+)'",'\n'.join(L))))
r('dbot fight 0 0')
