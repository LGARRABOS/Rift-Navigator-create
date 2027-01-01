# Advancements of the mod (29 December 2026, course approved by the team): data, texts, places in the tree and the whale's icon.
# The game announces the moments through dimension/progress/Milestones (criterion therift:milestone); the other criteria are Minecraft's.
# New advancement = a line here + a call award("tab/name") in the code. Run from the root: python tools/make_advancements.py
import json
import shutil
import sys
from collections import namedtuple
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from journey_map import build  # noqa: E402
from make_terrain import ASSETS, NS, write  # noqa: E402

DATA = ASSETS.parent.parent / "data" / NS
# kind: t = step (banner), g = goal (announced in chat), c = challenge (chat and experience); secret; icon; (column, row)
A = namedtuple("A", "id parent kind secret icon at fr en desc_fr desc_en")
FRAMES = {"t": "task", "g": "goal", "c": "challenge"}
BACKGROUNDS = {"adventure": "riftstone_bricks", "life": "mossy_riftstone", "navigation": "polished_rift_slate"}
TABS = {}
TABS["adventure"] = [
    A('root', None, 't', False, 'rift_crystal', (0, 2), "The Rift", "The Rift",
      "Arriver de l’autre côté.", "Arrive on the other side."),
    A('castaway', 'root', 't', False, 'castaway_cap', (1, 2), "Taille unique", "One Size Fits All",
      "Enfiler la tenue laissée par un autre naufragé.", "Put on the outfit another castaway left behind."),
    A('death', 'root', 't', True, 'rift_heart', (1, 3), "Pas sans ma permission", "Not Without My Leave",
      "Mourir dans The Rift, et se relever.", "Die in The Rift, and get back up."),
    A('temple', 'castaway', 't', False, 'temple_medallion', (2, 2), "Le temple dans la montagne", "The Temple in the Mountain",
      "Entrer dans le temple de l’île.", "Enter the temple of the island."),
    A('ember_heart', 'temple', 't', False, 'ember_heart', (3, 2), "Encore chaud", "Still Warm",
      "Prendre le cœur de braise.", "Take the ember heart."),
    A('islet', 'temple', 't', True, 'temple_stone', (3, 3), "Le petit frère", "Little Brother",
      "Atteindre l’îlot de la petite tête.", "Reach the islet of the little head."),
    A('forge', 'ember_heart', 'g', False, 'ember_forge', (4, 2), "Ça se rallume", "Back in Business",
      "Rallumer la forge du village.", "Relight the forge of the village."),
    A('reef_repelled', 'town_captives', 't', False, 'golden_grass', (5, 4), "Pas de ça chez nous", "Not in Our Backyard",
      "Repousser une attaque des récifs contre le village.", "Repel an attack from the reefs on the village."),
    A('forest_repelled', 'reef_repelled', 't', False, 'petrified_log', (6, 4), "Bois de chauffage", "Firewood",
      "Repousser une attaque de la forêt pétrifiée contre le village.", "Repel an attack from the petrified forest on the village."),
    A('crystal_repelled', 'forest_repelled', 't', False, 'crystal_shard', (7, 4), "Service en cristal", "The Good Crystal",
      "Repousser une attaque des champs de cristaux contre le village.", "Repel an attack from the crystal fields on the village."),
    A('quarter_freed', 'reef_repelled', 't', False, 'invasion_graft', (6, 5), "Rendez-moi mon quartier", "Give Me Back My District",
      "Libérer un quartier pris par les envahisseurs.", "Free a district taken by the invaders."),
    A('town_lumber', 'town_captives', 't', False, 'rift_log', (5, 6), "On reprend la hache", "Back to the Axe",
      "Voir rouvrir le site de coupe.", "See the logging site reopen."),
    A('town_inn', 'town_lumber', 't', False, 'shard_bread', (6, 6), "Chambre avec vue", "Room with a View",
      "Voir rouvrir l’auberge.", "See the inn reopen."),
    A('town_gardens', 'town_inn', 't', False, 'shard_wheat', (7, 6), "Mangez vos légumes", "Eat Your Greens",
      "Voir rouvrir les jardins.", "See the gardens reopen."),
    A('town_warehouse', 'town_inn', 't', False, 'warehouse_ledger', (6, 7), "Chaque chose à sa place", "A Place for Everything",
      "Voir rouvrir l’entrepôt.", "See the warehouse reopen."),
    A('town_rebuilt', 'town_inn', 'g', False, 'town_desk', (7, 7), "Comme neuf", "Good as New",
      "Voir toute la ville et l’Albatros réparés.", "See the whole town and the Albatros repaired."),
    A('town_favor', 'town_inn', 't', False, 'rift_berries', (7, 8), "Entre voisins", "Being Neighbourly",
      "Apporter à un habitant ce qu’il demande.", "Bring a townsperson what they ask for."),
    A('glider', 'forge', 't', False, 'rift_glider', (5, 0), "Tomber avec style", "Falling with Style",
      "Forger un planeur de faille.", "Forge a rift glider."),
    A('grapple', 'forge', 't', False, 'rift_grapple', (5, 1), "À bout de bras", "At Arm’s Length",
      "Forger un grappin de faille.", "Forge a rift grapple."),
    A('reefs', 'forge', 't', False, 'golden_moss_block', (5, 2), "Marée très basse", "Very Low Tide",
      "Poser le pied dans les récifs.", "Set foot in the reefs."),
    A('sling', 'grapple', 'c', False, 'rift_cloud', (6, 1), "Le sol, c’est surfait", "The Floor Is Overrated",
      "Lâcher le grappin, ouvrir le planeur et se poser à plus de 60 blocs de là.", "Let go of the grapple, open the glider and land more than 60 blocks away."),
    A('reef_dungeon', 'reefs', 't', False, 'chiseled_reef_dungeon_bricks', (6, 2), "En eaux troubles", "Troubled Waters",
      "Entrer dans le donjon des récifs.", "Enter the reef dungeon."),
    A('gaze', 'reefs', 't', True, 'abyss_fragment', (6, 3), "Raccompagné à la porte", "Shown the Door",
      "Se faire renvoyer par l’œil d’un biome encore fermé.", "Get sent away by the eye of a biome that is still closed."),
    A('lagoon_hermit', 'reef_dungeon', 'g', False, 'reef_fragment', (7, 2), "Bernard sans abri", "Homeless Hermit",
      "Vaincre l’Ermite des lagons.", "Defeat the Lagoon Hermit."),
    A('hermit_shield', 'lagoon_hermit', 't', False, 'carapace_plate', (8, 1), "Carapace d’occasion", "Second-Hand Shell",
      "Fabriquer le bouclier de l’Ermite.", "Craft the Hermit's shield."),
    A('forest', 'lagoon_hermit', 't', False, 'petrified_log', (8, 2), "Bois mort", "Deadwood",
      "Entrer dans la forêt pétrifiée sans être chassé.", "Enter the petrified forest without being chased away."),
    A('deep_hermit', 'lagoon_hermit', 'c', False, 'reef_gong', (8, 3), "Tout au fond", "Rock Bottom",
      "Vaincre l’Ermite des profondeurs.", "Defeat the Hermit of the Depths."),
    A('forest_dungeon', 'forest', 't', False, 'chiseled_forest_dungeon_bricks', (9, 2), "Sous les racines", "Beneath the Roots",
      "Descendre sous l’arbre mort.", "Go down beneath the dead tree."),
    A('guardian', 'forest_dungeon', 'g', False, 'forest_fragment', (10, 2), "L’écorce et le cœur", "Bark and Heart",
      "Vaincre le Gardien sylvestre.", "Defeat the Sylvan Guardian."),
    A('bark_set', 'guardian', 't', False, 'petrified_bark_chestplate', (11, 1), "Avoir la peau dure", "Thick-Skinned",
      "Porter une armure complète d’écorce pétrifiée.", "Wear a full set of petrified bark armor."),
    A('flawless', 'guardian', 'c', False, 'castaway_blade', (11, 2), "Personne ne reste en bas", "No One Left Below",
      "Vaincre le Gardien sylvestre sans qu’aucun combattant ne meure.", "Defeat the Sylvan Guardian without a single fighter dying."),
    A('reactivated', 'guardian', 'c', False, 'forest_lever_desk', (11, 3), "Encore sous garantie", "Still Under Warranty",
      "Vaincre le Gardien réactivé.", "Defeat the Reactivated Guardian."),
    A('power_cut', 'reactivated', 'c', True, 'forest_coil_crown', (12, 3), "Coupure de courant", "Power Cut",
      "Vaincre le Gardien réactivé sans le laisser finir une seule recharge.", "Defeat the Reactivated Guardian without letting it finish a single recharge."),
    # the end-game quest of the town: hidden as a whole until the prisoners of the abyss are free
    A('town_captives', 'guardian', 'g', True, 'brass_grate', (11, 5), "Sortie de l’œil", "Out of the Eye",
      "Libérer les trois premiers prisonniers de la faille.", "Free the first three prisoners of the rift."),
    A('town_room', 'town_captives', 't', False, 'captain_spyglass', (12, 5), "Toc toc toc", "Knock Knock",
      "Libérer un prisonnier derrière un mur qui n’en est pas un.", "Free a prisoner behind a wall that is not one."),
    A('town_flame', 'town_captives', 't', False, 'temple_torch', (12, 6), "Ne souffle pas", "Don’t Breathe",
      "Porter la flamme du grand foyer jusqu’au sommet.", "Carry the flame of the great hearth to the summit."),
    A('town_cage', 'town_captives', 't', False, 'rigging_rope', (12, 7), "Haut perché", "High and Dry",
      "Libérer le prisonnier de la cage suspendue.", "Free the prisoner of the hanging cage."),
    A('both_repelled', 'town_captives', 't', False, 'invasion_graft', (12, 8), "Deux pour le prix d’une", "Two for One",
      "Repousser deux envahisseurs à la fois.", "Repel two invaders at once."),
]
TABS["life"] = [
    A('life_root', None, 't', False, 'shard_bread', (0, 2), "Manger local", "Eat Local",
      "Goûter à ce qui pousse dans The Rift.", "Taste something that grows in The Rift."),
    A('ray', 'life_root', 't', False, 'rift_berries', (1, 0), "La raie au milieu", "A Ray of Hope",
      "Apprivoiser une raie de faille.", "Tame a rift ray."),
    A('platter', 'life_root', 't', False, 'fruit_platter', (1, 1), "Cinq fruits et légumes", "Five a Day",
      "Préparer un plat de fruits.", "Prepare a fruit platter."),
    A('journal', 'life_root', 't', False, 'blueprint', (1, 2), "Courrier en souffrance", "Undelivered Mail",
      "Lire le journal d’un naufragé.", "Read a castaway's journal."),
    A('condenser', 'life_root', 't', False, 'rift_condenser', (1, 3), "Courant d’ailleurs", "Foreign Current",
      "Remettre en marche un condensateur en panne.", "Get a broken condenser running again."),
    A('ride', 'ray', 'g', False, 'rift_ray_saddle', (2, 0), "Vol autorisé", "Cleared for Takeoff",
      "Voler à dos de raie, là où rien ne vole.", "Fly on the back of a ray, where nothing else flies."),
    A('waking', 'platter', 't', False, 'waking_stone', (2, 1), "Le bon côté du lit", "The Right Side of the Bed",
      "Éveiller une pierre d’éveil.", "Awaken a waking stone."),
    A('ruins', 'journal', 'g', False, 'riftstone_bricks', (2, 2), "Ils étaient là avant", "They Were Here First",
      "Visiter une ruine des îles, une des récifs et une de la forêt.", "Visit a ruin on the isles, one in the reefs and one in the forest."),
    A('machine', 'condenser', 't', False, 'rift_press', (2, 3), "Suivre la notice", "Read the Manual",
      "Fabriquer une machine à partir d’un plan.", "Craft a machine from a blueprint."),
    A('storm', 'condenser', 'c', False, 'rift_cell', (2, 4), "Paratonnerre", "Lightning Rod",
      "Faire remplir une cellule par la foudre d’une tempête.", "Have a cell filled by the lightning of a storm."),
    A('whale', 'ride', 't', False, 'whale', (3, 0), "Plus grande que le ciel", "Bigger Than the Sky",
      "Approcher une baleine des nues.", "Get close to a sky whale."),
    A('sleep', 'waking', 't', False, 'rift_compass', (3, 1), "Cinq minutes de plus", "Five More Minutes",
      "Dormir jusqu’au bout d’une phase sombre.", "Sleep through a dark phase."),
    A('drift', 'ruins', 't', False, 'drift_core', (3, 2), "Île était une fois", "Drifting Off",
      "Monter sur une île qui dérive.", "Climb onto a drifting island."),
    A('converter', 'machine', 't', False, 'rift_to_rotation_converter', (3, 3), "Ça tourne rond", "Going Round",
      "Faire tourner un mécanisme de Create avec l’énergie de la faille.", "Turn a Create mechanism with the energy of the rift."),
    A('crystal_set', 'storm', 't', False, 'rift_crystal_chestplate', (3, 4), "Tiré à quatre éclats", "Crystal Clear",
      "Porter une armure complète de cristal de faille.", "Wear a full set of rift crystal armor."),
    A('aquarium', 'whale', 'c', False, 'reef_angelfish', (4, 0), "Aquarium sans vitre", "No Glass Needed",
      "Approcher les sept créatures des récifs.", "Get close to the seven creatures of the reefs."),
]
TABS["navigation"] = [
    A('nav_root', None, 't', False, 'raw_rift', (0, 1), "Un morceau de ciel", "A Piece of Sky",
      "Trouver un fragment de faille brut.", "Find a piece of raw rift."),
    A('cell', 'nav_root', 't', False, 'rift_cell_reinforced', (1, 1), "Plein de ciel", "Bottled Sky",
      "Remplir une cellule de faille.", "Fill a rift cell."),
    A('flywheel', 'cell', 't', False, 'flywheel_bearing', (2, 0), "Garder l’élan", "Keep It Spinning",
      "Remplir un palier de volant à ras bord.", "Fill a flywheel bearing to the brim."),
    A('anchor', 'cell', 't', False, 'dimensional_anchor', (2, 1), "Jeter l’ancre", "Drop Anchor",
      "Poser une ancre dimensionnelle.", "Place a dimensional anchor."),
    A('route', 'anchor', 't', False, 'anchor_key', (3, 1), "Apprendre le chemin", "Learning the Way",
      "Apprendre une ancre à la console de son vaisseau.", "Teach an anchor to the console of your ship."),
    A('rescue', 'anchor', 'g', False, 'distress_beacon', (3, 2), "Personne n’est oublié", "No One Forgotten",
      "Ouvrir une faille de secours à un naufragé.", "Open a rescue rift to a castaway."),
    A('jump', 'route', 'g', False, 'rift_console', (4, 1), "Attachez vos ceintures", "Fasten Your Seatbelts",
      "Réussir son premier saut, assis à bord.", "Make a first successful jump, seated on board."),
    A('stand_t3', 'jump', 't', False, 'rift_emitter_t3', (5, 0), "Libre de circuler", "Free to Move About",
      "Traverser debout, et arriver entier.", "Cross standing up, and arrive in one piece."),
    A('dimension', 'jump', 't', False, 'dimensional_anchor_t2', (5, 1), "Correspondance", "Connecting Flight",
      "Sauter vers une autre dimension.", "Jump to another dimension."),
    A('standing', 'jump', 't', True, 'rift_emitter', (5, 2), "On avait dit assis", "We Did Say Seated",
      "Traverser une faille debout. Une seule fois.", "Cross a rift standing up. Only once."),
    A('far', 'dimension', 'c', False, 'rift_generator', (6, 0), "Un pas de dix kilomètres", "Ten-Kilometre Step",
      "Parcourir 10 000 blocs en un seul saut.", "Travel 10,000 blocks in a single jump."),
    A('dock', 'dimension', 't', False, 'connector_anchor', (6, 1), "Créneau parfait", "Perfect Parking",
      "S’amarrer à une ancre connecteur.", "Dock at a connector anchor."),
    A('wreck', 'dimension', 'g', True, 'rift_ore', (6, 2), "Erreur de trajectoire", "Course Correction",
      "Finir un saut dans The Rift, sans l’avoir demandé.", "End a jump in The Rift, without asking for it."),
    A('fleet', 'dock', 'c', False, 'mothership_anchor', (7, 1), "Réunion de famille", "Family Reunion",
      "Faire sauter un vaisseau-mère avec un vaisseau fille amarré.", "Jump a mothership with a daughter ship docked to it."),
]

