# Creatures de The Rift (dimension/entity/RiftCreatures) : modeles Java, textures, oeufs, objets, butin, recettes, tags, langues.
# Modeles : blockbench/creatures/outil/creatures.py (source des .bbmodel) ; textures : blockbench/creatures/textures.
# Icones d'objets (viande, poisson, oeuf, seau, selle) dessinees ici, 16 x 16, aux couleurs des modeles (23 decembre 2026).
# Lancer depuis la racine : python -B tools/make_creatures.py (pas -I : creatures.py importe bbent.py a cote de lui)
import json
import math
import shutil
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
sys.path.insert(0, str(ROOT / "blockbench/creatures/outil"))
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write  # noqa: E402
from make_deco import I  # noqa: E402
import creatures as CR  # noqa: E402
from bbent import Bone  # noqa: E402

SRC = ROOT / "blockbench/creatures/textures"
JAVA = ROOT / "src/main/java/fr/luc/therift/dimension/client/CreatureMeshes.java"

# creatures enregistrees dans RiftCreatures : nom anglais (toutes langues, comme le reste de la dimension)
NAMES = {
    "rift_gleaner": "Gleaner", "cloud_bird": "Cloud Bird", "crystal_turtle": "Crystal Turtle", "rift_fish": "Rift Fish",
    "rift_firefly": "Rift Firefly", "prism_moth": "Prism Moth", "isle_glider": "Isle Glider", "rift_ray": "Rift Ray",
    "sky_whale": "Sky Whale",
    "petrified_sentinel": "Petrified Sentinel", "crystal_bramble": "Crystal Bramble", "bark_larva": "Bark Larva",
    "shard_swarm": "Shard Swarm", "prismatic_strider": "Prismatic Strider", "crystal_shooter": "Crystal Shooter",
    "abyss_prowler": "Abyss Prowler", "void_jelly": "Void Jelly", "torn_shade": "Torn Shade",
}
EXTRA_MODELS = ["rift_ray_saddle"]  # couches sans creature
ITEMS = {
    "raw_gleaner": "Raw Gleaner", "cooked_gleaner": "Cooked Gleaner", "rift_fish": "Raw Rift Fish",
    "cooked_rift_fish": "Cooked Rift Fish", "cloud_egg": "Cloud Egg", "rift_fish_bucket": "Bucket of Rift Fish",
    "rift_ray_saddle": "Rift Ray Saddle",
}
TEXTS = {
    "message.therift.ray.tired": ("La raie est à bout de souffle : elle va se poser", "The ray is exhausted: it is going to land"),
    "message.therift.ray.land_first": (
        "Pas de sol sous vos pieds : posez la raie avant de descendre", "No ground below you: land the ray before getting off"),
    "message.therift.ray.stay": ("La raie reste ici", "The ray stays here"),
    "message.therift.ray.follow": ("La raie vous suit", "The ray follows you"),
}


# ------------------------------------------------------------------ modeles
def f(v):
    s = f"{float(v):.4f}".rstrip("0")
    return (s + "0" if s.endswith(".") else s) + "F"


def rad(d):
    return f(math.radians(d)) if d else "0.0F"


def camel(name):
    head, *tail = name.split("_")
    return head + "".join(w.capitalize() for w in tail)


def mesh(model):
    """Un modele de creatures.py en methode Java (repere du jeu : x et y inverses, origine a 24 px du sol)."""
    lines = [f"    private static LayerDefinition {camel(model.name)}() {{",
             "        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"]
    used, count = {}, [0]

    def emit(bone, parent, origin):
        count[0] += 1
        var, p = f"p{count[0]}", bone.pivot
        off = (-p[0], 24 - p[1], p[2]) if origin is None else (origin[0] - p[0], origin[1] - p[1], p[2] - origin[2])
        cubes = "CubeListBuilder.create()"
        for c in bone.children:
            if isinstance(c, Bone):
                continue
            w, h, d = c.size
            grow = f", new CubeDeformation({f(c.inflate)})" if c.inflate else ""
            cubes += (f"\n                .texOffs({c.uv[0]}, {c.uv[1]}).addBox({f(p[0] - c.to[0])}, {f(p[1] - c.to[1])}, "
                      f"{f(c.frm[2] - p[2])}, {f(w)}, {f(h)}, {f(d)}{grow})")
        used[bone.name] = used.get(bone.name, 0) + 1
        name = bone.name if used[bone.name] == 1 else f"{bone.name}_{used[bone.name]}"
        rx, ry, rz = bone.rot
        pose = (f"PartPose.offsetAndRotation({f(off[0])}, {f(off[1])}, {f(off[2])}, {rad(-rx)}, {rad(-ry)}, {rad(rz)})"
                if any(bone.rot) else f"PartPose.offset({f(off[0])}, {f(off[1])}, {f(off[2])})")
        children = [c for c in bone.children if isinstance(c, Bone)]
        head = f"PartDefinition {var} = " if children else ""
        lines.append(f"        {head}{parent}.addOrReplaceChild(\"{name}\", {cubes}, {pose});")
        for child in children:
            emit(child, var, p)

    for bone in model.bones:
        if bone.parent is None:
            emit(bone, "root", None)
    lines += [f"        return LayerDefinition.create(mesh, {model.tw}, {model.th});", "    }"]
    return "\n".join(lines)


