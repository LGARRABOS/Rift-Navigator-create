"""Resources of the blocks specific to the abyss dungeon (AbyssDungeonContent): textures, models, blockstates, loot, tags, names. The stone
range comes from make_dungeons.py. Drawings: blockbench/dungeons/abime.py. Run from the root: python tools/make_abyss_dungeon.py"""
import json
import shutil
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, b, bs, ids, item, merge_tag, model, table, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/dungeons/textures_abime"
# identifier -> (source textures, displayed name; in English in all languages, like the other blocks)
CUBES = {
    "abyss_eyelid": (("paupiere_0", "paupiere_1"), "Abyss Eyelid"),
    "abyss_eyelid_rim": (("paupiere_bord",), "Abyss Eyelid Rim"),
    "abyss_eye_white": (("oeil_blanc",), "Abyss Eye White"),
    "abyss_eye_iris": (("oeil_iris",), "Abyss Eye Iris"),
    "abyss_eye_iris_light": (("oeil_iris_clair",), "Bright Abyss Eye Iris"),
    "abyss_eye_pupil": (("oeil_pupille",), "Abyss Eye Pupil"),
    "black_crust": (("croute_0", "croute_1"), "Black Crust"),
    "gaze_walkway": (("passerelle",), "Gaze Walkway"),
    "vat_glass": (("verre_cuve",), "Vat Glass"),
    "vat_liquid": (("liquide_cuve",), "Vat Liquid"),
    "rift_binding": (("attache",), "Rift Binding"),
    "rift_edge": (("faille_bord",), "Rift Edge"),
    "rift_depth": (("faille",), "Rift Depth"),
    "swallowed_reef_bricks": (("recif_ronge",), "Swallowed Reef Bricks"),
    "swallowed_forest_bricks": (("foret_rongee",), "Swallowed Forest Bricks"),
    "swallowed_crystal_bricks": (("cristal_ronge",), "Swallowed Crystal Bricks"),
}
COLUMNS = {"abyss_pillar_base": ("socle", "Abyss Pillar Base"), "abyss_pillar_capital": ("chapiteau", "Abyss Pillar Capital")}
SOFT = {"abyss_eyelid", "abyss_eyelid_rim", "abyss_eye_white", "abyss_eye_iris", "abyss_eye_iris_light", "abyss_eye_pupil", "abyss_nerve", "specimen_socket", "vat_liquid"}


def main():
    names = {}
    for name, (sources, label) in CUBES.items():
        names[name] = label
        out = []
        for i, src in enumerate(sources):
            m = name + (f"_{i}" if i else "")
            shutil.copy(SRC / f"{src}.png", TEX / f"{m}.png")
            obj = {"parent": "minecraft:block/cube_all", "textures": {"all": b(m)}}
            if name in ("gaze_walkway", "vat_glass", "vat_liquid"):
                obj["render_type"] = "minecraft:translucent"
            model(m, obj)
            out.append({"model": b(m)})
        bs(name, {"variants": {"": out if len(out) > 1 else out[0]}})
        item(name)
    (TEX / "rift_depth.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 6, "interpolate": True}}, indent=2) + "\n", newline="\n")
    for name, (src, label) in COLUMNS.items():
        names[name] = label
        shutil.copy(SRC / f"{src}.png", TEX / f"{name}.png")
        model(name, {"parent": "minecraft:block/cube_column", "textures": {"end": b("smooth_abyss_dungeon_stone"), "side": b(name)}})
        bs(name, {"variants": {"": {"model": b(name)}}})
        item(name)
    names["abyss_nerve"] = "Abyss Nerve"
    shutil.copy(SRC / "nerf.png", TEX / "abyss_nerve.png")
    shutil.copy(SRC / "nerf_dessus.png", TEX / "abyss_nerve_top.png")
    model("abyss_nerve", {"parent": "minecraft:block/cube_column", "textures": {"end": b("abyss_nerve_top"), "side": b("abyss_nerve")}})
    bs("abyss_nerve", {"variants": {"axis=y": {"model": b("abyss_nerve")}, "axis=x": {"model": b("abyss_nerve"), "x": 90, "y": 90},
                                    "axis=z": {"model": b("abyss_nerve"), "x": 90}}})
    item("abyss_nerve")
    names["specimen_socket"] = "Specimen Socket"
    bs("specimen_socket", {"variants": {"": {"model": b("abyss_nerve")}}})
    (ASSETS / "models/item/specimen_socket.json").write_text(json.dumps({"parent": b("abyss_nerve")}, indent=2) + "\n", newline="\n")
    # skins of the unfinished creatures: the blocks themselves, repeated
    skins = ASSETS / "textures/entity/specimen"
    skins.mkdir(parents=True, exist_ok=True)
    for skin, source in (("nerve", "abyss_nerve"), ("bone", "bone_planks"), ("flesh", "abyss_eyelid_rim")):
        tile = Image.open(TEX / f"{source}.png").convert("RGBA").crop((0, 0, 16, 16))
        sheet = Image.new("RGBA", (128, 128))
        for i in range(64):
            sheet.paste(tile, (i % 8 * 16, i // 8 * 16))
        sheet.save(skins / f"{skin}.png")
    names["abyss_bars"] = "Abyss Bars"
    shutil.copy(SRC / "barreaux.png", TEX / "abyss_bars.png")
    parts = [{"apply": {"model": b("abyss_bars_post")}}]
    for side, suffix, turn in (("north", "side", 0), ("east", "side", 90), ("south", "side_alt", 0), ("west", "side_alt", 90)):
        parts.append({"when": {side: "true"}, "apply": {"model": b(f"abyss_bars_{suffix}")} | ({"y": turn} if turn else {})})
    for part in ("post", "side", "side_alt"):
        model(f"abyss_bars_{part}", {"parent": f"minecraft:block/template_glass_pane_{part}", "render_type": "minecraft:cutout_mipped",
                                     "textures": {"pane": b("abyss_bars"), "edge": b("black_crust"), "particle": b("abyss_bars")}})
    bs("abyss_bars", {"multipart": parts})
    path = ASSETS / "models/item/abyss_bars.json"
    path.write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": b("abyss_bars")}}, indent=2) + "\n", newline="\n")
    for name in names:
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                      "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    # placeholder loot, the same everywhere: the real one will come with the trials
    def stack(name, low, high, weight):
        return {"type": "minecraft:item", "name": f"{NS}:{name}", "weight": weight,
                "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]}
    for room in ("secret_rifts", "secret_gaze", "secret_beam", "secret_paths", "secret_reef", "secret_forest", "secret_crystal", "final"):
        path = RES / f"data/{NS}/loot_table/chests/abyss_dungeon/{room}.json"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps({"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
            stack("abyss_dust", 2, 5, 6), stack("rift_crystal", 1, 3, 4), stack("rift_dust", 2, 6, 4), stack("raw_rift", 1, 3, 2)]}]}, indent=2) + "\n",
            encoding="utf-8", newline="\n")
    mc = RES / "data/minecraft/tags/block/mineable"
    merge_tag(mc / "pickaxe.json", ids([n for n in names if n not in SOFT]))
    merge_tag(mc / "hoe.json", ids([n for n in names if n in SOFT]))
    for file in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({f"block.{NS}.{n}": label for n, label in names.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    print(len(names), "blocs")


if __name__ == "__main__":
    main()
