# Ressources du bois de The Rift (WoodContent) : textures, blockstates, modeles, butin, tags, recettes, arbres, langues.
# Textures sources : blockbench/wood/textures (wood.py et wood2.py, planches validees par Luc le 20 decembre 2026).
# Lancer depuis la racine : python -I tools/make_wood.py
import json
import shutil
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_deco import write, b, model, bs, item, simple, slab_block, stairs_block, ASSETS, DATA, RES, NS  # noqa: E402
from make_terrain import merge_tag, SILK  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/wood/textures"
TEX = ASSETS / "textures/block"

# essence : (prefixe buche, prefixe planches, suffixe des textures sources, pousse, portes, brule, noms FR, noms EN)
SPECIES = {
    "rift": dict(log="rift", board="rift", src="de_faille", src_log="de_faille", src_board="de_faille", sapling=True,
                 doors=True, burns=True,
                 fr=dict(log="Bûche de faille", wood="Bois de faille", planks="Planches de faille", of="en bois de faille",
                         leaves="Feuilles de faille", sapling="Pousse de faille"),
                 en=dict(log="Rift Log", wood="Rift Wood", planks="Rift Planks", of="Rift", leaves="Rift Leaves",
                         sapling="Rift Sapling")),
    "petrified": dict(log="petrified", board="crystal", src_log="petrifiee", src_board="de_cristal", sapling=True,
                      doors=False, burns=False,
                      fr=dict(log="Bûche pétrifiée", wood="Bois pétrifié", planks="Planches de cristal",
                              of="en planches de cristal", leaves="Feuilles de cristal", sapling="Pousse de cristal"),
                      en=dict(log="Petrified Log", wood="Petrified Wood", planks="Crystal Planks", of="Crystal",
                              leaves="Crystal Leaves", sapling="Crystal Sapling")),
    "mist": dict(log="mist", board="mist", src_log="de_brume", src_board="de_brume", sapling=False, doors=True, burns=True,
                 fr=dict(log="Bûche de brume", wood="Bois de brume", planks="Planches de brume", of="en bois de brume",
                         leaves="Feuilles de brume"),
                 en=dict(log="Mist Log", wood="Mist Wood", planks="Mist Planks", of="Mist", leaves="Mist Leaves")),
    "dusk": dict(log="dusk", board="dusk", src_log="de_crepuscule", src_board="de_crepuscule", sapling=False, doors=True,
                 burns=True,
                 fr=dict(log="Bûche de crépuscule", wood="Bois de crépuscule", planks="Planches de crépuscule",
                         of="en bois de crépuscule", leaves="Feuilles de crépuscule"),
                 en=dict(log="Dusk Log", wood="Dusk Wood", planks="Dusk Planks", of="Dusk", leaves="Dusk Leaves")),
}


def ids(names):
    return [f"{NS}:{n}" for n in names]


def names_of(s):
    lg, bd = s["log"], s["board"]
    n = dict(log=f"{lg}_log", wood=f"{lg}_wood", planks=f"{bd}_planks", slab=f"{bd}_slab", stairs=f"{bd}_stairs",
             fence=f"{bd}_fence", fence_gate=f"{bd}_fence_gate", leaves=f"{bd}_leaves")
    if s["doors"]:
        n.update(door=f"{bd}_door", trapdoor=f"{bd}_trapdoor")
    if s["sapling"]:
        n["sapling"] = f"{bd}_sapling"
    return n


# ------------------------------------------------------------------ textures
def textures(s, n):
    copy = {f"buche_{s['src_log']}": n["log"], f"buche_{s['src_log']}_dessus": n["log"] + "_top",
            f"planches_{s['src_board']}": n["planks"], f"feuilles_{s['src_board']}": n["leaves"]}
    if s["doors"]:
        copy.update({f"porte_{s['src_board']}_haut": n["door"] + "_top", f"porte_{s['src_board']}_bas": n["door"] + "_bottom",
                     f"trappe_{s['src_board']}": n["trapdoor"]})
    if s["sapling"]:
        copy[f"pousse_{s['src_board']}"] = n["sapling"]
    for src, dst in copy.items():
        shutil.copy(SRC / f"{src}.png", TEX / f"{dst}.png")
    if s["doors"]:
        # icone de la porte : les deux moities reduites de moitie en largeur, centrees
        top = Image.open(SRC / f"porte_{s['src_board']}_haut.png").convert("RGBA")
        bottom = Image.open(SRC / f"porte_{s['src_board']}_bas.png").convert("RGBA")
        full = Image.new("RGBA", (16, 32)); full.paste(top, (0, 0)); full.paste(bottom, (0, 16))
        icon = Image.new("RGBA", (16, 16)); icon.paste(full.resize((8, 16), Image.NEAREST), (4, 0))
        (ASSETS / "textures/item").mkdir(parents=True, exist_ok=True)
        icon.save(ASSETS / f"textures/item/{n['door']}.png")


