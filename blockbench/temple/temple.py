# Blocs du temple de l'ile de depart (27 decembre 2026, demande de Luc : ceux de la maquette etaient trop simples).
# Vieille pierre taillee brun chaud, pierre claire gris rose (l'ivoire jaune est aux recifs), laiton use, lumiere froide. L'orange reste reserve au feu : aucune lueur orange ici.
# Meme methode que la v3 du donjon de la foret (dungeon3.py) : carte de hauteur eclairee depuis le haut a gauche, rampe de couleurs.
# Les variantes d'un bloc ont le meme pourtour, pour que les pierres ne soient jamais coupees entre deux blocs.
# Lancer depuis la racine : python blockbench/temple/temple.py  -> blockbench/temple/textures
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "dungeons"))
from dungeon3 import Tex, block, grain, moss, ramp, restore_brick_rim, rng  # noqa: E402

OUT = Path(__file__).resolve().parent / "textures"
BRASS = ramp("24140f", "42261a", "694020", "93622b", "bb8a3e", "dcb45f", "f3da93", "fff4cc")
LIGHT = ramp("12384f", "2f7396", "74bcd8", "b9ecfa", "f4feff")
MOSS = ramp("26261c", "3d3d26", "5e5c32", "858045", "aea465")
WALL = dict(stone=ramp("1a1417", "2a2022", "3b2f2e", "4e403c", "62524a", "78665a", "8f7c6b", "a89480", "c4b098"), vein=BRASS, growth=MOSS, glow=LIGHT)
DARK = dict(stone=ramp("0f0b0e", "191216", "251a1e", "332427", "423031", "53403d", "66514a", "7b655a", "937c6c"), vein=BRASS, growth=MOSS, glow=LIGHT)
PALE = dict(stone=ramp("3a3131", "564a47", "776963", "96877e", "b0a196", "c5b7ab", "d8ccbf", "e8dfd3", "f6f0e5"), vein=BRASS, growth=MOSS, glow=LIGHT)
FLOOR = dict(stone=ramp("1b1719", "2a2526", "3a3433", "4b4441", "5d5550", "70675f", "857b70", "9c9183", "b6aa99"), vein=BRASS, growth=MOSS, glow=LIGHT)
Y, X = np.mgrid[0:16, 0:16]
EDGE = np.minimum(np.minimum(X, Y), np.minimum(15 - X, 15 - Y))
INNER = EDGE >= 3


def copy(t):
    return [a.copy() for a in (t.h, t.tone, t.mat, t.fix)]


def tex(th, **k):
    return Tex(th, smooth_stone=True, **k)


# ---------------------------------------------------------------- murs
def bricks(v=0, th=WALL):
    """Appareil antique : une assise haute (une grande pierre par bloc) et une assise basse de deux pierres, decalees."""
    t = tex(th)
    block(t, 0, 0, 15, 9, tone=.12)
    block(t, 4, 10, 7, 5, tone=-.35); block(t, 12, 10, 7, 5, tone=.05)
    for x in (*range(1, 14),): t.tone[8, x] -= .2                      # la grande pierre s'assombrit vers le bas
    for q in ((0, 0), (8, 14), (10, 4), (14, 2)): t.h[q] = .4
    grain(t, rng(11), t.h > .3, 18, .2)
    ref = copy(t); r = rng(20 + v)
    grain(t, r, INNER & (t.h > .3), 12, .32)
    if v == 1:      # traces de ciseau en biais
        for y, x in ((3, 4), (4, 3), (3, 7), (4, 6), (5, 5), (4, 10), (5, 9), (6, 8)): t.h[y, x] = .72
    elif v == 2:    # eclats
        for q in ((3, 10), (3, 11), (4, 11), (6, 4), (7, 4), (7, 5)): t.h[q] = .55
        t.tone[6, 5] += .3
    elif v == 3:    # marque du tailleur : un petit soleil grave
        for q in ((3, 7), (5, 5), (5, 9), (7, 7), (4, 6), (4, 8), (6, 6), (6, 8)): t.h[q] = .35; t.tone[q] = -.5
        t.h[5, 7] = 1.35
    return restore_brick_rim(t, ref)


