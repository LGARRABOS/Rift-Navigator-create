import sys, random, math
from bbent import *

DARK = (18, 14, 26); WHITE = (245, 245, 250)
OUT = "/tmp/cr/out"
C = {}

def creature(fn):
    C[fn.__name__] = fn
    return fn

def eye(x, y, w=2, h=2, hl=True):
    """Oeil peint : noir avec reflet blanc en haut à gauche."""
    e = [(x, y, w, h, DARK)]
    if hl: e.append((x, y, 1, 1, WHITE))
    return e

# =============================================================== PASSIVES
@creature
def gleaner():
    m = Model("rift_gleaner")
    TEAL = (70, 150, 150); TEALD = (48, 108, 112); WOOL = (150, 158, 172); WOOLL = (182, 188, 200)
    PINK = (240, 95, 225); CYAN = (130, 230, 255)
    body = m.bone("body", (0, 12, 0))
    body.cube((-6, 7, -9), (12, 9, 18), WOOL, name="wool", var=0.10, speck=(WOOLL, 0.22))
    body.cube((-5, 16, -7), (10, 2, 13), WOOLL, name="wool_top", var=0.10, speck=(WOOL, 0.25))
    body.cube((-7, 9, -6), (1, 5, 11), WOOL, name="wool_left", var=0.1, speck=(WOOLL, 0.2))
    body.cube((6, 9, -6), (1, 5, 11), WOOL, name="wool_right", var=0.1, speck=(WOOLL, 0.2))
    body.cube((-3, 9, 9), (6, 5, 2), WOOL, name="tail", var=0.1, speck=(WOOLL, 0.25))
    cr = body.bone("crystals", (0, 17, 0))
    for (x, z, h) in [(-3, -5, 4), (1, -3, 5), (-1, 1, 3), (2, 3, 4), (-3, 4, 3)]:
        cr.cube((x, 17, z), (2, h, 2), PINK, name="crystal", glow=True, grad=(255, 190, 250), var=0.05)
    head = m.bone("head", (0, 12, -9))
    head.cube((-4, 8, -16), (8, 8, 7), TEAL, name="head", var=0.06,
              paint={"east": eye(1, 2), "west": eye(4, 2), "north": [(1, 6, 6, 1, TEALD)]})
    head.cube((-3, 8, -18), (6, 4, 2), TEALD, name="snout", paint={"north": [(1, 1, 1, 1, DARK), (4, 1, 1, 1, DARK)]})
    head.cube((-4, 16, -12), (1, 3, 1), CYAN, name="ear_crystal", glow=True)
    head.cube((3, 16, -12), (1, 3, 1), CYAN, name="ear_crystal", glow=True)
    head.cube((-3, 16, -14), (1, 2, 1), CYAN, name="ear_crystal", glow=True)
    for name, x, z in [("leg_front_left", 2, -7), ("leg_front_right", -5, -7), ("leg_back_left", 2, 4), ("leg_back_right", -5, 4)]:
        leg = m.bone(name, (x + 1.5, 7, z + 1.5))
        leg.cube((x, 0, z), (3, 7, 3), TEAL, var=0.06, faces={"down": TEALD})
    return m, "Glaneur", "Passif · récifs flottants · donne de la viande"

@creature
def cloud_bird():
    m = Model("cloud_bird")
    W = (236, 228, 250); WD = (205, 196, 230); LAV = (176, 140, 236); LAVD = (140, 105, 210)
    OR = (255, 168, 78); PINK = (240, 95, 225)
    body = m.bone("body", (0, 7, 0))
    body.cube((-4, 3, -4), (8, 7, 9), W, var=0.05, speck=(WD, 0.15), faces={"down": WD})
    body.cube((-3, 4, 5), (6, 5, 1), W, name="rump", var=0.05)
    tail = body.bone("tail", (0, 8, 6), (-25, 0, 0))
    tail.cube((-2, 7, 6), (4, 1, 4), LAV, var=0.06)
    head = m.bone("head", (0, 9, -4))
    head.cube((-3, 8, -9), (6, 6, 6), W, var=0.05, speck=(WD, 0.1),
              paint={"east": eye(1, 2), "west": eye(3, 2)})
    head.cube((-1, 9, -12), (2, 2, 3), OR, name="beak", faces={"down": (220, 130, 60)})
    head.cube((-1, 14, -7), (2, 2, 2), PINK, name="crest", glow=True, grad=(255, 190, 250))
    head.cube((0, 14, -5), (1, 1, 1), PINK, name="crest", glow=True)
    for side, x in (("left", 4), ("right", -5)):
        w = m.bone("wing_" + side, (x + 0.5, 9, -2), (0, 0, -10 if side == "left" else 10))
        w.cube((x, 4, -3), (1, 5, 8), LAV, var=0.06, grad=(205, 180, 250), name="wing")
        w.cube((x, 4, 5), (1, 3, 3), LAVD, var=0.06, name="wing_tip")
    for side, x in (("left", 1), ("right", -2)):
        leg = m.bone("leg_" + side, (x + 0.5, 3, 0.5))
        leg.cube((x, 0, 0), (1, 3, 1), OR)
        leg.cube((x - 1, 0, -1), (3, 0, 2), OR, name="foot")
    return m, "Piaf des nuages", "Passif · niche dans les nuages de faille, pond des œufs"


@creature
def crystal_turtle():
    m = Model("crystal_turtle")
    SH = (120, 200, 210); SHD = (70, 140, 160); SHL = (160, 225, 232); GRN = (90, 175, 120); GRND = (60, 120, 90)
    CY = (130, 230, 255)
    shell = m.bone("shell", (0, 8, 0))
    shell.cube((-7, 4, -8), (14, 6, 16), SH, var=0.08, speck=(SHD, 0.3), faces={"down": (200, 200, 170)})
    shell.cube((-5, 10, -6), (10, 3, 12), SH, name="shell_top", var=0.08, speck=(SHL, 0.25))
    shell.cube((-8, 4, -7), (1, 2, 14), SHD, name="shell_rim")
    shell.cube((7, 4, -7), (1, 2, 14), SHD, name="shell_rim")
    cr = shell.bone("crystals", (0, 13, 0))
    for i, (x, z, h) in enumerate([(-4, -4, 5), (1, -5, 3), (2, 0, 7), (-3, 1, 4), (-1, 4, 3), (3, 4, 5)]):
        cr.cube((x, 13, z), (2, h, 2), CY, name="crystal", glow=True, grad=(225, 250, 255), var=0.04,
                edge=None)
    cr.cube((-1, 12, -2), (2, 2, 2), (190, 240, 255), name="crystal_base", glow=True)
    head = m.bone("head", (0, 6, -8))
    head.cube((-3, 3, -14), (6, 5, 6), GRN, var=0.06, paint={"east": eye(1, 1), "west": eye(3, 1),
              "north": [(1, 3, 4, 1, GRND)]})
    head.cube((-2, 5, -9), (4, 3, 2), GRND, name="neck")
    tail = m.bone("tail", (0, 5, 8))
    tail.cube((-1, 4, 8), (2, 2, 3), GRND)
    for name, x, z in [("leg_front_left", 4, -7), ("leg_front_right", -8, -7), ("leg_back_left", 4, 3),
                       ("leg_back_right", -8, 3)]:
        leg = m.bone(name, (x + 2, 5, z + 2))
        leg.cube((x, 0, z), (4, 5, 4), GRN, var=0.06, faces={"down": GRND})
    return m, "Tortue de cristal", "Passive · forêt pétrifiée · lâche des éclats de cristal"


@creature
def rift_fish():
    m = Model("rift_fish")
    P = (150, 90, 230); PL = (210, 150, 255); PD = (110, 62, 190); CY = (130, 230, 255)
    body = m.bone("body", (0, 5, 0))
    spots = [(3, 3, 1, 1, CY, True), (7, 2, 1, 1, CY, True), (5, 5, 1, 1, CY, True)]
    body.cube((-2, 2, -6), (4, 6, 9), P, var=0.06, grad=(170, 110, 240),
              paint={"east": spots + [(0, 4, 9, 1, PL)], "west": spots + [(0, 4, 9, 1, PL)],
                     "down": [(0, 0, 4, 9, PL)]})
    head = body.bone("head", (0, 5, -6))
    head.cube((-2, 3, -9), (4, 5, 3), P, var=0.05, paint={"east": eye(0, 1), "west": eye(1, 1)})
    head.cube((-1, 3, -10), (2, 2, 1), PD, name="mouth")
    body.cube((0, 8, -3), (0, 3, 5), PD, name="dorsal_fin")
    body.cube((-3, 3, -3), (1, 1, 3), PD, name="fin_right")
    body.cube((2, 3, -3), (1, 1, 3), PD, name="fin_left")
    tail = body.bone("tail", (0, 5, 3))
    tail.cube((-1, 3, 3), (2, 4, 3), P, var=0.05)
    tail.cube((0, 1, 6), (0, 8, 4), PD, name="tail_fin", paint={"east": [(1, 3, 2, 2, PL)], "west": [(1, 3, 2, 2, PL)]})
    return m, "Poisson de faille", "Passif · vit dans l'eau de faille, se pêche"


@creature
def rift_firefly():
    m = Model("rift_firefly")
    DK = (60, 40, 90); YL = (230, 255, 160); WG = (205, 222, 255)
    body = m.bone("body", (0, 8, 0))
    body.cube((-2, 6, -3), (4, 4, 4), DK, name="thorax", var=0.08)
    body.cube((-3, 4, 1), (6, 6, 7), YL, name="abdomen", glow=True, var=0.05, grad=(250, 255, 210),
              paint={"up": [(0, 2, 6, 1, (190, 215, 120), True), (0, 5, 6, 1, (190, 215, 120), True)]})
    head = body.bone("head", (0, 8, -3))
    head.cube((-1.5, 6, -6), (3, 3, 3), DK, paint={"north": [(0, 0, 1, 1, WG), (2, 0, 1, 1, WG)]})
    for side, x, a in (("left", 1, 1), ("right", -2, -1)):
        an = head.bone("antenna_" + side, (x + 0.5, 9, -5.5), (-35, 0, -20 * a))
        an.cube((x, 9, -6), (1, 4, 1), DK, name="antenna")
        an.cube((x, 13, -6), (1, 1, 1), YL, name="antenna_tip", glow=True)
        w = body.bone("wing_" + side, (x + 0.5, 10, -1), (0, 0, -18 * a))
        wx = 1 if a > 0 else -8
        w.cube((wx, 10, -3), (7, 0, 6), WG, name="wing", alpha=150, var=0.04, edge=(235, 240, 255))
    for i, z in enumerate((-3, -1)):
        body.cube((-3, 4, z), (6, 2, 1), DK, name="legs")
    return m, "Luciole de faille", "Passive · nuées lumineuses la nuit, éclaire les îles"


@creature
def rift_ray():
    m = Model("rift_ray")
    V = (88, 72, 175); VL = (120, 104, 210); VD = (58, 46, 130); BELLY = (175, 165, 225); CY = (120, 240, 255)
    def dots(w, d, seed, n):
        r = random.Random(seed)
        return [(r.randrange(0, w), r.randrange(0, d), 1, 1, CY, True) for _ in range(n)]
    body = m.bone("body", (0, 8, 0))
    body.cube((-6, 6, -12), (12, 5, 24), V, var=0.06, speck=(VL, 0.15), faces={"down": BELLY},
              paint={"up": [(5, 2, 2, 1, CY, True), (5, 6, 2, 1, CY, True), (5, 10, 2, 1, CY, True),
                            (5, 14, 2, 1, CY, True), (5, 18, 2, 1, CY, True)]})
    body.cube((-5, 11, -9), (10, 1, 16), VL, name="back_ridge", var=0.06, paint={"up": dots(10, 16, 3, 6)})
    head = body.bone("head", (0, 8, -12))
    head.cube((-5, 6, -16), (10, 4, 4), V, var=0.05, faces={"down": BELLY},
              paint={"north": eye(0, 1, 1, 1) + eye(9, 1, 1, 1)})
    for side, x in (("left", 3), ("right", -5)):
        head.cube((x, 6, -20), (2, 2, 4), VD, name="horn_" + side, paint={"north": [(0, 0, 2, 1, CY, True)]})
    for side, s in (("left", 1), ("right", -1)):
        inner = body.bone("wing_" + side, (6 * s, 8, 0), (0, 0, 0))
        x0 = 6 if s > 0 else -18
        inner.cube((x0, 7, -10), (12, 3, 20), V, name="wing_inner", var=0.06, speck=(VL, 0.12),
                   faces={"down": BELLY}, paint={"up": dots(12, 20, 10 + s, 9)})
        outer = inner.bone("wing_" + side + "_tip", (18 * s, 8, 0), (0, 0, 0))
        x1 = 18 if s > 0 else -28
        outer.cube((x1, 7.5, -6), (10, 2, 13), V, name="wing_outer", var=0.06, speck=(VL, 0.12),
                   faces={"down": BELLY}, paint={"up": dots(10, 13, 20 + s, 6)})
        x2 = 28 if s > 0 else -32
        outer.cube((x2, 8, -2), (4, 1, 6), VD, name="wing_end", paint={"up": [(1, 2, 2, 2, CY, True)]})
    tail = body.bone("tail", (0, 8, 12))
    tail.cube((-2, 7, 12), (4, 2, 8), VD, var=0.06, paint={"up": [(1, 2, 2, 1, CY, True), (1, 5, 2, 1, CY, True)]})
    tail2 = tail.bone("tail_end", (0, 8, 20), (8, 0, 0))
    tail2.cube((-0.5, 7.5, 20), (1, 1, 18), VD, name="tail_whip")
    tail2.cube((-1, 7, 37), (2, 2, 2), CY, name="tail_tip", glow=True)
    saddle = body.bone("saddle", (0, 11, 0))
    LEA = (120, 74, 42); LEAD = (86, 50, 28); BR = (228, 183, 99)
    saddle.cube((-4, 11, -5), (8, 2, 9), LEA, var=0.06, paint={"up": [(0, 0, 8, 1, LEAD), (3, 4, 2, 1, BR)]})
    saddle.cube((-4, 13, 2), (8, 2, 2), LEAD, name="saddle_back")
    saddle.cube((-7, 5, -2), (14, 6, 2), LEAD, name="saddle_strap", inflate=0.05)
    return m, "Raie de faille", "Neutre · monture volante à apprivoiser et seller (os « saddle » à masquer sans selle)"


