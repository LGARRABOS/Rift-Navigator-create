# Trois directions pour les cristaux (27 decembre 2026 : Luc n'aimait ni les rayures d'origine ni les prismes de crystals2.py).
# a = verre lisse et translucide, b = sobre, proche de l'amethyste, c = roche sombre veinee de cristal lumineux.
# Lancer : python blockbench/crystals/directions.py <dossier de sortie>   -> <dossier>/a, b, c
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

hexes = lambda s: np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in s.split()], float)
y, x = np.mgrid[0:16, 0:16]
NAMES = {"cyan": "cyan_crystal_block", "magenta": "magenta_crystal_block", "rift": "rift_crystal_block"}
GLASS = {"cyan": hexes("2492cc 3fbce4 6ad8f0 a0ecf8 e0fbff"), "magenta": hexes("b83eaa dc5cc4 f084d6 f9b2e6 ffe6f8"), "rift": hexes("6a48c0 8562d6 a384ea c4aaf6 ece0ff")}
SOBER = {"cyan": hexes("1f6684 2c829c 3f9fb4 5cbac8 86d4da c0eef0"), "magenta": hexes("7a2f7c 97408f b558a4 cf76b8 e29ccd f5cdea"), "rift": hexes("4b3096 6243b2 7d5cca 9a7bdf b99ef0 dccdfb")}
ROCK = hexes("1c182a 262138 332c48 423a5a 554b6e")
VEIN = {"cyan": hexes("125a78 1f9cc0 5fe0f2 dcfdff"), "magenta": hexes("6a1c66 c238a8 f47cd8 ffe2f8"), "rift": hexes("3c2390 7a48e0 b48cff f0e6ff")}


def pick(ramp, lv):
    """Couleur interpolee : les tons intermediaires evitent les marches dures."""
    lv = np.clip(lv, 0, len(ramp) - 1); i = np.minimum(lv.astype(int), len(ramp) - 2); f = (lv - i)[..., None]
    return ramp[i] * (1 - f) + ramp[i + 1] * f


def save(d, name, rgb, alpha=255):
    a = np.zeros((16, 16, 4), np.uint8); a[..., :3] = np.clip(rgb, 0, 255); a[..., 3] = alpha
    Image.fromarray(a, "RGBA").save(d / f"{name}.png")


def poly(*pts):
    im = Image.new("L", (16, 16)); ImageDraw.Draw(im).polygon(pts, fill=1); return np.array(im).astype(bool)


def shards(spec, sober=False):
    """Pointes : (x du pied, angle, longueur, largeur). Rend le niveau 0..1 du pied a la pointe, le cote (-1, 0, 1) et le masque."""
    on = np.zeros((16, 16), bool); h = np.zeros((16, 16)); side = np.zeros((16, 16))
    for bx, ang, l, w in spec:
        a = np.radians(ang); dx, dy = x + .5 - bx, y + .5 - 16; t = (dx * np.sin(a) - dy * np.cos(a)) / l; s = dx * np.cos(a) + dy * np.sin(a)
        half = w / 2 * np.where(t > .62, np.clip((1 - t) / .38, 0, 1), 1); m = (t > -.1) & (t < 1) & (np.abs(s) <= half + .2)
        on |= m; h[m] = t[m]; side[m] = np.where(s < -.12 * w, -1, 1)[m]
    return on, h, side


FAN = {"cluster": [(6.6, -38, 9, 3.6), (9.6, 40, 8.5, 3.6), (8, 4, 14.5, 5.4)], "large": [(6, -40, 10, 3.8), (10, 38, 10.5, 3.8), (6.8, -14, 13, 4), (9, 10, 15, 5)],
       "medium": [(6.4, -30, 7.5, 3.2), (9, 12, 11, 4.2)], "small": [(6.6, -18, 5, 3), (9.6, 16, 6.5, 3.2)], "sprout_a": [(3, -8, 5, 2.4), (12.6, 10, 6.5, 2.6)], "sprout_b": [(7.6, 4, 8.5, 2.8)]}


