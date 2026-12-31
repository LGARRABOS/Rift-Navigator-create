// Facade du temple, « le Temple de l'Atre » (31 decembre 2026, choix de Luc : l'essai de Fable remplace le visage du geant).
// Passe apres tout le reste du temple : l'ancien exterieur est d'abord bati comme avant (rives, parvis, interieur en dependent),
// puis efface par facade/vierge.js, et facade/atre.js batit la nouvelle facade. Seules les cases qui different sont posees :
// la porte et sa voute, l'escalier, la grotte secrete et leurs coffres ne sont pas touches.
'use strict';
const X0 = 96, Z0 = 120, W = 205, H = 216, D_ = 211;
class Zone {
  constructor() { this.c = new Uint16Array(W * H * D_); this.pal = [null]; this.idx = new Map(); }
  i(x, y, z) { return x < 0 || y < 0 || z < 0 || x >= W || y >= H || z >= D_ ? -1 : (y * D_ + z) * W + x; }
  id(n, p) { const k = n + JSON.stringify(Object.keys(p).sort().map((a) => [a, String(p[a])])); let v = this.idx.get(k); if (!v) { v = this.pal.length; this.pal.push([n, p]); this.idx.set(k, v); } return v; }
  name(x, y, z) { const i = this.i(x, y, z); return i < 0 || !this.c[i] ? null : this.pal[this.c[i]][0]; }
  props(x, y, z) { const i = this.i(x, y, z); return i < 0 || !this.c[i] ? null : this.pal[this.c[i]][1]; }
  set(x, y, z, n, p) { const i = this.i(x, y, z); if (i >= 0) this.c[i] = n ? this.id(n, p || {}) : 0; }
  copy() { const g = new Zone(); g.c = this.c.slice(); g.pal = this.pal.slice(); g.idx = new Map(this.idx); return g; }
}
module.exports = function facade(m, D) {
  const g = new Zone();
  // l'interieur du temple avance jusque derriere la porte : aucune case a moins de deux blocs d'un vide de l'interieur ne change
  // (salles, murs, plafonds, la grande porte et son cadre). Le vide de l'ancienne voute, devant la porte, ne compte pas.
  const P = new Uint8Array(W * H * D_), SX = m.SX, SZ = m.SZ;
  for (const k of D) { const x = k % SX, z = Math.floor(k / SX) % SZ, y = Math.floor(k / (SX * SZ)); if (y < 108 || z < 186 || z > 203) continue;
    for (let a = -2; a <= 2; a++) for (let b = -2; b <= 2; b++) for (let c = -2; c <= 1; c++) { const i = g.i(x + a - X0, y + b, z + c - Z0); if (i >= 0) P[i] = 1; } }
  g.prot = (x, y, z) => { const i = g.i(x, y, z); return i >= 0 && P[i] === 1; };
  for (let y = 0; y < H; y++) for (let z = 0; z < D_; z++) for (let x = 0; x < W; x++) { const n = m.at(x + X0, y, z + Z0); if (n) g.set(x, y, z, n, m.props(x + X0, y, z + Z0) || {}); }
  const avant = g.c.slice(), palAvant = g.pal.length;
  require('./facade/vierge.js')(g);
  { const V = g.copy(); V.prot = g.prot; require('./facade/atre.js')(g, V); }
  // le passage de la porte : les restes de l'ancienne voute font place a un couloir droit, murs de briques et plafond plat
  { const h = (x, y, z) => { let v = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 1274126177); v = Math.imul(v ^ (v >>> 13), 1274126177); return ((v ^ (v >>> 16)) >>> 0) / 4294967296; };
    const brique = (x, y, z) => { const r = h(x, y, z); return 'therift:' + (r < .1 ? 'mossy_temple_bricks' : r < .2 ? 'cracked_temple_bricks' : 'temple_bricks'); };
    for (let z = 205; z <= 209; z++) for (let x = 187; x <= 205; x++) for (let y = 121; y <= 141; y++) { if (g.prot(x - X0, y, z - Z0)) continue; const u = Math.abs(x - 196);
      if (u <= 7 && y <= 137) g.set(x - X0, y, z - Z0, null); else g.set(x - X0, y, z - Z0, u <= 7 && y === 138 ? 'therift:temple_stone' : brique(x, y, z), {}); } }
  let n = 0;
  for (let y = 0; y < H; y++) for (let z = 0; z < D_; z++) for (let x = 0; x < W; x++) {
    const i = g.i(x, y, z); if (g.c[i] === avant[i]) continue; n++;
    if (g.c[i]) m.put(x + X0, y, z + Z0, g.pal[g.c[i]][0], g.pal[g.c[i]][1]); else m.air(x + X0, y, z + Z0);
  }
  console.log('facade :', n, 'cases changees');
  return n;
};
