"""Last phase of the rematch only. final.py <dg.log> <cx> <cz> <players> <duration s>"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils'),__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R
LOG,X,Z,CROWD,MAX=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4]),int(sys.argv[5])
r=R(25575); IN=f'execute in therift:rift positioned {X} 100 {Z} run '
lines=lambda: open(LOG,encoding='utf8',errors='replace').read().split('\n')
local=lambda x,y,z: re.search(r'(-?\d+ -?\d+ -?\d+)',r(IN+f'dbot local {x} {y} {z}'))[1]
r('dbot fight 0 0'); r('dbot mode true true'); on=r('list')
for i in range(CROWD):
    if f'Testeur{i}' not in on: r('dbot join'); time.sleep(1)
    r(f'gamemode survival Testeur{i}'); r(f'execute in therift:rift run tp Testeur{i} {local(130,8,18+i)}')
print(r(f'execute in therift:rift positioned {X} 100 {Z} as Testeur0 run rift dungeon skip')[:90]); time.sleep(2)
for i in range(CROWD): r(f'execute in therift:rift run tp Testeur{i} {local(130,8,18+i)}')
time.sleep(1); n=len(lines()); lev=local(127,9,20); r('dbot use '+lev); time.sleep(.5); r('dbot use '+lev); r('dbot fight 4.5 0.004'); time.sleep(5)
sel=f'execute in therift:rift positioned {local(146,8,20)} run data modify entity @e[type=therift:sylvan_guardian,distance=..30,limit=1] Health set value '
print(r(sel+'125f')); t=time.time()
while time.time()-t<MAX:
    time.sleep(1)
    if any('plus de gardien' in l for l in lines()[n:]): break
for l in lines()[n:]:
    if re.search(r' p3|golem frappe|gagne|degats|Exception|t=\d+ plus',l): print(l[l.find(']: ')+3:][:230])
print('duree',round(time.time()-t)); r('dbot fight 0 0')