def fans(d, color_of, alpha=255):
    for c, n in (("cyan", "cyan_crystal_cluster"), ("magenta", "magenta_crystal_cluster")):
        on, h, s = shards(FAN["cluster"]); save(d, n, color_of(c, h, s), on * alpha)
    for k in ("small", "medium", "large"):
        on, h, s = shards(FAN[k]); save(d, f"{k}_rift_crystal_cluster", color_of("rift", h, s), on * alpha)
    a, ha, sa = shards(FAN["sprout_a"]); b, hb, sb = shards(FAN["sprout_b"])
    save(d, "crystal_sprouts", np.where(b[..., None], color_of("magenta", hb, sb), color_of("cyan", ha, sa)), (a | b) * alpha)


# ---------------------------------------------------------------- a : verre
def glass(d):
    sheets = [([(3, 13), (9, 3), (12, 5), (6, 14)], [(2, 5), (5, 2), (6, 6)]), ([(4, 2), (13, 7), (10, 12)], [(3, 9), (6, 13), (2, 13)]),
              ([(2, 3), (7, 2), (4, 11)], [(9, 8), (13, 5), (12, 13)]), ([(6, 5), (12, 2), (13, 10), (8, 13)], [(2, 8), (4, 13), (2, 14)])]
    for c, n in NAMES.items():
        for k, (p, q) in enumerate(sheets):
            lv = np.full((16, 16), 1.6); lv[poly(*p)] += .55; lv[poly(*q)] -= .45
            if k == 0:                                                           # traits de lumiere, sur une variante rare seulement
                for i in range(5): lv[11 - i, 4 + i] = 3.4
                for i in range(3): lv[11 - i, 6 + i] = 2.9
            save(d, f"{n}_{k}", pick(GLASS[c], lv), 178 + (lv > 2.5) * 60); save(d, f"{n}_{k}_glow", pick(GLASS[c], lv), (lv > 2.9) * 255)
        lv = np.full((16, 16), 2.3); lv[poly((3, 3), (12, 4), (6, 12))] += .5; save(d, f"{n}_top", pick(GLASS[c], lv), 190); save(d, f"{n}_top_glow", pick(GLASS[c], lv), 0)
    fans(d, lambda c, h, s: pick(GLASS[c], .5 + h * 2.4 + (s < 0) * .9), 232)
    lv = np.full((16, 16), 1.2); lv[poly((8, 2), (13, 8), (8, 13), (2, 8))] = 2.4; lv[poly((8, 2), (8, 8), (2, 8))] = 3.6
    save(d, "floating_crystal", pick(GLASS["cyan"], lv)); buds(d, pick(GLASS["magenta"], np.full((16, 16), .7)), GLASS["magenta"][3], GLASS["magenta"][4])


def buds(d, rgb, mid, tip):
    rgb = rgb.copy()
    for cx, cy in ((4, 4), (11, 6), (6, 11), (13, 13)):
        c = np.abs(x - cx) + np.abs(y - cy); rgb[c == 1] = mid; rgb[c == 0] = tip
    save(d, "budding_magenta_crystal", rgb)


# ---------------------------------------------------------------- b : sobre
def cells(k):
    """Petites facettes irregulieres, contraste faible ; le pourtour est le meme dans toutes les variantes."""
    r = np.random.default_rng(300); edge = [(1, 3), (8, 0), (15, 8), (3, 12), (11, 14)]; et = [2, 3, 2.4, 3, 1.8]
    r = np.random.default_rng(400 + k); inner = [(5.5 + r.uniform(-1, 1), 7 + r.uniform(-1, 1)), (10.5 + r.uniform(-1, 1), 5.5 + r.uniform(-1, 1)), (8 + r.uniform(-1, 1), 10.5 + r.uniform(-1, 1))]
    seeds = edge + inner; tn = np.array(et + list(r.permutation([1.3, 2.6, 3.8]))); dist = []
    for sx, sy in seeds:
        dx, dy = (x - sx + 8) % 16 - 8, (y - sy + 8) % 16 - 8; dist.append(np.hypot(dx + .3 * dy, dy) + .25 * np.abs(dx - dy))
    idx = np.argmin(dist, 0); lv = tn[idx]
    lit = ((np.roll(idx, 1, 0) != idx) | (np.roll(idx, 1, 1) != idx)) & (lv > 2.2)
    return np.clip(lv + lit * .9, 0, 5)


