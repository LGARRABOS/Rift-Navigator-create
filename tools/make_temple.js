// Resources of the crash island's temple: node tools/make_temple.js
// Blocks (ember channel, brazier, heart pedestal, forge), ember heart item, watcher's egg, loot, recipes, tags, FR / EN texts.
// Textures drawn here; another thread can replace them by removing the matching call to tex().
'use strict';
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const RES = path.join(__dirname, '..', 'src', 'main', 'resources'), A = path.join(RES, 'assets', 'therift'), D = path.join(RES, 'data');
const write = (f, o) => { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, JSON.stringify(o, null, 2) + '\n'); };
// ---------- PNG
const T = []; for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; T[n] = c >>> 0; }
const crc = (b) => { let c = ~0; for (const v of b) c = T[(c ^ v) & 255] ^ (c >>> 8); return ~c >>> 0; };
function tex(name, w, h, fn) {
    const raw = Buffer.alloc((w * 4 + 1) * h);
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) { const c = fn(x, y) || [0, 0, 0, 0]; for (let i = 0; i < 4; i++) raw[y * (w * 4 + 1) + 1 + x * 4 + i] = Math.max(0, Math.min(255, Math.round(i === 3 && c[3] === undefined ? 255 : c[i]))); }
    const ck = (t, d) => { const o = Buffer.alloc(12 + d.length); o.writeUInt32BE(d.length); o.write(t, 4); d.copy(o, 8); o.writeUInt32BE(crc(o.subarray(4, 8 + d.length)), 8 + d.length); return o; };
    const ih = Buffer.alloc(13); ih.writeUInt32BE(w); ih.writeUInt32BE(h, 4); ih[8] = 8; ih[9] = 6;
    const f = path.join(A, 'textures', name + '.png'); fs.mkdirSync(path.dirname(f), { recursive: true });
    fs.writeFileSync(f, Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), ck('IHDR', ih), ck('IDAT', zlib.deflateSync(raw, { level: 9 })), ck('IEND', Buffer.alloc(0))]));
}
const hs = (x, y, s) => { let h = (x * 374761393 + y * 668265263 + s * 974711) | 0; h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
const mix = (a, b, t) => a.map((v, i) => v + (b[i] - v) * t), ramp = (R, t) => { t = Math.max(0, Math.min(.999, t)) * (R.length - 1); const i = t | 0; return mix(R[i], R[i + 1], t - i); };
const ARDOISE = [[38, 35, 48], [58, 54, 72], [80, 76, 96], [104, 100, 122]], LAITON = [[96, 58, 30], [150, 100, 48], [206, 154, 78], [248, 212, 130]];
const CENDRE = [[24, 20, 26], [40, 34, 40], [62, 54, 58], [92, 80, 82]], FEU = [[92, 22, 12], [190, 58, 16], [250, 128, 24], [255, 206, 84], [255, 246, 190]];
// pieces of ember: repeatable Voronoi cells
const cell = (x, y, s, n = 7) => { let a = 99, b = 99, id = 0; for (let i = 0; i < n; i++) { const px = hs(i, 1, s) * 16, py = hs(i, 2, s) * 16; let dx = Math.abs(x + .5 - px), dy = Math.abs(y + .5 - py); dx = Math.min(dx, 16 - dx); dy = Math.min(dy, 16 - dy); const d = Math.hypot(dx, dy); if (d < a) { b = a; a = d; id = i; } else if (d < b) b = d; } return [b - a, id]; };
const braise = (x, y, lit, t = 0) => { const [e, id] = cell(x, y, 5), g = hs(x, y, 9) * .18; if (!lit) return e < 1 ? CENDRE[0] : ramp(CENDRE, .3 + hs(id, 0, 3) * .35 + g + (e > 2.4 ? .12 : 0)); const p = .5 + .5 * Math.sin(t * Math.PI / 4 + id * 1.7); return e < 1.1 ? ramp(FEU, .72 + p * .2 + g) : ramp(FEU, .12 + p * .22 + g + (e < 2 ? .22 : 0)); };
const cadre = (x, y) => { const d = Math.min(x, y, 15 - x, 15 - y); if (d > 1) return null; const clou = (x < 2 || x > 13) && (y < 2 || y > 13); const l = (x === 0 || y === 0 ? .85 : x === 15 || y === 15 ? .15 : .5) + (hs(x, y, 4) - .5) * .2; return ramp(clou ? LAITON : ARDOISE, l); };
tex('block/ember_channel', 16, 16, (x, y) => cadre(x, y) || braise(x, y, 0));
const anim = (name, fn, n = 8, ft = 6) => { tex(name, 16, 16 * n, (x, y) => fn(x, y % 16, y >> 4)); write(path.join(A, 'textures', name + '.png.mcmeta'), { animation: { frametime: ft, interpolate: true } }); };
anim('block/ember_channel_lit', (x, y, t) => cadre(x, y) || braise(x, y, 1, t));
tex('block/ember_brazier', 16, 16, (x, y) => { const b = y % 8, l = .5 + (b === 0 ? .4 : b === 7 ? -.35 : 0) + (hs(x, y, 6) - .5) * .22 - Math.abs(x - 7) * .02; return ramp(LAITON, (x + (y >> 3) * 4) % 8 === 3 && b === 3 ? .95 : l); });
tex('block/ember_brazier_ash', 16, 16, (x, y) => braise(x, y, 0)); anim('block/ember_brazier_ember', (x, y, t) => braise(x, y, 1, t));
// cross-shaped flame
anim('block/ember_flame', (x, y, t) => { const cx = 7.5 + Math.sin((15 - y) * .5 + t * Math.PI / 4) * (15 - y) * .13, w = 5.6 * Math.pow(Math.max(0, (y + 1) / 16), .75) * (.86 + .2 * Math.sin(t * Math.PI / 2 + y * .8)), d = Math.abs(x - cx) / Math.max(.1, w); if (d > 1 || y < 1 + (t % 3)) return [0, 0, 0, 0]; return [...ramp(FEU, (1 - d) * .75 + y / 16 * .3), 255]; }, 8, 2);
tex('block/heart_plinth_side', 16, 16, (x, y) => { const m = y < 3 || y > 12, l = .45 + (y === 0 || y === 13 ? .4 : y === 2 || y === 15 ? -.3 : 0) + (hs(x, y, 7) - .5) * .2; if (m) return ramp(LAITON, l); const r = Math.abs(x - 7.5) + Math.abs(y - 7.5) * 1.1; return r > 3 && r < 4.6 ? ramp(LAITON, .7) : r <= 3 ? CENDRE[1] : ramp(ARDOISE, l - .05); });
tex('block/heart_plinth_top', 16, 16, (x, y) => { const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5)); return d > 6 ? ramp(LAITON, x + y < 15 ? .8 : .3) : d > 4 ? ramp(ARDOISE, .5 + (hs(x, y, 8) - .5) * .3) : ramp(CENDRE, .2 + hs(x, y, 2) * .3); });
const coeur = (x, y, t, s = 1) => { const [e] = cell(x, y, 11, 6), d = Math.hypot(x - 7.5, y - 7.5) / 11, p = .5 + .5 * Math.sin(t * Math.PI / 4); return e < 1 ? ramp(FEU, .95) : ramp(FEU, (.62 - d * .35 + p * .16 + (hs(x, y, 3) - .5) * .12) * s); };
anim('block/ember_heart', (x, y, t) => coeur(x, y, t));
tex('item/ember_heart', 16, 16, (x, y) => { const X = (x - 7.5) / 6.6, Y = (y - 7.8) / 6.9, k = Math.abs(X) + Math.abs(Y) * .92 + (Math.abs(X) * Math.abs(Y)) * .5; if (k > 1.04) return null; if (k > .86) return ramp(LAITON, X + Y < 0 ? .95 : .35); return coeur(x, y, 2, 1.12); });
// forge: hearth at the front, bricks and brass
const brique = (x, y) => { const r = y >> 2, j = (x + (r & 1) * 4) % 8; return y % 4 === 3 || j === 7 ? ARDOISE[0] : ramp(ARDOISE, .55 + (y % 4 === 0 ? .25 : 0) + (hs(x, y, 12) - .5) * .25 + (hs(r, (x + (r & 1) * 4) >> 3, 13) - .5) * .2); };
const face = (x, y, lit, t) => { if (y < 2 || y > 13) return ramp(LAITON, (y === 0 || y === 14 ? .9 : .4) + (hs(x, y, 14) - .5) * .15); const cx = Math.abs(x - 7.5), arc = y < 7 ? Math.hypot(cx, 7 - y) : cx; if (arc < 4.6 && y < 13) return y > 9 ? braise(x, y, lit, t) : lit ? ramp(FEU, .15 + (y - 2) * .07 + .1 * Math.sin(t * .8 + x)) : [18, 15, 20]; if (arc < 5.8) return ramp(LAITON, .62 + (x < 8 ? .2 : -.15)); return brique(x, y); };
tex('block/ember_forge_front', 16, 16, (x, y) => face(x, y, 0, 0)); anim('block/ember_forge_front_lit', (x, y, t) => face(x, y, 1, t));
tex('block/ember_forge_side', 16, 16, (x, y) => y < 2 || y > 13 ? ramp(LAITON, (y === 0 || y === 14 ? .9 : .4) + (hs(x, y, 14) - .5) * .15) : brique(x, y));
const dessus = (x, y, lit, t) => { const d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5)); return d > 6 ? ramp(LAITON, x + y < 15 ? .85 : .35) : d > 5 ? ARDOISE[0] : (x % 3 === 1 ? ramp(ARDOISE, .75) : braise(x, y, lit, t)); };
tex('block/ember_forge_top', 16, 16, (x, y) => dessus(x, y, 0, 0)); anim('block/ember_forge_top_lit', (x, y, t) => dessus(x, y, 1, t));

