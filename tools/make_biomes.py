# Ressources des blocs des biomes de The Rift (BiomeContent) : textures, blockstates, modeles, butin, tags, recettes,
# langues. Textures sources : blockbench/biomes/textures (planche planche_biomes_v4 validee par Luc le 21 decembre 2026 ;
# les PNG font foi, biomes*.py les ont dessines). Lancer depuis la racine : python -I tools/make_biomes.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, SILK, b, ids, item, merge_tag, model, bs, table, write  # noqa: E402
from make_deco import slab_block, stairs_block, wall_block, pillar_states, I  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/biomes/textures"
GLOW = {"block_light": 15, "sky_light": 15}

# texture source -> texture du mod
COPY = {
    "mousse_doree_dessus": "golden_moss_block_top", "mousse_doree_cote": "golden_moss_block_side",
    "herbe_doree": "golden_grass", "pierre_de_faille_moussue": "mossy_riftstone", "galets_de_faille": "cobbled_riftstone",
    "mousse_de_faille": "rift_moss_block", "lierre_de_faille": "rift_ivy",
    "racines_pendantes": "hanging_roots_plant", "racines_pendantes_bout": "hanging_roots",
    "fleur_de_recif_doree": "golden_reef_flower", "fleur_de_recif_bleue": "blue_reef_flower",
    "fleur_lanterne_doree": "golden_lantern_flower", "fleur_lanterne_doree_e": "golden_lantern_flower_glow",
    "cendre_de_faille": "rift_ash", "gravier_de_cendre": "ash_gravel",
    "ardoise_de_faille": "rift_slate", "ardoise_de_faille_dessus": "rift_slate_top",
    "galets_d_ardoise": "cobbled_rift_slate", "ardoise_polie": "polished_rift_slate",
    "briques_d_ardoise": "rift_slate_bricks", "buche_d_os": "bone_log", "buche_d_os_dessus": "bone_log_top",
    "planches_d_os": "bone_planks", "buisson_mort": "dead_rift_bush", "lichen_pale": "pale_lichen",
    "champignon_de_cendre": "ash_mushroom", "champignon_de_cendre_e": "ash_mushroom_glow",
    "sable_de_cristal": "crystal_sand", "gres_de_cristal": "crystal_sandstone",
    "gres_de_cristal_dessus": "crystal_sandstone_top", "pierre_en_strates": "banded_stone",
    "pierre_en_strates_dessus": "banded_stone_top", "pierre_en_strates_rose": "pink_banded_stone",
    "pierre_en_strates_blanche": "white_banded_stone", "pierre_en_strates_mauve": "mauve_banded_stone",
    "bloc_de_cristal_cyan": "cyan_crystal_block", "bloc_de_cristal_cyan_e": "cyan_crystal_block_glow",
    "bloc_de_cristal_magenta": "magenta_crystal_block", "bloc_de_cristal_magenta_e": "magenta_crystal_block_glow",
    "coquille_de_geode": "geode_shell", "cristal_bourgeonnant": "budding_magenta_crystal",
    "amas_de_cristal_cyan": "cyan_crystal_cluster", "amas_de_cristal_magenta": "magenta_crystal_cluster",
    "pousses_de_cristal": "crystal_sprouts",
    "mousse_d_abime_dessus": "abyss_moss_top", "mousse_d_abime_cote": "abyss_moss_side",
    "mousse_d_abime_veinee_dessus": "veined_abyss_moss_top", "mousse_d_abime_veinee_dessus_e": "veined_abyss_moss_top_glow",
    "tapis_de_mousse_d_abime": "abyss_moss_carpet", "galets_d_abime": "cobbled_abyss_stone",
    "pierre_d_abime_fissuree": "cracked_abyss_stone", "pierre_d_abime_fissuree_e": "cracked_abyss_stone_glow",
    "champignon_pulsant_pourpre": "crimson_pulse_mushroom_block",
    "champignon_pulsant_pourpre_e": "crimson_pulse_mushroom_block_glow",
    "vrilles_d_abime": "abyss_tendrils_plant", "vrilles_d_abime_bout": "abyss_tendrils",
    "vrilles_d_abime_bout_e": "abyss_tendrils_glow", "fougere_noire": "black_fern",
    "bulbe_rouge": "red_bulb", "bulbe_rouge_e": "red_bulb_glow",
}

