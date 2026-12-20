# Ressources des machines du Rift Create (MachineContent) : modeles du fil Blockbench (blockbench/machines/models,
# valides par Luc le 20 decembre 2026 ; PARTS.md pour les parties animees, dessinees fixes ici), textures sous
# textures/block/machine, blockstates, butin, tags, langues. Lancer depuis la racine : python -I tools/make_machines.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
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
    # machines a partie animee : base + partie, fixes pour l'instant
    for name, part in WITH_PART.items():
        bs(name, {"multipart": [{"when": {"facing": f}, "apply": rot(m, y)} for f, y in H.items() for m in (name, part)]})
        item(name)
    for name in PLAIN:
        bs(name, {"variants": {f"facing={f}": rot(name, y) for f, y in H.items()}})
        item(name)
    bs("rift_drill", {"multipart": [{"when": {"facing": f}, "apply": rot(m, y, x)}
                                    for f, (x, y) in ALL6.items() for m in ("rift_drill", "rift_drill_bit")]})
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
    write(DATA / "tags/block/rift_machine.json", {"replace": False, "values": ids(MACHINES)})
    merge_tag(RES / "data/minecraft/tags/block/mineable/pickaxe.json", ids(MACHINES + CONDUITS))


def lang():
    names = {f"block.{NS}.{k}": v for k, v in NAMES.items()}
    for file in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    assert set(NAMES) == set(MACHINES + CONDUITS)
    assets(); data(); lang()
    print(len(NAMES), "blocs")
