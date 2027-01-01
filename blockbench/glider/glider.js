// Textures of the rift glider v2 (16 x 16) and inventory icon. Usage: node blockbench/glider/glider.js
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const OUT = path.join(__dirname, 'textures');
fs.mkdirSync(OUT, { recursive: true });

function png(w, h, px) {
  const crcT = new Int32Array(256).map((_, n) => { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; return c; });
  const crc = b => { let c = -1; for (const x of b) c = crcT[(c ^ x) & 255] ^ (c >>> 8); return (c ^ -1) >>> 0; };
  const chunk = (t, d) => { const l = Buffer.alloc(4); l.writeUInt32BE(d.length); const td = Buffer.concat([Buffer.from(t), d]); const c = Buffer.alloc(4); c.writeUInt32BE(crc(td)); return Buffer.concat([l, td, c]); };
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) { raw[y * (w * 4 + 1)] = 0; for (let x = 0; x < w; x++) { const p = px[y * w + x] || [0, 0, 0, 0]; raw.set(p.length === 3 ? [...p, 255] : p, y * (w * 4 + 1) + 1 + x * 4); } }
  const ihdr = Buffer.alloc(13); ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4); ihdr[8] = 8; ihdr[9] = 6;
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]);
}
const hex = s => [parseInt(s.slice(1, 3), 16), parseInt(s.slice(3, 5), 16), parseInt(s.slice(5, 7), 16), 255];
let seed = 7; const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
function tex(name, f) { const px = []; for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) px.push(f(x, y)); fs.writeFileSync(path.join(OUT, name + '.png'), png(16, 16, px)); }

// canvas: woven violet, dark batten every 4 px (in x), light border at the top
const SAIL = ['#6a2fa8', '#7638b8', '#8143c4', '#7a3cbc'].map(hex);
tex('glider_sail', (x, y) => {
  if (x % 4 === 0) return hex('#4a1f7a');               // batten
  if (y === 0) return hex('#b07ee6');                     // lit leading edge
  if (y === 15) return hex('#3d1866');                    // trailing edge
  const c = SAIL[(x * 3 + y * 5 + (rnd() * 2 | 0)) % 4];
  return (x + y) % 2 ? c : c.map((v, i) => i < 3 ? Math.max(0, v - 8) : v);
});
// energy border (glowing trailing edge): cyan
tex('glider_glow', (x, y) => { const t = Math.abs(7.5 - y) / 7.5; const a = [hex('#e6ffff'), hex('#9ff4ff'), hex('#4fd8f0'), hex('#2a9fc0')]; return a[Math.min(3, t * 4 | 0)]; });
// frame: veined grey-violet petrified wood
tex('glider_frame', (x, y) => { const v = ((y * 7 + (x >> 1) * 3) % 5); const c = ['#5c5470', '#686080', '#4e4762', '#736a8a', '#615978'][v]; return hex((x === 0 || x === 15) ? '#3a344a' : c); });
// rift crystal
tex('glider_crystal', (x, y) => { const d = Math.abs(x - 7.5) + Math.abs(y - 7.5); return hex(d < 3 ? '#f2e6ff' : d < 6 ? '#c79bff' : d < 9 ? '#9b5cf0' : '#6a2fc0'); });
// handle: dark leather with bands
tex('glider_grip', (x, y) => hex(y % 3 === 0 ? '#2a1d1a' : (x + y) % 2 ? '#4a332b' : '#553b31'));

// 16 x 16 icon: delta wing seen from above in perspective, control bar underneath
const I = Array(256).fill(null), P = (x, y, c) => { if (x >= 0 && x < 16 && y >= 0 && y < 16) I[y * 16 + x] = hex(c); };
const wing = ['', '', '', '#8143c4', '#7638b8', '#6a2fa8', '#5a2590'];
for (let y = 2; y <= 8; y++) {                 // swept half-wings, tip at the top centre
  const half = (y - 2) * 1.2 + 1;
  for (let x = Math.round(7.5 - half); x <= Math.round(7.5 + half); x++) {
    const edge = y - 2 >= Math.abs(x - 7.5) * 0.85 - 0.3;
    if (!edge) continue;
    P(x, y, y === 8 ? '#3d1866' : (Math.abs(x - 7.5) % 3 < 1 ? '#4a1f7a' : (y < 5 ? '#9a62dc' : '#7638b8')));
  }
}
for (let y = 2; y <= 8; y++) P(7, y, '#c9c0dc'), P(8, y, '#9e94b6');   // keel
for (let x = 0; x <= 15; x++) for (let y = 2; y <= 9; y++) {          // light leading edges
  const i = y * 16 + x; if (I[i] && (y === 2 || !I[(y - 1) * 16 + x])) I[i] = hex('#d2b4ff');
}
P(0, 8, '#9ff4ff'); P(15, 8, '#9ff4ff'); P(0, 9, '#4fd8f0'); P(15, 9, '#4fd8f0');   // crystals at the tips
P(7, 1, '#f2e6ff'); P(8, 1, '#c79bff');                                          // nose crystal
for (let k = 0; k < 4; k++) { P(6 - k, 10 + k, '#8a82a0'); P(9 + k, 10 + k, '#6e6688'); }  // uprights of the trapeze
for (let x = 2; x <= 13; x++) P(x, 14, x % 3 ? '#4a332b' : '#2a1d1a');                       // bar
fs.writeFileSync(path.join(OUT, 'rift_glider_icon.png'), png(16, 16, I));
console.log('ok', fs.readdirSync(OUT).join(' '));
