# Ressources du greement des naufrages (RiggingContent) : toiles teintes, dalles et escaliers de toile, cordage, linge, fanions,
# tonneau, caisse, echelle de corde, couchettes, tuyaux de moteur. Textures : blockbench/village/greement.py, mobilier.py, interieurs.py, guet.py, artisans.py et scierie.py. Lancer depuis la racine, apres make_village.py : python tools/make_rigging.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_deco import shaped, shapeless, slab_block, stairs_block  # noqa: E402
from make_terrain import ASSETS, DATA, NS, RES, b, bs, ids, item, merge_tag, model, table, write  # noqa: E402

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "blockbench/village"))
from emblemes import SIGNS, patches  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/village/textures"
# le violet est la teinte du ballon : c'est lui, « dyed_airship_canvas »
DYES = {"dyed": "Dyed", "amber": "Amber", "teal": "Teal", "violet": "Violet"}
CANVAS = {"airship_canvas": "Airship Canvas", "worn_airship_canvas": "Worn Airship Canvas", **{f"{d}_airship_canvas": f"{n} Airship Canvas" for d, n in DYES.items()}}
CLOTH = {"cream": "Cream", "violet": "Violet", "amber": "Amber", "teal": "Teal"}
TURN = {"north": 0, "east": 90, "south": 180, "west": 270}
SIDES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
NAMES = {}


def box(a, c, tex, end=None, turn=None, shift=(0, 0)):
    """Un pixel de texture par pixel de modele ; ``end`` : texture du dessus et du dessous."""
    faces = {}
    for f, (w, h) in SIDES.items():
        n = [min(16, c[i] - a[i]) for i in (w, h)]
        u = (a[w] + shift[0]) % 16; v = ((16 - c[h]) if h == 1 else a[h]) + shift[1]; v %= 16
        u, v = min(u, 16 - n[0]), min(v, 16 - n[1])
        faces[f] = {"uv": [round(q, 3) for q in (u, v, u + n[0], v + n[1])], "texture": "#" + (end if end and f in ("up", "down") else tex)}
    e = {"from": list(a), "to": list(c), "faces": faces}
    if turn: e["rotation"] = turn
    return e


def block(name, textures, elements, **more):
    model(name, {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in textures.items()}, "elements": elements, **more})


def turned(name, y=0, x=0):
    return {"model": b(name), **({"x": x} if x else {}), **({"y": y} if y else {})}


def canvas():
    for dye, shown in DYES.items():
        name = f"{dye}_airship_canvas"
        for i in range(3): model(f"{name}_{i}", {"parent": "minecraft:block/cube_all", "textures": {"all": b(f"{name}_{i}")}})
        bs(name, {"variants": {"": [{"model": b(f"{name}_{i}"), "weight": w} for i, w in enumerate((3, 3, 1))]}})
        item(name, b(f"{name}_0")); NAMES[name] = CANVAS[name]
    for name, shown in CANVAS.items():
        slab_block(f"{name}_slab", f"{name}_0", f"{name}_0"); stairs_block(f"{name}_stairs", f"{name}_0")
        NAMES[f"{name}_slab"] = f"{shown} Slab"; NAMES[f"{name}_stairs"] = f"{shown} Stairs"


def rope():
    block("rigging_rope", {"rope": "rigging_rope", "particle": "rigging_rope"}, [box([6.5, 0, 6.5], [9.5, 16, 9.5], "rope")])
    bs("rigging_rope", {"variants": {"axis=y": turned("rigging_rope"), "axis=z": turned("rigging_rope", x=90), "axis=x": turned("rigging_rope", 90, 90)}})
    item("rigging_rope"); NAMES["rigging_rope"] = "Rigging Rope"


def sheet(top, z, wide):
    """Drap en quatre laizes decalees d'un demi-pixel : il ondule au lieu de faire une plaque."""
    x0 = 8 - wide / 2; n = wide / 4
    return [box([x0 + k * n, low, z + dz], [x0 + (k + 1) * n, top, z + dz + 1], "cloth") for k, (low, dz) in enumerate(((2, 0), (1, .5), (1.5, 0), (2.5, .4)))]


def pennants(top, z):
    """Deux fanions pointus par bloc : cote a cote, ils font une guirlande reguliere."""
    return [box([c - w / 2, top - low, z], [c + w / 2, top - high, z + .8], "cloth") for c in (4, 12) for high, low, w in ((0, 2, 7), (2, 4, 5), (4, 6, 4), (6, 8, 2), (8, 9, 1))]


def hanging(name, dye, shown, make, wide):
    tex = {"cloth": f"{dye}_linen", "peg": "castaway_brass", "rope": "rigging_rope", "particle": f"{dye}_linen"}
    # au mur (dos au sud), sous un plafond, ou sur un cordage horizontal du bloc du dessus que l'etoffe enveloppe
    wall = make(15, 14.4) + [box([x - .75, 14.4, 13.8], [x + .75, 15.8, 16], "peg") for x in (3, 13)]
    ceiling = make(15.5, 7.5) + [box([1, 15, 7.2], [15, 16, 8.8], "rope")]
    line = make(22.3, 7.5) + [box([a, 22.2, 6.2], [z, 25.9, 9.8], "cloth") for a, z in wide]
    for how, parts in (("wall", wall), ("ceiling", ceiling), ("line", line)): block(f"{name}_{how}", tex, parts)
    bs(name, {"variants": {f"facing={f},hang={how}": turned(f"{name}_{how}", y) for f, y in TURN.items() for how in ("wall", "ceiling", "line")}})
    item(name, b(f"{name}_ceiling")); NAMES[name] = shown


def ring(y0, y1, r, tex, end=None):
    """Troncon octogonal autour de l'axe vertical."""
    k = round(r * .55 * 2) / 2
    return [box([8 - r, y0, 8 - k], [8 + r, y1, 8 + k], tex, end), box([8 - k, y0, 8 - r], [8 + k, y1, 8 + r], tex, end),
            box([8 - (r + k) / 2 - .4, y0 + .02, 8 - (r + k) / 2 - .4], [8 + (r + k) / 2 + .4, y1 - .02, 8 + (r + k) / 2 + .4], tex, end)]


def barrel():
    # douelles bombees, deux fonds en retrait dans un rebord de bois, cercles de laiton qui depassent a peine
    parts = ring(1, 15, 6.2, "side", "end") + ring(2.5, 13.5, 6.9, "side", "side") + ring(5, 11, 7.4, "side", "side")
    for y0, y1, r in ((1.4, 2.6, 6.8), (4.4, 5.4, 7.35), (10.6, 11.6, 7.35), (13.4, 14.6, 6.8)): parts += ring(y0, y1, r, "brass", "brass")
    k, r = 3.5, 6.5
    for y0, y1 in ((0, 1.5), (14.5, 16)):
        parts += [box([8 - k, y0, 8 - r], [8 + k, y1, 8 - r + 1], "side"), box([8 - k, y0, 8 + r - 1], [8 + k, y1, 8 + r], "side"),
                  box([8 - r, y0, 8 - k], [8 - r + 1, y1, 8 + k], "side"), box([8 + r - 1, y0, 8 - k], [8 + r, y1, 8 + k], "side")]
        parts += [box([8 + sx * 4.2 - 1, y0 + .1, 8 + sz * 4.2 - 1], [8 + sx * 4.2 + 1, y1 - .1, 8 + sz * 4.2 + 1], "side") for sx in (-1, 1) for sz in (-1, 1)]
    block("castaway_barrel", {"side": "castaway_barrel_side", "end": "castaway_barrel_end", "brass": "castaway_brass", "particle": "castaway_barrel_side"}, parts)
    bs("castaway_barrel", {"variants": {"axis=y": turned("castaway_barrel"), "axis=z": turned("castaway_barrel", x=90), "axis=x": turned("castaway_barrel", 90, 90)}})
    item("castaway_barrel"); NAMES["castaway_barrel"] = "Castaway Barrel"


def crate():
    t = 2.5; parts = [box([1, 1, 1], [15, 15, 15], "planks")]
    for p in (0, 16 - t):
        for q in (0, 16 - t):
            parts += [box([p, 0, q], [p + t, 16, q + t], "beam"), box([t, p, q], [16 - t, p + t, q + t], "planks"), box([p, q, t], [p + t, q + t, 16 - t], "planks")]
    # une echarpe en biais sur chaque cote, clouee aux coins
    for z in (.3, 14.7): parts.append(box([-.2, 7, z], [16.2, 9, z + 1], "planks", turn={"origin": [8, 8, 8], "axis": "z", "angle": 45}))
    for x in (.3, 14.7): parts.append(box([x, 7, -.2], [x + 1, 9, 16.2], "planks", turn={"origin": [8, 8, 8], "axis": "x", "angle": 45}))
    for p in (.75, 14.25):
        for q in (.75, 14.25): parts += [box([p, q, -.2], [p + 1, q + 1, 16.2], "nail"), box([-.2, q, p], [16.2, q + 1, p + 1], "nail")]
    block("castaway_crate", {"planks": "castaway_crate_planks", "beam": "castaway_crate_beam", "nail": "castaway_brass", "particle": "castaway_crate_planks"}, parts)
    bs("castaway_crate", {"variants": {"": turned("castaway_crate")}}); item("castaway_crate"); NAMES["castaway_crate"] = "Castaway Crate"


def ladder():
    parts = [box([x, 0, 13.5], [x + 1.5, 16, 15], "rope") for x in (2, 12.5)]
    for k, (y0, a, c) in enumerate(((2, 1, 15), (7.25, .5, 14.5), (12.5, 1.5, 15.5))):
        parts += [box([a, y0, 13], [c, y0 + 1.5, 15.5], "rung", shift=(k, 2 * k))]
        parts += [box([x - .3, y0 - .3, 12.7], [x + 1.8, y0 + 1.8, 15.8], "rope") for x in (2, 12.5)]      # noeuds
    block("rope_ladder", {"rope": "rigging_rope", "rung": "rope_ladder_rung", "particle": "rope_ladder_rung"}, parts)
    bs("rope_ladder", {"variants": {f"facing={f}": turned("rope_ladder", y) for f, y in TURN.items()}})
    item("rope_ladder"); NAMES["rope_ladder"] = "Rope Ladder"


def bunk(name, blanket, shown):
    """Couchette, tete au nord : toile tendue par des liens entre deux longerons, pieds de bois, oreiller roule, couverture."""
    tex = {"wood": "castaway_barrel_side", "canvas": "airship_canvas_0", "rope": "rigging_rope", "blanket": blanket, "pillow": "cream_linen", "particle": "castaway_barrel_side"}
    halves = {}
    for part in ("head", "foot"):
        head = part == "head"; z0, z1 = (1, 16) if head else (0, 15); end = 0 if head else 13.5       # bout du lit
        e = [box([x, 6, z0 if head else 0], [x + 2, 8, 16 if head else z1], "wood") for x in (0, 14)]                       # longerons
        e += [box([x, 0, end], [x + 2.5, 11 if head else 9.5, end + 2.5], "wood") for x in (-.2, 13.7)]                      # pieds
        e += [box([2.3, 6.2, end + .5], [13.7, 7.8, end + 2], "wood")]
        if head: e += [box([2.3, 9, .6], [13.7, 10.5, 1.8], "wood"), box([-.6, 9.2, -.4], [2.7, 10.4, 2.9], "rope"), box([13.3, 9.2, -.4], [16.6, 10.4, 2.9], "rope")]
        a, c = (2.5, 16) if head else (0, 13.5)
        e += [box([2.6, 7, a], [5, 8, c], "canvas"), box([5, 6.5, a], [11, 7.5, c], "canvas"), box([11, 7, a], [13.4, 8, c], "canvas")]
        for z in ((4, 8, 12) if head else (2, 6, 10)):                                                                       # laniere autour du longeron
            e += [box([-.3, 5.7, z], [3.2, 8.3, z + 1.2], "rope"), box([12.8, 5.7, z], [16.3, 8.3, z + 1.2], "rope")]
        if head:
            e += [box([3, 7.6, 3], [13, 9.6, 7.5], "pillow"), box([3.4, 9.6, 3.6], [12.6, 10.1, 6.9], "pillow"),
                  box([1.8, 7.8, 11], [14.2, 9.2, 16], "blanket"), box([1.4, 8, 10], [14.6, 9.7, 12.2], "blanket")]          # revers
        else:
            e += [box([1.8, 7.8, 0], [14.2, 9.2, 11], "blanket"), box([-.6, 4.4, 0], [.0, 9.2, 10], "blanket"), box([0, 8.4, 0], [1.8, 9.2, 10], "blanket")]
            e += [box([14.2, 8.4, 0], [16, 9.2, 8], "blanket"), box([16, 5.6, 0], [16.6, 9.2, 8], "blanket")]
        halves[part] = e; block(f"{name}_{part}", tex, e)
    whole = [{**e, "from": [e["from"][0], e["from"][1], max(-16, e["from"][2] - 16)], "to": [e["to"][0], e["to"][1], e["to"][2] - 16]} for e in halves["head"]] + halves["foot"]
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in tex.items()}, "elements": whole, "display": {
        "gui": {"rotation": [30, 160, 0], "translation": [2, 3, 0], "scale": [.5] * 3}, "ground": {"translation": [0, 1, 2], "scale": [.25] * 3},
        "fixed": {"rotation": [270, 0, 0], "translation": [0, 4, -2], "scale": [.5] * 3}, "head": {"rotation": [0, 180, 0], "translation": [0, 10, -8]},
        "firstperson_righthand": {"rotation": [30, 160, 0], "translation": [0, 3, 0], "scale": [.23] * 3}, "thirdperson_righthand": {"rotation": [30, 160, 0], "translation": [0, 3, -2], "scale": [.23] * 3}}})
    bs(name, {"variants": {f"facing={f},part={p}": turned(f"{name}_{p}", y) for f, y in TURN.items() for p in ("head", "foot")}})
    NAMES[name] = shown


def swing(e, how):
    """Tourne une boite sans rotation de modele : ``z`` couche l'axe vertical vers le nord, ``x`` vers l'est."""
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]; tex = e["faces"]["north"]["texture"][1:]
    return box([x0, z0, 16 - y1], [x1, z1, 16 - y0], tex) if how == "z" else box([y0, 16 - x1, z0], [y1, 16 - x0, z1], tex)


