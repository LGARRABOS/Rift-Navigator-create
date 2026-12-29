# Invasions du village (dimension/content/InvasionContent) : greffes lues dans blockbench/invasion/*.bbmodel, butin, tags et textes.
# Lancer depuis la racine : python tools/make_invasion.py
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, bs, ids, merge_tag, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/invasion"
NAME = "invasion_graft"
PARTS = {"young": ("young",), "bare": ("grown",), "guarded": ("grown", "shell")}
# police therift:title des plaques : ni virgule, ni parentheses, ni accents circonflexes sur i, u, a
LANG = {f"block.{NS}.{NAME}": ("Greffe d’invasion", "Invasion Graft"),
        f"entity.{NS}.invasion_rift": ("Faille d’invasion", "Invasion Rift"),
        f"message.{NS}.invasion_alert": ("Une faille se fissure près du village", "A rift is cracking open near the village"),
        f"message.{NS}.invasion_alert_side": ("Une faille se fissure : %s", "A rift is cracking open: %s"),
        f"message.{NS}.invasion_repelled": ("Le village tient bon", "The village holds"),
        f"message.{NS}.invasion_hunted": ("La chasse est finie", "The hunt is over"),
        f"message.{NS}.invasion_lost": ("Quartier pris : %s", "District taken: %s"),
        f"message.{NS}.invasion_freed": ("Quartier libéré : %s", "District freed: %s")}


def element(cube, names):
    faces = {}
    for side, face in cube["faces"].items():
        if face["texture"] is not None:
            faces[side] = {"uv": face["uv"], "texture": "#" + names[face["texture"]], **({"rotation": face["rotation"]} if face.get("rotation") else {})}
    out = {"from": cube["from"], "to": cube["to"], "faces": faces}
    if min(cube["from"] + cube["to"]) < -16 or max(cube["from"] + cube["to"]) > 32:
        raise SystemExit(f"{cube['name']} : Minecraft refuse un cube hors de -16..32")
    turned = [(axis, angle) for axis, angle in zip("xyz", cube.get("rotation", [0, 0, 0])) if angle]
    if len(turned) > 1 or turned and abs(turned[0][1]) not in (22.5, 45):
        raise SystemExit(f"{cube['name']} : Minecraft n'accepte qu'un axe, a 22,5 ou 45 degres")
    if turned:
        out["rotation"] = {"angle": turned[0][1], "axis": turned[0][0], "origin": cube["origin"]}
    if cube.get("light_emission"):
        out["neoforge_data"] = {"block_light": cube["light_emission"], "sky_light": cube["light_emission"]}
    return out


def models(kind):
    doc = json.loads((SRC / f"graft_{kind}.bbmodel").read_text(encoding="utf-8"))
    names = [t["name"].removesuffix(".png") for t in doc["textures"]]
    cubes = {c["uuid"]: c for c in doc["elements"]}
    groups = {g["uuid"]: g["name"] for g in doc["groups"]}
    parts = {groups[g["uuid"]]: [cubes[c] for c in g["children"]] for g in doc["outliner"]}
    for hold, used in PARTS.items():
        write(ASSETS / f"models/block/{NAME}_{kind}_{hold}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {**{n: f"{NS}:block/{n}" for n in names}, "particle": f"{NS}:block/{names[0]}"},
            "elements": [element(c, names) for part in used for c in parts[part]]})


def table(kind, rolls):
    """rolls : listes de (objet, minimum, maximum, poids) ; un tirage par liste."""
    write(DATA / f"loot_table/invasion/{kind}.json", {"type": "minecraft:chest", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": item if ":" in item else f"{NS}:{item}", "weight": weight,
         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]}
        for item, low, high, weight in pool]} for pool in rolls]})


def main():
    for kind in ("reef", "forest"):
        models(kind)
    bs(NAME, {"variants": {f"hold={hold},kind={kind}": {"model": f"{NS}:block/{NAME}_{kind}_{hold}"} for hold in PARTS for kind in ("reef", "forest")}})
    write(ASSETS / f"models/item/{NAME}.json", {"parent": f"{NS}:block/{NAME}_reef_young"})
    # un tirage par joueur qui a defendu ; liberer rapporte moins, sinon perdre expres paierait
    food = [("rift_berries", 3, 6, 3), ("shard_bread", 1, 3, 2), ("lantern_berry", 2, 4, 2)]
    table("reef_repelled", [[("rift_crystal", 2, 2, 1)], [("ember_crystal", 3, 5, 1)], food])
    table("reef_freed", [[("rift_crystal", 1, 1, 1)], [("ember_crystal", 1, 3, 1)]])
    table("forest_repelled", [[("petrified_bark", 2, 3, 1)], [("rift_alloy_ingot", 1, 2, 1)], [("rift_crystal", 1, 2, 1)], food])
    table("forest_freed", [[("petrified_bark", 1, 2, 1)], [("rift_alloy_ingot", 1, 1, 1)]])
    # la Reine ne prend aucun quartier : rien a liberer
    table("crystal_repelled", [[("rift_crystal", 2, 3, 1)], [("crystal_shard", 4, 8, 1)], [("rift_alloy_ingot", 1, 2, 1)], food])
    for mod in ("create", "simulated"):
        merge_tag(RES / f"data/{mod}/tags/block/non_movable.json", ids([NAME]))
    for i, lang in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{lang}.json"
        known = json.loads(path.read_text(encoding="utf-8"))
        known.update({key: texts[i] for key, texts in LANG.items()})
        write(path, known)


if __name__ == "__main__":
    main()
