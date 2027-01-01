"""Resources of the reef dungeon (step 6f, first dungeon): mechanical blocks (ReefDungeonContent), items, loot, texts, sounds,
health bars. The pale stone range comes from make_dungeons.py, the creatures from make_reef_dungeon_mobs.py.
Run from the root: python tools/make_reef_dungeon.py (ffmpeg for the sounds and the music)."""
import colorsys
import json
import math
import shutil
import subprocess
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, b, bs, ids, item, merge_tag, model, table, write  # noqa: E402
from make_deco import I  # noqa: E402
from make_dungeons import framed  # noqa: E402
from make_ranged import RAISED, SHIELD  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ITEMS = ASSETS / "textures/item"
rng = np.random.default_rng(45)


# ------------------------------------------------------------------ textures
def textures():
    """Blocks of the dungeon, drawn by blockbench/dungeons/recifs.py (second version, 29 December 2026)."""
    for path in (ROOT / "blockbench/dungeons/textures_recifs").glob("*.png"):
        shutil.copy(path, TEX / path.name)


def shift(src, dst, hue, sat=1.0, val=1.0):
    im = Image.open(src).convert("RGBA")
    for x in range(im.width):
        for y in range(im.height):
            r, g, bl, a = im.getpixel((x, y))
            if a:
                h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, bl / 255)
                r, g, bl = colorsys.hsv_to_rgb(hue if s > 0.12 else h, min(1, s * sat), min(1, v * val))
                im.putpixel((x, y), (int(r * 255), int(g * 255), int(bl * 255), a))
    im.save(dst)


PLATE = """
................
......oooo......
....oollllo.....
...olllmmmmo....
..ollmmmmmmmo...
..olmmtmmtmmo...
.ollmtTmmTtmdo..
.olmmtTttTtmdo..
.olmmmtTTtmmdo..
.olmmmmttmmddo..
.ommmmmmmmmddo..
..ommmmmmmddo...
..odmmmmmdddo...
...oddddddoo....
....oooooo......
................
"""
PLATE_COLORS = {"o": (74, 50, 44), "l": (246, 214, 160), "m": (222, 178, 118), "d": (176, 128, 84), "t": (120, 190, 180), "T": (72, 144, 146)}


def item_textures():
    shift(ITEMS / "forest_fragment.png", ITEMS / "reef_fragment.png", 0.105, 1.35, 1.0)
    plate = Image.new("RGBA", (16, 16))
    for y, row in enumerate(PLATE.strip("\n").split("\n")):
        for x, c in enumerate(row):
            if c in PLATE_COLORS:
                plate.putpixel((x, y), (*PLATE_COLORS[c], 255))
    plate.save(ITEMS / "carapace_plate.png")
    # the Hermit's shield: shape of the crystal shield, material of the shell, turquoise band
    im = Image.open(ITEMS / "rift_crystal_shield.png").convert("RGBA")
    for x in range(im.width):
        for y in range(im.height):
            r, g, bl, a = im.getpixel((x, y))
            if a:
                h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, bl / 255)
                violet = 0.68 < h < 0.95 and s > 0.15
                c = colorsys.hsv_to_rgb(0.49, 0.5, v * 0.95) if violet else colorsys.hsv_to_rgb(0.095, 0.2 + 0.45 * s, min(1, v * 0.98))
                im.putpixel((x, y), (*[int(k * 255) for k in c], a))
    im.save(ITEMS / "hermit_shield.png")


# ------------------------------------------------------------------ models
def face_uv(a, c, face):
    """One texture pixel per model pixel: a thin bar shows only a strip of the bronze, instead of squashing it."""
    w, h = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[face]
    size = [min(16, max(1, round(c[i] - a[i]))) for i in (w, h)]
    u, v = [round(a[i]) % (17 - n) for i, n in zip((w, h), size)]
    return [u, v, u + size[0], v + size[1]]


def box(a, c, tex, rot=None, skip=()):
    e = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in c],
         "faces": {f: {"uv": face_uv(a, c, f), "texture": f"#{tex}"} for f in ("north", "south", "east", "west", "up", "down") if f not in skip}}
    if rot:
        e["rotation"] = rot
    return e


def spin(angle, lo, hi, z0, z1, half, tex):
    """Bar at distance lo..hi from the centre, in the direction ``angle`` (degrees), in the plane of the wheel."""
    side = round(angle / 90) % 4
    rest = angle - 90 * round(angle / 90)
    x0, y0, x1, y1 = [(8 - half, 8 + lo, 8 + half, 8 + hi), (8 - hi, 8 - half, 8 - lo, 8 + half), (8 - half, 8 - hi, 8 + half, 8 - lo),
                      (8 + lo, 8 - half, 8 + hi, 8 + half)][side]
    return box([x0, y0, z0], [x1, y1, z1], tex, {"origin": [8, 8, 8], "axis": "z", "angle": rest} if rest else None)


Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def valve(turn):
    a = 22.5 * turn
    parts = [box([5.5, 5.5, 5.5], [10.5, 10.5, 12], "bronze"), box([5, 5, 7], [11, 11, 8.5], "trim"), box([6, 6, 3], [10, 10, 5.5], "trim"),
             box([6.75, 6.75, 2.2], [9.25, 9.25, 3], "glow"), box([3, 0, 13], [13, 16, 16], "stone"), box([4, 4, 12], [12, 12, 13], "trim")]
    parts += [spin(a + 90 * k, 1.5, 12, 4, 5.5, 0.9, "bronze") for k in range(4)]
    parts += [spin(a + 45 * k, 11 + 0.02 * (k % 2), 13.4 + 0.02 * (k % 2), 3.5 - 0.02 * (k % 2), 6 + 0.02 * (k % 2), 5.6, "bronze") for k in range(8)]
    # handles: this way one sees the valve turn
    parts += [spin(a + 90 * k, 10.4, 15.2, 3.1, 6.4, 1.3, "trim") for k in range(4)]
    return parts


