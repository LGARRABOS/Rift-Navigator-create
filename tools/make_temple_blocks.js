// Blocs de l'interieur du temple : node tools/make_temple_blocks.js. Textures : blockbench/temple/textures (temple.py, lumiere d'en haut a gauche :
// aucune rotation au hasard). Ecrit textures, modeles, blockstates, butin, taille de pierre, tags et noms.
'use strict';
const fs = require('fs'), path = require('path');
const ROOT = path.join(__dirname, '..'), RES = path.join(ROOT, 'src/main/resources'), A = path.join(RES, 'assets/therift'), D = path.join(RES, 'data');
const write = (f, o) => { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, JSON.stringify(o, null, 2) + '\n'); };
const b = (n) => 'therift:block/' + n, M = (n, o) => write(path.join(A, 'models/block', n + '.json'), o), B = (n, o) => write(path.join(A, 'blockstates', n + '.json'), o);
const I = (n, parent) => write(path.join(A, 'models/item', n + '.json'), { parent });
const SRC = path.join(ROOT, 'blockbench/temple/textures');
for (const f of fs.readdirSync(SRC)) if (f.endsWith('.png')) fs.copyFileSync(path.join(SRC, f), path.join(A, 'textures/block', f));

// poids des variantes, dans l'ordre des textures _0, _1...
const VARIANTS = { temple_bricks: [4, 4, 4, 1], cracked_temple_bricks: [1, 1], mossy_temple_bricks: [1, 1], temple_panel: [2, 1], temple_stone: [2, 1, 1],
    temple_tiles: [2, 1, 2, 1], temple_paving: [2, 1, 1], temple_ceiling: [1, 2], temple_brass_plate: [2, 1, 1], temple_glass: [1, 3], temple_pillar: [11, 1] };
const NAMES = { temple_bricks: 'Temple Bricks', cracked_temple_bricks: 'Cracked Temple Bricks', mossy_temple_bricks: 'Mossy Temple Bricks', temple_panel: 'Temple Panel',
    temple_stone: 'Temple Stone', temple_stone_slab: 'Temple Stone Slab', temple_stone_stairs: 'Temple Stone Stairs', temple_stone_wall: 'Temple Stone Wall',
    temple_pillar: 'Temple Pillar', temple_pillar_base: 'Temple Pillar Base', temple_pillar_capital: 'Temple Pillar Capital', temple_tiles: 'Temple Tiles',
    temple_paving: 'Temple Paving', temple_medallion: 'Temple Medallion', temple_ceiling: 'Temple Ceiling', temple_brass_trim: 'Temple Brass Trim',
    temple_brass_trim_slab: 'Temple Brass Trim Slab', temple_brass_trim_stairs: 'Temple Brass Trim Stairs', temple_brass_plate: 'Temple Brass Plate', temple_carved_brass: 'Carved Temple Brass',
    temple_lamp: 'Temple Lamp', temple_glass: 'Temple Glass' };
const column = (side, end) => ({ parent: 'minecraft:block/cube_column', textures: { side: b(side), end: b(end) } });
for (const [n, weights] of Object.entries(VARIANTS)) {
    weights.forEach((_, i) => M(`${n}_${i}`, n === 'temple_pillar' ? column(`${n}_${i}`, n + '_top')
        : { parent: 'minecraft:block/cube_all', ...(n === 'temple_glass' ? { render_type: 'minecraft:translucent' } : {}), textures: { all: b(`${n}_${i}`) } }));
    const all = (turn = {}) => weights.map((weight, i) => ({ model: b(`${n}_${i}`), ...turn, weight }));
    B(n, { variants: n === 'temple_pillar' ? { 'axis=y': all(), 'axis=z': all({ x: 90 }), 'axis=x': all({ x: 90, y: 90 }) } : { '': all() } });
    I(n, b(n + '_0'));
}
for (const n of ['temple_pillar_base', 'temple_pillar_capital']) M(n, column(n, 'temple_pillar_top'));
for (const n of ['temple_medallion', 'temple_carved_brass']) M(n, { parent: 'minecraft:block/cube_all', textures: { all: b(n) } });
M('temple_lamp', { parent: 'minecraft:block/block', textures: { all: b('temple_lamp'), particle: b('temple_lamp') }, elements: [{ from: [0, 0, 0], to: [16, 16, 16], neoforge_data: { block_light: 15 },
    faces: Object.fromEntries(['north', 'south', 'east', 'west', 'up', 'down'].map((f) => [f, { texture: '#all', cullface: f }])) }] });
for (const n of ['temple_pillar_base', 'temple_pillar_capital', 'temple_medallion', 'temple_carved_brass', 'temple_lamp']) { B(n, { variants: { '': { model: b(n) } } }); I(n, b(n)); }

// bande de laiton : la frise suit la ligne ; couchee, elle fait aussi le tour des quatre cotes. La texture _vertical evite de tourner l'eclairage.
const faces = (up, side) => ({ parent: 'minecraft:block/cube', textures: { particle: b(side), north: b(side), south: b(side), east: b(side), west: b(side), up: b(up), down: b(up) } });
for (const i of [0, 1]) { const h = 'temple_brass_trim_' + i, v = 'temple_brass_trim_vertical_' + i; M(h, faces(h, h)); M(h + '_z', faces(v, h)); M(v, faces('temple_brass_trim_top', v)); }
const trim = (m) => [0, 1].map((i) => ({ model: b(m(i)), weight: 2 - i }));
B('temple_brass_trim', { variants: { 'axis=x': trim((i) => 'temple_brass_trim_' + i), 'axis=y': trim((i) => 'temple_brass_trim_vertical_' + i), 'axis=z': trim((i) => `temple_brass_trim_${i}_z`) } });
I('temple_brass_trim', b('temple_brass_trim_0'));

