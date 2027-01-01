# Advancements screen (journey map, 29 December 2026): places in a frame of 1920 x 1080. Read by make_advancements.py, which writes
# assets/therift/journey.json. Adventure: a map of the places, and one page per place (asked by the team). The two other tabs: a single page.
# New advancement = a place in BANDS (and in MAIN if it is on the path to follow); new place = a line in PLACES, a band in
# BANDS, a detour in ROADS, its image through blockbench/promo/succes.
# place, in the order of the journey: image (rift: the game's rift), middle and width on the map, middle of its plate, width on its page, names
PLACES = {
    "arrival": ("rift", 190, 290, 210, (190, 480), 600, "L'arrivée", "The arrival"),
    "temple": ("temple", 745, 325, 425, (745, 615), 680, "Le temple", "The temple"),
    "village": ("village", 365, 775, 560, (365, 970), 725, "Le village", "The village"),
    "reefs": ("reef", 1090, 706, 500, (1090, 985), 700, "Les récifs", "The reefs"),
    "forest": ("forest", 1530, 385, 440, (1530, 680), 545, "La forêt pétrifiée", "The petrified forest"),
}
# road of the map: detours between the plate of the previous place and this one
ROADS = {"temple": [(460, 565)], "village": [(800, 740), (710, 880)], "reefs": [(730, 1000)], "forest": [(1370, 930), (1500, 810)]}
# path to follow, in order
MAIN = ["root", "temple", "ember_heart", "forge", "reefs", "reef_dungeon", "lagoon_hermit", "forest", "forest_dungeon", "guardian"]
# Pages: one band per theme (top, height, FR and EN name), and the place of the advancements inside.
BANDS = {
    "arrival": {
        "arrival": (374, 372, "Le premier jour", "Day one", dict(root=(420, 546), castaway=(720, 454), death=(720, 626))),
    },
    "temple": {
        "heart": (380, 172, "La montagne", "The mountain", dict(temple=(420, 438), ember_heart=(720, 438))),
        "aside": (570, 172, "À l'écart", "Off the path", dict(islet=(420, 628))),
    },
    "village": {
        "forge": (180, 252, "La forge", "The forge", dict(forge=(420, 308), glider=(780, 250), grapple=(600, 366), sling=(1050, 340))),
        "crew": (450, 172, "L'équipage perdu", "The lost crew", dict(
            town_captives=(425, 508), town_room=(630, 508), town_flame=(835, 508), town_cage=(1040, 508))),
        "town": (640, 172, "La ville revit", "The town comes back", dict(
            town_lumber=(405, 698), town_inn=(582, 698), town_warehouse=(759, 698), town_gardens=(936, 698), town_rebuilt=(1113, 698), town_favor=(1285, 698))),
        "defence": (830, 172, "Défendre le village", "Defending the village", dict(
            reef_repelled=(400, 888), forest_repelled=(605, 888), crystal_repelled=(810, 888), quarter_freed=(1015, 888), both_repelled=(1220, 888))),
    },
    "reefs": {
        "hermits": (374, 372, "Le lac et les Ermites", "The lake and the Hermits", dict(
            reefs=(390, 546), reef_dungeon=(595, 546), lagoon_hermit=(800, 546), hermit_shield=(1035, 454), deep_hermit=(1035, 626))),
    },
    "forest": {
        "guardian": (230, 540, "L'arbre mort et son Gardien", "The dead tree and its Guardian", dict(
            forest=(375, 486), forest_dungeon=(565, 486), guardian=(755, 486), bark_set=(970, 306), flawless=(970, 486), reactivated=(970, 646),
            power_cut=(1165, 646))),
        "gaze": (788, 172, "Sous le regard", "Under the gaze", dict(gaze=(400, 846))),
    },
    "life": {
        "sky": (112, 172, "Le ciel et ses bêtes", "The sky and its beasts", dict(ray=(400, 170), ride=(605, 170), whale=(810, 170), aquarium=(1015, 170))),
        "table": (292, 172, "Table et repos", "Food and rest", dict(life_root=(400, 350), platter=(605, 350), waking=(810, 350), sleep=(1015, 350))),
        "traces": (472, 172, "Sur les traces des autres", "In others' footsteps", dict(journal=(400, 530), ruins=(605, 530), drift=(810, 530))),
        "machines": (652, 172, "Les machines", "Machines", dict(condenser=(400, 710), machine=(605, 710), converter=(810, 710))),
        "storm": (832, 172, "Éclats et orages", "Shards and storms", dict(storm=(400, 890), crystal_set=(605, 890))),
    },
    "navigation": {
        "crossing": (112, 504, "La traversée", "The crossing", dict(
            nav_root=(400, 330), cell=(640, 230), anchor=(640, 430), route=(870, 430), jump=(1110, 330), dimension=(1400, 172), far=(1400, 330), stand_t3=(1400, 488))),
        "bigger": (640, 172, "Voir plus grand", "Thinking bigger", dict(flywheel=(400, 698), dock=(605, 698), fleet=(810, 698))),
        "mishaps": (836, 172, "Les imprévus", "Mishaps", dict(rescue=(400, 894), standing=(605, 894), wreck=(810, 894))),
    },
}
# Dotted lines (asked by the team, 29 December 2026): only when the first advancement is indispensable to the second when playing normally, and
# never from one page to another. A free advancement has no line: it is arranged by theme.
NEEDS = {
    "castaway": ["root"], "death": ["root"], "ember_heart": ["temple"], "glider": ["forge"], "grapple": ["forge"], "sling": ["glider", "grapple"], "town_inn": ["town_lumber"], "town_gardens": ["town_inn"], "town_warehouse": ["town_inn"], "town_rebuilt": ["town_gardens"],
    "reef_dungeon": ["reefs"], "lagoon_hermit": ["reef_dungeon"], "hermit_shield": ["lagoon_hermit"], "deep_hermit": ["lagoon_hermit"],
    "forest_dungeon": ["forest"], "guardian": ["forest_dungeon"], "bark_set": ["guardian"], "flawless": ["guardian"], "reactivated": ["guardian"],
    "power_cut": ["reactivated"],
    "ride": ["ray"],
    "cell": ["nav_root"], "anchor": ["nav_root"], "route": ["anchor"], "jump": ["cell", "route"], "dimension": ["jump"], "far": ["jump"], "stand_t3": ["jump"],
}
TEXTS = {
    "tab.adventure": ("Aventure", "Adventure"), "tab.life": ("Vie sur place", "Life here"), "tab.navigation": ("Navigation", "Navigation"),
    "next_tag": ("Prochaine étape : %s", "Next step: %s"), "next": ("Prochaine étape", "Next step"), "next_long": ("Prochaine étape du voyage", "Next step of the journey"), "done": ("Obtenu", "Earned"),
    "done_on": ("Obtenu le %s", "Earned on %s"), "todo": ("Pas encore obtenu", "Not earned yet"), "part": ("%s sur %s", "%s of %s"),
    "secret": ("Succès secret", "Secret advancement"), "secret_text": ("Il se dévoile quand on l’obtient.", "It is revealed once earned."),
    "goal": ("Objectif", "Goal"), "challenge": ("Défi", "Challenge"),
    "hint_map": ("Clic : ouvrir un lieu", "Click: open a place"), "hint_sheet": ("Échap : fermer la fiche", "Esc: close the sheet"),
    "hint_page": ("Échap : revenir à la carte", "Esc: back to the map"), "back": ("La carte", "The map"),
    "hint_free": ("Une ligne pointillée relie deux succès quand le premier est nécessaire au second.",
                  "A dotted line joins two advancements when the first is needed for the second."),
    "to_minecraft": ("Succès de Minecraft", "Minecraft's advancements"), "to_rift": ("Succès de The Rift", "The Rift's advancements"),
}


