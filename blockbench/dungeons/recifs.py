# Blocs du donjon des recifs, seconde version (29 decembre 2026, demande de Luc : au niveau des blocs du temple).
# Avant, c'etaient ceux du donjon de la foret recolores. Maintenant : calcaire coquillier aux ombres rosees, faience bleu de mer pour les fonds et
# les plafonds, bronze a vert-de-gris, perles ambrees. Motifs : ecailles, vagues, coquille saint-jacques.
# Meme methode que blockbench/temple/temple.py : carte de hauteur eclairee d'en haut a gauche ; les variantes ont le meme pourtour.
# Lancer depuis la racine : python blockbench/dungeons/recifs.py  -> blockbench/dungeons/textures_recifs, puis tools/make_reef_dungeon.py blocks
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from dungeon3 import Tex, block, grain, moss, ramp, restore_brick_rim, rng  # noqa: E402

OUT = Path(__file__).resolve().parent / "textures_recifs"
BRONZE = ramp("1c1719", "38271f", "5c3f2b", "865d36", "ad8046", "cba25f", "e5c88c", "faecc4")
PATINA = ramp("123437", "1d5553", "307b73", "54a191", "91cbb6")
FAIENCE = ramp("10222d", "1d3e4c", "2f6272", "4f8b96", "86b9bb")
GOLD = ramp("5a3c14", "8a601c", "b98524", "dcab38", "f3d068")
PEARL = ramp("8a5418", "d09430", "f3c65c", "fde6a6", "fffbe8")
STONE = ramp("3a2a33", "553f40", "76594b", "987659", "b8946d", "d3b185", "e6cb9f", "f3dfb9", "fdf1d6")
WALL = dict(stone=STONE, vein=BRONZE, growth=GOLD, glow=PEARL)
SEA = dict(stone=ramp("0c1820", "122530", "1a3542", "264855", "355d69", "497580", "668f97", "8aadb0", "b6cfcc"), vein=BRONZE, growth=PATINA, glow=PEARL)
PALE = dict(stone=ramp("5e4a48", "806861", "a48a78", "c3a98f", "d9c2a3", "e8d5b6", "f3e5ca", "fbf2dd", "fffcf0"), vein=BRONZE, growth=GOLD, glow=PEARL)
FLOOR = dict(stone=ramp("30262a", "483a3b", "645149", "826a5a", "a0846c", "ba9d80", "d0b596", "e2ccae", "f1e1c8"), vein=FAIENCE, growth=GOLD, glow=PEARL)
METAL = dict(stone=BRONZE, vein=BRONZE, growth=PATINA, glow=PEARL)
Y, X = np.mgrid[0:16, 0:16]
EDGE = np.minimum(np.minimum(X, Y), np.minimum(15 - X, 15 - Y))
INNER = EDGE >= 3
S, V, G = "stone", "vein", "growth"


def copy(t):
    return [a.copy() for a in (t.h, t.tone, t.mat, t.fix)]


def tex(th, **k):
    return Tex(th, smooth_stone=True, **k)


# ---------------------------------------------------------------- murs
def bricks(v=0):
    """Une assise basse de deux pierres sur une assise haute d'une seule, l'inverse du temple : on reconnait les deux batisseurs."""
    t = tex(WALL)
    block(t, 0, 6, 15, 9, tone=.1)
    block(t, 5, 0, 7, 5, tone=-.3); block(t, 13, 0, 7, 5, tone=.06)
    t.tone[13, 1:14] -= .2
    for q in ((6, 0), (14, 14), (0, 5), (4, 11)): t.h[q] = .4
    grain(t, rng(1), t.h > .3, 18, .2)
    ref = copy(t); r = rng(20 + v); grain(t, r, INNER & (t.h > .3), 11, .3)
    if v == 1:      # coquille prise dans la pierre
        for y, row in enumerate((".ooo.", "o#o#o", "o#o#o", ".o#o.", "..o..")):
            for x, c in enumerate(row):
                if c != ".": t.h[8 + y, 6 + x] = .72 if c == "o" else 1.05; t.tone[8 + y, 6 + x] = -.25 if c == "o" else .3
    elif v == 2:    # trous de pholades
        for q in ((8, 4), (10, 9), (11, 9), (12, 5), (2, 8)): t.h[q] = .5; t.tone[q] = -.6
        for q in ((9, 4), (12, 9), (13, 5)): t.tone[q] += .5
    elif v == 3:    # ammonite gravee
        for q in ((8, 6), (8, 7), (8, 8), (9, 5), (9, 9), (10, 5), (10, 7), (10, 9), (11, 6), (11, 7), (12, 9), (12, 10)): t.h[q] = .68; t.tone[q] = -.35
    return restore_brick_rim(t, ref)


