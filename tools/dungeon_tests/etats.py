# states of the workshop's blocks during the fight
import re,sys,time,math,collections
sys.path[:0]=[__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R
cx,cz,T=sys.argv[1],sys.argv[2],int(sys.argv[3]); r=R(25575); E='execute in therift:rift run '
w=lambda x,y,z:re.search(r'(-?\d+ -?\d+ -?\d+)',r(f'execute in therift:rift positioned {cx} 100 {cz} run dbot local {x} {y} {z}')).group(1)
sw=[];
for i in range(8):
    a=(i+.5)*math.pi/4; sw.append((w(math.floor(146+16*math.cos(a)),9,math.floor(20+16*math.sin(a))),w(math.floor(146+16*math.cos(a)),18,math.floor(20+16*math.sin(a)))))
lev=w(127,9,20); con=w(136,7,20); con2=w(151,7,20); seen=collections.Counter(); t=time.time()
yes=lambda p,b:'passed' in r(E+f'execute if block {p} {b}')
while time.time()-t<T:
    for s,c in sw:
        for st in('charging','lit','broken'):
            if yes(s,f'therift:forest_coil_switch[state={st}]'): seen['bobine '+st+(' couronne '+('oui' if yes(c,f'therift:forest_coil_crown[state={st}]') else 'air' if yes(c,'air') else 'NON'))]+=1
    for k in(0,1,2):
        if yes(lev,f'therift:forest_reactivation_lever[position={k}]'): seen[f'levier {k}']+=1
    for q in(con,con2):
        for b in('true','false'):
            if yes(q,f'therift:forest_workshop_conduit[powered={b}]'): seen['conduite '+b]+=1
print(dict(seen))