def meshes():
    models = {}
    for make in CR.C.values():
        model = make()[0]
        if model.name in NAMES or model.name in EXTRA_MODELS:
            model.paint()  # place les cubes sur la texture
            models[model.name] = mesh(model)
    missing = set(NAMES) | set(EXTRA_MODELS)
    assert missing == set(models), missing ^ set(models)
    cases = "\n".join(f'            case "{n}" -> {camel(n)}();' for n in models)
    body = "\n\n".join(models.values())
    JAVA.write_text(f"""package fr.luc.therift.dimension.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Modeles des creatures. FICHIER GENERE par tools/make_creatures.py : ne pas modifier a la main. */
final class CreatureMeshes {{

    private CreatureMeshes() {{
    }}

    static LayerDefinition get(String id) {{
        return switch (id) {{
{cases}
            default -> throw new IllegalArgumentException(id);
        }};
    }}

{body}
}}
""", encoding="utf-8", newline="\n")
    out = ASSETS / "textures/entity"
    out.mkdir(parents=True, exist_ok=True)
    for name in models:
        for suffix in ("", "_glow"):
            if (SRC / f"{name}{suffix}.png").exists():
                shutil.copy(SRC / f"{name}{suffix}.png", out / f"{name}{suffix}.png")
    return len(models)


