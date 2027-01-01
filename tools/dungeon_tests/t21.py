import sys,time,re
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); E='execute in therift:rift run '
def w(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(f'execute in therift:rift positioned -696 100 -3064 run dbot local {x} {y} {z}')).group(1)
def ok(p,b): return 'passed' in r(f'execute in therift:rift if block {p} {b}')
r('gamemode survival Testeur0'); r('effect give Testeur0 minecraft:regeneration 1000 3'); r('effect give Testeur0 minecraft:resistance 1000 3')
r(E+f'tp Testeur0 {w(160,1,160)}'); time.sleep(3); r('dbot fight 5 0.004'); time.sleep(23)
print('verrou',ok(w(146,2,146),'therift:petrified_log')); print('perle hors:',r(E+f'data get entity Testeur0 Pos'))
print('retour',r('dbot rejoin'),'puits local',w(138,1,138)); time.sleep(8)
print('joueur seul sorti, porte',ok(w(146,2,146),'minecraft:air')); time.sleep(10)
print('porte 18 s apres',ok(w(146,2,146),'minecraft:air')); print(r('execute in therift:rift if entity @e[type=therift:sylvan_guardian]'))