def cracked(v=0):
    t = bricks(0); ref = copy(t)
    path = [[(2, 5), (3, 5), (3, 6), (4, 7), (5, 7), (6, 7), (7, 8), (8, 8), (9, 9), (10, 9), (11, 10), (12, 10), (13, 10), (5, 6), (5, 5), (11, 11), (11, 12)],
            [(2, 11), (3, 11), (4, 10), (5, 10), (6, 9), (7, 8), (8, 8), (9, 7), (10, 6), (11, 6), (12, 7), (13, 7), (4, 11), (4, 12), (10, 5), (11, 4)]][v]
    for q in path: t.h[q] = -.2; t.tone[q] = -1.1
    for q in [[(10, 7), (11, 7), (11, 8), (12, 8), (10, 8), (12, 7)], [(2, 12), (3, 12), (3, 13), (4, 11), (4, 12), (2, 13)]][v]: t.h[q] = .2; t.tone[q] = -.5
    return restore_brick_rim(t, ref, margin=2)


def mossy(v=0):
    """La mousse tient sur les joints et coule dessous ; elle reste loin du bord pour ne pas etre coupee."""
    t = bricks(v); ref = copy(t); r = rng(40 + v)
    moss(t, r, [[(8, 4, 8), (9, 9, 9), (3, 11, 4)], [(9, 5, 9), (8, 11, 7), (4, 3, 5)]][v])
    for x in range(3 + v, 12 + v):
        if r.random() < .8: t.mat[9, x] = "growth"; t.h[9, x] = .9; t.tone[9, x] = r.choice([-.6, .1, .7])
    return restore_brick_rim(t, ref, margin=2)


def panel(v=0):
    """Fond des arcatures : pierre sombre a losanges en creux, continus d'un bloc a l'autre."""
    t = tex(DARK); t.h[:] = 1
    d = np.minimum(np.abs(X - 7.5) + np.abs(Y - 7.5), 99)              # losange du bloc ; le voisin complete le motif
    line = (np.abs(d - 7.5) < .8); t.h[line] = .45; t.tone[line] = -.7
    inside = d < 6.6; t.tone[inside] += .25 - .035 * (Y[inside] - 7)
    ref = copy(t); r = rng(60 + v); grain(t, r, INNER & ~line, 12, .3)
    if v == 0:
        for q in ((7, 7), (7, 8), (8, 7), (8, 8)): t.h[q] = 1.7
        for q in ((6, 7), (6, 8), (9, 7), (9, 8), (7, 6), (8, 6), (7, 9), (8, 9)): t.h[q] = .6
    else:
        for q in ((7, 7), (8, 8), (7, 8), (8, 7)): t.h[q] = .45; t.tone[q] = -.5
        for q in ((5, 9), (6, 9), (6, 10)): t.h[q] = .7
    return restore_brick_rim(t, ref)


# ---------------------------------------------------------------- pierre claire
def stone(v=0):
    """Grande pierre de parement : liseret lisse en creux sur le bord, milieu en leger bossage tranche a la gradine."""
    t = tex(PALE); t.h[:] = 1; t.h[EDGE >= 2] = 1.3; t.h[15, :] = .35; t.h[:, 15] = .5; t.tone[EDGE >= 2] = -.25; t.tone[EDGE == 1] = -.3
    ref = copy(t); r = rng(80 + v)
    mid = EDGE >= 2
    for k in range(7):                                                 # coups d'outil courts et legers, tous dans le meme sens
        y, x = int(r.integers(3, 13)), int(r.integers(3, 11))
        for i in range(2):
            if mid[y + i, x + 1 - i]: t.tone[y + i, x + 1 - i] = -.58 if k % 3 else -.08
    grain(t, r, INNER, 5, .3)
    if v == 1:
        for q in ((4, 11), (5, 11), (5, 12), (11, 4), (12, 4)): t.h[q] = .66
    if v == 2:
        for q in ((3, 6), (4, 6), (5, 7), (6, 7), (7, 8)): t.h[q] = .6; t.tone[q] = -.4
    return restore_brick_rim(t, ref, margin=2)


