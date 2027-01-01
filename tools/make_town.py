# Living town (dimension/town): textures and portraits of the residents, town table, tags, and all the texts (lines, journal, screen).
# Sources: blockbench/creatures/resident.bbmodel and blockbench/town/town_desk.bbmodel; images of the screen: blockbench/town/images.py; levels:
# tools/village/niveaux.js. Run from the root: python tools/make_town.py
import base64
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path[:0] = [str(ROOT / "tools"), str(ROOT / "blockbench/creatures/outil")]
from make_invasion import element  # noqa: E402
from make_terrain import ASSETS, DATA, NS, RES, bs, ids, merge_tag, write  # noqa: E402

# order of town/Roster; names in the therift:title font: no circumflex on i or u, no comma
NAMES = {"varga": ("Capitaine Varga", "Captain Varga"), "holt": "Bram Holt", "mira": "Mira", "ferren": "Salma Ferren", "vale": "Idris Vale", "reed": "Edda Reed", "brant": "Rosa Brant",
         "sorel": "Anton Sorel", "lowe": "Percy Lowe", "winter": "June Winter", "ashe": "Silas Ashe", "harrow": "Wren Harrow", "pike": "Otto Pike", "crane": "Lena Crane"}
CHIEFS = {
    "varga": {"intro": ("J'ai vu le feu en haut de la montagne, puis la fumée de la forge. J'ai marché quatre jours. Dis-moi que mon Albatros tient encore debout. D'autres viendront : il leur faudra du bois, un lit et de quoi manger.",
                        "I saw the fire on the mountain, then the smoke of the forge. I walked for four days. Tell me my Albatros still stands. Others will come: they will need timber, a bed and something to eat."),
              "line_1": ("Le registre est sur la table. Tout ce qu'on dépose y est noté, jusqu'à la dernière planche.", "The ledger is on the table. Everything we store is written there, down to the last plank."),
              "line_2": ("J'ai compté les absents hier soir. Il y en a trop. Alors aujourd'hui je compte les présents.", "I counted the missing last night. Too many. So today I count those who are here."),
              "line_3": ("Un équipage sans travail regarde le vide. Trouve-leur de quoi s'occuper les mains.", "A crew with no work stares into the void. Give their hands something to do.")},
    "holt": {"intro": ("Holt, charpentier. J'ai gardé ma hache, c'est tout ce qu'elle m'a laissé. Laisse-moi remettre la scierie en route : sans bois, personne ne bâtira rien ici.",
                       "Holt, carpenter. I kept my axe, it is all she left me. Let me get the sawmill going: without timber, nobody will build anything here."),
             "line_1": ("Le bois d'ici chante quand on le coupe. Au début, ça fait drôle.", "The wood here sings when you cut it. It feels odd at first."),
             "line_2": ("Une poutre, ça se choisit. Un ami aussi, et j'ai eu moins de chance avec les poutres.", "You have to choose a beam well. A friend too, and I had less luck with the beams."),
             "line_3": ("La grande roue tourne encore. On ne construit plus aussi solide.", "The big wheel still turns. They don't build them like that any more.")},
    "mira": {"intro": ("Tu dois avoir faim. Tout le monde a faim, ici. Je tenais les cuisines de l'Albatros : donne-moi des murs et un toit, et plus personne ne dormira dehors.",
                       "You must be hungry. Everyone is hungry here. I ran the galley of the Albatros: give me walls and a roof, and nobody will sleep outside again."),
             "line_1": ("J'ai mis un couvert de plus. J'en mets toujours un de plus.", "I set one extra place. I always set one extra place."),
             "line_2": ("Ne demande pas ce qu'il y a dans la soupe. Mange, et dis merci à Salma.", "Don't ask what is in the soup. Eat, and thank Salma."),
             "line_3": ("Le soir, ils se racontent leurs îles. Ça tremble un peu, puis ça rit.", "At night they tell each other about their islands. They shake a little, then they laugh.")},
    "ferren": {"intro": ("On m'a dit qu'il y avait de la terre, ici. De la vraie. Laisse-moi rouvrir les jardins. J'ai cousu mes graines dans ma ceinture le jour où tout a basculé.",
                         "They told me there was soil here. Real soil. Let me reopen the gardens. I sewed my seeds into my belt the day everything tipped over."),
               "line_1": ("Le blé d'éclat pousse mieux quand on lui parle. Ne ris pas, essaie.", "Shard wheat grows better when you talk to it. Don't laugh, try it."),
               "line_2": ("Un jardin, c'est un pari : que quelqu'un sera là pour la récolte.", "A garden is a wager: that someone will be here for the harvest."),
               "line_3": ("Quand la faille s'assombrit, je rentre. Les plantes, elles, n'ont pas peur.", "When the rift darkens, I go in. The plants are not afraid.")}}
