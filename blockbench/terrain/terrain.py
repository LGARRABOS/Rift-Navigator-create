import numpy as np, random
from PIL import Image, ImageDraw, ImageFont
# Planche des textures du terrain de The Rift (validee par Luc le 20 decembre 2026).
# Herbe (dessus et côté) remplacée le 21 décembre 2026 par la v3 de grass3.py (texture de Luc) : ne pas réécrire
# herbe_de_faille_*.png avec ce script.
# Lancer : python -I blockbench/terrain/terrain.py ; ecrit textures/ et planche_terrain_v1.png a cote du script.
from pathlib import Path
HERE = Path(__file__).resolve().parent
OUT = str(HERE / "textures") + "/"

def rng(seed): return np.random.default_rng(seed)

def blobs(r, n, rad, shape=16):
    m = np.zeros((shape, shape))
    yy, xx = np.mgrid[0:shape, 0:shape]
    for _ in range(n):
        cx, cy = r.uniform(0, shape, 2); rr = r.uniform(*rad)
        dx = np.minimum(abs(xx - cx), shape - abs(xx - cx)); dy = np.minimum(abs(yy - cy), shape - abs(yy - cy))
        m += np.clip(1 - np.hypot(dx, dy) / rr, 0, 1)
    return m

def shade(field, cols, thr):
    out = np.zeros((16, 16, 3), np.uint8)
    idx = np.digitize(field, thr)
    for i, c in enumerate(cols): out[idx == i] = c
    return out

P = {
 "stone": [(66, 56, 84), (84, 73, 104), (98, 86, 120), (116, 104, 140)],
 "abyss": [(22, 15, 36), (32, 23, 50), (44, 32, 66), (60, 44, 88)],
 "dirt": [(66, 44, 60), (82, 56, 74), (98, 68, 88), (116, 82, 104)],
 "grass": [(34, 112, 112), (46, 140, 134), (62, 168, 156), (96, 204, 184)],
 "glow_v": (186, 110, 255), "glow_c": (120, 236, 240),
 "water": [(70, 34, 132), (92, 48, 166), (116, 66, 196), (160, 112, 232)],
}

def stone(seed=1):
    r = rng(seed)
    f = blobs(r, 9, (2, 5)) + r.normal(0, .35, (16, 16))
    t = shade(f, P["stone"], [-.1, .45, 1.1])
    for _ in range(3):
        x, y = r.integers(0, 16, 2); t[y, x] = (150, 132, 180)
    return t

def abyss(seed=2):
    r = rng(seed)
    f = blobs(r, 8, (2, 5)) + r.normal(0, .3, (16, 16))
    t = shade(f, P["abyss"], [-.1, .5, 1.2])
    x, y = r.integers(0, 16, 2)  # filon violet
    for i in range(9):
        t[y % 16, x % 16] = P["glow_v"] if i % 3 == 0 else (110, 60, 170)
        x += r.choice([1, 1, 0]); y += r.choice([1, 0, -1])
    return t

def dirt(seed=3):
    r = rng(seed)
    f = r.normal(0, 1, (16, 16)) + blobs(r, 5, (1.5, 3)) * .8
    t = shade(f, P["dirt"], [-.8, .2, 1.2])
    for _ in range(4):
        x, y = r.integers(0, 16, 2); t[y, x] = (140, 120, 150)
    return t

def grass_top(seed=4):
    r = rng(seed)
    f = r.normal(0, .6, (16, 16)) + blobs(r, 7, (2, 4)) * 1.1 - .3
    t = shade(f, P["grass"], [-.9, .1, 1.3])
    for _ in range(3):
        x, y = r.integers(0, 16, 2); t[y, x] = P["glow_c"]
    return t

def grass_side(seed=5):
    t = dirt(seed + 10)
    r = rng(seed)
    g = grass_top(seed)
    for x in range(16):
        d = 3 + int(r.integers(0, 3)) + (1 if r.random() < .3 else 0)
        t[:d, x] = g[:d, x]
        t[d - 1, x] = P["grass"][0] if r.random() < .6 else t[d - 1, x]
    return t

def polished(seed=6):
    r = rng(seed)
    base = np.array(P["stone"][2]); t = np.zeros((16, 16, 3), np.uint8)
    n = r.normal(0, 4, (16, 16))
    for c in range(3): t[:, :, c] = np.clip(base[c] + n, 0, 255)
    t[0, :] = P["stone"][3]; t[:, 0] = P["stone"][3]
    t[15, :] = P["stone"][0]; t[:, 15] = P["stone"][0]
    t[1, 1:15] = (108, 96, 132); t[14, 1:15] = (80, 70, 100)
    t[7:9, 7:9] = (170, 120, 255)  # petit éclat central
    return t

def bricks(seed=7):
    r = rng(seed)
    mort = (46, 38, 60)
    t = np.zeros((16, 16, 3), np.uint8); t[:] = mort
    for row in range(4):
        y0 = row * 4; off = 0 if row % 2 == 0 else 4
        for bx in range(-1, 3):
            x0 = bx * 8 + off
            col = np.array(P["stone"][r.integers(1, 4)])
            for y in range(y0, y0 + 3):
                for x in range(x0, x0 + 7):
                    if 0 <= x < 16:
                        c = col + r.normal(0, 5)
                        if y == y0: c = c + 14
                        if y == y0 + 2: c = c - 12
                        t[y, x] = np.clip(c, 0, 255)
    return t

