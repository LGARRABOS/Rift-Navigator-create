# Resources of the Rift Create machines (MachineContent): models of the Blockbench thread (blockbench/machines/models,
# approved by the team on 20 December 2026; PARTS.md for the animated parts, drawn by MachineRenderer), textures under
# textures/block/machine, blockstates, loot, tags, recipes (crafting with blueprint, machines), blueprints of the chests, languages. Run from the root: python -I tools/make_machines.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from bench import FORGE, MECHANIC, bench, pattern as materials  # noqa: E402
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write, b, bs, item, table  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/machines"
MACHINE_TEX = ASSETS / "textures/block/machine"
H = {"north": 0, "east": 90, "south": 180, "west": 270}
ALL6 = {"north": (0, 0), "east": (0, 90), "south": (0, 180), "west": (0, 270), "up": (270, 0), "down": (90, 0)}

WITH_PART = {"rift_crusher": "rift_crusher_wheel", "rift_press": "rift_press_head", "rift_mixer": "rift_mixer_whisk",
             "rift_workshop": "rift_workshop_hologram", "rift_protector": "rift_protector_crystal"}
PLAIN = ["rotation_to_rift_converter", "rift_to_rotation_converter", "the_rift_anchor"]
CONDUITS = ["rift_conduit_t1", "rift_conduit_t2", "rift_conduit_t3"]
MACHINES = ["rift_condenser", "rift_battery", *WITH_PART, "rift_drill", *PLAIN]
NAMES = {
    "rift_condenser": "Rift Condenser", "rift_battery": "Rift Battery", "rift_conduit_t1": "Rift Conduit",
    "rift_conduit_t2": "Reinforced Rift Conduit", "rift_conduit_t3": "Resonant Rift Conduit",
    "rift_crusher": "Rift Crusher", "rift_press": "Rift Press", "rift_mixer": "Rift Mixer", "rift_drill": "Rift Drill",
    "rift_workshop": "Rift Workshop", "rift_protector": "Rift Protector",
    "rotation_to_rift_converter": "Rotation to Rift Converter", "rift_to_rotation_converter": "Rift to Rotation Converter",
    "the_rift_anchor": "The Rift Anchor",
}


def rot(model, y=0, x=0):
    v = {"model": b(model)}
    if x:
        v["x"] = x
    if y:
        v["y"] = y
    return v


def assets():
    MACHINE_TEX.mkdir(parents=True, exist_ok=True)
    for png in (SRC / "textures").glob("*.png"):
        shutil.copy(png, MACHINE_TEX / png.name)
    for model in (SRC / "models").glob("*.json"):
        shutil.copy(model, ASSETS / f"models/block/{model.name}")
    # animated part drawn by MachineRenderer; the protector's crystal stays fixed for now
    for name, part in WITH_PART.items():
        models = (name, part) if name == "rift_protector" else (name,)
        bs(name, {"multipart": [{"when": {"facing": f}, "apply": rot(m, y)} for f, y in H.items() for m in models]})
        item(name)
    for name in PLAIN:
        bs(name, {"variants": {f"facing={f}": rot(name, y) for f, y in H.items()}})
        item(name)
    bs("rift_drill", {"multipart": [{"when": {"facing": f}, "apply": rot(m, y, x)}
                                    for f, (x, y) in ALL6.items() for m in ("rift_drill",)]})
    item("rift_drill")
    bs("rift_condenser", {"variants": {f"broken={br},facing={f}": rot("broken_rift_condenser" if br == "true"
                                                                       else "rift_condenser", y)
                                       for f, y in H.items() for br in ("false", "true")}})
    item("rift_condenser")
    bs("rift_battery", {"variants": {f"facing={f},level={lv}": rot("rift_battery" if lv == 0 else f"rift_battery_level_{lv}", y)
                                     for f, y in H.items() for lv in range(5)}})
    item("rift_battery")
    for name in CONDUITS:
        parts = [{"apply": rot(f"{name}_core")}]
        for f, (x, y) in ALL6.items():
            parts.append({"when": {f: "true"}, "apply": rot(f"{name}_side", y, x)})
        bs(name, {"multipart": parts})
        item(name, b(f"{name}_item"))


