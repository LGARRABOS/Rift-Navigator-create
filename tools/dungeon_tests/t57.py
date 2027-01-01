"""Spawners during the voice: alone, with two, second player in creative, after. usage: t57.py <cx> <cz>"""
import re,sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
X,Z=map(int,sys.argv[1:3]); r=R(25575); D='execute in therift:rift run '; Y=215
for n in (0,1):
    if f'Testeur{n}' not in r('list'): r('dbot join'); time.sleep(1)
r('dbot fight 0 0')
r(D+f'tp Testeur0 {X} {Y} {Z}'); r(D+f'tp Testeur1 {X} {Y} {Z+3}'); time.sleep(2)
r(D+f'fill {X-14} {Y-1} {Z-14} {X+14} {Y-1} {Z+14} minecraft:stone'); [r(D+f'fill {X+a} {Y} {Z+b} {X+c} {Y+3} {Z+d} minecraft:barrier') for a,b,c,d in ((-14,-14,14,-14),(-14,14,14,14),(-14,-14,-14,14),(14,-14,14,14))]; r(D+f'setblock {X} {Y-1} {Z+300} minecraft:stone')
for n in (0,1): r(f'gamemode survival Testeur{n}'); r(f'effect give Testeur{n} minecraft:resistance infinite 4 true')
def put():
    for x,b,k in ((-9,'minecraft:spawner','bark_larva'),(9,'therift:creature_generator','petrified_sentinel')):
        r(D+f'setblock {X+x} {Y} {Z} minecraft:air')
        print(r(D+f'setblock {X+x} {Y} {Z} {b}{{SpawnData:{{entity:{{id:"therift:{k}"}}}},Delay:20s,MinSpawnDelay:20s,MaxSpawnDelay:30s,SpawnCount:2s,MaxNearbyEntities:60s,RequiredPlayerRange:16s,SpawnRange:3s}}').strip()[:60])
def clean(): r(D+'kill @e[type=therift:bark_larva]'); r(D+'kill @e[type=therift:petrified_sentinel]')
def count(k): return int((re.search(r'count: (\d+)',r(f'execute in therift:rift if entity @e[type=therift:{k},x={X},y={Y},z={Z},distance=..30]')) or [0,0])[1])
def phase(t,s=4):
    clean(); time.sleep(s); print(f'{t:34} generateur Minecraft {count("bark_larva"):3}   le notre {count("petrified_sentinel"):3}',r('execute as Testeur0 at @s run data get entity @s Pos').split('data: ')[-1].strip(),flush=True)
def place(): r(D+f'tp Testeur0 {X} {Y} {Z}'); r(D+f'tp Testeur1 {X} {Y} {Z+3}')
put(); r('gamemode spectator Testeur1'); place(); phase('sans voix')
r('execute as Testeur0 at @s run rift voice entry'); time.sleep(1); t=time.time()
phase('voix, seul (ami spectateur)'); r('gamemode survival Testeur1'); place(); phase('voix, ami en survie'); r('gamemode creative Testeur1'); phase('voix, ami en creatif')
r(D+f'tp Testeur1 {X} {Y} {Z+300}'); r('gamemode survival Testeur1'); phase('voix, ami a 300 blocs'); r('gamemode spectator Testeur1')
time.sleep(max(0,40-(time.time()-t))); place(); phase('voix finie')
clean(); r(D+f'fill {X-14} {Y-1} {Z-14} {X+14} {Y+3} {Z+14} minecraft:air')
