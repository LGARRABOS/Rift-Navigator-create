# Ressources des blocs de l'atelier oublie (WorkshopContent) : copie des textures, modeles et blockstates de
# blockbench/dungeons/textures_atelier (faits par atelier.py), modeles d'objet, butin, tags, noms.
# Lancer depuis la racine : python -I tools/make_workshop.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, bs, ids, item, merge_tag, table, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/dungeons/textures_atelier"
# bloc -> modele montre dans l'inventaire, nom
BLOCKS = {
    "forest_coil_base": ("forest_coil_base", "Forest Coil Base"),
    "forest_coil_switch": ("forest_coil_switch_off", "Forest Coil Switch"),
    "forest_coil_collar": ("forest_coil_collar_off", "Forest Coil Collar"),
    "forest_coil_winding": ("forest_coil_winding_off", "Forest Coil Winding"),
    "forest_coil_crown": ("forest_coil_crown_off", "Forest Coil Crown"),
    "forest_lever_desk": ("forest_lever_desk", "Forest Lever Desk"),
    "forest_reactivation_lever": ("forest_reactivation_lever_0", "Forest Reactivation Lever"),
    "forest_workshop_plate": ("forest_workshop_plate_0", "Forest Workshop Plate"),
    "forest_workshop_conduit": ("forest_workshop_conduit_off", "Forest Workshop Conduit"),
    "forest_workshop_grate": ("forest_workshop_grate", "Forest Workshop Grate"),
    "forest_scrap_antenna": ("forest_scrap_antenna", "Forest Scrap Antenna"),
}

if __name__ == "__main__":
    for kind, out in (("textures", "textures/block/atelier"), ("models", "models/block/atelier")):
        shutil.rmtree(ASSETS / out, ignore_errors=True)
        shutil.copytree(SRC / kind, ASSETS / out)
    for name, (shown, _) in BLOCKS.items():
        bs(name, json.loads((SRC / f"blockstates/{name}.json").read_text(encoding="utf-8")))
        item(name, f"{NS}:block/atelier/{shown}")
        table(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                      "conditions": [{"condition": "minecraft:survives_explosion"}]}])
    write(DATA / "tags/block/workshop.json", {"replace": False, "values": ids(BLOCKS)})
    merge_tag(RES / "data/minecraft/tags/block/mineable/pickaxe.json", [f"#{NS}:workshop"])
    for lang in ("fr_fr", "en_us"):
        path = ASSETS / f"lang/{lang}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update({f"block.{NS}.{name}": shown for name, (_, shown) in BLOCKS.items()})
        write(path, obj)
    print(len(BLOCKS), "blocs")
