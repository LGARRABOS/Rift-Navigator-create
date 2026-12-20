# Ressources des blocs a mecanique de The Rift (MechanicsContent) : textures, blockstates, modeles, butin, tags, langues.
# Textures sources : blockbench/mechanics/textures (meca.py, planche_mecanique_v1 validee par Luc le 20 decembre 2026).
# Copie aussi les icones definitives des baies de faille et du pain d'eclat (FloraContent).
# Lancer depuis la racine : python -I tools/make_mechanics.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, b, ids, item, merge_tag, model, bs, table, write, SILK  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/mechanics/textures"
ITEM_TEX = ASSETS / "textures/item"

COPY_BLOCK = {
    "nuage_de_faille": "rift_cloud",
    "cristal_flottant": "floating_crystal",
    "champignon_pulsant_chapeau": "pulse_mushroom_block",
    "champignon_pulsant_chapeau_sombre": "pulse_mushroom_block_dark",
    "champignon_pulsant_pied": "pulse_mushroom_stem",
    "coeur_de_derive": "drift_core",
}
COPY_ITEM = {"baies_de_faille": "rift_berries", "pain_d_eclat": "shard_bread"}

BLOCKS = ["rift_cloud", "floating_crystal", "pulse_mushroom_block", "pulse_mushroom_stem", "drift_core"]


def textures():
    for src, dst in COPY_BLOCK.items():
        shutil.copy(SRC / f"{src}.png", TEX / f"{dst}.png")
    ITEM_TEX.mkdir(parents=True, exist_ok=True)
    for src, dst in COPY_ITEM.items():
        shutil.copy(SRC / f"{src}.png", ITEM_TEX / f"{dst}.png")


def cube(name, tex=None, render_type=None):
    obj = {"parent": "minecraft:block/cube_all", "textures": {"all": b(tex or name)}}
    if render_type:
        obj["render_type"] = render_type
    model(name, obj)


def models_and_states():
    cube("rift_cloud", render_type="minecraft:translucent")
    cube("floating_crystal")
    cube("pulse_mushroom_stem")
    cube("drift_core")
    for name in ("rift_cloud", "floating_crystal", "pulse_mushroom_stem", "drift_core"):
        bs(name, {"variants": {"": {"model": b(name)}}})
        item(name)
    cube("pulse_mushroom_block")
    cube("pulse_mushroom_block_dark")
    bs("pulse_mushroom_block", {"variants": {"lit=true": {"model": b("pulse_mushroom_block")},
                                             "lit=false": {"model": b("pulse_mushroom_block_dark")}}})
    item("pulse_mushroom_block")


def entry(name, conditions=None, functions=None):
    e = {"type": "minecraft:item", "name": f"{NS}:{name}"}
    if functions:
        e["functions"] = functions
    if conditions:
        e["conditions"] = conditions
    return e


def self_drop(name):
    table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [entry(name)],
                  "conditions": [{"condition": "minecraft:survives_explosion"}]}])


def loot():
    for name in ("floating_crystal", "pulse_mushroom_stem", "drift_core"):
        self_drop(name)
    # nuage : seulement au toucher de soie (comme la glace)
    table("rift_cloud", [{"rolls": 1, "bonus_rolls": 0, "entries": [entry("rift_cloud", conditions=[SILK])]}])
    # chapeau : lui-meme au toucher de soie, sinon 0 a 2 champignons lumineux (comme les blocs de champignon geant)
    table("pulse_mushroom_block", [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives",
        "children": [entry("pulse_mushroom_block", conditions=[SILK]),
                     entry("glow_mushroom", functions=[
                         {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": -6, "max": 2},
                          "add": False},
                         {"function": "minecraft:limit_count", "limit": {"min": 0}},
                         {"function": "minecraft:explosion_decay"}])]}]}])


def tags():
    write(DATA / "tags/block/mechanics.json", {"replace": False, "values": ids(BLOCKS)})
    mc = RES / "data/minecraft/tags"
    merge_tag(mc / "block/mineable/pickaxe.json", ids(["floating_crystal", "drift_core"]))
    merge_tag(mc / "block/mineable/axe.json", ids(["pulse_mushroom_block", "pulse_mushroom_stem"]))
    merge_tag(mc / "block/needs_iron_tool.json", ids(["drift_core"]))
    merge_tag(mc / "block/needs_stone_tool.json", ids(["floating_crystal"]))


# Noms en anglais dans toutes les langues (demande de Luc du 20 decembre 2026)
NAMES = {
    "block.riftnavigator.rift_cloud": "Rift Cloud",
    "block.riftnavigator.floating_crystal": "Floating Crystal",
    "block.riftnavigator.pulse_mushroom_block": "Pulse Mushroom Block",
    "block.riftnavigator.pulse_mushroom_stem": "Pulse Mushroom Stem",
    "block.riftnavigator.drift_core": "Drift Core",
}


def lang():
    for file in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(NAMES)
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    textures(); models_and_states(); loot(); tags(); lang()
    print(len(BLOCKS), "blocs")
