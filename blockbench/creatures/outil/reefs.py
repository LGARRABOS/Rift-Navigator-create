"""Créatures des récifs, ancien fond marin (27 décembre 2026, commande validée par Luc sur esquisses).

    python3 reefs.py [dossier] [nom ...]      (par défaut ../ : blockbench/creatures/)

Écrit pour chaque créature le .bbmodel (Modded Entity, UV en boîte, animations comprises), sa texture, son calque
_glow s'il y a des pixels lumineux, et <nom>.animations.json (forme simple des animations). Repère de bbent.py :
16 px = 1 bloc, pieds en (0, 0, 0), avant vers le nord (-Z), gauche = +X.

Animations écrites en convention mathématique comme guardian.py (export converti par guardian.to_bb), en secondes.
"""
import math, os, sys
from bbent import *
import guardian as G

DARK = (18, 14, 26); WHITE = (245, 245, 250)
R = {}   # nom -> fonction (modèle, titre, sous-titre)
A = {}   # nom -> fonction des animations


def creature(fn):
    R[fn.__name__] = fn
    return fn


def anims_of(name):
    def deco(fn):
        A[name] = fn
        return fn
    return deco


def eye(x, y, w=2, h=2, hl=True):
    e = [(x, y, w, h, DARK)]
    if hl and w > 1:
        e.append((x, y, 1, 1, WHITE))
    return e


def ridges(w, h, col, step=2, start=1):
    return [(0, y, w, 1, col) for y in range(start, h, step)]


# =================================================================== 1. tide_grazer
PEACH = (244, 196, 150); PEACHL = (255, 226, 192); PEACHD = (214, 158, 118)
GPINK = (232, 92, 140); GPINKD = (172, 56, 104); TURQ = (84, 228, 212); TURQL = (196, 255, 246)


def grazer_model(name, baby):
    m = Model(name)
    k = 0.5 if baby else 1
    spots_side = [(2, 1, 1, 1, GPINK), (5, 3, 2, 1, GPINK), (9, 2, 1, 1, GPINK), (11, 4, 1, 1, GPINK), (7, 5, 1, 1, GPINKD)]
    if not baby:
        body = m.bone("body", (0, 4, 0))
        body.cube((-6, 1, -7), (12, 7, 14), PEACH, var=0.06, speck=(GPINK, 0.05), faces={"down": PEACHD},
                  paint={"east": spots_side, "west": spots_side})
        body.cube((-5, 8, -6), (10, 2, 11), PEACHL, name="back", var=0.06, speck=(GPINK, 0.1))
        sl = body.bone("skirt_left", (6, 1.5, 0))
        sl.cube((6, 0, -7), (2, 2, 14), GPINK, var=0.05, grad=(250, 140, 180), faces={"down": GPINKD})
        sr = body.bone("skirt_right", (-6, 1.5, 0))
        sr.cube((-8, 0, -7), (2, 2, 14), GPINK, var=0.05, grad=(250, 140, 180), faces={"down": GPINKD})
        gills = body.bone("gills", (0, 10, 2))
        for (x, z, h) in [(-4, 1, 5), (-1, 0, 7), (2, 1, 5), (-3, 4, 4), (1, 4, 4)]:
            gills.cube((x, 10, z), (2, h, 2), TURQ, name="gill", glow=True, grad=TURQL, var=0.04)
        gills.cube((-2, 12, 0), (1, 1, 1), TURQL, name="gill_twig", glow=True)
        gills.cube((1, 13, 0), (1, 1, 1), TURQL, name="gill_twig", glow=True)
        head = body.bone("head", (0, 4, -7))
        head.cube((-5, 1, -12), (10, 6, 5), PEACH, name="head", var=0.06, speck=(GPINK, 0.04),
                  paint={"east": eye(1, 1), "west": eye(2, 1), "north": [(1, 4, 8, 1, PEACHD)]}, faces={"down": PEACHD})
        head.cube((-6, 0, -14), (12, 2, 3), PEACHL, name="veil", var=0.05, paint={"north": [(0, 0, 12, 1, GPINK)]})
        head.cube((-6, 0, -15), (2, 1, 1), GPINK, name="oral_tentacle")
        head.cube((4, 0, -15), (2, 1, 1), GPINK, name="oral_tentacle")
        rl = head.bone("rhinophore_left", (3, 7, -10))
        rl.cube((2, 7, -11), (2, 4, 2), GPINK, grad=(250, 150, 190), var=0.04)
        rl.cube((2, 11, -11), (2, 1, 2), GPINKD, name="rhinophore_tip")
        rr = head.bone("rhinophore_right", (-3, 7, -10))
        rr.cube((-4, 7, -11), (2, 4, 2), GPINK, grad=(250, 150, 190), var=0.04)
        rr.cube((-4, 11, -11), (2, 1, 2), GPINKD, name="rhinophore_tip")
        tail = body.bone("tail", (0, 3, 7))
        tail.cube((-4, 1, 7), (8, 5, 6), PEACH, name="tail", var=0.06, speck=(GPINK, 0.06), faces={"down": PEACHD})
        tail.cube((-2, 1, 13), (4, 3, 3), PEACHL, name="tail_tip", var=0.05, faces={"down": PEACHD})
    else:  # petit : moitié de taille, tête et branchies plus grosses
        body = m.bone("body", (0, 2.5, 0))
        body.cube((-3, 1, -4), (6, 4, 8), PEACH, var=0.06, speck=(GPINK, 0.05), faces={"down": PEACHD},
                  paint={"east": [(2, 1, 1, 1, GPINK), (5, 2, 1, 1, GPINK)], "west": [(2, 2, 1, 1, GPINK), (5, 1, 1, 1, GPINK)]})
        body.cube((-2, 5, -3), (4, 1, 6), PEACHL, name="back", var=0.06, speck=(GPINK, 0.1))
        sl = body.bone("skirt_left", (3, 1, 0))
        sl.cube((3, 0, -4), (1, 1, 8), GPINK, var=0.05)
        sr = body.bone("skirt_right", (-3, 1, 0))
        sr.cube((-4, 0, -4), (1, 1, 8), GPINK, var=0.05)
        gills = body.bone("gills", (0, 6, 1))
        for (x, z, h) in [(-2, 1, 3), (0, 0, 4), (1, 1, 3)]:
            gills.cube((x, 6, z), (1, h, 1), TURQ, name="gill", glow=True, grad=TURQL, var=0.04)
        head = body.bone("head", (0, 2.5, -4))
        head.cube((-3, 1, -8), (6, 5, 4), PEACH, name="head", var=0.05,
                  paint={"east": eye(0, 1), "west": eye(2, 1), "north": [(1, 4, 4, 1, PEACHD)]}, faces={"down": PEACHD})
        head.cube((-3, 0, -9), (6, 1, 2), PEACHL, name="veil", paint={"north": [(0, 0, 6, 1, GPINK)]})
        rl = head.bone("rhinophore_left", (1.5, 6, -6.5))
        rl.cube((1, 6, -7), (1, 3, 1), GPINK, grad=(250, 150, 190))
        rr = head.bone("rhinophore_right", (-1.5, 6, -6.5))
        rr.cube((-2, 6, -7), (1, 3, 1), GPINK, grad=(250, 150, 190))
        tail = body.bone("tail", (0, 2, 4))
        tail.cube((-2, 1, 4), (4, 3, 3), PEACH, name="tail", var=0.06, faces={"down": PEACHD})
        tail.cube((-1, 1, 7), (2, 2, 2), PEACHL, name="tail_tip")
    return m