def data():
    for name in MACHINES + CONDUITS:
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                      "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    write(DATA / "tags/block/rift_machine.json", {"replace": False, "values": ids(MACHINES + ["dungeon_mechanism"])})
    merge_tag(RES / "data/minecraft/tags/block/mineable/pickaxe.json", ids(MACHINES + CONDUITS))


# ------------------------------------------------------------------ recipes

def full(name):
    return name if ":" in name else f"{NS}:{name}"


def ing(name, count=None):
    out = dict(name) if isinstance(name, dict) else {"tag": name[1:]} if name[0] == "#" else {"item": full(name)}
    return out if count is None else {**out, "count": count}


def components(item_name, **values):
    return {"type": "neoforge:components", "items": full(item_name), "components": {full(k): v for k, v in values.items()}}


def shaped(name, count, pattern, key, blueprint=True, level=1):
    """Recipe of the mechanic's bench; P = the blueprint, pinned on the bench."""
    bench(MECHANIC, "parts" if "conduit" in name or "converter" in name else "machines", name, name, count,
          materials([row.replace("P", " ") for row in pattern], key), name if blueprint else None, level)


def machine(kind, name, ingredients, results, energy, ticks, fluid=None):
    """Recipe of a machine; ingredients and results: (name, count[, chance])."""
    obj = {"type": f"{NS}:{kind}", "ingredients": [ing(n, c) for n, c in ingredients]}
    if fluid:
        obj["fluid"] = {"fluid": fluid[0], "amount": fluid[1]}
    obj["results"] = [{"id": full(r[0]), "count": r[1], **({"chance": r[2]} if len(r) > 2 else {})} for r in results]
    # separate folder: recipe/crushing/raw_rift and recipe/mixing/rift_core already exist for Create
    write(DATA / f"recipe/machine/{kind}/{name}.json", obj | {"energy": energy, "duration": ticks})


