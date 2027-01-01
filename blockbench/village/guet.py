# Guet et observatoire (31 decembre 2026) : lampe-signal, tube et lentille de lunette, sphere armillaire, gong, girouette, cible, mannequin.
# Lancer : python blockbench/village/guet.py  -> blockbench/village/textures
import numpy as np
from PIL import Image

from greement import BRASS, COPPER, DYES, HEMP
from toile import CLEAN, OUT, hexes, x, y

D = np.hypot(x - 7.5, y - 7.5)


def enamel():
    """Email bleu nuit du tube : touches verticales tres douces, etoiles et constellations de laiton. Raccord dans les deux sens."""
    r = np.random.default_rng(8); night = hexes("1c2440 243052 2c3b62 364873"); lv = 1 + (np.roll(r.random((16, 16)), 1, 0) + r.random((16, 16)) > 1.15).astype(int); lv[:, 2::5] = 2; lv[r.random((16, 16)) < .06] = 3
    im = night[lv].copy()
    for a, b in ((3, 3), (6, 5), (9, 4), (12, 11), (9, 13), (4, 12)): im[b, a] = BRASS[5]
    for a, b in ((4, 4), (5, 4), (7, 5), (8, 4), (11, 12), (10, 12)): im[b, a] = BRASS[2]
    for a, b in ((14, 1), (1, 8), (13, 7), (6, 9)): im[b, a] = hexes("9db4d8")[0]
    return im


def lens():
    """Lentille : verre bleu profond, halo clair au bord, grand reflet en haut a gauche."""
    c = hexes("173a5c 20587e 2f7ea0 56a9c0 97d6de e4fbf6"); lv = np.select([D < 2.5, D < 4.5, D < 6, D < 7], [1, 2, 3, 4], 5); a = np.arctan2(y - 7.5, x - 7.5)
    lv = np.where((D > 3.4) & (D < 5.6) & (a > -2.7) & (a < -1.7), 5, lv); lv = np.where((D > 3) & (D < 4.4) & (a > .5) & (a < 1.2), 4, lv); return c[lv]


def beam():
    """Coeur de la lampe-signal : lentille a echelons, blanche au centre."""
    c = hexes("ffffff fffbe6 fff4c4 ffe894 ffd05c"); lv = np.clip((D / 2).astype(int), 0, 4); lv = np.where((D * 1.0 % 2 > 1.45) & (D > 1.5), np.minimum(lv + 1, 4), lv); return c[lv]


def target():
    """Cible peinte sur toile cousue : anneaux violet, creme, turquoise, creme, coeur ambre ; trous rapieces."""
    r = np.random.default_rng(12); ring = np.select([D < 1.6, D < 3.2, D < 5, D < 6.7], [0, 1, 2, 1], 3); cols = [hexes(DYES["amber"][0]), CLEAN, hexes(DYES["teal"][0]), hexes(DYES["violet"][0])]
    lv = 4 - (r.random((16, 16)) < .22).astype(int) - (x % 5 == 4); im = np.zeros((16, 16, 3), int)
    for k, c in enumerate(cols): im[ring == k] = c[lv[ring == k]]
    im[7:9, 7:9] = hexes("d86a2c")[0]
    for a, b in ((4, 10), (11, 5), (10, 11)): im[b, a] = hexes("2c2028")[0]; im[b, a + 1] = CLEAN[2]
    return im


def bronze():
    """Gong martele : cuivre et laiton en facettes, bosse claire, bord sombre."""
    r = np.random.default_rng(3); im = np.where(((x // 2 + y // 2) % 2 == 0)[..., None], COPPER[4], COPPER[3]).astype(int); im[r.random((16, 16)) < .12] = BRASS[4]
    im[(D > 5) & (D < 6)] = COPPER[2]; im[D > 7] = BRASS[2]; im[D < 3] = BRASS[3]; im[(D < 3) & (x + y < 14)] = BRASS[5]; im[(D >= 3) & (D < 3.8)] = COPPER[1]; return im


def face():
    """Tete du mannequin : sac de toile, deux croix pour les yeux, bouche recousue."""
    r = np.random.default_rng(6); im = CLEAN[4 - (r.random((16, 16)) < .25).astype(int)].copy(); ink = hexes("3a2836")[0]
    for a in (4, 11):
        for d in (-1, 0, 1): im[6 + d, a + d] = ink; im[6 + d, a - d] = ink
    im[11, 4:12] = ink; im[10, 5:12:2] = ink; im[12, 5:12:2] = ink; im[2:4, 10:13] = hexes(DYES["amber"][0])[4]; im[2:4, 9] = HEMP[2]; return im


if __name__ == "__main__":
    T = {"telescope_enamel": enamel(), "telescope_lens": lens(), "signal_lamp_beam": beam(), "castaway_target_face": target(), "propeller_gong_disc": bronze(), "training_dummy_face": face()}
    for n, im in T.items(): Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), "RGB").save(OUT / f"{n}.png")
    print(len(T), "textures")