@creature
def tide_grazer():
    return grazer_model("tide_grazer", False), "Tide Grazer", "Paisible · rivages des récifs · troupeau, broute la mousse dorée"


@creature
def tide_grazer_baby():
    return grazer_model("tide_grazer_baby", True), "Tide Grazer (petit)", "Mêmes os et animations que l'adulte"


# =================================================================== 2. air_minnow
@creature
def air_minnow():
    m = Model("air_minnow")
    BELLY = (226, 236, 250); BACK = (78, 134, 214); BACKD = (44, 82, 160); FIN = (150, 200, 245); LINE = (150, 240, 255)
    body = m.bone("body", (0, 4, 0))
    line = [(0, 2, 8, 1, LINE, True)]
    body.cube((-1, 2, -4), (2, 4, 8), BELLY, grad=BACK, var=0.05,
              paint={"east": line + eye(1, 1, 1, 1), "west": line + eye(6, 1, 1, 1), "up": [(0, 0, 2, 8, BACKD)],
                     "north": [(0, 3, 2, 1, (60, 60, 90))]})
    body.cube((0, 6, -1), (0, 2, 4), BACKD, name="dorsal_fin", paint={"east": [(0, 0, 1, 2, BACK)], "west": [(3, 0, 1, 2, BACK)]})
    fl = body.bone("fin_left", (1, 3, -1))
    fl.cube((1, 3, -2), (3, 0, 3), FIN, alpha=220)
    fr = body.bone("fin_right", (-1, 3, -1))
    fr.cube((-4, 3, -2), (3, 0, 3), FIN, alpha=220)
    tail = body.bone("tail", (0, 4, 4))
    tail.cube((0, 1, 4), (0, 6, 4), BACK, name="tail_fin", alpha=235,
              paint={"east": [(1, 2, 3, 2, FIN), (3, 0, 1, 1, BACKD), (3, 5, 1, 1, BACKD)],
                     "west": [(0, 2, 3, 2, FIN), (0, 0, 1, 1, BACKD), (0, 5, 1, 1, BACKD)]})
    return m, "Air Minnow", "Paisible · nage dans l'air en banc · 5 cubes, faits pour être nombreux"


# =================================================================== 3. coralback_turtle
SKIN = (84, 150, 140); SKIND = (56, 108, 102); SKINL = (146, 198, 182)
SHELL = (172, 108, 62); SHELLD = (120, 70, 40); SHELLL = (208, 146, 90)
MOSS = (222, 182, 70); MOSSL = (248, 216, 112); MOSSD = (168, 128, 44)
CPINK = (240, 110, 170); CPINKL = (255, 182, 216); CORANGE = (250, 148, 70); CORANGEL = (255, 196, 120)
CCYAN = (88, 214, 220); CCYANL = (204, 255, 250); CVIOLET = (160, 112, 230); CVIOLETL = (204, 170, 255)
BLEACH = (236, 228, 214)