// ---------- models
const M = (n, o) => write(path.join(A, 'models/block', n + '.json'), o), I = (n, o) => write(path.join(A, 'models/item', n + '.json'), o), B = (n, v) => write(path.join(A, 'blockstates', n + '.json'), v);
const b = (n) => 'therift:block/' + n, glow = { block_light: 15, sky_light: 15 };
M('ember_channel', { parent: 'minecraft:block/cube_all', textures: { all: b('ember_channel') } });
M('ember_channel_lit', { parent: 'minecraft:block/block', textures: { all: b('ember_channel_lit'), particle: b('ember_channel_lit') }, elements: [{ from: [0, 0, 0], to: [16, 16, 16], neoforge_data: glow, faces: Object.fromEntries(['north', 'south', 'east', 'west', 'up', 'down'].map((f) => [f, { texture: '#all', cullface: f }])) }] });
B('ember_channel', { variants: { 'lit=false': { model: b('ember_channel') }, 'lit=true': { model: b('ember_channel_lit') } } });
const cube = (f, t, tx, faces, x = {}) => ({ from: f, to: t, ...x, faces: Object.fromEntries((faces || ['north', 'south', 'east', 'west', 'up', 'down']).map((k) => [k, { texture: tx }])) });
const bol = (lit) => ({ parent: 'minecraft:block/block', render_type: 'minecraft:cutout', textures: { m: b('ember_brazier'), c: b(lit ? 'ember_brazier_ember' : 'ember_brazier_ash'), f: b('ember_flame'), particle: b('ember_brazier') }, elements: [
    cube([5, 0, 5], [11, 2, 11], '#m'), cube([3, 2, 3], [13, 4, 13], '#m'), cube([1, 4, 1], [15, 9, 3], '#m'), cube([1, 4, 13], [15, 9, 15], '#m'), cube([1, 4, 3], [3, 9, 13], '#m'), cube([13, 4, 3], [15, 9, 13], '#m'),
    cube([3, 4, 3], [13, 7.5, 13], '#c', ['up'], lit ? { neoforge_data: glow } : {}),
    ...(lit ? [45, -45].map((a) => ({ from: [0.8, 6, 8], to: [15.2, 22, 8], shade: false, neoforge_data: glow, rotation: { origin: [8, 8, 8], axis: 'y', angle: a, rescale: true }, faces: { north: { uv: [0, 0, 16, 16], texture: '#f' }, south: { uv: [0, 0, 16, 16], texture: '#f' } } })) : [])] });