def pipes():
    tex = {"pipe": "engine_pipe", "flange": "engine_pipe_flange", "soot": "engine_pipe_soot", "particle": "engine_pipe"}
    ends = lambda y0, y1: ring(y0, y1, 6, "flange", "flange")
    block("engine_pipe", tex, ring(0, 16, 5, "pipe", "soot") + ends(.01, 1) + ends(15, 15.99))
    bs("engine_pipe", {"variants": {"axis=y": turned("engine_pipe"), "axis=z": turned("engine_pipe", x=90), "axis=x": turned("engine_pipe", 90, 90)}})
    item("engine_pipe"); NAMES["engine_pipe"] = "Engine Pipe"
    # coude nord et haut : deux bras et une rotule, avec un pan coupe dehors et un collier au pli
    up = ring(7, 16, 5, "pipe", "soot") + ends(15, 15.99)
    joint = [box([3, 5, 5], [13, 13, 13], "pipe"), box([4.5, 3, 3], [11.5, 13, 11.5], "pipe"), box([4.5, 4.5, 4.5], [11.5, 11.5, 13], "pipe"), box([3, 4, 4], [13, 12, 12], "pipe"),
             box([2.5, 6, 6], [13.5, 10, 10], "flange")]
    bend = up + [swing(e, "z") for e in up] + joint
    block("engine_pipe_elbow", tex, bend); block("engine_pipe_elbow_side", tex, [swing(e, "x") for e in bend])
    states = {}
    for f, y in TURN.items():
        states[f"facing={f},turn=up"] = turned("engine_pipe_elbow", y); states[f"facing={f},turn=down"] = turned("engine_pipe_elbow", (y + 180) % 360, 180)
        states[f"facing={f},turn=side"] = turned("engine_pipe_elbow_side", y)
    bs("engine_pipe_elbow", {"variants": states}); item("engine_pipe_elbow"); NAMES["engine_pipe_elbow"] = "Engine Pipe Elbow"
    # sortie coiffee : bouche evasee pleine de suie, quatre montants, chapeau a trois etages
    cap = ring(0, 8, 5, "pipe", "soot") + ends(.01, 1) + ring(7, 8.5, 6, "flange", "soot") + [box([8 + a - .75, 8, 8 + c - .75], [8 + a + .75, 12, 8 + c + .75], "flange") for a, c in ((-4, -4), (4, -4), (-4, 4), (4, 4))]
    cap += ring(11.5, 12.5, 7.4, "flange", "soot") + ring(12.5, 13.7, 6, "pipe", "pipe") + ring(13.7, 14.8, 3.8, "pipe", "pipe") + [box([7, 14.8, 7], [9, 16, 9], "flange")]
    block("engine_pipe_cap", tex, cap)
    bs("engine_pipe_cap", {"variants": {"": turned("engine_pipe_cap")}}); item("engine_pipe_cap"); NAMES["engine_pipe_cap"] = "Engine Pipe Cap"


def stool():
    """Trois sieges tires au hasard : tabouret a quatre pieds, tonnelet coupe, petite caisse. Coussin de toile ficele."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "beam": "castaway_crate_beam", "brass": "castaway_brass", "rope": "rigging_rope"}
    legs = [box([a, 0, c], [a + 1.8, 7, c + 1.8], "wood") for a in (3, 11.2) for c in (3, 11.2)] + [box([4.8, 2.5, 3.4], [11.2, 3.7, 4.4], "wood"), box([4.8, 2.5, 11.6], [11.2, 3.7, 12.6], "wood"), box([3.4, 3.5, 4.8], [4.4, 4.7, 11.2], "wood"), box([11.6, 3.5, 4.8], [12.6, 4.7, 11.2], "wood")]
    kinds = [("violet_linen", legs + [box([2.5, 7, 2.5], [13.5, 8.2, 13.5], "drift")] + pad(8.2, 5)),
             ("cream_linen", ring(0, 7.5, 5, "wood", "wood") + ring(1.5, 2.5, 5.4, "brass", "brass") + ring(5.5, 6.5, 5.4, "brass", "brass") + pad(7.5, 5)),
             ("amber_linen", [box([3, .4, 3], [13, 7.6, 13], "drift")] + [box([a, 0, c], [a + 2, 8, c + 2], "beam") for a in (2.6, 11.4) for c in (2.6, 11.4)] + pad(8, 5.2))]
    for i, (cloth, e) in enumerate(kinds): block(f"castaway_stool_{i}", {**tex, "cloth": cloth, "particle": "castaway_barrel_side"}, e)
    bs("castaway_stool", {"variants": {"": [turned(f"castaway_stool_{i}", y) for i in range(3) for y in (0, 90)]}})
    item("castaway_stool", b("castaway_stool_0")); NAMES["castaway_stool"] = "Castaway Stool"


def pad(y, r):
    return [box([8 - r, y, 8 - r + .6], [8 + r, y + 1.6, 8 + r - .6], "cloth"), box([8 - r + .6, y, 8 - r], [8 + r - .6, y + 1.55, 8 + r], "cloth"), box([8 - r + 1, y + 1.6, 8 - r + 1], [8 + r - 1, y + 2.2, 8 + r - 1], "cloth"),
            box([8 - r - .2, y + .4, 7.5], [8 + r + .2, y + 1.1, 8.5], "rope"), box([7.5, y + .4, 8 - r - .2], [8.5, y + 1.1, 8 + r + .2], "rope")]


def joined(name, middle, edge, corner, tex, shown):
    """Bloc qui se soude a ses voisins : milieu toujours, bord sur les cotes libres, coin entre deux cotes libres (modeles faits pour le nord et le nord-ouest)."""
    sides = ["north", "east", "south", "west"]; parts = []
    for i, e in enumerate(middle): block(f"{name}_{i}", {**tex, "top": f"{name}_{i}", "particle": f"{name}_0"}, e)
    parts.append({"apply": [turned(f"{name}_{i}") for i in range(len(middle))]})
    block(f"{name}_edge", {**tex, "particle": f"{name}_0"}, edge)
    if corner: block(f"{name}_corner", {**tex, "particle": f"{name}_0"}, corner)
    for k, side in enumerate(sides):
        parts.append({"when": {side: "false"}, "apply": turned(f"{name}_edge", 90 * k)})
        if corner: parts.append({"when": {side: "false", sides[k - 1]: "false"}, "apply": turned(f"{name}_corner", 90 * k)})
    bs(name, {"multipart": parts}); NAMES[name] = shown
    # objet : le bloc seul, ses quatre bords compris
    spin = lambda e, k: e if k == 0 else spin(quarter(e), k - 1)
    whole = middle[0] + [spin(e, k) for k in range(4) for e in edge + (corner or [])]
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in {**tex, "top": f"{name}_0"}.items()}, "elements": whole})


def quarter(e):
    """Quart de tour horaire vu de dessus, comme y=90 dans un blockstate."""
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]; f = e["faces"]
    return {**e, "from": [16 - z1, y0, x0], "to": [16 - z0, y1, x1], "faces": {"east": f["north"], "south": f["east"], "west": f["south"], "north": f["west"], "up": {**f["up"], "rotation": 90}, "down": {**f["down"], "rotation": 270}}}


def furniture():
    stool()
    wood = {"wood": "castaway_barrel_side", "beam": "castaway_crate_beam", "drift": "castaway_crate_planks", "brass": "castaway_brass", "rope": "rigging_rope"}
    # table : le plateau file d'un bloc a l'autre ; chant, tabliers et pieds seulement au bord de l'ensemble
    joined("castaway_table", [[box([0, 13.5, 0], [16, 15.5, 16], "top")] for _ in range(3)],
           [box([0, 13.2, -.3], [16, 15.8, .9], "wood"), box([0, 11, 1.8], [16, 13.5, 3], "wood")],
           [box([1.4, 0, 1.4], [4.2, 13.5, 4.2], "wood"), box([1.1, 10.2, 1.1], [4.5, 11.6, 4.5], "rope"), box([-.5, 13, -.5], [2.4, 16, 2.4], "brass"), box([1.1, 0, 1.1], [4.5, 1.2, 4.5], "brass")], wood, "Castaway Table")
    # tapis : ourlet et franges au bord ; les franges depassent sur le bloc voisin
    for name, shown in (("canvas_rug", "Canvas Rug"), ("canvas_rug_violet", "Violet Canvas Rug"), ("canvas_rug_amber", "Amber Canvas Rug")):
        hem = box([0, .05, .02], [16, 1.05, 2], "hem"); hem["faces"]["up"]["uv"] = [0, 0, 16, 3]
        for f in ("north", "south", "east", "west"): hem["faces"][f]["uv"] = [0, 1, 16, 2]
        fringe = box([0, 0, -1.6], [16, .3, .02], "hem"); fringe["faces"]["up"]["uv"] = [0, 4, 16, 6]
        joined(name, [[box([0, 0, 0], [16, .9, 16], "top")] for _ in range(3)], [hem, fringe], None, {"hem": f"{name}_hem"}, shown)
    shelf(wood); stove(); lamp(); counter(wood); curtain()


def facing(name, shown, extra="", models=None):
    """Blockstate oriente ; ``models`` : une liste au hasard, ou un dictionnaire par valeur de la propriete ``extra``."""
    pick = lambda v, y: [turned(m, y) for m in v] if isinstance(v, list) else turned(v, y)
    if extra: bs(name, {"variants": {f"facing={f},{extra}={k}": pick(m, y) for f, y in TURN.items() for k, m in models.items()}})
    else: bs(name, {"variants": {f"facing={f}": pick(models or name, y) for f, y in TURN.items()}})
    NAMES[name] = shown


def shelf(wood):
    """Etagere au mur (dos au sud) : deux planches sur des liens de corde ; bocaux, livres ou outils."""
    tex = {**wood, "books": "castaway_books", "berries": "castaway_jar_berries", "oil": "castaway_jar_oil", "roots": "castaway_jar_roots", "iron": "castaway_iron", "cloth": "violet_linen", "particle": "castaway_crate_planks"}
    base = [box([.5, y, 9], [15.5, y + 1.2, 16], "drift") for y in (1.5, 9)] + [box([a, 0, 14.6], [a + 1.6, 16, 16], "wood") for a in (1.5, 12.9)] + [box([a, y - .4, 9.2], [a + 1, y + 1.6, 10.4], "rope") for a in (1.8, 13.2) for y in (1.5, 9)] + [box([a + .1, 2.7, 9.4], [a + .9, 9, 10.2], "rope") for a in (1.8, 13.2)]
    def jar(x, y, fill, h=4.2): return [box([x, y, 11], [x + 3, y + h, 14], fill), box([x + .4, y + h, 11.4], [x + 2.6, y + h + .8, 13.6], "drift")]
    books = lambda x0, x1, y, h: [box([x0, y, 10.8], [x1, y + h, 14.6], "books", "cloth")]
    kinds = [jar(3, 10.2, "berries") + jar(6.8, 10.2, "oil", 3.4) + jar(10.4, 10.2, "roots", 4.6) + books(3.4, 9.4, 2.7, 5) + jar(10, 2.7, "berries", 3.6),
             books(3, 11, 10.2, 5) + [box([11.4, 10.2, 11], [13, 11.6, 14.4], "brass"), box([3.2, 2.7, 10.6], [8.4, 5.2, 14.6], "cloth"), box([3.6, 5.2, 11], [8, 6.6, 14.2], "rope")] + jar(9.8, 2.7, "oil", 4),
             [box([3, 10.2, 10.6], [8.4, 14, 14.6], "beam"), box([3.4, 14, 11.2], [4.2, 15.6, 12], "iron"), box([5.4, 13.8, 12.4], [6.4, 15.9, 13.4], "drift"), box([7, 14, 11.4], [7.8, 15.2, 12.2], "brass")] + jar(10, 10.2, "roots", 4)
             + [box([3.6, 2.7, 11.6], [11.4, 3.8, 12.8], "drift"), box([10.6, 2.7, 10.4], [12.8, 5, 14], "iron"), box([4, 3.8, 12.6], [7, 6.4, 14.4], "brass")]]
    for i, e in enumerate(kinds): block(f"castaway_shelf_{i}", tex, base + e)
    facing("castaway_shelf", "Castaway Shelf", models=[f"castaway_shelf_{i}" for i in range(3)]); item("castaway_shelf", b("castaway_shelf_0"))


def stove():
    """Poele fait d'un bout de moteur : fut octogonal, porte au nord, collier au rayon d'engine_pipe pour y poser le tuyau."""
    for lit in (True, False):
        tex = {"pipe": "engine_pipe", "flange": "engine_pipe_flange", "iron": "castaway_iron", "fire": "castaway_stove_fire" if lit else "castaway_stove_ash", "soot": "engine_pipe_soot", "particle": "engine_pipe"}
        e = [box([a, 0, c], [a + 2, 2.6, c + 2], "iron") for a in (2.5, 11.5) for c in (2.5, 11.5)] + ring(2, 11.5, 6.4, "pipe", "iron") + ring(2, 3.2, 7, "flange", "flange") + ring(11, 12.6, 7.2, "flange", "iron")
        e += ring(12.6, 16, 5, "pipe", "soot") + ring(12.6, 13.6, 5.6, "flange", "flange") + ring(15, 15.99, 6, "flange", "flange")
        e += [box([4, 4, 1], [12, 10.4, 2.4], "iron")]
        f = box([5, 5, .8], [11, 9.4, 1.1], "fire"); f["faces"]["north"]["uv"] = [2, 5, 14, 14]
        if lit: f["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        e += [f] + [box([a, 4.8, .4], [a + .7, 9.6, .9], "iron") for a in (6.3, 7.65, 9)] + [box([4.2, 6.6, .2], [5, 8, 1], "flange"), box([11.2, 5, .6], [12, 6, 1.4], "flange"), box([11.2, 8.4, .6], [12, 9.4, 1.4], "flange")]
        e += [box([4, 2.4, .2], [12, 3.2, 2.5], "flange")]
        block("castaway_stove" + ("_lit" if lit else ""), tex, e)
    facing("castaway_stove", "Castaway Stove", "lit", {"true": "castaway_stove_lit", "false": "castaway_stove"}); item("castaway_stove", b("castaway_stove_lit"))


def lamp():
    """Lampe a huile : reservoir de laiton, verre ambre plein de lumiere, chapeau, anse ; pendue, elle remonte sous son cordage."""
    tex = {"brass": "castaway_brass", "glow": "castaway_lamp_glow", "rope": "rigging_rope", "pipe": "engine_pipe", "particle": "castaway_brass"}
    def body(d):
        g = [box([5.4, d + 3, 5.4], [10.6, d + 8.2, 10.6], "glow"), box([5.9, d + 8.2, 5.9], [10.1, d + 9, 10.1], "glow")]
        for e in g:
            e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
            for f in ("north", "south", "east", "west"): e["faces"][f]["uv"] = [3, 3, 13, 14] if e is g[0] else [5, 2, 11, 3]
        return g + [box([4.6, d, 4.6], [11.4, d + 1.2, 11.4], "brass"), box([5, d + 1.2, 5], [11, d + 2.6, 11], "pipe"), box([4.8, d + 2.4, 4.8], [11.2, d + 3.1, 11.2], "brass"), box([5, d + 9, 5], [11, d + 9.8, 11], "brass"), box([6.2, d + 9.8, 6.2], [9.8, d + 11, 9.8], "pipe")] \
            + [box([a, d + 3, c], [a + .8, d + 9, c + .8], "brass") for a in (4.9, 10.3) for c in (4.9, 10.3)]
    block("castaway_lamp", tex, body(0) + [box([4, 8, 7.6], [4.8, 12.6, 8.4], "brass"), box([11.2, 8, 7.6], [12, 12.6, 8.4], "brass"), box([4, 12.6, 7.6], [12, 13.4, 8.4], "brass")])
    block("castaway_lamp_hanging", tex, body(1.5) + [box([7.3, 12.5, 7.3], [8.7, 16, 8.7], "rope"), box([6.6, 12.3, 6.6], [9.4, 13.2, 9.4], "brass")])
    bs("castaway_lamp", {"variants": {f"hanging={h}": turned("castaway_lamp" + ("_hanging" if h == "true" else "")) for h in ("true", "false")}})
    item("castaway_lamp"); NAMES["castaway_lamp"] = "Castaway Oil Lamp"


def counter(wood):
    front = box([0, 1.5, 2], [16, 13.5, 3], "front"); front["faces"]["north"]["uv"] = [0, 0, 16, 16]
    e = [front, box([0, 1.5, 3], [16, 13.5, 16], "wood"), box([0, 0, 3.5], [16, 1.5, 16], "wood"), box([0, 13.5, .5], [16, 16, 16], "drift"), box([0, 13.3, .2], [16, 14.3, .8], "brass")]
    e += [box([a, 9.6, 1.2], [a + 2.4, 10.4, 2], "brass") for a in (2.8, 10.8)]
    block("castaway_counter", {**wood, "front": "castaway_counter_front", "particle": "castaway_crate_planks"}, e)
    facing("castaway_counter", "Castaway Counter"); item("castaway_counter")


def curtain():
    """Rideau au milieu du bloc : plis en accordeon, tringle de corde en haut de la colonne, ourlet violet en bas ; ouvert, il se range a gauche."""
    tex = {"cloth": "cream_linen", "hem": "violet_linen", "rope": "rigging_rope", "brass": "castaway_brass", "particle": "cream_linen"}
    def cloth(shut, low, high):
        e = []; n, w = (8, 2) if shut else (4, 1.1)
        for k in range(n): e.append(box([k * w, low, 7.1 + 1.1 * (k % 2)], [(k + 1) * w, high, 8.1 + 1.1 * (k % 2) + (0 if shut else .5)], "cloth", shift=(k * 3, 0)))
        return e
    rod = [box([0, 13.6, 7.2], [16, 15.2, 8.8], "rope")]
    hem = lambda shut: [{**box([e["from"][0], 0, e["from"][2] - .15], [e["to"][0], 2.2, e["to"][2] + .15], "hem")} for e in cloth(shut, 0, 2)]
    tie = [box([-.1, 6, 6.8], [4.8, 7.4, 10], "hem")]
    states = {}
    for o in (False, True):
        for top in (True, False):
            for foot in (True, False):
                name = f"canvas_curtain{'_open' if o else ''}{'_top' if top else ''}{'_foot' if foot else ''}"
                e = cloth(not o, .6 if foot else 0, 14.4 if top else 16) + (rod if top else []) + (hem(not o) if foot else []) + (tie if o and foot else [])
                if top: e += [box([a, 13.3, 7], [a + .8, 15.5, 9], "brass") for a in ((1, 5, 9, 13) if not o else (.4, 1.8, 3.2))]
                block(name, tex, e)
                for f, y in TURN.items(): states[f"facing={f},foot={str(foot).lower()},open={str(o).lower()},top={str(top).lower()}"] = turned(name, y)
    bs("canvas_curtain", {"variants": states}); item("canvas_curtain", b("canvas_curtain_top_foot")); NAMES["canvas_curtain"] = "Canvas Curtain"


def glowing(e):
    return {**e, "neoforge_data": {"block_light": 15, "sky_light": 15}}


def hearth():
    """Atre ouvert face au nord : sole de pierre, plaque de fond, hotte de cuivre qui file d'un bloc a l'autre ; joues de pierre aux bouts libres."""
    tex = {"stone": "cobbled_riftstone", "iron": "castaway_iron", "hood": "engine_pipe", "flange": "engine_pipe_flange", "soot": "engine_pipe_soot", "brass": "castaway_brass", "wood": "castaway_barrel_side",
           "end": "castaway_hearth_log_end", "flame": "castaway_hearth_flame", "particle": "cobbled_riftstone"}
    core = [box([0, 0, 1], [16, 1.6, 16], "stone"), box([0, 1.6, 14], [16, 12.4, 16], "soot"), box([0, 1.6, 13.6], [16, 2.6, 14], "iron"),
            box([0, 12.4, .4], [16, 13.6, 16], "flange", "soot"), box([0, 13.6, 1.2], [16, 14.8, 16], "hood"), box([0, 14.8, 2], [16, 16, 16], "hood"), box([0, 15.2, 1.7], [16, 16, 2.2], "flange")]
    core += [box([a, 12.6, .1], [a + 1, 13.4, .5], "brass") for a in (1.5, 5.5, 9.5, 13.5)]
    # chenets : deux membrures courbes coiffees de laiton
    for a in (3, 11.8):
        core += [box([a, 1.6, 3], [a + 1.2, 2.6, 13], "iron"), box([a - .3, 1.6, 2], [a + 1.5, 3.4, 3.4], "wood"), box([a - .2, 3.2, 1.5], [a + 1.4, 5.4, 2.8], "wood"), box([a - .1, 5.2, 1.9], [a + 1.3, 7, 3.1], "wood"), box([a - .4, 6.8, 1.9], [a + 1.6, 8.3, 3.5], "brass")]
    def wood(burnt):
        def l(p, q): return box(p, q, "log")
        logs = [l([1, 2.6, 5], [15, 5.2, 7.6]), l([2, 2.6, 9], [14.5, 5, 11.4])] + ([] if burnt else [l([2.8, 5, 6.8], [13.4, 7.2, 9])])
        for e in logs:
            for f in ("east", "west"): e["faces"][f] = {"uv": [0, 0, 16, 16], "texture": "#end"}
        return logs + [box([1.5, 1.6, 4], [14.5, 2.4, 13], "bed")]
    fire = wood(False); fire[-1] = glowing(fire[-1])
    for z, turn in ((8, 0), (8.01, 45), (8.02, -45)):
        e = box([1, 3.4, z], [15, 13.4, z], "flame"); e["faces"] = {f: {"uv": [1, 4, 15, 16], "texture": "#flame"} for f in ("north", "south")}; e["shade"] = False
        if turn: e["from"][0], e["to"][0] = 3.4, 12.6; e["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": turn}
        fire.append(glowing(e))
    block("castaway_hearth_core", tex, core)
    block("castaway_hearth_lit", {**tex, "log": "castaway_hearth_log", "bed": "castaway_hearth_embers"}, fire, render_type="minecraft:cutout")
    block("castaway_hearth_out", {**tex, "log": "castaway_hearth_log_burnt", "bed": "castaway_hearth_ash"}, wood(True))
    cheek = lambda a: [box([a, 1.6, 1.4], [a + 2, 12.4, 14], "stone"), box([a - .02, 11.4, 1], [a + 2.02, 12.4, 2.6], "flange")]
    block("castaway_hearth_left", tex, cheek(14)); block("castaway_hearth_right", tex, cheek(0))
    parts = []
    for f, y in TURN.items():
        parts.append({"when": {"facing": f}, "apply": turned("castaway_hearth_core", y)})
        for v, m in (("true", "lit"), ("false", "out")): parts.append({"when": {"facing": f, "lit": v}, "apply": turned(f"castaway_hearth_{m}", y)})
        for side in ("left", "right"): parts.append({"when": {"facing": f, side: "false"}, "apply": turned(f"castaway_hearth_{side}", y)})
    bs("castaway_hearth", {"multipart": parts}); NAMES["castaway_hearth"] = "Castaway Hearth"
    write(ASSETS / "models/item/castaway_hearth.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {k: b(t) for k, t in {**tex, "log": "castaway_hearth_log", "bed": "castaway_hearth_embers"}.items()}, "elements": core + fire + cheek(14) + cheek(0)})
    write(ASSETS / "textures/block/castaway_hearth_flame.png.mcmeta", {"animation": {"frametime": 2}})


def hammock():
    """Hamac entre deux potences, tete au nord : la toile creuse au milieu du lit et remonte vers les anneaux."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "canvas": "airship_canvas_0", "band": "amber_linen", "rope": "rigging_rope", "blanket": "violet_linen", "pillow": "cream_linen", "brass": "castaway_brass", "particle": "airship_canvas_0"}
    halves = {}
    for part in ("head", "foot"):
        head = part == "head"
        flip = lambda a, c: ([a[0], a[1], 16 - c[2]], [c[0], c[1], 16 - a[2]]) if not head else (a, c)
        q = lambda a, c, t, s=(0, 0): box(*map(list, flip(a, c)), t, shift=s)
        e = [q([7, 0, 0], [9, 16, 2], "wood"), q([1.5, 0, .2], [14.5, 1.6, 1.8], "wood"), q([7.2, 0, 1.8], [8.8, 1.4, 6], "wood"), q([6.6, 13.2, -.3], [9.4, 14.8, 2.3], "rope"), q([7.4, 13.4, 2], [8.6, 14.6, 3.4], "brass")]
        e += [q([a, 1.4, .5], [a + 1.4, 5, 1.6], "wood") for a in (5.7, 8.9)]
        e += [q([2.6, 11.7, 4.4], [13.4, 12.7, 5.4], "drift")]                                       # barre d'ecartement
        for k, w in enumerate((1.6, 3, 4.6)):                                                         # araignee de corde
            for s in (-1, 1): e.append(q([8 + s * w - .4, 13.4 - .45 * k, 2.6 + .7 * k], [8 + s * w + .4, 14 - .45 * k, 3.7 + .7 * k], "rope"))
        for k, (z0, z1, y0) in enumerate(((5, 7, 11), (7, 9, 9.8), (9, 11.5, 8.7), (11.5, 14, 7.8), (14, 16, 7.3))):
            t = "canvas"; h = 1.2
            e += [q([4.2, y0, z0], [11.8, y0 + h, z1], t), q([2.2, y0 + .9, z0], [4.4, y0 + h + 1.1, z1], t), q([11.6, y0 + .9, z0], [13.8, y0 + h + 1.1, z1], t), q([1.2, y0 + 1.9, z0], [2.4, y0 + 3.6, z1], "band"), q([13.6, y0 + 1.9, z0], [14.8, y0 + 3.6, z1], "band")]
        if head: e += [q([3.6, 10.4, 7.4], [12.4, 12.2, 11], "pillow"), q([4.2, 12, 8], [11.8, 12.7, 10.4], "pillow"), q([2.3, 8.6, 13.2], [13.7, 10, 16], "blanket"), q([2.2, 9.2, 12.4], [13.8, 10.9, 14], "blanket")]
        else: e += [q([2.3, y0, z0], [13.7, y0 + 1.4, z1], "blanket") for z0, z1, y0 in ((14, 16, 8.6), (11.5, 14, 9), (9, 11.5, 9.9))] + [q([14.4, 5, 10.4], [15.4, 11.3, 15], "blanket"), q([13.4, 10.3, 10.4], [15.4, 11.4, 15], "blanket")]
        halves[part] = e; block(f"castaway_hammock_{part}", tex, e)
    whole = [{**e, "from": [*e["from"][:2], max(-16, e["from"][2] - 16)], "to": [*e["to"][:2], e["to"][2] - 16]} for e in halves["head"]] + halves["foot"]
    ref = json.loads((ASSETS / "models/item/castaway_bunk.json").read_text(encoding="utf-8"))
    write(ASSETS / "models/item/castaway_hammock.json", {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in tex.items()}, "elements": whole, "display": {**ref["display"], "gui": {"rotation": [30, 160, 0], "translation": [2, 1.5, 0], "scale": [.46] * 3}}})
    bs("castaway_hammock", {"variants": {f"facing={f},part={p}": turned(f"castaway_hammock_{p}", y) for f, y in TURN.items() for p in ("head", "foot")}}); NAMES["castaway_hammock"] = "Castaway Hammock"


