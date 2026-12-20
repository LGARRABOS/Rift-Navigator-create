// Genere l'ile de crash de la Dechirure (jalon 6a) : node tools/make_island.js [--dump fichier.json]
//
// Ecrit src/main/resources/data/riftnavigator/structure/crash_island/tile_<i>_<j>.nbt : l'ile est decoupee en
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
// - colonie de naufrages sur un plateau d environ 120 x 100, a 288 blocs du centre de l aire (VILLAGE) : batie avec
//   des epaves de dirigeables. Grand hall dans une coque (refuge, lits), cinq maisons-coques sur pilotis reliees par
//   des passerelles, phare fait d'un mat sur une butte, hangar vonte (socle du condensateur de faille), serre, champs,
//   chantier naval avec grue, quai d'amarrage tendu au-dessus du vide ;
// - dessous en cone avec stalactites, pierre de faille, minerais de The Rift (cristal de braise, fer, cuivre, zinc, or, redstone, lapis, faille riche).
// Reperes : blocs de structure en mode DATA (metadata riftnavigator:...), lus par le jeu lors du placement.
'use strict';
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const OUT = path.join(__dirname, '..', 'src', 'main', 'resources', 'data', 'riftnavigator', 'structure', 'crash_island');
const TILE = 64;
// Ile agrandie le 20 decembre 2026 (demande de Luc) : cotes doubles (surface x 4), village deux fois plus loin.
// L'aire (128 x 128) et la colonie gardent leur taille ; K multiplie les distances du relief autour de l'aire.
const K = 2;
const SX = 832, SY = 176, SZ = 768;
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
            if (name === 'riftnavigator:rift_grass_block' || name === 'riftnavigator:rift_dirt') props = {};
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
    'minecraft:grass_block': 'riftnavigator:rift_grass_block',
    'minecraft:dirt': 'riftnavigator:rift_dirt', 'minecraft:coarse_dirt': 'riftnavigator:rift_dirt',
    'minecraft:podzol': 'riftnavigator:rift_dirt', 'minecraft:rooted_dirt': 'riftnavigator:rift_dirt',
    'minecraft:stone': 'riftnavigator:abyss_stone', 'minecraft:andesite': 'riftnavigator:abyss_stone',
    'minecraft:tuff': 'riftnavigator:riftstone', 'minecraft:mossy_cobblestone': 'riftnavigator:riftstone',
    'minecraft:cobblestone': 'riftnavigator:small_riftstone_bricks',
    'minecraft:mossy_stone_bricks': 'riftnavigator:veined_riftstone_bricks',
    'minecraft:chiseled_stone_bricks': 'riftnavigator:chiseled_riftstone',
    'minecraft:water': 'riftnavigator:rift_water',
    'minecraft:spruce_planks': 'riftnavigator:rift_planks', 'minecraft:spruce_log': 'riftnavigator:rift_log',
    'minecraft:stripped_spruce_log': 'riftnavigator:rift_wood', 'minecraft:spruce_slab': 'riftnavigator:rift_slab',
    'minecraft:spruce_stairs': 'riftnavigator:rift_stairs', 'minecraft:spruce_fence': 'riftnavigator:rift_fence',
    'minecraft:dark_oak_planks': 'riftnavigator:dusk_planks', 'minecraft:dark_oak_log': 'riftnavigator:dusk_log',
    'minecraft:stripped_dark_oak_log': 'riftnavigator:dusk_wood', 'minecraft:dark_oak_slab': 'riftnavigator:dusk_slab',
    'minecraft:dark_oak_fence': 'riftnavigator:dusk_fence',
    'minecraft:oak_planks': 'riftnavigator:mist_planks', 'minecraft:oak_fence': 'riftnavigator:mist_fence',
    'minecraft:birch_planks': 'riftnavigator:crystal_planks',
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
    ['riftnavigator:ember_crystal_ore', 0.018], ['riftnavigator:rift_iron_ore', 0.012], ['riftnavigator:rift_copper_ore', 0.012],
    ['riftnavigator:rift_zinc_ore', 0.008], ['riftnavigator:rift_gold_ore', 0.003], ['riftnavigator:rift_redstone_ore', 0.004],
    ['riftnavigator:rift_lapis_ore', 0.002], ['riftnavigator:rich_rift_ore', 0.0015],
];
function stoneAt(x, y, z) {
    const n = fbm(x / 14 + y / 9, z / 14 - y / 11, 51);
    if (n > 0.62) return 'riftnavigator:riftstone';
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
        if (depthBelow === 0) name = rocky ? pick(['minecraft:stone', 'minecraft:andesite', 'minecraft:mossy_cobblestone', 'riftnavigator:riftstone']) : 'minecraft:grass_block';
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
    if (below && below !== 'riftnavigator:rift_water') W.put(x, y - 1, z, chance(0.3) ? 'minecraft:clay' : pick(['minecraft:sand', 'minecraft:gravel', 'minecraft:sand']));
}

// --- vegetation ---
const surfaceY = (x, z) => top[col(x, z)];
const isGrass = (x, z) => x >= 0 && z >= 0 && x < SX && z < SZ && top[col(x, z)] >= 0 && W.get(x, surfaceY(x, z), z) === 'riftnavigator:rift_grass_block';
const inArea = (x, z) => Math.abs(x - AREA.x) < AREA.half && Math.abs(z - AREA.z) < AREA.half;
const nearVillage = (x, z) => villageDist(x, z) < 80;

function tree(x, z, kind) {
    const y0 = surfaceY(x, z) + 1;
    const log = kind === 'petrified' ? 'riftnavigator:petrified_log' : `riftnavigator:${kind}_log`;
    const leaves = kind === 'petrified' ? 'riftnavigator:crystal_leaves' : `riftnavigator:${kind}_leaves`;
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
    else if (!inArea(x, z) && chance(0.004)) W.put(x, y, z, 'riftnavigator:riftstone_slab', { type: 'bottom', ...WL });
}