# =============================================================== HOSTILES : forêt pétrifiée
BARK = (150, 135, 160); BARKD = (105, 92, 120); STONE = (128, 126, 136); STONED = (92, 90, 102)
MOSS = (70, 130, 80); CYAN = (130, 230, 255); CYANL = (215, 248, 255)


@creature
def bark_larva():
    m = Model("bark_larva")
    RED = (200, 90, 120); RD = (150, 60, 90)
    prev = None
    z = -12
    for i in range(6):
        w = 7 if i in (1, 2) else 6 if i in (0, 3) else 5 if i == 4 else 4
        h = 5 if i < 4 else 4
        col = BARK if i % 2 else BARKD
        pv = (0, 3, z + 2.5)
        seg = (prev or m).bone(f"segment_{i + 1}", pv) if prev else m.bone(f"segment_{i + 1}", pv)
        seg.cube((-w / 2, 2, z), (w, h, 5), col, var=0.1, speck=(STONED, 0.15),
                 paint={"up": [(0, 0, w, 1, scale(col, 0.75))]})
        if i < 5:
            seg.cube((-w / 2 - 1, 0, z + 2), (1, 3, 1), BARKD, name="leg")
            seg.cube((w / 2, 0, z + 2), (1, 3, 1), BARKD, name="leg")
        if i in (1, 3):
            seg.cube((-1, 2 + h, z + 1), (2, 2, 2), BARKD, name="knob")
        prev = seg
        z += 5
    head = m.bone("head", (0, 4, -12))
    head.cube((-3, 2, -16), (6, 5, 4), RED, var=0.06, faces={"up": RD},
              paint={"north": [(1, 1, 1, 1, CYAN, True), (4, 1, 1, 1, CYAN, True), (1, 4, 4, 1, RD)]})
    head.cube((-2, 7, -15), (1, 1, 1), CYAN, name="eye_top", glow=True)
    head.cube((1, 7, -15), (1, 1, 1), CYAN, name="eye_top", glow=True)
    for side, x, a in (("left", 1, 1), ("right", -3, -1)):
        mb = head.bone("mandible_" + side, (x + 1, 3, -16), (0, 35 * a, 0))
        mb.cube((x, 2, -19), (2, 1, 3), BARKD, name="mandible")
    return m, "Larve d'écorce", "Hostile · forêt pétrifiée · attaque en groupe, ronge le bois (os segment_1 à 6 chaînés)"


@creature
def petrified_sentinel():
    m = Model("petrified_sentinel")
    body = m.bone("body", (0, 21, 0))
    body.cube((-5, 16, -9), (10, 10, 18), STONE, var=0.1, speck=(STONED, 0.2),
              paint={"up": [(1, 3, 4, 5, MOSS), (5, 10, 4, 4, MOSS), (2, 14, 3, 2, MOSS)],
                     "east": [(4, 1, 5, 2, MOSS), (11, 2, 3, 2, MOSS)], "west": [(6, 1, 6, 2, MOSS)]})
    body.cube((-4, 15, -8), (8, 1, 16), STONED, name="belly")
    for (x, z, h) in [(-3, -6, 3), (1, -2, 4), (-2, 3, 2), (2, 5, 3)]:
        body.cube((x, 26, z), (1, h, 1), CYAN, name="back_crystal", glow=True, grad=CYANL)
    body.cube((-1, 21, 9), (2, 3, 2), STONED, name="tail")
    neck = m.bone("neck", (0, 24, -8), (-30, 0, 0))
    neck.cube((-2.5, 22, -12), (5, 12, 5), STONE, var=0.1, speck=(STONED, 0.2), paint={"north": [(1, 2, 3, 3, MOSS)]})
    head = neck.bone("head", (0, 34, -10), (30, 0, 0))
    head.cube((-3, 32, -16), (6, 6, 8), STONE, var=0.08, speck=(STONED, 0.15),
              paint={"east": [(1, 1, 2, 1, CYAN, True)], "west": [(5, 1, 2, 1, CYAN, True)]})
    head.cube((-2, 32, -19), (4, 4, 3), STONED, name="muzzle", paint={"north": [(0, 0, 4, 1, (60, 58, 70))]})
    # bois de cristal : chaque bois est un os, branches en cubes fins
    for side, s in (("left", 1), ("right", -1)):
        ant = head.bone("antler_" + side, (2 * s, 38, -12), (-15, 0, -25 * s))
        x = 1 if s > 0 else -2
        ant.cube((x, 38, -13), (1, 17, 1), CYAN, name="antler", glow=True, grad=CYANL)
        for (y, l, dz) in [(41, 7, -1), (45, 6, 1), (49, 5, -1), (52, 4, 1)]:
            br = ant.bone(f"antler_{side}_tine", (x + 0.5, y, -12.5), (0, 0, -55 * s))
            br.cube((x, y, -13), (1, l, 1), CYAN, name="tine", glow=True, grad=CYANL)
        ant.cube((x, 55, -14), (1, 1, 3), CYANL, name="antler_tip", glow=True)
    for name, x, z in [("leg_front_left", 2, -8), ("leg_front_right", -5, -8), ("leg_back_left", 2, 5),
                       ("leg_back_right", -5, 5)]:
        leg = m.bone(name, (x + 1.5, 16, z + 1.5))
        leg.cube((x, 4, z), (3, 12, 3), STONE, var=0.1, speck=(STONED, 0.2))
        leg.cube((x - 0.5, 0, z - 0.5), (4, 4, 4), STONED, name="hoof", inflate=-0.5,
                 paint={"north": [(0, 0, 4, 1, CYAN, True)]})
    return m, "Sentinelle pétrifiée", "Hostile · forêt pétrifiée · cerf de pierre, charge avec ses bois de cristal"


@creature
def crystal_bramble():
    m = Model("crystal_bramble")
    PUR = (95, 55, 120); PURL = (130, 85, 160); WT = (240, 236, 230); GUM = (200, 70, 110)
    base = m.bone("base", (0, 0, 0))
    base.cube((-8, 0, -8), (16, 3, 16), BARKD, var=0.1, speck=(MOSS, 0.12))
    base.cube((-6, 3, -6), (12, 2, 12), BARK, name="mound", var=0.1, speck=(MOSS, 0.15))
    for (x, z, h) in [(-6, 3, 3), (4, 4, 4), (5, -6, 2), (-5, -5, 3)]:
        base.cube((x, 5, z), (1, h, 1), CYAN, name="crystal", glow=True, grad=CYANL)
    stalk = m.bone("stalk", (0, 5, 0), (-8, 0, 0))
    stalk.cube((-2, 5, -2), (4, 12, 4), BARKD, var=0.1, speck=(MOSS, 0.2))
    stalk.cube((-3, 9, -1), (1, 3, 1), BARK, name="thorn")
    stalk.cube((2, 12, -1), (1, 3, 1), BARK, name="thorn")
    head = stalk.bone("head", (0, 17, 0), (-10, 0, 0))
    head.cube((-5, 19, -6), (10, 6, 10), PUR, name="skull", var=0.08, speck=(PURL, 0.2),
              paint={"north": [(i, 0, 1, 2, WT) for i in range(0, 10, 2)] + [(2, 3, 1, 1, CYAN, True), (7, 3, 1, 1, CYAN, True)],
                     "up": [(2, 3, 1, 1, CYAN, True), (7, 3, 1, 1, CYAN, True), (4, 6, 2, 1, CYAN, True)]})
    head.cube((-4, 25, -4), (2, 4, 2), CYAN, name="head_crystal", glow=True, grad=CYANL)
    head.cube((2, 25, -2), (2, 3, 2), CYAN, name="head_crystal", glow=True, grad=CYANL)
    head.cube((-4, 18, -5), (8, 1, 8), GUM, name="palate")
    jaw = head.bone("jaw", (0, 18, 3), (25, 0, 0))
    jaw.cube((-5, 15, -6), (10, 3, 10), PUR, var=0.08, speck=(PURL, 0.2),
             paint={"north": [(i, 0, 1, 1, WT) for i in range(1, 10, 2)]})
    jaw.cube((-4, 18, -5), (8, 0, 8), GUM, name="tongue")
    for i in range(5):
        jaw.cube((-4 + i * 2, 18, -6), (1, 2, 1), WT, name="tooth")
        head.cube((-4.5 + i * 2, 17, -6), (1, 2, 1), WT, name="tooth")
    for k in range(6):
        ang = k * 60 + 15
        t = m.bone(f"tendril_{k + 1}", (0, 2, 0), (0, ang, 0))
        t.cube((-1, 1, -18), (2, 2, 11), BARK, name="tendril", var=0.1, speck=(MOSS, 0.15))
        t.cube((-1, 3, -12), (1, 2, 1), CYAN, name="tendril_crystal", glow=True)
        tip = t.bone(f"tendril_{k + 1}_tip", (0, 2, -18), (-12, 0, 0))
        tip.cube((-0.5, 1.5, -26), (1, 1, 8), BARKD, name="tendril_tip")
        tip.cube((-1, 1, -27), (2, 2, 2), CYAN, name="tendril_end", glow=True)
    return m, "Ronce de cristal", "Hostile · forêt pétrifiée · plante qui jaillit du sol, ses ronces immobilisent"


# =============================================================== HOSTILES : champs de cristaux
PINK = (240, 95, 225); PINKL = (255, 190, 250); PINKP = (240, 175, 230); PRISM = (150, 110, 245); PRISML = (190, 160, 255)
GEO = (60, 54, 72); GEOD = (40, 36, 50)


@creature
def shard_swarm():
    m = Model("shard_swarm")
    core = m.bone("core", (0, 14, 0))
    core.cube((-4, 10, -4), (8, 8, 8), PINKP, var=0.08, speck=(PINKL, 0.25),
              paint={"north": eye(1, 3) + eye(5, 3) + [(3, 6, 2, 1, (190, 90, 170))]})
    core.cube((-3, 18, -3), (6, 1, 6), PINKL, name="core_top")
    core.cube((-3, 9, -3), (6, 1, 6), (210, 140, 200), name="core_bottom")
    core.cube((-5, 11, -3), (1, 6, 6), PINKP, name="core_side", var=0.08)
    core.cube((4, 11, -3), (1, 6, 6), PINKP, name="core_side", var=0.08)
    ring = m.bone("shards", (0, 14, 0))
    r = random.Random(5)
    for k in range(9):
        ang = k * 40
        sh = ring.bone(f"shard_{k + 1}", (0, 14, 0), (r.uniform(-25, 25), ang, 0))
        y = 10 + r.randrange(0, 9)
        long = r.choice([(1, 5, 1), (1, 4, 1), (3, 1, 1), (1, 3, 1)])
        sh.cube((0, y, -14 - r.randrange(0, 4)), long, PINK, name="shard", glow=True, grad=PINKL, var=0.04)
    return m, "Essaim d'éclats", "Hostile · champs de cristaux · éclats qui tournent (os « shards » à faire pivoter)"


@creature
def prismatic_strider():
    m = Model("prismatic_strider")
    body = m.bone("body", (0, 44, 0))
    layers = [(35, 1, 2), (36, 2, 6), (38, 2, 8), (40, 6, 12), (46, 2, 8), (48, 2, 6), (50, 2, 2)]
    for (y, h, w) in layers:
        body.cube((-w / 2, y, -w / 2), (w, h, w), PRISM, name="prism", var=0.06, speck=(PRISML, 0.3),
                  paint={"north": [(0, 0, 1, h, PRISML)], "east": [(0, 0, 1, h, PRISML)]})
    body.cube((-1, 52, -1), (2, 3, 2), CYAN, name="crown", glow=True, grad=CYANL)
    body.cube((-2, 42, -6.5), (4, 3, 1), WHITE, name="eye", paint={"north": [(1, 0, 2, 3, DARK), (1, 0, 1, 1, (90, 90, 110))]})
    body.cube((-1, 22, -1), (2, 13, 2), CYAN, name="stinger", var=0.05, glow=False)
    body.cube((-1.5, 20, -1.5), (3, 2, 3), CYANL, name="stinger_tip", glow=True)
    for k, ang in enumerate((45, 135, 225, 315)):
        leg = m.bone(f"leg_{k + 1}", (0, 44, 0), (0, ang, 0))
        up = leg.bone(f"leg_{k + 1}_upper", (0, 44, -3), (40, 0, 0))
        up.cube((-1, 43, -21), (2, 2, 18), CYAN, name="upper", var=0.05, paint={"up": [(0, 0, 2, 1, CYANL, True)]})
        kn = up.bone(f"leg_{k + 1}_lower", (0, 44, -21), (-40, 0, 0))
        kn.cube((-1, -6.6, -22), (2, 51, 2), CYAN, name="lower", var=0.05, paint={"east": [(0, 0, 2, 2, CYANL, True)]})
        kn.cube((-1.5, -11.6, -22.5), (3, 5, 3), CYANL, name="foot", glow=True)
    return m, "Arpenteur prismatique", "Hostile · champs de cristaux · prisme sur échasses, enjambe les îles"