def wheel(cy, z, broken=False):
    """Roue a huit rayons dans le plan z, octogone de deux carres tournes de 45 degres ; cassee, il manque un bout de jante et deux poignees."""
    e = []; o = [8, cy, z + 1]
    for diag in (False, True):
        turn = {"origin": o, "axis": "z", "angle": 45} if diag else None; d = .04 if diag else 0
        for k, (a, c) in enumerate((([5.1, cy + 6, z - d], [10.9, cy + 7.8, z + 2 + d]), ([5.1, cy - 7.8, z - d], [10.9, cy - 6, z + 2 + d]), ([.2, cy - 2.9, z - d], [2, cy + 2.9, z + 2 + d]), ([14, cy - 2.9, z - d], [15.8, cy + 2.9, z + 2 + d]))):
            if broken and diag and k == 0: continue
            e.append(box(a, c, "wood", turn=turn))
            m = [(p + q) / 2 for p, q in zip(a, c)]; e.append(box([m[0] - 1.1, m[1] - 1.1, z - .3], [m[0] + 1.1, m[1] + 1.1, z + 2.3], "brass", turn=turn))
        lo, hi = -9.8, 9.8; cut = 4 if broken and diag else hi
        for a, c in (([7.4, cy + lo, z + .4], [8.6, cy + cut, z + 1.6]), ([8 + (lo if not broken else -7 if diag else lo), cy - .6, z + .45], [8 + hi, cy + .6, z + 1.55])): e.append(box(a, c, "drift", turn=turn))
        for s in (-1, 1):
            if not (broken and diag and s == 1): e.append(box([7.1, cy + s * 9 - 1, z + .1], [8.9, cy + s * 9 + 1, z + 1.9], "wood", turn=turn))
            if not (broken and diag and s == -1): e.append(box([8 + s * 9 - 1, cy - .9, z + .1], [8 + s * 9 + 1, cy + .9, z + 1.9], "wood", turn=turn))
    return e + [box([6, cy - 2, z - .5], [10, cy + 2, z + 2.5], "brass"), box([6.9, cy - 1.1, z - 1.1], [9.1, cy + 1.1, z - .4], "pipe")]


