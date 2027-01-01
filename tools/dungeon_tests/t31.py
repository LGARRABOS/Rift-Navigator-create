"""Forge: asleep, victory, then crafting without energy. usage: t31.py cx cz"""
import sys,time,re,json,array
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); E='execute in therift:rift run '; N='Testeur0'; C=f'{sys.argv[1]} 100 {sys.argv[2]}'
LOG=__import__('os').path.expanduser('~/work/rift/run-server/dg.log')
pal=json.load(open('palette.json')); names=sorted(pal,key=pal.get) if isinstance(next(iter(pal.values())),int) else pal['names']
v=array.array('H'); v.frombytes(open('volume.bin','rb').read())
i=next(i for i,n in enumerate(v) if 'rift_workshop' in names[n]); y=i%175-20; z=i//175%240-20; x=i//175//240-20
print('atelier local',x,y,z,names[v[i]])
def bar():
    time.sleep(.15); l=[a for a in open(LOG,encoding='utf8',errors='replace') if 'BARRE' in a]; return l[-1].split('BARRE')[1].strip()
def w(*p): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(f'execute in therift:rift positioned {C} run dbot local {p[0]} {p[1]} {p[2]}')).group(1)
f=w(x,y,z); r('dbot join'); time.sleep(1); r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance infinite 4 true')
r(E+f'tp {N} {w(x+2,y,z+2)}'); time.sleep(2)
print('avant',r('dbot use '+f),bar())
g='execute in therift:rift as @e[type=therift:sylvan_guardian] run '
r(E+f'tp {N} {w(168,2,160)}'); time.sleep(3); print('gardien',r(g+'data get entity @s Health'))
for _ in range(12):
    s=r(g+f'damage @s 60 minecraft:player_attack by {N}'); time.sleep(.7)
    if not re.search(r'[\d.]+f',r(g+'data get entity @s Health')): break
else: print('kill',r('kill @e[type=therift:sylvan_guardian]'))
time.sleep(4); print([l.split('INFO]')[-1].strip()[:200] for l in open(LOG,encoding='utf8',errors='replace') if 'vaincu' in l or 'forge_awake' in l or 'forge du' in l][-3:])
r(E+f'tp {N} {w(x+2,y,z+2)}'); time.sleep(2); print('apres',r('dbot use '+f))
print(r(E+f'data get block {f}')[:900])
r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_pickaxe'); print('casse',r('dbot break '+f)); print('mur voisin',r('dbot break '+w(x,y-1,z)))
