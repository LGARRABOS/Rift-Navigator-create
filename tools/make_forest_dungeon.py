"""Donnees du donjon de la foret petrifiee (etape 6f) : tables de butin des coffres. A relancer apres modification.
Quatre pieces du mecanisme, une par quartier, a coup sur (coffre de la derniere salle)."""
import json
import os
import shutil

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
DATA = os.path.join(ROOT, 'data', 'therift')


def write(path, obj):
    p = os.path.join(DATA, *path.split('/'))
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def item(name, weight, lo=1, hi=1, components=None):
    e = {'type': 'minecraft:item', 'name': name if ':' in name else f'therift:{name}', 'weight': weight}
    fns = []
    if hi > 1:
        fns.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}})
    if components:
        fns.append({'function': 'minecraft:set_components', 'components': components})
    if fns:
        e['functions'] = fns
    return e


COMMON = [item('petrified_bark', 6, 1, 4), item('crystal_shard', 5, 2, 5), item('rift_crystal', 3, 1, 2),
          item('rift_alloy_ingot', 4, 1, 3), item('ember_crystal', 4, 2, 6), item('shard_bread', 5, 2, 4),
          item('lantern_berry', 4, 2, 5), item('minecraft:iron_ingot', 4, 2, 5), item('minecraft:redstone', 3, 3, 8),
          item('minecraft:gold_ingot', 2, 1, 3), item('rift_cell', 2, components={'therift:cell_charge': 8})]
