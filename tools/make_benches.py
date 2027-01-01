# Specialised benches (content/BenchContent): texts of the screen, starting tools of the castaway, tag of what turns a crafting table into a workbench.
# The recipes are written by each make_*.py through bench.py. Run from the root, after make_rigging.py and make_castaway.py: python -I tools/make_benches.py
# Models of the navigation table, the mechanic's bench and the tools: make_bench_models.py.
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from bench import CASTAWAY, NAVIGATION, bench  # noqa: E402
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write  # noqa: E402

TOOLS = {  # item -> name, minecraft and c tags
    "castaway_pickaxe": ("Castaway's Pickaxe", "pickaxes", "tools/mining_tool"),
    "castaway_axe": ("Castaway's Axe", "axes", "tools/melee_weapon"),
    "castaway_shovel": ("Castaway's Shovel", "shovels", None),
    "castaway_hoe": ("Castaway's Hoe", "hoes", None),
}
OLDER = ("castaway_workbench", "castaway_anvil")  # benches whose block comes from make_rigging.py
BLOCKS = {"navigation_table": "Navigation Table", "mechanic_bench": "Mechanic's Bench"}
# therift:title font for the messages: no comma, no parentheses, no circumflex
TEXTS = {
    "bench.therift.tab.wood": ("Bois", "Wood"),
    "bench.therift.tab.blocks": ("Pierre, laiton et verre", "Stone, brass and glass"),
    "bench.therift.tab.canvas": ("Toile et cordages", "Canvas and ropes"),
    "bench.therift.tab.furniture": ("Mobilier", "Furniture"),
    "bench.therift.tab.supplies": ("Vivres et plantes", "Food and plants"),
    "bench.therift.tab.materials": ("Matériaux", "Materials"),
    "bench.therift.tab.tools": ("Outils et armes", "Tools and weapons"),
    "bench.therift.tab.armor": ("Armures et boucliers", "Armour and shields"),
    "bench.therift.tab.travel": ("Ancres et voyage", "Anchors and travel"),
    "bench.therift.tab.ship": ("Pour le vaisseau", "For the ship"),
    "bench.therift.tab.machines": ("Machines", "Machines"),
    "bench.therift.tab.parts": ("Conduits et pièces", "Conduits and parts"),
    "bench.therift.blueprint": ("Plan", "Blueprint"),
    "bench.therift.blueprint.known": ("Tu as ce plan. Il ne s'use pas.", "You have this blueprint. It is never used up."),
    "bench.therift.blueprint.needed": ("Il te manque le plan de cette machine. Clic droit sur l'établi avec le plan en main pour l'y épingler.",
                                       "You lack the blueprint of this machine. Right-click the bench with the blueprint in hand to pin it there."),
    "message.therift.blueprint_pinned": ("Plan épinglé", "Blueprint pinned"),
    "message.therift.blueprint_known": ("Ce plan est déjà sur cet établi", "This blueprint is already on this bench"),
    "message.therift.key_copied": ("Clé copiée", "Key copied"),
    "message.therift.key_blank_needed": ("Il faut aussi une clé vierge", "A blank key is needed too"),
    "bench.therift.level": ("Niveau %s", "Level %s"),
    "bench.therift.level.1": ("I", "I"),
    "bench.therift.level.2": ("II", "II"),
    "bench.therift.level.3": ("III", "III"),
    "bench.therift.level.help.1": ("Pour passer au niveau II : clic droit sur l'établi avec 3 plaques de carapace, données par l'Ermite du lagon. Il prendra aussi les matériaux des coffres à côté.",
                                   "To reach level II: right-click the bench with 3 carapace plates, given by the Lagoon Hermit. It will also take materials from the chests nearby."),
    "bench.therift.level.help.2": ("Prend aussi les matériaux des coffres à 2 blocs au plus. Pour passer au niveau III : clic droit sur l'établi avec 4 écorces pétrifiées, données par le Gardien sylvestre et les créatures de sa forêt. Il fabriquera par lots.",
                                   "Also takes materials from the chests within 2 blocks. To reach level III: right-click the bench with 4 petrified bark, given by the Sylvan Guardian and the creatures of its forest. It will craft in batches."),
    "bench.therift.level.help.3": ("Prend aussi les matériaux des coffres à 2 blocs au plus, et fabrique par lots. C'est le dernier niveau.",
                                   "Also takes materials from the chests within 2 blocks, and crafts in batches. This is the last level."),
    "bench.therift.batch": ("Nombre à fabriquer (Maj : par 10)", "Number to craft (Shift: by 10)"),
    "message.therift.bench_price": ("Il faut d'abord %s x %s", "First it needs %s x %s"),
    "bench.therift.search": ("Chercher...", "Search..."),
    "bench.therift.craft": ("Fabriquer", "Craft"),
    "bench.therift.missing": ("Il manque des matériaux", "Materials are missing"),
    "bench.therift.pick": ("Choisis un objet", "Pick an item"),
    "bench.therift.none": ("Aucun objet", "No item"),
    "bench.therift.ready": ("Seulement ce que je peux fabriquer", "Only what I can craft"),
    "message.therift.trunk_taken": ("Tenue et outils reçus", "Outfit and tools received"),
    "message.therift.trunk_tools": ("Outils et établi reçus", "Tools and workbench received"),
    "jei.therift.info.castaway_workbench": (
        "Remplace la table de craft pour les objets du mod. Pour en obtenir un : clic droit sur une table de craft avec un éclat de cristal, de la poussière de faille ou un lingot de laiton. La malle du refuge en donne un aussi.",
        "Replaces the crafting table for the items of the mod. To get one: right-click a crafting table with a crystal shard, rift dust or a brass ingot. The refuge's trunk also gives one."),
    "jei.therift.info.castaway_anvil": (
        "La forge des naufragés : alliage de faille, outils, armes et armures. Elle se fabrique à l'établi des naufragés.",
        "The castaways' forge: rift alloy, tools, weapons and armour. It is made at the castaways' workbench."),
    "jei.therift.info.navigation_table": (
        "Pour voyager : ancre, clés, console, connecteur, volants d'inertie et pierre du voyageur. Clic droit avec une clé gravée : la copie sur une clé vierge de l'inventaire, et la clé d'origine reste en main. Elle se fabrique à l'établi des naufragés.",
        "For travelling: anchor, keys, console, connector, flywheels and wayfarer stone. Right-click with an engraved key: copies it onto a blank key of the inventory, and the original stays in hand. It is made at the castaways' workbench."),
    "jei.therift.info.mechanic_bench": (
        "Machines de la faille, conduits, convertisseurs et piston. Clic droit avec un plan : il y est épinglé pour de bon, pour tous ceux qui s'en servent, et l'établi le garde quand on le casse. Il se fabrique à l'établi des naufragés.",
        "Rift machines, conduits, converters and piston. Right-click with a blueprint: it is pinned there for good, for everyone who works there, and the bench keeps it when broken. It is made at the castaways' workbench."),
    "jei.therift.info.anchor_key": (
        "Vierge : clic droit sur une ancre pour la graver. Gravée : clic droit sur la console de navigation d'un vaisseau pour lui apprendre l'ancre. Copie : clic droit sur une table de navigation avec la clé gravée, une clé vierge dans l'inventaire. La clé d'origine reste en main.",
        "Blank: right-click an anchor to engrave it. Engraved: right-click an airship's navigation console to teach it the anchor. Copy: right-click a navigation table with the engraved key, with a blank key in the inventory. The original stays in hand."),
    "item.therift.anchor_key.engraved_hint": (
        "Clic droit sur la console d'un vaisseau pour lui apprendre l'ancre, sur une table de navigation pour la copier",
        "Right-click an airship's console to teach it the anchor, a navigation table to copy it"),
}


