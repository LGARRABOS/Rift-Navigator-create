// Genere l'ile de crash de la Dechirure (jalon 6a) : node tools/make_island.js [--dump fichier.json]
//
// Ecrit src/main/resources/data/therift/structure/crash_island/tile_<i>_<j>.nbt : l'ile est decoupee en
// tuiles de 64 x 64 colonnes (TILE, identique a world/CrashIsland.java), toute la hauteur dans chaque tuile.
// L'air n'est pas enregistre : on pose l'ile dans le vide.
//
// C'est une BASE : Luc la retouche en jeu (/rift island place, puis /rift island export), et les tuiles exportees
// remplacent celles-ci. Ne pas relancer ce script apres une retouche, il ecraserait le travail fait en jeu.
//
// Disposition (x vers l'est, z vers le sud, coordonnees locales) :
// - aire d'ecrasement : 128 x 128 centree en AREA, cuvette d'herbe a peine creusee (2 blocs), sans arbre ;
// - collines tout autour (jusqu'a ~28 blocs), pic au nord-ouest, col bas a l'est vers le village ;
// - etang au nord du col, ruisseau vers le bord nord et cascade dans le vide ;
// - village abandonne sur un plateau, a 288 blocs du centre de l'aire (VILLAGE), decrit dans tools/village ;
// - dessous en cone avec stalactites, pierre de faille, minerais de The Rift (cristal de braise, fer, cuivre, zinc, or, redstone, lapis, faille riche).
// Reperes : blocs de structure en mode DATA (metadata therift:...), lus par le jeu lors du placement.
'use strict';
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const OUT = path.join(__dirname, '..', 'src', 'main', 'resources', 'data', 'therift', 'structure', 'crash_island');
const TILE = 64;
// Ile agrandie le 20 decembre 2026 (demande de Luc) : cotes doubles (surface x 4), village deux fois plus loin.
// L'aire (128 x 128) et la colonie gardent leur taille ; K multiplie les distances du relief autour de l'aire.
const K = 2;
const SX = 832, SY = 216, SZ = 768, SV = 176;   // SV : plafond du village et des cotes d'origine ; le temple monte plus haut
const BASE = 96;                       // niveau du fond de l'aire (y local)
const AREA = { x: 400, z: 384, half: 64 };
const VILLAGE = { x: AREA.x + 144 * K, z: AREA.z, y: BASE + 8 };
const POND = { x: AREA.x + 82 * K, z: AREA.z - 44 * K, r: 11 };
const SEED = 0x5eed1e;

// --- NBT minimal (big-endian, gzip) ---
const str = (v) => { const b = Buffer.from(v, 'utf8'); const h = Buffer.alloc(2); h.writeUInt16BE(b.length); return Buffer.concat([h, b]); };
const int = (v) => { const b = Buffer.alloc(4); b.writeInt32BE(v); return b; };
const tag = (t, name, payload) => Buffer.concat([Buffer.from([t]), str(name), payload]);
const compound = (items) => Buffer.concat([...items.map(([t, n, p]) => tag(t, n, p)), Buffer.from([0])]);
const list = (type, payloads) => Buffer.concat([Buffer.from([type]), int(payloads.length), ...payloads]);
const INT = 3, STR = 8, LIST = 9, COMP = 10;