# the crew the Creature keeps locked up (town/Captives): behind the bars, when the way opens, then once back in town
CAPTIVES = {
    "varga": {"captive": ("Quelqu'un ? Approche. Je suis Varga, capitaine de l'Albatros. Mes gens sont là, à côté. Commence par eux.", "Is someone there? Come closer. I am Varga, captain of the Albatros. My people are right here, beside me. Start with them."),
              "released": ("Elle nous gardait pour plus tard. Comme on garde un livre. Viens me voir au village : il en manque encore six.", "She was saving us for later, the way one saves a book. Come and see me in the village: six are still missing."),
              "intro_freed": ("J'ai compté en arrivant. Nous sommes trois. Il en manque six, et elle aime cacher ce qu'elle préfère. Prends ma longue-vue : ce verre a passé trop de nuits tourné vers la faille, il voit ce qu'elle dissimule.",
                              "I counted as we came in. Three of us. Six are missing, and she likes to hide her favourites. Take my spyglass: that glass spent too many nights turned to the rift, it sees what she conceals.")},
    "holt": {"captive": ("Ne force pas les barreaux. J'ai essayé. J'ai essayé longtemps.", "Don't force the bars. I tried. I tried for a long time."),
             "released": ("De l'air. Bon. Montre-moi du bois, n'importe lequel, et dis-moi ce qu'il faut bâtir.", "Air. Good. Show me some wood, any wood, and tell me what needs building."),
             "intro_freed": ("Holt, charpentier. Tu m'as sorti de là, alors je te dois un toit. Commençons par la scierie : sans bois, rien ne tiendra debout.", "Holt, carpenter. You got me out, so I owe you a roof. Let's start with the sawmill: without timber, nothing will stand.")},
    "mira": {"captive": ("Tu as mangé, au moins ?", "Have you eaten, at least?"),
             "released": ("Elle nous nourrissait, tu sais. Toujours le même plat. Je lui ferai payer celui-là en premier.", "She fed us, you know. Always the same dish. She will pay for that one first."),
             "intro_freed": ("Mira. Je tenais les cuisines de l'Albatros. Donne-moi des murs et un toit, et les prochains qui rentrent trouveront une assiette chaude.", "Mira. I ran the galley of the Albatros. Give me walls and a roof, and the next ones home will find a hot plate.")},
    "ferren": {"captive": ("Le mur a bougé ? Il ne bouge jamais, ce mur.", "Did the wall move? That wall never moves."),
               "released": ("J'entendais l'eau derrière la pierre, et elle, qui frappait les cloches. Ma ceinture est toujours cousue. Mes graines aussi.", "I could hear the water behind the stone, and that thing striking the bells. My belt is still sewn shut. So are my seeds."),
               "intro_freed": ("Salma Ferren. Montre-moi les jardins. J'ai promis à ces graines qu'elles verraient la lumière.", "Salma Ferren. Show me the gardens. I promised these seeds they would see the light.")},
    "vale": {"captive": ("Je connais douze chemins pour sortir d'ici. Ils mènent tous ici.", "I know twelve ways out of here. They all lead back here."),
             "released": ("Tu as porté le feu jusqu'en haut ? Alors je peux bien porter quelques caisses.", "You carried the fire all the way up? Then I can carry a few crates."),
             "intro_freed": ("Idris Vale, coursier. Si quelque chose doit aller quelque part, c'est moi.", "Idris Vale, courier. If something has to get somewhere, I'm the one.")},
    "reed": {"captive": ("Ce bruit, c'est toi ou c'est encore la machine ?", "That noise, is it you, or the machine again?"),
             "released": ("Je l'écoutais se recharger, toutes les nuits. Le silence, c'est toi ? Merci.", "I listened to it recharge, every night. The silence, is that you? Thank you."),
             "intro_freed": ("Edda Reed, bâtisseuse. J'ai eu le temps de penser à tout ce que je referais en mieux. Donne-moi une carrière et un établi.", "Edda Reed, builder. I had time to think of everything I would build better. Give me a quarry and a workbench.")},
    "lowe": {"captive": ("Ne touche à rien ! Pardon. L'habitude.", "Don't touch anything! Sorry. Habit."),
             "released": ("J'ai compté les reflets pour ne pas devenir fou. Il y en avait un de trop.", "I counted reflections to stay sane. There was one too many."),
             "intro_freed": ("Percy Lowe. Je tiens des comptes et je lis le ciel. Il me faut un comptoir et un toit percé.", "Percy Lowe. I keep accounts and I read the sky. I need a counter and a roof with a hole in it.")},
    "winter": {"captive": ("Baisse-toi. Ils reviennent toujours.", "Get down. They always come back."),
               "released": ("Deux armées, et vous n'avez pas reculé. J'ai vu ça de ma cage. Il vous faut quelqu'un sur les murs.", "Two armies, and you did not step back. I saw it from my cage. You need someone on the walls."),
               "intro_freed": ("June Winter. Je soigne les gens et je compte les ennemis. Rends-moi la tour et la chapelle, je m'occupe du reste.", "June Winter. I mend people and I count enemies. Give me the tower and the chapel, I will see to the rest.")},
    "sorel": {"captive": ("Ne regarde pas en bas. Je l'ai fait pour nous deux.", "Don't look down. I did it for both of us."),
              "released": ("Tu es monté jusqu'ici par l'air ? Il y a donc encore des marins.", "You came all the way up here through the air? Then there are still sailors."),
              "intro_freed": ("Anton Sorel, gabier. Tant qu'il y a un quai, il y a un départ. Rends-moi le port.", "Anton Sorel, rigger. As long as there is a dock, there is a departure. Give me back the port.")}}
