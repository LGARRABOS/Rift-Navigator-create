# Ressources des objets de The Rift (ItemContent) : icones, modeles, textures d'armure portee, tags, recettes, langues.
# Icones : blockbench/items/textures (planche_objets_v1 validee par Luc le 20 decembre 2026 ; les PNG font foi).
# Armure portee : blockbench/armor (armor.py, provisoire tant que Luc ne l'a pas validee).
# Lancer depuis la racine : python -I tools/make_items.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, ids, merge_tag, write  # noqa: E402
from make_deco import I  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "blockbench/items/textures"
ARMOR_SRC = ROOT / "blockbench/armor"
ITEM_TEX = ASSETS / "textures/item"

SIMPLE = {  # source -> identifiant, nom anglais
    "cristal_de_faille": ("rift_crystal", "Rift Crystal"),
    "eclat_de_cristal": ("crystal_shard", "Crystal Shard"),
    "poussiere_d_abime": ("abyss_dust", "Abyss Dust"),
    "ecorce_petrifiee": ("petrified_bark", "Petrified Bark"),
    "balise_de_detresse": ("distress_beacon", "Distress Beacon"),
    "boussole_de_faille": ("rift_compass", "Rift Compass"),
    "fragment_foret": ("forest_fragment", "Forest Fragment"),
    "fragment_cristaux": ("crystal_fragment", "Crystal Fragment"),
    "fragment_abime": ("abyss_fragment", "Abyss Fragment"),
    "coeur_de_la_faille": ("rift_heart", "Heart of the Rift"),
    "balise_de_retour": ("return_beacon", "Return Beacon"),
    "plan": ("blueprint", "Blueprint"),
    # deplacements (decision de Luc du 20 decembre 2026, concept rift_deplacements_v1)
    "plat_de_fruits": ("fruit_platter", "Fruit Platter"),
    "planeur_de_faille": ("rift_glider", "Rift Glider"),
    "grappin_de_faille": ("rift_grapple", "Rift Grapple"),
}
SERIES = {"cristal": ("rift_crystal", "Rift Crystal"), "ecorce": ("petrified_bark", "Petrified Bark")}
PIECES = {  # source -> suffixe, nom, outil ?
    "epee": ("sword", "Sword", True), "pioche": ("pickaxe", "Pickaxe", True), "hache": ("axe", "Axe", True),
    "pelle": ("shovel", "Shovel", True), "houe": ("hoe", "Hoe", True),
    "casque": ("helmet", "Helmet", False), "plastron": ("chestplate", "Chestplate", False),
    "jambieres": ("leggings", "Leggings", False), "bottes": ("boots", "Boots", False),
}


