"""Retours du 28 decembre : la progression d'une salle reste, le chant reprend, aucun liquide. usage: t70.py dg.log cx cz [rebuild]"""
import sys,time,re
from t4lib import R,ok
r=R(25575); LOG,CX,CZ=sys.argv[1:4]; E='execute in therift:rift run '; C=f'{CX} 100 {CZ}'
P=lambda c:r(f'execute in therift:rift positioned {C} run dbot {c}')
trio=lambda s:(re.search(r'(-?\d+ -?\d+ -?\d+)',s) or [None,None])[1]
w=lambda p:trio(P('local %d %d %d'%p))
is_=lambda p,b:'passed' in r(f'execute in therift:rift if block {w(p)} {b}')
def at(k,u,h,v):
    x,z,y=((171,61,42),(179,97,21))[k//2]; x+=u; z+=v; return (z,y+h,x) if k%2 else (x,y+h,z)
tp=lambda i,p:r(E+f'tp Testeur{i} '+' '.join(str(float(a)+(.5 if j!=1 else 0)) for j,a in enumerate(w(p).split())))
for i in range(3):
    if f'Testeur{i}' not in r('list'): r('dbot join'); time.sleep(.5)
    r(f'gamemode survival Testeur{i}'); r(f'effect give Testeur{i} minecraft:resistance infinite 4')
r('rift biome unlock all @a quiet')
if len(sys.argv)>4:
    n=len(open(LOG,encoding='utf8',errors='replace').read()); t=time.time(); r(f'execute in therift:rift positioned {C} run rift dungeon rebuild')
    while time.time()-t<200 and 'refait' not in open(LOG,encoding='utf8',errors='replace').read()[n:]: time.sleep(1)
    print('rebuild',round(time.time()-t),'s')
away=lambda k,*b:[tp(i,at(k,0,0,-6)) for i in b]
def face(k): # tout ce qui se voit de l'enigme
    if k==1: c=[at(1,u,h,v) for u in range(-2,3) for h in(1,2,3) for v in(8,)]
    else: c=[at(2,u,1,7) for u in(-4,4)]+[at(2,u,2,12) for u in(-4,4)]
    out=[]
    for p in c:
        s=''
        if k==1:
            for d in('north','south','east','west','up','down'): s+='01'[is_(p,f'therift:rift_conduit_t2[{d}=true]')]
        else:
            for n in('cyan_crystal_block','magenta_crystal_block','bone_log','forest_dungeon_lamp'): s+='01'[is_(p,'therift:'+n)]
        out.append(s)
    return out
def notes(): return [(int(a),n,x) for a,n,x in re.findall(r'(\d+):(\w+)@(-?\d+,-?\d+)',r('dbot songs'))]
# --- sons
tp(0,at(0,0,0,3)); time.sleep(1); r('dbot songs'); time.sleep(7.5); melody=[x for _,n,x in notes()][:3]; ok('melodie',len(set(melody))==3,melody)
good=P('lesson 0'); r('dbot useby 0 '+trio(good)); second=P('lesson 0'); tp(1,at(0,2,0,3)); time.sleep(1.5); ok('un second joueur ne remet rien a zero',P('lesson 0')==second!=good)
r('dbot songs'); time.sleep(8); s=notes(); ok('note juste puis plus rien : le chant reprend',[x for _,_,x in s][:3]==melody,s)
bad=[at(0,u,2,9) for u in(-4,0,4) if w(at(0,u,2,9))!=trio(P('lesson 0'))][0]
r('dbot songs'); r('dbot useby 1 '+w(bad)); time.sleep(4.5); s=notes(); ok('fausse note : meme chant une seconde apres',[x for _,n,x in s if n!='wrong'][1:4]==melody,s)
# la faute du testeur : fausse note, puis premiere note juste par hasard, puis attente
r('dbot useby 0 '+w(bad)); r('dbot useby 0 '+trio(P('lesson 0'))); r('dbot songs'); time.sleep(9); s=notes(); ok('faute puis note juste : le chant reprend',[x for _,_,x in s][:3]==melody,s)
away(0,0,1); time.sleep(7); r('dbot songs'); time.sleep(3); ok('salle vide muette',not notes()); tp(0,at(0,0,0,3)); time.sleep(4); s=notes(); ok('au retour, la meme melodie',[x for _,_,x in s][:3]==melody,s)
# --- tuyaux, steles
for k in(1,2):
    tp(0,at(k,0,0,3)); tp(1,at(k,0,0,-6)); time.sleep(1); before=face(k); r('dbot useby 0 '+trio(P(f'lesson {k}'))); one=face(k)
    tp(1,at(k,1,0,3)); time.sleep(1); two=face(k); away(k,0,1); time.sleep(7); tp(1,at(k,0,0,3)); time.sleep(1); ok(f'salle {k} : progression gardee',before!=one==two==face(k)); away(k,0,1)
# --- golem
g='@e[type=therift:bark_golem]'; pil=((-7,3),(6,3),(-7,8),(6,8)); up=lambda:[q for q in pil if is_(at(3,q[0],0,q[1]),'therift:forest_dungeon_pillar')]
tp(0,at(3,0,0,3)); t=time.time()
while time.time()-t<60 and len(up())==4: q=up()[0]; tp(0,at(3,q[0]+(-1 if q[0]<0 else 2),0,q[1])); time.sleep(.6)
left=up(); away(3,0); time.sleep(7); gone='passed' not in r(E+f'execute if entity {g}'); tp(1,at(3,0,0,3)); time.sleep(8)
ok('golem : pilier brise garde, golem revenu',len(left)==3 and up()==left and gone and 'count: 1' in r(E+f'execute if entity {g}').lower(),(left,up(),r(E+f'execute if entity {g}'))); away(3,1)
# --- liquides
def pour(i,item,cell): return r(f'execute in therift:rift run dbot pour {i} "{item}" {cell}')
tp(2,at(0,0,0,3)); time.sleep(1)
for item in('minecraft:water_bucket','minecraft:lava_bucket','therift:rift_water_bucket','therift:rift_fish_bucket','minecraft:ice'):
    o=pour(2,item,w(at(0,2,0,3))); ok('refuse '+item,'block.minecraft.air' in o or 'minecraft:air' in o,o)
r('gamemode creative Testeur2'); o=pour(2,'minecraft:water_bucket',w(at(0,2,0,3))); ok('creatif permis','water' in o.split('case')[1],o); r(E+'setblock '+w(at(0,2,0,3))+' air'); r('gamemode survival Testeur2')
c=w(at(0,3,0,3)).split(); d=f'{c[0]} {int(c[1])+1} {c[2]}'
for item in('minecraft:water_bucket','therift:rift_water_bucket','minecraft:lava_bucket'):
    r(E+f'setblock {d} minecraft:dispenser[facing=down]{{Items:[{{Slot:0b,id:"{item}",count:1}}]}}'); r(E+f'setblock {c[0]} {int(c[1])+2} {c[2]} minecraft:redstone_block'); time.sleep(.6)
    ok('distributeur '+item,'passed' in r(E+f'execute if block {" ".join(c)} air'),r(E+f'data get block {d} Items')[-20:]); r(E+f'setblock {c[0]} {int(c[1])+2} {c[2]} air'); r(E+f'setblock {d} air')
r(E+'kill @e[type=item]')
# --- pulse : champignons allumes dedans, eteints dehors
r('dbot calm'); inside=w(at(0,-2,0,3)); out=f'{int(CX)+400} 200 {CZ}'; r(E+f'forceload add {out.split()[0]} {CZ}')
for c in(inside,out): r(E+f'setblock {" ".join([c.split()[0],str(int(c.split()[1])-1),c.split()[2]])} therift:riftstone'); r(E+f'setblock {c} therift:pulse_mushroom_block')
print(r(E+'rift pulse dark')); time.sleep(22); lit=lambda c:'passed' in r(E+f'execute if block {c} therift:pulse_mushroom_block[lit=true]')
ok('phase sombre : champignon allume dans le donjon, eteint dehors',(lit(inside),lit(out))==(True,False),(lit(inside),lit(out)))
tp(0,at(0,0,0,3)); r(E+f'effect give Testeur1 minecraft:slow_falling 60'); r(E+f'tp Testeur1 {out}'); time.sleep(1.2); a=r('dbot calm'); r(E+f'tp Testeur0 {out}'); tp(1,at(1,0,0,3)); time.sleep(1.2); b=r('dbot calm'); print('paquets calme',a,'|',b)
print(r(E+'rift pulse skip')); time.sleep(21); ok('retour au calme : tous allumes',lit(inside) and lit(out)); r(E+f'setblock {inside} air'); r(E+f'setblock {out} air')
