"""The voice starts in the middle of a fight, among all the monsters, 12 times: no crash. usage: t58.py <cx> <cz>"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
X,Z=map(int,sys.argv[1:3]); r=R(25575); D='execute in therift:rift run '; Y=215
OURS='therift:petrified_sentinel therift:bark_larva therift:abyss_prowler therift:prismatic_strider therift:torn_shade therift:shard_swarm therift:void_jelly therift:crystal_shooter therift:crystal_bramble therift:rift_ray'.split()
GAME='zombie skeleton spider creeper witch enderman blaze ghast slime vex evoker vindicator pillager ravager phantom shulker guardian breeze bogged stray piglin_brute hoglin zoglin wither_skeleton silverfish endermite wolf polar_bear bee'.split()
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
r('dbot fight 0 0'); r('gamemode survival Testeur0'); r('effect give Testeur0 minecraft:resistance infinite 4 true'); r('gamerule mobGriefing false')
r(D+f'tp Testeur0 {X} {Y} {Z}'); time.sleep(2)
r(D+f'fill {X-16} {Y-1} {Z-16} {X+16} {Y-1} {Z+16} minecraft:stone'); r('tick rate 100')
def hunting(): return int((re.search(r'count: (\d+)',r('execute in therift:rift if entity @e[type=therift:abyss_prowler]')) or [0,0])[1])
for n in range(12):
    r(D+'kill @e[type=!player,distance=0..]'); r(D+f'tp Testeur0 {X} {Y} {Z}')
    kinds=['therift:abyss_prowler']*8+['therift:rift_ray']*6+OURS if n%2==0 else OURS+GAME
    for i,k in enumerate(kinds): r(D+f'summon {k} {X+(i%7)*2-6} {Y+(3 if "ray" in k else 0)} {Z+5+i//7} {{PersistenceRequired:1b}}')
    r('execute as Testeur0 in therift:rift as @e[type=therift:rift_ray] run damage @s 1 minecraft:player_attack by Testeur0')
    time.sleep(.12+.05*(n%6)); near=r('dbot near')
    print(n+1,'chasseurs avant',near.count('*'),end='  ')
    r('execute as Testeur0 at @s run rift voice return'); time.sleep(.3); print('pendant',r('dbot near').count('*'),flush=True); time.sleep(4.5)
r('tick rate 20'); r(D+'kill @e[type=!player,distance=0..]'); r(D+f'fill {X-16} {Y-1} {Z-16} {X+16} {Y-1} {Z+16} minecraft:air'); print('fini, serveur debout')