def cracked(v=0):
    t = bricks(0); ref = copy(t)
    path = [[(2, 9), (3, 8), (4, 8), (5, 8), (6, 7), (7, 7), (8, 6), (9, 6), (10, 7), (11, 7), (12, 8), (13, 8), (9, 5), (10, 4)],
            [(2, 5), (3, 6), (4, 6), (5, 7), (6, 8), (7, 8), (8, 9), (9, 9), (10, 10), (11, 10), (12, 10), (8, 10), (7, 11), (7, 12)]][v]
    for q in path: t.h[q] = -.1; t.tone[q] = -.9
    for q in [[(8, 7), (9, 7), (9, 8), (8, 8), (11, 6)], [(9, 8), (10, 8), (10, 9), (11, 9), (6, 9)]][v]: t.h[q] = .25; t.tone[q] = -.35
    return restore_brick_rim(t, ref, margin=2)


def rooted(v=0):
    """Coraux fins qui ont pousse sur le mur, puis blanchi."""
    t = bricks(0); ref = copy(t)
    paths = [[(13, 6), (12, 6), (11, 6), (10, 7), (9, 7), (8, 7), (7, 8), (6, 8), (5, 8), (4, 8), (3, 9), (10, 5), (9, 4), (8, 4), (7, 5), (6, 5), (7, 9), (6, 10), (5, 11), (4, 11)],
             [(13, 9), (12, 9), (11, 8), (10, 8), (9, 8), (8, 7), (7, 7), (6, 6), (5, 6), (4, 5), (9, 10), (8, 11), (7, 11), (6, 12), (6, 4), (5, 3), (10, 6), (9, 5)]][v]
    for q in paths: t.h[q] = 2; t.tone[q] = .9
    for q in (paths[10], paths[15], paths[-1]): t.mat[q] = "glow"; t.fix[q] = 2
    return restore_brick_rim(t, ref, margin=2)


def mossy(v=0):
    """Mousse doree en touffes accrochees aux joints, jamais en bande : un bloc isole dans un mur ne fait pas un trait."""
    t = bricks(0); r = rng(41 + v)
    clumps = [((0, [0, 1, 2, 2, 5, 3, 6, 3, 4, 1, 2, 1, 0, 0, 0, 0]), (5, [0, 0, 0, 0, 0, 0, 0, 1, 1, 3, 2, 5, 2, 3, 1, 0])),
              ((5, [0, 1, 3, 2, 5, 3, 6, 2, 3, 3, 1, 1, 0, 0, 0, 0]), (0, [0, 0, 0, 0, 0, 0, 0, 0, 1, 3, 1, 4, 2, 2, 0, 0]))][v]
    for y0, drop in clumps:
        for x, n in enumerate(drop):
            for k in range(n):
                y = y0 + k; t.mat[y, x] = G; t.fix[y, x] = -1
                t.h[y, x] = 1.5 - .08 * k; t.tone[y, x] = r.choice([-.4, .2, .7]) - (1.1 if k == n - 1 else 0) + (.4 if k == 0 else 0)
    return t