// --- village en ruine ---
const markers = [];
function marker(x, y, z, id) {
    markers.push({ id, x, y, z });
    W.put(x, y, z, 'minecraft:structure_block', { mode: 'data' }, compound([
        [STR, 'id', str('minecraft:structure_block')], [STR, 'mode', str('DATA')], [STR, 'metadata', str(id)],
        [STR, 'name', str('')], [STR, 'author', str('riftnavigator')],
    ]));
}
function chest(x, y, z, facing, loot) {
    W.put(x, y, z, 'minecraft:chest', { facing, type: 'single', waterlogged: false },
        compound([[STR, 'id', str('minecraft:chest')], [STR, 'LootTable', str('riftnavigator:chests/crash_island/' + loot)]]));
}
function barrel(x, y, z, loot) {
    W.put(x, y, z, 'minecraft:barrel', { facing: 'up', open: false },
        compound([[STR, 'id', str('minecraft:barrel')], [STR, 'LootTable', str('riftnavigator:chests/crash_island/' + loot)]]));
}
const DIRS = { north: [0, -1], south: [0, 1], west: [-1, 0], east: [1, 0] };
function bed(x, y, z, facing, color = 'red') {
    const [dx, dz] = DIRS[facing];
    W.put(x, y, z, `minecraft:${color}_bed`, { facing, part: 'foot', occupied: false });
    W.put(x + dx, y, z + dz, `minecraft:${color}_bed`, { facing, part: 'head', occupied: false });
}
// fondation : remplit sous le plancher jusqu'au sol, nettoie au-dessus
function foundation(x0, z0, x1, z1, floorY, mat = 'minecraft:cobblestone') {
    for (let x = x0; x <= x1; x++) for (let z = z0; z <= z1; z++) {
        const t = top[col(x, z)];
        for (let y = Math.min(t, floorY - 1) - 1; y < floorY; y++) if (y >= 0 && (y > t - 1 || !W.get(x, y, z))) W.put(x, y, z, chance(0.3) ? 'minecraft:mossy_cobblestone' : mat);
        for (let y = floorY; y < floorY + 14; y++) W.air(x, y, z);
    }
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
            W.put(px, y, pz, chance(0.85) ? 'minecraft:dirt_path' : 'minecraft:coarse_dirt');
            const above = W.get(px, y + 1, pz);
            if (above && (above.includes('grass') || FLOWERS.includes(above))) { W.air(px, y + 1, pz); W.air(px, y + 2, pz); }
        }
    }
}

const V = VILLAGE;
// sentier depuis le bord de l'aire, par le col, jusqu'a l'entree ouest de la colonie
{
    const pts = [[AREA.x + AREA.half - 2, AREA.z + 6], [AREA.x + 100, AREA.z + 14], [AREA.x + 152, AREA.z + 2],
        [AREA.x + 205, AREA.z - 10], [V.x - 12, V.z]];
    for (let i = 0; i + 1 < pts.length; i++) trail(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], 1);
}

// ===== Colonie de naufrages =====
// Des equipages echoues avant le joueur ont bati leur village avec les epaves de leurs dirigeables : coques
// posees sur pilotis devenues maisons, grand hall dans la plus grosse coque, passerelles, phare fait d'un mat,
// hangar a toit de toles, serre, chantier naval, quai d'amarrage tendu au-dessus du vide.
const gY = (x, z) => surfaceY(x, z);
const maxGround = (x0, z0, x1, z1) => { let m = -1; for (let x = x0; x <= x1; x++) for (let z = z0; z <= z1; z++) m = Math.max(m, gY(x, z)); return m; };
const minGround = (x0, z0, x1, z1) => { let m = 1e9; for (let x = x0; x <= x1; x++) for (let z = z0; z <= z1; z++) m = Math.min(m, gY(x, z)); return m; };
const log = (x, y, z, name = 'minecraft:dark_oak_log', axis = 'y') => W.put(x, y, z, name, { axis });
const fence = (x, y, z, name = 'minecraft:spruce_fence') => W.put(x, y, z, name, WL);
const slab = (x, y, z, name = 'minecraft:spruce_slab', type = 'bottom') => W.put(x, y, z, name, { type, ...WL });
const stairs = (x, y, z, facing, name = 'minecraft:spruce_stairs', half = 'bottom') => W.put(x, y, z, name, { facing, half, shape: 'straight', ...WL });
const lantern = (x, y, z, hanging = false) => W.put(x, y, z, 'riftnavigator:rift_lantern', { hanging, ...WL });
const OPP = { north: 'south', south: 'north', east: 'west', west: 'east' };
function post(x, z, fromY, name = 'minecraft:dark_oak_log') {       // poteau jusqu'au sol
    const g = gY(x, z);
    if (g < 0) return;
    for (let y = g + 1; y < fromY; y++) log(x, y, z, name);
}
/** Escalier qui descend de (x, fromY) dans la direction dir jusqu'au sol. */
function stairDown(x, z, dir, fromY) {
    const [dx, dz] = DIRS[dir];
    for (let k = 0; k < 24; k++) {
        const px = x + dx * k, pz = z + dz * k, y = fromY - 1 - k;
        if (gY(px, pz) < 0 || y <= gY(px, pz)) break;
        stairs(px, y, pz, OPP[dir]);
        for (let a = 1; a <= 3; a++) W.air(px, y + a, pz);
        post(px, pz, y, 'minecraft:spruce_fence');
    }
}

/**
 * Coque de dirigeable. axis 'x' ou 'z', proue vers +axe. baseY : bas de la quille. Renvoie le plancher (floorY),
 * le pont (deckY), et at(i, u) qui donne la colonne (x, z) pour l'abscisse i (0..L-1) et l'ecart lateral u.
 */
