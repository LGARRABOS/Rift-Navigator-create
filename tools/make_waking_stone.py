# Pierres d'eveil et carte des eveils (content/WakingStoneContent) : tout est lu dans les .bbmodel, textures et clips compris :
# blockbench/waking_stone (posee par le jeu, sans recette ; et waking_cocoon, le cocon du voyage), blockbench/wayfarer_stone (celle des
# joueurs), blockbench/items/waking_map.
# Ecrit les textures, un modele par partie animee (et sa lueur), les clips, le modele de l'objet, la recette, le butin, les tags et les noms.
# Lancer depuis la racine : python -I tools/make_waking_stone.py
import base64
import io
import json
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, bs, ids, merge_tag, write  # noqa: E402

ART = Path(__file__).resolve().parent.parent / "blockbench"
NAME = "waking_stone"
STONES = ("waking_stone", "wayfarer_stone")
LANG = {f"block.{NS}.{NAME}": ("Waking Stone", "Waking Stone"),
        f"block.{NS}.wayfarer_stone": ("Wayfarer Stone", "Wayfarer Stone"),
        f"item.{NS}.waking_map": ("Waking Map", "Waking Map"),
        f"item.{NS}.waking_map.hint": ("Mène aux pierres d'éveil que tu connais.", "Leads to the waking stones you know."),
        # police therift:title : ni virgule, ni parentheses, ni accents circonflexes sur i, u, a
        f"message.{NS}.{NAME}_set": ("Tu te réveilleras ici", "You will wake up here"),
        f"message.{NS}.{NAME}_already": ("Tu te réveilles déjà ici", "You already wake up here"),
        f"message.{NS}.{NAME}_aboard": ("Cette pierre dort à bord d'un vaisseau", "This stone sleeps aboard a ship"),
        f"message.{NS}.{NAME}_dungeon": ("Cette pierre dort dans un donjon", "This stone sleeps inside a dungeon"),
        f"message.{NS}.waking_map_found": ("Pierre d'éveil ajoutée à tes cartes", "Waking stone added to your maps"),
        f"message.{NS}.waking_map_cut": ("Le voyage est interrompu", "The journey is broken off"),
        f"message.{NS}.waking_map_gone": ("Cette pierre n'est plus là", "This stone is gone"),
        f"message.{NS}.waking_map_closed": ("Le regard interdit encore cette terre", "The gaze still forbids that land"),
        f"message.{NS}.waking_map_blocked": ("Aucune place libre autour de cette pierre", "No free space around that stone"),
        f"message.{NS}.waking_map_none": ("Tu n'as pas la carte des éveils", "You do not have the waking map"),
        f"message.{NS}.trunk_map": ("Carte des éveils reçue", "Waking map received"),
        f"item.{NS}.waking_map.key": ("%s : ouvre la carte", "%s: opens the map"),
        "key.therift.waking_map": ("Ouvrir la carte des éveils", "Open the waking map"),
        "curios.identifier.waking_map": ("Carte des éveils", "Waking map"),
        # ecran de la carte (client/menu/WakingMapScreen)
        "waking.therift.list": ("Pierres d'éveil", "Waking stones"),
        "waking.therift.of": ("Pierre de %s", "%s's stone"),
        "waking.therift.far": ("%1$s blocs, %2$s", "%1$s blocks, %2$s"),
        "waking.therift.here": ("Tu y es", "You are here"),
        "waking.therift.quarter.alert": ("Une attaque approche", "An attack is coming"),
        "waking.therift.quarter.attacked": ("Attaqué", "Under attack"),
        "waking.therift.quarter.taken": ("Quartier pris", "Quarter taken"),
        "waking.therift.wake": ("Réveil", "Wake up"),
        "waking.therift.title": ("Carte des éveils", "Waking map"),
        "waking.therift.blocks": ("%s blocs", "%s blocks"),
        "waking.therift.to_night": ("Carte de nuit", "Night map"),
        "waking.therift.hide_compass": ("Cacher la boussole", "Hide the compass"),
        "waking.therift.show_compass": ("Montrer la boussole", "Show the compass"),
        "waking.therift.east": ("E", "E"),
        "waking.therift.south": ("S", "S"),
        "waking.therift.west": ("O", "W"),
        "waking.therift.to_canvas": ("Carte sur toile", "Canvas map"),
        "waking.therift.at": ("X %1$s   Y %2$s   Z %3$s", "X %1$s   Y %2$s   Z %3$s"),
        "waking.therift.north": ("N", "N"),
        "waking.therift.go": ("Voyager", "Travel"),
        "waking.therift.rename": ("Renommer", "Rename"),
        "waking.therift.write": ("Valider", "Save"),
        "waking.therift.pick": ("Choisis une pierre sur la carte ou ici.", "Pick a stone on the map or here."),
        "waking.therift.hint": ("Molette : zoom. Glisser : déplacer.", "Wheel: zoom. Drag: move."),
        "waking.therift.empty": ("Tu ne connais encore aucune pierre d'éveil dans ce monde. Approche-toi d'une pierre pour l'ajouter, ou fabrique la tienne.",
                                 "You do not know any waking stone in this world yet. Walk up to one to add it, or craft your own."),
        **{f"waking.therift.way.{i}": way for i, way in enumerate((
            ("nord", "north"), ("nord-est", "north-east"), ("est", "east"), ("sud-est", "south-east"), ("sud", "south"), ("sud-ouest", "south-west"),
            ("ouest", "west"), ("nord-ouest", "north-west")))},
        # un lieu de WakingStones.Place = une ligne
        **{f"waking.therift.place.{key}": names for key, names in {
            "village": ("Refuge du village", "Village refuge"),
            "temple_entrance": ("Temple, première salle", "Temple, first hall"),
            "temple_heart": ("Temple, coupole", "Temple, dome"),
            "forest_entrance": ("Entrée de la forêt", "Forest entrance"),
            "forest_guardian": ("Gardien sylvestre", "Sylvan Guardian"),
            "forest_machine": ("Atelier oublié", "Forgotten workshop"),
            "reef_entrance": ("Entrée des récifs", "Reef entrance"),
            "reef_hermit": ("Ermite des lagons", "Lagoon Hermit"),
            "reef_deep_hermit": ("Ermite des profondeurs", "Hermit of the Depths")}.items()}}


