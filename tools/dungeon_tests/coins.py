import sys,re,math
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils'),__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R,ok
cx,cz=sys.argv[1:3]; r=R(25575); E='execute in therift:rift run '
w=lambda x,y,z:tuple(map(int,re.search(r'(-?\d+) (-?\d+) (-?\d+)',r(f'execute in therift:rift positioned {cx} 100 {cz} run dbot local {x} {y} {z}')).groups()))
yes=lambda p,b:'passed' in r(E+f'execute if block {p[0]} {p[1]} {p[2]} {b}')
bad=0
for i in range(8):
    a=(i+.5)*math.pi/4; x=math.floor(146-.5+16*math.cos(a)+.5); z=math.floor(20-.5+16*math.sin(a)+.5)
    P=[w(x+k%2,8,z+k//2) for k in range(4)]; mx=min(p[0] for p in P); mz=min(p[2] for p in P)
    for p in P:
        c=('south' if p[2]>mz else 'north')+'_'+('east' if p[0]>mx else 'west')
        for h,b in((0,'base'),(1,'switch'),(2,'collar'),(3,'winding'),(6,'collar'),(9,'winding'),(10,'crown')):
            bad+=not yes((p[0],p[1]+h,p[2]),f'therift:forest_coil_{b}[corner={c}]')
ok('coins des bobines',bad==0,bad)
l=w(127,9,20); f=w(126,9,20); d={(1,0):'east',(-1,0):'west',(0,1):'south',(0,-1):'north'}[(f[0]-l[0],f[2]-l[2])]
ok('levier et pupitre face au joueur',yes(l,f'therift:forest_reactivation_lever[facing={d}]') and yes((l[0],l[1]-1,l[2]),f'therift:forest_lever_desk[facing={d}]'))
