# Textures of the abyss dungeon (30 December 2026, asked by the team: the building first, textures made "by feel", to be reworked with the
# complete dungeon). Same method as dungeon3.py: height map lit from above, ramps of a few tones.
# Run from the root: python blockbench/dungeons/abime.py  -> blockbench/dungeons/textures_abime
from pathlib import Path
import sys
import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import dungeon3 as D  # noqa: E402
from dungeon3 import Tex, block, frame, grain, ramp, rng  # noqa: E402

OUT = Path(__file__).resolve().parent / "textures_abime"
GAME = Path(__file__).resolve().parents[2] / "src/main/resources/assets/therift/textures/block"

ABYSS = dict(
    stone=ramp("0f0b1c", "1a1430", "271e42", "352a56", "453868", "57487c", "6b5a90", "8371a6", "a08fc0"),
    vein=ramp("2a0b2c", "4c1347", "7a1f66", "b03a88", "de68ae", "ff9fd6", "ffd9f2"),
    growth=ramp("1a0d22", "2b1234", "44184a", "652560", "8c3a78"),
    glow=ramp("3a1266", "6d28b4", "a64bee", "d98fff", "fdeaff"))
FLESH = dict(
    stone=ramp("140a1e", "20102e", "2f1740", "402052", "552c67", "6c3a7d", "854b94", "a263ad", "c382c8"),
    vein=ramp("5a1846", "8a2a68", "bb4488", "e06aaa", "f795c8", "ffc2e2", "ffe6f4"),
    growth=ramp("1a0d22", "2b1234", "44184a", "652560", "8c3a78"),
    glow=ramp("8a2ad0", "b65cf5", "dd95ff", "f5ccff", "ffffff"))


def yx():
    return np.mgrid[0:16, 0:16]