# identifiant -> nom anglais (dans toutes les langues), dans l'ordre de BiomeContent
NAMES = {
    "golden_moss_block": "Golden Moss Block", "golden_moss_carpet": "Golden Moss Carpet", "golden_grass": "Golden Grass",
    "mossy_riftstone": "Mossy Riftstone", "cobbled_riftstone": "Cobbled Riftstone", "rift_moss_block": "Rift Moss Block",
    "rift_moss_carpet": "Rift Moss Carpet", "rift_ivy": "Rift Ivy", "hanging_roots_plant": "Hanging Rift Roots",
    "hanging_roots": "Hanging Rift Roots", "golden_reef_flower": "Golden Reef Flower",
    "blue_reef_flower": "Blue Reef Flower", "golden_lantern_flower": "Golden Lantern Flower",
    "rift_ash": "Rift Ash", "rift_ash_layer": "Rift Ash Layer", "ash_gravel": "Ash Gravel", "rift_slate": "Rift Slate",
    "cobbled_rift_slate": "Cobbled Rift Slate", "polished_rift_slate": "Polished Rift Slate",
    "rift_slate_bricks": "Rift Slate Bricks", "bone_log": "Bone Log", "bone_planks": "Bone Planks",
    "dead_rift_bush": "Dead Rift Bush", "pale_lichen": "Pale Lichen", "ash_mushroom": "Ash Mushroom",
    "crystal_sand": "Crystal Sand", "crystal_sandstone": "Crystal Sandstone", "banded_stone": "Banded Stone",
    "pink_banded_stone": "Pink Banded Stone", "white_banded_stone": "White Banded Stone",
    "mauve_banded_stone": "Mauve Banded Stone", "cyan_crystal_block": "Cyan Crystal Block",
    "magenta_crystal_block": "Magenta Crystal Block", "geode_shell": "Geode Shell",
    "cyan_crystal_cluster": "Cyan Crystal Cluster", "magenta_crystal_cluster": "Magenta Crystal Cluster",
    "budding_magenta_crystal": "Budding Magenta Crystal", "crystal_sprouts": "Crystal Sprouts",
    "abyss_moss": "Abyss Moss", "veined_abyss_moss": "Veined Abyss Moss", "abyss_moss_carpet": "Abyss Moss Carpet",
    "cobbled_abyss_stone": "Cobbled Abyss Stone", "cracked_abyss_stone": "Cracked Abyss Stone",
    "crimson_pulse_mushroom_block": "Crimson Pulse Mushroom Block", "abyss_tendrils_plant": "Abyss Tendrils",
    "abyss_tendrils": "Abyss Tendrils", "black_fern": "Black Fern", "red_bulb": "Red Bulb",
}
# prefixe des dalles/escaliers/murets -> (bloc de base, texture des faces, texture du dessus, nom anglais)
CUTS = {
    "cobbled_riftstone": ("cobbled_riftstone", "cobbled_riftstone", None, "Cobbled Riftstone"),
    "cobbled_rift_slate": ("cobbled_rift_slate", "cobbled_rift_slate", None, "Cobbled Rift Slate"),
    "polished_rift_slate": ("polished_rift_slate", "polished_rift_slate", None, "Polished Rift Slate"),
    "rift_slate_brick": ("rift_slate_bricks", "rift_slate_bricks", None, "Rift Slate Brick"),
    "banded_stone": ("banded_stone", "banded_stone", "banded_stone_top", "Banded Stone"),
    "crystal_sandstone": ("crystal_sandstone", "crystal_sandstone", "crystal_sandstone_top", "Crystal Sandstone"),
    "bone_plank": ("bone_planks", "bone_planks", None, "Bone Plank"),
    "cobbled_abyss_stone": ("cobbled_abyss_stone", "cobbled_abyss_stone", None, "Cobbled Abyss Stone"),
}
for _p, (_b, _t, _top, _en) in CUTS.items():
    NAMES[f"{_p}_slab"] = f"{_en} Slab"
    NAMES[f"{_p}_stairs"] = f"{_en} Stairs"
    NAMES[f"{_p}_wall"] = f"{_en} Wall"

