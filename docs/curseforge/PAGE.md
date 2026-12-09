# Page CurseForge : Create: Rift Navigator 0.5.0-beta

Tout ce qu'il faut pour remplir la page à la main sur https://authors.curseforge.com (rien n'est publié).
Les champs à copier sont en anglais, les notes pour Luc en français.

## 1. Création du projet

| Champ | Valeur |
| --- | --- |
| Game | Minecraft |
| Class | Mods |
| Name | `Create: Rift Navigator` |
| Summary | `Rifts for your Create: Aeronautics airships: build dimensional anchors and jump your ship to them, across any distance or dimension.` |
| Main category | Technology |
| Additional categories | Transportation, Dimensions, Server Utility |
| License | MIT License |
| Logo | `docs/curseforge/logo.png` (512 × 512, carré) |
| Source | `https://github.com/LGARRABOS/Rift-Navigator-create` |
| Issues | `https://github.com/LGARRABOS/Rift-Navigator-create/issues` |

Note : si CurseForge propose une catégorie dédiée aux addons Create, l'ajouter aussi.

## 2. Description (éditeur en mode Markdown)

```markdown
# Create: Rift Navigator

**An addon for Create and Create: Aeronautics that lets your airships jump through rifts.**

Place a **dimensional anchor** on the ground and engrave an **anchor key** on it. Teach the key to your airship's
**navigation console**, load rift cells into the **rift generator** and spin it up with Create rotation. When the
charge is complete, the **rift emitter** tears a rift open in front of the ship: fly through it, cross the subspace
and come out above the anchor with your momentum, in this dimension or another one.

Stay seated: whatever stands on deck is torn apart by the crossing.

## Features

- **Dimensional anchors**: tier 1 (same dimension) and tier 2 (reachable from every dimension). Public or private,
  with a list of allowed ships. A scan preview shows the arrival zone before you place one.
- **Mothership anchors** that ride on an airship: daughter ships jump straight to their mothership.
- **Rift connectors** and **connector anchors**: the arriving ship docks itself automatically.
- **Navigation console** with a radar, the list of known anchors, the jump cost and a fleet tab to link, unlink and
  recall daughter ships.
- **Energy**: rift ore in the End, rift dust, rift cells and reinforced cells, a kinetic cell charger, and flywheel
  bearings to store rotation. The jump cost depends on distance, ship size and dimension change.
- **Visible rifts**: a beam, a real tear in the sky, a short trip through subspace and an arrival rift above the
  anchor, coloured by destination dimension. Players near the anchor are warned that a ship is coming.
- **Dangerous crossings**: anything standing on deck dies, unless seated or protected by a tier 3 emitter.
- **Create-styled screens**, **Ponder scenes** for the main machines, French and English translations.

## Server friendly

- Ships cannot arrive in protected zones: spawn protection, world border, Open Parties and Claims, and any claim mod
  that cancels block placement.
- A snapshot of the ship is saved before every jump (`/rift snapshot list | restore | forget`).
- Range, cooldown, costs and rift behaviour are configurable in `config/riftnavigator-server.toml`.
- A blocked arrival sends the ship back home and refunds its cells.

## Requirements

| Mod | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.247 or newer |
| Create | 6.0.10 or newer |
| Create: Aeronautics (includes Simulated) | 1.3.0 or newer |
| Sable | 2.0.6 to 2.x |
| Dimensional Sable | 1.1.0 or newer |

## Optional integrations

| Mod | What it adds |
| --- | --- |
| JEI | Cell charging recipes, key copying, information pages |
| Jade | Tooltips for every machine, including why a jump is refused |
| CC: Tweaked | Peripherals for the console, generator, anchors and flywheel, plus a `rift_jump` event |
| Create Display Link | Seven display sources: destination, jump status, anchors, charge, cells, anchor code, flywheel |
| Open Parties and Claims | Ships cannot arrive in claims where their owner may not build |

## Beta

This is the first public release. Please report bugs (with `logs/latest.log`) on the
[issue tracker](https://github.com/LGARRABOS/Rift-Navigator-create/issues). Make a backup of your world before
trying it in survival.

## Credits

Built on Create (Simibubi and the Create team), Create: Aeronautics and Simulated (the Simulated Team), Sable
(RyanHCode) and Dimensional Sable. Not affiliated with any of them.

## Development

Designed and tested by Magickblack. The code, textures and models were written with the help of an AI assistant
(Claude, by Anthropic). Source code on [GitHub](https://github.com/LGARRABOS/Rift-Navigator-create), MIT licence.
```

