# Ressources des deplacements de The Rift (TravelContent, planeur et grappin d'ItemContent) : modeles du fil Blockbench
# (blockbench/travel/models, valides par Luc le 20 decembre 2026), textures sous textures/block/machine, blockstates,
# butin, tags, langues. Lancer depuis la racine : python -I tools/make_travel.py (apres make_items.py).
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write, b, bs, item, table  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/travel"
MACHINE_TEX = ASSETS / "textures/block/machine"

CUBES = ["rift_gate_stone", "rift_gate_stone_cracked", "rift_gate_stone_mossy"]
PARTS = {  # bloc -> (modele eteint, modele alimente)
    "rift_gate_stone_lit": ("rift_gate_stone_lit", "rift_gate_stone_lit"),
    "rift_gate_keystone": ("rift_gate_keystone", "rift_gate_keystone"),
    "rift_gate_arch": ("rift_gate_arch", "rift_gate_arch_active"),
    "rift_gate_socle": ("rift_gate_socle", "rift_gate_socle_active"),
}
FACING_Y = {"north": 0, "east": 90, "south": 180, "west": 270}
NAMES = {
    "rift_gate_stone": "Rift Gate Stone", "rift_gate_stone_cracked": "Cracked Rift Gate Stone",
    "rift_gate_stone_mossy": "Mossy Rift Gate Stone", "rift_gate_stone_lit": "Lit Rift Gate Stone",
    "rift_gate_keystone": "Rift Gate Keystone", "rift_gate_arch": "Rift Gate Arch",
    "rift_gate_socle": "Rift Gate Socle", "rift_gate_veil": "Rift Gate Veil",
}


def assets():
    MACHINE_TEX.mkdir(parents=True, exist_ok=True)
    machines = {p.name for p in (ROOT / "blockbench/machines/textures").glob("*.png")}
    for png in (SRC / "textures").glob("*.png"):
        if png.name not in machines and png.name != "rift_glider_icon.png":   # textures communes : celles des machines
            shutil.copy(png, MACHINE_TEX / png.name)
    for model in (SRC / "models").glob("*.json"):
        if model.stem != "rift_grapple":
            shutil.copy(model, ASSETS / f"models/block/{model.name}")
    # grappin : modele 3D en main, icone de la planche dans l'inventaire
    shutil.copy(SRC / "models/rift_grapple.json", ASSETS / "models/item/rift_grapple_held.json")
    write(ASSETS / "models/item/rift_grapple.json", {
        "parent": "minecraft:item/handheld", "loader": "neoforge:separate_transforms",
        "base": {"parent": f"{NS}:item/rift_grapple_held"},
        "perspectives": {"gui": {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/rift_grapple"}},
                         "ground": {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/rift_grapple"}},
                         "fixed": {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/rift_grapple"}}}})
    # planeur (v2, blockbench/travel/glider2.py) : modele 3D tenu en main, icone dans l'inventaire et en premiere personne
    shutil.copy(SRC / "textures/rift_glider_icon.png", ASSETS / "textures/item/rift_glider.png")
    icon = {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/rift_glider"}}
    hand = {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/rift_glider"}}
    write(ASSETS / "models/item/rift_glider.json", {
        "parent": "minecraft:item/generated", "loader": "neoforge:separate_transforms",
        "base": {"parent": f"{NS}:block/rift_glider_worn"},
        "perspectives": {"gui": icon, "ground": icon, "fixed": icon,
                         "firstperson_righthand": hand, "firstperson_lefthand": hand}})
    for name in CUBES:
        bs(name, {"variants": {"": {"model": b(name)}}})
        item(name)
    for name, (off, on) in PARTS.items():
        variants = {}
        for facing, y0 in FACING_Y.items():
            for powered in ("false", "true"):
                for mirrored in ("false", "true"):
                    y = (y0 + (180 if mirrored == "true" else 0)) % 360
                    v = {"model": b(on if powered == "true" else off)}
                    if y:
                        v["y"] = y
                    variants[f"facing={facing},mirrored={mirrored},powered={powered}"] = v
        bs(name, {"variants": variants})
        item(name, b(off))
    bs("rift_gate_veil", {"variants": {"axis=x": {"model": b("rift_gate_veil")},
                                       "axis=z": {"model": b("rift_gate_veil"), "y": 90}}})


def data():
    for name in CUBES + list(PARTS):
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                      "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    blocks = CUBES + list(PARTS)
    write(DATA / "tags/block/rift_gate.json", {"replace": False, "values": ids(blocks + ["rift_gate_veil"])})
    merge_tag(RES / "data/minecraft/tags/block/mineable/pickaxe.json", ids(blocks))


def lang():
    names = {f"block.{NS}.{k}": v for k, v in NAMES.items()}
    for file in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    assets(); data(); lang()
    print(len(CUBES) + len(PARTS) + 1, "blocs")
