import numpy as np
from PIL import Image, ImageDraw, ImageFont
src = open('/tmp/tex/wood.py').read()
exec(src[:src.index("# ---------- Bois de faille")])
exec(src[src.index("def iso("):src.index("F = \"/usr")])
OUT = "/mnt/project-files/textures/donjons/"
yy, xx = np.mgrid[0:16, 0:16]

THEMES = {
 "foret": dict(name="Donjon de la forêt pétrifiée", c=[(62, 66, 72), (86, 90, 98), (108, 112, 120), (130, 134, 142)], mort=(40, 44, 50), acc=(140, 240, 255), extra=(80, 130, 90)),
 "cristaux": dict(name="Donjon des champs de cristaux", c=[(130, 110, 160), (160, 140, 190), (186, 168, 214), (210, 196, 234)], mort=(96, 80, 124), acc=(240, 120, 240), extra=(255, 220, 255)),
 "abime": dict(name="Donjon de l’abîme", c=[(26, 18, 40), (38, 28, 56), (52, 40, 74), (68, 54, 94)], mort=(14, 8, 24), acc=(190, 100, 255), extra=(120, 60, 180)),
}
def bricks(th, seed):
    r = R(seed); t = blank(); t[:] = rgba(th["mort"])
    for row in range(4):
        y0 = row * 4; off = 0 if row % 2 == 0 else 4
        for bx in range(-1, 3):
            x0 = bx * 8 + off; col = np.array(th["c"][int(r.integers(1, 4))])
            for y in range(y0, y0 + 3):
                for x in range(x0, x0 + 7):
                    if 0 <= x < 16:
                        c = col + r.normal(0, 4, 3) + (12 if y == y0 else (-10 if y == y0 + 2 else 0))
                        t[y, x] = rgba(np.clip(c, 0, 255).astype(int))
    for _ in range(5):  # détail propre au thème
        x, y = r.integers(0, 16, 2)
        t[y, x] = rgba(th["extra"]);
        if r.random() < .5: t[(y + 1) % 16, x] = rgba(th["extra"])
    return t
def chiseled(th):
    t = blank(); t[:] = rgba(th["c"][2])
    t[0, :] = t[:, 0] = rgba(th["c"][3]); t[15, :] = t[:, 15] = rgba(th["c"][0])
    t[2, 2:14] = t[13, 2:14] = t[2:14, 2] = t[2:14, 13] = rgba(th["c"][0])
    t[3, 3:13] = t[3:13, 3] = rgba(th["c"][1])
    d = abs(xx - 7.5) + abs(yy - 7.5)
    t[(d <= 4.5) & (d > 3)] = rgba(th["c"][0]); t[d <= 2] = rgba(th["acc"])
    return t
def pillar(th):
    t = blank()
    for x in range(16):
        k = 3 if x in (1, 2) else (0 if x in (0, 15, 13) else (1 if x in (12, 14) else 2))
        t[:, x] = rgba(th["c"][k])
    t[0:2, :] = t[14:16, :] = rgba(th["c"][0]); t[7:9, 6:10] = rgba(th["acc"])
    return t
def pillar_top(th):
    t = blank(); t[:] = rgba(th["c"][2])
    t[0, :] = t[15, :] = t[:, 0] = t[:, 15] = rgba(th["c"][0])
    m = np.hypot(xx - 7.5, yy - 7.5)
    t[(m < 5.5) & (m > 4.2)] = rgba(th["c"][0]); t[m < 2] = rgba(th["acc"])
    return t

STONE = (70, 64, 84); METAL = (120, 110, 130); METALD = (70, 64, 80); BRASS = (200, 160, 80)
def mechanism(state):
    t = blank(); t[:] = rgba(STONE)
    t[0, :] = t[15, :] = t[:, 0] = t[:, 15] = rgba(METALD)
    m = np.hypot(xx - 7.5, yy - 7.5)
    ring = (m < 6.2) & (m > 4.2)
    t[ring] = rgba(METAL)
    for a in range(8):  # dents d'engrenage
        ang = a * np.pi / 4; x = int(round(7.5 + 6.6 * np.cos(ang))); y = int(round(7.5 + 6.6 * np.sin(ang)))
        t[y, x] = rgba(METAL)
    core = m < 2.6
    if state == "casse":
        t[core] = rgba((40, 34, 48))
        for (x, y) in [(5, 3), (6, 4), (7, 5), (9, 10), (10, 11), (11, 12)]: t[y, x] = rgba((30, 24, 36))
        t[ring & (xx > 9) & (yy < 7)] = rgba(STONE)  # morceau manquant
    elif state == "repare":
        t[core] = rgba(BRASS); t[7:9, 7:9] = rgba((240, 210, 120))
    else:
        t[core] = rgba((200, 130, 255)); t[7:9, 7:9] = rgba((255, 230, 255))
        for (x, y) in [(1, 7), (14, 8), (7, 1), (8, 14)]: t[y, x] = rgba((200, 130, 255))
    return t
