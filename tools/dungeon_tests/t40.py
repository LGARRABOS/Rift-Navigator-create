"""Full fight: durations of the open heart and puzzles. usage: t40.py cx cz fights"""
import sys,time,re
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); E='execute in therift:rift run '; C=f'{sys.argv[1]} 100 {sys.argv[2]}'; N='Testeur0'
LOG=__import__('os').path.expanduser('~/work/rift/run-server/dg.log')
def w(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(f'execute in therift:rift positioned {C} run dbot local {x} {y} {z}')).group(1)
r('dbot join'); time.sleep(1); r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance infinite 4 true')
for k in range(int(sys.argv[3])):
    n=sum(1 for _ in open(LOG,encoding='utf8',errors='replace'))
    r('dbot fight 0 0'); r(E+f'tp {N} {w(168,1,160)}'); time.sleep(1); r(f'execute in therift:rift positioned {C} run rift dungeon reset')
    for _ in range(40):
        time.sleep(1)
        if 'Health' in r(E+'data get entity @e[type=therift:sylvan_guardian,limit=1]')[:4000] or 'has the following' in r('execute in therift:rift as @e[type=therift:sylvan_guardian] run data get entity @s Health'): break
    else: print('gardien absent')
    n=sum(1 for _ in open(LOG,encoding='utf8',errors='replace'))
    r('dbot fight 5 0.004'); t=time.time(); A=[]; P=[]
    while time.time()-t<75:
        L=open(LOG,encoding='utf8',errors='replace').read().split('\n')[n:]
        if any('vaincu' in l for l in L): time.sleep(6); break
        time.sleep(1)
    r('dbot fight 0 0'); print('combat',k,round(time.time()-t),'s'); att=0; open_=None
    for l in L:
        m=re.search(r't=(\d+) (\w+) p(\d)( COEUR)? vie (\S+)',l)
        if m:
            t0,a,p=int(m[1]),m[2],m[3]
            if open_: print(f'  p{open_[1]} coeur ouvert {t0-open_[0]} ticks apres {open_[2]} attaques, vie {m[5]}'); open_=None
            if a in('SLAM','SWEEP','ROOTS'): att+=1
            if a=='EXHAUSTED': open_=(t0,p,att); att=0
            if a=='IMMORTAL': print('  IMMORTEL',t0); 
        elif 'Enigme' in l or 'vaincu' in l: print('  ',l[l.index(']: ')+3:][:120])
    print('  clics enigme',sum('enigme ' in l for l in L),'erreurs',sum('Exception' in l for l in L))
