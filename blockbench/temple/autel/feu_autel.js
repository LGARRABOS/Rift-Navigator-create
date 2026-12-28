// node feu_autel.js [a|b] : grand feu du sommet (Luc, 28 decembre 2026 : l'ancien rendait mal, il gonflait plus large que l'autel).
// Le pied remplit exactement les neuf braises (3 x 3 blocs) et rien n'en deborde ; au-dessus, des langues separees, hautes et fines.
// Meme rangement que foyer/feu.js : tranches horizontales, ici de N x N points d'un huitieme de bloc.
const fs = require('fs'), path = require('path');
const N = 32, H = 96, FRAMES = 20, COLS = 8, ROWS = H / COLS, C = 8, TAU = Math.PI * 2;
const { PAL, png } = require('../foyer/feu.js');
const h3 = (x, y, z) => { let h = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 1274126177); h = Math.imul(h ^ h >>> 13, 1103515245); return ((h ^ h >>> 16) >>> 0) / 4294967296 };
const s = t => t * t * (3 - 2 * t), mod = (a, n) => ((a % n) + n) % n, mix = (a, b, t) => a + (b - a) * t;
const bruit = (x, y, z, P) => { const X = Math.floor(x), Y = Math.floor(y), Z = Math.floor(z), u = s(x - X), v = s(y - Y), w = s(z - Z), g = (i, j, k) => h3(X + i, mod(Y + j, P), Z + k);
  return mix(mix(mix(g(0, 0, 0), g(1, 0, 0), u), mix(g(0, 1, 0), g(1, 1, 0), u), v), mix(mix(g(0, 0, 1), g(1, 0, 1), u), mix(g(0, 1, 1), g(1, 1, 1), u), v), w) };
/** Langues : x, z du pied, r largeur, h hauteur, b battement, p et q decalages, k battements par boucle, t tour sur elle-meme (torsade). */
const VERSIONS = {
  // brasier : une langue par braise, la plus haute au milieu
  a: [[0, 0, .82, 10.4, .08, 1], [0, -1, .5, 6.4, .2, 1], [1, .1, .48, 5.2, .24, 2], [-.05, 1, .5, 7, .18, 1], [-1, -.1, .48, 5.8, .22, 2], [.98, -.98, .44, 3.1, .35, 2], [.98, .98, .44, 3.8, .3, 1], [-.98, .98, .44, 3, .35, 2], [-.98, -.98, .44, 3.7, .3, 1]]
    .map((l, i) => ({ x: l[0], z: l[1], r: l[2], h: l[3], b: l[4], k: l[5], p: i * 2.4, q: i * 1.7, t: 0 })),
  // fleche : trois grandes langues enroulees en une seule pointe, petites flammes aux coins
  b: [...[0, 1, 2].map(i => ({ x: Math.cos(i * TAU / 3) * .7, z: Math.sin(i * TAU / 3) * .7, r: .66, h: 11.4 - i * 1.7, b: .07, k: 1, p: i * 2.1, q: 0, t: 1 })),
    ...[[1, -1], [1, 1], [-1, 1], [-1, -1]].map(([x, z], i) => ({ x, z, r: .42, h: 2.3 + i % 2 * .7, b: .35, k: 1 + i % 2, p: i * 1.9, q: i * 1.3, t: 0 }))] };
