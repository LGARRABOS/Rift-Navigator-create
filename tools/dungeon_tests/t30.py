"""Temple puzzle played by the fake player. usage: t30.py cx cz"""
import sys,time,re
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); E='execute in therift:rift run '; N='Testeur0'; C=f'{sys.argv[1]} 100 {sys.argv[2]}'
LOG=__import__('os').path.expanduser('~/work/rift/run-server/dg.log')
def bar():
    time.sleep(.15); l=[x for x in open(LOG,encoding='utf8',errors='replace') if 'BARRE' in x]; return l[-1].split('BARRE')[1].strip() if l else ''
def P(c): return r(f'execute in therift:rift positioned {C} run dbot {c}')
def w(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',P(f'local {x} {y} {z}')).group(1)
def ok(p,b): return 'passed' in r(f'execute in therift:rift if block {p} {b}')
r('dbot join'); time.sleep(1); r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance infinite 4 true')
r(E+f'tp {N} {w(109,22,109)}'); time.sleep(3)
r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_pickaxe')
nxt=lambda: re.search(r'(-?\d+ -?\d+ -?\d+|fini)',P('next')).group(1)
for p in [(113,21,113),(113,21,99),(113,24,99),(113,21,109),(127,24,126)]: print('casse',p,r('dbot break '+w(*p)))
r(f'item replace entity {N} weapon.mainhand with air')
print('coeur',r('dbot use '+w(113,21,113)),bar()); print('conduit sans source',r('dbot use '+w(113,21,109)),bar())
door=[(126,26,127),(127,22,126),(125,24,128),(127,30,127)]
n=0
for k in range(4):
    p=nxt(); y=p.split(); r(E+f'tp {N} {y[0]} {int(y[1])} {y[2]}'); time.sleep(1.2)
    r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_pickaxe'); b=r('dbot break '+p); r(f'item replace entity {N} weapon.mainhand with air')
    r('dbot use '+p); print('levier',p,b,'|',bar(),ok(p,'minecraft:lever[powered=true]'))
r(E+f'tp {N} {w(109,22,109)}'); time.sleep(2)
SRC=[(113,21,99),(99,21,114),(128,21,113),(114,21,128)]
print('sources allumees',[ok(w(*p),'therift:magenta_crystal_block') for p in SRC],bar())
last=''
while n<70:
    p=nxt()
    if p=='fini': break
    r('dbot use '+p); n+=1; b=bar()
    if b!=last: print(n,b); last=b
print('clics',n,'coeur allume',[ok(w(*p),'therift:dungeon_mechanism[state=powered]') for p in [(113,21,113),(113,21,114),(114,21,113),(114,21,114)]])
for i in range(8): print(i,[ok(w(*p),'air') for p in door]); time.sleep(.7)
G=[(131,30,113),(131,30,117),(113,30,131),(141,20,129)]
time.sleep(4); print("bloc",r(E+f"data get block {w(131,30,113)}")[:300]); print("engrenages",[re.findall(r'Speed: ([-\d.]+)f',r(E+f'data get block {w(*g)}')) for g in G]); print(r('execute in therift:rift if entity @e[type=item]'))
r('dbot use '+w(113,21,109)); print('apres',bar()); print(r('save-all flush'))