def helm():
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "brass": "castaway_brass", "pipe": "engine_pipe", "iron": "castaway_iron", "rope": "rigging_rope", "particle": "castaway_barrel_side"}
    stand = lambda top: [box([2.5, 0, 5], [13.5, 1.6, 15.5], "wood"), box([3.5, 1.6, 6], [12.5, 2.8, 14.5], "brass"), box([5, 2.8, 7], [11, top, 13.5], "wood"), box([4.6, 5, 6.7], [11.4, 6, 13.8], "brass")]
    block("ship_wheel_stand", tex, stand(14) + [box([4.4, 14, 6.4], [11.6, 15.6, 14], "brass"), box([5.4, 15.6, 7.6], [10.6, 16.4, 13], "pipe"), box([7, 11, 3.6], [9, 13, 7], "iron")])
    block("ship_wheel_wheel", tex, wheel(12, 2))
    # cassee : fut etete, moyeu nu, corde qui pend, roue tombee contre lui
    block("ship_wheel_stump", tex, stand(12) + [box([5.2, 12, 7.2], [7.4, 14.6, 13.2], "wood"), box([8.8, 12, 9], [10.8, 13.4, 13.2], "wood"), box([7.4, 12, 10.6], [8.8, 13, 13], "wood"), box([7.2, 9, 5.4], [8.8, 10.6, 7], "iron"), box([10.8, 4, 9], [11.8, 11, 10], "rope"), box([10.6, 2.8, 8], [12.4, 3.6, 11], "rope")])
    block("ship_wheel_fallen", tex, wheel(8, 7, True), transform={"origin": "center", "rotation": [{"x": 24}, {"z": 14}], "translation": [0, .14, -.36]})
    parts = [{"when": {"facing": f, "broken": v}, "apply": turned(m, y)} for f, y in TURN.items() for v, ms in (("false", ("ship_wheel_stand", "ship_wheel_wheel")), ("true", ("ship_wheel_stump", "ship_wheel_fallen"))) for m in ms]
    bs("ship_wheel", {"multipart": parts}); NAMES["ship_wheel"] = "Ship Wheel"
    up = lambda k: {"rotation": [30, 215, 0], "translation": [0, -1.5, 0], "scale": [k] * 3}
    write(ASSETS / "models/item/ship_wheel.json", {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in tex.items()}, "elements": stand(14) + [box([4.4, 14, 6.4], [11.6, 15.6, 14], "brass"), box([7, 11, 3.6], [9, 13, 7], "iron")] + wheel(12, 2), "display": {"gui": up(.52)}})


def tube(cx, cy, r, z0, z1, tex, end):
    """Rouleau couche le long de z, bout carre rogne aux coins."""
    k = r * .6; e = [box([cx - r, cy - k, z0], [cx + r, cy + k, z1], tex), box([cx - k, cy - r, z0 + .02], [cx + k, cy + r, z1], tex)]
    for g in e:
        w, h = [(g["to"][i] - g["from"][i]) / (2 * r) * 8 for i in (0, 1)]; g["faces"]["north"] = {"uv": [8 - w, 8 - h, 8 + w, 8 + h], "texture": "#" + end}
    return e


def rack():
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "beam": "castaway_crate_beam", "brass": "castaway_brass", "pipe": "engine_pipe", "canvas": "airship_canvas_0", "worn": "worn_airship_canvas_0", "violet": "violet_linen", "end": "chart_roll_end", "cap": "chart_case_end", "particle": "castaway_crate_planks"}
    base = [box([0, 0, 14.5], [16, 16, 16], "wood"), box([0, 0, 1], [1, 16, 14.5], "drift"), box([15, 0, 1], [16, 16, 14.5], "drift"), box([1, 0, 1], [15, 1, 14.5], "drift"), box([1, 15, 1], [15, 16, 14.5], "drift")]
    for angle in (45, -45):
        for off, half in ((-5.657, 5.2), (0, 10.6), (5.657, 5.2)):
            base.append(box([8 - half, 8 + off - .45, 2 + (.05 if angle < 0 else 0)], [8 + half, 8 + off + .45, 14.5], "drift", turn={"origin": [8, 8, 8], "axis": "z", "angle": angle}))
    base += [box([8 + a - .8, 8 + c - .8, 1.7], [8 + a + .8, 8 + c + .8, 2.3], "brass") for a, c in ((0, 0), (0, 7.2), (0, -7.2), (7.2, 0), (-7.2, 0))]
    roll = lambda cx, cy, z, t="canvas", tie=True: tube(cx, cy, 1.9, z, 14, t, "end") + ([box([cx - 2.1, cy - 1.3, z + 1.2], [cx + 2.1, cy + 1.3, z + 2.2], "violet"), box([cx - 1.3, cy - 2.1, z + 1.2], [cx + 1.3, cy + 2.1, z + 2.2], "violet")] if tie else [])
    case = lambda cx, cy, z: tube(cx, cy, 1.7, z, 14, "pipe", "cap") + tube(cx, cy, 2, z - .3, z + 1, "brass", "cap")
    kinds = [roll(8, 3.6, .6) + case(4, 7.6, 1.4) + roll(12, 7.6, 1.2, "worn", False) + roll(8, 11.6, -.4),
             case(8, 3.6, .8) + roll(4, 7.6, 0) + roll(8, 11.6, 1, "worn"),
             roll(8, 3.6, 1.5, "worn", False) + roll(12, 7.6, -.2) + case(8, 11.6, 1) + roll(4, 7.6, 2.6)]
    for i, e in enumerate(kinds): block(f"chart_rack_{i}", tex, base + e, ambientocclusion=False)
    facing("chart_rack", "Chart Rack", models=[f"chart_rack_{i}" for i in range(3)]); item("chart_rack", b("chart_rack_0"))