def model(name, parent):
    write(ASSETS / f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": f"{NS}:item/{name}"}})


def assets():
    ITEM_TEX.mkdir(parents=True, exist_ok=True)
    names = {}
    for src, (name, en) in SIMPLE.items():
        shutil.copy(SRC / f"{src}.png", ITEM_TEX / f"{name}.png")
        model(name, "minecraft:item/generated")
        names[f"item.{NS}.{name}"] = en
    for sfx, (series, sen) in SERIES.items():
        for src, (piece, pen, tool) in PIECES.items():
            name = f"{series}_{piece}"
            shutil.copy(SRC / f"{src}_{sfx}.png", ITEM_TEX / f"{name}.png")
            model(name, "minecraft:item/handheld" if tool else "minecraft:item/generated")
            names[f"item.{NS}.{name}"] = f"{sen} {pen}"
        armor = ASSETS / "textures/models/armor"
        armor.mkdir(parents=True, exist_ok=True)
        for layer in (1, 2):
            shutil.copy(ARMOR_SRC / f"{series}_layer_{layer}.png", armor / f"{series}_layer_{layer}.png")
    names[f"item.{NS}.blueprint.blank"] = "Blank"
    names[f"item.{NS}.blueprint.machine"] = "Machine: %s"
    return names


def tags():
    mc = RES / "data/minecraft/tags/item"
    c = RES / "data/c/tags/item"
    for series in ("rift_crystal", "petrified_bark"):
        for piece, tag in (("sword", "swords"), ("pickaxe", "pickaxes"), ("axe", "axes"), ("shovel", "shovels"),
                           ("hoe", "hoes"), ("helmet", "head_armor"), ("chestplate", "chest_armor"),
                           ("leggings", "leg_armor"), ("boots", "foot_armor")):
            merge_tag(mc / f"{tag}.json", ids([f"{series}_{piece}"]))
        for piece, tag in (("sword", "tools/melee_weapon"), ("pickaxe", "tools/mining_tool"),
                           ("axe", "tools/mining_tool"), ("shovel", "tools/mining_tool"), ("hoe", "tools/mining_tool"),
                           ("helmet", "armors/helmets"), ("chestplate", "armors/chestplates"),
                           ("leggings", "armors/leggings"), ("boots", "armors/boots")):
            merge_tag(c / f"{tag}.json", ids([f"{series}_{piece}"]))
    # effets des series et usure des outils de Minecraft (GearEffects)
    own = RES / "data/therift/tags/item"
    every = [p[0] for p in PIECES.values()]
    merge_tag(own / "rift_crystal_gear.json", ids([f"rift_crystal_{p}" for p in every]))
    merge_tag(own / "petrified_bark_weapons.json", ids(["petrified_bark_sword", "petrified_bark_axe"]))
    merge_tag(own / "petrified_bark_armor.json", ids([f"petrified_bark_{p}" for p in every[5:]]))
    merge_tag(own / "worn_by_the_rift.json", [f"minecraft:{m}_{t}" for m in (
        "wooden", "stone", "iron", "golden", "diamond", "netherite") for t in every[:5]] + ["minecraft:shears"])
    merge_tag(c / "foods.json", ids(["fruit_platter"]))
    merge_tag(c / "gems.json", ids(["rift_crystal"]))
    merge_tag(c / "dusts.json", ids(["abyss_dust"]))


def shaped(name, pattern, key):
    write(DATA / f"recipe/crafting/items/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
        "key": {k: I(v) for k, v in key.items()}, "result": {"id": f"{NS}:{name}", "count": 1}})


# Recettes d'equipement (motifs vanilla). Les matieres se trouvent dans The Rift (sources a definir) ;
# l'eclat de cristal se combine en cristal de faille (4 eclats).
def recipes():
    write(DATA / "recipe/crafting/items/rift_crystal_from_shards.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SS", "SS"],
        "key": {"S": I("crystal_shard")}, "result": {"id": f"{NS}:rift_crystal", "count": 1}})
    # planeur : tout se trouve autour du village (cuir des volants et des coffres, eclats de cristal)
    shaped("rift_glider", ["LLL", "SCS", " S "], {"L": "minecraft:leather", "S": "#c:rods/wooden", "C": "rift_crystal"})
    write(DATA / "recipe/crafting/items/fruit_platter.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [I(x) for x in ("rift_berries", "rift_berries", "lantern_berry", "mist_bulb", "minecraft:bowl")],
        "result": {"id": f"{NS}:fruit_platter", "count": 1}})
    for series in ("rift_crystal", "petrified_bark"):
        m, s = series, "#c:rods/wooden"
        shaped(f"{series}_sword", ["M", "M", "S"], {"M": m, "S": s})
        shaped(f"{series}_pickaxe", ["MMM", " S ", " S "], {"M": m, "S": s})
        shaped(f"{series}_axe", ["MM", "MS", " S"], {"M": m, "S": s})
        shaped(f"{series}_shovel", ["M", "S", "S"], {"M": m, "S": s})
        shaped(f"{series}_hoe", ["MM", " S", " S"], {"M": m, "S": s})
        shaped(f"{series}_helmet", ["MMM", "M M"], {"M": m})
        shaped(f"{series}_chestplate", ["M M", "MMM", "MMM"], {"M": m})
        shaped(f"{series}_leggings", ["MMM", "M M", "M M"], {"M": m})
        shaped(f"{series}_boots", ["M M", "M M"], {"M": m})


