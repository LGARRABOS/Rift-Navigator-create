# Navigation table and mechanic's bench of the castaways: models and blockstates, plus the icons of the four starting tools.
# Textures: blockbench/village/etablis.py. Run from the root, after make_benches.py and make_rigging.py: python tools/make_bench_models.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_rigging import SRC, block, box, disc, facing, glowing, hoop, ring, tube  # noqa: E402
from make_terrain import ASSETS, b, write  # noqa: E402


def glow(e): return [glowing(q) for q in e]


def image(e, face, tex, uv=(0, 0, 16, 16)):
    """Puts a chosen part of a texture on one face."""
    e["faces"][face] = {"uv": list(uv), "texture": "#" + tex}; return e


def navigation():
    """Chart cabinet: shallow drawers, sloping night chart, miniature anchor in its hoop and ship's compass behind."""
    tex = {"wood": "castaway_barrel_side", "drift": "castaway_crate_planks", "drawers": "navigation_drawers", "chart": "navigation_chart", "brass": "castaway_brass", "pipe": "engine_pipe", "iron": "castaway_steel", "violet": "violet_linen", "crystal": "rift_crystal_block", "compass": "brass_dial_compass", "canvas": "airship_canvas_0", "end": "chart_roll_end", "particle": "castaway_barrel_side"}
    e = [box([.6, 0, 2.4], [15.4, 1.2, 15.6], "wood"), image(box([1, 1.2, 3], [15, 9.2, 15.4], "wood"), "north", "drawers", (1, 0, 15, 8))]
    e += [box([a, 0, 2], [a + 1.6, 9.2, 3.6], "wood") for a in (.4, 14)] + [box([a - .1, .2, 1.9], [a + 1.7, 1.4, 3.7], "brass") for a in (.4, 14)]
    e += [box([0, 9.2, 1], [16, 10.6, 16], "drift"), box([-.05, 9.5, .8], [16.05, 10.2, 1.4], "brass")]
    for a in (-.25, 15.95): e += [box([a, 4.6, 5], [a + .3, 10.7, 11], "violet"), box([a - .02, 4, 5], [a + .32, 4.7, 11], "brass")]
    slope = {"origin": [8, 10.6, 1.8], "axis": "x", "angle": -22.5}; top = lambda a, c, t: box(a, c, t, turn=slope)
    e += [top([1, 10.4, 1.8], [15, 11.5, 11.9], "drift"), image(top([2, 11.45, 2.3], [14, 11.6, 11.5], "brass"), "up", "chart", (16, 16, 0, 0)), top([1, 11.4, 1.4], [15, 12.2, 2.2], "brass")]
    e += [top([1, 11.5, 2.3], [1.9, 12, 11.7], "wood"), top([14.1, 11.5, 2.3], [15, 12, 11.7], "wood"), box([1.4, 10.6, 8], [14.6, 12.6, 11], "wood")]
    # dividers resting on the chart
    e += [top([2.8, 11.6, 3], [3.3, 12, 6.4], "iron"), top([3.9, 11.6, 3], [4.4, 12, 6.4], "iron"), top([2.7, 11.6, 6.2], [4.5, 12.3, 7.2], "brass")]
    # miniature anchor, on the right of whoever reads
    e += [box([1.8, 10.6, 12.6], [5.4, 11.8, 15.6], "pipe"), box([2.4, 11.8, 13.2], [4.8, 13.4, 15], "brass")] + hoop("z", [3.6, 16.1, 14], 3.1, .7, .8, "brass") + glow([box([2.9, 13.7, 13.3], [4.3, 18.5, 14.7], "crystal"), box([2.4, 14.8, 12.8], [4.8, 17.4, 15.2], "crystal")])
    e += [box([10.6, 10.6, 13.4], [13.8, 13.4, 15.6], "wood")] + disc(12.2, 16, 2.9, 13.4, 15.4, "brass") + disc(12.2, 16, 2.5, 13.1, 13.5, "pipe", "compass")
    e += tube(8, 12.2, 1.5, 12.4, 15.9, "canvas", "end")
    return tex, e