function hull(cx, cz, axis, L, Wd, H, baseY, o = {}) {
    const planks = o.planks || 'minecraft:spruce_planks';
    const rib = o.rib || 'minecraft:dark_oak_log';
    const dmg = o.damage ?? 0.12;
    const at = (i, u) => axis === 'x' ? [cx - Math.floor(L / 2) + i, cz + u] : [cx + u, cz - Math.floor(L / 2) + i];
    const halfW = (i) => { const s = 2 * (i + 0.5) / L - 1; const f = s < 0 ? 1 - (-s) ** 6 : 1 - s ** 2.2; return (Wd / 2) * Math.sqrt(Math.max(f, 0)); };
    const rise = (i) => { const s = 2 * (i + 0.5) / L - 1; return s > 0 ? 3.5 * s ** 3 : 1.5 * s ** 4; };
    const floorY = baseY + 2, deckY = baseY + H;
    const hwMax = Math.ceil(Wd / 2);
    for (let i = 0; i < L; i++) {
        const hw = halfW(i);
        if (hw < 0.6 || (o.breakAt && i >= o.breakAt[0] && i <= o.breakAt[1])) continue;
        for (let u = -hwMax; u <= hwMax; u++) {
            const au = Math.abs(u);
            if (au > hw) continue;
            const edge = au > hw - 1;
            const bottom = Math.min(deckY - 1, baseY + Math.round((H * 0.45) * (au / Math.max(hw, 1)) ** 2 + rise(i)));
            const [x, z] = at(i, u);
            for (let y = bottom; y <= deckY; y++) {
                const isRib = i % 4 === 2;
                if (edge || y === bottom) {
                    if (edge && y > floorY + 1 && y < deckY && chance(dmg * (y - floorY) / H)) { W.air(x, y, z); continue; }
                    let name = planks;
                    if (y === deckY && edge) name = 'riftnavigator:brass_hull_plating';
                    else if (u === 0 && y === bottom) name = 'riftnavigator:brass_hull_plating';
                    else if (isRib && edge) name = rib;
                    if (name === rib) log(x, y, z, rib); else W.put(x, y, z, name);
                } else if (y === floorY && y > bottom) W.put(x, y, z, o.floor || planks);
                else if (y === deckY) { if (!chance(o.deckHoles ?? 0.12)) W.put(x, y, z, planks); else W.air(x, y, z); }
                else if (y < floorY) W.put(x, y, z, 'minecraft:dirt');            // lest sous le plancher
                else W.air(x, y, z);
            }
            if (edge && !chance(0.3)) fence(x, deckY + 1, z);                     // bastingage
        }
    }
    // pilotis : sous la quille et sous les flancs
    if (o.stilts) for (let i = 1; i < L - 1; i += 3) for (const u of [0, -Math.floor(halfW(i)) + 1, Math.floor(halfW(i)) - 1]) {
        const [x, z] = at(i, u);
        let y = baseY; while (y < deckY && !W.get(x, y, z)) y++;
        post(x, z, y);
    }
    // mat brise et voile en lambeaux
    if (o.mast) {
        const mi = Math.floor(L * 0.42), [mx, mz] = at(mi, 0), mh = o.mast;
        for (let y = floorY + 1; y <= deckY + mh; y++) log(mx, y, mz, 'minecraft:spruce_log');
        const yard = deckY + Math.floor(mh * 0.7), span = Math.floor(Wd / 2) + 1;
        for (let u = -span; u <= span; u++) { if (u === 0) continue; const [x, z] = at(mi, u); log(x, yard, z, 'minecraft:spruce_log', axis === 'x' ? 'z' : 'x'); }
        for (let u = -span + 1; u <= span - 1; u++) for (let y = yard - 1; y > deckY + 1; y--) {
            if (u === 0) continue;
            const torn = chance(0.25 + (yard - y) * 0.08);
            if (torn) break;
            const [x, z] = at(mi + 1, u); W.put(x, y, z, chance(0.7) ? 'minecraft:white_wool' : 'minecraft:light_gray_wool');
        }
    }
    // cabine de poupe
    if (o.cabin) {
        const c0 = 1, c1 = Math.min(5, L - 2), cw = Math.floor(Wd / 2) - 1;
        for (let i = c0; i <= c1; i++) for (let u = -cw; u <= cw; u++) {
            const [x, z] = at(i, u), wall = i === c0 || i === c1 || Math.abs(u) === cw;
            for (let y = deckY + 1; y <= deckY + 3; y++) {
                if (!wall) { W.air(x, y, z); continue; }
                const win = y === deckY + 2 && (Math.abs(u) === cw ? i === Math.floor((c0 + c1) / 2) : u === 0);
                if (win) W.put(x, y, z, 'riftnavigator:rift_glass_pane', {}); else W.put(x, y, z, planks);
            }
            slab(x, deckY + 4, z, 'riftnavigator:brass_hull_plating_slab');
        }
        const [dx0, dz0] = at(c1, 0); W.air(dx0, deckY + 1, dz0); W.air(dx0, deckY + 2, dz0);
    }
    return { at, floorY, deckY, L, halfW };
}
/** Ouverture de porte dans le flanc u = cote (+1 ou -1) a l'abscisse i ; renvoie la case exterieure. */
function hullDoor(h, i, side) {
    const hw = Math.floor(h.halfW(i));
    const [x, z] = h.at(i, side * hw), [ox, oz] = h.at(i, side * (hw + 1));
    W.air(x, h.floorY + 1, z); W.air(x, h.floorY + 2, z); W.put(x, h.floorY, z, 'minecraft:spruce_planks');
    return [ox, oz];
}
/** Passerelle en L de a vers b, a la hauteur y : planches, garde-corps, poteaux. */
function walkway(ax, az, bx, bz, y) {
    const pts = [];
    const sx = Math.sign(bx - ax) || 1, sz = Math.sign(bz - az) || 1;
    for (let x = ax; x !== bx + sx; x += sx) pts.push([x, az, 'x']);
    for (let z = az + sz; z !== bz + sz; z += sz) pts.push([bx, z, 'z']);
    pts.forEach(([x, z, d], k) => {
        if (chance(0.04)) return;                                                // planche manquante
        W.put(x, y, z, 'minecraft:spruce_planks');
        for (let a = 1; a <= 3; a++) if (W.get(x, y + a, z) && !W.get(x, y + a, z).includes('lantern')) W.air(x, y + a, z);
        const side = d === 'x' ? [[0, -1], [0, 1]] : [[-1, 0], [1, 0]];
        for (const [ox, oz] of side) if (!W.get(x + ox, y, z + oz) && k > 0 && k < pts.length - 1 && !chance(0.15)) fence(x + ox, y + 1, z + oz);
        if (k % 5 === 2) { post(x, z, y); if (chance(0.5)) lantern(x, y - 1, z, true); }
    });
}

