"""Matières 16 x 16 des machines du Rift Create (palette des concept arts machines.py)."""
import random
from PIL import Image

CAS = (62, 52, 84); CASD = (44, 36, 62); TRIM = (172, 162, 194); TRIMD = (120, 112, 140)
EN = (190, 100, 255); ENC = (120, 236, 240); ENB = (255, 210, 255)
BRASS = (210, 170, 80); RUST = (120, 80, 60); MOSS = (80, 130, 90)
RED = (240, 60, 90); ORANGE = (255, 170, 60)


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def shade(c, f):
    return clamp(tuple(v * f for v in c))


def mix(a, b, t):
    return clamp(tuple(a[i] + (b[i] - a[i]) * t for i in range(3)))


def new(fill=None):
    return Image.new('RGBA', (16, 16), (fill + (255,)) if fill else (0, 0, 0, 0))


def noise(img, base, amp, seed, box=(0, 0, 16, 16)):
    r = random.Random(seed)
    for y in range(box[1], box[3]):
        for x in range(box[0], box[2]):
            img.putpixel((x, y), shade(base, 1 + r.uniform(-amp, amp)) + (255,))


def checker_border(img, a=TRIM, b=TRIMD, w=1):
    for y in range(16):
        for x in range(16):
            if x < w or y < w or x >= 16 - w or y >= 16 - w:
                img.putpixel((x, y), ((a if (x + y) % 2 else b)) + (255,))


