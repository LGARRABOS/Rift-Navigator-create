# Ressources des blocs de donjon de The Rift (DungeonContent) : textures, blockstates, modeles, butin, tags, recettes,
# langues. Textures sources : blockbench/dungeons/textures (planches planche_donjons_v1 et v2 validees par Luc le
# 20 decembre 2026 ; les PNG font foi). Le donjon de la foret et les blocs communs viennent de textures_v3 (dungeon3.py,
# valide par Luc le 25 decembre 2026) : variantes tirees au hasard et cadres en relief ; abime : textures_abime (abime.py) ; cristaux : a refaire. Lancer depuis la racine : python -I tools/make_dungeons.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, b, ids, item, merge_tag, model, bs, table, write  # noqa: E402
from make_deco import slab_block, stairs_block, wall_block, I  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/dungeons/textures"

SRC3 = ROOT / "blockbench/dungeons/textures_v3"
# themes refaits : nombre de variantes et poids de chacune (les autres blocs n'en ont qu'une)
SOURCES = {"abyss": ROOT / "blockbench/dungeons/textures_abime"}  # abime.py, 30 decembre 2026
V3 = {"forest", "reef", "crystal", "abyss"}
# textures et cubes faits ailleurs (make_reef_dungeon.py, make_crystal_dungeon.py) ; dalles, escaliers, murets, butin et recettes restent ici
ELSEWHERE = {"reef", "crystal"}
WEIGHTS = {"bricks": [5, 3, 2], "cracked": [1, 1], "special": [1, 1], "tiles": [4, 4, 1], "paving": [3, 2, 2],
           "smooth": [3, 1], "pillar": [6, 1]}
FRAMED = ("chiseled", "lamp")

# theme du mod -> suffixe des textures sources, briques speciales, nom anglais
THEMES = {
    "reef": ("recifs", "rooted", "Reef"),  # premier donjon, demande de Luc du 27 decembre 2026
    "forest": ("foret", "rooted", "Forest"),
    "crystal": ("cristaux", "inlaid", "Crystal"),
    "abyss": ("abime", "oozing", "Abyss"),
}
COMMON_TEX = {
    "mecanisme_casse": "dungeon_mechanism_broken",
    "mecanisme_repare": "dungeon_mechanism_repaired",
    "mecanisme_alimente": "dungeon_mechanism_powered",
    "porte_finale_scellee": "final_dungeon_door_sealed",
    "porte_finale_ouverte": "final_dungeon_door_open",
    "generateur_de_creatures": "creature_generator",
}


def names(t):
    """Identifiants d'une famille, dans l'ordre de DungeonContent."""
    sp = THEMES[t][1]
    return {
        "bricks": f"{t}_dungeon_bricks", "cracked": f"cracked_{t}_dungeon_bricks",
        "special": f"{sp}_{t}_dungeon_bricks", "chiseled": f"chiseled_{t}_dungeon_bricks",
        "pillar": f"{t}_dungeon_pillar", "tiles": f"{t}_dungeon_tiles", "paving": f"{t}_dungeon_paving",
        "smooth": f"smooth_{t}_dungeon_stone", "lamp": f"{t}_dungeon_lamp",
        "brick_slab": f"{t}_dungeon_brick_slab", "brick_stairs": f"{t}_dungeon_brick_stairs",
        "brick_wall": f"{t}_dungeon_brick_wall",
        "tile_slab": f"{t}_dungeon_tile_slab", "tile_stairs": f"{t}_dungeon_tile_stairs",
        "tile_wall": f"{t}_dungeon_tile_wall",
        "smooth_slab": f"smooth_{t}_dungeon_stone_slab", "smooth_stairs": f"smooth_{t}_dungeon_stone_stairs",
        "smooth_wall": f"smooth_{t}_dungeon_stone_wall",
    }


# cle de famille -> nom de la texture source (sans suffixe de theme)
SRC_NAME = {"bricks": "briques", "cracked": "briques_fissurees", "special": "briques_speciales",
            "chiseled": "briques_ciselees", "pillar": "pilier", "tiles": "tuiles", "paving": "dallage",
            "smooth": "pierre_lisse", "lamp": "lampe"}
CUBES = ["bricks", "cracked", "special", "chiseled", "tiles", "paving", "smooth", "lamp"]
COMMON = ["dungeon_mechanism", "final_dungeon_door", "creature_generator"]


def all_names():
    out = []
    for t in THEMES:
        out += list(names(t).values())
    return out + COMMON