def recipes():
    S, N, K, C = "rift_alloy_sheet", "rift_alloy_nugget", "rift_core", "rift_crystal"
    shaped("rift_condenser", 1, ["SCS", "CPC", "SCS"], {"S": S, "C": C})
    shaped("rift_conduit_t1", 8, ["NNN", "CPC", "NNN"], {"N": N, "C": "#c:ingots/copper"})
    shaped("rift_battery", 1, ["SIS", "IPI", "SKS"], {"S": S, "I": "#c:ingots/copper", "K": K})
    shaped("rift_press", 1, ["SOS", "SPS", "SBS"], {"S": S, "O": "minecraft:piston", "B": "#c:storage_blocks/iron"})
    shaped("rift_drill", 1, ["SIS", "CPC", " D "], {"S": S, "I": "#c:storage_blocks/iron", "C": C, "D": "#c:gems/diamond"})
    shaped("rift_crusher", 1, ["SIS", "FPF", "SKS"], {"S": S, "I": "#c:storage_blocks/iron", "F": "minecraft:flint", "K": K})
    shaped("rift_mixer", 1, ["SIS", "GPG", "SUS"], {"S": S, "I": "#c:ingots/iron", "G": "#c:glass_blocks", "U": "minecraft:cauldron"}, blueprint=False, level=2)
    shaped("rift_workshop", 1, ["STS", "CPC", "SKS"], {"S": S, "T": "castaway_workbench", "C": C, "K": K}, blueprint=False, level=3)
    # also made by the workshop
    bench(MECHANIC, "parts", "rift_conduit_t2", "rift_conduit_t2", 4, {"rift_conduit_t1": 4, S: 2, C: 1}, level=3)
    # converters: without a blueprint (no chest gives it)
    shaped("rotation_to_rift_converter", 1, ["SAS", "GKG", "SCS"], {"S": S, "A": "create:shaft", "G": "create:cogwheel",
           "K": K, "C": C}, blueprint=False)
    shaped("rift_to_rotation_converter", 1, ["SCS", "GKG", "SAS"], {"S": S, "A": "create:shaft", "G": "create:cogwheel",
           "K": K, "C": C}, blueprint=False)

    def crush(name, source, *results):
        machine("crushing", name, [(source, 1)], results, 0.25, 100)

    crush("raw_rift", "raw_rift", ("rift_dust", 2))
    crush("rich_rift_ore", "rich_rift_ore", ("raw_rift", 6))
    crush("ember_crystal_ore", "ember_crystal_ore", ("ember_crystal", 2))
    crush("iron_ore", "#c:ores/iron", ("minecraft:raw_iron", 2))
    crush("copper_ore", "#c:ores/copper", ("minecraft:raw_copper", 7))
    # Nether gold only gives nuggets: not in the list
    for ore in ("minecraft:gold_ore", "minecraft:deepslate_gold_ore", "rift_gold_ore"):
        crush(ore.split(":")[-1], ore, ("minecraft:raw_gold", 2))
    crush("redstone_ore", "#c:ores/redstone", ("minecraft:redstone", 9))
    crush("lapis_ore", "#c:ores/lapis", ("minecraft:lapis_lazuli", 13))
    crush("coal_ore", "#c:ores/coal", ("minecraft:coal", 2))
    crush("diamond_ore", "#c:ores/diamond", ("minecraft:diamond", 2))
    crush("emerald_ore", "#c:ores/emerald", ("minecraft:emerald", 2))
    crush("quartz_ore", "#c:ores/quartz", ("minecraft:quartz", 2))
    crush("zinc_ore", "#c:ores/zinc", ("create:raw_zinc", 2))
    for stone in ("riftstone", "rift_slate", "abyss_stone"):
        crush(stone, stone, (f"cobbled_{stone}", 1))
        # andesite: without it, no andesite alloy, therefore no Create, for whoever is stuck in The Rift
        crush(f"cobbled_{stone}", f"cobbled_{stone}", ("minecraft:gravel", 1), ("minecraft:andesite", 1, 0.3))
    # quartz: electron tubes of the cells
    crush("crystal_sand", "crystal_sand", ("minecraft:quartz", 1, 0.25))
    crush("crystal_sandstone", "crystal_sandstone", ("minecraft:quartz", 1))
    crush("stone", "minecraft:stone", ("minecraft:cobblestone", 1))
    crush("cobblestone", "minecraft:cobblestone", ("minecraft:gravel", 1))
    crush("gravel", "minecraft:gravel", ("minecraft:sand", 1), ("minecraft:flint", 1, 0.1))
    crush("bone", "minecraft:bone", ("minecraft:bone_meal", 6))

    machine("pressing", "rift_alloy_sheet", [("#c:ingots/rift_alloy", 1)], [("rift_alloy_sheet", 1)], 0.15, 40)
    machine("mixing", "rift_alloy_ingot", [("#c:ingots/iron", 1), ("#c:ingots/copper", 1), ("rift_dust", 1)],
            [("rift_alloy_ingot", 3)], 0.5, 100)
    # like Create's mixing, without a burner
    machine("mixing", "rift_core", [("rift_dust", 4), ("minecraft:ender_pearl", 1)], [("rift_core", 1)], 0.5, 100,
            fluid=("minecraft:lava", 250))
    # no pearl or lava in The Rift: the same core with what is found there
    machine("mixing", "rift_core_from_crystals", [("rift_dust", 4), (C, 1), ("ember_crystal", 2)], [("rift_core", 1)], 1, 100)

    machine("workshop", "rift_conduit_t2", [("rift_conduit_t1", 4), (S, 2), (C, 1)], [("rift_conduit_t2", 4)], 1, 200)
    machine("workshop", "rift_conduit_t3", [("rift_conduit_t2", 4), (K, 1), ("abyss_dust", 2)], [("rift_conduit_t3", 4)], 1, 200)
    # forge of the forest dungeon: the crystal equipment becomes petrified bark, with the guardian's loot
    for part, bark in (("sword", 1), ("pickaxe", 2), ("axe", 2), ("shovel", 1), ("hoe", 1), ("helmet", 2), ("chestplate", 4), ("leggings", 3), ("boots", 2)):
        bench(FORGE, "armor" if part in ("helmet", "chestplate", "leggings", "boots") else "tools", f"petrified_bark_{part}", f"petrified_bark_{part}", 1,
              {f"rift_crystal_{part}": 1, "petrified_bark": bark, "rift_alloy_ingot": 1}, level=3)
        machine("workshop", f"petrified_bark_{part}", [(f"rift_crystal_{part}", 1), ("petrified_bark", bark), ("rift_alloy_ingot", 1)],
                [(f"petrified_bark_{part}", 1)], 1, 200)
    # The team's decision (29 December 2026): the four fragments, the heart and eight full cells
    full_cell = components("rift_cell", cell_charge=8)
    machine("workshop", "return_beacon", [("reef_fragment", 1), ("forest_fragment", 1), ("crystal_fragment", 1), ("abyss_fragment", 1),
                                          ("rift_heart", 1), (full_cell, 8)], [("return_beacon", 1)], 2, 400)


