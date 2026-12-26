"""Effets du premier Gardien sylvestre (26 décembre 2026, commande du fil des donjons, accord de Luc).

    python3 guardian_fx.py [racine du dépôt]      (par défaut ../../.. : la racine du dépôt)

Écrit :
  blockbench/creatures/guardian_boulder.bbmodel (+ textures/guardian_boulder(_glow).png, .animations.json)
  blockbench/dungeons/effets_boss/particle/<nom>_<n>.png   crystal_shard, bark_chip, sap_glow, rift_dust_puff, heart_flare
  blockbench/dungeons/effets_boss/effect/crystal_wave.png  (64 x 48, 4 images empilées, raccordable à gauche et à droite)
  blockbench/dungeons/effets_boss/effect/crystal_shell.png (64 x 64, raccordable, facettes claires sur fond noir, additif)
  blockbench/dungeons/effets_boss/planches/*.png           planches pour Luc (souffle, rocher, éclats, charge, particules)

crystal_shard, sap_glow et heart_flare sont rose très pâle, presque blanc : le jeu les teinte (rose pour ce Gardien,
bleu électrique pour le second). Pixel art : quelques teintes franches, aucun dégradé lissé, alpha 0 ou 255
(sauf la poussière et l'éclat, en paliers).
"""
import math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw
import bbent
from bbent import Model
import guardian as G
import guardian_moves as M

# palette de la pierre du donjon de la forêt (textures_v3)
SL, S1, S2, S3, SD = (149, 156, 141), (122, 132, 125), (98, 108, 112), (76, 85, 93), (57, 64, 73)
ROOT, ROOTL, ROOTD = (106, 97, 91), (130, 118, 104), (56, 51, 59)
MOSS = (70, 130, 80)
PINK, PINKL, PINKW, PINKD = (236, 120, 200), (255, 180, 232), (255, 236, 250), (170, 70, 150)
# teintes pâles à teindre
PW, PL, PM, PD = (255, 255, 255), (255, 238, 250), (240, 206, 232), (206, 160, 198)


# =========================================================================== rocher
def stone_paint(rng, w, h, n_cracks=2, moss=3):
    out = []
    # joints de briques : rangs de 5 px, joints verticaux décalés
    for y in range(4, h, 5):
        out.append((0, y, w, 1, SD))
    for r, y0 in enumerate(range(0, h, 5)):
        off = 3 if r % 2 else 7
        for x in range(off, w, 9):
            out.append((x, y0, 1, min(4, h - y0), SD))
    for _ in range(int(w * h / 18)):
        out.append((rng.randrange(w), rng.randrange(h), 1, 1, rng.choice((SL, S1, S3))))
    for _ in range(n_cracks):
        x, y = rng.randrange(w), rng.randrange(h)
        for _ in range(rng.randint(3, 6)):
            out.append((x, y, 1, 1, (40, 44, 54)))
            x += rng.choice((-1, 0, 1)); y += 1
    for _ in range(moss):
        x, y = rng.randrange(w), rng.randrange(h)
        out.append((x, y, rng.randint(1, 3), 1, MOSS))
    return out


