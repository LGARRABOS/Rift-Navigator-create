"""Baleine des nues, version mascotte (27 décembre 2026).

    python3 whale.py [dossier]      (par défaut ../ : blockbench/creatures/)

Mêmes noms d'os que l'ancienne (body, isle, head, jaw, fin_*, fin_*_tip, tail, tail_mid, fluke) : l'animation du jeu
(CreatureAnimations.whale) marche sans changement. Modèle écrit directement en pixels (16 = 1 bloc), sans Model.scale.
Le décor de la peau est une fonction de la position (skin), donc continu d'un cube à l'autre.
"""
import math, os, sys
from bbent import *

BACK3 = (84, 88, 178); BACK2 = (104, 112, 202); BACK1 = (128, 142, 222); FLANK = (156, 176, 240); RIM = (192, 210, 252)
BELLY = (242, 240, 254); BELLYD = (208, 204, 238); BELLYDD = (178, 174, 220)
INK = (30, 26, 66); CYAN = (130, 238, 255); STAR = (214, 250, 255)
RIFT = (206, 92, 255); RIFTD = (142, 60, 226); RIFTL = (246, 196, 255); WHITE = (255, 255, 255)
CRY = (178, 112, 240); CRYD = (134, 74, 208); CRYL = (228, 190, 255)
GRASS = (52, 150, 128); GRASSL = (92, 200, 160); GRASSD = (36, 108, 98)
DIRT = (92, 62, 104); DIRTD = (68, 46, 82); DIRTL = (120, 84, 130)
LOG = (84, 58, 104); LOGD = (62, 42, 80); LEAF = (206, 112, 220); LEAFL = (240, 164, 242); LEAFD = (156, 78, 184)
GOLD = (252, 200, 92); GOLDL = (255, 240, 176); GOLDD = (176, 116, 52)


def h3(x, y, z, s=0):
    n = (int(x) * 374761393 + int(y) * 668265263 + int(z) * 2147483647 + s * 1274126177) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535


def noise(x, y, z, k, s=0):
    x, y, z = x / k, y / k, z / k
    X, Y, Z = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = (v * v * (3 - 2 * v) for v in (x - X, y - Y, z - Z))
    r = 0
    for i in (0, 1):
        for j in (0, 1):
            for l in (0, 1):
                r += h3(X + i, Y + j, Z + l, s) * (fx if i else 1 - fx) * (fy if j else 1 - fy) * (fz if l else 1 - fz)
    return r


def smooth(a, b, t):
    t = max(0, min(1, (t - a) / (b - a)))
    return t * t * (3 - 2 * t)


# ------------------------------------------------------------------ peau
def belly_y(z):
    if z < 24:
        return 22 - 3 * smooth(-21, 6, z)
    return 19 + (z - 24) * 0.14


def top_y(z):
    return 46 if z < 22 else 46 - (z - 22) * 0.2


# étoiles des flancs : lignes de points lumineux (z, y, taille)
DOTS = [(-12, 31, 2), (-4, 28, 3), (5, 27, 3), (14, 27, 3), (23, 28, 2), (31, 29, 2), (38, 30, 2), (45, 31, 1), (51, 31, 1)]


def skin(x, y, z, f):
    b = belly_y(z)
    wob = (noise(x, y, z, 7, 1) - 0.5) * 3 if z > -21 else 0
    if f == "down" or y < b + wob:
        if f == "down" and y > b + 4:
            return BACK1
        # sillons du ventre
        if f == "down" or f == "north":
            groove = int(abs(x)) % 5 == 3 and z < 26
        else:
            groove = int(y) % 4 == 1 and z < 20 and y < b - 2
        if groove:
            return BELLYD
        if f not in ("down", "north") and y > b + wob - 1 and z > -21:
            return BELLYD
        return BELLY if noise(x, y, z, 5, 4) < 0.7 else mix(BELLY, BELLYD, 0.35)
    if f in ("east", "west"):
        for dz, dy, s in DOTS:
            if dz <= z < dz + s and dy <= y < dy + s:
                corner = s == 3 and int(z - dz) != 1 and int(y - dy) != 1
                if not corner:
                    return (STAR if s == 3 and int(z - dz) == 1 and int(y - dy) == 1 else CYAN), True
    t = (y - b) / max(6, top_y(z) - b)
    if f == "up":
        t = max(t, 0.62 + 0.2 * (1 - min(1, abs(x) / 18)))
    t += (noise(x, y, z, 6, 2) - 0.5) * 0.42 + (h3(math.floor(x), math.floor(y), math.floor(z), 3) - 0.5) * 0.05
    if f in ("up", "east", "west") and h3(math.floor(x / 1), math.floor(y), math.floor(z), 9) > 0.988 and t > 0.55 and z > -30:
        return STAR, True
    if t < 0.14:
        return RIM
    if t < 0.42:
        return FLANK
    if t < 0.68:
        return BACK1
    if t < 0.95:
        return BACK2
    return BACK3