# ---------------------------------------------------------------- piliers
SHAFT = [2.6, 5.2, 5.9, 5.1, 3.6, 1.7, 4.3, 5.8, 6.1, 5.3, 3.7, 1.6, 4.1, 5.4, 4.9, 2.2]


def pillar(v=0):
    """Fut cannele : rien d'horizontal, les blocs empiles forment une seule colonne."""
    t = tex(WALL); t.h[:] = 1; t.tone[:] = np.array(SHAFT) - 3.9; r = rng(120 + v)
    for _ in range(5 + 3 * v):
        x, y, n = int(r.choice([2, 3, 7, 8, 9, 13])), int(r.integers(16)), int(r.integers(2, 6))
        for i in range(n): t.tone[(y + i) % 16, x] -= .55
    if v == 1:
        for q in ((6, 8), (6, 9), (7, 9), (7, 10), (8, 9)): t.tone[q] -= 1.3
        for q in ((5, 8), (5, 9)): t.tone[q] += .5
    return t


def mouldings(rows, th=WALL):
    """Profil horizontal : une hauteur et une teinte par ligne."""
    t = tex(th)
    for y, (h, tone, mat) in enumerate(rows):
        t.h[y] = h; t.tone[y] = tone; t.mat[y] = mat
    return t


S, V = "stone", "vein"


def pillar_capital():
    """Chapiteau : bague de laiton, corbeille de feuilles dressees, tablette de pierre claire en haut."""
    t = mouldings([(1.4, 2.6, S), (1.4, 2.0, S), (1.2, 1.2, S), (.4, -2.0, S)] + [(1, 0, S)] * 8 + [(.4, -1.8, S), (1.3, .6, V), (1.3, -.2, V), (.5, -1.6, V)])
    for x in range(16):
        u = abs((x % 8) - 3.5)                                         # une feuille tous les 8 px
        for y in range(4, 12):
            top = 4 + (0 if u < 1 else 1 if u < 2.6 else 3)
            if y < top: t.h[y, x] = .2; t.tone[y, x] = -2.4
            else: t.h[y, x] = 1.5 - .22 * u; t.tone[y, x] = 1.1 - .55 * u - .12 * (y - 6) + (.5 if (x % 8) < 3 else 0)
            if u < .6 and y > 5: t.tone[y, x] -= .9 if x % 8 == 4 else 0
    return t


def pillar_base():
    """Base : deux tores et une gorge, sur une plinthe carree."""
    t = mouldings([(.6, -.9, S), (1.2, 1.3, S), (1.3, .9, S), (1.1, -.3, S), (.3, -2.2, S), (.4, -1.6, S), (.5, -1.0, S), (1.2, .9, S), (1.6, 1.8, S), (1.6, 1.0, S), (1.3, 0, S), (.9, -1.1, S),
                   (1.2, 1.2, S), (1.2, .3, S), (1.2, .1, S), (1.1, -.9, S)])
    r = rng(150); grain(t, r, t.h > .7, 9, .4)
    for q in ((12, 5), (13, 5), (13, 6), (8, 11), (9, 11)): t.h[q] = .7; t.tone[q] -= .8
    return t


def pillar_top():
    t = tex(WALL, wrap=False); m = np.hypot(X - 7.5, Y - 7.5)
    t.h[:] = 1; t.h[EDGE == 0] = .7; t.h[m <= 6.6] = .4; t.h[m <= 5.6] = 1.2; t.h[(m <= 3.4) & (m > 2.4)] = .6
    a = np.degrees(np.arctan2(Y - 7.5, X - 7.5)) % 45; t.tone[(m <= 5.6) & (m > 3.4) & (np.abs(a - 22.5) < 9)] = -.8
    grain(t, rng(160), t.h == 1, 6, .4)
    return t


