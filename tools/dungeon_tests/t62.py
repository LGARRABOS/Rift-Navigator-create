"""Left click: notes and temple. usage: t62.py cx cz"""
import re,sys,time
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); C=f'{sys.argv[1]} 100 {sys.argv[2]}'; N='Testeur0'
P=lambda c:r(f'execute in therift:rift positioned {C} run dbot {c}')
trio=lambda s:(re.search(r'(-?\d+ -?\d+ -?\d+)',s) or [None,None])[1]
def near(p):
    x,y,z=map(int,p.split()); r(f'execute in therift:rift run tp {N} {x+.5} {y+1} {z+.5}')
N in r('list') or r('dbot join'); time.sleep(1); r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance infinite 4 true')
w=trio(P('local 171 42 64')); near(w); time.sleep(2)
def run(ask):
    n=0
    while n<300:
        p=trio(P(ask))
        if not p: return n,'fini'
        near(p); r('dbot left '+p); n+=1
    return n,'PAS FINI, reste '+p
print('chant',run('lesson 0'))
print('temple (leviers puis tuyaux)',run('next'))
