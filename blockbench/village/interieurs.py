# Interieurs de la ville, deuxieme lot (31 decembre 2026) : atre, hamac, barre du dirigeable, casier a cartes, instruments, etabli.
# Lancer : python blockbench/village/interieurs.py  -> blockbench/village/textures (la flamme est animee : 16 images empilees)
import numpy as np
from PIL import Image

from greement import BRASS, DRIFT, DUSK, HEMP
from toile import CLEAN, OUT, hexes, x, y

FRAMES = 16


def flame():
    """Langues de feu en boucle : colonnes de hauteurs qui ondulent, coeur clair en bas, etincelles qui montent."""
    ramp = hexes("8a2a12 c9481a ee7d26 ffb53f ffe07a fff6c4"); out = np.zeros((16 * FRAMES, 16, 4), int); r = np.random.default_rng(5)
    base = np.array([1, 4, 7, 9, 7, 9, 12, 14, 13, 10, 8, 10, 11, 7, 4, 1]); ph = r.uniform(0, 6.28, 16); sp = [(int(r.integers(2, 14)), int(r.integers(0, 16))) for _ in range(4)]
    for k in range(FRAMES):
        t = 2 * np.pi * k / FRAMES; h = base + 1.8 * np.sin(t + ph) + 1.2 * np.sin(2 * t + np.arange(16) * .9); h[[0, 15]] = np.minimum(h[[0, 15]], 1.5)
        d = h[x] - (15 - y); im = np.zeros((16, 16, 4), int)
        lv = np.clip((d * .42 + (15 - y < 3)).astype(int), 0, 5); on = d > 0
        im[on, :3] = ramp[lv[on]]; im[on, 3] = 255
        for sx, s0 in sp:
            sy = (s0 - k) % 16
            if sy < 6: im[sy, sx] = [*ramp[3], 255]
        out[16 * k:16 * k + 16] = im
    return out


def log(lit):
    """Buche : ecorce sombre, fentes en long ; braise dans les fentes quand le feu brule."""
    r = np.random.default_rng(9); bark = hexes("1c1216 2c1c1e 3f2a28 543a32 6b4c3e") if lit else hexes("141014 1f191d 2d2529 3e353a 554b50"); lv = 2 + (y % 5 == 1) - (y % 5 == 3) + (r.random((16, 16)) < .15) - (r.random((16, 16)) < .12)
    im = bark[np.clip(lv, 0, 4)].copy(); hot = hexes("b8391a f07a2a ffc55a")
    for row, a, b in ((3, 1, 6), (3, 10, 14), (8, 4, 11), (13, 0, 5), (13, 9, 15)):
        im[row, a:b] = hot[[1, 2, 1, 0, 1, 0, 1][:b - a]] if lit else bark[0]
    return im


def logend():
    d = np.hypot(x - 7.5, y - 7.5); im = hexes("8f6d52 a9866a 7a5a46")[(d * .9).astype(int) % 3]; im[d > 7] = hexes("2c1c1e")[0]; return im


def embers(lit):
    r = np.random.default_rng(11); c = hexes("2a1512 7d2413 c9481a f28a2c ffc85a") if lit else hexes("231d20 322a2d 453c3f 5c5255 776d6e")
    n = r.random((16, 16)); n = (n + np.roll(n, 1, 0) + np.roll(n, 1, 1)) / 3; return c[np.clip((n * 7 - 1).astype(int), 0, 4)]


def dial(kind):
    """Cadran : laiton autour, email creme, graduations ; rose des vents ou aiguille de barometre."""
    d = np.hypot(x - 7.5, y - 7.5); im = CLEAN[[5]][np.zeros((16, 16), int)].copy(); im[d > 5.6] = BRASS[2]; im[(d > 5.6) & (x + y < 14)] = BRASS[4]; im[d > 7.6] = BRASS[1]
    ink = hexes("3a2836")[0]; red = hexes("b8402c")[0]
    for a in range(12 if kind else 8):
        if kind and 4 < a < 8: continue
        t = 2 * np.pi * a / (12 if kind else 8); im[round(7.5 - 4.9 * np.cos(t)), round(7.5 + 4.9 * np.sin(t))] = ink
    if kind:
        for k in range(5): im[round(8 - k * .75), 7 + k] = red
        im[8:10, 6] = ink; im[7:9, 7:9] = BRASS[3]
    else:
        for k in range(5): im[7 - k, 8] = red; im[7 - k, 7] = red if k < 3 else im[7 - k, 7]; im[8 + k, 7] = ink; im[8 + k, 8] = ink if k < 3 else im[8 + k, 8]
        im[7:9, 5] = ink; im[7:9, 10] = ink; im[7:9, 7:9] = BRASS[4]
    return im