Note sur la dernière section : CurseForge liste « AI Misleading Content Disclosure » dans ses motifs de modération,
sans règle détaillée publiée. Le plus sûr est de le dire clairement ; à toi de garder, reformuler ou retirer.

## 3. Fichier à envoyer

| Champ | Valeur |
| --- | --- |
| Fichier | `riftnavigator-1.21.1-0.5.0-beta.jar` (dans `build/libs`) |
| Display name | `Create: Rift Navigator 0.5.0-beta` |
| Release type | Beta |
| Game versions | 1.21.1 |
| Mod loader | NeoForge |
| Java | Java 21 |
| Environment | Client and Server |

Relations (onglet « Related projects » du fichier) :

| Projet CurseForge | Type |
| --- | --- |
| Create | Required dependency |
| Create: Aeronautics | Required dependency |
| Sable | Required dependency |
| Dimensional Sable | Required dependency |
| Just Enough Items (JEI) | Optional dependency |
| Jade | Optional dependency |
| CC: Tweaked | Optional dependency |
| Open Parties and Claims | Optional dependency |

À vérifier au moment de l'envoi : que Sable et Dimensional Sable existent bien sur CurseForge (sinon l'indiquer
seulement dans la description, comme c'est déjà fait dans le tableau Requirements).

Changelog du fichier :

```markdown
First public beta.

- Jump engine: moves a Sable airship, its passengers and seated players between positions and dimensions.
- Dimensional anchors (tier 1 and 2), mothership anchors, rift connectors and connector anchors with automatic docking.
- Navigation console with radar and fleet tab, rift generator, emitters (tier 1 to 3).
- Visible rifts, subspace transit, lethal crossings for anything not seated.
- Rift ore, dust, cells, kinetic cell charger, flywheel bearings; Create recipes.
- Protected zones (spawn, world border, claim mods, Open Parties and Claims), ship snapshots before every jump.
- Optional JEI, Jade, CC: Tweaked and Create Display Link integrations; Ponder scenes; English and French.

Full changelog: https://github.com/LGARRABOS/Rift-Navigator-create/blob/main/CHANGELOG.md
```

## 4. Captures (galerie)

Prêtes dans `docs/curseforge/screenshots` (recadrées depuis tes captures de test, sans minicarte ni barre) :

1. `01_rift_between_ships.png` : une faille ouverte entre deux dirigeables.
2. `02_generator_jade.png` : le générateur sur le pont avec l'infobulle Jade.
3. `03_deck_machines.png` : générateur, émetteur, chargeur et lanternes sur le pont.

Captures qui manquent encore et qui vendraient le mieux le mod (F1 pour cacher l'interface, sans JourneyMap) :

1. Un dirigeable qui traverse la faille, vu de côté (la photo de couverture idéale).
2. L'arrivée : la faille au-dessus d'une ancre, avec le paysage du Nether ou de l'End.
3. L'écran de la console de navigation (radar et liste des ancres).
4. Le sous-espace pendant le transit.
5. Une ancre dimensionnelle posée au sol, avec sa clé gravée en main.
6. Un vaisseau-mère avec un vaisseau fille amarré sur un connecteur.
7. Une scène Ponder (générateur), pour montrer que le mod s'apprend en jeu.

## 5. Avant d'envoyer

- La branche `main` sur GitHub n'a que le jalon 1 : tout le reste est sur `claude/project-thread-xjlrng`. Les liens
  « Source » et « Full changelog » de la page pointent vers `main`, il faut donc fusionner la branche dans `main`
  avant de publier (ou changer les liens).
- Le jar a été compilé depuis l'état actuel du dossier (logo compris) ; recompiler si le code change d'ici là.
