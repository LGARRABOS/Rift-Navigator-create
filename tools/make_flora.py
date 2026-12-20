# Ressources de la flore et des cultures de The Rift (FloraContent) : textures, blockstates, modeles, butin, tags,
# recettes, compostage, langues. Textures sources : blockbench/flora/textures (flora.py, planche_flore_v1).
# Lancer depuis la racine : python -I tools/make_flora.py
import json
import shutil
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, b, ids, item, merge_tag, model, bs, table, write  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/flora/textures"
ITEM_TEX = ASSETS / "textures/item"

# culture (bloc) : (prefixe des textures sources, graines, recolte)
CROPS = {
    "shard_wheat": ("culture_ble", "shard_wheat_seeds", "shard_wheat", "graines_ble", "recolte_ble"),
    "shadow_roots": ("culture_racine", "shadow_root_seeds", "shadow_root", "graines_racine", "recolte_racine"),
    "lantern_berries": ("culture_lanterne", "lantern_berry_seeds", "lantern_berry", "graines_lanterne",
                        "recolte_lanterne"),
}
STAGES = 4

COPY_BLOCK = {
    "buisson_a_fruits": "rift_berry_bush",
    "buisson_a_fruits_mur": "rift_berry_bush_ripe",
    "bulbe_de_brume": "mist_bulb_plant",
    "champignon_lumineux": "glow_mushroom",
    "champignon_lumineux_eteint": "glow_mushroom_off",
    "herbe_haute_de_faille": "rift_short_grass",
    "grande_herbe_bas": "tall_rift_grass_bottom",
    "grande_herbe_haut": "tall_rift_grass_top",
}


# ------------------------------------------------------------------ textures
def rgba(path):
    return np.array(Image.open(path).convert("RGBA"))


def farmland_textures():
    """Terre labouree : terre de faille avec sillons (seche), puis assombrie et bleuie (humide). Provisoire."""
    dirt = rgba(TEX / "rift_dirt.png").astype(np.int16)
    dry = dirt.copy()
    for y in range(16):
        if y % 4 == 0:
            dry[y, :, :3] = dry[y, :, :3] * 0.62          # creux du sillon
        elif y % 4 == 1:
            dry[y, :, :3] = dry[y, :, :3] * 0.82          # ombre sous la crete
        elif y % 4 == 3:
            dry[y, :, :3] = np.minimum(dry[y, :, :3] * 1.12, 255)  # crete eclairee
    moist = dry.copy()
    moist[..., :3] = moist[..., :3] * np.array([0.62, 0.6, 0.72])
    Image.fromarray(dry.clip(0, 255).astype(np.uint8)).save(TEX / "rift_farmland.png")
    Image.fromarray(moist.clip(0, 255).astype(np.uint8)).save(TEX / "rift_farmland_moist.png")