def pixels(texture):
    return Image.open(io.BytesIO(base64.b64decode(texture["source"].split(",", 1)[1]))).convert("RGBA")


def load(name):
    """La pierre en cours : tout le reste du script la lit ici."""
    global NAME, model, size, body, glow, cubes, groups
    NAME = name.rsplit("/", 1)[-1]
    model = json.loads((ART / f"{name if '/' in name else name + '/' + name}.bbmodel").read_text(encoding="utf-8"))
    size = model["resolution"]["width"]
    body, glow = map(pixels, model["textures"])
    cubes = {e["uuid"]: e for e in model["elements"]}
    groups = {g["uuid"]: g for g in model["groups"]}



def element(cube, bright, turn=0):
    """Blockbench est centre sur 0, un bloc va de 0 a 16. turn : quarts de tour autour de l'axe du bloc."""
    grow = 0.01 if bright else 0
    a, z = [v - grow for v in cube["from"]], [v + grow for v in cube["to"]]
    faces = {}
    for side, face in cube["faces"].items():
        if face["texture"] is None:
            continue
        x0, y0, x1, y1 = face["uv"]
        if bright and glow.crop((min(x0, x1), min(y0, y1), max(x0, x1), max(y0, y1))).getbbox() is None:
            continue
        faces[side] = {"uv": [v * 16 / size for v in face["uv"]], "texture": "#glow" if bright else "#body"}
    if not faces:
        return None
    out = {"from": [a[0] + 8, a[1], a[2] + 8], "to": [z[0] + 8, z[1], z[2] + 8], "faces": faces}
    for axis, angle in zip("xyz", cube["rotation"]):
        if angle:
            out["rotation"] = {"angle": angle, "axis": axis, "origin": [cube["origin"][0] + 8, cube["origin"][1], cube["origin"][2] + 8]}
    return out