def make():
    T = {}
    r = random.Random(7)
    # boîtier : panneau gris violet, arêtes claires en damier
    im = new(); noise(im, CAS, 0.07, 1); checker_border(im)
    for i in range(1, 15):   # biseau intérieur
        im.putpixel((i, 1), shade(CAS, 1.25) + (255,)); im.putpixel((1, i), shade(CAS, 1.2) + (255,))
        im.putpixel((i, 14), shade(CAS, 0.75) + (255,)); im.putpixel((14, i), shade(CAS, 0.8) + (255,))
    T['casing'] = im
    im = new(); noise(im, CAS, 0.07, 2); T['casing_plain'] = im
    im = new(); noise(im, CASD, 0.08, 3); T['casing_dark'] = im
    # arête / montant clair
    im = new()
    for y in range(16):
        for x in range(16):
            c = TRIM if (x + y) % 2 else TRIMD
            im.putpixel((x, y), shade(c, 1 + r.uniform(-0.05, 0.05)) + (255,))
    T['trim'] = im
    im = new()
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), shade(mix(TRIM, (225, 220, 240), 0.4), 1.05 - y * 0.015 + r.uniform(-0.03, 0.03)) + (255,))
    T['metal'] = im
    # énergies (émissives)
    for key, c in (('energy_violet', EN), ('energy_cyan', ENC), ('energy_pink', ENB), ('energy_orange', ORANGE),
                   ('energy_red', RED), ('energy_dim', (120, 70, 170))):
        im = new()
        for y in range(16):
            for x in range(16):
                d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 / 10.6
                cc = mix(mix(c, (255, 255, 255), 0.45), c, min(1, d * 1.4))
                im.putpixel((x, y), shade(cc, 1 + r.uniform(-0.06, 0.06)) + (255,))
        T[key] = im
    # cristaux à facettes
    for key, c in (('crystal_cyan', ENC), ('crystal_violet', EN), ('crystal_red', RED)):
        im = new()
        for y in range(16):
            for x in range(16):
                band = ((x + 2 * y) // 3 + (x - y) // 5) % 4
                f = [1.0, 1.25, 0.95, 0.75][band]
                cc = shade(c, f)
                if r.random() < 0.05:
                    cc = mix(cc, (255, 255, 255), 0.7)
                im.putpixel((x, y), cc + (255,))
        T[key] = im
    # mèche en spirale
    im = new()
    for y in range(16):
        for x in range(16):
            s = (x + y) % 6
            im.putpixel((x, y), (shade(ENC, 1.15) if s < 2 else (shade(TRIM, 1.0) if s < 4 else shade(ENC, 0.7))) + (255,))
    T['drill_spiral'] = im
    # roues du broyeur : arêtes de cristal
    im = new()
    for y in range(16):
        for x in range(16):
            s = x % 4
            im.putpixel((x, y), (shade(ENC, 1.2) if s == 0 else (shade(ENC, 0.95) if s < 3 else shade(ENC, 0.6))) + (255,))
    T['crusher_wheel'] = im
    # bobines de la presse
    im = new()
    for y in range(16):
        for x in range(16):
            s = y % 3
            im.putpixel((x, y), (shade(EN, 1.15) if s == 0 else (shade(EN, 0.85) if s == 1 else shade((90, 50, 130), 1))) + (255,))
    T['coil'] = im
    # laiton (collier d'arbre)
    im = new(); noise(im, BRASS, 0.08, 4)
    for i in range(16):
        im.putpixel((i, 0), shade(BRASS, 1.3) + (255,)); im.putpixel((i, 15), shade(BRASS, 0.6) + (255,))
        im.putpixel((0, i), shade(BRASS, 1.2) + (255,)); im.putpixel((15, i), shade(BRASS, 0.65) + (255,))
    for y in range(6, 10):
        for x in range(6, 10):
            im.putpixel((x, y), (40, 30, 30, 255))
    T['brass'] = im
    # rouille, boîtier abîmé, cœur éteint
    im = new(); noise(im, RUST, 0.15, 5); T['rust'] = im
    im = T['casing'].copy()
    rr = random.Random(11)
    for _ in range(26):
        x, y = rr.randrange(16), rr.randrange(16)
        im.putpixel((x, y), shade(rr.choice([RUST, MOSS, RUST, (70, 60, 80)]), rr.uniform(0.8, 1.1)) + (255,))
    for (x, y) in [(4, 3), (5, 4), (5, 5), (6, 6), (6, 7), (7, 8), (11, 9), (12, 10), (12, 11)]:
        im.putpixel((x, y), (24, 18, 30, 255))
    T['casing_broken'] = im
    im = new(); noise(im, (78, 66, 96), 0.1, 6)
    for (x, y) in [(7, 3), (8, 4), (8, 5), (7, 6), (6, 7), (7, 8), (9, 9), (10, 10), (9, 11)]:
        im.putpixel((x, y), (28, 20, 36, 255))
    T['dead_core'] = im
    # plateau de l'atelier
    im = new(); noise(im, (200, 190, 220), 0.06, 8)
    for i in range(16):
        im.putpixel((i, 0), (225, 218, 240, 255)); im.putpixel((i, 15), (150, 140, 170, 255))
    T['table_top'] = im
    # obsidienne de l'ancre de The Rift
    im = new(); noise(im, (34, 22, 40), 0.18, 9)
    for (x, y) in [(3, 4), (4, 4), (11, 9), (12, 10), (6, 12)]:
        im.putpixel((x, y), shade(RED, 0.6) + (255,))
    T['rift_obsidian'] = im
    # liquide du mélangeur
    im = new()
    for y in range(16):
        for x in range(16):
            s = ((x - 8) ** 2 + (y - 8) ** 2) ** 0.5
            im.putpixel((x, y), mix(shade(EN, 0.75), ENB, 0.5 + 0.5 * __import__('math').sin(s * 1.3 + x * 0.3) * 0.6) + (255,))
    T['liquid_violet'] = im
    # ---------- décalques (fond transparent, émissifs)
    def decal(key, pts, c, c2=None):
        im = new()
        for (x, y) in pts:
            im.putpixel((x, y), c + (255,))
        if c2:
            for (x, y) in c2[0]:
                im.putpixel((x, y), c2[1] + (255,))
        T[key] = im
    # flèches de flux : trois traits horizontaux + étoile
    lines = [(x, y) for y in (4, 8, 12) for x in range(2, 14)]
    star = [(8, 6), (8, 7), (8, 9), (8, 10), (6, 8), (7, 8), (9, 8), (10, 8), (8, 8)]
    decal('flow_lines', [p for p in lines if p not in star], EN, (star, ENB))
    # pastille d'énergie (sortie / entrée)
    blob = [(x, y) for y in range(16) for x in range(16) if ((x - 7.5) ** 2 + (y - 7.5) ** 2) < 26 and not ((x + y) % 7 == 0 and ((x - 7.5) ** 2 + (y - 7.5) ** 2) > 18)]
    decal('port_violet', blob, EN, ([(x, y) for (x, y) in blob if (x - 6) ** 2 + (y - 6) ** 2 < 5], ENB))
    decal('port_cyan', blob, ENC, ([(x, y) for (x, y) in blob if (x - 6) ** 2 + (y - 6) ** 2 < 5], (220, 255, 255)))
    # jauges de la batterie : 3 fentes par face, niveau 0 à 4
    for lvl in range(5):
        im = new()
        for sx in (3, 7, 11):
            for y in range(2, 14):
                filled = (13 - y) < lvl * 3
                for x in (sx, sx + 1):
                    im.putpixel((x, y), (shade(EN, 1.1 if x == sx else 0.85) if filled else (40, 30, 56)) + (255,))
        T['battery_gauge_%d' % lvl] = im
    # pastilles chauffantes (mélangeur) et voyants
    return T
