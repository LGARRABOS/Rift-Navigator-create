"""/rift dungeon door: door closed again then cutscene, several times. usage: t67.py <cx> <cz>"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils'),__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R
r=R(25575); E='execute in therift:rift run '; C=f'execute in therift:rift positioned {sys.argv[1]} 100 {sys.argv[2]} run '; bad=0
def ok(name,v):
    global bad
    bad+=not v; print('BON ' if v else 'FAUX',name,flush=True)
def w(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(C+f'dbot local {x} {y} {z}'))[1]
def state(): return {a:(b,float(c)) for a,b,c in re.findall(r'(Testeur\d)=(\w+)/([\d.]+)',r('dbot scene'))}
while r('list').count('Testeur')<3: r('dbot join'); time.sleep(.5)
CELLS=[w(x,y,253-x) for x in range(121,133) for y in range(22,30)]
gone=lambda: sum('passed' in r(E.replace(' run ',' if block ')+p+' air') for p in CELLS)
r('gamemode survival Testeur0'); r('gamemode creative Testeur1'); r('gamemode spectator Testeur2')
for n in range(3): r(E+f'tp Testeur{n} {w(100+n,22,100)}')
time.sleep(3); q=time.time()
while time.time()-q<6:
    if any(v[0]=='scene' for v in state().values()): r('dbot skipall'); q=time.time()
    time.sleep(.5)
def run(name,who,wait=12.5):
    print('--',name,':',r(f'execute as {who} at @s run rift dungeon door')[:100],flush=True)
    a=gone(); t=time.time(); s={}
    while time.time()-t<3 and s.get('Testeur0',('',))[0]!='scene': s=state(); time.sleep(.1)
    print('  vides au depart',a,'scene apres',round(time.time()-t,1),s,'| position',r(f'data get entity {who} Pos')[-60:]); ok('porte refermee',a<40)
    ok('scene pour survie et creatif, pas spectateur',s['Testeur0'][0]=='scene' and s['Testeur1'][0]=='scene' and s['Testeur2'][0]=='libre')
    time.sleep(max(0,wait-(time.time()-t))); return a
a=run('porte telle quelle','Testeur0'); b=gone(); print('  vides a la fin',b); ok('defaite',b==62); ok('rendus',all(v[0]=='libre' for v in state().values()))
c=run('deuxieme fois, par le joueur en creatif','Testeur1',4.5); ok('meme porte',c==a)
print('-- relancee en pleine scene :',r('execute as Testeur0 at @s run rift dungeon door')[:80]); time.sleep(1); print('  vides',gone()); t=time.time()
time.sleep(16); b=gone(); print('  vides a la fin',b,state()); ok('defaite apres relance',b==62)
ok('tous vivants',all(v[1]>0 for v in state().values())); print('ECHEC' if bad else 'BON')