# ---------------------------------------------------------------- sols et plafond
def tiles(v=0):
    """Quatre dalles autour d'un cabochon clair, partage entre quatre blocs : le sol se lit en grand carrelage."""
    t = tex(FLOOR)
    block(t, 0, 0, 15, 15); t.tone[:] = -.05
    c = np.minimum(X, 15 - X) + np.minimum(Y, 15 - Y)                  # coins coupes pour le cabochon
    t.h[c <= 3] = 1.0; t.h[c == 4] = .1; t.tone[c <= 3] = 1.9
    t.h[15, 4:12] = 0; t.h[4:12, 15] = 0
    ref = copy(t); r = rng(200 + v); body = INNER & (c > 4)
    t.tone[body] += [.0, -.22, .2, -.1][v]; grain(t, r, body, 13, .38)
    if v == 1:
        for q in ((5, 4), (6, 5), (6, 6), (7, 7), (8, 7), (9, 8), (10, 8), (8, 6), (9, 5)): t.h[q] = .5; t.tone[q] = -.5
    if v == 3:
        for q in ((9, 10), (10, 10), (10, 11), (11, 9), (11, 10)): t.h[q] = .62
    return restore_brick_rim(t, ref, margin=2)


def paving(v=0):
    """Dalle claire des lignes et bordures : cadre grave, meme dessin dans les deux sens."""
    t = tex(PALE, wrap=False); t.h[:] = 1; t.tone[:] = -.25
    t.h[EDGE == 0] = .7; t.h[EDGE == 3] = .5; t.tone[EDGE == 3] = -.9; t.tone[EDGE > 3] = -.5
    for q in ((3, 3), (3, 12), (12, 3), (12, 12)): t.h[q] = 1.2; t.tone[q] = .3
    r = rng(230 + v); grain(t, r, (EDGE > 3) | ((EDGE > 0) & (EDGE < 3)), 12, .4)
    if v == 1:
        for q in ((6, 9), (7, 9), (7, 10), (8, 10), (9, 11), (10, 11)): t.h[q] = .55; t.tone[q] = -.9
    if v == 2:
        for q in ((14, 1), (14, 2), (13, 1), (1, 13), (1, 14)): t.h[q] = .55; t.tone[q] = -.7
    return t


def sun(t, mat=V, r0=2.3, r1=6.6):
    """Le soleil du temple : disque et huit rayons, quatre longs et quatre courts."""
    u, w = X - 7.5, Y - 7.5; m = np.hypot(u, w); a = np.degrees(np.arctan2(w, u)) % 90
    long, short = np.minimum(a, 90 - a), np.abs(a - 45)
    ray = ((m < r1) & (long < 26 - 3.4 * m)) | ((m < r1 - .9) & (short < 24 - 3 * m))
    ray |= (m > r0 + 1) & (m < r1) & (np.minimum(np.abs(u), np.abs(w)) < .8)
    disc = m < r0
    t.h[ray] = 1.4; t.mat[ray] = mat; t.tone[ray] = .2
    ring = (m >= r0) & (m < r0 + .9); t.h[ring] = .3; t.tone[ring] = -1.6; t.mat[ring] = mat
    t.h[disc] = 1.7; t.mat[disc] = mat; t.tone[disc] = .7
    return t


def medallion():
    """Centre des travees : soleil de laiton incruste dans la pierre sombre, cercle clair autour."""
    t = tex(FLOOR, wrap=False); t.h[:] = 1; m = np.hypot(X - 7.5, Y - 7.5); t.h[EDGE == 0] = .7
    t.tone[m < 7.4] = -1.5; t.h[m < 7.4] = .8
    out = m >= 7.4; t.tone[out] = .5
    return sun(t, r0=2, r1=6.9)


def ceiling(v=0):
    """Fond de caisson : trois ressauts vers l'interieur, eclaires a l'envers, puis une rosace discrete."""
    t = tex(DARK, wrap=False)
    for e, (h, tone) in enumerate([(1.6, .5), (1.6, .2), (1.0, -.2), (1.0, -.5), (.4, -.9), (.4, -1.0), (.4, -1.0), (.4, -1.0)]):
        t.h[EDGE == e] = h; t.tone[EDGE == e] = tone
    if v == 0:
        for q in ((7, 7), (7, 8), (8, 7), (8, 8)): t.h[q] = 1.4; t.mat[q] = V; t.tone[q] = 0
    else:
        for q in ((7, 7), (8, 8)): t.h[q] = .1; t.tone[q] = -1.4
    grain(t, rng(260 + v), EDGE < 4, 7, .4)
    return t


# ---------------------------------------------------------------- laiton
def patina(t, r, n):
    """Laiton use : taches brunes dans les creux, quelques coups clairs."""
    grain(t, r, t.mat == V, n, .7)


