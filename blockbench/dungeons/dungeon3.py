# v3 textures of the dungeon blocks (25 December 2026, players' feedback: "ugly", "lacks relief").
# Each texture is a 16 x 16 height map lit from the top left, then brought back to a colour ramp:
# the shadows lean towards blue, the lights towards beige.
# Only the forest dungeon is redone for now (the team's choice); the other two will follow with their palette.
# Run from the root: python blockbench/dungeons/dungeon3.py  -> blockbench/dungeons/textures_v3
from pathlib import Path
import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent / "textures_v3"


def ramp(*hexes):
    return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in hexes]


THEMES = {
    "foret": dict(
        stone=ramp("191c28", "272c39", "394049", "4c555d", "626c70", "7a847d", "959c8d", "b3b69e", "d0cfb4"),
        vein=ramp("23202a", "38333b", "4f4849", "6a615b", "857b6d", "a09681", "bdb497"),
        growth=ramp("1b2c24", "2a472d", "416a36", "668f43", "93b556"),
        glow=ramp("0d3f57", "17708f", "2fb0cc", "7deaff", "e8ffff")),
}


class Tex:
    """h: height; tone: shade offset; mat: material; lum: forced level (glows)."""

    def __init__(self, th, wrap=True, *, smooth_stone=False):
        self.th, self.wrap, self.smooth_stone = th, wrap, smooth_stone
        self.h = np.zeros((16, 16)); self.tone = np.zeros((16, 16))
        self.mat = np.full((16, 16), "stone", dtype=object); self.fix = np.full((16, 16), -1)

    def near(self, dy, dx):
        if self.wrap:
            return np.roll(self.h, (-dy, -dx), (0, 1))
        p = np.pad(self.h, 1, mode="edge")
        return p[1 + dy:17 + dy, 1 + dx:17 + dx]

    def image(self, base=None):
        base = {"stone": 4.0, "vein": 3.0, "growth": 2.0, "glow": 2.0} | (base or {})
        h = self.h
        up, down, left, right = (np.clip(h - self.near(*d), -2, 2) for d in ((-1, 0), (1, 0), (0, -1), (0, 1)))
        diag = np.clip(self.near(-1, -1) - h, 0, 2)
        # edges: light at the top and left, dark at the bottom and right; hollows: darkened by what stands above them
        lv = 1.25 * np.clip(up, 0, 2) + .6 * np.clip(left, 0, 2) - 1.1 * np.clip(down, 0, 2) - .6 * np.clip(right, 0, 2)
        lv += 1.15 * np.clip(up, -2, 0) + .6 * np.clip(left, -2, 0) + .2 * np.clip(down, -2, 0) + .1 * np.clip(right, -2, 0) - .25 * diag
        lv += self.tone
        lv[(h < .05) & (self.mat == "stone")] -= .9          # bottom of the joints
        out = np.zeros((16, 16, 4), np.uint8); out[..., 3] = 255
        for y in range(16):
            for x in range(16):
                m = self.mat[y, x]; r = self.th[m]
                level = max(0, min(len(r) - 1, base[m] + lv[y, x]))
                if self.smooth_stone and m == "stone" and self.fix[y, x] < 0:
                    # Intermediate shades of the same palette, without smoothing the pixels.
                    lo = int(np.floor(level)); hi = min(len(r) - 1, lo + 1)
                    out[y, x, :3] = np.round(np.array(r[lo]) * (1 - (level - lo))
                                             + np.array(r[hi]) * (level - lo)).astype(np.uint8)
                else:
                    i = self.fix[y, x] if self.fix[y, x] >= 0 else int(round(base[m] + lv[y, x]))
                    out[y, x, :3] = r[max(0, min(len(r) - 1, i))]
        return Image.fromarray(out, "RGBA")


def rng(s):
    return np.random.default_rng(s)


def grain(t, r, mask, n, amount=.55):
    """Wear in small patches of 2 to 4 pixels, not as pixel-by-pixel noise."""
    for _ in range(n):
        y, x = int(r.integers(16)), int(r.integers(16)); k = amount * r.choice([-1, -1, 1])
        for dy, dx in [(0, 0), (0, 1), (1, 0), (1, 1), (0, 2)][:int(r.integers(2, 5))]:
            q = ((y + dy) % 16, (x + dx) % 16)
            if mask[q]:
                t.tone[q] = k


