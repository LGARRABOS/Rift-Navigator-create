# Blocs du donjon des cristaux (nuit du 29 au 30 decembre 2026, premier jet fait sans attendre la validation de Luc, a reprendre avec lui).
# Pierre lilas taillee en facettes, argent rose, carrelage prune, cristaux de couleur. Motifs : prismes, losanges et couronne de la Reine.
# Meme methode que recifs.py : carte de hauteur eclairee d'en haut a gauche ; les variantes ont le meme pourtour.
# Lancer depuis la racine : python blockbench/dungeons/cristaux.py -> textures_cristaux, puis tools/make_crystal_dungeon.py
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from dungeon3 import Tex, block, grain, ramp, restore_brick_rim, rng  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
OUT = Path(__file__).resolve().parent / "textures_cristaux"
BLOCKS = ROOT / "src/main/resources/assets/therift/textures/block"
STONE = ramp("3a3052", "50446c", "6a5c88", "8778a4", "a294bd", "bbaed2", "d1c6e2", "e4dcf0", "f6f1fb")
PALE = ramp("5b4f78", "786a96", "978ab2", "b2a6ca", "c8bedc", "dad2e9", "e9e3f3", "f5f1fa", "ffffff")
PLUM = ramp("170f2b", "21173c", "2e2150", "3d2e66", "50407e", "675697", "8272b1", "a295cb", "c6bce4")
SILVER = ramp("4a2348", "6f3a68", "985a8a", "bf82ab", "dba9c8", "eecbdf", "fae6f0", "ffffff")
CYAN = ramp("1d5f8c", "2f9cc8", "62d2f2", "b4f2ff", "f4feff")
MAGENTA = ramp("8a2a7c", "c74fae", "f284d4", "ffc0ec", "fff2fc")
GLOW = ramp("9a4f98", "d591cb", "f7c8ec", "fff0fb", "ffffff")
WALL = dict(stone=STONE, vein=SILVER, growth=CYAN, glow=MAGENTA)
LIGHT = dict(stone=PALE, vein=SILVER, growth=CYAN, glow=MAGENTA)
DARK = dict(stone=PLUM, vein=SILVER, growth=CYAN, glow=MAGENTA)
METAL = dict(stone=SILVER, vein=SILVER, growth=CYAN, glow=GLOW)
Y, X = np.mgrid[0:16, 0:16]
EDGE = np.minimum(np.minimum(X, Y), np.minimum(15 - X, 15 - Y))
INNER = EDGE >= 3
DIA = np.abs(X - 7.5) + np.abs(Y - 7.5)
S, V, C, M = "stone", "vein", "growth", "glow"


def copy(t):
    return [a.copy() for a in (t.h, t.tone, t.mat, t.fix)]


def tex(th, **k):
    return Tex(th, smooth_stone=True, **k)


def bricks(v=0):
    """Deux assises aux pierres taillees en facette : la moitie haute de chaque pierre est claire, le bas dans l'ombre, coupees en biais."""
    t = tex(WALL)
    block(t, 0, 0, 15, 7); block(t, 8, 8, 15, 7)
    for y0, x0 in ((0, 0), (8, 8)):
        for y in range(7):
            for x in range(15):
                q = (y0 + y, (x0 + x) % 16); d = min(x, 14 - x)
                t.tone[q] = .42 if y < 3 and d > y else -.42 if y > 3 and d > 6 - y else (.12 if x < 7 else -.22)
    ref = copy(t); grain(t, rng(820 + v), INNER & (t.h > .3), 12, .25)
    if v == 1:
        for q in ((3, 9), (3, 10), (4, 10), (4, 11)): t.h[q] = .66; t.tone[q] = -.3
    if v == 2:
        for q in ((11, 4), (11, 5), (12, 5)): t.h[q] = .6; t.tone[q] = -.3
        t.h[3, 4] = 1.3
    return restore_brick_rim(t, ref)


