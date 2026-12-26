import re,sys,time
from t4lib import R
r=R(25575); IN='execute in therift:rift positioned -696 100 -3064 run '
L=lambda p:re.search(r'(-?\d+ -?\d+ -?\d+)',r(IN+'dbot local '+p))[1]
f=L('171 3 139'); r('execute in therift:rift run tp Testeur0 '+L('168 1 160')); time.sleep(2)
for far in (0,0,1):
    if far: r('execute in therift:rift run tp Testeur0 '+L('105 21 105')); time.sleep(3)
    r(f'execute in therift:rift run setblock {f} air'); r(IN+'rift dungeon reset')
    if far: time.sleep(1); r('execute in therift:rift run tp Testeur0 '+L('168 1 160'))
    t=time.time()
    while time.time()-t<12 and 'passed' not in r(f'execute in therift:rift if block {f} therift:forest_dungeon_pillar'): time.sleep(.2)
    print('loin' if far else 'pres','releve en',round(time.time()-t,1),'s',r(f'execute in therift:rift if block {f} therift:forest_dungeon_pillar').strip())