// --- place centrale : mosaique, monument de cristal, bancs, feux eteints ---
{
    for (let dx = -11; dx <= 11; dx++) for (let dz = -11; dz <= 11; dz++) {
        const r = Math.hypot(dx, dz) + (fbm(dx / 3, dz / 3, 101) - 0.5) * 2;
        if (r > 10.5) continue;
        const x = V.x + dx, z = V.z + dz, y = gY(x, z);
        W.put(x, y, z, r < 3 ? 'riftnavigator:polished_riftstone' : pick(['minecraft:gravel', 'minecraft:dirt_path', 'minecraft:coarse_dirt', 'minecraft:dirt_path', 'minecraft:cobblestone']));
        for (let a = 1; a <= 3; a++) W.air(x, y + a, z);
    }
    const y0 = gY(V.x, V.z) + 1;
    for (let dx = -1; dx <= 1; dx++) for (let dz = -1; dz <= 1; dz++) W.put(V.x + dx, y0, V.z + dz, 'riftnavigator:chiseled_riftstone');
    for (let y = y0 + 1; y <= y0 + 3; y++) W.put(V.x, y, V.z, 'riftnavigator:riftstone_pillar', { axis: 'y' });
    W.put(V.x, y0 + 4, V.z, 'riftnavigator:rift_crystal_block');
    for (const [dx, dz, f] of [[0, -6, 'south'], [0, 6, 'north'], [-6, 0, 'east'], [6, 0, 'west'], [4, -4, 'south'], [-4, 4, 'north']])
        if (!chance(0.25)) { stairs(V.x + dx, gY(V.x + dx, V.z + dz) + 1, V.z + dz, OPP[f]); }
    for (const [dx, dz] of [[-5, -3], [5, 3]]) W.put(V.x + dx, gY(V.x + dx, V.z + dz) + 1, V.z + dz, 'minecraft:campfire', { facing: 'north', lit: false, signal_fire: false, ...WL });
}

// --- grand hall : la plus grosse coque, posee au sol ; refuge, lits, point de reapparition ---
const HALL = { x: V.x - 6, z: V.z + 25 };
{
    const g = minGround(HALL.x - 17, HALL.z - 6, HALL.x + 17, HALL.z + 6);
    const h = hull(HALL.x, HALL.z, 'x', 35, 13, 10, g - 1, { mast: 14, cabin: true, damage: 0.08, deckHoles: 0.08, planks: 'minecraft:dark_oak_planks', rib: 'minecraft:stripped_spruce_log', floor: 'minecraft:spruce_planks' });
    const [ox, oz] = hullDoor(h, 17, -1);
    hullDoor(h, 16, -1);
    for (let k = 0; k < 2; k++) { const [x, z] = h.at(16 + k, -7); W.put(x, gY(x, z), z, 'minecraft:cobblestone'); }
    trail(V.x, V.z + 8, ox, oz - 1, 1);
    const fy = h.floorY + 1;
    // lits le long des flancs
    for (const i of [6, 9, 12, 22, 25]) { const [x, z] = h.at(i, 4); bed(x, fy, z, 'north', 'white'); }
    for (const i of [6, 9, 12]) { const [x, z] = h.at(i, -4); bed(x, fy, z, 'south', 'white'); }
    // longue table centrale
    for (let i = 19; i <= 27; i++) { const [x, z] = h.at(i, 0); fence(x, fy, z, 'minecraft:dark_oak_fence'); slab(x, fy + 1, z, 'minecraft:spruce_slab', 'bottom'); }
    for (let i = 19; i <= 27; i += 2) for (const u of [-1, 1]) { const [x, z] = h.at(i, u); stairs(x, fy, z, u < 0 ? 'south' : 'north', 'minecraft:spruce_stairs'); }
    { const [x, z] = h.at(29, 3); W.put(x, fy, z, 'minecraft:furnace', { facing: 'west', lit: false }); }
    { const [x, z] = h.at(29, 2); W.put(x, fy, z, 'minecraft:crafting_table'); }
    { const [x, z] = h.at(29, -3); chest(x, fy, z, 'west', 'refuge'); }
    { const [x, z] = h.at(29, -2); chest(x, fy, z, 'west', 'refuge'); }
    { const [x, z] = h.at(4, 0); W.put(x, fy, z, 'minecraft:barrel', { facing: 'up', open: false }); }
    for (const i of [8, 15, 23]) { const [x, z] = h.at(i, 0); W.put(x, h.deckY - 1, z, 'minecraft:chain', { axis: 'y', ...WL }); lantern(x, h.deckY - 2, z, true); }
    { const [x, z] = h.at(17, 1); marker(x, fy, z, 'riftnavigator:village_spawn'); }
}

// --- maisons-coques sur pilotis, reliees par des passerelles ---
const FY = V.y + 5;   // plancher des maisons hautes
const HOUSES = [
    { x: V.x - 30, z: V.z - 22, axis: 'z', L: 17, W: 7, door: [8, 1], planks: 'minecraft:spruce_planks' },
    { x: V.x + 24, z: V.z - 8, axis: 'z', L: 15, W: 7, door: [7, -1], planks: 'minecraft:oak_planks', mast: 8 },
    { x: V.x + 6, z: V.z - 26, axis: 'x', L: 14, W: 7, door: [7, 1], planks: 'minecraft:dark_oak_planks' },
    { x: V.x - 36, z: V.z + 12, axis: 'x', L: 15, W: 7, door: [7, -1], planks: 'minecraft:birch_planks', stair: 'north' },
    { x: V.x + 32, z: V.z + 24, axis: 'x', L: 17, W: 8, door: [8, -1], planks: 'minecraft:spruce_planks', stair: 'north', mast: 10, cabin: true },
    { x: V.x - 34, z: V.z - 42, axis: 'x', L: 15, W: 7, door: [7, 1], planks: 'minecraft:oak_planks' },
    { x: V.x + 54, z: V.z - 16, axis: 'z', L: 14, W: 7, door: [7, -1], planks: 'minecraft:dark_oak_planks', stair: 'west' },
    { x: V.x - 56, z: V.z + 26, axis: 'z', L: 15, W: 7, door: [7, 1], planks: 'minecraft:spruce_planks', stair: 'east', mast: 7 },
    { x: V.x + 40, z: V.z + 46, axis: 'x', L: 15, W: 7, door: [7, -1], planks: 'minecraft:birch_planks', stair: 'north' },
];
const doors = [];
for (const hs of HOUSES) {
    const h = hull(hs.x, hs.z, hs.axis, hs.L, hs.W, 7, FY - 2, { stilts: true, planks: hs.planks, mast: hs.mast, cabin: hs.cabin, damage: 0.18, deckHoles: 0.2 });
    const [ox, oz] = hullDoor(h, hs.door[0], hs.door[1]);
    doors.push([ox, oz]);
    W.put(ox, FY, oz, 'minecraft:spruce_planks');
    if (hs.stair) { const [sx, sz] = h.at(hs.door[0], hs.door[1] * (Math.floor(h.halfW(hs.door[0])) + 1)); stairDown(sx + (hs.axis === 'x' ? 1 : 0), sz + (hs.axis === 'z' ? 1 : 0), hs.stair, FY); }
    const fy = h.floorY + 1;
    { const [x, z] = h.at(3, 0); chest(x, fy, z, 'north', 'house'); }
    { const [x, z] = h.at(hs.L - 5, 1); bed(x, fy, z, hs.axis === 'x' ? 'east' : 'south', 'brown'); }
    { const [x, z] = h.at(5, -1); W.put(x, fy, z, pick(['minecraft:crafting_table', 'minecraft:barrel', 'minecraft:composter'])); }
    { const [x, z] = h.at(Math.floor(hs.L / 2), 0); lantern(x, h.deckY - 1, z, true); }
    for (let k = 0; k < 4; k++) { const [x, z] = h.at(2 + Math.floor(R() * (hs.L - 4)), Math.floor(R() * 3) - 1); if (!W.get(x, fy, z)) W.put(x, fy, z, pick(['minecraft:cobweb', 'minecraft:moss_carpet'])); }
}
// passerelles : maison 1 -> maison 3, maison 2 -> maison 3 ; escalier vers la place
walkway(doors[0][0], doors[0][1], doors[2][0], doors[2][1], FY);
walkway(doors[1][0], doors[1][1], doors[2][0], doors[2][1], FY);
stairDown(V.x - 8, doors[0][1] + 1, 'south', FY);
walkway(doors[5][0], doors[5][1], doors[0][0], doors[0][1], FY);   // maison 6 -> maison 1