def steel():
    """Fer poli des outils : gris bleute, reflets en long, arete claire."""
    r = np.random.default_rng(4); return hexes("5a5766 6f6d7c 878695 a5a5b1 c6c7cf")[np.clip(2 + (x % 4 == 0) - (x % 4 == 3) + (r.random((16, 16)) < .1), 0, 4)]


def rollend():
    """Bout d'une carte roulee : spirale."""
    a = np.arctan2(y - 7.5, x - 7.5) / (2 * np.pi); d = np.hypot(x - 7.5, y - 7.5) / 3.2; im = hexes("d9c7a0 a88f6a")[((d - a) % 1 < .3).astype(int)].copy(); im[d < .35] = hexes("3a2836")[0]; return im


def herbs(kind):
    """Botte de simples pendue tete en bas, une botte par image : tiges liees en haut, feuilles qui s'evasent, fleurs au bout."""
    leaf = [hexes("3c4a3a 566a4c 748a5e 97a878"), hexes("2f4a48 44686a 62898a 8cadaa"), hexes("5a4a2c 7a6a3a 9a8a4e b8aa6c")][kind]
    bud = [hexes("5a2f86 8450b4 b088d6"), hexes("b9c9c0 dfe6d6 f4f2e2"), hexes("a8501c e08a2c ffc860")][kind]
    r = np.random.default_rng(30 + kind); im = np.zeros((16, 16, 4), int)
    def put(i, j, c):
        if 0 <= i < 16 and 0 <= j < 16: im[j, i] = [*c, 255]
    for k, end in enumerate((-6, -4, -2.5, -1, .5, 2, 3.5, 5, 6)):
        low = 14 - abs(end) * .55 + r.integers(-1, 2)
        for j in range(int(low) + 1):
            t = max(0, (j - 2.5) / (low - 2.5)); i = int(round(7.5 + end * t ** 1.3)); put(i, j, leaf[1 + k % 2])
            if j > 5 and (j + k) % 2 == 0: put(i + (1 if k % 2 else -1), j, leaf[2 + (j + k) % 4 // 2]); put(i + (-1 if k % 2 else 1), j + 1, leaf[k % 3])
        for j in range(int(low) - 2, int(low) + 2): put(int(round(7.5 + end)) + (j % 2 if kind != 1 else 0), j, bud[(j + k) % 3])
    im[2:4, 6:10] = [*HEMP[3], 255]; im[3, 6:10:2] = [*HEMP[1], 255]
    return im


def cap():
    """Bouchon d'un etui de laiton : bord clair, creux, bouton."""
    d = np.hypot(x - 7.5, y - 7.5); im = BRASS[np.select([d < 1.6, d < 2.6, d < 5.6, d < 6.6], [4, 1, 3, 2], 4)].copy(); im[(d < 5.6) & (d > 2.6) & (x + y < 12)] = BRASS[4]; return im


def chart():
    """Carte etalee : cotes d'encre, route en pointille, croix."""
    im = hexes('e6dac0 d8c9ab')[((x + 2 * y) % 11 == 0).astype(int)].copy(); ink = hexes("7a6272")[0]; im[[0, 15]] = CLEAN[2]; im[:, [0, 15]] = CLEAN[2]
    c = (5 + 2 * np.sin(np.arange(16) * .8)).astype(int)
    for i in range(1, 15): im[c[i], i] = ink; im[min(14, c[i] + 6 + i % 3 // 2), i] = ink if i > 6 else im[min(14, c[i] + 6), i]
    for i in range(3, 12, 2): im[12 - i * 7 // 12, i] = hexes("b8402c")[0]
    im[3, 12] = im[4, 13] = im[2, 13] = im[3, 13] = im[3, 14] = hexes("b8402c")[0]; return im


if __name__ == "__main__":
    T = {"castaway_hearth_flame": flame(), "castaway_hearth_log": log(True), "castaway_hearth_log_burnt": log(False), "castaway_hearth_log_end": logend(), "castaway_hearth_embers": embers(True), "castaway_hearth_ash": embers(False),
         "brass_dial_compass": dial(0), "brass_dial_barometer": dial(1), "chart_roll_end": rollend(), "chart_case_end": cap(), "chart_sheet": chart(), "castaway_steel": steel(), **{f"drying_herbs_{k}": herbs(k) for k in range(3)}}
    for n, im in T.items(): Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), "RGBA" if im.shape[2] == 4 else "RGB").save(OUT / f"{n}.png")
    print(len(T), "textures")
