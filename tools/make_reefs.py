# Ressources des blocs de l'ancien fond marin (ReefContent) : textures, blockstates, modeles, butin, tags, recettes, langues.
# Textures sources : blockbench/biomes/proposition_recifs/textures (validees par Luc le 27 decembre 2026).
# Lancer depuis la racine, apres make_biomes.py : python -I tools/make_reefs.py
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_terrain import ASSETS, DATA, NS, RES, TEX, b, ids, item, merge_tag, model, bs, table, write  # noqa: E402

SRC = Path(__file__).resolve().parent.parent / 'blockbench/biomes/proposition_recifs/textures'
NAMES = {
    'reef_sand': 'Reef Sand', 'shell_gravel': 'Shell Gravel', 'reef_sandstone': 'Reef Sandstone',
    'rose_coral_block': 'Rose Coral Block', 'amber_coral_block': 'Amber Coral Block',
    'turquoise_coral_block': 'Turquoise Coral Block', 'bleached_coral_block': 'Bleached Coral Block',
    'rose_coral': 'Rose Coral', 'amber_coral': 'Amber Coral', 'turquoise_coral': 'Turquoise Coral',
    'bleached_coral': 'Bleached Coral', 'sea_anemone': 'Sea Anemone', 'tube_sponge': 'Tube Sponge',
    'giant_kelp': 'Giant Kelp', 'barnacled_planks': 'Barnacled Planks',
}
CUBES = [n for n in NAMES if n.endswith(('_block', 'sand', 'gravel', 'sandstone', 'planks'))]
CROSSES = ['rose_coral', 'amber_coral', 'turquoise_coral', 'bleached_coral', 'sea_anemone']
COPY = {'hull': 'barnacled_planks', 'rift_kelp': 'giant_kelp_stem', 'rift_kelp_bulb': 'giant_kelp_bulb', 'rift_kelp_top': 'giant_kelp_tip'}


def cross(name):
    model(name, {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': b(name)}})


def flat(name, tex):
    write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': b(tex)}})


def tube(frm, to):
    x0, y0, z0 = frm
    x1, y1, z1 = to
    side = {'uv': [x0, 16 - y1, x1, 16], 'texture': '#t'}
    return {'from': frm, 'to': to, 'faces': {**{f: dict(side) for f in ('north', 'south', 'east', 'west')},
                                             'up': {'uv': [x0, z0, x1, z1], 'texture': '#t'}}}


def main():
    for src in SRC.glob('*.png'):
        shutil.copy(src, TEX / f'{COPY.get(src.stem, src.stem)}.png')
    for n in CUBES:
        model(n, {'parent': 'minecraft:block/cube_all', 'textures': {'all': b(n)}})
        bs(n, {'variants': {'': [{'model': b(n), 'y': y} for y in (0, 90, 180, 270)] if n in ('reef_sand', 'shell_gravel') else {'model': b(n)}}})
        item(n)
    for n in CROSSES:
        cross(n)
        bs(n, {'variants': {'': {'model': b(n)}}})
        flat(n, n)
    model('tube_sponge', {'render_type': 'minecraft:cutout', 'textures': {'particle': b('tube_sponge'), 't': b('tube_sponge')}, 'elements': [
        tube([2, 0, 3], [7, 13, 8]), tube([8, 0, 8], [13, 9, 13]), tube([9, 0, 2], [13, 6, 6]), tube([3, 0, 10], [7, 7, 14])]})
    bs('tube_sponge', {'variants': {'': {'model': b('tube_sponge')}}})
    flat('tube_sponge', 'tube_sponge')
    for part in ('stem', 'bulb', 'tip'):
        cross(f'giant_kelp_{part}')
    bs('giant_kelp', {'variants': {f'part={p}': {'model': b(f'giant_kelp_{p}')} for p in ('stem', 'bulb', 'tip')}})
    flat('giant_kelp', 'giant_kelp_bulb')
    for n in NAMES:
        table(n, [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{n}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}])
    mc = RES / 'data/minecraft/tags/block'
    merge_tag(mc / 'mineable/shovel.json', ids(['reef_sand', 'shell_gravel']))
    merge_tag(mc / 'mineable/axe.json', ids(['barnacled_planks']))
    merge_tag(mc / 'mineable/pickaxe.json', ids(['reef_sandstone'] + [n for n in NAMES if n.endswith('_coral_block')]))
    for reg in ('block', 'item'):
        merge_tag(RES / f'data/minecraft/tags/{reg}/planks.json', ids(['barnacled_planks']))
    merge_tag(DATA / 'tags/block/biome_blocks.json', ids(NAMES))
    # sol naturel des recifs, que les mers remodelent et sur lequel poussent coraux et mares
    write(DATA / 'tags/block/reef_ground.json', {'replace': False, 'values': ids([
        'riftstone', 'mossy_riftstone', 'abyss_stone', 'rift_dirt', 'golden_moss_block', 'reef_sand', 'shell_gravel', 'reef_sandstone'])})
    write(DATA / 'recipe/crafting/biome/reef_sandstone.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['XX', 'XX'],
        'key': {'X': {'item': f'{NS}:reef_sand'}}, 'result': {'id': f'{NS}:reef_sandstone', 'count': 1}})
    for lang in ('en_us', 'fr_fr'):
        path = ASSETS / f'lang/{lang}.json'
        data = json.loads(path.read_text(encoding='utf-8'))
        data.update({f'block.{NS}.{n}': en for n, en in NAMES.items()})
        path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + '\n', encoding='utf-8', newline='\n')
    print(len(NAMES), 'blocs de recif')


if __name__ == '__main__':
    main()