# ------------------------------------------------------------------ icones 16 x 16
PALETTE = {
    ".": None, "k": (30, 20, 44), "d": (92, 48, 110), "p": (160, 82, 168), "P": (205, 120, 200), "l": (238, 176, 226),
    "w": (248, 236, 250), "b": (120, 66, 40), "B": (166, 98, 56), "o": (204, 136, 78), "O": (232, 178, 112),
    "v": (92, 50, 170), "V": (150, 90, 230), "c": (130, 230, 255), "C": (214, 248, 255), "g": (150, 150, 165),
    "G": (208, 208, 220), "s": (96, 96, 112), "e": (226, 218, 246), "E": (250, 246, 255), "u": (188, 172, 226),
    "r": (70, 52, 140), "R": (104, 84, 190), "y": (240, 200, 110),
    "T": (110, 200, 190), "t": (56, 150, 146), "q": (30, 92, 98), "m": (74, 38, 26), "n": (82, 48, 26), "M": (132, 82, 44), "h": (240, 130, 236),
}
ICONS = {
    "raw_gleaner": """
................
......kkkkkk....
....kkTTTTTTkk..
...kTTPPPPPPTTk.
...kTPPlPPPPPTk.
..kTPPlPPwwPPTk.
..kTPPPPwwwwPTk.
..kTPpPPwwgwPTk.
..ktPPpPPwwPPtk.
..kqtPPpPPPPptk.
...kqtpPPpPpqk..
...kkqqtpppqk...
..kwwkkqqqkk....
.kwwwgkkkk......
.kgwgk..........
..kkk...........""",
    "cooked_gleaner": """
................
......kkkkkk....
....kkBBBBBBkk..
...kBBooooooBBk.
...kBooOoooooBk.
..kBooOoowwooBk.
..kBoooowwwwoBk.
..kBoBoowwgwoBk.
..kbooBoowwoobk.
..kmbooBooooBbk.
...kmbBooBoBmk..
...kkmmbBBBmk...
..kwwkkmmmkk....
.kwwwgkkkk......
.kgwgk..........
..kkk...........""",
    "rift_fish": """
................
.......kkkk..kk.
......kvvvk.kvk.
.....kvvVk.kvvk.
...kkkVVVkkkVvk.
..kVVVVcVVVVVvk.
.kVVVVVVVVcVVkk.
.kVCkVVVVVVVVk..
kvVkkVVcVVVVVvk.
kvVVVVVVVVVkVvk.
.kkvVVvvVVk.kvvk
...kvlvvlk..kkvk
....kkvvkk....kk
......kvvk......
.......kk.......
................""",
    "cooked_rift_fish": """
................
.......kkkk..kk.
......kBBBk.kBk.
.....kBBok.kBBk.
...kkkoookkkoBk.
..kooooOoooooBk.
.kooooooooOookk.
.koOkooooooook..
kBokkooOoooooBk.
kBoooooooookoBk.
.kkBooBBook.kBBk
...kBOBBOk..kkBk
....kkBBkk....kk
......kBBk......
.......kk.......
................""",
    "cloud_egg": """
................
......kkkk......
.....kEEEek.....
....kEEEEEek....
....kEhEEEek....
...kEEEEEuuek...
...kEuuEuEEek...
..kEuEEuEEEEek..
..kEEEEEEhEeek..
..kEEEEEEEEuek..
..keEhEuuEuEuk..
..kueEuEEuEeuk..
...kueEEEEeuk...
....kuueeuuk....
.....kkkkkk.....
................""",
    "rift_fish_bucket": """
.........kkk....
.....kkkkvVvk...
...kkGGkvVVVvk..
..kGCckVVCkVck..
..kGccckVkkVkcGk
..kGgccvVVVVcgGk
..kGGggccccggGk.
..kGGGGggggGgsk.
..kGCGGGGggggsk.
...kGCGGGgggsk..
...kGCGGGgggsk..
...kGGGGGgggsk..
....kGGGgggsk...
....kGGGgggsk...
.....kkkkkkk....
................""",
    "rift_ray_saddle": """
................
................
..kk........kkk.
.kMMkk....kkMMk.
.kMBBMkkkkMBBMk.
.knMBBBBBBBBMnk.
..knMMByyBMMnk..
...knnMMMMnnk...
...kMnnnnnnMk...
...kMMnnnnMMk...
...kMkkkkkkMk...
...knk....knk...
...knk....knk...
..kyyyk..kyyyk..
..kykyk..kykyk..
..kyyyk..kyyyk..""",
}


def icons():
    for name, art in ICONS.items():
        rows = art.strip("\n").split("\n")
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
        img = Image.new("RGBA", (16, 16))
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if PALETTE[ch]:
                    img.putpixel((x, y), PALETTE[ch] + (255,))
        img.save(ASSETS / f"textures/item/{name}.png")
        write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated",
                                                    "textures": {"layer0": f"{NS}:item/{name}"}})
    for name in NAMES:
        write(ASSETS / f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})


# ------------------------------------------------------------------ butin
def number(lo, hi):
    return lo if lo == hi else {"type": "minecraft:uniform", "min": lo, "max": hi}


