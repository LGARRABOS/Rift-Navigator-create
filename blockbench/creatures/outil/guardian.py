"""Gardien sylvestre v2 (boss du donjon de la forêt pétrifiée) et racine pétrifiée, avec leurs animations.

Demande de Luc (24 décembre 2026, via le fil des donjons) : environ 9 blocs de haut couronne comprise, cœur qui se
découvre (os de l'écorce séparé), animations dans le .bbmodel.

    python3 guardian.py [dossier]      (par défaut ../ : blockbench/creatures/)

Écrit sylvan_guardian.bbmodel, petrified_root_spike.bbmodel, textures/*.png (+ _glow), *.animations.json
(les mêmes images clés sous une forme simple), renders/ et planche_gardien_v2.png.

Conventions des animations : celles de Blockbench (comme GeckoLib et l'export Java de Blockbench) :
rotation en degrés, X positif = l'os bascule vers l'avant / le bas, Y positif = tourne vers la gauche de la créature,
Z positif = penche vers la droite de la créature ; position en pixels, Y vers le haut. En interne, ce fichier écrit les
poses en convention mathématique (main droite) et les convertit à l'export (X et Y de rotation, X de position inversés).
"""
import json, math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw
import bbent
from bbent import Model, uid, render, sheet

DARK = (18, 14, 26)
ST = (112, 106, 118); STD = (80, 74, 88); STL = (138, 132, 146); BARK = (96, 86, 98)
MOSS = (70, 130, 80); MOSSL = (104, 160, 104); LICHEN = (170, 190, 160)
CYAN = (130, 230, 255); CYANL = (215, 248, 255); LEAF = (196, 236, 240); LEAFD = (150, 205, 215)


