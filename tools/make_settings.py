#!/usr/bin/env python3
"""Texts and icon of the settings screen (client/menu/SettingsScreen).

The screen finds the options by itself in the config specs (DimensionConfig, RiftConfig, MenuConfig). Without a line here, an option still
shows, with the name of its key and its English comment. Run this script after adding one:  python tools/make_settings.py
Title font (pages and sections): no comma, brackets, circumflexed i, u, a, nor oe ligature.
"""
import base64
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/therift"
JAVA = ROOT / "src/main/java/team/useless/therift"

# key: (English, French)
SCREEN = {
    "title": ("The Rift settings", "Réglages de The Rift"),
    "open": ("The Rift settings", "Réglages de The Rift"),
    "on": ("On", "Oui"),
    "off": ("Off", "Non"),
    "save": ("Save", "Enregistrer"),
    "cancel": ("Cancel", "Annuler"),
    "close": ("Close", "Fermer"),
    "reset_page": ("Reset this page", "Tout par défaut"),
    "mode.client": ("These settings only change your own game.", "Ces réglages ne changent que ton propre jeu."),
    "mode.file": ("These settings apply to all your single-player worlds.", "Ces réglages valent pour tous tes mondes solo."),
    "mode.world": ("These settings apply to the current game as soon as you save.", "Ces réglages s'appliquent à la partie en cours dès que tu enregistres."),
    "mode.remote": ("These settings belong to the server. Its administrator changes them in %s.",
                    "Ces réglages sont ceux du serveur. Son administrateur les change dans %s."),
    "range": ("From %s to %s. Default: %s.", "De %s à %s. Par défaut : %s."),
    "default": ("Default: %s.", "Par défaut : %s."),
    "none": ("nothing", "rien"),
    "changes": ("Changes to save: %s", "Changements à enregistrer : %s"),
    "failed": ("The settings could not be saved. Details are in the game log.",
               "Les réglages n'ont pas pu être enregistrés. Le détail est dans le journal du jeu."),
    "choice.forest": ("Petrified forest", "Forêt pétrifiée"),
    "choice.crystal": ("Crystal fields", "Champs de cristaux"),
    "choice.abyss": ("The abyss", "L'abîme"),
}

PAGES = {
    "screen": ("My screen", "Mon écran"),
    "adventure": ("Adventure", "Aventure"),
    "world": ("Sky", "Ciel et vol"),
    "creatures": ("Creatures", "Créatures"),
    "jumps": ("Jumps", "Sauts"),
    "rifts": ("Rifts", "Failles"),
    "machines": ("Machines", "Machines"),
    "server": ("Server", "Serveur"),
}

UNITS = {
    "s": ("s", "s"), "min": ("min", "min"), "h": ("h", "h"), "days": ("days", "jours"), "blocks": ("blocks", "blocs"), "times": ("x", "x"),
    "percent": ("%%", "%%"), "cu": ("CU", "UC"), "su": ("SU", "SU"), "ksu": ("kSU.s", "kSU.s"), "speed": ("blocks/s", "blocs/s"),
    "cu_min": ("CU/min", "UC/min"), "cu_s": ("CU/s", "UC/s"), "su_rpm": ("SU/rpm", "SU par tr/min"), "hp": ("HP", "PV"),
}