def block(t, x0, y0, w, h, tone=0., height=1., chip=()):
    """A cut stone: bevelled edge, chipped corners."""
    ys = [(y0 + i) % 16 for i in range(h)]; xs = [(x0 + i) % 16 for i in range(w)]
    for y in ys:
        for x in xs:
            t.h[y, x] = height; t.tone[y, x] = tone
    if h > 4:  # rounded face: light towards the top, dark towards the bottom
        for x in xs:
            t.tone[ys[1], x] += .35; t.tone[ys[-2], x] -= .55
    corners = {"a": (ys[0], xs[0]), "b": (ys[0], xs[-1]), "c": (ys[-1], xs[0]), "d": (ys[-1], xs[-1])}
    for c in chip:
        t.h[corners[c]] = height * .35


def bricks(th, v=0):
    t = Tex(th); r = rng(100 + v)
    # two courses of 8 px, joints one pixel deep; the variants keep the same joints at the edges of the block
    split = [(8, 8), (6, 9), (9, 7)][v]
    block(t, 0, 0, 15, 7, tone=[.15, -.25, .3][v], chip=["bc", "ad", "d"][v])
    block(t, 8, 8, split[0] + 0 - 1, 7, tone=[-.45, .1, -.2][v], chip=["d", "a", "bc"][v])
    block(t, 8 + split[0], 8, 16 - split[0] - 1, 7, tone=[.35, -.4, .1][v], chip=["a", "c", "d"][v])
    grain(t, r, t.h == 1, 9)
    return t


def moss(t, r, spots):
    for y, x, n in spots:
        for _ in range(n):
            q = (y % 16, x % 16)
            t.mat[q] = "growth"; t.h[q] = max(t.h[q], .8) + .3; t.tone[q] = r.choice([-.6, 0, .6])
            if r.random() < .65: x += int(r.choice([-1, 1]))
            else: y += 1


def bricks_moss(th, v, *, mossy=True):
    """Ordinary bricks: common join, marked bevels and discreet grain.

    Common base for the normal, cracked and rooted bricks.
    The variants change only the inside: neither the outline nor the
    shadows of the joins may depend on the random draw of the neighbouring block.
    """
    t = Tex(th, smooth_stone=True)
    block(t, 0, 0, 15, 7, height=.95)
    # This stone crosses the edge of the cube; a single joint, shifted by 8 px.
    block(t, 8, 8, 15, 7, height=.95)
    # The relief stays close to the original drawing; only the profile at the joins
    # is common. Inner chips may vary without cutting a stone.
    for q in ((0, 0), (6, 14), (8, 8), (14, 6)):
        t.h[q] = .40
    grain(t, rng(810), t.h > .3, 22, amount=.22)
    # Even the stone that crosses the edge keeps the same base shade.
    # The variations and the moss stay inside a border of 3 px.
    yy, xx = np.mgrid[0:16, 0:16]
    interior = (xx >= 3) & (xx <= 12) & (yy >= 3) & (yy <= 12)
    common = [a.copy() for a in (t.h, t.tone, t.mat, t.fix)]
    grain(t, rng(820 + v), interior & (t.h > .3), 16, amount=.28)
    for y, x in (((3, 5), (11, 10)), ((4, 10), (12, 4)), ((3, 11), (11, 3)))[v]:
        t.h[y, x] = .60
        t.tone[y, x] -= .16
    t.h[6, (11, 4, 10)[v]] = .40
    if mossy and v == 1: moss(t, rng(5), [(6, 4, 5)])
    if mossy and v == 2: moss(t, rng(9), [(11, 10, 5)])
    return restore_brick_rim(t, common)


def restore_brick_rim(t, common, *, margin=3):
    """Keeps the edge and its shadows compatible; large patterns have a margin of 2 px."""
    yy, xx = np.mgrid[0:16, 0:16]
    interior = (xx >= margin) & (xx < 16 - margin) & (yy >= margin) & (yy < 16 - margin)
    for a, ref in zip((t.h, t.tone, t.mat, t.fix), common):
        a[~interior] = ref[~interior]
    return t