@creature
def coralback_turtle():
    m = Model("coralback_turtle")
    body = m.bone("body", (0, 10, 0))
    body.cube((-13, 7, -13), (26, 2, 26), (206, 190, 140), name="plastron", var=0.05,
              paint={"down": [(12, 0, 1, 26, (170, 150, 104)), (0, 12, 26, 1, (170, 150, 104))]})
    rim = [(x, 1, 1, 1, SHELLL) for x in range(1, 30, 4)]
    body.cube((-15, 8, -15), (30, 3, 30), SHELLD, name="rim", var=0.06, paint={f: rim for f in ("north", "south", "east", "west")})
    scutes = [(8, 0, 1, 26, SHELLD), (17, 0, 1, 26, SHELLD), (0, 8, 26, 1, SHELLD), (0, 17, 26, 1, SHELLD)]
    side = [(0, 0, 26, 1, SHELLL), (6, 1, 1, 5, SHELLD), (13, 1, 1, 5, SHELLD), (19, 1, 1, 5, SHELLD)]
    body.cube((-13, 11, -13), (26, 6, 26), SHELL, name="shell", var=0.07, speck=(SHELLL, 0.06),
              paint={"up": scutes, "north": side, "south": side, "east": side, "west": side})
    side2 = [(0, 0, 20, 1, SHELLL), (5, 1, 1, 3, SHELLD), (14, 1, 1, 3, SHELLD)]
    body.cube((-10, 17, -10), (20, 4, 20), SHELL, name="dome", var=0.07, speck=(SHELLL, 0.06),
              paint={"north": side2, "south": side2, "east": side2, "west": side2})
    body.cube((-8, 21, -8), (16, 2, 16), MOSS, name="moss", var=0.08, speck=(MOSSL, 0.25))
    body.cube((-11, 19, -4), (1, 2, 7), MOSS, name="moss_drip", speck=(MOSSL, 0.3))
    body.cube((10, 19, -2), (1, 2, 5), MOSS, name="moss_drip", speck=(MOSSL, 0.3))
    body.cube((-3, 19, 10), (6, 2, 1), MOSS, name="moss_drip", speck=(MOSSL, 0.3))
    coral = body.bone("coral", (0, 23, 0))
    coral.cube((-6, 23, -5), (2, 7, 2), CPINK, name="table_stalk", var=0.05)
    coral.cube((-9, 30, -8), (8, 1, 8), CPINKL, name="table", var=0.05, faces={"down": CPINK},
               paint={"up": [(3, 3, 2, 2, CPINK)]})
    coral.cube((3, 23, 1), (2, 9, 2), CORANGE, name="branch", grad=CORANGEL, var=0.05)
    coral.cube((5, 27, 1), (3, 1, 1), CORANGE, name="branch")
    coral.cube((7, 27, 1), (1, 4, 1), CORANGE, name="branch", grad=CORANGEL)
    coral.cube((1, 29, 1), (2, 1, 1), CORANGE, name="branch")
    coral.cube((1, 29, 1), (1, 3, 1), CORANGE, name="branch", grad=CORANGEL)
    coral.cube((-5, 23, 3), (2, 6, 2), CCYAN, name="tube", paint={"up": [(0, 0, 2, 2, CCYANL, True)]})
    coral.cube((-2, 23, 5), (2, 4, 2), CCYAN, name="tube", paint={"up": [(0, 0, 2, 2, CCYANL, True)]})
    coral.cube((-7, 23, 6), (1, 3, 1), CCYAN, name="tube", paint={"up": [(0, 0, 1, 1, CCYANL, True)]})
    coral.cube((1, 23, -7), (5, 3, 5), CVIOLET, name="brain", var=0.06,
               paint={"up": [(0, 1, 4, 1, CVIOLETL), (1, 3, 4, 1, CVIOLETL)], "north": [(0, 1, 5, 1, CVIOLETL)],
                      "east": [(1, 1, 3, 1, CVIOLETL)], "west": [(1, 1, 3, 1, CVIOLETL)], "south": [(0, 1, 5, 1, CVIOLETL)]})
    coral.cube((6, 23, -5), (1, 5, 1), BLEACH, name="bleached")
    coral.cube((6, 26, -5), (2, 1, 1), BLEACH, name="bleached")
    coral.cube((-8, 23, -2), (3, 1, 4), MOSSL, name="moss_tuft", speck=(MOSS, 0.3))
    head = body.bone("head", (0, 10, -13))
    head.cube((-3, 7, -19), (6, 5, 7), SKIN, name="neck", var=0.06, speck=(SKINL, 0.12), faces={"down": SKINL})
    head.cube((-5, 6, -28), (10, 8, 9), SKIN, name="head", var=0.06, speck=(SKINL, 0.14),
              paint={"east": eye(2, 2), "west": eye(5, 2), "up": [(2, 2, 6, 1, SKIND), (3, 5, 4, 1, SKIND)]}, faces={"down": SKINL})
    head.cube((-3, 6, -30), (6, 3, 2), SKIND, name="beak", paint={"north": [(0, 2, 6, 1, (40, 70, 66))]})
    for side_, x in (("left", 1), ("right", -1)):
        fl = m.bone(f"flipper_{side_}", (13 * x, 10, -9), parent=body)
        fx = 13 if x > 0 else -24
        fl.cube((fx, 9, -12), (11, 2, 6), SKIN, name="flipper", var=0.06, speck=(SKINL, 0.15),
                paint={"up": [(0 if x > 0 else 10, 0, 1, 6, SKIND)]}, faces={"down": SKINL})
        lf = m.bone(f"leg_front_{side_}", (10.5 * x, 8, -8.5), parent=body)
        lf.cube((8 if x > 0 else -13, 0, -11), (5, 8, 5), SKIN, name="leg", var=0.06, speck=(SKINL, 0.12),
                paint={"north": [(0, 7, 5, 1, SKIND)]}, faces={"down": SKIND})
        lb = m.bone(f"leg_back_{side_}", (10.5 * x, 8, 8.5), parent=body)
        lb.cube((8 if x > 0 else -13, 0, 6), (5, 8, 5), SKIN, name="leg", var=0.06, speck=(SKINL, 0.12),
                paint={"north": [(0, 7, 5, 1, SKIND)]}, faces={"down": SKIND})
    tail = body.bone("tail", (0, 9, 13))
    tail.cube((-2, 7, 13), (4, 3, 5), SKIN, name="tail", var=0.06, speck=(SKINL, 0.12))
    return m, "Coralback Turtle", "Paisible · plaines des récifs · 3 blocs, va de mer en mer avec son jardin de corail"


# =================================================================== 4. mist_seahorse
LIL = (176, 132, 230); LILD = (126, 88, 196); LILL = (214, 188, 252); PALE = (236, 216, 255)
GOLD = (252, 204, 96); CROWN = (226, 250, 255); CROWND = (140, 214, 255); FINC = (160, 206, 255)


@creature
def mist_seahorse():
    m = Model("mist_seahorse")
    dash = [(2, 3, 1, 2, GOLD), (4, 6, 1, 2, GOLD), (2, 9, 1, 2, GOLD), (5, 11, 1, 1, GOLD)]
    body = m.bone("body", (0, 27, 0), (-8, 0, 0))
    body.cube((-4, 23, -4), (8, 13, 9), LIL, var=0.06, speck=(LILL, 0.08),
              paint={"north": ridges(8, 13, PALE), "east": dash, "west": dash, "south": [(3, 0, 2, 13, LILD)]})
    for y in (25, 28, 31, 34):
        body.cube((-1, y, 5), (2, 2, 2), LILD, name="spine", paint={"up": [(0, 0, 2, 1, LILL)]})
    neck = body.bone("neck", (0, 35, -1), (18, 0, 0))
    neck.cube((-3, 34, -3), (6, 9, 6), LIL, name="neck", var=0.06, speck=(LILL, 0.08),
              paint={"north": ridges(6, 9, PALE), "south": [(2, 0, 2, 9, LILD)]})
    head = neck.bone("head", (0, 42, -1), (-6, 0, 0))
    head.cube((-4, 40, -7), (8, 7, 9), LIL, name="head", var=0.05, speck=(LILL, 0.08),
              paint={"east": eye(2, 2), "west": eye(5, 2), "up": [(3, 0, 2, 9, LILL)]})
    head.cube((-2, 40, -14), (4, 4, 7), LILL, name="snout", var=0.05, paint={"up": ridges(4, 7, PALE)})
    head.cube((-3, 39, -16), (6, 5, 2), LILD, name="mouth", paint={"north": [(2, 2, 2, 1, DARK)]})
    crown = head.bone("crown", (0, 47, -1))
    for (z, h) in ((-4, 5), (-1, 6), (2, 4)):
        crown.cube((-1, 47, z), (2, h, 2), CROWND, name="crown_spike", glow=True, grad=CROWN, var=0.03)
    dorsal = body.bone("dorsal_fin", (0, 29, 6))
    dorsal.cube((0, 25, 6), (0, 10, 7), FINC, alpha=170,
                paint={"east": [(x, 0, 1, 10, (200, 228, 255)) for x in (1, 3, 5)],
                       "west": [(x, 0, 1, 10, (200, 228, 255)) for x in (1, 3, 5)]})
    for side_, x in (("left", 1), ("right", -1)):
        f = body.bone(f"fin_{side_}", (4 * x, 30, -1), (0, -30 * x, 0))
        f.cube((4 if x > 0 else -9, 27, -1), (5, 7, 0), FINC, alpha=170,
               paint={"north": [(i, 0, 1, 7, (200, 228, 255)) for i in (1, 3)], "south": [(i, 0, 1, 7, (200, 228, 255)) for i in (1, 3)]})
    t1 = m.bone("tail_1", (0, 24, 0), (-12, 0, 0))
    t1.cube((-3, 16, -2), (6, 8, 7), LIL, name="tail_1", var=0.06, speck=(LILL, 0.08),
            paint={"north": ridges(6, 8, PALE), "east": [(3, 2, 1, 2, GOLD)], "west": [(3, 4, 1, 2, GOLD)]})
    t2 = t1.bone("tail_2", (0, 17, 1), (30, 0, 0))
    t2.cube((-2, 10, -1), (4, 8, 5), LIL, name="tail_2", var=0.06, paint={"north": ridges(4, 8, PALE)})
    t3 = t2.bone("tail_3", (0, 10, 1), (55, 0, 0))
    t3.cube((-1.5, 4, -1), (3, 7, 4), LIL, name="tail_3", var=0.06, paint={"north": ridges(3, 7, PALE)})
    t4 = t3.bone("tail_4", (0, 5, 1), (65, 0, 0))
    t4.cube((-1, -1, -1), (2, 6, 3), LILD, name="tail_4", var=0.05, grad=LIL)
    return m, "Mist Seahorse", "Paisible · plaines et rivages · 2,5 blocs, flotte près du sol, s'accroche par la queue"