def cracked(v=0):
    t = bricks(0); ref = copy(t)
    path = [[(2, 5), (3, 6), (4, 6), (5, 7), (6, 7), (7, 8), (8, 8), (9, 7), (10, 7), (11, 8), (12, 8), (13, 9), (9, 9), (10, 10)],
            [(2, 10), (3, 9), (4, 9), (5, 8), (6, 8), (7, 7), (8, 7), (9, 6), (10, 6), (11, 5), (12, 5), (5, 10), (6, 11), (10, 8)]][v]
    for q in path: t.h[q] = -.1; t.tone[q] = -.9
    for q in path[3:12:4]: t.h[q[0], q[1] + 1] = .3; t.tone[q[0], q[1] + 1] = -.4
    return restore_brick_rim(t, ref, margin=2)


def shard(t, mat, tip, foot, w):
    """Eclat de cristal incruste : arete claire a gauche, face sombre a droite, pointe blanche."""
    n = abs(foot[0] - tip[0]); s = 1 if foot[0] > tip[0] else -1
    for i in range(n + 1):
        y = tip[0] + s * i; c = tip[1] + (foot[1] - tip[1]) * i / n; r = min(w, .5 + i * .6)
        for x in range(16):
            if abs(x - c) <= r:
                t.mat[y, x] = mat; t.h[y, x] = 1.6; t.fix[y, x] = 4 if i < 2 else 3 if x < c else 2 if i < n * .7 else 1
    return t


def inlaid(v=0):
    t = bricks(0); ref = copy(t)
    if v == 0: shard(t, C, (2, 5), (11, 6), 1.4); shard(t, M, (6, 10), (13, 9), 1.2)
    else: shard(t, M, (3, 9), (12, 7), 1.5); shard(t, C, (4, 4), (9, 5), 1)
    return restore_brick_rim(t, ref, margin=2)


def smooth(v=0):
    t = tex(LIGHT); t.h[:] = 1; t.h[EDGE >= 2] = 1.2; t.h[15, :] = .45; t.h[:, 15] = .6; t.tone[EDGE >= 1] = -.25
    ref = copy(t); grain(t, rng(80 + v), INNER, 8, .28)
    if v:
        for q in ((5, 9), (6, 8), (7, 8), (8, 7)): t.h[q] = .75
    return restore_brick_rim(t, ref, margin=2)


def paving(v=0):
    """Dalle a quatre pans autour d'un losange : elle fait une etoile avec ses voisines."""
    t = tex(LIGHT, wrap=False); t.h[:] = 1; t.h[EDGE == 0] = .62; t.tone[:] = -.75
    body = EDGE >= 1
    t.tone[body & (DIA > 6)] += np.where((X < 8) == (Y < 8), .28, -.18)[body & (DIA > 6)]
    line = np.abs(DIA - 6) < .6; t.h[line] = .7; t.tone[line] = -1.25
    t.tone[DIA < 5] = -.45
    grain(t, rng(230 + v), INNER, 10, .22)
    if v == 1:
        for q in ((6, 5), (7, 6), (8, 6), (9, 7)): t.h[q] = .55; t.tone[q] = -1.3
    if v == 2: t.h[DIA < 2] = 1.35; t.tone[DIA < 2] = .1
    return t


def tiles(v=0):
    t = tex(DARK); block(t, 0, 0, 7, 7); block(t, 8, 0, 7, 7); block(t, 0, 8, 7, 7); block(t, 8, 8, 7, 7)
    for i, (y0, x0) in enumerate(((0, 0), (0, 8), (8, 0), (8, 8))):
        for y in range(7):
            for x in range(7):
                t.tone[y0 + y, x0 + x] = (.45 if x + y < 6 else -.35) + (.0, -.2, -.15, .1)[i]
    ref = copy(t); grain(t, rng(200 + v), INNER & (t.h > .3), 9, .3)
    if v == 1:
        for q in ((3, 3), (11, 11)): t.mat[q] = V; t.h[q] = 1.4
    if v == 2:
        for q in ((4, 10), (5, 10), (5, 11), (11, 4)): t.h[q] = .55; t.tone[q] = -.5
    return restore_brick_rim(t, ref, margin=2)