// --- grande epave brisee en deux au nord, a moitie enfoncee ---
{
    const ex = V.x + 24, ez = V.z - 50, g = minGround(ex - 14, ez - 6, ex + 14, ez + 6);
    hull(ex, ez, 'x', 29, 11, 9, g - 4, { breakAt: [12, 15], damage: 0.4, deckHoles: 0.5, planks: 'minecraft:dark_oak_planks', mast: 6 });
    for (let k = 0; k < 40; k++) {                                              // debris entre les deux moities
        const x = ex - 4 + Math.floor(R() * 9), z = ez - 6 + Math.floor(R() * 13);
        if (gY(x, z) < 0) continue;
        W.put(x, gY(x, z) + 1, z, pick(['minecraft:dark_oak_planks', 'riftnavigator:brass_hull_plating', 'minecraft:dark_oak_slab', 'minecraft:coarse_dirt', 'minecraft:spruce_log']));
        if (W.get(x, gY(x, z) + 1, z) === 'riftnavigator:rift_log') log(x, gY(x, z) + 1, z, 'minecraft:spruce_log', 'x');
        if (W.get(x, gY(x, z) + 1, z) === 'riftnavigator:dusk_slab') slab(x, gY(x, z) + 1, z, 'minecraft:dark_oak_slab');
    }
    chest(ex + 9, g + 2, ez, 'south', 'warehouse_parts');
}

// --- etals du marche autour de la place : poteaux, toile de laine, caisses ---
for (const [mx, mz, color] of [[V.x - 15, V.z - 9, 'red'], [V.x + 13, V.z + 9, 'cyan'], [V.x - 14, V.z + 10, 'yellow'], [V.x + 12, V.z - 14, 'white']]) {
    const g = maxGround(mx - 2, mz - 1, mx + 2, mz + 1) + 1;
    for (const [dx, dz] of [[-2, -1], [2, -1], [-2, 1], [2, 1]]) { for (let y = g; y < g + 3; y++) fence(mx + dx, y, mz + dz, 'minecraft:spruce_fence'); post(mx + dx, mz + dz, g); }
    for (let dx = -2; dx <= 2; dx++) for (let dz = -1; dz <= 1; dz++) if (!chance(0.15)) W.put(mx + dx, g + 3, mz + dz, (dx + 2) % 2 === 0 ? `minecraft:${color}_wool` : 'minecraft:white_wool');
    W.put(mx - 1, g, mz, 'minecraft:barrel', { facing: 'up', open: false }); W.put(mx, g, mz, 'create:andesite_casing'); W.put(mx + 1, g, mz, pick(['minecraft:hay_block', 'minecraft:barrel', 'minecraft:composter']));
    if (W.get(mx + 1, g, mz) === 'minecraft:hay_block') W.put(mx + 1, g, mz, 'minecraft:hay_block', { axis: 'y' });
    if (W.get(mx + 1, g, mz) === 'minecraft:barrel') W.put(mx + 1, g, mz, 'minecraft:barrel', { facing: 'up', open: false });
    if (W.get(mx + 1, g, mz) === 'minecraft:composter') W.put(mx + 1, g, mz, 'minecraft:composter', { level: 0 });
}

// --- cimetiere des naufrages au sud-ouest : tombes, bougies eteintes, cloture ---
{
    const cx = V.x - 32, cz = V.z + 42, g = maxGround(cx - 7, cz - 5, cx + 7, cz + 5) + 1;
    foundation(cx - 7, cz - 5, cx + 7, cz + 5, g);
    for (let x = cx - 7; x <= cx + 7; x++) for (let z = cz - 5; z <= cz + 5; z++) {
        const border = Math.abs(x - cx) === 7 || Math.abs(z - cz) === 5;
        W.put(x, g - 1, z, border ? 'minecraft:grass_block' : pick(['minecraft:grass_block', 'minecraft:podzol', 'minecraft:coarse_dirt']), { snowy: false });
        if (W.get(x, g - 1, z) === 'minecraft:coarse_dirt') W.put(x, g - 1, z, 'minecraft:coarse_dirt');
        if (border && !(x === cx && z === cz - 5) && !chance(0.25)) fence(x, g, z, 'minecraft:dark_oak_fence');
    }
    for (let gx = cx - 5; gx <= cx + 5; gx += 2) for (const gz of [cz - 2, cz + 2]) {
        if (chance(0.15)) continue;
        W.put(gx, g, gz - 1, chance(0.5) ? 'minecraft:chiseled_stone_bricks' : 'minecraft:mossy_stone_bricks');
        if (chance(0.6)) W.put(gx, g + 1, gz - 1, 'minecraft:candle', { candles: 1 + Math.floor(R() * 3), lit: false, ...WL });
        W.put(gx, g - 1, gz, 'minecraft:coarse_dirt'); W.put(gx, g - 1, gz + 1, 'minecraft:coarse_dirt');
    }
    lantern(cx, g, cz, false);
    trail(V.x - 12, V.z + 10, cx, cz - 6, 0);
}