def picked(name, weights, make, **rotation):
    """One texture per variant, drawn at random when placed."""
    out = []
    for i, w in enumerate(weights):
        m = name + (f"_{i}" if i else "")
        make(m)
        out.append({"model": b(m), "weight": w, **rotation})
    return out if len(out) > 1 else {k: v for k, v in out[0].items() if k != "weight"}


def cubes():
    """Stone, earthenware and bronze. The slabs, stairs and walls come from make_dungeons.py."""
    def full(m):
        model(m, {"parent": "minecraft:block/cube_all", "textures": {"all": b(m)}})

    def column(end, down=None):
        return lambda m: model(m, {"parent": "minecraft:block/cube_bottom_top", "textures": {"side": b(m), "top": b(end), "bottom": b(down or end)}})

    def clear(kind):
        return lambda m: model(m, {"parent": "minecraft:block/cube_all", "textures": {"all": b(m)}, "render_type": f"minecraft:{kind}"})

    plain = {"reef_dungeon_bricks": (12, 1, 2, 1), "cracked_reef_dungeon_bricks": (1, 1), "rooted_reef_dungeon_bricks": (1, 1), "mossy_reef_dungeon_bricks": (3, 2),
             "reef_dungeon_tiles": (3, 3, 1), "reef_dungeon_paving": (8, 1, 1), "smooth_reef_dungeon_stone": (4, 1), "reef_bronze": (3, 1),
             "reef_panel": (7, 1), "reef_medallion": (1,), "reef_ceiling": (1, 2), "reef_sluice": (3, 1)}
    for name, w in plain.items():
        bs(name, {"variants": {"": picked(name, w, full)}})
    # the gate leaf chooses its shell through a state: a displayed block always draws the same variant
    bs("reef_sluice", {"variants": {"shell=false": {"model": b("reef_sluice")}, "shell=true": {"model": b("reef_sluice_1")}}})
    for name, end in (("chiseled_reef_dungeon_bricks", "smooth_reef_dungeon_stone"), ("reef_pillar_base", "reef_pillar_top"), ("reef_pillar_capital", "smooth_reef_dungeon_stone")):
        bs(name, {"variants": {"": picked(name, (1,), column(end))}})
    bs("reef_grille", {"variants": {"": picked("reef_grille", (1,), clear("cutout"))}})
    bs("reef_glass", {"variants": {"": picked("reef_glass", (1, 4), clear("translucent"))}})
    framed("reef_dungeon_lamp")
    bs("reef_dungeon_lamp", {"variants": {"": {"model": b("reef_dungeon_lamp")}}})
    # columns: in all three directions
    for name, w, end in (("reef_dungeon_pillar", (4, 1), "reef_pillar_top"), ("reef_bronze_trim", (3, 1), "reef_bronze_trim_top")):
        def make(m, name=name, end=end):
            side = m if name != "reef_bronze_trim" else m.replace("trim", "trim_vertical")
            model(m, {"parent": "minecraft:block/cube_column", "textures": {"end": b(end), "side": b(side)}})
        bs(name, {"variants": {"axis=y": picked(name, w, make), "axis=x": picked(name, w, make, x=90, y=90), "axis=z": picked(name, w, make, x=90)}})
    for name in (*plain, "chiseled_reef_dungeon_bricks", "reef_pillar_base", "reef_pillar_capital", "reef_grille", "reef_glass", "reef_dungeon_lamp", "reef_dungeon_pillar",
                 "reef_bronze_trim"):
        item(name)


