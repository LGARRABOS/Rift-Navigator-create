// node feu.js : grand feu du temple en volume (Luc, 28 decembre 2026 : « une plus grosse flamme qui prend toute la zone et qui ne tourne pas »).
// Chaque image est un volume de N x N x H points d'un quart de bloc, range en tranches horizontales dans hearth_fire_<i>.png ; hearth_fire.bbmodel les montre empilees.
// Le jeu lit ces images et en fait des formes fixes (client/SummitFire). Couleurs : une par degre de chaleur, noir transparent = rien.
const fs = require('fs'), zlib = require('zlib'), path = require('path');
const N = 40, H = 56, FRAMES = 20, COLS = 8, ROWS = H / COLS, TAU = Math.PI * 2;
const PAL = [[0, 0, 0, 0], [201, 52, 12, 255], [244, 118, 22, 255], [255, 193, 58, 255], [255, 245, 196, 255]];
const rnd = n => { const v = Math.sin(n * 127.1 + 11.7) * 43758.5453; return v - Math.floor(v) };
const h3 = (x, y, z) => { let h = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 1274126177); h = Math.imul(h ^ h >>> 13, 1103515245); return ((h ^ h >>> 16) >>> 0) / 4294967296 };
const f = t => t * t * (3 - 2 * t), mod = (a, n) => ((a % n) + n) % n;
// bruit qui se repete en hauteur tous les P points : il monte sans raccord
const bruit = (x, y, z, P) => { const X = Math.floor(x), Y = Math.floor(y), Z = Math.floor(z), u = f(x - X), v = f(y - Y), w = f(z - Z), g = (i, j, k) => h3(X + i, mod(Y + j, P), Z + k), m = (a, b, t) => a + (b - a) * t;
  return m(m(m(g(0, 0, 0), g(1, 0, 0), u), m(g(0, 1, 0), g(1, 1, 0), u), v), m(m(g(0, 0, 1), g(1, 0, 1), u), m(g(0, 1, 1), g(1, 1, 1), u), v), w) };
// langues : une grande au milieu, puis trois couronnes de plus en plus basses jusqu'au bord du foyer ; chacune a son propre degrade
const L = [{ x: 0, z: 0, r: 1.6, h: 13.4, b: .1 }];
const couronne = (n, R, r, h, dh, b, g) => { for (let i = 0; i < n; i++) { const a = (i + rnd(i + g) * .45) / n * TAU + g; L.push({ x: Math.cos(a) * R, z: Math.sin(a) * R, r: r * (.88 + rnd(i + g * 3) * .24), h: h + rnd(i + g * 7) * dh, b }) } };
couronne(5, 1.8, 1, 7.6, 3.2, .2, 1); couronne(7, 3.1, .85, 4.4, 3, .3, 2); couronne(11, 3.95, .62, 2.2, 2.4, .4, 3);
L.forEach((l, i) => { l.p = rnd(i + 70) * TAU; l.q = rnd(i + 90) * TAU; l.k = 1 + i % 2 });
const image = n => {
  const t = n / FRAMES, v = new Uint8Array(N * N * H);
  for (let y = 0; y < H; y++) { const h = (y + .5) / 4;
    for (let z = 0; z < N; z++) for (let x = 0; x < N; x++) {
      const X = (x + .5 - N / 2) / 4, Z = (z + .5 - N / 2) / 4, R = Math.hypot(X, Z); if (R > 4.9) continue;
      const w = (bruit(X * .9 + 40, h * .5 - t * 8, Z * .9 + 40, 8) - .5) + .6 * (bruit(X * 2 + 80, h * 1 - t * 16, Z * 2 + 80, 16) - .5);
      let c = 0;
      for (const l of L) { const top = l.h * (1 + l.b * .5 * Math.sin(TAU * t * l.k + l.p)), u = h / top; if (u > 1.1) continue;
        const a = TAU * (t - h * .15) + l.q, pro = u < .16 ? .78 + .22 * Math.sin(u / .16 * Math.PI / 2) : Math.pow(Math.max(0, 1 - (u - .16) / .84), 1.5), rr = l.r * pro + .04;
        const lean = .3 * u * u, cx = l.x * (1 - lean) + Math.cos(a) * .6 * u * Math.min(1, l.h / 7), cz = l.z * (1 - lean) + Math.sin(a + .9) * .6 * u * Math.min(1, l.h / 7);
        const d = 1 - Math.hypot(X - cx, Z - cz) / rr + w * (.5 + u * .5) - .1; if (d <= 0) continue;
        c = Math.max(c, .08 + Math.min(d, 1) * .5 * (1 - u * .6) + Math.pow(1 - Math.min(u, 1), .8) * .92) }
      if (R < 4.45 && h < .3 + Math.max(0, w) * 1.8) c = Math.max(c, .78 + w * .5 - h * .2);
      v[(y * N + z) * N + x] = c <= 0 ? 0 : c > .95 ? 4 : c > .69 ? 3 : c > .41 ? 2 : 1 } }
  // ni point isole ni creux d'un point
  const o = v.slice(), at = (x, y, z) => x < 0 || z < 0 || y < 0 || x >= N || z >= N || y >= H ? 0 : v[(y * N + z) * N + x];
  for (let y = 0; y < H; y++) for (let z = 0; z < N; z++) for (let x = 0; x < N; x++) { let c = 0; for (const [a, b, e] of [[1, 0, 0], [-1, 0, 0], [0, 1, 0], [0, -1, 0], [0, 0, 1], [0, 0, -1]]) c += at(x + a, y + b, z + e) > 0; if (at(x, y, z) && c < 2) o[(y * N + z) * N + x] = 0; else if (!at(x, y, z) && c > 4) o[(y * N + z) * N + x] = 1 }
  return o };