LINES = {
    "thanks": ("Exactement ce qu'il me fallait. Tiens : %1$s x %2$s, c'est pour toi.", "Just what I needed. Here: %1$s x %2$s, for you."),
    "asks": ("Si tu trouves %1$s x %2$s, je t'en donne %3$s x %4$s.", "If you find %1$s x %2$s, I will give you %3$s x %4$s."),
    "intro": (("J'ai vécu sur un caillou grand comme ce pont, avec un seul arbre. J'ai vu votre feu. Merci.", "I lived on a rock the size of this deck, with a single tree. I saw your fire. Thank you."),
              ("Je croyais que j'étais la dernière âme de l'Albatros. Et voilà qu'on me demande si je sais tenir un marteau.", "I thought I was the last soul of the Albatros. And now someone asks if I can hold a hammer."),
              ("Je ne sais plus depuis combien de temps je marche. Ici, au moins, ça sent la soupe.", "I no longer know how long I have been walking. Here, at least, it smells of soup.")),
    "sleep": (("Hm ? C'est déjà le calme ?", "Hm? Is it calm already?"), ("Plus tard. Le noir n'est pas fini.", "Later. The dark isn't over."), ("Je dormais. Enfin, j'essayais.", "I was asleep. Well, trying to be.")),
    "defend": (("Derrière moi !", "Behind me!"), ("Pas ce quartier. Pas encore une fois.", "Not this district. Not again."), ("Tiens bon, on est avec toi !", "Hold on, we are with you!")),
    "shelter": (("Dis-moi quand c'est fini.", "Tell me when it's over."), ("On les entend d'ici.", "We can hear them from here."), ("Je compte les coups. Il ne faut pas que ça s'arrête.", "I count the blows. They must not stop.")),
    "wounded": (("Ça ira mieux demain. J'ai vu pire, et tout seul.", "It will be better tomorrow. I have seen worse, and alone."), ("J'aurai une belle cicatrice à raconter.", "I will have a fine scar to talk about."),
                ("Deux jours de repos, dit Mira. J'ai dit un.", "Two days of rest, Mira says. I said one.")),
    "hungry": (("La marmite est vide. On travaille mal, le ventre creux.", "The pot is empty. We work badly on an empty stomach."), ("Tu n'aurais pas quelque chose à manger ?", "Would you have anything to eat?"),
               ("On a fait durer le pain. Il n'y a plus de pain.", "We made the bread last. There is no more bread.")),
    "sad": (("Et si on l'avait rêvée, cette ville ?", "What if we only dreamed this town?"), ("Je n'ai pas le cœur à parler.", "I don't have the heart to talk."), ("On reconstruit, ils reviennent. On reconstruit.", "We rebuild, they come back. We rebuild.")),
    "job_none": (("Je cherche où me rendre utile.", "I'm looking for a way to be useful."), ("Donne-moi quelque chose à faire. N'importe quoi.", "Give me something to do. Anything."), ("Varga doit me trouver une place.", "Varga has to find me a place.")),
    "job_lumber": (("Attention à tes pieds, celui-là va tomber.", "Mind your feet, this one is coming down."), ("Dix bûches de plus et je m'assieds.", "Ten more logs and I sit down."), ("Ça vaut mieux que de compter les étoiles.", "Beats counting the stars.")),
    "job_inn": (("Essuie tes bottes.", "Wipe your boots."), ("Il reste du chaud, si tu veux.", "There is something hot left, if you like."), ("Une chambre pour chacun. Tu te rends compte ?", "A room for everyone. Can you imagine?")),
    "job_gardens": (("Marche entre les rangs, s'il te plaît.", "Walk between the rows, please."), ("Encore un peu et on pourra moissonner.", "A little longer and we can harvest."), ("La terre est bonne. Bizarre, mais bonne.", "The soil is good. Strange, but good.")),
    "job_warehouse": (("Pose ça là. Non, là. Voilà, tu apprends.", "Put it there. No, there. See, you are learning."), ("Tout est compté. Même ce que tu viens de reprendre.", "Everything is counted. Even what you just took back."), ("Une ville, c'est d'abord un endroit où l'on garde des choses pour demain.", "A town is first of all a place where you keep things for tomorrow.")),
    "job_courier": (("Pardon, pardon. J'ai une tournée à finir.", "Sorry, sorry. I have a round to finish."), ("Je connais chaque pavé de cette ville. Surtout ceux qui bougent.", "I know every paving stone in this town. Mostly the loose ones."), ("Laisse, je m'en charge. C'est pour ça qu'on m'a gardé.", "Leave it, I'll take it. That is what they keep me for.")),
    "job_build": (("Tiens-moi ça une seconde. Non ? Bon.", "Hold this for a second. No? Fine."), ("Ça penche un peu. Ça a toujours penché un peu.", "It leans a bit. It always leaned a bit."), ("Repasse demain, tu ne reconnaîtras pas la rue.", "Come back tomorrow, you won't know this street.")),
    "eat": (("Assieds-toi, il y en a pour tout le monde.", "Sit down, there is enough for everyone."), ("Mira dit que c'est du poisson. Je n'ai rien demandé.", "Mira says it's fish. I didn't ask."), ("Un repas à l'heure. J'avais oublié ce que c'est.", "A meal on time. I had forgotten what that is.")),
    "free": (("Quand le ciel est comme ça, on se croirait presque en vacances.", "When the sky is like this, it almost feels like a holiday."), ("La faille a l'air de dormir, ce soir.", "The rift seems asleep tonight."),
             ("Tu sais jouer aux cartes ? Personne ne sait jouer aux cartes, ici.", "Do you play cards? Nobody plays cards here."))}