FOODS = ["rift_berries", "mist_bulb", "shadow_root", "lantern_berry", "shard_bread", "fruit_platter"]
REEF_CREATURES = ["tide_grazer", "air_minnow", "coralback_turtle", "mist_seahorse", "lantern_jelly", "rift_moray", "reef_angelfish"]


def item(*names, **more):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [f"{NS}:{n}" for n in names], **more}]}}


def worn(series):
    pieces = {"head": "helmet", "chest": "chestplate", "legs": "leggings", "feet": "boots"}
    return {"trigger": "minecraft:location", "conditions": {"player": [{
        "condition": "minecraft:entity_properties", "entity": "this", "predicate": {
            "equipment": {slot: {"items": f"{NS}:{series}_{piece}"} for slot, piece in pieces.items()}}}]}}


def cell(name, charge):
    return item(name, components={f"{NS}:cell_charge": charge})


def milestone(name):
    return {"trigger": f"{NS}:milestone", "conditions": {"id": name}}


# Those that Minecraft's criteria are enough to see; several criteria: all are needed, except ANY
VANILLA = {
    "ember_heart": {"has": item("ember_heart")},
    "glider": {"has": item("rift_glider")},
    "grapple": {"has": item("rift_grapple")},
    "hermit_shield": {"has": item("hermit_shield")},
    "bark_set": {"worn": worn("petrified_bark")},
    "crystal_set": {"worn": worn("rift_crystal")},
    "platter": {"has": item("fruit_platter")},
    "nav_root": {"has": item("raw_rift")},
    "life_root": {"eaten": {"trigger": "minecraft:consume_item", "conditions": {"item": {"items": f"#{NS}:rift_foods"}}}},
    "cell": {"cell": cell("rift_cell", 8), "reinforced": cell("rift_cell_reinforced", 32)},
    "ruins": {k: milestone(f"life/ruins/{k}") for k in ("isles", "reefs", "forest")},
    "aquarium": {k: milestone(f"life/aquarium/{k}") for k in REEF_CREATURES},
}
ANY = {"cell"}


