# Outils de test du donjon

Copie des outils de `C:\Users\garra\work` (chemins Windows à adapter ailleurs). Rien ici n'entre dans le jar.
`DungeonBot.java.txt` : faux joueur (`/dbot`), à copier en `src/main/java/fr/luc/therift/dev/DungeonBot.java` dans une copie du projet, jamais dans le dépôt.
`lance.sh <monde>` : compile et lance le serveur (RCON 25575). `gen.sh <x> <z> <monde> <orientation>` : génère un donjon et contrôle les accès.
Graine 2026 : donjons 856 4760 (orientation 6), -696 -3064 (3), 4888 -1128 (1).
`t30.py` : énigme du temple ; `t31.py` : forge ; `t40.py <x> <z> <combats>` : combat complet, un seul lancement du script par démarrage du serveur.
`t41.py <dg.log> <x> <z> <distance> <enigmes 0/1> <duree> [joueurs] [distance ensuite]` : dernière phase, souffle, énigmes hors délai ; chemins relatifs, marche partout.
`/dbot cam` : support de caméra qui suit le combat, à regarder avec `/spectate` depuis un vrai client. `/dbot mode <resout> <se cache>`.
`t42.py <dg.log> <x> <z>` : charge contre un encadrement (`/dbot wall`), sans dégât, puis contre les piliers. `puits.js` (après `extrait.py`) : du sol du puits à la grande porte sans sauter.
