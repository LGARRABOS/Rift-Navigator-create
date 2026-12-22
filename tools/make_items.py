# Ressources des objets de The Rift (ItemContent) : icones, modeles, textures d'armure portee, tags, recettes, langues.
# Icones : blockbench/items/textures (planche_objets_v1 validee par Luc le 20 decembre 2026 ; les PNG font foi).
# Armure portee : blockbench/armor (armor.py, provisoire tant que Luc ne l'a pas validee).
# Lancer depuis la racine : python -I tools/make_items.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write  # noqa: E402
from make_deco import I  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/items/textures"
ARMOR_SRC = ROOT / "blockbench/armor"
ITEM_TEX = ASSETS / "textures/item"

SIMPLE = {  # source -> identifiant, nom anglais
    "cristal_de_faille": ("rift_crystal", "Rift Crystal"),
    "eclat_de_cristal": ("crystal_shard", "Crystal Shard"),
    "poussiere_d_abime": ("abyss_dust", "Abyss Dust"),
    "ecorce_petrifiee": ("petrified_bark", "Petrified Bark"),
    "balise_de_detresse": ("distress_beacon", "Distress Beacon"),
    "boussole_de_faille": ("rift_compass", "Rift Compass"),
    "fragment_foret": ("forest_fragment", "Forest Fragment"),
    "fragment_cristaux": ("crystal_fragment", "Crystal Fragment"),
    "fragment_abime": ("abyss_fragment", "Abyss Fragment"),
    "coeur_de_la_faille": ("rift_heart", "Heart of the Rift"),
    "balise_de_retour": ("return_beacon", "Return Beacon"),
    "plan": ("blueprint", "Blueprint"),
    # deplacements (decision de Luc du 20 decembre 2026, concept rift_deplacements_v1)
    "planeur_de_faille": ("rift_glider", "Rift Glider"),
    "grappin_de_faille": ("rift_grapple", "Rift Grapple"),
}
SERIES = {"cristal": ("rift_crystal", "Rift Crystal"), "ecorce": ("petrified_bark", "Petrified Bark")}
PIECES = {  # source -> suffixe, nom, outil ?
    "epee": ("sword", "Sword", True), "pioche": ("pickaxe", "Pickaxe", True), "hache": ("axe", "Axe", True),
    "pelle": ("shovel", "Shovel", True), "houe": ("hoe", "Hoe", True),
    "casque": ("helmet", "Helmet", False), "plastron": ("chestplate", "Chestplate", False),
    "jambieres": ("leggings", "Leggings", False), "bottes": ("boots", "Boots", False),
}


def model(name, parent):
    write(ASSETS / f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": f"{NS}:item/{name}"}})


def assets():
    ITEM_TEX.mkdir(parents=True, exist_ok=True)
    names = {}
    for src, (name, en) in SIMPLE.items():
        shutil.copy(SRC / f"{src}.png", ITEM_TEX / f"{name}.png")
        model(name, "minecraft:item/generated")
        names[f"item.{NS}.{name}"] = en
    for sfx, (series, sen) in SERIES.items():
        for src, (piece, pen, tool) in PIECES.items():
            name = f"{series}_{piece}"
            shutil.copy(SRC / f"{src}_{sfx}.png", ITEM_TEX / f"{name}.png")
            model(name, "minecraft:item/handheld" if tool else "minecraft:item/generated")
            names[f"item.{NS}.{name}"] = f"{sen} {pen}"
        armor = ASSETS / "textures/models/armor"
        armor.mkdir(parents=True, exist_ok=True)
        for layer in (1, 2):
            shutil.copy(ARMOR_SRC / f"{series}_layer_{layer}.png", armor / f"{series}_layer_{layer}.png")
    names[f"item.{NS}.blueprint.blank"] = "Blank"
    names[f"item.{NS}.blueprint.machine"] = "Machine: %s"
    return names


def tags():
    mc = RES / "data/minecraft/tags/item"
    c = RES / "data/c/tags/item"
    for series in ("rift_crystal", "petrified_bark"):
        for piece, tag in (("sword", "swords"), ("pickaxe", "pickaxes"), ("axe", "axes"), ("shovel", "shovels"),
                           ("hoe", "hoes"), ("helmet", "head_armor"), ("chestplate", "chest_armor"),
                           ("leggings", "leg_armor"), ("boots", "foot_armor")):
            merge_tag(mc / f"{tag}.json", ids([f"{series}_{piece}"]))
        for piece, tag in (("sword", "tools/melee_weapon"), ("pickaxe", "tools/mining_tool"),
                           ("axe", "tools/mining_tool"), ("shovel", "tools/mining_tool"), ("hoe", "tools/mining_tool"),
                           ("helmet", "armors/helmets"), ("chestplate", "armors/chestplates"),
                           ("leggings", "armors/leggings"), ("boots", "armors/boots")):
            merge_tag(c / f"{tag}.json", ids([f"{series}_{piece}"]))
    merge_tag(c / "gems.json", ids(["rift_crystal"]))
    merge_tag(c / "dusts.json", ids(["abyss_dust"]))


def shaped(name, pattern, key):
    write(DATA / f"recipe/crafting/items/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
        "key": {k: I(v) for k, v in key.items()}, "result": {"id": f"{NS}:{name}", "count": 1}})