def name_of(tab, one):
    return "root" if one in ("life_root", "nav_root") else one


texts, layout = ({}, {}), {}
shutil.rmtree(DATA / "advancement", ignore_errors=True)
for tab, entries in TABS.items():
    for a in entries:
        name = name_of(tab, a.id)
        key = f"advancements.{NS}.{tab}.{name}"
        criteria = VANILLA.get(a.id) or {"done": milestone(f"{tab}/{name}")}
        icon = {"id": f"{NS}:{a.icon}"} if a.icon != "whale" else {"id": f"{NS}:milestone_icon"}
        display = {"icon": icon, "title": {"translate": f"{key}.title"}, "description": {"translate": f"{key}.description"},
                   "frame": FRAMES[a.kind], "announce_to_chat": a.kind != "t", "hidden": a.secret}
        out = {"display": display, "criteria": criteria}
        if a.id in ANY:
            out["requirements"] = [list(criteria)]
        if a.parent:
            out = {"parent": f"{NS}:{tab}/{name_of(tab, a.parent)}", **out}
        else:
            display["background"] = f"{NS}:textures/block/{BACKGROUNDS[tab]}.png"
        if a.kind == "c":
            out["rewards"] = {"experience": 100}
        write(DATA / f"advancement/{tab}/{name}.json", out)
        layout[f"{tab}/{name}"] = a.at
        for lang, title, text in ((texts[0], a.fr, a.desc_fr), (texts[1], a.en, a.desc_en)):
            lang[f"{key}.title"], lang[f"{key}.description"] = title, text