def cracked(th, v=0):
    t = bricks_moss(th, v, mossy=False)
    common = [a.copy() for a in (t.h, t.tone, t.mat, t.fix)]
    path = [[(0, 5), (1, 5), (2, 6), (3, 6), (3, 7), (4, 8), (5, 8), (6, 9), (7, 9), (8, 9), (9, 10), (10, 10), (10, 11), (11, 12), (12, 12), (13, 13), (4, 5), (5, 4), (5, 3), (11, 9), (12, 8)],
            [(1, 11), (2, 11), (3, 10), (4, 10), (4, 9), (5, 8), (6, 8), (7, 7), (8, 6), (9, 6), (10, 5), (11, 5), (11, 4), (12, 3), (13, 3), (4, 12), (5, 13), (10, 8), (10, 9)]][v % 2]
    # Long branches make the crack readable from a distance.
    branches = [[(5, 2), (11, 8), (12, 7), (13, 6)],
                [(11, 10), (12, 11), (13, 12)]][v % 2]
    for q in path + branches: t.h[q] = -.2; t.tone[q] = -1.2
    # a chip of stone gone, deeper than the face
    for q in ([(12, 13), (12, 14), (13, 14), (13, 12), (14, 13), (14, 14), (11, 13)] if v % 2 == 0 else [(0, 11), (0, 12), (0, 10), (1, 12), (1, 10), (2, 12)]):
        t.h[q] = .25; t.tone[q] = -.3
    return restore_brick_rim(t, common, margin=2)


def rooted(th, v=0):
    """Vertical root with matt bark, tileable from bottom to top."""
    # Matt bark: brown hollows, warm fibres and rare glints, without a white centre.
    theme = th | {"vein": ramp("413b35", "4d453a", "5b4f40", "6a5a47", "796853", "88775f", "98876e")}
    t = bricks_moss(theme, 0 if v == 0 else 2, mossy=False)
    common = [a.copy() for a in (t.h, t.tone, t.mat, t.fix)]
    # A vertical growth with a few long deviations, without oscillation.
    paths = [[7, 7, 7, 7, 6, 6, 6, 6, 6, 6, 7, 7, 7, 7, 7, 7],
             [7, 7, 7, 8, 8, 8, 8, 8, 7, 7, 7, 7, 7, 7, 7, 7]]
    widths = [[2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 3, 3, 2, 2],
              [2, 2, 3, 3, 2, 3, 3, 2, 3, 2, 3, 3, 2, 2, 2, 2]]
    for y, (x, w) in enumerate(zip(paths[v], widths[v])):
        for k in range(w):
            t.mat[y, x + k] = "vein"
            # Low relief. The light model does not add a black outline.
            t.h[y, x + k] = 1.18 if y != 7 else .70
            t.fix[y, x + k] = ([3, 2] if w == 2 else [3, 4, 2])[k] if y != 7 else 2
        # Localised touches of bark rather than a continuous light border.
        if y in ((3, 4, 10, 11) if v == 0 else (4, 5, 11, 12)):
            t.fix[y, x] = 4
        # Short lengthwise furrows, not noise on every pixel.
        if w == 3 and y in ((3, 4, 8, 9) if v == 0 else (5, 6, 10, 11)):
            t.fix[y, x + 1] = 2
        if y in ((5, 12) if v == 0 else (3, 11)):
            t.fix[y, x] = 5
        # Soft, discontinuous contact with the stone, without a uniform black outline.
        if 2 <= y <= 13 and y not in (6, 7, 11) and t.mat[y, x + w] == "stone":
            t.tone[y, x + w] -= .16

    branches = [[[(5, 6), (6, 5), (7, 5), (8, 4), (9, 4), (10, 3)],
                 [(10, 8), (10, 9), (11, 10), (12, 11)]],
                [[(4, 9), (4, 10), (5, 11), (6, 11), (7, 12)],
                 [(9, 7), (10, 6), (11, 5), (12, 5), (13, 4)]]][v]
    for branch in branches:
        for i, (y, x) in enumerate(branch):
            if t.mat[y, x] == "vein":
                continue
            t.mat[y, x] = "vein"
            t.h[y, x] = 1.10 if y != 7 else .50
            t.fix[y, x] = 3 if i < 2 else 2 if i < len(branch) - 1 else 1
            if y == 7:
                t.fix[y, x] = 1

    # A few discreet imprints give an impression of inlay.
    for y, x in (((5, 5), (10, 9)), ((5, 10), (11, 6)))[v]:
        if t.mat[y, x] == "stone":
            t.h[y, x] = .82
            t.tone[y, x] -= .18

    # As in game, the stone keeps its joins and the root crosses
    # only the top/bottom, in a corridor common to both variants.
    painted = [a.copy() for a in (t.h, t.tone, t.mat, t.fix)]
    restore_brick_rim(t, common, margin=2)
    for a, ref in zip((t.h, t.tone, t.mat, t.fix), painted):
        a[:2, 7:10] = ref[:2, 7:10]
        a[14:, 7:10] = ref[14:, 7:10]
    t.h[[0, 1, 14, 15], 7:9] = 1.18
    t.fix[[0, 1, 14, 15], 7] = 3
    t.fix[[0, 1, 14, 15], 8] = 2
    return t