def cobblestones():
    """Cobblestones of The Rift: furnace, stone tools and piston without Minecraft's stone."""
    stones = ids(["cobbled_riftstone", "cobbled_rift_slate", "cobbled_abyss_stone"])
    for tag in ("stone_crafting_materials", "stone_tool_materials"):
        merge_tag(RES / f"data/minecraft/tags/item/{tag}.json", stones)
    write(DATA / "tags/item/cobblestones.json", {"replace": False, "values": stones})
    bench(MECHANIC, "parts", "piston", {"id": "minecraft:piston", "count": 1}, 1,
          {"#minecraft:planks": 3, f"#{NS}:cobblestones": 4, "#c:ingots/iron": 1, "#c:dusts/redstone": 1})


def chests():
    """Warehouse of the colony: starting blueprints and, guaranteed in each of the two chests, a crystal (to repair the
    condenser) and a core (battery, then crusher: the mixer that makes them comes later). Press and drill in
    the ruins."""
    def plan(name):
        return {"type": "minecraft:item", "name": f"{NS}:blueprint", "functions": [
            {"function": "minecraft:set_components", "components": {f"{NS}:blueprint_machine": full(name)}}]}

    folder = DATA / "loot_table/chests"
    for table_name, plans in (("warehouse", ("rift_condenser", "rift_battery")), ("warehouse_parts", ("rift_conduit_t1",))):
        path = folder / f"crash_island/{table_name}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        ours = {f"{NS}:blueprint", *ids(["rift_crystal", "rift_core"])}
        obj["pools"] = [p for p in obj["pools"] if len(p["entries"]) > 1 or p["entries"][0].get("name") not in ours]
        obj["pools"] += [{"rolls": 1, "entries": [plan(p)]} for p in plans]
        if table_name == "warehouse":
            obj["pools"] += [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": full(n)}]}
                             for n in ("rift_crystal", "rift_core")]
        write(path, obj)
    write(folder / "ruin.json", {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:loot_table", "value": f"{NS}:chests/crash_island/house"}]},
        {"rolls": 1, "entries": [plan("rift_press"), plan("rift_drill"), {"type": "minecraft:empty", "weight": 2}]},
    ], "random_sequence": f"{NS}:chests/ruin"})