// --- debris eparpilles sur le plateau ---
for (let k = 0; k < 90; k++) {
    const a = R() * Math.PI * 2, r = 20 + R() * 45;
    const x = Math.round(V.x + Math.cos(a) * r * 1.1), z = Math.round(V.z + Math.sin(a) * r);
    if (!isGrass(x, z) || W.get(x, gY(x, z) + 1, z)) continue;
    const y = gY(x, z) + 1, what = Math.floor(R() * 6);
    if (what === 0) W.put(x, y, z, 'riftnavigator:brass_hull_plating_slab', { type: 'bottom', ...WL });
    else if (what === 1) W.put(x, y, z, 'minecraft:barrel', { facing: pick(['north', 'east', 'up']), open: false });
    else if (what === 2) { log(x, y, z, 'minecraft:spruce_log', 'x'); log(x + 1, y, z, 'minecraft:spruce_log', 'x'); }
    else if (what === 3) W.put(x, y, z, 'create:andesite_casing');
    else if (what === 4) W.put(x, y, z, 'minecraft:spruce_slab', { type: 'bottom', ...WL });
    else W.put(x, y, z, 'minecraft:mossy_cobblestone');
}

// --- phare : un grand mat sur un socle de pierre, sur la butte au nord-est ; visible depuis l'aire ---
{
    const lx = V.x + 40, lz = V.z - 34, g = maxGround(lx - 3, lz - 3, lx + 3, lz + 3), H = 26;
    for (let dx = -3; dx <= 3; dx++) for (let dz = -3; dz <= 3; dz++) {
        const x = lx + dx, z = lz + dz, edge = Math.abs(dx) === 3 || Math.abs(dz) === 3;
        for (let y = gY(x, z) - 2; y <= g + 7; y++) {
            if (y <= g) { W.put(x, y, z, 'riftnavigator:riftstone_bricks'); continue; }
            if (edge && !(y > g + 4 && chance(0.2))) W.put(x, y, z, Math.abs(dx) === 3 && Math.abs(dz) === 3 ? 'riftnavigator:riftstone_pillar' : 'riftnavigator:riftstone_bricks', Math.abs(dx) === 3 && Math.abs(dz) === 3 ? { axis: 'y' } : {});
            else if (!edge) W.air(x, y, z);
        }
        slab(x, g + 8, z, 'riftnavigator:riftstone_brick_slab');
    }
    W.air(lx, g + 1, lz + 3); W.air(lx, g + 2, lz + 3);                                         // porte au sud
    // tour du mat : 3 x 3, rondins aux coins, planches, echelle au centre
    for (let y = g + 1; y <= g + 8 + H; y++) for (let dx = -1; dx <= 1; dx++) for (let dz = -1; dz <= 1; dz++) {
        const x = lx + dx, z = lz + dz;
        if (dx === 0 && dz === 0) { W.put(x, y, z, 'minecraft:ladder', { facing: 'south', ...WL }); continue; }
        if (Math.abs(dx) === 1 && Math.abs(dz) === 1) log(x, y, z, 'minecraft:spruce_log');
        else if (dz === -1 || (y > g + 8 && !chance(0.15))) W.put(x, y, z, 'minecraft:spruce_planks');
        else W.air(x, y, z);
    }
    W.air(lx, g + 1, lz + 1); W.air(lx, g + 2, lz + 1);
    const top = g + 9 + H;
    for (let dx = -3; dx <= 3; dx++) for (let dz = -3; dz <= 3; dz++) {
        W.put(lx + dx, top, lz + dz, 'minecraft:spruce_planks');
        if (Math.abs(dx) === 3 || Math.abs(dz) === 3) fence(lx + dx, top + 1, lz + dz);
    }
    W.air(lx, top, lz); W.put(lx, top - 1, lz, 'minecraft:ladder', { facing: 'south', ...WL });
    // lanterne : cage de verre de faille autour d'un cristal
    for (let dx = -1; dx <= 1; dx++) for (let dz = -1; dz <= 1; dz++) for (let y = top + 1; y <= top + 3; y++) {
        const x = lx + dx, z = lz + dz;
        if (dx === 0 && dz === 0) continue;
        if (Math.abs(dx) === 1 && Math.abs(dz) === 1) W.put(x, y, z, 'riftnavigator:brass_crystal_pillar', { axis: 'y' });
        else W.put(x, y, z, 'riftnavigator:rift_glass_pane', {});
    }
    W.put(lx, top + 2, lz, 'riftnavigator:rift_crystal_block'); W.put(lx, top + 1, lz, 'riftnavigator:rift_crystal_block');
    W.put(lx, top + 3, lz, 'riftnavigator:rift_lamp', { lit: false });
    for (let dx = -2; dx <= 2; dx++) for (let dz = -2; dz <= 2; dz++) {
        const r = Math.max(Math.abs(dx), Math.abs(dz));
        if (r === 2) slab(lx + dx, top + 4, lz + dz, 'riftnavigator:brass_hull_plating_slab');
        else W.put(lx + dx, top + 4, lz + dz, 'riftnavigator:brass_hull_plating');
    }
    W.put(lx, top + 5, lz, 'riftnavigator:brass_hull_plating_slab', { type: 'bottom', ...WL });
    lantern(lx - 2, top + 3, lz - 2, true); lantern(lx + 2, top + 3, lz + 2, true);
    trail(V.x + 6, V.z - 6, lx, lz + 4, 0);
}

