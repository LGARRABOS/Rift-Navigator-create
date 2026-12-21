import numpy as np
from PIL import Image, ImageDraw, ImageFont
s = open("/tmp/tex/biomes.py").read()
exec(s[:s.index("T = {")])
OUT = "/mnt/project-files/textures/biomes/"
def stone_like(seed, cols, n=9, rad=(2, 5)):
    r = rng(seed); f = blobs(r, n, rad) + r.normal(0, .35, (16, 16)); return shade(f, cols, [-.1, .45, 1.1])
def cobble(seed, cols, mortar):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8); t[:] = list(mortar) + [255]
    pts = r.uniform(0, 16, (9, 2)); yy, xx = np.mgrid[0:16, 0:16]
    d = np.stack([np.hypot(np.minimum(abs(xx - px), 16 - abs(xx - px)), np.minimum(abs(yy - py), 16 - abs(yy - py))) for px, py in pts])
    s2 = np.sort(d, 0); idx = np.argmin(d, 0); edge = (s2[1] - s2[0]) < 1.0
    for i in range(9):
        c = cols[i % len(cols)]; m = (idx == i) & ~edge; t[m] = list(c) + [255]
        hi = m & (np.roll(edge, 1, 0)); t[hi] = [min(255, v + 18) for v in c] + [255]
    return t
def bricks(seed, cols, mortar, h=4, w=8):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            off = (w // 2) if (y // h) % 2 else 0
            if y % h == h - 1 or (x + off) % w == w - 1: t[y, x] = list(mortar) + [255]
            else: t[y, x] = list(cols[int(r.integers(0, len(cols)))]) + [255]
    return t
def polished(seed, cols):
    t = stone_like(seed, [cols[1], cols[1], cols[2], cols[2]], 4, (4, 8)); t[0, :, :3] = t[:, 0, :3] = cols[3]; t[15, :, :3] = t[:, 15, :3] = cols[0]; return t
def flower(stem, petal, center, seed=0, tall=False):
    t = np.zeros((16, 16, 4), np.uint8)
    for y in range(7, 16): t[y, 8] = list(stem) + [255]
    t[11, 6:8] = t[13, 9:11] = list(stem) + [255]
    for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (1, -1), (-1, 1), (1, 1), (-2, 0), (2, 0), (0, -2)]:
        t[5 + dy, 8 + dx] = list(petal) + [255]
    t[5, 8] = list(center) + [255]; return t
def fern(c1, c2, seed=0):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8)
    for k, (x0, dx) in enumerate([(7, -1), (8, 1), (6, -1), (9, 1), (8, 0)]):
        x = x0
        for y in range(15, 3 + k, -1):
            t[y, int(np.clip(x, 0, 15))] = list(c1 if y % 2 else c2) + [255]
            if y % 3 == 0: x += dx
    return t
def shrub(c1, c2, seed=0):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8)
    for b in range(6):
        x, y = 8.0, 15.0; ang = r.uniform(-1.3, 1.3)
        for k in range(10):
            t[int(y), int(np.clip(x, 0, 15))] = list(c1 if k < 5 else c2) + [255]
            x += np.sin(ang); y -= np.cos(ang) * 1.1
            if y < 1: break
    return t
def crystal_block(base, light, dark, seed):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            v = ((x + y + int(r.integers(0, 2))) // 4) % 3
            t[y, x] = list([dark, base, light][v]) + [255]
    for i in range(16): t[i, (15 - i)] = list(light) + [255]
    for _ in range(4): x, y = r.integers(1, 15, 2); t[y, x] = [255, 255, 255, 255]
    return t
def cluster(c, light, size, seed):
    t = np.zeros((16, 16, 4), np.uint8); r = rng(seed)
    for cx, h in [(8, size), (5, size - 3), (11, size - 2)]:
        for y in range(16 - h, 16):
            w = 1 if y < 16 - h + 2 else 2
            for x in range(cx - w + 1, cx + w): t[y, x] = list(c if x < cx else light) + [255]
    return t
def geode_shell(seed):
    r = rng(seed); f = r.normal(0, .5, (16, 16)) + blobs(r, 6, (2, 4)) * .5
    t = shade(f, [(180, 176, 190), (204, 200, 212), (222, 218, 228), (240, 238, 244)], [-.6, .2, 1])
    for _ in range(5): x, y = r.integers(0, 16, 2); t[y, x, :3] = (150, 140, 170)
    return t
def budding(base, light, dark, seed):
    t = crystal_block(base, light, dark, seed)
    for (x, y) in [(3, 3), (11, 4), (6, 10), (12, 12)]:
        t[y - 1:y + 2, x] = [255, 255, 255, 255]; t[y, x - 1:x + 2] = [255, 255, 255, 255]; t[y, x] = list(light) + [255]
    return t
def bone_log(seed):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8); C = [(176, 168, 152), (200, 192, 176), (216, 208, 192), (232, 226, 212)]
    for x in range(16):
        base = 1 + (x % 5 == 0) * -1 + (x % 7 == 3)
        for y in range(16): t[y, x] = list(C[int(np.clip(base + (r.random() < .2) - (r.random() < .15), 0, 3))]) + [255]
    for y in r.integers(0, 16, 3): t[y, r.integers(0, 16)] = [130, 230, 255, 255]
    return t