// dalles, escaliers, muret
for (const [n, end] of [['temple_stone', 'temple_stone_0'], ['temple_brass_trim', 'temple_brass_trim_top']]) {
    const textures = { bottom: b(end), side: b(n + '_0'), top: b(end) };
    M(n + '_slab', { parent: 'minecraft:block/slab', textures }); M(n + '_slab_top', { parent: 'minecraft:block/slab_top', textures });
    B(n + '_slab', { variants: { 'type=bottom': { model: b(n + '_slab') }, 'type=top': { model: b(n + '_slab_top') }, 'type=double': { model: b(n + '_0') } } });
    for (const [s, p] of [['', 'stairs'], ['_inner', 'inner_stairs'], ['_outer', 'outer_stairs']]) M(n + '_stairs' + s, { parent: 'minecraft:block/' + p, textures });
    const v = {}, turn = { east: 0, south: 90, west: 180, north: 270 };
    for (const f in turn) for (const half of ['bottom', 'top']) for (const shape of ['straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right']) {
        const left = shape.endsWith('left'), right = shape.endsWith('right'), y = (turn[f] + (half === 'bottom' ? left ? 270 : 0 : right ? 90 : 0)) % 360, x = half === 'top' ? 180 : 0;
        v[`facing=${f},half=${half},shape=${shape}`] = { model: b(n + '_stairs' + (shape === 'straight' ? '' : '_' + shape.split('_')[0])), ...(x ? { x } : {}), ...(y ? { y } : {}), ...(x || y ? { uvlock: true } : {}) };
    }
    B(n + '_stairs', { variants: v }); I(n + '_slab', b(n + '_slab')); I(n + '_stairs', b(n + '_stairs'));
}
const wall = { wall: b('temple_stone_0') };
M('temple_stone_wall_post', { parent: 'minecraft:block/template_wall_post', textures: wall }); M('temple_stone_wall_side', { parent: 'minecraft:block/template_wall_side', textures: wall });
M('temple_stone_wall_side_tall', { parent: 'minecraft:block/template_wall_side_tall', textures: wall }); M('temple_stone_wall_inventory', { parent: 'minecraft:block/wall_inventory', textures: wall });
I('temple_stone_wall', b('temple_stone_wall_inventory'));
B('temple_stone_wall', { multipart: [{ when: { up: 'true' }, apply: { model: b('temple_stone_wall_post') } }, ...['north', 'east', 'south', 'west'].flatMap((f, i) => [['low', 'side'], ['tall', 'side_tall']].map(([h, m]) => (
    { when: { [f]: h }, apply: { model: b('temple_stone_wall_' + m), ...(i ? { y: 90 * i } : {}), uvlock: true } })))] });

for (const n in NAMES) write(path.join(D, 'therift/loot_table/blocks', n + '.json'), { type: 'minecraft:block', pools: [{ rolls: 1, entries: [{ type: 'minecraft:item', name: 'therift:' + n,
    ...(n.endsWith('_slab') ? { functions: [{ function: 'minecraft:set_count', count: 2, conditions: [{ condition: 'minecraft:block_state_property', block: 'therift:' + n, properties: { type: 'double' } }] }] } : {}) }],
    conditions: [{ condition: 'minecraft:survives_explosion' }] }] });
for (const [from, to, count] of [['temple_stone', 'temple_stone_slab', 2], ['temple_stone', 'temple_stone_stairs', 1], ['temple_stone', 'temple_stone_wall', 1],
    ['temple_brass_trim', 'temple_brass_trim_slab', 2], ['temple_brass_trim', 'temple_brass_trim_stairs', 1]])
    write(path.join(D, 'therift/recipe/stonecutting', to + '.json'), { type: 'minecraft:stonecutting', ingredient: { item: 'therift:' + from }, result: { id: 'therift:' + to, count } });
const tag = (f, v) => { const p = path.join(D, f + '.json'), o = fs.existsSync(p) ? JSON.parse(fs.readFileSync(p, 'utf8')) : { replace: false, values: [] }; for (const x of v) if (!o.values.includes(x)) o.values.push(x); write(p, o); };
const id = (r) => Object.keys(NAMES).filter((n) => r.test(n)).map((n) => 'therift:' + n);
tag('minecraft/tags/block/mineable/pickaxe', id(/./));
for (const k of ['block', 'item']) { tag(`minecraft/tags/${k}/slabs`, id(/_slab$/)); tag(`minecraft/tags/${k}/stairs`, id(/_stairs$/)); tag(`minecraft/tags/${k}/walls`, id(/_wall$/)); }
for (const f of ['fr_fr', 'en_us']) { const p = path.join(A, 'lang', f + '.json'), o = JSON.parse(fs.readFileSync(p, 'utf8')); for (const n in NAMES) o['block.therift.' + n] = NAMES[n]; fs.writeFileSync(p, JSON.stringify(o, null, 2) + '\n'); }
console.log(Object.keys(NAMES).length + ' blocs du temple ecrits');