CUBES = ["mossy_riftstone", "cobbled_riftstone", "rift_moss_block", "rift_ash", "ash_gravel", "cobbled_rift_slate",
         "polished_rift_slate", "rift_slate_bricks", "bone_planks", "crystal_sand", "pink_banded_stone",
         "white_banded_stone", "mauve_banded_stone", "geode_shell", "budding_magenta_crystal", "cobbled_abyss_stone"]
GLOW_CUBES = ["cyan_crystal_block", "magenta_crystal_block", "cracked_abyss_stone", "crimson_pulse_mushroom_block"]
PLANTS = ["golden_grass", "golden_reef_flower", "blue_reef_flower", "dead_rift_bush", "crystal_sprouts", "black_fern"]
GLOW_PLANTS = ["golden_lantern_flower", "ash_mushroom", "red_bulb"]
CARPETS = {"golden_moss_carpet": "golden_moss_block_top", "rift_moss_carpet": "rift_moss_block",
           "abyss_moss_carpet": "abyss_moss_carpet"}
HANGING = {"hanging_roots": False, "abyss_tendrils": True}  # bout lumineux ?
CLUSTERS = {"cyan_crystal_cluster": False, "magenta_crystal_cluster": True}
FACING = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180},
          "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}


def all_blocks():
    return list(NAMES)


# ------------------------------------------------------------------ textures
def textures():
    for src, dst in COPY.items():
        shutil.copy(SRC / f"{src}.png", TEX / f"{dst}.png")


# ------------------------------------------------------------------ elements de modele
def faces_all(tex, glow=False, cull=True, uv_for=None):
    out = {}
    for f in ("north", "south", "east", "west", "up", "down"):
        face = {"uv": [0, 0, 16, 16], "texture": tex(f) if callable(tex) else tex}
        if cull:
            face["cullface"] = f
        if glow:
            face["neoforge_data"] = dict(GLOW)
        out[f] = face
    return out


def glow_cube(name, side, glow, top=None, bottom=None, glow_top=None, glow_only_top=False, full_glow=False):
    """Bloc plein + calque lumineux gonfle de 0,01 (cutout), comme les minerais."""
    tex = {"side": b(side), "particle": b(side), "glow": b(glow)}
    if top:
        tex["top"] = b(top)
    if bottom:
        tex["bottom"] = b(bottom)
    pick = lambda f: "#top" if (f == "up" and top) else "#bottom" if (f == "down" and bottom) else \
        "#top" if (f == "down" and top) else "#side"
    els = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces_all(pick, glow=full_glow)}]
    gfaces = faces_all("#glow", glow=True, cull=True)
    if glow_only_top:
        gfaces = {"up": gfaces["up"]}
    els.append({"from": [-0.01, -0.01, -0.01], "to": [16.01, 16.01, 16.01], "faces": gfaces})
    model(name, {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tex,
                 "elements": els})


def cross_elements(tex, glow=False):
    face = {"uv": [0, 0, 16, 16], "texture": tex}
    if glow:
        face["neoforge_data"] = dict(GLOW)
    rot = {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}
    return [{"from": [0.8, 0, 8], "to": [15.2, 16, 8], "rotation": rot, "shade": False,
             "faces": {"north": dict(face), "south": dict(face)}},
            {"from": [8, 0, 0.8], "to": [8, 16, 15.2], "rotation": rot, "shade": False,
             "faces": {"west": dict(face), "east": dict(face)}}]


def cross(name, tex=None, glow_tex=None, all_glow=False):
    tex = tex or name
    textures_ = {"cross": b(tex), "particle": b(tex)}
    els = cross_elements("#cross", glow=all_glow)
    if glow_tex:
        textures_["glow"] = b(glow_tex)
        els += cross_elements("#glow", glow=True)  # meme geometrie, dessinee par-dessus (comme l'herbe vanilla)
    model(name, {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
                 "textures": textures_, "elements": els})


