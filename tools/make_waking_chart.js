// Ile de depart sur la carte des eveils : node tools/make_waking_chart.js (une minute au plus). A relancer quand le relief ou le village de l'ile change
// beaucoup ; un petit changement ne se voit pas, et la carte se corrige la ou le joueur passe.
// Ecrit aussi textures/gui/waking_map/island_day|night.png : la meme ile vue de pres, un pixel par bloc (demande de Luc : voir le village en zoomant).
// Ecrit data/therift/waking/crash_island.bin.gz : 104 x 96 cases de 8 blocs, deux octets (hauteur, nature) comme dans WakingChart ; la meme ile dans tous
// les mondes, donc relevee une fois pour toutes d'apres ses tuiles, sans attendre que le jeu les pose.
'use strict';
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const DATA = path.join(__dirname, '..', 'src', 'main', 'resources', 'data', 'therift'), TILES = path.join(DATA, 'structure', 'crash_island');
const TILE = 64, CELL = 8, WIDE = 832 / CELL, TALL = 768 / CELL, ORIGIN_Y = 16, HEIGHT = 256, CRASH_ISLAND = 1, WATER = 0x80;
/** Comme Heightmap.MOTION_BLOCKING_NO_LEAVES : ce qu'on traverse et le feuillage ne comptent pas. */
const THROUGH = /leaves|grass$|fern|sapling|flower|tulip|orchid|poppy|dandelion|mushroom$|torch|vine|ivy|roots$|lichen|sprouts|bulb|bush|wheat|carrots|potatoes|beetroots|berries|carpet|button|lever|sign|banner|rail$|wire|tripwire|string|cobweb|structure_block|structure_void|air$|light$|fire$|pressure_plate|seeds|stem$/;

function tile(file) {
    const b = zlib.gunzipSync(fs.readFileSync(file)); let o = 0;
    const text = () => { const n = b.readUInt16BE(o); o += 2 + n; return b.toString('utf8', o - n, o); };
    const value = (t) => {
        switch (t) {
            case 1: return b.readInt8(o++);
            case 2: o += 2; return 0;
            case 3: o += 4; return b.readInt32BE(o - 4);
            case 4: case 6: o += 8; return 0;
            case 5: o += 4; return 0;
            case 7: o += 4 + b.readInt32BE(o); return null;
            case 8: return text();
            case 9: { const u = b[o++], n = b.readInt32BE(o); o += 4; const l = new Array(n); for (let i = 0; i < n; i++) l[i] = value(u); return l; }
            case 10: { const c = {}; for (;;) { const u = b[o++]; if (!u) return c; const k = text(); c[k] = value(u); } }
            case 11: o += 4 + 4 * b.readInt32BE(o); return null;
            case 12: o += 4 + 8 * b.readInt32BE(o); return null;
            default: throw new Error('tag ' + t);
        }
    };
    const t = b[o++]; text(); return value(t);
}