# =================================================================== 5. lantern_jelly
AMBER = (255, 176, 64); AMBERL = (255, 226, 140); AMBERD = (196, 112, 44); CORE = (255, 248, 206)
JRIM = (255, 128, 96); TENT = (255, 146, 108); TENTL = (255, 214, 156)


@creature
def lantern_jelly():
    m = Model("lantern_jelly")
    bell = m.bone("bell", (0, 14, 0))
    bell.cube((-1, 22, -1), (2, 2, 2), AMBERD, name="knob", paint={"up": [(0, 0, 2, 2, AMBER, True)]})
    bell.cube((-4, 20, -4), (8, 2, 8), AMBER, name="cap", glow=True, grad=AMBERL, var=0.04,
              paint={"up": [(3, 3, 2, 2, AMBERD), (0, 0, 8, 1, AMBERD), (0, 7, 8, 1, AMBERD), (0, 0, 1, 8, AMBERD), (7, 0, 1, 8, AMBERD)]})
    ribs = [(0, 0, 1, 6, AMBERD), (9, 0, 1, 6, AMBERD), (3, 1, 4, 3, CORE, True)]
    bell.cube((-5, 14, -5), (10, 6, 10), AMBER, name="bell", glow=True, grad=AMBERL, var=0.04, alpha=215,
              paint={f: ribs for f in ("north", "south", "east", "west")})
    bell.cube((-3, 15, -3), (6, 4, 6), CORE, name="core", glow=True, var=0.02)
    dots = [(x, 0, 1, 1, CORE, True) for x in range(1, 12, 3)]
    bell.cube((-6, 13, -6), (12, 2, 12), JRIM, name="rim", glow=True, var=0.04, grad=(255, 170, 120),
              paint={f: dots for f in ("north", "south", "east", "west")})
    spots = [(-4, -4), (4, -4), (-4, 4), (4, 4), (0, -5), (0, 5), (-5, 0), (5, 0)]
    for i, (x, z) in enumerate(spots, 1):
        t = bell.bone(f"tentacle_{i}", (x, 13, z))
        L1 = 4 + (i % 3)
        t.cube((x - 0.5, 13 - L1, z - 0.5), (1, L1, 1), TENT, name="tentacle", grad=JRIM, var=0.03)
        e = t.bone(f"tentacle_{i}_end", (x, 13 - L1, z))
        L2 = 3 + (i * 7 % 3)
        e.cube((x - 0.5, 13 - L1 - L2, z - 0.5), (1, L2, 1), TENTL, name="tentacle_end", glow=True, grad=TENT, var=0.03)
    oral = bell.bone("oral_arms", (0, 13, 0))
    oral.cube((-1, 6, -1), (2, 7, 2), (255, 160, 150), name="oral_arm", grad=JRIM, var=0.05,
              paint={f: [(0, 2, 2, 1, TENTL), (0, 5, 2, 1, TENTL)] for f in ("north", "south", "east", "west")})
    return m, "Lantern Jelly", "Paisible · mers · petite méduse ambrée qui éclaire l'eau (à ne pas confondre avec void_jelly)"


# =================================================================== 6. rift_moray
MGREEN = (54, 88, 62); MGREEND = (36, 60, 44); MSPOT = (204, 196, 86); MBELLY = (196, 186, 110); MFIN = (92, 172, 160)