def flat_item(name, tex=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": b(tex or name)}})


def single(name, model_name=None):
    bs(name, {"variants": {"": {"model": b(model_name or name)}}})


def sheet(name, z):
    """Plan d'une face (lierre, lichen) cote nord, visible des deux cotes."""
    model(name, {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
                 "textures": {"particle": b(name), "sheet": b(name)},
                 "elements": [{"from": [0, 0, z], "to": [16, 16, z], "shade": False, "faces": {
                     "north": {"uv": [16, 0, 0, 16], "texture": "#sheet"},
                     "south": {"uv": [0, 0, 16, 16], "texture": "#sheet"}}}]})


# ------------------------------------------------------------------ modeles et blockstates
def models_and_states():
    for name in CUBES:
        model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": b(name)}})
        single(name); item(name)
    for name in GLOW_CUBES:
        glow_cube(name, name, name + "_glow")
        single(name); item(name)
    # sols a dessus : mousse doree sur terre de faille, mousses d'abime sur pierre d'abime
    model("golden_moss_block", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": b("golden_moss_block_top"), "side": b("golden_moss_block_side"), "bottom": b("rift_dirt"),
        "particle": b("golden_moss_block_side")}})
    model("abyss_moss", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": b("abyss_moss_top"), "side": b("abyss_moss_side"), "bottom": b("abyss_stone"),
        "particle": b("abyss_moss_side")}})
    glow_cube("veined_abyss_moss", "abyss_moss_side", "veined_abyss_moss_top_glow", top="veined_abyss_moss_top",
              bottom="abyss_stone", glow_only_top=True)
    for name in ("golden_moss_block", "abyss_moss", "veined_abyss_moss"):
        bs(name, {"variants": {"": [{"model": b(name), "y": y} for y in (0, 90, 180, 270)]}})
        item(name)
    # colonnes
    for name, top in (("rift_slate", "rift_slate_top"), ("bone_log", "bone_log_top")):
        model(name, {"parent": "minecraft:block/cube_column", "textures": {"end": b(top), "side": b(name)}})
        pillar_states(name)
    for name, top in (("crystal_sandstone", "crystal_sandstone_top"), ("banded_stone", "banded_stone_top")):
        model(name, {"parent": "minecraft:block/cube_column", "textures": {"end": b(top), "side": b(name)}})
        single(name); item(name)
    # plantes en croix
    for name in PLANTS:
        cross(name); single(name); flat_item(name)
    for name in GLOW_PLANTS:
        cross(name, glow_tex=name + "_glow"); single(name); flat_item(name)
    # tapis
    for name, tex in CARPETS.items():
        model(name, {"parent": "minecraft:block/carpet", "textures": {"wool": b(tex), "particle": b(tex)}})
        single(name); item(name)
    # couche de cendre : 1 a 8 couches, la 8e est un bloc plein
    for n in range(1, 8):
        h = 2 * n
        model(f"rift_ash_layer_height{h}", {"parent": "minecraft:block/block", "textures": {
            "particle": b("rift_ash"), "texture": b("rift_ash")}, "elements": [{"from": [0, 0, 0], "to": [16, h, 16],
            "faces": {"down": {"uv": [0, 0, 16, 16], "texture": "#texture", "cullface": "down"},
                      "up": {"uv": [0, 0, 16, 16], "texture": "#texture"},
                      **{f: {"uv": [0, 16 - h, 16, 16], "texture": "#texture", "cullface": f}
                         for f in ("north", "south", "east", "west")}}}]})
    bs("rift_ash_layer", {"variants": {f"layers={n}": {"model": b(f"rift_ash_layer_height{2 * n}" if n < 8 else "rift_ash")}
                                       for n in range(1, 9)}})
    item("rift_ash_layer", b("rift_ash_layer_height2"))
    # plantes pendantes : bout (objet) et corps
    for head, glow in HANGING.items():
        cross(head, glow_tex=head + "_glow" if glow else None)
        cross(head + "_plant")
        single(head); single(head + "_plant"); flat_item(head)
    # grappes, tournees vers la face sur laquelle elles sont posees
    for name, glow in CLUSTERS.items():
        cross(name, all_glow=glow)
        bs(name, {"variants": {f"facing={f},waterlogged={w}": {"model": b(name), **rot}
                               for f, rot in FACING.items() for w in ("false", "true")}})
        flat_item(name)
    # lierre (comme la liane) et lichen pale (comme le lichen lumineux)
    sheet("rift_ivy", 0.8)
    bs("rift_ivy", {"multipart": [
        {"when": {"north": "true"}, "apply": {"model": b("rift_ivy")}},
        {"when": {"east": "true"}, "apply": {"model": b("rift_ivy"), "y": 90, "uvlock": True}},
        {"when": {"south": "true"}, "apply": {"model": b("rift_ivy"), "y": 180, "uvlock": True}},
        {"when": {"west": "true"}, "apply": {"model": b("rift_ivy"), "y": 270, "uvlock": True}},
        {"when": {"up": "true"}, "apply": {"model": b("rift_ivy"), "x": 270, "uvlock": True}}]})
    flat_item("rift_ivy")
    sheet("pale_lichen", 0.1)
    bs("pale_lichen", {"multipart": [
        {"when": {"north": "true"}, "apply": {"model": b("pale_lichen")}},
        {"when": {"east": "true"}, "apply": {"model": b("pale_lichen"), "y": 90, "uvlock": True}},
        {"when": {"south": "true"}, "apply": {"model": b("pale_lichen"), "y": 180, "uvlock": True}},
        {"when": {"west": "true"}, "apply": {"model": b("pale_lichen"), "y": 270, "uvlock": True}},
        {"when": {"up": "true"}, "apply": {"model": b("pale_lichen"), "x": 270, "uvlock": True}},
        {"when": {"down": "true"}, "apply": {"model": b("pale_lichen"), "x": 90, "uvlock": True}}]})
    flat_item("pale_lichen")
    # dalles, escaliers, murets
    for pre, (_base, tex, top, _en) in CUTS.items():
        slab_block(f"{pre}_slab", _base, tex, top=top)
        stairs_block(f"{pre}_stairs", tex, top=top)
        wall_block(f"{pre}_wall", tex)


