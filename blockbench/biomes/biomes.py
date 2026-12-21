import numpy as np, sys
from PIL import Image, ImageDraw, ImageFont
src = open("/tmp/tex/wood.py").read()
exec(src[src.index("def iso("):src.index("F = \"/usr")])
exec(src[:src.index("def bark(")])
OUT = "/mnt/project-files/textures/biomes/"
def rng(s): return np.random.default_rng(s)
def blobs(r, n, rad):
    m = np.zeros((16, 16)); yy, xx = np.mgrid[0:16, 0:16]
    for _ in range(n):
        cx, cy = r.uniform(0, 16, 2); rr = r.uniform(*rad)
        dx = np.minimum(abs(xx - cx), 16 - abs(xx - cx)); dy = np.minimum(abs(yy - cy), 16 - abs(yy - cy))
        m += np.clip(1 - np.hypot(dx, dy) / rr, 0, 1)
    return m
def shade(f, cols, thr):
    t = np.zeros((16, 16, 4), np.uint8); idx = np.digitize(f, thr)
    for i, c in enumerate(cols): t[idx == i] = list(c) + [255]
    return t
STONE = [(66, 56, 84), (84, 73, 104), (98, 86, 120), (116, 104, 140)]
ABYSS = [(22, 15, 36), (32, 23, 50), (44, 32, 66), (60, 44, 88)]

def ash(s=1):
    r = rng(s); f = r.normal(0, .7, (16, 16)) + blobs(r, 6, (2, 4)) * .6
    t = shade(f, [(122, 120, 122), (146, 143, 142), (168, 165, 162), (190, 188, 186)], [-.9, 0, 1.0])
    for _ in range(6): x, y = r.integers(0, 16, 2); t[y, x, :3] = (96, 92, 98)
    return t