# texts: (French, English)
TEXTS = {
    "machine.therift.energy": ("%s / %s UC", "%s / %s UC"),
    "machine.therift.tank.empty": ("Cuve vide", "Empty tank"),
    "machine.therift.chance": ("%s %% de chance", "%s%% chance"),
    "machine.therift.recipe": ("%s UC, %s s", "%s UC, %s s"),
    "machine.therift.conduit.rate": ("Débit : %s UC/s. Un réseau suit son conduit le plus faible.",
                                     "Throughput: %s UC/s. A network follows its weakest conduit."),
    "machine.therift.converter.produces": ("Produit %s UC/s", "Produces %s UC/s"),
    "machine.therift.condenser.missing": ("Pour le réparer, il manque : %s", "Still needed to repair it: %s"),
    "machine.therift.condenser.repaired": ("Le condensateur repart.", "The condenser hums back to life."),
    "machine.therift.model": ("Ne fabrique que : %s. Clic avec un autre objet pour en changer, sans rien en main pour effacer.",
                              "Only makes: %s. Click with another item to change it, with nothing held to clear it."),
    "machine.therift.model.none": ("Objet à fabriquer. Clic avec un objet des établis : l'atelier ne fera plus que lui, même avec des entonnoirs. Vide, il fait ce que donnent les ingrédients.",
                                   "Item to make. Click with an item of the benches: the workshop makes nothing else, even fed by hoppers. Empty, it makes whatever the ingredients give."),
    "machine.therift.status.idle": ("En attente", "Idle"),
    "machine.therift.status.working": ("En marche", "Working"),
    "machine.therift.status.no_energy": ("Pas assez d'énergie", "Not enough energy"),
    "machine.therift.status.output_full": ("Sortie pleine", "Output full"),
    "machine.therift.status.no_recipe": ("Aucune recette", "No recipe"),
    "machine.therift.status.blocked": ("Bloc impossible", "Cannot drill"),
    "machine.therift.status.full": ("Plein", "Full"),
    "machine.therift.status.ambient": ("Flux ambiant", "Ambient flow"),
    "machine.therift.status.no_flow": ("Aucun flux ici", "No flow here"),
    "machine.therift.status.broken": ("En panne", "Broken"),
    "jei.therift.info.blueprint": (
        "Clic droit sur un établi de mécanicien : le plan y est épinglé pour de bon. Porté sur soi, il marche aussi et ne s'use pas. Condensateur, batterie et conduits : "
        "entrepôt de la colonie. Presse et foreuse : ruines. Le mélangeur et l'atelier n'en demandent pas, mais un établi amélioré.",
        "Right-click a mechanic's bench: the blueprint is pinned there for good. Carried, it works too and is never used up. Condenser, battery and conduits: the "
        "colony warehouse. Press and drill: ruins. The mixer and the workshop need none, only an improved bench."),
    "jei.therift.info.machine.condenser": (
        "Le condensateur donne de l'énergie de faille (UC). Dans The Rift, il en capte lentement tout seul, plus vite dans les "
        "champs de cristaux. Il brûle aussi la poussière de faille (4 UC), le cristal de faille (8 UC) et le cristal de braise (1 UC).",
        "The condenser provides rift energy (UC). In The Rift it slowly gathers some by itself, faster in the crystal fields. It "
        "also burns rift dust (4 UC), rift crystals (8 UC) and ember crystals (1 UC)."),
    "jei.therift.info.machine.battery": (
        "La batterie garde l'énergie du réseau dans huit cellules. C'est aussi là qu'on recharge une cellule : un entonnoir "
        "dessous ne sort que les cellules pleines.",
        "The battery stores the network's energy in eight cells. It is also how cells are recharged: a hopper below only takes "
        "full cells."),
    "jei.therift.info.machine.conduit": (
        "Les conduits relient condensateurs, batteries et machines. Le débit d'un réseau est celui de son conduit le plus faible.",
        "Conduits link condensers, batteries and machines. A network's throughput is that of its weakest conduit."),
    "jei.therift.info.machine.press": (
        "La presse fait des plaques. Un objet sans recette de plaque est compacté : 4 ou 9 objets identiques donnent leur bloc "
        "ou leur lingot, comme à l'établi.",
        "The press makes sheets. An item without a sheet recipe is compacted: 4 or 9 identical items give their block or "
        "ingot, as on a crafting table."),
    "jei.therift.info.machine.workshop": (
        "L'atelier ne demande ni forme ni étapes : mettez tous les ingrédients, et rien d'autre. Pour un assemblage séquencé de "
        "Create, il faut ceux de tous les tours à la fois. Ceux qui versent un fluide restent réservés à Create. Pour qu'il fabrique tout seul un objet des établis, cliquez sur la case cerclée de laiton avec cet objet : il ne fera plus que lui.",
        "The workshop needs no shape and no steps: put in all the ingredients, and nothing else. A Create sequenced assembly "
        "needs those of every loop at once. Those that pour a fluid still need Create. To have it make an item of the benches by itself, click the brass-rimmed cell with that item: it will make nothing else."),
    "jei.therift.info.machine.drill": (
        "La foreuse casse le bloc devant elle comme une pioche en fer. Elle range les objets dans son inventaire, puis dans le "
        "conteneur derrière elle, et s'arrête quand tout est plein.",
        "The drill breaks the block in front of it like an iron pickaxe. It stores items in its inventory, then in the container "
        "behind it, and stops when everything is full."),
    "jei.therift.info.machine.converter": (
        "Les convertisseurs relient l'énergie de faille à la rotation de Create, avec un quart de perte dans chaque sens. "
        "L'arbre se branche derrière, les conduits ailleurs.",
        "Converters link rift energy and Create rotation, losing a quarter each way. The shaft goes at the back, conduits on any "
        "other side."),
}


def lang():
    names = {f"block.{NS}.{k}": v for k, v in NAMES.items()}
    for i, file in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        obj.update({k: v[i] for k, v in TEXTS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    assert set(NAMES) == set(MACHINES + CONDUITS)
    assets(); data(); recipes(); cobblestones(); chests(); lang()
    print(len(NAMES), "blocs")