# section: (name EN, name FR, {option: (name EN, help EN, name FR, help FR[, unit])})
SECTIONS = {
    "menu": ("Screens", "Écrans", {
        "riftTitleScreen": ("The Rift title screen", "Replaces Minecraft's title screen.",
                            "Menu principal de The Rift", "Remplace celui de Minecraft."),
        "riftAdvancements": ("Journey map", "Replaces Minecraft's advancement screen once the journey has begun.",
                             "Carte du voyage", "Remplace l'écran des progrès de Minecraft une fois l'aventure commencée."),
        "nightWakingMap": ("Night waking map", "Draws the map in light on a night sky instead of ink on canvas.",
                           "Carte d'éveil de nuit", "Dessine la carte en lumière sur un ciel de nuit, au lieu d'encre sur toile."),
        "wakingCompass": ("Round map in the corner", "Shown at the top right while you carry the waking map.",
                          "Carte ronde dans le coin", "Affichée en haut à droite tant que tu portes la carte d'éveil."),
    }),
    "town": ("The village", "Le village", {
        "enabled": ("Rebuild the village", "Residents, works, prisoners and attacks. Off: the village always stays in ruins, handy on a shared server. What is done is kept and comes back when turned on again.",
                    "Reconstruire le village", "Habitants, chantiers, prisonniers et attaques. Non : le village reste toujours en ruine, pratique sur un serveur partagé. Ce qui est fait est gardé et revient si on remet Oui."),
    }),
    "invasions": ("Attacks on the village", "Attaques du village", {
        "enabled": ("Attacks", "Off: the current attack stops and the quarters already taken are given back.",
                    "Attaques", "Non : l'attaque en cours s'arrête et les quartiers déjà pris sont rendus."),
        "minMinutes": ("Time between two attacks", "At least this long.", "Temps entre deux attaques", "Au minimum.", "min"),
        "chance": ("Chance of an attack", "Drawn at each dark phase when an attack is possible.",
                   "Chance d'une attaque", "Tirée à chaque phase sombre où une attaque est possible.", "percent"),
        "idleMinutes": ("Idle player", "After this long without doing anything, a player no longer counts: no attack if nobody else is there.",
                        "Joueur inactif", "Après ce temps sans rien faire, un joueur ne compte plus : pas d'attaque s'il n'y a que lui.", "min"),
    }),
    "dungeons": ("Dungeons", "Donjons", {
        "resetHours": ("Rebuild a beaten dungeon", "This long after its first boss is beaten, once nobody is near. What players left inside is lost. 0: never.",
                       "Remettre à neuf un donjon vaincu", "Ce temps après la mort de son premier boss, une fois que personne n'est à côté. Ce que les joueurs y ont laissé est perdu. 0 : jamais.", "h"),
    }),
    "gaze": ("Closed lands", "Terres fermées", {
        "closed": ("Lands closed at first", "Each opens to a player once they have beaten the previous boss.",
                   "Terres fermées au départ", "Chacune s'ouvre à un joueur quand il a battu le boss précédent."),
    }),
    "noFlight": ("Flight in The Rift", "Vol dans The Rift", {
        "players": ("Forbid flight", "Blocks elytra, jetpacks and flight given by other mods. Creative is spared.",
                    "Interdire le vol", "Bloque les élytres, les jetpacks et le vol donné par d'autres mods. Le mode Créatif est épargné."),
        "mounts": ("Forbid flying vehicles", "Those of other mods known to fly.",
                   "Interdire les véhicules volants", "Ceux d'autres mods connus pour voler."),
    }),
    "theRift": ("Ships in The Rift", "Vaisseaux dans The Rift", {
        "groundShips": ("Ground the ships", "No ship can fly there. Wheeled vehicles still drive.",
                        "Clouer les vaisseaux au sol", "Aucun vaisseau ne peut y voler. Les véhicules à roues roulent toujours."),
        "driftingIslands": ("Drifting islets", "Some islets move slowly when a player comes near.",
                            "Îlots qui dérivent", "Certains îlots avancent lentement quand un joueur approche."),
        "driftBlocksPerSecond": ("Speed of the islets", "In the middle of their journey.",
                                 "Vitesse des îlots", "Au milieu de leur trajet.", "speed"),
    }),
    "storms": ("Storms", "Orages", {
        "averageMinutes": ("Time between two storms", "On average, while a player is in The Rift. 0: no storms.",
                           "Temps entre deux orages", "En moyenne, quand un joueur est dans The Rift. 0 : aucun orage.", "min"),
        "minSeconds": ("Shortest storm", "", "Orage le plus court", "", "s"),
        "maxSeconds": ("Longest storm", "", "Orage le plus long", "", "s"),
        "strikeSeconds": ("Time between two strikes", "On average, near each player.",
                          "Temps entre deux éclairs", "En moyenne, près de chaque joueur.", "s"),
        "strikeDamage": ("Damage of a strike", "Within 3 blocks. A heart is 2 points.",
                         "Dégâts d'un éclair", "À moins de 3 blocs. Un cœur vaut 2 points.", "hp"),
        "rechargeCells": ("Lightning fills cells", "Within 4 blocks, on the ground or in a container under the open sky.",
                          "Les éclairs remplissent les cellules", "À moins de 4 blocs, au sol ou dans un coffre à ciel ouvert."),
    }),
    "monsters": ("Hostile creatures", "Créatures hostiles", {
        "healthFactor": ("Health", "", "Vie", "", "times"),
        "damageFactor": ("Damage", "", "Dégâts", "", "times"),
        "maxNearby": ("How many around a player", "In the dark phase, within 64 blocks. Half as many otherwise. 0: none.",
                      "Nombre autour d'un joueur", "Pendant la phase sombre, à 64 blocs à la ronde. Moitié moins sinon. 0 : aucune."),
    }),
    "whales": ("Sky whales", "Baleines des nues", {
        "averageMinutes": ("Time between two visits", "On average, for each player. 0: no whales.",
                           "Temps entre deux visites", "En moyenne, pour chaque joueur. 0 : aucune baleine.", "min"),
    }),
    "gear": ("Tools and armour", "Outils et armures", {
        "vanillaToolWear": ("Wear of Minecraft's tools", "In The Rift. 1: normal wear.",
                            "Usure des outils de Minecraft", "Dans The Rift. 1 : usure normale.", "times"),
        "crystalMendSeconds": ("Crystal gear repairs itself", "One point each time, in The Rift, four times faster in a storm. 0: never.",
                               "Le cristal se répare seul", "Un point à chaque fois, dans The Rift, quatre fois plus vite pendant un orage. 0 : jamais.", "s"),
    }),
    "jumps": ("Anchors and jumps", "Ancres et sauts", {
        "rangeLimit": ("Maximum range", "In Overworld blocks. 0: no limit.", "Portée maximale", "En blocs de l'Overworld. 0 : aucune limite.", "blocks"),
        "cooldownSeconds": ("Cooldown", "Wait of a ship between two jumps.", "Temps de recharge", "Attente d'un vaisseau entre deux sauts.", "s"),
        "anchorSpacing": ("Spacing of anchors", "Minimum distance between two anchors of the same dimension.",
                          "Écart entre les ancres", "Distance minimale entre deux ancres d'une même dimension.", "blocks"),
        "allowedDimensions": ("Dimensions open to jumps", "Identifiers separated by commas. Add modded dimensions here.",
                              "Dimensions ouvertes aux sauts", "Identifiants séparés par des virgules. Ajoute ici celles d'autres mods."),
        "endDragonRadius": ("Dragon's domain", "In the End, anchors closer than this to the centre stay off while the dragon lives. 0: never.",
                            "Domaine du dragon", "Dans l'End, les ancres plus proches du centre restent éteintes tant que le dragon vit. 0 : jamais.", "blocks"),
    }),
    "cost": ("Cost of a jump", "Prix d'un saut", {
        "base": ("Base cost", "Paid by every jump.", "Prix de base", "Payé à chaque saut.", "cu"),
        "blocksPerUnit": ("Distance per CU", "", "Distance par UC", "", "blocks"),
        "fullPriceDistance": ("Full price up to", "Beyond it, the cost grows more and more slowly.",
                              "Plein tarif jusqu'à", "Au-delà, le prix augmente de moins en moins vite.", "blocks"),
        "maxCost": ("Maximum cost", "96 CU is one generator full of plain cells.",
                    "Prix maximal", "96 UC, c'est un générateur plein de cellules simples.", "cu"),
        "shipSizeDivisor": ("Ship size that doubles the cost", "The lower, the more large ships pay.",
                            "Taille de vaisseau qui double le prix", "Plus c'est bas, plus les gros vaisseaux paient.", "blocks"),
        "crossDimension": ("Changing dimension", "Multiplies the cost.", "Changement de dimension", "Multiplie le prix.", "times"),
        "connector": ("Docking at the arrival", "Multiplies the cost of a jump to a connector anchor.",
                      "Amarrage à l'arrivée", "Multiplie le prix d'un saut vers une ancre connecteur.", "times"),
    }),
    "charge": ("Charging the generator", "Charge du générateur", {
        "stress": ("Least stress while charging", "The generator takes more if the network can supply it, and charges faster.",
                   "Stress minimal pendant la charge", "Le générateur en prend plus si le réseau peut le fournir, et charge plus vite.", "su"),
        "energyBase": ("Base energy", "The higher, the longer the charge.", "Énergie de base", "Plus c'est haut, plus la charge est longue.", "ksu"),
        "energyShipDivisor": ("Ship size that doubles the energy", "The lower, the longer large ships charge.",
                              "Taille de vaisseau qui double l'énergie", "Plus c'est bas, plus les gros vaisseaux chargent longtemps.", "blocks"),
        "shortJump": ("Share of a very short jump", "Part of the base energy asked by a jump of a few blocks.",
                      "Part d'un saut très court", "Part de l'énergie de base demandée par un saut de quelques blocs.", "times"),
        "longJump": ("Longest jumps, at most", "Multiplies the base energy. It grows with the distance.",
                     "Sauts les plus longs, au plus", "Multiplie l'énergie de base. Elle augmente avec la distance.", "times"),
        "minSeconds": ("Shortest charge", "Even with a lot of rotation: time to sit down.",
                       "Charge la plus courte", "Même avec beaucoup de rotation : le temps de s'asseoir.", "s"),
    }),
    "rifts": ("Rifts of the ships", "Failles des vaisseaux", {
        "openSeconds": ("Opening time", "The ship must cross the rift before it closes.",
                        "Durée d'ouverture", "Le vaisseau doit traverser la faille avant qu'elle se referme.", "s"),
        "pullSpeed": ("Pull", "Speed at which the rift draws the ship in. 0: the pilot crosses it alone.",
                      "Aspiration", "Vitesse à laquelle la faille attire le vaisseau. 0 : le pilote la traverse seul.", "speed"),
        "sizeScale": ("Size", "", "Taille", "", "times"),
        "defaultColor": ("Colour", "Written #RRGGBB. For dimensions without a colour of their own.",
                         "Couleur", "Écrite #RRGGBB. Pour les dimensions sans couleur à elles."),
        "dimensionColors": ("Colour per dimension", "dimension=#RRGGBB, separated by commas.",
                            "Couleur par dimension", "dimension=#RRGGBB, séparées par des virgules."),
        "lethalRift": ("Deadly rift", "Kills whoever crosses it without sitting in a seat of the ship.",
                       "Faille mortelle", "Tue quiconque la traverse sans être assis dans un siège du vaisseau."),
    }),
    "naturalRifts": ("Natural rifts", "Failles naturelles", {
        "enabled": ("Natural rifts", "They open near players and pull them into The Rift.",
                    "Failles naturelles", "Elles s'ouvrent près des joueurs et les aspirent vers The Rift."),
        "requireDragon": ("Only after the dragon", "The Ender Dragon must have been beaten once.",
                          "Seulement après le dragon", "Le dragon de l'End doit avoir été vaincu une fois."),
        "averageMinutes": ("Time between two rifts", "On average, for each player.",
                           "Temps entre deux failles", "En moyenne, pour chaque joueur.", "min"),
        "minDistanceFromSpawn": ("Distance from spawn", "None opens closer than this.",
                                 "Distance du point de départ", "Aucune ne s'ouvre plus près.", "blocks"),
        "dimensions": ("Dimensions where they open", "Identifiers separated by commas.",
                       "Dimensions où elles s'ouvrent", "Identifiants séparés par des virgules."),
        "lifetimeSeconds": ("Opening time", "", "Durée d'ouverture", "", "s"),
        "pullRadius": ("Reach of the pull", "0: the rift pulls nobody.", "Portée de l'aspiration", "0 : la faille n'attire personne.", "blocks"),
    }),
    "passage": ("Crossing", "Traversée", {
        "minimumSeconds": ("Shortest crossing", "Longer if the arrival world is still loading.",
                           "Traversée la plus courte", "Plus longue si le monde d'arrivée charge encore.", "s"),
        "secondsPerThousandBlocks": ("Extra time per 1,000 blocks", "", "Temps en plus par 1 000 blocs", "", "s"),
        "maximumSeconds": ("Longest crossing", "", "Traversée la plus longue", "", "s"),
    }),
    "shipwreck": ("Shipwrecks", "Naufrages", {
        "enabled": ("Shipwrecks", "Once the dragon is dead, a jump can end on the crash island of The Rift.",
                    "Naufrages", "Une fois le dragon mort, un saut peut finir sur l'île de crash de The Rift."),
        "baseChance": ("Starting chance", "Shared by all the ships.", "Chance de départ", "Commune à tous les vaisseaux.", "percent"),
        "chancePerJump": ("Added by each jump", "", "Ajoutée par chaque saut", "", "percent"),
        "maxChance": ("Maximum chance", "", "Chance maximale", "", "percent"),
        "offlineDays": ("Wait for a disconnected castaway", "In real days. Until then, no other shipwreck can happen.",
                        "Attente d'un naufragé déconnecté", "En jours réels. D'ici là, aucun autre naufrage ne peut arriver.", "days"),
    }),
    "machines": ("Rift machines", "Machines de faille", {
        "condenserAmbientPerMinute": ("Free flow of the condenser", "In The Rift.", "Flux gratuit du condensateur", "Dans The Rift.", "cu_min"),
        "condenserCrystalFieldsFactor": ("In the crystal fields", "Multiplies this free flow.",
                                         "Dans les champs de cristaux", "Multiplie ce flux gratuit.", "times"),
        "condenserBurnPerSecond": ("Flow of a fuel", "", "Flux d'un combustible", "", "cu_s"),
        "conduitTier1PerSecond": ("Throughput of tier 1 conduits", "", "Débit des conduits de niveau 1", "", "cu_s"),
        "conduitTier2PerSecond": ("Throughput of tier 2 conduits", "", "Débit des conduits de niveau 2", "", "cu_s"),
        "conduitTier3PerSecond": ("Throughput of tier 3 conduits", "", "Débit des conduits de niveau 3", "", "cu_s"),
        "drillBase": ("Drill: cost per block", "", "Foreuse : prix par bloc", "", "cu"),
        "drillPerHardness": ("Drill: cost of hardness", "Added per point of hardness of the block.",
                             "Foreuse : prix de la dureté", "Ajouté par point de dureté du bloc.", "cu"),
        "createRecipeEnergy": ("Cost of Create's recipes", "In the rift machines.",
                               "Prix des recettes de Create", "Dans les machines de faille.", "times"),
        "converterSuSeconds": ("Converters: value of 1 CU", "During one second, before the loss.",
                               "Convertisseurs : valeur d'une UC", "Pendant une seconde, avant la perte.", "su"),
        "converterLoss": ("Converters: loss", "Each way.", "Convertisseurs : perte", "Dans chaque sens.", "percent"),
    }),
    "charger": ("Cell charger", "Chargeur de cellules", {
        "unitsPerDust": ("Charge given by one dust", "", "Charge donnée par une poussière", "", "cu"),
        "secondsPerUnit": ("Time per CU", "At 128 rpm. Faster rotation shortens it.",
                           "Temps par UC", "À 128 tr/min. Une rotation plus rapide le raccourcit.", "s"),
        "stressPerRpm": ("Stress", "", "Stress", "", "su_rpm"),
    }),
    "flywheel": ("Flywheels", "Volants d'inertie", {
        "storagePerMass": ("Storage per mass", "", "Réserve par masse", "", "ksu"),
        "outputPerMass": ("Output per mass", "", "Puissance par masse", "", "su"),
        "maxMasses": ("Maximum masses", "Around one bearing.", "Nombre maximal de masses", "Autour d'un palier."),
    }),
    "crashIsland": ("Crash Island", "Île de crash", {
        "protected": ("Nobody builds there", "Players neither place nor break blocks there. Ores, crystals, crops and plants can still be gathered. Creative is spared.",
                      "Interdire d'y construire", "Les joueurs n'y posent et n'y cassent aucun bloc. Minerais, cristaux, cultures et plantes se récoltent toujours. Le mode Créatif est épargné."),
    }),
    "protection": ("Protected areas", "Zones protégées", {
        "respectClaims": ("Respect claims", "No ship arrives in a claimed area where its owner may not build.",
                          "Respecter les terrains revendiqués", "Aucun vaisseau n'arrive là où son propriétaire n'a pas le droit de construire."),
        "checkSpawnProtection": ("Respect spawn protection", "The one set on the server.",
                                 "Respecter la protection du départ", "Celle réglée sur le serveur."),
        "opsBypass": ("Operators go through", "Protections do not stop them.",
                      "Les opérateurs passent", "Les protections ne les arrêtent pas."),
    }),
    "debug": ("Development", "Développement", {
        "testCommands": ("Test commands", "For operators of level 4. Leave it off on a real server.",
                         "Commandes de test", "Pour les opérateurs de niveau 4. À laisser sur Non sur un vrai serveur."),
    }),
}


