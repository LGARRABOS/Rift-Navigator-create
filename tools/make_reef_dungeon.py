"""Ressources du donjon des recifs (etape 6f, premier donjon) : blocs a mecanique (ReefDungeonContent), objets, butin, textes, sons,
barres de vie. La gamme de pierre blonde vient de make_dungeons.py, les creatures de make_reef_dungeon_mobs.py.
Lancer depuis la racine : python tools/make_reef_dungeon.py (ffmpeg pour les sons et la musique)."""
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
from make_ranged import RAISED, SHIELD  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/dungeons/textures_v3"
ITEMS = ASSETS / "textures/item"
rng = np.random.default_rng(45)


# ------------------------------------------------------------------ textures
def grain(color, amount=9, size=16):
    px = np.zeros((size, size, 4), np.uint8)
    n = rng.normal(0, amount, (size, size, 1))
    px[..., :3] = np.clip(np.array(color) + n, 0, 255)
    px[..., 3] = 255
    return Image.fromarray(px)


def textures():
    shutil.copy(SRC / "briques_mousse_recifs.png", TEX / "mossy_reef_dungeon_bricks.png")
    bronze = Image.open(SRC / "bronze_recifs.png").convert("RGBA")
    bronze.save(TEX / "reef_bronze.png")
    grille = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            v, h = x % 5, y % 8
            if v in (0, 1) or h in (3, 4):
                r, g, bl, _ = bronze.getpixel((x, y))
                k = 1.12 if v == 0 or h == 3 else 0.72
                grille.putpixel((x, y), (min(255, int(r * k)), min(255, int(g * k)), min(255, int(bl * k)), 255))
    grille.save(TEX / "reef_grille.png")
    shell = grain((232, 202, 188), 5)
    for x in range(16):
        for y in range(16):
            r, g, bl, _ = shell.getpixel((x, y))
            k = (1.06, 1.0, 0.86, 0.94)[x % 4] * (0.93 if y % 6 == 5 else 1)
            shell.putpixel((x, y), (min(255, int(r * k)), min(255, int(g * k * 0.98)), min(255, int(bl * k)), 255))
    shell.save(TEX / "giant_shell.png")
    pearl = grain((236, 240, 255), 3)
    ImageDraw.Draw(pearl).rectangle((2, 2, 6, 5), fill=(255, 255, 255, 255))
    ImageDraw.Draw(pearl).rectangle((9, 11, 15, 15), fill=(196, 188, 236, 255))
    pearl.save(TEX / "reef_pearl.png")
    grain((250, 196, 92), 10).save(TEX / "tide_bell_glow.png")
    grain((118, 96, 74), 8).save(TEX / "tide_bell_dim.png")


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
    # bouclier de l'Ermite : forme du bouclier de cristal, matiere de la carapace, bande turquoise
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


# ------------------------------------------------------------------ modeles
def box(a, c, tex, rot=None, skip=()):
    e = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in c],
         "faces": {f: {"uv": [0, 0, 16, 16], "texture": f"#{tex}"} for f in ("north", "south", "east", "west", "up", "down") if f not in skip}}
    if rot:
        e["rotation"] = rot
    return e


def spin(angle, lo, hi, z0, z1, half, tex):
    """Barre a la distance lo..hi du centre, dans la direction ``angle`` (degres), dans le plan de la roue."""
    side = round(angle / 90) % 4
    rest = angle - 90 * round(angle / 90)
    x0, y0, x1, y1 = [(8 - half, 8 + lo, 8 + half, 8 + hi), (8 - hi, 8 - half, 8 - lo, 8 + half), (8 - half, 8 - hi, 8 + half, 8 - lo),
                      (8 + lo, 8 - half, 8 + hi, 8 + half)][side]
    return box([x0, y0, z0], [x1, y1, z1], tex, {"origin": [8, 8, 8], "axis": "z", "angle": rest} if rest else None)


Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def valve(turn):
    a = 22.5 * turn
    parts = [box([5, 5, 6], [11, 11, 16], "bronze"), box([6, 6, 2.5], [10, 10, 6], "glow"),
             box([3, 0, 12], [13, 16, 16], "stone")]
    parts += [spin(a + 90 * k, 1, 12, 4, 5.5, 1, "bronze") for k in range(4)]
    parts += [spin(a + 45 * k, 11 + 0.02 * (k % 2), 13.4 + 0.02 * (k % 2), 3.5 - 0.02 * (k % 2), 6 + 0.02 * (k % 2), 5.6, "bronze") for k in range(8)]
    return parts


