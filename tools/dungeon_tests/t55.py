"""Rebuild sur un terrain jamais genere (monde neuf) : duree et plus long blocage du serveur.
usage: t55.py <dg.log> <x> <z>"""
import sys, time
from t4lib import R
LOG, X, Z = sys.argv[1:4]; r = R(25575); start = time.time(); worst = 0; slow = 0
print(r(f'execute in therift:rift positioned {X} 100 {Z} run rift dungeon rebuild'), round(time.time() - start, 1), 's')
while time.time() - start < 160:
    t = time.time(); r('list'); d = time.time() - t; worst = max(worst, d); slow += d > 1
    if 'Dungeon rebuilt' in open(LOG, encoding='utf8', errors='replace').read(): break
    time.sleep(.05)
print('duree', round(time.time() - start), 's ; plus longue attente', round(worst, 2), 's ; attentes de plus d une seconde', slow)
print(r(f'execute in therift:rift positioned {X} 100 {Z} run rift dungeon').split('\n')[0])
