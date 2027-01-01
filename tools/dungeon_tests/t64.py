"""Armours: durability, pause of the repair after a blow. (nothing else running)"""
import re,sys,time
sys.path.insert(0,__import__('os').path.expanduser('~/work/rift-standalone-outils'))
from t4lib import R
r=R(25575); N='Testeur0'; r(f'effect clear {N}'); r('tick rate 100')
W={"rift_crystal":(66,96,90,78),"petrified_bark":(154,224,210,182)}
for m,v in W.items():
    for (s,slot),top in zip((('helmet','head'),('chestplate','chest'),('leggings','legs'),('boots','feet')),v):
        r(f'item replace entity {N} armor.{slot} with therift:{m}_{s}[damage=20]'); n=str(top-20)
        print(m,s,top,'passed' in r('execute if items entity '+N+' armor.'+slot+' therift:'+m+'_'+s+'[damage~{durability:{min:'+n+',max:'+n+'}}]'))
r(f'item replace entity {N} armor.head with therift:rift_crystal_helmet[damage=20]'); r(f'item replace entity {N} inventory.0 with therift:rift_crystal_chestplate[damage=20]')
dmg=lambda p:r(f'data get entity {N} {p}').strip()[-60:]
pos=r(f'data get entity {N} Pos'); r(f'execute at {N} run summon zombie ~1 ~ ~ {{NoAI:1b,Tags:[z]}}'); time.sleep(.3)
r(f'execute as {N} run damage @s 1 minecraft:mob_attack by @e[tag=z,limit=1]'); r('kill @e[tag=z]')
a=lambda:(re.findall(r'damage": (\d+)',r(f'data get entity {N} Inventory')))
print('juste apres le coup  (casque porte, plastron range)',a()); time.sleep(3.5); print('17 s apres',a()); time.sleep(8.5); print('60 s apres',a()); r('tick rate 20')
