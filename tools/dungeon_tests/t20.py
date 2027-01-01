import sys,time,re
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); E='execute in therift:rift run '; N='Testeur0'
def w(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(f'execute in therift:rift positioned -696 100 -3064 run dbot local {x} {y} {z}')).group(1)
def ok(p,b): return 'passed' in r(f'execute in therift:rift if block {p} {b}')
def speed(p): return re.findall(r'Speed: ([-\d.]+)f',r(E+f'data get block {w(*p)}'))
r('dbot join'); time.sleep(1); r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance infinite 4 true')
r(E+f'tp {N} {w(109,24,109)}'); time.sleep(4); m=w(113,23,113)
r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_pickaxe')
for p in [(126,26,127),(127,24,126),(126,26,126),(117,24,130),(99,21,113),(100,21,113)]: print('casse',p,r('dbot break '+w(*p)))
print('chaine porte',ok(w(126,26,127),'therift:magenta_crystal_block'))
r(f'item replace entity {N} weapon.mainhand with air'); r('dbot use '+m); time.sleep(1)
r(f'item replace entity {N} weapon.mainhand with therift:dungeon_mechanism_part 4')
for _ in range(4): r('dbot use '+m)
time.sleep(1); r(f'item replace entity {N} weapon.mainhand with air'); r('dbot use '+m); time.sleep(1)
holes=[k for k in range(100,113) if ok(w(k,21,113),'air') and k<110]; print('trous',holes)
r(E+f'setblock {w(100,21,113)} therift:rift_conduit_t1')
for k in holes: r(f'item replace entity {N} weapon.mainhand with therift:rift_conduit_t1'); print(k,r('dbot use '+w(k,20,113)),ok(w(k,21,113),'therift:rift_conduit_t1'))
r(f'item replace entity {N} weapon.mainhand with air'); r('dbot use '+m); time.sleep(1)
ba=w(99,21,113); print('batterie',ok(ba,'therift:rift_battery'))
for s in range(4): print(r(E+f'item replace block {ba} container.{s} with therift:rift_cell[therift:cell_charge=8]'))
G=[(131,30,113),(131,30,117),(113,30,131),(141,20,129),(129,26,141),(147,13,135),(135,19,147)]
t=time.time(); door=[(126,26,127),(127,22,126),(122,22,131),(131,24,122),(127,30,127)]
while time.time()-t<80 and not ok(m,'therift:dungeon_mechanism[state=powered]'): time.sleep(.5)
print('alimente',round(time.time()-t)); 
for i in range(6): print(i,[ok(w(*p),'air') for p in door]); time.sleep(.7)
time.sleep(3); print('engrenages',[speed(g) for g in G]); print(r('execute in therift:rift if entity @e[type=item]')); print(r('save-all flush'))