def declared():
    """Options of the three config classes, in the form section.key."""
    found = []
    for file in ("dimension/MenuConfig.java", "dimension/DimensionConfig.java", "navigation/RiftConfig.java"):
        path = []
        for word in re.finditer(r'\.push\("(\w+)"\)|\bpop\(\)|\.define\w*\(\s*"(\w+)"(\s*\+\s*tier\s*\+\s*"(\w+)")?', (JAVA / file).read_text("utf-8")):
            if word[1]:
                path.append(word[1])
            elif word[2]:
                keys = [f"{word[2]}{i}{word[4]}" for i in (1, 2, 3)] if word[3] else [word[2]]
                found += [".".join(path + [key]) for key in keys]
            else:
                path.pop()
    return found


def main():
    texts = {f"settings.therift.{key}": value for key, value in SCREEN.items()}
    texts.update({f"settings.therift.page.{key}": value for key, value in PAGES.items()})
    texts.update({f"settings.therift.unit.{key}": value for key, value in UNITS.items()})
    known = set()
    for section, (en, fr, options) in SECTIONS.items():
        texts[f"settings.therift.section.{section}"] = (en, fr)
        for key, line in options.items():
            known.add(f"{section}.{key}")
            base = f"settings.therift.option.{section}.{key}"
            texts[base] = (line[0], line[2])
            texts[base + ".help"] = (line[1], line[3])
            if len(line) > 4:
                assert line[4] in UNITS, line[4]
                texts[base + ".unit"] = (line[4], line[4])
    for i, lang in enumerate(("en_us", "fr_fr")):
        path = ASSETS / f"lang/{lang}.json"
        old = json.loads(path.read_text("utf-8"))
        old = {key: value for key, value in old.items() if not key.startswith("settings.therift.")}
        old.update({key: value[i] for key, value in texts.items()})
        path.write_text(json.dumps(old, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    # the icon is drawn in Blockbench: only copied here
    model = json.loads((ROOT / "blockbench/menu/settings_button.bbmodel").read_text("utf-8"))
    for texture in model["textures"]:
        (ASSETS / "textures/gui/title" / texture["name"]).write_bytes(base64.b64decode(texture["source"].split(",", 1)[1]))
    options = declared()
    print(len(options), "options,", len(texts), "texts")
    for name in options:
        if name not in known:
            print("  without a text here:", name)
    for name in sorted(known - set(options)):
        print("  text without an option:", name)


main()