# ------------------------------------------------------------------ butin
def it(name, conditions=None, functions=None):
    e = {"type": "minecraft:item", "name": name if ":" in name else f"{NS}:{name}"}
    if conditions:
        e["conditions"] = conditions
    if functions:
        e["functions"] = functions
    return e


SURVIVES = [{"condition": "minecraft:survives_explosion"}]
SHEARS = {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}
SHEARS_OR_SILK = {"condition": "minecraft:any_of", "terms": [SHEARS, SILK]}


def self_drop(name, drop=None):
    table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [it(drop or name)], "conditions": SURVIVES}])


def silk_else(name, other):
    table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
        it(name, [SILK]), it(other, SURVIVES)]}]}])


def loot():
    slabs = {f"{p}_slab" for p in CUTS}
    shears_only = ["golden_grass", "dead_rift_bush", "crystal_sprouts", "black_fern", "rift_ivy", "pale_lichen"]
    special = {"golden_moss_block", "abyss_moss", "veined_abyss_moss", "rift_slate", "rift_ash_layer",
               "budding_magenta_crystal", "hanging_roots_plant", "abyss_tendrils_plant"} | set(CLUSTERS) | slabs \
        | set(shears_only)
    for name in all_blocks():
        if name not in special:
            self_drop(name)
    silk_else("golden_moss_block", "rift_dirt")
    silk_else("abyss_moss", "abyss_stone")
    silk_else("veined_abyss_moss", "abyss_stone")
    silk_else("rift_slate", "cobbled_rift_slate")  # comme l'ardoise des abimes
    for name in shears_only:
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [it(name, [SHEARS_OR_SILK])]}])
    self_drop("hanging_roots_plant", "hanging_roots")
    self_drop("abyss_tendrils_plant", "abyss_tendrils")
    table("budding_magenta_crystal", [])  # comme l'amethyste bourgeonnante
    for name in slabs:
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [it(name, functions=[
            {"function": "minecraft:set_count", "add": False, "count": 2.0, "conditions": [
                {"condition": "minecraft:block_state_property", "block": f"{NS}:{name}",
                 "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}])]}])
    # couche de cendre : autant d'objets que de couches
    table("rift_ash_layer", [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
        it("rift_ash_layer", [{"condition": "minecraft:block_state_property", "block": f"{NS}:rift_ash_layer",
                               "properties": {"layers": str(n)}}],
           [{"function": "minecraft:set_count", "add": False, "count": float(n)}]) for n in range(1, 9)]}],
        "conditions": SURVIVES}])
    # grappes : elles-memes au toucher de soie, sinon des eclats de cristal (2 a 4 a la pioche)
    for name in CLUSTERS:
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
            it(name, [SILK]),
            it("crystal_shard", [{"condition": "minecraft:match_tool",
                                  "predicate": {"items": "#minecraft:cluster_max_harvestables"}}],
               [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2, "max": 4},
                 "add": False},
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                 "formula": "minecraft:ore_drops"}]),
            it("crystal_shard", functions=[{"function": "minecraft:set_count", "count": 1, "add": False},
                                           {"function": "minecraft:explosion_decay"}]),
        ]}]}])


