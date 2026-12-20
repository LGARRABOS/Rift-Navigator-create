import numpy as np
from PIL import Image, ImageDraw, ImageFont
# Textures du bois de The Rift (validees par Luc le 20 decembre 2026). Lancer : python -I blockbench/wood/wood.py
from pathlib import Path
HERE = Path(__file__).resolve().parent
OUT = str(HERE / "textures") + "/"
R = lambda s: np.random.default_rng(s)

def rgba(c, a=255): return np.array(list(c) + [a], np.uint8)
def blank(): return np.zeros((16, 16, 4), np.uint8)
def fill(t, c): t[:, :] = rgba(c); return t

def bark(seed, cols, vein=None):
    r = R(seed); t = blank()
    for x in range(16):
        base = r.integers(0, len(cols) - 1)
        for y in range(16):
            k = int(np.clip(base + r.normal(0, .7), 0, len(cols) - 1))
            t[y, x] = rgba(cols[k])
        if x % 4 == 0: t[:, x] = rgba(cols[0])
    if vein:
        x = r.integers(2, 14)
        for y in range(16):
            t[y, x % 16] = rgba(vein); x += r.choice([0, 0, 1, -1])
        for _ in range(4):
            t[r.integers(0, 16), r.integers(0, 16)] = rgba(vein)
    return t

def log_top(seed, bark_c, rings, core=None):
    t = blank(); yy, xx = np.mgrid[0:16, 0:16]
    d = np.maximum(abs(xx - 7.5), abs(yy - 7.5))
    for y in range(16):
        for x in range(16):
            if d[y, x] > 6.5: t[y, x] = rgba(bark_c)
            else: t[y, x] = rgba(rings[int(d[y, x]) % 2 + (1 if int(d[y, x]) % 3 == 0 else 0)])
    if core: t[7:9, 7:9] = rgba(core)
    return t

def planks(seed, cols, glint=None):
    r = R(seed); t = blank()
    for row in range(4):
        y0 = row * 4; off = [0, 8, 4, 12][row]
        for y in range(y0, y0 + 4):
            for x in range(16):
                k = 1 if y == y0 + 3 else (3 if y == y0 else 2)
                c = np.array(cols[k], float) + r.normal(0, 5)
                if (x + off) % 16 == 0: c = np.array(cols[0], float)
                if y == y0 + 3: c = np.array(cols[0], float)
                t[y, x] = rgba(np.clip(c, 0, 255).astype(int))
        if glint: t[y0 + 1, (off + 5) % 16] = rgba(glint)
    return t

def leaves(seed, cols, spark=None):
    r = R(seed); t = blank(); yy, xx = np.mgrid[0:16, 0:16]
    f = np.zeros((16, 16))
    for _ in range(10):
        cx, cy = r.uniform(0, 16, 2); rr = r.uniform(2, 4)
        dx = np.minimum(abs(xx - cx), 16 - abs(xx - cx)); dy = np.minimum(abs(yy - cy), 16 - abs(yy - cy))
        f += np.clip(1 - np.hypot(dx, dy) / rr, 0, 1)
    f += r.normal(0, .15, (16, 16))
    for y in range(16):
        for x in range(16):
            if f[y, x] < .12: continue
            k = int(np.clip(f[y, x] * len(cols) / 1.3, 0, len(cols) - 1))
            t[y, x] = rgba(cols[k])
    if spark:
        for _ in range(4): t[r.integers(0, 16), r.integers(0, 16)] = rgba(spark)
    return t

def sapling(stem, leaf, tip):
    t = blank()
    for y in range(9, 16): t[y, 7] = rgba(stem); t[y, 8] = rgba(stem) if y > 12 else t[y, 8]
    for (x, y) in [(5, 7), (6, 6), (7, 5), (8, 5), (9, 6), (10, 7), (6, 8), (9, 8), (7, 7), (8, 7), (7, 6), (8, 6), (4, 9), (11, 9), (5, 9), (10, 9), (7, 8), (8, 8)]:
        t[y, x] = rgba(leaf)
    t[4, 7] = rgba(tip); t[4, 8] = rgba(tip); t[3, 7] = rgba(tip)
    return t