JOURNAL = {
    "arrived_varga": ("%s est de retour à bord. Le registre est rouvert.", "%s is back on board. The ledger is open again."),
    "arrived_holt": ("%s arrive par la route du nord, sa hache sur l'épaule.", "%s arrives by the northern road, axe on shoulder."),
    "arrived_mira": ("%s a suivi l'odeur du bois coupé. Les cuisines ont quelqu'un.", "%s followed the smell of cut wood. The kitchens have someone."),
    "arrived_ferren": ("%s demande où est la terre. On lui montre les jardins.", "%s asks where the soil is. We show the gardens."),
    "arrived_vale": ("%s connaît tous les raccourcis. Les récoltes rentreront toutes seules, ou presque.", "%s knows every shortcut. The harvests will come in by themselves, or nearly."),
    "freed_varga": ("%s est libre. La ville se réveille.", "%s is free. The town wakes up."), "freed_holt": ("%s est libre, sa hache avec lui.", "%s is free, axe and all."),
    "freed_mira": ("%s est libre, et demande qui a faim.", "%s is free, and asks who is hungry."), "freed_ferren": ("%s était derrière un mur, au fond des récifs.", "%s was behind a wall, deep under the reefs."),
    "freed_vale": ("%s était dans la montagne, sous le grand feu.", "%s was inside the mountain, under the great fire."), "freed_reed": ("%s était derrière un mur, sous la forêt.", "%s was behind a wall, under the forest."),
    "freed_lowe": ("%s était derrière un mur, parmi les reflets.", "%s was behind a wall, among the reflections."), "freed_winter": ("%s a été relâchée au milieu de la bataille.", "%s was let go in the middle of the battle."),
    "freed_sorel": ("%s était suspendu au-dessus du vide.", "%s was hanging over the void."),
    "heap_full": ("Plus de place pour les récoltes : %s. Quelqu'un doit les rapporter.", "No room left for the harvest: %s. Someone must bring it in."),
    "arrived_sailor": ("%s a vu nos lumières et nous rejoint.", "%s saw our lights and joins us."),
    "rebuilt": ("Rebâti : %s. On ne voit plus la ruine.", "Rebuilt: %s. The ruin is gone."),
    "airship_1": ("L'enveloppe est recousue, les rues sont éclairées. L'Albatros ne volera plus, et personne ne demande à partir.", "The envelope is sewn up, the streets are lit. The Albatros will not fly again, and nobody asks to leave."),
    "works": ("Les travaux commencent : %s.", "Works begin: %s."), "hungry": ("La réserve est vide. On se couche sans souper.", "The stores are empty. We go to bed without supper."),
    "repelled": ("Attaque repoussée : %s. Personne n'a reculé.", "Attack repelled: %s. Nobody gave ground."), "hunt_over": ("Les chasseurs de cristal sont repartis bredouilles.", "The crystal hunters left empty-handed."),
    "lost": ("Quartier perdu : %s. Tout le monde est à l'abri.", "District lost: %s. Everyone is safe."), "freed": ("Quartier libéré : %s. On remet les lampes.", "District freed: %s. We put the lamps back."),
    "wounded": ("Un blessé, à l'abri : %s. Quelques jours de repos.", "Wounded and safe: %s. A few days of rest."), "asks": ("%1$s cherche : %2$s x %3$s.", "%1$s is looking for: %2$s x %3$s."),
    "creature_laugh": ("Une page que personne ici n'a écrite : « Écoute-les rire. Je les avais presque oubliés. »", "A page nobody here wrote: “Listen to them laugh. I had almost forgotten them.”")}