def panel(v=0):
    """Fond des niches : ecailles de faience bleu de mer, continues d'un bloc a l'autre."""
    t = tex(SEA); t.h[:] = 1
    art = ("hhmmmmdkhhmmmmdk", "hmmmmddkhmmmmddk", "kmmmddkkkmmmddkk", "kkdddkhhkkdddkhh")       # une rangee ; la suivante est decalee de 4
    for y in range(16):
        row = art[y % 4]; off = 4 * ((y // 4) % 2)
        for x in range(16):
            c = row[(x + off) % 16]; t.tone[y, x] = {"h": 1.5, "m": .45, "d": -.4, "k": -1.7}[c]
            if c != "k": t.tone[y, x] += (.0, .3, -.25, .15)[(y // 4 * 3 + (x + off) // 8) % 4]
    ref = copy(t)
    if v == 1:
        t.tone[4:7, 5:11] = -1.9
    return restore_brick_rim(t, ref, margin=2)


# ---------------------------------------------------------------- pierre claire
def smooth(v=0):
    t = tex(PALE); t.h[:] = 1; t.h[EDGE >= 2] = 1.2; t.h[15, :] = .45; t.h[:, 15] = .6; t.tone[EDGE >= 1] = -.25
    ref = copy(t); r = rng(80 + v); grain(t, r, INNER, 9, .3)
    if v == 1:
        for q in ((5, 4), (6, 4), (6, 5), (10, 10), (11, 10)): t.h[q] = .66
    return restore_brick_rim(t, ref, margin=2)


def paving(v=0):
    """Grande dalle polie, joint fin, filet grave aux coins."""
    t = tex(PALE, wrap=False); t.h[:] = 1; t.tone[:] = -.7 - .035 * (Y - 7)
    t.h[EDGE == 0] = .62
    for a, b in ((2, 2), (2, 13), (13, 2), (13, 13)):
        sy, sx = (1 if a < 8 else -1), (1 if b < 8 else -1)
        for q in ((a, b), (a, b + sx), (a, b + 2 * sx), (a + sy, b), (a + 2 * sy, b)): t.h[q] = .75; t.tone[q] = -1.05
    r = rng(230 + v); grain(t, r, INNER, 14, .3)
    if v == 1:
        for q in ((5, 9), (6, 9), (6, 10), (7, 10), (8, 11), (9, 11)): t.h[q] = .5; t.tone[q] = -1.3
    if v == 2:      # empreinte d'un coquillage
        for q in ((7, 6), (6, 7), (6, 8), (7, 9), (8, 7), (8, 8), (9, 7), (9, 8)): t.h[q] = .7; t.tone[q] = -1.2
    return t


def tiles(v=0):
    """Carrelage : quatre dalles autour d'un cabochon de faience partage entre quatre blocs."""
    t = tex(FLOOR); block(t, 0, 0, 15, 15); t.tone[:] = 0
    c = np.minimum(X, 15 - X) + np.minimum(Y, 15 - Y)
    t.h[c <= 3] = 1; t.h[c == 4] = .1; t.mat[c <= 3] = V; t.tone[c <= 3] = -.6
    t.h[15, 4:12] = 0; t.h[4:12, 15] = 0
    ref = copy(t); r = rng(200 + v); body = INNER & (c > 4); t.tone[body] += [0, -.25, .2][v]; grain(t, r, body, 13, .34)
    if v == 2:
        for q in ((5, 5), (6, 6), (7, 6), (8, 7), (9, 8), (10, 8), (8, 5)): t.h[q] = .5; t.tone[q] = -.5
    return restore_brick_rim(t, ref, margin=2)


def ceiling(v=0):
    """Caisson de faience dans un cadre de pierre : le plafond se lit clair malgre le fond sombre."""
    t = tex(WALL, wrap=False); t.h[:] = 1.5; t.tone[:] = -1.1; t.h[EDGE == 2] = .8; t.tone[EDGE == 2] = -2.4
    im = t.image({"stone": 5})
    u = tex(SEA, wrap=False); u.h[:] = .8; u.tone[:] = -.4; m = np.hypot(X - 7.5, Y - 7.5)
    if v == 0:      # etoile de mer
        a = (np.degrees(np.arctan2(Y - 7.5, X - 7.5)) + 90) % 72; a = np.minimum(a, 72 - a)
        s = m < 5.2 - a * .11; u.h[s] = 1.4; u.tone[s] = 1.6 - .16 * m[s]
        u.h[m < 1] = 1.7; u.mat[m < 1] = V; u.tone[m < 1] = 1
    else:
        for y, x in ((7, 7), (8, 8), (7, 8), (8, 7)): u.h[y, x] = 1.3; u.tone[y, x] = .8
    grain(u, rng(260 + v), EDGE > 2, 8, .3)
    a, b = np.array(im), np.array(u.image({"stone": 3.4, "vein": 4})); a[EDGE > 2] = b[EDGE > 2]
    return Image.fromarray(a)


# ---------------------------------------------------------------- piliers
SHAFT = [3.0, 5.4, 6.1, 5.4, 4.0, 2.4, 4.7, 6.0, 6.3, 5.6, 4.1, 2.3, 4.5, 5.7, 5.1, 2.7]


def pillar(v=0):
    t = tex(WALL); t.h[:] = 1; t.tone[:] = np.array(SHAFT) - 4.6; r = rng(120 + v)
    for _ in range(5 + 2 * v):
        x, y, n = int(r.choice([2, 3, 7, 8, 9, 13])), int(r.integers(16)), int(r.integers(2, 6))
        for i in range(n): t.tone[(y + i) % 16, x] -= .5
    if v == 1:
        for q in ((5, 8), (6, 8), (6, 9), (7, 9), (8, 9), (8, 10)): t.tone[q] -= 1.4
        for q in ((4, 8), (5, 9)): t.tone[q] += .6
    return t


def mouldings(rows, th=WALL):
    t = tex(th)
    for y, (h, tone, mat) in enumerate(rows): t.h[y] = h; t.tone[y] = tone; t.mat[y] = mat
    return t


def capital():
    """Chapiteau : deux coquilles dressees par face, bague de bronze dessous, tablette claire dessus."""
    t = mouldings([(1.4, 2.2, S), (1.4, 1.7, S), (1.1, .8, S), (.3, -2.2, S)] + [(.3, -2.2, S)] * 8 + [(.4, -1.8, S), (1.3, .7, V), (1.3, -.2, V), (.5, -1.8, V)])
    for x0 in (0, 8):
        for y in range(4, 12):
            for x in range(8):
                u, w = x - 3.5, 12.2 - y; d = np.hypot(u, w); a = np.degrees(np.arctan2(u, w))
                if d < 7.6 and abs(a) < 42 + (4 if y < 8 else 0):
                    rib = int((a + 48) // 13.8) % 2
                    t.h[y, x0 + x] = 1.5 if rib == 0 else .9; t.tone[y, x0 + x] = (1.5 if rib == 0 else -.35) - .09 * (y - 4)
    return t


def base():
    t = mouldings([(.6, -.9, S), (1.2, 1.3, S), (1.3, .8, S), (1.1, -.3, S), (.3, -2.0, S), (.4, -1.5, S), (1.1, .4, V), (1.1, -.5, V), (.4, -1.6, S), (1.5, 1.5, S), (1.5, .8, S), (1.1, -.6, S),
                   (1.2, 1.1, S), (1.2, .4, S), (1.2, .1, S), (1.1, -.8, S)])
    grain(t, rng(150), (t.h > .7) & (t.mat == S), 9, .35)
    for q in ((13, 4), (13, 5), (14, 5), (9, 11), (10, 11)): t.h[q] = .7; t.tone[q] -= .8
    return t


def pillar_top():
    t = tex(WALL, wrap=False); m = np.hypot(X - 7.5, Y - 7.5)
    t.h[:] = 1; t.h[EDGE == 0] = .7; t.h[m <= 6.6] = .5; t.h[m <= 5.6] = 1.2; t.h[(m <= 3.4) & (m > 2.4)] = .6; t.tone[:] = .3
    grain(t, rng(160), t.h == 1, 6, .35)
    return t


# ---------------------------------------------------------------- ornements
def frieze(th=WALL):
    """Frise de vagues : elle court d'un bloc a l'autre entre deux moulures. Fond de faience."""
    t = mouldings([(1.4, 1.6, S), (1.4, .7, S), (.5, -1.6, S)] + [(.4, 0, S)] * 9 + [(.5, -1.5, S), (1.4, 1.3, S), (1.4, .5, S), (1.2, -.6, S)])
    im = np.array(t.image({"stone": 5}))
    u = tex(SEA); u.h[:] = .5; u.tone[:] = -.2
    art = ["................", "....oooo....oooo"[4:] + "oooo", "", "", "", "", "", "", ""]
    art = ["..oooo....oooo..", ".oo..oo..oo..oo.", "oo....o.oo....o.", "o..oo.o.o..oo.o.", "o.o...o.o.o...o.", "o.oo.oo.o.oo.oo.", "oo.ooo..oo.ooo..", ".oo......oo.....", "ooooooooooooooo" + "o"]
    for y, row in enumerate(art):
        for x, c in enumerate(row):
            if c == "o": u.h[3 + y, x] = 1.3
    img = np.array(u.image({"stone": 3})); wave = u.h > 1
    light = tex(PALE); light.h[:] = u.h; light.tone[:] = -.8 - .08 * (Y - 3); pale = np.array(light.image({"stone": 5}))
    band = (Y >= 3) & (Y < 12); im[band] = img[band]; im[band & wave] = pale[band & wave]
    return Image.fromarray(im)


SHELL = ("....HH.HH...", "..HhoHhoHh..", ".Hh.oHho.hd.", "HhoHhHhhohHd", "HhoHhHhhohod", "HohoHhhohohd", ".HohHhhohod.", ".dhoHhhohd..", "..dhohhod...", "...dhhod....", "..HHhhhdd...", "..dddddd....")


def shell(t, y0=2, x0=2):
    """Coquille saint-jacques dessinee au pixel : H arete claire, h cote, o creux, d ombre."""
    for y, row in enumerate(SHELL):
        for x, c in enumerate(row):
            if c != ".":
                q = (y0 + y, x0 + x); t.mat[q] = V; t.h[q] = 1.2; t.fix[q] = {"H": 6, "h": 5, "o": 3, "d": 2}[c]
    return t


def medallion():
    t = tex(SEA, wrap=False); t.h[:] = .6; t.tone[:] = -.7
    t = shell(t)
    ref = np.array(t.image({"stone": 3, "vein": 4}))
    f = tex(WALL, wrap=False); f.h[:] = 1.4; f.tone[:] = .3; f.h[EDGE == 1] = .8; f.tone[EDGE == 1] = -1.4
    a = np.array(f.image({"stone": 5})); a[EDGE > 1] = ref[EDGE > 1]
    return Image.fromarray(a)


def patina(t, r, n):
    """Vert-de-gris dans les creux et sous les aretes, jamais en poudre : taches de 2 a 5 pixels."""
    for _ in range(n):
        y, x = int(r.integers(2, 14)), int(r.integers(2, 14))
        for dy, dx in [(0, 0), (1, 0), (0, 1), (2, 0), (1, 1)][:int(r.integers(2, 6))]:
            q = (min(13, y + dy), min(13, x + dx))
            if t.h[q] < 1.35: t.mat[q] = G; t.tone[q] = r.choice([-.6, 0, .5])
    return t


def bronze(v=0):
    """Tole martelee : grandes plaques a joint fin, rivets aux coins."""
    t = tex(METAL); t.mat[:] = V; t.h[:] = 1; t.tone[:] = -.45 - .03 * (Y - 7); t.h[15, :] = .5; t.h[:, 15] = .6
    for q in ((1, 1), (1, 13), (13, 1), (13, 13)): t.h[q] = 1.7; t.tone[q] = 1
    ref = copy(t); r = rng(340 + v); grain(t, r, INNER, 14, .45); patina(t, r, 2 + 3 * v)
    return restore_brick_rim(t, ref, margin=2)


def machine(light=False):
    """Bronze des mecanismes, presque uni : le relief vient du modele. ``light`` : aretes et cercles polis."""
    t = tex(METAL); t.mat[:] = V; t.h[:] = 1; t.tone[:] = (1.25 if light else -.15) + .18 * np.sin(2 * np.pi * (Y + 2) / 16)
    r = rng(351)
    for y, x, n in ((2, 3, 3), (6, 10, 4), (10, 2, 2), (13, 8, 4)): t.tone[y, x:x + n] += .55
    if not light:
        for y, x in ((4, 13), (12, 4)):
            for dy, dx in ((0, 0), (1, 0), (1, 1)): t.mat[y + dy, x + dx] = G; t.tone[y + dy, x + dx] = r.choice([-1, -.6])
    return t


def trim(v=0):
    """Bande de bronze : vague torsadee entre deux baguettes, sans raccord."""
    t = mouldings([(1.3, 1.0, V), (1.3, .1, V), (.5, -1.7, V), (1, -.4, V)] + [(.7, -1.5, V)] * 8 + [(1, -.3, V), (.5, -1.7, V), (1.3, .7, V), (1.3, -.6, V)], METAL)
    for x in range(16):
        for k, s in ((0, 1), (8, -1)):
            c = 7.5 + 2.6 * np.sin((x + k) / 16 * 2 * np.pi)
            for y in range(4, 12):
                if abs(y - c) < 1.35: t.h[y, x] = 1.5; t.tone[y, x] = (.9 if y < c else -.1)
    for y in (7, 8):
        for x in (0, 7, 8, 15): t.h[y, x] = 1.9; t.tone[y, x] = 1.2
    ref = copy(t); patina(t, rng(300 + v), 2 + 3 * v)
    return restore_brick_rim(t, ref, margin=2)


def flip(t):
    u = tex(METAL)
    for a, b in zip((u.h, u.tone, u.mat, u.fix), (t.h, t.tone, t.mat, t.fix)): a[:] = b.T
    return u


def trim_top():
    t = tex(METAL, wrap=False); t.mat[:] = V; t.h[:] = 1.2; t.h[EDGE == 2] = .6; t.tone[EDGE == 2] = -.9; t.h[EDGE > 2] = 1; t.tone[EDGE > 2] = -.4
    return patina(t, rng(320), 3)


def sluice(part):
    """Vantail d'ecluse : planches de bronze verticales, barre rivetee en haut et en bas de chaque bloc ; ``part`` 1 porte la coquille."""
    t = tex(METAL); t.mat[:] = V; t.h[:] = 1; t.tone[:] = np.array([-.2, .3, .1, -.3, -.2, .3, .1, -.3] * 2) - .5
    for x in (3, 7, 11, 15): t.h[:, x] = .3; t.tone[:, x] = -1.4
    for y0 in (0, 13):
        t.h[y0:y0 + 3, :] = 1.5; t.tone[y0:y0 + 3, :] = np.array([[.7], [-.1], [-.8]])
        for x in (1, 5, 9, 13): t.h[y0 + 1, x] = 2; t.tone[y0 + 1, x] = 1.2
    ref = copy(t)
    if part: shell(t)
    patina(t, rng(400 + part), 4)
    return restore_brick_rim(t, ref, margin=2)


def grille():
    """Barreaux ronds et traverses, comme une herse : du vide entre eux."""
    t = tex(METAL); t.mat[:] = V; out = np.zeros((16, 16), bool)
    for x0 in (1, 6, 11): out[:, x0:x0 + 2] = True; t.tone[:, x0] = .8; t.tone[:, x0 + 1] = -.9
    for y0 in (3, 11): out[y0:y0 + 2, :] = True; t.tone[y0, :] = 1.1; t.tone[y0 + 1, :] = -.7
    for y0 in (3, 11):
        for x0 in (1, 6, 11): t.tone[y0, x0] = 1.9; t.tone[y0, x0 + 1] = .7
    t.h[:] = 1; r = rng(500)
    for _ in range(7):
        y, x = int(r.integers(16)), int(r.integers(16)); t.mat[y, x] = G; t.mat[(y + 1) % 16, x] = G
    im = np.array(t.image({"vein": 3.6})); im[~out] = 0
    return Image.fromarray(im)


def lamp():
    """Une grosse perle dans un chaton de bronze ; meme dessin dans tous les sens."""
    t = tex(METAL, wrap=False); t.mat[:] = V; t.h[:] = 1.4; t.tone[:] = 0; t.h[EDGE == 1] = 1; t.tone[EDGE == 1] = -1
    m = np.hypot(X - 7.5, Y - 7.5); hole = EDGE >= 2; t.h[hole] = .3; t.tone[hole] = -2
    ball = m < 5.9; t.mat[ball] = "glow"; t.h[ball] = 1
    k = np.hypot(X - 5.8, Y - 5.8); t.fix[ball] = np.where(k < 2.6, 4, np.where(k < 5.2, 3, np.where(k < 7.4, 2, 1)))[ball]
    for s in (1, 2, 13, 14):
        t.mat[s, 7:9] = V; t.mat[7:9, s] = V; t.fix[s, 7:9] = -1; t.fix[7:9, s] = -1; t.h[s, 7:9] = 1.6; t.h[7:9, s] = 1.6; t.tone[s, 7:9] = 1; t.tone[7:9, s] = 1
    return t


def glass(v=0):
    """Verre d'eau : resille de bronze en ecailles, continue."""
    out = np.zeros((16, 16, 4), np.uint8); out[...] = (150, 214, 214, 44)
    lead = np.zeros((16, 16), bool)
    for cx, cy in ((7.5, -.5), (-.5, 7.5), (15.5, 7.5), (7.5, 15.5)):
        d = np.hypot(X - cx, Y - cy); lead |= (np.abs(d - 8) < .55) & (Y >= cy)
    out[lead] = (150, 112, 62, 240); out[lead & (X < 8)] = (190, 148, 88, 240)
    for k in range((4, 0)[v]): out[10 - k, 5 + k] = (255, 255, 255, 150)
    return Image.fromarray(out)


def giant_shell():
    """Nacre rosee, stries de croissance en travers : les cotes sont dans le modele."""
    t = tex(dict(WALL, stone=ramp("4a2f3c", "6f4a55", "966a6f", "b98b88", "d3aca3", "e6cabd", "f3e1d3", "fcf3ea", "ffffff")))
    t.h[:] = 1; t.tone[:] = .35
    for y, v in ((2, -.9), (3, -.3), (7, -.7), (8, -.2), (12, -1), (13, -.3)): t.tone[y] = v
    grain(t, rng(600), t.h == 1, 0)
    return t


def pearl():
    t = tex(SEA, wrap=False); m = np.hypot(X - 5, Y - 5); out = np.zeros((16, 16, 4), np.uint8); out[..., 3] = 255
    cols = ramp("ffffff", "f7f2ff", "e4ecff", "d6e6f2", "d9d3f0", "c4b6e2", "a994c8")
    for y in range(16):
        for x in range(16): out[y, x, :3] = cols[min(6, int(m[y, x] // 2.1))]
    return Image.fromarray(out)


def enamel(lit):
    """Coeur des cloches, du gong et des vannes : ambre poli, ou eteint."""
    t = tex(METAL, wrap=False); t.mat[:] = "glow"; t.h[:] = 1; m = np.hypot(X - 5, Y - 5)
    if not lit: t.mat[:] = V
    for y in range(16):
        for x in range(16): t.fix[y, x] = (4 if m[y, x] < 3 else 3 if m[y, x] < 7 else 2 if m[y, x] < 12 else 1) - (0 if lit else 1)
    return t


def build():
    st = {"stone": 5.0}
    T = {f"reef_dungeon_bricks{'_%d' % v if v else ''}": bricks(v).image(st) for v in range(4)}
    n = lambda s, v: s + (f"_{v}" if v else "")
    for v in range(2):
        T[n("cracked_reef_dungeon_bricks", v)] = cracked(v).image(st)
        T[n("rooted_reef_dungeon_bricks", v)] = rooted(v).image(st)
        T[n("mossy_reef_dungeon_bricks", v)] = mossy(v).image(st)
        T[n("smooth_reef_dungeon_stone", v)] = smooth(v).image({"stone": 4.9})
        T[n("reef_dungeon_pillar", v)] = pillar(v).image({"stone": 4.9})
        T[n("reef_panel", v)] = panel(v).image({"stone": 3.6})
        T[n("reef_ceiling", v)] = ceiling(v)
        T[n("reef_bronze", v)] = bronze(v).image({"vein": 3.7})
        T[n("reef_bronze_trim", v)] = trim(v).image({"vein": 3.8})
        T[n("reef_bronze_trim_vertical", v)] = flip(trim(v)).image({"vein": 3.8})
        T[n("reef_sluice", v)] = sluice(v).image({"vein": 3.6})
        T[n("reef_glass", v)] = glass(v)
    for v in range(3):
        T[n("reef_dungeon_paving", v)] = paving(v).image({"stone": 5.0})
        T[n("reef_dungeon_tiles", v)] = tiles(v).image({"stone": 4.8, "vein": 2.4})
    return T | {"reef_machine_bronze": machine().image({"vein": 3.7}), "reef_machine_trim": machine(True).image({"vein": 4}), "chiseled_reef_dungeon_bricks": frieze(), "reef_pillar_capital": capital().image(st), "reef_pillar_base": base().image(st),
                "reef_pillar_top": pillar_top().image(st), "reef_medallion": medallion(), "reef_bronze_trim_top": trim_top().image({"vein": 3.7}), "reef_grille": grille(),
                "giant_shell": giant_shell().image({"stone": 5}), "reef_pearl": pearl(), "tide_bell_glow": enamel(True).image(), "tide_bell_dim": enamel(False).image(),
                "reef_dungeon_lamp": lamp().image({"vein": 3.8})}


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    T = build()
    for name, im in T.items(): im.save(OUT / f"{name}.png")
    print(len(T), "textures")