# ------------------------------------------------------------------ modeles et blockstates
def pillar(name, side, end):
    model(name, simple(name, "cube_column", side=side, end=end))
    model(name + "_horizontal", simple(name, "cube_column_horizontal", side=side, end=end))
    bs(name, {"variants": {"axis=y": {"model": b(name)},
                           "axis=z": {"model": b(name + "_horizontal"), "x": 90},
                           "axis=x": {"model": b(name + "_horizontal"), "x": 90, "y": 90}}})
    item(name)


def fence(name, tex):
    model(name + "_post", simple(name, "fence_post", texture=tex))
    model(name + "_side", simple(name, "fence_side", texture=tex))
    model(name + "_inventory", simple(name, "fence_inventory", texture=tex))
    parts = [{"apply": {"model": b(name + "_post")}}]
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        a = {"model": b(name + "_side"), "uvlock": True}
        if y:
            a["y"] = y
        parts.append({"when": {d: "true"}, "apply": a})
    bs(name, {"multipart": parts})
    item(name, b(name + "_inventory"))


def fence_gate(name, tex):
    for suffix, parent in (("", "template_fence_gate"), ("_open", "template_fence_gate_open"),
                           ("_wall", "template_fence_gate_wall"), ("_wall_open", "template_fence_gate_wall_open")):
        model(name + suffix, simple(name, parent, texture=tex))
    variants = {}
    for facing, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        for wall in ("false", "true"):
            for opened in ("false", "true"):
                m = name + ("_wall" if wall == "true" else "") + ("_open" if opened == "true" else "")
                v = {"model": b(m), "uvlock": True}
                if y:
                    v["y"] = y
                variants[f"facing={facing},in_wall={wall},open={opened}"] = v
    bs(name, {"variants": variants})
    item(name)


def door(name):
    t = {"top": b(name + "_top"), "bottom": b(name + "_bottom")}
    for half in ("bottom", "top"):
        for hinge in ("left", "right"):
            for opened in ("", "_open"):
                m = f"{name}_{half}_{hinge}{opened}"
                model(m, {"parent": f"minecraft:block/door_{half}_{hinge}{opened}", "render_type": "minecraft:cutout",
                          "textures": t})
    base = {"east": 0, "south": 90, "west": 180, "north": 270}
    variants = {}
    for facing, y0 in base.items():
        for half, h in (("lower", "bottom"), ("upper", "top")):
            for hinge in ("left", "right"):
                for opened in ("false", "true"):
                    y = y0
                    if opened == "true":
                        y += 90 if hinge == "left" else 270
                    v = {"model": b(f"{name}_{h}_{hinge}" + ("_open" if opened == "true" else ""))}
                    if y % 360:
                        v["y"] = y % 360
                    variants[f"facing={facing},half={half},hinge={hinge},open={opened}"] = v
    bs(name, {"variants": variants})
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated",
                                                "textures": {"layer0": f"{NS}:item/{name}"}})


def trapdoor(name):
    for suffix in ("bottom", "top", "open"):
        model(f"{name}_{suffix}", {"parent": f"minecraft:block/template_orientable_trapdoor_{suffix}",
                                   "render_type": "minecraft:cutout", "textures": {"texture": b(name)}})
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    variants = {}
    for facing, y in rot.items():
        for half in ("bottom", "top"):
            for opened in ("false", "true"):
                if opened == "true":
                    v = {"model": b(name + "_open")}
                    if half == "top":
                        v["x"] = 180
                        yy = (y + 180) % 360
                    else:
                        yy = y
                else:
                    v = {"model": b(f"{name}_{half}")}
                    yy = y
                if yy:
                    v["y"] = yy
                variants[f"facing={facing},half={half},open={opened}"] = v
    bs(name, {"variants": variants})
    item(name, b(name + "_bottom"))