SHAFT = [2.6, 4.9, 6.6, 6.9, 5.6, 5.4, 5.2, 5.0, 4.9, 4.7, 4.5, 4.3, 3.2, 3.0, 2.8, 2.3]


def pillar(v=0):
    """Fut a pans coupes : trois faces nettes, une arete vive."""
    t = tex(WALL); t.h[:] = 1; t.tone[:] = np.array(SHAFT) - 4.6; r = rng(120 + v)
    for _ in range(4 + 2 * v):
        x, y, n = int(r.integers(4, 12)), int(r.integers(16)), int(r.integers(2, 6))
        for i in range(n): t.tone[(y + i) % 16, x] -= .35
    if v:
        for q in ((6, 7), (7, 7), (7, 8), (8, 8), (9, 9)): t.tone[q] -= 1.2
    return t


def rows(spec, th=WALL):
    t = tex(th)
    for y, (h, tone, mat) in enumerate(spec): t.h[y] = h; t.tone[y] = tone; t.mat[y] = mat
    return t


def capital():
    """Chapiteau : gerbe de prismes sous une tablette claire, bague d'argent dessous."""
    t = rows([(1.4, 2.2, S), (1.4, 1.6, S), (1.1, .8, S), (.3, -2.2, S)] + [(.3, -2.1, S)] * 9 + [(1.3, .9, V), (1.3, -.3, V), (.5, -1.8, V)])
    for cx, top in ((1.5, 6), (5.5, 4), (9.5, 4), (13.5, 6)):
        for y in range(top, 13):
            w = 1.6 if y - top > 1 else .6
            for x in range(16):
                if abs(x - cx) <= w: t.h[y, x] = 1.5; t.tone[y, x] = (1.7 if x < cx else -.2) - .1 * (y - top)
    return t


def base():
    t = rows([(.6, -.9, S), (1.2, 1.3, S), (1.2, .4, S), (.4, -1.8, S), (1.1, .8, V), (1.1, -.4, V), (.4, -1.6, S), (1.5, 1.6, S), (1.5, .7, S), (1.2, -.5, S),
              (.6, -1.4, S), (1.2, 1.1, S), (1.2, .3, S), (1.2, .1, S), (1.2, -.2, S), (1.1, -.9, S)])
    for y in (12, 13):
        for cx in (3.5, 11.5):
            for x in range(16):
                if abs(x - cx) + abs(y - 12.5) < 2.4: t.h[y, x] = 1.5; t.mat[y, x] = V; t.tone[y, x] = .6 if y < 13 else -.4
    return t


def pillar_top():
    t = tex(WALL, wrap=False); o = np.maximum(EDGE * -1 + 8, (np.abs(X - 7.5) + np.abs(Y - 7.5)) * .72)
    t.h[:] = .7; t.tone[:] = -.2; t.h[o < 6.6] = .5; t.h[o < 5.8] = 1.2; t.h[DIA < 3.2] = 1.5; t.mat[DIA < 3.2] = V; t.tone[o < 5.8] = .3
    return t


CROWN = ("........", "...hh...", "...ho...", ".h.ho.h.", ".hohoho.", "hohohoho", "hhhhhhho", ".ooooooo")


def crown(t, y0, x0, mat=V):
    for y, row in enumerate(CROWN):
        for x, c in enumerate(row):
            if c != ".": t.mat[y0 + y, x0 + x] = mat; t.h[y0 + y, x0 + x] = 1.4; t.tone[y0 + y, x0 + x] = 1.1 if c == "h" else -.6
    return t


