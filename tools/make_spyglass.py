# Captain's spyglass (town/SpyglassItem): everything comes from blockbench/items/captain_spyglass/captain_spyglass.bbmodel, textures included.
# 3D in the hand, its 16 px icon everywhere else. Writes the texts too. Run from the root: python tools/make_spyglass.py
import base64
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from make_invasion import element  # noqa: E402
from make_terrain import ASSETS, NS, write  # noqa: E402

LANG = {
    "item.therift.captain_spyglass": ("Longue-vue du capitaine", "Captain's Spyglass"),
    "item.therift.captain_spyglass.hint": ("Certains murs n'en sont pas.", "Some walls are not walls."),
}


def main():
    doc = json.loads((ROOT / "blockbench/items/captain_spyglass/captain_spyglass.bbmodel").read_text(encoding="utf-8"))
    names = [t["name"].removesuffix(".png") for t in doc["textures"]]
    for t in doc["textures"]:
        (ASSETS / f"textures/item/{t['name'].removesuffix('.png')}.png").write_bytes(base64.b64decode(t["source"].split(",", 1)[1]))
    used = [n for n in names if not n.endswith("_icon")]
    hand = {"rotation": [0, 0, 0], "translation": [0, -2, 0], "scale": [0.6, 0.6, 0.6]}
    # held to the eye, the eyecup against the face
    head = {"rotation": [-90, 0, 0], "translation": [0, 0, -11], "scale": [0.8, 0.8, 0.8]}
    first = {"rotation": [-35, 0, 12], "translation": [-1, 3.5, 0], "scale": [0.4, 0.4, 0.4]}
    held = {"parent": "minecraft:block/block", "textures": {**{n: f"{NS}:item/{n}" for n in used}, "particle": f"{NS}:item/{used[0]}"},
            "elements": [element(c, names) for c in doc["elements"]],
            "display": {"thirdperson_righthand": hand, "thirdperson_lefthand": hand, "firstperson_righthand": first, "firstperson_lefthand": first, "head": head}}
    write(ASSETS / "models/item/captain_spyglass_held.json", held)
    flat = {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/captain_spyglass_icon"}}
    write(ASSETS / "models/item/captain_spyglass.json", {"parent": "minecraft:item/generated", "loader": "neoforge:separate_transforms", "gui_light": "front",
                                                        "base": {"parent": f"{NS}:item/captain_spyglass_held"}, "perspectives": {"gui": flat, "ground": flat, "fixed": flat}})
    for i, code in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{code}.json"
        known = json.loads(path.read_text(encoding="utf-8"))
        known.update({key: texts[i] for key, texts in LANG.items()})
        write(path, known)


if __name__ == "__main__":
    main()