def mechanic():
    """Mechanic's bench: sheet metal top, tool chest, engine hanging underneath, steel board with a pinned blueprint and a cog, conduit core in its clamp."""
    tex = {"wood": "castaway_barrel_side", "iron": "castaway_steel", "dark": "castaway_iron", "plate": "mechanic_plate", "drawers": "mechanic_drawers", "board": "mechanic_board", "blueprint": "mechanic_blueprint", "brass": "castaway_brass", "pipe": "engine_pipe", "flange": "engine_pipe_flange", "soot": "engine_pipe_soot", "crystal": "rift_crystal_block", "particle": "mechanic_plate"}
    e = [box([a, 0, c], [a + 1.6, 8, c + 1.6], "iron") for a in (.4, 14) for c in (1.8, 14)] + [box([.6, .8, 3], [7.4, 1.8, 15], "iron")]
    e += [image(box([7.4, .6, 2.2], [15.4, 8, 15], "board"), "north", "drawers", (4, 0, 12, 7.4)), box([7, .2, 2], [15.8, .8, 15.2], "dark")]
    e += [image(image(box([0, 8, 1], [16, 9.8, 16], "iron"), "up", "plate", (0, 1, 16, 16)), "down", "dark"), box([-.05, 8.3, .8], [16.05, 9, 1.3], "brass")]
    # salvaged engine under the top, on the right of whoever works
    e += disc(3.9, 4.9, 2.7, 4, 13.6, "pipe") + disc(3.9, 4.9, 3, 5, 6.2, "flange") + disc(3.9, 4.9, 3, 11, 12.2, "flange") + disc(3.9, 4.9, 2.1, 3.2, 4.1, "brass") + disc(3.9, 4.9, 1.2, 2.6, 3.4, "soot")
    e += [box([-.3, 3.6, 7.4], [1.2, 5, 8.8], "pipe"), box([-.3, 3.6, 7.4], [.9, 12, 8.8], "pipe"), box([-.5, 9.9, 7.2], [1.1, 10.8, 9], "brass"), box([-.5, 12, 7.1], [1.1, 13, 9.1], "brass")]
    # board
    e += [box([.4, 9.8, 14.4], [15.6, 18.6, 15.8], "board"), box([.2, 18.2, 14.2], [15.8, 19, 16], "brass"), box([0, 9.8, 14.1], [1, 18.4, 16], "iron"), box([15, 9.8, 14.1], [16, 18.4, 16], "iron")]
    e += [image(box([6.8, 10.3, 14.1], [14.4, 17.9, 14.45], "board"), "north", "blueprint")] + [box([a, 17, 13.8], [a + .8, 17.8, 14.2], "brass") for a in (7, 13.4)]
    e += disc(3.9, 15.4, 1.9, 13.5, 14.3, "brass") + [box([3.9 + p - .5, 15.4 + q - .5, 13.5], [3.9 + p + .5, 15.4 + q + .5, 14.3], "brass") for p, q in ((2.1, 0), (-2.1, 0), (0, 2.1), (0, -2.1), (1.5, 1.5), (1.5, -1.5), (-1.5, 1.5), (-1.5, -1.5))] + disc(3.9, 15.4, .8, 13.1, 13.6, "dark")
    # on the top: conduit core in its clamp, wrench, oil can
    e += [box([2.6, 9.8, 4], [7.8, 10.6, 8.4], "dark"), box([2.6, 10.6, 4.6], [3.8, 13, 7.8], "iron"), box([6.6, 10.6, 4.6], [7.8, 13, 7.8], "iron"), box([7.8, 11.4, 5.7], [9.6, 12.2, 6.7], "brass"), box([9.4, 10.6, 5.9], [10, 13, 6.5], "iron"), box([3.8, 10.8, 5.2], [6.6, 12.8, 7.2], "pipe")]
    e += glow([box([4.5, 11.1, 4.9], [5.9, 12.5, 7.5], "crystal"), box([4.5, 12.3, 5.5], [5.9, 13.1, 6.9], "crystal")])
    spin = {"origin": [12, 10, 5], "axis": "y", "angle": 22.5}; e += [box([11.5, 9.8, 3.4], [12.5, 10.4, 8.6], "pipe", turn=spin), box([10.9, 9.8, 2], [11.7, 10.5, 4], "pipe", turn=spin), box([12.3, 9.8, 2], [13.1, 10.5, 4], "pipe", turn=spin), box([11, 9.8, 3.4], [13, 10.5, 4.4], "pipe", turn=spin), box([11, 9.8, 8], [13, 10.5, 9.6], "pipe", turn=spin)]
    e += [box([1.2, 9.8, 10.4], [3.6, 11.8, 12.8], "brass"), box([1.7, 11.8, 10.9], [3.1, 12.5, 12.3], "pipe"), box([2.1, 12.5, 11.3], [2.7, 14, 11.9], "iron")]
    return tex, e