def textures():
    for t, (fr, _, _) in THEMES.items():
        n = names(t)
        if t in ELSEWHERE:
            continue  # textures et cubes : tools/make_reef_blocks.py (29 decembre 2026)
        if t in V3:
            for key, src in SRC_NAME.items():
                for i, tex in enumerate(variants(n, t, key)):
                    shutil.copy(SOURCES.get(t, SRC3) / (f"{src}_{fr}_{i}.png" if key in WEIGHTS else f"{src}_{fr}.png"), TEX / f"{tex}.png")
            continue  # dessus des piliers : le motif des briques gravees (demande de Luc, 27 decembre 2026)
        for key, src in SRC_NAME.items():
            shutil.copy(SRC / f"{src}_{fr}.png", TEX / f"{n[key]}.png")
        shutil.copy(SRC / f"pilier_{fr}_dessus.png", TEX / f"{n['pillar']}_top.png")
    for src, dst in COMMON_TEX.items():
        shutil.copy(SRC3 / f"{src}.png", TEX / f"{dst}.png")


def variants(n, t, key):
    """Noms des modeles et textures d'un bloc : nom, nom_1, nom_2."""
    count = len(WEIGHTS[key]) if t in V3 and key in WEIGHTS else 1
    return [n[key] + (f"_{i}" if i else "") for i in range(count)]


def weighted(models, key, **rotation):
    if len(models) == 1:
        return {"model": b(models[0]), **rotation}
    return [{"model": b(m), **rotation, "weight": w} for m, w in zip(models, WEIGHTS[key])]


def framed(name):
    """Cube plein dont le bord de 2 px depasse d'un pixel : le motif est au fond d'un vrai creux."""
    face = {"texture": "#all"}
    elements = [{"from": [1, 1, 1], "to": [15, 15, 15],
                 "faces": {d: {**face, "cullface": d} for d in ("north", "south", "east", "west", "up", "down")}}]
    low, high = (("west", "down", "north"), ("east", "up", "south"))
    for axis in range(3):
        others = [a for a in range(3) if a != axis]
        for ends in ((0, 0), (0, 1), (1, 0), (1, 1)):
            start, end = [2, 2, 2], [14, 14, 14]
            if axis == 1:
                start[1], end[1] = 0, 16
            faces = {}
            for a, e in zip(others, ends):
                start[a], end[a] = (14, 16) if e else (0, 2)
                out, inside = (high[a], low[a]) if e else (low[a], high[a])
                faces[out] = {**face, "cullface": out}
                faces[inside] = dict(face)
            if axis == 1:
                faces["up"] = {**face, "cullface": "up"}
                faces["down"] = {**face, "cullface": "down"}
            elements.append({"from": start, "to": end, "faces": faces})
    model(name, {"parent": "minecraft:block/block", "textures": {"all": b(name), "particle": b(name)},
                 "elements": elements})


def cube(name, tex=None, render_type=None):
    obj = {"parent": "minecraft:block/cube_all", "textures": {"all": b(tex or name)}}
    if render_type:
        obj["render_type"] = render_type
    model(name, obj)


def models_and_states():
    for t in THEMES:
        n = names(t)
        for key in () if t in ELSEWHERE else CUBES:
            models = variants(n, t, key)
            for m in models:
                framed(m) if t in V3 and key in FRAMED else cube(m)
            bs(n[key], {"variants": {"": weighted(models, key)}})
            item(n[key])
        models = variants(n, t, "pillar")
        end = n["chiseled"] if t in V3 else n["pillar"] + "_top"
        for m in models:
            model(m, {"parent": "minecraft:block/cube_column", "textures": {"end": b(end), "side": b(m)}})
        bs(n["pillar"], {"variants": {"axis=y": weighted(models, "pillar"), "axis=x": weighted(models, "pillar", x=90, y=90),
                                      "axis=z": weighted(models, "pillar", x=90)}})
        item(n["pillar"])
        for base, pre in (("bricks", "brick"), ("tiles", "tile"), ("smooth", "smooth")):
            slab_block(n[f"{pre}_slab"], n[base], n[base])
            stairs_block(n[f"{pre}_stairs"], n[base])
            wall_block(n[f"{pre}_wall"], n[base])
    # mecanisme : une texture par etat
    for state in ("broken", "repaired", "powered"):
        framed(f"dungeon_mechanism_{state}")
    bs("dungeon_mechanism", {"variants": {f"state={s}": {"model": b(f"dungeon_mechanism_{s}")}
                                          for s in ("broken", "repaired", "powered")}})
    item("dungeon_mechanism", b("dungeon_mechanism_broken"))
    # porte finale : scellee pleine, ouverte = cadre (cutout)
    cube("final_dungeon_door_sealed")
    cube("final_dungeon_door_open", render_type="minecraft:cutout")
    bs("final_dungeon_door", {"variants": {"open=false": {"model": b("final_dungeon_door_sealed")},
                                           "open=true": {"model": b("final_dungeon_door_open")}}})
    item("final_dungeon_door", b("final_dungeon_door_sealed"))
    # generateur de creatures : cage en cutout, comme le generateur de monstres
    cube("creature_generator", render_type="minecraft:cutout")
    bs("creature_generator", {"variants": {"": {"model": b("creature_generator")}}})
    item("creature_generator")