# Recettes d'equipement (motifs vanilla). Les matieres se trouvent dans The Rift (sources a definir) ;
# l'eclat de cristal se combine en cristal de faille (4 eclats).
def recipes():
    write(DATA / "recipe/crafting/items/rift_crystal_from_shards.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SS", "SS"],
        "key": {"S": I("crystal_shard")}, "result": {"id": f"{NS}:rift_crystal", "count": 1}})
    for series in ("rift_crystal", "petrified_bark"):
        m, s = series, "#c:rods/wooden"
        shaped(f"{series}_sword", ["M", "M", "S"], {"M": m, "S": s})
        shaped(f"{series}_pickaxe", ["MMM", " S ", " S "], {"M": m, "S": s})
        shaped(f"{series}_axe", ["MM", "MS", " S"], {"M": m, "S": s})
        shaped(f"{series}_shovel", ["M", "S", "S"], {"M": m, "S": s})
        shaped(f"{series}_hoe", ["MM", " S", " S"], {"M": m, "S": s})
        shaped(f"{series}_helmet", ["MMM", "M M"], {"M": m})
        shaped(f"{series}_chestplate", ["M M", "MMM", "MMM"], {"M": m})
        shaped(f"{series}_leggings", ["MMM", "M M", "M M"], {"M": m})
        shaped(f"{series}_boots", ["M M", "M M"], {"M": m})


# Failles a pied et balises (dimension/rift, DistressBeaconItem, ReturnBeaconItem) : cle -> (francais, anglais)
TEXTS = {
    "entity.therift.natural_rift": ("Faille", "Rift"),
    "message.therift.arrival": (
        "La faille vous a recraché sur une île inconnue. Une balise de détresse gît à vos pieds.",
        "The rift has spat you out on an unknown island. A distress beacon was lying at your feet."),
    "message.therift.distress.not_here": (
        "La balise de détresse ne répond que dans The Rift", "The distress beacon only responds inside The Rift"),
    "message.therift.distress.no_entry": (
        "Aucune faille ne vous a amené ici : la balise ne sait pas où ouvrir",
        "No rift brought you here: the beacon does not know where to open"),
    "message.therift.distress.wait": ("La balise se recharge : encore %s", "The beacon is recharging: %s left"),
    "message.therift.distress.open": (
        "%s appelle à l'aide : une faille est ouverte en %s %s %s (%s) pendant 10 minutes",
        "%s is calling for help: a rift is open at %s %s %s (%s) for 10 minutes"),
    "message.therift.return.not_here": (
        "La balise de retour ne répond que dans The Rift", "The return beacon only responds inside The Rift"),
    "message.therift.return.failed": (
        "La faille se referme : aucun endroit sûr où vous ramener", "The rift closes: no safe place to bring you back to"),
    "item.therift.distress_beacon.hint": (
        "Dans The Rift : ouvre 10 min une faille là où vous êtes entré, pour vos amis",
        "In The Rift: opens a rift where you came in for 10 min, for your friends"),
    "item.therift.return_beacon.hint": (
        "Dans The Rift : maintenir 5 s pour rentrer. Se brise au retour",
        "In The Rift: hold for 5 s to go home. Breaks on the way back"),
}


def lang(names):
    for i, file in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        obj.update({key: texts[i] for key, texts in TEXTS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    names = assets(); tags(); recipes(); lang(names)
    print(len(SIMPLE) + 2 * len(PIECES), "objets,", len(names), "noms")