@creature
def crystal_shooter():
    m = Model("crystal_shooter")
    root = m.bone("root", (0, 16, 0))
    core = root.bone("core", (0, 16, 0))
    core.cube((-3, 13, -3), (6, 6, 6), PINK, glow=True, grad=PINKL, var=0.04)
    for (x, z, h, rx, rz) in [(-1, -5, 4, -30, 0), (2, 1, 5, 0, -30), (-4, 0, 4, 0, 30), (0, 3, 3, 30, 0)]:
        sp = core.bone("core_spike", (x + 0.5, 16, z + 0.5), (rx, 0, rz))
        sp.cube((x, 16, z), (1, h, 1), PINKL, name="spike", glow=True)
    top = root.bone("shell_top", (0, 18, 7), (-40, 0, 0))
    top.cube((-7, 18, -7), (14, 4, 14), GEO, var=0.1, speck=(GEOD, 0.3), faces={"down": PINK},
             paint={"down": [(1, 1, 12, 12, (220, 110, 210), True)]})
    top.cube((-5, 22, -5), (10, 2, 10), GEO, name="shell_top_2", var=0.1, speck=(GEOD, 0.3))
    top.cube((-3, 24, -3), (6, 1, 6), GEOD, name="shell_top_3")
    bot = root.bone("shell_bottom", (0, 14, 7), (10, 0, 0))
    bot.cube((-7, 10, -7), (14, 4, 14), GEO, var=0.1, speck=(GEOD, 0.3), faces={"up": PINK},
             paint={"up": [(1, 1, 12, 12, (220, 110, 210), True)]})
    bot.cube((-5, 8, -5), (10, 2, 10), GEO, name="shell_bottom_2", var=0.1, speck=(GEOD, 0.3))
    bot.cube((-3, 7, -3), (6, 1, 6), GEOD, name="shell_bottom_3")
    for i, (x, z) in enumerate([(-6, -6), (4, -6), (-6, 4), (4, 4), (-1, -7)]):
        bot.cube((x, 14, z), (2, 3, 2), PINK, name="rim_crystal", glow=True, grad=PINKL)
    for side, s in (("left", 1), ("right", -1)):
        fin = root.bone("fin_" + side, (7 * s, 16, 0), (0, 0, 10 * s))
        x = 7 if s > 0 else -15
        fin.cube((x, 15, -1), (8, 2, 2), PINK, name="fin", glow=True, grad=PINKL)
        fin.cube((x + (6 if s > 0 else 0), 14, -1), (2, 4, 2), PINKL, name="fin_tip", glow=True)
    deb = root.bone("debris", (0, 4, 0))
    for (x, y, z) in [(-1, 3, 0), (1, 1, -2), (-2, 0, 2), (2, 4, 1)]:
        deb.cube((x, y, z), (1, 1, 1), PINKP, name="debris")
    return m, "Tireur de cristal", "Hostile · champs de cristaux · géode volante qui s'ouvre pour tirer (coquilles en os)"


# =============================================================== HOSTILES : abîme
VOID = (40, 32, 58); VOIDD = (26, 20, 38); VOIDL = (66, 54, 92); MAG = (215, 90, 245); MAGL = (245, 170, 255)


@creature
def abyss_prowler():
    m = Model("abyss_prowler")
    r = random.Random(9)
    def spots(w, h, n):
        return [(r.randrange(0, w), r.randrange(0, h), r.choice([1, 2]), 1, MAG, True) for _ in range(n)]
    body = m.bone("body", (0, 13, 0))
    body.cube((-4, 9, -10), (8, 7, 20), VOID, var=0.08, speck=(VOIDL, 0.15),
              paint={"up": spots(8, 20, 10), "east": spots(20, 7, 6), "west": spots(20, 7, 6)})
    body.cube((-3, 16, -8), (6, 1, 10), VOIDL, name="spine", paint={"up": [(2, i, 2, 1, MAG, True) for i in range(0, 10, 3)]})
    head = m.bone("head", (0, 14, -10))
    head.cube((-3.5, 11, -17), (7, 6, 7), VOID, var=0.06, speck=(VOIDL, 0.1),
              paint={"north": [(1, 1, 2, 1, WHITE, True), (4, 1, 2, 1, WHITE, True), (0, 5, 7, 1, VOIDD)]})
    head.cube((-2.5, 11, -20), (5, 3, 3), VOIDD, name="snout", paint={"north": [(0, 2, 1, 1, WHITE), (4, 2, 1, 1, WHITE)]})
    head.cube((-3.5, 17, -13), (2, 2, 1), VOIDL, name="ear")
    head.cube((1.5, 17, -13), (2, 2, 1), VOIDL, name="ear")
    jaw = head.bone("jaw", (0, 11, -13), (12, 0, 0))
    jaw.cube((-2.5, 9, -19), (5, 2, 6), VOIDD, paint={"north": [(0, 0, 1, 1, WHITE), (2, 0, 1, 1, WHITE), (4, 0, 1, 1, WHITE)]})
    for name, x, z in [("leg_front_left", 1, -9), ("leg_front_right", -4, -9), ("leg_back_left", 1, 6), ("leg_back_right", -4, 6)]:
        leg = m.bone(name, (x + 1.5, 10, z + 1.5))
        leg.cube((x, 1, z), (3, 9, 3), VOID, var=0.08, speck=(VOIDL, 0.1))
        leg.cube((x - 0.5, 0, z - 1), (4, 1, 4), VOIDD, name="paw", paint={"north": [(0, 0, 1, 1, WHITE), (3, 0, 1, 1, WHITE)]})
    t1 = m.bone("tail", (0, 15, 10), (-35, 0, 0))
    t1.cube((-1, 14, 10), (2, 2, 10), VOID, var=0.08, paint={"up": [(0, 3, 2, 1, MAG, True), (0, 7, 2, 1, MAG, True)]})
    t2 = t1.bone("tail_end", (0, 15, 20), (40, 0, 0))
    t2.cube((-1, 14, 20), (2, 2, 9), VOIDD)
    t2.cube((-2, 13, 28), (4, 4, 4), MAG, name="tail_orb", glow=True, grad=MAGL)
    return m, "Rôdeur de l'abîme", "Hostile · abîme · fauve du vide, chasse dans la brume"


@creature
def void_jelly():
    m = Model("void_jelly")
    bell = m.bone("bell", (0, 30, 0))
    bell.cube((-10, 26, -10), (20, 7, 20), (110, 70, 200), name="bell", var=0.1, speck=((150, 100, 235), 0.2), alpha=235,
              faces={"down": (190, 120, 255)}, paint={"down": [(3, 3, 14, 14, (230, 160, 255), True)]})
    bell.cube((-8, 33, -8), (16, 3, 16), (125, 82, 215), name="bell_top", var=0.1, speck=((160, 110, 240), 0.2))
    bell.cube((-5, 36, -5), (10, 2, 10), (140, 95, 225), name="bell_cap", var=0.08)
    bell.cube((-11, 25, -11), (22, 2, 22), (90, 56, 170), name="rim", var=0.08,
              paint={"east": [(i, 1, 1, 1, MAGL, True) for i in range(1, 22, 4)], "west": [(i, 1, 1, 1, MAGL, True) for i in range(1, 22, 4)],
                     "north": [(i, 1, 1, 1, MAGL, True) for i in range(1, 22, 4)], "south": [(i, 1, 1, 1, MAGL, True) for i in range(1, 22, 4)]})
    r = random.Random(4)
    pts = [(-9, -9), (0, -10), (8, -9), (9, 0), (8, 8), (0, 9), (-9, 8), (-10, 0)]
    for k, (x, z) in enumerate(pts):
        t = m.bone(f"tentacle_{k + 1}", (x + 0.5, 25, z + 0.5), (r.uniform(-8, 8), 0, r.uniform(-8, 8)))
        t.cube((x, 14, z), (1, 11, 1), (150, 90, 230), name="tentacle", var=0.06)
        t2 = t.bone(f"tentacle_{k + 1}_end", (x + 0.5, 14, z + 0.5), (r.uniform(-12, 12), 0, r.uniform(-12, 12)))
        L = r.randrange(8, 13)
        t2.cube((x, 14 - L, z), (1, L, 1), MAG, name="filament", glow=True, grad=(180, 110, 240))
    for k, (x, z) in enumerate([(-3, -3), (2, -3), (-3, 2), (2, 2)]):
        a = m.bone(f"arm_{k + 1}", (x + 0.5, 25, z + 0.5), (0, k * 90, 0))
        a.cube((x, 10, z), (2, 15, 2), (175, 115, 245), name="oral_arm", var=0.08, speck=(MAGL, 0.2), alpha=230)
    return m, "Méduse du vide", "Hostile · abîme · ses filaments font léviter ses proies"


@creature
def torn_shade():
    m = Model("torn_shade")
    BLK = (22, 16, 32); BLKL = (40, 30, 56); SP = (245, 180, 230)
    body = m.bone("body", (0, 24, 0))
    body.cube((-4, 18, -2.5), (8, 14, 5), BLK, var=0.1, speck=(BLKL, 0.2),
              paint={"north": [(3, i, 2, 1, SP, True) for i in range(1, 13, 2)]})
    body.cube((-5, 28, -3), (10, 4, 6), BLK, name="shoulders", var=0.1, speck=(BLKL, 0.2))
    r = random.Random(2)
    for k, x in enumerate((-4, -1.5, 1, 3)):
        h = r.randrange(6, 12)
        sh = body.bone(f"tatter_{k + 1}", (x + 1, 18, 0), (r.uniform(-10, 10), 0, r.uniform(-8, 8)))
        sh.cube((x, 18 - h, -2), (2, h, 4), BLK, name="tatter", var=0.12, speck=(BLKL, 0.2),
                paint={"north": [(0, h - 1, 1, 1, (120, 60, 160))]})
    head = m.bone("head", (0, 32, 0))
    head.cube((-3.5, 32, -3.5), (7, 9, 7), BLK, var=0.1, speck=(BLKL, 0.15),
              paint={"north": [(1, 3, 2, 1, MAG, True), (4, 3, 2, 1, MAG, True)]})
    head.cube((-3.5, 41, -1), (2, 3, 2), BLKL, name="horn")
    head.cube((1.5, 41, -1), (2, 3, 2), BLKL, name="horn")
    head.cube((-3, 37, -4.5), (2, 1, 1), MAG, name="eye", glow=True)
    head.cube((1, 37, -4.5), (2, 1, 1), MAG, name="eye", glow=True)
    for side, s in (("left", 1), ("right", -1)):
        x = 5 if s > 0 else -8
        arm = m.bone("arm_" + side, (x + 1.5, 31, 0), (-10, 0, 8 * s))
        arm.cube((x, 15, -1.5), (3, 16, 3), BLK, name="arm", var=0.1, speck=(BLKL, 0.2))
        arm.cube((x - 0.5, 11, -2), (4, 4, 4), MAG, name="hand", glow=True, grad=MAGL)
        arm.cube((x, 9, -2), (1, 2, 1), MAGL, name="claw", glow=True)
        arm.cube((x + 2, 9, -2), (1, 2, 1), MAGL, name="claw", glow=True)
    return m, "Ombre déchirée", "Hostile · abîme · se téléporte par petites failles"