# ------------------------------------------------------------------ tags
def tags():
    blocks = all_blocks()
    write(DATA / "tags/block/biome_blocks.json", {"replace": False, "values": ids(blocks)})
    mc = RES / "data/minecraft/tags"
    cuts = [n for n in blocks if n.endswith(("_slab", "_stairs", "_wall")) and n.rsplit("_", 1)[0] in CUTS]
    shovel = ["golden_moss_block", "rift_ash", "rift_ash_layer", "ash_gravel", "crystal_sand"]
    hoe = ["rift_moss_block", "golden_moss_carpet", "rift_moss_carpet", "abyss_moss_carpet",
           "crimson_pulse_mushroom_block", "golden_moss_block"]
    axe = ["rift_ivy"]
    pickaxe = ["mossy_riftstone", "cobbled_riftstone", "rift_slate", "cobbled_rift_slate", "polished_rift_slate",
               "rift_slate_bricks", "bone_log", "bone_planks", "crystal_sandstone", "banded_stone",
               "pink_banded_stone", "white_banded_stone", "mauve_banded_stone", "cyan_crystal_block",
               "magenta_crystal_block", "geode_shell", "budding_magenta_crystal", "abyss_moss", "veined_abyss_moss",
               "cobbled_abyss_stone", "cracked_abyss_stone"] + list(CLUSTERS) + cuts
    merge_tag(mc / "block/mineable/pickaxe.json", ids(pickaxe))
    merge_tag(mc / "block/mineable/shovel.json", ids(shovel))
    merge_tag(mc / "block/mineable/hoe.json", ids(hoe))
    merge_tag(mc / "block/mineable/axe.json", ids(axe))
    merge_tag(mc / "block/climbable.json", ids(["rift_ivy"]))
    for kind, tag in (("slab", "slabs"), ("stairs", "stairs"), ("wall", "walls")):
        group = [f"{p}_{kind}" for p in CUTS]
        for reg in ("block", "item"):
            merge_tag(mc / f"{reg}/{tag}.json", ids(group))
    flowers = ["golden_reef_flower", "blue_reef_flower", "golden_lantern_flower"]
    for reg in ("block", "item"):
        merge_tag(mc / f"{reg}/small_flowers.json", ids(flowers))
    # sols : les mousses comptent comme sol de The Rift (pousses, herbes) ; sol des plantes des biomes
    soils = ["golden_moss_block", "rift_moss_block", "abyss_moss", "veined_abyss_moss"]
    merge_tag(DATA / "tags/block/rift_soil.json", ids(soils))
    merge_tag(DATA / "tags/item/rift_soil.json", ids(soils))
    merge_tag(DATA / "tags/block/biome_soil.json", [f"#{NS}:rift_soil"] + ids(
        ["rift_ash", "ash_gravel", "crystal_sand", "crystal_sandstone", "banded_stone", "pink_banded_stone",
         "white_banded_stone", "mauve_banded_stone", "geode_shell", "abyss_stone", "cobbled_abyss_stone",
         "cracked_abyss_stone", "mossy_riftstone", "riftstone", "rift_slate"]))
    # un arbre pousse a travers une couche de cendre
    merge_tag(RES / "data/minecraft/tags/block/replaceable_by_trees.json", ids(["rift_ash_layer"]))