def door(pl, frame, win, top):
    t = pl.copy(); t[:, 0] = rgba(frame); t[:, 15] = rgba(frame)
    if top:
        t[0, :] = rgba(frame); t[3:9, 3:7] = rgba(win, 160); t[3:9, 9:13] = rgba(win, 160)
    else:
        t[15, :] = rgba(frame); t[3, 11:14] = rgba((220, 200, 120)); t[8, 2:14] = rgba(frame)
    return t

def trapdoor(pl, frame, win):
    t = pl.copy(); t[0, :] = t[15, :] = t[:, 0] = t[:, 15] = rgba(frame)
    t[7:9, :] = rgba(frame); t[:, 7:9] = rgba(frame)
    for (y0, x0) in [(2, 2), (2, 10), (10, 2), (10, 10)]: t[y0:y0 + 4, x0:x0 + 4] = rgba(win, 150)
    return t

# ---------- Bois de faille (récifs) ----------
BARK = [(58, 38, 74), (80, 54, 100), (100, 72, 124), (122, 92, 148)]
WOOD = [(96, 56, 92), (140, 88, 132), (166, 110, 156), (190, 136, 180)]
LEAF = [(150, 60, 170), (186, 84, 200), (214, 118, 226), (236, 160, 244)]
GLOW_C = (120, 236, 240); GLOW_V = (200, 130, 255)
# ---------- Forêt pétrifiée ----------
PBARK = [(78, 76, 92), (102, 100, 118), (126, 124, 142), (150, 148, 166)]
PWOOD = [(84, 150, 170), (120, 196, 214), (152, 222, 236), (196, 244, 252)]
PLEAF = [(110, 200, 220), (150, 226, 240), (190, 246, 252)]
CRY = (140, 240, 255)

pl_f = planks(3, WOOD, GLOW_V); pl_p = planks(13, PWOOD, (255, 255, 255))
T = {
 "buche_de_faille": bark(1, BARK, None),
 "buche_de_faille_dessus": log_top(2, BARK[1], [WOOD[1], WOOD[2], WOOD[3]], GLOW_V),
 "planches_de_faille": pl_f,
 "feuilles_de_faille": leaves(4, LEAF, GLOW_C),
 "pousse_de_faille": sapling(BARK[2], LEAF[2], GLOW_C),
 "porte_de_faille_haut": door(pl_f, BARK[0], (200, 170, 255), True),
 "porte_de_faille_bas": door(pl_f, BARK[0], (200, 170, 255), False),
 "trappe_de_faille": trapdoor(pl_f, BARK[0], (200, 170, 255)),
 "buche_petrifiee": bark(11, PBARK, CRY),
 "buche_petrifiee_dessus": log_top(12, PBARK[1], [PBARK[2], PBARK[3], (170, 168, 186)], CRY),
 "planches_de_cristal": pl_p,
 "feuilles_de_cristal": leaves(14, PLEAF, (255, 255, 255)),
 "pousse_de_cristal": sapling(PBARK[2], PLEAF[1], (255, 255, 255)),
}
for k, v in T.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")

def iso(top, side, s=7):
    W = 32 * s; im = Image.new("RGBA", (W + 4, W + 4), (0, 0, 0, 0)); d = ImageDraw.Draw(im); ox, oy = W // 2, 2
    def col(px, f): return tuple(int(c * f) for c in px[:3]) + (int(px[3]),)
    for v in range(16):
        for u in range(16):
            if side[v, u, 3] == 0: continue
            x0 = ox - 16 * s + u * s; y0 = oy + 8 * s + u * s / 2 + v * s
            d.polygon([(x0, y0), (x0 + s, y0 + s / 2), (x0 + s, y0 + s * 1.5), (x0, y0 + s)], fill=col(side[v, u], .62))
            x0 = ox + u * s; y0 = oy + 16 * s - u * s / 2 + v * s
            d.polygon([(x0, y0), (x0 + s, y0 - s / 2), (x0 + s, y0 + s / 2), (x0, y0 + s)], fill=col(side[v, u], .8))
    for v in range(16):
        for u in range(16):
            if top[v, u, 3] == 0: continue
            p = lambda a, b: (ox + (a - b) * s, oy + (a + b) * s / 2)
            d.polygon([p(u, v), p(u + 1, v), p(u + 1, v + 1), p(u, v + 1)], fill=col(top[v, u], 1))
    return im

