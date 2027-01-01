# Rift compass (quest/RiftCompassItem): everything is read from blockbench/items/compass/rift_compass.bbmodel, textures included.
# Dial = flat item; needle = group "needle", turned in the 32 directions of Minecraft's compass. Also writes the texts.
# Run from the root, after make_items.py: python -I tools/make_compass.py
import base64
import io
import json
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, NS, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/items/compass/rift_compass.bbmodel"
TURNS = 32
LANG = {  # plates in the therift:title font: no comma, no parentheses, no circumflex on i, u, a, no oe ligature
    "message.therift.compass.temple": ("Temple caché", "Hidden Temple"),
    "message.therift.compass.forge": ("Forge de braise du village", "Ember Forge in the village"),
    "message.therift.compass.council": ("Salle du conseil, en haut du dirigeable", "Council hall, up in the airship"),
    "message.therift.compass.reef": ("Donjon des récifs", "Reef Dungeon"),
    "message.therift.compass.forest": ("Donjon de la forêt pétrifiée", "Petrified Forest Dungeon"),
    "message.therift.compass.captive_reef": ("Quelqu'un est retenu au fond des récifs", "Someone is held deep under the reefs"),
    "message.therift.compass.captive_temple": ("Quelqu'un est retenu en haut du temple", "Someone is held at the top of the temple"),
    "message.therift.compass.captive_forest": ("Quelqu'un est retenu sous la forêt", "Someone is held under the forest"),
    "message.therift.compass.captive_sky": ("Quelqu'un est retenu dans le ciel", "Someone is held in the sky"),
    "message.therift.compass.far": ("%1$s : %2$s blocs", "%1$s: %2$s blocks"),
    "message.therift.compass.here": ("%1$s : tu y es", "%1$s: you are here"),
    "message.therift.compass.done": ("La boussole ne montre plus rien pour le moment", "The compass has nothing more to show for now"),
    "message.therift.compass.lost": ("La boussole ne marche que dans la faille", "The compass only works inside the Rift"),
    "message.therift.trunk_compass": ("Nouvelle boussole de faille reçue", "New rift compass received"),
    "item.therift.rift_compass.hint": ("Montre où aller ensuite. Clic droit : distance.", "Shows where to go next. Right-click: distance."),
}

model = json.loads(SRC.read_text(encoding="utf-8"))
for texture in model["textures"]:
    image = Image.open(io.BytesIO(base64.b64decode(texture["source"].split(",", 1)[1])))
    image.save(ASSETS / f"textures/item/{texture['name']}")
needle = next(g for g in model["groups"] if g["name"] == "needle")
inside = next(n["children"] for n in model["outliner"] if isinstance(n, dict) and n["uuid"] == needle["uuid"])
elements = [{"from": e["from"], "to": e["to"], "shade": False,
             "faces": {side: {"uv": f["uv"], "texture": "#needle"} for side, f in e["faces"].items() if f["texture"] is not None}}
            for e in model["elements"] if e["uuid"] in inside]

write(ASSETS / "models/item/rift_compass_case.json", {
    "parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/rift_compass_case"}})
for turn in range(TURNS):
    write(ASSETS / f"models/item/rift_compass_{turn:02d}.json", {
        "parent": "minecraft:item/generated", "loader": "neoforge:composite",
        "textures": {"particle": f"{NS}:item/rift_compass_case"},
        "children": {
            "case": {"parent": f"{NS}:item/rift_compass_case"},
            "needle": {"textures": {"needle": f"{NS}:item/rift_compass_needle", "particle": f"{NS}:item/rift_compass_needle"},
                       "elements": elements,
                       # 0: the top; then clockwise
                       "transform": {"origin": "center", "rotation": {"z": -turn * 360 / TURNS}}}}})
# same thresholds as Minecraft's compass: 0 when facing the destination
overrides = [{"predicate": {f"{NS}:angle": 0 if i == 0 else (i - 0.5) / TURNS}, "model": f"{NS}:item/rift_compass_{i % TURNS:02d}"}
             for i in range(TURNS + 1)]
write(ASSETS / "models/item/rift_compass.json", {
    "parent": f"{NS}:item/rift_compass_00", "overrides": overrides})
for i, lang in enumerate(("fr_fr", "en_us")):
    path = ASSETS / f"lang/{lang}.json"
    texts = json.loads(path.read_text(encoding="utf-8"))
    texts.update({key: value[i] for key, value in LANG.items()})
    path.write_text(json.dumps(texts, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
print(TURNS, "directions,", len(LANG), "textes")