// --- vue de pres : un pixel par bloc, d'apres le dessus de chaque colonne (rues, toits, dirigeable, arbres). Deux dessins, comme WakingChartArt.
const W = WIDE * CELL, H = TALL * CELL, VOID = /air$|structure_|light$|barrier$/;
/** Matieres : la premiere dont le nom convient ; base, ombre, lumiere, de jour puis de nuit. L'herbe reprend les tons de WakingChartArt. */
const MATTER = [
    ['water', /water$/, [0x8A78C8, 0x6E5CB0, 0xB9AEE6], [0x7A4CF0, 0x5A34C4, 0xC9A4FF]],
    ['flower', /flower$|berries$|berry_bush|glow_mushroom/, [0xE0B45A, 0xB98634, 0xF4D98C], [0xE8A848, 0xA86C34, 0xFFD98A]],
    ['crop', /wheat|roots$|farmland/, [0xD2B878, 0xA88C54, 0xEAD8A0], [0xB89A62, 0x7E6448, 0xE6CC90]],
    ['tree', /crystal_leaves/, [0xA9CBD4, 0x7DA2B4, 0xDDF0EE], [0x86B8D8, 0x4E7CAE, 0xD4F2FF]],
    ['tree', /rift_leaves/, [0x9A70C8, 0x714C9E, 0xC29CE4], [0x8A58D0, 0x5A349A, 0xC090FF]],
    ['tree', /dusk_leaves/, [0xC27CC0, 0x945496, 0xE4AADC], [0xB45AC8, 0x783690, 0xEE9CF4]],
    ['tree', /mist_leaves/, [0x5FA9AE, 0x40828C, 0x92D0CC], [0x3E9CB4, 0x246C8A, 0x86DCE4]],
    ['grass', /grass|moss_carpet|ivy|moss_block/, [0x6AA88F, 0x4A8878, 0x8EC2A2], [0x3A8A9E, 0x255F7A, 0x5CC2C8]],
    ['canvas', /worn_airship_canvas/, [0xC4AE98, 0x8E7568, 0xE2D2BA], [0xA592B8, 0x695884, 0xD2C4DC]],
    ['canvas', /canvas/, [0xDCCBB0, 0xA38C7A, 0xF6EBD4], [0xC4B4D4, 0x7E6C9C, 0xF0E6F6]],
    ['brass', /brass|ember/, [0xD9A24A, 0x9A6A34, 0xF6D488], [0xE0A040, 0x8E5A34, 0xFFDC86]],
    ['glass', /glass|crystal/, [0x9C8CD8, 0x7464B0, 0xCFC4F4], [0x8A6CF4, 0x5C40BC, 0xCDB8FF]],
    ['wood', /dusk_/, [0xA8604E, 0x743C3C, 0xCC8A68], [0xA0506A, 0x642C50, 0xD88890]],
    ['wood', /mist_|bone_/, [0xD0BFA4, 0x988672, 0xEADFC6], [0xB4A8C0, 0x74688C, 0xDDD4E4]],
    ['wood', /planks|log$|wood$|rift_stairs|rift_slab|rift_fence|trapdoor|barrel|chest|bookshelf|bed$|rail$/, [0x8C5A86, 0x603A60, 0xB484AA], [0x8A4E9C, 0x542C6A, 0xBC82CC]],
    ['slate', /slate/, [0x837A92, 0x5A5270, 0xACA4B6], [0x6A648E, 0x423C66, 0x9C96C2]],
    ['temple', /temple|white_banded/, [0xDCD2BC, 0xA49684, 0xF6F0DE], [0xBCB2CC, 0x786E94, 0xE8E2F2]],
    ['dirt', /dirt$|gravel/, [0x7C9590, 0x5C7478, 0x9AAEA2], [0x4C7296, 0x344E74, 0x70A0B8]],
    ['deep', /abyss/, [0x77647E, 0x54445E, 0x94829A], [0x54407E, 0x382858, 0x7660A4]],
    ['stone', /./, [0xA99CAE, 0x7E7088, 0xCCC0C8], [0x7E74A4, 0x544A7A, 0xB0A6D0]],
];
const matter = new Int8Array(W * H).fill(-1), high = new Int16Array(W * H).fill(-1);

function hash(x, z, salt) {
    let h = Math.imul(x, 0x2C1B3C6D) ^ Math.imul(z, 0x297A2D39) ^ Math.imul(salt, 0x1B873593);
    h = Math.imul(h ^ h >>> 15, 0x85EBCA6B);
    h = Math.imul(h ^ h >>> 13, 0xC2B2AE35);
    return ((h ^ h >>> 16) & 0xFFFF) / 65535;
}

const mix = (a, b, t) => [16, 8, 0].reduce((c, s) => c | Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s, 0);

function plan(night) {
    const out = Buffer.alloc(W * H * 4), put = (i, rgb, alpha = 255) => { out[i * 4] = rgb >> 16; out[i * 4 + 1] = rgb >> 8 & 255; out[i * 4 + 2] = rgb & 255; out[i * 4 + 3] = alpha; };
    const at = (x, z) => x < 0 || z < 0 || x >= W || z >= H ? -1 : high[z * W + x], line = night ? 0x120A2C : 0x42263E;
    for (let z = 0; z < H; z++) for (let x = 0; x < W; x++) {
        const i = z * W + x, y = high[i];
        if (y < 0) continue;
        const [kind, , day, dark] = MATTER[matter[i]], tones = night ? dark : day;
        const tree = kind === 'tree', built = !tree && !['grass', 'water', 'stone', 'deep', 'dirt', 'flower', 'crop'].includes(kind);
        const slope = at(x + 1, z + 1) - at(x - 1, z - 1), step = built ? 1 : 2;
        let c = kind === 'water' ? (hash(x >> 2, z, 7) > 0.86 ? tones[2] : tones[0]) : slope >= step ? tones[2] : slope <= -step ? tones[1] : tones[0];
        if (kind === 'grass' && slope === 0 && hash(x >> 1, z, 3) > 0.95) c = mix(c, tones[1], 0.4);
        // ombre portee, lumiere d'en haut a gauche
        for (let k = 1; k <= 14; k++) if (at(x - k, z - k) > y + k * 1.3 + 1) { c = mix(c, line, tree ? 0.22 : 0.36); break; }
        // trait au pied de tout ce qui se dresse
        const wall = Math.max(at(x - 1, z), at(x + 1, z), at(x, z - 1), at(x, z + 1)) - y;
        if (wall >= 3) c = mix(c, line, wall >= 5 && !tree ? 0.72 : 0.42);
        put(i, c);
    }
    // bord de l'ile : assez large pour couvrir les grosses cases dessinees dessous
    const far = new Uint8Array(W * H), rock = night ? [0x4B3490, 0x362470, 0x241750] : [0x6B4C62, 0x54394F, 0x3F2A40];
    let ring = [];
    for (let i = 0; i < W * H; i++) if (high[i] >= 0) ring.push(i);
    for (let d = 1; d <= 14; d++) {
        const next = [];
        for (const i of ring) for (const o of [i % W ? i - 1 : -1, i % W < W - 1 ? i + 1 : -1, i - W, i + W]) {
            if (o < 0 || o >= W * H || high[o] >= 0 || far[o]) continue;
            far[o] = d;
            next.push(o);
            const x = o % W, z = o / W | 0, rough = d + hash(x >> 1, z >> 1, 5) * 3 - 1.5;
            if (d === 1) put(o, night ? 0xB48CFF : line);
            else if (rough < 13) put(o, rock[rough < 4 ? 0 : rough < 8 ? 1 : 2]);
        }
        ring = next;
    }
    return out;
}