# =============================================================== BOSS
@creature
def sylvan_guardian():
    m = Model("sylvan_guardian")
    ST = (112, 106, 118); STD = (78, 72, 86); LEAF = (196, 236, 240); LEAFD = (150, 205, 215)
    r = random.Random(21)
    def veins(w, h, n):
        out = []
        for _ in range(n):
            x, y = r.randrange(0, w), r.randrange(0, h)
            for k in range(r.randrange(3, 7)):
                out.append((x, y, 1, 1, CYAN, True))
                x += r.choice([-1, 0, 1]); y += 1
        return out
    def moss(w, h, n):
        return [(r.randrange(0, w - 2), r.randrange(0, h - 2), r.randrange(2, 5), r.randrange(1, 3), MOSS) for _ in range(n)]
    body = m.bone("body", (0, 30, 0))
    body.cube((-13, 24, -8), (26, 22, 16), ST, name="torso", var=0.1, speck=(STD, 0.25),
              paint={"north": veins(26, 22, 6) + moss(26, 22, 8), "south": moss(26, 22, 8) + veins(26, 22, 3),
                     "up": moss(26, 16, 10), "east": moss(16, 22, 4), "west": moss(16, 22, 4)})
    body.cube((-10, 20, -6), (20, 4, 12), STD, name="waist", var=0.1, speck=(MOSS, 0.1))
    heart = body.bone("heart", (0, 36, -8))
    heart.cube((-3, 32, -10), (6, 7, 3), CYAN, glow=True, grad=CYANL, var=0.04)
    heart.cube((-1, 39, -9), (2, 2, 1), CYANL, name="heart_spark", glow=True)
    head = body.bone("head", (0, 46, -2))
    head.cube((-6, 46, -9), (12, 11, 11), ST, var=0.1, speck=(STD, 0.2),
              paint={"north": [(2, 4, 3, 2, CYAN, True), (7, 4, 3, 2, CYAN, True), (0, 0, 12, 1, MOSS), (3, 8, 6, 1, STD)],
                     "up": moss(12, 11, 5)})
    head.cube((-7, 54, -10), (14, 2, 2), STD, name="brow")
    crown = head.bone("crown", (0, 57, -3))
    for k, (ang, tilt, L) in enumerate([(-50, 30, 22), (-20, 18, 26), (15, 15, 28), (45, 28, 22), (0, -30, 18)]):
        br = crown.bone(f"branch_{k + 1}", (0, 57, -3), (tilt if k == 4 else 0, 0, ang if k != 4 else 0))
        br.cube((-1, 57, -4), (2, L, 2), CYAN, name="branch", glow=True, grad=CYANL)
        tw = br.bone(f"branch_{k + 1}_twig", (0, 57 + L * 0.6, -3), (0, 0, 45 if ang <= 0 else -45))
        tw.cube((-0.5, 57 + L * 0.6, -3.5), (1, 8, 1), CYAN, name="twig", glow=True)
        tw.cube((-2.5, 57 + L * 0.6 + 7, -5), (5, 2, 4), LEAF, name="foliage", var=0.08, speck=(LEAFD, 0.3))
        br.cube((-3.5, 57 + L - 1, -6), (7, 3, 6), LEAF, name="foliage", var=0.08, speck=(LEAFD, 0.3))
    for side, s in (("left", 1), ("right", -1)):
        x = 15 if s > 0 else -24
        arm = m.bone("arm_" + side, (x + 4.5, 44, 0), (0, 0, 10 * s))
        arm.cube((x - 1, 40, -6), (11, 7, 12), ST, name="shoulder", var=0.1, speck=(STD, 0.2), paint={"up": moss(11, 12, 4)})
        arm.cube((x, 24, -4.5), (9, 16, 9), ST, name="upper_arm", var=0.1, speck=(STD, 0.25),
                 paint={"north": veins(9, 16, 2), "east": veins(9, 16, 1)})
        fore = arm.bone("forearm_" + side, (x + 4.5, 25, 0), (-15, 0, 0))
        fore.cube((x - 1, 8, -5.5), (11, 17, 11), STD, name="forearm", var=0.1, speck=(ST, 0.2),
                  paint={"north": veins(11, 17, 2)})
        for c in range(3):
            fore.cube((x + c * 4 - 0.5, 2, -6), (2, 6, 3), (70, 64, 78), name="claw",
                      paint={"north": [(0, 5, 2, 1, CYAN, True)]})
    for side, s in (("left", 1), ("right", -1)):
        x = 2 if s > 0 else -12
        leg = m.bone("leg_" + side, (x + 5, 22, 0))
        leg.cube((x, 5, -5), (10, 17, 10), ST, name="leg", var=0.1, speck=(STD, 0.25), paint={"north": moss(10, 17, 3)})
        leg.cube((x - 1, 0, -7), (12, 5, 13), STD, name="foot", var=0.1, speck=(MOSS, 0.15))
        for k, ang in enumerate((-35, 10, 55)):
            root = leg.bone(f"root_{side}_{k + 1}", (x + 5, 1, -1), (0, ang * s, 0))
            root.cube((x + 4, 0, -14), (3, 3, 8), STD, name="root", var=0.1)
            root.cube((x + 4.5, 0, -18), (2, 2, 4), (70, 64, 78), name="root_tip")
    deb = m.bone("debris", (0, 40, 0))
    for (x, y, z) in [(-30, 30, -6), (27, 52, 4), (-26, 58, 8), (30, 20, -10), (-20, 8, 14)]:
        deb.cube((x, y, z), (4, 2, 4), STD, name="floating_rock", var=0.12, paint={"up": [(1, 1, 2, 2, MOSS)]})
    return m, "Gardien sylvestre", "Boss · forêt pétrifiée · colosse pétrifié, cœur de cristal"