const crc = b => { let c = ~0; for (const x of b) { c ^= x; for (let k = 0; k < 8; k++) c = c & 1 ? c >>> 1 ^ 0xEDB88320 : c >>> 1 } return ~c >>> 0 };
const png = (w, h, px) => { const bl = (t, d) => { const o = Buffer.alloc(12 + d.length); o.writeUInt32BE(d.length); o.write(t, 4); d.copy(o, 8); o.writeUInt32BE(crc(o.subarray(4, 8 + d.length)), 8 + d.length); return o }, i = Buffer.alloc(13); i.writeUInt32BE(w); i.writeUInt32BE(h, 4); i[8] = 8; i[9] = 6;
  const r = Buffer.alloc((w * 4 + 1) * h); for (let y = 0; y < h; y++) px.copy(r, y * (w * 4 + 1) + 1, y * w * 4, (y + 1) * w * 4); return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), bl('IHDR', i), bl('IDAT', zlib.deflateSync(r, { level: 9 })), bl('IEND', Buffer.alloc(0))]) };
const planche = v => { const W = N * COLS, px = Buffer.alloc(W * N * ROWS * 4); for (let y = 0; y < H; y++) for (let z = 0; z < N; z++) for (let x = 0; x < N; x++) { const c = PAL[v[(y * N + z) * N + x]], i = ((Math.floor(y / COLS) * N + z) * W + y % COLS * N + x) * 4; for (let k = 0; k < 4; k++) px[i + k] = c[k] } return png(W, N * ROWS, px) };
module.exports = { N, H, FRAMES, PAL, image, png };
if (require.main === module) {
  const tex = []; for (let n = 0; n < FRAMES; n++) { const b = planche(image(n)); fs.writeFileSync(path.join(__dirname, `hearth_fire_${n}.png`), b); tex.push(b) }
  const id = (a, n) => `f1e0${a}-0000-4000-8000-${String(n).padStart(12, '0')}`, elements = [], enfants = [];
  // une tranche par quart de bloc, 1 bloc = 16 unites
  for (let y = 0; y < H; y++) { const u = y % COLS * N, v = Math.floor(y / COLS) * N, faces = {}; for (const k of ['north', 'east', 'south', 'west', 'up', 'down']) faces[k] = k == 'up' || k == 'down' ? { uv: [u, v, u + N, v + N], texture: 0 } : { uv: [0, 0, 0, 0], texture: null };
    elements.push({ name: 'tranche_' + y, box_uv: false, rescale: false, locked: false, from: [-80, y * 4 + 2, -80], to: [80, y * 4 + 2, 80], autouv: 0, color: 0, origin: [0, 0, 0], faces, type: 'cube', uuid: id('0', y) }); enfants.push(id('0', y)) }
  fs.writeFileSync(path.join(__dirname, 'hearth_fire.bbmodel'), JSON.stringify({ meta: { format_version: '4.10', model_format: 'free', box_uv: false }, name: 'hearth_fire', resolution: { width: N * COLS, height: N * ROWS }, elements,
    outliner: [{ name: 'feu', origin: [0, 0, 0], uuid: id('1', 0), children: enfants }], textures: tex.map((b, n) => ({ name: `hearth_fire_${n}.png`, id: String(n), width: N * COLS, height: N * ROWS, uv_width: N * COLS, uv_height: N * ROWS, uuid: id('2', n), source: 'data:image/png;base64,' + b.toString('base64') })) }));
}