def bone_log_top(seed):
    t = np.zeros((16, 16, 4), np.uint8); yy, xx = np.mgrid[0:16, 0:16]; d = np.maximum(abs(xx - 7.5), abs(yy - 7.5))
    C = [(176, 168, 152), (232, 226, 212), (210, 202, 186), (226, 220, 206)]
    for i, c in enumerate(C): t[(d.astype(int) // 2 % 4 == i) if i else (d > 6.5)] = list(c) + [255]
    t[(d > 6.5)] = list(C[0]) + [255]; t[6:10, 6:10] = [150, 140, 125, 255]; return t
def vine(c1, c2, seed):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8)
    for x0 in (2, 7, 12):
        x = x0
        for y in range(16):
            t[y, x] = list(c1) + [255]
            if r.random() < .4: t[y, min(15, x + 1)] = list(c2) + [255]
            if r.random() < .3: x = int(np.clip(x + r.choice([-1, 1]), 0, 15))
    return t
def mushroom_cap(base, dark, spot, seed):
    r = rng(seed); f = r.normal(0, .5, (16, 16)); t = shade(f, [dark, base, base], [-.6, .6])
    for (x, y, rr) in [(4, 4, 2), (11, 3, 1), (9, 10, 2), (3, 12, 1), (13, 13, 1)]:
        t[max(0, y - rr):y + rr + 1, x] = list(spot) + [255]; t[y, max(0, x - rr):x + rr + 1] = list(spot) + [255]
    return t
def glow_bulb(seed):
    t = np.zeros((16, 16, 4), np.uint8)
    for y in range(9, 16): t[y, 8] = [70, 30, 60, 255]
    t[12, 6:8] = t[14, 9:11] = [70, 30, 60, 255]
    for y in range(3, 9):
        w = [1, 2, 3, 3, 2, 1][y - 3]
        t[y, 8 - w:9 + w] = [255, 70, 120, 255]
    t[4:7, 7:9] = [255, 190, 210, 255]; return t

SL = [(70, 74, 88), (84, 88, 102), (98, 102, 116), (112, 116, 130)]
AB = [(22, 15, 36), (32, 23, 50), (44, 32, 66), (60, 44, 88)]
ST = [(66, 56, 84), (84, 73, 104), (98, 86, 120), (116, 104, 140)]
def mono_strata(cols, seed):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            v = 1 + (1 if (y + int(np.sin(x / 2.5) * 1.2)) % 5 == 0 else 0) - (1 if r.random() < .15 else 0) + (1 if r.random() < .1 else 0)
            t[y, x] = list(cols[int(np.clip(v, 0, 3))]) + [255]
    return t
ROSE = [(176, 130, 166), (206, 162, 196), (226, 190, 214), (240, 214, 230)]
WHITE = [(206, 196, 206), (226, 218, 228), (240, 234, 242), (252, 248, 252)]
MAUVE = [(110, 74, 120), (138, 96, 148), (160, 116, 170), (184, 140, 192)]
CYN = ((90, 200, 230), (180, 245, 255), (50, 140, 180)); MAG = ((220, 80, 210), (255, 170, 245), (150, 40, 150))

N = {}
# Recifs
N["galets_de_faille"] = cobble(21, ST[1:], ST[0])
N["mousse_de_faille"] = stone_like(22, [(56, 96, 52), (74, 118, 60), (96, 138, 66), (124, 158, 74)], 8, (2, 4))
N["lierre_de_faille"] = vine((70, 120, 60), (110, 150, 70), 23)
N["fleur_de_recif_doree"] = flower((70, 110, 60), (240, 190, 70), (255, 240, 170))
N["fleur_de_recif_bleue"] = flower((70, 110, 60), (110, 160, 250), (230, 240, 255))

GOLD = [(150, 104, 34), (188, 140, 52), (214, 168, 70), (238, 204, 110)]
N["mousse_doree_dessus"] = stone_like(50, GOLD, 8, (2, 4))
for _ in range(6):
    xx, yy = rng(51).integers(0, 16, 2); N["mousse_doree_dessus"][yy, xx, :3] = (255, 236, 160)
_side = np.array(Image.open("/tmp/ex/rift_dirt.png").convert("RGBA"))[:16, :16].copy()
_r = rng(52)
for x in range(16):
    dpt = 3 + int(_r.integers(0, 3)); _side[:dpt, x] = N["mousse_doree_dessus"][:dpt, x]
N["mousse_doree_cote"] = _side
N["herbe_doree"] = flower((150, 110, 40), (238, 204, 110), (238, 204, 110))
_t = np.zeros((16, 16, 4), np.uint8)
for k, x in enumerate([2, 5, 7, 10, 13]):
    for y in range(16 - (6 + (k * 3) % 7), 16): _t[y, x] = list(GOLD[2 if y % 3 else 3]) + [255]
N["herbe_doree"] = _t
# Foret
N["buche_d_os"] = bone_log(24); N["buche_d_os_dessus"] = bone_log_top(25)
N["galets_d_ardoise"] = cobble(26, SL[1:], SL[0])
N["ardoise_polie"] = polished(27, SL)
N["briques_d_ardoise"] = bricks(28, SL[1:], SL[0])
N["gravier_de_cendre"] = cobble(29, [(130, 128, 130), (156, 152, 150), (176, 172, 170)], (100, 98, 102))
N["buisson_mort"] = shrub((140, 132, 120), (190, 182, 168), 30)
# Cristaux
N["pierre_en_strates_rose"] = mono_strata(ROSE, 31)
N["pierre_en_strates_blanche"] = mono_strata(WHITE, 32)
N["pierre_en_strates_mauve"] = mono_strata(MAUVE, 33)
N["gres_de_cristal"] = mono_strata([(212, 184, 206), (228, 202, 222), (240, 222, 236), (250, 238, 246)], 34)
N["gres_de_cristal_dessus"] = crystal_sand(35)
N["bloc_de_cristal_cyan"] = crystal_block(*CYN, 36)
N["bloc_de_cristal_magenta"] = crystal_block(*MAG, 37)
N["amas_de_cristal_cyan"] = cluster(CYN[0], CYN[1], 12, 38)
N["amas_de_cristal_magenta"] = cluster(MAG[0], MAG[1], 12, 39)
N["coquille_de_geode"] = geode_shell(40)
N["cristal_bourgeonnant"] = budding(*MAG, 41)
# Abime
N["galets_d_abime"] = cobble(42, AB[1:], AB[0])
N["pierre_d_abime_fissuree"] = stone_like(43, AB)
x, y = 1, 2
for i in range(22):
    N["pierre_d_abime_fissuree"][y % 16, x % 16] = [240, 50, 90, 255] if i % 3 else [120, 24, 54, 255]
    x += 1 if i % 4 else 0; y += [1, 0, 1, -1][i % 4]
N["tapis_de_mousse_d_abime"] = T0 = abyss_moss_top(44)
N["fougere_noire"] = fern((40, 26, 44), (70, 40, 70), 45)
N["bulbe_rouge"] = glow_bulb(46)
N["champignon_pulsant_pourpre"] = mushroom_cap((120, 30, 70), (84, 18, 50), (255, 80, 130), 47)
def lichen(seed):
    r = rng(seed); t = np.zeros((16, 16, 4), np.uint8); m = blobs(r, 7, (1.5, 3)) + r.normal(0, .2, (16, 16))
    C = [(170, 180, 170), (196, 204, 192), (222, 228, 216)]
    for c, th in zip(C, [.6, .9, 1.3]): t[m > th] = list(c) + [255]
    return t
def sprouts(seed):
    t = np.zeros((16, 16, 4), np.uint8)
    for x, h, c in [(2, 5, CYN), (5, 8, MAG), (8, 6, CYN), (11, 9, MAG), (14, 5, CYN)]:
        for y in range(16 - h, 16): t[y, x] = list(c[0] if y > 16 - h + 1 else c[1]) + [255]
        t[16 - h, x] = [255, 255, 255, 255]
    return t
def lantern_flower(seed):
    t = np.zeros((16, 16, 4), np.uint8)
    for y in range(4, 16): t[y, 8] = [90, 120, 50, 255]
    t[10, 6:8] = t[13, 9:11] = [90, 120, 50, 255]
    for y in range(4, 10):
        w = [1, 2, 3, 3, 2, 1][y - 4]; t[y, 8 - w:9 + w] = [255, 200, 80, 255]
    t[5:8, 7:9] = [255, 245, 190, 255]; t[3, 7:10] = [90, 120, 50, 255]; return t
def ash_mushroom(seed):
    t = np.zeros((16, 16, 4), np.uint8)
    for x0, h in [(5, 7), (11, 5)]:
        for y in range(16 - h, 16): t[y, x0] = [200, 194, 184, 255]
        t[16 - h - 2:16 - h, x0 - 2:x0 + 3] = [150, 146, 150, 255]; t[16 - h - 1, x0 - 1:x0 + 2] = [140, 230, 255, 255]
    return t
N["lichen_pale"] = lichen(60)
N["pousses_de_cristal"] = sprouts(61)
N["fleur_lanterne_doree"] = lantern_flower(62)
N["champignon_de_cendre"] = ash_mushroom(63)
N["planches_d_os"] = bricks(64, [(200, 192, 176), (214, 206, 190), (226, 220, 206)], (160, 150, 134), 4, 16)
for k in ("fleur_lanterne_doree", "champignon_de_cendre"):
    e = np.zeros_like(N[k]); m = (N[k][:, :, 0].astype(int) > 240) | (N[k][:, :, 2].astype(int) > 240); e[m] = N[k][m]; N[k + "_e"] = e
for k in ("pierre_d_abime_fissuree", "champignon_pulsant_pourpre", "bulbe_rouge", "bloc_de_cristal_cyan", "bloc_de_cristal_magenta"):
    e = np.zeros_like(N[k]); m = (N[k][:, :, 0].astype(int) > 200) | (N[k][:, :, 2].astype(int) > 220) if "cristal" in k else (N[k][:, :, 0].astype(int) > 200)
    e[m] = N[k][m]; N[k + "_e"] = e
for k, v in N.items(): Image.fromarray(v, "RGBA").save(OUT + k + ".png")
O = {k: np.array(Image.open(OUT + k + ".png")) for k in ["cendre_de_faille", "ardoise_de_faille", "ardoise_de_faille_dessus", "sable_de_cristal", "pierre_en_strates", "pierre_en_strates_dessus", "mousse_d_abime_dessus", "mousse_d_abime_cote", "mousse_d_abime_veinee_dessus", "vrilles_d_abime_bout", "racines_pendantes_bout", "pierre_de_faille_moussue"]}
A = {**O, **N}
def lay(t):
    l = np.zeros_like(t); l[13:] = t[13:]; return l
B = "bloc"; P = "plante"; C = "couche"
G = [
 ("Récifs de faille", [("Mousse dorée (sol)", B, ("mousse_doree_dessus", "mousse_doree_cote")), ("Tapis doré", C, "mousse_doree_dessus"), ("Herbe dorée", P, "herbe_doree"), ("Pierre moussue", B, "pierre_de_faille_moussue"), ("Galets de faille", B, "galets_de_faille"), ("Mousse de faille", B, "mousse_de_faille"),
   ("Tapis de mousse", C, "mousse_de_faille"), ("Lierre de faille", P, "lierre_de_faille"), ("Racines pendantes", P, "racines_pendantes_bout"),
   ("Fleur dorée", P, "fleur_de_recif_doree"), ("Fleur bleue", P, "fleur_de_recif_bleue"), ("Fleur-lanterne (lueur)", P, "fleur_lanterne_doree")], True),
 ("Forêt pétrifiée", [("Cendre de faille", B, "cendre_de_faille"), ("Couche de cendre", C, "cendre_de_faille"), ("Gravier de cendre", B, "gravier_de_cendre"),
   ("Ardoise de faille", B, ("ardoise_de_faille_dessus", "ardoise_de_faille")), ("Galets d'ardoise", B, "galets_d_ardoise"), ("Ardoise polie", B, "ardoise_polie"),
   ("Briques d'ardoise", B, "briques_d_ardoise"), ("Bûche d'os", B, ("buche_d_os_dessus", "buche_d_os")), ("Planches d’os", B, "planches_d_os"), ("Buisson mort", P, "buisson_mort"), ("Lichen pâle", P, "lichen_pale"), ("Champignon de cendre", P, "champignon_de_cendre")], True),
 ("Champs de cristaux", [("Sable de cristal", B, "sable_de_cristal"), ("Grès de cristal", B, ("gres_de_cristal_dessus", "gres_de_cristal")),
   ("Strates (mêlées)", B, ("pierre_en_strates_dessus", "pierre_en_strates")), ("Strates roses", B, "pierre_en_strates_rose"), ("Strates blanches", B, "pierre_en_strates_blanche"),
   ("Strates mauves", B, "pierre_en_strates_mauve"), ("Cristal cyan", B, "bloc_de_cristal_cyan"), ("Cristal magenta", B, "bloc_de_cristal_magenta"),
   ("Coquille de géode", B, "coquille_de_geode"), ("Cristal bourgeonnant", B, "cristal_bourgeonnant"), ("Amas cyan", P, "amas_de_cristal_cyan"), ("Amas magenta", P, "amas_de_cristal_magenta"), ("Pousses de cristal", P, "pousses_de_cristal")], False),
 ("Abîme", [("Mousse d'abîme", B, ("mousse_d_abime_dessus", "mousse_d_abime_cote")), ("Mousse veinée", B, ("mousse_d_abime_veinee_dessus", "mousse_d_abime_cote")),
   ("Tapis de mousse", C, "tapis_de_mousse_d_abime"), ("Galets d'abîme", B, "galets_d_abime"), ("Pierre fissurée", B, "pierre_d_abime_fissuree"),
   ("Chapeau pourpre", B, "champignon_pulsant_pourpre"), ("Vrilles d'abîme", P, "vrilles_d_abime_bout"), ("Fougère noire", P, "fougere_noire"), ("Bulbe rouge", P, "bulbe_rouge")], False),
]
F = "/usr/share/fonts/truetype/dejavu/"
ft = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 30); fn = ImageFont.truetype(F + "DejaVuSans-Bold.ttf", 21); fs = ImageFont.truetype(F + "DejaVuSans.ttf", 14)
cell = 150; cols = 12; W = 40 + cell * cols
H = 130 + sum(48 + ((len(it) + cols - 1) // cols) * 190 for _, it, _ in G) + 20
sh = Image.new("RGBA", (W, H), (20, 12, 34, 255)); d = ImageDraw.Draw(sh)
d.text((30, 24), "THE RIFT — blocs des biomes (v4, finale)", font=ft, fill=(255, 235, 255))
nb = sum(len(it) for _, it, _ in G)
d.text((30, 66), f"{nb} blocs · textures 16 × 16 px · rendu en jeu : dalles, escaliers et murets possibles pour les pierres", font=fs, fill=(215, 190, 240))
y = 110
for title, items, _ in G:
    d.text((30, y), f"{title} ({len(items)})", font=fn, fill=(255, 220, 255)); y += 34
    rows_ = (len(items) + cols - 1) // cols
    d.rounded_rectangle((18, y, W - 18, y + rows_ * 190 - 10), 12, fill=(32, 18, 56), outline=(140, 90, 200))
    for i, (name, kind, key) in enumerate(items):
        cx, cy = 26 + (i % cols) * cell, y + 8 + (i // cols) * 190
        top, side = (key if isinstance(key, tuple) else (key, key))
        if kind == B: im = iso(A[top], A[side], 4)
        elif kind == C: im = iso(A[top], lay(A[side]), 4).crop((0, 0, 132, 132))
        else: im = big(A[top], 8, checker=True)
        im = im.resize((min(130, im.width), int(im.height * min(130, im.width) / im.width)), Image.NEAREST)
        sh.alpha_composite(im, (cx + (cell - im.width) // 2, cy + 6 + (140 - im.height) // 2))
        d.text((cx + 6, cy + 152), name, font=fs, fill=(235, 220, 250))
    y += rows_ * 190 + 14
sh.convert("RGB").save("/mnt/project-files/textures/planche_biomes_v4.png"); print(nb, "ok")