def boulder():
    m = Model("guardian_boulder")
    rng = random.Random(1508)
    # pivot au centre : le rocher tourne sur lui-même en vol (centre à 12 px au-dessus de l'origine)
    root = m.bone("boulder", (0, 12, 0))

    def stone(bone, frm, size, col=S2, moss=3):
        w, h, d = size
        bone.cube(frm, size, col, name="stone", var=0.05, speck=(S3, 0.12),
                  paint={"north": stone_paint(rng, w, h, 2, moss), "south": stone_paint(rng, w, h, 2, moss),
                         "east": stone_paint(rng, d, h, 1, moss), "west": stone_paint(rng, d, h, 1, moss),
                         "up": stone_paint(rng, w, d, 1, moss + 3), "down": stone_paint(rng, w, d, 2, 0)})
    # bloc arrondi : cœur de 18 px et six pans de 14 px qui débordent de 2 px, coins cassés
    stone(root, (-9, 3, -9), (18, 18, 18))
    stone(root, (-7, 21, -7), (14, 2, 13), S1, moss=6)
    stone(root, (-6, 1, -7), (13, 2, 14), S3, moss=0)
    stone(root, (-11, 5, -6), (2, 13, 13), S3)
    stone(root, (9, 6, -7), (2, 12, 14), S1)
    stone(root, (-7, 5, -11), (14, 13, 2), S1)
    stone(root, (-6, 4, 9), (13, 14, 2), S3)
    stone(root, (4, 15, -10), (6, 7, 4), S2, moss=1)
    stone(root, (-10, 14, 3), (5, 6, 6), S2, moss=1)
    # éclat arraché : face cassée plus claire, terre accrochée dessous
    root.cube((2, 13, -11.5), (6, 5, 1), SL, name="fresh_break", var=0.06, speck=(S1, 0.3))
    root.cube((-5, 0.5, -5), (10, 1, 9), (92, 70, 58), name="earth", var=0.1, speck=(ROOTD, 0.3))
    # racines arrachées avec le bloc : courtes, tordues, et enroulées sur les flancs
    roots = root.bone("roots", (0, 2, 0))
    for (x, z, L, rx, rz) in [(-4, -3, 6, 30, 40), (3, 4, 5, -40, -25), (5, -5, 7, 45, -50)]:
        rb = roots.bone("root", (x, 2, z), (rx, 0, rz))
        rb.cube((x - 1, 2 - L, z - 1), (2, L, 2), ROOT, name="root", var=0.08, speck=(ROOTD, 0.25),
                paint={"north": [(0, L - 1, 2, 1, ROOTD)]})
        tip = rb.bone("root_tip", (x, 2 - L, z), (rx * 0.8, 0, rz * 0.8))
        tip.cube((x - 0.5, 2 - L - 3, z - 0.5), (1, 3, 1), ROOTD, name="root_tip")
    for (frm, size) in [((-11.5, 4, -7), (1, 1, 13)), ((-11.5, 4, 5), (1, 14, 1)), ((9.5, 15, -6), (1, 1, 12)),
                        ((-8, 23, 5), (15, 1, 1)), ((3, 1, -8), (1, 1, 12))]:
        roots.cube(frm, size, ROOT, name="root_wrap", var=0.08, speck=(ROOTL, 0.3))
    # cristaux roses incrustés, qui dépassent de biais
    cr = root.bone("crystals", (0, 12, 0))
    for k, (pos, rot, h) in enumerate([((-10, 15, -3), (0, 0, 52), 7), ((6, 21, 4), (-30, 0, -20), 8),
                                       ((3, 9, -10), (-58, 0, 10), 6), ((10, 8, 6), (10, 0, -60), 5),
                                       ((-4, 3, 8), (122, 0, 14), 6), ((-7, 21, -6), (24, 0, 30), 5)]):
        b = cr.bone(f"crystal_{k + 1}", pos, rot)
        x, y, z = pos
        b.cube((x - 1.5, y - 2, z - 1.5), (3, h, 3), PINK, name="crystal", glow=True, grad=PINKW, var=0.04,
               paint={"north": [(1, 0, 1, h - 1, PINKL, True)], "east": [(0, h - 1, 3, 1, PINKD, True)]})
        b.cube((x - 0.5, y - 2 + h, z - 0.5), (1, 2, 1), PINKW, name="crystal_tip", glow=True)
    # veines roses dans les fissures (lueur)
    root.cube((-10.2, 11, -10.2), (8, 1, 0), PINKL, name="vein", glow=True)
    root.cube((2, 4, 10.2), (1, 9, 0), PINKL, name="vein", glow=True)
    return m


def boulder_anims():
    K = G.K
    return {"spin": dict(length=1.0, loop="loop", tracks={
        "boulder": {"rot": [K(0), K(0.25, -90, 20, 0), K(0.5, -180, 40, 0), K(0.75, -270, 60, 0), K(1.0, -360, 80, 0)]}})}
# le serveur peut aussi tourner le modèle lui-même ; « spin » ne sert que d'exemple et d'aperçu


# =========================================================================== particules
def sprite(rows, pal):
    h, w = len(rows), len(rows[0])
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch in pal:
                im.putpixel((x, y), pal[ch] + (255,))
    return im


PALE = {"W": PW, "L": PL, "M": PM, "D": PD}
SHARDS = [
    ["...DD...", "..DWLD..", "..DLMD..", "..DLMD..", "..DLMD..", "...DMD..", "...DD...", "........"],
    ["......DD", ".....DWD", "....DWLD", "...DLMD.", "..DLMD..", ".DLMD...", ".DMD....", "..D....."],
    ["........", "...D....", "..DWD...", ".DWLMD..", "DWLMMMD.", ".DLMMD..", "..DMD...", "...D...."],
    ["........", ".D......", ".DWD....", "..DLD...", "..DLMD..", "...DLMD.", "....DMD.", ".....D.."],
]
BARK = {"D": (56, 51, 59), "M": (79, 72, 73), "L": (106, 97, 91), "H": (130, 118, 104), "G": MOSS, "S": S2}
CHIPS = [
    ["........", ".DDDD...", "DLHLMD..", "DMLLMMD.", ".DMLGMD.", "..DMMD..", "...DD...", "........"],
    ["........", "..DDD...", ".DHLD...", ".DLMD...", ".DLMMD..", ".DSMMD..", "..DDD...", "........"],
    ["........", "........", ".DDDDDD.", "DHLLGLMD", "DMMLMMD.", ".DDDDD..", "........", "........"],
    ["........", "....DD..", "...DHLD.", "..DLLMD.", ".DLMMD..", ".DMSD...", "..DD....", "........"],
]
SAP = [
    ["........", "...D....", "..DLD...", "..DWLD..", ".DWWLD..", ".DLWLD..", "..DLD...", "...D...."],
    ["........", "........", "...D....", "..DLD...", "..DWLD..", "..DLLD..", "...DD...", "........"],
    ["........", "........", "........", "...D....", "..DWD...", "...D....", "........", "........"],
    ["........", "........", "........", "........", "...L....", "........", "........", "........"],
]