def frieze():
    """Brique gravee : une couronne dans un cadre a pans coupes. Piece d'accent, jamais en longue ligne."""
    t = tex(WALL, wrap=False); t.h[:] = 1.4; t.tone[:] = .3; t.h[EDGE == 2] = .7; t.tone[EDGE == 2] = -1.6
    t.h[EDGE > 2] = 1; t.tone[EDGE > 2] = -1.2; grain(t, rng(260), EDGE > 2, 7, .3)
    return crown(t, 4, 4)


def medallion():
    """Grand prisme taille, vu de face, serti d'argent."""
    t = tex(DARK, wrap=False); t.h[:] = .7; t.tone[:] = -.4; t.mat[EDGE < 2] = V; t.h[EDGE < 2] = 1.4; t.tone[EDGE < 2] = .2; t.h[EDGE == 2] = .4
    d = np.maximum(np.abs(X - 7.5) * 1.35 + np.abs(Y - 7.5) * .62, np.abs(X - 7.5) * 1.6); gem = d < 5.6
    t.mat[gem] = np.where(Y < 8, C, M)[gem]; t.h[gem] = 1.3
    t.fix[gem] = np.where(d < 1.6, 4, np.where(X < 8, 3, 2) - (Y > 10))[gem]
    return t


def panel(v=0):
    """Facettes de faience prune, continues : elles garnissent niches et bandeaux."""
    t = tex(DARK); t.h[:] = 1
    for y in range(16):
        for x in range(16):
            a, c = (x + y) % 8, (x - y) % 8
            t.tone[y, x] = (1.6 if a == 0 else -1.4 if c == 0 else (.7 if a < 4 else -.1) - (.5 if c < 4 else 0))
    if v: t.tone[6:10, 6:10] += .8
    return t


def ceiling(v=0):
    t = tex(LIGHT, wrap=False); t.h[:] = 1.5; t.tone[:] = -1; t.h[EDGE == 2] = .8; t.tone[EDGE == 2] = -2.3
    im = t.image({"stone": 5}); u = tex(DARK, wrap=False); u.h[:] = .8; u.tone[:] = .3
    star = np.minimum(np.abs(X - 7.5), np.abs(Y - 7.5)) * 2.4 + np.maximum(np.abs(X - 7.5), np.abs(Y - 7.5)) < 6.2
    if v == 0: u.mat[star] = V; u.h[star] = 1.4; u.tone[star] = np.where((X < 8) == (Y < 8), .9, -.5)[star]
    else: u.mat[DIA < 2.5] = V; u.h[DIA < 2.5] = 1.3
    a, b = np.array(im), np.array(u.image({"stone": 3.2, "vein": 4})); a[EDGE > 2] = b[EDGE > 2]
    return Image.fromarray(a)


def silver(v=0):
    t = tex(METAL); t.h[:] = 1; t.tone[:] = -.3 - .05 * (Y - 7); t.h[15, :] = .5; t.h[:, 15] = .6
    for q in ((1, 1), (1, 13), (13, 1), (13, 13)): t.h[q] = 1.6; t.tone[q] = .9
    ref = copy(t); grain(t, rng(340 + v), INNER, 10, .35)
    if v: t.h[np.abs(DIA - 4) < .6] = .6
    return restore_brick_rim(t, ref, margin=2)


def trim(v=0):
    """Bande d'argent : losanges entre deux baguettes, sans raccord."""
    t = rows([(1.3, 1, S), (1.3, .1, S), (.5, -1.7, S), (1, -.4, S)] + [(.7, -1.5, S)] * 8 + [(1, -.3, S), (.5, -1.7, S), (1.3, .7, S), (1.3, -.6, S)], METAL)
    for cx in (3.5, 11.5):
        d = np.abs(X - cx) + np.abs(Y - 7.5); m = d < 4.2; t.h[m] = 1.5; t.tone[m] = np.where(X < cx, .9, -.3)[m]
        k = d < 1.6; t.mat[k] = C if (cx < 8) == (v == 0) else M; t.fix[k] = 3
    return t


