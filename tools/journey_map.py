# Ecran des succes (carte du voyage, maquette validee par Luc le 29 decembre 2026) : places dans un cadre de 1920 x 1080.
# Lu par make_advancements.py, qui ecrit assets/therift/journey.json. Nouveau succes de l'aventure = une place dans SPOTS (et dans MAIN s'il est
# sur le chemin a suivre) ; nouveau lieu = une ile dans PLACES, son image par blockbench/promo/succes.
# lieu : image, milieu et largeur de l'ile, place du nom, nom FR et EN
PLACES = {
    "village": ("village", 385, 735, 600, 430, 462, "Le village", "The village"),
    "temple": ("temple", 790, 370, 330, 790, 88, "Le temple", "The temple"),
    "reefs": ("reef", 1130, 735, 545, 1130, 500, "Les récifs", "The reefs"),
    "forest": ("forest", 1560, 455, 410, 1560, 122, "La forêt pétrifiée", "The petrified forest"),
}
SPOTS = {
    "village": dict(root=(225, 455), castaway=(80, 500), death=(85, 590), forge=(500, 835), glider=(410, 945), grapple=(500, 955), sling=(590, 945),
                    reef_repelled=(320, 900), forest_repelled=(230, 945), crystal_repelled=(135, 910), quarter_freed=(215, 850)),
    "temple": dict(temple=(725, 520), ember_heart=(855, 520), islet=(790, 625)),
    "reefs": dict(reefs=(985, 830), gaze=(985, 940), reef_dungeon=(1115, 850), lagoon_hermit=(1250, 830), hermit_shield=(1195, 950), deep_hermit=(1305, 950)),
    "forest": dict(forest=(1440, 640), forest_dungeon=(1560, 660), guardian=(1690, 640), bark_set=(1810, 560), flawless=(1815, 655), reactivated=(1740, 745),
                   power_cut=(1640, 770)),
}
RIFT = (105, 265)
# chemin a suivre, dans l'ordre, avec les detours de la ligne avant chaque etape
MAIN = {
    "root": [(115, 360)], "temple": [(380, 405), (560, 425)], "ember_heart": [], "forge": [(925, 590), (840, 690), (690, 730), (590, 800)],
    "reefs": [(620, 860), (760, 900), (890, 870)], "reef_dungeon": [], "lagoon_hermit": [], "forest": [(1345, 790), (1385, 700)], "forest_dungeon": [],
    "guardian": [],
}
# branches des deux autres onglets, par ligne
ROWS = {
    "life": {0: ("Le ciel et ses bêtes", "The sky and its beasts"), 1: ("Table et repos", "Food and rest"), 2: ("Sur les traces des autres", "In others' footsteps"),
             3: ("Les machines", "Machines"), 4: ("L'orage", "The storm")},
    "navigation": {0: ("Plus fort, plus loin", "Stronger, farther"), 1: ("La route", "The route"), 2: ("Les imprévus", "The unexpected")},
}
GRID = {"life": (150, 200, 225, 185), "navigation": (150, 220, 205, 190)}
TEXTS = {
    "tab.adventure": ("Aventure", "Adventure"), "tab.life": ("Vie sur place", "Life here"), "tab.navigation": ("Navigation", "Navigation"),
    "next": ("Prochaine étape", "Next step"), "next_long": ("Prochaine étape du voyage", "Next step of the journey"), "done": ("Obtenu", "Earned"),
    "done_on": ("Obtenu le %s", "Earned on %s"), "todo": ("Pas encore obtenu", "Not earned yet"), "part": ("%s sur %s", "%s of %s"),
    "secret": ("Succès secret", "Secret advancement"), "secret_text": ("Il se dévoile quand on l’obtient.", "It is revealed once earned."),
    "goal": ("Objectif", "Goal"), "challenge": ("Défi", "Challenge"),
    "hint_map": ("Clic : ouvrir la fiche     Molette : approcher     Glisser : se déplacer", "Click: open the sheet     Wheel: zoom     Drag: move around"),
    "hint_sheet": ("Échap : fermer la fiche", "Esc: close the sheet"), "hint_free": ("Aucun ordre imposé ici : chacun suit la branche qui lui plaît.",
                                                                             "No set order here: follow whichever branch you like."),
    "to_minecraft": ("Succès de Minecraft", "Minecraft's advancements"), "to_rift": ("Succès de The Rift", "The Rift's advancements"),
}


def build(tabs, name_of):
    """Contenu de journey.json, et les textes FR / EN."""
    out, texts = [], ({}, {})

    def text(key, fr, en):
        texts[0][f"journey.therift.{key}"], texts[1][f"journey.therift.{key}"] = fr, en

    for key, (fr, en) in TEXTS.items():
        text(key, fr, en)
    for tab, entries in tabs.items():
        spots = {one: (place, at) for place, ones in SPOTS.items() for one, at in ones.items()} if tab == "adventure" else {}
        nodes = []
        for a in entries:
            if tab == "adventure":
                if a.id not in spots:
                    raise SystemExit(f"journey_map.py : pas de place pour {a.id}")
                group, (x, y) = spots[a.id]
            else:
                ox, oy, dx, dy = GRID[tab]
                group, x, y = f"{tab}_{a.at[1]}", ox + a.at[0] * dx, oy + a.at[1] * dy
            node = {"id": f"{tab}/{name_of(tab, a.id)}", "icon": f"therift:{a.icon if a.icon != 'whale' else 'milestone_icon'}", "kind": a.kind, "group": group,
                    "x": x, "y": y}
            if a.secret:
                node["secret"] = True
            if tab == "adventure" and a.id in MAIN:
                before = list(MAIN)[list(MAIN).index(a.id) - 1] if a.id != "root" else None
                node.update(main=True, via=MAIN[a.id], **({"from": f"{tab}/{before}"} if before else {}))
            elif a.parent:
                node["from"] = f"{tab}/{'root' if a.id == 'castaway' else name_of(tab, a.parent)}"
            nodes.append(node)
        entry = {"id": tab, "nodes": nodes}
        if tab == "adventure":
            entry["places"] = [{"id": k, "image": v[0], "x": v[1], "y": v[2], "w": v[3], "name_x": v[4], "name_y": v[5]} for k, v in PLACES.items()]
            for k, v in PLACES.items():
                text(f"place.{k}", v[6], v[7])
            nodes.sort(key=lambda n: list(MAIN).index(n["id"].split("/")[1]) if n.get("main") else 99)
        else:
            for row, (fr, en) in ROWS[tab].items():
                text(f"place.{tab}_{row}", fr, en)
        out.append(entry)
    return {"rift": RIFT, "tabs": out}, texts
