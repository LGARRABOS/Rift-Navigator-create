# Blocs de l'atelier oublie (arene du deuxieme Gardien sylvestre, demande de Luc du 25 decembre 2026 : plus de paratonnerre,
# de levier ni de cuivre de Minecraft). Textures 16 x 16 avec les outils de dungeon3.py, modeles et blockstates JSON.
# Livre au fil des donjons, qui les integre.
# Bobine : 2 x 2 blocs, 11 etages (pied, interrupteur, bague, enroulement x 3, bague, enroulement x 3, couronne). Le modele est le
# quart nord-ouest, son axe passe par (16, 16) ; les trois autres quarts sont le meme modele tourne (y = 90, 180, 270).
# Pupitre : cube plein ; levier pose dessus, avant au nord. Plaque, grille et conduite remplacent le cuivre de Minecraft.
# Lancer : python blockbench/dungeons/atelier.py   -> blockbench/dungeons/textures_atelier
import base64
import io
import json
import shutil
import sys
import uuid
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from dungeon3 import Tex, block, grain, ramp, rng  # noqa: E402

OUT = Path(__file__).resolve().parent / "textures_atelier"
NS = "therift"
TEXTURE, MODEL = f"{NS}:block/atelier/", f"{NS}:block/atelier/"
LIGHT = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
# fer noirci et brun du Gardien reactive, cuivre brule, vert-de-gris
BASE = dict(
    stone=ramp("15110f", "221c19", "322a26", "463b34", "5d5047", "78695c", "978674", "b8a58d", "d8c8ac"),
    vein=ramp("1f100e", "3b1e16", "5e3222", "834b31", "a56943", "c79263", "ecc79a"),
    growth=ramp("12302d", "1d4a44", "2f6d61", "4f9884", "88c6aa"))
GLOW = {"charging": ramp("6e1207", "c42a10", "ff461e", "ff9b56", "ffe6b4"),        # rouge du deuxieme Gardien
        "lit": ramp("0d3f57", "17708f", "2fb0cc", "7deaff", "e8ffff"),               # bleu du donjon : rallumee par le joueur
        "off": ramp("191315", "2a1f21", "40302f", "5c4541", "7d655c")}
T, M, B = {}, {}, {}      # textures, modeles, blockstates


# ---------------------------------------------------------------- textures
def patina(t, r, n, where):
    for _ in range(n):
        y, x = int(r.integers(16)), int(r.integers(16))
        for _ in range(int(r.integers(2, 6))):
            if where[y % 16, x % 16]: t.mat[y % 16, x % 16] = "growth"; t.tone[y % 16, x % 16] += r.choice([-.5, 0, .5])
            if r.random() < .6: x += 1
            else: y += 1


def rivet(t, y, x):
    t.mat[y, x] = "vein"; t.fix[y, x] = 5
    t.tone[(y + 1) % 16, x] -= 1.3


def metal():
    t = Tex(BASE); block(t, 0, 0, 15, 15, chip="bc"); grain(t, rng(1), t.h == 1, 14, .7)
    for y, x in ((2, 2), (2, 12), (12, 2), (12, 12)): rivet(t, y, x)
    for y in range(4, 11): t.tone[y, 9] -= .5 if y % 3 else 0
    return t


def metal_band():
    """Tole en bandes, pour les flancs du pied et des bagues."""
    t = Tex(BASE)
    for y0, h in ((0, 3), (4, 7), (12, 3)): block(t, 0, y0, 16, h, tone=.4 if h == 3 else -.3)
    t.h[4:11, 7] = .3
    for x in (3, 11): rivet(t, 1, x); rivet(t, 13, x)
    grain(t, rng(2), t.h == 1, 10, .7); patina(t, rng(3), 3, t.h == 1)
    return t