LEVELS = {"carapace": "bench_carapace", "nacre": "bench_nacre", "bark": "bench_bark", "sap": "bench_sap"}


def shell(y0, y1, legs=True):
    """Level II on a table whose top goes from y0 to y1: scutes on the corners, mother-of-pearl along the edges, medallion in front, shin plates."""
    e = [box([a, y0 - .7, c], [a + 3.4, y1 + .3, c + 3.4], "carapace") for a in (-.4, 13) for c in (.3, 13)]
    e += [box([3, y0 + .1, .35], [13, y1 - .3, .95], "nacre")] + [box([a, y0 + .1, 3.7], [a + .5, y1 - .3, 13], "nacre") for a in (-.3, 15.8)]
    e += [box([5.6, y0 - .9, .1], [10.4, y1 + .2, .9], "carapace"), box([7, y0 - .7, -.4], [9, y0 + 1.1, .2], "nacre")]
    if legs:
        for a in (.1, 12.9): e += [box([a, y0 - 5.4, 1.3], [a + 3, y0 - 1.4, 2.1], "carapace"), box([a + .7, y0 - 6.4, 1.35], [a + 2.3, y0 - 5.4, 2.05], "carapace"), box([a + .9, y0 - 3.8, 1], [a + 2.1, y0 - 2.6, 1.5], "nacre")]
    return e


def crystal(x, y, z, h, r=.8):
    """Small crystal: thick shaft, thinner point."""
    return glow([box([x - r, y, z - r], [x + r, y + h * .7, z + r], "sap"), box([x - r * .5, y + h * .7, z - r * .5], [x + r * .5, y + h, z + r * .5], "sap")])


def roots(y0, y1, branch):
    """Level III: feet caught in the bark, roots on the floor, two branches climbing the back corners up to ``branch``, running sap."""
    e = []
    for a, c, h in ((-.2, 1.1, 3.4), (12.8, 1.1, 2.6), (-.2, 12.6, y1), (12.8, 12.6, y1)):
        out = -.9 if a < 8 else 3.2
        e += [box([a, 0, c], [a + 3.4, h, c + 3.5], "bark"), box([a + out, 0, c + .8], [a + out + 1.1, 1.3, c + 2.6], "bark")]
        if c < 8: e += [box([a + .9, 0, c - 1], [a + 2.5, 1.1, c], "bark"), box([a + (.4 if a < 8 else 1.8), h, c + .1], [a + (1.6 if a < 8 else 3), h + 1.3, c + .8], "bark")] + glow([box([a + 1.4, .9, c - .15], [a + 2, h - .4, c + .1], "sap")])
    for a, top in ((-.45, branch), (14.05, branch - 1.2)):
        e += [box([a, y1 - .2, 13.9], [a + 2.4, top, 16.2], "bark"), box([a + (1.6 if a < 8 else -.8), y1, 14.3], [a + (3.2 if a < 8 else .8), y1 + 1.5, 16], "bark")]
        e += glow([box([a + .9, y1 + .4, 13.75], [a + 1.5, top - .3, 14], "sap"), box([a - .1 if a < 8 else a + 2.3, 1.5, 14], [a + .3 if a < 8 else a + 2.5, y1 - 1.5, 14.6], "sap")]) + crystal(a + 1.2, top, 15, 2.6)
    return e


