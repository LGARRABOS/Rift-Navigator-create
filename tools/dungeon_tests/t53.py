"""Glider and grapple placed in their Curios slot: mouse, key, shift-click, right click, in survival and in creative."""
import sys,time
sys.path[:0]=[__import__('os').path.expanduser('~/work/rift-standalone-outils')]
from t4lib import R
r=R(25575)
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
out=r('dbot wear').replace(' | ','\n').strip(); print(out)
print('BON' if out.count('BON')==16 and 'FAUX' not in out else 'ECHEC',out.count('BON'),'sur 16')