M('ember_brazier', bol(0)); M('ember_brazier_lit', bol(1)); B('ember_brazier', { variants: { 'lit=false': { model: b('ember_brazier') }, 'lit=true': { model: b('ember_brazier_lit') } } });
const pl = (h) => ({ parent: 'minecraft:block/block', textures: { s: b('heart_plinth_side'), t: b('heart_plinth_top'), h: b('ember_heart'), particle: b('heart_plinth_side') }, elements: [
    { from: [1, 0, 1], to: [15, 3, 15], faces: { north: { uv: [1, 13, 15, 16], texture: '#s' }, south: { uv: [1, 13, 15, 16], texture: '#s' }, east: { uv: [1, 13, 15, 16], texture: '#s' }, west: { uv: [1, 13, 15, 16], texture: '#s' }, up: { texture: '#t' }, down: { texture: '#t', cullface: 'down' } } },
    cube([3, 3, 3], [13, 11, 13], '#s', ['north', 'south', 'east', 'west']), { from: [1, 11, 1], to: [15, 14, 15], faces: { north: { uv: [1, 0, 15, 3], texture: '#s' }, south: { uv: [1, 0, 15, 3], texture: '#s' }, east: { uv: [1, 0, 15, 3], texture: '#s' }, west: { uv: [1, 0, 15, 3], texture: '#s' }, up: { texture: '#t' }, down: { texture: '#t' } } },
    ...(h ? [{ from: [3.5, 17, 3.5], to: [12.5, 26, 12.5], shade: false, neoforge_data: glow, rotation: { origin: [8, 21.5, 8], axis: 'z', angle: 45 }, faces: Object.fromEntries(['north', 'south', 'east', 'west', 'up', 'down'].map((f) => [f, { uv: [0, 0, 16, 16], texture: '#h' }])) }] : [])] });
