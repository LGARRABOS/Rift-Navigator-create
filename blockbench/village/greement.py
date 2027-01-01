# Greement et mobilier des naufrages (31 decembre 2026) : toile teinte, cordage, linge, fanions, tonneau, caisse, echelle de corde.
# Les toiles teintes reprennent plis et couture de toile.py. Lancer : python blockbench/village/greement.py  -> blockbench/village/textures
import numpy as np
from PIL import Image

from toile import OUT, folds, hexes, seams, stains, x, y

# six tons du creux au reflet, puis le point de couture : fil creme, sinon la couture disparait sur une toile sombre
DYES = {"violet": ("261a36 36264a 47335f 574172 644d7f 745d8d 8c779f", "9c8ba6 bcacb8"),
        "amber": ("5a3218 7c4a20 9c632a b67c38 c89049 d8a761 e8c48a", "d9c39a f1e2bd"),
        "teal": ("12303c 1c4450 285a64 367078 47838a 5f999c 86b4b2", "a3b5ac c9d2c3"),
        # violet franc, tres proche de la laine violette de Minecraft : bandes de l'enveloppe du dirigeable
        "vivid": ("430f69 54177e 621d90 6e23a0 7728ab 822fb7 9342c6", "8f58b4 a877c8")}


def dyed(lv, dye):
    """Toile teinte un peu passee : la couleur a tenu dans les plis et pali sur les bosses."""
    ramp, thread = hexes(DYES[dye][0]), hexes(DYES[dye][1])
    im = ramp[np.clip(lv, 0, 6)].astype(np.uint8)
    im[0::4, 14] = thread[0]; im[1::4, 15] = thread[1]; im[2::4, 0] = thread[0]
    return im


def faded(seed):
    """Grande aureole passee au soleil : un ton plus clair, bord souple."""
    lv = seams(folds(seed)); lit = np.maximum(folds(seed), 4) - stains(folds(seed), seed + 3, 1)
    return np.minimum(lv + (lit > 0) * (x > 1) * (x < 13), 6)


def cloth(dye, seed):
    """Linge : meme etoffe, sans couture verticale ; ourlet en bas, plis fins qui partent des pinces."""
    ramp = hexes(DYES[dye][0]) if dye in DYES else hexes("5b4a5e 86738a ab9aa6 c9bcbb ddd3c8 ebe4d5 f6f1e4")
    lv = np.full((16, 16), 5); r = np.random.default_rng(seed)
    for c, n in ((3, 9), (8, 12), (12, 8)):
        for j in range(1, n + 1):
            i = c + (j > 5) * (1 if c < 8 else -1); lv[j, i] = 3 if j < n - 2 else 4; lv[j, i + 1] = 6
    lv[13] -= 1; lv[14] = 4; lv[15] = 3; lv[(r.random((16, 16)) < .05) & (y < 13)] = 4
    return ramp[np.clip(lv, 0, 6)].astype(np.uint8)


HEMP = hexes("4a3524 6b4f33 8c6b45 a98656 c4a26c dcc08c")


def rope():
    """Trois torons qui tournent : diagonale de periode 4, raccordee en haut et en bas."""
    lv = np.array([4, 5, 3, 1])[(y + x) % 4]; r = np.random.default_rng(5)
    lv = lv - ((r.random((16, 16)) < .12) & (lv > 2))
    return HEMP[lv].astype(np.uint8)


