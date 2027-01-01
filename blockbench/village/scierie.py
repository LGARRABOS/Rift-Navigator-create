# Sawmill (31 December 2026): circular blade of three blocks (48-pixel image, one pixel per model pixel) and sawdust on the ground, with holes.
# Run: python blockbench/village/scierie.py  -> blockbench/village/textures
import numpy as np
from PIL import Image

from greement import DRIFT
from toile import OUT, hexes

STEEL = hexes("3c4152 575e70 757d8f 949cab b2b9c4 d3d8de f0f3f5")


def blade():
    """Steel brushed in rings, with nothing that breaks the symmetry: the model's strips cross. Light sharpened edge, heated zone in blue and amber."""
    r = np.random.default_rng(2); y, x = np.mgrid[0:48, 0:48]; d = np.hypot(x - 23.5, y - 23.5); lv = 3 + (np.sin(d * 1.9) > .55).astype(int) - (np.sin(d * 1.1 + 1) > .8)
    lv = lv + (r.random((48, 48)) < .08) - (r.random((48, 48)) < .08); lv[d > 18.2] = 5; lv[d > 20.4] = 6; lv[(d > 17.2) & (d < 18.2)] = 1; lv[d < 9] = 2; lv[(d > 8.4) & (d < 9.4)] = 1; im = STEEL[np.clip(lv, 0, 6)].astype(int)
    for a, c, col in ((14.6, 15.8, "8f7f78"), (15.8, 17.2, "6f7ba0")): im[(d > a) & (d < c)] = hexes(col)[0]
    return Image.fromarray(im.astype(np.uint8), "RGB")


def dust(seed, cover):
    """Pile of sawdust: light grains, long shavings, holes; continues from one block to the next without a frame."""
    r = np.random.default_rng(seed); n = r.random((16, 16)); soft = sum(np.roll(n, s, a) for s in (-1, 0, 1) for a in (0, 1)) / 6; y, x = np.mgrid[0:16, 0:16]; rim = np.minimum(np.minimum(x, 15 - x), np.minimum(y, 15 - y)); soft = soft - np.select([rim == 0], [.05], 0); on = soft > np.quantile(soft, 1 - cover); lv = 4 + (r.random((16, 16)) < .25) - (r.random((16, 16)) < .3)
    lv[~np.roll(on, -1, 0)] -= 1; im = np.zeros((16, 16, 4), np.uint8)
    for _ in range(7):                                   # shavings
        a, b, w = r.integers(1, 12), r.integers(1, 15), r.integers(2, 5); on[b, a:a + w] = True; lv[b, a:a + w] = 5; on[min(15, b + 1), a:a + w - 1] = True; lv[min(15, b + 1), a:a + w - 1] = 3
    im[..., :3] = DRIFT[np.clip(lv, 2, 5)]; im[..., 3] = on * 255; return Image.fromarray(im, "RGBA")


if __name__ == "__main__":
    blade().save(OUT / "sawmill_blade.png")
    for i, c in enumerate((.82, .7, .58)): dust(20 + i, c).save(OUT / f"sawdust_{i}.png"); dust(40 + i, .22).save(OUT / f"sawdust_heap_{i}.png")
    print("7 textures")