def instruments():
    """Petits appareils poses sur un meuble : compas dans son bac, barometre debout, porte-voix sur sa fourche."""
    tex = {"brass": "castaway_brass", "pipe": "engine_pipe", "wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "iron": "castaway_iron", "soot": "engine_pipe_soot", "compass": "brass_dial_compass", "meter": "brass_dial_barometer", "particle": "castaway_brass"}
    face = box([4.2, 5.4, 4.2], [11.8, 5.6, 11.8], "compass"); face["faces"] = {"up": {"uv": [0, 0, 16, 16], "texture": "#compass"}}
    compass = [box([3, 0, 3], [13, 1.4, 13], "wood")] + [box([a, 1.4, c], [a + 1.2, 6.6, c + 1.2], "wood") for a in (3, 11.8) for c in (3, 11.8)] + [box([2.8, 5.8, 3.2], [4.2, 7, 12.8], "wood"), box([11.8, 5.8, 3.2], [13.2, 7, 12.8], "wood"), box([4.2, 5.8, 2.8], [11.8, 7, 4.2], "wood"), box([4.2, 5.8, 11.8], [11.8, 7, 13.2], "wood")]
    compass += ring(1.8, 3.4, 3, "pipe", "pipe") + ring(3.2, 5.4, 4.2, "brass", "brass") + [face, box([7.4, 5.5, 2.4], [8.6, 7.4, 3.2], "brass"), box([7.4, 5.5, 12.8], [8.6, 7.4, 13.6], "brass")]
    disc = lambda r, z0, z1, t, end, cy=8.4: [swap for swap in ([box([8 - r, cy - r * .5, z0], [8 + r, cy + r * .5, z1], t, None), box([8 - r * .5, cy - r, z0 + .02], [8 + r * .5, cy + r, z1 - .02], t), box([8 - r * .78, cy - r * .78, z0 + .04], [8 + r * .78, cy + r * .78, z1 - .04], t)])]
    dial = disc(4.2, 5.3, 6, "meter", None)
    for e in dial:
        u0, u1, v0, v1 = [(e[k][i] - c) / 4.2 * 8 + 8 for i, c in ((0, 8), (1, 8.4)) for k in ("from", "to")]; e["faces"] = {"north": {"uv": [16 - u1, 16 - v1, 16 - u0, 16 - v0], "texture": "#meter"}}
    meter = [box([3.5, 0, 4.5], [12.5, 1.6, 12], "wood"), box([5, 1.6, 6.5], [11, 3.6, 10.5], "wood")] + disc(5, 5.6, 9.6, "brass", "brass") + dial + [box([7, 13.2, 6.6], [9, 14.4, 8.6], "pipe"), box([11, 2, 7], [12, 7, 8], "pipe"), box([6.8, .5, 4.2], [9.2, 1.2, 4.6], "brass")]
    horn = [box([5, 0, 5], [11, 1.4, 12], "wood"), box([7.2, 1.4, 8], [8.8, 5, 9.6], "iron"), box([5.6, 4.6, 8.2], [10.4, 5.4, 9.4], "iron")]
    for r, z0, z1, t in ((5, 1, 2, "brass"), (4.2, 2, 3.6, "pipe"), (3.3, 3.6, 5.6, "pipe"), (2.5, 5.6, 8.4, "pipe"), (1.8, 8.4, 12.4, "pipe"), (2.3, 12.4, 13.4, "brass")): horn += disc(r, z0, z1, t, t, 8)
    mouth = disc(4.1, .95, 1, "soot", None, 8)
    for e in mouth: e["faces"] = {"north": e["faces"]["north"]}
    horn += mouth + [box([7.4, 10, 8], [8.6, 11.2, 11.4], "brass")]
    for i, e in enumerate((compass, meter, horn)): block(f"brass_instrument_{i}", tex, e)
    facing("brass_instrument", "Brass Instrument", models=[f"brass_instrument_{i}" for i in range(3)]); item("brass_instrument", b("brass_instrument_0"))


def workbench():
    """Etabli : plateau epais, etau a gauche, outils pendus au tablier, plans etales, etagere basse."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_table_2", "plank": "castaway_crate_planks", "beam": "castaway_crate_beam", "brass": "castaway_brass", "pipe": "engine_pipe", "iron": "castaway_steel", "rope": "rigging_rope", "chart": "chart_sheet", "particle": "castaway_crate_planks"}
    e = [box([0, 12, 1], [16, 14, 16], "drift"), box([-.02, 11.8, .7], [16.02, 12.6, 1.3], "brass"), box([1, 9.6, 2], [15, 12, 3], "wood"), box([1, 3, 3], [15, 4.2, 15], "plank"), box([1, 4.2, 14], [15, 12, 15], "plank")]
    e += [box([a, 0, c], [a + 2.4, 12, c + 2.4], "wood") for a in (.6, 13) for c in (1.8, 13)] + [box([0, 14, 14.6], [16, 15.6, 16], "wood")]
    # etau (a la gauche de qui travaille : est quand la facade est au nord)
    e += [box([10.6, 14, 4], [14.4, 14.8, 9], "iron"), box([11.2, 14.8, 5.6], [13.8, 17.4, 7.6], "pipe"), box([10.8, 16, 5], [14.2, 18, 6.2], "iron"), box([10.8, 16, 2.2], [14.2, 18, 3.4], "iron"), box([11.6, 14.6, 1.8], [13.4, 16.2, 3.6], "pipe"), box([12, 15, -.4], [13, 16, 6], "brass"), box([10.4, 15.2, -.5], [14.6, 15.8, .1], "iron")]
    paper = box([2, 14, 4], [9, 14.15, 11], "chart"); paper["faces"]["up"]["uv"] = [6, 1, 16, 11]
    e += [paper, box([1.6, 14, 3.6], [2.6, 15, 11.4], "brass"), box([5, 14.15, 8.6], [8.4, 14.7, 9.4], "iron"), box([10, 14, 11], [13.6, 16.4, 14], "beam"), box([10.6, 16.4, 11.8], [11.4, 18, 12.6], "plank"), box([12.2, 16.2, 12.4], [13, 17.4, 13.2], "brass")]
    # pendus au tablier : marteau, scie, cle
    e += [box([10.2, 10.8, 1], [11, 11.6, 2], "brass"), box([10.2, 5, 1.2], [11, 10.8, 2], "plank"), box([9, 8.8, .9], [12.2, 10.4, 2], "iron")]
    e += [box([6.4, 10.4, 1], [7.2, 11.4, 2], "brass"), box([5.6, 8.6, 1.3], [8, 10.6, 2], "beam"), box([5.8, 4.4, 1.5], [7.6, 8.8, 1.9], "iron")]
    e += [box([3.8, 10.4, 1], [4.6, 11.4, 2], "brass"), box([3.8, 6, 1.4], [4.6, 10.4, 2], "pipe"), box([3.3, 5, 1.3], [5.1, 6.4, 2], "pipe"), box([3.3, 9.4, 1.3], [5.1, 10.4, 2], "pipe")]
    e += [box([3, 4.2, 6], [8, 8, 12], "beam")] + [box([a, 4.2, 6.5], [a + 2.6, 8.6, 9.1], "pipe") for a in (9.4,)] + [box([9.2, 8.2, 6.3], [12.2, 9, 9.3], "brass")]
    block("castaway_workbench", tex, e); facing("castaway_workbench", "Castaway Workbench"); item("castaway_workbench")


def scale():
    """Balance de marchand face au nord : fleau de laiton un peu penche, deux plateaux au bout de leurs cordes, poids sur le socle."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "brass": "castaway_brass", "pipe": "engine_pipe", "rope": "rigging_rope", "iron": "castaway_steel", "cloth": "violet_linen", "sack": "airship_canvas_0", "particle": "castaway_brass"}
    move = lambda e, dx: {**e, "from": [e["from"][0] + dx, *e["from"][1:]], "to": [e["to"][0] + dx, *e["to"][1:]]}
    e = [box([2.5, 0, 5], [13.5, 1.2, 12.5], "wood"), box([4.5, 1.2, 6], [11.5, 2.2, 11.5], "drift"), box([6.6, 2.2, 6.8], [9.4, 3.4, 9.6], "brass"), box([7.3, 3.4, 7.4], [8.7, 13, 8.8], "pipe"), box([6.9, 8, 7], [9.1, 9, 9.2], "brass")]
    e += [box([6.8, 12.2, 6.8], [9.2, 14.2, 9.4], "brass"), box([7.4, 14.2, 7.4], [8.6, 15.6, 8.8], "pipe"), box([7.7, 9, 6.5], [8.3, 12.6, 6.9], "iron")]
    e += [box([4.6, 12.6, 7.6], [6.9, 13.6, 8.6], "brass"), box([1.8, 12.1, 7.55], [4.8, 13.1, 8.65], "brass"), box([9.1, 12.9, 7.6], [11.4, 13.9, 8.6], "brass"), box([11.2, 13.4, 7.55], [14.2, 14.4, 8.65], "brass")]
    for dx, y in ((-5.4, 4), (5.4, 5.6)):
        e += [move(q, dx) for q in ring(y, y + .5, 2.2, "pipe", "pipe") + ring(y + .4, y + 1.1, 2.7, "brass", "pipe")]
        top = y + 8.2
        e += [box([8 + dx + a - .2, y + 1, 8 + c - .2], [8 + dx + a + .2, y + 4.6, 8 + c + .2], "rope") for a, c in ((-2.2, 0), (2.2, 0), (0, -2.2), (0, 2.2))]
        e += [box([8 + dx + a - .2, y + 4.5, 8 + c - .2], [8 + dx + a + .2, y + 6.8, 8 + c + .2], "rope") for a, c in ((-1.1, 0), (1.1, 0), (0, -1.1), (0, 1.1))]
        e += [box([8 + dx - 1.3, y + 4.3, 6.7], [8 + dx + 1.3, y + 4.7, 9.3], "brass"), box([8 + dx - .4, y + 6.6, 7.6], [8 + dx + .4, top, 8.4], "brass")]
    e += [box([1, 5, 6.6], [4.2, 7.2, 9.4], "sack"), box([1.6, 7.2, 7.1], [3.6, 8, 8.9], "sack"), box([1.5, 7, 7], [3.7, 7.4, 9], "rope"), box([12.4, 6.6, 7], [14, 8.6, 8.6], "iron"), box([12.9, 8.6, 7.5], [13.5, 9.1, 8.1], "iron")]
    e += [box([a, 2.2, 5.9], [a + w, 2.2 + h, 5.9 + w], t) for a, w, h, t in ((4.8, 1.5, 1.8, "iron"), (9.6, 1.2, 1.3, "iron"))]
    block("castaway_scale", tex, e); facing("castaway_scale", "Merchant's Scale"); item("castaway_scale")


def drying():
    """Bottes de simples : plans croises decoupes ; deux ou trois bottes par bloc, trois variantes au hasard."""
    tex = {**{f"h{k}": f"drying_herbs_{k}" for k in range(3)}, "peg": "castaway_brass", "rope": "rigging_rope", "particle": "drying_herbs_0"}
    def bunch(cx, cz, top, kind, w=9, h=11.5):
        e = []
        for angle in (45, -45):
            q = box([cx - w / 2, top - h, cz], [cx + w / 2, top, cz], f"h{kind}"); q["faces"] = {f: {"uv": [0, 0, 16, 16], "texture": f"#h{kind}"} for f in ("north", "south")}
            e.append({**q, "shade": False, "rotation": {"origin": [cx, 8, cz], "axis": "y", "angle": angle}})
        return e + [box([cx - 1, top - 2.9, cz - 1], [cx + 1, top - 1.4, cz + 1], "rope")]
    sets = (((3.8, 0, 0), (11.6, 1, -1.5)), ((3.2, 2, -1), (8.2, 0, .4), (13, 2, -.6)), ((4.4, 1, -.8), (12, 2, .2)))
    variants = {how: [] for how in ("wall", "ceiling", "line")}
    for i, group in enumerate(sets):
        for how, y, z in (("wall", 14.6, 12), ("ceiling", 15.4, 8), ("line", 21.6, 8)):
            e = [q for cx, k, dy in group for q in bunch(cx, z, y + dy, k)]
            for cx, k, dy in group:
                if how == "line": e += [box([cx - .7, y + dy - 1.5, 6.3], [cx + .7, 25.8, 7], "rope"), box([cx - .7, y + dy - 1.5, 9], [cx + .7, 25.8, 9.7], "rope"), box([cx - .7, 25.2, 6.3], [cx + .7, 25.9, 9.7], "rope")]
                elif how == "ceiling": e.append(box([cx - .4, y + dy - 1.5, z - .4], [cx + .4, 16, z + .4], "rope"))
                else: e += [box([cx - .5, 14.2, z - .5], [cx + .5, 15.2, 16], "peg"), box([cx - .4, y + dy - 1.5, z - .4], [cx + .4, 15.3, z + .4], "rope")]
            block(f"drying_herbs_{how}_{i}", tex, e, render_type="minecraft:cutout", ambientocclusion=False); variants[how].append(f"drying_herbs_{how}_{i}")
    bs("drying_herbs", {"variants": {f"facing={f},hang={how}": [turned(m, y) for m in ms] for f, y in TURN.items() for how, ms in variants.items()}})
    write(ASSETS / "models/item/drying_herbs.json", {"parent": "minecraft:item/generated", "textures": {"layer0": b("drying_herbs_0")}}); NAMES["drying_herbs"] = "Drying Herbs"


def bench():
    """Banc face au nord : la planche file d'un bloc a l'autre, un pied a chaque bout libre."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "beam": "castaway_crate_beam", "brass": "castaway_brass", "rope": "rigging_rope", "particle": "castaway_table_0"}
    seat = [box([0, 7, 3.5], [16, 8.6, 12.5], "top"), box([0, 5.4, 7.2], [16, 7, 8.8], "wood")]
    for i in range(3): block(f"castaway_bench_{i}", {**tex, "top": f"castaway_table_{i}"}, seat)
    def end(x):
        inner = lambda a, c: (x + a, x + c) if x == 0 else (16 - c, 16 - a)
        q = lambda a, c, y0, y1, z0, z1, t: box([inner(a, c)[0], y0, z0], [inner(a, c)[1], y1, z1], t)
        return [q(2.4, 4.4, 0, 7, 4.2, 6.4, "wood"), q(2.4, 4.4, 0, 7, 9.6, 11.8, "wood"), q(2.7, 4.1, 2, 3.4, 6.4, 9.6, "wood"), q(2, 4.8, 0, 1, 3.8, 12.2, "wood"),
                q(2.7, 4.1, 6.8, 8.95, 3.2, 12.8, "rope"), q(-.2, 1, 6.8, 8.8, 3.3, 5.2, "brass"), q(-.2, 1, 6.8, 8.8, 10.8, 12.7, "brass")]
    # north : la gauche de qui regarde la facade est a l'est
    block("castaway_bench_left", tex, end(16)); block("castaway_bench_right", tex, end(0)); parts = []
    for f, y in TURN.items():
        parts.append({"when": {"facing": f}, "apply": [turned(f"castaway_bench_{i}", y) for i in range(3)]})
        for side in ("left", "right"): parts.append({"when": {"facing": f, side: "false"}, "apply": turned(f"castaway_bench_{side}", y)})
    bs("castaway_bench", {"multipart": parts}); NAMES["castaway_bench"] = "Castaway Bench"
    write(ASSETS / "models/item/castaway_bench.json", {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in {**tex, "top": "castaway_table_0"}.items()}, "elements": seat + end(16) + end(0)})


def disc(cx, cy, r, z0, z1, tex, front=None):
    """Disque octogonal tourne vers le nord ; ``front`` : une image entiere etalee sur sa face."""
    e = [box([cx - r, cy - r * .42, z0], [cx + r, cy + r * .42, z1], tex), box([cx - r * .42, cy - r, z0 + .02], [cx + r * .42, cy + r, z1 - .02], tex), box([cx - r * .74, cy - r * .74, z0 + .04], [cx + r * .74, cy + r * .74, z1 - .04], tex)]
    if front:
        for q in e:
            u0, u1, v0, v1 = [round((q[k][i] - c) / r * 8 + 8, 3) for i, c in ((0, cx), (1, cy)) for k in ("from", "to")]; q["faces"]["north"] = {"uv": [16 - u1, 16 - v1, 16 - u0, 16 - v0], "texture": "#" + front}
    return e


def hoop(plane, c, r, w, t, tex):
    """Cerceau octogonal : quatre cotes droits et les memes tournes de 45 degres autour de la normale au ``plane``."""
    n = "xyz".index(plane); i, j = [k for k in range(3) if k != n]; h = r * .4142; e = []
    for turn in (False, True):
        for a, q in ((i, j), (j, i)):
            for s in (-1, 1):
                lo, hi = [0] * 3, [0] * 3; lo[n], hi[n] = c[n] - t / 2, c[n] + t / 2; lo[q], hi[q] = c[q] - h, c[q] + h; lo[a], hi[a] = sorted((c[a] + s * (r - w), c[a] + s * r))
                e.append(box(lo, hi, tex, turn={"origin": list(c), "axis": plane, "angle": 45} if turn else None))
    return e


def tall(name, tex, e, shown, states=None):
    """Meuble de deux blocs : le bas dessine tout, le haut est vide."""
    model(f"{name}_upper", {"textures": {"particle": b(tex["particle"])}}); variants = {}
    if states is None: block(name, tex, e, ambientocclusion=False)          # le dessin deborde sur le bloc du dessus : l'ombrage doux y serait noir
    for f, y in TURN.items():
        for k, m in (states or {"": name}).items():
            variants[f"facing={f},half=lower{k}"] = turned(m, y); variants[f"facing={f},half=upper{k}"] = turned(f"{name}_upper")
    bs(name, {"variants": variants}); NAMES[name] = shown


def tall_item(name, tex, e, scale=.4):
    show = lambda k, dy, turn=215: {"rotation": [30, turn, 0], "translation": [0, dy, 0], "scale": [k] * 3}
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in tex.items()}, "elements": e, "display": {"gui": show(scale, -3), "fixed": {"rotation": [0, 180, 0], "translation": [0, -4, 0], "scale": [.45] * 3}, "ground": {"translation": [0, 1, 0], "scale": [.22] * 3},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 0, 0], "scale": [.3] * 3}, "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -2, 0], "scale": [.3] * 3}}})


def signal():
    """Lampe-signal, deux blocs : gros tambour de laiton sur une fourche, lentille a echelons au nord, fentes de lumiere, cristal ambre au sommet."""
    c = 21
    def parts(lit):
        g = glowing if lit else lambda e: e
        e = ring(0, 1.6, 7, "wood", "wood") + ring(1.6, 2.8, 5.6, "brass", "brass") + ring(2.8, 9, 2.4, "pipe", "pipe") + ring(5, 6, 3, "brass", "brass") + ring(9, 10.6, 4, "brass", "brass")
        e += [box([-.4, 10.6, 6.4], [16.4, 12.2, 9.6], "brass")] + [box([a, 10.6, 6.6], [a + 1.6, c + 2.4, 9.4], "pipe") for a in (-.4, 14.8)] + [box([a, c - 1.6, 6.2], [a + 1.4, c + 1.6, 9.8], "brass") for a in (-1.2, 15.8)]
        e += disc(8, c, 6.6, 2.4, 12.6, "pipe") + disc(8, c, 7.6, .6, 2.6, "brass") + disc(8, c, 7.2, 8.6, 9.8, "brass") + disc(8, c, 5.4, 12.6, 14.2, "brass") + disc(8, c, 3, 14.2, 15.6, "pipe")
        eye = disc(8, c, 5.9, .2, .6, "beam", "beam"); e += [g(q) for q in eye] + [g(q) for q in disc(8, c, 3, -.6, .3, "beam", "beam")]
        e += [g(box([a, c - 3.2, 4.2 + 1.6 * k], [a + .2, c + 3.2, 4.8 + 1.6 * k], "beam")) for a in (1.3, 14.5) for k in range(3)]
        e += [box([6, c + 6.4, 4.4], [10, c + 7.6, 8.4], "brass"), g(box([6.7, c + 7.4, 5.1], [9.3, c + 9.6, 7.7], "gem")), box([6.3, c + 9.4, 4.7], [9.7, c + 10.4, 8.1], "brass"), box([14.8, 14, 10], [15.8, 15, 14.6], "drift")]
        return e
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "brass": "castaway_brass", "pipe": "engine_pipe", "beam": "signal_lamp_beam", "gem": "amber_crystal_block", "particle": "castaway_brass"}
    block("signal_lamp_lit", tex, parts(True), ambientocclusion=False); block("signal_lamp_off", {**tex, "beam": "telescope_lens"}, parts(False), ambientocclusion=False)
    tall("signal_lamp", tex, None, "Signal Lamp", {",lit=true": "signal_lamp_lit", ",lit=false": "signal_lamp_off"}); tall_item("signal_lamp", tex, parts(True))


def telescope():
    tex = {"tube": "telescope_enamel", "brass": "castaway_brass", "flange": "engine_pipe_flange", "soot": "engine_pipe_soot", "lens": "telescope_lens", "particle": "telescope_enamel"}
    tube = lambda y0, y1: ring(y0, y1, 7, "tube", "soot")
    block("telescope_tube", tex, tube(0, 16) + ring(.01, 1.4, 7.8, "brass", "brass") + ring(14.6, 15.99, 7.8, "brass", "brass"))
    bs("telescope_tube", {"variants": {"axis=y": turned("telescope_tube"), "axis=z": turned("telescope_tube", x=90), "axis=x": turned("telescope_tube", 90, 90)}}); item("telescope_tube"); NAMES["telescope_tube"] = "Telescope Tube"
    glass = ring(11.6, 13.4, 6.4, "brass", "lens")
    for q in glass:
        u0, u1, v0, v1 = [round((q[k][i] - 8) / 6.4 * 8 + 8, 3) for i in (0, 2) for k in ("from", "to")]; q["faces"] = {"up": {"uv": [max(0, u0), max(0, v0), min(16, u1), min(16, v1)], "texture": "#lens"}}
    lip = [e for e in hoop("y", [8, 13.5, 8], 8.4, 1.7, 5, "brass")]
    block("telescope_lens", tex, tube(0, 11.6) + ring(.01, 1.4, 7.8, "brass", "brass") + ring(7, 8.2, 7.5, "flange", "flange") + glass + lip)
    side = {"up": (0, 0), "down": (0, 180), "north": (0, 90), "south": (180, 90), "east": (90, 90), "west": (270, 90)}
    bs("telescope_lens", {"variants": {f"facing={f}": turned("telescope_lens", y, x) for f, (y, x) in side.items()}}); item("telescope_lens"); NAMES["telescope_lens"] = "Telescope Lens"


def armillary():
    """Sphere armillaire, deux blocs : trois cerceaux croises, ecliptique et axe penches, astre de cristal au centre."""
    c = [8, 20.5, 8]; tex = {"wood": "castaway_barrel_side", "brass": "castaway_brass", "pipe": "engine_pipe", "night": "telescope_enamel", "gem": "amber_crystal_block", "iron": "castaway_steel", "particle": "castaway_brass"}
    e = ring(0, 1.6, 6.4, "wood", "wood") + ring(1.6, 2.6, 5, "brass", "brass") + ring(2.6, 7, 1.8, "pipe", "pipe") + ring(4.2, 5.4, 2.6, "brass", "brass") + ring(7, 8.4, 3.2, "brass", "brass") + [box([7.2, 8.4, 7.2], [8.8, 11, 8.8], "pipe")]
    e += [box([a - .8, 7.4, 7.2], [a + .8, 12.4, 8.8], "pipe") for a in (3.4, 12.6)] + [box([3.4, 7.4, 7.4], [12.6, 8.4, 8.6], "brass")]
    e += hoop("z", c, 9.8, 1.1, 2, "brass") + hoop("x", c, 8.6, .9, 1.4, "pipe") + hoop("y", c, 10.6, 1.5, 1.2, "night") + hoop("y", [8, 25.4, 8], 6.4, .8, .8, "brass") + hoop("y", [8, 15.6, 8], 6.4, .8, .8, "brass")
    tilt = {"origin": c, "axis": "z", "angle": 22.5}; e += [box([7.6, 10.4, 7.6], [8.4, 30.6, 8.4], "iron", turn=tilt), box([7.1, 29.8, 7.1], [8.9, 31.4, 8.9], "brass", turn=tilt)]
    e += [glowing(box([5.8, 18.3, 5.8], [10.2, 22.7, 10.2], "gem")), glowing(box([6.4, 17.7, 6.4], [9.6, 23.3, 9.6], "gem")), box([12.4, 20, 9.4], [14, 21.6, 11], "night"), box([3, 18.6, 4.4], [4.2, 19.8, 5.6], "iron")]
    tall("armillary_sphere", tex, e, "Armillary Sphere"); tall_item("armillary_sphere", tex, e)


def gong():
    """Gong taille dans une helice : disque martele, quatre bouts de pales derriere, deux cordes, maillet pendu."""
    tex = {"disc": "propeller_gong_disc", "brass": "castaway_brass", "pipe": "engine_pipe", "rope": "rigging_rope", "drift": "castaway_crate_planks", "sack": "violet_linen", "particle": "propeller_gong_disc"}
    e = []
    for diag in (45, -45):
        turn = {"origin": [8, 6.5, 8], "axis": "z", "angle": diag}; d = .03 if diag > 0 else 0
        e += [box([8 + a, 4.4, 8.2 + d], [8 + c, 8.6, 9.2 + d], "drift", turn=turn) for a, c in ((-10.4, -5), (5, 10.4))] + [box([8 + a, 4.1, 8 + d], [8 + c, 8.9, 9.4 + d], "brass", turn=turn) for a, c in ((-11, -9.6), (9.6, 11))]
    e += disc(8, 6.5, 6.6, 7, 8.4, "pipe", "disc") + disc(8, 6.5, 2.2, 6.2, 7.2, "brass") + disc(8, 6.5, 3, 8.4, 9.6, "pipe")
    e += [box([a, 11, 7.2], [a + 1, 22.8, 8.2], "rope") for a in (3.6, 11.4)] + [box([a - .3, 10.6, 6.8], [a + 1.3, 12, 8.8], "brass") for a in (3.6, 11.4)] + [box([a - .2, 22.2, 6.2], [a + 1.2, 25.8, 9.8], "rope") for a in (3.6, 11.4)]
    e += [box([14.2, 3, 6.4], [15, 12.4, 7.2], "drift"), box([13.6, .8, 5.8], [15.6, 3.4, 7.8], "sack"), box([14.3, 12.2, 6.5], [14.9, 22.4, 7.1], "rope")]
    block("propeller_gong", tex, e, ambientocclusion=False); facing("propeller_gong", "Propeller Gong")
    write(ASSETS / "models/item/propeller_gong.json", {"parent": b("propeller_gong"), "display": {"gui": {"rotation": [15, 205, 0], "translation": [0, -2, 0], "scale": [.46] * 3}}})


def vane():
    """Girouette : petit dirigeable de laiton au bout d'un mat, le nez du cote ``facing`` ; quatre boules pour les points cardinaux."""
    tex = {"wood": "castaway_barrel_side", "brass": "castaway_brass", "pipe": "engine_pipe", "cloth": "violet_linen", "cream": "cream_linen", "iron": "castaway_steel", "particle": "castaway_brass"}
    e = ring(0, 1.2, 3.4, "wood", "wood") + ring(1.2, 2.2, 2.2, "brass", "brass") + [box([7.3, 2.2, 7.3], [8.7, 13.4, 8.7], "iron"), box([6.8, 10.6, 6.8], [9.2, 11.8, 9.2], "brass"), box([1.4, 5.6, 7.6], [14.6, 6.4, 8.4], "pipe"), box([7.6, 5.6, 1.4], [8.4, 6.4, 14.6], "pipe"), box([6.9, 5.1, 6.9], [9.1, 6.9, 9.1], "brass")]
    e += [box([8 + a - .9, 5.1, 8 + c - .9], [8 + a + .9, 6.9, 8 + c + .9], "brass") for a, c in ((-6.8, 0), (6.8, 0), (0, -6.8), (0, 6.8))]
    for z0, z1, r, t in ((-6.5, -5, 1.2, "brass"), (-5, -2.6, 2.4, "cream"), (-2.6, 1, 3.2, "cloth"), (1, 5, 3.5, "cream"), (5, 9, 3.4, "cloth"), (9, 12.6, 2.8, "cream"), (12.6, 15.4, 1.8, "brass")): e += disc(8, 18.6, r, z0, z1, t)
    e += [box([7.6, 20, 11.8], [8.4, 24, 16.6], "pipe"), box([7.6, 13.4, 11.8], [8.4, 17.4, 16.6], "pipe"), box([2.8, 18.2, 11.8], [13.2, 19, 16.6], "pipe"), box([6.6, 13.2, 2.4], [9.4, 15, 8.8], "wood"), box([6.3, 14.7, 2], [9.7, 15.3, 9.2], "brass")]
    e += [box([7.5, 18.1, -10.6], [8.5, 19.1, -6], "brass"), box([7.6, 17, -9.4], [8.4, 20.2, -8.2], "brass")]
    block("weather_vane", tex, e, ambientocclusion=False); facing("weather_vane", "Airship Weather Vane")
    write(ASSETS / "models/item/weather_vane.json", {"parent": b("weather_vane"), "display": {"gui": {"rotation": [20, 125, 0], "translation": [0, -2, 0], "scale": [.46] * 3}}})


def target():
    """Cible de toile tendue sur un cercle de tonneau, chevalet derriere ; la face est au nord."""
    tex = {"face": "castaway_target_face", "back": "worn_airship_canvas_0", "wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "rope": "rigging_rope", "brass": "castaway_brass", "particle": "castaway_target_face"}
    e = disc(8, 8.4, 7.4, 5, 8, "back", "face") + hoop("z", [8, 8.4, 6.6], 8, .9, 3.8, "wood")
    e += [box([a, 0, 8], [a + 1.8, 15.4, 9.8], "wood") for a in (2.6, 11.6)] + [box([2.6, y, 8.6], [13.4, y + 1.4, 9.8], "drift") for y in (3.4, 11.6)] + [box([7.1, 0, 12.2], [8.9, 12, 14], "wood"), box([7.2, 10.8, 9.6], [8.8, 12.4, 13.8], "drift"), box([2.2, 0, 7.4], [4.8, 1, 14.4], "wood"), box([11.2, 0, 7.4], [13.8, 1, 14.4], "wood"), box([2.4, 0, 12.4], [13.6, .9, 13.8], "wood")]
    e += [box([a, y, 7.8], [a + 2.2, y + 2, 10.1], "rope") for a in (2.4, 11.4) for y in (3.1, 11.3)]
    block("castaway_target", tex, e); facing("castaway_target", "Castaway Target"); item("castaway_target")


def dummy():
    """Mannequin d'entrainement, deux blocs : pieu, tonneau habille de toile rapiecee, bras en croix, tete de sac."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "brass": "castaway_brass", "cloth": "violet_linen", "sack": "cream_linen", "face": "training_dummy_face", "patch": "amber_linen", "rope": "rigging_rope", "iron": "castaway_iron", "particle": "castaway_barrel_side"}
    e = [box([2, 0, 7], [14, 1.6, 9], "wood"), box([7, 0, 2], [9, 1.5, 14], "wood"), box([6.8, 1.5, 6.8], [9.2, 9, 9.2], "drift"), box([6.3, 6.4, 6.3], [9.7, 7.6, 9.7], "rope")]
    e += ring(8, 20.6, 4.4, "cloth", "sack") + ring(9.4, 10.4, 4.8, "brass", "brass") + ring(14, 15.2, 4.75, "rope", "rope") + ring(20.4, 21.6, 3.2, "sack", "sack") + [box([4.6, 15.6, 3.3], [7.8, 19, 3.9], "patch"), box([8.6, 10.8, 3.35], [11, 13.2, 3.9], "sack")]
    e += [box([-4, 16.8, 7], [20, 18.8, 9], "drift")] + [box([a, 16.2, 6.4], [a + 4.6, 19.4, 9.6], "cloth") for a in (-.8, 12.2)] + [box([a, 16.4, 6.6], [a + 2.6, 19.2, 9.4], "rope") for a in (-3.6, 17)] + [box([a, 16.1, 6.3], [a + .9, 19.5, 9.7], "brass") for a in (-1.2, 16.3)]
    head = box([4.8, 21.4, 4.8], [11.2, 27.8, 11.2], "sack"); head["faces"]["north"] = {"uv": [0, 0, 16, 16], "texture": "#face"}
    e += [head, box([5.4, 27.6, 5.4], [10.6, 28.6, 10.6], "sack"), box([4.5, 21.2, 4.5], [11.5, 22.2, 11.5], "rope"), box([4.3, 26.8, 4.3], [11.7, 28, 11.7], "iron"), box([5, 28, 5], [11, 29.8, 11], "iron"), box([3.6, 26.6, 3.6], [12.4, 27.2, 12.4], "brass"), box([7.3, 29.6, 7.3], [8.7, 30.8, 8.7], "brass")]
    e += [box([6.2, 11, 12.2], [7, 18, 12.9], "rope")]
    tall("training_dummy", tex, e, "Training Dummy"); tall_item("training_dummy", tex, e)


def sign(name, shown):
    """Enseigne de metier : panneau encadre, embleme en relief des deux cotes ; en potence au mur, sous un plafond ou sous un cordage horizontal."""
    tex = {"face": name, "wood": "castaway_barrel_side", "brass": "castaway_brass", "rope": "rigging_rope", "iron": "castaway_steel", "particle": "castaway_barrel_side"}
    def flat(e, u0, v0, u1, v1):                      # l'image est vue de face depuis le nord ; au dos, elle est en miroir
        for f in ("north", "south", "east", "west", "up", "down"): e["faces"][f]["texture"] = "#face"
        side = lambda a, c, p, q: {"uv": [a, c, p, q], "texture": "#face"}
        e["faces"] = {"north": side(u0, v0, u1, v1), "south": side(u1, v0, u0, v1), "west": side(u1 - 1, v0, u1, v1), "east": side(u0, v0, u0 + 1, v1), "up": side(u0, v0, u1, v0 + 1), "down": side(u0, v1 - 1, u1, v1)}
        return e
    e = [flat(box([1, 1, 7.4], [15, 12, 8.6], "face"), 1, 4, 15, 15)]
    e += [box([.2, 12, 6.8], [15.8, 13.2, 9.2], "wood"), box([.2, -.2, 6.8], [15.8, 1, 9.2], "wood")] + [box([a, 1, 6.9], [a + .9, 12, 9.1], "wood") for a in (.2, 14.9)]
    e += [box([a, q, 6.6], [a + 1.6, q + 1.6, 9.4], "brass") for a in (-.1, 14.5) for q in (-.4, 11.8)]
    for i, j, w, h, lit in patches(name):
        q = flat(box([15 - i - w, 12 - j - h, 6.5], [15 - i, 12 - j, 9.5], "face"), 1 + i, 4 + j, 1 + i + w, 4 + j + h); e.append(glowing(q) if lit else q)
    ties = lambda top: [box([a - .5, 13, 7.5], [a + .5, top, 8.5], "rope") for a in (3, 13)]
    wall = [quarter(q) for q in e + ties(14.4)] + [box([7.2, 14.2, 0], [8.8, 15.6, 16], "iron"), box([6.6, 13.9, -.6], [9.4, 15.9, .8], "brass"), box([6, 12.8, 15], [10, 16, 16], "brass")]
    wall += [box([6.9, 13.8, a - .8], [9.1, 15.9, a + .8], "rope") for a in (3, 13)]
    line = ties(25.8) + [box([a - .8, 22.2, z], [a + .8, 25.9, z + .8], "rope") for a in (3, 13) for z in (6.1, 9.1)] + [box([a - .8, 25.2, 6.1], [a + .8, 26, 9.9], "rope") for a in (3, 13)] + [box([a - .8, 21.7, 6.1], [a + .8, 22.5, 9.9], "rope") for a in (3, 13)]
    for how, parts in (("wall", wall), ("ceiling", e + ties(16)), ("line", e + line)): block(f"{name}_{how}", tex, parts, ambientocclusion=False)
    bs(name, {"variants": {f"facing={f},hang={how}": turned(f"{name}_{how}", y) for f, y in TURN.items() for how in ("wall", "ceiling", "line")}}); NAMES[name] = shown
    write(ASSETS / f"models/item/{name}.json", {"parent": b(f"{name}_ceiling"), "display": {"gui": {"rotation": [10, 200, 0], "translation": [0, 0, 0], "scale": [.82] * 3}, "fixed": {"rotation": [0, 180, 0], "scale": [.8] * 3}}})


def anvil():
    """Enclume taillee dans un bloc moteur : billot cercle, carter de cuivre boulonne, table d'acier et bigorne ; marteau pose dessus."""
    tex = {"wood": "castaway_barrel_side", "end": "castaway_barrel_end", "brass": "castaway_brass", "pipe": "engine_pipe", "flange": "engine_pipe_flange", "soot": "engine_pipe_soot", "steel": "castaway_steel", "iron": "castaway_iron", "drift": "castaway_crate_planks", "particle": "castaway_steel"}
    e = ring(0, 5, 5.6, "wood", "end") + ring(.8, 1.8, 6, "brass", "brass") + ring(3.4, 4.4, 6, "brass", "brass")
    e += [box([3, 5, 4.4], [13, 6.4, 11.6], "flange"), box([4.4, 6.4, 5.4], [11.6, 9.6, 10.6], "pipe"), box([5, 6.9, 5.1], [7.4, 9.2, 10.9], "soot"), box([8.6, 6.9, 5.1], [11, 9.2, 10.9], "soot"), box([3.4, 9.4, 4.8], [12.6, 10.4, 11.2], "flange")]
    e += [box([a, 6.2, c], [a + 1.2, 7.1, c + 1.2], "brass") for a in (3.3, 11.5) for c in (4.7, 10.1)]
    e += [box([2, 10.4, 4.6], [12.4, 13.6, 11.4], "steel"), box([1.2, 11.6, 5], [2.1, 13.6, 11], "steel"), box([12.4, 10.8, 5.2], [14.2, 13.5, 10.8], "steel"), box([14.2, 11.3, 6], [16, 13.4, 10], "steel"), box([16, 11.9, 6.8], [17.4, 13.3, 9.2], "steel"), box([10.2, 13.5, 7.4], [11.4, 13.65, 8.6], "soot")]
    e += [box([5, 13.6, 8.6], [11.4, 14.6, 9.6], "drift"), box([3.4, 13.6, 7], [5.4, 15.6, 11], "iron"), box([10.2, 13.55, 8.5], [11.6, 14.7, 9.7], "rope")]
    block("castaway_anvil", {**tex, "rope": "rigging_rope"}, e); facing("castaway_anvil", "Castaway Anvil"); item("castaway_anvil")


def grinder():
    """Meule a aiguiser : roue de gres entre deux chevalets, auge d'eau dessous, manivelle de laiton devant."""
    tex = {"stone": "grindstone_wheel", "wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "brass": "castaway_brass", "iron": "castaway_steel", "pipe": "engine_pipe", "water": "telescope_lens", "rope": "rigging_rope", "particle": "grindstone_wheel"}
    e = []; r, h = 6.5, 6.5 * .4142                     # vrai octogone : quatre bandes croisees, un rien d'ecart pour que leurs faces ne se battent pas
    for k, (a, g) in enumerate(((0, 0), (1, 0), (0, 45), (0, -45))):
        w, t, d = (h, r, .02 * k) if a else (r, h, .02 * k); q = box([8 - w, 9.4 - t, 6.2 - d], [8 + w, 9.4 + t, 9.8 + d], "stone", turn={"origin": [8, 9.4, 8], "axis": "z", "angle": g} if g else None)
        q["faces"]["north"] = q["faces"]["south"] = {"uv": [round(8 - w / r * 8, 2), round(8 - t / r * 8, 2), round(8 + w / r * 8, 2), round(8 + t / r * 8, 2)], "texture": "#stone"}; e.append(q)
    e += disc(8, 9.4, 1.8, 5.8, 10.2, "brass") + [box([7.3, 8.7, 2], [8.7, 10.1, 13.6], "iron")]
    for z in (3.4, 10.8):
        for s, a in ((-1, 22.5), (1, -22.5)): e.append(box([8 - .9, -.4, z + (.02 if s > 0 else 0)], [8 + .9, 11, z + 1.8 + (.02 if s > 0 else 0)], "wood", turn={"origin": [8, 11, z], "axis": "z", "angle": a}))
        e += [box([6.4, 8, z - .3], [9.6, 11.2, z + 2.1], "wood"), box([6.9, 11, z - .1], [9.1, 12, z + 1.9], "brass"), box([4.6, 3.6, z + .3], [11.4, 4.8, z + 1.5], "drift")]
    e += [box([3.6, 0, 5.4], [12.4, .8, 10.6], "drift"), box([3, 0, 5], [4, 3.4, 11], "wood"), box([12, 0, 5], [13, 3.4, 11], "wood"), box([3.6, 0, 5], [12.4, 3.2, 5.8], "wood"), box([3.6, 0, 10.2], [12.4, 3.2, 11], "wood"), box([4, .8, 5.8], [12, 2.6, 10.2], "water")]
    e += [box([7, 5, 1.2], [9, 10.4, 2.2], "pipe"), box([7.4, 5.2, -1.6], [8.6, 6.4, 1.6], "drift"), box([7.1, 4.9, -2], [8.9, 6.7, -1.4], "brass"), box([7, 8.4, .9], [9, 10.4, 2.5], "brass")]
    block("castaway_grindstone", tex, e); facing("castaway_grindstone", "Castaway Grindstone")
    write(ASSETS / "models/item/castaway_grindstone.json", {"parent": b("castaway_grindstone"), "display": {"gui": {"rotation": [25, 215, 0], "translation": [0, 0, 0], "scale": [.6] * 3}}})


def pottery():
    """Tour de potier : volant de bois lance au pied, girelle, vase en train de monter, bati a deux montants et tablette d'outils derriere."""
    tex = {"wood": "castaway_barrel_side", "end": "castaway_barrel_end", "drift": "castaway_crate_planks", "plank": "castaway_table_0", "brass": "castaway_brass", "iron": "castaway_steel", "clay": "wet_clay", "water": "telescope_lens", "sponge": "amber_linen", "rope": "rigging_rope", "particle": "castaway_barrel_side"}
    e = ring(1, 2.8, 6.8, "wood", "end") + ring(1.4, 2.4, 7.2, "brass", "brass") + [box([7.2, 0, 7.2], [8.8, 9, 8.8], "iron")] + ring(8.4, 9.6, 4.6, "wood", "end") + ring(8.7, 9.3, 4.9, "brass", "brass")
    e += [box([a, 0, c], [a + 1.6, 8.4, c + 1.6], "wood") for a in (.2, 14.2) for c in (1.2, 14.2)] + [box([a, 6.8, 1.4], [a + 1.4, 8.2, 15.6], "wood") for a in (.3, 14.3)] + [box([1.6, 5.8, 7], [7.2, 7, 9], "drift"), box([8.8, 5.8, 7], [14.4, 7, 9], "drift"), box([6.6, 5.5, 6.6], [9.4, 7.3, 9.4], "brass")]
    e += [box([0, 8.4, 12.6], [16, 9.6, 16], "plank"), box([0, 8.2, .8], [2, 9.4, 12.6], "plank"), box([14, 8.2, .8], [16, 9.4, 12.6], "plank")]
    for y0, y1, r in ((9.6, 10.4, 2.9), (10.4, 11.4, 3.5), (11.4, 13.2, 3.9), (13.2, 14.2, 3.3), (14.2, 15, 2.4), (15, 15.8, 2.9)): e += ring(y0, y1, r, "clay", "clay")
    e += [box([6.4, 15.6, 6.4], [9.6, 15.85, 9.6], "clayin")]
    e += [box([11.4, 9.6, 13], [14.4, 11.8, 15.6], "wood"), box([11.8, 11.4, 13.4], [14, 11.9, 15.2], "water"), box([2, 9.6, 13.2], [4.6, 11.4, 15.4], "clay"), box([2.4, 11.4, 13.6], [4.2, 12.2, 15], "clay"), box([6, 9.6, 13.4], [8.6, 10.8, 15], "sponge"), box([14.4, 9.4, 3], [15, 9.9, 8], "drift"), box([14.3, 9.4, 2], [15.1, 10, 3.2], "iron")]
    block("potters_wheel", {**tex, "clayin": "engine_pipe_soot"}, e); facing("potters_wheel", "Potter's Wheel"); item("potters_wheel")


def winch():
    """Treuil de quai : tambour de cordage entre deux flasques de bois, roue dentee et cliquet a gauche, manivelle a droite, crochet pendu."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "brass": "castaway_brass", "pipe": "engine_pipe", "iron": "castaway_steel", "dark": "castaway_iron", "rope": "rigging_rope", "coil": "wound_rope", "particle": "castaway_barrel_side"}
    axle = lambda r, a, c, t: [quarter(q) for q in disc(8, 9, r, 16 - c, 16 - a, t)]        # disque dont l'axe est est-ouest, de x = a a x = c
    e = [box([a, 0, .6], [a + 2.2, 1.8, 15.4], "wood") for a in (1, 12.8)] + [box([2, .3, z], [14, 1.6, z + 2], "drift") for z in (1.6, 12.4)]
    for a in (1.3, 13.1):
        for s, g in ((0, 22.5), (.02, -22.5)): e.append(box([a + s, 1, 7.1], [a + 1.6 + s, 11, 8.9], "wood", turn={"origin": [a, 10, 8], "axis": "x", "angle": g}))
        e += [box([a - .2, 7, 6], [a + 1.8, 11.4, 10], "wood"), box([a - .3, 11.2, 6.6], [a + 1.9, 12.2, 9.4], "brass")]
    drum = axle(3.6, 3.8, 12.2, "coil")
    for q in drum:
        for f in ("north", "south", "up", "down"): q["faces"][f] = {"uv": [0, 4, 8.4, 11], "texture": "#coil"}
    e += drum + axle(4.1, 5.8, 9.4, "coil") + axle(5, 3.1, 4, "brass") + axle(5, 12, 12.9, "brass") + axle(1.2, -.6, 16.4, "iron")
    gear = axle(3.8, -.4, .9, "pipe"); e += gear + [box([-.3, 9 + p - .7, 8 + q - .7], [.8, 9 + p + .7, 8 + q + .7], "brass") for p, q in ((4.1, 0), (-4.1, 0), (0, 4.1), (0, -4.1), (3, 3), (3, -3), (-3, 3), (-3, -3))] + [box([-.2, 12.8, 7], [.7, 14, 12], "iron")]
    e += [box([15.4, 3.6, 7.2], [16.4, 9.8, 8.8], "pipe"), box([16.2, 3.6, 7.4], [19.4, 4.8, 8.6], "drift"), box([19, 3.4, 7.2], [19.8, 5, 8.8], "brass")]
    e += [box([7.4, 4, 3.6], [8.6, 9.6, 4.8], "rope"), box([7, 3.2, 3.2], [9, 4.4, 5.2], "brass"), box([7.5, 2, 3.7], [8.5, 3.2, 4.7], "dark"), box([7.5, 1, 2.2], [8.5, 2, 4.7], "dark"), box([7.5, 1.4, 1.8], [8.5, 3, 2.6], "dark")]
    block("quay_winch", tex, e); facing("quay_winch", "Quay Winch")
    write(ASSETS / "models/item/quay_winch.json", {"parent": b("quay_winch"), "display": {"gui": {"rotation": [30, 215, 0], "translation": [.6, .6, 0], "scale": [.56] * 3}}})


def coil():
    """Rouleau de cordage pose au sol : quatre tours empiles, creux au milieu, bout libre noue de violet."""
    tex = {"rope": "rigging_rope", "tie": "violet_linen", "particle": "rigging_rope"}; e = []
    for k, (r, dx, dz) in enumerate(((7.2, 0, 0), (6.8, .3, -.2), (7, -.3, .2), (6.5, .1, .3))): e += hoop("y", [8 + dx, 1.1 + 1.9 * k, 8 + dz], r, 2.4, 2.2, "rope")
    for k, r in enumerate((4.6, 4.3)): e += hoop("y", [8, 1 + 1.9 * k, 8], r, 2, 2, "rope")
    e += [box([a, .2, c], [a + w, 8.6, c + d], "tie") for a, c, w, d in ((7, .5, 2, 3.4), (7, 12, 2, 3.4))]
    e += [box([12.6, 6.6, 2], [14.4, 8.4, 9], "rope"), box([14, 1.6, 1.4], [15.6, 8, 3], "rope"), box([14, 0, -.6], [15.6, 1.6, 3], "rope"), box([13.8, -.02, -1.4], [15.8, 1.8, -.4], "tie")]
    block("rope_coil", tex, e); facing("rope_coil", "Rope Coil"); item("rope_coil")


def arrivals():
    """Tableau des arrivees, dos au sud : l'ardoise et ses lattes filent d'un bloc a l'autre, montants et lanterne de laiton aux bouts libres."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "brass": "castaway_brass", "rope": "rigging_rope", "violet": "violet_linen", "amber": "amber_linen", "teal": "teal_linen", "particle": "castaway_barrel_side"}
    core = lambda i: [{**box([0, 1, 14], [16, 14, 16], "wood"), "faces": {**box([0, 1, 14], [16, 14, 16], "wood")["faces"], "north": {"uv": [0, 0, 16, 16], "texture": "#slate"}}}, box([0, 0, 13], [16, 1.2, 16], "wood"), box([0, 13.8, 12.6], [16, 15.2, 16], "wood"), box([0, 15.2, 11.8], [16, 16, 16], "drift")]
    core2 = lambda i: core(i) + [box([0, 14 - 13 * v / 16 - .25, 13.6], [16, 14 - 13 * v / 16 + .25, 14], "drift") for v in (3.9, 7.9, 11.9)]
    hang = [[(5, 0, "violet")], [(9, 1, "amber")], [(3, 2, "teal")]]
    for i in range(3):
        e = core2(i) + [box([a, .9, 12.2], [a + w, 1.9, 13.2], t) for a, w, t in (((2, 3, "drift"), (6, 1, "brass")), ((9, 2, "drift"),), ((12, 1, "brass"), (4, 2, "drift")))[i]]        # craies et jetons sur le rebord
        for a, n, t in hang[i]: q = 14 - 13 * (4 * n + 1) / 16; e += [box([a, q - 1.9, 13.3], [a + 2.4, q + .4, 13.9], t), box([a + .8, q + .2, 13.1], [a + 1.6, q + .9, 13.9], "brass")]
        block(f"arrivals_board_{i}", {**tex, "slate": f"arrivals_board_{i}"}, e)
    end = lambda a: [box([a, -.4, 12.4], [a + 1.6, 16.2, 16], "wood")] + [box([a - .2, q, 12.1], [a + 1.8, q + 1.4, 16], "brass") for q in (0, 13.6)] + [box([a - .1, 6.6, 12.2], [a + 1.7, 8, 16], "rope")]
    block("arrivals_board_left", tex, end(14.4)); block("arrivals_board_right", tex, end(0)); parts = []
    for f, y in TURN.items():
        parts.append({"when": {"facing": f}, "apply": [turned(f"arrivals_board_{i}", y) for i in range(3)]})
        for side in ("left", "right"): parts.append({"when": {"facing": f, side: "false"}, "apply": turned(f"arrivals_board_{side}", y)})
    bs("arrivals_board", {"multipart": parts}); NAMES["arrivals_board"] = "Arrivals Board"
    write(ASSETS / "models/item/arrivals_board.json", {"parent": "minecraft:block/block", "textures": {k: b(t) for k, t in {**tex, "slate": "arrivals_board_0"}.items()}, "elements": core2(0) + end(14.4) + end(0), "display": {"gui": {"rotation": [15, 205, 0], "translation": [2, -1.5, 0], "scale": [.7] * 3}}})


def sawblade():
    """Lame de scierie, axe nord-sud : un seul bloc au centre, le dessin couvre trois blocs sur trois (tout ce qu'un modele permet)."""
    tex = {"blade": "sawmill_blade", "tooth": "castaway_steel", "brass": "castaway_brass", "pipe": "engine_pipe", "iron": "castaway_iron", "soot": "engine_pipe_soot", "particle": "castaway_steel"}
    r = 21.6; h = r * .1989; e = []; k = 0
    for upright in (True, False):                       # polygone a seize cotes : huit bandes croisees, un rien d'ecart entre leurs faces
        for g in (0, 22.5, -22.5, 45):
            w, t = (h, r) if upright else (r, h); d = .012 * k; k += 1; spin = {"origin": [8, 8, 8], "axis": "z", "angle": g} if g else None
            q = box([8 - w, 8 - t, 7.3 - d], [8 + w, 8 + t, 8.7 + d], "tooth", turn=spin); uv = [round(8 + v / 3, 3) for v in (-w, -t, w, t)]
            for f in ("north", "south"): q["faces"][f] = {"uv": uv, "texture": "#blade"}
            e.append(q)
            for s in (-1, 1):                             # deux dents par cote, toutes penchees dans le meme sens
                for a in (-2.3, 2):
                    for high, wide, off in ((1.2, 3.4, 0), (2.4, 1.8, .8)):
                        lo, hi = s * (r - .4), s * (r + high); u, v = sorted((8 + lo, 8 + hi)); m = 8 + a + s * off * (1 if upright else -1)
                        e.append(box([m - wide / 2, u, 7.4], [m + wide / 2, v, 8.6], "tooth", turn=spin) if upright else box([u, m - wide / 2, 7.4], [v, m + wide / 2, 8.6], "tooth", turn=spin))
    for g in (0, 45):                                     # huit lumieres percees dans l'acier
        for a, c in ((0, 12), (0, -12), (12, 0), (-12, 0)): e.append(box([8 + a - 1.1, 8 + c - 1.1, 7.1], [8 + a + 1.1, 8 + c + 1.1, 8.9], "soot", turn={"origin": [8, 8, 8], "axis": "z", "angle": g} if g else None))
    e += disc(8, 8, 6, 6.2, 9.8, "pipe") + disc(8, 8, 4.4, 5.2, 10.8, "brass") + disc(8, 8, 2, 0, 16, "iron") + disc(8, 8, 2.8, 3.6, 12.4, "brass")
    for a, c in ((0, 4.9), (0, -4.9), (4.9, 0), (-4.9, 0)): e.append(box([8 + a - .7, 8 + c - .7, 5.6], [8 + a + .7, 8 + c + .7, 10.4], "brass"))
    block("sawmill_blade", tex, e, ambientocclusion=False); facing("sawmill_blade", "Sawmill Blade")
    write(ASSETS / "models/item/sawmill_blade.json", {"parent": b("sawmill_blade"), "display": {"gui": {"rotation": [10, 200, 0], "translation": [0, 0, 0], "scale": [.33] * 3}, "fixed": {"rotation": [0, 180, 0], "scale": [.33] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.15] * 3},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.2] * 3}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [.2] * 3}}})


