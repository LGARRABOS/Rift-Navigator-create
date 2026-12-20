import numpy as np
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
src = (Path(__file__).resolve().parent / 'wood.py').read_text(encoding='utf-8')
exec(src[:src.index("# ---------- Bois de faille")])
# Textures du bois de The Rift (validees par Luc le 20 decembre 2026). Lancer : python -I blockbench/wood/wood2.py
from pathlib import Path
HERE = Path(__file__).resolve().parent
OUT = str(HERE / "textures") + "/"

def planks_calm(seed, cols):
    # grain discret façon vanilla : 4 lattes, lignes de fibre, peu de bruit
    r = R(seed); t = blank()
    for row in range(4):
        y0 = row * 4; joint = [3, 11, 7, 14][row]
        for y in range(y0, y0 + 4):
            for x in range(16):
                k = 2
                if y == y0 + 3: k = 0
                elif (x * 3 + y * 7 + row * 5) % 11 == 0 or (x + row * 4) % 9 == 0 and y == y0 + 1: k = 1
                elif y == y0: k = 3 if r.random() < .25 else 2
                if x == joint and y != y0 + 3: k = 0
                t[y, x] = rgba(cols[k])
    return t

def bark_calm(seed, cols):
    r = R(seed); t = blank()
    for x in range(16):
        k0 = 1 if x % 5 in (0, 3) else 2
        for y in range(16):
            k = k0
            if r.random() < .12: k = 0
            if r.random() < .08: k = 3
            t[y, x] = rgba(cols[k])
    return t

def top_calm(bark_c, cols):
    t = blank(); yy, xx = np.mgrid[0:16, 0:16]
    d = np.hypot(xx - 7.5, yy - 7.5)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15): t[y, x] = rgba(bark_c); continue
            t[y, x] = rgba(cols[1] if int(d[y, x]) % 3 == 0 else cols[2])
    return t

SPECIES = {
 "brume": dict(name="Bois de brume", bark=[(70, 78, 92), (92, 100, 116), (112, 120, 136), (134, 142, 158)],
               wood=[(108, 112, 128), (138, 144, 160), (160, 166, 182), (182, 188, 202)], leaf=[(92, 124, 140), (118, 152, 166), (146, 178, 190)]),
 "crepuscule": dict(name="Bois de crépuscule", bark=[(46, 34, 40), (64, 48, 56), (80, 62, 70), (98, 78, 86)],
               wood=[(70, 48, 54), (98, 70, 76), (118, 86, 92), (138, 104, 108)], leaf=[(96, 60, 110), (122, 82, 136), (150, 108, 160)]),
}
T2 = {}
for key, sp in SPECIES.items():
    pl = planks_calm(hash(key) % 100, sp["wood"])
    T2[f"buche_de_{key}"] = bark_calm(1, sp["bark"])
    T2[f"buche_de_{key}_dessus"] = top_calm(sp["bark"][1], sp["wood"])
    T2[f"planches_de_{key}"] = pl
    T2[f"feuilles_de_{key}"] = leaves(7 if key == "brume" else 8, sp["leaf"])
    T2[f"porte_de_{key}_haut"] = door(pl, sp["bark"][0], (190, 200, 220), True)
    T2[f"porte_de_{key}_bas"] = door(pl, sp["bark"][0], (190, 200, 220), False)
    T2[f"trappe_de_{key}"] = trapdoor(pl, sp["bark"][0], (190, 200, 220))
for k, v in T2.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")

# aperçu "construction" : petite maison 5x4 par essence + lignes de textures
exec(src[src.index("def iso("):src.index("F = \"/usr")])
F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 20)
fs = ImageFont.truetype(F + "DejaVuSans.ttf", 15); fm = ImageFont.truetype(F + "DejaVuSansMono.ttf", 11)