def blocks():
    # bars of the great wheel, stretched by ReefWheelRenderer
    for name in ("reef_machine_bronze", "reef_machine_trim"):
        model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": b(name)}})
    tex = {"bronze": b("reef_machine_bronze"), "trim": b("reef_machine_trim"), "stone": b("smooth_reef_dungeon_stone"), "glow": b("tide_bell_glow"), "particle": b("reef_bronze")}
    cubes()
    display = {"gui": {"rotation": [20, 205, 0], "translation": [0, 0, 0], "scale": [0.52] * 3},
               "ground": {"scale": [0.3] * 3}, "fixed": {"scale": [0.5] * 3},
               "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3] * 3},
               "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.3] * 3}}
    for t in range(4):
        model(f"reef_valve_{t}", {"parent": "minecraft:block/block", "textures": tex, "elements": valve(t), "display": display})
    bs("reef_valve", {"variants": {f"facing={d},turn={t}": {"model": b(f"reef_valve_{t}"), "y": y} for d, y in Y.items() for t in range(4)}})
    item("reef_valve", b("reef_valve_0"))
    model("reef_wheel", {"parent": "minecraft:block/block", "textures": tex, "elements": [
        box([2.5, 2.5, 0], [13.5, 13.5, 16], "bronze"), box([1.5, 1.5, 1], [14.5, 14.5, 3], "trim"), box([1.5, 1.5, 13], [14.5, 14.5, 15], "trim"),
        box([4.5, 4.5, -2], [11.5, 11.5, 18], "trim"), box([5.5, 5.5, -4], [10.5, 10.5, 20], "glow")]})
    bs("reef_wheel", {"variants": {f"facing={d}": {"model": b("reef_wheel"), "y": y} for d, y in Y.items()}})
    item("reef_wheel")
    # axles, cogwheels and shafts of the temple: models of make_reef_cogs.py, drawn by ReefGearRenderer except for the bare axle
    model("reef_cog_none", {"textures": {"particle": b("reef_bronze")}, "elements": []})
    bs("reef_gear", {"variants": {f"facing={d},size={s}": {"model": b("reef_cog_none" if s == 4 else "reef_cog_axle"), "y": y} for d, y in Y.items() for s in range(5)}})
    item("reef_gear", b("reef_cog_axle"))
    bs("reef_cog_arrow", {"variants": {f"facing={d},right={str(r).lower()}": {"model": b("reef_cog_arrow_right" if r else "reef_cog_arrow_left"), "y": y}
                                       for d, y in Y.items() for r in (False, True)}})
    item("reef_cog_arrow", b("reef_cog_arrow_right"))
    bs("reef_cog_bearing", {"variants": {"hanging=false": {"model": b("reef_cog_bearing")}, "hanging=true": {"model": b("reef_cog_bearing"), "x": 180}}})
    item("reef_cog_bearing")
    model("reef_amphora", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {**tex, "water": b("rift_water_still"), "clay": b("reef_panel")}, "elements": [
        box([5, 0, 5], [11, 1, 11], "trim"), box([4, 1, 4], [12, 3, 12], "clay"), box([2, 3, 2], [14, 10, 14], "clay"), box([1.7, 6, 1.7], [14.3, 8, 14.3], "trim"),
        box([4, 10, 4], [12, 12, 12], "clay"), box([5, 12, 5], [11, 14, 11], "clay"), box([4, 14, 4], [12, 16, 5.5], "trim"), box([4, 14, 10.5], [12, 16, 12], "trim"),
        box([4, 14, 5.5], [5.5, 16, 10.5], "trim"), box([10.5, 14, 5.5], [12, 16, 10.5], "trim"), box([5.5, 14, 5.5], [10.5, 15.2, 10.5], "water"),
        box([1, 9, 7], [2.5, 13.5, 9], "trim"), box([2.5, 12, 7], [5, 13.5, 9], "trim"), box([13.5, 9, 7], [15, 13.5, 9], "trim"), box([11, 12, 7], [13.5, 13.5, 9], "trim")], "display": display})
    bs("reef_amphora", {"variants": {"": {"model": b("reef_amphora")}}})
    item("reef_amphora")
    # statue of two blocks: a base, a fan-shaped shell (on both sides) and its pearl
    fan = [{"from": [12 - .02 * k, 10, 12 + .02 * k], "to": [20 + .02 * k, 31.5 - abs(k - 2) * 2, 20 - .02 * k], "shade": False,
            "rotation": {"origin": [16, 11, 16], "axis": "z", "angle": 45 - 22.5 * k},
            "faces": {f: {"texture": "#shell", "uv": [0, 0, 16, 16]} for f in ("north", "south", "east", "west", "up")}} for k in range(5)]
    model("reef_statue", {"parent": "minecraft:block/block", "ambientocclusion": False,
                          "textures": {**tex, "shell": b("giant_shell"), "pearl": b("reef_pearl"), "scale": b("reef_panel"), "particle": b("smooth_reef_dungeon_stone")}, "elements": [
        box([0, 0, 0], [32, 5, 32], "stone"), box([1.5, 5, 1.5], [30.5, 9, 30.5], "scale"), box([0.5, 9, 0.5], [31.5, 11, 31.5], "trim"), *fan,
        box([11, 11, 5], [21, 21, 27], "pearl"), box([9.5, 12.5, 6.5], [22.5, 19.5, 25.5], "pearl")],
        "display": {**display, "gui": {"rotation": [20, 205, 0], "translation": [4, -4, 0], "scale": [0.36] * 3}}})
    bs("reef_statue", {"variants": {"": {"model": b("reef_statue")}}})
    item("reef_statue")
    model("reef_rod", {"parent": "minecraft:block/block", "textures": tex, "elements": [
        box([6, 0, 6], [10, 16, 10], "bronze"), box([5.5, 7, 5.5], [10.5, 9, 10.5], "trim")], "display": display})
    bs("reef_rod", {"variants": {"axis=y": {"model": b("reef_rod")}, "axis=x": {"model": b("reef_rod"), "x": 90, "y": 90}, "axis=z": {"model": b("reef_rod"), "x": 90}}})
    item("reef_rod")
    # clapper: rod and mass, glowing when the bell can ring
    for state in ("glow", "dim"):
        model(f"tide_bell_{state}", {"parent": "minecraft:block/block", "textures": {**tex, "glow": b(f"tide_bell_{state}")}, "elements": [
            box([6.75, 13, 6.75], [9.25, 32, 9.25], "bronze"), box([5.5, 12, 5.5], [10.5, 14, 10.5], "trim"), box([6, 20, 6], [10, 21, 10], "trim"),
            box([3, 0, 3], [13, 12, 13], "bronze"), box([1, 2, 1], [15, 10, 15], "bronze"),
            box([0.5, 4, 0.5], [15.5, 8, 15.5], "trim"), box([0, 5, 0], [16, 7, 16], "glow")], "display": display})
    bs("tide_bell", {"variants": {"ready=true": {"model": b("tide_bell_glow")}, "ready=false": {"model": b("tide_bell_dim")}}})
    item("tide_bell", b("tide_bell_glow"))
    # gong: 40 px disc and central boss
    disc = [spin(22.5 * k, 0, 19 + 0.01 * k, 7 - 0.01 * k, 9 + 0.01 * k, 4, "bronze") for k in range(16)]
    disc += [spin(22.5 * k, 18 + 0.01 * (k % 2), 20, 6.2 - 0.02 * (k % 2), 9.8 + 0.02 * (k % 2), 4.05, "trim") for k in range(16)]
    disc += [spin(22.5 * k, 10.5, 11.6, 6.5 - 0.02 * (k % 2), 9.5 + 0.02 * (k % 2), 2.35, "trim") for k in range(16)]
    model("reef_gong", {"parent": "minecraft:block/block", "textures": tex, "elements": disc + [
        box([2.5, 2.5, 6], [13.5, 13.5, 10], "bronze"), box([4, 4, 5], [12, 12, 11], "trim"), box([5.5, 5.5, 4.4], [10.5, 10.5, 11.6], "glow"),
        box([1, 26, 7.4], [2.5, 32, 8.6], "trim"), box([13.5, 26, 7.4], [15, 32, 8.6], "trim")],
        "display": {**display, "gui": {"rotation": [0, 180, 0], "scale": [0.38] * 3}}})
    bs("reef_gong", {"variants": {f"facing={d}": {"model": b("reef_gong"), "y": y} for d, y in Y.items()}})
    item("reef_gong")
    st = {"shell": b("giant_shell"), "pearl": b("reef_pearl"), "particle": b("giant_shell")}
    # five ribs in a fan, the longest in the middle: the edge is scalloped like a scallop shell
    ribs = [(-1, 2.4, 2, 0), (2.4, 5.8, 0, 1), (5.8, 10.2, -1, 1.8), (10.2, 13.6, 0, 1), (13.6, 17, 2, 0)]
    base = [box([1, 0, 2], [15, 2, 15], "shell"), box([2, 2, 14], [14, 5, 16], "shell"), box([2.4, 2, 3], [13.6, 2.6, 14], "shell")]
    base += [box([x0, 1, z], [x1, 5, z + 3], "shell") for x0, x1, z, _ in ribs] + [box([-1, 1, 5], [2.4, 5, 14], "shell"), box([13.6, 1, 5], [17, 5, 14], "shell")]
    lid = [box([x0, 5, z], [x1, 7 + up, 15 - (1 if up == 0 else 0)], "shell") for x0, x1, z, up in ribs]
    lid += [box([x0 + .5, 7 + up, z + 3], [x1 - .5, 8.2 + up, 14], "shell") for x0, x1, z, up in ribs] + [box([4, 5, 14.5], [12, 8, 16], "shell")]
    hinge = {"origin": [8, 5, 15], "axis": "x", "angle": 45}
    model("giant_shell_closed", {"parent": "minecraft:block/block", "textures": st, "elements": base + lid})
    model("giant_shell_open", {"parent": "minecraft:block/block", "textures": st, "elements": base + [{**e, "rotation": hinge} for e in lid] + [
        box([5.5, 2.6, 5], [10.5, 8.6, 10], "pearl"), box([5, 3.1, 5.5], [11, 8.1, 9.5], "pearl"), box([6, 3.1, 4.5], [10, 8.1, 10.5], "pearl")]})
    bs("giant_shell", {"variants": {f"facing={d},open={o}": {"model": b("giant_shell_open" if o == "true" else "giant_shell_closed"), "y": y}
                                    for d, y in Y.items() for o in ("true", "false")}})
    item("giant_shell", b("giant_shell_open"))
    model("tide_fountain", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {
        **tex, "water": b("rift_water_still"), "scale": b("reef_panel")}, "elements": [
        box([2, 0, 2], [14, 2, 14], "stone"), box([4, 2, 4], [12, 7, 12], "scale"), box([3, 7, 3], [13, 8, 13], "trim"),
        box([0, 8, 0], [16, 13, 2], "stone"), box([0, 8, 14], [16, 13, 16], "stone"), box([0, 8, 2], [2, 13, 14], "stone"), box([14, 8, 2], [16, 13, 14], "stone"),
        box([-0.3, 13, -0.3], [16.3, 14, 2.2], "trim"), box([-0.3, 13, 13.8], [16.3, 14, 16.3], "trim"), box([-0.3, 13, 2.2], [2.2, 14, 13.8], "trim"), box([13.8, 13, 2.2], [16.3, 14, 13.8], "trim"),
        box([2, 8, 2], [14, 12.5, 14], "water"), box([7, 8, 7], [9, 17, 9], "bronze"), box([6, 17, 6], [10, 18, 10], "trim"), box([6.5, 18, 6.5], [9.5, 21, 9.5], "glow")]})
    bs("tide_fountain", {"variants": {"": {"model": b("tide_fountain")}}})
    item("tide_fountain")


