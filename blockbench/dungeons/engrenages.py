# Cogs of the central temple of the reef dungeon (1 January 2027, asked by the team): painted faces of the three cogs, worn edge, arrows, item icons.
# A cog's image is the whole wheel seen from the front, one pixel per model pixel; the outlines below are shared with tools/make_reef_cogs.py.
# Run from the root: python blockbench/dungeons/engrenages.py  -> blockbench/dungeons/textures_engrenages
from pathlib import Path

import numpy as np
from PIL import Image

import recifs

BRONZE, FAIENCE, PATINA, PEARL, STONE = (np.array(p) for p in (recifs.BRONZE, recifs.FAIENCE, recifs.PATINA, recifs.PEARL, recifs.STONE))

OUT = Path(__file__).resolve().parent / "textures_engrenages"
# radius where two cogs meet (px), teeth, image side, outside of the rim (hollow of the teeth), inside of the rim, spokes, middle ring, hub
COGS = {"small": dict(r=16, teeth=8, side=48, root=12.5, rim=8.8, spokes=0, ring=None, hub=4.6),
        "medium": dict(r=32, teeth=16, side=80, root=28.5, rim=22.5, spokes=4, ring=None, hub=8),
        "large": dict(r=48, teeth=24, side=112, root=44.5, rim=37, spokes=6, ring=(25, 20.5), hub=11)}
TIP = 3.2                                                # how far a tooth goes beyond the radius


def polar(n):
    y, x = np.mgrid[0:n, 0:n] + .5 - n / 2; return np.hypot(x, y), np.arctan2(-y, x)


def spots(n, seed, share, size):
    """Smooth noise cut at a threshold: clean patches, no powder."""
    r = np.random.default_rng(seed); f = np.zeros((n, n))
    for s in (size, size / 2):
        k = int(n / s) + 3; g = r.random((k, k)); q = (np.arange(n) / s); i = q.astype(int); t = q - i; t = t * t * (3 - 2 * t)
        row = g[i][:, i] * (1 - t)[None] + g[i][:, i + 1] * t[None]; nxt = g[i + 1][:, i] * (1 - t)[None] + g[i + 1][:, i + 1] * t[None]; f += (row * (1 - t)[:, None] + nxt * t[:, None]) * s
    return f > np.quantile(f, 1 - share)


def face(name):
    c = COGS[name]; n = c["side"]; d, a = polar(n); r = np.random.default_rng(len(name)); lv = np.full((n, n), 3)
    lv += (r.random((n, n)) < .1); lv -= (r.random((n, n)) < .08)
    root, rim, hub = c["root"], c["rim"], c["hub"]
    teeth = d > root; lv[teeth] = 4; lv[d > c["r"] + 1] = 5; lv[(d > root) & (d < root + 1.2)] = 2           # teeth polished by use, dark at their foot
    mid = (root + rim) / 2; outer = (d <= root) & (d > mid - .5); lv[outer] = np.where(lv[outer] > 3, 6, 5); lv[(d <= mid - .5) & (d > mid - 1.5)] = 2          # the raised half of the rim is the bright one
    near = lambda count: np.abs((a * count / (2 * np.pi) + .5) % 1 - .5) * 2 * np.pi * d / count
    if name != "small": lv[outer & (near(c["teeth"] / 2) < .9)] = 2                                              # joints between the cast pieces
    body = d <= rim
    if name == "small": rib = near(4); lv[body] = 1; lv[body & (rib < 1.6)] = 4; lv[body & (d > rim - .9)] = 2           # solid disc: a cross on faience
    if c["ring"]: o, i = c["ring"]; lv[(d <= o) & (d > i)] = 5; lv[(d <= i + 1) & (d > i)] = 3; lv[(d <= o) & (d > i) & (near(12) < .8)] = 2
    y, x = np.mgrid[0:n, 0:n] + .5 - n / 2; sq = np.maximum(abs(x), abs(y)); cap = hub * .55
    lv[d <= hub] = 4; lv[(d <= hub) & (d > hub - 1.1)] = 5; lv[(d <= cap + 1) & (d > cap)] = 2; lv[d <= cap] = 5; lv[sq < (2 if name == "small" else 3)] = 6; lv[sq < (1 if name == "small" else 2)] = 1           # end of the square pin
    im = BRONZE[np.clip(lv, 0, 7)].astype(int)
    if name == "small": blue = body & (rib >= 1.6) & (d > hub); im[blue] = FAIENCE[np.where(d > rim - 1.2, 1, 2)[blue]]
    # sunk for a long time: verdigris in patches, rather in the hollows than on the worn parts
    green = spots(n, 7 + n, .2, 10) & (lv < 6) & (d > hub) & ~(teeth & (d > c["r"])); edge = green & ~np.roll(green, 1, 0); im[green] = PATINA[1 + (r.random((n, n)) < .35)][green]; im[edge] = PATINA[3]
    k = 0                                                 # a few barnacles on the rim
    while k < {"small": 2, "medium": 5, "large": 9}[name]:
        t, q = r.random() * 2 * np.pi, r.uniform(rim + 1.5, root - 1.5); j, i = int(n / 2 - q * np.sin(t)), int(n / 2 + q * np.cos(t)); im[j:j + 2, i:i + 2] = STONE[6]; im[j + 1, i + 1] = STONE[2]; im[j, i] = STONE[8]; k += 1
    return im