def blocks():
    tex = {"bronze": b("reef_bronze"), "stone": b("smooth_reef_dungeon_stone"), "glow": b("tide_bell_glow"), "particle": b("reef_bronze")}
    for name in ("mossy_reef_dungeon_bricks", "reef_bronze"):
        model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": b(name)}})
        bs(name, {"variants": {"": {"model": b(name)}}})
        item(name)
    model("reef_grille", {"parent": "minecraft:block/cube_all", "textures": {"all": b("reef_grille")}, "render_type": "minecraft:cutout"})
    bs("reef_grille", {"variants": {"": {"model": b("reef_grille")}}})
    item("reef_grille")
    display = {"gui": {"rotation": [20, 205, 0], "translation": [0, 0, 0], "scale": [0.52] * 3},
               "ground": {"scale": [0.3] * 3}, "fixed": {"scale": [0.5] * 3},
               "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3] * 3},
               "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.3] * 3}}
    for t in range(4):
        model(f"reef_valve_{t}", {"parent": "minecraft:block/block", "textures": tex, "elements": valve(t), "display": display})
    bs("reef_valve", {"variants": {f"facing={d},turn={t}": {"model": b(f"reef_valve_{t}"), "y": y} for d, y in Y.items() for t in range(4)}})
    item("reef_valve", b("reef_valve_0"))
    model("reef_wheel", {"parent": "minecraft:block/block", "textures": tex, "elements": [
        box([2, 2, 0], [14, 14, 16], "bronze"), box([5, 5, -4], [11, 11, 20], "glow")]})
    bs("reef_wheel", {"variants": {f"facing={d}": {"model": b("reef_wheel"), "y": y} for d, y in Y.items()}})
    item("reef_wheel")
    # battant : tige et masse, lumineuse quand la cloche peut sonner
    for state in ("glow", "dim"):
        model(f"tide_bell_{state}", {"parent": "minecraft:block/block", "textures": {**tex, "glow": b(f"tide_bell_{state}")}, "elements": [
            box([6.5, 9, 6.5], [9.5, 32, 9.5], "bronze"), box([1, 0, 1], [15, 12, 15], "bronze"), box([0, 3, 0], [16, 8, 16], "glow")], "display": display})
    bs("tide_bell", {"variants": {"ready=true": {"model": b("tide_bell_glow")}, "ready=false": {"model": b("tide_bell_dim")}}})
    item("tide_bell", b("tide_bell_glow"))
    # gong : disque de 40 px et bosse centrale
    disc = [spin(22.5 * k, 0, 20 + 0.01 * k, 7 - 0.01 * k, 9 + 0.01 * k, 4.2, "bronze") for k in range(16)]
    model("reef_gong", {"parent": "minecraft:block/block", "textures": tex, "elements": disc + [
        box([4, 4, 5], [12, 12, 11], "glow"), box([1, 26, 7.4], [2.5, 32, 8.6], "bronze"), box([13.5, 26, 7.4], [15, 32, 8.6], "bronze")],
        "display": {**display, "gui": {"rotation": [0, 180, 0], "scale": [0.38] * 3}}})
    bs("reef_gong", {"variants": {f"facing={d}": {"model": b("reef_gong"), "y": y} for d, y in Y.items()}})
    item("reef_gong")
    st = {"shell": b("giant_shell"), "pearl": b("reef_pearl"), "particle": b("giant_shell")}
    base = [box([0, 0, 0], [16, 3, 16], "shell"), box([-1, 2, -1], [17, 5, 2], "shell"), box([-1, 2, 2], [2, 5, 16], "shell"), box([14, 2, 2], [17, 5, 16], "shell")]
    lid = [box([-1, 5, -1], [17, 8, 16], "shell"), box([2, 8, 2], [14, 10, 15], "shell")]
    hinge = {"origin": [8, 5, 15], "axis": "x", "angle": 45}
    model("giant_shell_closed", {"parent": "minecraft:block/block", "textures": st, "elements": base + lid})
    model("giant_shell_open", {"parent": "minecraft:block/block", "textures": st, "elements": base + [{**e, "rotation": hinge} for e in lid] + [
        box([5, 4, 5], [11, 10, 11], "pearl")]})
    bs("giant_shell", {"variants": {f"facing={d},open={o}": {"model": b("giant_shell_open" if o == "true" else "giant_shell_closed"), "y": y}
                                    for d, y in Y.items() for o in ("true", "false")}})
    item("giant_shell", b("giant_shell_open"))
    model("tide_fountain", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {
        **tex, "water": b("rift_water_still"), "ch": b("chiseled_reef_dungeon_bricks")}, "elements": [
        box([2, 0, 2], [14, 8, 14], "stone"), box([0, 8, 0], [16, 14, 2], "ch"), box([0, 8, 14], [16, 14, 16], "ch"),
        box([0, 8, 2], [2, 14, 14], "ch"), box([14, 8, 2], [16, 14, 14], "ch"), box([2, 8, 2], [14, 12.5, 14], "water"),
        box([7, 8, 7], [9, 18, 9], "bronze"), box([6, 18, 6], [10, 20, 10], "glow")]})
    bs("tide_fountain", {"variants": {"": {"model": b("tide_fountain")}}})
    item("tide_fountain")