def build(tabs, name_of):
    """Content of journey.json, and the FR / EN texts."""
    out, texts = [], ({}, {})

    def text(key, fr, en):
        texts[0][f"journey.therift.{key}"], texts[1][f"journey.therift.{key}"] = fr, en

    for key, (fr, en) in TEXTS.items():
        text(key, fr, en)
    for tab, entries in tabs.items():
        pages = list(PLACES) if tab == "adventure" else [tab]
        spots = {one: (page, f"{page}_{band}", at) for page in pages for band, v in BANDS[page].items() for one, at in v[4].items()}
        nodes = []
        for a in entries:
            if a.id not in spots:
                raise SystemExit(f"journey_map.py : pas de place pour {a.id}")
            page, band, (x, y) = spots[a.id]
            node = {"id": f"{tab}/{name_of(tab, a.id)}", "icon": f"therift:{a.icon if a.icon != 'whale' else 'milestone_icon'}", "kind": a.kind,
                    "group": page if tab == "adventure" else band, "band": band, "x": x, "y": y}
            if a.secret:
                node["secret"] = True
            if tab == "adventure" and a.id in MAIN:
                node["main"] = True
            if a.id in NEEDS:
                node["from"] = [f"{tab}/{name_of(tab, one)}" for one in NEEDS[a.id]]
            nodes.append(node)
        order = {f"{tab}/{name_of(tab, one)}": i for i, one in enumerate(spots)}
        nodes.sort(key=lambda n: order[n["id"]])
        entry = {"id": tab, "nodes": nodes, "bands": []}
        for page in pages:
            widths = {k: max(x for x, _ in v[4].values()) + 85 for k, v in BANDS[page].items()}
            for k, v in BANDS[page].items():
                entry["bands"].append({"id": f"{page}_{k}", "page": page, "y": v[0], "h": v[1], "w": widths[k] if page == "navigation" else max(widths.values())})
                text(f"place.{page}_{k}", v[2], v[3])
        if tab == "adventure":
            entry["places"] = [{"id": k, "image": v[0], "x": v[1], "y": v[2], "w": v[3], "plate": v[4], "close": v[5], "road": ROADS.get(k, [])}
                               for k, v in PLACES.items()]
            for k, v in PLACES.items():
                text(f"place.{k}", v[6], v[7])
        out.append(entry)
    return {"tabs": out}, texts