def sawdust():
    """Sciure et copeaux : une nappe a trous au ras du sol, des petits tas un peu plus haut, quelques copeaux roules ; trois variantes, quatre sens."""
    curls = (((3, 4), (10, 11)), ((12, 3), (6, 9), (2, 13)), ((8, 6),))
    for i in range(3):
        def layer(y, t):
            q = box([0, y, 0], [16, y, 16], t); q["faces"] = {"up": {"uv": [0, 0, 16, 16], "texture": "#" + t}}; return q
        e = [layer(.2, "dust"), layer(.6, "heap"), layer(.95, "heap")]
        for x, z in curls[i]: e += [box([x, .1, z], [x + 2.4, .5, z + 1.2], "curl"), box([x + 2, .1, z], [x + 2.4, 1.5, z + 1.2], "curl"), box([x + .8, 1.2, z], [x + 2.3, 1.6, z + 1.2], "curl")]
        block(f"sawdust_{i}", {"dust": f"sawdust_{i}", "heap": f"sawdust_heap_{i}", "curl": "castaway_crate_planks", "particle": "castaway_crate_planks"}, e, render_type="minecraft:cutout", ambientocclusion=False)
    bs("sawdust", {"variants": {"": [turned(f"sawdust_{i}", y) for i in range(3) for y in (0, 90, 180, 270)]}}); NAMES["sawdust"] = "Sawdust"
    write(ASSETS / "models/item/sawdust.json", {"parent": "minecraft:item/generated", "textures": {"layer0": b("sawdust_2")}})


