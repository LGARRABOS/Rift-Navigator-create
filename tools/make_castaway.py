# Tenue de naufrage et sa malle (CastawayContent) : tout est lu dans blockbench/castaway/*.bbmodel, textures comprises.
# Ecrit les textures, les modeles d'objets et de bloc, client/CastawayModels.java, les tags et les noms.
# Lancer depuis la racine : python -I tools/make_castaway.py
import base64
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, bs, ids, merge_tag, write  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/castaway"
JAVA = ROOT / "src/main/java/fr/luc/therift/dimension/client/CastawayModels.java"
ITEMS = {  # icone dans le .bbmodel -> objet, nom, tags minecraft et c
    "helmet": ("castaway_cap", "Castaway's Cap", "head_armor", "armors/helmets"),
    "chestplate": ("castaway_jacket", "Castaway's Jacket", "chest_armor", "armors/chestplates"),
    "leggings": ("castaway_trousers", "Castaway's Trousers", "leg_armor", "armors/leggings"),
    "boots": ("castaway_boots", "Castaway's Boots", "foot_armor", "armors/boots"),
    "sword": ("castaway_blade", "Castaway's Blade", "swords", "tools/melee_weapon"),
}
# police therift:title : ni virgule, ni parentheses, ni accents circonflexes
TEXTS = {"message.therift.trunk_taken": ("Tenue et boussole de faille reçues", "Outfit and rift compass received"),
         "message.therift.trunk_empty": ("Tu as déjà pris ta tenue", "You already took your outfit")}


def load(name):
    return json.loads((SRC / f"{name}.bbmodel").read_text(encoding="utf-8"))


def png(texture, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(base64.b64decode(texture["source"].split(",", 1)[1]))


def num(v):
    v = round(v, 4) + 0.0
    return f"{int(v)}" if v == int(v) else f"{v:g}F"


def java(model):
    """Blockbench -> Minecraft : x et y changent de signe, le sol passe de y 0 a y 24."""
    groups = {g["uuid"]: g for g in model["groups"]}
    cubes = {e["uuid"]: e for e in model["elements"]}
    out = []
    for index, name in enumerate(("outer", "inner")):
        out.append(f"    static LayerDefinition {name}() {{\n        final MeshDefinition mesh = new MeshDefinition();\n"
                   "        final PartDefinition root = mesh.getRoot();\n"
                   '        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);\n')
        for node in model["outliner"]:
            group = groups[node["uuid"]]
            pivot = [-group["origin"][0], 24 - group["origin"][1], group["origin"][2]]
            own = [cubes[c] for c in node["children"] if cubes[c]["faces"]["north"]["texture"] == index]

            def box(cube, at):
                f, t = cube["from"], cube["to"]
                pos = [-t[0] - at[0], 24 - t[1] - at[1], f[2] - at[2]]
                size = [round(b - a) for a, b in zip(f, t)]
                u, v = cube.get("uv_offset", [0, 0])
                mirror = cube.get("mirror_uv", False)
                return (f".texOffs({u}, {v}){'.mirror()' if mirror else ''}.addBox({', '.join(map(num, pos))}, "
                        f"{', '.join(map(str, size))}, new CubeDeformation({num(cube.get('inflate', 0))})){'.mirror(false)' if mirror else ''}")

            def turned(cube):
                return any(cube.get("rotation", [0, 0, 0]))

            boxes = "".join(f"\n                {box(c, pivot)}" for c in own if not turned(c))
            part = group["name"]
            var = "" if not any(map(turned, own)) else f"final PartDefinition {part} = "
            out.append(f'        {var}root.addOrReplaceChild("{part}", CubeListBuilder.create(){boxes},\n'
                       f"                PartPose.offset({', '.join(map(num, pivot))}));\n")
            for cube in filter(turned, own):
                o, r = cube["origin"], cube["rotation"]
                at = [-o[0], 24 - o[1], o[2]]
                rot = ", ".join(f"{a:g} * RAD" for a in (-r[0], -r[1], r[2]))
                out.append(f'        {part}.addOrReplaceChild("{cube["name"]}", CubeListBuilder.create()\n                {box(cube, at)},\n'
                           f"                PartPose.offsetAndRotation({', '.join(num(a - b) for a, b in zip(at, pivot))}, {rot}));\n")
        size = model["resolution"]
        out.append(f"        return LayerDefinition.create(mesh, {size['width']}, {size['height']});\n    }}\n\n")
    imports = "".join(f"import net.minecraft.client.model.geom.{c};\n" for c in (
        "PartPose", "builders.CubeDeformation", "builders.CubeListBuilder", "builders.LayerDefinition", "builders.MeshDefinition",
        "builders.PartDefinition"))
    JAVA.write_text(f"package fr.luc.therift.dimension.client;\n\n{imports}\n"
                    "/** Tenue de naufrage portee. Genere par {@code tools/make_castaway.py} depuis {@code blockbench/castaway} : ne pas modifier. */\n"
                    "final class CastawayModels {\n    private static final float RAD = (float) (Math.PI / 180);\n\n"
                    "    private CastawayModels() {\n    }\n\n" + "".join(out).rstrip("\n") + "\n}\n", encoding="utf-8", newline="\n")


def block(name):
    model = load(name)
    scale = 16 / model["resolution"]["width"]
    elements = []
    for cube in model["elements"]:
        element = {"from": cube["from"], "to": cube["to"], "faces": {
            side: {"uv": [v * scale for v in face["uv"]], "texture": "#all"} for side, face in cube["faces"].items()}}
        angles = cube.get("rotation", [0, 0, 0])
        for axis, angle in zip("xyz", angles):
            if angle:
                element["rotation"] = {"angle": angle, "axis": axis, "origin": cube["origin"]}
        elements.append(element)
    texture = f"{NS}:block/castaway_trunk"
    write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                                                 "textures": {"all": texture, "particle": f"{NS}:block/dusk_planks"}, "elements": elements})
    return model