def water(seed=8):
    r = rng(seed)
    yy, xx = np.mgrid[0:16, 0:16]
    f = np.sin((xx + yy * .5) * 2 * np.pi / 8) + np.sin((xx * .5 - yy) * 2 * np.pi / 16) * .8 + r.normal(0, .3, (16, 16))
    return shade(f, P["water"], [-1, .3, 1.4])

T = [
 ("pierre_de_faille", "Pierre de faille", stone(), None),
 ("pierre_d_abime", "Pierre d’abîme", abyss(), None),
 ("terre_de_faille", "Terre de faille", dirt(), None),
 ("herbe_de_faille", "Herbe de faille", grass_top(), grass_side()),
 ("pierre_de_faille_polie", "Pierre de faille polie", polished(), None),
 ("briques_de_faille", "Briques de faille", bricks(), None),
 ("eau_de_faille", "Eau de faille (fixe, animée en jeu)", water(), None),
]
for key, _, top, side in T:
    Image.fromarray(top).save(OUT + key + (".png" if side is None else "_dessus.png"))
    if side is not None: Image.fromarray(side).save(OUT + key + "_cote.png")

def iso(top, side, s=7):
    W = 16 * s * 2; H = 16 * s * 2
    im = Image.new("RGBA", (W + 4, H + 4), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    ox, oy = W // 2, 2
    for v in range(16):
        for u in range(16):
            c = tuple(int(x) for x in top[v, u])
            p = lambda a, b: (ox + (a - b) * s, oy + (a + b) * s / 2)
            d.polygon([p(u, v), p(u + 1, v), p(u + 1, v + 1), p(u, v + 1)], fill=c)
    sd = side if side is not None else top
    for v in range(16):
        for u in range(16):
            c = tuple(int(x * .62) for x in sd[v, u])
            x0 = ox - 16 * s + u * s; y0 = oy + 8 * s + u * s / 2 + v * s
            d.polygon([(x0, y0), (x0 + s, y0 + s / 2), (x0 + s, y0 + s / 2 + s), (x0, y0 + s)], fill=c)
            c = tuple(int(x * .8) for x in sd[v, u])
            x0 = ox + u * s; y0 = oy + 16 * s - u * s / 2 + v * s
            d.polygon([(x0, y0), (x0 + s, y0 - s / 2), (x0 + s, y0 - s / 2 + s), (x0, y0 + s)], fill=c)
    return im

F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 20)
fs = ImageFont.truetype(F + "DejaVuSans.ttf", 15); fm = ImageFont.truetype(F + "DejaVuSansMono.ttf", 13)
W = 1900; rowh = 260; H = 330 + rowh * len(T) + 20
sh = Image.new("RGB", (W, H), (20, 12, 34)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — planche de textures du terrain (v1)", font=ft, fill=(255, 235, 255))
d.text((40, 66), "The Rift · jalon 6 · textures 16 × 16 px, provisoires · agrandies × 10, mosaïque 3 × 3, aperçu en bloc", font=fs, fill=(215, 190, 240))
# palette
d.text((40, 104), "Palette", font=fn, fill=(255, 240, 255))
sw = [("Pierre", P["stone"]), ("Abîme", P["abyss"]), ("Terre", P["dirt"]), ("Herbe", P["grass"]), ("Eau", P["water"]), ("Lueurs", [P["glow_v"], P["glow_c"], (170, 120, 255), (150, 132, 180)])]
x = 40
for name, cols in sw:
    d.text((x, 140), name, font=fs, fill=(220, 200, 240))
    for i, c in enumerate(cols):
        d.rectangle((x + i * 70, 164, x + i * 70 + 62, 214), fill=c, outline=(0, 0, 0))
        d.text((x + i * 70, 220), "#%02x%02x%02x" % c, font=fm, fill=(200, 185, 220))
    x += 300
for i, (key, name, top, side) in enumerate(T):
    y = 300 + i * rowh
    d.rounded_rectangle((24, y, W - 24, y + rowh - 18), 14, fill=(32, 18, 56), outline=(140, 90, 200))
    d.text((48, y + 16), name, font=fn, fill=(255, 240, 255))
    d.text((48, y + 44), key + (".png" if side is None else "_dessus.png / _cote.png"), font=fm, fill=(190, 170, 215))
    big = Image.fromarray(top).resize((160, 160), Image.NEAREST); sh.paste(big, (48, y + 70))
    xx = 230
    if side is not None:
        sh.paste(Image.fromarray(side).resize((160, 160), Image.NEAREST), (xx, y + 70)); xx += 180
    tile = Image.fromarray(np.tile(top, (3, 3, 1))).resize((168, 168), Image.NEAREST)
    sh.paste(tile, (xx + 20, y + 66)); xx += 208
    if side is not None:
        sh.paste(Image.fromarray(np.tile(side, (1, 3, 1))).resize((192, 64), Image.NEAREST), (xx, y + 94)); xx += 212
    b = iso(top, side); sh.paste(b, (xx + 20, y + 6), b)
    xx += b.width + 60
    # petit mur de 4 x 2 blocs pour voir la répétition
    wall = Image.new("RGBA", (16 * 4 * 3, 16 * 2 * 3))
    for bx in range(4):
        for by in range(2):
            src = top if side is None else (side if by == 0 else dirt())
            wall.paste(Image.fromarray(src).resize((48, 48), Image.NEAREST), (bx * 48, by * 48))
    sh.paste(wall, (xx, y + 70))
sh.save(HERE / "planche_terrain_v1.png")
print("ok")