def sober(d):
    for c, n in NAMES.items():
        for k in range(4):
            lv = cells(k); save(d, f"{n}_{k}", pick(SOBER[c], lv)); save(d, f"{n}_{k}_glow", pick(SOBER[c], lv), 0)
        save(d, f"{n}_top", pick(SOBER[c], cells(5))); save(d, f"{n}_top_glow", pick(SOBER[c], lv), 0)
    fans(d, lambda c, h, s: pick(SOBER[c], np.round(1 + h * 3 + (s < 0) * 1)))
    save(d, "floating_crystal", pick(SOBER["cyan"], cells(6) + .7)); buds(d, pick(SOBER["magenta"], cells(7) - .6), SOBER["magenta"][4], SOBER["magenta"][5])


# ---------------------------------------------------------------- c : roche veinee
def rock(k):
    r = np.random.default_rng(300); lv = np.zeros((16, 16)); f = 2 * np.pi / 16
    for a, b, p in ((1, 2, .4), (2, -1, 2), (3, 1, 4), (1, -3, 1)): lv += np.sin(f * (a * x + b * y) + p)
    lv = np.round(1.6 + lv * .42); return np.clip(lv, 0, 3)


def veins(k):
    """Fissures qui entrent et sortent toujours aux memes points : x = 5 en haut et en bas, y = 9 a gauche et a droite."""
    im = Image.new("L", (16, 16)); dr = ImageDraw.Draw(im)
    v = [[(5, 0), (6, 4), (9, 7), (7, 11), (5, 15)], [(5, 0), (4, 5), (6, 8), (5, 15)], [(5, 0), (8, 3), (10, 8), (8, 12), (5, 15)], [(5, 0), (5, 6), (3, 10), (5, 15)]][k]
    h = [[(9, 7), (12, 10), (15, 9)], [(0, 9), (3, 10), (6, 8)], [(10, 8), (13, 7), (15, 9)], []][k]
    dr.line(v, fill=1); h and dr.line(h, fill=1); m = np.array(im) > 0; return m


def veined(d):
    for c, n in NAMES.items():
        for k in range(4):
            m = veins(k); near = np.zeros_like(m)
            for a in (0, 1): near |= np.roll(m, 1, a) | np.roll(m, -1, a)
            near &= ~m; lv = rock(k); rgb = pick(ROCK, lv); rgb[near] = rgb[near] * .45 + VEIN[c][0] * .55
            node = m & (np.roll(m, 1, 0).astype(int) + np.roll(m, -1, 0) + np.roll(m, 1, 1) + np.roll(m, -1, 1) >= 2); rgb[m] = VEIN[c][2]; rgb[node] = VEIN[c][3]
            save(d, f"{n}_{k}", rgb); save(d, f"{n}_{k}_glow", rgb, np.where(m, 255, 0))
        rgb = pick(ROCK, rock(0) + .5); c2 = np.abs(x - 7.5) + np.abs(y - 7.5) * 1.2; rgb[c2 < 4] = VEIN[c][1]; rgb[c2 < 2.4] = VEIN[c][2]
        save(d, f"{n}_top", rgb); save(d, f"{n}_top_glow", rgb, (c2 < 4) * 255)
    def tip(c, h, s):
        out = pick(VEIN[c], np.round(np.clip((h - .3) * 4, 0, 3) + (s < 0) * .5)); low = h < .36; out[low] = pick(ROCK, 2 + (s < 0) * 1.5)[low]; return out
    fans(d, tip)
    rgb = pick(ROCK, rock(0)); c2 = np.maximum(np.abs(x - 7.5), np.abs(y - 7.5)) + .5 * np.minimum(np.abs(x - 7.5), np.abs(y - 7.5)); rgb[c2 < 6] = VEIN["cyan"][1]; rgb[c2 < 4] = VEIN["cyan"][2]; rgb[c2 < 2] = VEIN["cyan"][3]
    save(d, "floating_crystal", rgb); buds(d, pick(ROCK, rock(0)), VEIN["magenta"][1], VEIN["magenta"][3])


if __name__ == "__main__":
    for n, f in (("a", glass), ("b", sober), ("c", veined)):
        d = Path(sys.argv[1]) / n; d.mkdir(parents=True, exist_ok=True); f(d)
