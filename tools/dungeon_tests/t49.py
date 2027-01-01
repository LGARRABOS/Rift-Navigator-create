"""The eye speaks: monsters back away; grapple disabled in a dungeon. usage: t49.py <cx> <cz>"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
X,Z=map(int,sys.argv[1:3]); r=R(25575); D='execute in therift:rift '; IN=D+f'positioned {X} 100 {Z} run '
def local(x,y,z): return re.search(r'(-?\d+ -?\d+ -?\d+)',r(IN+f'dbot local {x} {y} {z}'))[1]
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
r('dbot fight 0 0'); r('gamemode survival Testeur0'); r('effect give Testeur0 minecraft:resistance infinite 4 true')
Y=215; r(D+f'run tp Testeur0 {X} {Y} {Z}'); time.sleep(2)
r(D+f'run fill {X-22} {Y-1} {Z-22} {X+22} {Y-1} {Z+22} minecraft:stone'); r(D+f'run tp Testeur0 {X} {Y} {Z}'); time.sleep(1)
KIND='zombie spider therift:petrified_sentinel therift:bark_larva therift:abyss_prowler therift:prismatic_strider therift:torn_shade therift:shard_swarm therift:void_jelly therift:crystal_shooter therift:bark_golem cow'.split()
def group():
    r(D+'run kill @e[type=!player,distance=0..]')
    for i,k in enumerate(KIND): r(D+f'run summon {k} {X+(i%4)*2-3} {Y} {Z+(i//4)*2-3} {{PersistenceRequired:1b}}')
def show(t): print(t,r('dbot near').strip())
group(); time.sleep(8); show('sans voix, 6 s :')
r('execute as Testeur0 at @s run rift voice entry'); t=time.time()
for s in (1,3,6,12,20):
    time.sleep(max(0,s-(time.time()-t))); show(f'voix, {s} s :')
time.sleep(max(0,33-(time.time()-t))); show('voix finie, 33 s :')
r(D+'run kill @e[type=!player,distance=0..]')
if 'couloir' in sys.argv:
    # corridor of 3 by 30, a second player at the end
    r(D+f'run fill {X-2} {Y} {Z-15} {X-2} {Y+3} {Z+15} minecraft:stone'); r(D+f'run fill {X+2} {Y} {Z-15} {X+2} {Y+3} {Z+15} minecraft:stone')
    if 'Testeur1' not in r('list'): r('dbot join'); time.sleep(1)
    r('gamemode creative Testeur1'); r('effect give Testeur1 minecraft:resistance infinite 4 true')
    r(D+f'run tp Testeur1 {X} {Y} {Z-14}'); r(D+f'run tp Testeur0 {X} {Y} {Z}')
    for i in range(8): r(D+f'run summon zombie {X} {Y} {Z+3+i%3} {{PersistenceRequired:1b}}')
    time.sleep(6); show('couloir, sans voix :'); r('gamemode survival Testeur1'); r('execute as Testeur0 at @s run rift voice return'); time.sleep(1); show('1 s :'); time.sleep(5); show('6 s :')
    r('gamemode creative Testeur1'); time.sleep(4); show('10 s, second joueur hors jeu :')
    r(D+'run kill @e[type=!player,distance=0..]'); r(D+f'run fill {X-2} {Y} {Z-15} {X+2} {Y+3} {Z+15} minecraft:air')
print('--- grappin'); r('item replace entity Testeur0 weapon.mainhand with therift:rift_grapple'); r('execute as Testeur0 at @s run tp @s ~ ~ ~ 0 60')
print('dehors :',r('dbot grapple').strip()); time.sleep(1); print('  ensuite',r('dbot hooked').strip()); r('dbot grapple')
for name,p in (('temple',(114,21,122)),('arene',(168,1,150)),('puits',(143,1,143)),('caverne',(60,42,60)),('atelier',(130,8,20)),('entree',(36,76,36))):
    r('item replace entity Testeur0 weapon.mainhand with air'); time.sleep(.3); r('item replace entity Testeur0 weapon.mainhand with therift:rift_grapple')
    r(D+f'run tp Testeur0 {local(*p)} 0 60'); time.sleep(.6); print(name,':',r('dbot grapple').strip())
a=local(36,76,36); r(D+f'run tp Testeur0 {a} 0 60'); time.sleep(.5)
for k in range(12):
    if k%3==0: print(r('dbot hooked').strip(),r('data get entity Testeur0 Pos').split('data: ')[-1].strip())
    time.sleep(.2)
