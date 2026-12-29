#!/usr/bin/env python3
"""Journaux des anciens naufrages de The Rift (jalon 6a) : python tools/make_journals.py

Ecrit loot_table/chests/crash_island/journals_<lieu>.json (un livre ecrit tire parmi ceux du lieu), ajoute une
reserve qui y renvoie dans les tables des coffres de la colonie, et fusionne les textes (FR/EN) dans les fichiers de
langue (cles book.therift.journal_<n>.*). Les pages sont des textes traduisibles : chaque joueur les lit dans sa
langue. Modifier ce script puis le relancer.
"""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
LOOT = os.path.join(ROOT, 'data', 'therift', 'loot_table', 'chests', 'crash_island')
LANG = os.path.join(ROOT, 'assets', 'therift', 'lang')

# (lieu, titre EN, titre FR, auteur, [(page EN, page FR), ...])
JOURNALS = [
    ('refuge', 'Captain\'s Log', 'Journal du capitaine', 'Capt. Ines Varga', [
        ('Day 1. The jump went red. The vortex screamed and spat us out above this island. The Albatross landed '
         'in a clearing as if a hand had set her down. Nothing broken. Yet she will not lift. The props spin, '
         'the balloons pull, and the hull stays fixed to the ground.',
         'Jour 1. Le saut a viré au rouge. Le vortex a hurlé et nous a recrachés au-dessus de cette île. '
         'L\'Albatros s\'est posé dans une clairière comme si une main l\'avait déposé. Rien de cassé. Pourtant '
         'il ne décolle plus. Les hélices tournent, les ballons tirent, et la coque reste clouée au sol.'),
        ('The cells are empty, drained to the last unit. No jump is possible. East of the clearing we found a '
         'colony built from the wrecks of other airships. Nobody lives there. We are not the first to fall '
         'into the Rift.',
         'Les cellules sont vides, jusqu\'à la dernière unité. Aucun saut n\'est possible. À l\'est de la '
         'clairière, nous avons trouvé une colonie bâtie avec les épaves d\'autres dirigeables. Personne n\'y '
         'vit. Nous ne sommes pas les premiers à tomber dans la faille.'),
    ]),
    ('refuge', 'Quartermaster\'s Notes', 'Notes de l\'intendant', 'Oskar Lind', [
        ('Stores: seeds, a little bread, rope, tools from the old crews. Vanilla seeds will not take on the '
         'violet soil. The greenhouse keeps a few beds of real earth: that is where we grow wheat for now.',
         'Réserves : graines, un peu de pain, cordages, outils des anciens équipages. Les graines de chez nous '
         'ne prennent pas sur la terre violette. La serre garde quelques carrés de vraie terre : c\'est là que '
         'nous faisons pousser le blé pour l\'instant.'),
        ('Shard wheat grows wild in the grass here. It wants tilled rift dirt and rift water. The berries on '
         'the low bushes are sweet. Do not eat the mushrooms that pulse: we do not know them yet.',
         'Le blé d\'éclat pousse à l\'état sauvage dans l\'herbe d\'ici. Il lui faut de la terre de faille '
         'labourée et de l\'eau de faille. Les baies des petits buissons sont sucrées. Ne mangez pas les '
         'champignons qui pulsent : on ne les connaît pas encore.'),
    ]),
    ('house', 'Diary of a Deckhand', 'Carnet d\'un matelot', 'Theo Marsh', [
        ('I jumped off the dock today to test the air. I fell slowly, far too slowly, and landed without a '
         'scratch. Everything here weighs less. You leap higher, you fall softer. Do not trust it near the '
         'edge: below the islands there is only the void, and the void kills.',
         'J\'ai sauté du quai aujourd\'hui pour essayer l\'air. Je suis tombé lentement, beaucoup trop '
         'lentement, et j\'ai atterri sans une égratignure. Tout pèse moins ici. On saute plus haut, on tombe '
         'plus doucement. Méfiance au bord : sous les îles, il n\'y a que le vide, et le vide tue.'),
        ('The clouds between the islands bear your weight from above and bounce you like slime. From below you '
         'pass straight through them. Crouch to stand on one. With a little nerve, one can hop from cloud to '
         'cloud.',
         'Les nuages entre les îles portent qui marche dessus et le font rebondir comme le slime. Par en '
         'dessous, on passe au travers. Accroupi, on peut s\'y poser. Avec un peu de cran, on saute de nuage '
         'en nuage.'),
    ]),
    ('house', 'The Pulse', 'La pulsation', 'Dr. Amara Quell', [
        ('There is no sun and no night here. Instead the Rift breathes: about ten minutes of calm light, '
         'then the sky darkens for three. The glowing mushrooms go out at the same moment. Every time, '
         'without fail.',
         'Ici, ni soleil ni nuit. À la place, la faille respire : environ dix minutes de lumière calme, puis le '
         'ciel s\'assombrit pendant trois. Les champignons lumineux s\'éteignent au même moment. À chaque '
         'fois, sans exception.'),
        ('The old crews wrote that worse things roam during the dark phase. I believe them. Light your '
         'houses, keep a bed close, and never stay out in the open when the sky goes black.',
         'Les anciens équipages écrivaient que des choses pires rôdent pendant la phase sombre. Je les crois. '
         'Éclairez vos maisons, gardez un lit à portée et ne restez jamais à découvert quand le ciel devient '
         'noir.'),
    ]),
    ('house', 'Survey of the Islands', 'Relevé des îles', 'Lt. Corin Hale', [
        ('From the lighthouse I counted four kinds of land. Near us, the floating reefs: violet trees, water, '
         'plain ore. Past them, a forest turned to stone and crystal, silent and cold. Further, fields of '
         'glowing crystal clusters.',
         'Du phare, j\'ai compté quatre sortes de terres. Près de nous, les récifs flottants : arbres violets, '
         'eau, minerais courants. Derrière eux, une forêt changée en pierre et en cristal, froide et silencieuse. '
         'Plus loin, des champs de grappes de cristal lumineuses.'),
        ('And then the abyss: almost no islands, a dark fog, and shapes moving inside it. Each wild land hides '
         'a ruin older than any crew. Something guards each of them.',
         'Et puis l\'abîme : presque plus d\'îles, une brume sombre, et des formes qui bougent dedans. Chaque '
         'terre sauvage cache une ruine plus ancienne que tous les équipages. Quelque chose garde chacune '
         'd\'elles.'),
    ]),
    ('house', 'Letter Never Sent', 'Lettre jamais envoyée', 'Mira', [
        ('Dear Jonah, if this ever reaches you, know that we are alive. The island is beautiful in its strange '
         'way. The water is violet and tastes of nothing. The grass hums when the sky pulses.',
         'Cher Jonah, si cette lettre te parvient un jour, sache que nous sommes vivants. L\'île est belle à sa '
         'façon étrange. L\'eau est violette et n\'a aucun goût. L\'herbe bourdonne quand le ciel pulse.'),
        ('The captain says there is a way home: a beacon, built from pieces found in the ruins. I will keep '
         'this letter until then. Do not wait for me at the anchor. Wait for me at home.',
         'Le capitaine dit qu\'il existe un moyen de rentrer : une balise, faite de pièces trouvées dans les '
         'ruines. Je garde cette lettre jusque-là. Ne m\'attends pas à l\'ancre. Attends-moi à la maison.'),
    ]),
    ('warehouse', 'Engineer\'s Ledger', 'Registre de l\'ingénieur', 'Hesper Kade', [
        ('The machine in the airship\'s engine room is a rift condenser. It drinks the Rift itself and gives back energy, in '
         'the same units as our cells. It is broken: cracked core, torn coils. The parts must be on the '
         'island or in the colony.',
         'La machine de l\'atelier, dans la queue du dirigeable, est un condensateur de faille. Elle boit la faille elle-même et rend de '
         'l\'énergie, dans les mêmes unités que nos cellules. Elle est cassée : cœur fêlé, bobines arrachées. '
         'Les pièces doivent être sur l\'île ou dans la colonie.'),
        ('Once it runs, conduits carry the energy from block to block, and a battery stores it. The crews '
         'before us drew plans for machines that work on rift energy alone. No rotation needed. Find the '
         'blueprints.',
         'Une fois qu\'il marche, des conduits portent l\'énergie de bloc en bloc, et une batterie la stocke. '
         'Les équipages d\'avant ont dessiné des machines qui marchent à l\'énergie de faille seule, sans '
         'rotation. Trouvez les plans.'),
    ]),
    ('warehouse_parts', 'The Way Out', 'La sortie', 'Unknown', [
        ('The compass in the refuge trunk always shows where to go next. First the temple hidden under the face of stone, '
         'at the north-west of the island. Its heart of ember wakes the forge of the airship.',
         'La boussole, dans la malle du refuge, montre toujours où aller ensuite. D\'abord le temple caché sous le visage de '
         'pierre, au nord-ouest de l\'île. Son cœur de braise réveille la forge du dirigeable.'),
        ('The forge makes a grapple and a glider. With both, the void is only a road. Hook an island, let go, open the wing, '
         'and hook the next one.',
         'La forge fabrique un grappin et un planeur. Avec les deux, le vide n\'est plus qu\'une route. Accrochez une île, '
         'lâchez, ouvrez l\'aile, et accrochez la suivante.'),
        ('Four ruins, four guardians. An eye watches the lands beyond the reefs and throws back whoever comes too soon. The '
         'hermit of the reefs falls first, and the eye lets you into the forest.',
         'Quatre ruines, quatre gardiens. Un œil surveille les terres au-delà des récifs et rejette qui vient trop tôt. '
         'L\'ermite des récifs tombe en premier, et l\'œil vous laisse entrer dans la forêt.'),
        ('We never went further. The heart of the Rift lies deep in the abyss, and what keeps it has no fixed shape. Good luck '
         'to whoever reads this.',
         'Nous ne sommes jamais allés plus loin. Le cœur de la faille est au fond de l\'abîme, et ce qui le garde n\'a pas de '
         'forme fixe. Bonne chance à qui lira ceci.'),
    ]),
]


