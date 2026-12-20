from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
src = open(Path(__file__).parent.parent / 'wood' / 'wood.py').read()
exec(src[:src.index("# ---------- Bois de faille")])
exec(src[src.index("def iso("):src.index("F = \"/usr")])
OUT = str(Path(__file__).parent / "textures") + "/"
L = lambda n: np.array(Image.open(Path(__file__).parent.parent / "terrain" / "textures" / f"{n}.png").convert("RGBA"))
stone, dirt = L("pierre_de_faille"), L("terre_de_faille")
yy, xx = np.mgrid[0:16, 0:16]

def cloud(seed=1):
    r = R(seed); t = blank(); f = np.zeros((16, 16))
    for _ in range(9):
        cx, cy = r.uniform(0, 16, 2); rr = r.uniform(3, 6)
        dx = np.minimum(abs(xx - cx), 16 - abs(xx - cx)); dy = np.minimum(abs(yy - cy), 16 - abs(yy - cy))
        f += np.clip(1 - np.hypot(dx, dy) / rr, 0, 1)
    cols = [(196, 170, 230), (220, 200, 245), (240, 228, 255), (255, 250, 255)]
    for y in range(16):
        for x in range(16):
            k = int(np.clip(f[y, x] * 2.2, 0, 3)); t[y, x] = rgba(cols[k], 205)
    return t

def floating_crystal(seed=2):
    r = R(seed); t = blank()
    C = [(70, 160, 190), (110, 210, 230), (160, 240, 250), (230, 255, 255)]
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            k = 0 if d > 9 else (1 if d > 6 else (2 if d > 3 else 3))
            if (x + y) % 5 == 0 and k < 3: k += 1
            t[y, x] = rgba(C[k])
    t[0, :] = t[15, :] = t[:, 0] = t[:, 15] = rgba((50, 110, 140))
    for _ in range(4): t[r.integers(1, 15), r.integers(1, 15)] = rgba((255, 255, 255))
    return t

def shroom_cap(bright):
    t = blank(); base = (120, 70, 170) if bright else (80, 50, 110)
    spot = (120, 236, 240) if bright else (70, 130, 150)
    r = R(3)
    for y in range(16):
        for x in range(16): t[y, x] = rgba(np.clip(np.array(base) + r.normal(0, 6, 3), 0, 255).astype(int))
    for (cx, cy, rr) in [(4, 4, 2.2), (11, 3, 1.6), (9, 10, 2.6), (3, 12, 1.5), (13, 13, 1.4)]:
        m = np.hypot(xx - cx, yy - cy) <= rr
        t[m] = rgba(spot)
        if bright: t[int(cy), int(cx)] = rgba((240, 255, 255))
    return t

def shroom_stem():
    t = blank(); r = R(4)
    for y in range(16):
        for x in range(16):
            c = (200, 190, 215) if x % 4 else (170, 160, 190)
            t[y, x] = rgba(np.clip(np.array(c) + r.normal(0, 5, 3), 0, 255).astype(int))
    return t

def drift_core():
    t = stone.copy()
    pts = [(3, 3), (4, 3), (5, 3), (5, 4), (5, 5), (10, 2), (10, 3), (11, 3), (12, 3), (12, 4), (2, 10), (3, 10), (3, 11), (3, 12), (4, 12),
           (11, 11), (12, 11), (12, 12), (12, 13), (11, 13), (7, 7), (8, 7), (7, 8), (8, 8), (6, 7), (9, 8), (7, 6), (8, 9)]
    for (x, y) in pts: t[y, x] = rgba((190, 110, 255))
    t[7:9, 7:9] = rgba((240, 200, 255))
    return t

def farmland(wet):
    t = dirt.copy().astype(int)
    if wet: t[:, :, :3] = (t[:, :, :3] * .7).astype(int)
    for y in (2, 6, 10, 14):
        t[y, :, :3] = (t[y, :, :3] * .6).astype(int)
    t[0, :, :3] = t[0, :, :3] + 10
    if wet:
        for x in range(0, 16, 5): t[7, x, :3] = (130, 90, 200)
    return np.clip(t, 0, 255).astype(np.uint8)