// --- hangar : murs de pierre de faille, toit vonte en toles de laiton ; socle du condensateur ---
{
    const cx = V.x - 2, z0 = V.z - 52, Wd = 23, Ln = 15, x0 = cx - 11, x1 = cx + 11, z1 = z0 + Ln - 1;
    const fy = maxGround(x0, z0, x1, z1) + 1;
    foundation(x0 - 1, z0 - 1, x1 + 1, z1 + 1, fy);
    for (let x = x0 - 1; x <= x1 + 1; x++) for (let z = z0 - 1; z <= z1 + 1; z++) W.put(x, fy - 1, z, 'riftnavigator:polished_riftstone');
    for (let z = z0; z <= z1; z++) for (let x = x0; x <= x1; x++) {
        const u = (x - cx) / (Wd / 2);
        const roof = fy + 4 + Math.round(6 * Math.sqrt(Math.max(0, 1 - u * u)));
        const side = x === x0 || x === x1, end = z === z0 || z === z1, ribRow = (z - z0) % 4 === 0;
        for (let y = fy; y < roof; y++) {
            if (side && y < fy + 4) W.put(x, y, z, ribRow ? 'riftnavigator:riftstone_pillar' : 'riftnavigator:riftstone_bricks', ribRow ? { axis: 'y' } : {});
            else if (end && z === z0 && !chance(0.1)) W.put(x, y, z, y < fy + 3 ? 'riftnavigator:riftstone_bricks' : 'minecraft:spruce_planks');
            else if (end && z === z1 && (Math.abs(x - cx) > 3 || y > fy + 4) && !chance(0.2)) W.put(x, y, z, y < fy + 3 ? 'riftnavigator:riftstone_bricks' : 'minecraft:spruce_planks');
            else W.air(x, y, z);
        }
        const hole = Math.hypot(x - (cx + 5), (z - (z0 + 6)) * 1.3) < 3.2 + R();
        if (!hole) W.put(x, roof, z, ribRow ? 'minecraft:stripped_spruce_log' : 'riftnavigator:brass_hull_plating', ribRow ? { axis: 'z' } : {});
        else if (chance(0.25)) W.put(x, fy, z, pick(['riftnavigator:brass_hull_plating', 'riftnavigator:brass_hull_plating_slab', 'minecraft:spruce_planks']));
    }
    for (let x = x0 + 2; x < x1; x += 4) W.put(x, fy + 2, z0, 'riftnavigator:rift_glass_pane', {});
    // socle du condensateur de faille en panne (6c)
    const kx = cx - 5, kz = z0 + 4;
    for (let dx = -1; dx <= 1; dx++) for (let dz = -1; dz <= 1; dz++) W.put(kx + dx, fy, kz + dz, 'riftnavigator:chiseled_riftstone');
    for (const [dx, dz] of [[-2, -1], [-2, 0], [-2, 1], [2, -1], [2, 0], [2, 1]]) W.put(kx + dx, fy, kz + dz, 'riftnavigator:brass_grate');
    marker(kx, fy + 1, kz, 'riftnavigator:condenser');
    W.put(kx - 1, fy + 1, kz - 1, 'riftnavigator:brass_crystal_pillar', { axis: 'y' });
    W.put(kx + 1, fy + 1, kz - 1, 'riftnavigator:brass_crystal_pillar', { axis: 'y' });
    W.put(kx, fy + 1, kz - 1, 'create:brass_casing');
    for (let x = cx + 2; x <= x1 - 1; x++) { if (chance(0.2)) continue; W.put(x, fy, z0 + 1, chance(0.5) ? 'minecraft:barrel' : 'create:andesite_casing'); if (W.get(x, fy, z0 + 1) === 'minecraft:barrel') W.put(x, fy, z0 + 1, 'minecraft:barrel', { facing: 'up', open: false }); if (chance(0.5)) W.put(x, fy + 1, z0 + 1, 'create:andesite_casing'); }
    chest(x0 + 1, fy, z1 - 1, 'east', 'warehouse'); chest(x0 + 1, fy, z1 - 2, 'east', 'warehouse');
    barrel(x1 - 1, fy, z1 - 1, 'warehouse_parts'); barrel(x1 - 1, fy, z1 - 2, 'warehouse_parts');
    W.put(x1 - 2, fy, z1 - 1, 'minecraft:crafting_table');
    W.put(x0 + 1, fy, z0 + 9, 'create:andesite_casing'); W.put(x0 + 1, fy + 1, z0 + 9, 'create:andesite_casing'); W.put(x0 + 2, fy, z0 + 9, 'create:copper_casing');
    for (const [lx2, lz2] of [[cx - 5, z0 + 7], [cx + 4, z0 + 10]]) { W.put(lx2, fy + 8, lz2, 'minecraft:chain', { axis: 'y', ...WL }); lantern(lx2, fy + 7, lz2, true); }
    for (let i = 0; i < 12; i++) { const x = x0 + 1 + Math.floor(R() * (Wd - 2)), z = z0 + 1 + Math.floor(R() * (Ln - 2)); if (!W.get(x, fy, z)) W.put(x, fy, z, 'minecraft:cobweb'); }
    trail(V.x, V.z - 10, cx, z1 + 2, 1);
}

// --- serre : ossature de rondins, verre de faille ; cultures a l'abandon ---
{
    const x0 = V.x + 41, z0 = V.z, x1 = x0 + 10, z1 = z0 + 8;
    const fy = maxGround(x0, z0, x1, z1) + 1;
    foundation(x0, z0, x1, z1, fy);
    for (let x = x0; x <= x1; x++) for (let z = z0; z <= z1; z++) {
        const ex = x === x0 || x === x1, ez = z === z0 || z === z1;
        W.put(x, fy - 1, z, ex || ez ? 'minecraft:cobblestone' : (x === x0 + 5 ? 'minecraft:water' : '!minecraft:dirt'), x === x0 + 5 && !ex && !ez ? { level: 0 } : {});
        if (!ex && !ez && x !== x0 + 5 && chance(0.4)) W.put(x, fy, z, pick(['minecraft:short_grass', 'minecraft:fern', 'minecraft:short_grass']));
        for (let y = fy; y <= fy + 4; y++) {
            if (ex && ez) { log(x, y, z, 'minecraft:stripped_spruce_log'); continue; }
            if ((ex || ez) && !chance(0.22)) W.put(x, y, z, 'riftnavigator:rift_glass');
        }
        if (!chance(0.25)) W.put(x, fy + 5, z, (x - x0) % 3 === 0 ? 'minecraft:stripped_spruce_log' : 'riftnavigator:rift_glass', (x - x0) % 3 === 0 ? { axis: 'z' } : {});
    }
    W.air(x0, fy, z0 + 4); W.air(x0, fy + 1, z0 + 4);
    W.put(x1 - 1, fy, z1 - 1, 'minecraft:composter', { level: 0 });
    trail(V.x + 10, V.z, x0 - 1, z0 + 4, 0);
}