NAMES = {"mossy_reef_dungeon_bricks": "Mossy Reef Dungeon Bricks", "reef_bronze": "Reef Bronze", "reef_grille": "Reef Grille", "reef_valve": "Reef Valve",
         "reef_wheel": "Reef Water Wheel", "tide_bell": "Tide Bell", "reef_gong": "Reef Gong", "giant_shell": "Giant Shell", "tide_fountain": "Tide Fountain"}


# ------------------------------------------------------------------ objets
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
    for egg in ("reef_hermit", "deep_hermit", "moss_crab", "spitting_jar"):
        write(models / f"{egg}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})


def tags():
    merge_tag(DATA / "tags/block/dungeon.json", ids(list(NAMES)))
    for name in NAMES:
        entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}])


# ------------------------------------------------------------------ butin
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
        # plan provisoire (repartition revue a l'etape 6j) : la foret garde le broyeur
        {"rolls": 1, "entries": [loot("blueprint", components={f"{NS}:blueprint_machine": f"{NS}:rift_press"})]},
        {"rolls": 1, "entries": [loot("carapace_plate", 1, 6, 10)]}, {"rolls": 1, "entries": [loot("rift_alloy_ingot", 1, 3, 6)]}]})
    write(DATA / "loot_table/entities/moss_crab.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1, "entries": [loot("minecraft:cod", 2), loot("golden_moss_carpet", 2, 1, 2), {"type": "minecraft:empty", "weight": 3}]}]})
    for name in ("spitting_jar", "deep_hermit", "reef_shell"):
        write(DATA / f"loot_table/entities/{name}.json", {"type": "minecraft:entity", "pools": []})


# ------------------------------------------------------------------ barres de vie : cadre du Gardien, recolore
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
        # les branches mortes du Gardien deviennent des coquillages : tout ce qui depasse du cadre est retire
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


# ------------------------------------------------------------------ sons propres au donjon (synthese)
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
    # cris de l'Ermite : claquements secs et souffle dans une grande coquille creuse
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


# ------------------------------------------------------------------ textes
TEXTS = {
    "item.therift.reef_fragment": ("Reef Fragment",) * 2,
    "item.therift.carapace_plate": ("Carapace Plate",) * 2,
    "item.therift.hermit_shield": ("Hermit's Shield",) * 2,
    "tooltip.therift.hermit_shield": ("Un coup bloqué repousse l'attaquant", "A blocked hit throws the attacker back"),
    "entity.therift.reef_hermit": ("Lagoon Hermit",) * 2,
    "entity.therift.deep_hermit": ("Hermit of the Depths",) * 2,
    "entity.therift.moss_crab": ("Moss Crab",) * 2,
    "entity.therift.spitting_jar": ("Spitting Jar",) * 2,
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
    # voix du boss final, premiere victoire sur l'Ermite (ebauche, a relire par Luc)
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
    textures(); item_textures(); blocks(); items(); tags(); tables(); bars(); sounds(); lang()
    print(len(NAMES), "blocs,", len(TEXTS), "textes")
