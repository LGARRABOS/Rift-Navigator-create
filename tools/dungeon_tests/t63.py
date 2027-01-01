"""Critical hits. usage: t63.py dg.log cx cz"""
import re,sys,time
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); LOG,X,Z=sys.argv[1:4]; N='Testeur0'
w=lambda p:re.search(r'(-?\d+ -?\d+ -?\d+)',r(f'execute in therift:rift positioned {X} 100 {Z} run dbot local {p}'))[1]
r(f'execute in therift:rift positioned {X} 100 {Z} run rift dungeon reset'); N in r('list') or r('dbot join'); time.sleep(1)
r(f'gamemode survival {N}'); r(f'effect give {N} minecraft:resistance infinite 4 true'); r(f'item replace entity {N} weapon.mainhand with minecraft:netherite_sword')
r(f'execute in therift:rift run tp {N} {w("168 2 160")}'); time.sleep(4)
print('ecorce simple  ',r('dbot crit false')); time.sleep(.8); print('ecorce critique',r('dbot crit true')); n=len(open(LOG,encoding='utf8',errors='replace').read())
t=time.time()
while time.time()-t<40 and 'coeur true' not in (s:=r('dbot crit true')): time.sleep(.7)
print('coeur critique ',s); time.sleep(.8); print('coeur simple   ',r('dbot crit false')); time.sleep(.8); print('coeur critique ',r('dbot crit true'))
