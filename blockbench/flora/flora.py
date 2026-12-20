from pathlib import Path
import numpy as np, math
from PIL import Image, ImageDraw, ImageFont
src = open(Path(__file__).parent.parent / 'wood' / 'wood.py').read()
exec(src[:src.index("# ---------- Bois de faille")])
exec(src[src.index("def big("):src.index("F = \"/usr")])
OUT = str(Path(__file__).parent / "textures") + "/"
r0 = R(5)
def P(t, x, y, c, a=255):
    if 0 <= x < 16 and 0 <= y < 16: t[y, x] = rgba(c, a)
def stem(t, x, y0, y1, c, sway=0):
    for y in range(y1, y0 + 1):
        P(t, x + int(round(sway * (y0 - y) / max(1, y0 - y1))), y, c)

GR = [(34, 112, 112), (46, 140, 134), (62, 168, 156), (96, 204, 184)]
BK = [(80, 54, 100), (100, 72, 124)]
FR = [(200, 60, 140), (240, 100, 180), (255, 180, 220)]

def bush(fruits):
    t = blank(); r = R(9); yy, xx = np.mgrid[0:16, 0:16]
    m = ((xx - 7.5) / 7.5) ** 2 + ((yy - 9) / 6.5) ** 2
    for y in range(16):
        for x in range(16):
            if m[y, x] <= 1 and r.random() > .12: t[y, x] = rgba(GR[int(r.integers(0, 4))])
    stem(t, 7, 15, 12, BK[0]); stem(t, 8, 15, 13, BK[1])
    if fruits:
        for (x, y) in [(4, 7), (10, 6), (7, 10), (12, 11), (3, 12), (9, 4)]:
            P(t, x, y, FR[1]); P(t, x + 1, y, FR[0]); P(t, x, y - 1, FR[2])
    return t

