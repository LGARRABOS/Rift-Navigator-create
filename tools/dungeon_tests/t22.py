import sys,time,re
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); E='execute in therift:rift run '
def w(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(f'execute in therift:rift positioned -696 100 -3064 run dbot local {x} {y} {z}')).group(1)
c=w(168,1,168)
def g(): 
    s=r('execute in therift:rift as @e[type=therift:sylvan_guardian] run data get entity @s Health'); m=re.search(r'([\d.]+)f',s); return float(m.group(1)) if m else None
print('vie',g()); r('dbot fight 5 0.004'); t=time.time(); 
while time.time()-t<50:
    h=g()
    if h is None: break
    time.sleep(.4)
print('mort a',round(time.time()-t,1))
x=c.split()
for _ in range(6):
    print(round(time.time()-t,1),'inv',re.findall(r'"(\w+:\w+)"',r('data get entity Testeur0 Inventory')),'sol',re.findall(r'"(\w+:\w+)"',r(f'execute in therift:rift positioned {c} as @e[type=item,distance=..60] run data get entity @s Item.id'))); time.sleep(.7)