def door(opened):
    t = blank(); t[:] = rgba((40, 32, 56))
    t[0, :] = t[:, 0] = t[:, 15] = t[15, :] = rgba((90, 80, 110))
    if opened:
        t[2:14, 2:14] = 0
        t[2:14, 1] = t[2:14, 14] = rgba((190, 100, 255))
    else:
        t[1:15, 7:9] = rgba((20, 14, 30))
        for y in range(2, 14, 3): t[y, 3:6] = rgba((70, 60, 90)); t[y, 10:13] = rgba((70, 60, 90))
        t[6:10, 6:10] = rgba((190, 100, 255)); t[7:9, 7:9] = rgba((255, 220, 255))
    return t
def spawner():
    t = blank()
    for y in range(16):
        for x in range(16):
            if x % 4 == 0 or y % 4 == 0 or x == 15 or y == 15: t[y, x] = rgba((60, 50, 80))
    t[6:10, 6:10] = rgba((190, 100, 255), 200); t[7:9, 7:9] = rgba((255, 220, 255), 220)
    return t

T = {}
for k, th in THEMES.items():
    T[f"briques_{k}"] = bricks(th, hash(k) % 50); T[f"briques_ciselees_{k}"] = chiseled(th)
    T[f"pilier_{k}"] = pillar(th); T[f"pilier_{k}_dessus"] = pillar_top(th)
for s in ("casse", "repare", "alimente"): T[f"mecanisme_{s}"] = mechanism(s)
T["porte_finale_scellee"] = door(False); T["porte_finale_ouverte"] = door(True); T["generateur_de_creatures"] = spawner()
for k, v in T.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")

F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 18); fs = ImageFont.truetype(F + "DejaVuSans.ttf", 14)
W, H = 1900, 1180
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — planche des blocs de donjon (v1)", font=ft, fill=(255, 235, 255))
d.text((40, 66), "Une palette par type de donjon (briques, briques ciselées, pilier), puis les blocs communs. Incassables dans les donjons, sauf mention.", font=fs, fill=(215, 190, 240))
y = 104
for k, th in THEMES.items():
    d.rounded_rectangle((24, y, W - 24, y + 236), 14, fill=(32, 18, 56), outline=(140, 90, 200))
    d.text((44, y + 12), th["name"], font=fn, fill=(255, 240, 255))
    x = 44
    for kk, lab in [(f"briques_{k}", "briques"), (f"briques_ciselees_{k}", "ciselées"), (f"pilier_{k}", "pilier"), (f"pilier_{k}_dessus", "pilier, dessus")]:
        sh.alpha_composite(big(T[kk], 10), (x, y + 44)); d.text((x, y + 208), lab, font=fs, fill=(200, 180, 225)); x += 176
    for top, side in [(f"briques_{k}", f"briques_{k}"), (f"briques_ciselees_{k}", f"briques_ciselees_{k}"), (f"pilier_{k}_dessus", f"pilier_{k}")]:
        b = iso(T[top], T[side], 5); sh.alpha_composite(b, (x + 10, y + 40)); x += b.width + 20
    wall = Image.new("RGBA", (6 * 32, 4 * 32))
    pat = [["P", "B", "B", "B", "B", "P"], ["P", "B", "C", "C", "B", "P"], ["P", "B", "B", "B", "B", "P"], ["P", "C", "B", "B", "C", "P"]]
    for j, row in enumerate(pat):
        for i, c in enumerate(row):
            src_t = {"P": T[f"pilier_{k}"], "B": T[f"briques_{k}"], "C": T[f"briques_ciselees_{k}"]}[c]
            wall.paste(Image.fromarray(src_t, "RGBA").resize((32, 32), Image.NEAREST), (i * 32, j * 32))
    sh.alpha_composite(wall, (x + 20, y + 44))
    y += 252
d.rounded_rectangle((24, y, W - 24, y + 300), 14, fill=(32, 18, 56), outline=(140, 90, 200))
d.text((44, y + 12), "Blocs communs aux donjons", font=fn, fill=(255, 240, 255))
x = 44
for kk, lab in [("mecanisme_casse", "mécanisme cassé"), ("mecanisme_repare", "réparé"), ("mecanisme_alimente", "alimenté (énergie de faille)"),
                ("porte_finale_scellee", "porte finale scellée"), ("porte_finale_ouverte", "ouverte"), ("generateur_de_creatures", "générateur de créatures")]:
    sh.alpha_composite(big(T[kk], 10, checker=True), (x, y + 50)); d.text((x, y + 214), lab, font=fs, fill=(200, 180, 225)); x += 236
b = iso(T["mecanisme_alimente"], T["mecanisme_alimente"], 6); sh.alpha_composite(b, (x, y + 40))
sh.convert("RGB").save("/mnt/project-files/textures/planche_donjons_v1.png"); print("ok")