def tiles(th, v=0):
    t = Tex(th); r = rng(200 + v)
    tones = [(.3, -.5, -.4, .15), (-.45, .2, .4, -.25), (.1, -.3, -.6, .35)][v]
    for i, (y, x) in enumerate([(0, 0), (0, 8), (8, 0), (8, 8)]):
        block(t, x, y, 7, 7, tone=tones[i], chip=[("d",), ("a",), ("b",), ("c",)][(i + v) % 4])
    grain(t, r, t.h == 1, 7, .45)
    if v == 2:  # a tile sunken and split
        t.h[8:15, 0:7] = np.where(t.h[8:15, 0:7] > .5, .55, t.h[8:15, 0:7])
        for q in [(8, 4), (9, 4), (10, 3), (11, 3), (12, 2), (13, 2), (14, 1)]: t.h[q] = 0; t.tone[q] = -.8
    return t


def paving(th, v=0):
    t = Tex(th); r = rng(300 + v)
    if v == 0: block(t, 0, 0, 15, 15, chip="abcd")
    elif v == 1: block(t, 0, 0, 15, 9, tone=.2, chip="ad"); block(t, 0, 10, 8, 5, tone=-.35, chip="c"); block(t, 9, 10, 6, 5, tone=.05, chip="bd")
    else: block(t, 0, 0, 6, 15, tone=-.3, chip="ac"); block(t, 7, 0, 8, 7, tone=.3, chip="b"); block(t, 7, 8, 8, 7, tone=0, chip="d")
    grain(t, r, t.h == 1, 12, .5)
    if v == 0:  # impact and thin crack
        for q in [(4, 10), (5, 10), (5, 11), (6, 12), (7, 12), (8, 13)]: t.h[q] = .55
    return t


def smooth(th, v=0):
    t = Tex(th); r = rng(400 + v)
    block(t, 0, 0, 16, 16, height=1); t.h[15, :] = .45; t.h[:, 15] = .6
    grain(t, r, t.h == 1, 8, .6)
    return t


def pillar(th, v=0):
    """Fluted shaft: nothing horizontal, the stacked blocks form a single column."""
    t = Tex(th); r = rng(500 + v)
    prof = [1.0, 2, 2, .9, .3, .9, 2, 2, 2, 2, .9, .3, .9, 2, 2, 1.0]
    lv = [2.2, 5.6, 6.0, 3.6, 1.0, 1.9, 5.0, 6.4, 5.8, 4.2, 2.6, .8, 1.8, 4.6, 4.0, 1.6]
    for x in range(16):
        t.h[:, x] = 1; t.tone[:, x] = lv[x] - 4
    for _ in range(7):
        x = int(r.choice([1, 2, 6, 7, 8, 9, 13, 14])); y = int(r.integers(16)); n = int(r.integers(2, 5))
        for i in range(n): t.tone[(y + i) % 16, x] -= .8
    if v == 1:  # chip of stone and crystal caught in the fluting
        for y, i in ((5, 1), (6, 2), (7, 3), (8, 4), (9, 3), (10, 2), (11, 1)): t.mat[y, 11] = "glow"; t.fix[y, 11] = i
        for y, i in ((7, 1), (8, 2), (9, 1)): t.mat[y, 12] = "glow"; t.fix[y, 12] = i
        for q in ((3, 6), (3, 7), (4, 7)): t.tone[q] = -2.2
        for q in ((5, 7), (4, 6)): t.tone[q] = 3
    return t


def pillar_top(th):
    t = Tex(th, wrap=False); yy, xx = np.mgrid[0:16, 0:16]; m = np.hypot(xx - 7.5, yy - 7.5); s = np.maximum(abs(xx - 7.5), abs(yy - 7.5))
    t.h[:] = 1; t.h[s > 7] = .6
    t.h[(m <= 6.4)] = .4; t.h[m <= 5.2] = 1.2; t.h[m <= 3.2] = .5; t.h[m <= 1.6] = 1
    t.fix[7:9, 7:9] = [[7, 6], [5, 4]]
    return t