def lang():
    for i, file in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.pop("jei.therift.anchor_key_copy.example", None)
        obj.update({key: texts[i] for key, texts in TEXTS.items()})
        obj.update({f"item.{NS}.{name}": tool[0] for name, tool in TOOLS.items()} | {f"block.{NS}.{name}": shown for name, shown in BLOCKS.items()})
        write(path, obj)


def blocks():
    for name in (*BLOCKS, *OLDER):
        # the blueprints stay on the bench, and an explosion never destroys them
        # an improved bench keeps its level; one of level 1 stays an ordinary item, which stacks
        functions = [{"function": "minecraft:copy_state", "block": f"{NS}:{name}", "properties": ["level"], "conditions": [{"condition": "minecraft:inverted", "term": {
            "condition": "minecraft:block_state_property", "block": f"{NS}:{name}", "properties": {"level": "1"}}}]}]
        if name == "mechanic_bench":
            functions.append({"function": "minecraft:copy_components", "source": "block_entity", "include": [f"{NS}:pinned_blueprints"]})
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}", "functions": functions}]}]})
    merge_tag(RES / "data/minecraft/tags/block/mineable/axe.json", ids(BLOCKS))
    write(DATA / "tags/block/bench_storage.json", {"replace": False, "values": [{"id": t, "required": False} for t in ("#c:chests", "#c:barrels", "#minecraft:shulker_boxes")]})
    bench(CASTAWAY, "furniture", "navigation_table", "navigation_table", 1, {"#minecraft:planks": 4, "#c:rods/wooden": 2, "#c:ingots/copper": 2, "minecraft:compass": 1})
    bench(CASTAWAY, "furniture", "mechanic_bench", "mechanic_bench", 1, {"#minecraft:planks": 4, "#c:ingots/iron": 4, "#c:ingots/copper": 2, "#c:dusts/redstone": 2})


def navigation():
    """What the navigation table makes, apart from the wayfarer stone (make_waking_stone.py)."""
    brass = "create:brass_casing"
    bench(NAVIGATION, "travel", "dimensional_anchor", "dimensional_anchor", 1, {"minecraft:lodestone": 1, "#c:plates/iron": 4, brass: 1, "rift_core": 1})
    bench(NAVIGATION, "travel", "anchor_key", "anchor_key", 1, {"#c:plates/brass": 1, "rift_dust": 1})
    bench(NAVIGATION, "ship", "rift_console", "rift_console", 1,
          {brass: 1, "create:precision_mechanism": 1, "create:electron_tube": 2, "minecraft:glass_pane": 2, "minecraft:compass": 1, "rift_dust": 2})
    bench(NAVIGATION, "ship", "rift_connector", "rift_connector", 1, {"simulated:docking_connector": 1, brass: 1, "rift_dust": 2})
    bench(NAVIGATION, "ship", "flywheel_bearing", "flywheel_bearing", 1, {"create:mechanical_bearing": 1, brass: 1, "#c:storage_blocks/iron": 1})
    bench(NAVIGATION, "ship", "flywheel_mass", "flywheel_mass", 2, {"#c:storage_blocks/iron": 1, "#c:plates/iron": 4})


if __name__ == "__main__":
    for name, (_, tag, common) in TOOLS.items():
        merge_tag(RES / f"data/minecraft/tags/item/{tag}.json", ids([name]))
        if common:
            merge_tag(RES / f"data/c/tags/item/{common}.json", ids([name]))
    write(DATA / "tags/item/bench_sparks.json", {"replace": False, "values": ids(["crystal_shard", "rift_dust"]) + ["#c:ingots/brass"]})
    blocks()
    navigation()
    lang()
    print(len(TOOLS), "outils,", len(TEXTS), "textes")