WHY = {"airship_1": ("Il sera réparé quand le site de coupe, l'auberge et les jardins le seront.", "It will be repaired once the lumber camp, the inn and the gardens are."),
       "top": ("Plus rien à réparer ici.", "Nothing left to repair here."), "running": ("Les travaux avancent.", "Works are under way."),
       "busy": ("Un seul chantier à la fois : l'autre doit finir.", "One building site at a time: the other must finish."), "chief_lumber": ("Il faut quelqu'un qui connaisse le bois. Le feu l'attirera.", "It takes someone who knows wood. The fire will draw them."),
       "chief_inn": ("Quelqu'un viendra quand la scierie tournera.", "Someone will come once the sawmill runs."), "chief_gardens": ("Quelqu'un viendra quand il y aura des lits.", "Someone will come once there are beds."),
       **{f"held_{who}": (f"Impossible sans {short}.", f"Not without {short}.") for who, short in ((w, "Varga" if w == "varga" else n) for w, n in NAMES.items())},
       "inn_first": ("Il faut d'abord rouvrir l'auberge.", "The inn must reopen first."), "warehouse_first": ("La réserve est trop petite : répare d'abord l'entrepôt.", "The stores are too small: repair the warehouse first."), "attacked": ("Impossible tant que le quartier est menacé.", "Not while the district is under threat."),
       "missing": ("Il manque des matériaux dans la réserve.", "The stores are short of materials.")}
NOTICES = {"town_rebuilt": ("Quartier réparé : %s", "District repaired: %s"), "town_airship_1": ("L'Albatros est réparé", "The Albatros is repaired"),
           "town_freed": ("%s est libre", "%s is free"), "town_spyglass": ("Varga te prête sa longue-vue", "Varga lends you a spyglass"),
           "town_hungry": ("La ville a faim : la réserve est vide", "The town is hungry: the stores are empty"),
           "town_arrival": ("%s rejoint la ville", "%s joins the town"), "town_arrival_varga": ("%s est de retour : la table de la ville est au refuge", "%s is back: the town table is in the refuge"), "town_nobody": ("Personne ne tient encore le registre", "Nobody keeps the ledger yet"),
           "town_stored_wood": ("Bois mis en réserve : %s", "Timber stored: %s"), "town_stored_stone": ("Pierre mise en réserve : %s", "Stone stored: %s"), "town_stored_food": ("Vivres mis en réserve : %s", "Food stored: %s"),
           "town_carry": ("À rapporter à la réserve : %s", "Bring to the stores: %s"), "town_carry_none": ("Rien à emporter pour l'instant", "Nothing to carry for now"), "town_heap_full": ("Récoltes à rapporter : %s", "Harvest waiting: %s"),
           "town_store_full": ("La réserve est pleine : %s", "The stores are full: %s"),
           "town_stored_metal": ("Métal mis en réserve : %s", "Metal stored: %s"), "town_stored_canvas": ("Toile mise en réserve : %s", "Canvas stored: %s")}