def dust_puff(frame, n=6, size=16):
    """Bouffée violet et brun : apparition, gonflement, dispersion (alpha par paliers)."""
    rng = random.Random(40 + 0 * frame)
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    VIO, VIOL, VIOD = (118, 84, 160), (156, 122, 196), (78, 56, 110)
    BRN, BRNL = (112, 88, 72), (146, 120, 96)
    grow = [0.35, 0.6, 0.85, 1.0, 1.0, 0.9][frame]
    alpha = [255, 255, 230, 190, 130, 80][frame]
    holes = [0.0, 0.0, 0.08, 0.22, 0.45, 0.68][frame]
    blobs = [(8, 9, 4.2), (5.5, 8, 3.0), (10.5, 7, 3.2), (7, 5.5, 2.8), (9.5, 11, 2.6)]
    c = size / 2
    for y in range(size):
        for x in range(size):
            inside, lit = False, 0.0
            for (bx, by, r) in blobs:
                bx = c + (bx - c) * (0.7 + 0.5 * grow) + (frame * 0.25 if bx > c else -frame * 0.25)
                by = c + (by - c) * (0.7 + 0.5 * grow) - frame * 0.35
                d = math.hypot(x + 0.5 - bx, y + 0.5 - by) / (r * grow)
                if d < 1:
                    inside = True
                    lit = max(lit, 1 - math.hypot(x + 0.5 - bx + r * 0.4, y + 0.5 - by + r * 0.4) / (r * 1.2))
            if not inside or rng.random() < holes:
                continue
            brown = ((x * 7 + y * 13) % 11) < 3
            col = (BRNL if lit > 0.45 else BRN) if brown else (VIOL if lit > 0.5 else VIO if lit > 0.05 else VIOD)
            im.putpixel((x, y), col + (alpha,))
    return im