def part(name, nodes, bright=False):
    elements = [e for e in (element(cubes[n], bright) for n in nodes if isinstance(n, str)) if e]
    write(ASSETS / f"models/block/{name}{'_glow' if bright else ''}.json", {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": not bright,
        "textures": {"body": f"{NS}:block/{NAME}", "glow": f"{NS}:block/{NAME}_glow", "particle": f"{NS}:block/polished_riftstone"},
        "elements": elements})
    return elements


def turned(e, eighth):
    """L'element tourne de eighth x 45 degres autour de l'axe du bloc : quarts exacts, puis 45 degres permis par Minecraft."""
    quarter, half = eighth // 2, eighth % 2
    e = json.loads(json.dumps(e))
    order = ["north", "west", "south", "east"]
    for _ in range(quarter):
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        # +90 degres autour de y : x' = z, z' = 16 - x
        e["from"], e["to"] = [z0, y0, 16 - x1], [z1, y1, 16 - x0]
        faces = {}
        for side, face in e["faces"].items():
            if side in order:
                faces[order[(order.index(side) + 1) % 4]] = face
            else:
                faces[side] = {**face, "rotation": (face.get("rotation", 0) + (270 if side == "up" else 90)) % 360}
        e["faces"] = faces
    if half:
        e["rotation"] = {"angle": 45, "axis": "y", "origin": [8, 8, 8]}
    return e


def clips():
    out = {}
    for clip in model["animations"]:
        bones = {}
        for animator in clip["animators"].values():
            channels = bones.setdefault(animator["name"], {})
            for key in sorted(animator["keyframes"], key=lambda k: k["time"]):
                point = key["data_points"][0]
                channels.setdefault(key["channel"], []).append(
                    [key["time"], *(float(point[axis]) for axis in "xyz"), int(key["interpolation"] == "catmullrom")])
        out[clip["name"].rsplit(".", 1)[1]] = {"length": clip["length"], "bones": bones}
    write(ASSETS / f"animations/block/{NAME}.json", {"clips": out})


def cocoon():
    """Cocon du voyage (client/WakingCocoonClient) : trop grand pour un modele de bloc, donc os et cubes tels quels."""
    load("waking_stone/waking_cocoon")
    body.save(ASSETS / "textures/entity/waking_cocoon.png")
    glow.save(ASSETS / "textures/entity/waking_cocoon_glow.png")
    bones = []

    def walk(node, parent):
        group = groups[node["uuid"]]
        index = len(bones)
        bone = {"name": group["name"], "parent": parent, "pivot": group["origin"], "rotation": group["rotation"], "cubes": []}
        bones.append(bone)
        for child in node["children"]:
            if isinstance(child, dict):
                walk(child, index)
                continue
            cube = cubes[child]
            bone["cubes"].append({"from": cube["from"], "to": cube["to"], "origin": cube["origin"], "rotation": cube["rotation"], "faces": {
                side: [round(v / size, 6) for v in face["uv"]] for side, face in cube["faces"].items() if face["texture"] is not None}})
    walk(model["outliner"][0], -1)
    write(ASSETS / "meshes/waking_cocoon.json", {"bones": bones})
    clips()