M('heart_plinth', pl(0)); M('heart_plinth_heart', pl(1)); B('heart_plinth', { variants: { 'heart=false': { model: b('heart_plinth') }, 'heart=true': { model: b('heart_plinth_heart') } } });
const fo = (l) => ({ parent: 'minecraft:block/orientable', textures: { front: b('ember_forge_front' + l), side: b('ember_forge_side'), top: b('ember_forge_top' + l) } });
M('ember_forge', fo('')); M('ember_forge_lit', fo('_lit'));
B('ember_forge', { variants: Object.fromEntries([['north', 0], ['east', 90], ['south', 180], ['west', 270]].flatMap(([f, y]) => [false, true].map((l) => [`facing=${f},lit=${l}`, { model: b('ember_forge' + (l ? '_lit' : '')), ...(y ? { y } : {}) }]))) });
// torch stand: stone base, brass ring, and the unlit torch approved by the team, standing in it (source: blockbench/temple/support/temple_torch_stand.bbmodel)
{ const S = path.join(__dirname, '..', 'blockbench/temple/support/models'); for (const n of ['temple_torch_stand', 'temple_torch_stand_torch']) M(n, JSON.parse(fs.readFileSync(path.join(S, n + '.json'), 'utf8')));
B('temple_torch_stand', { variants: { 'filled=false': { model: b('temple_torch_stand') }, 'filled=true': { model: b('temple_torch_stand_torch') } } }); I('temple_torch_stand', { parent: b('temple_torch_stand_torch') });
write(path.join(D, 'therift/loot_table/blocks/temple_torch_stand.json'), { type: 'minecraft:block', pools: [] }); }
for (const n of ['ember_channel', 'ember_brazier', 'heart_plinth', 'ember_forge']) {
    I(n, { parent: b(n) });
    write(path.join(D, 'therift/loot_table/blocks', n + '.json'), { type: 'minecraft:block', pools: n === 'heart_plinth' || n === 'ember_forge' ? [] : [{ rolls: 1, entries: [{ type: 'minecraft:item', name: 'therift:' + n }], conditions: [{ condition: 'minecraft:survives_explosion' }] }] });
}
I('ember_heart', { parent: 'minecraft:item/generated', textures: { layer0: 'therift:item/ember_heart' } });
// torch, blast and great fire of the summit: drawings made in Blockbench (blockbench/temple/*.bbmodel, exporter_feu.py), copied here
const BB = path.join(__dirname, '..', 'blockbench', 'temple'), copie = (de, vers, ok) => { fs.mkdirSync(path.join(A, vers), { recursive: true }); for (const f of fs.readdirSync(path.join(BB, de))) if (ok.test(f)) fs.copyFileSync(path.join(BB, de, f), path.join(A, vers, f)); };
copie('flambeau/models', 'models/item', /\.json$/); copie('flambeau/textures', 'textures/item', /\.png(\.mcmeta)?$/); copie('souffle', 'textures/particle', /\.png$/); copie('sommet', 'textures/effect', /^summit_ring\.png$/); copie('foyer', 'textures/effect', /\.png$/);
// what is left of the flame, out of 100, chooses the drawing
I('temple_torch', { ...JSON.parse(fs.readFileSync(path.join(BB, 'flambeau/models/temple_torch_out.json'), 'utf8')), overrides: [1, 25, 50, 75].map((v, i) => ({ predicate: { custom_model_data: v }, model: `therift:item/temple_torch_${i + 1}` })) });
const flammes = [...Array(8).keys()].map((i) => 'therift:temple_flame_' + i), braises = [...Array(4).keys()].map((i) => 'therift:temple_ember_' + i);
for (const [f, l] of [['temple_blaze', flammes], ['temple_flame', flammes], ['temple_ember', braises], ['temple_spark', braises]]) write(path.join(A, 'particles', f + '.json'), { textures: l });
I('stone_watcher_spawn_egg', { parent: 'minecraft:item/template_spawn_egg' });