LINE = (70, 72, 150)      # bouche : bleu foncé, pas noir


def section_skin(mouth, line_end=-26, hi=46):
    """Peau d'une tête : mouth(z) = hauteur de la bouche, gorge claire dessous. Se fond dans la peau du corps vers l'arrière."""
    def s(x, y, z, f):
        k = smooth(line_end, -16, z)
        m = mouth(z) if z < line_end else mouth(line_end) * (1 - k) + (belly_y(z) + (noise(x, y, z, 7, 1) - 0.5) * 3) * k
        if f == "down" and y < m + 3:
            return BELLYD if int(abs(x)) % 5 == 3 else BELLY
        if y < m:
            return BELLYD if f in ("east", "west") and int(y) % 4 == 1 and y < m - 2 else BELLY
        if z < line_end and y < m + 1 and f != "up":
            return LINE
        t = (y - m) / max(6, hi - m)
        if f == "up":
            t = max(t, 0.62 + 0.2 * (1 - min(1, abs(x) / 18)))
        t += (noise(x, y, z, 6, 2) - 0.5) * 0.42
        return RIM if t < 0.12 else FLANK if t < 0.4 else BACK1 if t < 0.68 else BACK2 if t < 0.95 else BACK3
    return s


def side_eye(head, base, x, y, z, w=5, h=5):
    """Oeil rond à fleur de peau : sombre, un reflet vers l'avant et le haut, un fin pli clair dessous. base : peau autour."""
    def eye(px, py, pz, f):
        a, b = math.floor(pz - z), math.floor(y + h - py)      # colonne depuis l'avant, ligne depuis le haut
        if f in ("east", "west") and 0 <= a < w and 0 <= b < h and not (a in (0, w - 1) and b in (0, h - 1)):
            return WHITE if a in (1, 2) and b in (1, 2) and a + b < 4 else INK
        if f in ("east", "west") and b == h and 0 < a < w - 1:
            return RIM
        return base(px, py, pz, f)
    for s in (1, -1):
        head.cube((x - 0.95 if s > 0 else -x - 0.05, y - 1, z), (1, h + 1, w), BACK1, name="eye", skin=eye)


def beluga_head(head):
    """Tête de béluga (choix de Luc) : ronde et courte, front en melon, petit museau, oeil rond tout simple."""
    mouth = lambda z: 21 if z < -37 else 21 + round((z + 37) * 0.4)      # léger sourire
    K = dict(skin=section_skin(mouth, -30))
    head.cube((-20, 16, -34), (40, 24, 19), FLANK, name="head_wide", **K)
    head.cube((-17, 14, -36), (34, 31, 21), FLANK, name="head_tall", **K)
    head.cube((-17, 17, -41), (34, 21, 20), FLANK, name="head_mid", **K)
    head.cube((-13, 16, -43), (26, 26, 20), FLANK, name="melon", **K)
    head.cube((-10, 24, -46), (20, 14, 10), FLANK, name="melon_front", **K)
    head.cube((-3, 44, -28), (6, 2, 6), BACK3, name="blowhole", paint={"up": [(1, 1, 4, 4, INK)]}, var=0.03)
    head.cube((-9, 21, -50), (18, 3, 12), FLANK, name="snout", **K)
    side_eye(head, K["skin"], 20, 28, -32)
    jaw = head.bone("jaw", (0, 18, -24))
    J = dict(skin=lambda x, y, z, f: BELLYD if f == "up" else BELLY)
    jaw.cube((-10, 17, -49), (20, 4, 14), BELLY, name="jaw", **J)


def fin_skin(x, y, z, f):
    if f == "down":
        return BELLY if noise(x, y, z, 5, 6) < 0.6 else mix(BELLY, BELLYD, 0.5)
    t = noise(x, 0, z, 6, 7) * 0.5 + abs(x) / 90
    return BACK1 if t < 0.42 else BACK2 if t < 0.72 else BACK3