# Failles a pied et balises (dimension/rift, DistressBeaconItem, ReturnBeaconItem) : cle -> (francais, anglais)
TEXTS = {
    # voix du boss final (rift/RiftVoice) : <scene>_<replique>
    "voice.therift.skip": ("Maintiens Échap pour passer", "Hold Esc to skip"),
    "voice.therift.dragon_1": (
        "Le dragon est tombé...",
        "The dragon has fallen..."),
    "voice.therift.dragon_2": (
        "Pauvre créature. C'est lui qui gardait ma porte fermée.",
        "Poor creature. It was the one keeping my door shut."),
    "voice.therift.dragon_3": (
        "Je te vois, maintenant. Chacun de tes pas fait trembler le voile.",
        "I can see you now. Every step you take makes the veil tremble."),
    "voice.therift.dragon_4": (
        "Bientôt, le ciel se déchirera près de toi. Tu courras. Ils courent tous.",
        "Soon the sky will tear open beside you. You will run. They all do."),
    "voice.therift.dragon_4_jump": (
        "Un jour, l'un de tes sauts ne finira pas où tu l'attends. Il finira chez moi.",
        "One day, one of your jumps will not end where you expect. It will end with me."),
    "voice.therift.dragon_5": (
        "Mes failles sont patientes... et moi, j'ai faim.",
        "My rifts are patient... and I am hungry."),
    "voice.therift.entry_1": (
        "Enfin. Te voilà chez moi.",
        "At last. You are in my home."),
    "voice.therift.entry_2": (
        "D'autres sont tombés avant toi. Leurs épaves dorment encore sur mes îles.",
        "Others fell before you. Their wrecks still sleep on my islands."),
    "voice.therift.entry_3": (
        "Cherche la sortie, petite chose. J'aime quand ça se débat.",
        "Go on, look for the way out, little thing. I like it when they struggle."),
    "voice.therift.death_1": (
        "Déjà mort ?",
        "Dead already?"),
    "voice.therift.death_2": (
        "Non. Ici, on ne meurt pas sans ma permission. Relève-toi.",
        "No. Nobody dies here without my leave. Get up."),
    "voice.therift.abyss_1": (
        "Tu sens ce froid ? C'est mon souffle.",
        "Do you feel that cold? It is my breath."),
    "voice.therift.abyss_2": (
        "Mes îles s'arrêtent ici. Plus bas, il n'y a que moi.",
        "My islands end here. Further down, there is only me."),
    "voice.therift.return_1": (
        "Tu crois être parti ?",
        "Do you think you have left?"),
    "voice.therift.return_2": (
        "Regarde bien ton ombre, ce soir. J'y ai laissé un œil.",
        "Watch your shadow tonight. I left an eye in it."),
    "voice.therift.boss_forest_1": (
        "Mon Gardien... Il veillait sur cette forêt depuis qu'elle est de pierre.",
        "My Guardian... It watched over this forest ever since it turned to stone."),
    "voice.therift.boss_forest_2": (
        "Ce fragment que tu ramasses vient de moi. Je le sens battre dans ta main.",
        "That fragment you are picking up is a piece of me. I can feel it beating in your hand."),
    "voice.therift.boss_forest_3": (
        "Garde-le. Il te mènera jusqu'à ma porte.",
        "Keep it. It will lead you to my door."),
    "voice.therift.boss_crystal_1": (
        "Ma Reine... brisée.",
        "My Queen... shattered."),
    "voice.therift.boss_crystal_2": (
        "Son chant me gardait endormi. Tu ne sais pas ce que tu viens de faire.",
        "Her song kept me asleep. You do not know what you have just done."),
    "voice.therift.boss_crystal_3": (
        "Écoute. Ce silence, c'est moi qui m'éveille.",
        "Listen. That silence is me, waking up."),
    "voice.therift.boss_final_1": (
        "Tu appelles ça une victoire ?",
        "You call this a victory?"),
    "voice.therift.boss_final_2": (
        "Tu as crevé un œil. J'en ai autant qu'il y a d'îles dans ce ciel.",
        "You put out one eye. I have as many as there are islands in this sky."),
    "voice.therift.boss_final_3": (
        "Prends ce cœur, si tu veux. Un autre bat déjà, plus loin.",
        "Take this heart, if you like. Another is already beating, further away."),
    "voice.therift.boss_final_4": (
        "Je suis infini, petite chose. Pas toi.",
        "I am infinite, little thing. You are not."),
    # naufrages des vaisseaux (navigation/wreck) ; le vortex (client/RiftPassage) affiche aussi « wreck.diverted »
    "message.therift.shipwrecks_awake": (
        "Un saut peut désormais être dévié et finir dans The Rift ; plus on saute, plus le risque monte.",
        "A jump can now be diverted and end in The Rift; the more ships jump, the higher the risk."),
    "message.therift.wreck.diverted": (
        "Saut dévié : naufrage dans The Rift",
        "Jump diverted: shipwreck in The Rift"),
    "message.therift.wreck.arrival": (
        "Votre vaisseau est cloué au sol, ses cellules sont vides. Une balise de détresse a roulé à vos pieds : elle ouvre une entrée à d'éventuels secours.",
        "Your ship is pinned to the ground and its cells are empty. A distress beacon has rolled to your feet: it opens a way in for rescuers."),
    "message.therift.rescue.open": (
        "Naufrage dans The Rift : les secours peuvent partir de l'écran de l'ancre %s.",
        "Shipwreck in The Rift: rescuers can leave from the screen of anchor %s."),
    "message.therift.rescue.rift": (
        "Une faille de secours s'ouvre près de vous : 30 secondes pour la traverser",
        "A rescue rift opens near you: 30 seconds to step through"),
    "message.therift.rescue.wait": (
        "Cette ancre vient d'ouvrir une faille, attendez quelques secondes",
        "This anchor has just opened a rift, wait a few seconds"),
    # personne ne vole dans The Rift (dimension/rift/NoFlight, navigation/wreck/GroundedShips)
    "message.therift.no_flight": (
        "Impossible de voler dans The Rift",
        "You cannot fly in The Rift"),
    "message.therift.no_flight_arrival": (
        "Impossible de voler dans The Rift : ni élytres, ni jetpacks, ni dirigeables.",
        "You cannot fly in The Rift: no elytra, no jetpacks, no airships."),
    "message.therift.ship_nailed": (
        "Vaisseau naufragé, cloué au sol",
        "Shipwrecked, pinned to the ground"),
    "message.therift.no_ship_flight": (
        "Dans The Rift, aucun vaisseau ne vole : ni portance, ni poussée",
        "In The Rift no ship can fly: no lift, no thrust"),
    "status.therift.wrecked": (
        "vaisseau naufragé, cloué au sol",
        "shipwrecked, pinned to the ground"),
    "gui.therift.console.rift_0": ("Faille calme", "Rift calm"),
    "gui.therift.console.rift_1": ("Faille instable", "Rift unstable"),
    "gui.therift.console.rift_2": ("Faille très instable", "Rift very unstable"),
    "gui.therift.anchor.rescue": ("Ouvrir une faille de secours", "Open a rescue rift"),
    "gui.therift.anchor.rescue_hint": (
        "Vers les naufragés de The Rift, à sens unique",
        "To the castaways in The Rift, one way only"),
    "gui.therift.anchor.rescue_only": (
        "Un vaisseau a fait naufrage dans The Rift. Cette ancre ouvre une faille à pied, à sens unique, vers l'île où il est tombé.",
        "A ship has been wrecked in The Rift. This anchor opens a one-way rift, on foot, to the island where it fell."),
    "message.therift.natural_rifts_awake": (
        "Des failles peuvent désormais s'ouvrir près de vous, en surface, et vous aspirer dans The Rift.",
        "Rifts can now open near you, on the surface, and pull you into The Rift."),
    "entity.therift.natural_rift": ("Faille", "Rift"),
    "message.therift.arrival": (
        "La faille vous a recraché sur une île inconnue. Une balise de détresse gît à vos pieds.",
        "The rift has spat you out on an unknown island. A distress beacon was lying at your feet."),
    "message.therift.distress.not_here": (
        "La balise de détresse ne répond que dans The Rift", "The distress beacon only responds inside The Rift"),
    "message.therift.distress.no_entry": (
        "Aucune faille ne vous a amené ici : la balise ne sait pas où ouvrir",
        "No rift brought you here: the beacon does not know where to open"),
    "message.therift.distress.wait": ("La balise se recharge : encore %s", "The beacon is recharging: %s left"),
    "message.therift.distress.open": (
        "%s appelle à l'aide : une faille est ouverte en %s %s %s (%s) pendant 10 minutes",
        "%s is calling for help: a rift is open at %s %s %s (%s) for 10 minutes"),
    "message.therift.return.not_here": (
        "La balise de retour ne répond que dans The Rift", "The return beacon only responds inside The Rift"),
    "message.therift.return.failed": (
        "La faille se referme : aucun endroit sûr où vous ramener", "The rift closes: no safe place to bring you back to"),
    "item.therift.distress_beacon.hint": (
        "Dans The Rift : ouvre 10 min une faille là où vous êtes entré, pour vos amis",
        "In The Rift: opens a rift where you came in for 10 min, for your friends"),
    "item.therift.rift_glider.hint": (
        "Double appui sur saut pour l'ouvrir, s'accroupir pour le fermer",
        "Double-tap jump to open it, sneak to fold it"),
    "item.therift.rift_grapple.hint": (
        "%s : s'accroche à un bloc, à 50 blocs au plus, et vous y tire",
        "%s: hooks a block up to 50 blocks away and pulls you to it"),
    "item.therift.rift_grapple.hint_release": (
        "Sauter lâche avec un élan. S'accroupir ou tirer encore lâche",
        "Jump to let go with a leap. Sneak or fire again to let go"),
    "entity.therift.rift_grapple_hook": ("Grappin de faille", "Rift Grapple"),
    "curios.identifier.rift_glider": ("Planeur", "Glider"),
    "curios.identifier.rift_grapple": ("Grappin", "Grapple"),
    "key.categories.therift": ("The Rift", "The Rift"),
    "key.therift.grapple": ("Tirer ou lâcher le grappin", "Fire or release the grapple"),
    "item.therift.rift_glider.hint_worn": (
        "S'ouvre seul quand vous lâchez le grappin",
        "Opens by itself when you let go of the grapple"),
    "tooltip.therift.rift_crystal_gear": (
        "Résonance : se répare peu à peu dans The Rift",
        "Resonance: slowly mends itself in The Rift"),
    "tooltip.therift.petrified_bark_weapon": (
        "Pétrification : les coups ralentissent la cible",
        "Petrifying: hits slow the target"),
    "tooltip.therift.petrified_bark_armor": (
        "Poids de la pierre : moins de recul",
        "Weight of stone: less knockback"),
    "item.therift.return_beacon.hint": (
        "Dans The Rift : maintenir 5 s pour rentrer. Se brise au retour",
        "In The Rift: hold for 5 s to go home. Breaks on the way back"),
}


def lang(names):
    for i, file in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{file}.json"
        obj = json.loads(path.read_text(encoding="utf-8"))
        obj.update(names)
        obj.update({key: texts[i] for key, texts in TEXTS.items()})
        path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    names = assets(); tags(); recipes(); lang(names)
    print(len(SIMPLE) + 2 * len(PIECES), "objets,", len(names), "noms")
