# Blocs de service des quartiers du village (dimension/content/QuarterContent) : modeles lus dans blockbench/quarters/*.bbmodel, butin, tags, textes.
# Lancer depuis la racine : python tools/make_quarters.py
import base64
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_invasion import element  # noqa: E402
from make_terrain import ASSETS, DATA, NS, RES, bs, ids, merge_tag, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / "blockbench/quarters"
BLOCKS = {"salvage_crates": ("Caisses échouées", "Washed-up Crates"), "watch_bell": ("Cloche du guet", "Watch Bell"),
          "craftsmen_bench": ("Établi des artisans", "Craftsmen's Bench"), "barter_counter": ("Comptoir de troc", "Barter Counter"),
          "observatory_eyepiece": ("Lunette de l'observatoire", "Observatory Eyepiece"), "healing_crystal": ("Cristal du bassin", "Basin Crystal"),
          "common_pot": ("Marmite commune", "Common Pot"), "timber_stack": ("Pile de bois", "Timber Stack"), "warehouse_ledger": ("Registre de l'entrepôt", "Warehouse Ledger")}
TURN = {"north": 0, "east": 90, "south": 180, "west": 270}
# plaques et alertes, police therift:title : apostrophe droite, ni virgule, ni pourcentage, ni accents circonflexes sur i, u, a
QUARTERS = {"port": ("Le port", "The harbor"), "watch": ("Le guet", "The watch"), "artisans": ("Les artisans", "The craftsmen"),
            "market": ("Le marché", "The market"), "gardens": ("Les jardins", "The gardens"), "observatory": ("L'observatoire", "The observatory"),
            "chapel": ("La chapelle", "The chapel"), "quarry": ("La carrière", "The quarry"), "inn": ("L'auberge", "The inn"), "lumber": ("Le site de coupe", "The lumber camp"), "warehouse": ("L'entrepôt", "The warehouse")}
# une ligne sous le nom du quartier, et au-dessus de ce qui rend service
ABOUT = {"port": ("Des caisses à fouiller à chaque marée", "Crates to search with every tide"), "watch": ("Prévient des attaques", "Warns of attacks"),
         "artisans": ("Réparent un objet usé", "Repair a worn item"), "market": ("Échange tes trouvailles", "Trade your finds"),
         "gardens": ("Les cultures poussent plus vite", "Crops grow faster"), "observatory": ("Annonce tempêtes et ruines", "Foretells storms and ruins"),
         "chapel": ("Son bassin soigne", "Its basin heals"), "quarry": ("Ses filons repoussent", "Its veins grow back"),
         "inn": ("Un repas qui renforce", "A strengthening meal"), "lumber": ("Du bois coupé à prendre", "Cut timber to take"), "warehouse": ("Toute la réserve de la ville", "Everything the town stores")}
STATES = {"alert": ("attaque proche", "attack incoming"), "attacked": ("attaqué", "under attack"), "capturing": ("capture en cours", "being captured"),
          "taken": ("abats le chef", "slay the leader"), "exposed": ("détruis la greffe", "destroy the graft"), "distance": ("%s m", "%s m"),
          "ready": ("Prêt", "Ready"), "always": ("Actif", "Active"), "wait": ("Dans %s min", "In %s min"), "empty": ("À remplir", "To be filled"),
          "off": ("Arrêté : quartier pris", "Stopped: district taken")}
WINDS = {"n": ("au nord", "north"), "ne": ("au nord-est", "northeast"), "e": ("à l'est", "east"), "se": ("au sud-est", "southeast"),
         "s": ("au sud", "south"), "sw": ("au sud-ouest", "southwest"), "w": ("à l'ouest", "west"), "nw": ("au nord-ouest", "northwest")}
MESSAGES = {"quarter_taken": ("Quartier pris : %s", "District taken: %s"),
            "crates_empty": ("D'autres caisses s'échoueront dans %s min", "More crates will wash up in %s min"),
            "bench_empty": ("Pose ici un objet usé", "Leave a worn item here"),
            "bench_working": ("%1$s : encore %2$s min", "%1$s: %2$s min left"),
            "sky_calm": ("Aucune tempête en vue", "No storm in sight"),
            "sky_storm": ("La tempête est sur nous", "The storm is upon us"),
            "sky_forecast": ("Tempête dans %s min", "Storm in %s min"),
            "sky_ruin": ("Une ruine %1$s : %2$s blocs", "A ruin to the %1$s: %2$s blocks"),
            "pot_full": ("La marmite est pleine", "The pot is full"),
            "pot_empty": ("La marmite attend des récoltes", "The pot is waiting for crops"),
            "pot_later": ("Tu as bien assez mangé", "You have eaten plenty"),
            "timber_empty": ("Prochaine coupe dans %s min", "Next cut in %s min")}


