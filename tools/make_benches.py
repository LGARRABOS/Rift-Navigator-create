# Specialised benches (content/BenchContent): texts of the screen, starting tools of the castaway, tag of what turns a crafting table into a workbench.
# The recipes are written by each make_*.py through bench.py. Run from the root, after make_rigging.py and make_castaway.py: python -I tools/make_benches.py
# The tools borrow Minecraft's stone icons for now: their own drawings are to come from blockbench/castaway.
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write  # noqa: E402

TOOLS = {  # item -> name, icon, minecraft and c tags
    "castaway_pickaxe": ("Castaway's Pickaxe", "stone_pickaxe", "pickaxes", "tools/mining_tool"),
    "castaway_axe": ("Castaway's Axe", "stone_axe", "axes", "tools/melee_weapon"),
    "castaway_shovel": ("Castaway's Shovel", "stone_shovel", "shovels", None),
    "castaway_hoe": ("Castaway's Hoe", "stone_hoe", "hoes", None),
}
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
}


def lang():
    for i, file in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({key: texts[i] for key, texts in TEXTS.items()})
        obj.update({f"item.{NS}.{name}": tool[0] for name, tool in TOOLS.items()})
        write(path, obj)


if __name__ == "__main__":
    for name, (_, icon, tag, common) in TOOLS.items():
        write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"minecraft:item/{icon}"}})
        merge_tag(RES / f"data/minecraft/tags/item/{tag}.json", ids([name]))
        if common:
            merge_tag(RES / f"data/c/tags/item/{common}.json", ids([name]))
    write(DATA / "tags/item/bench_sparks.json", {"replace": False, "values": ids(["crystal_shard", "rift_dust"]) + ["#c:ingots/brass"]})
    lang()
    print(len(TOOLS), "outils,", len(TEXTS), "textes")
