// Mise a jour du temple dans les mondes deja explores : node tools/temple_update.js <tuiles d'avant 1> [<tuiles d'avant 2> ...]
// A lancer apres make_island.js, avec les anciennes tuiles de l'ile (une version par dossier ; extraites de git). Ecrit
// data/therift/temple/update.bin.gz : les cases qui changent et, pour chacune, les blocs qu'elle pouvait avoir avant. /rift temple build
// ne remplace que ces blocs-la : ce qu'un joueur a pose reste.
// Plus simple, sans les anciennes tuiles : node tools/temple_update.js --suite <tuiles du dernier commit>. Repart du update.bin.gz en place
// (celui du meme commit) et lui ajoute cette version-la.
// Format : u32 taille de l'entete, entete JSON {size, versions, blocks}, un bit par case (y, z, x), puis par case un octet par version.
'use strict';
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const ROOT = path.join(__dirname, '..', 'src', 'main', 'resources', 'data', 'therift');
const SX = 832, SY = 216, SZ = 768, TILE = 64, N = SX * SY * SZ;
const blocks = ['minecraft:air'], index = new Map([['minecraft:air', 0]]);
const states = ['minecraft:air'], stateIndex = new Map([['minecraft:air', 0]]);
const blockOf = [0];

function tile(file) {
    const b = zlib.gunzipSync(fs.readFileSync(file)); let o = 0;
    const text = () => { const n = b.readUInt16BE(o); const s = b.toString('utf8', o + 2, o + 2 + n); o += 2 + n; return s; };
    const value = (t) => {
        switch (t) {
            case 1: return b.readInt8(o++);
            case 2: o += 2; return b.readInt16BE(o - 2);
            case 3: o += 4; return b.readInt32BE(o - 4);
            case 4: o += 8; return 0;
            case 5: o += 4; return 0;
            case 6: o += 8; return 0;
            case 7: { const n = b.readInt32BE(o); o += 4 + n; return null; }
            case 8: return text();
            case 9: { const u = b[o++], n = b.readInt32BE(o); o += 4; const l = new Array(n); for (let i = 0; i < n; i++) l[i] = value(u); return l; }
            case 10: { const c = {}; for (;;) { const u = b[o++]; if (!u) return c; const k = text(); c[k] = value(u); } }
            case 11: { const n = b.readInt32BE(o); o += 4 + 4 * n; return null; }
            default: throw new Error('tag ' + t);
        }
    };
    const t = b[o++]; text(); return value(t);
}

function island(dir) {
    const a = new Uint16Array(N);
    for (const f of fs.readdirSync(dir)) {
        const m = /^tile_(\d+)_(\d+)\.nbt$/.exec(f); if (!m) continue;
        const t = tile(path.join(dir, f)), ox = m[1] * TILE, oz = m[2] * TILE;
        const pal = t.palette.map((p) => {
            const s = p.Name + JSON.stringify(Object.entries(p.Properties || {}).sort());
            if (!stateIndex.has(s)) {
                if (!index.has(p.Name)) { index.set(p.Name, blocks.length); blocks.push(p.Name); }
                stateIndex.set(s, states.length); states.push(s); blockOf.push(index.get(p.Name));
            }
            return stateIndex.get(s);
        });
        for (const c of t.blocks) a[(c.pos[1] * SZ + c.pos[2] + oz) * SX + c.pos[0] + ox] = pal[c.state];
    }
    return a;
}

/** Versions deja dans update.bin.gz : hors de ses cases, elles valent la derniere. Rend, par version, le bloc de chaque case. */
function suite(last) {
    const b = zlib.gunzipSync(fs.readFileSync(path.join(ROOT, 'temple', 'update.bin.gz'))), h = b.readUInt32BE(0);
    const o = JSON.parse(b.toString('utf8', 4, 4 + h)), id = o.blocks.map((n) => { if (!index.has(n)) { index.set(n, blocks.length); blocks.push(n); } return index.get(n); });
    const seen = b.subarray(4 + h, 4 + h + (N + 7 >> 3)); let at = 4 + h + seen.length; const were = new Map();
    for (let i = 0; i < N; i++) if (seen[i >> 3] >> (i & 7) & 1) { were.set(i, Array.from(b.subarray(at, at + o.versions), (v) => id[v])); at += o.versions; }
    return { count: o.versions, were, last };
}
const next = process.argv[2] === '--suite', now = island(path.join(ROOT, 'structure', 'crash_island')), old = process.argv.slice(next ? 3 : 2).map(island);
const before = next ? suite(old[0]) : { count: 0, were: new Map() }, versions = before.count + old.length;
if (!old.length || versions > 255) throw new Error('versions ' + versions + ', blocs ' + blocks.length);
const bits = Buffer.alloc(N + 7 >> 3), cells = [];
for (let i = 0; i < N; i++) if (before.were.has(i) || old.some((a) => a[i] !== now[i])) { bits[i >> 3] |= 1 << (i & 7); cells.push(i); }
const were = Buffer.alloc(cells.length * versions);
// seuls comptent les blocs d'avant : ceux de l'ile d'aujourd'hui n'ont pas de numero (un octet, donc 256 au plus)
const named = [], number = new Map(), short = (id) => { let n = number.get(id); if (n === undefined) { number.set(id, n = named.length); named.push(blocks[id]); if (n > 255) throw new Error('plus de 256 blocs differents'); } return n; };
short(0);
cells.forEach((i, k) => {
    for (let v = 0; v < before.count; v++) were[k * versions + v] = short(before.were.get(i)?.[v] ?? blockOf[before.last[i]]);
    old.forEach((a, v) => { were[k * versions + before.count + v] = short(blockOf[a[i]]); });
});
const head = Buffer.from(JSON.stringify({ size: [SX, SY, SZ], versions, cells: cells.length, blocks: named })), n = Buffer.alloc(4);
n.writeUInt32BE(head.length);
const out = zlib.gzipSync(Buffer.concat([n, head, bits, were]), { level: 9 });
fs.writeFileSync(path.join(ROOT, 'temple', 'update.bin.gz'), out);
fs.rmSync(path.join(ROOT, 'temple', 'changed.bits.gz'), { force: true });
console.log(`${cells.length} cases a mettre a jour, ${(out.length / 1024) | 0} Ko`);