def models(name):
    doc = json.loads((SRC / f"{name}.bbmodel").read_text(encoding="utf-8"))
    names = [t["name"].removesuffix(".png") for t in doc["textures"]]
    keys = [n.replace("/", "_") for n in names]
    cubes = {c["uuid"]: c for c in doc["elements"]}
    groups = {g["uuid"]: g["name"] for g in doc["groups"]}
    parts = {groups[g["uuid"]]: [cubes[c] for c in g["children"]] for g in doc["outliner"]}
    several = any(part in parts for part in ("s1", "s2", "s3"))
    for stage in range(4 if several else 2):
        used = [cube for part in ("base", "socle", "on" if stage else "off", f"s{stage}") for cube in parts.get(part, [])]
        write(ASSETS / f"models/block/{name}_{stage}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {**{k: f"{NS}:block/{n}" for k, n in zip(keys, names)}, "particle": f"{NS}:block/{names[0]}"},
            "elements": [element(cube, keys) for cube in used]})
    bs(name, {"variants": {f"facing={side},stage={stage}": {"model": f"{NS}:block/{name}_{stage if several else min(stage, 1)}", **({"y": turn} if turn else {})}
                           for side, turn in TURN.items() for stage in range(4)}})
    write(ASSETS / f"models/item/{name}.json", {"parent": f"{NS}:block/{name}_1"})


def signs():
    """Bornes des entrees et emblemes des services ; leurs textures sont dans les .bbmodel."""
    doc = json.loads((SRC / "quarter_post.bbmodel").read_text(encoding="utf-8"))
    names = [t["name"].removesuffix(".png") for t in doc["textures"]]
    keys = [n.replace("/", "_") for n in names]
    for t in doc["textures"]:
        if t["name"].startswith("quarter_"):
            (ASSETS / f"textures/block/{t['name']}").write_bytes(base64.b64decode(t["source"].split(",")[1]))
    cubes, groups = {c["uuid"]: c for c in doc["elements"]}, {g["uuid"]: g["name"] for g in doc["groups"]}
    parts = {groups[g["uuid"]]: [cubes[c] for c in g["children"]] for g in doc["outliner"]}
    for model, used in {"lower": ["lower"], "upper": ["upper", "whole"], "upper_taken": ["upper", "torn"]}.items():
        write(ASSETS / f"models/block/quarter_post_{model}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {**{k: f"{NS}:block/{n}" for k, n in zip(keys, names)}, "particle": f"{NS}:block/{names[0]}"},
            "elements": [element(cube, keys) for part in used for cube in parts[part]]})
    bs("quarter_post", {"variants": {f"axis={axis},half={half},mark={mark}": {
        "model": f"{NS}:block/quarter_post_{half}{'_taken' if half == 'upper' and mark == 2 else ''}", **({"y": 90} if axis == "z" else {})}
        for axis in "xz" for half in ("lower", "upper") for mark in range(3)}})
    out = ASSETS / "textures/gui/quarter"
    out.mkdir(parents=True, exist_ok=True)
    for t in json.loads((SRC / "emblems.bbmodel").read_text(encoding="utf-8"))["textures"]:
        (out / t["name"].removeprefix("emblem_")).write_bytes(base64.b64decode(t["source"].split(",")[1]))


def crates():
    """Une fois par cycle de 13 minutes, pour tout le village : de quoi depanner, jamais un raccourci."""
    def pool(rolls, *items):
        return {"rolls": rolls, "entries": [{"type": "minecraft:item", "name": item if ":" in item else f"{NS}:{item}", "weight": weight, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]} for item, low, high, weight in items]}
    write(DATA / "loot_table/chests/village_crates.json", {"type": "minecraft:chest", "pools": [
        pool(2, ("airship_canvas", 2, 5, 3), ("minecraft:string", 2, 5, 3), ("rift_planks", 6, 12, 3), ("minecraft:leather", 1, 3, 2), ("minecraft:glass_bottle", 1, 3, 1)),
        pool(1, ("minecraft:iron_nugget", 6, 14, 3), ("minecraft:raw_copper", 3, 7, 3), ("minecraft:raw_iron", 2, 4, 2), ("ember_crystal", 1, 3, 2)),
        pool(1, ("rift_fish", 1, 3, 3), ("shard_bread", 1, 2, 2), ("rift_berries", 3, 6, 2), ("shard_wheat_seeds", 2, 5, 2)),
        {**pool(1, ("crystal_shard", 1, 3, 3), ("rift_alloy_nugget", 1, 2, 2), ("minecraft:experience_bottle", 1, 2, 2)),
         "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]}]})


def timber():
    """Une pile par cycle de 13 minutes."""
    write(DATA / "loot_table/chests/village_timber.json", {"type": "minecraft:chest", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": f"{NS}:{log}", "weight": 1, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 20, "max": 28}}]}
        for log in ("rift_log", "rift_log", "dusk_log", "mist_log")]}]})


def main():
    for name in BLOCKS:
        models(name)
    signs()
    timber()
    crates()
    for mod in ("create", "simulated"):
        merge_tag(RES / f"data/{mod}/tags/block/non_movable.json", ids(BLOCKS))
    merge_tag(DATA / "tags/block/left_click.json", ids(BLOCKS))
    lang = {**{f"block.{NS}.{k}": v for k, v in BLOCKS.items()}, **{f"quarter.{NS}.{k}": v for k, v in QUARTERS.items()}, f"block.{NS}.quarter_post": ("Borne de quartier", "District Post"),
            **{f"quarter.{NS}.{k}.about": v for k, v in ABOUT.items()}, **{f"district.{NS}.{k}": v for k, v in STATES.items()},
            **{f"wind.{NS}.{k}": v for k, v in WINDS.items()}, **{f"message.{NS}.{k}": v for k, v in MESSAGES.items()}}
    for i, code in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{code}.json"
        known = json.loads(path.read_text(encoding="utf-8"))
        known.update({key: texts[i] for key, texts in lang.items()})
        write(path, known)


if __name__ == "__main__":
    main()