function png(rgba) {
    const table = new Int32Array(256).map((_, n) => { for (let k = 0; k < 8; k++) n = n & 1 ? 0xEDB88320 ^ n >>> 1 : n >>> 1; return n; });
    const chunk = (name, data) => {
        const b = Buffer.alloc(12 + data.length); let c = -1;
        b.writeUInt32BE(data.length, 0); b.write(name, 4, 'latin1'); data.copy(b, 8);
        for (let i = 4; i < 8 + data.length; i++) c = table[(c ^ b[i]) & 255] ^ c >>> 8;
        b.writeUInt32BE(~c >>> 0, 8 + data.length);
        return b;
    };
    const head = Buffer.alloc(13), raw = Buffer.alloc((W * 4 + 1) * H);
    head.writeUInt32BE(W, 0); head.writeUInt32BE(H, 4); head[8] = 8; head[9] = 6;
    for (let z = 0; z < H; z++) rgba.copy(raw, z * (W * 4 + 1) + 1, z * W * 4, (z + 1) * W * 4);
    return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', head), chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))]);
}

const cells = Buffer.alloc(WIDE * TALL * 2);
let land = 0, water = 0;
for (const f of fs.readdirSync(TILES)) {
    const m = /^tile_(\d+)_(\d+)\.nbt$/.exec(f);
    if (!m) continue;
    const t = tile(path.join(TILES, f)), through = t.palette.map((p) => THROUGH.test(p.Name)), wet = t.palette.map((p) => /water$/.test(p.Name));
    const top = new Map(), kind = t.palette.map((p) => VOID.test(p.Name) ? -1 : MATTER.findIndex((one) => one[1].test(p.Name)));
    for (const c of t.blocks) {
        const [x, y, z] = c.pos, near = (m[2] * TILE + z) * W + m[1] * TILE + x;
        if (kind[c.state] >= 0 && y > high[near]) {
            high[near] = y;
            matter[near] = kind[c.state];
        }
        // la colonne du milieu de chaque case, comme WakingChart.draw
        if (x % CELL !== CELL / 2 || z % CELL !== CELL / 2 || through[c.state]) continue;
        const k = z * TILE + x, was = top.get(k);
        if (!was || y > was[0]) top.set(k, [y, wet[c.state]]);
    }
    for (const [k, [y, w]] of top) {
        const at = (((m[2] * TILE + Math.floor(k / TILE)) / CELL | 0) * WIDE + ((m[1] * TILE + k % TILE) / CELL | 0)) * 2;
        cells[at] = Math.min(255, Math.max(1, Math.floor((y + ORIGIN_Y) * 255 / HEIGHT)));
        cells[at + 1] = CRASH_ISLAND | (w ? WATER : 0);
        land++; water += w ? 1 : 0;
    }
}
fs.mkdirSync(path.join(DATA, 'waking'), { recursive: true });
fs.writeFileSync(path.join(DATA, 'waking', 'crash_island.bin.gz'), zlib.gzipSync(cells, { level: 9 }));
const GUI = path.join(DATA, '..', '..', 'assets', 'therift', 'textures', 'gui', 'waking_map');
fs.writeFileSync(path.join(GUI, 'island_day.png'), png(plan(false)));
fs.writeFileSync(path.join(GUI, 'island_night.png'), png(plan(true)));
console.log(land + ' cases de terre sur ' + WIDE * TALL + ', dont ' + water + ' d\'eau');
