# Outils de test du donjon

Copie des outils de `C:\Users\garra\work` (chemins Windows à adapter ailleurs). Rien ici n'entre dans le jar.
`DungeonBot.java.txt` : faux joueur (`/dbot`), à copier en `src/main/java/fr/luc/therift/dev/DungeonBot.java` dans une copie du projet, jamais dans le dépôt.
`lance.sh <monde>` : compile et lance le serveur (RCON 25575). `gen.sh <x> <z> <monde> <orientation>` : génère un donjon et contrôle les accès.
Graine 2026 : donjons 856 4760 (orientation 6), -696 -3064 (3), 4888 -1128 (1).
`t30.py` : énigme du temple ; `t31.py` : forge ; `t40.py <x> <z> <combats>` : combat complet, un seul lancement du script par démarrage du serveur.
`t41.py <dg.log> <x> <z> <distance> <enigmes 0/1> <duree> [joueurs] [distance ensuite]` : dernière phase, souffle, énigmes hors délai ; chemins relatifs, marche partout.
`/dbot cam` : support de caméra qui suit le combat, à regarder avec `/spectate` depuis un vrai client. `/dbot mode <resout> <se cache>`.
`t42.py <dg.log> <x> <z>` : charge contre un encadrement (`/dbot wall`), sans dégât, puis contre les piliers. `puits.js` (après `extrait.py`) : du sol du puits à la grande porte sans sauter.
`t43.py <dg.log> <x> <z> avant|apres|relance|gagne` : bibliothèque, filons, escalier des cryptes. `t44.py <dg.log> <x> <z> <distance> <coupe les bobines 0/1> <duree> [joueurs] [refaire]` : match retour (après `t43.py apres`). `escalier.js` (après `extrait.py`) : des cryptes à l'atelier sans sauter.
`t45.py <dg.log> <x> <z>` : seconde énigme ratée puis réussie. `coins.py <x> <z>` (joueur dans l'atelier) : orientation des bobines et du levier. `etats.py <x> <z> <duree>` : états des blocs de l'atelier, en parallèle de `t44.py`. Après une victoire, `escalier.js` doit donner la mine accessible.
`t46.py <dg.log> <x> <z> [rebuild]` : les quatre salles d'apprentissage (porte, erreur, réussite, levier) ; à lancer sur un donjon où elles ne sont pas encore réussies.
- `t47.py <dg.log> <cx> <cz> <joueurs> <duree s>` : dernière phase du match retour seulement (golems chargés, bobines, victoire).
- `t48.py <dg.log> <cx> <cz>` : déconnexion et retour en plein combat chez les deux Gardiens ; `/dbot spots` contrôle les points de retour sur 40 plans.
- `t50.py <dg.log> <cx> <cz> [rebuild]` : salle du golem (porte qui se ferme, mort, départ, piliers) ; à relancer après un `rebuild`.
- `t51.py <cx> <cz>` : après la victoire, le tombeau ne s'ouvre qu'au clic ; ensuite `extrait.py` puis `escalier.js`. `portique.js <image>` : entrée du grand escalier.
- `t52.py <cx> <cz> [skip] [garde]` : bibliothèque derrière l'arène, fermée avant la victoire, ouverte après.
- `t53.py` : planeur et grappin posés dans leur emplacement Curios de quatre façons, en survie et en créatif (16 cas).
- `t54.py <cx> <cz> [escalier|pres|coin|mur]` : la grande porte attend d'être regardée ; donjon remis à neuf avant (`/rift dungeon rebuild`).
- `dessous.py <monde> <cx> <cz> <image> [rayon]` : relief du dessous de l'île et falaises ; `dessous_vue.js` : vue en perspective, avant et après.
- `lumiere.js x0 y0 z0 x1 y1 z1` : lumière au sol d'une salle, après `extrait.py`.
- `grandescalier.js` : coupe du grand escalier et hauteur libre au-dessus des marches, après `extrait.py`.
- `t49.py <cx> <cz> [couloir]` : monstres qui reculent pendant que l'œil parle, grappin éteint dans chaque partie du donjon.
- `t55.py <dg.log> <x> <z>` : rebuild sur un monde neuf, durée et plus long blocage du serveur.
- `t56.py <cx> <cz>` : leviers et quatre grilles de tuyaux du temple, jusqu'à l'ouverture.
- `t41.py` et `t44.py` affichent aussi `masque` : points touchés hors du rouge pendant le souffle (doit rester à 0).
