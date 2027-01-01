# The Rift : guide des testeurs

*Version du 27 décembre 2026.*

Tu importes un petit pack une seule fois, puis le jeu télécharge tout seul les mods et leurs mises à jour. Une fois sur le serveur, le **menu de test** t’emmène partout en un clic.

## Ce qu’il te faut

- **Un compte Minecraft Java officiel.** Le serveur refuse les autres comptes.
- **Un lanceur** : CurseForge, Prism Launcher ou l’application Modrinth.
- **Le pack**, à télécharger ci-dessous selon ton lanceur.
- **Le mot de passe du serveur**, à demander à l'équipe.

| Ton lanceur | Pack à télécharger |
| --- | --- |
| CurseForge | [The-Rift-test-CurseForge.zip](https://github.com/The-Useless-Team/Rift-Navigator-create/raw/main/docs/guide-testeurs/packs/The-Rift-test-CurseForge.zip) (14 Mo) |
| Prism Launcher ou Modrinth | [The-Rift-test.mrpack](https://github.com/The-Useless-Team/Rift-Navigator-create/raw/main/docs/guide-testeurs/packs/The-Rift-test.mrpack) (1 Ko) |

Le fichier `.mrpack` est tout petit, c’est normal : le lanceur télécharge le reste.

Le pack contient déjà la bonne version du jeu (Minecraft 1.21.1 avec NeoForge) et l’adresse du serveur. Tu n’as aucun mod à chercher toi-même.

## 1. Installer le pack

Suis seulement la partie de ton lanceur. Ne décompresse pas le fichier.

### CurseForge

1. Ouvre CurseForge et choisis **Minecraft**.
2. Clique sur **Create Custom Profile**, puis sur **Import**. Selon la version, le bouton **Import** est directement visible.
3. Choisis le fichier `The-Rift-test-CurseForge.zip` téléchargé plus haut.
4. Attends la fin de l’installation, puis clique sur **Play**.

### Prism Launcher

1. Clique sur **Add Instance**, puis sur **Import** dans la colonne de gauche.
2. Clique sur **Browse**, choisis le fichier `The-Rift-test.mrpack` et valide avec **OK**.
3. Lance la nouvelle instance.

### Application Modrinth

1. Crée une instance avec le bouton **+**.
2. Choisis **Upload a modpack**, puis le fichier `The-Rift-test.mrpack`.
3. Lance la nouvelle instance.

Si ton PC a 16 Go de mémoire ou plus, donne environ 6 Go au jeu. Dans CurseForge, ce réglage est dans **Profile Options**, sous **Custom RAM Allocation** ([aide de CurseForge](https://blog.curseforge.com/how-to-allocate-more-ram-to-minecraft/)).

## 2. Te connecter la première fois

Le jeu se lance deux fois : la première pour télécharger les mods, la seconde pour jouer.

### Télécharger les mods

1. Dans **Multijoueur**, rejoins le serveur **The Rift - test**, déjà dans la liste.
2. Un écran d’avertissement s’affiche. Il est normal : The Rift n’est pas encore publié, donc aucun site ne peut le reconnaître.
3. Vérifie qu’**un seul fichier** est listé et que son nom commence par `therift` (repère 1).
4. Coche la case (repère 2), puis clique sur le bouton rouge (repère 3).

![Écran MODPACK INSTALL avec trois repères : fichier therift, case à cocher, bouton rouge de téléchargement](images/telechargement.png)

*Vraie capture, en anglais, avec des repères ajoutés. Les textes sont en français si ton jeu est en français. La date dans le nom du fichier change à chaque version.*

L’avertissement est utile : si un autre fichier apparaît dans la liste, annule et préviens l'équipe.

Le téléchargement dépasse 100 Mo. Tu reçois The Rift, Create, Create: Aeronautics, Sable, Dimensional Sable, Curios, JEI, Jade, JourneyMap, CC: Tweaked, Open Parties and Claims et Distant Horizons.

Distant Horizons affiche les îles lointaines. Au loin, le décor apparaît en gros blocs, puis s’affine. Il est déjà réglé, et ses réglages sont remis à chaque lancement pour que tous les testeurs jouent dans les mêmes conditions.

### Relancer et entrer

1. Quand le jeu annonce que le modpack est téléchargé, clique sur **Oui, fermer le jeu**.
2. Relance le jeu depuis ton lanceur et rejoins de nouveau **The Rift - test**.
3. Appuie sur **T**, puis écris `/password` suivi d’un espace et du mot de passe.

![Écran titre de The Rift](images/ecran-titre.jpg)

*Après le redémarrage, tu dois voir cet écran titre. Image dessinée avec le code du mod, pas une capture du jeu.*

Tu as 90 secondes pour donner le mot de passe, et tu ne peux pas bouger avant. Il n’est demandé qu’une fois par compte. Après cinq erreurs, il faut attendre 10 minutes.

## 3. Premiers pas

Tu arrives dans une petite salle. Clique sur le cristal **Entrer dans The Rift** pour rejoindre le **Relais des testeurs**, un îlot sans danger au-dessus de l’île de crash.

![L'îlot du Relais des testeurs, avec son grand cristal, ses terrasses et son ponton](images/relais.jpg)

*Le Relais des testeurs. Aperçu dessiné avant les derniers ajouts : quelques bornes manquent.*

À ta première arrivée, tu reçois une armure, des armes, des outils, de la nourriture, un planeur et un grappin. Tu gardes ton inventaire quand tu meurs.

Sur l’îlot, clique sur un bloc lumineux pour voyager ou changer d’équipement. Chaque terrasse correspond à un biome. Au bout du ponton, saute dans le vide pour essayer le planeur : l’équipement est déjà en place.

## 4. Le menu de test

Prends la boussole **Menu de test**, dans la dernière case de ta barre, et clique. La commande `/menu` ouvre la même fenêtre. La première case de chaque ligne indique son thème.

![Le menu de test : six lignes de boutons numérotés, avec le nom de chaque bouton en dessous](images/menu.png)

*Les boutons du menu, ligne par ligne. Dessin, pas une capture du jeu.*

| Bouton | Ce qu’il fait |
| --- | --- |
| Relais, Village | T’emmène à l’îlot des testeurs ou à la colonie des naufragés |
| Vie et nourriture | Te soigne, te nourrit et retire les effets |
| Survie / créatif | Change ton mode de jeu |
| Ouvrir tous les biomes, Refermer les biomes | L’œil te laisse passer partout, ou te surveille de nouveau |
| Cristal, Écorce, Écorce enchantée | Donne un équipement complet. **Il remplace ton inventaire.** |
| Épée de test | Tue les monstres ordinaires en un coup |
| Visiter le biome, Autre île | T’emmène sur une île du biome, puis sur une autre |
| Entrée, Temple | T’emmène au pied du donjon ou à son énigme centrale |
| Premier Gardien, Deuxième Gardien | T’emmène devant le combat. Le deuxième compte le premier comme battu. |
| Refaire le combat | Remet les deux Gardiens en place |
| Refaire le donjon | Remet tout le donjon à neuf en une minute environ |

**Deuxième Gardien**, **Refaire le combat** et **Refaire le donjon** demandent un second clic dans les 10 secondes.

⚠️ Il n’y a qu’un donjon pour tout le monde. Préviens les autres avant de le refaire : ceux qui sont dedans sont renvoyés au relais.

Le départ vers une île est presque immédiat si elle est prête. Sinon, attends que le jeu t’y emmène. Si un pourcentage s’affiche, un second clic sur le même bouton te fait partir tout de suite.

## 5. Quoi tester

Reste en **survie** pour ces essais. En créatif, les boss ne te blessent pas et l’œil t’ignore.

### Le village

Clique sur **Village** et explore la colonie, installée dans la carcasse d’un dirigeable géant. Cherche les passages bloqués, les trous et les endroits trop sombres.

![Le village dans la carcasse du dirigeable, vu du dehors et du dedans](images/village.jpg)

*Le village, dehors et dedans. Images de la maquette, pas des captures du jeu.*

### Les biomes

Clique sur **Visiter le biome** pour les récifs, la forêt pétrifiée, les champs de cristaux et l’abîme. **Autre île** t’en montre une différente. Regarde le paysage, les ruines et les créatures.

![À gauche les récifs et leur mer violette, à droite les pics roses et bleus des champs de cristaux](images/biomes.jpg)

*À gauche, les récifs (maquette). À droite, les champs de cristaux (capture du jeu).*

### L’œil

Clique d’abord sur **Refermer les biomes**, puis va vers la forêt, les cristaux ou l’abîme au planeur. L’œil s’ouvre dans le ciel et te laisse environ 10 secondes pour repartir. Si tu restes, il te renvoie sur une autre île, sans dégâts ni perte.

![Un grand œil violet à pupille verticale, ouvert dans le ciel](images/oeil.png)

*L’œil grand ouvert. Dessin, pas une capture du jeu.*

N’utilise pas **Visiter le biome** pour cet essai : ce bouton t’ouvre le biome.

### Le donjon de la forêt

1. Clique sur **Entrée** et cherche les quatre quartiers. Chacun cache un levier.
2. Au **Temple**, tourne les tuyaux pour relier les quatre lignes et ouvrir la grande porte.
3. Affronte le **Premier Gardien**. Au sol, une zone rouge devient dangereuse quand elle est pleine.
4. Pour le **Deuxième Gardien**, prends l’**Écorce enchantée**. Il est bien plus fort.

![Le temple du donjon, avec la grande porte au fond](images/temple.jpg)

*Le temple et sa grande porte, au fond. Capture d’une version précédente : les tuyaux au sol ont changé depuis.*

L’épée de test ne suffit pas contre les Gardiens : il faut toujours résoudre les énigmes et suivre leurs phases. Les donjons des autres biomes ne sont pas encore prêts.

## 6. Touches et commandes

| Pour | Fais ceci |
| --- | --- |
| Ouvrir le planeur | Appuie deux fois sur **Saut** en l’air |
| Fermer le planeur | Accroupis-toi |
| Lancer le grappin | Appuie sur **R** en visant un bloc à 50 blocs au plus |
| Lâcher le grappin avec de l’élan | Saute |
| Passer une scène où l’œil parle | Garde **Échap** enfoncé 2,5 secondes |
| Dormir | Attends la phase sombre : 3 minutes après 10 minutes de calme |
| Ouvrir le menu de test | `/menu` |
| Donner le mot de passe | `/password` suivi du mot de passe |

Le grappin ne marche pas dans le donjon, et les élytres sont bloquées dans toute la dimension. C’est voulu.

Les commandes `/rift` sont réservées aux opérateurs du serveur. Le menu de test les remplace.

## 7. Mises à jour et problèmes

Quand une nouvelle version sort, l’écran de téléchargement revient à la connexion. Accepte-la, ferme le jeu, puis relance-le. Tu n’as pas à réimporter le pack.

| Problème | Solution |
| --- | --- |
| Le serveur dit qu’il a besoin de mods ou de Forge | Lance bien le profil **The Rift** depuis ton lanceur, pas Minecraft normal |
| Le serveur est introuvable | Vérifie que l’adresse est `therift.useless.ovh`, sans rien après. Si elle finit par `:25566`, télécharge de nouveau le pack en haut de ce guide. |
| Tu es déconnecté avant d’entrer | Tu as dépassé les 90 secondes. Reviens et donne le mot de passe. |
| Une commande est refusée ou tu ne peux pas bouger | Le mot de passe n’a pas encore été accepté |
| Tu ne peux plus entrer après une mise à jour | Ferme complètement le jeu et relance-le depuis ton lanceur |
| Tu es coincé | Ouvre `/menu` et clique sur **Relais** |

Si un écran **Vérification de Certificat** apparaît, ne passe pas la vérification. Réinstalle le pack de ce guide : il contient déjà ce qu’il faut.

### Signaler un bug

Envoie à l'équipe :

- ce que tu faisais, ce que tu attendais et ce qui s’est passé ;
- l’heure et l’endroit (**F3** affiche tes coordonnées) ;
- une capture d’écran, avec **F2** ;
- si le jeu a planté, le fichier `latest.log` du dossier `logs` de ton profil.

---

Les packs contiennent ou téléchargent [AutoModpack](https://modrinth.com/project/k68glP2e), le mod qui installe les autres (licence LGPL-3.0, [code source](https://github.com/Skidamek/AutoModpack)).