const image = (langues, n) => {
  const t = n / FRAMES, v = new Uint8Array(N * N * H);
  for (let y = 0; y < H; y++) { const h = (y + .5) / C;
    const L = langues.map(l => { const top = l.h * (1 + l.b * Math.sin(TAU * t * l.k + l.p)), u = h / top; if (u >= 1.05) return null;
      // le corps monte droit puis s'affine ; il ondule de plus en plus vers la pointe
      const pro = u < .12 ? .86 + .14 * u / .12 : Math.pow(Math.max(0, 1 - (u - .12) / .9), 1.15), onde = Math.min(l.r > .6 ? .42 : .24, .05 * l.h) * u, a = TAU * (t - h * .2) + l.q;
      let x = l.x, z = l.z; if (l.t) { const b = h * .8, c = Math.cos(b), d = Math.sin(b), q = 1 - .3 * u; [x, z] = [(x * c - z * d) * q, (x * d + z * c) * q] } else { x *= 1 - .12 * u; z *= 1 - .12 * u }
      return { x: x + Math.cos(a) * onde, z: z + Math.sin(a + .9) * onde, r: l.r * pro + .03, u } }).filter(Boolean);
    for (let z = 0; z < N; z++) for (let x = 0; x < N; x++) {
      const X = (x + .5 - N / 2) / C, Z = (z + .5 - N / 2) / C, m = Math.max(Math.abs(X), Math.abs(Z)); if (m > 1.5) continue;
      const w = (bruit(X * 1.5 + 40, h * .5 - t * 8, Z * 1.5 + 40, 8) - .5) + .5 * (bruit(X * 3 + 80, h - t * 16, Z * 3 + 80, 16) - .5);
      let c = 0;
      for (const l of L) { const d = 1 - Math.hypot(X - l.x, Z - l.z) / l.r + w * (.25 + l.u * .75) - .04; if (d <= 0) continue;
        c = Math.max(c, 1.3 - Math.pow(l.u, .8) * .98 - .42 * Math.pow(1 - Math.min(1, d), 2) + w * .16) }
      // nappe carree au ras des braises
      const nappe = .32 + w * .7 - Math.max(0, m - 1.1) * .4; if (h < nappe) c = Math.max(c, .96 - h * .4 - Math.max(0, m - 1.1) * .8 + w * .3);
      v[(y * N + z) * N + x] = c <= 0 ? 0 : c > .87 ? 4 : c > .56 ? 3 : c > .24 ? 2 : 1 } }
  const o = v.slice(), at = (x, y, z) => x < 0 || z < 0 || y < 0 || x >= N || z >= N || y >= H ? 0 : v[(y * N + z) * N + x];
  for (let y = 0; y < H; y++) for (let z = 0; z < N; z++) for (let x = 0; x < N; x++) { let c = 0; for (const [a, b, e] of [[1, 0, 0], [-1, 0, 0], [0, 1, 0], [0, -1, 0], [0, 0, 1], [0, 0, -1]]) c += at(x + a, y + b, z + e) > 0; if (at(x, y, z) && c < 2) o[(y * N + z) * N + x] = 0 }
  return o };
const planche = v => { const W = N * COLS, px = Buffer.alloc(W * N * ROWS * 4); for (let y = 0; y < H; y++) for (let z = 0; z < N; z++) for (let x = 0; x < N; x++) { const c = PAL[v[(y * N + z) * N + x]], i = ((Math.floor(y / COLS) * N + z) * W + y % COLS * N + x) * 4; for (let k = 0; k < 4; k++) px[i + k] = c[k] } return png(W, N * ROWS, px) };
module.exports = { N, H, FRAMES, PAL, VERSIONS, image, png };
if (require.main === module) {
  const out = process.argv[3] || __dirname, tex = []; for (let n = 0; n < FRAMES; n++) { const b = planche(image(VERSIONS[process.argv[2] || 'b'], n)); fs.writeFileSync(path.join(out, `altar_fire_${n}.png`), b); tex.push(b) }
  const id = (a, n) => `f1e1${a}-0000-4000-8000-${String(n).padStart(12, '0')}`, elements = [], enfants = [];
  // une tranche par huitieme de bloc, 1 bloc = 16 unites
  for (let y = 0; y < H; y++) { const u = y % COLS * N, v = Math.floor(y / COLS) * N, faces = {}; for (const k of ['north', 'east', 'south', 'west', 'up', 'down']) faces[k] = k == 'up' || k == 'down' ? { uv: [u, v, u + N, v + N], texture: 0 } : { uv: [0, 0, 0, 0], texture: null };
    elements.push({ name: 'tranche_' + y, box_uv: false, rescale: false, locked: false, from: [-32, y * 2 + 1, -32], to: [32, y * 2 + 1, 32], autouv: 0, color: 0, origin: [0, 0, 0], faces, type: 'cube', uuid: id('0', y) }); enfants.push(id('0', y)) }
  fs.writeFileSync(path.join(out, 'altar_fire.bbmodel'), JSON.stringify({ meta: { format_version: '4.10', model_format: 'free', box_uv: false }, name: 'altar_fire', resolution: { width: N * COLS, height: N * ROWS }, elements,
    outliner: [{ name: 'feu', origin: [0, 0, 0], uuid: id('1', 0), children: enfants }], textures: tex.map((b, n) => ({ name: `altar_fire_${n}.png`, id: String(n), width: N * COLS, height: N * ROWS, uv_width: N * COLS, uv_height: N * ROWS, uuid: id('2', n), source: 'data:image/png;base64,' + b.toString('base64') })) }));
}
