# Toile d'enveloppe de dirigeable du village abandonne (26 decembre 2026) : remplace la laine de Minecraft sur la carcasse.
# Claire (2 variantes) et usee (2 salies, 1 dechiree, 1 rapiecee). Les coutures se suivent d'un bloc a l'autre, quelle que soit la variante.
# Lancer : python blockbench/village/toile.py   -> blockbench/village/textures
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent / "textures"
hexes = lambda s: np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in s.split()])
CLEAN = hexes("5b4a5e 86738a ab9aa6 c9bcbb ddd3c8 ebe4d5 f6f1e4")     # creme, ombres mauves comme le reste du mod
DIRTY = hexes("3d3044 5a4a58 7c6a70 988880 b0a290 c4b8a2 d6ccb6")
HOLE = hexes("120d1a 1e1628 2c2138")
y, x = np.mgrid[0:16, 0:16]


def folds(seed):
    """Tissu qui pend : plis verticaux souples, irreguliers, raccordes en haut et en bas ; trame visible par endroits."""
    r = np.random.default_rng(seed); lv = np.full((16, 16), 5); k = 2 * np.pi / 16
    for c in r.permutation([4, 8, 12])[:3]:
        a, p, q = r.uniform(.8, 1.5), r.uniform(0, 6.28), r.integers(0, 16); n = r.integers(8, 14)
        for t in range(n):                                               # creux d'ombre borde d'un reflet
            j = (q + t) % 16; i = int(round(c + a * np.sin(k * j + p))); end = t in (0, n - 1)
            lv[j, i] = 4 if end else 3; lv[j, i - 1] = 4 if not end else 5; lv[j, min(13, i + 1)] = 6
    lv[(lv == 5) & ((x + 2 * y) % 8 == 0) & (r.random((16, 16)) < .5)] = 4
    return lv


def seams(lv, broken=()):
    """Une seule couture verticale entre deux laizes, au point de croix : jamais de cadre ferme, sinon on croit voir une plaque rivetee."""
    lv = lv.copy(); lv[:, 0] = 5; lv[:, 15] = 3; lv[:, 14] = 5
    lv[0::4, 14] = 2; lv[1::4, 15] = 1; lv[2::4, 0] = 3
    for i in broken: lv[i, 14] = 5
    return lv


def paint(lv, ramp):
    return ramp[np.clip(lv, 0, 6)].astype(np.uint8)


def stains(lv, seed, n):
    """Grandes aureoles pales a bord un peu plus marque : un seul ton d'ecart, sinon on croit voir de l'ecorce."""
    r = np.random.default_rng(seed); lv = np.maximum(lv, 4)
    for _ in range(n):
        cx, cy, w, h = r.uniform(4, 11), r.uniform(3, 12), r.uniform(3, 5), r.uniform(3, 6)
        dy = (y - cy + 8) % 16 - 8; d = np.hypot((x - cx) / w, dy / h) + .12 * np.sin(x * 1.9 + dy)
        lv = lv - (d < 1).astype(int); lv = np.where((d >= .8) & (d < 1) & (dy > 0), np.minimum(lv, 3), lv)
    return np.maximum(lv, 2)


def torn():
    im = paint(seams(stains(folds(7), 3, 2), (5, 9)), DIRTY)
    rows = {3: (7, 8), 4: (6, 8), 5: (6, 9), 6: (6, 9), 7: (5, 9), 8: (5, 10), 9: (6, 10), 10: (6, 10), 11: (7, 10), 12: (8, 10), 13: (9, 9)}
    for j, (a, b) in rows.items():
        im[j, a:b + 1] = HOLE[1]; im[j, a:a + 2] = HOLE[0]; im[j, b] = HOLE[2]
        im[j, a - 1] = DIRTY[2]; im[j, b + 1] = DIRTY[6]
    for j, i in ((2, 7), (2, 8), (3, 6), (13, 8)): im[j, i] = DIRTY[1]
    for i, j in ((7, 7), (8, 8), (8, 9)): im[j, i] = DIRTY[2]                                        # un seul lambeau en travers
    for j, i in ((12, 11), (13, 10), (14, 9)): im[j, i] = DIRTY[6]
    return im


def patched():
    im = paint(seams(stains(folds(4), 11, 2)), DIRTY); cloth = hexes("5d4a5c 7f6874 9c8488 b39c9a")
    for j in range(4, 12):
        for i in range(4, 12): im[j, i] = cloth[2 if (i * 3 + j) % 7 else 1]
    im[4, 4:12] = cloth[3]; im[4:12, 4] = cloth[3]; im[11, 4:12] = cloth[1]; im[4:12, 11] = cloth[1]; im[12, 5:13] = DIRTY[1]; im[5:13, 12] = DIRTY[1]
    for k in (5, 8, 10):
        for j, i in ((3, k), (12, k), (k, 3), (k, 12)): im[j, i] = DIRTY[2]
        for j, i in ((4, k), (11, k), (k, 4), (k, 11)): im[j, i] = DIRTY[5]
    return im


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    for n, im in dict(airship_canvas_0=paint(seams(folds(2)), CLEAN), airship_canvas_1=paint(seams(folds(5)), CLEAN),
                      worn_airship_canvas_0=paint(seams(stains(folds(9), 8, 2), (9,)), DIRTY), worn_airship_canvas_1=paint(seams(stains(folds(6), 21, 1)), DIRTY),
                      worn_airship_canvas_2=torn(), worn_airship_canvas_3=patched()).items():
        Image.fromarray(im, "RGB").save(OUT / f"{n}.png")