def planks(ramp, seams_at, seed, vertical=True, nails=()):
    """Planches : arete claire a gauche, joint sombre a droite, veines longues."""
    r = np.random.default_rng(seed); lv = np.full((16, 16), 3); a = 0
    for b in list(seams_at) + [16]:
        lv[:, a:b] = 3 + r.integers(-1, 1, endpoint=True) * (r.random() < .6)
        for _ in range(max(1, (b - a) // 2)):
            i = r.integers(a, b); j = r.integers(0, 16); n = r.integers(4, 9)
            lv[(j + np.arange(n)) % 16, i] -= 1
        lv[:, a] += 1; lv[:, b - 1] = 1; a = b
    for j, i in nails: lv[j, i] = 0; lv[j - 1, i] = 5
    im = ramp[np.clip(lv, 0, 5)].astype(np.uint8)
    return im if vertical else im.transpose(1, 0, 2)


DUSK = hexes("2a1a22 40282f 56383c 6d4a48 855d54 a07563")            # bois de la coque, un peu plus chaud que dusk_planks
DRIFT = hexes("4a3830 6f5745 927659 ae9270 c6ad88 dcc7a3")           # bois flotte clair
BRASS = hexes("4a2c1c 7a4a24 a87030 cf9742 e8bc62 fbe49a")


def brass():
    lv = np.full((16, 16), 3); lv[y % 4 == 0] = 4; lv[y % 4 == 3] = 2; lv[(y % 4 == 1) & (x % 8 == 3)] = 5; lv[(y % 4 == 2) & (x % 8 == 4)] = 1
    return BRASS[lv].astype(np.uint8)


def lid():
    """Fond du tonneau : planches, bonde, bord a l'ombre du cercle."""
    im = planks(DUSK, (4, 8, 12), 12); d = np.maximum(abs(x - 7.5), abs(y - 7.5))
    for j, i, k in ((10, 9, 0), (10, 10, 1), (11, 9, 1), (11, 10, 4)): im[j, i] = DUSK[k]
    im[d > 6] = im[d > 6] * .8
    return im


COPPER = hexes("3a2018 5e3824 82522f a4703c c08d4e dcb070")            # laiton chauffe : plus brun que les cercles et les brides


def pipe():
    """Corps du tuyau : presque uni, l'arrondi vient du modele ; irisations de chauffe et quelques rayures, sans sens de pose."""
    r = np.random.default_rng(31); lv = np.full((16, 16), 3); im = COPPER[lv].astype(float)
    for cx, cy, w in ((4, 5, 4.2), (12, 11, 4.6)):                      # a peine un ton : plus marque, le tuyau a l'air tachete
        d = np.hypot((x - cx + 8) % 16 - 8, (y - cy + 8) % 16 - 8) + r.uniform(-.8, .8, (16, 16))
        im[d < w] = im[d < w] * .7 + COPPER[2] * .3; im[d < w - 2] = im[d < w - 2] * .85 + hexes("7a4f4c")[0] * .15
    for _ in range(9):
        j, i = r.integers(0, 16, 2); im[j, i] = COPPER[4]; im[(j + r.integers(0, 2)) % 16, (i + 1) % 16] = COPPER[4]
    return im.astype(np.uint8)


def flange():
    lv = np.full((16, 16), 4); lv[(x % 4 == 1) & (y % 4 == 1)] = 5; lv[(x % 4 == 2) & (y % 4 == 2)] = 2; lv[(x + y) % 8 == 7] = 3
    return BRASS[np.clip(lv, 0, 5)].astype(np.uint8)


def wool(dye, seed):
    """Couverture : grosse maille, deux rayures creme vers le bout."""
    ramp = hexes(DYES[dye][0]); r = np.random.default_rng(seed); lv = np.full((16, 16), 4); lv[(x + y) % 2 == 0] = 3
    lv[r.random((16, 16)) < .1] = 5; im = ramp[lv]
    for j in (11, 13): im[j] = hexes("c9bcbb ddd3c8")[(x[0] % 3 > 0).astype(int)]
    return im.astype(np.uint8)


if __name__ == "__main__":
    T = {}
    for dye in DYES:
        name = {"violet": "dyed", "vivid": "violet"}.get(dye, dye) + "_airship_canvas"
        for i, lv in enumerate((seams(folds(2)), seams(folds(5)), faded(4))): T[f"{name}_{i}"] = dyed(lv, dye)
    for k, dye in enumerate(("cream", *DYES)): T[f"{dye}_linen"] = cloth(dye, 20 + k)
    T |= {"rigging_rope": rope(), "castaway_barrel_side": planks(DUSK, (3, 7, 10, 13), 3), "castaway_barrel_end": lid(), "castaway_brass": brass(),
          "castaway_crate_planks": planks(DRIFT, (4, 8, 12), 8, False), "castaway_crate_beam": planks(DRIFT, (3, 6, 9, 12), 15), "rope_ladder_rung": planks(DRIFT, (2, 4, 6, 8, 10, 12, 14), 4, False)}
    T |= {"engine_pipe": pipe(), "engine_pipe_flange": flange(), "castaway_bunk_blanket": wool("violet", 40), "castaway_bunk_amber_blanket": wool("amber", 41), "engine_pipe_soot": hexes("1a1518 241d20 2e2628")[np.random.default_rng(6).integers(0, 3, (16, 16))].astype(np.uint8)}
    for n, im in T.items(): Image.fromarray(im, "RGB").save(OUT / f"{n}.png")
    print(len(T), "textures")