# --------------------------------------------------------------------------- peinture
class Painter:
    """Décors peints d'une face (rectangles de bbent) : grain d'écorce, fissures, mousse, lichen, veines."""

    def __init__(self, seed):
        self.r = random.Random(seed)

    def grain(self, w, h, n=None, col=STD):
        out = []
        for _ in range(n if n is not None else max(1, w // 3)):
            x = self.r.randrange(w)
            y = self.r.randrange(max(1, h // 2))
            out.append((x, y, 1, self.r.randrange(max(2, h // 3), h + 1), col))
        return out

    def cracks(self, w, h, n, col=(52, 46, 60)):
        out = []
        for _ in range(n):
            x, y = self.r.randrange(w), self.r.randrange(h)
            for _k in range(self.r.randrange(3, 8)):
                out.append((x, y, 1, 1, col))
                x += self.r.choice([-1, 0, 1]); y += self.r.choice([0, 1, 1])
        return out

    def moss(self, w, h, n, top=False):
        out = []
        for _ in range(n):
            mw, mh = self.r.randrange(2, 6), self.r.randrange(1, 3)
            y = 0 if top and self.r.random() < 0.6 else self.r.randrange(max(1, h - mh))
            out.append((self.r.randrange(max(1, w - mw)), y, mw, mh, self.r.choice([MOSS, MOSS, MOSSL])))
        return out

    def lichen(self, w, h, n):
        return [(self.r.randrange(w), self.r.randrange(h), 1, 1, LICHEN) for _ in range(n)]

    def veins(self, w, h, n):
        out = []
        for _ in range(n):
            x, y = self.r.randrange(w), self.r.randrange(h)
            for _k in range(self.r.randrange(4, 9)):
                out.append((x, y, 1, 1, CYAN, True))
                x += self.r.choice([-1, 0, 1]); y += 1
                if not (0 <= x < w and 0 <= y < h):
                    break
        return out

    def bark(self, w, h, veins=0, moss=0, cracks=None, top_moss=False):
        return (self.grain(w, h) + self.cracks(w, h, cracks if cracks is not None else max(1, w * h // 120))
                + self.moss(w, h, moss, top_moss) + self.lichen(w, h, max(1, w * h // 90)) + self.veins(w, h, veins))


def faces_paint(p, size, veins=(0, 0, 0), moss=(2, 1, 4), top_moss=True):
    """Peinture des 5 faces visibles d'un cube : veins/moss = (avant, côtés, dessus)."""
    w, h, d = size
    return {"north": p.bark(w, h, veins[0], moss[0]), "south": p.bark(w, h, 0, moss[0]),
            "east": p.bark(d, h, veins[1], moss[1]), "west": p.bark(d, h, veins[1], moss[1]),
            "up": p.moss(w, d, moss[2] * 2, False) + p.lichen(w, d, 4) if top_moss else p.bark(w, d)}


# --------------------------------------------------------------------------- gardien
# têtes sans visage (retour de Luc du 24 décembre 2026 : les yeux faisaient trop humain)
FACES = {
    "slit": {"title": "A · Fente", "light": [(-7, 87, 14, 2)], "core": [(-2, 87.5, 4, 1)]},
    "cracks": {"title": "B · Fissures de cristal",
               "light": [(0, 84, 1, 12), (1, 90, 5, 1), (-5, 86, 4, 1), (5, 88, 1, 2), (-6, 84, 1, 2), (-3, 92, 3, 1)],
               "core": [(-0.5, 89, 2, 2)]},
    "knot": {"title": "C · Nœud creux", "light": [(-4, 84, 8, 8)], "core": [(-1.5, 86.5, 3, 3)],
             "rim": [((-5, 92, -16), (10, 2, 2)), ((-5, 82, -16), (10, 2, 2)), ((4, 84, -16), (1, 8, 2)), ((-5, 84, -16), (1, 8, 2))]},
}


def guardian(style="cracks"):
    m = Model("sylvan_guardian")
    p = Painter(21)
    root = m.bone("root", (0, 0, 0))
    body = root.bone("body", (0, 38, 0))
    body.cube((-16, 36, -11), (32, 6, 22), STD, name="waist", var=0.06, speck=(MOSS, 0.12),
              paint=faces_paint(p, (32, 6, 22), moss=(2, 1, 0)))
    body.cube((-22, 42, -13), (44, 30, 26), ST, name="torso", var=0.06, speck=(STD, 0.22),
              paint=faces_paint(p, (44, 30, 26), veins=(5, 2, 0), moss=(5, 3, 0)))
    body.cube((-24, 72, -14), (48, 8, 28), STL, name="mantle", var=0.06, speck=(STD, 0.1),
              paint={**faces_paint(p, (48, 8, 28), moss=(4, 2, 10)), "north": p.bark(48, 8, 0, 3) + p.moss(48, 8, 6, True)})
    # cadre d'écorce autour du cœur
    for name, f, s in (("heart_rim_top", (-9, 70, -17), (18, 3, 4)), ("heart_rim_bottom", (-9, 51, -17), (18, 3, 4)),
                       ("heart_rim_left", (7, 54, -17), (2, 16, 4)), ("heart_rim_right", (-9, 54, -17), (2, 16, 4))):
        body.cube(f, s, BARK, name=name, var=0.06, speck=(STD, 0.1), paint={"north": p.cracks(s[0], s[1], 1)})
    heart = body.bone("heart", (0, 62, -14))
    heart.cube((-5, 56, -16), (10, 12, 3), CYAN, name="heart", glow=True, grad=CYANL, var=0.05,
               paint={"north": [(2, 2, 2, 2, (255, 255, 255), True), (6, 7, 2, 3, CYANL, True)]})
    heart.cube((-2, 59, -17), (4, 6, 1), CYANL, name="heart_core", glow=True)
    cover = body.bone("heart_bark", (0, 62, -18))
    for side, s in (("left", 1), ("right", -1)):
        door = cover.bone("heart_bark_" + side, (7 * s, 62, -18))
        x0 = 0 if s > 0 else -7
        door.cube((x0, 54, -19), (7, 16, 2), BARK, name="bark_plate", var=0.12, speck=(STD, 0.1),
                  paint={"north": p.grain(7, 16, 3) + p.cracks(7, 16, 2) + p.moss(7, 16, 2) +
                         ([(6 if s > 0 else 0, 0, 1, 16, (56, 50, 64))])})
    # tête
    head = body.bone("head", (0, 80, -2))
    lights = FACES[style]["light"]
    face = [(10 - (x + w), 98 - (y + h), w, h, (20, 16, 28)) for (x, y, w, h) in lights]
    head.cube((-10, 80, -14), (20, 18, 18), ST, name="head", var=0.06, speck=(STD, 0.1),
              paint={"north": p.grain(20, 18, 6) + p.cracks(20, 18, 2) + p.moss(20, 18, 2) + face,
                     "east": p.bark(18, 18, 1, 2), "west": p.bark(18, 18, 1, 2), "south": p.bark(20, 18, 0, 3),
                     "up": p.moss(20, 18, 10) + p.lichen(20, 18, 6)})
    for i, (f, sz) in enumerate(FACES[style].get("rim", [])):
        head.cube(f, sz, BARK, name=f"face_rim_{i + 1}", var=0.1, paint={"north": p.moss(sz[0], sz[1], 1)})
    # lumière de la tête : éteinte (échelle 0) pendant le sommeil, allumée au réveil
    light = head.bone("head_light", (0, 88, -13))
    for (x, y, w, h) in lights:
        light.cube((x, y, -14.4), (w, h, 0.4), CYAN, name="light", glow=True, grad=CYANL)
    for (x, y, w, h) in FACES[style].get("core", []):
        light.cube((x, y, -14.6), (w, h, 0.4), CYANL, name="light_core", glow=True)
    head.cube((-11, 93, -15), (22, 3, 3), STD, name="brow", var=0.06, paint={"north": p.moss(22, 3, 3, True)})
    head.cube((-8, 77, -16), (16, 5, 5), BARK, name="beard", var=0.12, speck=(MOSS, 0.35),
              paint={"north": p.moss(16, 5, 5) + p.grain(16, 5, 4)})
    crown = head.bone("crown", (0, 98, -5))
    for k, (ang, tilt, L) in enumerate([(-48, 0, 36), (-20, 0, 42), (14, 0, 46), (44, 0, 36), (0, -32, 30)]):
        rot = (tilt, 0, 0) if k == 4 else (0, 0, ang)
        br = crown.bone(f"branch_{k + 1}", (0, 98, -5), rot)
        br.cube((-1.5, 98, -6.5), (3, L, 3), CYAN, name="branch", glow=True, grad=CYANL,
                paint={"north": [(1, j, 1, 1, (90, 190, 220), True) for j in range(2, L, 5)]})
        tw = br.bone(f"branch_{k + 1}_twig", (0, 98 + L * 0.55, -5), (0, 0, 45 if ang <= 0 else -45))
        tw.cube((-1, 98 + L * 0.55, -6), (2, 12, 2), CYAN, name="twig", glow=True)
        tw.cube((-4, 98 + L * 0.55 + 11, -8), (8, 4, 6), LEAF, name="foliage", var=0.08, speck=(LEAFD, 0.3))
        br.cube((-5, 98 + L - 2, -9), (10, 4, 8), LEAF, name="foliage", var=0.08, speck=(LEAFD, 0.3))
        br.cube((-3, 98 + L + 2, -7), (6, 2, 4), LEAF, name="foliage_top", var=0.08, speck=(LEAFD, 0.3))
    # bras (gauche = +X)
    for side, s in (("left", 1), ("right", -1)):
        def X(a, w):   # x d'un cube décrit pour le bras gauche, miroir pour le droit
            return a if s > 0 else -(a + w)
        arm = body.bone("arm_" + side, (30 * s, 74, 0), (0, 0, 6 * s))
        arm.cube((X(21, 18), 66, -11), (18, 12, 22), STL, name="shoulder", var=0.06, speck=(STD, 0.1),
                 paint={**faces_paint(p, (18, 12, 22), moss=(2, 2, 6)), "up": p.moss(18, 22, 10) + p.lichen(18, 22, 5)})
        arm.cube((X(24, 13), 46, -8), (13, 22, 16), ST, name="upper_arm", var=0.06, speck=(STD, 0.1),
                 paint=faces_paint(p, (13, 22, 16), veins=(2, 1, 0), moss=(1, 1, 0)))
        fore = arm.bone("forearm_" + side, (30.5 * s, 48, 0))
        fore.cube((X(22, 17), 22, -9), (17, 26, 18), STD, name="forearm", var=0.06, speck=(ST, 0.1),
                  paint=faces_paint(p, (17, 26, 18), veins=(2, 1, 0), moss=(1, 1, 0)))
        fist = fore.bone("fist_" + side, (30.5 * s, 22, 0))
        fist.cube((X(21, 19), 9, -10), (19, 13, 20), ST, name="fist", var=0.06, speck=(STD, 0.1),
                  paint=faces_paint(p, (19, 13, 20), veins=(1, 1, 0), moss=(1, 1, 0)))
        for c in range(4):
            fist.cube((X(22 + c * 4.5, 3), 3, -11), (3, 7, 4), (70, 64, 78), name="claw",
                      paint={"north": [(0, 6, 3, 1, CYAN, True)], "south": [(0, 6, 3, 1, CYAN, True)]})
    # jambes
    for side, s in (("left", 1), ("right", -1)):
        def X(a, w):
            return a if s > 0 else -(a + w)
        leg = root.bone("leg_" + side, (10.5 * s, 38, 0))
        leg.cube((X(3, 15), 20, -8), (15, 20, 16), ST, name="thigh", var=0.06, speck=(STD, 0.1),
                 paint=faces_paint(p, (15, 20, 16), veins=(1, 0, 0), moss=(2, 1, 0)))
        shin = leg.bone("shin_" + side, (10.5 * s, 21, 0))
        shin.cube((X(2, 17), 6, -9), (17, 16, 18), STD, name="shin", var=0.06, speck=(ST, 0.1),
                  paint=faces_paint(p, (17, 16, 18), moss=(2, 1, 0)))
        shin.cube((X(1, 19), 0, -12), (19, 6, 22), BARK, name="foot", var=0.06, speck=(MOSS, 0.18),
                  paint=faces_paint(p, (19, 6, 22), moss=(2, 1, 6)))
        for k, ang in enumerate((-35, 10, 55)):
            rt = shin.bone(f"root_{side}_{k + 1}", (10.5 * s, 1, -2), (0, ang * s, 0))
            rt.cube((10.5 * s - 2, 0, -22), (4, 4, 12), STD, name="root", var=0.06, paint={"up": p.moss(4, 12, 2)})
            rt.cube((10.5 * s - 1.5, 0, -28), (3, 3, 6), (70, 64, 78), name="root_tip")
    deb = root.bone("debris", (0, 60, 0))
    for (x, y, z, sz) in [(-46, 44, -8, 6), (42, 82, 6, 5), (-40, 96, 12, 5), (46, 34, -14, 6), (-30, 14, 22, 4), (34, 112, -6, 4)]:
        deb.cube((x, y, z), (sz, 3, sz), STD, name="floating_rock", var=0.12, paint={"up": [(1, 1, sz - 2, sz - 2, MOSS)]})
    return m


def root_spike():
    m = Model("petrified_root_spike")
    p = Painter(77)
    base = m.bone("base", (0, 0, 0))
    base.cube((-9, 0, -9), (18, 3, 18), STD, name="mound", var=0.12, speck=(MOSS, 0.15),
              paint={"up": p.cracks(18, 18, 6) + p.moss(18, 18, 6)})
    for (x, z, a) in ((-12, -3, 0), (8, -11, 1), (5, 9, 2)):
        base.cube((x, 0, z), (5, 2, 4), ST, name="rubble", var=0.12)
    spike = m.bone("spike", (0, 0, 0))
    spike.cube((-5, 0, -5), (10, 12, 10), ST, name="trunk", var=0.06, speck=(STD, 0.1),
               paint=faces_paint(p, (10, 12, 10), veins=(1, 1, 0), moss=(1, 1, 2)))
    mid = spike.bone("spike_mid", (0, 12, 0), (6, 0, -4))
    mid.cube((-4, 12, -4), (8, 10, 8), STD, name="middle", var=0.06, speck=(ST, 0.1),
             paint=faces_paint(p, (8, 10, 8), veins=(1, 1, 0), moss=(1, 0, 0)))
    tip = mid.bone("spike_tip", (0, 22, 0), (8, 0, 6))
    tip.cube((-3, 22, -3), (6, 6, 6), ST, name="upper", var=0.06, speck=(STD, 0.1))
    tip.cube((-1.5, 28, -1.5), (3, 5, 3), (70, 64, 78), name="point")
    tip.cube((-0.5, 31, -0.5), (1, 2, 1), CYAN, name="glow_tip", glow=True)
    for k, (y, ang) in enumerate(((5, 0), (9, 120), (16, 240))):
        th = (spike if y < 12 else mid).bone(f"thorn_{k + 1}", (0, y, 0), (0, ang, 0))
        th.cube((4, y, -1), (5, 2, 2), (70, 64, 78), name="thorn", paint={"east": [(0, 0, 2, 2, CYAN, True)]})
    return m


# --------------------------------------------------------------------------- animations
def K(t, x=0, y=0, z=0):
    return (t, (x, y, z))


def idle_pose():
    return {}


def anim_defs():
    """Animations du gardien, en convention mathématique (voir l'en-tête). Os : root, body, head, crown, branch_N,
    heart, heart_bark (enfants heart_bark_left/right), arm_*, forearm_*, fist_*, leg_*, shin_*, debris."""
    A = {}
    # ---- idle : respiration lente, branches qui ondulent
    A["idle"] = dict(length=4.0, loop="loop", tracks={
        "body": {"pos": [K(0), K(2, 0, -0.8, 0), K(4)], "rot": [K(0), K(2, -1.5, 0, 0), K(4)]},
        "head": {"rot": [K(0), K(1.5, -2, 3, 0), K(3, 1, -3, 0), K(4)]},
        "arm_left": {"rot": [K(0), K(2, 2, 0, 2), K(4)]},
        "arm_right": {"rot": [K(0), K(2, 2, 0, -2), K(4)]},
        "crown": {"rot": [K(0), K(2, 0, 0, 2), K(4)]},
        "debris": {"pos": [K(0), K(2, 0, 2, 0), K(4)], "rot": [K(0), K(4, 0, -90, 0)]},
    })
    # ---- walk : pas lourds
    A["walk"] = dict(length=2.0, loop="loop", tracks={
        "leg_left": {"rot": [K(0, 22), K(1, -22), K(2, 22)]},
        "leg_right": {"rot": [K(0, -22), K(1, 22), K(2, -22)]},
        "shin_left": {"rot": [K(0, -5), K(0.5, -30), K(1, -5), K(2, -5)]},
        "shin_right": {"rot": [K(0, -5), K(1, -5), K(1.5, -30), K(2, -5)]},
        "arm_left": {"rot": [K(0, -16), K(1, 16), K(2, -16)]},
        "arm_right": {"rot": [K(0, 16), K(1, -16), K(2, 16)]},
        "body": {"pos": [K(0), K(0.5, 0, -2, 0), K(1), K(1.5, 0, -2, 0), K(2)],
                 "rot": [K(0, 0, 4, 2), K(1, 0, -4, -2), K(2, 0, 4, 2)]},
        "head": {"rot": [K(0, 0, -3, 0), K(1, 0, 3, 0), K(2, 0, -3, 0)]},
        "crown": {"rot": [K(0, 0, 0, -3), K(1, 0, 0, 3), K(2, 0, 0, -3)]},
    })
    SIT = {"body": {"pos": (0, -17, 0), "rot": (-12, 0, 0)}, "head": {"rot": (-22, 0, 0)},
           "leg_left": {"pos": (0, -17, 0), "rot": (78, -8, 0)}, "leg_right": {"pos": (0, -17, 0), "rot": (78, 8, 0)},
           "shin_left": {"rot": (-78, 0, 0)}, "shin_right": {"rot": (-78, 0, 0)},
           "arm_left": {"rot": (38, 0, 4)}, "arm_right": {"rot": (38, 0, -4)},
           "forearm_left": {"rot": (-10, 0, 0)}, "forearm_right": {"rot": (-10, 0, 0)},
           "crown": {"rot": (-8, 0, 0)}, "debris": {"pos": (0, -30, 0)}}

    def hold(pose, t0, t1, extra=None):
        tr = {}
        for b, ch in pose.items():
            tr[b] = {c: [(t0, v), (t1, v)] for c, v in ch.items()}
        for b, ch in (extra or {}).items():
            tr.setdefault(b, {}).update(ch)
        return tr
    # ---- sleep : assis avant le combat
    A["sleep"] = dict(length=6.0, loop="loop", tracks=hold(SIT, 0, 6, {
        "head_light": {"scale": [K(0, 0, 0, 0), K(6, 0, 0, 0)]},
        "body": {"pos": [K(0, 0, -17, 0), K(3, 0, -17.8, 0), K(6, 0, -17, 0)], "rot": [K(0, -12), K(3, -14), K(6, -12)]},
        "head": {"rot": [K(0, -22), K(3, -25, 0, 2), K(6, -22)]}}))

    def blend(t, pose, scale=1.0):
        return {b: {c: [(t, tuple(v * scale for v in val))] for c, val in ch.items()} for b, ch in pose.items()}

    def merge(*parts):
        out = {}
        for part in parts:
            for b, ch in part.items():
                for c, ks in ch.items():
                    out.setdefault(b, {}).setdefault(c, []).extend(ks)
        for b in out:
            for c in out[b]:
                out[b][c].sort(key=lambda k: k[0])
        return out
    ZERO = {b: {c: (0, 0, 0) for c in ch} for b, ch in SIT.items()}
    # ---- wake : se lève (3 s)
    A["wake"] = dict(length=3.0, loop="once", tracks=merge(
        blend(0, SIT), blend(0.4, SIT), blend(1.4, SIT, 0.5), blend(2.2, ZERO), blend(3.0, ZERO),
        {"head_light": {"scale": [K(0, 0, 0, 0), K(1.1, 0, 0, 0), K(1.35, 1, 1, 1), K(1.5, 0.3, 0.3, 0.3), K(1.65, 1, 1, 1), K(3.0, 1, 1, 1)]},
         "head": {"rot": [K(1.4, -6), K(2.2, 18), K(2.6, 18), K(3.0)]},
         "arm_left": {"rot": [K(2.2, 0, 0, 0), K(2.5, 10, 0, 30), K(3.0, 0, 0, 0)]},
         "arm_right": {"rot": [K(2.2, 0, 0, 0), K(2.5, 10, 0, -30), K(3.0, 0, 0, 0)]},
         "crown": {"rot": [K(2.2), K(2.4, 0, 0, 6), K(2.6, 0, 0, -6), K(3.0)]}}))
    # ---- slam : deux poings au sol, contact à 1,1 s, 2 s
    A["slam"] = dict(length=2.0, loop="once", tracks={
        "arm_left": {"rot": [K(0), K(0.85, 170, 0, -10), K(1.0, 90, 0, -4), K(1.1, 62, 0, 0), K(1.5, 62, 0, 0), K(2.0)]},
        "arm_right": {"rot": [K(0), K(0.85, 170, 0, 10), K(1.0, 90, 0, 4), K(1.1, 62, 0, 0), K(1.5, 62, 0, 0), K(2.0)]},
        "forearm_left": {"rot": [K(0), K(0.85, 20), K(1.1, 0), K(2.0)]},
        "forearm_right": {"rot": [K(0), K(0.85, 20), K(1.1, 0), K(2.0)]},
        "body": {"rot": [K(0), K(0.85, 12), K(1.1, -30), K(1.5, -30), K(2.0)],
                 "pos": [K(0), K(0.85, 0, 2, 0), K(1.1, 0, -8, -4), K(1.5, 0, -8, -4), K(2.0)]},
        "head": {"rot": [K(0), K(0.85, 15), K(1.1, 10), K(2.0)]},
        "leg_left": {"rot": [K(0), K(1.1, 25), K(1.5, 25), K(2.0)], "pos": [K(0), K(1.1, 0, -6, 0), K(1.5, 0, -6, 0), K(2.0)]},
        "leg_right": {"rot": [K(0), K(1.1, 25), K(1.5, 25), K(2.0)], "pos": [K(0), K(1.1, 0, -6, 0), K(1.5, 0, -6, 0), K(2.0)]},
        "shin_left": {"rot": [K(0), K(1.1, -35), K(1.5, -35), K(2.0)]},
        "shin_right": {"rot": [K(0), K(1.1, -35), K(1.5, -35), K(2.0)]},
        "crown": {"rot": [K(1.05), K(1.15, -10, 0, 0), K(1.3, 5, 0, 0), K(1.5)]},
        "debris": {"pos": [K(1.05), K(1.2, 0, 8, 0), K(2.0)]},
    })
    # ---- sweep : balayage du bras droit, devant le corps à 1 s, 1,8 s
    A["sweep"] = dict(length=1.8, loop="once", tracks={
        "arm_right": {"rot": [K(0), K(0.75, 20, 40, -75), K(1.0, 70, -20, -80), K(1.25, 60, -90, -60), K(1.8)]},
        "forearm_right": {"rot": [K(0), K(0.75, 15), K(1.0, 0), K(1.8)]},
        "body": {"rot": [K(0), K(0.75, 0, -28, 0), K(1.0, -8, 10, 0), K(1.25, -6, 34, 0), K(1.8)]},
        "arm_left": {"rot": [K(0), K(0.75, -10, 0, 15), K(1.25, 10, 0, 5), K(1.8)]},
        "head": {"rot": [K(0), K(0.75, 0, 18, 0), K(1.25, 0, -12, 0), K(1.8)]},
        "leg_left": {"rot": [K(0), K(0.75, -12), K(1.25, 10), K(1.8)]},
        "leg_right": {"rot": [K(0), K(0.75, 12), K(1.25, -10), K(1.8)]},
    })
    # ---- roots : mains plantées dans le sol à 0,5 s, 2,5 s
    A["roots"] = dict(length=2.5, loop="once", tracks={
        "body": {"rot": [K(0), K(0.4, -34), K(2.0, -34), K(2.5)], "pos": [K(0), K(0.4, 0, -12, -2), K(2.0, 0, -12, -2), K(2.5)]},
        "arm_left": {"rot": [K(0), K(0.4, 58, 0, -4), K(0.5, 64, 0, -4), K(2.0, 64, 0, -4), K(2.5)]},
        "arm_right": {"rot": [K(0), K(0.4, 58, 0, 4), K(0.5, 64, 0, 4), K(2.0, 64, 0, 4), K(2.5)]},
        "forearm_left": {"pos": [K(0), K(0.5, 0, -6, 0), K(2.0, 0, -6, 0), K(2.5)]},
        "forearm_right": {"pos": [K(0), K(0.5, 0, -6, 0), K(2.0, 0, -6, 0), K(2.5)]},
        "head": {"rot": [K(0), K(0.4, 20), K(2.0, 20), K(2.5)]},
        "leg_left": {"rot": [K(0), K(0.4, 30), K(2.0, 30), K(2.5)], "pos": [K(0), K(0.4, 0, -8, 0), K(2.0, 0, -8, 0), K(2.5)]},
        "leg_right": {"rot": [K(0), K(0.4, 30), K(2.0, 30), K(2.5)], "pos": [K(0), K(0.4, 0, -8, 0), K(2.0, 0, -8, 0), K(2.5)]},
        "shin_left": {"rot": [K(0), K(0.4, -45), K(2.0, -45), K(2.5)]},
        "shin_right": {"rot": [K(0), K(0.4, -45), K(2.0, -45), K(2.5)]},
        "crown": {"rot": [K(0.5), K(0.6, 0, 0, 5), K(0.7, 0, 0, -5), K(0.8, 0, 0, 3), K(0.9)]},
        "debris": {"pos": [K(0.5), K(0.6, 0, 5, 0), K(1.0)]},
    })
    KNEEL = {"body": {"pos": (0, -18, -2), "rot": (-16, 0, 0)}, "head": {"rot": (-24, 0, 0)},
             "leg_left": {"pos": (0, -18, 0), "rot": (8, 0, 0)}, "leg_right": {"pos": (0, -18, 0), "rot": (8, 0, 0)},
             "shin_left": {"rot": (-92, 0, 0)}, "shin_right": {"rot": (-92, 0, 0)},
             "arm_left": {"rot": (22, 0, 8)}, "arm_right": {"rot": (22, 0, -8)},
             "forearm_left": {"rot": (-14, 0, 0)}, "forearm_right": {"rot": (-14, 0, 0)},
             "heart_bark_left": {"rot": (0, -105, 0)}, "heart_bark_right": {"rot": (0, 105, 0)},
             "crown": {"rot": (-14, 0, 0)}, "branch_1": {"rot": (0, 0, -10)}, "branch_4": {"rot": (0, 0, 10)},
             "debris": {"pos": (0, -36, 0)}}
    # ---- exhausted : à genoux, cœur ouvert (boucle)
    A["exhausted"] = dict(length=5.0, loop="loop", tracks=hold(KNEEL, 0, 5, {
        "body": {"pos": [K(0, 0, -18, -2), K(2.5, 0, -19.5, -2), K(5, 0, -18, -2)], "rot": [K(0, -16), K(2.5, -19), K(5, -16)]},
        "heart": {"scale": [K(0, 1, 1, 1), K(0.4, 1.18, 1.18, 1.18), K(0.8, 1, 1, 1), K(1.25, 1, 1, 1), K(1.65, 1.18, 1.18, 1.18),
                            K(2.05, 1, 1, 1), K(2.5, 1, 1, 1), K(2.9, 1.18, 1.18, 1.18), K(3.3, 1, 1, 1), K(3.75, 1, 1, 1),
                            K(4.15, 1.18, 1.18, 1.18), K(4.55, 1, 1, 1), K(5, 1, 1, 1)]},
        "head": {"rot": [K(0, -24), K(2.5, -28, 4, 0), K(5, -24)]}}))
    # ---- roar (2 s)
    A["roar"] = dict(length=2.0, loop="once", tracks={
        "head": {"rot": [K(0), K(0.4, 32), K(1.5, 32, 4, 0), K(2.0)]},
        "body": {"rot": [K(0), K(0.4, 10), K(1.5, 10), K(2.0)]},
        "arm_left": {"rot": [K(0), K(0.4, 25, 0, 55), K(1.5, 25, 0, 58), K(2.0)]},
        "arm_right": {"rot": [K(0), K(0.4, 25, 0, -55), K(1.5, 25, 0, -58), K(2.0)]},
        "forearm_left": {"rot": [K(0), K(0.4, 35), K(1.5, 35), K(2.0)]},
        "forearm_right": {"rot": [K(0), K(0.4, 35), K(1.5, 35), K(2.0)]},
        "crown": {"rot": [K(0.4)] + [K(0.5 + i * 0.1, 0, 0, 5 if i % 2 else -5) for i in range(10)] + [K(1.6)]},
        "debris": {"pos": [K(0), K(0.5, 0, 10, 0), K(1.5, 0, 10, 0), K(2.0)]},
    })
    # ---- charge : course tête baissée (boucle)
    A["charge"] = dict(length=1.0, loop="loop", tracks={
        "body": {"rot": [K(0, -28, 0, 0), K(1, -28, 0, 0)], "pos": [K(0, 0, -3, -4), K(0.25, 0, -6, -4), K(0.5, 0, -3, -4),
                                                                   K(0.75, 0, -6, -4), K(1, 0, -3, -4)]},
        "head": {"rot": [K(0, -10), K(1, -10)]},
        "leg_left": {"rot": [K(0, 38), K(0.5, -30), K(1, 38)]},
        "leg_right": {"rot": [K(0, -30), K(0.5, 38), K(1, -30)]},
        "shin_left": {"rot": [K(0, -10), K(0.25, -50), K(0.5, -10), K(1, -10)]},
        "shin_right": {"rot": [K(0, -10), K(0.5, -10), K(0.75, -50), K(1, -10)]},
        "arm_left": {"rot": [K(0, -35, 0, 10), K(0.5, 10, 0, 10), K(1, -35, 0, 10)]},
        "arm_right": {"rot": [K(0, 10, 0, -10), K(0.5, -35, 0, -10), K(1, 10, 0, -10)]},
        "heart_bark_left": {"rot": [K(0, 0, -105, 0), K(1, 0, -105, 0)]},
        "heart_bark_right": {"rot": [K(0, 0, 105, 0), K(1, 0, 105, 0)]},
    })
    # ---- stunned : sonné après un pilier, écorce du cœur écartée (boucle 3 s)
    A["stunned"] = dict(length=3.0, loop="loop", tracks={
        "body": {"rot": [K(0, -8, 0, 6), K(1.5, -10, 0, -6), K(3, -8, 0, 6)], "pos": [K(0, 0, -4, 0), K(1.5, 0, -5, 0), K(3, 0, -4, 0)]},
        "head": {"rot": [K(0, -18, 10, 8), K(0.75, -22, 0, -4), K(1.5, -18, -10, -8), K(2.25, -22, 0, 4), K(3, -18, 10, 8)]},
        "arm_left": {"rot": [K(0, 8, 0, 4), K(1.5, 14, 0, 2), K(3, 8, 0, 4)]},
        "arm_right": {"rot": [K(0, 14, 0, -2), K(1.5, 8, 0, -4), K(3, 14, 0, -2)]},
        "leg_left": {"rot": [K(0, 10), K(3, 10)], "pos": [K(0, 0, -4, 0), K(3, 0, -4, 0)]},
        "leg_right": {"rot": [K(0, 10), K(3, 10)], "pos": [K(0, 0, -4, 0), K(3, 0, -4, 0)]},
        "shin_left": {"rot": [K(0, -20), K(3, -20)]},
        "shin_right": {"rot": [K(0, -20), K(3, -20)]},
        "crown": {"rot": [K(0, -12, 0, 6), K(1.5, -12, 0, -6), K(3, -12, 0, 6)]},
        "heart_bark_left": {"rot": [K(0, 0, -105, 0), K(3, 0, -105, 0)]},
        "heart_bark_right": {"rot": [K(0, 0, 105, 0), K(3, 0, 105, 0)]},
    })
    # ---- death (4 s) : chancelle, tombe à genoux, s'effondre en avant
    A["death"] = dict(length=4.0, loop="hold", tracks=merge(
        {"head": {"rot": [K(0), K(0.8, 30), K(1.8, -24), K(3.2, -10), K(4.0, -10)]},
         "body": {"rot": [K(0), K(0.8, 12), K(1.8, -16), K(4.0, -16)],
                  "pos": [K(0), K(0.8, 0, 0, 3), K(1.8, 0, -18, -2), K(4.0, 0, -18, -2)]},
         "root": {"rot": [K(0), K(1.8), K(2.6, -30), K(3.3, -84), K(3.5, -80), K(4.0, -82)],
                  "pos": [K(0), K(1.8), K(3.3, 0, -2, 0), K(4.0, 0, -2, 0)]},
         "arm_left": {"rot": [K(0), K(0.8, -20, 0, 30), K(1.8, 22, 0, 8), K(3.3, 150, 0, 20), K(4.0, 150, 0, 25)]},
         "arm_right": {"rot": [K(0), K(0.8, -20, 0, -30), K(1.8, 22, 0, -8), K(3.3, 150, 0, -20), K(4.0, 150, 0, -25)]},
         "leg_left": {"rot": [K(0), K(1.8, 8), K(4.0, 8)], "pos": [K(0), K(1.8, 0, -18, 0), K(4.0, 0, -18, 0)]},
         "leg_right": {"rot": [K(0), K(1.8, 8), K(4.0, 8)], "pos": [K(0), K(1.8, 0, -18, 0), K(4.0, 0, -18, 0)]},
         "shin_left": {"rot": [K(0), K(1.8, -92), K(4.0, -92)]},
         "shin_right": {"rot": [K(0), K(1.8, -92), K(4.0, -92)]},
         "heart_bark_left": {"rot": [K(0), K(1.8, 0, -105, 0), K(4.0, 0, -105, 0)]},
         "heart_bark_right": {"rot": [K(0), K(1.8, 0, 105, 0), K(4.0, 0, 105, 0)]},
         "heart": {"scale": [K(0, 1, 1, 1), K(2.0, 1, 1, 1), K(4.0, 0.5, 0.5, 0.5)]},
         "crown": {"rot": [K(0), K(3.3, -20, 0, 0), K(4.0, -26, 0, 0)]},
         "branch_1": {"rot": [K(0), K(4.0, 0, 0, -20)]}, "branch_4": {"rot": [K(0), K(4.0, 0, 0, 20)]},
         "debris": {"pos": [K(0), K(1.8, 0, 6, 0), K(2.6, 0, -50, 0), K(4.0, 0, -58, 0)]}}))
    return A


def spike_anims():
    """rise (1,5 s) : sortie en 0,2 s, tenue, puis rentrée."""
    return {"rise": dict(length=1.5, loop="once", tracks={
        "spike": {"pos": [K(0, 0, -34, 0), K(0.2, 0, 3, 0), K(0.3, 0, -1, 0), K(0.4), K(1.0), K(1.1, 0, 2, 0), K(1.5, 0, -34, 0)],
                  "rot": [K(0, 0, -40, 0), K(0.2, 4, 0, -3), K(0.4), K(1.1), K(1.5, 0, 40, 0)]},
        "spike_mid": {"rot": [K(0.4), K(0.7, 2, 0, 2), K(1.0)]},
        "spike_tip": {"rot": [K(0.4), K(0.7, -2, 0, 3), K(1.0)]},
        "base": {"scale": [K(0, 0.4, 0.4, 0.4), K(0.15, 1.15, 1.15, 1.15), K(0.3, 1, 1, 1), K(1.2, 1, 1, 1), K(1.5, 0.4, 0.4, 0.4)]}})}


# --------------------------------------------------------------------------- export des animations
def to_bb(channel, v):
    x, y, z = v
    if channel == "rot":
        return (-x, -y, z)
    if channel == "pos":
        return (-x, y, z)
    return v


def inject(path, model, anims):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    by_name = {g["name"]: g["uuid"] for g in data["groups"]}
    out, simple = [], {}
    for name, a in anims.items():
        animators = {}
        simple[name] = {"length": a["length"], "loop": a["loop"], "bones": {}}
        for bone, chans in a["tracks"].items():
            if bone not in by_name:
                raise KeyError(bone)
            kfs = []
            for ch, keys in chans.items():
                bbch = {"rot": "rotation", "pos": "position", "scale": "scale"}[ch]
                for (t, v) in keys:
                    x, y, z = to_bb(ch, v)
                    kfs.append({"channel": bbch, "data_points": [{"x": round(x, 3), "y": round(y, 3), "z": round(z, 3)}],
                                "uuid": uid(), "time": round(t, 4), "color": -1, "interpolation": "catmullrom"
                                if a["loop"] == "loop" else "linear"})
                    simple[name]["bones"].setdefault(bone, {}).setdefault(bbch, []).append(
                        [round(t, 4), round(x, 3), round(y, 3), round(z, 3)])
            animators[by_name[bone]] = {"name": bone, "type": "bone", "keyframes": kfs}
        loop = {"loop": "loop", "once": "once", "hold": "hold"}[a["loop"]]
        out.append({"uuid": uid(), "name": f"animation.{model}.{name}", "loop": loop, "override": False,
                    "length": a["length"], "snapping": 20, "selected": False, "anim_time_update": "",
                    "blend_weight": "", "start_delay": "", "loop_delay": "", "animators": animators})
    data["animations"] = out
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
    with open(path.replace(".bbmodel", ".animations.json"), "w", encoding="utf-8") as f:
        json.dump({"model": model, "convention": "Blockbench : degrés (X+ vers l'avant/le bas), pixels (Y vers le haut), "
                   "pivots dans le .bbmodel ; images clés [temps s, x, y, z]", "animations": simple}, f, ensure_ascii=False, indent=1)


# --------------------------------------------------------------------------- aperçu des poses
def sample(keys, t):
    if t <= keys[0][0]:
        return keys[0][1]
    for (t0, v0), (t1, v1) in zip(keys, keys[1:]):
        if t0 <= t <= t1:
            u = 0 if t1 == t0 else (t - t0) / (t1 - t0)
            return tuple(a + (b - a) * u for a, b in zip(v0, v1))
    return keys[-1][1]


def world_fn(bone):
    chain = []
    b = bone
    while b:
        chain.append(b)
        b = b.parent

    def f(p):
        p = np.array(p, float)
        for bb in chain:
            pv = np.array(bb.pivot, float)
            q = p - pv
            sc = getattr(bb, "scl", None)
            if sc:
                q = q * np.array(sc)
            if any(bb.rot):
                q = bbent.rot_matrix(*bb.rot) @ q
            p = q + pv + np.array(getattr(bb, "off", (0, 0, 0)), float)
        return p
    return f


bbent.world_fn = world_fn


def pose(model, anim, t):
    base = {b.name: list(b.rot) for b in model.bones}
    names = {b.name: b for b in model.bones}
    for b in model.bones:
        b.off, b.scl = (0, 0, 0), None
    for bone, chans in anim["tracks"].items():
        b = names[bone]
        for ch, keys in chans.items():
            v = sample(keys, t)
            if ch == "rot":
                b.rot = [base[bone][i] + v[i] for i in range(3)]
            elif ch == "pos":
                b.off = v
            else:
                b.scl = v
    return base


def unpose(model, base):
    for b in model.bones:
        b.rot = base[b.name]
        b.off, b.scl = (0, 0, 0), None


def font(size, bold=False):
    from PIL import ImageFont
    try:
        return ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf" % ("-Bold" if bold else ""), size)
    except Exception:
        return ImageFont.load_default()


def pose_board(model, anims, picks, title, path, S=3, cols=6, yaw=35):
    cells = []
    for name, times, label in picks:
        a = anims[name]
        for t in times:
            base = pose(model, a, t)
            im = render(model, yaw, 18, S, refs=False)
            unpose(model, base)
            cells.append((f"{name}  {t:.1f} s", label, im))
    cw = max(c[2].width for c in cells) + 20
    ch = max(c[2].height for c in cells) + 60
    rows = (len(cells) + cols - 1) // cols
    W, H = cols * cw + 40, rows * ch + 110
    bg = Image.new("RGBA", (W, H), (22, 14, 40, 255))
    d = ImageDraw.Draw(bg)
    d.text((24, 20), title, font=font(28, True), fill=(255, 255, 255))
    d.text((24, 60), "Poses clés tirées des animations du .bbmodel (aperçu sans interpolation lissée)", font=font(16), fill=(200, 190, 225))
    for i, (t1, t2, im) in enumerate(cells):
        x = 20 + (i % cols) * cw; y = 100 + (i // cols) * ch
        d.rounded_rectangle((x, y, x + cw - 10, y + ch - 10), 10, fill=(32, 20, 58, 255), outline=(120, 90, 200, 255))
        bg.alpha_composite(im, (x + (cw - 10 - im.width) // 2, y + ch - 52 - im.height))
        d.text((x + 10, y + ch - 46), t1, font=font(15, True), fill=(255, 255, 255))
        d.text((x + 10, y + ch - 26), t2, font=font(12), fill=(200, 190, 225))
    bg.convert("RGB").save(path)


def heads_board(path):
    """Les trois têtes proposées : allumée de face, éteinte (sommeil) de face, allumée de trois quarts."""
    from PIL import ImageDraw
    off = {"tracks": {"head_light": {"scale": [K(0, 0, 0, 0)]}}}
    rows = []
    for style in FACES:
        m = guardian(style); m.paint()
        top = max(c.to[1] for c in m.cubes if c.bone.name != "debris")
        bottom = min(c.frm[1] for c in m.cubes if c.bone.name != "debris")
        shots = []
        for label, anim, yaw in (("allumée", {"tracks": {}}, 0), ("éteinte (sleep)", off, 0), ("trois quarts", {"tracks": {}}, 35)):
            base = pose(m, anim, 0)
            im = render(m, yaw, 6, 10, refs=False)
            unpose(m, base)
            bb = im.getbbox(); H = bb[3] - bb[1]
            y = bb[1] + (top - 89) / (top - bottom) * H
            x = (bb[0] + bb[2]) / 2
            shots.append((label, im.crop((int(x - 170), int(y - 150), int(x + 170), int(y + 110)))))
        rows.append((FACES[style]["title"], shots))
    cw, ch = rows[0][1][0][1].size
    W = 3 * (cw + 20) + 220; H = len(rows) * (ch + 50) + 80
    bg = Image.new("RGBA", (W, H), (22, 14, 40, 255))
    d = ImageDraw.Draw(bg)
    d.text((20, 16), "Gardien sylvestre : trois têtes sans visage", font=font(24, True), fill=(255, 255, 255))
    for r, (title, shots) in enumerate(rows):
        y = 70 + r * (ch + 50)
        d.text((20, y + ch // 2 - 12), title, font=font(20, True), fill=(160, 230, 255))
        for i, (label, im) in enumerate(shots):
            x = 220 + i * (cw + 20)
            bg.alpha_composite(im, (x, y)); d.text((x, y + ch + 6), label, font=font(15), fill=(230, 220, 255))
    bg.convert("RGB").save(path)


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
    os.makedirs(os.path.join(out, "renders"), exist_ok=True)
    g = guardian()
    g.save(out)
    A = anim_defs()
    inject(os.path.join(out, "sylvan_guardian.bbmodel"), "sylvan_guardian", A)
    top = max(c.to[1] for c in g.cubes if c.bone.name not in ("debris",))
    print("gardien :", len(g.cubes), "cubes,", len(g.bones), "os, texture", g.tw, "x", g.th, ", hauteur", top, "px =", top / 16, "blocs")
    g.player_ref(-60, 40)
    sheet(g, "Gardien sylvestre v2", f"Boss · forêt pétrifiée · {top / 16:.1f} blocs de haut couronne comprise · "
          f"{len(g.cubes)} cubes, {len(g.bones)} os · texture {g.tw} x {g.th}", os.path.join(out, "renders", "sylvan_guardian.png"), S=4)
    g.refs = []
    sp = root_spike()
    sp.save(out)
    SA = spike_anims()
    inject(os.path.join(out, "petrified_root_spike.bbmodel"), "petrified_root_spike", SA)
    sp.player_ref(-24, 14)
    sheet(sp, "Racine pétrifiée", f"Attaque du gardien · sort du sol puis rentre · {len(sp.cubes)} cubes · texture {sp.tw} x {sp.th}",
          os.path.join(out, "renders", "petrified_root_spike.png"), S=10)
    sp.refs = []
    picks = [("idle", [0, 2], "boucle 4 s"), ("walk", [0.5, 1.5], "boucle 2 s"), ("sleep", [0], "assis, boucle"),
             ("wake", [1.4, 2.5], "3 s"), ("slam", [0.85, 1.1], "contact à 1,1 s, 2 s"), ("sweep", [0.75, 1.0], "bras devant à 1 s, 1,8 s"),
             ("roots", [0.5], "mains plantées à 0,5 s, 2,5 s"), ("exhausted", [0.4], "à genoux, cœur ouvert, boucle 5 s"), ("roar", [1.0], "2 s"),
             ("charge", [0.25, 0.75], "écorce écartée, boucle 1 s"), ("stunned", [0.75], "écorce écartée, boucle 3 s"), ("death", [1.8, 2.8, 4.0], "4 s, reste au sol")]
    heads_board(os.path.join(out, "renders", "sylvan_guardian_tetes.png"))
    pose_board(g, A, picks, "Gardien sylvestre v2 — animations", os.path.join(out, "renders", "sylvan_guardian_animations.png"))
    pose_board(sp, SA, [("rise", [0.2, 0.7], "rise 1,5 s : sortie en 0,2 s, rentrée de 1,1 à 1,5 s")],
               "Racine pétrifiée — animations", os.path.join(out, "renders", "petrified_root_spike_animations.png"), S=7, cols=2)


if __name__ == "__main__":
    main()