def berries_icon():
    """Baies de faille : trois baies aux couleurs des fruits du buisson mur. Provisoire."""
    bush = rgba(SRC / "buisson_a_fruits.png").astype(int)
    ripe = rgba(SRC / "buisson_a_fruits_mur.png").astype(int)
    changed = (np.abs(ripe - bush).sum(axis=2) > 30) & (ripe[..., 3] > 0)
    cols = ripe[changed][:, :3]
    cols = cols[np.argsort(cols.sum(axis=1))]
    dark, mid, light = cols[0], cols[len(cols) // 2], cols[-1]
    stem = np.array([46, 120, 104])
    img = np.zeros((16, 16, 4), np.uint8)
    for cx, cy in ((5, 9), (10, 10), (8, 5)):
        for y in range(16):
            for x in range(16):
                d = (x - cx) ** 2 + (y - cy) ** 2
                if d <= 6:
                    c = light if (x - cx, y - cy) in ((-1, -1), (-1, 0), (0, -1)) else (dark if d >= 4 else mid)
                    img[y, x] = (*c, 255)
    for x, y in ((8, 2), (9, 1), (10, 1), (7, 3)):
        img[y, x] = (*stem, 255)
    Image.fromarray(img).save(ITEM_TEX / "rift_berries.png")


def bread_icon():
    """Pain d'eclat : miche doree avec des eclats de cristal, d'apres la recolte du ble d'eclat. Provisoire."""
    wheat = rgba(SRC / "recolte_ble.png").astype(int)
    opaque = wheat[wheat[..., 3] > 0][:, :3]
    crystal = opaque[np.argmax(opaque[:, 2] - opaque[:, 1])]  # le pixel le plus violet
    crust = [np.array(c) for c in ((112, 66, 34), (164, 104, 48), (204, 146, 72), (232, 190, 110))]
    img = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            u, v = (x - 7.5) / 6.5, (y - 9) / 3.6
            r = u * u + v * v
            if r <= 1:
                shade = 3 if v < -0.45 else 2 if v < 0.1 else 1 if r < 0.75 else 0
                img[y, x] = (*crust[shade], 255)
    for x, y in ((4, 7), (7, 6), (10, 7), (5, 8), (11, 8)):  # entailles cristallines
        img[y, x] = (*crystal, 255)
    Image.fromarray(img).save(ITEM_TEX / "shard_bread.png")


def textures():
    ITEM_TEX.mkdir(parents=True, exist_ok=True)
    for src, dst in COPY_BLOCK.items():
        shutil.copy(SRC / f"{src}.png", TEX / f"{dst}.png")
    for crop, (prefix, seeds, harvest, src_seeds, src_harvest) in CROPS.items():
        for i in range(STAGES):
            shutil.copy(SRC / f"{prefix}_stade_{i}.png", TEX / f"{crop}_stage{i}.png")
        shutil.copy(SRC / f"{src_seeds}.png", ITEM_TEX / f"{seeds}.png")
        shutil.copy(SRC / f"{src_harvest}.png", ITEM_TEX / f"{harvest}.png")
    farmland_textures()
    berries_icon()
    bread_icon()


# ------------------------------------------------------------------ modeles et blockstates
def cross(name, tex=None):
    model(name, {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout",
                 "textures": {"cross": b(tex or name)}})


def flat_item(name, tex):
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})


def models_and_states():
    # terre labouree
    for name, top in (("rift_farmland", "rift_farmland"), ("rift_farmland_moist", "rift_farmland_moist")):
        model(name, {"parent": "minecraft:block/template_farmland",
                     "textures": {"dirt": b("rift_dirt"), "top": b(top), "particle": b("rift_dirt")}})
    bs("rift_farmland", {"variants": {f"moisture={m}": {"model": b("rift_farmland_moist" if m == 7 else "rift_farmland")}
                                      for m in range(8)}})
    item("rift_farmland")

    # herbes
    cross("rift_short_grass")
    bs("rift_short_grass", {"variants": {"": {"model": b("rift_short_grass")}}})
    flat_item("rift_short_grass", b("rift_short_grass"))
    cross("tall_rift_grass_bottom")
    cross("tall_rift_grass_top")
    bs("tall_rift_grass", {"variants": {"half=lower": {"model": b("tall_rift_grass_bottom")},
                                        "half=upper": {"model": b("tall_rift_grass_top")}}})
    flat_item("tall_rift_grass", b("tall_rift_grass_top"))

    # champignon lumineux (allume / eteint)
    cross("glow_mushroom")
    cross("glow_mushroom_off")
    bs("glow_mushroom", {"variants": {"lit=true": {"model": b("glow_mushroom")},
                                      "lit=false": {"model": b("glow_mushroom_off")}}})
    flat_item("glow_mushroom", b("glow_mushroom"))

    # buisson a fruits : pas de fruits avant l'age 3 ; l'objet est la baie
    cross("rift_berry_bush")
    cross("rift_berry_bush_ripe")
    bs("rift_berry_bush", {"variants": {f"age={a}": {"model": b("rift_berry_bush_ripe" if a == 3 else "rift_berry_bush")}
                                        for a in range(4)}})
    flat_item("rift_berries", f"{NS}:item/rift_berries")

    # bulbe de brume : l'objet (qui se mange) reprend la texture de la plante
    cross("mist_bulb_plant")
    bs("mist_bulb_plant", {"variants": {"": {"model": b("mist_bulb_plant")}}})
    flat_item("mist_bulb", b("mist_bulb_plant"))

    # cultures
    for crop, (_, seeds, harvest, _, _) in CROPS.items():
        for i in range(STAGES):
            model(f"{crop}_stage{i}", {"parent": "minecraft:block/crop", "render_type": "minecraft:cutout",
                                       "textures": {"crop": b(f"{crop}_stage{i}")}})
        bs(crop, {"variants": {f"age={i}": {"model": b(f"{crop}_stage{i}")} for i in range(STAGES)}})
        flat_item(seeds, f"{NS}:item/{seeds}")
        flat_item(harvest, f"{NS}:item/{harvest}")
    flat_item("shard_bread", f"{NS}:item/shard_bread")


