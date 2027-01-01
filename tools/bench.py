# Recipes of the specialised benches (type therift:bench), which replace the crafting table for the items of the mod (asked by the team, 1 January 2027).
# The generators keep writing their recipes as patterns; here a pattern becomes a list of materials. Used by every make_*.py that has recipes.
# A new item = its recipe through `bench(...)`, and its tab: TABS below, or the `tab` argument.
# What a stonecutter already makes (slabs, stairs, walls, cut stones) has no bench recipe.
import json
from collections import Counter
from pathlib import Path

NS = "therift"
OUT = Path(__file__).resolve().parent.parent / f"src/main/resources/data/{NS}/recipe/bench"
CASTAWAY, FORGE, NAVIGATION, MECHANIC = "castaway", "forge", "navigation", "mechanic"
# tabs of each bench, in the order of the screen: same names in dimension/bench/Bench.java
TABS = {CASTAWAY: ("wood", "blocks", "canvas", "furniture", "supplies"), FORGE: ("materials", "tools", "armor"), NAVIGATION: ("travel", "ship"), MECHANIC: ("machines", "parts")}


def material(x):
    return {"tag": x[1:]} if x.startswith("#") else {"item": x if ":" in x else f"{NS}:{x}"}


def bench(where, tab, name, result, count, materials, blueprint=None, level=1):
    """`materials`: {item or #tag: number}, in the order shown on the screen. `blueprint`: machine whose blueprint is needed, never used up. `level`: level the bench must have."""
    if tab not in TABS[where]:
        raise SystemExit(f"{name}: unknown tab {tab}")
    path = OUT / where / f"{name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps({
        "type": f"{NS}:bench", "bench": where, "tab": tab,
        "ingredients": [{**material(k), "count": n} for k, n in materials.items()],
        **({"blueprint": f"{NS}:{blueprint}"} if blueprint else {}),
        **({"level": level} if level > 1 else {}),
        "result": result if isinstance(result, dict) else {"id": f"{NS}:{result}", "count": count}}, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def pattern(rows, key=None):
    """Materials of a crafting pattern; without a key, `rows` is already a list of materials."""
    if key is None:
        return dict(Counter(rows))
    cells = Counter("".join(rows).replace(" ", ""))
    out = Counter()
    for k, n in cells.items():
        out[key[k]] += n
    return dict(out)


CANVAS = ("canvas", "rigging", "laundry", "pennants", "rope_")
BLOCKS = ("riftstone", "brass_grate", "brass_hull", "brass_crystal", "engraved_brass", "crystal_block", "rift_glass", "rift_lamp", "rift_lantern", "engine_pipe",
          "telescope", "sandstone", "bone_plank")


def deco_tab(name):
    """Tab of a decorative block, from its name."""
    if name in ("rope_ladder", "canvas_curtain") or any(w in name for w in CANVAS):
        return "canvas"
    if any(w in name for w in BLOCKS):
        return "blocks"
    return "furniture"