def stone(name):
    load(name)
    body.save(ASSETS / f"textures/block/{NAME}.png")
    glow.save(ASSETS / f"textures/block/{NAME}_glow.png")
    base = model["outliner"][0]
    item = part(NAME, base["children"])
    part(NAME, base["children"], True)
    done = set()
    for node in (n for n in base["children"] if isinstance(n, dict)):
        group = groups[node["uuid"]]
        if group["name"] == "core":
            part(f"{NAME}_core", node["children"])
            part(f"{NAME}_core", node["children"], True)
            # le cristal seul : medaillon de la carte (WakingMapScreen), choisi par custom_model_data
            write(ASSETS / f"models/item/{NAME}_awake.json", {
                "parent": f"{NS}:block/{NAME}_core_glow", "gui_light": "front",
                "display": {"gui": {"rotation": [18, 45, 0], "translation": [0, -4.6, 0], "scale": [1.02, 1.02, 1.02]}}})
            continue
        kind = "side" if len(group["name"]) == len("petal_n") else "corner"
        shell = node["children"][0]["children"]
        if kind not in done:
            done.add(kind)
            part(f"{NAME}_{kind}", shell)
            part(f"{NAME}_{kind}", shell, True)
        item += [turned(element(cubes[c], False), round(group["rotation"][1] / 45)) for c in shell]
    write(ASSETS / f"models/item/{NAME}.json", {
        "parent": "minecraft:block/block", "textures": {"body": f"{NS}:block/{NAME}", "particle": f"{NS}:block/polished_riftstone"},
        "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -1.2, 0], "scale": [0.56, 0.56, 0.56]}},
        "overrides": [{"predicate": {"custom_model_data": 1}, "model": f"{NS}:item/{NAME}_awake"}], "elements": item})
    bs(NAME, {"variants": {"": {"model": f"{NS}:block/{NAME}"}}})

    clips()

    write(DATA / f"loot_table/blocks/{NAME}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{NAME}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    merge_tag(RES / f"data/minecraft/tags/block/mineable/{'axe' if name == 'wayfarer_stone' else 'pickaxe'}.json", ids([NAME]))
    merge_tag(DATA / "tags/block/left_click.json", ids([NAME]))
    for mod in ("create", "simulated"):
        merge_tag(RES / f"data/{mod}/tags/block/non_movable.json", ids([NAME]))


def recipe(name, pattern, key):
    write(DATA / f"recipe/crafting/items/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": {"id": f"{NS}:{name}", "count": 1}})


if __name__ == "__main__":
    for each in STONES:
        stone(each)
    cocoon()
    recipe("wayfarer_stone", ["IEI", "PCP", "SSS"], {
        "I": {"tag": "c:ingots/copper"}, "E": {"item": f"{NS}:ember_crystal"}, "C": {"item": f"{NS}:rift_crystal"},
        "P": {"tag": "minecraft:planks"}, "S": {"tag": "minecraft:stone_crafting_materials"}})
    chart = json.loads((ART / "items/waking_map/waking_map.bbmodel").read_text(encoding="utf-8"))
    pixels(chart["textures"][0]).save(ASSETS / "textures/item/waking_map.png")
    write(ASSETS / "models/item/waking_map.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/waking_map"}})
    # emplacement Curios (facultatif), silhouette grise quand il est vide ; la carte vient de la malle du refuge, elle n'a pas de recette
    write(DATA / "curios/slots/waking_map.json", {"size": 1, "order": 87, "icon": f"{NS}:slot/empty_waking_map_slot", "validators": ["curios:tag"]})
    write(DATA / "curios/entities/waking_map.json", {"entities": ["minecraft:player"], "slots": ["waking_map"]})
    write(RES / "data/curios/tags/item/waking_map.json", {"values": [f"{NS}:waking_map"]})
    shape = pixels(chart["textures"][0]).getchannel("A").point(lambda v: 255 if v > 127 else 0)
    slot = Image.new("RGBA", shape.size)
    slot.paste((85, 85, 85, 255), mask=shape)
    slot.save(ASSETS / "textures/slot/empty_waking_map_slot.png")
    (ASSETS / "textures/gui/waking_map").mkdir(parents=True, exist_ok=True)
    for texture in [one for name in ("waking_map_screen", "waking_compass")
                    for one in json.loads((ART / f"items/waking_map/{name}.bbmodel").read_text(encoding="utf-8"))["textures"]]:
        pixels(texture).save(ASSETS / f"textures/gui/waking_map/{texture['name']}")
    for i, lang in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{lang}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({key: texts[i] for key, texts in LANG.items()})
        write(path, obj)