NAMES = {"reef_pillar_base": "Reef Pillar Base", "reef_pillar_capital": "Reef Pillar Capital", "reef_panel": "Reef Scale Tiles", "reef_medallion": "Reef Shell Medallion",
         "reef_ceiling": "Reef Coffered Ceiling", "reef_bronze_trim": "Reef Bronze Trim", "reef_sluice": "Reef Sluice Gate", "reef_glass": "Reef Glass",
         "mossy_reef_dungeon_bricks": "Mossy Reef Dungeon Bricks", "reef_bronze": "Reef Bronze", "reef_grille": "Reef Grille", "reef_valve": "Reef Valve",
         "reef_wheel": "Reef Water Wheel", "reef_gear": "Reef Axle", "reef_cog_arrow": "Reef Turning Arrow", "reef_cog_bearing": "Reef Shaft Bearing", "reef_amphora": "Reef Amphora", "reef_rod": "Reef Bronze Rod", "reef_statue": "Reef Statue", "tide_bell": "Tide Bell", "reef_gong": "Reef Gong", "giant_shell": "Giant Shell", "tide_fountain": "Tide Fountain"}


# ------------------------------------------------------------------ items
def items():
    models = ASSETS / "models/item"
    for name in ("reef_fragment", "carapace_plate"):
        write(models / f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}"}})
    shape = json.loads((ROOT / "blockbench/ranged/models/rift_crystal_shield.json").read_text(encoding="utf-8"))
    s = "hermit_shield"
    write(models / f"{s}.json", {"gui_light": "front", **shape, "textures": {"shield": f"{NS}:item/{s}", "particle": f"{NS}:item/{s}"}, "display": SHIELD,
                                 "overrides": [{"predicate": {"blocking": 1}, "model": f"{NS}:item/{s}_blocking"}]})
    write(models / f"{s}_blocking.json", {"parent": f"{NS}:item/{s}", "display": RAISED})
    merge_tag(RES / "data/minecraft/tags/item/enchantable/durability.json", ids([s]))
    merge_tag(RES / "data/c/tags/item/tools/shield.json", ids([s]))
    write(DATA / f"recipe/crafting/items/{s}.json", {
        "type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["PAP", " P ", " A "],
        "key": {"P": I("carapace_plate"), "A": I("rift_alloy_ingot")}, "result": {"id": f"{NS}:{s}", "count": 1}})
    for egg in ("reef_hermit", "deep_hermit", "moss_crab", "spitting_jar", "spear_fish", "rolling_urchin"):
        write(models / f"{egg}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})


def tags():
    merge_tag(DATA / "tags/block/dungeon.json", ids(list(NAMES)))
    for name in NAMES:
        entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}])