write(DATA / "advancement_layout.json", layout)
write(DATA / "tags/item/rift_foods.json", {"values": [f"{NS}:{f}" for f in FOODS]})

# Icon of the whale: the render of its Blockbench model already made for the menu, reduced
whale = Image.open(ASSETS / "textures/gui/title/whale.png").convert("RGBA")
whale = whale.crop(whale.getbbox())
whale.thumbnail((64, 64), Image.LANCZOS)
square = Image.new("RGBA", (64, 64))
square.paste(whale, ((64 - whale.width) // 2, (64 - whale.height) // 2))
square.save(ASSETS / "textures/item/milestone_whale.png")
write(ASSETS / "models/item/milestone_icon.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/milestone_whale"}})
texts[0][f"item.{NS}.milestone_icon"] = texts[1][f"item.{NS}.milestone_icon"] = "Sky Whale"

# Advancements screen: the journey map (tools/journey_map.py)
journey, words = build(TABS, name_of)
write(ASSETS / "journey.json", journey)
texts[0].update(words[0])
texts[1].update(words[1])

for i, lang in enumerate(("fr_fr", "en_us")):
    path = ASSETS / f"lang/{lang}.json"
    known = {k: v for k, v in json.loads(path.read_text(encoding="utf-8")).items() if not k.startswith((f"advancements.{NS}.", f"journey.{NS}."))}
    known.update(texts[i])
    write(path, known)
print(f"{len(layout)} progres")
