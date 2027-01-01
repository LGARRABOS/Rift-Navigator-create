"""Skipping the scene: end of the protection, of the lent flight and of the retreat. usage: t59.py <cx> <cz>"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
X,Z=map(int,sys.argv[1:3]); r=R(25575); D='execute in therift:rift run '; Y=215
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
r('dbot fight 0 0'); r('gamemode survival Testeur0'); r('effect clear Testeur0'); r('effect give Testeur0 minecraft:regeneration infinite 4 true')
r(D+f'tp Testeur0 {X} {Y} {Z}'); time.sleep(2); r(D+f'fill {X-16} {Y-1} {Z-16} {X+16} {Y-1} {Z+16} minecraft:stone'); r(D+f'tp Testeur0 {X} {Y} {Z}')
def hit(): return 'Applied' in r('damage Testeur0 0.5 minecraft:magic')
def flies(): return r('attribute Testeur0 neoforge:creative_flight get').strip()[-3:]
def until(what,most):
    t=time.time()
    while time.time()-t<most:
        if what(): return f'{time.time()-t:.1f} s'
        time.sleep(.1)
    return f'jamais en {most} s'
r('tick rate 100'); time.sleep(9); print('protection finie avant de commencer :',until(hit,8))
r('tick rate 20'); time.sleep(.5)
r('dbot skip'); print('passer sans scene : touche tout de suite',until(hit,3))
for name,y in (('pose',Y),('en l air',Y+30)):
    r(D+'kill @e[type=!player,distance=0..]'); r(D+f'tp Testeur0 {X} {y} {Z}'); r(D+f'summon zombie {X+5} {Y} {Z} {{PersistenceRequired:1b}}'); time.sleep(.4 if y==Y else 0)
    r('execute as Testeur0 at @s run rift voice return'); time.sleep(1.5); print(name,': pendant, touche',hit(),'vol',flies(),'chasseurs',r('dbot near').count('*'))
    r('dbot skip'); print('   protection finie apres',until(hit,8)); time.sleep(.6); print('   vol',flies())
    if y==Y: print('   le zombie revient apres',until(lambda:'*' in r('dbot near'),12))
r(D+f'tp Testeur0 {X} {Y} {Z}'); r('tick rate 100'); r('execute as Testeur0 at @s run rift voice return'); print('sans passer (temps x5) :',until(hit,12)); r('tick rate 20')