// --- hasard et bruit ---
function rng(seed) {
    let a = seed >>> 0;
    return () => { a = (a + 0x6d2b79f5) >>> 0; let t = a; t = Math.imul(t ^ (t >>> 15), t | 1); t ^= t + Math.imul(t ^ (t >>> 7), t | 61); return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}
const R = rng(SEED);
const chance = (p) => R() < p;
const pick = (arr) => arr[Math.floor(R() * arr.length)];
function hash2(x, z, s) { let h = (x * 374761393 + z * 668265263 + s * 2147483647) | 0; h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; }
function valueNoise(x, z, s) {
    const xi = Math.floor(x), zi = Math.floor(z), fx = x - xi, fz = z - zi;
    const u = fx * fx * (3 - 2 * fx), v = fz * fz * (3 - 2 * fz);
    const a = hash2(xi, zi, s), b = hash2(xi + 1, zi, s), c = hash2(xi, zi + 1, s), d = hash2(xi + 1, zi + 1, s);
    return (a + (b - a) * u) + ((c + (d - c) * u) - (a + (b - a) * u)) * v;
}
function fbm(x, z, s, oct = 4) { let t = 0, amp = 1, f = 1, n = 0; for (let i = 0; i < oct; i++) { t += valueNoise(x * f, z * f, s + i * 17) * amp; n += amp; amp *= 0.5; f *= 2; } return t / n; }
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const smooth = (a, b, v) => { const t = clamp((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };

// --- monde de blocs ---
// Blocs dans un tableau plat (etat + 1, 0 = air) : une Map ne tient pas les ~20 millions de blocs de l'ile.
class World {
    constructor() { this.palette = []; this.index = new Map(); this.cells = new Uint16Array(SX * SY * SZ); this.nbt = new Map(); this.count = 0; }
    // parcourt les blocs non vides : fn(k, etat)
    each(fn) { const c = this.cells; for (let k = 0; k < c.length; k++) if (c[k]) fn(k, c[k] - 1); }
    setState(k, s) { this.cells[k] = s + 1; }
    key(x, y, z) { return (y * SZ + z) * SX + x; }
    state(name, props = {}) {
        const sorted = Object.keys(props).sort().map((k) => [k, String(props[k])]);
        const key = name + JSON.stringify(sorted);
        if (!this.index.has(key)) { this.index.set(key, this.palette.length); this.palette.push([name, sorted]); }
        return this.index.get(key);
    }
    put(x, y, z, name, props = {}, nbt = null) {
        if (name.startsWith('!')) name = name.slice(1);                    // '!' : bloc vanilla garde tel quel
        else if (RIFT_BLOCKS[name]) {
            name = RIFT_BLOCKS[name];
            if (name === 'therift:rift_grass_block' || name === 'therift:rift_dirt') props = {};
        }
        if (x < 0 || y < 0 || z < 0 || x >= SX || y >= SY || z >= SZ) return;
        const k = this.key(x, y, z);
        if (name === 'minecraft:air') { if (this.cells[k]) this.count--; this.cells[k] = 0; this.nbt.delete(k); return; }
        if (!this.cells[k]) this.count++;
        this.cells[k] = this.state(name, props) + 1;
        if (nbt) this.nbt.set(k, nbt); else this.nbt.delete(k);
    }
    get(x, y, z) {
        if (x < 0 || y < 0 || z < 0 || x >= SX || y >= SY || z >= SZ) return null;
        const s = this.cells[this.key(x, y, z)]; return s ? this.palette[s - 1][0] : null;
    }
    air(x, y, z) { this.put(x, y, z, 'minecraft:air'); }
}
// Blocs de la Dechirure : le village et le terrain sont decrits avec des noms vanilla (plus lisibles),
// remplaces ici par les blocs du mod. Prefixer un nom par '!' pour garder le bloc vanilla (terre des cultures).
const RIFT_BLOCKS = {
    'minecraft:grass_block': 'therift:rift_grass_block',
    'minecraft:dirt': 'therift:rift_dirt', 'minecraft:coarse_dirt': 'therift:rift_dirt',
    'minecraft:podzol': 'therift:rift_dirt', 'minecraft:rooted_dirt': 'therift:rift_dirt',
    'minecraft:stone': 'therift:abyss_stone', 'minecraft:andesite': 'therift:abyss_stone',
    'minecraft:tuff': 'therift:riftstone', 'minecraft:mossy_cobblestone': 'therift:riftstone',
    'minecraft:cobblestone': 'therift:small_riftstone_bricks',
    'minecraft:mossy_stone_bricks': 'therift:veined_riftstone_bricks',
    'minecraft:chiseled_stone_bricks': 'therift:chiseled_riftstone',
    'minecraft:water': 'therift:rift_water',
    'minecraft:spruce_planks': 'therift:rift_planks', 'minecraft:spruce_log': 'therift:rift_log',
    'minecraft:stripped_spruce_log': 'therift:rift_wood', 'minecraft:spruce_slab': 'therift:rift_slab',
    'minecraft:spruce_stairs': 'therift:rift_stairs', 'minecraft:spruce_fence': 'therift:rift_fence',
    'minecraft:dark_oak_planks': 'therift:dusk_planks', 'minecraft:dark_oak_log': 'therift:dusk_log',
    'minecraft:stripped_dark_oak_log': 'therift:dusk_wood', 'minecraft:dark_oak_slab': 'therift:dusk_slab',
    'minecraft:dark_oak_fence': 'therift:dusk_fence',
    'minecraft:oak_planks': 'therift:mist_planks', 'minecraft:oak_fence': 'therift:mist_fence',
    'minecraft:birch_planks': 'therift:crystal_planks',
};
const W = new World();
const WL = { waterlogged: false };

// --- terrain ---
// Masque de l'ile : union de deux ellipses (aire et village) deformees par le bruit. f > 0 : dans l'ile.
function islandField(x, z) {
    const n = (fbm(x / 70, z / 70, 11) - 0.5) * 0.5 + (fbm(x / 24, z / 24, 13) - 0.5) * 0.12;
    const a = 1 - ((x - AREA.x) / (176 * K)) ** 2 - ((z - AREA.z) / (168 * K)) ** 2;
    const v = 1 - ((x - VILLAGE.x) / 104) ** 2 - ((z - VILLAGE.z) / 86) ** 2;
    const bridge = 1 - ((x - AREA.x - 76 * K) / (60 * K)) ** 2 - ((z - AREA.z) / (46 * K)) ** 2;
    return Math.max(a, v, bridge * 0.8) + n;
}
// Distance "carree arrondie" au centre de l'aire (super-ellipse) : < 64 dans l'aire.
const areaDist = (x, z) => ((Math.abs(x - AREA.x) ** 4 + Math.abs(z - AREA.z) ** 4) ** 0.25);
const villageDist = (x, z) => Math.hypot((x - VILLAGE.x) / 1.1, z - VILLAGE.z);

const top = new Int16Array(SX * SZ).fill(-1);      // y du bloc de surface, -1 hors de l'ile
const bottom = new Int16Array(SX * SZ).fill(-1);
const field = new Float32Array(SX * SZ);
const col = (x, z) => z * SX + x;

function surfaceHeight(x, z, f) {
    const d = areaDist(x, z);
    // cuvette de l'aire : 0 au centre, +2 au bord, bruit tres doux
    const bowl = 2 * (d / 64) ** 2 + (fbm(x / 18, z / 18, 3) - 0.5) * 1.2;
    // collines : grandissent hors de l'aire, plus basses vers l'est (col vers le village)
    const out = smooth(64, 90, d);
    let hills = (fbm(x / 48, z / 48, 5) * 0.6 + fbm(x / 20, z / 20, 6) * 0.25 + fbm(x / 9, z / 9, 7) * 0.15) * 46 - 9;
    const rx = (x - AREA.x) / K, rz = (z - AREA.z) / K;   // relief dessine pour l'ile d'origine, etire par K
    const bump = (cx, cz, sx, sz, hgt) => hgt * Math.exp(-(((rx - cx) / sx) ** 2 + ((rz - cz) / sz) ** 2));
    const peak = bump(-118, -110, 30, 26, 38)                                       // pic nord-ouest
        + bump(-130, 70, 26, 34, 24)                                                // pic ouest
        + bump(10, 128, 70, 16, 18)                                                 // crete au sud
        + bump(60, -130, 50, 18, 16)                                                // crete nord-est
        + bump(-20, -128, 30, 14, 12)                                               // colline nord
        + bump(-60, -40, 22, 22, 14) + bump(-70, 40, 18, 26, 12)                    // collines entre l'aire et les pics
        + bump(100, 60, 24, 16, 14) + bump(110, -70, 22, 18, 16)                    // collines de part et d'autre du couloir
        + bump(-150, -10, 20, 40, 18);                                              // crete ouest
    // le relief baisse dans le couloir vers le village (a l'est) ; col au milieu
    const east = smooth(26, 76, rx) * Math.exp(-((rz / 64) ** 2));
    const pass = Math.exp(-((rz / 22) ** 2)) * smooth(36, 66, rx);
    hills = Math.max(0, hills) * (1 - 0.75 * east) * (1 - 0.85 * pass) + peak;
    let h = BASE + 2 + bowl * (1 - out) + (hills + 1.5) * out;
    // plateau du village, fondu dans le relief
    const vp = 1 - smooth(64, 82, villageDist(x, z));
    h = h * (1 - vp) + (VILLAGE.y + (fbm(x / 10, z / 10, 9) - 0.5) * 0.8) * vp;
    h += 7 * Math.exp(-(((x - VILLAGE.x - 40) / 11) ** 2 + ((z - VILLAGE.z + 34) / 11) ** 2)) * vp;   // butte du phare
    // bord de l'ile : la surface s'arrondit vers le bas
    h -= (1 - smooth(0, 0.16, f)) * 7;
    return Math.round(h);
}

for (let x = 0; x < SX; x++) for (let z = 0; z < SZ; z++) {
    const f = islandField(x, z);
    field[col(x, z)] = f;
    if (f <= 0) continue;
    // l'aire doit etre entiere : jamais de trou dans le carre
    const t = surfaceHeight(x, z, f);
    let depth = 6 + 62 * clamp(f, 0, 1) ** 0.6 * (0.7 + fbm(x / 16, z / 16, 21) * 0.6);
    const spike = fbm(x / 5, z / 5, 23);
    if (spike > 0.66) depth += (spike - 0.66) * 110 * clamp(f * 3, 0, 1);  // stalactites
    top[col(x, z)] = t;
    bottom[col(x, z)] = Math.max(1, Math.round(t - depth));
}
// garde-fou : aucun trou dans l'aire
for (let x = AREA.x - AREA.half; x < AREA.x + AREA.half; x++) for (let z = AREA.z - AREA.half; z < AREA.z + AREA.half; z++)
    if (top[col(x, z)] < 0) throw new Error(`trou dans l'aire en ${x},${z}`);

// etang et ruisseau vers le nord : on creuse, l'eau est a WATER_Y
const WATER_Y = BASE + 3;
const water = new Set();
function carveWater(x, z, depth) {
    const c = col(x, z);
    if (top[c] < 0) return;
    if (top[c] < WATER_Y) { top[c] = WATER_Y; }                       // berge relevee si le sol est bas
    for (let y = WATER_Y - depth + 1; y <= WATER_Y; y++) water.add(W.key(x, y, z));
    top[c] = WATER_Y - depth;
}
for (let x = POND.x - POND.r - 4; x <= POND.x + POND.r + 4; x++) for (let z = POND.z - POND.r - 4; z <= POND.z + POND.r + 4; z++) {
    const r = Math.hypot(x - POND.x, (z - POND.z) * 1.2) + (fbm(x / 4, z / 4, 31) - 0.5) * 3;
    if (r < POND.r) carveWater(x, z, r < POND.r - 3 ? 3 : 2);
    else if (r < POND.r + 3 && top[col(x, z)] >= 0) top[col(x, z)] = Math.max(Math.min(top[col(x, z)], WATER_Y + 2), WATER_Y + 1);
}
// ruisseau : serpente vers le nord jusqu'au vide (cascade)
{
    let x = POND.x, z = POND.z - POND.r + 1;
    while (z > 0) {
        const xs = Math.round(x);
        if (top[col(xs, z)] < 0) break;
        for (let dx = -1; dx <= 1; dx++) {
            carveWater(xs + dx, z, 1);
            for (const bx of [xs - 2, xs + 2]) { const c = col(bx, z); if (top[c] >= 0) top[c] = Math.max(Math.min(top[c], WATER_Y + 3), WATER_Y + 1); }
        }
        z--; x += (fbm(z / 9, 3, 41) - 0.5) * 1.4;
    }
}

// --- remplissage des colonnes ---
const ORES = [
    // minerais de The Rift (content/CrystalContent) ; le cristal de braise (combustible) tient la place du charbon
    ['therift:ember_crystal_ore', 0.018], ['therift:rift_iron_ore', 0.012], ['therift:rift_copper_ore', 0.012],
    ['therift:rift_zinc_ore', 0.008], ['therift:rift_gold_ore', 0.003], ['therift:rift_redstone_ore', 0.004],
    ['therift:rift_lapis_ore', 0.002], ['therift:rich_rift_ore', 0.0015],
];
function stoneAt(x, y, z) {
    const n = fbm(x / 14 + y / 9, z / 14 - y / 11, 51);
    if (n > 0.62) return 'therift:riftstone';
    if (n < 0.33) return 'minecraft:andesite';
    if (n > 0.56) return 'minecraft:tuff';
    return 'minecraft:stone';
}
// filons : petits amas plutot que des blocs isoles
for (let x = 0; x < SX; x++) for (let z = 0; z < SZ; z++) {
    const c = col(x, z); if (top[c] < 0) continue;
    for (let y = bottom[c]; y <= top[c]; y++) {
        const depthBelow = top[c] - y;
        let name;
        const rocky = fbm(x / 9, z / 9, 61) > 0.64 && areaDist(x, z) > 70;     // affleurements hors de l'aire
        if (depthBelow === 0) name = rocky ? pick(['minecraft:stone', 'minecraft:andesite', 'minecraft:mossy_cobblestone', 'therift:riftstone']) : 'minecraft:grass_block';
        else if (depthBelow < 4 && !rocky) name = 'minecraft:dirt';
        else name = stoneAt(x, y, z);
        if (name === 'minecraft:grass_block') W.put(x, y, z, name, { snowy: false });
        else W.put(x, y, z, name);
    }
}
for (const [ore, p] of ORES) {
    const veins = Math.round(p * W.count / 6);
    for (let i = 0; i < veins; i++) {
        const x = Math.floor(R() * SX), z = Math.floor(R() * SZ), c = col(x, z);
        if (top[c] < 0) continue;
        const y = bottom[c] + Math.floor(R() * Math.max(1, top[c] - bottom[c] - 3));
        for (let k = 0; k < 6; k++) {
            const px = x + Math.floor(R() * 3) - 1, py = y + Math.floor(R() * 3) - 1, pz = z + Math.floor(R() * 3) - 1;
            const b = W.get(px, py, pz);
            if (b && (b.endsWith('stone') || b === 'minecraft:andesite' || b === 'minecraft:tuff') && b !== 'minecraft:mossy_cobblestone')
                W.put(px, py, pz, ore);
        }
    }
}
// eau : sable et argile au fond
for (const k of water) {
    const x = k % SX, z = Math.floor(k / SX) % SZ, y = Math.floor(k / (SX * SZ));
    W.put(x, y, z, 'minecraft:water', { level: 0 });
    const below = W.get(x, y - 1, z);
    if (below && below !== 'therift:rift_water') W.put(x, y - 1, z, chance(0.3) ? 'minecraft:clay' : pick(['minecraft:sand', 'minecraft:gravel', 'minecraft:sand']));
}

// --- vegetation ---
const surfaceY = (x, z) => top[col(x, z)];
const isGrass = (x, z) => x >= 0 && z >= 0 && x < SX && z < SZ && top[col(x, z)] >= 0 && W.get(x, surfaceY(x, z), z) === 'therift:rift_grass_block';
const inArea = (x, z) => Math.abs(x - AREA.x) < AREA.half && Math.abs(z - AREA.z) < AREA.half;
const nearVillage = (x, z) => villageDist(x, z) < 80;

function tree(x, z, kind) {
    const y0 = surfaceY(x, z) + 1;
    const log = kind === 'petrified' ? 'therift:petrified_log' : `therift:${kind}_log`;
    const leaves = kind === 'petrified' ? 'therift:crystal_leaves' : `therift:${kind}_leaves`;
    const lp = { distance: 1, persistent: true, waterlogged: false };
    if (kind === 'petrified' || kind === 'dusk') {     // silhouette conique
        const h = 7 + Math.floor(R() * 4);
        for (let y = 0; y < h; y++) W.put(x, y0 + y, z, log, { axis: 'y' });
        for (let y = 2; y <= h; y++) {
            const r = Math.max(0, Math.round((h - y) / 3) + (y % 2 === 0 ? 1 : 0)) ;
            for (let dx = -r; dx <= r; dx++) for (let dz = -r; dz <= r; dz++)
                if (Math.abs(dx) + Math.abs(dz) <= r + 0.5 && !(dx === 0 && dz === 0 && y < h) && !W.get(x + dx, y0 + y, z + dz)) W.put(x + dx, y0 + y, z + dz, leaves, lp);
        }
        W.put(x, y0 + h + 1, z, leaves, lp);
        return;
    }
    const h = 4 + Math.floor(R() * 3);
    for (let y = 0; y < h; y++) W.put(x, y0 + y, z, log, { axis: 'y' });
    for (let dy = -2; dy <= 1; dy++) {
        const r = dy <= -1 ? 2 : 1;
        for (let dx = -r; dx <= r; dx++) for (let dz = -r; dz <= r; dz++) {
            if (Math.abs(dx) === r && Math.abs(dz) === r && (dy === 1 || chance(0.5))) continue;
            const p = [x + dx, y0 + h + dy, z + dz];
            if (!W.get(...p)) W.put(...p, leaves, lp);
        }
    }
}
// arbres : collines et bords, jamais dans l'aire (ni a 4 blocs de son bord), ni dans le village
for (let x = 2; x < SX - 2; x++) for (let z = 2; z < SZ - 2; z++) {
    if (!isGrass(x, z)) continue;
    const d = areaDist(x, z);
    if (d < AREA.half + 6 || nearVillage(x, z) || field[col(x, z)] < 0.08) continue;
    const dens = fbm(x / 22, z / 22, 71);
    if (dens < 0.45 || !chance((dens - 0.45) * 0.12)) continue;
    let near = false;
    for (let dx = -3; dx <= 3 && !near; dx++) for (let dz = -3; dz <= 3; dz++) { const b = W.get(x + dx, surfaceY(x, z) + 2, z + dz); if (b && b.endsWith('_log')) { near = true; break; } }
    if (near) continue;
    const alt = surfaceY(x, z) - BASE;
    const n = fbm(x / 30, z / 30, 73);
    tree(x, z, alt > 18 ? 'petrified' : n > 0.6 ? 'mist' : n < 0.36 ? 'dusk' : 'rift');
}
// herbes et fleurs (y compris dans l'aire : clairiere naturelle)
const FLOWERS = [];
for (let x = 0; x < SX; x++) for (let z = 0; z < SZ; z++) {
    if (!isGrass(x, z)) continue;
    const y = surfaceY(x, z) + 1;
    if (W.get(x, y, z)) continue;
    const meadow = fbm(x / 15, z / 15, 81);
    if (inArea(x, z) && fbm(x / 7, z / 7, 83) > 0.7) { W.put(x, y - 1, z, pick(['minecraft:coarse_dirt', 'minecraft:podzol', 'minecraft:grass_block']), {}); if (W.get(x, y - 1, z) === 'minecraft:podzol') W.put(x, y - 1, z, 'minecraft:podzol', { snowy: false }); if (W.get(x, y - 1, z) === 'minecraft:grass_block') W.put(x, y - 1, z, 'minecraft:grass_block', { snowy: false }); continue; }
    // pas d'herbes ni de fleurs vanilla : elles exigent minecraft:dirt et sauteraient sur l'herbe de faille.
    // A la place, des plaques de terre nue et quelques eclats de riftstone.
    if (chance(0.04 * meadow)) W.put(x, y - 1, z, 'minecraft:dirt');
    else if (!inArea(x, z) && chance(0.004)) W.put(x, y, z, 'therift:riftstone_slab', { type: 'bottom', ...WL });
}

// --- village en ruine ---
const markers = [];
function marker(x, y, z, id) {
    markers.push({ id, x, y, z });
    W.put(x, y, z, 'minecraft:structure_block', { mode: 'data' }, compound([
        [STR, 'id', str('minecraft:structure_block')], [STR, 'mode', str('DATA')], [STR, 'metadata', str(id)],
        [STR, 'name', str('')], [STR, 'author', str('therift')],
    ]));
}
function fixSlabs() {
    // les dalles posees en gravats ont besoin de leurs proprietes
    W.each((k, s) => {
        const [name, props] = W.palette[s];
        if (name.endsWith('_slab') && props.length === 0) W.setState(k, W.state(name, { type: 'bottom', ...WL }));
    });
}

// sentier de terre battue entre deux points (sur la surface)
function trail(ax, az, bx, bz, width = 1) {
    const n = Math.ceil(Math.hypot(bx - ax, bz - az));
    for (let i = 0; i <= n; i++) {
        const x = Math.round(ax + (bx - ax) * i / n + (fbm(i / 8, az, 91) - 0.5) * 3), z = Math.round(az + (bz - az) * i / n);
        for (let dx = -width; dx <= width; dx++) for (let dz = -width; dz <= width; dz++) {
            if (Math.abs(dx) + Math.abs(dz) > width || chance(0.15)) continue;
            const px = x + dx, pz = z + dz;
            if (!isGrass(px, pz)) continue;
            const y = surfaceY(px, pz);
            W.put(px, y, pz, pick(['therift:cobbled_riftstone', 'therift:small_riftstone_bricks', 'therift:riftstone', 'therift:mossy_riftstone', 'minecraft:coarse_dirt', 'minecraft:coarse_dirt']));
            const above = W.get(px, y + 1, pz);
            if (above && (above.includes('grass') || FLOWERS.includes(above))) { W.air(px, y + 1, pz); W.air(px, y + 2, pz); }
        }
    }
}

let forge;                                                             // forge de l'atelier, reliee au temple
// ===== Village abandonne, sous la carcasse d'un dirigeable geant (tools/village) =====
// Le chemin part du bord de l'aire et entre dans le village par la tranchee qu'a labouree le nez du dirigeable.
{
    const V = VILLAGE, pts = [[AREA.x + AREA.half - 2, AREA.z + 6], [AREA.x + 100, AREA.z + 14], [AREA.x + 152, AREA.z + 2],
        [AREA.x + 205, AREA.z - 10], [V.x - 60, V.z]];
    for (let i = 0; i + 1 < pts.length; i++) trail(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], 1);
    const { Grid } = require('./village/grid.js');
    const X0 = V.x - 108, Z0 = V.z - 94, Y0 = V.y - 74, g = new Grid(252, SV - Y0, 190);   // memes reperes que kit.js
    const each = (fn) => { for (let y = 0; y < g.h; y++) for (let z = 0; z < g.d; z++) for (let x = 0; x < g.w; x++) fn(x, y, z); };
    each((x, y, z) => {
        const c = W.cells[W.key(x + X0, y + Y0, z + Z0)];
        if (c) { const [n, p] = W.palette[c - 1]; g.set(x, y, z, n, Object.fromEntries(p)); }
    });
    const loot = (id, table) => compound([[STR, 'id', str('minecraft:' + id)], [STR, 'LootTable', str('therift:chests/crash_island/' + table)]]);
    const k = require('./village/village.js')(g, {
        chest: (t) => loot('chest', t), barrel: (t) => loot('barrel', t),
        marker: (id) => compound([[STR, 'id', str('minecraft:structure_block')], [STR, 'mode', str('DATA')], [STR, 'metadata', str(id)],
            [STR, 'name', str('')], [STR, 'author', str('therift')]]),
    });
    each((x, y, z) => {
        const n = g.name(x, y, z);
        if (n) W.put(x + X0, y + Y0, z + Z0, '!' + n, g.props(x, y, z), g.nbt.get(g.i(x, y, z)) || null);
        else W.air(x + X0, y + Y0, z + Z0);
    });
    for (const m of k.markers) markers.push({ id: m.id, x: m.x + X0, y: m.y + Y0, z: m.z + Z0 });
    const mv = ([x, y, z]) => [x + X0, y + Y0, z + Z0];
    forge = { p: mv(k.forge.p), haut: mv(k.forge.haut), cell: k.forge.cell.map(mv) };
    console.log('coffres :', k.chests.length);
}

// ===== Vallee du ruisseau (27 decembre 2026, demande de Luc) =====
// Le lit etait creuse a la verticale dans les collines : on ouvre une vallee en pente douce autour de l'eau, on epaissit
// le dessous la ou le lit perce l'ile et on replante. Fait apres coup, pour ne changer que les tuiles du ruisseau.
{
    const RAYON = 48, x0 = POND.x - 80, x1 = Math.min(SX - 2, POND.x + 90), z0 = 1, z1 = POND.z + 60, BANK = WATER_Y + 1;
    // le ruisseau commencait un bloc trop loin de l'etang : on les relie
    for (let z = POND.z - POND.r - 1; z < POND.z - 5; z++) for (let dx = -1; dx <= 1; dx++) {
        const x = POND.x + dx, c = col(x, z), k = W.key(x, WATER_Y, z); if (water.has(k)) continue;
        for (let y = WATER_Y + 1; y <= WATER_Y + 24; y++) W.air(x, y, z);
        W.put(x, WATER_Y, z, 'minecraft:water', { level: 0 }); W.put(x, WATER_Y - 1, z, 'therift:riftstone'); water.add(k); top[c] = WATER_Y - 1;
    }
    const wet = [], isWet = new Set();
    for (const k of water) { const c = col(k % SX, Math.floor(k / SX) % SZ); if (!isWet.has(c)) { isWet.add(c); wet.push(c); } }
    const old = top.slice(), h = new Float32Array(SX * SZ), dist = new Float32Array(SX * SZ).fill(1e3), libre = [];
    for (const c of wet) { const wx = c % SX, wz = Math.floor(c / SX);
        for (let x = Math.max(x0, wx - RAYON); x <= Math.min(x1, wx + RAYON); x++) for (let z = Math.max(z0, wz - RAYON); z <= Math.min(z1, wz + RAYON); z++)
            dist[col(x, z)] = Math.min(dist[col(x, z)], Math.hypot(x - wx, z - wz)); }
    for (let x = x0; x <= x1; x++) for (let z = z0; z <= z1; z++) {
        const c = col(x, z); h[c] = old[c];
        if (old[c] < 0 || isWet.has(c) || dist[c] > RAYON) continue;
        const d = dist[c] - 1.5 + (fbm(x / 9, z / 9, 95) - 0.5) * 5 * smooth(2, 6, dist[c]);
        // hauteur du relief autour, sans les murs du lit ; plus la colline est haute, plus la vallee est large
        const w = clamp(Math.abs(old[c] - BANK) * 1.9, 7, RAYON - 4);
        h[c] = dist[c] < 2.3 ? BANK : BANK + (old[c] - BANK) * smooth(0, w, d);
        if (dist[c] >= 2.3) libre.push(c);
    }
    for (let n = 0; n < 24; n++) for (const c of libre) {
        let t = 0, k = 0; for (const e of [c - 1, c + 1, c - SX, c + SX]) if (old[e] >= 0 && !isWet.has(e)) { t += h[e]; k++; }
        if (k && Math.abs(h[c] - old[c]) > 0.3) h[c] = h[c] * 0.5 + t / k * 0.5;
    }
    const mod = new Set();
    for (let x = x0; x <= x1; x++) for (let z = z0; z <= z1; z++) {
        const c = col(x, z); if (old[c] < 0 || dist[c] > RAYON) continue;
        const t = isWet.has(c) ? old[c] : Math.round(h[c]), a = old[c];
        // epaisseur sous le lit
        const need = t - 7 - Math.round(fbm(x / 6, z / 6, 96) * 9);
        if (bottom[c] > need && dist[c] < 14) { for (let y = Math.max(1, need); y < Math.min(bottom[c], t); y++) if (!W.get(x, y, z)) W.put(x, y, z, stoneAt(x, y, z)); bottom[c] = Math.max(1, need); }
        if (isWet.has(c)) { if (!W.get(x, t, z)) W.put(x, t, z, 'therift:riftstone'); continue; }
        if (t === a) continue;
        mod.add(c);
        const old1 = W.get(x, a, z), rocky = old1 && !/grass_block|rift_dirt/.test(old1);
        if (/_log$/.test(W.get(x, a + 1, z) || '')) for (let y = a + 1; /_log$/.test(W.get(x, y, z) || ''); y++) W.air(x, y, z);
        for (const y of [a + 2, a + 1]) if (/_slab$|_grass$|_flower$|mushroom$/.test(W.get(x, y, z) || '')) W.air(x, y, z);
        for (let y = t + 1; y <= a; y++) W.air(x, y, z);
        for (let y = Math.max(1, Math.min(a, t) - 3); y < t; y++) W.put(x, y, z, t - y < 4 && !rocky ? 'minecraft:dirt' : y > a || t - y < 4 ? 'therift:riftstone' : W.get(x, y, z) || 'therift:riftstone');
        const rive = dist[c] < 3.6 && fbm(x / 3, z / 3, 97) > 0.52;
        W.put(x, t, z, rive ? pick(['therift:rift_dirt', 'therift:mossy_riftstone', 'therift:rift_dirt']) : rocky ? pick(['minecraft:stone', 'minecraft:stone', 'therift:riftstone', 'therift:mossy_riftstone']) : 'therift:rift_grass_block', !rive && !rocky ? { snowy: false } : {});
        top[c] = t;
    }
    // feuilles restees sans tronc, puis quelques arbres sur les nouvelles pentes
    const tronc = new Set();
    for (let x = x0 - 6; x <= Math.min(SX - 1, x1 + 6); x++) for (let z = 0; z <= z1 + 6; z++) if (top[col(x, z)] >= 0 && /_log$/.test(W.get(x, top[col(x, z)] + 1, z) || '')) tronc.add(col(x, z));
    for (const c of mod) for (let dx = -4; dx <= 4; dx++) for (let dz = -4; dz <= 4; dz++) {
        const x = c % SX + dx, z = Math.floor(c / SX) + dz; if (x < 0 || z < 0 || x >= SX || z >= SZ) continue;
        let ok = false; for (let a = -4; a <= 4 && !ok; a++) for (let b = -4; b <= 4; b++) if (Math.abs(a) + Math.abs(b) < 6 && tronc.has(col(x + a, z + b))) { ok = true; break; }
        if (!ok) for (let y = BASE - 6; y < SY; y++) if (/_leaves$/.test(W.get(x, y, z) || '')) W.air(x, y, z);
    }
    for (const c of mod) {
        const x = c % SX, z = Math.floor(c / SX); if (dist[c] < 5 || !isGrass(x, z) || W.get(x, top[c] + 1, z)) continue;
        const dens = fbm(x / 22, z / 22, 71); if (dens < 0.42 || !chance((dens - 0.42) * 0.12)) continue;
        let near = false; for (let a = -4; a <= 4 && !near; a++) for (let b = -4; b <= 4; b++) if (tronc.has(col(x + a, z + b))) { near = true; break; }
        if (near) continue;
        const n = fbm(x / 30, z / 30, 73); tree(x, z, top[c] - BASE > 18 ? 'petrified' : n > 0.6 ? 'mist' : n < 0.36 ? 'dusk' : 'rift'); tronc.add(c);
    }
    // brins de feuillage restes seuls en l'air
    for (let pass = 0; pass < 2; pass++) for (let x = x0 - 8; x <= Math.min(SX - 2, x1 + 8); x++) for (let z = 1; z <= z1 + 8; z++) for (let y = BASE; y < SY - 1; y++) {
        if (!/_leaves$/.test(W.get(x, y, z) || '')) continue;
        const vu = new Set([W.key(x, y, z)]), file = [[x, y, z]];
        for (let i = 0; i < file.length && file.length < 24; i++) for (let a = -1; a <= 1; a++) for (let b = -1; b <= 1; b++) for (let d = -1; d <= 1; d++) {
            if (Math.abs(a) + Math.abs(b) + Math.abs(d) > 2) continue; const q = [file[i][0] + a, file[i][1] + b, file[i][2] + d];
            if (q[0] < 0 || q[2] < 0 || q[0] >= SX || q[2] >= SZ || q[1] >= SY || !W.get(...q) || vu.has(W.key(...q))) continue; vu.add(W.key(...q)); file.push(q);
        }
        if (file.length < 24) for (const q of file) W.air(...q);
    }
    console.log('vallee du ruisseau :', mod.size, 'colonnes');
}

// repere du centre de l'aire (sur le sol : le vaisseau se pose dessus)
marker(AREA.x, surfaceY(AREA.x, AREA.z), AREA.z, 'therift:landing_center');

// --- finitions : dalles, barrieres reliees ---
fixSlabs();
{
    const solid = (n) => n && !/(air|_slab|_stairs|fence|lantern|grass|flower|poppy|dandelion|cornflower|daisy|bluet|allium|cobweb|carpet|ladder|campfire|water|bed|trapdoor|leaves|pane|structure_block)/.test(n);
    const fenceLike = (n) => n && (n.endsWith('_fence') || n.endsWith('_pane'));
    W.each((k, s) => {
        const [name] = W.palette[s];
        if (!fenceLike(name)) return;
        const x = k % SX, z = Math.floor(k / SX) % SZ, y = Math.floor(k / (SX * SZ));
        const c = (dx, dz) => { const n = W.get(x + dx, y, z + dz); return !!(fenceLike(n) || solid(n)); };
        W.setState(k, W.state(name, { north: c(0, -1), south: c(0, 1), west: c(-1, 0), east: c(1, 0), ...WL }));
    });
}

// ===== Temple cache dans la montagne du nord-ouest (tools/temple, demande de Luc du 27 decembre 2026) =====
// Pose en dernier : il recouvre la montagne et trace la voie des braseros jusqu'au village. Ecrit aussi, pour le jeu,
// data/therift/temple : layout.json (salles, portes, feux...), interior.bits.gz (cases vides). Ensuite, tools/temple_update.js prepare la mise a jour des mondes deja generes.
{
    const loot = (id, table) => compound([[STR, 'id', str('minecraft:' + id)], [STR, 'LootTable', str('therift:chests/crash_island/' + table)]]);
    const { plan, m } = require('./temple/index.js')({ SX, SY, SZ, nom: (x, y, z) => W.get(x, y, z),
        props: (x, y, z) => { const c = W.cells[W.key(x, y, z)]; return c ? Object.fromEntries(W.palette[c - 1][1]) : null; },
        pose: (x, y, z, n, p = {}, nbt) => (n ? W.put(x, y, z, '!' + n, p, nbt) : W.air(x, y, z)) }, { chest: (t) => loot('chest', t) });
    const DIR = path.join(__dirname, '..', 'src', 'main', 'resources', 'data', 'therift', 'temple');
    fs.mkdirSync(DIR, { recursive: true });
    for (const [x, y, z] of forge.cell) { const k = W.key(x, y, z); m.touche[k >> 3] |= 1 << (k & 7); }
    let lo = [1e9, 1e9, 1e9], hi = [-1, -1, -1];
    const xyz = (k) => [k % SX, Math.floor(k / (SX * SZ)), Math.floor(k / SX) % SZ];
    for (const k of plan.D) xyz(k).forEach((v, i) => { lo[i] = Math.min(lo[i], v); hi[i] = Math.max(hi[i], v); });
    const w = hi[0] - lo[0] + 1, h = hi[1] - lo[1] + 1, d = hi[2] - lo[2] + 1, bits = Buffer.alloc((w * h * d + 7) >> 3);
    for (const k of plan.D) { const [x, y, z] = xyz(k), i = ((y - lo[1]) * d + z - lo[2]) * w + x - lo[0]; bits[i >> 3] |= 1 << (i & 7); }
    delete plan.D;
    plan.box = [...lo, ...hi]; plan.size = [SX, SY, SZ];
    plan.forge = forge.p; plan.cheminee = forge.haut;
    plan.forgeFeux = forge.cell.filter(([x, y, z]) => /ember_(channel|brazier)$/.test(W.get(x, y, z) || ''));
    const gz = (f, b) => { const o = zlib.gzipSync(b, { level: 9 }); fs.writeFileSync(path.join(DIR, f), o); return (o.length / 1024 | 0) + ' Ko'; };
    fs.writeFileSync(path.join(DIR, 'layout.json'), JSON.stringify(plan));
    console.log('temple : interieur', gz('interior.bits.gz', bits), ', boite', plan.box.join(' '));
}

// ===== Petite ville en ruine autour du dirigeable (29 decembre 2026, choix de Luc ; tools/village/quartiers.js) =====
// Tout a la fin, sur l'ile finie : seules les cases qu'elle change sont recopiees. Ecrit data/therift/village/quarters.json pour les invasions.
{
    const { Grid } = require('./village/grid.js'), O = [540, 60, 270], g = new Grid(292, 130, 220);
    for (let y = 0; y < g.h; y++) for (let z = 0; z < g.d; z++) for (let x = 0; x < g.w; x++) {
        const k = W.key(x + O[0], y + O[1], z + O[2]), c = W.cells[k]; if (!c) continue;
        const [n, p] = W.palette[c - 1]; g.set(x, y, z, n, Object.fromEntries(p), W.nbt.get(k));
    }
    const avant = g.c.slice(), { carte, maisons } = require('./village/quartiers.js')(g), mv = (p) => p.map((v, i) => v + O[i]); let n = 0;
    for (let y = 0; y < g.h; y++) for (let z = 0; z < g.d; z++) for (let x = 0; x < g.w; x++) {
        const i = g.i(x, y, z); if (g.c[i] === avant[i]) continue; n++;
        const b = g.name(x, y, z); if (b) W.put(x + O[0], y + O[1], z + O[2], '!' + b, g.props(x, y, z), g.nbt.get(i) || null); else W.air(x + O[0], y + O[1], z + O[2]);
    }
    // le site de coupe attend son service (du bois) : sans lui, il ne doit pas etre attaque
    const ATTENTE = [], quarters = carte.liste.filter((q) => !ATTENTE.includes(q.id)).map((q) => ({ id: q.id, service: q.service, box: [...mv(q.box.slice(0, 3)), ...mv(q.box.slice(3))], mask: q.mask, heart: mv(q.heart), useful: q.useful.map(mv), arrivals: q.arrivals.map(mv), gates: q.gates.map(mv), stronghold: { box: [...mv(q.stronghold.box.slice(0, 3)), ...mv(q.stronghold.box.slice(3))], graft: mv(q.stronghold.graft), door: mv(q.stronghold.door) } }));
    // former_gates : bornes des anciens traces, que le jeu retire des mondes deja explores
    const DIR = path.join(__dirname, '..', 'src', 'main', 'resources', 'data', 'therift', 'village');
    fs.mkdirSync(DIR, { recursive: true });
    fs.writeFileSync(path.join(DIR, 'quarters.json'), JSON.stringify({ proof: { pos: mv(carte.preuve.p), block: carte.preuve.b }, former_gates: require('./village/bornes_avant.json').filter((p) => !quarters.some((q) => q.gates.some((g) => g.join() === p.join()))), quarters }, null, 1).replace(/\[\s+(-?\d+(?:,\s+-?\d+)*)\s+\]/g, (m, l) => '[' + l.replace(/\s+/g, ' ') + ']') + '\n');
    console.log('ville :', maisons.length, 'maisons,', n, 'cases, bloc temoin', mv(carte.preuve.p).join(' '));
}

// ===== La ville et le dirigeable redessines (31 decembre 2026, choix de Luc ; tools/village/refonte.js) =====
// Par-dessus les anciens dessins, dont dependent encore les quartiers des invasions et le chemin du temple.
require('./village/refonte.js').ruine({
    at: (x, y, z) => W.get(x, y, z), air: (x, y, z) => W.air(x, y, z), put: (x, y, z, n, p) => W.put(x, y, z, '!' + n, p, null),
});

// ===== Retouches de Luc faites a la main dans la ville (atelier) : posees en tout dernier, elles ont le dernier mot =====
// Un fichier par envoi, tools/village/retouches/<date>.json, meme forme que tools/temple/retouches (positions du monde, tirees du releve.json).
require('./temple/retouches.js')({
    at: (x, y, z) => W.get(x, y, z), air: (x, y, z) => W.air(x, y, z),
    props: (x, y, z) => { const c = W.cells[W.key(x, y, z)]; return c ? Object.fromEntries(W.palette[c - 1][1]) : {}; },
    put: (x, y, z, n, p) => W.put(x, y, z, '!' + (n.includes(':') ? n : 'therift:' + n), p, null),
}, path.join(__dirname, 'village', 'retouches'));

// --- ecriture des tuiles ---
fs.mkdirSync(OUT, { recursive: true });
for (const f of fs.readdirSync(OUT)) if (/^tile_\d+_\d+\.nbt$/.test(f)) fs.unlinkSync(path.join(OUT, f));
let total = 0, bytes = 0;
const nx = Math.ceil(SX / TILE), nz = Math.ceil(SZ / TILE);
for (let i = 0; i < nx; i++) for (let j = 0; j < nz; j++) {
    // une tuile vide est quand meme ecrite : le jeu parcourt les tuiles jusqu'a la premiere absente
    const ox = i * TILE, oz = j * TILE;
    const used = new Map(); const pal = []; const local = [];
    for (let y = 0; y < SY; y++) for (let z = oz; z < Math.min(SZ, oz + TILE); z++) for (let x = ox; x < Math.min(SX, ox + TILE); x++) {
        const k = W.key(x, y, z), c = W.cells[k];
        if (!c) continue;
        const s = c - 1;
        if (!used.has(s)) { used.set(s, pal.length); pal.push(s); }
        local.push([x - ox, y, z - oz, used.get(s), W.nbt.get(k)]);
    }
    const entries = local; const hauteurs = [local.length ? local[local.length - 1][1] + 1 : 0];
    const palette = pal.map((s) => {
        const [block, props] = W.palette[s];
        const items = [[STR, 'Name', str(block)]];
        if (props.length) items.push([COMP, 'Properties', compound(props.map(([k, v]) => [STR, k, str(v)]))]);
        return compound(items);
    });
    const blocks = local.map(([x, y, z, s, nbt]) => {
        const items = [[LIST, 'pos', list(INT, [int(x), int(y), int(z)])], [INT, 'state', int(s)]];
        if (nbt) items.push([COMP, 'nbt', nbt]);
        return compound(items);
    });
    const w = Math.min(TILE, SX - ox), d = Math.min(TILE, SZ - oz);
    const root = compound([
        [INT, 'DataVersion', int(3955)],
        [LIST, 'size', list(INT, [int(w), int(Math.max(SV, ...hauteurs)), int(d)])],
        [LIST, 'palette', list(COMP, palette)],
        [LIST, 'blocks', list(COMP, blocks)],
        [LIST, 'entities', list(COMP, [])],
    ]);
    const gz = zlib.gzipSync(tag(COMP, '', root), { level: 9 });
    fs.writeFileSync(path.join(OUT, `tile_${i}_${j}.nbt`), gz);
    total += entries.length; bytes += gz.length;
}
console.log(`${nx * nz} tuiles, ${total} blocs, ${(bytes / 1024 / 1024).toFixed(2)} Mo`);
console.log('reperes :', markers.map((m) => `${m.id} ${m.x} ${m.y} ${m.z}`).join(' ; '));

// --- apercu (optionnel) : bloc de surface et dessous de chaque colonne ---
const di = process.argv.indexOf('--dump');
if (di > 0) {
    const cols = [];
    for (let z = 0; z < SZ; z++) for (let x = 0; x < SX; x++) {
        let y = SY - 1; while (y >= 0 && !W.get(x, y, z)) y--;
        if (y < 0) { cols.push(null); continue; }
        let b = 0; while (b < SY && !W.get(x, b, z)) b++;
        cols.push([y, W.get(x, y, z), b]);
    }
    fs.writeFileSync(process.argv[di + 1], JSON.stringify({ SX, SZ, SY, cols, markers }));
}
// --- apercu 3D d'une zone (optionnel) : --region x0 z0 x1 z1 fichier.bin (index de palette, uint16, ordre y,z,x) ---
const ri = process.argv.indexOf('--region');
if (ri > 0) {
    const [x0, z0, x1, z1] = process.argv.slice(ri + 1, ri + 5).map(Number), file = process.argv[ri + 5];
    const w = x1 - x0, d = z1 - z0, buf = new Uint16Array(w * d * SY).fill(0xffff);
    for (let y = 0; y < SY; y++) for (let z = z0; z < z1; z++) for (let x = x0; x < x1; x++) {
        const c = W.cells[W.key(x, y, z)]; if (c) buf[(y * d + (z - z0)) * w + (x - x0)] = c - 1;
    }
    fs.writeFileSync(file, Buffer.from(buf.buffer));
    fs.writeFileSync(file + '.json', JSON.stringify({ w, d, h: SY, palette: W.palette.map((p) => p[0]) }));
}