FRAME = 2


def frame(th):
    """Protruding frame of the chiseled blocks and the lamps; only the 2 px edge is seen, the back is another element of the model."""
    t = Tex(th, wrap=False)
    s = np.minimum(np.minimum(*np.mgrid[0:16, 0:16]), 15 - np.maximum(*np.mgrid[0:16, 0:16]))
    t.h[:] = 1; t.h[s >= FRAME] = 0
    t.tone[0, :] += .9; t.tone[:, 0] += .4; t.tone[15, :] -= .9; t.tone[:, 15] -= .5
    for c in ((0, 0), (0, 15), (15, 0), (15, 15)):  # corner studs
        t.tone[c] = 1.2
    for q in ((0, 6), (1, 7), (15, 10), (9, 0), (4, 15)): t.tone[q] -= .9
    return t


TREE = ["................",
        "................",
        "................",
        "...#..#..#..#...",
        "...#..#..#..#...",
        "...##.#..#.##...",
        "....###..###....",
        "......#++#......",
        ".....#+**+#.....",
        ".....#+**+#.....",
        "......#++#......",
        ".......##.......",
        "......####......",
        "................",
        "................",
        "................"]


def chiseled(th):
    """The dungeon's dead tree, its crystal heart: carved in the stone at the back of a frame."""
    t = frame(th)
    for y in range(16):
        for x in range(16):
            c = TREE[y][x]
            if not (FRAME <= x < 16 - FRAME and FRAME <= y < 16 - FRAME): continue
            t.tone[y, x] = -1.3
            if c == "#": t.h[y, x] = 1; t.tone[y, x] = 1.2
            elif c == "+": t.mat[y, x] = "glow"; t.fix[y, x] = 2
            elif c == "*": t.mat[y, x] = "glow"; t.fix[y, x] = 4 if (y, x) == (8, 7) else 3
    return t


def lamp(th):
    """Faceted crystal behind a stone frame."""
    t = frame(th)
    for y in range(FRAME, 16 - FRAME):
        for x in range(FRAME, 16 - FRAME):
            u, v = x - 7.5, y - 7.5
            t.mat[y, x] = "glow"
            d = abs(u) + abs(v)
            if d < 2.5: i = 4
            elif d < 6.2: i = 4 if (u < 0 and v < 0) else 3 if (v < 0 or u < 0) else 2
            elif d < 7.2: i = 3 if v < 0 else 1
            else: i = 2 if (u + v < 0) else 1
            t.fix[y, x] = i
    return t


# Common blocks, seen in the first dungeon: dark iron, worn brass, violet rift crystal
COMMON = dict(
    stone=ramp("0e0b16", "181423", "252033", "352e45", "483f5a", "5f5472", "7a6e8c", "9c90ab", "c2b8cc"),
    vein=ramp("2c1a12", "4d3018", "7a5226", "a87a3a", "cfa455", "ecca7c", "fff0b8"),
    growth=ramp("22192c", "33263f", "473653", "5f4a6a", "7c6586"),
    glow=ramp("3a1266", "6a25ab", "a34be8", "d69bff", "fbeaff"))


def mechanism(state):
    """Cogwheel set at the back of a frame; teeth are missing when it is broken."""
    t = frame(COMMON); yy, xx = np.mgrid[0:16, 0:16]; u, v = xx - 7.5, yy - 7.5; m = np.hypot(u, v); a = np.degrees(np.arctan2(v, u)) % 45
    inside = (np.maximum(abs(u), abs(v)) < 6); t.tone[inside] = -1.4
    gear = inside & ((m < 4.6) | ((m < 6.6) & ((a < 13) | (a > 32))))
    if state == "broken": gear &= ~((u > .5) & (v < -.5) & (u - v > 4.5))
    t.h[gear] = 1.1; t.mat[gear] = "vein" if state != "broken" else "growth"; t.tone[gear] = 0
    ring = (m < 3.4); t.h[ring] = .5; t.tone[ring & gear] = -1
    hub = m < 2.3
    if state == "powered":
        t.mat[hub] = "glow"; t.fix[hub] = 2; t.fix[7:9, 7:9] = 4; t.fix[6, 7:9] = 3; t.fix[7:9, 6] = 3
    elif state == "repaired":
        t.h[hub] = 1.4; t.tone[hub] = .4; t.mat[7:9, 7:9] = "glow"; t.fix[7:9, 7:9] = 1
    else:
        t.h[hub] = .1; t.mat[hub] = "stone"; t.tone[hub] = -2
        for q in ((9, 4), (10, 5), (11, 5), (5, 5), (4, 6)): t.h[q] = .1; t.tone[q] = -1.6
    return t


