# Ressources des deplacements de The Rift (TravelContent, planeur et grappin d'ItemContent) : modeles du fil Blockbench
# (blockbench/travel/models, valides par Luc le 20 decembre 2026), textures sous textures/block/machine, blockstates,
# butin, tags, langues. Lancer depuis la racine : python -I tools/make_travel.py (apres make_items.py).
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from PIL import Image  # noqa: E402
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
        if png.name not in machines and png.name not in ("rift_glider_icon.png", "rift_grapple_icon.png"):   # textures communes : celles des machines
            shutil.copy(png, MACHINE_TEX / png.name)
    for model in (SRC / "models").glob("*.json"):
        if model.stem not in ("rift_grapple", "rift_grapple_fired"):
            shutil.copy(model, ASSETS / f"models/block/{model.name}")
    # grappin (v5, valide par Luc le 23 decembre 2026, planche_grappin_v5.png) : modele 3D en main, sans crochet quand il est lance ; icone dans l'inventaire
    shutil.copy(SRC / "textures/rift_grapple_icon.png", ASSETS / "textures/item/rift_grapple.png")
    flat = {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/rift_grapple"}}
    for name in ("rift_grapple", "rift_grapple_fired"):
        # fixe a l'avant-bras (client/GrappleArm) : bras en x 6..10, y 4..8, z 2 (bout de la main) a 14
        held = json.loads((SRC / f"models/{name}.json").read_text(encoding="utf-8"))
        # reduit autour de l'axe du bras et avance vers la main : a sa taille d'origine il entrait dans la tete du joueur
        # (memes valeurs dans client/GrappleArm : MUZZLE, OUTWARD ; client/GrappleClient : HOOK_SIZE)
        smaller = lambda p: [round((v - c) * 0.7 + c + d, 3) for v, c, d in zip(p, (8, 6, 3), (0, 0, -2))]
        for e in held["elements"]:
            e["from"], e["to"] = smaller(e["from"]), smaller(e["to"])
            if "rotation" in e:
                e["rotation"]["origin"] = smaller(e["rotation"]["origin"])
        # contre le cote exterieur du bras : 110 degres autour de son axe (x 8, y 6)
        on_arm = {"rotation": [0, 0, -110], "translation": [1.879, -2.684, 6], "scale": [1, 1, 1]}
        held["display"] = {"thirdperson_righthand": on_arm, "thirdperson_lefthand": on_arm}
        write(ASSETS / f"models/item/{name}_held.json", held)
        model = {"parent": "minecraft:item/handheld", "loader": "neoforge:separate_transforms",
                 "base": {"parent": f"{NS}:item/{name}_held"}, "perspectives": {"gui": flat, "ground": flat, "fixed": flat}}
        if name == "rift_grapple":
            model["overrides"] = [{"predicate": {f"{NS}:fired": 1}, "model": f"{NS}:item/rift_grapple_fired"}]
        write(ASSETS / f"models/item/{name}.json", model)
    # planeur (v2, blockbench/travel/glider2.py) : modele 3D tenu en main, icone dans l'inventaire et en premiere personne
    shutil.copy(SRC / "textures/rift_glider_icon.png", ASSETS / "textures/item/rift_glider.png")
    # Curios (facultatif) : un emplacement pour le planeur, un pour le grappin, silhouette grise quand il est vide
    (ASSETS / "textures/slot").mkdir(parents=True, exist_ok=True)
    for order, name in ((85, "rift_glider"), (86, "rift_grapple")):
        write(DATA / f"curios/slots/{name}.json", {"size": 1, "order": order, "icon": f"{NS}:slot/empty_{name}_slot",
                                                  "validators": ["curios:tag"]})
        write(DATA / f"curios/entities/{name}.json", {"entities": ["minecraft:player"], "slots": [name]})
        write(RES / f"data/curios/tags/item/{name}.json", {"values": [f"{NS}:{name}"]})
        shape = Image.open(SRC / f"textures/{name}_icon.png").convert("RGBA").getchannel("A").point(lambda v: 255 if v > 127 else 0)
        slot = Image.new("RGBA", shape.size)
        slot.paste((85, 85, 85, 255), mask=shape)
        slot.save(ASSETS / f"textures/slot/empty_{name}_slot.png")
    icon = {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/rift_glider"}}
    hand = {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/rift_glider"}}
    write(ASSETS / "models/item/rift_glider.json", {
        "parent": "minecraft:item/generated", "loader": "neoforge:separate_transforms",
        "base": {"parent": f"{NS}:block/rift_glider_worn"},
        "perspectives": {"gui": icon, "ground": icon, "fixed": icon,
                         "firstperson_righthand": hand, "firstperson_lefthand": hand},
        "overrides": [{"predicate": {f"{NS}:gliding": 1}, "model": f"{NS}:item/rift_glider_open"}]})
    # ouvert, bras leves (GliderClient) : meme aile, tournee d'un demi-tour comme le bras, au milieu du corps
    held = {"rotation": [-90, 0, 0], "translation": [-6, -2, -8], "scale": [1, 1, 1]}
    write(ASSETS / "models/item/rift_glider_open.json", {
        "parent": "minecraft:item/generated", "loader": "neoforge:separate_transforms",
        "base": {"parent": f"{NS}:block/rift_glider_worn",
                 "display": {"thirdperson_righthand": held, "thirdperson_lefthand": held}},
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


# grappin dans un donjon ; la police des plaques n'a ni virgule ni lettres a chapeau, sauf e
TEXTS = {
    f"message.{NS}.grapple_dungeon": ("Le grappin s'éteint entre ces murs", "The grapple dies out within these walls"),
    f"item.{NS}.rift_grapple.hint_dungeon": ("Sans effet dans les donjons", "Does not work in dungeons"),
}


def lang():
    names = {f"block.{NS}.{k}": v for k, v in NAMES.items()}
    for file in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        obj.update({k: v[file == "en_us"] for k, v in TEXTS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    assets(); data(); lang()
    print(len(CUBES) + len(PARTS) + 1, "blocs")
