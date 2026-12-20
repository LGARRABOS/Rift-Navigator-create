# Ressources des cristaux et minerais de The Rift (CrystalContent) : textures, blockstates, modeles, butin, tags, langues.
# Textures sources : blockbench/crystals/textures (blockbench/crystals/ores.py, planche validee par Luc le 20 decembre 2026).
# Le bloc de cristal de faille est rift_crystal_block (DecoContent) : sa texture source est recopiee dans
# blockbench/deco/textures, puis tools/make_deco.py l'anime (reflet qui balaie la diagonale).
# Lancer depuis la racine : python -I tools/make_crystals.py
import shutil
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, b, ids, item, merge_tag, model, bs, table, pool, write, SILK  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC_TEX = ROOT / "blockbench/crystals/textures"

CLUSTERS = {  # id -> texture source
    "small_rift_crystal_cluster": "grappe_petite",
    "medium_rift_crystal_cluster": "grappe_moyenne",
    "large_rift_crystal_cluster": "grappe_grande",
}
# id -> (texture source, butin, nombre (min, max), outil minimal, tags c:ores/<x> et minecraft:<x>_ores)
ORES = {
    "rift_iron_ore": ("minerai_fer", "minecraft:raw_iron", (1, 1), "stone", "iron"),
    "rift_copper_ore": ("minerai_cuivre", "minecraft:raw_copper", (2, 5), "stone", "copper"),
    "rift_zinc_ore": ("minerai_zinc", "create:raw_zinc", (1, 1), "stone", "zinc"),
    "rift_gold_ore": ("minerai_or", "minecraft:raw_gold", (1, 1), "iron", "gold"),
    "rift_redstone_ore": ("minerai_redstone", "minecraft:redstone", (4, 5), "iron", "redstone"),
    "rift_lapis_ore": ("minerai_lapis", "minecraft:lapis_lazuli", (4, 9), "stone", "lapis"),
    "ember_crystal_ore": ("minerai_cristal_de_braise", f"{NS}:ember_crystal", (1, 2), "stone", "ember_crystal"),
    "rich_rift_ore": ("minerai_faille_riche", f"{NS}:raw_rift", (2, 4), "iron", "rift"),
}
EMBER = [(200, 80, 30), (255, 150, 50), (255, 230, 140)]  # palette de ores.py


# ------------------------------------------------------------------ textures
def ember_crystal_icon():
    """Objet cristal de braise : gemme taillee dans la palette du minerai."""
    rows = ["      ##        ",
            "     #++#       ",
            "    #++o+#      ",
            "   #+++oo+#     ",
            "  #++++ooo+#    ",
            "  #+++oooo+#    ",
            "  #++oooo++#    ",
            "  #+oooo+++#    ",
            "   #ooo+++#     ",
            "    #o+++#      ",
            "     #++#       ",
            "      ##        "]
    im = Image.new("RGBA", (16, 16))
    col = {"#": EMBER[0], "+": EMBER[1], "o": EMBER[2]}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in col:
                im.putpixel((x + 2, y + 2), col[ch] + (255,))
    im.putpixel((7, 5), (255, 255, 235, 255))
    (ASSETS / "textures/item").mkdir(parents=True, exist_ok=True)
    im.save(ASSETS / "textures/item/ember_crystal.png")


def textures():
    for dst, src in CLUSTERS.items():
        shutil.copy(SRC_TEX / f"{src}.png", TEX / f"{dst}.png")
    for dst, (src, *_rest) in ORES.items():
        shutil.copy(SRC_TEX / f"{src}.png", TEX / f"{dst}.png")
    shutil.copy(SRC_TEX / "bloc_de_cristal_de_faille.png", ROOT / "blockbench/deco/textures/rift_crystal_block.png")
    ember_crystal_icon()


# ------------------------------------------------------------------ modeles et blockstates
FACING = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180},
          "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}


def models_and_states():
    for name in CLUSTERS:
        # en croix comme les pousses d'amethyste, tournees vers la face sur laquelle elles sont posees
        model(name, {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout",
                     "textures": {"cross": b(name)}})
        bs(name, {"variants": {f"facing={f},waterlogged={w}": {"model": b(name), **rot}
                               for f, rot in FACING.items() for w in ("false", "true")}})
        write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": b(name)}})
    for name in ORES:
        model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": b(name)}})
        bs(name, {"variants": {"": {"model": b(name)}}})
        item(name)
    write(ASSETS / "models/item/ember_crystal.json",
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/ember_crystal"}})


# ------------------------------------------------------------------ donnees
def ore_drop(name, drop, count):
    """Le minerai au toucher de soie, sinon l'objet (fortune comme les minerais vanilla)."""
    lo, hi = count
    fn = []
    if (lo, hi) != (1, 1):
        fn.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi},
                   "add": False})
    fn.append({"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
               "formula": "minecraft:ore_drops"} if (lo, hi) == (1, 1) else
              {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
               "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 1}})
    fn.append({"function": "minecraft:explosion_decay"})
    table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"{NS}:{name}", "conditions": [SILK]},
        {"type": "minecraft:item", "name": drop, "functions": fn},
    ]}]}])