if __name__ == "__main__":
    outfit = load("castaway_outfit")
    java(outfit)
    textures = {t["name"]: t for t in outfit["textures"]}
    for name, layer in (("outer", 1), ("inner", 2)):
        png(textures[name], ASSETS / f"textures/models/armor/castaway_layer_{layer}.png")
    names = {f"block.{NS}.castaway_trunk": "Castaway's Trunk"}
    for icon, (name, shown, tag, common) in ITEMS.items():
        png(textures[f"icon_{icon}"], ASSETS / f"textures/item/{name}.png")
        write(ASSETS / f"models/item/{name}.json", {"parent": f"minecraft:item/{'handheld' if icon == 'sword' else 'generated'}",
                                                    "textures": {"layer0": f"{NS}:item/{name}"}})
        merge_tag(RES / f"data/minecraft/tags/item/{tag}.json", ids([name]))
        merge_tag(RES / f"data/c/tags/item/{common}.json", ids([name]))
        names[f"item.{NS}.{name}"] = shown
    png(block("castaway_trunk")["textures"][0], ASSETS / "textures/block/castaway_trunk.png")
    block("castaway_trunk_open")
    write(ASSETS / "models/item/castaway_trunk.json", {"parent": f"{NS}:block/castaway_trunk"})
    bs("castaway_trunk", {"variants": {
        f"facing={side},open={str(opened).lower()}": {"model": f"{NS}:block/castaway_trunk{'_open' if opened else ''}", **({"y": y} if y else {})}
        for y, side in ((0, "north"), (90, "east"), (180, "south"), (270, "west")) for opened in (False, True)}})
    merge_tag(DATA / "tags/block/left_click.json", ids(["castaway_trunk"]))
    for mod in ("create", "simulated"):
        merge_tag(RES / f"data/{mod}/tags/block/non_movable.json", ids(["castaway_trunk"]))
    for i, lang in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{lang}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        obj.update({key: texts[i] for key, texts in TEXTS.items()})
        write(path, obj)
    print(len(ITEMS), "objets, 1 bloc")