// ---------- loot
const n = (a, c) => ({ function: 'minecraft:set_count', count: { type: 'minecraft:uniform', min: a, max: c } });
const it = (name, a, c, weight = 1) => ({ type: 'minecraft:item', name, weight, functions: [n(a, c)] });
const chest = (f, pools) => write(path.join(D, 'therift/loot_table/chests/crash_island', f + '.json'), { type: 'minecraft:chest', pools });
// each of the four wing chests holds what the ember forge asks for one glider and one grapple (EmberForgeMenu.WORKS): one kit per player, four players
const kit = [['therift:airship_canvas', 6, 8], ['minecraft:stick', 4, 6], ['minecraft:string', 4, 5], ['minecraft:iron_ingot', 6, 8], ['minecraft:copper_ingot', 3, 5]];
chest('temple', [...kit.map((k) => ({ rolls: 1, entries: [it(...k)] })), { rolls: { type: 'minecraft:uniform', min: 2, max: 3 }, entries: [it('minecraft:bread', 1, 3, 4), it('therift:rift_berries', 2, 5, 4), it('minecraft:gold_ingot', 1, 2, 2), it('therift:crystal_shard', 2, 4, 4), it('minecraft:arrow', 4, 9, 3)] }]);
chest('temple_secret', [{ rolls: 1, entries: [it('therift:rift_crystal', 2, 4)] }, { rolls: 1, entries: [it('therift:rift_alloy_ingot', 2, 4)] }, { rolls: { type: 'minecraft:uniform', min: 2, max: 4 }, entries: [it('minecraft:diamond', 1, 2, 2), it('minecraft:gold_ingot', 2, 5, 4), it('therift:raw_rift', 2, 4, 4), it('therift:ember_crystal', 3, 6, 4), it('minecraft:golden_apple', 1, 1, 1)] }]);
write(path.join(D, 'therift/loot_table/entities/stone_watcher.json'), { type: 'minecraft:entity', pools: [{ rolls: 1, entries: [it('minecraft:iron_ingot', 0, 2)] }] });
// the glider and the grapple now come only from the forge
for (const f of ['crafting/items/rift_glider', 'machine/workshop/rift_grapple']) fs.rmSync(path.join(D, 'therift/recipe', f + '.json'), { force: true });
const tag = (f, v) => { const p = path.join(D, f + '.json'), o = fs.existsSync(p) ? JSON.parse(fs.readFileSync(p, 'utf8')) : { replace: false, values: [] }; for (const x of v) if (!o.values.includes(x)) o.values.push(x); write(p, o); };
tag('minecraft/tags/block/mineable/pickaxe', ['ember_channel', 'ember_brazier', 'heart_plinth', 'ember_forge', 'temple_torch_stand'].map((x) => 'therift:' + x)); tag('therift/tags/block/left_click', ['therift:ember_forge']);
tag('create/tags/block/non_movable', ['therift:ember_forge', 'therift:heart_plinth', 'therift:temple_torch_stand']);

