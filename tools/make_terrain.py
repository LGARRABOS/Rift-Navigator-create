# Resources of The Rift's terrain (TerrainContent): textures, blockstates, models, loot, tags, languages.
# Source textures: blockbench/terrain/textures (blockbench/terrain/terrain.py, sheet approved by the team on 20 December 2026).
# Run from the root: python -I tools/make_terrain.py
import json
import math
import shutil
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/therift"
DATA = RES / "data/therift"
SRC_TEX = ROOT / "blockbench/terrain/textures"
TEX = ASSETS / "textures/block"
NS = "therift"

# name of the source texture -> name in the mod
COPY = {
    "pierre_d_abime": "abyss_stone",
    "terre_de_faille": "rift_dirt",
    "herbe_de_faille_dessus": "rift_grass_block_top",
    "herbe_de_faille_cote": "rift_grass_block_side",
}

WATER = [(70, 34, 132), (92, 48, 166), (116, 66, 196), (160, 112, 232)]  # palette of terrain.py
WATER_ALPHA = 200


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def b(name):
    return f"{NS}:block/{name}"


def ids(names):
    return [f"{NS}:{n}" for n in names]


# ------------------------------------------------------------------ textures
def shade(field):
    out = np.zeros(field.shape + (4,), np.uint8)
    idx = np.digitize(field, [-1, .3, 1.4])
    for i, c in enumerate(WATER):
        out[idx == i, :3] = c
    out[..., 3] = WATER_ALPHA
    return out


def water_textures():
    """Water: still image of the animated sheet (32 frames, both swells loop), 32 x 32 flow going down."""
    n = 32
    noise = np.random.default_rng(8).normal(0, .3, (16, 16))  # same noise as terrain.py: frame 0 = sheet
    yy, xx = np.mgrid[0:16, 0:16]
    still = Image.new("RGBA", (16, 16 * n))
    for f in range(n):
        p = 2 * math.pi * f / n
        field = (np.sin((xx + yy * .5) * 2 * np.pi / 8 - p) + np.sin((xx * .5 - yy) * 2 * np.pi / 16 + p) * .8
                 + np.roll(noise, f // 4, axis=1))
        still.paste(Image.fromarray(shade(field)), (0, 16 * f))
    still.save(TEX / "rift_water_still.png")
    write(TEX / "rift_water_still.png.mcmeta", {"animation": {"frametime": 2}})

    rng = np.random.default_rng(9)
    noise = rng.normal(0, .3, (32, 32))
    yy, xx = np.mgrid[0:32, 0:32]
    flow = Image.new("RGBA", (32, 32 * n))
    for f in range(n):
        shift = f  # 1 pixel per frame: loops in 32 frames
        field = (np.sin((yy - shift) * 2 * np.pi / 16 + np.sin(xx * 2 * np.pi / 32) * 1.5) * 1.1
                 + np.sin(xx * 2 * np.pi / 8) * .4 + np.roll(noise, shift, axis=0))
        flow.paste(Image.fromarray(shade(field)), (0, 32 * f))
    flow.save(TEX / "rift_water_flow.png")
    write(TEX / "rift_water_flow.png.mcmeta", {"animation": {"frametime": 2}})

    still.crop((0, 0, 16, 16)).save(TEX / "rift_water_overlay.png")


def textures():
    for src, dst in COPY.items():
        shutil.copy(SRC_TEX / f"{src}.png", TEX / f"{dst}.png")
    water_textures()


# ------------------------------------------------------------------ models and blockstates
def model(name, obj):
    write(ASSETS / f"models/block/{name}.json", obj)


def bs(name, obj):
    write(ASSETS / f"blockstates/{name}.json", obj)


def item(name, parent=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": parent or f"{NS}:block/{name}"})


def cube_all(name, tex=None):
    model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": b(tex or name)}})
    bs(name, {"variants": {"": {"model": b(name)}}})
    item(name)


def models_and_states():
    cube_all("abyss_stone")
    cube_all("rift_dirt")
    model("rift_grass_block", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": b("rift_grass_block_top"), "bottom": b("rift_dirt"), "side": b("rift_grass_block_side"),
        "particle": b("rift_dirt")}})
    # turned at random on the top, like grass
    bs("rift_grass_block", {"variants": {"": [{"model": b("rift_grass_block")},
                                              {"model": b("rift_grass_block"), "y": 90},
                                              {"model": b("rift_grass_block"), "y": 180},
                                              {"model": b("rift_grass_block"), "y": 270}]}})
    item("rift_grass_block")
    # water: the rendering comes from IClientFluidTypeExtensions, the model only gives the particles
    model("rift_water", {"textures": {"particle": b("rift_water_still")}})
    bs("rift_water", {"variants": {"": {"model": b("rift_water")}}})
    write(ASSETS / "models/item/rift_water_bucket.json", {
        "parent": "neoforge:item/bucket", "loader": "neoforge:fluid_container", "fluid": f"{NS}:rift_water"})


# ------------------------------------------------------------------ data
BLOCKS = ["abyss_stone", "rift_dirt", "rift_grass_block"]
PICKAXE = ["abyss_stone"]
SHOVEL = ["rift_dirt", "rift_grass_block"]


def pool(entries):
    return {"rolls": 1, "bonus_rolls": 0, "entries": entries, "conditions": [{"condition": "minecraft:survives_explosion"}]}


def table(name, pools):
    write(DATA / f"loot_table/blocks/{name}.json",
          {"type": "minecraft:block", "pools": pools, "random_sequence": f"{NS}:blocks/{name}"})


SILK = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
    {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}


def loot():
    for name in ("abyss_stone", "rift_dirt"):
        table(name, [pool([{"type": "minecraft:item", "name": f"{NS}:{name}"}])])
    # grass: itself with silk touch, otherwise rift dirt
    table("rift_grass_block", [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"{NS}:rift_grass_block", "conditions": [SILK]},
        {"type": "minecraft:item", "name": f"{NS}:rift_dirt", "conditions": [{"condition": "minecraft:survives_explosion"}]},
    ]}]}])