def berries():
    t = blank()
    for (cx, cy) in [(6, 7), (10, 8), (8, 11), (5, 11), (11, 12)]:
        for dx, dy in [(0, 0), (1, 0), (0, 1), (1, 1)]: t[cy + dy, cx + dx] = rgba((240, 100, 180))
        t[cy, cx] = rgba((255, 190, 225)); t[cy + 1, cx + 1] = rgba((190, 50, 130))
    for (x, y) in [(8, 3), (8, 4), (9, 5), (7, 5), (8, 6), (9, 2), (10, 2)]: t[y, x] = rgba((62, 168, 156))
    return t
def bread():
    t = blank()
    for y in range(6, 13):
        w = [4, 6, 7, 7, 7, 6, 5][y - 6]
        for x in range(8 - w, 8 + w): t[y, x] = rgba((200, 150, 210) if y < 9 else (160, 110, 170))
    for x in range(2, 14): t[12, x] = rgba((120, 80, 130))
    for (x, y) in [(4, 7), (7, 6), (10, 7), (12, 8)]: t[y, x] = rgba((240, 210, 255)); t[y + 1, x - 1] = rgba((150, 240, 250))
    return t

T = {
 "baies_de_faille": berries(), "pain_d_eclat": bread(),
 "nuage_de_faille": cloud(),
 "cristal_flottant": floating_crystal(),
 "champignon_pulsant_chapeau": shroom_cap(True), "champignon_pulsant_chapeau_sombre": shroom_cap(False),
 "champignon_pulsant_pied": shroom_stem(),
 "coeur_de_derive": drift_core(),
 "terre_labouree_dessus": farmland(False), "terre_labouree_humide_dessus": farmland(True),
}
for k, v in T.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")

F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 18); fs = ImageFont.truetype(F + "DejaVuSans.ttf", 14)
W, H = 1900, 980
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — planche des blocs à mécanique (v1)", font=ft, fill=(255, 235, 255))
d.text((40, 66), "Textures 16 × 16 px provisoires. Les comportements sont ceux du plan (section Dépaysement).", font=fs, fill=(215, 190, 240))
items = [
 ("Nuage de faille", "on rebondit dessus, on le traverse par le dessous ; translucide", ["nuage_de_faille"], ("nuage_de_faille", "nuage_de_faille")),
 ("Cristal flottant", "s’envole quand on le mine (attraper ou perdre)", ["cristal_flottant"], ("cristal_flottant", "cristal_flottant")),
 ("Champignon pulsant (bloc géant)", "chapeau qui s’allume et s’éteint avec la pulsation ; pied", ["champignon_pulsant_chapeau", "champignon_pulsant_chapeau_sombre", "champignon_pulsant_pied"], ("champignon_pulsant_chapeau", "champignon_pulsant_pied")),
 ("Cœur de dérive", "bloc caché au centre des îles dérivantes, qui les fait flotter", ["coeur_de_derive"], ("coeur_de_derive", "coeur_de_derive")),
 ("Terre de faille labourée", "sèche et humide ; seules les cultures de The Rift y poussent", ["terre_labouree_dessus", "terre_labouree_humide_dessus"], ("terre_labouree_humide_dessus", None)),
 ("Icônes de nourriture", "baies de faille (buisson) et pain d’éclat (blé d’éclat)", ["baies_de_faille", "pain_d_eclat"], None),
]
y = 110
for i, (name, desc, keys, isok) in enumerate(items):
    cx = 24 + (i % 2) * 940; cy = y + (i // 2) * 290
    d.rounded_rectangle((cx, cy, cx + 920, cy + 270), 14, fill=(32, 18, 56), outline=(140, 90, 200))
    d.text((cx + 20, cy + 12), name, font=fn, fill=(255, 240, 255)); d.text((cx + 20, cy + 38), desc, font=fs, fill=(215, 190, 240))
    x = cx + 20
    for k in keys: sh.alpha_composite(big(T[k], 10, checker=(isok is None or 'nuage' in k)), (x, cy + 70)); x += 176
    if isok is None: continue
    side = T[isok[1]] if isok[1] else dirt
    b = iso(T[isok[0]], side, 6); sh.alpha_composite(b, (x + 10, cy + 60))
sh.convert("RGB").save(Path(__file__).parent / "planche_mecanique_v1.png"); print("ok")