def door():
    """Plate of the great door: chamfered panel and rivets, crystal seal."""
    t = Tex(COMMON); block(t, 0, 0, 15, 15, height=1, tone=-.4)
    yy, xx = np.mgrid[0:16, 0:16]; d = abs(xx - 7) + abs(yy - 7)
    t.h[d <= 8] = .4; t.tone[d <= 8] = -1; t.h[d <= 6] = 1.2; t.tone[d <= 6] = 0
    t.h[d <= 3] = .3; t.tone[d <= 3] = -1.5
    for y in range(16):
        for x in range(16):
            if d[y, x] <= 2: t.mat[y, x] = "glow"; t.fix[y, x] = 4 if d[y, x] == 0 else 3 if (x < 7 or y < 7) else 1 if d[y, x] == 2 else 2
    for y, x in ((1, 1), (1, 12), (12, 1), (12, 12)):
        t.mat[y:y + 2, x:x + 2] = "vein"; t.fix[y:y + 2, x:x + 2] = [[5, 3], [3, 1]]
    return t


def door_open():
    im = np.array(door().image()); yy, xx = np.mgrid[0:16, 0:16]
    s = np.minimum(np.minimum(yy, xx), np.minimum(15 - yy, 15 - xx)); im[s >= 2] = 0
    edge = (s == 1); im[edge, :3] = COMMON["glow"][2]; im[(s == 1) & ((yy + xx) % 5 == 0), :3] = COMMON["glow"][3]
    return Image.fromarray(im, "RGBA")


def generator():
    """Iron cage with rounded bars around a rift shard."""
    t = Tex(COMMON, wrap=False); solid = np.zeros((16, 16), bool)
    for k in (0, 1, 14, 15): solid[k, :] = solid[:, k] = True
    for k in (5, 10): solid[:, k] = True
    solid[7, :] = solid[8, :] = True
    t.h[solid] = 1; t.h[7:9, :] = 1.5
    for y, x in ((0, 0), (0, 14), (14, 0), (14, 14), (7, 5), (7, 10)):
        t.mat[y:y + 2, x:min(16, x + 2)] = "vein"
    im = np.array(t.image()); yy, xx = np.mgrid[0:16, 0:16]; d = abs(xx - 7.5) + abs(yy - 7.5) * .8
    for y in range(16):
        for x in range(16):
            if not solid[y, x]:
                if d[y, x] < 4.6: im[y, x, :3] = COMMON["glow"][3 if x < 8 and y < 8 else 2 if d[y, x] < 3.4 else 1]
                else: im[y, x] = 0
    return Image.fromarray(im, "RGBA")


def commons():
    T = {f"mecanisme_{fr}": mechanism(s).image() for fr, s in (("casse", "broken"), ("repare", "repaired"), ("alimente", "powered"))}
    return T | {"porte_finale_scellee": door().image(), "porte_finale_ouverte": door_open(), "generateur_de_creatures": generator()}


def build(k):
    th = THEMES[k]; T = {}
    for v in range(3):
        T[f"briques_{k}_{v}"] = bricks_moss(th, v).image()
        T[f"tuiles_{k}_{v}"] = tiles(th, v).image({"stone": 3.8})
        T[f"dallage_{k}_{v}"] = paving(th, v).image({"stone": 4.3})
    for v in range(2):
        T[f"briques_fissurees_{k}_{v}"] = cracked(th, v).image()
        T[f"briques_speciales_{k}_{v}"] = rooted(th, v).image()
        T[f"pierre_lisse_{k}_{v}"] = smooth(th, v).image({"stone": 4.2})
        T[f"pilier_{k}_{v}"] = pillar(th, v).image()
    T[f"pilier_{k}_dessus"] = pillar_top(th).image()
    T[f"briques_ciselees_{k}"] = chiseled(th).image()
    T[f"lampe_{k}"] = lamp(th).image()
    return T


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    T = commons()
    for k in THEMES: T |= build(k)
    for n, im in T.items(): im.save(OUT / f"{n}.png")
    print(len(T), "textures")