def winding():
    """Spires de cuivre de 3 px, un creux entre chaque : le modele en relief a le meme pas."""
    t = Tex(BASE); r = rng(4)
    for y in range(16):
        k = y % 4
        t.mat[y] = "vein"; t.fix[y] = [0, 5, 4, 2][k]
        for x in range(16):
            if k and (x + y // 4 * 5) % 8 == 0: t.fix[y, x] -= 1        # fil torsade
            if k == 1 and (x + y // 4 * 5) % 8 == 3: t.fix[y, x] = 6
    ok = t.fix > 1
    for _ in range(16):
        y, x = int(r.integers(16)), int(r.integers(16))
        for i in range(int(r.integers(2, 6))):
            q = (y, (x + i) % 16)
            if ok[q]: t.mat[q] = "growth"; t.fix[q] = [0, 4, 3, 1][y % 4]
    return t.image()


def layer(pix, state):
    """Calque lumineux : seulement les pixels donnes {(y, x) : niveau}, le reste transparent."""
    im = np.zeros((16, 16, 4), np.uint8)
    for (y, x), i in pix.items(): im[y, x] = (*GLOW[state][i], 255)
    return Image.fromarray(im, "RGBA")


def copper(seed=6):
    """Cuivre lisse du tore."""
    t = Tex(BASE); t.h[:] = 1; t.mat[:] = "vein"
    for y in range(16): t.tone[y] = 1.6 - y * .2
    r = rng(seed); grain(t, r, t.h == 1, 14, .6); patina(t, r, 11, t.h == 1)
    return t


def core_off():
    t = Tex(BASE); t.h[:] = 1; t.tone[:] = -2.4
    t.tone[:, 3::8] = -1.2; t.tone[:, 7::8] = -3.4
    return t.image()


def core_on(state):
    """Coeur en charge : 8 images, des arcs clairs montent dans la lumiere."""
    n = 8; g = GLOW[state]; im = np.zeros((16 * n, 16, 4), np.uint8); im[..., 3] = 255
    r = rng(7); paths = []
    for _ in range(4):
        x = int(r.integers(16)); p = []
        for y in range(16): x += int(r.choice([-1, 0, 1])); p.append(x % 16)
        paths.append(p)
    for f in range(n):
        for y in range(16):
            for x in range(16): im[f * 16 + y, x, :3] = g[2 if (x + (y + f * 2) // 4) % 5 else 1]
            for k in (f // 2 % 4, (f // 2 + 2) % 4):
                x = paths[k][(y + f * 2) % 16]
                im[f * 16 + y, x, :3] = g[4 if k == f // 2 % 4 else 3]; im[f * 16 + y, (x + 1) % 16, :3] = g[3]
    return Image.fromarray(im, "RGBA")


def lens(state):
    """Petits cristaux : voyants, pointe de la couronne."""
    g = GLOW[state]; im = np.zeros((16, 16, 4), np.uint8); im[..., 3] = 255
    for y in range(16):
        for x in range(16): im[y, x, :3] = g[[4, 3, 3, 2, 2, 1, 1][x % 4 + y % 4]]
    return Image.fromarray(im, "RGBA")


def eye_pixels(ry=4.6, rx=4.6, cy=7.5, cx=7.5):
    """Gros cristal rond taille en facettes : le voyant de la bobine, lisible de loin."""
    out = {}
    for y in range(16):
        for x in range(16):
            u, v = (x - cx) / rx, (y - cy) / ry; d = np.hypot(u, v)
            if d <= 1.05: out[y, x] = 4 if d < .42 else 3 if d < .72 or u + v < -.6 else 2 if u + v < .75 else 1
    return out


def eye(state):
    """Le cristal est a cheval sur deux quarts de la bobine : dessin decale de 8 px."""
    g = GLOW[state]; im = np.zeros((16, 16, 4), np.uint8); im[..., :3] = GLOW["off"][0]; im[..., 3] = 255
    for (y, x), i in eye_pixels(5.2, 5.6).items(): im[y, x, :3] = g[i]
    return Image.fromarray(np.roll(im, 8, 1), "RGBA")


def desk(face):
    """Pupitre du levier : cube plein."""
    if face == "side":
        t = Tex(BASE); block(t, 0, 0, 16, 3, tone=.4); block(t, 0, 13, 16, 3, tone=-.2); block(t, 1, 4, 14, 8, tone=-.4)
        t.h[6:10, 3:13] = .4
        for y in (6, 8): t.h[y, 4:12] = 1.2                              # ouies
    elif face == "front":
        t = Tex(BASE); block(t, 0, 0, 16, 3, tone=.4); block(t, 0, 13, 16, 3, tone=-.2); block(t, 1, 4, 14, 8, tone=-.4)
        yy, xx = np.mgrid[0:16, 0:16]; m = np.hypot(yy - 8, xx - 7.5)   # cadran arrete, aiguille a zero
        dial = m < 4.4; t.h[dial] = 1.8; t.mat[dial] = "vein"; t.tone[dial] = .3
        inn = m < 3.2; t.mat[inn] = "stone"; t.h[inn] = .8; t.fix[inn] = 7; t.fix[inn & (yy > 9)] = 6
        for q in ((8, 7), (8, 6), (9, 5)): t.fix[q] = 0
        for q in ((5, 7), (6, 9), (7, 10)): t.fix[q] = 2
    else:
        t = Tex(BASE, wrap=False); block(t, 0, 0, 16, 16, tone=-.2)
        s = np.minimum(np.minimum(*np.mgrid[0:16, 0:16]), 15 - np.maximum(*np.mgrid[0:16, 0:16])); t.h[s == 1] = .4
    for y, x in ((1, 2), (1, 13), (14, 2), (14, 13)): rivet(t, y, x)
    grain(t, rng(70), (t.h == 1) & (t.fix < 0), 8, .6); patina(t, rng(71 + len(face)), 5, (t.h >= 1) & (t.fix < 0))
    return t.image()


def grip():
    t = Tex(BASE); t.h[:] = 1; t.mat[:] = "vein"
    for y in range(16): t.tone[y] = .8 if y % 3 == 0 else -1.2 if y % 3 == 2 else 0
    return t


def plate(v):
    """Plaque de l'atelier : tole a larmes dans un cadre, plus ou moins mangee de vert-de-gris."""
    t = Tex(BASE); block(t, 0, 0, 15, 15, tone=-.3, chip="ad" if v else "b")
    for y in range(3, 12):
        for x in range(3, 12):
            if ((x + y) if (y // 3) % 2 else (x - y)) % 6 == 0: t.h[y, x] = 1.7; t.tone[y, x] = .5
    for y, x in ((1, 1), (1, 13), (13, 1), (13, 13)): rivet(t, y, x)
    grain(t, rng(20 + v), t.h == 1, 9, .6); patina(t, rng(30 + v), 4 + 9 * v, t.h == 1)
    return t.image()


def conduit():
    """Conduite : quatre barres de cuivre qui se rejoignent, donc raccordee dans tous les sens. Rend la texture et les pixels du calque."""
    t = Tex(BASE)
    for y0 in (0, 10):
        for x0 in (0, 10): block(t, x0, y0, 6, 6, tone=-.5)
    for q in ((1, 1), (1, 14), (14, 1), (14, 14)): rivet(t, *q)
    yy, xx = np.mgrid[0:16, 0:16]; bar = (abs(yy - 7.5) < 2) | (abs(xx - 7.5) < 2)
    t.h[bar] = .3; t.tone[bar] = -1.6
    wire = (abs(yy - 7.5) < 1) | (abs(xx - 7.5) < 1); hub = abs(yy - 7.5) + abs(xx - 7.5) <= 4
    t.h[wire] = .9; t.mat[wire] = "vein"; t.tone[wire] = -.2; t.h[hub] = 1.3; t.mat[hub] = "vein"; t.tone[hub] = .4
    patina(t, rng(41), 7, wire | hub)
    glow = {(y, x): 3 if (x if abs(y - 7.5) < 1 else y) % 5 < 2 else 2 for y in range(16) for x in range(16) if wire[y, x]}
    glow |= {(y, x): 4 if max(abs(y - 7.5), abs(x - 7.5)) < 1 else 3 if max(abs(y - 7.5), abs(x - 7.5)) < 2 else 2 for y in range(16) for x in range(16) if hub[y, x]}
    return t.image(), glow


def grate():
    t = Tex(BASE); yy, xx = np.mgrid[0:16, 0:16]
    keep = (yy % 15 == 0) | (xx % 15 == 0) | (yy % 5 == 2) & (xx > 0) | (xx % 5 == 2)
    t.h[keep] = 1; t.h[(yy % 5 == 2) & (xx % 5 == 2)] = 1.8; t.h[(yy % 15 == 0) | (xx % 15 == 0)] = 1.6
    patina(t, rng(50), 9, keep); im = np.array(t.image()); im[~keep] = 0
    return Image.fromarray(im, "RGBA")


def textures():
    T.update(metal=metal().image(), band=metal_band().image(), winding=winding(), copper=copper().image(), grip=grip().image(), core_off=core_off(),
             core_charging=core_on("charging"), core_lit=core_on("lit"),
             lever_desk_side=desk("side"), lever_desk_front=desk("front"), lever_desk_top=desk("top"), plate_0=plate(0), plate_1=plate(1), grate=grate())
    for s in GLOW: T[f"lens_{s}"] = lens(s); T[f"eye_{s}"] = eye(s)
    T["conduit"], pix = conduit(); T["conduit_glow"] = layer(pix, "charging")


# ---------------------------------------------------------------- modeles
FACES = {"north": (0, 1), "south": (0, 1), "west": (2, 1), "east": (2, 1), "up": (0, 2), "down": (0, 2)}


def uv(face, a, b):
    """UV calees sur la grille du bloc : deux boites voisines se raccordent."""
    i, j = FACES[face]
    lo, hi = a[i], b[i]
    if face in ("north", "east"): lo, hi = 16 - hi, 16 - lo
    v0, v1 = (a[j], b[j]) if j == 2 else (16 - b[j], 16 - a[j])
    if face == "down": v0, v1 = 16 - v1, 16 - v0
    def fit(p, q):
        d = min(q - p, 16); p = p % 16
        if p + d > 16: p = 16 - d
        return p, p + d
    (u0, u1), (w0, w1) = fit(lo, hi), fit(v0, v1)
    return [round(c, 3) for c in (u0, w0, u1, w1)]


def box(a, b, tex, glow=False, rot=None, only=None, **per):
    e = {"from": list(a), "to": list(b), "faces": {}}
    if rot: e["rotation"] = rot
    if glow: e["shade"] = False; e["neoforge_data"] = LIGHT
    for f in only or FACES:
        e["faces"][f] = {"uv": uv(f, a, b), "texture": "#" + per.get(f, tex)}
    return e


def disc(r, y0, y1, tex, glow=False, cut=(), **per):
    """Quart de disque en escalier autour de l'axe (16, 16) ; cut : morceaux absents (0, 1, 2)."""
    m, d = round(r * .5), round(r * .8)
    parts = [((16 - r, 16 - m), (16, 16)), ((16 - d, 16 - d), (16, 16 - m)), ((16 - m, 16 - r), (16, 16 - d))]
    return [box((x0, y0, z0), (x1, y1, z1), tex, glow, **per) for i, ((x0, z0), (x1, z1)) in enumerate(parts) if i not in cut]


def model(name, elements, state="off"):
    names = {k: f"{k}_{state}" if k in ("core", "lens", "eye") else k for k in ("metal", "band", "winding", "copper", "grip", "core", "lens", "eye")} | {"lens_on": "lens_charging"}
    used = sorted({f["texture"][1:] for e in elements for f in e["faces"].values()})
    M[name] = {"parent": "minecraft:block/block", "textures": {"particle": TEXTURE + "metal"} | {k: TEXTURE + names[k] for k in used}, "elements": elements}


def coil():
    # pied : socle carre, cuve, borne d'angle, premieres spires ; le meme dans tous les etats
    e = [box((0, 0, 0), (16, 4, 16), "band", up="metal", down="metal"), box((2, 4, 2), (16, 6, 16), "band", up="metal"), box((1, 4, 1), (4, 10, 4), "copper")]
    model("forest_coil_base", e + disc(13, 6, 13, "band", up="metal") + disc(11, 13, 16, "winding", up="copper"))
    for s in ("off", "charging", "lit", "broken"):
        on = s in ("charging", "lit"); st = s if on else "off"
        # interrupteur : collerette de fer, gros cristal a cheval sur deux quarts
        e = disc(14, 2, 14, "band", up="metal", down="metal") + disc(8, 0, 2, "core", on)
        for a, b, c, d in (((9, 1, 1), (16, 15, 3), (10, 3, .5), (16, 13, 1.5)), ((1, 1, 9), (3, 15, 16), (.5, 3, 10), (1.5, 13, 16))):
            e += [box(a, b, "copper"), box(c, d, "eye", on)]
        if s == "broken":     # moignon : spires ouvertes, brins de cuivre tordus
            e += disc(11, 14, 17, "winding", cut=(2,), up="copper") + disc(7, 14, 20, "core", cut=(1,)) + [box((3, 0, 3), (6, 13, 6), "copper")]
            e += [box((4, 15, 9), (6, 25, 11), "copper", rot={"origin": [5, 15, 10], "axis": "z", "angle": 22.5}),
                  box((11, 15, 6), (12, 22, 7), "copper", rot={"origin": [11, 15, 6], "axis": "x", "angle": -45})]
            model("forest_coil_switch_broken", e); break
        model(f"forest_coil_switch_{s}", e + [box((3, 0, 3), (6, 16, 6), "copper")] + disc(8, 14, 16, "core", on), st)
        e = disc(8, 0, 16, "core", on)
        for i in range(4): e += disc(11, i * 4, i * 4 + 3, "winding", up="copper", down="copper")
        model(f"forest_coil_winding_{s}", e, st)
        # bague : large anneau de fer entre deux spires, isolateurs aux angles, un voyant par face
        e = disc(8, 0, 16, "core", on) + disc(11, 0, 3, "winding", up="copper", down="copper") + disc(11, 13, 16, "winding", up="copper", down="copper")
        e += disc(14, 5, 11, "band", up="metal", down="metal") + [box((3, 2, 3), (6, 14, 6), "copper"), box((2, 3, 2), (7, 5, 7), "metal"), box((2, 11, 2), (7, 13, 7), "metal")]
        e += [box((1.5, 6, 13), (2.5, 10, 16), "lens", on), box((13, 6, 1.5), (16, 10, 2.5), "lens", on)]
        model(f"forest_coil_collar_{s}", e, st)
        # couronne : col, tore de cuivre, pointe de cristal qui depasse du bloc de 12 px
        e = disc(6, 0, 5, "core", on) + disc(12, 3, 5, "copper") + disc(15, 5, 10, "copper") + disc(12, 10, 12, "copper") + disc(7, 12, 14, "band", up="metal")
        e += disc(4, 14, 18, "copper") + disc(3, 18, 24, "lens", on) + disc(1.5, 24, 28, "lens", on)
        e += [box((9, 10, 9), (11, 16, 11), "copper"), box((9.5, 16, 9.5), (10.5, 19, 10.5), "lens", on)]
        model(f"forest_coil_crown_{s}", e, st)
    corners = (("north_west", 0), ("north_east", 90), ("south_east", 180), ("south_west", 270))
    turn = lambda m, y: {"model": MODEL + m} | ({"y": y} if y else {})
    B["forest_coil_base"] = {"variants": {f"corner={c}": turn("forest_coil_base", y) for c, y in corners}}
    for p in ("switch", "collar", "winding", "crown"):
        states = ("off", "charging", "lit") + (("broken",) if p == "switch" else ())
        B[f"forest_coil_{p}"] = {"variants": {f"corner={c},state={s}": turn(f"forest_coil_{p}_{s}", y) for s in states for c, y in corners}}


def cubes():
    def cube(name, side, top=None, front=None, glow=None, **more):
        top = top or side; tex = {"particle": side, "side": side, "top": top} | ({"front": front} if front else {}) | ({"glow": glow} if glow else {})
        f = lambda t, d: {"uv": [0, 0, 16, 16], "texture": "#" + t, "cullface": d}
        e = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: f("top" if d in ("up", "down") else "front" if front and d == "north" else "side", d) for d in FACES}}]
        if glow: e.append({"from": [-.01] * 3, "to": [16.01] * 3, "shade": False, "neoforge_data": LIGHT, "faces": {d: f("glow", d) for d in FACES}})
        M[name] = {"parent": "minecraft:block/block", "textures": {k: TEXTURE + v for k, v in tex.items()}, "elements": e} | more
    cutout = {"render_type": "minecraft:cutout"}
    cube("forest_lever_desk", "lever_desk_side", "lever_desk_top", "lever_desk_front")
    cube("forest_workshop_plate_0", "plate_0"); cube("forest_workshop_plate_1", "plate_1"); cube("forest_workshop_grate", "grate", **cutout)
    cube("forest_workshop_conduit_off", "conduit"); cube("forest_workshop_conduit_on", "conduit", glow="conduit_glow", **cutout)
    B["forest_workshop_plate"] = {"variants": {"": [{"model": MODEL + "forest_workshop_plate_0", "weight": 3}, {"model": MODEL + "forest_workshop_plate_1", "weight": 2}]}}
    B["forest_workshop_grate"] = {"variants": {"": {"model": MODEL + "forest_workshop_grate"}}}
    B["forest_workshop_conduit"] = {"variants": {"powered=false": {"model": MODEL + "forest_workshop_conduit_off"}, "powered=true": {"model": MODEL + "forest_workshop_conduit_on"}}}


FACING = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def lever():
    """Gros levier pose sur le pupitre. Avant au nord ; manche : pivot (8, 4, 8), axe x ; un voyant de plus a chaque coup."""
    for n, angle in enumerate((-45, 0, 45)):
        r = {"origin": [8, 4, 8], "axis": "x", "angle": angle}
        e = [box((2, 0, 1), (14, 2, 15), "band", up="metal", down="metal"), box((3, 2, 4), (6, 6, 12), "metal"), box((10, 2, 4), (13, 6, 12), "metal"),
             box((2, 3, 7), (14, 5, 9), "copper"), box((7, 3, 7), (9, 13, 9), "metal", rot=r), box((6, 4.5, 6.5), (10, 6.5, 9.5), "copper", rot=r),
             box((4, 12, 6.5), (12, 15, 9.5), "grip", rot=r)]
        for i, x in enumerate((3, 10)): e.append(box((x, 2, 1.5), (x + 3, 4, 3.5), "lens_on" if n > i else "lens", n > i))
        model(f"forest_reactivation_lever_{n}", e)
    B["forest_lever_desk"] = {"variants": {f"facing={f}": {"model": MODEL + "forest_lever_desk"} | ({"y": y} if y else {}) for f, y in FACING}}
    B["forest_reactivation_lever"] = {"variants": {f"facing={f},position={n}": {"model": MODEL + f"forest_reactivation_lever_{n}"} | ({"y": y} if y else {}) for f, y in FACING for n in range(3)}}


def antenna():
    """Antenne de ferraille, a la place des paratonnerres : mat tordu, anneaux de cuivre, pointe de cristal eteinte."""
    r = {"origin": [8, 9, 8], "axis": "z", "angle": 22.5}; q = {"origin": [11, 1, 11], "axis": "y", "angle": 22.5}
    e = [box((4, 0, 5), (12, 2, 11), "band", up="metal", down="metal"), box((9, 0, 9), (15, 1.5, 12), "metal", rot=q), box((6, 2, 6), (10, 4, 10), "copper"),
         box((7, 4, 7), (9, 10, 9), "metal"), box((5, 6, 5), (11, 7, 11), "copper"),
         box((7.25, 9, 7.25), (8.75, 19, 8.75), "metal", rot=r), box((5.5, 12, 5.5), (10.5, 13, 10.5), "copper", rot=r), box((6.5, 15, 6.5), (9.5, 16, 9.5), "copper", rot=r),
         box((7, 19, 7), (9, 22, 9), "lens", rot=r)]
    model("forest_scrap_antenna", e)
    B["forest_scrap_antenna"] = {"variants": {"": [{"model": MODEL + "forest_scrap_antenna"} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)]}}


def bbmodel(name):
    """Le meme modele au format Blockbench « Java Block/Item », textures incluses."""
    m = M[name]; keys = [k for k in m["textures"] if k != "particle"]; uid = lambda s: str(uuid.uuid5(uuid.NAMESPACE_URL, name + s)); tex, el = [], []
    for i, k in enumerate(keys):
        n = m["textures"][k].split("/")[-1]; buf = io.BytesIO(); T[n].save(buf, "PNG")
        tex.append({"name": n + ".png", "folder": "block/atelier", "namespace": NS, "id": str(i), "particle": k == "metal", "uuid": uid(n), "width": 16, "height": T[n].height, "uv_width": 16, "uv_height": 16,
                    "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()})
    for i, e in enumerate(m["elements"]):
        rot = [0, 0, 0]; o = [8, 8, 8]
        if "rotation" in e: rot["xyz".index(e["rotation"]["axis"])] = e["rotation"]["angle"]; o = e["rotation"]["origin"]
        el.append({"name": "handle" if "rotation" in e else "body", "from": e["from"], "to": e["to"], "rotation": rot, "origin": o, "shade": e.get("shade", True), "light_emission": 15 if "neoforge_data" in e else 0,
                   "autouv": 0, "type": "cube", "uuid": uid(str(i)), "faces": {f: {"uv": v["uv"], "texture": keys.index(v["texture"][1:])} for f, v in e["faces"].items()}})
    return {"meta": {"format_version": "4.10", "model_format": "java_block", "box_uv": False}, "name": name, "resolution": {"width": 16, "height": 16},
            "elements": el, "outliner": [x["uuid"] for x in el], "textures": tex}


if __name__ == "__main__":
    textures(); coil(); cubes(); lever(); antenna()
    def save(p, j): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(j, indent=1) + "\n", encoding="utf-8")
    shutil.rmtree(OUT, ignore_errors=True); (OUT / "textures").mkdir(parents=True)
    for n, im in T.items():
        im.save(OUT / f"textures/{n}.png")
        if im.height > 16: save(OUT / f"textures/{n}.png.mcmeta", {"animation": {"frametime": 2}})
    for n, j in M.items():
        assert all(-16 <= c <= 32 for e in j["elements"] for c in e["from"] + e["to"]), n
        save(OUT / f"models/{n}.json", j)
    for n, j in B.items(): save(OUT / f"blockstates/{n}.json", j)
    for n in M:
        if "rotation" in str(M[n]) or "coil" in n: save(OUT / f"blockbench/{n}.bbmodel", bbmodel(n))
    print(len(T), "textures,", len(M), "modeles,", len(B), "blockstates")