# ------------------------------------------------------------------ recettes
def shaped(name, result, count, pattern, key):
    write(DATA / f"recipe/crafting/biome/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern,
        "key": {k: I(v) for k, v in key.items()}, "result": {"id": f"{NS}:{result}", "count": count}})


def shapeless(name, result, count, ingredients):
    write(DATA / f"recipe/crafting/biome/{name}.json", {
        "type": "minecraft:crafting_shapeless", "category": "building", "ingredients": [I(x) for x in ingredients],
        "result": {"id": f"{NS}:{result}", "count": count}})


def cut(src, result, count=1):
    write(DATA / f"recipe/stonecutting/{result}_from_{src}.json", {
        "type": "minecraft:stonecutting", "ingredient": I(src), "result": {"id": f"{NS}:{result}", "count": count}})


def smelt(src, result):
    write(DATA / f"recipe/smelting/{result}_from_{src}.json", {
        "type": "minecraft:smelting", "category": "blocks", "ingredient": I(src),
        "result": {"id": f"{NS}:{result}"}, "experience": 0.1, "cookingtime": 200})


def recipes():
    for pre, (base, *_rest) in CUTS.items():
        slab, stairs, wall = f"{pre}_slab", f"{pre}_stairs", f"{pre}_wall"
        shaped(slab, slab, 6, ["XXX"], {"X": base})
        shaped(stairs, stairs, 4, ["X  ", "XX ", "XXX"], {"X": base})
        shaped(wall, wall, 6, ["XXX", "XXX"], {"X": base})
        cut(base, slab, 2); cut(base, stairs); cut(base, wall)
    # pierres : galets cuits, polissage, briques (comme l'ardoise des abimes)
    smelt("cobbled_riftstone", "riftstone")
    smelt("cobbled_rift_slate", "rift_slate")
    smelt("cobbled_abyss_stone", "abyss_stone")
    shaped("polished_rift_slate", "polished_rift_slate", 4, ["XX", "XX"], {"X": "cobbled_rift_slate"})
    shaped("rift_slate_bricks", "rift_slate_bricks", 4, ["XX", "XX"], {"X": "polished_rift_slate"})
    cut("cobbled_rift_slate", "polished_rift_slate"); cut("cobbled_rift_slate", "rift_slate_bricks")
    cut("polished_rift_slate", "rift_slate_bricks")
    for pre in ("polished_rift_slate", "rift_slate_brick"):
        for kind, n in (("slab", 2), ("stairs", 1), ("wall", 1)):
            cut("cobbled_rift_slate", f"{pre}_{kind}", n)
    shaped("crystal_sandstone", "crystal_sandstone", 1, ["XX", "XX"], {"X": "crystal_sand"})
    shapeless("bone_planks", "bone_planks", 4, ["bone_log"])
    shapeless("rift_moss_block", "rift_moss_block", 1, ["rift_dirt", "rift_ivy", "rift_ivy"])
    shapeless("mossy_riftstone", "mossy_riftstone", 1, ["riftstone", "rift_moss_block"])
    for carpet, base in (("golden_moss_carpet", "golden_moss_block"), ("rift_moss_carpet", "rift_moss_block"),
                         ("abyss_moss_carpet", "abyss_moss")):
        shaped(carpet, carpet, 3, ["XX"], {"X": base})
    shaped("rift_ash_layer", "rift_ash_layer", 6, ["XXX"], {"X": "rift_ash"})
    shaped("rift_ash", "rift_ash", 1, ["XX", "XX"], {"X": "rift_ash_layer"})


# ------------------------------------------------------------------ langues (anglais partout, demande de Luc)
def lang():
    for file in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({f"block.{NS}.{k}": v for k, v in NAMES.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    textures(); models_and_states(); loot(); tags(); recipes(); lang()
    print(len(all_blocks()), "blocs,", len(NAMES), "noms")
