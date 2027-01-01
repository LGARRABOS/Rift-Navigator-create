"""Cutscene of the great door with several players. usage: t60.py <cx> <cz> [passer]  (intact door)"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
r=R(25575); E='execute in therift:rift run '; C=f'execute in therift:rift positioned {sys.argv[1]} 100 {sys.argv[2]} run '; bad=0
def w(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(C+f'dbot local {x} {y} {z}'))[1]
def go(n,a,b): r(E+f'tp Testeur{n} {w(*a)} facing {w(*b)}')
def ok(name,v):
    global bad
    bad+=not v; print('BON ' if v else 'FAUX',name)
def state(): return {a:(b,float(c),int(d)) for a,b,c,d in re.findall(r'(Testeur\d)=(\w+)/([\d.]+)/(\d+)',r('dbot scene'))}
while r('list').count('Testeur')<5: r('dbot join'); time.sleep(.5)
CELLS=[w(x,y,253-x) for x in range(121,133) for y in range(22,30)]
def gone(): return sum('passed' in r(E.replace(' run ',' if block ')+p+' air') for p in CELLS)
for n in range(5): r(f'gamemode survival Testeur{n}'); r(f'effect give Testeur{n} minecraft:regeneration infinite 4 true')
# new heart and original door: copied into the sky on the first run, put back on the next ones
def box(a,b):
    a,b=[list(map(int,w(*p).split())) for p in (a,b)]; return [min(u,v) for u,v in zip(a,b)],[max(u,v) for u,v in zip(a,b)]
lo,hi=box((119,21,119),(133,32,133)); sky=[lo[0],235,lo[2]]; j=lambda p:' '.join(map(str,p))
print('copie :',r(E+(f'clone {j(sky)} {hi[0]} {235+hi[1]-lo[1]} {hi[2]} {j(lo)}' if '-remise' in sys.argv else f'clone {j(lo)} {j(hi)} {j(sky)}')))
r('gamemode spectator Testeur3'); go(0,(109,21,109),(100,21,100)); time.sleep(2)
for k in range(80):
    p=re.search(r'(-?\d+ -?\d+ -?\d+|fini)',r(C+'dbot next'))[1]
    if p=='fini': break
    if k<4: r(E+f'tp Testeur0 {p}'); time.sleep(.6)
    elif k==4: go(0,(109,21,109),(100,21,100)); time.sleep(.6)
    r('dbot use '+p)
r('dbot skipall')
h=w(113,21,113); r(E+f'setblock {h} air'); r(E+f'setblock {h} therift:dungeon_mechanism'); time.sleep(1.5)
full=gone(); print('cases vides au depart',full,'sur',len(CELLS))
# 1: in the cavern; 2: in the air in the temple; 3: spectator in the temple; 4: outside the dungeon
go(1,(90,42,90),(80,42,80)); go(3,(112,21,100),(100,21,100)); x,_,z=map(int,w(0,0,0).split()); r(E+f'tp Testeur4 {x} 230 {z}'); r('effect give Testeur4 minecraft:slow_falling 60 0 true')
time.sleep(3)
# the eye speaks to newcomers: wait until it has finished
quiet=time.time()
while time.time()-quiet<7:
    if any(v[0]=='scene' for v in state().values()): r('dbot skipall'); quiet=time.time()
    time.sleep(.5)
r(C+f'summon zombie {w(92,43,90)} {{PersistenceRequired:1b,Tags:["t60"]}}'); time.sleep(1.5)
print('avant :',state()); go(2,(105,29,105),(100,21,100)); go(0,(100,22,100),(127,26,127)); t=time.time(); log=[]
time.sleep(.9); s=state(); print('pendant :',s); ok('joueur du temple',s['Testeur0'][0]=='scene'); ok('joueur de la caverne',s['Testeur1'][0]=='scene'); ok('joueur en l air',s['Testeur2'][0]=='scene')
ok('spectateur epargne',s['Testeur3'][0]=='libre'); ok('hors du donjon epargne',s['Testeur4'][0]=='libre'); ok('le zombie ne vise plus',s['Testeur1'][2]==0)
ok('aucun degat pendant',all('Applied' not in r(f'damage Testeur{n} 1 minecraft:magic') for n in range(3)))
if 'passer' in sys.argv: r('dbot skipall'); time.sleep(3); s=state(); print('passee :',s); ok('tous rendus apres 2,5 s',all(v[0]=='libre' for v in s.values()))
while time.time()-t<11.5: log.append((round(time.time()-t,1),gone())); time.sleep(.5)
print('porte (s, cases vides) :',log); print('restent :',[p for p in range(len(CELLS)) if 'passed' not in r(E.replace(' run ',' if block ')+CELLS[p]+' air')]); ok('porte entierement defaite',log[-1][1]==62)
s=state(); print('apres :',s); ok('tous rendus',all(v[0]=='libre' for v in s.values())); ok('personne de mort',r('list').count('Testeur')==5 and all(v[1]>0 for v in s.values()))
r(E+'kill @e[tag=t60]'); print('ECHEC' if bad else 'BON')
