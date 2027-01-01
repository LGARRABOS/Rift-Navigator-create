"""Rooms after the victory: library, veins, stairs of the crypts. After gen.sh (volume.bin, palette.json). usage: t43.py <dg.log> cx cz avant|apres|relance|gagne (fight: t44.py)"""
import sys,time,re,json,array
sys.path[:0]=['.',__import__('os').path.expanduser('~/work/rift-standalone-outils'),__import__('os').path.expanduser('~/Desktop/Rift-Navigator-create/tools/dungeon_tests')]
from t4lib import R,ok
LOG,cx,cz,part=sys.argv[1:5]; r=R(25575); E='execute in therift:rift run '; N='Testeur0'; C=f'{cx} 100 {cz}'
names=json.load(open('palette.json'))['names']; v=array.array('H'); v.frombytes(open('volume.bin','rb').read())
at=lambda x,y,z:names[v[((x+20)*240+z+20)*175+y+20]]
def w(*p): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(f'execute in therift:rift positioned {C} run dbot local {p[0]} {p[1]} {p[2]}')).group(1)
def lines(): return open(LOG,encoding='utf8',errors='replace').read().splitlines()
def bar():
    time.sleep(.15); l=[a for a in lines() if 'BARRE' in a]; k=re.search(r"key='([^']+)'",l[-1]) if l else None; return k and k[1]
def tp(x,y,z): r(E+f'tp {N} {w(x,y,z)}'); time.sleep(1.2)
use=lambda p:r('dbot use '+w(*p)); brk=lambda p:r('dbot break '+w(*p))
LIB=(105,9,38); TOMB=(110,43,14); MINE=(90,11,11); DOOR=(105,12,20); LEVER=(127,9,20)
ores=[(x,y,z) for x in range(70,111) for z in range(-5,36) for y in range(7,20) if re.search('_ore|rich_rift',at(x,y,z))]
kinds={}
for p in ores: kinds.setdefault(at(*p),[]).append(p)
air=lambda x,y,z:'air' in at(x,y,z)
seen=lambda p:any(air(p[0]+a,p[1]+b,p[2]+c) for a,b,c in((1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,1,0),(0,-1,0)))
def ready():
    if N not in r('list'): r('dbot join'); time.sleep(1)
    r(f'gamemode survival {N}'); r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_pickaxe')
if part=='avant':
    ok('table en place','enchanting_table' in at(*LIB),at(*LIB))
    n=0
    for a in range(-2,3):
        for b in range(-2,3):
            if max(abs(a),abs(b))==2:
                for h in(0,1):
                    n+='bookshelf' in at(LIB[0]+a,LIB[1]+h,LIB[2]+b) and air(LIB[0]+int(a/2),LIB[1]+h,LIB[2]+int(b/2))
    ok('livres utiles >= 15',n>=15,n)
    print('filons',{k.split(':')[1]:(len(p),sum(map(seen,p))) for k,p in kinds.items()}); ok('8 filons, tous visibles',len(kinds)==8 and all(any(map(seen,p)) for p in kinds.values()))
    ready(); r(f'effect give {N} minecraft:resistance infinite 4 true')
    tp(LIB[0],LIB[1],LIB[2]-3); use(LIB); ok('bibliotheque endormie',bar()=='message.therift.library_asleep',bar())
    tp(MINE[0],MINE[1]+1,MINE[2]); print(brk(next(filter(seen,ores))),bar())
    tp(110,43,18); use(TOMB); ok('tombeau scelle',bar()=='message.therift.tomb_sealed',bar())
    tp(168,2,150); time.sleep(3); print(r('kill @e[type=therift:sylvan_guardian]')); time.sleep(5); ok('vaincu',any('vaincu dans' in l for l in lines()))
if part=='apres':
    ready(); r(f'effect clear {N}')
    tp(LIB[0],LIB[1],LIB[2]-3); print('table',use(LIB),'casse table',brk(LIB))
    tp(MINE[0],MINE[1]+1,MINE[2]); v0=next(filter(seen,ores)); brk(v0); ok('filons fermes',bar()=='message.therift.veins_sealed',bar())
    tp(110,43,18); print('gisant avant ouverture',brk((TOMB[0],TOMB[1]-1,TOMB[2]))); use(TOMB); ok('escalier ouvert',bar()=='message.therift.tomb_open',bar())
    print('marches',[re.search(r'\w+$',r(E+f'execute if block {w(112-k,41-k,14)} therift:forest_dungeon_tile_stairs').strip())[0] for k in range(4)])
    tp(116,8,20); time.sleep(2); G='execute in therift:rift as @e[type=therift:sylvan_guardian,limit=1,sort=nearest] at @s run '
    print('gardien',r(G+'data get entity @s Pos'),r(G+'data get entity @s Health'))
    tp(129,8,20); time.sleep(2); use(LEVER); ok('avertissement',bar()=='message.therift.rematch_warning',bar())
    tp(107,11,20); print('grille',brk(DOOR)); use(DOOR); ok('mine fermee',bar()=='message.therift.mine_sealed',bar()); print('mur de la mine',brk((105,12,18)),brk((90,10,20)))
    tp(129,8,20); print('mur',brk((146,7,30)),'bobine',brk((LEVER[0],LEVER[1]-1,LEVER[2])))
if part=='relance':
    ready(); tp(129,8,20); time.sleep(3); print('gardiens',r('execute in therift:rift if entity @e[type=therift:sylvan_guardian]'))
if part=='gagne':
    ready(); n=0
    print('grille de la mine ouverte',[re.search(r'\w+$',r(E+f'execute if block {w(105,y,z)} air').strip())[0] for y in(11,14) for z in(19,21)])
    for q in((146,8,18),(146,8,22),(148,8,20),(144,8,20)):
        d=r(E+f'data get block {w(*q)}')
        if 'chest' in d: n+=1; tp(146,8,14); use(q); time.sleep(.3); d=r(E+f'data get block {w(*q)}'); print('coffre',re.findall(r'(?:count: \d+, )?id: "([^"]+)"',d))
    ok('coffre(s)',n>=1,n); print('gardiens',r('execute in therift:rift if entity @e[type=therift:sylvan_guardian]'))
    tp(MINE[0],MINE[1]+1,MINE[2])
    for k,p in kinds.items(): print('mine',k,brk(next(filter(seen,p))))
