"""Data of the petrified forest dungeon (step 6f): loot tables of the chests. To be run again after a change.
Four pieces of the mechanism, one per quarter, guaranteed (chest of the last room)."""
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
# Tomb of the crypts, opened when the old guardian is defeated: the best chest of the dungeon.
LEVELS = {'type': 'minecraft:uniform', 'min': 24, 'max': 32}
def enchanted(name):
    return {'type': 'minecraft:item', 'name': name, 'functions': [
        {'function': 'minecraft:enchant_with_levels', 'levels': LEVELS, 'options': '#minecraft:on_random_loot'}]}
# Rematch against the guardian: one chest per fighter.
LEVELS = {'type': 'minecraft:uniform', 'min': 32, 'max': 39}
GEAR = [f'therift:petrified_bark_{n}' for n in ('sword', 'axe', 'pickaxe', 'helmet', 'chestplate', 'leggings', 'boots', 'shield', 'bow')]
write('loot_table/chests/forest_dungeon/rematch.json', {'type': 'minecraft:chest', 'pools': [
    {'rolls': 2, 'entries': [enchanted(n) for n in GEAR]},
    {'rolls': 3, 'entries': [enchanted('minecraft:book')]},
    {'rolls': 1, 'entries': [item('minecraft:golden_apple', 1, 2, 4)]},
    {'rolls': 1, 'entries': [item('rift_core', 1, 2, 4)]},
    {'rolls': 2, 'entries': [item('rift_cell_reinforced', 1, components={'therift:cell_charge': 32})]},
    {'rolls': 1, 'entries': [item('petrified_bark', 1, 12, 20)]},
    {'rolls': 1, 'entries': [item('rift_alloy_ingot', 1, 8, 14)]}]})
print('tables de butin du donjon ecrites')

# --- Piece of the mechanism: icon (blockbench/dungeons/textures), model, texts ---

ASSETS = os.path.join(ROOT, 'assets', 'therift')

write('../../assets/therift/models/item/sylvan_guardian_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})

TEXTS = {
    'entity.therift.sylvan_guardian': ('Sylvan Guardian', 'Sylvan Guardian'),
    'entity.therift.petrified_root_spike': ('Petrified Root', 'Petrified Root'),
    'item.therift.sylvan_guardian_spawn_egg': ('Sylvan Guardian Spawn Egg', 'Sylvan Guardian Spawn Egg'),
    'entity.therift.bark_golem': ('Bark Golem', 'Bark Golem'),
    'item.therift.bark_golem_spawn_egg': ('Bark Golem Spawn Egg', 'Bark Golem Spawn Egg'),
    'block.therift.dungeon_drive': ('Dungeon Drive', 'Dungeon Drive'),
    'message.therift.arena_closing': ("L'arène se referme", "The arena is closing"),
    'message.therift.arena_locked': ("Plus de fuite", "No way out"),
    'message.therift.arena_no_escape': ("Les racines de l'arène te retiennent", "The roots of the arena hold you back"),
    'message.therift.trial_clock': ('Énigme : %s s', 'Puzzle: %s s'),
    'entity.therift.hurled_stone': ('Hurled Stone', 'Hurled Stone'),
    'message.therift.dungeon_renewing': ("Le donjon se reforme, te voici devant son seuil", "The dungeon takes shape again, you stand at its door"),
    'message.therift.dungeon_protected': ("Le Gardien protège ces murs", "The Guardian protects these walls"),
    'message.therift.no_liquid': ('Aucun liquide ne tient dans ce lieu', 'No liquid holds in this place'),
    'message.therift.island_protected': ('Crash Island reste comme elle est', 'Crash Island stays as it is'),
    'message.therift.source_lit': ("%s : source %s sur %s rallumée. Elle attend d'être reliée au temple", "%s: source %s of %s lit. It waits to be linked to the temple"),
    'message.therift.source_dead': ("Source éteinte : %s. Son levier est au fond de ce quartier", 'Dead source: %s. Its lever is at the far end of that quarter'),
    'message.therift.heart_sources': ('Sources rallumées : %s sur %s. Un levier attend au fond de chaque quartier', 'Sources lit: %s of %s. A lever waits at the far end of each quarter'),
    'message.therift.heart_linked': ("Sources reliées : %s sur %s", "Sources linked: %s of %s"),
    'message.therift.forge_asleep': ("L'atelier dort tant que le Gardien vit", 'The workshop sleeps as long as the Guardian lives'),
    'message.therift.forge_awake': ("Le donjon s'apaise. La bibliothèque s'ouvre derrière l'arène. Le sceau du tombeau des cryptes est rompu", "The dungeon grows quiet. The library opens behind the arena. The seal on the tomb in the crypts is broken"),
    'message.therift.rematch_won': ("La machine s'est arrêtée pour de bon. La grille de la mine s'est ouverte", "The machine has stopped for good. The gate of the mine has opened"),
    'message.therift.mine_sealed': ("La grille tient encore à la machine endormie plus bas",
                                    'The gate is still bound to the machine asleep below'),
    'message.therift.veins_sealed': ("La machine endormie plus bas tient encore ces filons",
                                     "The machine sleeping below still holds these veins"),
    'entity.therift.sylvan_guardian_reactivated': ('Reactivated Guardian', 'Reactivated Guardian'),
    'message.therift.rematch_warning': ('Cette machine est bien plus forte que la première. Actionne encore le levier pour la réactiver',
                                        'This machine is far stronger than the first. Pull the lever again to reactivate it'),
    'message.therift.library_asleep': ('Les livres se taisent tant que le Gardien vit', 'The books keep silent as long as the Guardian lives'),
    'message.therift.tomb_sealed': ('Ce tombeau reste scellé tant que le Gardien vit', 'This tomb stays sealed as long as the Guardian lives'),
    'message.therift.tomb_open': ("Le tombeau cachait un escalier", 'The tomb was hiding a staircase'),
    'dungeon.therift.quarter.crypts': ('Cryptes', 'Crypts'),
    'dungeon.therift.quarter.galleries': ('Galeries', 'Galleries'),
    'dungeon.therift.quarter.archives': ('Archives', 'Archives'),
    'dungeon.therift.quarter.prisons': ('Prisons', 'Prisons'),
    'message.therift.door_wakes': ('La grande porte se réveille', 'The great door awakens'),
    'message.therift.mechanism_open': ('La grande porte est ouverte', 'The great door is open'),
}

# --- Voice of the final boss at the first entry (text approved by the team, without any hint) ---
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
    for old in [k for k in obj if 'dungeon_mechanism_part' in k or 'forest_note_' in k or k.split('.')[-1] in ('mechanism_parts', 'mechanism_energy', 'mechanism_holes', 'mechanism_battery')]:
        del obj[old]
    obj.update({k: v[i] for k, v in TEXTS.items()})
    with open(p, 'w', encoding='utf8', newline='\n') as f:
        f.write(json.dumps(obj, indent=2, ensure_ascii=False) + '\n')
print('piece du mecanisme et textes ecrits')

# --- Hidden motor of the gears, egg of the mini golem ---
write('../../assets/therift/blockstates/dungeon_drive.json', {'variants': {'': {'model': 'therift:block/chiseled_forest_dungeon_bricks'}}})
for egg in ('bark_golem',):
    write(f'../../assets/therift/models/item/{egg}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})

# --- Sounds of the fight and the puzzles (sounds thread, approved by the team on 24 December 2026) ---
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