def brass_trim(v=0):
    """Bande : deux baguettes et une frise de perles et de fuseaux ; elle se suit sans raccord."""
    t = mouldings([(1.3, .9, V), (1.3, .1, V), (.5, -1.7, V), (1, -.4, V)] + [(.8, -1.0, V)] * 8 + [(1, -.3, V), (.5, -1.7, V), (1.3, .6, V), (1.3, -.6, V)])
    for x0 in (0, 8):
        for y in range(4, 12):
            for x in range(8):
                u, w = abs(x - 3.5), abs(y - 7.5)
                if u * 1.15 + w < 4.4: t.h[y, x0 + x] = 1.5 - .1 * w; t.tone[y, x0 + x] = .5 - (.5 if y > 8 else 0)
        for y in (7, 8):
            t.h[y, x0 + 3:x0 + 5] = 1.9; t.tone[y, x0 + 3:x0 + 5] = .9
            t.h[y, x0] = t.h[y, x0 + 7] = 1.3; t.tone[y, x0] = t.tone[y, x0 + 7] = .3
    ref = copy(t); patina(t, rng(300 + v), 5 + 6 * v)
    return restore_brick_rim(t, ref, margin=2)


def brass_trim_top():
    t = tex(WALL, wrap=False); t.mat[:] = V; t.h[:] = 1.2; t.tone[:] = -.1
    t.h[EDGE == 2] = .6; t.tone[EDGE == 2] = -.9; t.h[EDGE > 2] = 1; t.tone[EDGE > 2] = -.4
    for q in ((1, 1), (1, 14), (14, 1), (14, 14)): t.h[q] = 1.7; t.tone[q] = .8
    patina(t, rng(320), 12)
    return t


def flip(t, n):
    """La meme bande debout : la carte de hauteur est tournee avant l'eclairage, pour garder la lumiere en haut a gauche."""
    u = tex(WALL)
    for a, b in zip((u.h, u.tone, u.mat, u.fix), (t.h, t.tone, t.mat, t.fix)): a[:] = b.T
    for x in (0, 1, 14, 15): u.tone[:, x] = {0: .7, 1: .2, 14: .4, 15: -.7}[x]
    return u


def brass_plate(v=0):
    """Grandes surfaces : soleils relies par leurs rayons, sans cadre, continus dans les deux sens et peu contrastes."""
    t = tex(WALL); t.mat[:] = V; t.h[:] = .8; t.tone[:] = -.75
    for cy, cx, r0 in ((7.5, 7.5, 2.0), (15.5, 15.5, 1.2)):            # un grand soleil au milieu, un petit au coin des blocs
        u, w = (X - cx + 8) % 16 - 8, (Y - cy + 8) % 16 - 8; m = np.hypot(u, w)
        t.h[m < r0 + 1.1] = .6; t.tone[m < r0 + 1.1] = -1.2
        t.h[m < r0] = 1.25; t.tone[m < r0] = .15
    u, w = np.abs(X - 7.5), np.abs(Y - 7.5); m = np.hypot(u, w); free = (m > 3.1)
    c = np.hypot(np.minimum(X + .5, 15.5 - X), np.minimum(Y + .5, 15.5 - Y)) > 2.3
    ray = free & c & ((np.minimum(u, w) < .8) | (np.abs(u - w) < .8)); t.h[ray] = 1.12; t.tone[ray] = -.15
    ref = copy(t); patina(t, rng(360 + v), 6 + 3 * v)
    return restore_brick_rim(t, ref, margin=2)


def carved_brass():
    """Laiton sculpte : le soleil du temple en relief au fond d'un cadre."""
    t = tex(WALL, wrap=False); t.mat[:] = V; t.h[:] = 1.6; t.tone[:] = .1
    t.h[EDGE >= 2] = .7; t.tone[EDGE >= 2] = -1.7
    t.tone[0, :] += .5; t.tone[15, :] -= .6
    for q in ((0, 0), (0, 15), (15, 0), (15, 15)): t.tone[q] = 1.4
    sun(t, r0=2, r1=5.6); patina(t, rng(340), 4)
    return t