# ------------------------------------------------------------------ loot
def loot(name, weight=1, lo=1, hi=1, components=None):
    e = {"type": "minecraft:item", "name": name if ":" in name else f"{NS}:{name}", "weight": weight}
    f = []
    if hi > 1:
        f.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if components:
        f.append({"function": "minecraft:set_components", "components": components})
    if f:
        e["functions"] = f
    return e


def enchanted(name, lo, hi):
    return {"type": "minecraft:item", "name": name if ":" in name else f"{NS}:{name}", "functions": [
        {"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": lo, "max": hi}, "options": "#minecraft:on_random_loot"}]}


def tables():
    def chest(name, *pools):
        write(DATA / f"loot_table/chests/reef_dungeon/{name}.json", {"type": "minecraft:chest", "pools": list(pools)})

    def few(lo, hi, entries):
        return {"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": entries}

    common = [loot("shard_bread", 6, 2, 4), loot("lantern_berry", 5, 2, 5), loot("minecraft:cooked_cod", 4, 2, 4), loot("crystal_shard", 5, 2, 5),
              loot("minecraft:iron_ingot", 5, 2, 5), loot("minecraft:gold_ingot", 3, 1, 4), loot("minecraft:lapis_lazuli", 4, 3, 8),
              loot("ember_crystal", 4, 2, 6), loot("rift_crystal", 2, 1, 2), loot("rift_alloy_ingot", 2, 1, 2), loot("minecraft:arrow", 4, 4, 12),
              loot("minecraft:diamond", 1)]
    cell = {"rolls": 1, "entries": [loot("rift_cell", components={f"{NS}:cell_charge": 8})]}
    chest("room", few(3, 6, common))
    chest("wing", few(5, 8, common), {"rolls": 1, "entries": [loot("rift_crystal", 1, 1, 3)]}, {"rolls": 1, "entries": [enchanted("minecraft:book", 8, 18)]})
    chest("temple", few(4, 6, common), {"rolls": 1, "entries": [loot("rift_alloy_ingot", 1, 1, 3)]})
    chest("guardians", {"rolls": 1, "entries": [loot("minecraft:diamond", 1, 2, 2)]}, {"rolls": 1, "entries": [loot("rift_core")]}, cell)
    chest("fountain", {"rolls": 1, "entries": [loot("carapace_plate", 1, 2, 4)]}, {"rolls": 2, "entries": [enchanted("minecraft:book", 14, 24)]}, few(3, 5, common))
    gear = [f"rift_crystal_{n}" for n in ("sword", "axe", "pickaxe", "helmet", "chestplate", "leggings", "boots", "shield", "bow")]
    chest("deep", {"rolls": 2, "entries": [enchanted(n, 26, 34) for n in gear]}, {"rolls": 2, "entries": [enchanted("minecraft:book", 26, 34)]},
          {"rolls": 1, "entries": [loot("rift_alloy_ingot", 1, 6, 12)]}, {"rolls": 1, "entries": [loot("rift_core", 1, 1, 2)]},
          {"rolls": 1, "entries": [loot("minecraft:golden_apple", 1, 1, 3)]}, {"rolls": 1, "entries": [loot("carapace_plate", 1, 4, 8)]})
    write(DATA / "loot_table/gameplay/giant_shell.json", {"type": "minecraft:gift", "pools": [few(1, 2, [
        loot("rift_crystal", 5, 1, 2), loot("crystal_shard", 6, 3, 6), loot("minecraft:raw_iron", 5, 2, 5), loot("minecraft:raw_gold", 4, 2, 4),
        loot("minecraft:lapis_lazuli", 4, 4, 9), loot("ember_crystal", 4, 3, 6), loot("minecraft:diamond", 1)])]})
    write(DATA / "loot_table/entities/reef_hermit.json", {"type": "minecraft:entity", "pools": [
        # provisional blueprint (distribution to be reviewed at step 6j): the forest keeps the crusher
        {"rolls": 1, "entries": [loot("blueprint", components={f"{NS}:blueprint_machine": f"{NS}:rift_press"})]},
        {"rolls": 1, "entries": [loot("carapace_plate", 1, 6, 10)]}, {"rolls": 1, "entries": [loot("rift_alloy_ingot", 1, 3, 6)]}]})
    write(DATA / "loot_table/entities/moss_crab.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1, "entries": [loot("minecraft:cod", 2), loot("golden_moss_carpet", 2, 1, 2), {"type": "minecraft:empty", "weight": 3}]}]})
    write(DATA / "loot_table/entities/spear_fish.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1, "entries": [loot("minecraft:cod", 3), {"type": "minecraft:empty", "weight": 2}]}]})
    write(DATA / "loot_table/entities/rolling_urchin.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1, "entries": [loot("crystal_shard", 2, 1, 2), {"type": "minecraft:empty", "weight": 2}]}]})
    for name in ("spitting_jar", "deep_hermit", "reef_shell"):
        write(DATA / f"loot_table/entities/{name}.json", {"type": "minecraft:entity", "pools": []})


# ------------------------------------------------------------------ health bars: the Guardian's frame, recoloured
def bars():
    gui = ASSETS / "textures/gui/boss_bar"
    for boss, hue, val, fill in (("reef_hermit", 0.10, 1.25, 0.48), ("deep_hermit", 0.075, 0.95, 0.62)):
        frame = Image.open(gui / "sylvan_guardian_frame.png").convert("RGBA")
        for x in range(frame.width):
            for y in range(frame.height):
                r, g, bl, a = frame.getpixel((x, y))
                if a:
                    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, bl / 255)
                    gem = s > 0.35 and 0.45 < h < 0.6
                    c = colorsys.hsv_to_rgb(0.02 if boss == "deep_hermit" else 0.12, 0.75, v) if gem else colorsys.hsv_to_rgb(hue, 0.42, min(1, v * val))
                    frame.putpixel((x, y), (*[int(k * 255) for k in c], a))
        # the Guardian's dead branches become shells: everything that sticks out of the frame is removed
        d = ImageDraw.Draw(frame)
        d.rectangle((0, 0, 223, 13), fill=(0, 0, 0, 0))
        for cx in (11, 212):
            for i in range(-9, 10):
                top = 14 - int(math.sqrt(81 - i * i) * 0.8)
                for y in range(top, 15):
                    shade = 0.75 + 0.25 * (abs(i) % 3 == 0) - 0.02 * abs(i)
                    c = colorsys.hsv_to_rgb(hue, 0.28 if y > top else 0.5, min(1, shade * val * (0.55 if y == top else 0.85)))
                    frame.putpixel((min(223, max(0, cx + i)), y), (*[int(k * 255) for k in c], 255))
        frame.save(gui / f"{boss}_frame.png")
        shift(gui / "sylvan_guardian_fill.png", gui / f"{boss}_fill.png", fill, 1.0, 1.0)
        shift(gui / "sylvan_guardian_sealed.png", gui / f"{boss}_sealed.png", 0.12, 1.4, 1.05)


# ------------------------------------------------------------------ sounds specific to the dungeon (synthesis)
RATE = 44100


def partials(dur, freqs, decays, amps, attack=0.004):
    t = np.arange(int(dur * RATE)) / RATE
    x = sum(a * np.sin(2 * np.pi * f * t + i) * np.exp(-t * d) for i, (f, d, a) in enumerate(zip(freqs, decays, amps)))
    return x * np.minimum(1, t / attack)


def lowpass(x, k):
    f = np.fft.rfft(x)
    fr = np.fft.rfftfreq(len(x), 1 / RATE)
    return np.fft.irfft(f / (1 + (fr / k) ** 4), len(x))


def ogg(name, x, peak=0.8, stereo=False):
    path = ASSETS / f"sounds/{name}.ogg"
    path.parent.mkdir(parents=True, exist_ok=True)
    x = np.asarray(x, dtype=np.float64)
    x = x / np.abs(x).max() * peak
    fade = min(2000, len(x) // 4)
    x[-fade:] *= np.linspace(1, 0, fade)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1",
                    "-c:a", "libvorbis", "-q:a", "3", str(path)], input=x.astype("<f4").tobytes(), check=True)


def sounds():
    t5 = np.arange(5 * RATE) / RATE
    base = 98
    ogg("dungeon/tide_bell", partials(5, [base * k for k in (0.5, 1, 1.19, 1.5, 2, 2.74, 3.76)], [0.5, 0.8, 1.1, 1.3, 1.8, 2.6, 4], [0.6, 1, 0.7, 0.5, 0.8, 0.4, 0.3]))
    ogg("dungeon/reef_gong", partials(6, [54 * k for k in (1, 1.52, 2.03, 2.71, 3.4, 4.2, 5.3)], [0.35, 0.5, 0.6, 0.9, 1.2, 1.7, 2.4],
                                      [1, 0.8, 0.7, 0.6, 0.5, 0.5, 0.4], 0.02) + 0.25 * lowpass(rng.normal(0, 1, 6 * RATE), 900) * np.exp(-np.arange(6 * RATE) / RATE * 1.5))
    rush = lowpass(rng.normal(0, 1, 5 * RATE), 700) * (0.4 + 0.6 * np.sin(np.pi * t5 / 5)) * (1 + 0.35 * np.sin(2 * np.pi * 1.7 * t5 + 2 * np.sin(2 * np.pi * 0.4 * t5)))
    ogg("dungeon/lake_drain", rush + 0.5 * np.sin(2 * np.pi * (46 - 3 * t5) * t5) * np.sin(np.pi * t5 / 5), 0.75)
    # cries of the Hermit: dry clacks and breath in a large hollow shell
    for i in range(3):
        n = int(1.1 * RATE)
        t = np.arange(n) / RATE
        f = 74 - 9 * i
        voice = np.tanh(2.2 * np.sin(2 * np.pi * f * t + 3.2 * np.sin(2 * np.pi * (11 + 2 * i) * t))) * np.sin(np.pi * np.minimum(1, t / 1.1)) ** 0.7
        air = lowpass(rng.normal(0, 1, n), 1400) * np.sin(np.pi * t / 1.1) * 1.3
        ogg(f"creature/reef_hermit_ambient{i + 1}", lowpass(voice, 1100 - 150 * i) + 0.5 * air, 0.7)
    n = int(2.4 * RATE)
    t = np.arange(n) / RATE
    roar = np.tanh(3 * np.sin(2 * np.pi * (62 + 26 * np.exp(-t * 1.6)) * t + 4 * np.sin(2 * np.pi * 17 * t))) * np.minimum(1, t / 0.15) * np.exp(-np.maximum(0, t - 1.2) * 2.2)
    ogg("creature/reef_hermit_roar", lowpass(roar, 1500) + 0.7 * lowpass(rng.normal(0, 1, n), 1100) * np.minimum(1, t / 0.2) * np.exp(-t * 1.1), 0.85)
    for i in range(2):
        n = int(0.7 * RATE)
        t = np.arange(n) / RATE
        crack = rng.normal(0, 1, n) * np.exp(-t * 55) + 0.9 * np.sin(2 * np.pi * (58 - 6 * i) * t) * np.exp(-t * 8)
        ogg(f"creature/reef_hermit_claw{i + 1}", lowpass(crack, 3200), 0.85)
    for i in range(3):
        n = int(0.28 * RATE)
        t = np.arange(n) / RATE
        clicks = sum(np.where(t >= s, np.exp(-(t - s) * 160) * np.sin(2 * np.pi * (1500 + 260 * i + 400 * k) * (t - s)), 0) for k, s in enumerate((0, 0.05, 0.11 + 0.02 * i)))
        ogg(f"creature/moss_crab_ambient{i + 1}", clicks, 0.45)
    index = {
        "dimension.dungeon.tide_bell": (["dungeon/tide_bell"], ("Une cloche sonne", "Bell tolls")),
        "dimension.dungeon.reef_gong": (["dungeon/reef_gong"], ("Un gong résonne", "Gong resounds")),
        "dimension.dungeon.lake_drain": (["dungeon/lake_drain"], ("L'eau s'engouffre", "Water rushes")),
        "dimension.creature.reef_hermit.ambient": ([f"creature/reef_hermit_ambient{i}" for i in (1, 2, 3)], ("L'Ermite souffle", "Hermit rumbles")),
        "dimension.creature.reef_hermit.roar": (["creature/reef_hermit_roar"], ("L'Ermite rugit", "Hermit roars")),
        "dimension.creature.reef_hermit.claw": ([f"creature/reef_hermit_claw{i}" for i in (1, 2)], ("Une pince s'abat", "Claw slams")),
        "dimension.creature.moss_crab.ambient": ([f"creature/moss_crab_ambient{i}" for i in (1, 2, 3)], ("Un crabe cliquette", "Crab clicks")),
    }
    path = ASSETS / "sounds.json"
    known = json.loads(path.read_text(encoding="utf-8"))
    for name, (files, (fr, en)) in index.items():
        sub = "subtitles.therift." + name.removeprefix("dimension.")
        known[name] = {"subtitle": sub, "sounds": [f"{NS}:{f}" for f in files]}
        TEXTS[sub] = (fr, en)
    known["dimension.music.reef_boss"] = {"sounds": [{"name": f"{NS}:music/reef_boss", "stream": True}]}
    path.write_text(json.dumps(known, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    # 'Balefire' by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(ROOT / "blockbench/music/balefire.mp3"), "-map_metadata", "-1", "-vn", "-ac", "2", "-ar", "44100",
                    "-c:a", "libvorbis", "-q:a", "3", str(ASSETS / "sounds/music/reef_boss.ogg")], check=True)


# ------------------------------------------------------------------ texts
TEXTS = {
    "item.therift.reef_cog_small": ("Small Reef Cogwheel",) * 2,
    "item.therift.reef_cog_medium": ("Medium Reef Cogwheel",) * 2,
    "item.therift.reef_cog_large": ("Large Reef Cogwheel",) * 2,
    "item.therift.reef_fragment": ("Reef Fragment",) * 2,
    "item.therift.carapace_plate": ("Carapace Plate",) * 2,
    "item.therift.hermit_shield": ("Hermit's Shield",) * 2,
    "tooltip.therift.hermit_shield": ("Un coup bloqué repousse l'attaquant", "A blocked hit throws the attacker back"),
    "entity.therift.reef_hermit": ("Lagoon Hermit",) * 2,
    "entity.therift.deep_hermit": ("Hermit of the Depths",) * 2,
    "entity.therift.moss_crab": ("Moss Crab",) * 2,
    "entity.therift.spitting_jar": ("Spitting Jar",) * 2,
    "entity.therift.spear_fish": ("Spear Fish",) * 2,
    "entity.therift.rolling_urchin": ("Rolling Urchin",) * 2,
    "item.therift.spear_fish_spawn_egg": ("Spear Fish Spawn Egg",) * 2,
    "item.therift.rolling_urchin_spawn_egg": ("Rolling Urchin Spawn Egg",) * 2,
    "entity.therift.reef_shell": ("Empty Shell",) * 2,
    "entity.therift.rolling_boulder": ("Rolling Boulder",) * 2,
    "entity.therift.water_ball": ("Water Ball",) * 2,
    "item.therift.reef_hermit_spawn_egg": ("Lagoon Hermit Spawn Egg",) * 2,
    "item.therift.deep_hermit_spawn_egg": ("Hermit of the Depths Spawn Egg",) * 2,
    "item.therift.moss_crab_spawn_egg": ("Moss Crab Spawn Egg",) * 2,
    "item.therift.spitting_jar_spawn_egg": ("Spitting Jar Spawn Egg",) * 2,
    "message.therift.reef_protected": ("L'Ermite protège ces murs", "The Hermit protects these walls"),
    "message.therift.reef_dry": ("Le passage du lac est à sec", "The way across the lake is dry"),
    "message.therift.reef_no_escape": ("Les grilles de l'arène te retiennent", "The gates of the arena hold you back"),
    "message.therift.fountain_cost": ("Il faut une plaque de carapace ou un cristal de faille", "It needs a carapace plate or a rift crystal"),
    "message.therift.flood_clock": ("Crue : %s s", "Flood: %s s"),
    "message.therift.guardians_locked": ("Quatre alcôves, quatre sceaux : %s sur 4", "Four alcoves, four seals: %s of 4"),
    "message.therift.shell_closed": ("Ce coquillage est refermé pour quelques jours", "This shell is closed for a few days"),
    # voice of the final boss, first victory over the Hermit (draft, to be proofread by the team)
    "voice.therift.boss_reef_1": ("Alors le vieil ermite a fini par lâcher sa coquille.", "So the old hermit has finally let go of its shell."),
    "voice.therift.boss_reef_2": ("Je lui avais laissé un lac entier. Il ne lui restait que ça de sa mer.", "I had left it a whole lake. It was all that remained of its sea."),
    "voice.therift.boss_reef_3": ("La forêt est à toi, maintenant. Elle est moins patiente que lui.", "The forest is yours now. It is less patient than he was."),
}


def lang():
    for i, file in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({f"block.{NS}.{k}": v for k, v in NAMES.items()})
        obj.update({k: v[i] for k, v in TEXTS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    textures(); blocks(); tags(); lang()
    if "blocks" not in sys.argv[1:]:  # "python tools/make_reef_dungeon.py blocks": only the blocks, without the items, the loot or the sounds
        item_textures(); items(); tables(); bars(); sounds()
    print(len(NAMES), "blocs,", len(TEXTS), "textes")