def models(s, n):
    pillar(n["log"], n["log"], n["log"] + "_top")
    pillar(n["wood"], n["log"], n["log"])
    model(n["planks"], simple(n["planks"], "cube_all", all=n["planks"]))
    bs(n["planks"], {"variants": {"": {"model": b(n["planks"])}}})
    item(n["planks"])
    slab_block(n["slab"], n["planks"], n["planks"])
    stairs_block(n["stairs"], n["planks"])
    fence(n["fence"], n["planks"])
    fence_gate(n["fence_gate"], n["planks"])
    if s["doors"]:
        door(n["door"])
        trapdoor(n["trapdoor"])
    m = simple(n["leaves"], "cube_all", all=n["leaves"]); m["render_type"] = "minecraft:cutout_mipped"
    model(n["leaves"], m)
    bs(n["leaves"], {"variants": {"": {"model": b(n["leaves"])}}})
    item(n["leaves"])
    if s["sapling"]:
        m = simple(n["sapling"], "cross", cross=n["sapling"]); m["render_type"] = "minecraft:cutout"
        model(n["sapling"], m)
        bs(n["sapling"], {"variants": {"": {"model": b(n["sapling"])}}})
        write(ASSETS / f"models/item/{n['sapling']}.json", {"parent": "minecraft:item/generated",
                                                             "textures": {"layer0": b(n["sapling"])}})


# ------------------------------------------------------------------ butin
def table(name, pools):
    write(DATA / f"loot_table/blocks/{name}.json",
          {"type": "minecraft:block", "pools": pools, "random_sequence": f"{NS}:blocks/{name}"})


def self_drop(name, extra=None):
    entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
    if extra:
        entry.update(extra)
    table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [entry],
                  "conditions": [{"condition": "minecraft:survives_explosion"}]}])


SHEARS_OR_SILK = {"condition": "minecraft:any_of", "terms": [
    {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}, SILK]}


def loot(s, n):
    for key in ("log", "wood", "planks", "stairs", "fence", "fence_gate", "trapdoor", "sapling"):
        if key in n:
            self_drop(n[key])
    self_drop(n["slab"], {"functions": [{"function": "minecraft:set_count", "add": False, "count": 2.0, "conditions": [
        {"condition": "minecraft:block_state_property", "block": f"{NS}:{n['slab']}", "properties": {"type": "double"}}]},
        {"function": "minecraft:explosion_decay"}]})
    if "door" in n:
        table(n["door"], [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{n['door']}",
            "conditions": [{"condition": "minecraft:block_state_property", "block": f"{NS}:{n['door']}",
                            "properties": {"half": "lower"}}]}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    first = [{"type": "minecraft:item", "name": f"{NS}:{n['leaves']}", "conditions": [SHEARS_OR_SILK]}]
    if "sapling" in n:
        first.append({"type": "minecraft:item", "name": f"{NS}:{n['sapling']}", "conditions": [
            {"condition": "minecraft:survives_explosion"},
            {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune",
             "chances": [0.05, 0.0625, 0.083333336, 0.1]}]})
    sticks = {"rolls": 1, "bonus_rolls": 0, "conditions": [{"condition": "minecraft:inverted", "term": SHEARS_OR_SILK}],
              "entries": [{"type": "minecraft:item", "name": "minecraft:stick", "functions": [
                  {"function": "minecraft:set_count", "add": False,
                   "count": {"type": "minecraft:uniform", "min": 1.0, "max": 2.0}},
                  {"function": "minecraft:explosion_decay"}],
                  "conditions": [{"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune",
                                  "chances": [0.02, 0.022222223, 0.025, 0.033333335, 0.1]}]}]}
    table(n["leaves"], [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": first}]},
                        sticks])


# ------------------------------------------------------------------ recettes
def I(x):
    return {"tag": x[1:]} if x.startswith("#") else {"item": x if ":" in x else f"{NS}:{x}"}


def shaped(name, count, pattern, key, group):
    write(DATA / f"recipe/crafting/wood/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "building", "group": group, "pattern": pattern,
        "key": {k: I(v) for k, v in key.items()}, "result": {"id": f"{NS}:{name}", "count": count}})


def recipes(key, s, n):
    write(DATA / f"recipe/crafting/wood/{n['planks']}.json", {
        "type": "minecraft:crafting_shapeless", "category": "building", "group": "planks",
        "ingredients": [I(f"#{NS}:{key}_logs")], "result": {"id": f"{NS}:{n['planks']}", "count": 4}})
    shaped(n["wood"], 3, ["##", "##"], {"#": n["log"]}, "bark")
    shaped(n["slab"], 6, ["###"], {"#": n["planks"]}, "wooden_slab")
    shaped(n["stairs"], 4, ["#  ", "## ", "###"], {"#": n["planks"]}, "wooden_stairs")
    shaped(n["fence"], 3, ["W#W", "W#W"], {"W": n["planks"], "#": "minecraft:stick"}, "wooden_fence")
    shaped(n["fence_gate"], 1, ["#W#", "#W#"], {"W": n["planks"], "#": "minecraft:stick"}, "wooden_fence_gate")
    if "door" in n:
        shaped(n["door"], 3, ["##", "##", "##"], {"#": n["planks"]}, "wooden_door")
        shaped(n["trapdoor"], 2, ["###", "###"], {"#": n["planks"]}, "wooden_trapdoor")


