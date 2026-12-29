# Visuels de promotion

Images finies : `docs/promo`. Tout est redessiné avec les vrais modèles, textures et code du mod, donc rien n'est à retoucher à la main.

1. `objets.js` (`node objets.js ship|a|b|c|d`) : dirigeable et îles. Se lance dans un dossier qui contient aussi les fichiers de `blockbench/faille`.
2. `faille.js` : la faille, avec le vrai `RiftMesh` (par `blockbench/faille/apercu/Dump.java`). Faille des visuels : `node faille.js riftd 1500 2100 38 6 78 58 3 3.2` (avec la vitre brisée, sert aussi de cadre), puis `NU=1 node faille.js rift_nu ...` avec les mêmes nombres (sans vitre), et `NU=1 MONDE=1 node faille.js rift_monde ...` (sans vitre, ouverte sur le monde normal : celle des images).
3. `elem.py` (`python3 elem.py profil|troisq|saut|face|logo`) : baleine et logo texte. Lui et les précédents écrivent dans `sp/`.
4. `visuels.py <nom> ...` : compose les images dans `out/` ; les noms sont dans la table `F`. `compo.py` : fond, lueurs, placement.

Les chemins des fichiers .js (dépôt, textures de Minecraft et de Create, liste des bibliothèques Java `cp.txt`) sont à adapter. Il faut numpy et Pillow.
Si la faille change : relancer `faille.js` puis `visuels.py`.

## Écran des succès (`succes/`)

`reels.js` découpe le temple, le village, les récifs et la forêt dans leurs vrais blocs (`reel.js` lit les tuiles de l'île de départ, `mca.js` un monde sauvegardé, `decoupe.js` taille l'île) ; `iles.js` ne dessine plus que l'île inconnue ; `prev.py` les compose, `textures.py <dépôt>` écrit les images du jeu dans `textures/gui/journey`. `ecran.py` : la maquette. Mêmes fichiers voisins que pour les visuels. Après une retouche du temple ou du village : `node reels.js temple village`, `prev.py`, `textures.py`.
