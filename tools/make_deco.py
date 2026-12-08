# Ressources de la gamme decorative (DecoContent) : textures, blockstates, modeles, butin, tags, recettes, langues.
# Textures sources : blockbench/deco/textures (blockbench/deco/deco.py). Lancer depuis la racine : python -I tools/make_deco.py
import json
import shutil
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/riftnavigator"
DATA = RES / "data/riftnavigator"
SRC_TEX = ROOT / "blockbench/deco/textures"
NS = "riftnavigator"

def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")

def b(name):
    return f"{NS}:block/{name}"

GLOW = {"block_light": 15, "sky_light": 15}

# ------------------------------------------------------------------ textures
def textures():
    dst = ASSETS / "textures/block"
    for png in SRC_TEX.glob("*.png"):
        shutil.copy(png, dst / png.name)
    # bord des vitres : bande de laiton
    edge = Image.open(SRC_TEX / "rift_glass.png").convert("RGBA").copy()
    brass = [(0x9e, 0x69, 0x47, 255), (0xf7, 0xcb, 0x6c, 255), (0xff, 0xeb, 0x8c, 255), (0xce, 0xa0, 0x5a, 255)]
    for y in range(16):
        for x in range(16):
            edge.putpixel((x, y), brass[(x + y // 4) % 4] if 6 <= x <= 9 else (0, 0, 0, 0))
    edge.save(dst / "rift_glass_pane_top.png")
    # bloc de cristal : reflet qui balaie la diagonale (16 images, comme le minerai)
    base = Image.open(SRC_TEX / "rift_crystal_block.png").convert("RGBA")
    frames = Image.new("RGBA", (16, 16 * 16))
    for f in range(16):
        im = base.copy()
        d = f * 2 - 8
        for y in range(16):
            for x in range(16):
                k = x + y - 15 - d
                if k in (0, 1):
                    r, g, bb, a = im.getpixel((x, y))
                    t = 0.55 if k == 0 else 0.3
                    im.putpixel((x, y), (int(r + (250 - r) * t), int(g + (228 - g) * t), int(bb + (255 - bb) * t), a))
        frames.paste(im, (0, 16 * f))
    frames.save(dst / "rift_crystal_block.png")
    (dst / "rift_crystal_block.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3}}, indent=2) + "\n", newline="\n")

# ------------------------------------------------------------------ modeles
FACES = ("north", "south", "east", "west", "up", "down")

def uv_for(face, frm, to):
    x0, y0, z0 = frm; x1, y1, z1 = to
    return {
        "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
        "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0],
        "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0],
    }[face]

def element(frm, to, side, end=None, glow=False, cull=True, faces=FACES, name=None):
    e = {"from": list(frm), "to": list(to), "faces": {}}
    if name:
        e["name"] = name
    full = list(frm) in ([0, 0, 0], [-0.01, -0.01, -0.01]) and list(to) in ([16, 16, 16], [16.01, 16.01, 16.01])
    for f in faces:
        face = {"uv": uv_for(f, [max(0, c) for c in frm], [min(16, c) for c in to]),
                "texture": end if (end and f in ("up", "down")) else side}
        if cull and full:
            face["cullface"] = f
        if glow:
            face["neoforge_data"] = dict(GLOW)
        e["faces"][f] = face
    return e

def model(name, obj):
    write(ASSETS / f"models/block/{name}.json", obj)

def overlay_model(name, tex, gtex, top=None, gtop=None, glow_faces=FACES, base_glow=False):
    """Bloc plein + calque lumineux (gonfle de 0,01) en cutout."""
    t = {"side": b(tex), "particle": b(tex), "glow": b(gtex)}
    if top:
        t["end"] = b(top)
    if gtop:
        t["glow_end"] = b(gtop)
    els = [element((0, 0, 0), (16, 16, 16), "#side", "#end" if top else None, glow=base_glow)]
    els.append(element((-0.01, -0.01, -0.01), (16.01, 16.01, 16.01), "#glow", "#glow_end" if gtop else None,
                       glow=True, faces=glow_faces))
    model(name, {"parent": "block/block", "render_type": "minecraft:cutout", "textures": t, "elements": els})

def simple(name, kind, **tex):
    obj = {"parent": f"minecraft:block/{kind}", "textures": {k: b(v) if ":" not in v else v for k, v in tex.items()}}
    return obj

# ------------------------------------------------------------------ blockstates
def bs(name, obj):
    write(ASSETS / f"blockstates/{name}.json", obj)

def item(name, parent=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": parent or f"{NS}:block/{name}"})

def cube_block(name, model_name=None):
    bs(name, {"variants": {"": {"model": b(model_name or name)}}})
    item(name, b(model_name or name) if model_name else None)

def slab_block(name, base_model, tex, top=None, render_type=None):
    for suffix, parent in (("", "slab"), ("_top", "slab_top")):
        m = simple(f"{name}{suffix}", parent, bottom=top or tex, top=top or tex, side=tex)
        if render_type:
            m["render_type"] = render_type
        model(f"{name}{suffix}", m)
    bs(name, {"variants": {"type=bottom": {"model": b(name)}, "type=top": {"model": b(f"{name}_top")},
                           "type=double": {"model": b(base_model)}}})
    item(name)

def stairs_block(name, tex, top=None):
    for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        model(f"{name}{suffix}", simple(name, parent, bottom=top or tex, top=top or tex, side=tex))
    base = {"east": 0, "south": 90, "west": 180, "north": 270}
    variants = {}
    for facing, y0 in base.items():
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = name + ("" if shape == "straight" else "_inner" if shape.startswith("inner") else "_outer")
                y = y0
                if half == "bottom" and shape.endswith("left"):
                    y -= 90
                if half == "top" and shape.endswith("right"):
                    y += 90
                v = {"model": b(m)}
                if half == "top":
                    v["x"] = 180
                if y % 360:
                    v["y"] = y % 360
                if "x" in v or "y" in v:
                    v["uvlock"] = True
                variants[f"facing={facing},half={half},shape={shape}"] = v
    bs(name, {"variants": variants})
    item(name)

def wall_block(name, tex):
    model(f"{name}_post", simple(name, "template_wall_post", wall=tex))
    model(f"{name}_side", simple(name, "template_wall_side", wall=tex))
    model(f"{name}_side_tall", simple(name, "template_wall_side_tall", wall=tex))
    model(f"{name}_inventory", simple(name, "wall_inventory", wall=tex))
    parts = [{"when": {"up": "true"}, "apply": {"model": b(f"{name}_post")}}]
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for h, m in (("low", "_side"), ("tall", "_side_tall")):
            a = {"model": b(name + m), "uvlock": True}
            if y:
                a["y"] = y
            parts.append({"when": {d: h}, "apply": a})
    bs(name, {"multipart": parts})
    item(name, b(f"{name}_inventory"))

def pillar_states(name):
    bs(name, {"variants": {"axis=y": {"model": b(name)}, "axis=x": {"model": b(name), "x": 90, "y": 90},
                           "axis=z": {"model": b(name), "x": 90}}})
    item(name)

def pane_block(name, pane, edge):
    t = {"pane": b(pane), "edge": b(edge), "particle": b(pane)}
    for part in ("post", "side", "side_alt", "noside", "noside_alt"):
        model(f"{name}_{part}", {"parent": f"minecraft:block/template_glass_pane_{part}",
                                 "render_type": "minecraft:translucent", "textures": t})
    parts = [{"apply": {"model": b(f"{name}_post")}},
             {"when": {"north": "true"}, "apply": {"model": b(f"{name}_side")}},
             {"when": {"east": "true"}, "apply": {"model": b(f"{name}_side"), "y": 90}},
             {"when": {"south": "true"}, "apply": {"model": b(f"{name}_side_alt")}},
             {"when": {"west": "true"}, "apply": {"model": b(f"{name}_side_alt"), "y": 90}},
             {"when": {"north": "false"}, "apply": {"model": b(f"{name}_noside")}},
             {"when": {"east": "false"}, "apply": {"model": b(f"{name}_noside_alt")}},
             {"when": {"south": "false"}, "apply": {"model": b(f"{name}_noside_alt"), "y": 90}},
             {"when": {"west": "false"}, "apply": {"model": b(f"{name}_noside"), "y": 270}}]
    bs(name, {"multipart": parts})
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": b(pane)}})

def lantern(name):
    brass, crystal = "create:block/brass_block", b("rift_crystal_block")
    def parts(dy, hanging):
        els = [
            element((5, dy, 5), (11, dy + 1, 11), "#brass", cull=False, name="socle"),
            element((6, dy + 1, 6), (10, dy + 6, 10), "#crystal", glow=True, cull=False, name="cristal"),
            element((6, dy + 7, 6), (10, dy + 8, 10), "#brass", cull=False, name="anneau"),
            element((5, dy + 6, 5), (11, dy + 7, 11), "#brass", cull=False, name="chapeau"),
        ]
        for (x, z) in ((5, 5), (10, 5), (5, 10), (10, 10)):
            els.append(element((x, dy + 1, z), (x + 1, dy + 6, z + 1), "#brass", cull=False, name="montant"))
        if hanging:
            els.append(element((7.5, dy + 8, 7.5), (8.5, 16, 8.5), "#brass", cull=False, name="suspente"))
        else:
            els.append(element((7, dy + 8, 7), (9, dy + 9, 9), "#brass", cull=False, name="crochet"))
        return els
    t = {"brass": brass, "crystal": crystal, "particle": brass}
    model(name, {"parent": "block/block", "render_type": "minecraft:cutout", "textures": t, "elements": parts(0, False)})
    model(f"{name}_hanging", {"parent": "block/block", "render_type": "minecraft:cutout", "textures": t,
                              "elements": parts(1, True)})
    bs(name, {"variants": {"hanging=false": {"model": b(name)}, "hanging=true": {"model": b(f"{name}_hanging")}}})
    item(name)

def models_and_states():
    # Pierre de faille
    for base, slab, stairs, wall in (
            ("riftstone", "riftstone_slab", "riftstone_stairs", "riftstone_wall"),
            ("polished_riftstone", "polished_riftstone_slab", "polished_riftstone_stairs", None),
            ("riftstone_bricks", "riftstone_brick_slab", "riftstone_brick_stairs", "riftstone_brick_wall"),
            ("small_riftstone_bricks", "small_riftstone_brick_slab", "small_riftstone_brick_stairs",
             "small_riftstone_brick_wall")):
        model(base, simple(base, "cube_all", all=base))
        cube_block(base)
        slab_block(slab, base, base)
        stairs_block(stairs, base)
        if wall:
            wall_block(wall, base)
    overlay_model("chiseled_riftstone", "chiseled_riftstone", "chiseled_riftstone_glow", top="polished_riftstone",
                  glow_faces=("north", "south", "east", "west"))
    cube_block("chiseled_riftstone")
    model("riftstone_pillar", simple("riftstone_pillar", "cube_column", side="riftstone_pillar", end="riftstone_pillar_top"))
    pillar_states("riftstone_pillar")
    overlay_model("veined_riftstone_bricks", "veined_riftstone_bricks", "veined_riftstone_bricks_glow")
    cube_block("veined_riftstone_bricks")
    # Laiton
    model("brass_hull_plating", simple("brass_hull_plating", "cube_all", all="brass_hull_plating"))
    cube_block("brass_hull_plating")
    slab_block("brass_hull_plating_slab", "brass_hull_plating", "brass_hull_plating")
    stairs_block("brass_hull_plating_stairs", "brass_hull_plating")
    overlay_model("engraved_brass", "engraved_brass", "engraved_brass_glow")
    cube_block("engraved_brass")
    overlay_model("brass_crystal_pillar", "brass_crystal_pillar", "brass_crystal_pillar_glow",
                  top="brass_crystal_pillar_top", gtop="brass_crystal_pillar_top_glow")
    pillar_states("brass_crystal_pillar")
    m = simple("brass_grate", "cube_all", all="brass_grate"); m["render_type"] = "minecraft:cutout"
    model("brass_grate", m)
    cube_block("brass_grate")
    slab_block("brass_grate_slab", "brass_grate", "brass_grate", render_type="minecraft:cutout")
    # Cristal et lumiere
    model("rift_crystal_block", {"parent": "block/block", "textures": {"all": b("rift_crystal_block"),
                                 "particle": b("rift_crystal_block")},
                                 "elements": [element((0, 0, 0), (16, 16, 16), "#all", glow=True)]})
    cube_block("rift_crystal_block")
    m = simple("rift_glass", "cube_all", all="rift_glass"); m["render_type"] = "minecraft:translucent"
    model("rift_glass", m)
    cube_block("rift_glass")
    pane_block("rift_glass_pane", "rift_glass", "rift_glass_pane_top")
    model("rift_lamp", simple("rift_lamp", "cube_all", all="rift_lamp"))
    model("rift_lamp_on", {"parent": "block/block", "textures": {"all": b("rift_lamp_on"), "particle": b("rift_lamp_on")},
                           "elements": [element((0, 0, 0), (16, 16, 16), "#all", glow=True)]})
    bs("rift_lamp", {"variants": {"lit=false": {"model": b("rift_lamp")}, "lit=true": {"model": b("rift_lamp_on")}}})
    item("rift_lamp")
    lantern("rift_lantern")

# ------------------------------------------------------------------ donnees
SLABS = ["riftstone_slab", "polished_riftstone_slab", "riftstone_brick_slab", "small_riftstone_brick_slab",
         "brass_hull_plating_slab", "brass_grate_slab"]
STAIRS = ["riftstone_stairs", "polished_riftstone_stairs", "riftstone_brick_stairs", "small_riftstone_brick_stairs",
          "brass_hull_plating_stairs"]
WALLS = ["riftstone_wall", "riftstone_brick_wall", "small_riftstone_brick_wall"]
OTHERS = ["riftstone", "polished_riftstone", "riftstone_bricks", "small_riftstone_bricks", "chiseled_riftstone",
          "riftstone_pillar", "veined_riftstone_bricks", "brass_hull_plating", "engraved_brass", "brass_crystal_pillar",
          "brass_grate", "rift_crystal_block", "rift_glass", "rift_glass_pane", "rift_lamp", "rift_lantern"]
NO_PICKAXE = {"rift_glass", "rift_glass_pane", "rift_lamp"}
ALL = OTHERS + SLABS + STAIRS + WALLS

def loot():
    for name in ALL:
        entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
        if name in SLABS:
            entry["functions"] = [{"function": "minecraft:set_count", "add": False, "count": 2.0, "conditions": [
                {"condition": "minecraft:block_state_property", "block": f"{NS}:{name}",
                 "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1, "bonus_rolls": 0, "entries": [entry],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}],
            "random_sequence": f"{NS}:blocks/{name}"})

def tags():
    ids = lambda names: [f"{NS}:{n}" for n in names]
    write(DATA / "tags/block/decoration.json", {"replace": False, "values": ids([n for n in ALL if n not in NO_PICKAXE])})
    for kind, names in (("slabs", SLABS), ("stairs", STAIRS), ("walls", WALLS)):
        for reg in ("block", "item"):
            write(RES / f"data/minecraft/tags/{reg}/{kind}.json", {"replace": False, "values": ids(names)})
    pick = RES / "data/minecraft/tags/block/mineable/pickaxe.json"
    obj = json.loads(pick.read_text(encoding="utf-8"))
    if f"#{NS}:decoration" not in obj["values"]:
        obj["values"].append(f"#{NS}:decoration")
        write(pick, obj)

def I(x):
    return {"tag": x[1:]} if x.startswith("#") else {"item": x if ":" in x else f"{NS}:{x}"}

def shaped(name, result, count, pattern, key):
    write(DATA / f"recipe/crafting/deco/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern,
        "key": {k: I(v) for k, v in key.items()}, "result": {"id": f"{NS}:{result}", "count": count}})

def shapeless(name, result, count, ingredients):
    write(DATA / f"recipe/crafting/deco/{name}.json", {
        "type": "minecraft:crafting_shapeless", "category": "building",
        "ingredients": [I(x) for x in ingredients], "result": {"id": f"{NS}:{result}", "count": count}})

def cut(src, result, count=1):
    write(DATA / f"recipe/stonecutting/{result}_from_{src}.json", {
        "type": "minecraft:stonecutting", "ingredient": I(src), "result": {"id": f"{NS}:{result}", "count": count}})

def family(base, slab, stairs, wall, sources):
    shaped(slab, slab, 6, ["XXX"], {"X": base})
    shaped(stairs, stairs, 4, ["X  ", "XX ", "XXX"], {"X": base})
    if wall:
        shaped(wall, wall, 6, ["XXX", "XXX"], {"X": base})
    for src in [base] + sources:
        cut(src, slab, 2); cut(src, stairs)
        if wall:
            cut(src, wall)

def recipes():
    shaped("riftstone", "riftstone", 8, ["CCC", "CDC", "CCC"], {"C": "minecraft:cobbled_deepslate", "D": "rift_dust"})
    shaped("polished_riftstone", "polished_riftstone", 4, ["XX", "XX"], {"X": "riftstone"})
    shaped("riftstone_bricks", "riftstone_bricks", 4, ["XX", "XX"], {"X": "polished_riftstone"})
    shaped("small_riftstone_bricks", "small_riftstone_bricks", 4, ["XX", "XX"], {"X": "riftstone_bricks"})
    shaped("chiseled_riftstone", "chiseled_riftstone", 1, ["X", "X"], {"X": "polished_riftstone_slab"})
    shaped("riftstone_pillar", "riftstone_pillar", 2, ["X", "X"], {"X": "polished_riftstone"})
    shapeless("veined_riftstone_bricks", "veined_riftstone_bricks", 1, ["riftstone_bricks", "rift_dust"])
    cut("riftstone", "polished_riftstone")
    for r in ("riftstone_bricks", "small_riftstone_bricks", "chiseled_riftstone", "riftstone_pillar"):
        cut("riftstone", r); cut("polished_riftstone", r)
    cut("riftstone_bricks", "small_riftstone_bricks")
    family("riftstone", "riftstone_slab", "riftstone_stairs", "riftstone_wall", [])
    family("polished_riftstone", "polished_riftstone_slab", "polished_riftstone_stairs", None, ["riftstone"])
    family("riftstone_bricks", "riftstone_brick_slab", "riftstone_brick_stairs", "riftstone_brick_wall",
           ["riftstone", "polished_riftstone"])
    family("small_riftstone_bricks", "small_riftstone_brick_slab", "small_riftstone_brick_stairs",
           "small_riftstone_brick_wall", ["riftstone", "polished_riftstone", "riftstone_bricks"])
    # Laiton
    shaped("brass_hull_plating", "brass_hull_plating", 4, ["XX", "XX"], {"X": "#c:plates/brass"})
    family("brass_hull_plating", "brass_hull_plating_slab", "brass_hull_plating_stairs", None, [])
    shapeless("engraved_brass", "engraved_brass", 1, ["brass_hull_plating", "rift_dust"])
    shaped("brass_crystal_pillar", "brass_crystal_pillar", 2, ["P", "D", "P"], {"P": "brass_hull_plating", "D": "rift_dust"})
    shaped("brass_grate", "brass_grate", 4, ["S S", " S ", "S S"], {"S": "#c:plates/brass"})
    shaped("brass_grate_slab", "brass_grate_slab", 6, ["XXX"], {"X": "brass_grate"})
    cut("brass_grate", "brass_grate_slab", 2)
    # Cristal et lumiere
    shaped("rift_crystal_block", "rift_crystal_block", 1, ["DD", "DD"], {"D": "rift_dust"})
    shaped("rift_glass", "rift_glass", 4, ["NGN", "GDG", "NGN"],
           {"N": "#c:nuggets/brass", "G": "#c:glass_blocks/colorless", "D": "rift_dust"})
    shaped("rift_glass_pane", "rift_glass_pane", 16, ["GGG", "GGG"], {"G": "rift_glass"})
    shaped("rift_lamp", "rift_lamp", 1, [" S ", "SDS", " R "],
           {"S": "#c:plates/brass", "D": "rift_dust", "R": "minecraft:redstone"})
    shaped("rift_lantern", "rift_lantern", 1, ["NNN", "NDN", "NNN"], {"N": "#c:nuggets/brass", "D": "rift_dust"})

NAMES = {
    "riftstone": ("Pierre de faille", "Riftstone"),
    "riftstone_slab": ("Dalle en pierre de faille", "Riftstone Slab"),
    "riftstone_stairs": ("Escalier en pierre de faille", "Riftstone Stairs"),
    "riftstone_wall": ("Muret en pierre de faille", "Riftstone Wall"),
    "polished_riftstone": ("Pierre de faille polie", "Polished Riftstone"),
    "polished_riftstone_slab": ("Dalle en pierre de faille polie", "Polished Riftstone Slab"),
    "polished_riftstone_stairs": ("Escalier en pierre de faille polie", "Polished Riftstone Stairs"),
    "riftstone_bricks": ("Briques de pierre de faille", "Riftstone Bricks"),
    "riftstone_brick_slab": ("Dalle en briques de pierre de faille", "Riftstone Brick Slab"),
    "riftstone_brick_stairs": ("Escalier en briques de pierre de faille", "Riftstone Brick Stairs"),
    "riftstone_brick_wall": ("Muret en briques de pierre de faille", "Riftstone Brick Wall"),
    "small_riftstone_bricks": ("Petites briques de pierre de faille", "Small Riftstone Bricks"),
    "small_riftstone_brick_slab": ("Dalle en petites briques de pierre de faille", "Small Riftstone Brick Slab"),
    "small_riftstone_brick_stairs": ("Escalier en petites briques de pierre de faille", "Small Riftstone Brick Stairs"),
    "small_riftstone_brick_wall": ("Muret en petites briques de pierre de faille", "Small Riftstone Brick Wall"),
    "chiseled_riftstone": ("Pierre de faille gravée", "Chiseled Riftstone"),
    "riftstone_pillar": ("Pilier de pierre de faille", "Riftstone Pillar"),
    "veined_riftstone_bricks": ("Briques de pierre de faille veinées", "Veined Riftstone Bricks"),
    "brass_hull_plating": ("Tôles de coque en laiton", "Brass Hull Plating"),
    "brass_hull_plating_slab": ("Dalle de tôles de coque en laiton", "Brass Hull Plating Slab"),
    "brass_hull_plating_stairs": ("Escalier de tôles de coque en laiton", "Brass Hull Plating Stairs"),
    "engraved_brass": ("Laiton gravé de faille", "Engraved Rift Brass"),
    "brass_crystal_pillar": ("Pilier de laiton à cristal", "Brass Crystal Pillar"),
    "brass_grate": ("Grille en laiton", "Brass Grate"),
    "brass_grate_slab": ("Dalle de grille en laiton", "Brass Grate Slab"),
    "rift_crystal_block": ("Bloc de cristal de faille", "Block of Rift Crystal"),
    "rift_glass": ("Verre de faille", "Rift Glass"),
    "rift_glass_pane": ("Vitre de faille", "Rift Glass Pane"),
    "rift_lamp": ("Lampe de faille", "Rift Lamp"),
    "rift_lantern": ("Lanterne de faille", "Rift Lantern"),
}

def lang():
    for file, idx in (("fr_fr", 0), ("en_us", 1)):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        for name, names in NAMES.items():
            obj[f"block.{NS}.{name}"] = names[idx]
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")

if __name__ == "__main__":
    assert set(NAMES) == set(ALL), set(NAMES) ^ set(ALL)
    textures(); models_and_states(); loot(); tags(); recipes(); lang()
    print(len(ALL), "blocs")