def oozing(v):
    """Bricks with nerves running through them: the same corridor at the top and bottom so that two blocks join."""
    t = D.bricks_moss(ABYSS, v, mossy=False)
    main = [[7, 7, 6, 6, 5, 5, 6, 7, 8, 8, 9, 9, 8, 8, 7, 7], [7, 7, 8, 9, 9, 8, 8, 7, 6, 5, 5, 6, 6, 7, 7, 7]][v]
    for y, x in enumerate(main):
        for k, i in ((0, 3), (1, 2)):
            t.mat[y, x + k] = "vein"; t.h[y, x + k] = 1.15; t.fix[y, x + k] = i
    for y, x, n, s in ([(4, 4, 4, -1), (10, 11, 4, 1)], [(3, 11, 4, 1), (10, 4, 3, -1)])[v]:
        for k in range(n):
            q = (y + k // 2, x + s * k)
            t.mat[q] = "vein"; t.h[q] = 1.1; t.fix[q] = 2 if k < n - 1 else 4
    for y in (5, 11):
        t.fix[y, main[y]] = 4
    return t


EYE = ["................",
       "................",
       "................",
       "................",
       ".....######.....",
       "...##------##...",
       "..#---+**+---#..",
       "..#--+*@@*+--#..",
       "..#--+*@@*+--#..",
       "..#---+**+---#..",
       "...##------##...",
       ".....######.....",
       "................",
       "................",
       "................",
       "................"]


def chiseled():
    """The dungeon's eye, carved at the back of a frame."""
    t = frame(ABYSS)
    for y in range(2, 14):
        for x in range(2, 14):
            c = EYE[y][x]; t.tone[y, x] = -1.3
            if c == "#": t.h[y, x] = 1; t.tone[y, x] = 1.2
            elif c == "-": t.h[y, x] = .3; t.tone[y, x] = .2
            elif c == "+": t.mat[y, x] = "glow"; t.fix[y, x] = 1
            elif c == "*": t.mat[y, x] = "glow"; t.fix[y, x] = 2
            elif c == "@": t.mat[y, x] = "glow"; t.fix[y, x] = 4
    return t


def pillar_end(top):
    """Base or capital: horizontal mouldings above or below the shaft."""
    t = Tex(ABYSS, wrap=False)
    rows = [(0, 1.6, 2), (1, 1.4, 1), (2, 1.1, 0), (3, .3, -1.6), (4, 1.2, .6), (5, 1.2, 0), (6, .4, -1.4)]
    lv = [2.2, 5.6, 6.0, 3.6, 1.0, 1.9, 5.0, 6.4, 5.8, 4.2, 2.6, .8, 1.8, 4.6, 4.0, 1.6]
    for x in range(16):
        t.h[:, x] = 1; t.tone[:, x] = lv[x] - 4.4
    for y, h, k in rows:
        yy = y if top else 15 - y
        t.h[yy, :] = h; t.tone[yy, :] = k if top else k - .4
    for x in (2, 7, 8, 13):
        yy = 5 if top else 10
        t.mat[yy, x] = "glow"; t.fix[yy, x] = 2 if x in (2, 13) else 3
    return t


def lid(v):
    """Dark flesh in soft folds; two variants, common edges."""
    t = Tex(FLESH, smooth_stone=True); yy, xx = yx()
    wave = 1.1 * np.sin((yy + 1.6 * np.sin(xx * np.pi / 8 + v * 2)) * np.pi / 4)
    t.h[:] = 1; t.tone[:] = wave - .6
    r = rng(30 + v)
    for _ in range(4):
        y, x = int(r.integers(3, 12)), int(r.integers(3, 12)); t.tone[y:y + 2, x:x + 2] += .8
    if v:
        for y, x in ((4, 5), (5, 6), (6, 6), (7, 7), (8, 7), (9, 8)):
            t.mat[y, x] = "vein"; t.fix[y, x] = 1
    return t


def rim():
    """Pink edge of the eyelid: moist ridges."""
    t = Tex(FLESH); yy, xx = yx()
    t.mat[:] = "vein"; t.h[:] = 1
    t.tone[:] = 1.3 * np.cos((xx + (yy // 8) * 4) * np.pi / 4) - .3 + .6 * np.cos(yy * np.pi / 4)
    return t


def flat(colors, spots, seed, size=2):
    """Matter of the eye: one colour, soft patches of a neighbouring tone."""
    im = np.zeros((16, 16, 4), np.uint8); im[..., 3] = 255; im[..., :3] = colors[0]; r = rng(seed)
    for _ in range(spots):
        y, x = int(r.integers(16)), int(r.integers(16)); c = colors[1 + int(r.integers(len(colors) - 1))]
        for dy in range(size):
            for dx in range(size + int(r.integers(0, 2))):
                im[(y + dy) % 16, (x + dx) % 16, :3] = c
    return Image.fromarray(im, "RGBA")


def crust(v):
    """Black crust: burnt plates, violet embers in the cracks."""
    t = Tex(dict(ABYSS, stone=ramp("07060b", "0d0b14", "15121f", "1e1a2b", "292339", "363049", "453e5a", "574f6e", "6d6487")), smooth_stone=True)
    r = rng(60 + v); pts = [(r.integers(16), r.integers(16)) for _ in range(6)]; yy, xx = yx()
    d = np.array([np.hypot((yy - p[0] + 8) % 16 - 8, (xx - p[1] + 8) % 16 - 8) for p in pts]); s = np.sort(d, 0); who = d.argmin(0)
    t.h[:] = 1; t.tone[:] = np.array([-.5, .2, -.2, .5, 0, -.8])[who]
    gap = s[1] - s[0] < 1.0
    t.h[gap] = 0; t.tone[gap] = -1
    for y, x in np.argwhere(gap):
        if (y * 5 + x * 3) % 11 < 3: t.mat[y, x] = "glow"; t.fix[y, x] = 0 if (y + x) % 2 else 1
    return t


def nerve():
    """Nerve cord: three twisted pink fibres in the flesh, joining at the top and bottom."""
    t = Tex(FLESH, smooth_stone=True); yy, xx = yx()
    t.h[:] = .7; t.tone[:] = -1.5
    for k in range(3):
        for y in range(16):
            x = 7.5 + 4.2 * np.sin(y * np.pi / 8 + k * 2 * np.pi / 3); deep = np.cos(y * np.pi / 8 + k * 2 * np.pi / 3)
            for dx in range(-1, 2):
                q = (y, int(round(x + dx)))
                if deep > -.6 or t.mat[q] == "stone":
                    t.mat[q] = "vein"; t.h[q] = 1.4 if dx == 0 else 1.1; t.fix[q] = (5 if dx == 0 else 3) if deep > .3 else (3 if dx == 0 else 2)
    return t


def nerve_top():
    t = Tex(FLESH, wrap=False); yy, xx = yx(); m = np.hypot(yy - 7.5, xx - 7.5)
    t.h[:] = .7; t.tone[:] = -1; t.h[m < 6] = 1.2
    for a in range(3):
        c = (7.5 + 3 * np.sin(a * 2.09), 7.5 + 3 * np.cos(a * 2.09)); q = np.hypot(yy - c[0], xx - c[1]) < 2.2
        t.mat[q] = "vein"; t.fix[q] = 3; q = np.hypot(yy - c[0], xx - c[1]) < 1.1; t.fix[q] = 5
    return t


def vat():
    """Glass of the vats: almost nothing, two soft sheens, so that what sleeps behind stays readable."""
    im = Image.new("RGBA", (16, 16), (206, 190, 236, 16))
    for y in range(16):
        for x, a in ((3, 34), (4, 46), (5, 30), (11, 26), (12, 20)):
            im.putpixel(((x - y // 4) % 16, y), (236, 226, 255, a))
    return im


def vat_liquid():
    """What fills the vats: a thin teal light with a few bubbles. The abyss has no other teal, so a vat is recognised from afar."""
    im = Image.new("RGBA", (16, 16), (70, 226, 206, 54))
    for x, y, a in ((2, 3, 96), (3, 3, 70), (2, 4, 70), (11, 9, 90), (6, 13, 80), (13, 1, 60), (8, 6, 54)):
        im.putpixel((x, y), (190, 255, 240, a))
    return im


def ghost():
    """Footbridge: slab of light, sharp edge, almost transparent middle."""
    im = np.zeros((16, 16, 4), np.uint8); yy, xx = yx(); s = np.minimum(np.minimum(yy, xx), 15 - np.maximum(yy, xx))
    im[...] = (196, 120, 255, 95); im[s == 1] = (225, 170, 255, 130); im[s == 0] = (250, 225, 255, 215)
    im[(abs(yy - xx) <= 0) & (s > 2)] = (235, 190, 255, 150); im[(yy + xx == 15) & (s > 2)] = (235, 190, 255, 150)
    im[7:9, 7:9] = (255, 240, 255, 230)
    return Image.fromarray(im, "RGBA")


def binding():
    """Clasp: crystal cut in facets, light edge."""
    im = np.zeros((16, 16, 4), np.uint8); im[..., 3] = 255; yy, xx = yx()
    c = [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in ("b0186e", "e23d95", "ff78bd", "ffb4dc", "fff0fa")]
    band = ((xx + yy) // 4 + (xx - yy + 16) // 8) % 4
    for i in range(4): im[band == i, :3] = c[i]
    im[(xx + yy) % 16 == 0, :3] = c[4]; im[(xx - yy) % 16 == 5, :3] = c[3]
    return Image.fromarray(im, "RGBA")


def rift_depth(n=8):
    """Inside of a rift: slow spiral on a violet-black background, animated."""
    pal = np.array([(16, 6, 32), (34, 12, 66), (70, 22, 120), (126, 44, 190), (196, 96, 246)]); yy, xx = yx(); out = np.zeros((16 * n, 16, 4), np.uint8); out[..., 3] = 255
    for f in range(n):
        a = 2 * np.pi * f / n
        s = np.sin(xx * np.pi / 8 + a) + np.sin(yy * np.pi / 8 - a) + np.sin((xx + yy) * np.pi / 8 + a)
        i = np.clip(((s + 2.4) / 1.15).astype(int), 0, 4); out[f * 16:f * 16 + 16, :, :3] = pal[i]
    return Image.fromarray(out, "RGBA")


def swallowed(name, seed):
    """Brick of another dungeon, eaten away by the abyss: a nerve climbs the block and blackens the stone around it, same corridor at the top and bottom."""
    im = np.array(Image.open(GAME / f"{name}.png").convert("RGBA"))[:16, :16].astype(float); r = rng(seed)
    dark = im[..., :3].mean(-1, keepdims=True) * np.array([.42, .28, .62]) + np.array([14, 6, 24]); out = im.copy()
    out[..., :3] = im[..., :3] * np.array([.86, .8, .95])
    path = 7.5 + 2.6 * np.sin(np.arange(16) * np.pi / 8 + seed); wide = 2.6 + 1.6 * np.sin(np.arange(16) * np.pi / 4 + seed * 2)
    for y in range(16):
        for x in range(16):
            if abs(x - path[y]) < wide[y]: out[y, x, :3] = dark[y, x]
        out[y, int(path[y]), :3] = (222, 104, 174) if y % 5 == 0 else (150, 48, 118)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")


def bars():
    """Prison bars: one twisted rib of black crust per block, so that whoever is inside stays in sight, a thin nerve running inside, one tie."""
    r = np.random.default_rng(31)
    a = np.zeros((16, 16, 4), np.uint8)
    dark, mid, edge, glow = (16, 9, 24), (52, 34, 70), (104, 76, 130), (222, 104, 174)
    for c0 in (7,):
        for y in range(16):
            x = c0 + (1 if y in (5, 6, 7) else 0)
            for k, col in ((-1, edge), (0, mid), (1, dark)):
                a[y, x + k] = (*col, 255)
            if (y + c0) % 16 in (1, 2, 3, 9):
                a[y, x] = (*glow, 255)
    for x in range(16):
        if a[14, x, 3] == 0:
            a[14, x] = (*(mid if x % 5 else edge), 255)
    return Image.fromarray(a, "RGBA")


def build():
    T = {}
    for v in range(3):
        T[f"briques_abime_{v}"] = D.bricks_moss(ABYSS, v, mossy=False).image({"stone": 3.6})
        T[f"tuiles_abime_{v}"] = D.tiles(ABYSS, v).image({"stone": 4.0})
        T[f"dallage_abime_{v}"] = D.paving(ABYSS, v).image({"stone": 4.8})
    for v in range(2):
        T[f"briques_fissurees_abime_{v}"] = D.cracked(ABYSS, v).image({"stone": 3.6})
        T[f"briques_speciales_abime_{v}"] = oozing(v).image({"stone": 3.4})
        T[f"pierre_lisse_abime_{v}"] = D.smooth(ABYSS, v).image({"stone": 4.6})
        T[f"pilier_abime_{v}"] = D.pillar(ABYSS, v).image()
        T[f"paupiere_{v}"] = lid(v).image({"stone": 3.4})
        T[f"croute_{v}"] = crust(v).image({"stone": 3.6})
    T |= {"briques_ciselees_abime": chiseled().image(), "lampe_abime": D.lamp(ABYSS).image(), "socle": pillar_end(False).image(), "chapiteau": pillar_end(True).image(),
          "paupiere_bord": rim().image(), "nerf": nerve().image({"stone": 3}), "nerf_dessus": nerve_top().image(),
          "oeil_blanc": flat([(247, 236, 250), (255, 250, 255), (235, 214, 243)], 12, 1), "oeil_iris": flat([(168, 58, 236), (192, 88, 250), (140, 40, 214)], 16, 2),
          "oeil_iris_clair": flat([(238, 128, 255), (250, 164, 255), (222, 104, 246)], 14, 3), "oeil_pupille": flat([(12, 4, 22), (22, 8, 38), (8, 2, 14)], 10, 4),
          "barreaux": bars(), "passerelle": ghost(), "verre_cuve": vat(), "liquide_cuve": vat_liquid(), "attache": binding(), "faille": rift_depth(), "faille_bord": flat([(255, 206, 250), (255, 240, 255), (246, 160, 240)], 16, 5),
          "recif_ronge": swallowed("reef_dungeon_bricks", 21), "foret_rongee": swallowed("forest_dungeon_bricks", 22), "cristal_ronge": swallowed("crystal_dungeon_bricks", 23)}
    return T


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True); T = build()
    for n, im in T.items(): im.save(OUT / f"{n}.png")
    names = list(T); sheet = Image.new("RGB", (10 * 100, (len(names) + 9) // 10 * 100), (10, 8, 16))
    for i, n in enumerate(names):
        c = T[n].crop((0, 0, 16, 16)); b = Image.new("RGBA", (48, 48))
        for k in range(9): b.paste(c, (k % 3 * 16, k // 3 * 16))
        b = b.resize((96, 96), 0); sheet.paste(b, (i % 10 * 100 + 2, i // 10 * 100 + 2), b)
    if len(sys.argv) > 1: sheet.save(sys.argv[1])
    print(len(T), "textures")