def entry(name, functions=None):
    e = {"type": "minecraft:item", "name": f"{NS}:{name}"}
    if functions:
        e["functions"] = functions
    return e


def loot():
    slabs = {n for t in THEMES for k, n in names(t).items() if k.endswith("_slab")}
    for name in all_names():
        if name in ("final_dungeon_door", "creature_generator"):
            continue  # rien, comme le generateur de monstres
        fn = None
        if name in slabs:
            fn = [{"function": "minecraft:set_count", "add": False, "count": 2.0, "conditions": [
                {"condition": "minecraft:block_state_property", "block": f"{NS}:{name}",
                 "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [entry(name, fn)],
                      "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    for name in ("final_dungeon_door", "creature_generator"):
        table(name, [])


def tags():
    everything = all_names()
    write(DATA / "tags/block/dungeon.json", {"replace": False, "values": ids(everything)})
    mc = RES / "data/minecraft/tags"
    merge_tag(mc / "block/mineable/pickaxe.json", [f"#{NS}:dungeon"])
    merge_tag(mc / "block/needs_iron_tool.json", ids(["dungeon_mechanism"]))
    merge_tag(mc / "block/needs_diamond_tool.json", ids(["final_dungeon_door"]))
    for kind, tag in (("slab", "slabs"), ("stairs", "stairs"), ("wall", "walls")):
        group = [n for t in THEMES for k, n in names(t).items() if k.endswith("_" + kind)]
        for reg in ("block", "item"):
            merge_tag(mc / f"{reg}/{tag}.json", ids(group))


# Les blocs de base ne se fabriquent pas (on les trouve dans les donjons) ; dalles, escaliers et murets se taillent.
def shaped(name, result, count, pattern, key):
    write(DATA / f"recipe/crafting/dungeon/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern,
        "key": {k: I(v) for k, v in key.items()}, "result": {"id": f"{NS}:{result}", "count": count}})


def cut(src, result, count=1):
    write(DATA / f"recipe/stonecutting/{result}_from_{src}.json", {
        "type": "minecraft:stonecutting", "ingredient": I(src), "result": {"id": f"{NS}:{result}", "count": count}})


def recipes():
    for t in THEMES:
        n = names(t)
        for base, pre in (("bricks", "brick"), ("tiles", "tile"), ("smooth", "smooth")):
            slab, stairs, wall = n[f"{pre}_slab"], n[f"{pre}_stairs"], n[f"{pre}_wall"]
            shaped(slab, slab, 6, ["XXX"], {"X": n[base]})
            shaped(stairs, stairs, 4, ["X  ", "XX ", "XXX"], {"X": n[base]})
            shaped(wall, wall, 6, ["XXX", "XXX"], {"X": n[base]})
            cut(n[base], slab, 2); cut(n[base], stairs); cut(n[base], wall)
        # briques fissurees a la cuisson, comme les briques de pierre
        write(DATA / f"recipe/smelting/{n['cracked']}.json", {
            "type": "minecraft:smelting", "category": "blocks", "ingredient": I(n["bricks"]),
            "result": {"id": f"{NS}:{n['cracked']}"}, "experience": 0.1, "cookingtime": 200})


# Noms en anglais dans toutes les langues (demande de Luc du 20 decembre 2026)
def lang_names():
    out = {}
    for t, (_, sp, en) in THEMES.items():
        n = names(t)
        d = f"{en} Dungeon"
        label = {
            "bricks": f"{d} Bricks", "cracked": f"Cracked {d} Bricks", "special": f"{sp.capitalize()} {d} Bricks",
            "chiseled": f"Chiseled {d} Bricks", "pillar": f"{d} Pillar", "tiles": f"{d} Tiles",
            "paving": f"{d} Paving", "smooth": f"Smooth {d} Stone", "lamp": f"{d} Lamp",
            "brick_slab": f"{d} Brick Slab", "brick_stairs": f"{d} Brick Stairs", "brick_wall": f"{d} Brick Wall",
            "tile_slab": f"{d} Tile Slab", "tile_stairs": f"{d} Tile Stairs", "tile_wall": f"{d} Tile Wall",
            "smooth_slab": f"Smooth {d} Stone Slab", "smooth_stairs": f"Smooth {d} Stone Stairs",
            "smooth_wall": f"Smooth {d} Stone Wall",
        }
        for key, name in n.items():
            out[f"block.{NS}.{name}"] = label[key]
    out[f"block.{NS}.dungeon_mechanism"] = "Dungeon Mechanism"
    out[f"block.{NS}.final_dungeon_door"] = "Final Dungeon Door"
    out[f"block.{NS}.creature_generator"] = "Creature Generator"
    return out


def lang():
    for file in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(lang_names())
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    textures(); models_and_states(); loot(); tags(); recipes(); lang()
    print(len(all_names()), "blocs,", len(lang_names()), "noms")
