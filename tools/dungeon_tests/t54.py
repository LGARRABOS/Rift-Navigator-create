"""The great door waits to be looked at. usage: t54.py <cx> <cz> (on a dungeon made new: /rift dungeon rebuild or reset)"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
r=R(25575); E='execute in therift:rift run '; C=f'execute in therift:rift positioned {sys.argv[1]} 100 {sys.argv[2]} run '; N='Testeur0'; bad=0
def w(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(C+f'dbot local {x} {y} {z}'))[1]
def shut(): return 'passed' not in r(E.replace(' run ',' if block ')+w(127,26,127)+' air')
def gone(): return sum('passed' in r(E.replace(' run ',' if block ')+p+' air') for p in D)
def go(a,b): r(E+f'tp {N} {w(*a)} facing {w(*b)}')
def check(name,want):
    global bad
    got=shut(); bad+=got!=want; print('BON ' if got==want else 'FAUX',name,': porte','fermee' if got else 'ouverte')
if N not in r('list'): r('dbot join'); time.sleep(1)
D=[w(*p) for p in ((127,26,127),(127,22,126),(125,24,128),(127,30,127),(123,22,130),(130,22,123))]
r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance infinite 4 true')
go((109,21,109),(100,21,100)); time.sleep(3)
print('intacte avant :',gone(),'cases vides')
for k in range(80):
    p=re.search(r'(-?\d+ -?\d+ -?\d+|fini)',r(C+'dbot next'))[1]
    if p=='fini': break
    if k<4: r(E+f'tp {N} {p}'); time.sleep(.6)
    elif k==4: go((109,21,109),(100,21,100)); time.sleep(.6)
    r('dbot use '+p)
print('enigme finie en',k,'clics'); time.sleep(3)
check('dos a la porte',True)
go((118,21,118),(118,21,117)); time.sleep(1.5); check('au milieu, regard de cote vers le mur',True)
go((90,42,90),(127,26,127)); time.sleep(1.5); check('hors du temple, tourne vers elle',True)
go((112,21,100),(127,26,127)); r(f'gamemode spectator {N}'); time.sleep(1.5); check('spectateur',True)
go((109,21,109),(100,21,100)); time.sleep(.5); r(f'gamemode survival {N}'); time.sleep(1); check('retour en survie, de dos',True)
START={'escalier':(100,22,100),'pres':(122,21,122),'coin':(100,21,126),'mur':(130,21,100)}
name=sys.argv[3] if len(sys.argv)>3 else 'escalier'
go((109,21,109),(127,26,127)); time.sleep(1.5); check('tourne vers elle, mais le coeur la cache en entier',True)
go(START[name],(127,26,127)); t=time.time(); seen=[]
while time.time()-t<7: seen.append((round(time.time()-t,1),gone())); time.sleep(.6)
print('cases vides sur 6 :',seen); check('face a la porte, depart '+name,False)
if seen[-1][1]!=6: bad+=1; print('FAUX porte pas entierement defaite')
# the other places of the temple: door put back (in crystal), heart placed again so that it forgets the opening
for name in [n for n in START if n!=name]:
    go((109,21,109),(100,21,100)); time.sleep(.3)
    for x in range(121,133):
        for y in range(21,30): r(E+f'setblock {w(x,y,253-x)} therift:magenta_crystal_block')
    r(E+f'setblock {w(127,26,127)} therift:magenta_crystal_block'); h=w(113,21,113)
    r(E+f'setblock {h} air'); r(E+f'setblock {h} therift:dungeon_mechanism'); time.sleep(1); check('de dos',True)
    go(START[name],(127,26,127)); time.sleep(1.5); check('face a la porte, depart '+name,False)
print('ECHEC' if bad else 'BON')