# ------------------------------------------------------------------ butin
SHEARS = {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}
DECAY = {"function": "minecraft:explosion_decay"}


def entry(name, count=None, conditions=None, functions=None):
    e = {"type": "minecraft:item", "name": f"{NS}:{name}"}
    funcs = list(functions or [])
    if count:
        funcs.insert(0, {"function": "minecraft:set_count", "count": count, "add": False})
    if funcs:
        e["functions"] = funcs
    if conditions:
        e["conditions"] = conditions
    return e


def simple_pool(e, conditions=None):
    p = {"rolls": 1, "bonus_rolls": 0, "entries": [e]}
    if conditions:
        p["conditions"] = conditions
    return p


def state_is(block, prop, value):
    return {"condition": "minecraft:block_state_property", "block": f"{NS}:{block}", "properties": {prop: str(value)}}


def grass_seeds():
    """Herbe sans cisaille : 1 chance sur 8 de graines de ble d'eclat (comme les graines de ble de l'herbe)."""
    return entry("shard_wheat_seeds", conditions=[{"condition": "minecraft:random_chance", "chance": 0.125}],
                 functions=[{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                             "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 2}}, DECAY])


def loot():
    table("rift_farmland", [simple_pool(entry("rift_dirt"), [{"condition": "minecraft:survives_explosion"}])])
    table("glow_mushroom", [simple_pool(entry("glow_mushroom"), [{"condition": "minecraft:survives_explosion"}])])
    table("rift_short_grass", [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
        entry("rift_short_grass", conditions=[SHEARS]), grass_seeds()]}]}])
    lower = state_is("tall_rift_grass", "half", "lower")
    table("tall_rift_grass", [{"rolls": 1, "bonus_rolls": 0, "conditions": [lower], "entries": [
        {"type": "minecraft:alternatives", "children": [entry("rift_short_grass", count=2, conditions=[SHEARS]),
                                                        grass_seeds()]}]}])
    # buisson : une baie toujours (pour le replanter), 1 ou 2 de plus s'il est mur
    table("rift_berry_bush", [
        simple_pool(entry("rift_berries", functions=[DECAY])),
        simple_pool(entry("rift_berries", count={"type": "minecraft:uniform", "min": 1, "max": 2}, functions=[DECAY]),
                    [state_is("rift_berry_bush", "age", 3)]),
    ])
    table("mist_bulb_plant", [simple_pool(entry("mist_bulb", count={"type": "minecraft:uniform", "min": 1, "max": 2},
                                                functions=[DECAY]))])
    # cultures : des graines toujours ; a maturite la recolte, et des graines en plus (comme le ble)
    for crop, (_, seeds, harvest, _, _) in CROPS.items():
        ripe = state_is(crop, "age", STAGES - 1)
        harvest_count = {"type": "minecraft:uniform", "min": 1, "max": 3} if crop == "shadow_roots" else None
        table(crop, [
            simple_pool(entry(seeds, functions=[DECAY])),
            simple_pool(entry(harvest, count=harvest_count, functions=[DECAY]), [ripe]),
            simple_pool(entry(seeds, functions=[{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                                                  "formula": "minecraft:binomial_with_bonus_count",
                                                  "parameters": {"extra": 3, "probability": 0.5714286}}, DECAY]),
                        [ripe]),
        ])


# ------------------------------------------------------------------ recettes, compostage, tags
def I(x):
    return {"item": f"{NS}:{x}"}