@creature
def rift_moray():
    m = Model("rift_moray")
    body = m.bone("body", (0, 5, 0))
    head = body.bone("head", (0, 5, 0))
    head.cube((-3, 2, -11), (6, 6, 11), MGREEN, name="head", var=0.06, speck=(MSPOT, 0.18),
              paint={"east": [(1, 1, 2, 2, MSPOT, True), (2, 1, 1, 1, DARK)], "west": [(8, 1, 2, 2, MSPOT, True), (8, 1, 1, 1, DARK)],
                     "down": [(0, 0, 6, 11, MBELLY)]})
    head.cube((-2, 3, -13), (4, 4, 2), MGREEN, name="snout", var=0.05, speck=(MSPOT, 0.15),
              paint={"north": [(0, 1, 1, 1, DARK), (3, 1, 1, 1, DARK)]})
    head.cube((-2, 1, -13), (1, 1, 1), WHITE, name="fang")
    head.cube((1, 1, -13), (1, 1, 1), WHITE, name="fang")
    head.cube((0, 8, -7), (0, 2, 7), MFIN, name="head_fin")
    jaw = head.bone("jaw", (0, 2, -2))
    jaw.cube((-2.5, 0, -12), (5, 2, 10), MBELLY, name="jaw", var=0.05, faces={"down": (170, 160, 90)},
             paint={"up": [(0, 0, 5, 10, (150, 60, 70))]})
    for x in (-2.5, 1.5):
        for z in (-12, -9, -6):
            jaw.cube((x, 2, z), (1, 1, 1), WHITE, name="tooth")
    prev = body
    segs = [((-3, 2, 0), (6, 6, 10)), ((-2.5, 2.5, 10), (5, 5, 10)), ((-2.5, 2.5, 20), (5, 5, 10)),
            ((-2, 3, 30), (4, 4, 8)), ((-1.5, 3, 38), (3, 4, 8))]
    for i, (frm, size) in enumerate(segs, 1):
        s = prev.bone(f"segment_{i}", (0, 5, frm[2]))
        s.cube(frm, size, MGREEN, name=f"segment_{i}", var=0.06, speck=(MSPOT, 0.2),
               paint={"down": [(0, 0, size[0], size[2], MBELLY)]})
        s.cube((0, frm[1] + size[1], frm[2]), (0, 2, size[2]), MFIN, name="fin")
        prev = s
    prev.cube((0, 1, 46), (0, 8, 6), MFIN, name="tail_fin", paint={"east": [(0, 0, 6, 1, MGREEND)], "west": [(0, 0, 6, 1, MGREEND)]})
    return m, "Rift Moray", "Paisible sauf près de son trou · fond des mers · mord à moins de 2 blocs, ne poursuit pas"


# =================================================================== 7. reef_angelfish
ANGEL = {  # robe : corps, rayures, nageoires, bord des nageoires, face
    1: dict(base=(40, 188, 200), stripe=(24, 52, 96), fin=(244, 230, 140), edge=(24, 52, 96), face=(250, 214, 80)),
    2: dict(base=(246, 112, 142), stripe=(252, 238, 242), fin=(255, 172, 92), edge=(196, 60, 96), face=(255, 196, 200)),
    3: dict(base=(252, 206, 60), stripe=(48, 106, 220), fin=(96, 176, 255), edge=(26, 30, 60), face=(255, 236, 150)),
}


def angelfish_model(robe):
    c = ANGEL[robe]
    m = Model("reef_angelfish")
    body = m.bone("body", (0, 8, 0))
    st = [(1, 0, 1, 8, c["stripe"]), (4, 0, 1, 8, c["stripe"]), (5, 0, 1, 8, c["stripe"])] if robe == 3 else \
        [(1, 0, 1, 8, c["stripe"]), (3, 0, 2, 8, c["stripe"]), (6, 0, 1, 8, c["stripe"])]
    body.cube((-1, 4, -3), (2, 8, 7), c["base"], var=0.05,
              paint={"east": st, "west": [(6 - x - w + 1, y, w, h, col) for (x, y, w, h, col) in st]})
    body.cube((-1, 5, -5), (2, 6, 2), c["face"], name="head", var=0.04,
              paint={"east": eye(0, 1), "west": eye(0, 1)})
    body.cube((-0.5, 6, -6), (1, 2, 1), c["edge"], name="mouth")
    fins = [(0, 0, 6, 1, c["edge"])]
    body.cube((0, 12, -2), (0, 5, 6), c["fin"], name="dorsal_fin", paint={"east": fins + [(4, 1, 2, 4, c["base"])], "west": fins + [(0, 1, 2, 4, c["base"])]})
    body.cube((0, 0, -2), (0, 4, 6), c["fin"], name="anal_fin", paint={"east": [(0, 3, 6, 1, c["edge"]), (4, 0, 2, 3, c["base"])], "west": [(0, 3, 6, 1, c["edge"]), (0, 0, 2, 3, c["base"])]})
    for side_, x in (("left", 1), ("right", -1)):
        f = body.bone(f"fin_{side_}", (x, 7, -1))
        f.cube((x, 6, -2), (0, 3, 3), c["fin"], name="pectoral", alpha=220)
    tail = body.bone("tail", (0, 8, 4))
    tail.cube((0, 4, 4), (0, 8, 4), c["fin"], name="tail_fin",
              paint={"east": [(3, 0, 1, 8, c["edge"])], "west": [(0, 0, 1, 8, c["edge"])]})
    return m


@creature
def reef_angelfish():
    return angelfish_model(1), "Reef Angelfish", "Paisible · mers · un modèle, trois robes (textures _1, _2, _3), se pêche"


# =================================================================== animations
def K(t, v):
    return (round(t, 4), tuple(round(x, 3) for x in v))


def wave(length, f, n=12):
    """Boucle : n+1 images clés de f(phase en radians) sur [0, length]."""
    return [K(length * i / n, f(2 * math.pi * i / n)) for i in range(n + 1)]


def keys(*pairs):
    return [K(t, v) for t, v in pairs]


def anim(length, loop, tracks):
    return {"length": length, "loop": loop, "tracks": tracks}


S = math.sin
C = math.cos