# Manuel de l'equipement (demande de Luc, 24/12/2026) : a coup sur dans les entrepots, et a l'etabli (livre + cristal de faille)
HANDBOOK = ('Gear of the Rift', 'L\'équipement de la faille', 'Quartermaster Lind', [
    ('Tools and armour do not age here as they do at home. Three metals, three tempers. I have written down what we '
     'learned, so that nobody breaks a last pickaxe far from the colony.',
     'Ici, outils et armures ne vieillissent pas comme chez nous. Trois familles, trois caractères. J\'ai noté ce que '
     'nous avons appris, pour que personne ne casse sa dernière pioche loin de la colonie.'),
    ('TOOLS FROM HOME\n\nThe Rift gnaws at them: they wear out twice as fast here. Keep them for the trip back.',
     'OUTILS DE CHEZ NOUS\n\nLa faille les ronge : ici, ils s\'usent deux fois plus vite. Gardez-les pour le retour.'),
    ('RIFT CRYSTAL\n\nIt mends itself, slowly, as long as you are in the Rift: one point every ten seconds or so. Wear '
     'it or keep it in your bag, but not in your hands. Armour you wear waits for the fight to be over.',
     'CRISTAL DE FAILLE\n\nIl se répare seul, lentement, tant que vous êtes dans la faille : environ un point toutes les '
     'dix secondes. Portez-le ou rangez-le dans le sac, mais pas dans les mains. L\'armure portée attend la fin du combat.'),
    ('During a storm the crystal drinks the lightning in the air and mends four times faster. Away from the Rift, it no '
     'longer mends at all.',
     'Pendant une tempête, le cristal boit la foudre qui est dans l\'air et se répare quatre fois plus vite. Hors de la '
     'faille, il ne se répare plus.'),
    ('PETRIFIED BARK\n\nHeavy and patient. Its weapons slow whatever they hit for three seconds. Its armour keeps you on '
     'your feet: each piece takes a tenth off the blows that push you back.',
     'ÉCORCE PÉTRIFIÉE\n\nLourde et patiente. Ses armes ralentissent ce qu\'elles touchent pendant trois secondes. Son '
     'armure vous garde debout : chaque pièce retire un dixième du recul.'),
    ('SHIELDS AND BOWS\n\nThe crystal bow draws fast, the bark bow slowly, but it hits harder and slows. A raised bark '
     'shield slows whoever strikes it. The great Guardian knocks any shield down.',
     'BOUCLIERS ET ARCS\n\nL\'arc de cristal se tend vite ; celui d\'écorce lentement, mais il frappe plus fort et ralentit. '
     'Le bouclier d\'écorce ralentit qui le frappe. Le grand Gardien, lui, fait tomber tout bouclier.'),
    ('MY ADVICE\n\nCrystal for the long days of digging. Bark near the edge, where one push is enough to lose a friend.',
     'MON CONSEIL\n\nLe cristal pour les longues journées de mine. L\'écorce près du bord, là où une poussée suffit à '
     'perdre un ami.'),
])


