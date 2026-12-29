// Ile de depart sur la carte des eveils : node tools/make_waking_chart.js (une minute au plus). A relancer quand le relief ou le village de l'ile change
// beaucoup ; un petit changement ne se voit pas, et la carte se corrige la ou le joueur passe.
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

const cells = Buffer.alloc(WIDE * TALL * 2);
let land = 0, water = 0;
for (const f of fs.readdirSync(TILES)) {
    const m = /^tile_(\d+)_(\d+)\.nbt$/.exec(f);
    if (!m) continue;
    const t = tile(path.join(TILES, f)), through = t.palette.map((p) => THROUGH.test(p.Name)), wet = t.palette.map((p) => /water$/.test(p.Name));
    const top = new Map();
    for (const c of t.blocks) {
        const [x, y, z] = c.pos;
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
console.log(land + ' cases de terre sur ' + WIDE * TALL + ', dont ' + water + ' d\'eau');