@creature
def shard_queen():
    m = Model("shard_queen")
    GOWN = (140, 100, 230); GOWNL = (175, 140, 250); SKIN = (232, 222, 242)
    r = random.Random(33)
    gown = m.bone("gown", (0, 16, 0))
    rows = [(0, 30), (4, 27), (8, 24), (12, 21), (16, 18), (20, 15), (24, 13), (28, 11)]
    for (y, w) in rows:
        hem = [(r.randrange(0, w), 3, 1, 1, PINKL, True) for _ in range(w // 3)] if y == 0 else []
        gown.cube((-w / 2, y, -w / 2), (w, 4, w), GOWN, name="gown", var=0.08, speck=(GOWNL, 0.25),
                  paint={"north": hem, "south": hem, "east": hem, "west": hem})
    body = m.bone("body", (0, 36, 0))
    body.cube((-5, 32, -3.5), (10, 11, 7), GOWNL, name="torso", var=0.07, speck=(GOWN, 0.2))
    body.cube((-7, 41, -3), (14, 2, 6), PINKP, name="collar")
    orb = body.bone("orb", (0, 36, -5))
    orb.cube((-3, 33, -7), (6, 6, 4), PINK, glow=True, grad=PINKL)
    head = body.bone("head", (0, 43, 0))
    head.cube((-4, 43, -4), (8, 8, 8), SKIN, var=0.04,
              paint={"north": [(1, 3, 2, 2, (150, 70, 200), True), (5, 3, 2, 2, (150, 70, 200), True), (3, 6, 2, 1, (200, 150, 210))]})
    crown = head.bone("crown", (0, 51, 0))
    for k, (x, h, rz) in enumerate([(-4, 7, 25), (-2.5, 11, 12), (-1, 15, 0), (0.5, 11, -12), (2, 7, -25), (-1, 9, 0)]):
        sp = crown.bone(f"crown_spike_{k + 1}", (x + 0.5, 51, 0), (0 if k < 5 else -25, 0, rz))
        sp.cube((x, 51, -1 if k < 5 else 1), (2 if k == 2 else 1, h, 1 if k < 5 else 1), PINK if k % 2 else PINKL,
                name="crown_spike", glow=True, grad=(255, 230, 252))
    # bras droit : sceptre
    ar = body.bone("arm_right", (-6, 41, 0), (-20, 0, 20))
    ar.cube((-8, 30, -1.5), (3, 11, 3), GOWNL, name="arm", var=0.06)
    ar.cube((-8, 28, -1.5), (3, 2, 3), SKIN, name="hand")
    sc = ar.bone("scepter", (-6.5, 29, 0), (20, 0, -20))
    sc.cube((-7.5, 8, -1), (2, 40, 2), CYAN, name="scepter_shaft", var=0.05, paint={"north": [(0, i, 2, 1, CYANL, True) for i in range(0, 40, 6)]})
    sc.cube((-9, 48, -2.5), (5, 5, 5), PINK, name="scepter_orb", glow=True, grad=PINKL)
    for k in range(4):
        sc.cube((-7 + (k % 2) * 2 - 2, 52 + k // 2 * 2, -1), (1, 3, 1), PINKL, name="scepter_spike", glow=True)
    # bras gauche : orbe
    al = body.bone("arm_left", (6, 41, 0), (-40, 0, -25))
    al.cube((5, 30, -1.5), (3, 11, 3), GOWNL, name="arm", var=0.06)
    al.cube((5, 28, -1.5), (3, 2, 3), SKIN, name="hand")
    al.cube((4.5, 23, -2), (4, 4, 4), PINKL, name="held_orb", glow=True)
    for side, s in (("left", 1), ("right", -1)):
        wing = body.bone("wing_" + side, (2 * s, 40, 3), (0, 20 * s, 0))
        for k in range(7):
            ang = -10 + k * 17
            L = 14 + (6 - abs(3 - k)) * 3
            ray = wing.bone(f"wing_{side}_shard_{k + 1}", (2 * s, 40, 3), (0, 0, (90 - ang) * s * -1 + 0))
            col = [PINKL, CYAN, PINK, (255, 220, 250), CYAN, PINK, PINKL][k]
            x0 = 2 if s > 0 else 2 - 1
            ray.cube((2 * s - 0.5, 40, 2.5), (1, L, 1), col, name="wing_shard", glow=True, grad=(255, 240, 255))
    ring = m.bone("ring", (0, 0, 0))
    for k in range(12):
        ang = k * 30
        b = ring.bone(f"ring_shard_{k + 1}", (0, 0, 0), (0, ang, 0))
        b.cube((-0.5, 2 + (k % 3) * 2, -22), (1, 4 + k % 2 * 2, 1), CYAN if k % 2 else PINK, name="ring_shard", glow=True)
    return m, "Reine des éclats", "Boss · champs de cristaux · ailes d'éclats, sceptre et orbe"


@creature
def rift_creature():
    m = Model("rift_creature")
    VO = (34, 18, 48); VOL = (62, 36, 86); FR = (240, 178, 228); FRD = (200, 120, 190); TEETH = (238, 232, 240)
    IRIS = (170, 90, 230)
    r = random.Random(77)
    def spots(w, h, n):
        return [(r.randrange(0, w), r.randrange(0, h), 1, 1, MAG, True) for _ in range(n)]
    body = m.bone("body", (0, 54, 0))
    widths = [8, 16, 22, 26, 28, 28, 26, 22, 16, 8]
    for k, w in enumerate(widths):
        y = 34 + k * 4
        body.cube((-(w + 4) / 2, y, -3), (w + 4, 4, 7), FR, name="frame", var=0.06, speck=(FRD, 0.2), faces={"south": VOL})
        if 0 < k < len(widths) - 1:
            body.cube((-w / 2 + 1, y, -4), (w - 2, 4, 1), VO, name="void", var=0.1, speck=(VOL, 0.15),
                      paint={"north": [(r.randrange(0, w - 2), r.randrange(0, 4), 1, 1, (120, 80, 160), True) for _ in range(2)]})
    eye = body.bone("eye", (0, 54, -5))
    eye.cube((-8, 47, -6), (16, 14, 2), TEETH, name="sclera", var=0.04,
             paint={"north": [(i, 0, 1, 2, (200, 190, 210)) for i in range(0, 16, 2)] + [(i, 12, 1, 2, (200, 190, 210)) for i in range(1, 16, 2)]})
    eye.cube((-4, 50, -7), (8, 8, 1), IRIS, name="iris", glow=True, grad=(215, 150, 255),
             paint={"north": [(3, 1, 2, 6, DARK, False), (3, 0, 2, 1, (120, 60, 170), False)]})
    for i in range(7):
        eye.cube((-7 + i * 2, 45, -6.5), (1, 2, 1), TEETH, name="tooth")
        eye.cube((-6 + i * 2, 61, -6.5), (1, 2, 1), TEETH, name="tooth")
    crown = body.bone("crown", (0, 74, 0))
    for k, (x, h, rz) in enumerate([(-6, 8, 25), (-3, 12, 10), (0, 14, 0), (3, 11, -10), (6, 7, -25)]):
        sp = crown.bone(f"crown_spike_{k + 1}", (x, 74, 0), (0, 0, rz))
        sp.cube((x - 1, 74, -1), (2, h, 2), FR, name="crown_spike", var=0.05, paint={"up": [(0, 0, 2, 2, PINK, True)]})
    for side, s in (("left", 1), ("right", -1)):
        x = 15 if s > 0 else -21
        arm = m.bone("arm_" + side, (x + 3 * s * 0 + (3 if s > 0 else 3), 62, 0), (0, 0, -55 * s))
        arm.cube((x, 60, -3), (6, 24, 6), VO, name="upper_arm", var=0.1, speck=(VOL, 0.2),
                 paint={"north": spots(6, 24, 5), "east": spots(6, 24, 4), "west": spots(6, 24, 4)})
        fa = arm.bone("forearm_" + side, (x + 3, 84, 0), (0, 0, 110 * s))
        fa.cube((x + 0.5, 84, -2.5), (5, 22, 5), VO, name="forearm", var=0.1, speck=(VOL, 0.2), paint={"north": spots(5, 22, 4)})
        for c in range(3):
            cl = fa.bone(f"claw_{side}_{c + 1}", (x + 3, 106, -1 + c * 2 - 1), (0, (c - 1) * 25, -25 * s))
            cl.cube((x + 2.5, 106, -2 + c * 2 - 1), (1, 8, 2), VOL, name="claw", paint={"east": [(0, 0, 2, 2, FR)], "west": [(0, 0, 2, 2, FR)]})
    for k in range(8):
        ang = k * 45 + 22
        t = m.bone(f"tentacle_{k + 1}", (0, 36, 0), (0, ang, 0))
        t1 = t.bone(f"tentacle_{k + 1}_base", (0, 36, -6), (-45, 0, 0))
        t1.cube((-2, 24, -8), (4, 12, 4), VO, name="tentacle", var=0.1, speck=(VOL, 0.2), paint={"north": spots(4, 12, 3)})
        t2 = t1.bone(f"tentacle_{k + 1}_mid", (0, 24, -6), (r.uniform(-30, 10), 0, r.uniform(-20, 20)))
        t2.cube((-1.5, 13, -7.5), (3, 11, 3), VO, name="tentacle", var=0.1, speck=(VOL, 0.2), paint={"north": spots(3, 11, 3)})
        t3 = t2.bone(f"tentacle_{k + 1}_tip", (0, 13, -6), (r.uniform(-35, 25), 0, r.uniform(-25, 25)))
        t3.cube((-1, 3, -7), (2, 10, 2), VOL, name="tentacle_tip", var=0.1, paint={"north": [(0, 9, 2, 1, MAG, True)]})
    cubes = m.bone("floating_cubes", (0, 54, 0))
    for (x, y, z, sz) in [(-28, 64, -8, 3), (-24, 56, 6, 2), (25, 70, -6, 3), (30, 52, 4, 2), (-18, 76, -4, 2),
                          (20, 40, -10, 3), (-30, 44, 2, 3), (14, 80, 6, 2)]:
        cubes.cube((x, y, z), (sz, sz, sz), MAG if sz == 3 else MAGL, name="rift_cube", glow=True, grad=MAGL)
    for k, (x, y, z) in enumerate([(30, 82, -4), (-36, 30, -2)]):
        rf = m.bone(f"small_rift_{k + 1}", (x, y, z), (0, 20 if k else -20, 0))
        rf.cube((x - 2, y - 7, z), (4, 14, 1), FR, name="small_rift_frame")
        rf.cube((x - 1, y - 6, z - 0.5), (2, 12, 1), VO, name="small_rift_void", glow=False)
    return m, "Créature de la faille", "Boss final · abîme · œil géant, bras griffus, tentacules"


# =============================================================== V2 (retours de Luc du 20 décembre 2026)
def taper(bone, cx, cz, y0, layers, col, name, **kw):
    """Empile des boîtes centrées (w, h, d) à partir de y0 ; renvoie le y du sommet."""
    y = y0
    for (w, h, d) in layers:
        bone.cube((cx - w / 2, y, cz - d / 2), (w, h, d), col, name=name, **kw)
        y += h
    return y


@creature
def rift_ray():
    m = Model("rift_ray")
    V = (88, 72, 175); VL = (120, 104, 210); VD = (58, 46, 130); BELLY = (175, 165, 225); CY = (120, 240, 255)
    def dots(w, d, seed, n):
        r = random.Random(seed)
        return [(r.randrange(0, w), r.randrange(0, d), 1, 1, CY, True) for _ in range(n)]
    body = m.bone("body", (0, 8, 0))
    body.cube((-6, 6, -12), (12, 5, 24), V, var=0.06, speck=(VL, 0.15), faces={"down": BELLY},
              paint={"up": [(5, 2, 2, 1, CY, True), (5, 6, 2, 1, CY, True), (5, 10, 2, 1, CY, True),
                            (5, 14, 2, 1, CY, True), (5, 18, 2, 1, CY, True)]})
    body.cube((-5, 11, -9), (10, 1, 16), VL, name="back_ridge", var=0.06, paint={"up": dots(10, 16, 3, 6)})
    head = body.bone("head", (0, 8, -12))
    # yeux peints à plat sur les flancs de la tête (plus rien ne dépasse)
    eye_l = [(1, 1, 2, 1, (10, 12, 30)), (1, 1, 1, 1, CY, True)]
    head.cube((-5, 6, -16), (10, 4, 4), V, var=0.05, faces={"down": BELLY},
              paint={"east": eye_l, "west": [(1, 1, 2, 1, (10, 12, 30)), (2, 1, 1, 1, CY, True)],
                     "north": [(2, 3, 6, 1, VD)]})
    for side, x in (("left", 2), ("right", -4)):
        lobe = head.bone("lobe_" + side, (x + 1, 7, -16), (0, 0, 0))
        lobe.cube((x, 6, -19), (2, 2, 3), VD, name="cephalic_lobe")
    for side, s in (("left", 1), ("right", -1)):
        inner = body.bone("wing_" + side, (6 * s, 8, 0), (0, 0, 0))
        x0 = 6 if s > 0 else -18
        inner.cube((x0, 7, -10), (12, 3, 20), V, name="wing_inner", var=0.06, speck=(VL, 0.12),
                   faces={"down": BELLY}, paint={"up": dots(12, 20, 10 + s, 9)})
        outer = inner.bone("wing_" + side + "_tip", (18 * s, 8, 0), (0, 0, 0))
        x1 = 18 if s > 0 else -28
        outer.cube((x1, 7.5, -6), (10, 2, 13), V, name="wing_outer", var=0.06, speck=(VL, 0.12),
                   faces={"down": BELLY}, paint={"up": dots(10, 13, 20 + s, 6)})
        x2 = 28 if s > 0 else -32
        outer.cube((x2, 8, -2), (4, 1, 6), VD, name="wing_end", paint={"up": [(1, 2, 2, 2, CY, True)]})
    tail = body.bone("tail", (0, 8, 12))
    tail.cube((-2, 7, 12), (4, 2, 8), VD, var=0.06, paint={"up": [(1, 2, 2, 1, CY, True), (1, 5, 2, 1, CY, True)]})
    tail2 = tail.bone("tail_end", (0, 8, 20), (8, 0, 0))
    tail2.cube((-0.5, 7.5, 20), (1, 1, 18), VD, name="tail_whip")
    tail2.cube((-1, 7, 37), (2, 2, 2), CY, name="tail_tip", glow=True)
    return m, "Raie de faille", "Neutre · monture volante à apprivoiser (selle : modèle à part rift_ray_saddle)"


@creature
def rift_ray_saddle():
    """Selle de la raie : couche à part, mêmes pivots que le corps (comme la selle du cheval)."""
    m = Model("rift_ray_saddle")
    LEA = (120, 74, 42); LEAD = (86, 50, 28); BR = (228, 183, 99)
    body = m.bone("body", (0, 8, 0))
    saddle = body.bone("saddle", (0, 11, 0))
    saddle.cube((-4, 12, -5), (8, 2, 9), LEA, var=0.06, paint={"up": [(0, 0, 8, 1, LEAD), (3, 4, 2, 1, BR)]})
    saddle.cube((-4, 14, 2), (8, 2, 2), LEAD, name="saddle_back")
    saddle.cube((-4, 14, -5), (8, 1, 1), LEAD, name="saddle_front", paint={"north": [(3, 0, 2, 1, BR)]})
    saddle.cube((-6.5, 6, -1), (13, 6, 1), LEAD, name="saddle_strap", inflate=0.1)
    saddle.cube((-7, 5, -1.5), (1, 2, 2), BR, name="buckle")
    saddle.cube((6, 5, -1.5), (1, 2, 2), BR, name="buckle")
    return m, "Selle de la raie", "Couche ajoutée quand la raie est sellée (même repère que rift_ray)"


@creature
def crystal_shooter():
    m = Model("crystal_shooter")
    ROCK = (58, 52, 70); ROCKD = (38, 34, 48); ROCKL = (84, 76, 98); INNER = (205, 80, 200)
    r = random.Random(12)
    def veins(w, h, n):
        out = []
        for _ in range(n):
            x, y = r.randrange(0, w), r.randrange(0, h)
            for _k in range(r.randrange(2, 5)):
                out.append((x, y, 1, 1, PINK, True)); y += 1; x += r.choice([-1, 0, 1])
        return out
    root = m.bone("root", (0, 18, 0))
    # cœur : gros cristal facetté, sans visage, avec un noyau sombre qui pulse
    core = root.bone("core", (0, 18, 0))
    taper(core, 0, 0, 12, [(4, 2, 4), (6, 2, 6), (8, 4, 8), (6, 2, 6), (4, 2, 4)], PINK, "core_crystal",
          glow=True, var=0.05, grad=PINKL)
    core.cube((-1, 16, -4.5), (2, 4, 1), (40, 6, 40), name="core_rift", paint={"north": [(0, 0, 1, 4, (90, 20, 90))]})
    core.cube((-1, 24, -1), (2, 4, 2), PINKL, name="core_tip", glow=True)
    core.cube((-1, 8, -1), (2, 4, 2), PINKL, name="core_tip_low", glow=True)
    # quatre pétales de roche articulés en bas, doublés de cristal : ils s'ouvrent pour tirer
    for k, (name, ang) in enumerate((("north", 0), ("east", 90), ("south", 180), ("west", 270))):
        holder = root.bone("petal_" + name + "_axis", (0, 18, 0), (0, ang, 0))
        petal = holder.bone("petal_" + name, (0, 9, -5), (-28, 0, 0))
        petal.cube((-5, 9, -8), (10, 14, 3), ROCK, name="petal", var=0.1, speck=(ROCKD, 0.3),
                   faces={"south": INNER}, paint={"north": veins(10, 14, 3), "south": [(1, 1, 8, 12, PINK, True)]})
        petal.cube((-4, 23, -7.5), (8, 3, 2), ROCKD, name="petal_top", var=0.1, speck=(ROCKL, 0.2))
        petal.cube((-3, 26, -7), (2, 3, 1), PINKL, name="petal_spike", glow=True)
        petal.cube((1, 25, -7), (2, 4, 1), PINK, name="petal_spike", glow=True)
        petal.cube((-6, 11, -9), (2, 8, 2), ROCKL, name="petal_rib", var=0.08)
        petal.cube((4, 11, -9), (2, 8, 2), ROCKL, name="petal_rib", var=0.08)
    base = root.bone("base", (0, 9, 0))
    taper(base, 0, 0, 5, [(6, 1, 6), (10, 2, 10), (12, 2, 12)], ROCK, "base_rock", var=0.1, speck=(ROCKD, 0.3))
    for (x, z, L) in [(-4, -4, 5), (3, -3, 4), (-3, 3, 6), (3, 3, 4), (0, 0, 7)]:
        base.cube((x - 0.5, 5 - L, z - 0.5), (1, L, 1), PINK, name="stalactite", glow=True, grad=PINKL)
    ring = root.bone("orbit", (0, 18, 0), (12, 0, 8))
    for k in range(8):
        sh = ring.bone(f"orbit_shard_{k + 1}", (0, 18, 0), (0, k * 45, 0))
        sh.cube((-0.5, 17 + (k % 2), -15), (1, 3, 1), ROCKD if k % 2 else PINK, name="orbit_shard", glow=(k % 2 == 0))
        sh.cube((-1, 16, -15.5), (2, 1, 2), ROCKL, name="orbit_rock") if k % 3 == 0 else None
    return m, "Tireur de cristal", "Hostile · champs de cristaux · géode flottante : 4 pétales qui s'ouvrent sur un cœur de cristal"


@creature
def shard_swarm():
    m = Model("shard_swarm")
    NUC = (60, 14, 60); r = random.Random(8)
    core = m.bone("core", (0, 14, 0))
    core.cube((-4, 10, -4), (8, 8, 8), NUC, name="nucleus", glow=True, grad=(150, 40, 150), var=0.1)
    for k, (rx, ry, L, w) in enumerate([(0, 0, 7, 3), (90, 0, 6, 2), (-90, 0, 6, 3), (45, 45, 7, 2), (45, 200, 6, 2),
                                         (-45, 120, 7, 3), (-40, 300, 6, 2), (180, 0, 5, 2), (30, 260, 5, 2), (-20, 40, 6, 2)]):
        sp = core.bone(f"core_spike_{k + 1}", (0, 14, 0), (rx, ry, 0))
        sp.cube((-(w + 1) / 2, 14, -(w + 1) / 2), (w + 1, L + 3, w + 1), PINK if k % 2 else (200, 70, 190), name="core_spike", glow=(k % 2 == 1),
                grad=PINKL, var=0.06)
        sp.cube((-0.5, 17 + L, -0.5), (1, 2, 1), PINKL, name="core_spike_tip", glow=True)
    for ring_i, (tilt, roll, R, n) in enumerate(((20, 0, 13, 9), (-35, 30, 17, 8))):
        ring = m.bone(f"ring_{ring_i + 1}", (0, 14, 0), (tilt, 0, roll))
        for k in range(n):
            sh = ring.bone(f"ring_{ring_i + 1}_shard_{k + 1}", (0, 14, 0), (0, k * 360 / n + ring_i * 20, r.uniform(-20, 20)))
            L = r.choice([3, 4, 5])
            sh.cube((-L / 2, 14, -R), (L, 1, 1), PINK, name="shard", glow=True, grad=PINKL)
            sh.cube((L / 2, 14, -R), (2, 1, 1), PINKL, name="shard_tip", glow=True)
    return m, "Essaim d'éclats", "Hostile · champs de cristaux · noyau hérissé, deux anneaux d'éclats (os ring_1, ring_2 à faire tourner)"


@creature
def shard_queen():
    m = Model("shard_queen")
    GOWN = (78, 46, 140); GOWND = (46, 26, 86); GOWNL = (112, 74, 188); MASK = (196, 186, 214); MASKD = (120, 108, 146)
    CRACK = (255, 120, 235); r = random.Random(41)
    def cracks(w, h, n):
        out = []
        for _ in range(n):
            x, y = r.randrange(0, w), r.randrange(0, h)
            for _k in range(r.randrange(3, 7)):
                out.append((x, y, 1, 1, CRACK, True)); y += 1; x += r.choice([-1, 0, 1])
        return out
    gown = m.bone("gown", (0, 30, 0))
    taper(gown, 0, 0, 2, [(16, 6, 16), (14, 8, 14), (12, 8, 12), (10, 8, 10)], GOWND, "gown_core", var=0.08)
    for k in range(8):
        holder = gown.bone(f"skirt_plate_{k + 1}_axis", (0, 30, 0), (0, k * 45 + 22.5, 0))
        plate = holder.bone(f"skirt_plate_{k + 1}", (0, 30, -5), (14, 0, 0))
        plate.cube((-4.5, 4, -7), (9, 26, 2), GOWN, name="skirt_plate", var=0.08, speck=(GOWNL, 0.2),
                   paint={"north": cracks(9, 26, 3) + [(0, 0, 9, 1, GOWNL)]})
        for i, L in enumerate((5, 3, 6, 4)):
            plate.cube((-4 + i * 2.3, 4 - L, -6.5), (1, L, 1), PINK if i % 2 else (190, 90, 230), name="hem_shard", glow=True)
    body = m.bone("body", (0, 40, 0))
    body.cube((-4.5, 32, -3), (9, 11, 6), GOWND, name="corset", var=0.06,
              paint={"north": [(1, i, 7, 1, GOWNL) for i in range(1, 11, 3)] + [(4, 0, 1, 11, CRACK, True)]})
    body.cube((-2, 36, -4), (4, 4, 1), PINK, name="heart_crystal", glow=True, grad=PINKL)
    body.cube((-6, 41, -3.5), (12, 3, 7), GOWN, name="shoulders", var=0.06)
    for side, s in (("left", 1), ("right", -1)):
        for i, (ang, L) in enumerate(((35, 8), (60, 6), (15, 6))):
            sp = body.bone(f"pauldron_{side}_{i + 1}", (5 * s, 43, -1 + i), (0, 0, -ang * s))
            sp.cube((5 * s - 0.5, 43, -1.5 + i), (1, L, 1), PINK if i == 0 else GOWNL, name="pauldron_spike", glow=(i == 0))
    collar = body.bone("collar", (0, 43, 2), (-18, 0, 0))
    for k, (x, L, rz) in enumerate([(-7, 9, 40), (-5, 14, 25), (-3, 18, 12), (-0.5, 21, 0), (2, 18, -12), (4, 14, -25), (6, 9, -40)]):
        sp = collar.bone(f"collar_spike_{k + 1}", (x + 0.5, 43, 2.5), (0, 0, rz))
        sp.cube((x, 43, 2), (1 if k % 2 else 2, L, 1), PINK if k % 2 else GOWNL, name="collar_spike",
                glow=(k % 2 == 1), grad=PINKL if k % 2 else None)
    head = body.bone("head", (0, 44, 0))
    head.cube((-3, 44, -3), (6, 8, 6), MASK, name="mask", var=0.05,
              paint={"north": [(0, 2, 6, 2, (30, 16, 46)), (0, 3, 2, 1, CRACK, True), (4, 3, 2, 1, CRACK, True),
                               (1, 2, 1, 1, CRACK, True), (4, 2, 1, 1, CRACK, True),
                               (1, 5, 1, 3, MASKD), (4, 5, 1, 3, MASKD), (2, 7, 2, 1, MASKD)]})
    head.cube((-3.5, 49, -3.5), (7, 1, 7), MASKD, name="brow")
    head.cube((-4, 45, -2), (1, 4, 1), PINK, name="cheek_shard", glow=True)
    head.cube((3, 45, -2), (1, 4, 1), PINK, name="cheek_shard", glow=True)
    crown = head.bone("crown", (0, 52, 0))
    for k, (x, L, rz) in enumerate([(-3, 7, 22), (-1.5, 12, 10), (-0.5, 17, 0), (0.5, 12, -10), (2, 7, -22)]):
        sp = crown.bone(f"crown_spike_{k + 1}", (x + 0.5, 52, 0), (-8, 0, rz))
        sp.cube((x, 52, -0.5), (1, L, 1), PINKL if k == 2 else PINK, name="crown_spike", glow=True, grad=(255, 235, 252))
    for side, s in (("left", 1), ("right", -1)):
        x = 6 if s > 0 else -8
        arm = body.bone("arm_" + side, (x + 1, 42, 0), (-8 if s < 0 else -50, 0, 12 * s))
        arm.cube((x, 30, -1), (2, 12, 2), GOWNL, name="upper_arm", var=0.06)
        fore = arm.bone("forearm_" + side, (x + 1, 30, 0), (-20, 0, 0))
        fore.cube((x + 0.25, 19, -0.75), (2, 11, 2), GOWND, name="forearm", inflate=-0.25, paint={"north": [(0, 9, 2, 1, PINK, True)]})
        for f in range(3):
            fore.cube((x - 0.5 + f, 15, -1), (1, 4, 1), PINK, name="claw", glow=True)
        if s < 0:
            sc = body.bone("scepter", (-14, 20, -4))
            sc.cube((-14.5, 2, -4.5), (1, 52, 1), GOWND, name="scepter_shaft",
                    paint={"north": [(0, i, 1, 1, PINK, True) for i in range(2, 52, 7)]}, inflate=0.2)
            taper(sc, -14, -4, 54, [(3, 2, 3), (5, 3, 5), (3, 4, 3), (1, 4, 1)], PINK, "scepter_head", glow=True, grad=PINKL)
            for k in range(4):
                sp = sc.bone(f"scepter_spike_{k + 1}", (-14, 57, -4), (30, k * 90, 0))
                sp.cube((-14.5, 57, -4.5), (1, 5, 1), PINKL, name="scepter_spike", glow=True)
        if s > 0:
            orb = fore.bone("orb", (x + 1, 10, 0))
            orb.cube((x - 1.5, 8, -2.5), (5, 5, 5), PINK, name="orb", glow=True, grad=PINKL)
            orb.cube((x + 0.5, 14, -0.5), (1, 1, 1), PINKL, name="orb_spark", glow=True)
    for side, s in (("left", 1), ("right", -1)):
        wing = body.bone("wing_" + side, (2 * s, 40, 3), (15, 25 * s, 0))
        for k in range(8):
            ang = -5 + k * 14
            L = 13 + (7 - abs(4 - k)) * 2
            ray = wing.bone(f"wing_{side}_shard_{k + 1}", (2 * s, 40, 3), (0, 0, (ang - 90) * s))
            col = [GOWNL, PINK, GOWNL, PINKL, PINK, GOWNL, PINK, GOWNL][k]
            ray.cube((2 * s - 0.5, 40, 2.5), (1, L, 1), col, name="wing_shard", glow=(col != GOWNL), grad=PINKL if col != GOWNL else None)
    ring = m.bone("ring", (0, 0, 0))
    for k in range(12):
        b = ring.bone(f"ring_shard_{k + 1}", (0, 0, 0), (0, k * 30, 0))
        b.cube((-0.5, 3 + (k % 3) * 3, -24), (1, 5 + k % 2 * 3, 1), PINK if k % 2 else GOWNL, name="ring_shard", glow=(k % 2 == 1))
    return m, "Reine des éclats", "Boss · champs de cristaux · masque sans bouche, robe de plaques de cristal, sceptre et orbe"


@creature
def rift_creature():
    m = Model("rift_creature")
    VO = (32, 16, 46); VOL = (60, 34, 84); VOD = (18, 8, 28); FR = (236, 170, 224); FRD = (190, 112, 180)
    TEETH = (238, 232, 240); IRIS = (170, 90, 230)
    r = random.Random(77)
    def spots(w, h, n):
        return [(r.randrange(0, w), r.randrange(0, h), 1, 1, MAG, True) for _ in range(n)]
    body = m.bone("body", (0, 72, 0))
    widths = [10, 20, 28, 34, 38, 40, 40, 38, 34, 28, 20, 10]
    y0 = 42
    for k, w in enumerate(widths):
        y = y0 + k * 5
        body.cube((-(w + 6) / 2, y, -4), (w + 6, 5, 9), FR, name="frame", var=0.06, speck=(FRD, 0.2), faces={"south": VOL})
        if 0 < k < len(widths) - 1:
            body.cube((-w / 2 + 1, y, -5), (w - 2, 5, 1), VOD, name="void", var=0.1, speck=(VOL, 0.12),
                      paint={"north": [(r.randrange(0, w - 2), r.randrange(0, 5), 1, 1, (130, 80, 170), True) for _ in range(3)]})
        bw = int(w * 0.8)
        body.cube((-bw / 2, y, 5), (bw, 5, 10), VO, name="back_mass", var=0.1, speck=(VOL, 0.2),
                  paint={"south": spots(bw, 5, 3), "up": spots(bw, 10, 2)})
    for k in range(4):
        y = 52 + k * 9
        for s in (1, -1):
            body.cube((s * 21 - (2 if s > 0 else 0), y, -2), (2, 3, 14), FRD, name="rib")
    eye = body.bone("eye", (0, 72, -6))
    eye.cube((-11, 62, -7), (22, 20, 2), TEETH, name="sclera", var=0.04,
             paint={"north": [(i, 0, 1, 2, (200, 190, 210)) for i in range(0, 22, 2)] + [(i, 18, 1, 2, (200, 190, 210)) for i in range(1, 22, 2)]})
    eye.cube((-6, 66, -8), (12, 12, 1), IRIS, name="iris", glow=True, grad=(215, 150, 255),
             paint={"north": [(5, 1, 2, 10, DARK, False), (4, 4, 4, 4, DARK, False)]})
    for i in range(10):
        eye.cube((-10 + i * 2.1, 59, -7.5), (1, 3, 1), TEETH, name="tooth")
        eye.cube((-9 + i * 2.1, 82, -7.5), (1, 3, 1), TEETH, name="tooth")
    crown = body.bone("crown", (0, 102, 0))
    for k, (x, h, rz) in enumerate([(-10, 10, 35), (-6, 16, 20), (-3, 20, 8), (0, 24, 0), (3, 20, -8), (6, 16, -20), (10, 10, -35)]):
        sp = crown.bone(f"crown_spike_{k + 1}", (x, 100, 0), (-10, 0, rz))
        sp.cube((x - 1.5, 100, -1.5), (3, h, 3), FR, name="crown_spike", var=0.05, paint={"up": [(0, 0, 3, 3, PINK, True)]})
    for side, s in (("left", 1), ("right", -1)):
        sx = 22 if s > 0 else -34
        sh = m.bone("shoulder_" + side, (sx + 6, 84, 4))
        sh.cube((sx, 78, -2), (12, 12, 12), VO, name="shoulder", var=0.1, speck=(VOL, 0.2), paint={"up": spots(12, 12, 4)})
        x = sx + 1.5
        arm = sh.bone("arm_" + side, (x + 4.5, 86, 4), (0, 0, -50 * s))
        arm.cube((x, 86, -0.5), (9, 30, 9), VO, name="upper_arm", var=0.1, speck=(VOL, 0.2),
                 paint={"north": spots(9, 30, 6), "east": spots(9, 30, 5), "west": spots(9, 30, 5)})
        fa = arm.bone("forearm_" + side, (x + 4.5, 116, 4), (0, 0, 105 * s))
        fa.cube((x + 1, 116, 0.5), (7, 28, 7), VO, name="forearm", var=0.1, speck=(VOL, 0.2), paint={"north": spots(7, 28, 5)})
        for c in range(4):
            cl = fa.bone(f"claw_{side}_{c + 1}", (x + 4.5, 144, 1 + c * 2), (0, (c - 1.5) * 18, -25 * s))
            cl.cube((x + 3.5, 144, c * 2), (2, 12, 2), VOL, name="claw", paint={"east": [(0, 0, 2, 3, FR)], "west": [(0, 0, 2, 3, FR)]})
    for k in range(10):
        ang = k * 36 + 18
        t = m.bone(f"tentacle_{k + 1}", (0, 44, 6), (0, ang, 0))
        t1 = t.bone(f"tentacle_{k + 1}_base", (0, 44, 0), (-50, 0, 0))
        t1.cube((-3, 30, -3), (6, 14, 6), VO, name="tentacle", var=0.1, speck=(VOL, 0.2), paint={"north": spots(6, 14, 3)})
        t2 = t1.bone(f"tentacle_{k + 1}_mid", (0, 30, 0), (r.uniform(-35, 15), 0, r.uniform(-20, 20)))
        t2.cube((-2.5, 17, -2.5), (5, 13, 5), VO, name="tentacle", var=0.1, speck=(VOL, 0.2), paint={"north": spots(5, 13, 3)})
        t3 = t2.bone(f"tentacle_{k + 1}_end", (0, 17, 0), (r.uniform(-40, 25), 0, r.uniform(-25, 25)))
        t3.cube((-2, 5, -2), (4, 12, 4), VOL, name="tentacle", var=0.1, paint={"north": spots(4, 12, 2)})
        t4 = t3.bone(f"tentacle_{k + 1}_tip", (0, 5, 0), (r.uniform(-40, 30), 0, r.uniform(-30, 30)))
        t4.cube((-1, -5, -1), (2, 10, 2), VOL, name="tentacle_tip", paint={"down": [(0, 0, 2, 2, MAG, True)]})
    cubes = m.bone("floating_cubes", (0, 72, 0))
    for k in range(14):
        sz = r.choice([3, 4, 5])
        ang = k / 14 * 6.283; R = r.uniform(36, 48)
        cubes.cube((math.cos(ang) * R, r.uniform(40, 120), math.sin(ang) * R * 0.6), (sz, sz, sz),
                   MAG if sz > 3 else MAGL, name="rift_cube", glow=True, grad=MAGL)
    for k, (x, y, z, h) in enumerate([(44, 112, -6, 22), (-50, 46, -4, 18), (40, 30, 10, 14)]):
        rf = m.bone(f"small_rift_{k + 1}", (x, y, z), (0, 20 if k % 2 else -20, 0))
        rf.cube((x - 3, y - h / 2, z), (6, h, 1), FR, name="small_rift_frame")
        rf.cube((x - 2, y - h / 2 + 1, z - 0.5), (4, h - 2, 1), VOD, name="small_rift_void")
    return m, "Créature de la faille", "Boss final · abîme · œil géant, masse de vide, bras griffus, dix tentacules"


@creature
def abyss_prowler():
    m = Model("abyss_prowler")
    r = random.Random(19)
    SMOKE = (50, 36, 70)
    def stripes(w, h, n):
        out = []
        for k in range(n):
            x = int((k + 0.5) * w / n)
            for y in range(r.randrange(1, 3), h - r.randrange(1, 3)):
                out.append((x + (y % 2), y, 1, 1, MAG, True))
        return out
    body = m.bone("body", (0, 15, 0))
    body.cube((-5, 11, -13), (10, 10, 11), VOID, name="chest", var=0.08, speck=(VOIDL, 0.15),
              paint={"east": stripes(11, 10, 3), "west": stripes(11, 10, 3), "north": [(3, 6, 4, 4, VOIDD)]})
    body.cube((-3.5, 12, -2), (7, 7, 8), VOID, name="waist", var=0.08, speck=(VOIDL, 0.15),
              paint={"east": stripes(8, 7, 2), "west": stripes(8, 7, 2)})
    body.cube((-4.5, 11, 6), (9, 9, 7), VOID, name="hips", var=0.08, speck=(VOIDL, 0.15),
              paint={"east": stripes(7, 9, 2), "west": stripes(7, 9, 2)})
    body.cube((-5.5, 19, -11), (3, 3, 8), VOIDL, name="shoulder_hump", var=0.08)
    body.cube((2.5, 19, -11), (3, 3, 8), VOIDL, name="shoulder_hump", var=0.08)
    for k, (z, L) in enumerate([(-10, 3), (-7, 5), (-4, 4), (-1, 3), (2, 4), (5, 3), (8, 2)]):
        sp = body.bone(f"spine_{k + 1}", (0, 20 if z < -2 else 19, z + 0.5), (35, 0, 0))
        sp.cube((-0.5, 20 if z < -2 else 19, z), (1, L, 1), MAG, name="spine_crystal", glow=True, grad=MAGL)
    for (x, y, z, sz) in [(-6, 16, 4, 2), (5, 14, 8, 2), (-5, 12, 11, 1), (4, 18, -4, 1)]:
        body.cube((x, y, z), (sz, sz, sz), SMOKE, name="wisp", alpha=140)
    neck = m.bone("neck", (0, 17, -12), (15, 0, 0))
    neck.cube((-3, 13, -17), (6, 7, 6), VOID, var=0.08, speck=(VOIDL, 0.1))
    head = neck.bone("head", (0, 16, -17), (-15, 0, 0))
    head.cube((-3.5, 13, -24), (7, 6, 8), VOID, name="skull", var=0.06, speck=(VOIDL, 0.1),
              paint={"north": [(1, 1, 2, 1, WHITE, True), (4, 1, 2, 1, WHITE, True), (0, 0, 7, 1, VOIDD), (1, 4, 5, 2, VOIDD)],
                     "east": [(5, 1, 2, 1, MAG, True)], "west": [(1, 1, 2, 1, MAG, True)]})
    head.cube((-2.5, 13, -27), (5, 3, 3), VOIDD, name="snout", paint={"north": [(1, 2, 1, 1, MAG, True), (3, 2, 1, 1, MAG, True)]})
    head.cube((-2, 12, -27), (1, 2, 1), WHITE, name="fang")
    head.cube((1, 12, -27), (1, 2, 1), WHITE, name="fang")
    for side, x, s in (("left", 2, 1), ("right", -4, -1)):
        ear = head.bone("ear_" + side, (x + 1, 19, -18), (40, 0, -10 * s))
        ear.cube((x, 19, -19), (2, 4, 1), VOIDL, name="ear", paint={"north": [(0, 0, 2, 1, MAG, True)]})
    jaw = head.bone("jaw", (0, 13, -18), (18, 0, 0))
    jaw.cube((-2.5, 11, -26), (5, 2, 8), VOIDD, paint={"up": [(i % 2 * 4, i, 1, 1, WHITE) for i in range(0, 8, 2)]})
    def leg(name, x, z, up, low, back):
        L = m.bone(name, (x + up[0] / 2, 14, z + up[2] / 2), (back, 0, 0))
        L.cube((x, 14 - up[1], z), up, VOID, name="upper", var=0.08, speck=(VOIDL, 0.12))
        lo = L.bone(name + "_lower", (x + up[0] / 2, 14 - up[1], z + up[2] / 2), (-back * 1.6, 0, 0))
        lx = x + (up[0] - low[0]) / 2; lz = z + (up[2] - low[2]) / 2
        lo.cube((lx, 14 - up[1] - low[1], lz), low, VOID, name="lower", var=0.08, speck=(VOIDL, 0.12))
        py = 14 - up[1] - low[1] - 2
        lo.cube((lx - 0.5, py, lz - 1.5), (low[0] + 1, 2, low[2] + 2), VOIDD, name="paw")
        for c in range(3):
            lo.cube((lx - 0.5 + c * (low[0] / 2), py, lz - 2.5), (1, 1, 1), WHITE, name="claw")
    leg("leg_front_left", 1.5, -11, (4, 6, 4), (3, 6, 3), 0)
    leg("leg_front_right", -5.5, -11, (4, 6, 4), (3, 6, 3), 0)
    leg("leg_back_left", 1.5, 7, (4, 6, 5), (3, 6, 3), 15)
    leg("leg_back_right", -5.5, 7, (4, 6, 5), (3, 6, 3), 15)
    prev, z, piv = body, 13, 16
    for k, (w, L, rot) in enumerate([(3, 7, -15), (3, 7, -8), (2, 7, 18), (2, 6, 22)]):
        t = prev.bone("tail" if k == 0 else f"tail_{k + 1}", (0, piv, z), (rot, 0, 0))
        t.cube((-w / 2, piv - w / 2, z), (w, w, L), VOID if k < 2 else VOIDD, name="tail_segment", var=0.08,
               paint={"up": [(0, L - 2, w, 1, MAG, True)]})
        prev, z = t, z + L
    prev.cube((-2, piv - 2, z - 1), (4, 4, 4), MAG, name="tail_orb", glow=True, grad=MAGL)
    prev.cube((-1, piv - 1, z + 3), (2, 2, 2), SMOKE, name="tail_wisp", alpha=140)
    return m, "Rôdeur de l'abîme", "Hostile · abîme · fauve du vide : épaules hautes, crêtes de cristal, gueule ouverte, queue à orbe"


@creature
def petrified_sentinel():
    m = Model("petrified_sentinel")
    ST = (128, 126, 136); STD = (92, 90, 102); STL = (156, 154, 164); MOSSL = (96, 160, 96)
    r = random.Random(23)
    def cracks(w, h, n):
        out = []
        for _ in range(n):
            x, y = r.randrange(0, w), r.randrange(0, h)
            for _k in range(r.randrange(2, 5)):
                out.append((x, y, 1, 1, CYAN, True)); x += r.choice([-1, 1]); y += r.choice([0, 1])
        return out
    body = m.bone("body", (0, 24, 0))
    body.cube((-6, 18, -11), (12, 12, 10), ST, name="chest", var=0.1, speck=(STD, 0.25),
              paint={"north": cracks(12, 12, 2) + [(3, 2, 6, 6, STD)], "east": cracks(10, 12, 2), "west": cracks(10, 12, 2)})
    body.cube((-5.5, 19, -1), (11, 10, 11), ST, name="barrel", var=0.1, speck=(STD, 0.25),
              paint={"east": cracks(11, 10, 2), "west": cracks(11, 10, 2)})
    body.cube((-5.5, 18, 10), (11, 11, 6), ST, name="haunch", var=0.1, speck=(STD, 0.25))
    for (z, w) in [(-10, 13), (-4, 12), (2, 12), (8, 12)]:
        body.cube((-w / 2, 29.5 if z < -2 else 28.5, z), (w, 1, 5), STL, name="back_plate", var=0.08, speck=(STD, 0.2))
    body.cube((-4, 30.5, -9), (6, 1, 5), MOSS, name="moss", var=0.15, speck=(MOSSL, 0.3))
    body.cube((-1, 29.5, 4), (6, 1, 6), MOSS, name="moss", var=0.15, speck=(MOSSL, 0.3))
    for (x, z, L) in [(-7, -6, 3), (6, -3, 4), (-7, 4, 2), (6, 8, 3), (-7, 12, 3)]:
        body.cube((x, 29 - L, z), (1, L, 1), MOSS, name="moss_strand", var=0.15)
    for c, (cx, cz) in enumerate([(-2, -7), (2, 1), (-1, 9)]):
        for k, (rx, rz, L) in enumerate([(0, 0, 6), (25, -20, 4), (-20, 25, 4)]):
            cr = body.bone(f"crystal_cluster_{c + 1}_{k + 1}", (cx + 0.5, 30, cz + 0.5), (rx, 0, rz))
            cr.cube((cx - 0.5 + (k == 0) * 0, 30, cz - 0.5), (2 if k == 0 else 1, L, 2 if k == 0 else 1), CYAN,
                    name="back_crystal", glow=True, grad=CYANL)
    tail = body.bone("tail", (0, 27, 16), (-20, 0, 0))
    tail.cube((-1.5, 24, 16), (3, 4, 2), STD)
    tail.cube((-0.5, 27, 17), (1, 3, 1), CYAN, name="tail_crystal", glow=True)
    neck = m.bone("neck", (0, 27, -9), (-30, 0, 0))
    neck.cube((-3, 25, -13), (6, 13, 6), ST, var=0.1, speck=(STD, 0.2), paint={"north": cracks(6, 13, 2) + [(1, 3, 4, 3, MOSS)]})
    for k in range(4):
        neck.cube((-1, 27 + k * 3, -8), (2, 3, 2), STL, name="mane_slab", var=0.08)
    head = neck.bone("head", (0, 38, -10), (30, 0, 0))
    head.cube((-3.5, 35, -17), (7, 6, 9), ST, name="skull", var=0.08, speck=(STD, 0.15),
              paint={"east": [(1, 1, 3, 2, (40, 38, 48)), (2, 1, 1, 1, CYAN, True)],
                     "west": [(5, 1, 3, 2, (40, 38, 48)), (6, 1, 1, 1, CYAN, True)], "up": [(1, 1, 5, 3, MOSS)]})
    head.cube((-2.5, 35, -21), (5, 4, 4), STD, name="muzzle", paint={"north": [(1, 2, 1, 1, (40, 38, 48)), (3, 2, 1, 1, (40, 38, 48))]})
    head.cube((-0.5, 41, -15), (1, 2, 1), CYAN, name="brow_crystal", glow=True)
    jaw = head.bone("jaw", (0, 35, -12), (10, 0, 0))
    jaw.cube((-2, 33.5, -20), (4, 2, 7), STD)
    for side, s in (("left", 1), ("right", -1)):
        ear = head.bone("ear_" + side, (3 * s, 40, -10), (0, 0, -50 * s))
        ear.cube((3 * s - 1, 40, -10.5), (2, 3, 1), STD, name="ear")
        ant = head.bone("antler_" + side, (2 * s, 41, -12), (-18, 0, -28 * s))
        x = 1 if s > 0 else -3
        ant.cube((x, 41, -13), (2, 7, 2), STL, name="antler_base", var=0.08, speck=(STD, 0.2))
        ant.cube((x + 0.5, 48, -12.5), (1, 15, 1), CYAN, name="antler", glow=True, grad=CYANL)
        for (y, l, rz, rx) in [(44, 7, -60, -20), (49, 8, -45, 15), (53, 6, -55, -15), (57, 5, -40, 10), (50, 5, 50, 0)]:
            br = ant.bone(f"antler_{side}_tine", (x + 1, y, -12), (rx, 0, rz * s))
            br.cube((x + 0.5, y, -12.5), (1, l, 1), CYAN, name="tine", glow=True, grad=CYANL)
        ant.cube((x, 63, -13), (2, 1, 2), CYANL, name="antler_tip", glow=True)
    for name, x, z in [("leg_front_left", 2, -9), ("leg_front_right", -6, -9), ("leg_back_left", 2, 10), ("leg_back_right", -6, 10)]:
        leg = m.bone(name, (x + 2, 20, z + 2))
        leg.cube((x, 12, z), (4, 8, 4), ST, name="upper", var=0.1, speck=(STD, 0.25), paint={"north": cracks(4, 8, 1)})
        knee = leg.bone(name + "_lower", (x + 2, 12, z + 2))
        knee.cube((x + 0.5, 3, z + 0.5), (3, 9, 3), ST, name="lower", var=0.1, speck=(STD, 0.2))
        knee.cube((x, 0, z), (4, 3, 4), STD, name="hoof", paint={"north": [(0, 0, 4, 1, CYAN, True)], "east": [(0, 0, 4, 1, CYAN, True)], "west": [(0, 0, 4, 1, CYAN, True)]})
        knee.cube((x - 0.25, 11, z - 0.25), (4, 2, 4), STL, name="knee", inflate=0.0)
    return m, "Sentinelle pétrifiée", "Hostile · forêt pétrifiée · cerf de pierre : plaques, mousse, fissures de cristal, grands bois"


@creature
def bark_larva():
    m = Model("bark_larva")
    RED = (196, 82, 112); RD = (140, 52, 82); SEAM = (120, 235, 255)
    prev = None
    z = -12
    sizes = [(7, 5), (8, 6), (8, 6), (7, 5), (6, 5), (5, 4), (4, 3)]
    for i, (w, h) in enumerate(sizes):
        col = BARK if i % 2 else BARKD
        pv = (0, 2 + h / 2, z)
        seg = prev.bone(f"segment_{i + 1}", pv) if prev else m.bone(f"segment_{i + 1}", pv)
        seg.cube((-w / 2, 2, z), (w, h, 4), col, name="segment", var=0.1, speck=(STONED, 0.15),
                 paint={"east": [(0, 1, 4, 1, scale(col, 0.7))], "west": [(0, 1, 4, 1, scale(col, 0.7))]})
        seg.cube((-w / 2 - 1, 1 + h, z - 0.5), (w + 2, 2, 4), BARKD if i % 2 else STONED, name="dorsal_plate", var=0.1,
                 speck=(BARK, 0.25), paint={"up": [(w // 2, 0, 2, 4, scale(BARKD, 0.8))]})
        if i % 2 == 0 and i < 6:
            seg.cube((-0.5, 3 + h, z + 1), (1, 2, 1), STONED, name="plate_spike")
            seg.cube((-w / 2 - 1, 2 + h, z + 1), (1, 2, 1), STONED, name="plate_spike")
            seg.cube((w / 2, 2 + h, z + 1), (1, 2, 1), STONED, name="plate_spike")
        if i > 0:
            seg.cube((-w / 2 + 0.5, 2.5, z - 0.5), (w - 1, h - 1, 1), SEAM, name="seam", glow=True, inflate=-0.1)
        if i < 6:
            for side, s in (("left", 1), ("right", -1)):
                lg = seg.bone(f"leg_{i + 1}_{side}", (s * w / 2, 3, z + 2), (0, 0, -25 * s))
                lx = w / 2 if s > 0 else -w / 2 - 3
                lg.cube((lx, 2.5, z + 1.5), (3, 1, 1), BARKD, name="leg_upper")
                ft = lg.bone(f"leg_{i + 1}_{side}_lower", (s * (w / 2 + 3), 3, z + 2), (0, 0, 40 * s))
                fx = w / 2 + 2 if s > 0 else -w / 2 - 3
                ft.cube((fx, 0, z + 1.5), (1, 3, 1), STONED, name="leg_lower")
        prev = seg
        z += 4
    prev.cube((-1, 2.5, z), (2, 2, 3), STONED, name="tail_spike")
    prev.cube((-0.5, 3, z + 3), (1, 1, 2), SEAM, name="tail_tip", glow=True)
    head = m.bone("head", (0, 5, -12))
    head.cube((-3.5, 2, -17), (7, 6, 5), RED, var=0.06, faces={"up": RD},
              paint={"north": [(1, 1, 1, 1, CYAN, True), (5, 1, 1, 1, CYAN, True), (2, 0, 1, 1, CYAN, True), (4, 0, 1, 1, CYAN, True),
                               (2, 3, 3, 3, (40, 10, 24))]})
    head.cube((-4, 6, -16), (8, 2, 4), RD, name="head_plate", var=0.06)
    for side, s in (("left", 1), ("right", -1)):
        an = head.bone("antenna_" + side, (1.5 * s, 8, -15), (-40, 0, -25 * s))
        an.cube((1.5 * s - 0.5, 8, -15.5), (1, 5, 1), RD, name="antenna")
        an.cube((1.5 * s - 0.5, 13, -15.5), (1, 1, 1), CYAN, name="antenna_tip", glow=True)
        mb = head.bone("mandible_" + side, (2.5 * s, 3, -17), (0, 30 * s, 0))
        x = 1.5 if s > 0 else -3.5
        mb.cube((x, 2, -21), (2, 2, 4), BARKD, name="mandible")
        tip = mb.bone(f"mandible_{side}_tip", (x + 1, 3, -21), (0, -70 * s, 0))
        tip.cube((x + 0.5, 2.5, -24), (1, 1, 3), (230, 226, 220), name="mandible_tip")
    return m, "Larve d'écorce", "Hostile · forêt pétrifiée · 7 segments à plaques, joints lumineux, pattes articulées, mandibules"


# =============================================================== VOLANTS DU CIEL (demande de Luc du 20 décembre 2026)
@creature
def sky_whale():
    """Grande baleine des nues : dérive lentement en petits groupes, un îlot sur le dos."""
    m = Model("sky_whale")
    SK = (150, 168, 222); SKL = (185, 200, 240); SKD = (104, 118, 180); BEL = (232, 236, 250)
    CY = (130, 235, 255); GR = (96, 168, 92); GRD = (70, 130, 70); DIRT = (120, 92, 70); CRY = (190, 150, 255)
    stripes = lambda w, h: [(i, h - 2, 1, 2, CY, True) for i in range(2, w - 1, 4)]
    body = m.bone("body", (0, 14, 0))
    body.cube((-9, 6, -12), (18, 16, 26), SK, var=0.05, speck=(SKL, 0.12), faces={"down": BEL},
              paint={"down": [(8, i, 2, 2, CY, True) for i in range(2, 25, 5)],
                     "east": [(i, 14, 2, 1, CY, True) for i in range(2, 25, 5)],
                     "west": [(i, 14, 2, 1, CY, True) for i in range(2, 25, 5)]})
    body.cube((-7, 22, -10), (14, 2, 20), SKL, name="back", var=0.05)
    body.cube((-7, 5, -10), (14, 1, 22), BEL, name="belly_grooves",
              paint={"down": [(i, 0, 1, 22, (200, 206, 235)) for i in range(1, 14, 2)]})
    # îlot sur le dos : terre, herbe, deux cristaux
    isle = body.bone("isle", (0, 24, 0))
    isle.cube((-5, 24, -6), (10, 2, 10), DIRT, var=0.1, top=GR, name="isle_soil")
    isle.cube((-4, 26, -5), (8, 1, 8), GR, var=0.1, speck=(GRD, 0.25), name="isle_grass")
    isle.cube((-2, 27, -3), (2, 5, 2), CRY, glow=True, grad=(240, 220, 255), name="isle_crystal")
    isle.cube((1, 27, 0), (1, 3, 1), CRY, glow=True, name="isle_crystal_small")
    isle.cube((2, 27, -4), (1, 2, 1), GRD, name="isle_tuft")
    head = body.bone("head", (0, 14, -12))
    head.cube((-8, 7, -24), (16, 14, 12), SK, var=0.05, speck=(SKL, 0.12), faces={"down": BEL},
              paint={"east": eye(3, 6, 2, 2) + [(3, 9, 2, 1, CY, True)], "west": eye(7, 6, 2, 2) + [(7, 9, 2, 1, CY, True)],
                     "north": [(1, 9, 14, 1, SKD)]})
    head.cube((-6, 21, -22), (12, 1, 9), SKL, name="brow")
    head.cube((-1, 22, -18), (2, 1, 2), SKD, name="blowhole")
    jaw = head.bone("jaw", (0, 9, -12))
    jaw.cube((-7, 6, -23), (14, 3, 11), BEL, var=0.04, paint={"up": [(1, 0, 12, 1, SKD)]})
    for side, s in (("left", 1), ("right", -1)):
        fin = body.bone("fin_" + side, (9 * s, 10, -6), (0, 0, -8 * s))
        x = 9 if s > 0 else -23
        fin.cube((x, 9, -10), (14, 2, 8), SK, var=0.05, faces={"down": BEL}, name="fin",
                 paint={"up": [(0 if s > 0 else 13, 0, 1, 8, CY, True)]})
        tip = fin.bone("fin_" + side + "_tip", (23 * s, 10, -6), (0, 0, -6 * s))
        x2 = 23 if s > 0 else -31
        tip.cube((x2, 9.5, -9), (8, 1, 5), SKD, name="fin_tip")
    tail = body.bone("tail", (0, 15, 14), (-6, 0, 0))
    tail.cube((-6, 9, 14), (12, 11, 10), SK, var=0.05, faces={"down": BEL})
    tail2 = tail.bone("tail_mid", (0, 15, 24), (-6, 0, 0))
    tail2.cube((-4, 11, 24), (8, 8, 9), SK, var=0.05, faces={"down": BEL}, paint={"up": [(3, 1, 2, 2, CY, True), (3, 5, 2, 2, CY, True)]})
    fluke = tail2.bone("fluke", (0, 15, 33), (-4, 0, 0))
    fluke.cube((-3, 12, 33), (6, 6, 4), SKD, name="peduncle")
    fluke.cube((-13, 14, 35), (26, 2, 7), SK, name="flukes", faces={"down": BEL},
               paint={"up": [(0, 0, 1, 7, CY, True), (25, 0, 1, 7, CY, True)]})
    m.scale(2)
    return m, "Baleine des nues", "Passive · volante · rare et énorme (8 blocs de long) · dérive au-dessus des îles, un îlot pousse sur son dos"


@creature
def prism_moth():
    """Petite phalène aux ailes de cristal irisées : nuées autour des îles et des cristaux."""
    m = Model("prism_moth")
    FUR = (238, 232, 246); FURD = (196, 186, 220); DK = (40, 30, 60)
    W1 = (150, 220, 255); W2 = (230, 160, 255); W3 = (255, 210, 150)
    def wing_paint(w, d, flip):
        p = []
        for i in range(w):
            col = (W1, W2, W3)[(i * 3) // w]
            p.append((i if not flip else w - 1 - i, 0, 1, d, col))
        p += [(w // 2, d // 2, 2, 2, (255, 255, 255), True)]
        return p
    body = m.bone("body", (0, 6, 0))
    body.cube((-1.5, 5, -2), (3, 3, 4), FUR, name="thorax", var=0.05, speck=(FURD, 0.2))
    body.cube((-1, 4.5, 2), (2, 2, 5), FURD, name="abdomen", var=0.05,
              paint={"up": [(0, 1, 2, 1, W2, True), (0, 3, 2, 1, W1, True)]})
    head = body.bone("head", (0, 6.5, -2))
    head.cube((-1.5, 5, -4), (3, 3, 2), FUR, var=0.04,
              paint={"north": [(0, 1, 1, 1, DK), (2, 1, 1, 1, DK)], "east": [(0, 1, 1, 1, DK)], "west": [(1, 1, 1, 1, DK)]})
    for side, s in (("left", 1), ("right", -1)):
        an = head.bone("antenna_" + side, (0.5 * s, 8, -3.5), (-40, 0, -25 * s))
        an.cube((0 if s > 0 else -1, 8, -4), (1, 4, 1), FURD, name="antenna")
        an.cube((-0.5 if s > 0 else -1.5, 11, -4.5), (2, 1, 2), FURD, name="antenna_plume")
        fw = body.bone("wing_front_" + side, (1.5 * s, 7.5, -1), (0, 0, -12 * s))
        x = 1.5 if s > 0 else -9.5
        fw.cube((x, 7.5, -5), (8, 0, 7), W1, name="wing_front", alpha=170, edge=(255, 255, 255),
                paint={"up": wing_paint(8, 7, s < 0), "down": wing_paint(8, 7, s > 0)}, glow=False)
        bw = body.bone("wing_back_" + side, (1.5 * s, 7.3, 1), (0, 0, -6 * s))
        x = 1.5 if s > 0 else -7.5
        bw.cube((x, 7.3, 1), (6, 0, 5), W2, name="wing_back", alpha=170, edge=(255, 255, 255),
                paint={"up": wing_paint(6, 5, s < 0), "down": wing_paint(6, 5, s > 0)})
        bw.cube((x + (4 if s > 0 else 1), 7.3, 6), (1, 0, 3), W3, name="wing_tail", glow=True)
    body.cube((-1.5, 4, -1.5), (3, 1, 3), DK, name="legs")
    return m, "Phalène prismatique", "Passive · volante · nuées autour des cristaux, ailes irisées qui scintillent"


@creature
def isle_glider():
    """Lézard planeur : se jette des falaises et plane d'île en île sur ses membranes."""
    m = Model("isle_glider")
    SC = (70, 150, 140); SCL = (110, 190, 170); SCD = (44, 100, 96); BEL = (215, 222, 190)
    MEM = (255, 150, 90); MEML = (255, 205, 140); CY = (140, 245, 230)
    body = m.bone("body", (0, 4, 0))
    body.cube((-3, 2, -6), (6, 4, 13), SC, var=0.06, speck=(SCL, 0.2), faces={"down": BEL},
              paint={"up": [(2, i, 2, 1, SCD) for i in range(1, 13, 3)]})
    for i, z in enumerate(range(-5, 7, 3)):
        body.cube((-0.5, 6, z), (1, 2 if i % 2 == 0 else 1, 2), CY, name="dorsal_crest", glow=True)
    neck = body.bone("neck", (0, 4, -6))
    neck.cube((-2, 2.5, -9), (4, 3, 3), SC, var=0.06, faces={"down": BEL})
    head = neck.bone("head", (0, 4, -9))
    head.cube((-2.5, 2.5, -14), (5, 3, 5), SC, var=0.05, faces={"down": BEL},
              paint={"east": eye(1, 0, 1, 1, False) + [(1, 0, 1, 1, (255, 220, 80))],
                     "west": eye(3, 0, 1, 1, False) + [(3, 0, 1, 1, (255, 220, 80))]})
    head.cube((-1.5, 2.5, -16), (3, 2, 2), SCL, name="snout")
    for side, s in (("left", 1), ("right", -1)):
        fr = head.bone("frill_" + side, (2.5 * s, 4.5, -10), (0, -35 * s, -20 * s))
        fr.cube((2.5 if s > 0 else -6.5, 2.5, -10.5), (4, 4, 0), MEM, name="frill", alpha=220,
                paint={"east": [(0, 0, 4, 1, CY, True)], "west": [(0, 0, 4, 1, CY, True)]})
        # membrane entre pattes avant et arrière, tendue sur des côtes
        wg = body.bone("membrane_" + side, (3 * s, 5, 0), (0, 0, -8 * s))
        x = 3 if s > 0 else -13
        wg.cube((x, 5, -5), (10, 0, 11), MEM, name="membrane", alpha=215, grad=MEML,
                paint={"up": [(i, 0, 1, 11, (200, 90, 60)) for i in (1, 4, 7)] + [(9 if s > 0 else 0, 0, 1, 11, CY, True)],
                       "down": [(i, 0, 1, 11, (200, 90, 60)) for i in (2, 5, 8)]})
        for k, z in enumerate((-5, 5)):
            leg = body.bone(f"leg_{'front' if k == 0 else 'back'}_{side}", (3 * s, 3, z), (0, 0, -60 * s))
            lx = 3 if s > 0 else -6
            leg.cube((lx, 2.5, z - 0.5), (3, 1, 1), SCD, name="leg")
            leg.cube((lx + (2 if s > 0 else 0), 2.5, z - 1.5), (1, 1, 3), SCD, name="claw")
    tail = body.bone("tail", (0, 4, 7), (-4, 0, 0))
    tail.cube((-1.5, 3, 7), (3, 2, 8), SC, var=0.06, faces={"down": BEL})
    tail2 = tail.bone("tail_end", (0, 4, 15), (-4, 0, 0))
    tail2.cube((-0.5, 3.5, 15), (1, 1, 10), SCD, name="tail_whip")
    tail2.cube((-2, 4, 22), (4, 0, 4), MEM, name="tail_fan", alpha=220, paint={"up": [(1, 1, 2, 2, CY, True)]})
    m.scale(2)
    return m, "Planeur des îles", "Passif · volant · se jette des falaises et plane d'île en île sur ses membranes"


def build(name):
    m, title, sub = C[name]()
    m.save(OUT)
    R = max(max(abs(c.frm[0]), abs(c.to[0]), abs(c.frm[2]), abs(c.to[2])) for c in m.cubes) + 12
    m.player_ref(-0.82 * R, 0.57 * R)
    sheet(m, title, sub + f"   ·   {len(m.cubes)} cubes, {len(m.bones)} os", f"{OUT}/renders/{m.name}.png")
    print(name, len(m.cubes), "cubes", m.tw, m.th)

if __name__ == "__main__":
    import os; os.makedirs(OUT + "/renders", exist_ok=True)
    for n in (sys.argv[1:] or list(C)):
        build(n)