def grazer_anims():
    idle = anim(3.0, "loop", {
        "body": {"scale": wave(3.0, lambda p: (1 + 0.02 * S(p), 1 - 0.03 * S(p), 1 + 0.01 * S(p)), 8)},
        "gills": {"rot": wave(3.0, lambda p: (4 * S(p), 0, 6 * S(p + 1)), 8), "scale": wave(3.0, lambda p: (1, 1 + 0.06 * S(2 * p), 1), 8)},
        "rhinophore_left": {"rot": wave(3.0, lambda p: (8 * S(p), 0, -6 - 6 * S(2 * p)), 8)},
        "rhinophore_right": {"rot": wave(3.0, lambda p: (8 * S(p + 1.4), 0, 6 + 6 * S(2 * p + 1)), 8)},
        "head": {"rot": wave(3.0, lambda p: (0, 4 * S(p), 0), 8)},
        "tail": {"rot": wave(3.0, lambda p: (0, -4 * S(p), 0), 8)},
    })
    walk = anim(1.5, "loop", {   # reptation : onde de l'avant vers l'arrière
        "body": {"scale": wave(1.5, lambda p: (1 - 0.04 * S(p), 1 + 0.04 * S(p), 1 + 0.08 * S(p)), 12),
                 "pos": wave(1.5, lambda p: (0, 0.3 * max(0, S(p)), 0), 12)},
        "head": {"rot": wave(1.5, lambda p: (-6 * S(p), 3 * S(p / 1), 0), 12), "pos": wave(1.5, lambda p: (0, 0, -1 * S(p)), 12)},
        "tail": {"rot": wave(1.5, lambda p: (5 * S(p - 1.6), -4 * S(p), 0), 12), "pos": wave(1.5, lambda p: (0, 0, 1 * S(p - 1.6)), 12)},
        "skirt_left": {"rot": wave(1.5, lambda p: (0, 0, 14 * S(2 * p)), 12)},
        "skirt_right": {"rot": wave(1.5, lambda p: (0, 0, -14 * S(2 * p + 1)), 12)},
        "gills": {"rot": wave(1.5, lambda p: (6 + 4 * S(p), 0, 0), 12)},
        "rhinophore_left": {"rot": wave(1.5, lambda p: (-14, 0, -8), 2)},
        "rhinophore_right": {"rot": wave(1.5, lambda p: (-14, 0, 8), 2)},
    })
    graze = anim(2.0, "loop", {
        "head": {"rot": wave(2.0, lambda p: (13 + 4 * S(2 * p), 6 * S(p), 0), 12), "pos": wave(2.0, lambda p: (0, 1.2, -0.5), 2)},
        "body": {"rot": wave(2.0, lambda p: (4, 0, 0), 2)},
        "tail": {"rot": wave(2.0, lambda p: (-6, 3 * S(p), 0), 8)},
        "rhinophore_left": {"rot": wave(2.0, lambda p: (-10 + 6 * S(2 * p), 0, -10), 8)},
        "rhinophore_right": {"rot": wave(2.0, lambda p: (-10 + 6 * S(2 * p + 1), 0, 10), 8)},
        "gills": {"rot": wave(2.0, lambda p: (3 * S(p), 0, 4 * S(p)), 8)},
    })
    return {"idle": idle, "walk": walk, "graze": graze}


anims_of("tide_grazer")(grazer_anims)
anims_of("tide_grazer_baby")(grazer_anims)


@anims_of("air_minnow")
def minnow_anims():
    swim = anim(0.6, "loop", {
        "body": {"rot": wave(0.6, lambda p: (0, 10 * S(p), 0), 8)},
        "tail": {"rot": wave(0.6, lambda p: (0, -30 * S(p - 0.9), 0), 8)},
        "fin_left": {"rot": wave(0.6, lambda p: (0, 0, 25 + 20 * S(2 * p)), 8)},
        "fin_right": {"rot": wave(0.6, lambda p: (0, 0, -25 - 20 * S(2 * p)), 8)},
    })
    return {"swim": swim}


@anims_of("coralback_turtle")
def turtle_anims():
    legs = ("leg_front_left", "leg_front_right", "leg_back_left", "leg_back_right")
    ph = {"leg_front_left": 0, "leg_back_right": 0, "leg_front_right": math.pi, "leg_back_left": math.pi}
    walk = anim(2.0, "loop", dict(
        {l: {"rot": wave(2.0, (lambda q: lambda p: (22 * S(p + q), 0, 0))(ph[l]), 12),
             "pos": wave(2.0, (lambda q: lambda p: (0, 1.2 * max(0, C(p + q)), 0))(ph[l]), 12)} for l in legs},
        body={"rot": wave(2.0, lambda p: (0, 0, 2 * S(p)), 12), "pos": wave(2.0, lambda p: (0, 0.4 * abs(S(p)), 0), 12)},
        head={"rot": wave(2.0, lambda p: (3 * S(2 * p), 5 * S(p), 0), 12)},
        flipper_left={"rot": wave(2.0, lambda p: (0, 18 * S(p), 10 + 8 * S(p)), 12)},
        flipper_right={"rot": wave(2.0, lambda p: (0, 18 * S(p), -10 - 8 * S(p)), 12)},
        tail={"rot": wave(2.0, lambda p: (0, -8 * S(p), 0), 12)},
    ))
    swim = anim(2.0, "loop", dict(
        {l: {"rot": wave(2.0, (lambda b: lambda p: (b + 8 * S(p), 0, 0))(-60 if "back" in l else 50), 8),
             "pos": wave(2.0, lambda p: (0, 3, 0), 2)} for l in legs},
        flipper_left={"rot": wave(2.0, lambda p: (0, 30 * S(p), 35 * C(p)), 12)},
        flipper_right={"rot": wave(2.0, lambda p: (0, 30 * S(p), -35 * C(p)), 12)},
        body={"rot": wave(2.0, lambda p: (-3 + 3 * S(p), 0, 0), 12), "pos": wave(2.0, lambda p: (0, 1.5 * S(p - 0.8), 0), 12)},
        head={"rot": wave(2.0, lambda p: (-8 + 4 * S(p), 0, 0), 12)},
        tail={"rot": wave(2.0, lambda p: (0, 10 * S(p), 0), 12)},
    ))
    idle = anim(4.0, "loop", {
        "head": {"rot": wave(4.0, lambda p: (4 * S(p), 10 * S(p / 1 + 0.5) * (0.5 + 0.5 * S(p)), 0), 12)},
        "body": {"scale": wave(4.0, lambda p: (1, 1 + 0.015 * S(2 * p), 1), 8)},
        "tail": {"rot": wave(4.0, lambda p: (0, 6 * S(2 * p), 0), 8)},
    })
    rest = anim(4.0, "loop", dict(   # couchée : plastron au sol, tête posée, nageoires étalées
        {l: {"rot": wave(4.0, lambda p: (0, 0, 0), 2), "pos": wave(4.0, lambda p: (0, 5.5, 0), 2)} for l in legs},
        body={"pos": wave(4.0, lambda p: (0, -6.5 + 0.2 * S(p), 0), 8)},
        head={"rot": wave(4.0, lambda p: (14, 0, 0), 2), "pos": wave(4.0, lambda p: (0, -0.5, 0), 2)},
        flipper_left={"rot": wave(4.0, lambda p: (0, -10, -6), 2)},
        flipper_right={"rot": wave(4.0, lambda p: (0, -10, 6), 2)},
    ))
    IN = {"head": {"pos": (0, -2, 11), "scale": (0.75, 0.75, 0.75)},
          "flipper_left": {"pos": (-9, 0, 2), "scale": (0.4, 1, 0.8)}, "flipper_right": {"pos": (9, 0, 2), "scale": (0.4, 1, 0.8)},
          "tail": {"pos": (0, 0, -4), "scale": (0.6, 0.6, 0.6)},
          "body": {"pos": (0, -6.5, 0)}}
    for l in legs:
        IN[l] = {"pos": (0, 6, 0), "scale": (0.8, 0.4, 0.8)}

    def tween(t0, t1, frm, to, ease=lambda u: u, n=4):
        tr = {}
        for b in set(frm) | set(to):
            for ch in set(frm.get(b, {})) | set(to.get(b, {})):
                z = (1, 1, 1) if ch == "scale" else (0, 0, 0)
                a = frm.get(b, {}).get(ch, z); c = to.get(b, {}).get(ch, z)
                tr.setdefault(b, {})[ch] = [K(t0 + (t1 - t0) * i / n, tuple(a[j] + (c[j] - a[j]) * ease(i / n) for j in range(3)))
                                            for i in range(n + 1)]
        return tr

    hide = anim(0.6, "hold", tween(0, 0.6, {}, IN, lambda u: 1 - (1 - u) ** 2))
    emerge = anim(1.0, "once", G_merge(tween(0, 0.4, IN, {}, lambda u: u * u),
                                       {"head": {"rot": keys((0.4, (0, 0, 0)), (0.6, (0, 14, 0)), (0.8, (0, -14, 0)), (1.0, (0, 0, 0)))}}))
    return {"idle": idle, "walk": walk, "swim": swim, "rest": rest, "hide": hide, "emerge": emerge}