def flip(t):
    u = tex(METAL)
    for a, b in zip((u.h, u.tone, u.mat, u.fix), (t.h, t.tone, t.mat, t.fix)): a[:] = b.T
    return u


def trim_top():
    t = tex(METAL, wrap=False); t.h[:] = 1.2; t.h[EDGE == 2] = .6; t.tone[EDGE == 2] = -.9; t.h[EDGE > 2] = 1; t.tone[EDGE > 2] = -.4
    return t


def lamp():
    """Cristal taille clair dans une monture d'argent, le meme dans tous les sens."""
    t = tex(METAL, wrap=False); t.h[:] = 1.4; t.h[EDGE == 1] = 1; t.tone[EDGE == 1] = -1
    k = EDGE >= 2; t.h[k] = .3; t.tone[k] = -2; g = np.maximum(np.maximum(np.abs(X - 7.5), np.abs(Y - 7.5)), DIA * .7) < 5.9
    t.mat[g] = M; t.h[g] = 1; t.fix[g] = np.where(DIA < 3, 4, np.where((X < 8) & (Y < 8), 4, np.where((X < 8) | (Y < 8), 3, 2)))[g]
    return t


def recolor(name, cols):
    im = np.array(Image.open(BLOCKS / f"{name}.png").convert("RGBA").crop((0, 0, 16, 16))).astype(float)
    l = im[..., :3] @ [.3, .59, .11]; l = (l - l.min()) / max(1, np.ptp(l)); c = np.array(cols, float); k = l * (len(c) - 1)
    i = np.minimum(k.astype(int), len(c) - 2); f = (k - i)[..., None]; im[..., :3] = c[i] * (1 - f) + c[i + 1] * f
    return Image.fromarray(im.astype(np.uint8))


def glass(color, alpha, lead, edge, v=0):
    """Verre : facettes a peine teintees et resille en losange, continue d'un bloc a l'autre."""
    out = np.zeros((16, 16, 4), np.uint8); a, c = (X + Y) % 16, (X - Y) % 16
    k = np.where((a < 8) == (c < 8), 1., .86)[..., None]; out[..., :3] = np.clip(np.array(color) * k, 0, 255); out[..., 3] = alpha
    if lead:
        m = (a == 15) | (c == 0); out[m] = (*edge, lead)
    if v == 0:
        for i in range(4): out[10 - i, 5 + i] = (255, 255, 255, min(255, alpha + 90))
    return Image.fromarray(out)


def mirror(v=0):
    """Miroir de la Reine : degrade d'argent froid, reflets en biais continus."""
    out = np.zeros((16, 16, 4), np.uint8); out[..., 3] = 255; cols = ramp("7f8fc4", "9fb2de", "c0d2f2", "dfeaff", "ffffff")
    band = (X + Y) % 16
    out[..., :3] = np.array(cols)[np.select([band == 3, (band > 3) & (band < 7), band == 9], [4, 3, 3], 1 + (band > 11))]
    if v: out[..., :3] = np.array(cols)[np.select([band == 9], [2], 1 + (band > 11))]
    return Image.fromarray(out)


def bridge(cols):
    """Pont de lumiere : trame en losanges, bord vif."""
    out = np.zeros((16, 16, 4), np.uint8); a, c = (X + Y) % 8, (X - Y) % 8
    out[..., :3] = cols[2]; out[..., 3] = 120; m = (a == 7) | (c == 0); out[m, :3] = cols[3]; out[m, 3] = 190; out[m & (a == c), :3] = cols[4]
    return Image.fromarray(out)


def veil(cols):
    """Voile de lumiere : plis verticaux, plus denses au bord."""
    out = np.zeros((16, 16, 4), np.uint8); w = .5 + .5 * np.sin(2 * np.pi * (X / 8 + .06 * np.sin(2 * np.pi * Y / 16)))
    for x in range(16):
        for y in range(16):
            i = 1 + int(w[y, x] * 2.9); out[y, x] = (*cols[i], int(70 + 110 * w[y, x]))
    return Image.fromarray(out)


