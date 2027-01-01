# Furniture of the castaways (31 December 2026): stool, table, shelf, rug, stove, oil lamp, counter, curtain.
# Reuses the wood, brass and fabrics of greement.py. Run: python blockbench/village/mobilier.py  -> blockbench/village/textures
import numpy as np
from PIL import Image

from greement import BRASS, COPPER, DRIFT, DUSK, DYES, HEMP, planks, wool
from toile import CLEAN, OUT, hexes, x, y


def tabletop(seed):
    """Table top: boards running east-west, joined from one table to the next; a mug ring or a notch depending on the variant."""
    im = planks(DRIFT, (5, 11), 33, False).astype(int)
    if seed == 1:
        d = np.hypot(x - 10.5, y - 4.5); im[(d > 2) & (d < 3.1)] = DRIFT[2]
    if seed == 2:
        for k in range(5): im[8 + k // 3, 3 + k] = DRIFT[1]; im[9 + k // 3, 3 + k] = DRIFT[5]
    return im


def rug(dye, seed):
    """Sewn pieces of canvas: irregular 8 px checkerboard, two close tones, stitching. Continuous from one block to the next."""
    ramp = hexes(DYES[dye][0]) if dye else CLEAN; r = np.random.default_rng(seed); lv = np.full((16, 16), 4)
    other = {"violet": hexes(DYES["teal"][0]), "amber": hexes("4a2026 602c30 7c3c3a 924c44 a55f50 b87763 cf9a80"), None: hexes("3d3044 5a4a58 7c6a70 988880 b0a290 c4b8a2 d6ccb6")}[dye]
    im = np.zeros((16, 16, 3), int)
    for a in (0, 8):
        for b in (0, 8):
            tone = 3 + (a + b) // 8 % 2; p = other if (a, b) == [(0, 8), (8, 0), (8, 8)][seed % 3] else ramp
            t = np.full((8, 8), tone); w = np.indices((8, 8)); t[(w[seed % 2] + (a > b)) % 3 == 0] -= 1; t[r.random((8, 8)) < .08] += 1
            im[a:a + 8, b:b + 8] = p[np.clip(t, 0, 6)]
    thread = hexes(DYES[dye][1])[0] if dye else hexes("7c6a70")[0]
    for k in range(1, 16, 3): im[k, 7] = thread; im[7, k] = thread; im[k, 15] = thread; im[15, k] = thread
    return im


def hem(dye):
    """Hem of the rug's edge (rows 0 to 2) and hemp fringe (3 to 5)."""
    ramp = hexes(DYES[dye][0]) if dye else hexes("5b4a5e 86738a ab9aa6 c9bcbb ddd3c8 ebe4d5 f6f1e4"); im = np.zeros((16, 16, 3), int)
    im[:] = ramp[2]; im[0] = ramp[3]; im[1, ::3] = CLEAN[5]; im[2] = ramp[1]; im[3:] = HEMP[3]; im[3:, 1::2] = HEMP[4]; im[3:, ::4] = HEMP[2]
    return im


def drawers():
    """Front of the counter: two drawers at the top, two board doors below; uprights at the edge, so a row stays regular."""
    im = planks(DUSK, (4, 8, 12), 9).astype(int); im[0] = DUSK[1]; im[7] = DUSK[0]; im[15] = DUSK[0]
    for a, b in ((1, 7), (9, 15)):
        im[1:7, a:b] = DRIFT[2]; im[1, a:b] = DRIFT[4]; im[1:7, a] = DRIFT[3]; im[6, a:b] = DRIFT[1]; im[3, a + 1:b - 1] = DRIFT[3]
    im[:, 0] = DUSK[4]; im[:, 15] = DUSK[1]; im[1:15, 7] = DUSK[1]; im[1:15, 8] = DUSK[4]
    for i in (5, 10): im[10:12, i] = BRASS[4]; im[12, i] = BRASS[2]
    return im


def fire(lit):
    """Window of the stove: embers and flames behind four bars, or cold ash."""
    r = np.random.default_rng(3); c = hexes("7a2410 c2481a f0862a ffc24a fff0a8") if lit else hexes("120e10 1c1618 282022 353034 4a4448")
    h = np.array([5, 8, 11, 7, 9, 13, 10, 6, 8, 12, 14, 9, 6, 10, 8, 5]); lv = np.clip((h[x] - (15 - y)) // 3 + 1, 0, 4)
    if not lit: lv = np.where(y > 11, 3 + (r.random((16, 16)) < .3), r.integers(0, 2, (16, 16)))
    return c[lv]


def glow():
    d = np.hypot((x - 7.5) * 1.1, y - 9); return hexes("fff8d8 ffe79a ffcb5c f5a83a d9822c")[np.clip((d / 2.2).astype(int), 0, 4)]


def books():
    """Spines of tightly packed books: one book per 2 or 3 px strip."""
    im = np.zeros((16, 16, 3), int); a = 0; cols = [hexes(DYES[k][0])[3] for k in ("violet", "teal", "amber")] + [hexes("7c3c3a")[0], CLEAN[3]]
    for k, w in enumerate((3, 2, 3, 2, 2, 3, 1)):
        c = cols[k % 5]; im[:, a:a + w] = c; im[:, a] = np.minimum(c * 1.25, 255); im[:, a + w - 1] = c * .75; im[3 + k % 2::7, a:a + w] = BRASS[4]; a += w
    return im


def jar(a):
    """Jar: clear glass at the top, provisions at the bottom, highlight on the left."""
    im = hexes("9fb6b8 b9cccb")[(y < 5).astype(int)]; fill = hexes(a); im = np.where((y > 5)[..., None], fill[(x * 3 + y * 2) % 5 % len(fill)], im); im[:, 1::6] = hexes("dfeae6")[0]
    return im


if __name__ == "__main__":
    T = {f"castaway_table_{i}": tabletop(i) for i in range(3)}
    for name, dye in (("canvas_rug", None), ("canvas_rug_violet", "violet"), ("canvas_rug_amber", "amber")):
        T |= {f"{name}_{i}": rug(dye, i) for i in range(3)}; T[f"{name}_hem"] = hem(dye)
    T |= {"castaway_counter_front": drawers(), "castaway_stove_fire": fire(True), "castaway_stove_ash": fire(False), "castaway_lamp_glow": glow(), "castaway_books": books(),
          "castaway_jar_berries": jar("7b3aa0 9a55bd 5c2a80"), "castaway_jar_oil": jar("c98a2c e0a744 a86c1e"), "castaway_jar_roots": jar("3f7a6c 5a9a86 2f5c54"), "castaway_iron": COPPER[[1]][np.zeros((16, 16), int)] * .55 + 22}
    for n, im in T.items(): Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), "RGB").save(OUT / f"{n}.png")
    print(len(T), "textures")
