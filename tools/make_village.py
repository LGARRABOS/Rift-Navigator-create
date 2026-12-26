# Ressources de la toile de dirigeable (VillageContent) : textures de blockbench/village, modeles, blockstates a variantes,
# objets, butin, tags, recettes, noms. Le village lui-meme est pose par tools/make_island.js (tools/village).
# Lancer depuis la racine : python -I tools/make_village.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, bs, ids, item, table, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/village/textures"
# bloc -> poids de chaque variante (sans rotation : la couture verticale doit se suivre), nom
BLOCKS = {"airship_canvas": ((1, 1), "Airship Canvas"), "worn_airship_canvas": ((6, 6, 1, 1), "Worn Airship Canvas")}

if __name__ == "__main__":
    for name, (weights, shown) in BLOCKS.items():
        for i in range(len(weights)):
            shutil.copyfile(SRC / f"{name}_{i}.png", ASSETS / f"textures/block/{name}_{i}.png")
            write(ASSETS / f"models/block/{name}_{i}.json",
                  {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{name}_{i}"}})
        bs(name, {"variants": {"": [{"model": f"{NS}:block/{name}_{i}", "weight": w} for i, w in enumerate(weights)]}})
        item(name, f"{NS}:block/{name}_0")
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                      "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    write(DATA / "tags/block/airship_canvas.json", {"replace": False, "values": ids(BLOCKS)})
    for lang in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{lang}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({f"block.{NS}.{name}": shown for name, (_, shown) in BLOCKS.items()})
        write(path, obj)
    print(len(BLOCKS), "blocs")