def build():
    n = lambda s, v: s + (f"_{v}" if v else ""); st = {"stone": 5.0}; T = {}
    for v in range(3):
        T[n("crystal_dungeon_bricks", v)] = bricks(v).image(st)
        T[n("crystal_dungeon_paving", v)] = paving(v).image(st)
        T[n("crystal_dungeon_tiles", v)] = tiles(v).image({"stone": 3.6})
    for v in range(2):
        T[n("cracked_crystal_dungeon_bricks", v)] = cracked(v).image(st)
        T[n("inlaid_crystal_dungeon_bricks", v)] = inlaid(v).image(st)
        T[n("smooth_crystal_dungeon_stone", v)] = smooth(v).image({"stone": 4.9})
        T[n("crystal_dungeon_pillar", v)] = pillar(v).image({"stone": 4.9})
        T[n("crystal_panel", v)] = panel(v).image({"stone": 3.4})
        T[n("crystal_ceiling", v)] = ceiling(v)
        T[n("crystal_silver", v)] = silver(v).image({"stone": 4})
        T[n("crystal_silver_trim", v)] = trim(v).image({"stone": 4})
        T[n("crystal_silver_trim_vertical", v)] = flip(trim(v)).image({"stone": 4})
        T[n("crystal_glass", v)] = glass((205, 200, 255), 26, 150, (214, 160, 205), v)
        T[n("crystal_floor_glass", v)] = glass((150, 132, 226), 150, 215, (226, 190, 236), v)
        T[n("queen_mirror", v)] = mirror(v)
    for name, col, r in (("cyan", (110, 220, 255), CYAN), ("magenta", (255, 130, 220), MAGENTA), ("amber", (255, 196, 92), ramp("8a5210", "cc8a28", "f7bd52", "ffe39c", "fffbe6"))):
        T[f"{name}_crystal_glass"] = glass(col, 130, 0, None)
        T[f"{name}_light_bridge"] = bridge(r)
        if name != "amber": T[f"{name}_light_veil"] = veil(r)
    for v in range(4):
        T[n("amber_crystal_block", v)] = recolor(f"cyan_crystal_block_{v}", ramp("dc9638", "f0b255", "fbce76", "ffedbe"))
        T[n("dull_crystal_block", v)] = recolor(f"cyan_crystal_block_{v}", ramp("5c5478", "78709a", "9a92ba", "c4bedc"))
        T[n("white_crystal_block", v)] = recolor(f"cyan_crystal_block_{v}", ramp("cfc8f0", "e4e0fb", "f4f2ff", "ffffff"))
    return T | {"chiseled_crystal_dungeon_bricks": frieze().image(st), "crystal_pillar_capital": capital().image(st), "crystal_pillar_base": base().image(st),
                "crystal_pillar_top": pillar_top().image(st), "crystal_medallion": medallion().image({"stone": 3, "vein": 4}), "crystal_silver_trim_top": trim_top().image({"stone": 4}),
                "crystal_dungeon_lamp": lamp().image({"stone": 4})}


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True); T = build()
    for name, im in T.items(): im.save(OUT / f"{name}.png")
    print(len(T), "textures")
    if len(sys.argv) > 1:   # planche de controle : chaque texture repetee 3 x 3
        ks = list(T); s = Image.new("RGB", (10 * 156, (len(ks) + 9) // 10 * 156), (40, 60, 70))
        for i, k in enumerate(ks):
            q = Image.new("RGBA", (48, 48))
            for y in range(3):
                for x in range(3): q.paste(T[k], (x * 16, y * 16))
            q = q.resize((144, 144), 0); s.paste(q, (i % 10 * 156 + 6, i // 10 * 156 + 6), q)
        s.save(sys.argv[1])