// ---------- texts; those of the plates without a comma nor î, û, â, œ (therift:title font)
const L = {
    'block.therift.ember_channel': ['Ember Channel', 'Ember Channel'], 'block.therift.ember_brazier': ['Ember Brazier', 'Ember Brazier'],
    'block.therift.heart_plinth': ['Heart Plinth', 'Heart Plinth'], 'block.therift.ember_forge': ['Ember Forge', 'Ember Forge'],
    'item.therift.ember_heart': ['Ember Heart', 'Ember Heart'], 'item.therift.ember_heart.hint': ['Rallume une forge éteinte', 'Relights a cold forge'],
    'block.therift.temple_torch_stand': ['Temple Torch Stand', 'Temple Torch Stand'],
    'item.therift.temple_torch': ['Temple Torch', 'Temple Torch'],
    'entity.therift.stone_watcher': ['Stone Watcher', 'Stone Watcher'], 'item.therift.stone_watcher_spawn_egg': ['Stone Watcher Spawn Egg', 'Stone Watcher Spawn Egg'],
    'jei.therift.info.rift_glider': ["Se fabrique à la forge de braise de l'atelier du village, une fois rallumée : 6 toiles de dirigeable, 4 bâtons, 2 ficelles. Se répare avec de la toile ou un cristal de faille.", 'Made at the ember forge in the village workshop, once it burns again: 6 airship canvas, 4 sticks, 2 string. Repaired with canvas or a rift crystal.'],
    'jei.therift.info.rift_grapple': ["Se fabrique à la forge de braise de l'atelier du village, une fois rallumée : 6 lingots de fer, 3 lingots de cuivre, 2 ficelles. Se répare avec du fer ou un cristal de faille.", 'Made at the ember forge in the village workshop, once it burns again: 6 iron ingots, 3 copper ingots, 2 string. Repaired with iron or a rift crystal.'],
    'message.therift.forge_cold': ['La forge est froide', 'The forge is cold'], 'message.therift.forge_lit': ['La forge est rallumée', 'The forge burns again'],
    'message.therift.temple_protected': ['Ces pierres ne cèdent pas', 'These stones do not yield'],
    'screen.therift.forge': ['Forge de braise', 'Ember Forge'], 'screen.therift.forge.make': ['Forger', 'Forge'],
    'item.therift.rift_grapple.hint_dungeon': ['Sans effet dans les donjons', 'Does not work in dungeons'],
};
for (const [i, f] of [[0, 'fr_fr'], [1, 'en_us']]) { const p = path.join(A, 'lang', f + '.json'), o = JSON.parse(fs.readFileSync(p, 'utf8')); for (const k in L) o[k] = L[k][i]; fs.writeFileSync(p, JSON.stringify(o, null, 2) + '\n'); }
console.log('ressources du temple ecrites');
