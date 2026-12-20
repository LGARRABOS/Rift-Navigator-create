import numpy as np
from PIL import Image, ImageDraw, ImageFont
src = open('/tmp/tex/dungeon.py').read()
exec(src[:src.index("T = {}")])
OUT = "/mnt/project-files/textures/donjons/"

def cracked(th, seed):
    t = bricks(th, seed); r = R(seed + 1)
    x, y = r.integers(2, 6), 0
    for i in range(16):
        t[y % 16, x % 16] = rgba(th["mort"]); y += 1; x += r.choice([0, 1, 1])
    x, y = 13, r.integers(4, 8)
    for i in range(6): t[y % 16, x % 16] = rgba(th["mort"]); x -= 1; y += r.choice([0, 1])
    return t
def tiles(th, seed):  # petites tuiles 4x4
    r = R(seed); t = blank(); t[:] = rgba(th["mort"])
    for ty in range(4):
        for tx in range(4):
            c = np.array(th["c"][int(r.integers(1, 4))])
            for y in range(ty * 4, ty * 4 + 3):
                for x in range(tx * 4, tx * 4 + 3):
                    t[y, x] = rgba(np.clip(c + r.normal(0, 4, 3) + (10 if y == ty * 4 else 0), 0, 255).astype(int))
    return t
def paving(th, seed):  # grandes dalles de sol 8x8
    r = R(seed); t = blank()
    for y in range(16):
        for x in range(16):
            t[y, x] = rgba(np.clip(np.array(th["c"][2]) + r.normal(0, 4, 3), 0, 255).astype(int))
    t[7, :] = t[:, 7] = rgba(th["c"][0]); t[8, :] = t[:, 8] = rgba(th["c"][3])
    t[0, :] = t[:, 0] = rgba(th["c"][3]); t[15, :] = t[:, 15] = rgba(th["c"][0])
    return t
def smooth(th, seed):
    r = R(seed); t = blank()
    for y in range(16):
        for x in range(16): t[y, x] = rgba(np.clip(np.array(th["c"][2]) + r.normal(0, 3, 3), 0, 255).astype(int))
    t[0, :] = t[:, 0] = rgba(th["c"][3]); t[15, :] = t[:, 15] = rgba(th["c"][1])
    return t
def lamp(th):
    t = blank(); t[:] = rgba(th["c"][1])
    t[0, :] = t[15, :] = t[:, 0] = t[:, 15] = rgba(th["c"][0])
    t[2:14, 2:14] = rgba(th["acc"])
    for i in range(2, 14): t[i, 7] = t[i, 8] = t[7, i] = t[8, i] = rgba(th["c"][0])
    t[3:6, 3:6] = rgba((255, 255, 255)); t[10:13, 10:13] = rgba((255, 255, 255))
    return t
def special(k, th, seed):
    t = bricks(th, seed); r = R(seed + 7)
    if k == "foret":  # racines pétrifiées qui traversent
        for start in (3, 11):
            x = start
            for y in range(16):
                t[y, x % 16] = rgba((150, 148, 166)); t[y, (x + 1) % 16] = rgba((110, 108, 126))
                if r.random() < .3: x += r.choice([-1, 1])
            t[r.integers(0, 16), start] = rgba(th["acc"])
    elif k == "cristaux":  # incrustations de cristal
        for (x, y) in [(3, 2), (10, 5), (5, 10), (12, 13), (1, 13)]:
            t[y, x] = rgba((255, 200, 255)); t[y, x + 1] = rgba(th["acc"]); t[y + 1, x] = rgba(th["acc"]); t[y + 1, x + 1] = rgba((180, 80, 200))
    else:  # suintement du vide
        for x in (2, 7, 12):
            h = int(r.integers(5, 13))
            for y in range(h): t[y, x] = rgba(th["acc"] if y == h - 1 else (90, 40, 140)); 
            t[h, x] = rgba((230, 180, 255))
    return t