# ---------------------------------------------------------------- lumiere et verre
def lamp():
    """Cristal froid taille en table, tenu par un cadre de laiton ; meme dessin dans tous les sens."""
    t = tex(WALL, wrap=False); t.mat[:] = V; t.h[:] = 1.5; t.tone[:] = -.1; t.h[EDGE == 1] = 1.1; t.tone[EDGE == 1] = -.9
    t.tone[0, :] += .6; t.tone[15, :] -= .6
    for y in range(2, 14):
        for x in range(2, 14):
            e = EDGE[y, x]; t.mat[y, x] = "glow"; t.h[y, x] = 1
            if e <= 4:
                side = "u" if y < min(x, 15 - x) else "d" if y > max(x, 15 - x) else "l" if x < 8 else "r"
                t.fix[y, x] = {"u": 3, "l": 3, "r": 2, "d": 2}[side] - (e == 2) + (e == 4 and side in "ul") * 0
            else: t.fix[y, x] = 4
            if (x == y or x == 15 - y) and e <= 4: t.fix[y, x] = 3 if y < 8 else 2
    for q in ((9, 9), (9, 10), (10, 9), (10, 10)): t.fix[q] = 3
    for s in (0, 1, 14, 15):                                          # griffes au milieu de chaque cote
        t.tone[s, 7:9] = 1.2; t.tone[7:9, s] = 1.2
    return t


def glass(v=0):
    """Verre tres clair : resille de plomb en losanges, continue d'un bloc a l'autre, reflets rares."""
    out = np.zeros((16, 16, 4), np.uint8); d = np.abs(X - 7.5) + np.abs(Y - 7.5)
    out[...] = (214, 238, 244, 46); out[d < 7] = (226, 246, 250, 62)
    lead = np.abs(d - 7.5) < .6
    out[lead] = (118, 92, 58, 235); out[lead & (X + Y < 15)] = (176, 140, 82, 235)
    for y, x in ((7, 0), (8, 0), (7, 15), (8, 15), (0, 7), (0, 8), (15, 7), (15, 8)): out[y, x] = (226, 190, 116, 255)
    for k in range((4, 0)[v]): out[8 - k, 5 + k] = (255, 255, 255, 170)
    for k in range((2, 0)[v]): out[9 - k, 7 + k] = (255, 255, 255, 120)
    return Image.fromarray(out, "RGBA")


def build():
    T = {f"temple_bricks_{v}": bricks(v).image({"stone": 4.7}) for v in range(4)}
    for v in range(2):
        T[f"cracked_temple_bricks_{v}"] = cracked(v).image({"stone": 4.7})
        T[f"mossy_temple_bricks_{v}"] = mossy(v).image({"stone": 4.7})
        T[f"temple_panel_{v}"] = panel(v).image({"stone": 3.4})
        T[f"temple_pillar_{v}"] = pillar(v).image({"stone": 4.3})
        T[f"temple_ceiling_{v}"] = ceiling(v).image({"stone": 3.6})
        T[f"temple_brass_trim_{v}"] = brass_trim(v).image({"vein": 3.8})
        T[f"temple_brass_trim_vertical_{v}"] = flip(brass_trim(v), v).image({"vein": 3.8})
        T[f"temple_glass_{v}"] = glass(v)
    for v in range(3):
        T[f"temple_stone_{v}"] = stone(v).image({"stone": 5.4})
        T[f"temple_paving_{v}"] = paving(v).image({"stone": 5.2})
        T[f"temple_brass_plate_{v}"] = brass_plate(v).image({"vein": 3.9})
    for v in range(4): T[f"temple_tiles_{v}"] = tiles(v).image({"stone": 3.7})
    return T | {"temple_pillar_top": pillar_top().image(), "temple_pillar_base": pillar_base().image(), "temple_pillar_capital": pillar_capital().image(),
                "temple_medallion": medallion().image(), "temple_brass_trim_top": brass_trim_top().image({"vein": 3.8}),
                "temple_carved_brass": carved_brass().image({"vein": 3.9}), "temple_lamp": lamp().image({"vein": 3.9})}


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    T = build()
    for n, im in T.items(): im.save(OUT / f"{n}.png")
    print(len(T), "textures")
