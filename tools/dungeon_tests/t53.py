"""Planeur et grappin poses dans leur emplacement Curios : souris, touche, maj-clic, clic droit, en survie et en creatif."""
import sys,time
sys.path[:0]=['C:/Users/garra/work/rift-standalone-outils']
from t4lib import R
r=R(25575)
if 'Testeur0' not in r('list'): r('dbot join'); time.sleep(1)
out=r('dbot wear').replace(' | ','\n').strip(); print(out)
print('BON' if out.count('BON')==16 and 'FAUX' not in out else 'ECHEC',out.count('BON'),'sur 16')