// --- champs au sud, irrigation, epouvantail ---
for (const [fx, fz] of [[V.x - 8, V.z + 42], [V.x + 8, V.z + 42]]) {
    const w = 13, d = 7, fy = maxGround(fx - 1, fz - 1, fx + w, fz + d) + 1;
    foundation(fx - 1, fz - 1, fx + w, fz + d, fy);
    for (let x = fx - 1; x <= fx + w; x++) for (let z = fz - 1; z <= fz + d; z++) {
        const border = x === fx - 1 || x === fx + w || z === fz - 1 || z === fz + d;
        const ditch = (x - fx) % 5 === 2 && !border;
        W.put(x, fy - 1, z, border ? 'minecraft:grass_block' : (ditch ? 'minecraft:water' : pick(['!minecraft:dirt', '!minecraft:coarse_dirt', '!minecraft:dirt', '!minecraft:rooted_dirt'])),
            border ? { snowy: false } : (ditch ? { level: 0 } : {}));
        if (border && !chance(0.35)) fence(x, fy, z, 'minecraft:oak_fence');
        else if (!border && !ditch && chance(0.35)) W.put(x, fy, z, 'minecraft:short_grass');
    }
    // epouvantail
    const sx = fx + 6, sz = fz + 3;
    fence(sx, fy, sz, 'minecraft:oak_fence'); W.put(sx, fy + 1, sz, 'minecraft:hay_block', { axis: 'y' });
    W.put(sx, fy + 2, sz, 'minecraft:carved_pumpkin', { facing: 'north' });
    W.put(fx + w + 1, fy, fz + 2, 'minecraft:hay_block', { axis: 'x' });
}
trail(V.x, V.z + 10, V.x, V.z + 40, 0);

// --- chantier naval a l'ouest : squelette de coque sur echafaudages, grue, etablis ---
{
    const cx = V.x - 50, cz = V.z - 4, L = 15, g = maxGround(cx - 9, cz - 6, cx + 9, cz + 6);
    foundation(cx - 9, cz - 6, cx + 9, cz + 6, g + 1);
    for (let x = cx - 9; x <= cx + 9; x++) for (let z = cz - 6; z <= cz + 6; z++) W.put(x, g, z, pick(['minecraft:coarse_dirt', 'minecraft:gravel', 'minecraft:dirt_path']));
    for (let i = 0; i < L; i++) {
        const x = cx - 7 + i;
        W.put(x, g + 1, cz, 'riftnavigator:brass_hull_plating');                // quille
        if (i % 3 !== 1) continue;
        const hw = 3.5 * Math.sqrt(Math.max(0, 1 - ((2 * (i + 0.5) / L - 1) ** 2)));
        for (let u = -Math.round(hw); u <= Math.round(hw); u++) {               // couple (membrure)
            const y = g + 2 + Math.round(2.5 * (u / Math.max(hw, 1)) ** 2);
            log(x, y, cz + u, 'minecraft:stripped_spruce_log', 'z');
            if (Math.abs(u) === Math.round(hw)) for (let k = 1; k <= 3; k++) log(x, y + k, cz + u, 'minecraft:stripped_spruce_log');
        }
    }
    for (let i = -8; i <= 8; i += 4) for (const u of [-5, 5]) for (let y = g + 1; y <= g + 4; y++) W.put(cx + i, y, cz + u, 'minecraft:scaffolding', { bottom: false, distance: 0, ...WL });
    // grue : mat, fleche, chaine, caisse suspendue
    const gx = cx + 8, gz = cz - 6;
    for (let y = g + 1; y <= g + 13; y++) log(gx, y, gz, 'minecraft:spruce_log');
    for (let k = 1; k <= 7; k++) log(gx - k, g + 13, gz, 'minecraft:spruce_log', 'x');
    for (let y = g + 8; y <= g + 12; y++) W.put(gx - 6, y, gz, 'minecraft:chain', { axis: 'y', ...WL });
    W.put(gx - 6, g + 7, gz, 'create:andesite_casing');
    W.put(cx - 8, g + 1, cz + 5, 'minecraft:anvil', { facing: 'east' });
    W.put(cx - 6, g + 1, cz + 5, 'minecraft:grindstone', { face: 'floor', facing: 'north' });
    W.put(cx - 4, g + 1, cz + 5, 'minecraft:crafting_table');
    barrel(cx - 2, g + 1, cz + 5, 'warehouse_parts');
    for (let k = 0; k < 4; k++) log(cx + 2 + k, g + 1, cz + 5, 'minecraft:stripped_dark_oak_log', 'z');
    for (let k = 0; k < 3; k++) log(cx + 2 + k, g + 2, cz + 5, 'minecraft:stripped_dark_oak_log', 'z');
    trail(V.x - 12, V.z, cx + 10, cz, 1);
}

// --- quai d'amarrage a l'est, tendu au-dessus du vide ---
{
    const z0 = V.z - 2, z1 = V.z + 2, y = V.y + 1;
    let x = V.x + 54;
    const end = V.x + 140;
    for (; x < end; x++) {
        const over = gY(x, V.z) < 0;
        if (over && x > V.x + 54 && chance(0.04 + Math.max(0, x - V.x - 115) * 0.04)) continue;   // bout du quai abime
        if (x > V.x + 130) break;
        for (let z = z0; z <= z1; z++) {
            if (z === z0 || z === z1) { if ((x - V.x) % 2 === 0 || !chance(0.1)) W.put(x, y, z, 'minecraft:spruce_slab', { type: 'top', ...WL }); }
            else W.put(x, y, z, 'minecraft:spruce_planks');
            for (let a = 1; a <= 4; a++) if (gY(x, z) < y + a) W.air(x, y + a, z);
        }
        if ((x - V.x) % 6 === 0) for (const z of [z0, z1]) {
            if (!over) post(x, z, y);
            else for (let k = 1; k <= 3 + Math.floor(R() * 4); k++) log(x, y - k, z);  // poutres qui pendent sous le quai
            log(x, y + 1, z, 'minecraft:dark_oak_log'); W.put(x, y + 2, z, 'minecraft:chain', { axis: 'y', ...WL });
            if ((x - V.x) % 12 === 0) { fence(x, y + 1, z, 'minecraft:spruce_fence'); lantern(x, y + 2, z); }
        }
    }
    chest(V.x + 60, y + 1, z1 - 1, 'west', 'house');
    trail(V.x + 10, V.z, V.x + 54, V.z, 1);
}

// repere du centre de l'aire (sur le sol : le vaisseau se pose dessus)
marker(AREA.x, surfaceY(AREA.x, AREA.z), AREA.z, 'riftnavigator:landing_center');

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
    const entries = local;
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
        [LIST, 'size', list(INT, [int(w), int(SY), int(d)])],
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