def data():
    for name in NAMES:
        entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
        if name.startswith(("castaway_bunk", "castaway_hammock")):          # une moitie seulement donne l'objet
            entry["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"{NS}:{name}", "properties": {"part": "head"}}]
        if name in ("signal_lamp", "armillary_sphere", "training_dummy"):
            entry["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"{NS}:{name}", "properties": {"half": "lower"}}]
        if name.endswith("_slab"):
            entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [
                {"condition": "minecraft:block_state_property", "block": f"{NS}:{name}", "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]
            table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [entry]}])
        else:
            table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    mc = RES / "data/minecraft/tags"
    merge_tag(DATA / "tags/block/airship_canvas.json", ids(f"{d}_airship_canvas" for d in DYES))
    for kind in ("block", "item"):
        merge_tag(mc / kind / "slabs.json", ids(f"{c}_slab" for c in CANVAS)); merge_tag(mc / kind / "stairs.json", ids(f"{c}_stairs" for c in CANVAS))
    merge_tag(mc / "block/climbable.json", ids(["rope_ladder"])); merge_tag(mc / "block/mineable/axe.json", ids(["castaway_barrel", "castaway_crate", "rope_ladder"]))
    for dye in DYES:                                  # le violet vif : une deuxieme teinture par-dessus la premiere
        shaped(f"{dye}_airship_canvas", f"{dye}_airship_canvas", 8, ["XXX", "XDX", "XXX"], {"X": "dyed_airship_canvas" if dye == "violet" else "airship_canvas", "D": {"violet": "minecraft:purple_dye", "dyed": "minecraft:purple_dye", "amber": "minecraft:orange_dye", "teal": "minecraft:cyan_dye"}[dye]})
    for name in CANVAS:
        shaped(f"{name}_slab", f"{name}_slab", 6, ["XXX"], {"X": name}); shaped(f"{name}_stairs", f"{name}_stairs", 4, ["X  ", "XX ", "XXX"], {"X": name})
    shaped("rigging_rope", "rigging_rope", 6, ["S", "S", "S"], {"S": "minecraft:string"})
    for dye in CLOTH:
        cloth = {"cream": "airship_canvas", "violet": "dyed_airship_canvas"}.get(dye, f"{dye}_airship_canvas")
        shapeless(f"hung_laundry_{dye}", f"hung_laundry_{dye}", 4, [cloth]); shaped(f"pennants_{dye}", f"pennants_{dye}", 4, ["R", "X"], {"R": "rigging_rope", "X": cloth})
    shaped("castaway_barrel", "castaway_barrel", 2, ["PBP", "P P", "PBP"], {"P": "dusk_planks", "B": "#c:ingots/brass"})
    shaped("castaway_crate", "castaway_crate", 4, ["PPP", "PSP", "PPP"], {"P": "mist_planks", "S": "minecraft:iron_nugget"})
    shaped("rope_ladder", "rope_ladder", 6, ["R R", "RSR", "R R"], {"R": "rigging_rope", "S": "minecraft:stick"})
    bunks = ["castaway_bunk", "castaway_bunk_amber"]; tubes = ["engine_pipe", "engine_pipe_elbow", "engine_pipe_cap"]
    for kind in ("block", "item"): merge_tag(mc / kind / "beds.json", ids(bunks))
    merge_tag(mc / "block/mineable/pickaxe.json", ids(tubes)); merge_tag(mc / "block/mineable/axe.json", ids(bunks))
    for name, cloth in zip(bunks, ("dyed_airship_canvas", "amber_airship_canvas")):
        shaped(name, name, 1, ["RDR", "CCC", "P P"], {"R": "rigging_rope", "D": cloth, "C": "airship_canvas", "P": "dusk_planks"})
    shaped("engine_pipe", "engine_pipe", 6, ["B B", "B B", "B B"], {"B": "#c:plates/brass"})
    shapeless("engine_pipe_elbow", "engine_pipe_elbow", 1, ["engine_pipe"]); shapeless("engine_pipe_from_elbow", "engine_pipe", 1, ["engine_pipe_elbow"])
    shaped("engine_pipe_cap", "engine_pipe_cap", 1, ["B", "P"], {"B": "#c:plates/brass", "P": "engine_pipe"})
    merge_tag(mc / "block/mineable/axe.json", ids(["castaway_stool", "castaway_table", "castaway_shelf", "castaway_counter"])); merge_tag(mc / "block/mineable/pickaxe.json", ids(["castaway_stove", "castaway_lamp"]))
    shaped("castaway_stool", "castaway_stool", 2, ["C", "P", "R"], {"C": "airship_canvas", "P": "mist_planks", "R": "rigging_rope"})
    shaped("castaway_table", "castaway_table", 2, ["PPP", "R R", "S S"], {"P": "mist_planks", "R": "rigging_rope", "S": "minecraft:stick"})
    shaped("castaway_shelf", "castaway_shelf", 2, ["R R", "PPP", "PPP"], {"P": "mist_planks", "R": "rigging_rope"})
    for name, cloth in (("canvas_rug", "airship_canvas"), ("canvas_rug_violet", "dyed_airship_canvas"), ("canvas_rug_amber", "amber_airship_canvas")):
        shaped(name, name, 6, ["CWC"], {"C": cloth, "W": "worn_airship_canvas"})
    shaped("castaway_stove", "castaway_stove", 1, ["BPB", "BFB", "B B"], {"B": "#c:plates/brass", "P": "engine_pipe", "F": "minecraft:furnace"})
    shaped("castaway_lamp", "castaway_lamp", 2, ["B", "T", "B"], {"B": "#c:plates/brass", "T": "minecraft:torch"})
    shaped("castaway_counter", "castaway_counter", 2, ["PPP", "DBD", "DDD"], {"P": "mist_planks", "D": "dusk_planks", "B": "#c:plates/brass"})
    shaped("canvas_curtain", "canvas_curtain", 4, ["RRR", "CCC", "CCC"], {"R": "rigging_rope", "C": "airship_canvas"})
    merge_tag(mc / "block/mineable/axe.json", ids(["castaway_hammock", "ship_wheel", "chart_rack", "castaway_workbench"])); merge_tag(mc / "block/mineable/pickaxe.json", ids(["castaway_hearth", "brass_instrument"]))
    for kind in ("block", "item"): merge_tag(mc / kind / "beds.json", ids(["castaway_hammock"]))
    shaped("castaway_hearth", "castaway_hearth", 1, ["BPB", "SLS", "SSS"], {"B": "#c:plates/brass", "P": "engine_pipe", "S": "cobbled_riftstone", "L": "minecraft:campfire"})
    shaped("castaway_hammock", "castaway_hammock", 1, ["P P", "RCR", "P P"], {"P": "dusk_planks", "R": "rigging_rope", "C": "airship_canvas"})
    shaped("ship_wheel", "ship_wheel", 1, ["SDS", "DBD", "SDS"], {"S": "minecraft:stick", "D": "dusk_planks", "B": "#c:ingots/brass"})
    shaped("chart_rack", "chart_rack", 2, ["PSP", "SCS", "PSP"], {"P": "mist_planks", "S": "minecraft:stick", "C": "airship_canvas"})
    shaped("brass_instrument", "brass_instrument", 2, [" G ", "BRB", " D "], {"G": "minecraft:glass_pane", "B": "#c:plates/brass", "R": "minecraft:redstone", "D": "dusk_planks"})
    shaped("castaway_workbench", "castaway_workbench", 1, ["PPI", "DTD", "D D"], {"P": "mist_planks", "D": "dusk_planks", "I": "minecraft:iron_ingot", "T": "minecraft:crafting_table"})
    merge_tag(mc / "block/mineable/axe.json", ids(["castaway_bench"])); merge_tag(mc / "block/mineable/pickaxe.json", ids(["castaway_scale"]))
    shaped("castaway_scale", "castaway_scale", 1, ["BSB", "RBR", " D "], {"B": "#c:plates/brass", "S": "minecraft:stick", "R": "rigging_rope", "D": "dusk_planks"})
    shaped("drying_herbs", "drying_herbs", 3, ["R", "G", "G"], {"R": "rigging_rope", "G": "rift_short_grass"})
    shaped("castaway_bench", "castaway_bench", 2, ["PPP", "S S"], {"P": "mist_planks", "S": "minecraft:stick"})
    merge_tag(mc / "block/mineable/axe.json", ids(["castaway_target", "training_dummy"])); merge_tag(mc / "block/mineable/pickaxe.json", ids(["signal_lamp", "telescope_tube", "telescope_lens", "armillary_sphere", "propeller_gong", "weather_vane"]))
    shaped("signal_lamp", "signal_lamp", 1, ["BCB", "BLB", " D "], {"B": "#c:plates/brass", "C": "amber_crystal_block", "L": "castaway_lamp", "D": "dusk_planks"})
    shaped("telescope_tube", "telescope_tube", 4, ["BLB", "B B", "BLB"], {"B": "#c:plates/brass", "L": "minecraft:blue_dye"})
    shaped("telescope_lens", "telescope_lens", 1, ["G", "T"], {"G": "minecraft:glass", "T": "telescope_tube"})
    shaped("armillary_sphere", "armillary_sphere", 1, ["BBB", "BCB", " D "], {"B": "#c:plates/brass", "C": "amber_crystal_block", "D": "dusk_planks"})
    shaped("propeller_gong", "propeller_gong", 1, ["R R", "PBP", " P "], {"R": "rigging_rope", "B": "#c:ingots/brass", "P": "mist_planks"})
    shaped("weather_vane", "weather_vane", 1, ["BCB", " S ", " S "], {"B": "#c:plates/brass", "C": "dyed_airship_canvas", "S": "minecraft:stick"})
    shaped("castaway_target", "castaway_target", 1, ["SCS", "CDC", "S S"], {"S": "minecraft:stick", "C": "airship_canvas", "D": "minecraft:red_dye"})
    shaped("training_dummy", "training_dummy", 1, [" C ", "SBS", " S "], {"C": "airship_canvas", "S": "minecraft:stick", "B": "castaway_barrel"})
    merge_tag(mc / "block/mineable/axe.json", ids([*SIGNS, "potters_wheel", "quay_winch", "arrivals_board"])); merge_tag(mc / "block/mineable/pickaxe.json", ids(["castaway_anvil", "castaway_grindstone"]))
    for name, sample in zip(SIGNS, ("minecraft:iron_ingot", "minecraft:stick", "airship_canvas", "castaway_lamp", "minecraft:clay_ball", "minecraft:leather")):
        shaped(name, name, 1, ["R R", "PXP", "PPP"], {"R": "rigging_rope", "P": "dusk_planks", "X": sample})
    shaped("castaway_anvil", "castaway_anvil", 1, ["III", " P ", "DDD"], {"I": "minecraft:iron_ingot", "P": "engine_pipe", "D": "dusk_planks"})
    shaped("castaway_grindstone", "castaway_grindstone", 1, ["SRS", "RBR", "D D"], {"S": "minecraft:stick", "R": "cobbled_riftstone", "B": "#c:plates/brass", "D": "dusk_planks"})
    shaped("potters_wheel", "potters_wheel", 1, [" C ", "PPP", "SIS"], {"C": "minecraft:clay_ball", "P": "mist_planks", "S": "minecraft:stick", "I": "minecraft:iron_ingot"})
    shaped("quay_winch", "quay_winch", 1, ["DBD", "RRR", "DBD"], {"D": "dusk_planks", "B": "#c:ingots/brass", "R": "rigging_rope"})
    shaped("rope_coil", "rope_coil", 1, ["RRR", "R R", "RRR"], {"R": "rigging_rope"})
    shaped("arrivals_board", "arrivals_board", 2, ["PPP", "CKC", "PPP"], {"P": "dusk_planks", "C": "minecraft:coal", "K": "minecraft:paper"})
    merge_tag(mc / "block/mineable/pickaxe.json", ids(["sawmill_blade"])); merge_tag(mc / "block/mineable/shovel.json", ids(["sawdust"]))
    shaped("sawmill_blade", "sawmill_blade", 1, ["III", "IBI", "III"], {"I": "minecraft:iron_ingot", "B": "#c:plates/brass"}); shapeless("sawdust", "sawdust", 8, ["mist_planks"])
    for lang in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{lang}.json"; obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({f"block.{NS}.{n}": shown for n, shown in NAMES.items()}); write(path, obj)


if __name__ == "__main__":
    for f in SRC.glob("*.png"):
        if "airship_canvas" not in f.stem or f.stem.split("_")[0] in DYES: shutil.copyfile(f, ASSETS / f"textures/block/{f.name}")
    canvas(); rope(); barrel(); crate(); ladder()
    for dye, shown in CLOTH.items():
        hanging(f"hung_laundry_{dye}", dye, f"{shown} Hung Laundry", lambda top, z: sheet(top, z, 13), [(1.5, 14.5)])
        hanging(f"pennants_{dye}", dye, f"{shown} Pennants", pennants, [(1, 7), (9, 15)])
    bunk("castaway_bunk", "castaway_bunk_blanket", "Castaway Bunk"); bunk("castaway_bunk_amber", "castaway_bunk_amber_blanket", "Amber Castaway Bunk"); pipes(); furniture()
    hearth(); hammock(); helm(); rack(); instruments(); workbench(); scale(); drying(); bench()
    signal(); telescope(); armillary(); gong(); vane(); target(); dummy()
    for name, (shown, *_) in SIGNS.items(): sign(name, shown)
    anvil(); grinder(); pottery(); winch(); coil(); arrivals(); sawblade(); sawdust()
    data(); print(len(NAMES), "blocs")