def edible():  # bulbe de brume : feuilles + bulbe pâle
    t = blank()
    for x, y in [(6, 13), (7, 13), (8, 13), (9, 13), (6, 14), (7, 14), (8, 14), (9, 14), (7, 12), (8, 12), (7, 15), (8, 15)]: P(t, x, y, (200, 200, 230))
    P(t, 7, 12, (240, 240, 255)); P(t, 6, 13, (150, 150, 190)); P(t, 9, 14, (150, 150, 190))
    for i in range(7):
        P(t, 7 - i // 2, 11 - i, GR[1 + i % 2]); P(t, 8 + i // 2, 11 - i, GR[2]); P(t, 8, 11 - i, GR[3] if i > 4 else GR[1])
    return t

def mushroom(bright):
    t = blank(); cap = (110, 236, 240) if bright else (70, 160, 180); spot = (255, 255, 255) if bright else (170, 220, 230)
    for y in range(9, 16): P(t, 7, y, (190, 180, 210)); P(t, 8, y, (160, 150, 185))
    for y in range(4, 9):
        w = [2, 4, 5, 6, 6][y - 4]
        for x in range(8 - w, 8 + w): P(t, x, y, cap)
    for x, y in [(5, 6), (9, 5), (11, 7), (7, 7)]: P(t, x, y, spot)
    for x in range(2, 14): P(t, x, 9, (60, 120, 150))
    # petit second champignon
    for y in range(12, 16): P(t, 12, y, (190, 180, 210))
    for x in range(10, 15): P(t, x, 11, cap)
    for x in range(11, 14): P(t, x, 10, cap)
    return t

def tallgrass(part=None):
    t = blank(); r = R(17 if part != "haut" else 18)
    for k in range(7):
        x = 1 + k * 2 + int(r.integers(0, 2)); h = int(r.integers(7, 15))
        if part == "bas": h = 16
        sway = r.choice([-2, -1, 1, 2])
        for i in range(h):
            P(t, x + int(sway * i / 16), 15 - i, GR[min(3, i * 4 // 16 + (k % 2))])
        if part != "bas" and r.random() < .4: P(t, x + int(sway * h / 16), 15 - h, (120, 236, 240))
    return t

# cultures : 4 stades chacune
def crop(kind, stage):
    t = blank(); r = R(40 + stage)
    xs = [2, 6, 10, 13]
    for x in xs:
        h = [3, 6, 10, 13][stage]
        if kind == "ble":   # blé d'éclat : tiges vertes, épis de cristal
            stem(t, x, 15, 15 - h, GR[1] if stage < 3 else (120, 150, 120), sway=1)
            P(t, x - 1, 15 - h // 2, GR[2])
            if stage >= 2:
                for i in range(3 if stage == 3 else 2): P(t, x + 1, 15 - h + i, (200, 150, 250) if stage == 3 else GR[3]); P(t, x, 15 - h + i - 1, (240, 210, 255) if stage == 3 else GR[2])
        elif kind == "racine":  # racine d'ombre : rosette de feuilles sombres
            hh = [2, 4, 6, 8][stage]
            for i in range(hh):
                P(t, x, 15 - i, (90, 70, 120)); P(t, x - 1 + (i % 2) * 2, 14 - i, (120, 90, 150))
            if stage == 3: P(t, x, 15, (60, 40, 80)); P(t, x + 1, 15, (180, 120, 220))
        else:  # baie-lanterne : tige + gousses lumineuses
            stem(t, x, 15, 15 - h, (60, 110, 100))
            P(t, x + 1, 15 - h // 2, GR[1]); P(t, x - 1, 15 - h // 3, GR[2])
            if stage >= 2:
                c = (255, 200, 90) if stage == 3 else (150, 140, 90)
                P(t, x, 15 - h - 1, c); P(t, x + 1, 15 - h, c); P(t, x, 15 - h + 1, c); P(t, x - 1, 15 - h, c)
    return t

def item_seed(c1, c2):
    t = blank()
    for x, y in [(5, 9), (9, 6), (10, 11), (6, 4), (4, 12)]:
        P(t, x, y, c1); P(t, x + 1, y, c2); P(t, x, y + 1, c2)
    return t
def item_harvest(kind):
    t = blank()
    if kind == "ble":
        for i in range(12): P(t, 3 + i // 2, 14 - i, (120, 150, 120))
        for i in range(6): P(t, 8 + i // 2, 7 - i, (200, 150, 250)); P(t, 9 + i // 2, 7 - i, (240, 210, 255)); P(t, 7 + i // 2, 8 - i, (170, 120, 230))
    elif kind == "racine":
        for y in range(5, 14):
            w = [1, 2, 3, 3, 3, 3, 2, 2, 1][y - 5]
            for x in range(8 - w, 8 + w): P(t, x, y, (110, 80, 140) if x < 8 else (80, 56, 106))
        P(t, 7, 7, (180, 120, 220)); P(t, 8, 10, (180, 120, 220))
        for y in range(1, 5): P(t, 7 + (y % 2), y, GR[1])
    else:
        for y in range(4, 13):
            w = [2, 3, 4, 4, 4, 4, 3, 2, 1][y - 4]
            for x in range(8 - w, 8 + w): P(t, x, y, (255, 200, 90) if (x + y) % 3 else (255, 240, 170))
        P(t, 8, 3, (60, 110, 100)); P(t, 8, 2, (60, 110, 100)); P(t, 9, 2, GR[2])
    return t

T = {
 "buisson_a_fruits": bush(False), "buisson_a_fruits_mur": bush(True),
 "bulbe_de_brume": edible(),
 "champignon_lumineux": mushroom(True), "champignon_lumineux_eteint": mushroom(False),
 "herbe_haute_de_faille": tallgrass(), "grande_herbe_bas": tallgrass("bas"), "grande_herbe_haut": tallgrass("haut"),
}
CROPS = {"ble": ("Blé d’éclat", "pain d’éclat"), "racine": ("Racine d’ombre", "comme la pomme de terre"), "lanterne": ("Baie-lanterne", "fruit lumineux, luit dans la main")}
for k in CROPS:
    for s in range(4): T[f"culture_{k}_stade_{s}"] = crop(k, s)
T["graines_ble"] = item_seed((170, 140, 220), (120, 90, 170)); T["recolte_ble"] = item_harvest("ble")
T["graines_racine"] = item_seed((110, 80, 140), (70, 50, 90)); T["recolte_racine"] = item_harvest("racine")
T["graines_lanterne"] = item_seed((255, 200, 90), (180, 130, 50)); T["recolte_lanterne"] = item_harvest("lanterne")
for k, v in T.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")

def cross(t, s=7):  # aperçu en croix sur un bloc d'herbe
    grass = np.array(Image.open(Path(__file__).parent.parent / "terrain" / "textures" / "herbe_de_faille_dessus.png").convert("RGBA"))
    W = 32 * s; im = Image.new("RGBA", (W, W + 16 * s), (0, 0, 0, 0)); d = ImageDraw.Draw(im); ox, oy = W // 2, 16 * s
    for v in range(16):
        for u in range(16):
            p = lambda a, b: (ox + (a - b) * s, oy + (a + b) * s / 2)
            d.polygon([p(u, v), p(u + 1, v), p(u + 1, v + 1), p(u, v + 1)], fill=tuple(int(c * .8) for c in grass[v, u, :3]))
    spr = Image.fromarray(t, "RGBA").resize((16 * s, 16 * s), Image.NEAREST)
    im.alpha_composite(spr, (ox - 8 * s, oy - 8 * s))
    return im

F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 20); fs = ImageFont.truetype(F + "DejaVuSans.ttf", 15)
W, H = 1900, 1160
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — planche de la flore et des cultures (v1)", font=ft, fill=(255, 235, 255))
d.text((40, 66), "Sprites 16 × 16 px en croix, comme les plantes vanilla. Noms des cultures provisoires.", font=fs, fill=(215, 190, 240))
y = 110; d.text((40, y), "Flore", font=fn, fill=(255, 220, 255)); y += 34
d.rounded_rectangle((24, y, W - 24, y + 260), 14, fill=(32, 18, 56), outline=(140, 90, 200))
x = 48
for k, lab in [("buisson_a_fruits", "Buisson à fruits"), ("buisson_a_fruits_mur", "… avec fruits"), ("bulbe_de_brume", "Bulbe de brume (comestible)"), ("champignon_lumineux", "Champignon lumineux"), ("champignon_lumineux_eteint", "… phase sombre"), ("herbe_haute_de_faille", "Herbe haute"), ("grande_herbe_haut", "Grande herbe (haut)"), ("grande_herbe_bas", "Grande herbe (bas)")]:
    d.text((x, y + 14), lab, font=fs, fill=(255, 240, 255)); sh.alpha_composite(big(T[k], 10, checker=True), (x, y + 42)); x += 226
y += 300; d.text((40, y), "Cultures (4 stades, graines, récolte)", font=fn, fill=(255, 220, 255)); y += 34
for k, (name, note) in CROPS.items():
    d.rounded_rectangle((24, y, W - 24, y + 200), 14, fill=(32, 18, 56), outline=(140, 90, 200))
    d.text((48, y + 12), f"{name}  ·  {note}", font=fs, fill=(255, 240, 255))
    x = 48
    for s in range(4): sh.alpha_composite(big(T[f"culture_{k}_stade_{s}"], 9, checker=True), (x, y + 40)); x += 160
    sh.alpha_composite(big(T[f"graines_{k}"], 9, checker=True), (x + 40, y + 40)); d.text((x + 40, y + 186 - 4), "graines", font=fs, fill=(200, 180, 225))
    sh.alpha_composite(big(T[f"recolte_{k}"], 9, checker=True), (x + 200, y + 40)); d.text((x + 200, y + 182), "récolte", font=fs, fill=(200, 180, 225))
    c = cross(T[f"culture_{k}_stade_3"], 5); sh.alpha_composite(c, (x + 400, y + 10))
    y += 220
sh.convert("RGB").save(Path(__file__).parent / "planche_flore_v1.png"); print("ok")