SCREEN = {
    # therift:title font
    "tab_town": ("LA VILLE", "THE TOWN"), "tab_store": ("RÉSERVE", "STORES"), "tab_people": ("HABITANTS", "PEOPLE"), "stock": ("LA RÉSERVE DE LA VILLE", "THE TOWN STORES"), "take": ("PRENDRE %s", "TAKE %s"), "put": ("DÉPOSER %s", "STORE %s"), "tab_journal": ("JOURNAL", "JOURNAL"), "strip": ("ROUVRIR LA VILLE", "REOPENING THE TOWN"),
    "cycle": ("LEUR CYCLE DE 13 MINUTES", "THEIR 13 MINUTE CYCLE"), "attack": ("EN CAS D'ATTAQUE", "IF WE ARE ATTACKED"), "book": ("LE JOURNAL DE LA VILLE", "THE TOWN JOURNAL"),
    "start": ("LANCER LES TRAVAUX", "START THE WORKS"), "share": ("RÉPARTIR POUR MOI", "ASSIGN FOR ME"), "mood_0": ("ABATTU", "BROKEN"), "mood_1": ("INQUIET", "UNEASY"), "mood_2": ("SEREIN", "CALM"), "mood_3": ("JOYEUX", "CHEERFUL"),
    # Minecraft's font
    "wood": ("Bois", "Timber"), "stone": ("Pierre", "Stone"), "food": ("Vivres", "Food"), "metal": ("Métal", "Metal"), "canvas": ("Toile", "Canvas"),
    "store": ("Clic : déposer ce que ton sac contient (%s)", "Click: store what your bag holds (%s)"), "gain": ("Gain ou perte à chaque cycle de 13 minutes", "Gain or loss every 13 minute cycle"),
    "room": ("Place pour %s de chaque", "Room for %s of each"), "per_cycle": ("%s par cycle", "%s per cycle"), "taking": ("Ce que tu prends ici quitte la réserve de la ville.", "What you take here leaves the town stores."),
    "no_rights_take": ("Seuls les gérants de la réserve peuvent y prendre.", "Only the keepers of the stores can take from them."), "no_warehouse": ("Rebâtis l'entrepôt pour garder davantage et pouvoir reprendre des matériaux.", "Rebuild the warehouse to keep more and take materials back."),
    "take_there": ("Pour reprendre des matériaux, va au registre de l'entrepôt.", "To take materials back, go to the warehouse ledger."), "good": ("Les travaux de la table du conseil sont payés avec cette réserve.", "Works ordered at the council table are paid from these stores."),
    "morale": ("Moral", "Morale"), "folks": ("Habitants %1$s / %2$s", "People %1$s / %2$s"), "dark_in": ("Sombre dans %s min", "Dark in %s min"), "calm_in": ("Calme dans %s min", "Calm in %s min"),
    "ruin": ("En ruine", "In ruins"), "repaired": ("Réparé", "Repaired"), "today": ("Aujourd'hui", "Today"), "materials": ("Matériaux", "Materials"),
    "free": ("Ces travaux ne coûtent rien.", "These works cost nothing."), "yard": ("Au chantier : %s %%", "On site: %s%%"), "done_in": ("Fini dans", "Done in"), "minutes": ("%s min", "%s min"),
    "no_builder": ("Personne au chantier : il avance au ralenti.", "Nobody on site: progress is slow."), "no_rights": ("Seuls les gérants de la réserve lancent des travaux.", "Only the keepers of the stores can start works."),
    "stuck": ("Quelque chose gêne les travaux en %s", "Something blocks the works at %s"), "attacked": ("Quartier attaqué", "District under attack"), "taken": ("Quartier pris", "District taken"),
    "later": ("Plus tard", "Later"), "closed": ("Personne n'est encore revenu pour ce quartier.", "Nobody has come back for this district yet."),
    "calm": ("Phase calme", "Calm phase"), "dark": ("Phase sombre", "Dark phase"), "role_defend": ("Défend son quartier", "Defends their district"), "role_shelter": ("Se met à l'abri", "Takes shelter"),
    "role_captain": ("Fait rentrer tout le monde", "Brings everyone in"), "wounded": ("Se remet : %s min", "Recovering: %s min"), "change": ("Clic : changer de métier", "Click: change job"), "gift": ("Doué ici", "Gifted here"),
    "gift_for": ("Doué pour : %s", "Gifted for: %s"), "mouths": ("Chacun mange un vivre par cycle.", "Everyone eats one food per cycle."), "shortage": ("La ville a faim : tout ralentit.", "The town is hungry: everything slows down."),
    "beds_short": ("Il manque des lits : le moral baisse.", "Beds are missing: morale drops."), "fine": ("Un lit et un repas pour chacun.", "A bed and a meal for everyone."),
    "new_pages": ("%s nouvelles depuis ta dernière visite", "%s entries since your last visit"), "no_pages": ("Rien d'écrit pour l'instant.", "Nothing written yet."),
    "pile": ("Récoltes à rapporter", "Harvest to bring in"), "pile_take": ("Clic : tout prendre", "Click: take it all"),
    "waiting": ("À rapporter : %1$s sur %2$s", "To bring in: %1$s of %2$s"), "waiting_full": ("Plus de place : va chercher les récoltes", "No room left: fetch the harvest"),
    "rights_all": ("Réserve gérée par tous", "Stores run by everyone"), "rights_some": ("Réserve gérée par les opérateurs et leurs élus", "Stores run by operators and those they chose")}
JOBS = {"none": ("Sans poste", "No post"), "lumber": ("Site de coupe", "Lumber camp"), "inn": ("Auberge", "Inn"), "gardens": ("Jardins", "Gardens"), "warehouse": ("Entrepôt", "Warehouse"), "courier": ("Coursier", "Courier"), "build": ("Chantiers", "Building sites"), "captain": ("Registre", "Ledger")}
ACTS = {"work": ("Travail", "Work"), "eat": ("Repas", "Meals"), "free": ("Temps libre", "Free time"), "sleep": ("Sommeil", "Sleep"), "defend": ("Au combat", "Fighting"), "shelter": ("À l'abri", "Sheltering"), "rest": ("En convalescence", "Recovering")}
GIVES = {"warehouse": ("la place", "storage"), "lumber": ("le bois", "timber"), "inn": ("les lits", "beds"), "gardens": ("les vivres", "food"), "port": ("les départs", "journeys"), "quarry": ("la pierre", "stone"), "artisans": ("les outils", "tools"), "watch": ("les gardes", "guards"),
         "market": ("les échanges", "trade"), "chapel": ("les soins", "care"), "observatory": ("les cartes", "charts")}