def halves(text):
    """Coupe un texte en deux a la fin de phrase la plus proche du milieu (une page de livre tient ~200 caracteres)."""
    cuts = [i + 1 for i, ch in enumerate(text) if ch in '.:!?' and i + 1 < len(text) and text[i + 1] == ' ']
    if not cuts:
        return [text]
    cut = min(cuts, key=lambda i: abs(i - len(text) / 2))
    return [text[:cut].strip(), text[cut:].strip()]


def split_pages(pages):
    """Pages EN/FR coupees en deux des que l'une depasse 180 caracteres (meme nombre de pages dans les deux langues)."""
    out = []
    for en, fr in pages:
        if max(len(en), len(fr)) > 180:
            e, f = halves(en), halves(fr)
            if len(e) == len(f) == 2:
                out += list(zip(e, f))
                continue
        out.append((en, fr))
    return out


def key(n, part):
    return f'book.therift.journal_{n}.{part}'


def book_entry(n, title_en, author, pages):
    content = {
        'title': title_en[:32],
        'author': author,
        'generation': 3,
        'pages': [json.dumps({'translate': key(n, f'page_{p + 1}')}) for p in range(len(pages))],
        'resolved': True,
    }
    return {'type': 'minecraft:item', 'name': 'minecraft:written_book', 'functions': [{
        'function': 'minecraft:set_components',
        'components': {
            'minecraft:written_book_content': content,
            'minecraft:custom_name': json.dumps({'translate': key(n, 'title'), 'italic': False}),
        }}]}