def edge():
    """Thickness of the cogs: worn arrises, dull middle, drips of verdigris."""
    y, x = np.mgrid[0:16, 0:16]; lv = np.select([y % 8 == 0, y % 8 == 7], [5, 2], 3); r = np.random.default_rng(3); im = BRONZE[lv].astype(int)
    g = spots(16, 5, .2, 5) & (y % 8 > 0) & (y % 8 < 7); im[g] = PATINA[1 + (r.random((16, 16)) < .4)][g]; return im


SIGN = ("............", "......#.....", "......##....", "......###...", ".########...", ".#########..", ".##########.", ".#########..", ".########...", "......###...", "......##....", "......#.....")


def arrow(right):
    """Arrow set in the wall: same frame as the carved bricks, faience ground, bronze arrow lit from the top left on both sides."""
    im = np.zeros((16, 16, 3), int); y, x = np.mgrid[0:16, 0:16]; e = np.minimum(np.minimum(x, y), np.minimum(15 - x, 15 - y)); im[:] = FAIENCE[1]
    im[e == 0] = STONE[5]; im[0] = STONE[7]; im[1:15, 0] = STONE[6]; im[15] = STONE[3]; im[1:16, 15] = STONE[3]; inner = e == 1; im[inner] = STONE[4]; im[1, 1:15] = STONE[2]; im[1:15, 1] = STONE[2]; im[14, 2:15] = STONE[6]; im[2:15, 14] = STONE[6]
    m = np.array([[c == "#" for c in row] for row in SIGN]); m = m if right else m[:, ::-1]; g = np.zeros((16, 16), bool); g[2:14, 2:14] = m
    low = np.roll(np.roll(g, 1, 0), 1, 1) & ~g & (e > 1); im[low] = FAIENCE[0]; im[g] = BRONZE[5]; im[g & ~np.roll(g, 1, 0)] = BRONZE[7]; im[g & ~np.roll(g, -1, 0)] = BRONZE[3]
    for j, i in ((11, 12), (12, 11), (3, 3)):
        if not g[j, i]: im[j, i] = PATINA[2]
    return im


# one quarter of each icon; the others are mirrored (the odd ones share their middle row). o: heart, c: faience
QUARTER = {"small": ("...##", ".#.##", "..###", "###cc", "###co"), "medium": (".....##", ".##.###", ".######", "..##..#", ".##...#", "###..##", "######o"),
           "large": ("......##", "..##.###", ".#######", ".####..#", "..##...#", ".##..###", "###..#oo", "######oo")}


def icon(name):
    """16 x 16: sizes 9, 13 and 16 pixels, and a different heart for each: faience disc, dark pin, glowing pearl."""
    q = np.array([list(r) for r in QUARTER[name]]); cut = 0 if name == "large" else 1; g = np.concatenate([q, q[:len(q) - cut][::-1]]); g = np.concatenate([g, g[:, :q.shape[1] - cut][:, ::-1]], 1); n = len(g); o = (16 - n) // 2
    m = np.full((16, 16), "."); m[o:o + n, o:o + n] = g; solid = m != "."; im = np.zeros((16, 16, 4), np.uint8); y, x = np.mgrid[0:16, 0:16]; lit = x + y < 2 * o + n
    up, left, down, right = (~np.roll(solid, k, ax) & solid for k, ax in ((1, 0), (1, 1), (-1, 0), (-1, 1))); lv = np.where(lit, 5, 4); lv[left & lit] = 6; lv[up] = 6; lv[right & ~up] = 3; lv[down & ~up] = 2; lv[up & down] = 4; im[..., :3] = BRONZE[lv]
    im[m == "c", :3] = FAIENCE[3]; im[(m == "c") & lit, :3] = FAIENCE[4]; im[m == "o", :3] = BRONZE[1] if name != "large" else PEARL[3]
    if name == "large": im[7, 7, :3] = PEARL[4]; im[8, 8, :3] = PEARL[2]
    for j, i in {"small": ((10, 5),), "medium": ((11, 3), (12, 4), (3, 11)), "large": ((13, 12), (13, 11), (3, 2), (4, 2), (11, 2))}[name]:
        if solid[j, i]: im[j, i, :3] = PATINA[2]
    im[..., 3] = solid * 255; return im


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True); T = {**{f"reef_cog_{n}": face(n) for n in COGS}, "reef_cog_edge": edge(), "reef_cog_arrow_right": arrow(True), "reef_cog_arrow_left": arrow(False)}
    for n, im in T.items(): Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), "RGB").save(OUT / f"{n}.png")
    (OUT / "item").mkdir(exist_ok=True)
    for n in COGS: Image.fromarray(icon(n), "RGBA").save(OUT / f"item/reef_cog_{n}.png")
    print(len(T) + 3, "textures")
