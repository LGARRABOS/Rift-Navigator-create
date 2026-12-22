# Ressources de l'alliage de faille (AlloyContent) : textures, modeles, tags, recettes, langues.
# Textures sources : blockbench/alloy (alliage.py). Lancer depuis la racine : python -I tools/make_alloy.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_deco import I  # noqa: E402
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/alloy"
ITEMS = {"rift_alloy_ingot": "Rift Alloy Ingot", "rift_alloy_nugget": "Rift Alloy Nugget",
         "rift_alloy_sheet": "Rift Alloy Sheet"}


def assets():
    for name in ITEMS:
        shutil.copy(SRC / f"{name}.png", ASSETS / f"textures/item/{name}.png")
        write(ASSETS / f"models/item/{name}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}"}})


def tags():
    c = RES / "data/c/tags"
    for kind, item in (("ingots", "rift_alloy_ingot"), ("nuggets", "rift_alloy_nugget"), ("plates", "rift_alloy_sheet")):
        merge_tag(c / f"item/{kind}/rift_alloy.json", ids([item]))
        merge_tag(c / f"item/{kind}.json", [f"#c:{kind}/rift_alloy"])


def shapeless(name, result, count, ingredients):
    write(DATA / f"recipe/crafting/alloy/{name}.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [I(x) for x in ingredients],
        "result": {"id": f"{NS}:{result}", "count": count}})


def recipes():
    shapeless("rift_alloy_ingot", "rift_alloy_ingot", 2, ["#c:ingots/iron", "#c:ingots/copper", "rift_dust"])
    shapeless("rift_alloy_nugget", "rift_alloy_nugget", 9, ["#c:ingots/rift_alloy"])
    shapeless("rift_alloy_ingot_from_nuggets", "rift_alloy_ingot", 1, ["#c:nuggets/rift_alloy"] * 9)
    shapeless("rift_alloy_sheet", "rift_alloy_sheet", 2, ["#c:ingots/rift_alloy"] * 2)


def lang():
    for file in ("fr_fr", "en_us"):  # noms en anglais dans toutes les langues, comme le reste de la dimension
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({f"item.{NS}.{k}": v for k, v in ITEMS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    assets(); tags(); recipes(); lang()
    print(len(ITEMS), "objets")