def heart_flare(frame, size=32):
    """Éclat du cœur : point qui jaillit, rayons en croix et en X, puis s'éteint. Paliers francs."""
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = im.load()
    c = size / 2 - 0.5
    core = [2.0, 4.5, 6.0, 4.5, 2.5][frame]
    ray = [6, 14, 15.5, 12, 7][frame]
    diag = [3, 9, 11, 8, 4][frame]
    fade = [255, 255, 255, 200, 140][frame]
    ring = [0, 0, 9.5, 12.5, 14.5][frame]
    for y in range(size):
        for x in range(size):
            dx, dy = x - c, y - c
            r = math.hypot(dx, dy)
            col = None
            if r <= core:
                col = PW if r <= core * 0.55 else PL
            elif min(abs(dx), abs(dy)) <= (1.0 if r < ray * 0.5 else 0.5) and r <= ray:
                col = PL if r < ray * 0.6 else PM
            elif abs(abs(dx) - abs(dy)) <= 0.7 and r <= diag:
                col = PM if r < diag * 0.7 else PD
            elif ring and abs(r - ring) <= 0.6 and (int(math.degrees(math.atan2(dy, dx)) + 360) // 15) % 2 == 0:
                col = PD if frame < 4 else PM
            if col:
                px[x, y] = col + (fade,)
    return im


# =========================================================================== textures d'effet
def crystal_wave():
    """Crête de cristal vue de face, 64 x 48, raccordable en largeur ; 4 images empilées (la crête monte, scintille).
    Deux rangs de pointes facettées (arrière plus sombre et plus haut, avant plus clair), bas plein de 14 px."""
    W, H, BASE = 64, 48, 14
    rng = random.Random(77)

    def row(n, wmin, wmax, hmin, hmax):
        out, x = [], rng.uniform(0, 4)
        while x < W:
            w = rng.uniform(wmin, wmax)
            out.append((x + w / 2, w / 2, rng.uniform(hmin, hmax)))
            x += w * rng.uniform(0.55, 0.85)
        return out
    back = row(0, 9, 15, 26, 34)
    front = row(0, 7, 12, 12, 22)
    BACK = [(96, 30, 92), (150, 52, 138), (190, 82, 172)]   # ombre, côté, arête
    FRONT = [(196, 82, 172), PINK, PINKL, PINKW]
    sheet = Image.new("RGBA", (W, H * 4), (0, 0, 0, 0))
    for f in range(4):
        rise = [0.5, 0.82, 1.0, 0.94][f]
        im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        px = im.load()
        for layer, spikes, pal in ((0, back, BACK), (1, front, FRONT)):
            for xx in range(W):
                best = None
                for (cx, hw, hh) in spikes:
                    for sh in (-W, 0, W):
                        d = xx + 0.5 - (cx + sh)
                        if abs(d) <= hw:
                            top = H - BASE - hh * rise * (1 - abs(d) / hw)
                            if best is None or top < best[0]:
                                best = (top, d, hw)
                if best is None:
                    continue
                top, d, hw = best
                top = int(round(top))
                for yy in range(max(0, top), H - BASE + 1):
                    if layer == 0:
                        c = pal[2] if yy == top else (pal[1] if d < 0 else pal[0])
                    else:
                        if yy == top:
                            c = pal[3]
                        elif d < 0:
                            c = pal[2] if abs(d) < hw * 0.35 else pal[1]
                        else:
                            c = pal[0] if abs(d) > hw * 0.55 else pal[1]
                    px[xx, yy] = c + (255,)
        # bas plein : cristal massif et éclats de sol (raccordable : motif de période 64)
        for yy in range(H - BASE, H):
            for xx in range(W):
                k = (xx * 5 + (yy - H + BASE) * 3) % 13
                c = FRONT[1] if k < 6 else FRONT[0] if k < 11 else PINKL
                if yy == H - BASE:
                    c = PINKL
                if yy >= H - 4:
                    c = (120, 40, 110) if (xx + yy) % 4 else (150, 52, 138)
                px[xx, yy] = c + (255,)
        r2 = random.Random(f * 31 + 5)
        for _ in range(8):
            xx = r2.randrange(W)
            col = [px[xx, yy][3] for yy in range(H)]
            if 255 in col:
                yy = col.index(255) + r2.randint(2, 10)
                if yy < H - BASE:
                    px[xx, yy] = PINKW + (255,)
        sheet.paste(im, (0, f * H))
    return sheet


def crystal_shell():
    """Coque de cristal 64 x 64 raccordable : cellules de Voronoï sur un tore, arêtes claires, fond noir (additif)."""
    S = 64
    rng = random.Random(9)
    pts = [(rng.uniform(0, S), rng.uniform(0, S)) for _ in range(14)]
    shade = [rng.choice((0, 0, 1, 2)) for _ in pts]
    LV = [(0, 0, 0), (34, 16, 32), (62, 30, 58), (120, 64, 112), (200, 130, 190), (255, 225, 248)]
    im = Image.new("RGBA", (S, S), (0, 0, 0, 255))
    px = im.load()
    for y in range(S):
        for x in range(S):
            ds = []
            for i, (a, b) in enumerate(pts):
                dx = min(abs(x + 0.5 - a), S - abs(x + 0.5 - a))
                dy = min(abs(y + 0.5 - b), S - abs(y + 0.5 - b))
                ds.append((math.hypot(dx, dy), i))
            ds.sort()
            edge = ds[1][0] - ds[0][0]
            i = ds[0][1]
            if edge < 0.9:
                c = LV[5] if (x * 3 + y * 5) % 7 else LV[4]
            elif edge < 2.2:
                c = LV[3]
            else:
                c = LV[shade[i]]
                if shade[i] and edge > 7 and (x + 2 * y) % 9 == 0:
                    c = LV[shade[i] + 1]
            px[x, y] = c + (255,)
    return im


# =========================================================================== aide aux planches : effets en 3D
class FX:
    """Petits cubes d'effet rendus avec le Gardien (repères de bbent), placés en coordonnées du monde (px)."""

    def __init__(self):
        self.m = Model("_fx")
        self.root = self.m.bone("fx", (0, 0, 0))
        self.n = 0

    def box(self, c, size, col, glow=False, rot=(0, 0, 0), grad=None, var=0.06):
        self.n += 1
        b = self.m.bone(f"b{self.n}", tuple(c), rot, self.root)
        b.cube(tuple(c[i] - size[i] / 2 for i in range(3)), size, col, glow=glow, grad=grad, var=var)

    def done(self):
        if self.m.cubes:
            self.m.paint()
        return self.m


def ground(radius_tiles=2, tile=32, cx=0, cz=0):
    g = Model("_ground")
    b = g.bone("g")
    rng = random.Random(3)
    for i in range(-radius_tiles, radius_tiles):
        for j in range(-radius_tiles, radius_tiles):
            paint = {"up": [(0, y, tile, 1, SD) for y in range(0, tile, 16)] + [(x, 0, 1, tile, SD) for x in range(0, tile, 16)]}
            b.cube((cx + i * tile, -1, cz + j * tile), (tile, 1, tile), rng.choice((S2, S1, S2)), var=0.05,
                   speck=(S3, 0.18), paint=paint)
    g.paint()
    return g


def fist_world(g, side):
    cs = [c for c in g.cubes if c.name == "fist" and c.bone.name == "fist_" + side][0]
    return G.world_fn(cs.bone)(np.array(cs.frm) + np.array(cs.size) / 2)


def local_world(g, bone_name, p):
    b = [b for b in g.bones if b.name == bone_name][0]
    return G.world_fn(b)(np.array(p, float))


def foot_world(g, side):
    cs = [c for c in g.cubes if c.name == "foot" and c.bone.name == "shin_" + side][0]
    return G.world_fn(cs.bone)(np.array(cs.frm) + np.array([cs.size[0] / 2, 0, cs.size[2] / 2]))


def puff(fx, c, n=5, r=8, rng=None, rise=0):
    rng = rng or random.Random(1)
    for _ in range(n):
        p = (c[0] + rng.uniform(-r, r), c[1] + rng.uniform(0, r * 0.6) + rise, c[2] + rng.uniform(-r, r))
        s = rng.choice((4, 5, 6))
        fx.box(p, (s, s, s), rng.choice(((118, 84, 160), (112, 88, 72), (156, 122, 196))), var=0.1)


def chips(fx, c, n=6, r=10, rng=None):
    rng = rng or random.Random(2)
    for _ in range(n):
        p = (c[0] + rng.uniform(-r, r), c[1] + rng.uniform(-r, r), c[2] + rng.uniform(-r, r))
        fx.box(p, (2, 2, 1), rng.choice(((106, 97, 91), (79, 72, 73), MOSS)), rot=(rng.uniform(0, 90), rng.uniform(0, 90), 0))


def shard(fx, c, yaw, pitch=0, L=11):
    fx.box(c, (3, 3, L), PINKL, glow=True, rot=(pitch, yaw, 0), grad=PINKW)


def placed_boulder(center, rot=(0, 0, 0), on_top=False):
    b = boulder()
    b.on_top = on_top
    b.paint()
    bb = b.bones[0]
    bb.off = (center[0], center[1] - 12, center[2])
    bb.rot = list(rot)
    return b


# =========================================================================== planches
def font(size, bold=False):
    return G.font(size, bold)


def screen_min(models, yaw, pitch):
    cam = bbent.camera(yaw, pitch)
    right, up, fwd = cam
    xs, ys = [], []
    for m in models:
        for pts, px, gl, light in bbent.collect_quads(m, cam):
            for p in pts:
                xs.append(float(np.dot(p, right))); ys.append(float(-np.dot(p, up)))
    return min(xs), min(ys)


def overlay(im, g, top, yaw, pitch, S):
    mx, my = screen_min([g] + g.refs, yaw, pitch)
    bx, by = screen_min([top], yaw, pitch)
    t = bbent.render(top, yaw, pitch, S, refs=False)
    # contour clair pour le détacher du Gardien
    a = t.split()[3].point(lambda v: 255 if v > 40 else 0)
    from PIL import ImageFilter
    ring = Image.new("RGBA", t.size, (255, 200, 240, 0))
    ring.putalpha(a.filter(ImageFilter.MaxFilter(5)))
    out = im.copy()
    pos = (int(round((bx - mx) * S)), int(round((by - my) * S)))
    out.alpha_composite(ring, pos)
    out.alpha_composite(t, pos)
    return out


def board(cells, title, subtitle, path, cols=None, S=2.0, yaw=35, pitch=18, gkw=None):
    g = G.guardian()
    g.paint()
    imgs = []
    for (anim, t, caption, sub, fx_fn) in cells:
        base = G.pose(g, anim, t) if anim else None
        refs = [ground(**(gkw or {}))]
        if fx_fn:
            refs += [r for r in fx_fn(g) if r is not None and r.cubes]
        tops = [r for r in refs if getattr(r, "on_top", False)]
        g.refs = refs
        im = bbent.render(g, yaw, pitch, S, refs=True)
        for r in tops:   # rocher redessiné par-dessus (caché par les bras et la couronne sinon), même projection
            im = overlay(im, g, r, yaw, pitch, S)
        if base is not None:
            G.unpose(g, base)
        imgs.append((caption, sub, im))
    cols = cols or len(cells)
    cw = max(i[2].width for i in imgs) + 20
    ch = max(i[2].height for i in imgs) + 74
    rows = (len(imgs) + cols - 1) // cols
    W, H = cols * cw + 40, rows * ch + 120
    bg = Image.new("RGBA", (W, H), (22, 14, 40, 255))
    d = ImageDraw.Draw(bg)
    d.text((24, 18), title, font=font(30, True), fill=(255, 255, 255))
    d.text((24, 62), subtitle, font=font(17), fill=(205, 192, 232))
    for i, (cap, sub, im) in enumerate(imgs):
        x = 20 + (i % cols) * cw; y = 104 + (i // cols) * ch
        d.rounded_rectangle((x, y, x + cw - 10, y + ch - 10), 10, fill=(32, 20, 58, 255), outline=(120, 90, 200, 255))
        bg.alpha_composite(im, (x + (cw - 10 - im.width) // 2, y + ch - 70 - im.height))
        d.text((x + 12, y + ch - 64), cap, font=font(17, True), fill=(255, 255, 255))
        d.text((x + 12, y + ch - 38), sub, font=font(13), fill=(205, 192, 232))
    bg.convert("RGB").save(path)


def boards(out):
    A = M.new_anims()
    import guardian as GG
    OLD = GG.anim_defs()
    os.makedirs(out, exist_ok=True)

    # ---------------- rocher
    def hurl_fx(t):
        def f(g):
            fx = FX(); refs = []
            l, r = fist_world(g, "left"), fist_world(g, "right")
            mid = (l + r) / 2
            if t <= 0.35:
                for p in (l, r):
                    puff(fx, (p[0], 2, p[2]), 4, 7, random.Random(int(p[0])))
                chips(fx, (mid[0], 6, mid[2]), 6, 14)
            elif t < 0.7:
                refs.append(placed_boulder(mid + np.array([0, 4, 0]), (20, 10, 0)))
                puff(fx, (mid[0], 2, mid[2]), 8, 14, random.Random(4))
                chips(fx, (mid[0], 10, mid[2]), 8, 16)
                for k in range(6):
                    fx.box((mid[0] + (k - 3) * 5, 0.5, mid[2] + (k % 2) * 4), (4, 2, 4), SD)  # trou dans le sol
            elif t < 1.0:
                refs.append(placed_boulder(mid, (0, 25, 10), True))
            elif t < 1.2:
                refs.append(placed_boulder(mid, (-40, 30, 0), True))
                for k in range(4):
                    fx.box((0, 104 - k * 0, -32 + 14 + k * 6), (2, 2, 2), (156, 122, 196))
            else:
                refs.append(placed_boulder(np.array([0, 70, -96]), (-160, 60, 0)))
                for k in range(7):
                    fx.box((0, 70 + k * 5, -96 + 12 + k * 9), (3, 3, 3), (156, 122, 196) if k % 2 else (112, 88, 72))
                # cercle rose d'impact au sol
                for a in range(0, 360, 12):
                    fx.box((24 * math.cos(math.radians(a)), 0.4, -150 + 24 * math.sin(math.radians(a))), (3, 1, 3), PINKL, glow=True)
            refs.append(fx.done())
            return refs
        return f
    board([(A["hurl"], 0.3, "0,3 s — poings plantés", "il agrippe le sol", hurl_fx(0.3)),
           (A["hurl"], 0.55, "0,55 s — arrache", "bloc, terre et écorce", hurl_fx(0.55)),
           (A["hurl"], 0.8, "0,8 s — au plus haut", "rocher au-dessus de la tête", hurl_fx(0.8)),
           (A["hurl"], 1.1, "1,1 s — lâcher", "2 blocs devant, 6,5 de haut", hurl_fx(1.1)),
           (A["hurl"], 1.35, "1,35 s — en vol", "cercle rose où il tombera", hurl_fx(1.35))],
          "Rocher (hurl, 2 s)", "Il arrache un bloc du sol et le lance par-dessus sa tête. Le rocher tourne en vol.",
          os.path.join(out, "planche_rocher.png"), S=1.7, yaw=52, pitch=12, gkw=dict(radius_tiles=3, cz=-48))

    # ---------------- éclats
    def volley_fx(t, fans=()):
        def f(g):
            fx = FX()
            grow = min(1.0, max(0.0, (t - 0.2) / 0.7))
            if t < 1.0 or True:
                for k, (lp, rot) in enumerate([((-30.5, 40, -9), (-50, 0, 20)), ((-36, 34, -6), (-30, 0, 50)),
                                               ((-25, 30, -9.5), (-70, 0, -15)), ((-38, 26, 2), (0, 0, 60)),
                                               ((-31, 44, 9), (40, 0, 30))]):
                    if t > 1.0 + k * 0.15 * 0:
                        size = 0.5 if t > 1.9 else 1.0
                    else:
                        size = grow
                    if size <= 0.05:
                        continue
                    w = local_world(g, "forearm_right", lp)
                    fx.box(w, (4, max(1, round(10 * size)), 4), PINK, glow=True, grad=PINKW, rot=rot)
            for (tt, yaw) in fans:
                dt = t - tt
                if dt < 0:
                    continue
                dist = 35 + dt * 160
                for k in (-2, -1, 0, 1, 2):
                    a = math.radians(yaw + k * 11)
                    c = (-math.sin(a) * dist * -1 * -1, 65.6, -math.cos(a) * dist)
                    shard(fx, c, -(yaw + k * 11))
            return [fx.done()]
        return f
    fans = ((1.0, -12), (1.4, 0), (1.8, 12))
    board([(A["volley"], 0.5, "0,5 s — bras replié", "les cristaux poussent", volley_fx(0.5)),
           (A["volley"], 0.9, "0,9 s — chargé", "cristaux pleins", volley_fx(0.9)),
           (A["volley"], 1.05, "1,0 s — premier coup", "éventail vers sa droite", volley_fx(1.05, fans)),
           (A["volley"], 1.45, "1,4 s — deuxième coup", "éventail au centre", volley_fx(1.45, fans)),
           (A["volley"], 1.85, "1,8 s — troisième coup", "éventail vers sa gauche", volley_fx(1.85, fans))],
          "Éclats (volley, 2,4 s)", "De loin : trois éventails d'éclats de cristal, partis à 2,2 blocs devant lui, à hauteur du cœur.",
          os.path.join(out, "planche_eclats.png"), S=1.9, yaw=55, gkw=dict(radius_tiles=2, cz=-32))

    # ---------------- souffle
    def gather_fx(t):
        def f(g):
            fx = FX()
            h = local_world(g, "heart", (0, 62, -17))
            k = int(t * 3)
            rng = random.Random(k)
            for i in range(int(2 + t * 2)):
                fx.box((h[0] + rng.uniform(-10, 10), h[1] + rng.uniform(-14, 6), h[2] - rng.uniform(1, 8)), (2, 3, 2), PINKW, glow=True)
            if t > 2:
                chips(fx, (h[0], h[1] - 10, h[2] - 6), int(t), 14, rng)
            return [fx.done()]
        return f

    def burst_fx(t, wave_r=None):
        def f(g):
            fx = FX()
            h = local_world(g, "heart", (0, 62, -17))
            if t < 0.3:
                for a in range(0, 360, 45):
                    L = 26 if a % 90 == 0 else 15
                    ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
                    for s in range(4, L, 3):
                        fx.box((h[0] + ca * s, h[1] + sa * s, h[2] - 3), (2, 2, 1), PINKW if s < L / 2 else PINKL, glow=True)
                fx.box((h[0], h[1], h[2] - 3), (9, 9, 1), PINKW, glow=True)
                chips(fx, (h[0], h[1], h[2] - 10), 10, 22)
            if wave_r:
                rng = random.Random(5)
                for a in range(0, 360, 5):
                    hh = rng.choice((8, 11, 14, 17))
                    ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
                    fx.box((ca * wave_r, hh / 2, sa * wave_r), (6, hh, 3), PINK, glow=True, grad=PINKW, rot=(0, -a + 90, 0))
                puff(fx, (0, 0, -wave_r), 4, 10)
            return [fx.done()]
        return f
    board([(A["gather"], 0.9, "0 à 0,9 s — repli", "bras croisés sur le cœur", gather_fx(0.9)),
           (A["gather"], 3.0, "3 s — tremblement", "sève qui suinte, écorce qui craque", gather_fx(3.0)),
           (A["gather"], 5.5, "5,5 s — au bord", "tremble de plus en plus fort", gather_fx(5.5)),
           (A["burst"], 0.05, "souffle 0,05 s — s'ouvre", "éclat du cœur, écorce projetée", burst_fx(0.05)),
           (A["burst"], 0.45, "souffle 0,45 s — la crête part", "elle balaie l'arène", burst_fx(0.45, 64)),
           (A["burst"], 1.1, "souffle 1,1 s — retombe", "crête au loin", burst_fx(1.1, 110))],
          "Souffle (gather 5,5 s puis burst 1,5 s)",
          "Il se replie autour de son cœur, tremble, puis s'ouvre d'un coup : une crête de cristal balaie toute l'arène.",
          os.path.join(out, "planche_souffle.png"), cols=3, S=1.6, yaw=30)

    # ---------------- charge
    def charge_fx(t, loop=False):
        def f(g):
            fx = FX()
            p = foot_world(g, "right")
            rng = random.Random(int(t * 100))
            if not loop:
                if t in (0.3, 0.62):
                    puff(fx, (p[0], 1, p[2] + 6), 10, 10, rng)
                    chips(fx, (p[0], 4, p[2] + 12), 4, 6, rng)
            else:
                for k in range(12):
                    puff(fx, (rng.uniform(-14, 14), 1 + k * 0.5, 24 + k * 7), 2, 5, rng)
            return [fx.done()]
        return f
    board([(A["charge_start"], 0.15, "0,15 s — tête baissée", "pied droit en avant", charge_fx(0.15)),
           (A["charge_start"], 0.3, "0,3 s — gratte", "premier coup de pied, poussière", charge_fx(0.3)),
           (A["charge_start"], 0.62, "0,62 s — gratte encore", "deuxième coup de pied", charge_fx(0.62)),
           (A["charge_start"], 1.0, "1,0 s — part", "écorce ouverte, pose de charge", charge_fx(1.0)),
           (OLD["charge"], 0.25, "charge — course", "traînée de poussière", charge_fx(0.25, True))],
          "Charge (charge_start, 1 s, puis charge)", "Il gratte le sol deux fois, tête baissée, puis fonce. Dans un pilier debout : il se fissure.",
          os.path.join(out, "planche_charge.png"), S=1.9, yaw=75, pitch=14)

    # ---------------- enraciné et rocher seul
    def rooted_fx(g):
        fx = FX()
        for p in (fist_world(g, "left"), fist_world(g, "right")):
            for k in range(5):
                a = k * 72
                fx.box((p[0] + 9 * math.cos(math.radians(a)), 1.5, p[2] + 9 * math.sin(math.radians(a))), (3, 3, 10), ROOT,
                       rot=(0, -a, 0))
        return [fx.done()]
    rb = boulder(); rb.paint()
    board([(A["rooted"], 0.0, "rooted — boucle 3 s", "poings plantés pendant les énigmes", rooted_fx),
           (A["rooted"], 1.5, "rooted 1,5 s", "respiration lente, cœur qui bat", rooted_fx)],
          "Enraciné (rooted)", "Pendant les énigmes : invulnérable, bras plantés dans le sol.", os.path.join(out, "planche_enracine.png"), S=1.6)


def particles_board(part_dir, eff_dir, out):
    names = [("crystal_shard", 4, "Éclat de cristal (8 px, à teindre)"), ("bark_chip", 4, "Copeau d'écorce (8 px)"),
             ("sap_glow", 4, "Goutte de sève (8 px, extinction, à teindre)"), ("rift_dust_puff", 6, "Poussière de faille (16 px)"),
             ("heart_flare", 5, "Éclat du cœur (32 px, à teindre)")]
    Z = 8
    rows = []
    for (n, k, label) in names:
        ims = [Image.open(os.path.join(part_dir, f"{n}_{i}.png")) for i in range(k)]
        sc = Z if ims[0].width <= 8 else (6 if ims[0].width <= 16 else 4)
        rows.append((label, n, [im.resize((im.width * sc, im.height * sc), Image.NEAREST) for im in ims]))
    W = 1400
    H = 110 + sum(max(i.height for i in r[2]) + 70 for r in rows) + 520
    bg = Image.new("RGBA", (W, H), (22, 14, 40, 255))
    d = ImageDraw.Draw(bg)
    d.text((24, 18), "Particules et effets du Gardien", font=font(30, True), fill=(255, 255, 255))
    d.text((24, 62), "Agrandies. Les pâles sont teintées en jeu : rose ici, bleu électrique pour le second Gardien.",
           font=font(17), fill=(205, 192, 232))
    y = 110
    for label, n, ims in rows:
        d.text((24, y), label, font=font(18, True), fill=(255, 255, 255))
        x = 24
        for i, im in enumerate(ims):
            # damier sombre derrière pour voir la transparence
            d.rectangle((x - 4, y + 30, x + im.width + 4, y + 34 + im.height), fill=(40, 28, 70))
            bg.alpha_composite(im, (x, y + 32))
            x += im.width + 24
        # même chose teintée rose
        if n in ("crystal_shard", "sap_glow", "heart_flare"):
            x += 30
            for im in ims[:3]:
                a = np.asarray(im).astype(np.float32)
                a[..., 0] *= 1.0; a[..., 1] *= 0.55; a[..., 2] *= 0.85
                t = Image.fromarray(a.clip(0, 255).astype(np.uint8), "RGBA")
                bg.alpha_composite(t, (x, y + 32)); x += im.width + 16
            d.text((x + 6, y + 40), "teinté rose", font=font(13), fill=(205, 192, 232))
        y += max(i.height for i in ims) + 70
    d.text((24, y), "Crête de cristal (64 x 48, 4 images, raccordée trois fois)", font=font(18, True), fill=(255, 255, 255))
    wave = Image.open(os.path.join(eff_dir, "crystal_wave.png"))
    for f in range(4):
        fr = wave.crop((0, f * 48, 64, f * 48 + 48))
        strip = Image.new("RGBA", (192, 48))
        for k in range(3):
            strip.paste(fr, (k * 64, 0))
        strip = strip.resize((192 * 2, 96), Image.NEAREST)
        bg.alpha_composite(strip, (24 + f * 400 if f < 3 else 24, y + 32 if f < 3 else y + 140))
    d.text((24 + 400, y + 150), "Coque de cristal (64 x 64, raccordée 2 x 2, rendu additif)", font=font(18, True), fill=(255, 255, 255))
    shell = Image.open(os.path.join(eff_dir, "crystal_shell.png"))
    tile = Image.new("RGBA", (128, 128))
    for i in range(2):
        for j in range(2):
            tile.paste(shell, (i * 64, j * 64))
    bg.alpha_composite(tile.resize((256, 256), Image.NEAREST), (24 + 400, y + 180))
    bg.convert("RGB").save(out)


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..")
    cre = os.path.join(repo, "blockbench", "creatures")
    fxd = os.path.join(repo, "blockbench", "dungeons", "effets_boss")
    part, eff, pl = os.path.join(fxd, "particle"), os.path.join(fxd, "effect"), os.path.join(fxd, "planches")
    for d in (part, eff, pl, os.path.join(cre, "renders")):
        os.makedirs(d, exist_ok=True)
    # rocher
    b = boulder()
    b.save(cre)
    G.inject(os.path.join(cre, "guardian_boulder.bbmodel"), "guardian_boulder", boulder_anims())
    print("rocher :", len(b.cubes), "cubes, texture", b.tw, "x", b.th)
    b.player_ref(-30, 0)
    bbent.sheet(b, "Rocher du Gardien", f"Projectile · environ 1,5 bloc · {len(b.cubes)} cubes · texture {b.tw} x {b.th}",
                os.path.join(cre, "renders", "guardian_boulder.png"), S=12,
                views=((35, 26), (-145, 26), (90, -40), (0, 80)))
    # particules
    for i, r in enumerate(SHARDS):
        sprite(r, PALE).save(os.path.join(part, f"crystal_shard_{i}.png"))
    for i, r in enumerate(CHIPS):
        sprite(r, BARK).save(os.path.join(part, f"bark_chip_{i}.png"))
    for i, r in enumerate(SAP):
        sprite(r, PALE).save(os.path.join(part, f"sap_glow_{i}.png"))
    for i in range(6):
        dust_puff(i).save(os.path.join(part, f"rift_dust_puff_{i}.png"))
    for i in range(5):
        heart_flare(i).save(os.path.join(part, f"heart_flare_{i}.png"))
    crystal_wave().save(os.path.join(eff, "crystal_wave.png"))
    crystal_shell().save(os.path.join(eff, "crystal_shell.png"))
    particles_board(part, eff, os.path.join(pl, "planche_particules.png"))
    if "--no-boards" not in sys.argv:
        boards(pl)


if __name__ == "__main__":
    main()