write('loot_table/chests/forest_dungeon/room.json', {'type': 'minecraft:chest', 'pools': [
    {'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 6}, 'entries': COMMON}]})
for quarter in ('crypts', 'galleries', 'archives', 'prisons'):
    write(f'loot_table/chests/forest_dungeon/{quarter}.json', {'type': 'minecraft:chest', 'pools': [
        {'rolls': 1, 'entries': [item('rift_cell', 1, components={'therift:cell_charge': 8})]},
        {'rolls': {'type': 'minecraft:uniform', 'min': 4, 'max': 7}, 'entries': COMMON}]})
write('loot_table/entities/sylvan_guardian.json', {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [item('forest_fragment', 1)]},
    {'rolls': 1, 'entries': [item('blueprint', 1, components={'therift:blueprint_machine': 'therift:rift_crusher'})]},
    {'rolls': 1, 'entries': [item('petrified_bark', 1, 8, 14)]},
    {'rolls': 1, 'entries': [item('rift_alloy_ingot', 1, 4, 8)]}]})
print('tables de butin du donjon ecrites')

# --- Piece du mecanisme : icone (blockbench/dungeons/textures), modele, textes ---

ASSETS = os.path.join(ROOT, 'assets', 'therift')

write('../../assets/therift/models/item/sylvan_guardian_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})

TEXTS = {
    'entity.therift.sylvan_guardian': ('Sylvan Guardian', 'Sylvan Guardian'),
    'entity.therift.petrified_root_spike': ('Petrified Root', 'Petrified Root'),
    'item.therift.sylvan_guardian_spawn_egg': ('Sylvan Guardian Spawn Egg', 'Sylvan Guardian Spawn Egg'),
    'entity.therift.bark_golem': ('Bark Golem', 'Bark Golem'),
    'item.therift.bark_golem_spawn_egg': ('Bark Golem Spawn Egg', 'Bark Golem Spawn Egg'),
    'block.therift.dungeon_drive': ('Dungeon Drive', 'Dungeon Drive'),
    'message.therift.arena_closing': ("L'arène se referme dans %s s", 'The arena closes in %s s'),
    'message.therift.arena_locked': ("Les racines ferment l'arène : plus de fuite", 'Roots seal the arena: no way out'),
    'message.therift.arena_no_escape': ("Les racines de l'arène retiennent tout ce qui veut partir", 'The roots of the arena hold back anything that tries to leave'),
    'message.therift.guardian_heart': ('Son cœur est à nu : frappe-le de face !', 'Its heart is exposed: strike from the front!'),
    'message.therift.guardian_shielded': ("Le Gardien s'enracine : une salle s'est ouverte au bord de l'arène", 'The Guardian takes root: a room has opened at the edge of the arena'),
    'message.therift.guardian_immortal': ("Rien ne l'atteint : la réponse est dans la salle ouverte", 'Nothing can hurt it: the answer lies in the open room'),
    'message.therift.guardian_broken': ("L'écorce se brise : frappe son cœur !", 'The bark shatters: strike its heart!'),
    'message.therift.guardian_final': ("Il se referme sur son cœur : fais-le charger dans un pilier !", 'It closes over its heart: make it charge into a pillar!'),
    'message.therift.guardian_sealed': ("Rien ne l'atteint : seul un pilier peut le briser", 'Nothing can hurt it: only a pillar can break it'),
    'message.therift.guardian_cracked': ('Le pilier a fendu le Gardien !', 'The pillar cracked the Guardian!'),
    'message.therift.guardian_stump': ('Ce pilier est déjà brisé : trouve-en un debout', 'That pillar is already broken: find one still standing'),
    'message.therift.guardian_gather': ('Cache-toi derrière un pilier !', 'Hide behind a pillar!'),
    'message.therift.trial_clock': ('Énigme : %s s', 'Puzzle: %s s'),
    'message.therift.trial_failed': ("Trop tard : la salle te rejette et le Gardien reprend des forces", 'Too late: the room casts you out and the Guardian regains strength'),
    'entity.therift.hurled_stone': ('Hurled Stone', 'Hurled Stone'),
    'message.therift.puzzle_wrong': ('Fausse note : écoute les cristaux et recommence', 'Wrong note: listen to the crystals and start again'),
    'message.therift.dungeon_protected': ('Le gardien de ce lieu protège ses murs', 'The guardian of this place protects its walls'),
    'message.therift.source_lit': ('%s : source rallumée (%s sur %s). Relie-la au cœur du temple', '%s: source lit again (%s of %s). Link it to the heart of the temple'),
    'message.therift.source_dead': ("Source éteinte : %s. Son levier est au fond de ce quartier", 'Dead source: %s. Its lever is at the far end of that quarter'),
    'message.therift.heart_sources': ('Sources rallumées : %s sur %s. Un levier attend au fond de chaque quartier', 'Sources lit: %s of %s. A lever waits at the far end of each quarter'),
    'message.therift.heart_linked': ('Sources reliées au cœur : %s sur %s', 'Sources linked to the heart: %s of %s'),
    'message.therift.forge_asleep': ('La forge dort tant que le Gardien vit', 'The forge sleeps as long as the Guardian lives'),
    'message.therift.forge_awake': ("La forge du donjon s'est rallumée, dans la première salle des prisons", 'The dungeon forge is burning again, in the first room of the prisons'),
    'dungeon.therift.quarter.crypts': ('Cryptes', 'Crypts'),
    'dungeon.therift.quarter.galleries': ('Galeries', 'Galleries'),
    'dungeon.therift.quarter.archives': ('Archives', 'Archives'),
    'dungeon.therift.quarter.prisons': ('Prisons', 'Prisons'),
    'message.therift.mechanism_open': ('La grande porte est ouverte', 'The great door is open'),
}

# --- Carnet du dernier gardien : les indices, sur les pupitres (DungeonNotes) ---
NOTES = {
    1: (('Notebook, first page', 'Carnet, première page'),
        ('They called this hamlet Hollow. We were forty to look after the tree. I am the last one, so I write, and I leave a page wherever someone might need it.',
         "On appelait ce hameau le Creux. Nous étions quarante à veiller sur l'arbre. Je suis le dernier, alors j'écris, et je laisse une page partout où quelqu'un pourrait en avoir besoin."),
        ('Before leaving, my brothers put out the four sources of the temple, one for each quarter. At the far end of each quarter, a lever lights its own again.',
         'Avant de partir, mes frères ont éteint les quatre sources du temple, une par quartier. Au fond de chaque quartier, un levier rallume la sienne.')),
    2: (('Notebook, page of the crypts', 'Carnet, page des cryptes'),
        ('The Guardian sleeps under the temple. In a room at the edge of its arena, four crystals used to sing it to sleep.',
         "Le Gardien dort sous le temple. Dans une salle au bord de son arène, quatre cristaux chantaient pour l'endormir."),
        ('They sing first, always five notes, and then fall silent. Touch them in the same order. One wrong note and they start again: listen, do not hurry.',
         "Ils chantent d'abord, toujours cinq notes, puis se taisent. Touche-les dans le même ordre. Une fausse note, et ils recommencent : écoute, ne te presse pas.")),
    3: (('Notebook, page of the galleries', 'Carnet, page des galeries'),
        ('We dug these galleries to feed the arena. One conduit still runs through a small room there, from one crystal to another.',
         "Nous avons creusé ces galeries pour nourrir l'arène. Un conduit traverse encore une petite salle là-bas, d'un cristal à l'autre."),
        ('Its pieces have turned with the quakes. Turn them by hand, starting from the first crystal, until each one touches the next. Sparks run where the current passes.',
         "Ses morceaux ont tourné avec les secousses. Tourne-les à la main, en partant du premier cristal, jusqu'à ce que chacun touche le suivant. Des étincelles courent là où le courant passe.")),
    4: (('Notebook, page of the archives', 'Carnet, page des archives'),
        ('Three steles, three symbols. The fresco behind them tells which one goes where, but our masters never put them in the right order.',
         'Trois stèles, trois symboles. La fresque derrière elles dit lequel va où, mais nos maîtres ne les ont jamais mis dans le bon ordre.'),
        ('Count the candles. A stele with two candles copies the symbol that has two candles on the fresco. But each stele drags the next one along: begin with the single candle.',
         'Compte les bougies. Une stèle à deux bougies recopie le symbole qui a deux bougies sur la fresque. Mais chaque stèle entraîne la suivante : commence par celle à une bougie.')),
    5: (('Notebook, page of the prisons', 'Carnet, page des prisons'),
        ('Its bark turns blades aside. Its heart does not. It opens when the Guardian tires, after three or four blows, or when it charges into a pillar. Stand in front of it, then strike.',
         "Son écorce détourne les lames. Son cœur, non. Il s'ouvre quand le Gardien se fatigue, après trois ou quatre coups, ou quand il charge dans un pilier. Place-toi devant lui, et frappe."),
        ('When it takes root and nothing hurts it any more, leave it. Look for the room that has just opened. But do not linger there: it only bears you for so long, and the Guardian heals if you fail.',
         "Quand il s'enracine et que plus rien ne le blesse, laisse-le. Cherche la salle qui vient de s'ouvrir. Mais n'y traîne pas : elle ne te supporte qu'un temps, et le Gardien guérit si tu échoues."),
        ('When it gathers light in its chest, get behind a pillar, even a broken one. Nothing else stops that breath.',
         "Quand il rassemble la lumière dans sa poitrine, passe derrière un pilier, même brisé. Rien d'autre n'arrête ce souffle."),
        ('Near its end it closes over its heart, and no blade will do. Put a whole pillar at your back, let it charge, step aside. Enter only when you are ready: the roots close behind you.',
         "Vers la fin, il se referme sur son cœur, et aucune lame n'y peut rien. Mets un pilier entier derrière toi, laisse-le charger, écarte-toi. N'entre que si tu es prêt : les racines se referment derrière toi.")),
    6: (('Notebook, page of the temple', 'Carnet, page du temple'),
        ('Four sources, a single heart. When a source burns, its light runs along the floor and stops where the conduit is broken.',
         "Quatre sources, un seul cœur. Quand une source brûle, sa lumière court au sol et s'arrête là où le conduit est rompu."),
        ('Turn the pieces by hand until the light reaches the heart. When all four lines burn, the great door comes undone.',
         "Tourne les morceaux à la main, jusqu'à ce que la lumière touche le cœur. Quand les quatre lignes brûlent, la grande porte se défait.")),
}
for n, (title, *pages) in NOTES.items():
    TEXTS[f'book.therift.forest_note_{n}.title'] = title[::-1]
    for p, page in enumerate(pages, 1):
        TEXTS[f'book.therift.forest_note_{n}.page_{p}'] = page[::-1]
# --- Voix du boss final a la premiere entree (texte valide par Luc, sans aucun indice) ---
TEXTS.update({
    'voice.therift.dungeon_forest_1': ("Une forêt morte, et un gardien qui dort dessous. Voilà ce qu'il reste d'elle.",
                                       'A dead forest, and a guardian sleeping beneath it. That is all that is left of her.'),
    'voice.therift.dungeon_forest_2': ("Ils sont tous descendus ici avant toi. Aucun n'est remonté.",
                                       'They all came down here before you. None of them came back up.'),
    'voice.therift.dungeon_forest_3': ("Réveille-le donc. Il n'a rien écrasé depuis longtemps.",
                                       'Wake it, then. It has not crushed anything in a long time.'),
})
for i, lang in enumerate(('fr_fr', 'en_us')):
    p = os.path.join(ASSETS, 'lang', f'{lang}.json')
    with open(p, encoding='utf8') as f:
        obj = json.load(f)
    for old in [k for k in obj if 'dungeon_mechanism_part' in k or k.split('.')[-1] in ('mechanism_parts', 'mechanism_energy', 'mechanism_holes', 'mechanism_battery')]:
        del obj[old]
    obj.update({k: v[i] for k, v in TEXTS.items()})
    with open(p, 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps(obj, indent=2, ensure_ascii=False) + '\n')
print('piece du mecanisme et textes ecrits')

# --- Moteur cache des engrenages, oeuf du mini golem ---
write('../../assets/therift/blockstates/dungeon_drive.json', {'variants': {'': {'model': 'therift:block/chiseled_forest_dungeon_bricks'}}})
write('../../assets/therift/models/item/bark_golem_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})

# --- Sons du combat et des enigmes (fil des sons, valides par Luc le 24 decembre 2026) ---
SOUNDS = {
    'creature.sylvan_guardian.immortal': ("Le Sylvan Guardian s'enracine", 'Sylvan Guardian takes root'),
    'creature.sylvan_guardian.shield_hit': ('La coque de cristal tient', 'Crystal shell holds'),
    'creature.sylvan_guardian.shield_break': ('La coque de cristal se brise', 'Crystal shell shatters'),
    'creature.bark_golem.ambient': ('Le Bark Golem grince', 'Bark Golem creaks'),
    'creature.bark_golem.hurt': ('Le Bark Golem est blessé', 'Bark Golem hurts'),
    'creature.bark_golem.death': ("Le Bark Golem s'effondre", 'Bark Golem collapses'),
    'creature.bark_golem.spawn': ('Un Bark Golem sort du sol', 'Bark Golem rises from the ground'),
    'dungeon.arena_lock': ('Les racines scellent la porte', 'Roots seal the door'),
    'dungeon.arena_unlock': ('Les racines se retirent', 'Roots withdraw'),
    'dungeon.arena_warning': ("L'arène va se fermer", 'Arena about to close'),
    'dungeon.puzzle_note_1': ('Note de cristal', 'Crystal note'),
    'dungeon.puzzle_note_2': ('Note de cristal', 'Crystal note'),
    'dungeon.puzzle_note_3': ('Note de cristal', 'Crystal note'),
    'dungeon.puzzle_note_4': ('Note de cristal', 'Crystal note'),
    'dungeon.puzzle_turn': ('Une pierre pivote', 'Stone turns'),
    'dungeon.puzzle_wrong': ('Mauvais ordre', 'Wrong order'),
    'dungeon.puzzle_solved': ('Énigme résolue', 'Puzzle solved'),
    'dungeon.brazier_light': ("Un brasero s'allume", 'Brazier lights up'),
    'dungeon.well_ambient': ('Le vent gronde dans le puits', 'Wind howls in the well'),
}
p = os.path.join(ASSETS, 'sounds.json')
with open(p, encoding='utf8') as f:
    index = json.load(f)
langs = [{}, {}]
for name, (fr, en) in SOUNDS.items():
    part, file = ('creature', name[9:].replace('.', '_')) if name.startswith('creature.') else name.split('.')
    folder = os.path.join(ASSETS, 'sounds', part)
    files = [n for n in [file] + [f'{file}{i}' for i in range(1, 7)] if os.path.exists(os.path.join(folder, n + '.ogg'))]
    assert files, name
    sounds = [f'therift:{part}/{n}' for n in files]
    if name == 'dungeon.well_ambient':
        sounds = [{'name': sounds[0], 'stream': True}]
    sub = f'subtitles.therift.{name}'
    index[f'dimension.{name}'] = {'subtitle': sub, 'sounds': sounds}
    langs[0][sub], langs[1][sub] = fr, en
with open(p, 'w', encoding='utf8', newline='\n') as f:
    f.write(json.dumps(index, indent=2, ensure_ascii=False) + '\n')
for lang, texts in zip(('fr_fr', 'en_us'), langs):
    p = os.path.join(ASSETS, 'lang', f'{lang}.json')
    with open(p, encoding='utf8') as f:
        obj = json.load(f)
    obj.update(texts)
    with open(p, 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps(obj, indent=2, ensure_ascii=False) + '\n')