def slate(s=2):
    r = rng(s); t = np.zeros((16, 16, 4), np.uint8)
    cols = [(70, 74, 88), (84, 88, 102), (98, 102, 116), (112, 116, 130)]
    off = 0
    for y in range(16):
        band = (y // 4); base = 1 + (band % 2)
        for x in range(16):
            v = base + (1 if r.random() < .25 else 0) - (1 if r.random() < .2 else 0)
            if y % 4 == 3: v = 0
            t[y, x] = list(cols[max(0, min(3, v))]) + [255]
        if y % 4 == 3:
            for x in r.integers(0, 16, 2): t[y, x, :3] = cols[2]
    return t
def slate_top(s=3):
    r = rng(s); f = r.normal(0, .6, (16, 16)) + blobs(r, 5, (3, 6)) * .5
    t = shade(f, [(70, 74, 88), (84, 88, 102), (98, 102, 116), (112, 116, 130)], [-.8, .1, 1])
    t[0, :, :3] = t[:, 0, :3] = (62, 66, 80); t[8, :8, :3] = (62, 66, 80); t[:, 8][8:, :3] = (62, 66, 80)
    return t
def crystal_sand(s=4):
    r = rng(s); f = r.normal(0, .8, (16, 16))
    t = shade(f, [(212, 184, 206), (228, 202, 222), (240, 222, 236), (250, 238, 246)], [-.9, 0, .9])
    for _ in range(7):
        x, y = r.integers(0, 16, 2); t[y, x, :3] = [(130, 230, 255), (255, 140, 240), (255, 255, 255)][r.integers(0, 3)]
    return t
def strata(s=5):
    r = rng(s); t = np.zeros((16, 16, 4), np.uint8)
    B = [(232, 206, 220), (196, 150, 190), (244, 230, 238), (170, 120, 170)]
    h = [0, 4, 7, 11, 13, 16]
    for y in range(16):
        k = sum(1 for v in h[1:] if y >= v) % 4
        for x in range(16):
            j = 0.9 + 0.18 * r.random(); w = 1 if (y + int(np.sin(x / 2.5) * 1.2)) in h[1:] else 0
            c = B[(k + w) % 4]; t[y, x] = [min(255, int(v * j)) for v in c] + [255]
    return t
def strata_top(s=6):
    r = rng(s); f = blobs(r, 6, (3, 6)) + r.normal(0, .3, (16, 16))
    return shade(f, [(196, 150, 190), (214, 180, 206), (232, 206, 220), (244, 230, 238)], [.2, .7, 1.2])
def abyss_moss_top(s=7, veins=False):
    r = rng(s); f = r.normal(0, .7, (16, 16)) + blobs(r, 6, (2, 4)) * .5
    t = shade(f, [(20, 14, 24), (30, 22, 34), (40, 28, 44), (54, 36, 56)], [-.7, .2, 1.1])
    x, y = 2, 5; n = 26 if veins else 9
    for i in range(n):
        t[y % 16, x % 16, :3] = (240, 50, 90) if veins and i % 2 == 0 else (120, 24, 54)
        x += r.choice([1, 1, 0]); y += r.choice([1, 0, -1, 0])
        if veins and i == 13: x, y = 10, 12
    return t
def abyss_moss_side(s=8):
    r = rng(s); f = blobs(r, 8, (2, 5)) + r.normal(0, .3, (16, 16))
    t = shade(f, ABYSS, [-.1, .5, 1.2]); top = abyss_moss_top(s)
    for x in range(16):
        d = 3 + int(r.integers(0, 3)); t[:d, x] = top[:d, x]
        if r.random() < .3: t[d, x, :3] = (120, 24, 54)
    return t
def emissive_of(t, col):
    e = np.zeros_like(t); m = np.all(t[:, :, :3] == col, axis=2); e[m] = t[m]; return e
def hanging(stem, light, tip, tipglow, s=9, end=False):
    r = rng(s); t = np.zeros((16, 16, 4), np.uint8)
    for x0 in (3, 8, 12):
        x = x0; L = 16 if not end else int(r.integers(9, 13))
        for y in range(L):
            t[y, x] = list(stem if (y + x0) % 3 else light) + [255]
            if r.random() < .3: t[y, min(15, x + 1)] = list(light) + [255]
            if r.random() < .25: x = int(np.clip(x + r.choice([-1, 1]), 1, 14))
        if end:
            t[L - 1, x] = list(tip) + [255]; t[L - 2, x] = list(tipglow) + [255]
    return t
def mossy_stone(s=10):
    r = rng(s); f = blobs(r, 9, (2, 5)) + r.normal(0, .35, (16, 16))
    t = shade(f, STONE, [-.1, .45, 1.1]); m = blobs(r, 5, (2, 4)) + r.normal(0, .3, (16, 16))
    MOSS = [(70, 110, 60), (96, 132, 66), (128, 150, 70)]
    sel = m > .8; t[sel] = [list(MOSS[int(i)]) + [255] for i in np.clip((m[sel] - .8) * 3, 0, 2)]
    return t

T = {
 "cendre_de_faille": ash(),
 "ardoise_de_faille": slate(), "ardoise_de_faille_dessus": slate_top(),
 "sable_de_cristal": crystal_sand(),
 "pierre_en_strates": strata(), "pierre_en_strates_dessus": strata_top(),
 "mousse_d_abime_dessus": abyss_moss_top(), "mousse_d_abime_cote": abyss_moss_side(),
 "mousse_d_abime_veinee_dessus": abyss_moss_top(11, True),
 "vrilles_d_abime": hanging((70, 30, 60), (96, 44, 80), (255, 70, 120), (200, 40, 90), 12),
 "vrilles_d_abime_bout": hanging((70, 30, 60), (96, 44, 80), (255, 70, 120), (200, 40, 90), 12, True),
 "racines_pendantes": hanging((120, 86, 52), (160, 120, 70), (200, 170, 90), (170, 130, 70), 13),
 "racines_pendantes_bout": hanging((120, 86, 52), (160, 120, 70), (200, 170, 90), (170, 130, 70), 13, True),
 "pierre_de_faille_moussue": mossy_stone(),
}
T["mousse_d_abime_veinee_dessus_e"] = emissive_of(T["mousse_d_abime_veinee_dessus"], (240, 50, 90))
T["vrilles_d_abime_bout_e"] = emissive_of(T["vrilles_d_abime_bout"], (255, 70, 120))
for k, v in T.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")

F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 20)
fs = ImageFont.truetype(F + "DejaVuSans.ttf", 15); fm = ImageFont.truetype(F + "DejaVuSansMono.ttf", 11)
rows = [
 ("Forêt pétrifiée", [("Cendre de faille (bloc + couche)", ["cendre_de_faille"], ("cendre_de_faille", "cendre_de_faille")),
                      ("Ardoise de faille", ["ardoise_de_faille", "ardoise_de_faille_dessus"], ("ardoise_de_faille_dessus", "ardoise_de_faille"))]),
 ("Champs de cristaux", [("Sable de cristal", ["sable_de_cristal"], ("sable_de_cristal", "sable_de_cristal")),
                         ("Pierre en strates", ["pierre_en_strates", "pierre_en_strates_dessus"], ("pierre_en_strates_dessus", "pierre_en_strates"))]),
 ("Abîme", [("Mousse d'abîme", ["mousse_d_abime_dessus", "mousse_d_abime_cote"], ("mousse_d_abime_dessus", "mousse_d_abime_cote")),
            ("Mousse d'abîme veinée (lueur)", ["mousse_d_abime_veinee_dessus"], ("mousse_d_abime_veinee_dessus", "mousse_d_abime_cote"))]),
 ("", [("Vrilles d'abîme (tige, bout lumineux)", ["vrilles_d_abime", "vrilles_d_abime_bout"], None)]),
 ("Récifs de faille", [("Racines pendantes (tige, bout)", ["racines_pendantes", "racines_pendantes_bout"], None),
                       ("Pierre de faille moussue", ["pierre_de_faille_moussue"], ("pierre_de_faille_moussue", "pierre_de_faille_moussue"))]),
]
W = 1700; rowh = 280; H = 140 + sum(rowh + (32 if t else 0) - 30 for t, _ in rows) + 40
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — blocs des biomes (v1)", font=ft, fill=(255, 235, 255))
d.text((40, 66), "Textures 16 × 16 px · un sol et un décor propres à chaque biome · lueurs en calque émissif (_e)", font=fs, fill=(215, 190, 240))
y = 110
for title, items in rows:
    if title: d.text((40, y), title, font=fn, fill=(255, 220, 255)); y += 32
    d.rounded_rectangle((24, y, W - 24, y + rowh - 50), 14, fill=(32, 18, 56), outline=(140, 90, 200))
    x = 48
    for name, keys, extra in items:
        d.text((x, y + 12), name, font=fs, fill=(255, 240, 255)); xx = x
        for k in keys:
            sh.alpha_composite(big(T[k], 9, checker=True), (xx, y + 40)); d.text((xx, y + 192), k + ".png", font=fm, fill=(190, 170, 215)); xx += 186
        if extra:
            b = iso(T[extra[0]], T[extra[1]], 6); sh.alpha_composite(b, (xx + 6, y + 40)); xx += b.width + 10
        x = xx + 50
    y += rowh - 30
sh.convert("RGB").save("/mnt/project-files/textures/planche_biomes_v1.png"); print("ok")