def G_merge(*parts):
    out = {}
    for p in parts:
        for b, ch in p.items():
            for c, ks in ch.items():
                d = dict(out.get(b, {}).get(c, []))
                d.update(dict(ks))
                out.setdefault(b, {})[c] = sorted(d.items())
    return out


@anims_of("mist_seahorse")
def seahorse_anims():
    float_ = anim(3.0, "loop", {
        "body": {"pos": wave(3.0, lambda p: (0, 1.2 * S(p), 0), 12), "rot": wave(3.0, lambda p: (2 * S(p + 1), 0, 0), 8)},
        "tail_1": {"pos": wave(3.0, lambda p: (0, 1.2 * S(p), 0), 12), "rot": wave(3.0, lambda p: (3 * S(p), 0, 0), 8)},
        "tail_2": {"rot": wave(3.0, lambda p: (6 * S(p - 0.6), 0, 0), 8)},
        "tail_3": {"rot": wave(3.0, lambda p: (10 * S(p - 1.2), 0, 0), 8)},
        "tail_4": {"rot": wave(3.0, lambda p: (14 * S(p - 1.8), 0, 0), 8)},
        "dorsal_fin": {"rot": wave(3.0, lambda p: (0, 18 * S(6 * p), 0), 24)},
        "fin_left": {"rot": wave(3.0, lambda p: (0, 22 * S(6 * p), 0), 24)},
        "fin_right": {"rot": wave(3.0, lambda p: (0, -22 * S(6 * p), 0), 24)},
        "head": {"rot": wave(3.0, lambda p: (3 * S(p), 6 * S(p / 1 + 2), 0), 8)},
        "crown": {"scale": wave(3.0, lambda p: (1, 1 + 0.08 * S(2 * p), 1), 8)},
    })
    move = anim(1.2, "loop", {
        "body": {"rot": wave(1.2, lambda p: (-14 + 2 * S(p), 0, 0), 8), "pos": wave(1.2, lambda p: (0, 0.6 * S(p), -1), 8)},
        "tail_1": {"rot": wave(1.2, lambda p: (-8 + 4 * S(p), 0, 0), 8), "pos": wave(1.2, lambda p: (0, 0.6 * S(p), 0), 8)},
        "tail_2": {"rot": wave(1.2, lambda p: (-12 + 6 * S(p - 0.8), 0, 0), 8)},
        "tail_3": {"rot": wave(1.2, lambda p: (-16 + 8 * S(p - 1.6), 0, 0), 8)},
        "tail_4": {"rot": wave(1.2, lambda p: (-18 + 10 * S(p - 2.4), 0, 0), 8)},
        "dorsal_fin": {"rot": wave(1.2, lambda p: (0, 30 * S(5 * p), 0), 20)},
        "fin_left": {"rot": wave(1.2, lambda p: (0, 34 * S(5 * p), 0), 20)},
        "fin_right": {"rot": wave(1.2, lambda p: (0, -34 * S(5 * p), 0), 20)},
        "neck": {"rot": wave(1.2, lambda p: (6, 0, 0), 2)},
        "head": {"rot": wave(1.2, lambda p: (6, 0, 0), 2)},
    })
    cling = anim(3.0, "loop", {   # queue enroulée autour d'un corail (point d'accroche sous le bout de la queue)
        "tail_2": {"rot": wave(3.0, lambda p: (25, 0, 0), 2)},
        "tail_3": {"rot": wave(3.0, lambda p: (40, 0, 0), 2)},
        "tail_4": {"rot": wave(3.0, lambda p: (55, 0, 0), 2)},
        "tail_1": {"rot": wave(3.0, lambda p: (6 + 3 * S(p), 0, 5 * S(p + 0.5)), 8), "pos": wave(3.0, lambda p: (0, -2, 0), 2)},
        "body": {"rot": wave(3.0, lambda p: (8 + 5 * S(p), 0, 6 * S(p + 0.5)), 8), "pos": wave(3.0, lambda p: (0, -2, 0), 2)},
        "neck": {"rot": wave(3.0, lambda p: (-4 + 3 * S(p - 0.5), 0, 0), 8)},
        "dorsal_fin": {"rot": wave(3.0, lambda p: (0, 12 * S(6 * p), 0), 24)},
        "fin_left": {"rot": wave(3.0, lambda p: (0, 14 * S(6 * p), 0), 24)},
        "fin_right": {"rot": wave(3.0, lambda p: (0, -14 * S(6 * p), 0), 24)},
    })
    return {"float": float_, "move": move, "cling": cling}


@anims_of("lantern_jelly")
def jelly_anims():
    L = 2.0

    def contr(p):   # contraction brève puis lente détente
        u = (p / (2 * math.pi)) % 1
        return math.sin(math.pi * u / 0.25) if u < 0.25 else -0.35 * math.sin(math.pi * (u - 0.25) / 0.75)

    tr = {"bell": {"scale": wave(L, lambda p: (1 - 0.14 * contr(p), 1 + 0.10 * contr(p), 1 - 0.14 * contr(p)), 16),
                   "pos": wave(L, lambda p: (0, 1.5 * S(p - 0.6), 0), 16)},
          "oral_arms": {"rot": wave(L, lambda p: (6 * S(p), 0, 6 * S(p + 1)), 8)}}
    spots = [(-4, -4), (4, -4), (-4, 4), (4, 4), (0, -5), (0, 5), (-5, 0), (5, 0)]
    for i, (x, z) in enumerate(spots, 1):
        a = math.atan2(z, x)
        tr[f"tentacle_{i}"] = {"rot": wave(L, (lambda a, i: lambda p: (
            -22 * contr(p - 0.5) * S(a) + 4 * S(p + i), 0, 22 * contr(p - 0.5) * C(a) + 4 * C(p + i)))(a, i), 16)}
        tr[f"tentacle_{i}_end"] = {"rot": wave(L, (lambda a, i: lambda p: (
            -16 * contr(p - 1.1) * S(a) + 6 * S(p + i - 1), 0, 16 * contr(p - 1.1) * C(a) + 6 * C(p + i - 1)))(a, i), 16)}
    return {"pulse": anim(L, "loop", tr)}


