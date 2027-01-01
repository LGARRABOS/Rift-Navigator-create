# Shields, bows and crystal arrow (ItemContent, GearEffects, client/RangedClient): textures, models, tags, recipes,
# languages. Sources: blockbench/ranged (planche_boucliers_arcs_v1 approved by the team on 26 December 2026; outil/draw.py then
# outil/models.py). Run from the root: python -I tools/make_ranged.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write  # noqa: E402
from make_deco import I  # noqa: E402
from bench import FORGE, bench, pattern as materials  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/ranged"
SERIES = {"cristal": ("rift_crystal", "Rift Crystal"), "ecorce": ("petrified_bark", "Petrified Bark")}


def pose(rotation, translation, scale):
    return {"rotation": rotation, "translation": translation, "scale": [scale] * 3}


# Hold of Minecraft's shield: the model has the same place and the same size
SHIELD = {
    "thirdperson_righthand": pose([0, 90, 0], [10, 6, -4], 1), "thirdperson_lefthand": pose([0, 90, 0], [10, 6, 12], 1),
    "firstperson_righthand": pose([0, 180, 5], [-10, 2, -10], 1.25), "firstperson_lefthand": pose([0, 180, 5], [10, 0, -10], 1.25),
    "gui": pose([15, -25, -5], [2, 3, 0], 0.65), "fixed": pose([0, 180, 0], [-4.5, 4.5, -5], 0.55), "ground": pose([0, 0, 0], [2, 4, 2], 0.25)}
RAISED = {
    "thirdperson_righthand": pose([45, 155, 0], [-3.49, 11, -2], 1), "thirdperson_lefthand": pose([45, 155, 0], [11.51, 7, 2.5], 1),
    "firstperson_righthand": pose([0, 180, -5], [-15, 5, -11], 1.25), "firstperson_lefthand": pose([0, 180, -5], [5, 5, -11], 1.25),
    "gui": pose([15, -25, -5], [2, 3, 0], 0.65)}


def copy(src, dst):
    dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy(SRC / "textures" / f"{src}.png", dst)


def assets():
    items, models = ASSETS / "textures/item", ASSETS / "models/item"
    names = {f"item.{NS}.crystal_arrow": "Crystal Arrow", f"entity.{NS}.crystal_arrow": "Crystal Arrow"}
    for src, (series, en) in SERIES.items():
        bow, shield = f"{series}_bow", f"{series}_shield"
        copy(f"arc_{src}", items / f"{bow}.png")
        write(models / f"{bow}.json", {
            "parent": "minecraft:item/bow", "textures": {"layer0": f"{NS}:item/{bow}"},
            "overrides": [{"predicate": {"pulling": 1, **({"pull": p} if p else {})}, "model": f"{NS}:item/{bow}_pulling_{i}"}
                          for i, p in enumerate((0, 0.65, 0.9))]})
        for i in range(3):
            copy(f"arc_{src}_tir_{i}", items / f"{bow}_pulling_{i}.png")
            write(models / f"{bow}_pulling_{i}.json", {"parent": "minecraft:item/bow", "textures": {"layer0": f"{NS}:item/{bow}_pulling_{i}"}})
        copy(shield, items / f"{shield}.png")
        shape = json.loads((SRC / "models" / f"{shield}.json").read_text(encoding="utf-8"))
        write(models / f"{shield}.json", {
            "gui_light": "front", **shape, "textures": {"shield": f"{NS}:item/{shield}", "particle": f"{NS}:item/{shield}"}, "display": SHIELD,
            "overrides": [{"predicate": {"blocking": 1}, "model": f"{NS}:item/{shield}_blocking"}]})
        write(models / f"{shield}_blocking.json", {"parent": f"{NS}:item/{shield}", "display": RAISED})
        names[f"item.{NS}.{bow}"], names[f"item.{NS}.{shield}"] = f"{en} Bow", f"{en} Shield"
    copy("fleche_cristal", items / "crystal_arrow.png")
    copy("fleche_cristal_vol", ASSETS / "textures/entity/projectiles/crystal_arrow.png")
    write(models / "crystal_arrow.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/crystal_arrow"}})
    return names


def tags():
    mc, c, own = (RES / f"data/{n}/tags/item" for n in ("minecraft", "c", NS))
    bows, shields = ids(["rift_crystal_bow", "petrified_bark_bow"]), ids(["rift_crystal_shield", "petrified_bark_shield"])
    merge_tag(mc / "arrows.json", ids(["crystal_arrow"]))
    merge_tag(RES / "data/minecraft/tags/entity_type/arrows.json", ids(["crystal_arrow"]))
    merge_tag(mc / "enchantable/bow.json", bows)
    merge_tag(mc / "enchantable/durability.json", bows + shields)
    merge_tag(c / "tools/bow.json", bows)
    merge_tag(c / "tools/ranged_weapon.json", bows)
    merge_tag(c / "tools/shield.json", shields)
    merge_tag(own / "rift_crystal_gear.json", ids(["rift_crystal_bow", "rift_crystal_shield"]))
    merge_tag(own / "petrified_bark_bows.json", ids(["petrified_bark_bow"]))
    merge_tag(own / "petrified_bark_shields.json", ids(["petrified_bark_shield"]))


def recipes():
    def shaped(name, pattern, key, count=1):
        bench(FORGE, "armor" if "shield" in name else "tools", name, name, count, materials(pattern, key))

    stick, string = "#c:rods/wooden", "minecraft:string"
    shaped("rift_crystal_shield", ["CPC", "CPC", " C "], {"C": "rift_crystal", "P": "#minecraft:planks"})
    shaped("rift_crystal_bow", [" CS", "B S", " CS"], {"C": "rift_crystal", "B": stick, "S": string})
    shaped("crystal_arrow", ["C", "B", "F"], {"C": "crystal_shard", "B": stick, "F": "minecraft:feather"}, 4)
    # at the dungeon's forge or at the workshop, like the rest of the set (make_machines.py)
    for part, bark in (("shield", 3), ("bow", 2)):
        bench(FORGE, "armor" if part == "shield" else "tools", f"petrified_bark_{part}", f"petrified_bark_{part}", 1,
              {f"rift_crystal_{part}": 1, "petrified_bark": bark, "rift_alloy_ingot": 1}, level=3)
        write(DATA / f"recipe/machine/workshop/petrified_bark_{part}.json", {
            "type": f"{NS}:workshop", "ingredients": [{**I(f"rift_crystal_{part}"), "count": 1}, {**I("petrified_bark"), "count": bark},
                                                      {**I("rift_alloy_ingot"), "count": 1}],
            "results": [{"id": f"{NS}:petrified_bark_{part}", "count": 1}], "energy": 1, "duration": 200})


TEXTS = {"tooltip.therift.petrified_bark_shield": ("Poids de la pierre : ralentit qui frappe le bouclier levé",
                                                   "Weight of stone: slows whoever hits the raised shield"),
         "item.therift.crystal_arrow.hint": ("Vole plus droit et plus loin", "Flies straighter and farther")}


def lang(names):
    for i, file in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        obj.update({key: texts[i] for key, texts in TEXTS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    lang(assets()); tags(); recipes()
    print("boucliers, arcs et fleche ecrits")