def facade(key, stone):
    pl = T2[f"planches_de_{key}"]; lg = T2[f"buche_de_{key}"]; dt = T2[f"porte_de_{key}_haut"]; db = T2[f"porte_de_{key}_bas"]
    grid = [["L", "P", "P", "P", "P", "P", "L"], ["L", "P", "W", "P", "W", "P", "L"], ["L", "P", "P", "DT", "P", "P", "L"], ["S", "S", "S", "DB", "S", "S", "S"]]
    n = 4; im = Image.new("RGBA", (7 * 16 * n, 4 * 16 * n), (0, 0, 0, 0))
    for j, row in enumerate(grid):
        for i, c in enumerate(row):
            t = {"L": lg, "P": pl, "DT": dt, "DB": db, "S": stone, "W": None}[c]
            if t is None:
                t = pl.copy(); t[3:13, 3:13] = rgba((150, 170, 210), 255); t[3:13, 7:9] = rgba(SPECIES[key]["bark"][0]); t[7:9, 3:13] = rgba(SPECIES[key]["bark"][0])
            im.alpha_composite(Image.fromarray(t, "RGBA").resize((16 * n, 16 * n), Image.NEAREST), (i * 16 * n, j * 16 * n))
    return im

stone = np.array(Image.open(HERE.parent / "terrain" / "textures" / "briques_de_faille.png").convert("RGBA"))
W = 1900; H = 1260
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((40, 26), "THE RIFT — deux essences de construction (v1)", font=ft, fill=(255, 235, 255))
d.text((40, 66), "Grain discret, peu de contraste, sans éclats lumineux : pour bâtir. Le bois de faille et le bois pétrifié restent, comme essences décoratives.", font=fs, fill=(215, 190, 240))
y = 110
for key, sp in SPECIES.items():
    d.rounded_rectangle((24, y, W - 24, y + 540), 14, fill=(32, 18, 56), outline=(140, 90, 200))
    d.text((48, y + 14), sp["name"], font=fn, fill=(255, 240, 255))
    d.text((48 + 260, y + 18), {"brume": "gris bleuté, clair et neutre (comme le bouleau ou le chêne clair)", "crepuscule": "mauve brun sombre et chaud (comme le chêne noir)"}[key], font=fs, fill=(215, 190, 240))
    x = 48
    for i, c in enumerate(sp["wood"] + sp["bark"]):
        d.rectangle((x + i * 44, y + 46, x + i * 44 + 38, y + 72), fill=c, outline=(0, 0, 0))
    xx = 48
    for k in ["buche_de_%s", "buche_de_%s_dessus", "planches_de_%s", "feuilles_de_%s", "porte_de_%s_haut", "porte_de_%s_bas", "trappe_de_%s"]:
        kk = k % key
        sh.alpha_composite(big(T2[kk], 8, checker=True), (xx, y + 90)); d.text((xx, y + 222), k.split("_de_")[0].replace("buche","bûche") + ("_dessus" if kk.endswith("dessus") else ("_haut" if kk.endswith("haut") else ("_bas" if kk.endswith("_bas") else ""))), font=fs, fill=(190, 170, 215)); xx += 150
    b = iso(T2[f"buche_de_{key}_dessus"], T2[f"buche_de_{key}"], 5); sh.alpha_composite(b, (xx + 10, y + 86))
    b2 = iso(T2[f"planches_de_{key}"], T2[f"planches_de_{key}"], 5); sh.alpha_composite(b2, (xx + 190, y + 86))
    d.text((48, y + 256), "Mosaïque de planches", font=fs, fill=(220, 200, 240))
    sh.alpha_composite(tile(T2[f"planches_de_{key}"], 5, 3, 4), (48, y + 280))
    d.text((420, y + 256), "Façade d’essai (bûches, planches, fenêtres, porte, soubassement en briques de faille)", font=fs, fill=(220, 200, 240))
    sh.alpha_composite(facade(key, stone), (420, y + 280))
    y += 570
sh.convert("RGB").save(HERE / "planche_bois_construction_v1.png"); print("ok")