SPECIAL = {"foret": "briques à racines", "cristaux": "briques incrustées de cristal", "abime": "briques suintantes"}

T = {}
for k, th in THEMES.items():
    T[f"briques_{k}"] = bricks(th, hash(k) % 50); T[f"briques_ciselees_{k}"] = chiseled(th)
    T[f"pilier_{k}"] = pillar(th); T[f"pilier_{k}_dessus"] = pillar_top(th)
    T[f"briques_fissurees_{k}"] = cracked(th, hash(k) % 50)
    T[f"tuiles_{k}"] = tiles(th, 3); T[f"dallage_{k}"] = paving(th, 4); T[f"pierre_lisse_{k}"] = smooth(th, 5)
    T[f"lampe_{k}"] = lamp(th); T[f"briques_speciales_{k}"] = special(k, th, 9)
for k, v in T.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")

F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 18); fs = ImageFont.truetype(F + "DejaVuSans.ttf", 13)
W, H = 1900, 1420
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — blocs de donjon v2 : 10 blocs par donjon", font=ft, fill=(255, 235, 255))
d.text((40, 66), "Les 4 de la v1 + fissurées, tuiles, dallage de sol, pierre lisse, lampe et un bloc propre au thème. Dalles, escaliers et murets possibles sur briques, tuiles et pierre lisse.", font=fs, fill=(215, 190, 240))
y = 100
for k, th in THEMES.items():
    d.rounded_rectangle((24, y, W - 24, y + 420), 14, fill=(32, 18, 56), outline=(140, 90, 200))
    d.text((44, y + 12), th["name"], font=fn, fill=(255, 240, 255))
    keys = [(f"briques_{k}", "briques"), (f"briques_fissurees_{k}", "fissurées"), (f"briques_speciales_{k}", SPECIAL[k]), (f"briques_ciselees_{k}", "ciselées"), (f"pilier_{k}", "pilier"),
            (f"tuiles_{k}", "tuiles"), (f"dallage_{k}", "dallage de sol"), (f"pierre_lisse_{k}", "pierre lisse"), (f"lampe_{k}", "lampe (lumière 15)")]
    x = 44
    for kk, lab in keys:
        sh.alpha_composite(big(T[kk], 7), (x, y + 44)); d.text((x, y + 162), lab, font=fs, fill=(200, 180, 225)); x += 130
    # salle d'essai en mur : piliers, briques variées, lampe, frise ciselée, sol dallage
    room = Image.new("RGBA", (10 * 24, 6 * 24))
    r = R(1)
    for j in range(6):
        for i in range(10):
            if i in (0, 9): kk = f"pilier_{k}"
            elif j == 5: kk = f"dallage_{k}"
            elif j == 0: kk = f"briques_ciselees_{k}"
            elif (i, j) in [(3, 2), (6, 2)]: kk = f"lampe_{k}"
            elif j == 4: kk = f"tuiles_{k}"
            else: kk = [f"briques_{k}", f"briques_{k}", f"briques_fissurees_{k}", f"briques_speciales_{k}"][int(r.integers(0, 4))]
            room.paste(Image.fromarray(T[kk], "RGBA").resize((24, 24), Image.NEAREST), (i * 24, j * 24))
    room = room.resize((room.width * 2, room.height * 2), Image.NEAREST)
    sh.alpha_composite(room, (x + 20, y + 44))
    d.text((44, y + 196), "Aperçu en blocs", font=fs, fill=(220, 200, 240))
    xb = 44
    for top, side in [(f"briques_speciales_{k}", f"briques_speciales_{k}"), (f"tuiles_{k}", f"tuiles_{k}"), (f"dallage_{k}", f"pierre_lisse_{k}"), (f"lampe_{k}", f"lampe_{k}")]:
        b = iso(T[top], T[side], 5); sh.alpha_composite(b, (xb, y + 218)); xb += b.width + 30
    y += 436
sh.convert("RGB").save("/mnt/project-files/textures/planche_donjons_v2.png"); print("ok")