def big(t, n=10, checker=False):
    im = Image.fromarray(t, "RGBA").resize((16 * n, 16 * n), Image.NEAREST)
    bg = Image.new("RGBA", im.size, (40, 26, 64, 255))
    if checker:
        d = ImageDraw.Draw(bg)
        for y in range(0, im.height, 20):
            for x in range(0, im.width, 20):
                if (x + y) // 20 % 2: d.rectangle((x, y, x + 19, y + 19), fill=(54, 38, 80))
    return Image.alpha_composite(bg, im)

def tile(t, nx=3, ny=3, n=4): return Image.fromarray(np.tile(t, (ny, nx, 1)), "RGBA").resize((16 * nx * n, 16 * ny * n), Image.NEAREST)

F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 20)
fs = ImageFont.truetype(F + "DejaVuSans.ttf", 15); fm = ImageFont.truetype(F + "DejaVuSansMono.ttf", 13)
rows = [
 ("Bois de faille (récifs flottants)", [("Bûche (côté, dessus)", ["buche_de_faille", "buche_de_faille_dessus"], ("iso", "buche_de_faille_dessus", "buche_de_faille")),
                                      ("Planches", ["planches_de_faille"], ("iso", "planches_de_faille", "planches_de_faille")),
                                      ("Feuilles", ["feuilles_de_faille"], ("iso", "feuilles_de_faille", "feuilles_de_faille"))]),
 ("", [("Pousse", ["pousse_de_faille"], None), ("Porte (haut, bas)", ["porte_de_faille_haut", "porte_de_faille_bas"], None), ("Trappe", ["trappe_de_faille"], None)]),
 ("Forêt pétrifiée", [("Bûche pétrifiée (côté, dessus)", ["buche_petrifiee", "buche_petrifiee_dessus"], ("iso", "buche_petrifiee_dessus", "buche_petrifiee")),
                      ("Planches de cristal", ["planches_de_cristal"], ("iso", "planches_de_cristal", "planches_de_cristal")),
                      ("Feuilles de cristal", ["feuilles_de_cristal"], ("iso", "feuilles_de_cristal", "feuilles_de_cristal"))]),
 ("", [("Pousse de cristal", ["pousse_de_cristal"], None)]),
]
W = 1900; rowh = 300; H = 260 + rowh * len(rows) + 60
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — planche du bois de faille et de la forêt pétrifiée (v1)", font=ft, fill=(255, 235, 255))
d.text((40, 66), "Create: Rift Navigator · jalon 6 · textures 16 × 16 px, provisoires · dalle, escalier, barrière et portillon réutilisent les planches", font=fs, fill=(215, 190, 240))
x = 40
for name, cols in [("Écorce", BARK), ("Bois", WOOD), ("Feuilles", LEAF), ("Écorce pétrifiée", PBARK), ("Cristal", PWOOD)]:
    d.text((x, 104), name, font=fs, fill=(220, 200, 240))
    for i, c in enumerate(cols):
        d.rectangle((x + i * 66, 128, x + i * 66 + 58, 172), fill=c, outline=(0, 0, 0)); d.text((x + i * 66, 178), "#%02x%02x%02x" % c, font=fm, fill=(200, 185, 220))
    x += 300 + (66 if len(cols) == 4 else 0)
y = 230
for title, items in rows:
    if title: d.text((40, y), title, font=fn, fill=(255, 220, 255)); y += 32
    d.rounded_rectangle((24, y, W - 24, y + rowh - 50), 14, fill=(32, 18, 56), outline=(140, 90, 200))
    x = 48
    for name, keys, extra in items:
        d.text((x, y + 12), name, font=fs, fill=(255, 240, 255))
        xx = x
        for k in keys:
            sh.alpha_composite(big(T[k], 9, checker=True), (xx, y + 40)); d.text((xx, y + 192), k + ".png", font=ImageFont.truetype(F + "DejaVuSansMono.ttf", 11), fill=(190, 170, 215)); xx += 186
        if extra:
            b = iso(T[extra[1]], T[extra[2]], 6); sh.alpha_composite(b, (xx + 6, y + 40)); xx += b.width + 10
        elif keys[0].startswith("pousse"):
            pass
        x = xx + 40
    y += rowh - 30
sh.convert("RGB").save(HERE / "planche_bois_v1.png"); print("ok")