def levels():
    """What each level adds to the plain model; the third keeps the second."""
    hoops = lambda y0, y1, r, t: ring(y0, y1, r, t, t)
    scutes = [box([5.2, .5, 1.5], [10.8, 4.7, 2.5], "carapace"), box([5.2, .5, 13.5], [10.8, 4.7, 14.5], "carapace"), box([1.5, .5, 5.2], [2.5, 4.7, 10.8], "carapace"), box([13.5, .5, 5.2], [14.5, 4.7, 10.8], "carapace")]
    anvil = hoops(1.9, 3.3, 6, "nacre") + scutes + [box([7, 1.7, 1], [9, 3.7, 1.7], "nacre"), box([3.2, 6.2, 4], [12.8, 7, 12], "carapace"), box([5.8, 7, 4.7], [10.2, 9.4, 11.3], "carapace"), box([7.2, 7.5, 4.3], [8.8, 9, 4.9], "nacre")]
    anvil += [box([1.7, 10.1, a], [5, 12.4, a + .7], "carapace") for a in (4.1, 11.2)] + [box([9.4, 10.1, a], [12.7, 12.4, a + .7], "carapace") for a in (4.1, 11.2)] + [box([5, 10.6, a], [9.4, 11.8, a + .5], "nacre") for a in (4.3, 11.2)]
    grown = [box([a, 0, c], [a + 3.6, h, c + 3.6], "bark") for a, c, h in ((1.2, 1.2, 3.6), (11.2, 1.2, 2.8), (1.2, 11.2, 5.4), (11.2, 11.2, 5.4))] + [box([a, 0, c], [a + 2.2, 1.2, c + 2.2], "bark") for a, c in ((-.2, 2.2), (14, 2.4), (-.2, 11.6), (14, 11.8), (2.4, 0), (11.6, 0))]
    grown += glow([box([2.8, .8, 1], [3.4, 3.2, 1.3], "sap"), box([12.6, .6, 1], [13.2, 2.4, 1.3], "sap"), box([1, 1, 12.8], [1.3, 5, 13.4], "sap"), box([14.7, 1, 12.8], [15, 5, 13.4], "sap")])
    for a, top in ((1.6, 12.6), (11.8, 11.4)): grown += [box([a, 5, 11.9], [a + 2.4, top, 14], "bark")] + glow([box([a + .9, 5.4, 11.75], [a + 1.5, top - .4, 12], "sap"), box([a + .9, 5.4, 13.9], [a + 1.5, top - .4, 14.15], "sap")]) + crystal(a + 1.2, top, 13, 2.8)
    board = [box([a, 9.6, 13.8], [a + 1.9, 18, 16.3], "bark") for a in (-.4, 14.5)] + glow([box([a + .7, 10.2, 13.65], [a + 1.2, 17.4, 13.9], "sap") for a in (-.4, 14.5)] + [box([a, 1.5, 14], [a + .3, 7, 14.6], "sap") for a in (-.5, 16.2)]) + crystal(.5, 18, 15, 2.6) + crystal(15.5, 18, 15, 2.6)
    return {"castaway_workbench": (shell(12, 14), roots(12, 14, 16.4)), "navigation_table": (shell(9.2, 10.6), roots(9.2, 10.6, 13)),
            "mechanic_bench": (shell(8, 9.8), roots(8, 9.8, 11)[:-12] + board), "castaway_anvil": (anvil, grown)}


if __name__ == "__main__":
    for f in [*SRC.glob("navigation_*.png"), *SRC.glob("mechanic_*.png"), *SRC.glob("bench_*.png")]: shutil.copyfile(f, ASSETS / f"textures/block/{f.name}")
    for f in (SRC / "item").glob("castaway_*.png"):
        shutil.copyfile(f, ASSETS / f"textures/item/{f.name}"); write(ASSETS / f"models/item/{f.stem}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": b(f.stem).replace("block/", "item/")}})
    for name, shown, make in (("navigation_table", "Navigation Table", navigation), ("mechanic_bench", "Mechanic's Bench", mechanic)):
        tex, e = make(); block(name, tex, e, ambientocclusion=False); facing(name, shown); write(ASSETS / f"models/item/{name}.json", {"parent": b(name)})
        print(name, len(e), "elements")
    for name, (second, third) in levels().items():       # added to the plain model as it is on disk
        plain = json.loads((ASSETS / f"models/block/{name}.json").read_text(encoding="utf-8")); tex = {**plain["textures"], **{k: b(t) for k, t in LEVELS.items()}}
        for n, extra in ((2, second), (3, second + third)): write(ASSETS / f"models/block/{name}_{n}.json", {**plain, "textures": tex, "elements": plain["elements"] + extra})
        turned = {"north": 0, "east": 90, "south": 180, "west": 270}
        write(ASSETS / f"blockstates/{name}.json", {"variants": {f"facing={side},level={n}": {"model": b(name if n == 1 else f"{name}_{n}"), **({"y": y} if y else {})} for side, y in turned.items() for n in (1, 2, 3)}})
        for n in (2, 3): write(ASSETS / f"models/item/{name}_{n}.json", {"parent": b(f"{name}_{n}")})
        write(ASSETS / f"models/item/{name}.json", {"parent": b(name), "overrides": [{"predicate": {"therift:bench_level": (n - 1) / 2}, "model": f"therift:item/{name}_{n}"} for n in (2, 3)]})
        print(name, len(plain["elements"]), "+", len(second), "+", len(third))
