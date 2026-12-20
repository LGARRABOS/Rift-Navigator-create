import numpy as np
from PIL import Image, ImageDraw, ImageFont
src = open('/tmp/tex/wood.py').read()
exec(src[:src.index("# ---------- Bois de faille")])
exec(src[src.index("def iso("):src.index("F = \"/usr")])
OUT = "/mnt/project-files/textures/cristaux_minerais/"
stone = np.array(Image.open("/mnt/project-files/textures/terrain/pierre_de_faille.png").convert("RGBA"))

CR = [(150, 70, 200), (190, 100, 235), (220, 140, 250), (245, 200, 255)]
def crystal_block(seed=21):
    r = R(seed); t = blank()
    for y in range(16):
        for x in range(16):
            k = ((x + y) // 3 + (x - y) // 5) % 3
            t[y, x] = rgba(CR[k])
    for i in range(16):
        t[i, i] = rgba(CR[3]); t[i, 15 - i] = rgba(CR[0])
    for _ in range(5): t[r.integers(0, 16), r.integers(0, 16)] = rgba((255, 255, 255))
    return t

def cluster(size):
    t = blank()
    spikes = {"petite": [(7, 4, 1), (5, 2, 1), (10, 3, 1)], "moyenne": [(7, 8, 1), (4, 5, 1), (11, 6, 1), (9, 3, 0)],
              "grande": [(7, 13, 2), (3, 8, 1), (12, 9, 1), (5, 5, 0), (10, 4, 0)]}[size]
    for (x, h, w) in spikes:
        for y in range(16 - h, 16):
            for dx in range(-w, w + 1):
                if 0 <= x + dx < 16:
                    t[y, x + dx] = rgba(CR[1] if dx < 0 else (CR[2] if dx == 0 else CR[0]))
        t[15 - h, x] = rgba(CR[3])
    return t

ORES = {
 "fer": [(150, 120, 110), (200, 170, 150), (230, 210, 190)],
 "cuivre": [(150, 80, 50), (210, 120, 70), (110, 190, 150)],
 "zinc": [(120, 150, 150), (170, 205, 200), (215, 240, 235)],
 "or": [(190, 140, 40), (240, 200, 70), (255, 240, 150)],
 "redstone": [(140, 20, 20), (220, 40, 40), (255, 110, 110)],
 "lapis": [(30, 50, 140), (50, 90, 210), (110, 150, 255)],
 "cristal_de_braise": [(200, 80, 30), (255, 150, 50), (255, 230, 140)],
 "faille_riche": [(160, 50, 200), (220, 100, 255), (255, 200, 255)],
}
def ore(cols, seed):
    r = R(seed); t = stone.copy()
    spots = [(3, 3), (10, 2), (6, 8), (12, 10), (2, 12), (9, 13)]
    for (cx, cy) in spots:
        shape = [(0, 0), (1, 0), (0, 1), (1, 1)] + [(r.integers(-1, 3), r.integers(-1, 3)) for _ in range(2)]
        for i, (dx, dy) in enumerate(shape):
            x, y = (cx + dx) % 16, (cy + dy) % 16
            t[y, x] = rgba(cols[0] if dy == 1 or dx == -1 else cols[1])
        t[cy % 16, cx % 16] = rgba(cols[2])
    return t

T = {"bloc_de_cristal_de_faille": crystal_block()}
for s in ("petite", "moyenne", "grande"): T["grappe_" + s] = cluster(s)
for i, (k, c) in enumerate(ORES.items()): T["minerai_" + k] = ore(c, 30 + i)
for k, v in T.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")

F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 20)
fs = ImageFont.truetype(F + "DejaVuSans.ttf", 15)
W, H = 1900, 1140
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — planche des cristaux et des minerais (v1)", font=ft, fill=(255, 235, 255))
d.text((40, 66), "Minerais habillés dans la pierre de faille : ils donnent les objets normaux (fer brut, zinc brut de Create…) et portent les tags c:ores", font=fs, fill=(215, 190, 240))
y = 110
d.text((40, y), "Cristaux (champs de cristaux)", font=fn, fill=(255, 220, 255)); y += 34
d.rounded_rectangle((24, y, W - 24, y + 280), 14, fill=(32, 18, 56), outline=(140, 90, 200))
x = 48
for k, label in [("bloc_de_cristal_de_faille", "Bloc de cristal de faille"), ("grappe_petite", "Grappe petite"), ("grappe_moyenne", "Grappe moyenne"), ("grappe_grande", "Grappe grande")]:
    d.text((x, y + 14), label, font=fs, fill=(255, 240, 255)); sh.alpha_composite(big(T[k], 12, checker=True), (x, y + 42)); x += 220
b = iso(T["bloc_de_cristal_de_faille"], T["bloc_de_cristal_de_faille"], 7); sh.alpha_composite(b, (x + 20, y + 30))
y += 320
d.text((40, y), "Minerais (dans la pierre de faille)", font=fn, fill=(255, 220, 255)); y += 34
d.rounded_rectangle((24, y, W - 24, y + 620), 14, fill=(32, 18, 56), outline=(140, 90, 200))
names = {"fer": "Fer", "cuivre": "Cuivre", "zinc": "Zinc", "or": "Or", "redstone": "Redstone", "lapis": "Lapis", "cristal_de_braise": "Cristal de braise (combustible)", "faille_riche": "Faille riche"}
for i, k in enumerate(ORES):
    cx = 48 + (i % 4) * 460; cy = y + 16 + (i // 4) * 300
    d.text((cx, cy), names[k], font=fs, fill=(255, 240, 255))
    sh.alpha_composite(big(T["minerai_" + k], 12), (cx, cy + 28))
    b = iso(T["minerai_" + k], T["minerai_" + k], 5); sh.alpha_composite(b, (cx + 210, cy + 40))
sh.convert("RGB").save("/mnt/project-files/textures/planche_cristaux_minerais_v1.png"); print("ok")