SHORT = {"warehouse": ("ENTREPÔT", "WAREHOUSE"), "airship": ("ALBATROS", "ALBATROS"), "lumber": ("SITE DE COUPE", "LUMBER CAMP"), "inn": ("AUBERGE", "INN"), "gardens": ("JARDINS", "GARDENS"), "port": ("PORT", "HARBOR"), "quarry": ("CARRIÈRE", "QUARRY"), "artisans": ("ARTISANS", "CRAFTSMEN"), "watch": ("GUET", "WATCH"),
         "market": ("MARCHÉ", "MARKET"), "chapel": ("CHAPELLE", "CHAPEL"), "observatory": ("OBSERVATOIRE", "OBSERVATORY")}
EFFECTS = {"airship_0": ("Le refuge, des couchettes et un poste de coursier, qui rapporte les récoltes.", "The refuge, a few bunks and a courier post, to bring the harvests in."),
           "airship_1": ("Il se répare tout seul : salle du conseil, cabines pour l'équipage et un second coursier.", "It repairs itself: council hall, cabins for the crew and a second courier."),
           "lumber_1": ("La scierie tourne : cinq bûcherons, et du bois à rapporter à chaque cycle.", "The sawmill runs: five woodcutters, and timber to bring in every cycle."),
           "inn_1": ("Des chambres et une cuisine : d'autres pourront rester. La marmite sert aussi les joueurs.", "Rooms and a kitchen: others can stay. The pot serves players too."),
           "warehouse_1": ("Place pour 999 de chaque au lieu de 150, et deux magasiniers. On peut y reprendre des matériaux.", "Room for 999 of each instead of 150, and two keepers. Materials can be taken back."),
           "gardens_1": ("Cinq jardiniers : des vivres et de la toile à rapporter, et des cultures plus rapides.", "Five gardeners: food and canvas to bring in, and faster crops."),
           "quarry_1": ("Les filons rouvrent : du minerai à prendre à chaque cycle.", "The veins reopen: ore to take every cycle."),
           "artisans_1": ("L'établi répare un objet abîmé pour chaque joueur, à chaque cycle.", "The workbench repairs one worn item for each player, every cycle."),
           "market_1": ("Le comptoir reprend ses échanges avec les joueurs.", "The counter trades with players again."),
           "chapel_1": ("Un centre de soins : les habitants blessés y sont couchés, et le bassin soigne les joueurs.", "A care centre: wounded townspeople rest here, and the basin heals players."),
           "watch_1": ("Les guetteurs voient l'attaque venir plus tôt, et savent quel quartier est visé.", "The lookouts see attacks coming earlier, and know which district is the target."),
           "port_1": ("Les quais rouvrent : des caisses repêchées à chaque cycle.", "The docks reopen: salvaged crates every cycle."),
           "observatory_1": ("Prévoit les tempêtes et repère des ruines jamais vues.", "Forecasts storms and finds ruins nobody has seen.")}


def residents():
    doc = json.loads((ROOT / "blockbench/creatures/resident.bbmodel").read_text(encoding="utf-8"))
    out = ASSETS / "textures/entity/resident"
    out.mkdir(parents=True, exist_ok=True)
    for t in doc["textures"]:
        (out / t["name"].removeprefix("resident_")).write_bytes(base64.b64decode(t["source"].split(",")[1]))
    import residents_view
    rig, tex = residents_view.load()
    faces = ASSETS / "textures/gui/town/portrait"
    faces.mkdir(parents=True, exist_ok=True)
    for who in NAMES:
        residents_view.portrait(rig, tex, who).convert("RGB").save(faces / f"{who}.png", optimize=True)


