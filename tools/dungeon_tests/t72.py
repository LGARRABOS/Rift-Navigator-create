"""Temps des enigmes de l'arene chez chaque joueur, chant, reconnexion. A lancer pendant t41.py. usage: t72.py cx cz"""
import sys,time,re
from t4lib import R
r=R(25575); CX,CZ=sys.argv[1:3]; P=lambda c:r(f'execute in therift:rift positioned {CX} 100 {CZ} run dbot {c}'); t=time.time(); left=False
while time.time()-t<100:
    n=P('trial')
    if 'aucune' not in n:
        r('dbot wire'); time.sleep(3); print(round(time.time()-t),n.strip(),'|',r('dbot wire').strip()[:600],'| notes',len(re.findall('note_',r('dbot songs'))),flush=True)
        if not left and time.time()-t>25: left=True; print('reconnexion',r('dbot rejoin').strip())
    time.sleep(1)
