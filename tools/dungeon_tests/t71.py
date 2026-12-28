"""Liquides et calme dans les recifs et le temple, tuyaux de Create, temps des enigmes de l'arene. usage: t71.py cx cz"""
import sys,time,re
from t4lib import R,ok
r=R(25575); CX,CZ=sys.argv[1:3]; E='execute in therift:rift run '
for i in range(3):
    if f'Testeur{i}' not in r('list'): r('dbot join'); time.sleep(.5)
    r(f'gamemode survival Testeur{i}'); r(f'effect give Testeur{i} minecraft:resistance infinite 4')
r('rift biome unlock all @a quiet'); r(E+f'tp Testeur2 {CX} 200 {CZ}')
P=lambda c:r(f'execute in therift:rift positioned {CX} 100 {CZ} run dbot {c}')
local=lambda *p:re.search(r'(-?\d+ -?\d+ -?\d+)',P('local %d %d %d'%p))[1]
where=lambda n:[int(float(x)//1) for x in re.findall(r'(-?[\d.]+)d',r(f'data get entity {n} Pos'))]
inside=local(171,42,64); air=lambda c:f'{c.split()[0]} {int(c.split()[1])} {c.split()[2]}'
free=f'{int(CX)+300} 220 {CZ}'; r(E+f'forceload add {free.split()[0]} {CZ}'); time.sleep(1)
print('Create dedans :',r(E+'dbot create '+inside)); print('Create dehors :',r(E+'dbot create '+free))
spot=re.search(r'\[(-?\d+), ~, (-?\d+)\]',r(E+'locate structure therift:reef_dungeon')).groups()
def pour(name,at,refused=True):
    o=r(E+f'dbot pour 2 "minecraft:water_bucket" {at[0]} {at[1]} {at[2]}'); ok(('refuse ' if refused else 'permis ')+name,('main 1 minecraft:water_bucket' in o)==refused,o.strip()); r(E+f'execute if block {at[0]} {at[1]} {at[2]} water run setblock {at[0]} {at[1]} {at[2]} air')
r('execute in therift:rift as Testeur2 at @s run rift temple visit'); time.sleep(3); pour('temple, dedans',(-204,126,-226)); time.sleep(1.5); r('dbot calm'); time.sleep(4); print('  calme',r('dbot calm')[-20:])
r(E+f'tp Testeur2 {spot[0]} 200 {spot[1]}'); time.sleep(4)
for place in('lesson1','temple','arena','cistern','fountain'):
    r(E+f'execute as Testeur2 at @s run rift reef visit {place}'); time.sleep(3); at=where('Testeur2'); pour('recifs '+place,at); r(f'effect give Testeur2 minecraft:instant_health 1 4'); time.sleep(.6); r('dbot calm'); time.sleep(3.5); print('  ',at,'calme',r('dbot calm').count('2dedans')>0)