ON_FIRE = {"condition": "minecraft:any_of", "terms": [
    {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_fire": True}}},
    {"condition": "minecraft:entity_properties", "entity": "direct_attacker", "predicate": {"equipment": {"mainhand": {
        "predicates": {"minecraft:enchantments": [{"enchantments": "#minecraft:smelts_loot"}]}}}}}]}


def drop(item, lo, hi, cook=False, looting=1):
    functions = [{"function": "minecraft:set_count", "count": number(lo, hi)}]
    if cook:
        functions.append({"function": "minecraft:furnace_smelt", "conditions": [ON_FIRE]})
    if looting:
        functions.append({"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                          "count": number(0, looting)})
    return {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": functions}]}


LOOT = {
    "rift_gleaner": [drop(f"{NS}:raw_gleaner", 1, 3, cook=True), drop("minecraft:leather", 0, 2)],
    "cloud_bird": [drop("minecraft:feather", 0, 2)],
    "crystal_turtle": [drop(f"{NS}:crystal_shard", 0, 2)],
    "rift_fish": [drop(f"{NS}:rift_fish", 1, 1, cook=True, looting=0)],
    "rift_firefly": [drop("minecraft:glowstone_dust", 0, 1)],
    "prism_moth": [drop("minecraft:string", 0, 1)],
    "isle_glider": [drop("minecraft:leather", 0, 2)],
    "rift_ray": [drop("minecraft:leather", 0, 2)],
    "sky_whale": [],
    "petrified_sentinel": [drop(f"{NS}:petrified_bark", 1, 2)],
    "crystal_bramble": [drop(f"{NS}:petrified_bark", 0, 1), drop(f"{NS}:crystal_shard", 0, 2)],
    "bark_larva": [drop(f"{NS}:petrified_bark", 0, 1)],
    "shard_swarm": [drop(f"{NS}:crystal_shard", 0, 1)],
    "prismatic_strider": [drop(f"{NS}:crystal_shard", 0, 2)],
    "crystal_shooter": [drop(f"{NS}:crystal_shard", 1, 2)],
    "abyss_prowler": [drop(f"{NS}:abyss_dust", 1, 2)],
    "void_jelly": [drop(f"{NS}:abyss_dust", 0, 2)],
    "torn_shade": [drop(f"{NS}:abyss_dust", 1, 2)],
}


def loot():
    for name in NAMES:
        write(DATA / f"loot_table/entities/{name}.json", {"type": "minecraft:entity", "pools": LOOT[name]})
    write(DATA / "loot_modifiers/rift_fishing.json", {"type": f"{NS}:rift_fishing", "conditions": [
        {"condition": "neoforge:loot_table_id", "loot_table_id": "minecraft:gameplay/fishing"}]})
    path = RES / "data/neoforge/loot_modifiers/global_loot_modifiers.json"
    obj = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {"replace": False, "entries": []}
    if f"{NS}:rift_fishing" not in obj["entries"]:
        obj["entries"].append(f"{NS}:rift_fishing")
    write(path, obj)


# ------------------------------------------------------------------ recettes, tags, langues
def recipes():
    for raw, cooked in (("raw_gleaner", "cooked_gleaner"), ("rift_fish", "cooked_rift_fish")):
        for kind, ticks in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
            write(DATA / f"recipe/{'smelting' if kind == 'smelting' else 'cooking'}/{cooked}_{kind}.json", {
                "type": f"minecraft:{kind}", "category": "food", "ingredient": I(raw), "cookingtime": ticks,
                "experience": 0.35, "result": {"id": f"{NS}:{cooked}"}})
    write(DATA / "recipe/crafting/items/rift_ray_saddle.json", {
        "type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["LLL", "LCL", "N N"],
        "key": {"L": I("minecraft:leather"), "C": I("rift_crystal"), "N": I("rift_alloy_ingot")},
        "result": {"id": f"{NS}:rift_ray_saddle", "count": 1}})


def tags():
    item, c = RES / "data/minecraft/tags/item", RES / "data/c/tags/item"
    merge_tag(item / "fishes.json", ids(["rift_fish", "cooked_rift_fish"]))
    merge_tag(item / "meat.json", ids(["raw_gleaner", "cooked_gleaner"]))
    merge_tag(c / "eggs.json", ids(["cloud_egg"]))
    merge_tag(c / "foods/raw_meat.json", ids(["raw_gleaner"]))
    merge_tag(c / "foods/cooked_meat.json", ids(["cooked_gleaner"]))
    merge_tag(c / "foods/raw_fish.json", ids(["rift_fish"]))
    merge_tag(c / "foods/cooked_fish.json", ids(["cooked_rift_fish"]))
    merge_tag(c / "buckets/entity_water.json", ids(["rift_fish_bucket"]))
    entity = RES / "data/minecraft/tags/entity_type"
    for tag in ("aquatic", "can_breathe_under_water", "not_scary_for_pufferfish"):
        merge_tag(entity / f"{tag}.json", ids(["rift_fish"]))
    merge_tag(entity / "fall_damage_immune.json", ids([n for n in NAMES if n not in ("rift_gleaner", "crystal_turtle", "rift_fish", "petrified_sentinel", "crystal_bramble", "bark_larva")]))


def lang():
    names = {f"entity.{NS}.{n}": en for n, en in NAMES.items()}
    names.update({f"item.{NS}.{n}_spawn_egg": f"{en} Spawn Egg" for n, en in NAMES.items()})
    names.update({f"item.{NS}.{n}": en for n, en in ITEMS.items()})
    names[f"entity.{NS}.cloud_egg"] = "Cloud Egg"
    names[f"entity.{NS}.crystal_spike"] = "Crystal Spike"
    for i, file in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        obj.update({key: texts[i] for key, texts in TEXTS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    n = meshes(); icons(); loot(); recipes(); tags(); lang()
    print(n, "modeles,", len(ICONS), "icones,", len(NAMES), "creatures")