def edged(glow_face, y0, base=fin_skin):
    """Bord lumineux d'une nageoire : le haut de la face donnée, au-dessus de y0."""
    def s(x, y, z, f):
        if f == glow_face:
            return ((CYAN, True) if y > y0 else BACK3)
        return base(x, y, z, f)
    return s


# ------------------------------------------------------------------ îlot
def soil(x, y, z, f):
    n = noise(x, y, z, 4, 11)
    if f == "up":
        return GRASSL if n > 0.66 else GRASS if n > 0.36 else GRASSD
    top = 51 if y > 48.5 else 48
    if y > top - 1.2 - 1.8 * h3(math.floor(x), 0, math.floor(z), 12):
        return GRASS if n > 0.4 else GRASSD
    return DIRTL if n > 0.72 else DIRT if n > 0.38 else DIRTD


def leaf(x, y, z, f):
    n = noise(x, y, z, 2.5, 13) + (0.14 if f == "up" else -0.16 if f == "down" else 0)
    return LEAFL if n > 0.66 else LEAF if n > 0.38 else LEAFD


def log(x, y, z, f):
    return LOGD if h3(math.floor(x), 0, math.floor(z), 14) > 0.55 else LOG


def crystal(y0, h):
    def s(x, y, z, f):
        t = (y - y0) / h
        e = (math.floor(x) + math.floor(z)) % 2
        return (CRYL if t > 0.8 + 0.06 * e else CRY if t > 0.42 + 0.12 * e else CRYD), True
    return s


def shard(bone, x, y, z, w, h, rot, name="crystal"):
    """Cristal de faille : fût et pointe plus fine, incliné."""
    b = bone.bone(name, (x, y, z), rot)
    b.cube((x - w / 2, y - 2, z - w / 2), (w, h, w), LEAF, name=name, skin=crystal(y - 2, h + 2))
    if w > 2:
        b.cube((x - w / 2 + 1, y - 2 + h, z - w / 2 + 1), (w - 2, 2, w - 2), LEAF, name=name + "_point", skin=crystal(y - 2, h + 2))
    return b