def recipes():
    out = DATA / "recipe/crafting/flora"
    write(out / "shard_bread.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["###"],
                                     "key": {"#": I("shard_wheat")}, "result": {"id": f"{NS}:shard_bread", "count": 1}})
    for harvest, seeds in (("shadow_root", "shadow_root_seeds"), ("lantern_berry", "lantern_berry_seeds")):
        write(out / f"{seeds}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                      "ingredients": [I(harvest)], "result": {"id": f"{NS}:{seeds}", "count": 1}})


COMPOST = {"rift_short_grass": 0.3, "tall_rift_grass": 0.5, "rift_berries": 0.3, "mist_bulb": 0.65,
           "glow_mushroom": 0.65, "shard_wheat_seeds": 0.3, "shadow_root_seeds": 0.3, "lantern_berry_seeds": 0.3,
           "shard_wheat": 0.65, "shadow_root": 0.65, "lantern_berry": 0.65, "shard_bread": 0.85}


def compost():
    path = RES / "data/neoforge/data_maps/item/compostables.json"
    obj = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {"values": {}}
    for name, chance in COMPOST.items():
        obj["values"][f"{NS}:{name}"] = {"chance": chance}
    write(path, obj)


PLANTS = ["rift_short_grass", "tall_rift_grass", "glow_mushroom", "rift_berry_bush", "mist_bulb_plant"]
CROP_BLOCKS = list(CROPS)


def tags():
    write(DATA / "tags/block/flora.json", {"replace": False, "values": ids(["rift_farmland"] + PLANTS + CROP_BLOCKS)})
    mc = RES / "data/minecraft/tags"
    merge_tag(mc / "block/mineable/shovel.json", ids(["rift_farmland"]))
    merge_tag(mc / "block/crops.json", ids(CROP_BLOCKS))
    merge_tag(mc / "block/bee_growables.json", ids(CROP_BLOCKS + ["rift_berry_bush"]))
    merge_tag(mc / "block/replaceable_by_trees.json", ids(["rift_short_grass", "tall_rift_grass", "glow_mushroom"]))
    merge_tag(mc / "block/sword_efficient.json", ids(PLANTS + CROP_BLOCKS))
    merge_tag(mc / "block/enderman_holdable.json", ids(["glow_mushroom"]))
    c = RES / "data/c/tags/item"
    merge_tag(c / "seeds.json", ids([v[1] for v in CROPS.values()]))
    merge_tag(c / "crops.json", ids([v[2] for v in CROPS.values()]))
    merge_tag(c / "foods.json", ids(["rift_berries", "mist_bulb", "shadow_root", "lantern_berry", "shard_bread"]))
    merge_tag(c / "foods/berry.json", ids(["rift_berries", "lantern_berry"]))
    merge_tag(c / "foods/vegetable.json", ids(["mist_bulb", "shadow_root"]))
    merge_tag(c / "foods/bread.json", ids(["shard_bread"]))


# ------------------------------------------------------------------ langues (noms provisoires)
NAMES = {
    "block.riftnavigator.rift_farmland": ("Terre de faille labourée", "Rift Farmland"),
    "block.riftnavigator.rift_short_grass": ("Herbe haute de faille", "Rift Grass"),
    "block.riftnavigator.tall_rift_grass": ("Grande herbe de faille", "Tall Rift Grass"),
    "block.riftnavigator.glow_mushroom": ("Champignon lumineux", "Glow Mushroom"),
    "block.riftnavigator.rift_berry_bush": ("Buisson à fruits", "Rift Berry Bush"),
    "block.riftnavigator.mist_bulb_plant": ("Bulbe de brume", "Mist Bulb"),
    "block.riftnavigator.shard_wheat": ("Blé d'éclat", "Shard Wheat"),
    "block.riftnavigator.shadow_roots": ("Racines d'ombre", "Shadow Roots"),
    "block.riftnavigator.lantern_berries": ("Baies-lanternes", "Lantern Berries"),
    "item.riftnavigator.rift_berries": ("Baies de faille", "Rift Berries"),
    "item.riftnavigator.mist_bulb": ("Bulbe de brume", "Mist Bulb"),
    "item.riftnavigator.shard_wheat_seeds": ("Graines de blé d'éclat", "Shard Wheat Seeds"),
    "item.riftnavigator.shadow_root_seeds": ("Graines de racine d'ombre", "Shadow Root Seeds"),
    "item.riftnavigator.lantern_berry_seeds": ("Graines de baie-lanterne", "Lantern Berry Seeds"),
    "item.riftnavigator.shard_wheat": ("Blé d'éclat", "Shard Wheat"),
    "item.riftnavigator.shadow_root": ("Racine d'ombre", "Shadow Root"),
    "item.riftnavigator.lantern_berry": ("Baie-lanterne", "Lantern Berry"),
    "item.riftnavigator.shard_bread": ("Pain d'éclat", "Shard Bread"),
}


# Noms en anglais dans toutes les langues (demande de Luc du 20 decembre 2026 : « tout doit etre en anglais »)
def lang():
    for file, idx in (("fr_fr", 1), ("en_us", 1)):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        for key, names in NAMES.items():
            obj[key] = names[idx]
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    textures(); models_and_states(); loot(); recipes(); compost(); tags(); lang()
    print(1 + len(PLANTS) + len(CROP_BLOCKS), "blocs,", len(NAMES), "noms")