# ------------------------------------------------------------------ arbres des pousses
TREES = {
    # bois de faille : tronc qui se divise, couronnes plates (recifs exotiques)
    "rift": ({"type": "minecraft:forking_trunk_placer", "base_height": 5, "height_rand_a": 2, "height_rand_b": 2},
             {"type": "minecraft:acacia_foliage_placer", "radius": 2, "offset": 0}),
    # foret petrifiee : tronc droit, boule de feuilles de cristal
    "petrified": ({"type": "minecraft:straight_trunk_placer", "base_height": 5, "height_rand_a": 3, "height_rand_b": 0},
                  {"type": "minecraft:blob_foliage_placer", "radius": 2, "offset": 0, "height": 3}),
}


def tree(key, n):
    trunk, foliage = TREES[key]
    write(DATA / f"worldgen/configured_feature/{key}_tree.json", {"type": "minecraft:tree", "config": {
        "ignore_vines": True, "force_dirt": False,
        "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 2},
        "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": f"{NS}:rift_dirt"}},
        "trunk_provider": {"type": "minecraft:simple_state_provider",
                           "state": {"Name": f"{NS}:{n['log']}", "Properties": {"axis": "y"}}},
        "trunk_placer": trunk,
        "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": f"{NS}:{n['leaves']}",
                             "Properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}}},
        "foliage_placer": foliage,
        "decorators": []}})


# ------------------------------------------------------------------ tags et langues
def tags(all_n):
    mc = RES / "data/minecraft/tags"
    groups = {"logs_that_burn": [], "logs": [], "planks": [], "wooden_slabs": [], "wooden_stairs": [],
              "wooden_fences": [], "fence_gates": [], "wooden_doors": [], "wooden_trapdoors": [], "leaves": [],
              "saplings": []}
    axe, hoe = [], []
    for key, (s, n) in all_n.items():
        logs = [n["log"], n["wood"]]
        for reg in ("block", "item"):
            write(DATA / f"tags/{reg}/{key}_logs.json", {"replace": False, "values": ids(logs)})
        groups["logs_that_burn" if s["burns"] else "logs"].append(f"#{NS}:{key}_logs")
        for k, tag in (("planks", "planks"), ("slab", "wooden_slabs"), ("stairs", "wooden_stairs"),
                       ("fence", "wooden_fences"), ("fence_gate", "fence_gates"), ("door", "wooden_doors"),
                       ("trapdoor", "wooden_trapdoors"), ("leaves", "leaves"), ("sapling", "saplings")):
            if k in n:
                groups[tag].append(f"{NS}:{n[k]}")
        axe += [f"#{NS}:{key}_logs"] + ids([n[k] for k in ("planks", "slab", "stairs", "fence", "fence_gate", "door",
                                                           "trapdoor") if k in n])
        hoe.append(f"{NS}:{n['leaves']}")
    for tag, values in groups.items():
        for reg in ("block", "item"):
            merge_tag(mc / f"{reg}/{tag}.json", values)
    merge_tag(mc / "block/mineable/axe.json", axe)
    merge_tag(mc / "block/mineable/hoe.json", hoe)


# Noms en anglais dans toutes les langues (demande de Luc du 20 decembre 2026 : « tout doit etre en anglais »)
def lang(all_n):
    for file, lg in (("fr_fr", "en"), ("en_us", "en")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        for key, (s, n) in all_n.items():
            t = s[lg]
            fr = lg == "fr"
            names = {"log": t["log"], "wood": t["wood"], "planks": t["planks"], "leaves": t["leaves"],
                     "slab": f"Dalle {t['of']}" if fr else f"{t['of']} Slab",
                     "stairs": f"Escalier {t['of']}" if fr else f"{t['of']} Stairs",
                     "fence": f"Barrière {t['of']}" if fr else f"{t['of']} Fence",
                     "fence_gate": f"Portillon {t['of']}" if fr else f"{t['of']} Fence Gate",
                     "door": f"Porte {t['of']}" if fr else f"{t['of']} Door",
                     "trapdoor": f"Trappe {t['of']}" if fr else f"{t['of']} Trapdoor",
                     "sapling": t.get("sapling")}
            for k, block in n.items():
                obj[f"block.{NS}.{block}"] = names[k]
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    all_n = {}
    for key, s in SPECIES.items():
        n = names_of(s)
        all_n[key] = (s, n)
        textures(s, n); models(s, n); loot(s, n); recipes(key, s, n)
        if s["sapling"]:
            tree(key, n)
    tags(all_n); lang(all_n)
    print(sum(len(n) for _, n in all_n.values()), "blocs")