def desk():
    doc = json.loads((ROOT / "blockbench/town/town_desk.bbmodel").read_text(encoding="utf-8"))
    names = [t["name"].removesuffix(".png") for t in doc["textures"]]
    for t in doc["textures"]:
        if t["name"].startswith("town_"):
            (ASSETS / f"textures/block/{t['name']}").write_bytes(base64.b64decode(t["source"].split(",")[1]))
    write(ASSETS / "models/block/town_desk.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                                                   "textures": {**{n: f"{NS}:block/{n}" for n in names}, "particle": f"{NS}:block/dusk_planks"}, "elements": [element(c, names) for c in doc["elements"]]})
    turns = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
    part = lambda model, turn: {"model": f"{NS}:block/{model}", **({"y": turn} if turn else {})}
    # council table: one top per cell, one rim per free side, one leg at each corner
    doc = json.loads((ROOT / "blockbench/town/town_table.bbmodel").read_text(encoding="utf-8"))
    names, cubes = [t["name"].removesuffix(".png") for t in doc["textures"]], {c["uuid"]: c for c in doc["elements"]}
    kinds = {g["uuid"]: g["name"] for g in doc["groups"]}
    for g in doc["outliner"]:
        write(ASSETS / f"models/block/town_table_{kinds[g['uuid']]}.json", {"parent": "minecraft:block/block", "textures": {**{n: f"{NS}:block/{n}" for n in names}, "particle": f"{NS}:block/dusk_planks"},
                                                                          "elements": [element(cubes[c], names) for c in g["children"]]})
    bs("town_table", {"multipart": [{"apply": part("town_table_top", 0)}, *({"when": {side: "true"}, "apply": part("town_table_edge", turn)} for side, turn in turns),
                                    *({"when": {side: "true", turns[i - 1][0]: "true"}, "apply": part("town_table_leg", turn)} for i, (side, turn) in enumerate(turns))]})
    bs("town_desk", {"multipart": [*({"when": {"council": "false", "facing": side}, "apply": part("town_desk", turn)} for side, turn in turns), {"when": {"council": "true"}, "apply": part("town_table_top", 0)},
                                   *({"when": {"council": "true", "facing": side}, "apply": part("town_table_edge", turn)} for side, turn in turns)]})
    write(ASSETS / "models/item/town_desk.json", {"parent": f"{NS}:block/town_desk"})
    # piles of the warehouse (town/StockBlock): the drawings of the real blocks, three per resource
    looks = [(f"{NS}:block/{log}_horizontal", {"x": 90}) for log in ("rift_log", "mist_log", "dusk_log")] + [(f"{NS}:block/{b}", {}) for b in ("riftstone_bricks", "polished_riftstone", "cobbled_riftstone")]
    looks += [("minecraft:block/hay_block", {}), ("minecraft:block/barrel", {"x": 90}), ("minecraft:block/barrel", {})]
    looks += [(f"{NS}:block/brass_hull_plating", {}), ("minecraft:block/iron_block", {}), (f"{NS}:block/brass_hull_plating", {})] + [(f"{NS}:block/{b}", {}) for b in ("airship_canvas_0", "worn_airship_canvas_0", "airship_canvas_1")]
    bs("town_stock", {"variants": {f"kind={i}": {"model": model, **turn} for i, (model, turn) in enumerate(looks)}})
    for mod in ("create", "simulated"):
        merge_tag(RES / f"data/{mod}/tags/block/non_movable.json", ids(["town_desk", "town_table", "town_stock"]))
    merge_tag(DATA / "tags/block/left_click.json", ids(["town_desk", "town_table", "town_stock"]))
    merge_tag(DATA / "tags/item/town_canvas.json", ids(["airship_canvas", "worn_airship_canvas"]))
    merge_tag(DATA / "tags/item/town_stone.json", ids(["riftstone", "mossy_riftstone", "abyss_stone", "rift_slate"]) + ["minecraft:stone", "minecraft:deepslate"])


def main():
    residents()
    desk()
    lang = {f"block.{NS}.town_desk": ("Table de la ville", "Town Table"), f"block.{NS}.town_table": ("Table de la ville", "Town Table"), f"block.{NS}.town_stock": ("Réserve de la ville", "Town Stores"), f"entity.{NS}.resident": ("Habitant", "Resident")}

    def put(prefix, table):
        lang.update({f"{prefix}{k}": v if isinstance(v, tuple) else (v, v) for k, v in table.items()})
    put(f"resident.{NS}.", NAMES)
    for who, lines in CHIEFS.items():
        put(f"resident.{NS}.{who}.", lines)
    for who, lines in CAPTIVES.items():
        put(f"resident.{NS}.{who}.", lines)
    for key, lines in LINES.items():
        put(f"resident.{NS}.line.", {key: lines} if isinstance(lines[0], str) else {f"{key}_{i + 1}": line for i, line in enumerate(lines)})
    for prefix, table in (("journal.", JOURNAL), ("why.", WHY), ("screen.", SCREEN), ("job.", JOBS), ("activity.", ACTS), ("gives.", GIVES), ("short.", SHORT), ("effect.", EFFECTS)):
        put(f"town.{NS}.{prefix}", table)
    put(f"message.{NS}.", NOTICES)
    put(f"quarter.{NS}.", {"airship": ("L'Albatros", "The Albatros")})
    for i, code in enumerate(("fr_fr", "en_us")):
        path = ASSETS / f"lang/{code}.json"
        known = json.loads(path.read_text(encoding="utf-8"))
        # the earlier texts that no longer exist
        known = {k: v for k, v in known.items() if not k.startswith((f"town.{NS}.", f"message.{NS}.town_"))}
        known.update({key: texts[i] for key, texts in lang.items()})
        write(path, known)


if __name__ == "__main__":
    main()