def loot():
    for name, (_src, drop, count, *_rest) in ORES.items():
        ore_drop(name, drop, count)
    # grappes : elles-memes au toucher de soie ; la grande donne en plus 2 a 4 poussieres de faille a la pioche
    for name in ("small_rift_crystal_cluster", "medium_rift_crystal_cluster"):
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [
            {"type": "minecraft:item", "name": f"{NS}:{name}", "conditions": [SILK]}]}])
    table("large_rift_crystal_cluster", [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"{NS}:large_rift_crystal_cluster", "conditions": [SILK]},
        {"type": "minecraft:item", "name": f"{NS}:rift_dust", "conditions": [
            {"condition": "minecraft:match_tool", "predicate": {"items": "#minecraft:cluster_max_harvestables"}}],
         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2, "max": 4},
                        "add": False},
                       {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                        "formula": "minecraft:ore_drops"}]},
        {"type": "minecraft:item", "name": f"{NS}:rift_dust", "functions": [
            {"function": "minecraft:set_count", "count": 1, "add": False}, {"function": "minecraft:explosion_decay"}]},
    ]}]}])


def tags():
    mc = RES / "data/minecraft/tags"
    c = RES / "data/c/tags"
    merge_tag(mc / "block/mineable/pickaxe.json", ids(list(CLUSTERS) + list(ORES)))
    for tool in ("stone", "iron"):
        merge_tag(mc / f"block/needs_{tool}_tool.json", ids([n for n, o in ORES.items() if o[3] == tool]))
    for kind in ("block", "item"):
        merge_tag(c / f"{kind}/ores.json", ids(list(ORES)))
        for name, (*_x, key) in ORES.items():
            merge_tag(c / f"{kind}/ores/{key}.json", ids([name]))
            if key in ("iron", "copper", "gold", "redstone", "lapis"):
                # recettes de cuisson vanilla des minerais (#minecraft:iron_ores...)
                merge_tag(mc / f"{kind}/{key}_ores.json", ids([name]))
        merge_tag(c / f"{kind}/ores_in_ground/riftstone.json", ids(list(ORES)))
    write(DATA / "tags/block/crystals_and_ores.json", {"replace": False, "values": ids(list(CLUSTERS) + list(ORES))})
    # cristal de braise : combustible (2 400 ticks = 12 objets cuits ; neoforge:furnace_fuels en 21.1, minecraft: seulement en 1.21.2+)
    write(RES / "data/neoforge/data_maps/item/furnace_fuels.json",
          {"replace": False, "values": {f"{NS}:ember_crystal": {"burn_time": 2400}}})
    merge_tag(c / "item/gems.json", ids(["ember_crystal"]))


NAMES = {
    "block.riftnavigator.small_rift_crystal_cluster": ("Petite grappe de cristal de faille", "Small Rift Crystal Cluster"),
    "block.riftnavigator.medium_rift_crystal_cluster": ("Grappe de cristal de faille moyenne", "Medium Rift Crystal Cluster"),
    "block.riftnavigator.large_rift_crystal_cluster": ("Grande grappe de cristal de faille", "Large Rift Crystal Cluster"),
    "block.riftnavigator.rift_iron_ore": ("Minerai de fer de faille", "Riftstone Iron Ore"),
    "block.riftnavigator.rift_copper_ore": ("Minerai de cuivre de faille", "Riftstone Copper Ore"),
    "block.riftnavigator.rift_zinc_ore": ("Minerai de zinc de faille", "Riftstone Zinc Ore"),
    "block.riftnavigator.rift_gold_ore": ("Minerai d'or de faille", "Riftstone Gold Ore"),
    "block.riftnavigator.rift_redstone_ore": ("Minerai de redstone de faille", "Riftstone Redstone Ore"),
    "block.riftnavigator.rift_lapis_ore": ("Minerai de lapis-lazuli de faille", "Riftstone Lapis Lazuli Ore"),
    "block.riftnavigator.ember_crystal_ore": ("Minerai de cristal de braise", "Ember Crystal Ore"),
    "block.riftnavigator.rich_rift_ore": ("Minerai de faille riche", "Rich Rift Ore"),
    "item.riftnavigator.ember_crystal": ("Cristal de braise", "Ember Crystal"),
}


def lang():
    import json
    for file, idx in (("fr_fr", 0), ("en_us", 1)):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        for key, names in NAMES.items():
            obj[key] = names[idx]
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    textures(); models_and_states(); loot(); tags(); lang()
    print(len(CLUSTERS) + len(ORES), "blocs, 1 objet")