def sky_whale():
    m = Model("sky_whale")
    K = dict(skin=skin)
    body = m.bone("body", (0, 28, 0))
    # tronc : trois boîtes croisées, coins arrondis
    body.cube((-19, 15, -17), (38, 25, 37), FLANK, name="torso_wide", **K)
    body.cube((-16, 12, -16), (32, 33, 34), FLANK, name="torso_tall", **K)
    body.cube((-13, 11, -14), (26, 35, 28), FLANK, name="torso_core", **K)

    beluga_head(body.bone("head", (0, 28, -16)))

    # nageoires en ailes
    for side, s in (("left", 1), ("right", -1)):
        def bx(a, w):
            return a if s > 0 else -a - w
        fin = body.bone("fin_" + side, (18 * s, 19, -7), (0, -16 * s, -12 * s))
        fin.cube((bx(17, 13), 17, -14), (13, 4, 16), BACK1, name="fin_root", skin=fin_skin)
        fin.cube((bx(30, 11), 17.5, -12), (11, 3, 14), BACK1, name="fin", skin=edged("south", 19))
        tip = fin.bone(f"fin_{side}_tip", (41 * s, 19, -5), (0, -12 * s, 9 * s))
        tip.cube((bx(41, 10), 18, -10), (10, 2, 11), BACK2, name="fin_tip", skin=edged("south", 19))
        tip.cube((bx(51, 7), 18, -7), (7, 2, 7), BACK3, name="fin_end", skin=edged("east" if s > 0 else "west", 19))

    # queue
    tail = body.bone("tail", (0, 30, 18), (-5, 0, 0))
    tail.cube((-15, 17, 17), (30, 23, 21), FLANK, name="tail_wide", **K)
    tail.cube((-12, 15, 16), (24, 28, 21), FLANK, name="tail_tall", **K)
    tm = tail.bone("tail_mid", (0, 30, 37), (-9, 0, 0))
    tm.cube((-10, 21, 36), (20, 16, 17), FLANK, name="tail_mid_wide", **K)
    tm.cube((-7, 19, 36), (14, 20, 16), FLANK, name="tail_mid_tall", **K)
    fl = tm.bone("fluke", (0, 30, 52), (-10, 0, 0))
    fl.cube((-6, 25, 51), (12, 9, 12), FLANK, name="peduncle", **K)
    for side, s in (("left", 1), ("right", -1)):
        def bx(a, w):
            return a if s > 0 else -a - w
        w = fl.bone("fluke_" + side, (2 * s, 30, 60), (0, -20 * s, 10 * s))
        w.cube((bx(1, 13), 28, 56), (13, 4, 14), BACK1, name="fluke_root", skin=fin_skin)
        w.cube((bx(14, 10), 28.5, 58), (10, 3, 13), BACK2, name="fluke", skin=edged("south", 30))
        w.cube((bx(24, 7), 29, 62), (7, 2, 10), BACK3, name="fluke_tip", skin=edged("south", 30))

    # îlot de The Rift sur le dos
    isle = body.bone("isle", (0, 45, 0))
    S = dict(skin=soil)
    isle.cube((-14, 44, -11), (28, 4, 24), DIRT, name="isle_wide", **S)
    isle.cube((-11, 44, -13), (22, 4, 28), DIRT, name="isle_long", **S)
    isle.cube((-8, 48, -6), (15, 3, 15), DIRT, name="isle_mound", **S)
    # arbre de faille
    tree = isle.bone("tree", (0, 51, 3), (0, 0, 5))
    tree.cube((-2, 50, 1), (4, 14, 4), LOG, name="trunk", skin=log)
    tree.cube((2, 58, 2), (7, 2, 2), LOG, name="branch", skin=log)
    tree.cube((-11, 63, -8), (22, 7, 22), LEAF, name="leaves", skin=leaf)
    tree.cube((-8, 62, -11), (16, 7, 28), LEAF, name="leaves", skin=leaf)
    tree.cube((-14, 64, -5), (28, 5, 16), LEAF, name="leaves", skin=leaf)
    tree.cube((-7, 70, -5), (15, 4, 15), LEAF, name="leaves_top", skin=leaf)
    lan = tree.bone("lantern", (7, 58, 3))
    lan.cube((6.5, 56, 2.5), (1, 2, 1), GOLDD, name="lantern_chain", var=0)
    lan.cube((5, 51, 1), (4, 5, 4), GOLDL, name="lantern", glow=True, var=0.02,
             paint={f: [(0, 0, 4, 1, GOLDD), (0, 4, 4, 1, GOLDD), (0, 1, 1, 3, GOLD, True), (3, 1, 1, 3, GOLD, True)] for f in
                    ("north", "south", "east", "west")} | {"up": [(0, 0, 4, 4, GOLDD)], "down": [(0, 0, 4, 4, GOLDD)]})
    # cristaux, du plus grand au bord de l'îlot jusqu'à la queue
    shard(isle, -7, 48, -7, 4, 13, (-10, 0, 14))
    shard(isle, -10, 48, -3, 3, 8, (4, 0, 30))
    shard(isle, -3, 48, -10, 3, 7, (-26, 0, 2))
    shard(tail, 0, 43, 23, 4, 8, (28, 0, 0), "ridge")
    shard(tail, 0, 43, 31, 3, 6, (32, 0, 0), "ridge")
    shard(tm, 0, 39, 41, 2, 5, (36, 0, 0), "ridge")
    # touffes et mousse qui déborde
    for (x, z, h, c) in ((9, -8, 3, GRASSL), (10, 6, 2, GRASSL), (4, -11, 2, GRASSL), (-9, 9, 3, GRASSL), (3, 11, 2, GRASSL)):
        isle.cube((x, 48, z), (1, h, 1), c, name="tuft")
    for (x, z, c) in ((7, -10, GOLD), (-6, 12, GOLD), (9, 1, LEAFL)):
        isle.cube((x, 48, z), (1, 2, 1), GRASSD, name="stem")
        isle.cube((x - 1, 50, z - 1), (3, 1, 3), c, name="flower", paint={"up": [(1, 1, 1, 1, WHITE)]})
    for (x, z, w, d, h) in ((19, -8, 2, 3, 0), (14, -4, 1, 4, 7), (14, 4, 1, 3, 4), (-15, -7, 1, 3, 5), (-15, 3, 1, 5, 8)):
        if h:
            isle.cube((x, 48 - h, z), (w, h, d), GRASS, name="moss", skin=lambda x, y, z, f: GRASSL if noise(x, y, z, 3, 15) > 0.55 else GRASS)
    return m, "Baleine des nues", "Passive · volante · mascotte · 8 blocs de long, un îlot de The Rift sur le dos"


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
    m, t, s = sky_whale()
    m.save(out)
    print(len(m.cubes), "cubes,", len(m.bones), "os, texture", m.tw, "x", m.th)