def merge_tag(path, values):
    """Adds values to a tag without touching those of the other scripts."""
    obj = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {"replace": False, "values": []}
    for v in values:
        if v not in obj["values"]:
            obj["values"].append(v)
    write(path, obj)


def tags():
    write(DATA / "tags/block/terrain.json", {"replace": False, "values": ids(BLOCKS)})
    # ground of The Rift's plants (milestone 6e); not minecraft:dirt: vanilla plants do not grow there
    merge_tag(DATA / "tags/block/rift_soil.json", ids(["rift_dirt", "rift_grass_block"]))  # make_biomes.py adds the mosses to it
    merge_tag(DATA / "tags/item/rift_soil.json", ids(["rift_dirt", "rift_grass_block"]))
    mc = RES / "data/minecraft/tags"
    merge_tag(mc / "block/mineable/pickaxe.json", ids(PICKAXE))
    merge_tag(mc / "block/mineable/shovel.json", ids(SHOVEL))
    # swimming, drowning, fishing, putting out fire: behaves like water
    merge_tag(mc / "fluid/water.json", ids(["rift_water", "flowing_rift_water"]))


NAMES = {
    "block.therift.abyss_stone": ("Pierre d'abîme", "Abyss Stone"),
    "block.therift.rift_dirt": ("Terre de faille", "Rift Dirt"),
    "block.therift.rift_grass_block": ("Herbe de faille", "Rift Grass Block"),
    "block.therift.rift_water": ("Eau de faille", "Rift Water"),
    "item.therift.rift_water_bucket": ("Seau d'eau de faille", "Rift Water Bucket"),
}


# Names in English in all languages (asked by the team on 20 December 2026: "everything must be in English")
def lang():
    for file, idx in (("fr_fr", 1), ("en_us", 1)):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        for key, names in NAMES.items():
            obj[key] = names[idx]
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    textures(); models_and_states(); loot(); tags(); lang()
    print(len(BLOCKS) + 1, "blocs (eau comprise)")
