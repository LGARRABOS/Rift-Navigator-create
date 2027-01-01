"""Resources of the crystal dungeon (CrystalDungeonContent and the crystal family of DungeonContent): textures, models, states, loot, tags, names.
Textures: blockbench/dungeons/cristaux.py. Slabs, stairs and walls: make_dungeons.py.
Run from the root: python tools/make_crystal_dungeon.py (after make_dungeons.py)."""
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, b, bs, ids, item, merge_tag, model, table  # noqa: E402
from make_dungeons import framed  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
COLORS = ("cyan", "magenta", "amber")
NAMES = {"crystal_pillar_base": "Crystal Pillar Base", "crystal_pillar_capital": "Crystal Pillar Capital", "crystal_panel": "Crystal Facet Tiles",
         "crystal_medallion": "Crystal Medallion", "crystal_ceiling": "Crystal Coffered Ceiling", "crystal_silver": "Rose Silver", "crystal_silver_trim": "Rose Silver Trim",
         "queen_mirror": "Queen's Mirror", "crystal_glass": "Crystal Glass", "crystal_floor_glass": "Queen's Floor Glass",
         "amber_crystal_block": "Amber Crystal Block", "dull_crystal_block": "Dull Crystal Block", "white_crystal_block": "White Crystal Block",
         **{f"{c}_crystal_glass": f"{c.capitalize()} Crystal Glass" for c in COLORS}, **{f"{c}_light_bridge": f"{c.capitalize()} Light Bridge" for c in COLORS},
         **{f"{c}_light_veil": f"{c.capitalize()} Light Veil" for c in COLORS[:2]}}
GLASS = [n for n in NAMES if n.endswith("glass")]


def picked(name, weights, make, **rotation):
    out = []
    for i, w in enumerate(weights):
        m = name + (f"_{i}" if i else "")
        make(m)
        out.append({"model": b(m), "weight": w, **rotation})
    return out if len(out) > 1 else {k: v for k, v in out[0].items() if k != "weight"}


def blocks():
    for path in (ROOT / "blockbench/dungeons/textures_cristaux").glob("*.png"):
        shutil.copy(path, TEX / path.name)

    def full(m):
        model(m, {"parent": "minecraft:block/cube_all", "textures": {"all": b(m)}})

    def clear(m):
        model(m, {"parent": "minecraft:block/cube_all", "textures": {"all": b(m)}, "render_type": "minecraft:translucent"})

    def column(end, down=None):
        return lambda m: model(m, {"parent": "minecraft:block/cube_bottom_top", "textures": {"side": b(m), "top": b(end), "bottom": b(down or end)}})

    d = "crystal_dungeon"
    plain = {f"{d}_bricks": (6, 2, 2), f"cracked_{d}_bricks": (1, 1), f"inlaid_{d}_bricks": (1, 1), f"{d}_tiles": (5, 1, 2), f"{d}_paving": (8, 1, 2), "smooth_crystal_dungeon_stone": (4, 1),
             f"chiseled_{d}_bricks": (1,), "crystal_panel": (4, 1), "crystal_medallion": (1,), "crystal_ceiling": (1, 2), "crystal_silver": (3, 1), "queen_mirror": (2, 1),
             **{f"{c}_crystal_block": (1, 1, 1, 1) for c in ("amber", "dull", "white")}}
    for name, w in plain.items():
        bs(name, {"variants": {"": picked(name, w, full)}})
    for name in GLASS:
        bs(name, {"variants": {"": picked(name, (1, 4) if name in ("crystal_glass", "crystal_floor_glass") else (1,), clear)}})
    for name, end in (("crystal_pillar_base", "crystal_pillar_top"), ("crystal_pillar_capital", "smooth_crystal_dungeon_stone")):
        bs(name, {"variants": {"": picked(name, (1,), column(end))}})
    framed(f"{d}_lamp")
    bs(f"{d}_lamp", {"variants": {"": {"model": b(f"{d}_lamp")}}})
    for name, w, end in ((f"{d}_pillar", (5, 1), "crystal_pillar_top"), ("crystal_silver_trim", (1, 1), "crystal_silver_trim_top")):
        def make(m, name=name, end=end):
            side = m.replace("trim", "trim_vertical") if name == "crystal_silver_trim" else m
            model(m, {"parent": "minecraft:block/cube_column", "textures": {"end": b(end), "side": b(side)}})
        bs(name, {"variants": {"axis=y": picked(name, w, make), "axis=x": picked(name, w, make, x=90, y=90), "axis=z": picked(name, w, make, x=90)}})
    for name in (*plain, *GLASS, "crystal_pillar_base", "crystal_pillar_capital", f"{d}_lamp", f"{d}_pillar", "crystal_silver_trim"):
        item(name)
    # bridge of light: a 3-pixel slab at the top of the block; veil: a curtain without thickness in the middle of the
    # block
    for c in COLORS:
        t = {"texture": "#all"}
        name = f"{c}_light_bridge"
        model(name, {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {"all": b(name), "particle": b(name)}, "elements": [
            {"from": [0, 13, 0], "to": [16, 16, 16], "shade": False, "faces": {
                "up": {**t, "cullface": "up"}, "down": t, **{f: {**t, "uv": [0, 0, 16, 3], "cullface": f} for f in ("north", "south", "east", "west")}}}]})
        bs(name, {"variants": {"": {"model": b(name)}}})
        item(name)
    for c in COLORS[:2]:
        name = f"{c}_light_veil"
        model(name, {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {"all": b(name), "particle": b(name)}, "elements": [
            {"from": [0, 0, 7.5], "to": [16, 16, 8.5], "shade": False, "faces": {f: {"texture": "#all", "uv": [0, 0, 16, 16]} for f in ("north", "south")}}]})
        bs(name, {"variants": {"axis=x": {"model": b(name)}, "axis=z": {"model": b(name), "y": 90}}})
        item(name)


def data():
    merge_tag(DATA / "tags/block/dungeon.json", ids(list(NAMES)))
    for name in NAMES:
        if name.endswith(("_bridge", "_veil")):
            table(name, [])
            continue
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    for file in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({f"block.{NS}.{k}": v for k, v in NAMES.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    blocks()
    data()
    print(len(NAMES), "blocs du donjon des cristaux")