@anims_of("rift_moray")
def moray_anims():
    HID = (0, 0, 16)   # caché : tout le corps reculé dans le trou (le trou s'ouvre à l'origine, face au nord)
    emerge = anim(0.8, "hold", {
        "body": {"pos": keys((0, HID), (0.5, (0, 0, -1)), (0.8, (0, 0, 0)))},
        "head": {"rot": keys((0, (0, 0, 0)), (0.5, (-8, 6, 0)), (0.8, (0, 0, 0)))},
        "jaw": {"rot": keys((0, (0, 0, 0)), (0.6, (0, 0, 0)), (0.7, (-14, 0, 0)), (0.8, (-8, 0, 0)))},
    })
    idle = anim(2.4, "loop", {   # bouche qui s'ouvre et se ferme pour respirer, tête qui guette
        "jaw": {"rot": wave(2.4, lambda p: (-10 - 10 * S(p), 0, 0), 12)},
        "head": {"rot": wave(2.4, lambda p: (2 * S(p), 10 * S(p / 1 + 1) * (0.6 + 0.4 * C(p)), 0), 12)},
        "segment_1": {"rot": wave(2.4, lambda p: (0, -5 * S(p + 1), 0), 8)},
        "segment_2": {"rot": wave(2.4, lambda p: (0, 3 * S(p + 0.4), 0), 8)},
    })
    bite = anim(0.5, "once", {
        "body": {"pos": keys((0, (0, 0, 0)), (0.12, (0, 0, 2)), (0.22, (0, 0, -9)), (0.35, (0, 0, -8)), (0.5, (0, 0, 0)))},
        "head": {"rot": keys((0, (0, 0, 0)), (0.12, (-10, 0, 0)), (0.22, (6, 0, 0)), (0.5, (0, 0, 0)))},
        "jaw": {"rot": keys((0, (-10, 0, 0)), (0.12, (-38, 0, 0)), (0.22, (-2, 0, 0)), (0.35, (-4, 0, 0)), (0.5, (-10, 0, 0)))},
    })
    retract = anim(0.5, "hold", {
        "body": {"pos": keys((0, (0, 0, 0)), (0.1, (0, 0, -1)), (0.5, HID))},
        "jaw": {"rot": keys((0, (-10, 0, 0)), (0.2, (0, 0, 0)))},
    })
    swim = anim(1.6, "loop", dict(
        {"head": {"rot": wave(1.6, lambda p: (0, 12 * S(p), 0), 12)},
         "jaw": {"rot": wave(1.6, lambda p: (-6 - 4 * S(2 * p), 0, 0), 8)}},
        **{f"segment_{i}": {"rot": wave(1.6, (lambda i: lambda p: (0, -(14 + 4 * i) * S(p - 0.9 * i), 0))(i), 12)} for i in range(1, 6)}))
    return {"emerge": emerge, "idle": idle, "bite": bite, "retract": retract, "swim": swim}


@anims_of("reef_angelfish")
def angelfish_anims():
    swim = anim(1.0, "loop", {
        "body": {"rot": wave(1.0, lambda p: (0, 6 * S(p), 0), 8), "pos": wave(1.0, lambda p: (0, 0.4 * S(p), 0), 8)},
        "tail": {"rot": wave(1.0, lambda p: (0, -24 * S(p - 1), 0), 8)},
        "fin_left": {"rot": wave(1.0, lambda p: (0, 30 + 25 * S(2 * p), 0), 8)},
        "fin_right": {"rot": wave(1.0, lambda p: (0, -30 - 25 * S(2 * p), 0), 8)},
    })
    flop = anim(0.8, "loop", {   # hors de l'eau : couché sur le flanc, se cambre et saute
        "body": {"rot": wave(0.8, lambda p: (0, 25 * S(p), 90), 8), "pos": wave(0.8, lambda p: (0, -7 + 3 * max(0, S(p)), 0), 8)},
        "tail": {"rot": wave(0.8, lambda p: (0, -40 * S(p - 0.6), 0), 8)},
        "fin_left": {"rot": wave(0.8, lambda p: (0, 40 * S(2 * p), 0), 8)},
        "fin_right": {"rot": wave(0.8, lambda p: (0, -40 * S(2 * p), 0), 8)},
    })
    return {"swim": swim, "flop": flop}


# =================================================================== écriture
ANGEL_ROBES = (1, 2, 3)


def build(name, folder):
    m, title, sub = R[name]()
    m.save(folder)
    path = f"{folder}/{m.name}.bbmodel"
    G.inject(path, m.name, A[name]())
    if name == "reef_angelfish":   # deux robes de plus, même UV
        for r in ANGEL_ROBES[1:]:
            a = angelfish_model(r)
            a.paint()
            assert (a.tw, a.th) == (m.tw, m.th)
            a.tex.save(f"{folder}/textures/reef_angelfish_{r}.png")
        os.replace(f"{folder}/textures/reef_angelfish.png", f"{folder}/textures/reef_angelfish_1.png")
        with open(path, encoding="utf-8") as f:
            d = json.load(f)
        d["textures"][0]["name"] = "reef_angelfish_1.png"
        d["textures"][0]["relative_path"] = "textures/reef_angelfish_1.png"
        with open(path, "w", encoding="utf-8") as f:
            json.dump(d, f, ensure_ascii=False, indent=1)
    print(name, len(m.cubes), "cubes", len(m.bones), "os", f"{m.tw}x{m.th}", "glow" if m.has_glow else "", list(A[name]()))
    return m, title, sub


if __name__ == "__main__":
    args = sys.argv[1:]
    folder = args.pop(0) if args and ("/" in args[0] or args[0].startswith(".")) else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
    for n in (args or list(R)):
        build(n, folder)