def load(path):
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def save(path, data):
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


def main():
    places = {}
    en, fr = {}, {}
    for n, (place, title_en, title_fr, author, pages) in enumerate(JOURNALS, 1):
        pages = split_pages(pages)
        places.setdefault(place, []).append(book_entry(n, title_en, author, pages))
        en[key(n, 'title')] = title_en
        fr[key(n, 'title')] = title_fr
        for p, (page_en, page_fr) in enumerate(pages, 1):
            en[key(n, f'page_{p}')] = page_en
            fr[key(n, f'page_{p}')] = page_fr
    for place, entries in places.items():
        table = f'therift:chests/crash_island/journals_{place}'
        save(os.path.join(LOOT, f'journals_{place}.json'), {
            'type': 'minecraft:chest', 'random_sequence': table,
            'pools': [{'rolls': 1, 'entries': entries}]})
        chest_path = os.path.join(LOOT, f'{place}.json')
        chest = load(chest_path)
        chest['pools'] = [pool for pool in chest['pools'] if not any(
            e.get('type') == 'minecraft:loot_table' and str(e.get('value', '')).startswith('therift:chests/crash_island/journals')
            for e in pool.get('entries', []))]
        chest['pools'].append({'rolls': 1, 'entries': [{'type': 'minecraft:loot_table', 'value': table}]})
        save(chest_path, chest)
    title_en, title_fr, author, pages = HANDBOOK
    book = book_entry('gear', title_en, author, pages)
    en[key('gear', 'title')], fr[key('gear', 'title')] = title_en, title_fr
    for p, (page_en, page_fr) in enumerate(pages, 1):
        en[key('gear', f'page_{p}')], fr[key('gear', f'page_{p}')] = page_en, page_fr
    for place in ('warehouse', 'warehouse_parts'):
        path = os.path.join(LOOT, f'{place}.json')
        chest = load(path)
        chest['pools'] = [pool for pool in chest['pools'] if 'journal_gear' not in json.dumps(pool)]
        chest['pools'].append({'rolls': 1, 'entries': [book]})
        save(path, chest)
    save(os.path.join(ROOT, 'data', 'therift', 'recipe', 'crafting', 'items', 'gear_handbook.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'minecraft:book'}, {'item': 'therift:rift_crystal'}],
        'result': {'id': 'minecraft:written_book', 'count': 1, 'components': book['functions'][0]['components']}})
    for lang, texts in (('en_us', en), ('fr_fr', fr)):
        path = os.path.join(LANG, f'{lang}.json')
        data = {k: v for k, v in load(path).items() if not k.startswith('book.therift.journal_')}
        data.update(texts)
        save(path, data)
    print(f'{len(JOURNALS)} journaux, {len(places)} lieux')


if __name__ == '__main__':
    main()
