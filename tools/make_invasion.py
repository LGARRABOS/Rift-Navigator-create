# Invasions of the village (dimension/content/InvasionContent): grafts read from blockbench/invasion/*.bbmodel, loot, tags and texts.
# Run from the root: python tools/make_invasion.py
import base64
import io
import json
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, bs, ids, merge_tag, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/invasion"
NAME = "invasion_graft"
PARTS = {"young": ("young",), "bare": ("grown",), "guarded": ("grown", "shell")}
# therift:title font of the plates: no comma, no parentheses, no circumflex on i, u, a
LANG = {f"block.{NS}.{NAME}": ("Greffe d’invasion", "Invasion Graft"),
        f"block.{NS}.invasion_bulb": ("Bulbe d’invasion", "Invasion Bulb"),
        f"entity.{NS}.invasion_rift": ("Faille d’invasion", "Invasion Rift"),
        f"message.{NS}.invasion_alert": ("Une faille se fissure près du village", "A rift is cracking open near the village"),
        f"message.{NS}.invasion_alert_both": ("Deux mondes attaquent ensemble : %s", "Two worlds attack together: %s"),
        f"message.{NS}.invasion_alert_side": ("Une faille se fissure : %s", "A rift is cracking open: %s"),
        f"message.{NS}.invasion_repelled": ("Le village tient bon", "The village holds"),
        f"message.{NS}.invasion_hunted": ("La chasse est finie", "The hunt is over"),
        f"message.{NS}.invasion_lost": ("Quartier pris : %s", "District taken: %s"),
        f"message.{NS}.invasion_freed": ("Quartier libéré : %s", "District freed: %s")}


def element(cube, names):
    faces = {}
    for side, face in cube["faces"].items():
        if face["texture"] is not None:
            faces[side] = {"uv": face["uv"], "texture": "#" + names[face["texture"]], **({"rotation": face["rotation"]} if face.get("rotation") else {}),
                           **({"tintindex": face["tint"]} if face.get("tint", -1) >= 0 else {})}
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


def breach(kind):
    """Breach the invaders come out of (client/BreachRenderer): bones, cubes and clips as they are, like the travel cocoon."""
    name = f"breach_{kind}"
    doc = json.loads((SRC / f"{name}.bbmodel").read_text(encoding="utf-8"))
    width, height = doc["resolution"]["width"], doc["resolution"]["height"]
    sheets = [Image.open(io.BytesIO(base64.b64decode(t["source"].split(",", 1)[1]))).convert("RGBA") for t in doc["textures"]]
    for sheet, suffix in zip(sheets, ("", "_glow")):
        sheet.save(ASSETS / f"textures/entity/{name}{suffix}.png")
    cubes, groups, bones = {c["uuid"]: c for c in doc["elements"]}, {g["uuid"]: g for g in doc["groups"]}, []

    def short(row, digits=3):
        return [round(v, digits) for v in row]

    def walk(node, parent):
        group, index = groups[node["uuid"]], len(bones)
        bone = {"name": group["name"], "parent": parent, "pivot": short(group["origin"]), "rotation": short(group["rotation"]), "cubes": []}
        bones.append(bone)
        for child in node["children"]:
            if isinstance(child, dict):
                walk(child, index)
                continue
            cube, faces = cubes[child], {}
            for side, face in cube["faces"].items():
                if face["texture"] is not None:
                    u0, v0, u1, v1 = face["uv"]
                    # 1: this face has a glow
                    lit = sheets[1].crop((int(min(u0, u1)), int(min(v0, v1)), int(max(u0, u1)) + 1, int(max(v0, v1)) + 1)).getbbox() is not None
                    faces[side] = [round(u0 / width, 5), round(v0 / height, 5), round(u1 / width, 5), round(v1 / height, 5), int(lit)]
            bone["cubes"].append({"from": short(cube["from"]), "to": short(cube["to"]), "origin": short(cube["origin"]), "rotation": short(cube["rotation"]), "faces": faces})
    walk(doc["outliner"][0], -1)
    write(ASSETS / f"meshes/{name}.json", {"bones": bones})
    clips = {}
    for clip in doc["animations"]:
        moves = {}
        for animator in clip["animators"].values():
            channels = moves.setdefault(animator["name"], {})
            for key in sorted(animator["keyframes"], key=lambda k: k["time"]):
                point = key["data_points"][0]
                channels.setdefault(key["channel"], []).append([key["time"], *(float(point[axis]) for axis in "xyz"), int(key["interpolation"] == "catmullrom")])
        clips[clip["name"].rsplit(".", 1)[1]] = {"length": clip["length"], "bones": moves}
    write(ASSETS / f"animations/block/{name}.json", {"clips": clips})


def views():
    """What is seen in the mouth of the breaches (client/BreachView): sky, far and near of each biome."""
    out = ASSETS / "textures/misc/breach"
    out.mkdir(parents=True, exist_ok=True)
    for sheet in json.loads((SRC / "breach_views.bbmodel").read_text(encoding="utf-8"))["textures"]:
        (out / sheet["name"]).write_bytes(base64.b64decode(sheet["source"].split(",", 1)[1]))


def bulb(kind):
    """Bulb of the growths: a cube, its texture is the one of the .bbmodel."""
    doc = json.loads((SRC / f"bulb_{kind}.bbmodel").read_text(encoding="utf-8"))
    name = f"invasion_bulb_{kind}"
    (ASSETS / f"textures/block/{name}.png").write_bytes(base64.b64decode(doc["textures"][0]["source"].split(",", 1)[1]))
    write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"all": f"{NS}:block/{name}", "particle": f"{NS}:block/{name}"},
                                                 "elements": [element(c, ["all"]) for c in doc["elements"]]})


def table(kind, rolls):
    """rolls: lists of (item, minimum, maximum, weight); one draw per list."""
    write(DATA / f"loot_table/invasion/{kind}.json", {"type": "minecraft:chest", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": item if ":" in item else f"{NS}:{item}", "weight": weight,
         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]}
        for item, low, high, weight in pool]} for pool in rolls]})


def main():
    for kind in ("reef", "forest"):
        models(kind)
        bulb(kind)
    bs("invasion_bulb", {"variants": {f"kind={kind}": {"model": f"{NS}:block/invasion_bulb_{kind}"} for kind in ("reef", "forest")}})
    for kind in ("reef", "forest", "crystal"):
        breach(kind)
    views()
    bs(NAME, {"variants": {f"hold={hold},kind={kind}": {"model": f"{NS}:block/{NAME}_{kind}_{hold}"} for hold in PARTS for kind in ("reef", "forest")}})
    write(ASSETS / f"models/item/{NAME}.json", {"parent": f"{NS}:block/{NAME}_reef_young"})
    # one draw per player who defended; freeing gives less, otherwise losing on purpose would pay
    food = [("rift_berries", 3, 6, 3), ("shard_bread", 1, 3, 2), ("lantern_berry", 2, 4, 2)]
    table("reef_repelled", [[("rift_crystal", 2, 2, 1)], [("ember_crystal", 3, 5, 1)], food])
    table("reef_freed", [[("rift_crystal", 1, 1, 1)], [("ember_crystal", 1, 3, 1)]])
    table("forest_repelled", [[("petrified_bark", 2, 3, 1)], [("rift_alloy_ingot", 1, 2, 1)], [("rift_crystal", 1, 2, 1)], food])
    table("forest_freed", [[("petrified_bark", 1, 2, 1)], [("rift_alloy_ingot", 1, 1, 1)]])
    # the Queen takes no quarter: nothing to free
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
