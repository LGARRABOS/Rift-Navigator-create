# Artisans et port (31 decembre 2026) : enseignes de metier, meule, argile, cordage enroule, tableau des arrivees.
# Lancer : python blockbench/village/artisans.py  -> blockbench/village/textures
import numpy as np
from PIL import Image

from emblemes import INK, SIGNS, rows
from greement import BRASS, DYES, HEMP
from toile import CLEAN, OUT, hexes, x, y

D = np.hypot(x - 7.5, y - 7.5)


def sign(name, seed):
    """Panneau peint : fond en planches a peine marquees, embleme aux colonnes 1-14 et lignes 4-14 (meme place que le relief)."""
    r = np.random.default_rng(seed); base = hexes(SIGNS[name][1])[0]; k = np.ones((16, 16)); k[(y - 4) % 4 == 3] = .84; k[(y - 4) % 4 == 0] = 1.08; k[r.random((16, 16)) < .1] *= .92
    im = base * k[..., None]
    for j, line in enumerate(rows(name)):
        for i, c in enumerate(line):
            if c != ".": im[4 + j, 1 + i] = hexes(INK[c])[0]
    return im


def stone():
    """Meule de gres : anneaux gris bleute, eclats clairs, usure sombre pres de l'axe."""
    r = np.random.default_rng(4); c = hexes("454a5c 5d6375 777e8f 949aa8 b3b8c1 cfd2d6"); lv = np.where(D % 2.4 < .9, 2, 3); lv[D > 6.6] = 4; lv[D < 2.4] = 1; lv = lv + (r.random((16, 16)) < .16) - (r.random((16, 16)) < .1)
    lv[(D > 3) & (D < 7) & (x + y < 12) & (r.random((16, 16)) < .3)] += 1; return c[np.clip(lv, 0, 5)]


def clay():
    """Argile humide : sillons des doigts, horizontaux, reflets mouilles."""
    r = np.random.default_rng(9); c = hexes("6e3b2c 8d4f39 a9654a bf7b5d d59a7b"); lv = np.array([3, 2, 2, 1])[y % 4] + 0; lv[(y % 4 == 0) & (x % 8 < 3)] = 4; lv[r.random((16, 16)) < .08] -= 1; return c[np.clip(lv, 0, 4)]


def wound():
    """Cordage enroule serre : un tour tous les deux pixels en largeur, torons en biais."""
    lv = np.where(x % 2 == 0, 4, 3); lv = np.where((y + x // 2 * 2) % 4 == 0, lv - 1, lv); lv[(x % 2 == 1) & ((y + x) % 4 == 1)] = 1; return HEMP[lv]


def board(seed):
    """Tableau des arrivees : ardoise, quatre lignes a la craie ; fanion de couleur, nom du dirigeable, heure. Les lignes filent d'un bloc a l'autre."""
    r = np.random.default_rng(seed); slate = hexes("20262e 272f38 303a44"); im = slate[1 + (r.random((16, 16)) < .18) - (r.random((16, 16)) < .12)].astype(int); chalk = hexes("8f9a9c c9d0cc eef0e6"); cols = list(DYES)[:3]
    for n, j in enumerate((1, 5, 9, 13)):
        im[(j + 2) % 16] = slate[0]
        dye = hexes(DYES[cols[(n + seed) % 3]][0]); im[j, 1:4] = dye[5]; im[j + 1, 1:3] = dye[4]
        i = 5
        for w in ((3, 2), (2, 3), (4, 1), (2, 2), (3, 1))[(n + 2 * seed) % 5]:      # mots de quelques lettres, hautes de deux pixels
            for q in range(i, min(i + w, 11)): im[j, q] = chalk[2 - (r.random() < .3)]; im[j + 1, q] = chalk[1 if r.random() < .6 else 0]
            i += w + 1
        im[j, 12] = im[j + 1, 12] = im[j, 14] = im[j + 1, 14] = BRASS[5 if n % 2 else 4]
    return im


if __name__ == "__main__":
    T = {n: sign(n, k) for k, n in enumerate(SIGNS)}; T |= {"grindstone_wheel": stone(), "wet_clay": clay(), "wound_rope": wound(), **{f"arrivals_board_{i}": board(i) for i in range(3)}}
    for n, im in T.items(): Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), "RGB").save(OUT / f"{n}.png")
    print(len(T), "textures")
