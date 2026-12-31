// Le Temple de l'Atre : facade du temple dessinee par Fable sur une paroi vierge (31 decembre 2026, essai choisi par Luc).
// Appele par ../facade.js : g = la zone a batir, V = la meme avant tout changement. Coordonnees de l'ile, decalees de X0 et Z0.
// Concept : une niche geante en forme de flamme creusee dans la montagne, un soleil de braise au fond,
// deux tours-torches qui portent des vasques, un grand foyer au sommet, et un chemin de feu sur l'eau.
'use strict';
module.exports = function atre(g, V) {
const X0 = 96, Z0 = 120, CX = 196;
const T = n => n.includes(':') ? n : 'therift:' + n;
const orig = (x, y, z) => V.name(x - X0, y, z - Z0);
const cur = (x, y, z) => g.name(x - X0, y, z - Z0);

// ---------- hasard reproductible ----------
const h3 = (x, y, z) => { let h = Math.imul(x | 0, 374761393) ^ Math.imul(y | 0, 668265263) ^ Math.imul(z | 0, 2147483647 - 1640531535 | 0); h = Math.imul(h ^ (h >>> 13), 1274126177); h ^= h >>> 16; return (h >>> 0) / 4294967296; };
const sm = t => t * t * (3 - 2 * t);
const vn = (x, y, s = 0) => { const xi = Math.floor(x), yi = Math.floor(y), u = sm(x - xi), v = sm(y - yi); return (h3(xi, yi, s) * (1 - u) + h3(xi + 1, yi, s) * u) * (1 - v) + (h3(xi, yi + 1, s) * (1 - u) + h3(xi + 1, yi + 1, s) * u) * v; };
const fbm = (x, y, s = 0) => vn(x, y, s) * .55 + vn(x * 2.1 + 5, y * 2.1 + 3, s + 1) * .3 + vn(x * 4.3 + 1, y * 4.3 + 7, s + 2) * .15;
const pick = (r, list) => { let a = 0; for (let i = 0; i < list.length; i += 2) { a += list[i + 1]; if (r < a) return list[i]; } return list[list.length - 2]; };

// ---------- zones ----------
const inZone = (x, y, z) => x >= 118 && x <= 274 && z >= 190 && z <= 246 && y >= 110 && y <= 212;
const inBox = (x, y, z) => Math.abs(x - CX) <= 14 && y <= 142 && z <= 209;                    // porte et voute
const inStair = (x, y, z) => Math.abs(x - CX) <= 7 && y <= 121 && z <= 216;                    // escalier et seuil
const inGrotto = (x, y, z) => x >= 249 && x <= 255 && y <= 117 && z >= 205 && z <= 215;        // grotte secrete
const keepFree = (x, y, z) => Math.abs(x - CX) <= 7 && y <= 136 && z >= 200 && z <= 216 || Math.abs(x - CX) <= 9 && y <= 141 && z >= 200 && z <= 209; // vue sur la porte
function can(x, y, z, placing) {
  if (!inZone(x, y, z) || inStair(x, y, z) || inGrotto(x, y, z) || V.prot(x - X0, y, z - Z0)) return false;
  if (inBox(x, y, z)) { if (orig(x, y, z)) return false; if (!placing) return true; return z >= 200 && (Math.abs(x - CX) >= 10 || y === 142); }
  if (keepFree(x, y, z)) return false;
  if (z === 190 && !placing) return false;
  return true;
}
const put = (x, y, z, n, p) => { if (can(x, y, z, true)) g.set(x - X0, y, z - Z0, T(n), p || {}); };
const del = (x, y, z) => { if (can(x, y, z, false)) g.set(x - X0, y, z - Z0, null); };
// symetrie : u = x - 196
const flip = p => { if (!p) return p; const q = { ...p }; if (q.facing === 'east') q.facing = 'west'; else if (q.facing === 'west') q.facing = 'east'; for (const [a, b] of [['east', 'west']]) if (a in q || b in q) { const t = q[a]; q[a] = q[b]; q[b] = t; if (q[a] === undefined) delete q[a]; if (q[b] === undefined) delete q[b]; } return q; };
const P = (u, y, z, n, p) => { put(CX + u, y, z, n, p); if (u) put(CX - u, y, z, n, flip(p)); };
const D = (u, y, z) => { del(CX + u, y, z); if (u) del(CX - u, y, z); };
const st = (facing, half = 'bottom') => ({ facing, half, shape: 'straight' });
const slab = (type = 'bottom') => ({ type });
const EMB = { lit: 'false' };

// ---------- matieres ----------
const rock = (x, y, z) => {
  const r = h3(x, y, z), band = Math.floor(y + 3 * vn(x / 19, z / 9, 40) + .5);
  if (band % 13 === 0) return r < .7 ? 'rift_slate' : 'cobbled_rift_slate';
  if (band % 13 === 6 && r < .6) return 'mauve_banded_stone';
  const m = fbm(x / 7, y / 7, 50 + z);
  if (y < 116 && r < .5) return 'mossy_riftstone';
  if (m > .62) return r < .7 ? 'cobbled_riftstone' : 'riftstone';
  if (m < .3) return r < .5 ? 'mossy_riftstone' : 'riftstone';
  return r < .1 ? 'cobbled_riftstone' : 'riftstone';
};
// maconnerie du temple : plus usee et moussue en bas
const brick = (x, y, z) => { const r = h3(x, y, z + 77), low = Math.max(0, (135 - y) / 25); return r < .06 + .16 * low ? 'mossy_temple_bricks' : r < .14 + .2 * low ? 'cracked_temple_bricks' : 'temple_bricks'; };
const slate = (x, y, z) => pick(h3(x, y, z + 5), ['rift_slate_bricks', .62, 'polished_rift_slate', .2, 'cobbled_rift_slate', .18]);
const dark = (x, y, z) => pick(h3(x, y, z + 9), ['temple_tiles', .8, 'temple_panel', .2]);

// ---------- relief d'origine ----------
const top199 = {}; for (let x = 96; x <= 300; x++) { let y = 215; while (y > 0 && !orig(x, y, 199)) y--; top199[x] = y; }
const natural = new Set(); const key = (x, y, z) => (x * 256 + y) * 256 + z;
const putRock = (x, y, z) => { if (can(x, y, z, true)) { g.set(x - X0, y, z - Z0, T(rock(x, y, z))); natural.add(key(x, y, z)); } };

// =====================================================================
// 0. La paroi redevient une vraie falaise : bosses, strates, corniches
// =====================================================================
const ledge1 = x => Math.round(127 + 7 * vn(x / 17, 3, 11)), ledge2 = x => Math.round(149 + 9 * vn(x / 23, 8, 12)), ledge3 = x => Math.round(166 + 8 * vn(x / 15, 2, 13));
function cliffT(x, y) {
  const fade = Math.max(0, Math.min(1, (x - 118) / 12, (274 - x) / 12));
  let t = (fbm(x * .1, y * .15, 1) - .45) * 10;
  if (y < ledge1(x)) t += 2.2; if (y < ledge2(x)) t += 1.6; if (y < ledge3(x)) t += 1.2;
  if (y < 121) t += (121 - y) * .45;
  t -= Math.max(0, 5 - (top199[x] - y)) * .8;
  return Math.round(t * fade);
}
for (let x = 118; x <= 274; x++) for (let y = 110; y <= Math.min(212, top199[x]); y++) {
  const t = cliffT(x, y);
  if (t > 0) for (let z = 200; z < 200 + Math.min(t, 9); z++) putRock(x, y, z);
  else if (t < -1) { del(x, y, 199); if (t < -3) del(x, y, 198); }
}

// =====================================================================
// 1. La grande niche en flamme : cinq voussures en retrait
// =====================================================================
const YB = 113, YS = 146;                              // pied et naissance de l'arc
const Wg = y => Math.sqrt(Math.max(0, 41.3 * 41.3 - (y - YS) * (y - YS))) - 10.3;
function W0(y) { if (y <= YS) return 31; let w = y < 187.3 ? Wg(y) : -1; if (y >= 176 && y <= 193) w = Math.max(w, 11 * Math.pow((193 - y) / 17, 1.7)); return w; }
const in0 = (u, y) => y <= 193 && Math.abs(u) <= W0(y) + .01;
// distance au bord, par balayage brut dans un disque
const UM = 44, Y1 = 90, Y2 = 205;
const insideN = (u, y, k) => { if (k === 0) return in0(u, y); const r = Math.abs(k); for (let du = -r; du <= r; du++) for (let dy = -r; dy <= r; dy++) { if (du * du + dy * dy > r * r + 1) continue; const a = in0(u + du, y + dy); if (k > 0 && !a) return false; if (k < 0 && a) return true; } return k > 0; };
const INS = {}; const ins = (u, y, k) => { const K = k + '|' + u + '|' + y; if (K in INS) return INS[K]; return INS[K] = insideN(u, y, k); };
const order = (u, y) => { let k = -1; while (k < 4 && ins(u, y, 3 * (k + 1))) k++; return k; };  // -1 dehors, 0..4
const plane = k => 199 - 2 * k;
const frame = (u, y) => !in0(u, y) && ins(u, y, -3);
// creuser
for (let u = 0; u <= 36; u++) for (let y = YB; y <= 197; y++) {
  const k = order(u, y);
  if (k < 0) continue;
  for (let z = plane(k) + 1; z <= 214; z++) D(u, y, z);
}
// parements
const ordMat = [(x, y, z) => brick(x, y, z), (x, y, z) => h3(x, y, z) < .8 ? 'temple_stone' : 'temple_bricks', (x, y, z) => brick(x, y, z), (x, y, z) => h3(x, y, z) < .7 ? 'temple_tiles' : brick(x, y, z)];
for (let u = 0; u <= 36; u++) for (let y = YB; y <= 197; y++) {
  const k = order(u, y);
  if (k >= 0 && k <= 3) {
    const edge = order(u - 1, y) > k || order(u, y - 1) > k || (u > 0 && order(u - 1, y - 1) > k);   // arete interieure : nervure claire
    for (const s of [1, -1]) { const x = CX + s * u; for (const z of [plane(k), plane(k) - 1]) put(x, y, z, edge ? (k === 1 ? 'temple_bricks' : 'temple_stone') : ordMat[k](x, y, z)); if (u === 0) break; }
  } else if (k === 4) {
    for (const s of [1, -1]) { const x = CX + s * u; put(x, y, 191, (y % 7 === 3) ? brick(x, y, 191) : dark(x, y, 191)); if (u === 0) break; }
  }
  if (frame(u, y) && y > YS - 2) {       // archivolte en saillie, avec la ligne de braise qui dessine la flamme
    const mid = !ins(u, y, -1) && ins(u, y, -2);
    for (const s of [1, -1]) {
      const x = CX + s * u;
      put(x, y, 200, 'temple_stone'); put(x, y, 199, 'temple_stone');
      if (mid) put(x, y, 201, 'ember_channel', EMB); else if (ins(u, y, -1)) put(x, y, 201, 'temple_stone'); else if (h3(x, y, 3) < .75) put(x, y, 201, h3(x, y, 4) < .5 ? 'temple_stone' : 'temple_bricks');
      if (u === 0) break;
    }
  }
}
// sol de la niche
for (let u = 0; u <= 31; u++) for (let z = 191; z <= 199; z++) if (order(u, 114) >= 0 && z > plane(order(u, 114))) P(u, 112, z, (u + z) % 4 === 0 ? 'temple_tiles' : 'temple_paving');
// colonnes engagees dans les ressauts
for (let k = 0; k <= 3; k++) {
  const u = 31 - 3 * k - 1, z = plane(k) + 1;
  P(u, 113, z, 'polished_rift_slate'); P(u, 114, z, 'temple_pillar_base');
  for (let y = 115; y <= 143; y++) P(u, y, z, 'temple_pillar', { axis: 'y' });
  P(u, 144, z, 'temple_pillar_capital'); P(u, 145, z, 'temple_stone');
  for (const du of [-1, 1]) { P(u + du, 145, z, 'temple_stone_stairs', st(du > 0 ? 'west' : 'east', 'top')); }
}

// =====================================================================
// 2. Au fond de la niche : des lancettes de braise, qui eclairent le soleil a contre-jour
// =====================================================================
for (const u of [4, 10, 16]) { let yt = 118; while (ins(u, yt + 4, 12) && yt < 185) yt++; for (let y = 118; y <= yt; y++) P(u, y, 192, y % 9 === 4 ? 'temple_stone' : 'ember_channel', EMB); P(u, yt + 1, 192, 'temple_stone'); P(u, 117, 192, 'temple_stone'); }

// =====================================================================
// 3. Le porche, qui habille la coque de la porte, et le soleil de braise pose dessus
// =====================================================================
const PH = 16, PZ = 211;
for (let u = 8; u <= PH + 1; u++) for (let z = 200; z <= PZ + 1; z++) for (let y = 110; y <= 142; y++) {
  const plinth = y <= 115;
  if (!plinth && (u > PH || z > PZ)) continue;
  if (u < 10 && z < 210) continue;
  const x = CX + u, corner = (u === PH || u === 10) && z === PZ || u === PH && (z === 200 || z === 205);
  let m = plinth ? slate(x, y, z) : y <= 118 ? 'polished_rift_slate' : y === 119 || y === 131 ? 'temple_stone' : corner ? 'temple_stone' : brick(x, y, z);
  P(u, y, z, m);
}
// pilastres canneles contre la coque
for (const u of [8, 9]) for (let y = 113; y <= 142; y++) P(u, y, 210, y <= 119 ? 'polished_rift_slate' : y === 120 ? 'temple_pillar_base' : y >= 141 ? 'temple_pillar_capital' : 'temple_pillar', y > 120 && y < 141 ? { axis: 'y' } : {});
// saignee de braise dans la face de chaque jambage, et sur ses flancs
for (let y = 121; y <= 139; y++) { if (y === 131) continue; for (const u of [12, 13, 14]) D(u, y, PZ); P(13, y, PZ - 1, 'ember_channel', EMB); P(12, y, PZ - 1, 'temple_tiles'); P(14, y, PZ - 1, 'temple_tiles'); }
P(13, 140, PZ, 'temple_medallion');
for (let y = 121; y <= 139; y++) for (const z of [202, 203, 207, 208]) { if (y === 131) continue; D(PH, y, z); P(PH - 1, y, z, 'temple_tiles'); }
// bandeau au-dessus de la porte (demi-soleil)
for (let u = 0; u <= 7; u++) for (let y = 137; y <= 142; y++) {
  const r2 = u * u + (y - 138) * (y - 138);
  const m = y === 142 ? 'temple_stone' : r2 <= 1 ? (u === 0 && y === 138 ? 'temple_carved_brass' : 'temple_stone') : (r2 >= 7 && r2 <= 13) ? 'ember_channel' : brick(CX + u, y, 210);
  if (y === 137) P(u, y, 210, 'temple_stone_stairs', st('north', 'top')); else P(u, y, 210, m, m === 'ember_channel' ? EMB : {});
}
// entablement
for (let u = 0; u <= PH + 1; u++) for (let z = 200; z <= PZ + 1; z++) {
  const out = u === PH + 1 || z === PZ + 1;
  if (!out) { P(u, 143, z, 'temple_stone'); for (let y = 144; y <= 146; y++) { const face = z === PZ || u === PH; let m = brick(CX + u, y, z); if (face && y === 145) { const q = z === PZ ? u : z; m = q % 4 === 0 ? 'temple_medallion' : q % 4 === 2 ? 'temple_panel' : m; } if (z === PZ && y === 145 && u === 0) m = 'temple_carved_brass'; P(u, y, z, m); } }
  P(u, 147, z, 'temple_stone');
  if (out) { if (z === PZ + 1 && u <= PH) P(u, 146, z, 'temple_stone_stairs', st('north', 'top')); else if (u === PH + 1 && z <= PZ) P(u, 146, z, 'temple_stone_stairs', st('west', 'top')); }
}
for (const z of [201, 211]) { P(PH, 148, z, 'temple_stone'); P(PH, 149, z, 'temple_pillar_base'); P(PH, 150, z, 'ember_brazier', EMB); }
// le soleil de braise : un disque dresse sur le porche, devant le noir de la niche
const SY = 161, SZ = 206;
for (let u = 0; u <= 9; u++) for (let z = 203; z <= 209; z++) { const d = Math.max(u - 5, Math.abs(z - SZ)); if (d <= 3) P(u, 148, z, d === 3 ? 'temple_stone' : brick(CX + u, 148, z)); if (d <= 2) P(u, 149, z, 'temple_stone'); }
for (let u = 0; u <= 13; u++) for (let dy = -13; dy <= 13; dy++) {
  const y = SY + dy, r = Math.hypot(u, dy), a = Math.atan2(dy, u), A = ((a / (Math.PI / 4)) % 1 + 1) % 1, off = Math.min(A, 1 - A) * (Math.PI / 4) * r, x = CX + u;
  if (y < 149) continue;
  if (r < 1.3) { for (const z of [SZ - 1, SZ, SZ + 1, SZ + 2]) P(u, y, z, 'amber_crystal_block'); }
  else if (r < 2.4) { P(u, y, SZ, 'temple_stone'); P(u, y, SZ - 1, 'temple_stone'); P(u, y, SZ + 1, (u === 0 || dy === 0) ? 'temple_brass_plate' : 'temple_carved_brass'); }
  else if (r < 3.7) { for (const z of [SZ - 1, SZ, SZ + 1]) P(u, y, z, 'temple_stone'); }
  else if (r < 7.6) { P(u, y, SZ - 1, brick(x, y + 20, SZ)); P(u, y, SZ, off < .6 ? 'ember_channel' : 'temple_panel', EMB); if (off < .6 && r > 6.5) P(u, y, SZ + 1, 'temple_stone'); }
  else if (r < 9.6) { for (const z of [SZ - 1, SZ, SZ + 1]) P(u, y, z, r < 8.5 || off < .6 ? 'temple_stone' : brick(x, y + 20, z)); if (off < .6 && r >= 8.5) P(u, y, SZ + 1, 'temple_brass_plate'); }
  else { const k = Math.round(a / (Math.PI / 4)), da = a - k * Math.PI / 4, L = k % 2 ? 12.4 : 14, perp = Math.abs(r * Math.sin(da)), w = 2.7 * (L - r) / (L - 9.6); if (r < L && perp <= w) { P(u, y, SZ, perp < .6 ? 'temple_stone' : brick(x, y + 20, SZ)); if (perp < w - 1) P(u, y, SZ - 1, brick(x, y + 20, SZ)); } }
}
// epaules qui calent le disque
for (let u = 8; u <= 14; u++) for (let y = 148; y <= 148 + (14 - u); y++) for (const z of [SZ - 1, SZ, SZ + 1]) P(u, y, z, y === 148 + (14 - u) ? 'temple_stone' : brick(CX + u, y + 20, z));

// =====================================================================
// 4. Les deux tours-torches
// =====================================================================
const UC = 41, BZ = 204, RIM = 174;
function pylon(s) {
  const px = (du, y, z, n, p) => put(CX + s * (UC + du), y, z, n, s < 0 ? flip(p) : p);
  const dx = (du, y, z) => del(CX + s * (UC + du), y, z);
  for (let y = 110; y <= 164; y++) {
    let hw, zf;
    if (y < 117) { hw = 8; zf = 213; } else if (y < 120) { hw = 7; zf = 212; } else { const q = Math.min(2, Math.floor((y - 120) / 15)); hw = 6 - q; zf = 211 - q; }
    const course = y === 119 || y === 134 || y === 149 || y === 164;
    for (let du = -hw; du <= hw; du++) for (let z = 200; z <= zf; z++) {
      const a = Math.abs(du), x = CX + s * (UC + du);
      if (a === hw && z === zf && y >= 120 && !course) { dx(du, y, z); continue; }                       // pan coupe
      let m;
      if (y < 120) m = slate(x, y, z);
      else if (course) m = 'temple_stone';
      else if (y < 128) m = h3(x, y, z) < (128 - y) / 8 ? slate(x, y, z) : brick(x, y, z);
      else m = brick(x, y, z);
      if (y >= 120 && !course) {
        if (z === zf && a <= hw - 2) { if (a === 0) { dx(du, y, z); px(du, y, zf - 1, 'ember_channel', EMB); continue; } if (a <= hw - 3) { dx(du, y, z); px(du, y, zf - 1, 'temple_tiles'); continue; } m = 'temple_stone'; }
        if (a === hw && z > 201 && z < zf - 1 && (z - 201) % 3 !== 0) { dx(du, y, z); px(du - Math.sign(du), y, z, 'temple_tiles'); continue; }   // cotes creuses
      }
      px(du, y, z, m);
    }
    if (course && y > 119) for (let du = -hw - 1; du <= hw + 1; du++) for (let z = 200; z <= zf + 1; z++) if (Math.abs(du) === hw + 1 || z === zf + 1) { if (Math.abs(du) === hw + 1 && z === zf + 1) continue; px(du, y, z, 'temple_stone_slab', slab('top')); }
  }
  // la vasque : un evasement rond en encorbellement
  for (let y = 165; y <= RIM; y++) {
    const r = y <= 166 ? 5.7 : y <= 168 ? 7.3 : y <= 171 ? 8.7 : 9.7, inner = y >= 172 ? 8.2 : -1;
    for (let du = -10; du <= 10; du++) for (let z = BZ - 10; z <= BZ + 10; z++) {
      const d = Math.hypot(du, z - BZ), x = CX + s * (UC + du); if (d > r) continue;
      if (d <= inner) { if (y === 172) px(du, y, z, h3(x, y, z) < .8 ? 'ember_channel' : 'abyss_stone', EMB); else dx(du, y, z); continue; }
      const outer = d > r - 1.1;
      let m = y === RIM ? (Math.round(Math.atan2(z - BZ, du) * 8 / Math.PI + 16) % 4 === 0 ? 'temple_brass_plate' : 'temple_stone') : (y === 171) ? 'temple_stone' : (y >= 172 && outer && Math.round(Math.atan2(z - BZ, du) * 8 / Math.PI + 16) % 4 === 2) ? 'ember_channel' : brick(x, y + 30, z);
      px(du, y, z, m, EMB);
    }
  }
  // le tas de braises
  for (let du = -8; du <= 8; du++) for (let z = BZ - 8; z <= BZ + 8; z++) {
    const d = Math.hypot(du, z - BZ), x = CX + s * (UC + du), hh = Math.round((1 - d / 7.5) * 5.5 + h3(x, 1, z) * 1.2 - .4);
    if (d > 7.6) continue;
    for (let i = 0; i < hh; i++) px(du, 173 + i, z, h3(x, i, z) < .82 ? 'ember_channel' : 'cracked_abyss_stone', EMB);
    if (h3(x, 9, z) < .42) px(du, 173 + Math.max(0, hh), z, 'ember_brazier', EMB);
  }
}
pylon(1); pylon(-1);

// =====================================================================
// 5. Le grand foyer du sommet
// =====================================================================
const HZ = 201, HY = 197;
// console en encorbellement sous la vasque, puis la vasque
for (let y = 186; y <= HY + 6; y++) {
  const r = y <= 192 ? 3.6 : y === 193 ? 4.6 : y === 194 ? 6.2 : y === 195 ? 7.8 : y === 196 ? 9.2 : y === 197 ? 10.3 : 11.2, inner = y >= HY + 4 ? 9.6 : -1;
  for (let u = 0; u <= 12; u++) for (let z = HZ - 12; z <= HZ + 12; z++) {
    const d = Math.hypot(u, z - HZ); if (d > r) continue; const x = CX + u;
    if (d <= inner) { if (y === HY + 4) P(u, y, z, h3(x, y, z) < .85 ? 'ember_channel' : 'abyss_stone', EMB); else D(u, y, z); continue; }
    const outer = d > r - 1.2;
    const rib = Math.round(Math.atan2(z - HZ, u) * 12 / Math.PI + 24) % 3 === 0;
    let m = y === HY + 6 ? (Math.round(Math.atan2(z - HZ, u) * 12 / Math.PI + 24) % 4 === 0 ? 'temple_brass_plate' : 'temple_stone') : (y === 197 || y === 198) ? 'temple_stone' : (y >= 193 && y <= 196 && outer) ? (rib ? 'ember_channel' : 'temple_stone') : y <= 192 && (y === 189 || u === 3 && Math.abs(z - HZ) <= 1 || u <= 1 && z - HZ === 3) ? 'temple_stone' : (y >= 199 && outer && Math.round(Math.atan2(z - HZ, u) * 12 / Math.PI + 24) % 4 === 2) ? 'ember_channel' : brick(x, y + 30, z);
    P(u, y, z, m, EMB);
  }
}
for (let u = 0; u <= 9; u++) for (let z = HZ - 9; z <= HZ + 9; z++) {
  const d = Math.hypot(u, z - HZ), x = CX + u, hh = Math.round((1 - d / 9) * 7 + h3(x, 2, z) * 1.3 - .5); if (d > 9.2) continue;
  for (let i = 0; i < hh; i++) P(u, HY + 5 + i, z, h3(x, i, z) < .85 ? 'ember_channel' : 'cracked_abyss_stone', EMB);
  if (h3(x, 8, z) < .45) P(u, HY + 5 + Math.max(0, hh), z, 'ember_brazier', EMB);
}
// quatre langues de pierre autour de la vasque
for (const sz of [1, -1]) for (let i = 0; i <= 9; i++) {
  const rr = i <= 2 ? 11.6 : 11.6 - (i - 2) * .55, u = Math.round(rr * .7071), z = HZ + sz * Math.round(rr * .7071), y = HY + 4 + i;
  for (const [a, b] of [[0, 0], [1, 0], [0, 1], [1, 1]]) { if (i > 6 && (a || b)) continue; P(u - a, y, z - b * sz, i === 9 ? 'temple_brass_plate' : i % 3 === 2 ? 'temple_stone' : brick(CX + u, y + 30, z)); }
}
// assise arriere : le foyer s'appuie sur le sommet
for (let y = 186; y <= 197; y++) { const hw = 8 - Math.floor((y - 186) / 3); for (let u = 0; u <= hw; u++) for (let z = 190; z <= 199; z++) P(u, y, z, (y - 186) % 3 === 2 || u === hw ? 'temple_stone' : brick(CX + u, y + 30, z)); }

// =====================================================================
// 6. Les deux eperons rocheux et leurs cascades (celui de droite cache la grotte)
// =====================================================================
const OC = 56;
function spur(s) {
  const sTop = z => z <= 204 ? 136 : z <= 208 ? 131 : z <= 212 ? 126 : z <= 214 ? 123 : 120;
  const hAt = (u, z, x) => { const a = Math.abs(u - OC); const base = z <= 216 ? sTop(z) + 1.5 : 119 - (z - 216) * 2.2; return base - Math.pow(Math.max(0, a - 4), 1.35) * .75 + (fbm(x / 5, z / 5, 70) - .5) * 5; };
  for (let u = OC - 14; u <= OC + 14; u++) for (let z = 200; z <= 220; z++) {
    const x = CX + s * u, a = Math.abs(u - OC), stream = a <= 1 && z <= 216, top = Math.round(stream ? sTop(z) : hAt(u, z, x));
    for (let y = 110; y <= top; y++) {
      if (s > 0) {
        if (z === 216 && x >= 250 && x <= 259 && y >= 113 && y <= 116) continue;      // couloir sec derriere le rideau d'eau
        if (z >= 215 && z <= 217 && x >= 259 && x <= 261 && y >= 113) continue;        // acces depuis la berge
      }
      if (z >= 217 && a <= 2 && y >= 113) continue;                                    // chute libre du rideau
      if (stream && y === top) { put(x, y, z, 'rift_water', { level: '0' }); continue; }
      putRock(x, y, z);
    }
    if (stream) { const nxt = sTop(z + 1); for (let y = nxt + 1; y < top; y++) if (z < 216) put(x, y, z + 1, 'rift_water', { level: '0' }); }
  }
  // le rideau d'eau
  for (let u = OC - 2; u <= OC + 2; u++) for (let y = 113; y <= 120; y++) put(CX + s * u, y, 217, 'rift_water', { level: '0' });
  for (let u = OC - 2; u <= OC + 2; u++) put(CX + s * u, 120, 216, 'rift_water', { level: '0' });
  if (s > 0) for (let x = 250; x <= 258; x++) { put(x, 112, 216, 'cobbled_rift_slate'); put(x, 111, 216, 'riftstone'); }
  // la bouche de pierre d'ou sort l'eau
  for (let u = OC - 3; u <= OC + 3; u++) for (let y = 134; y <= 142; y++) for (let z = 199; z <= 203; z++) {
    const x = CX + s * u, a = Math.abs(u - OC), hole = a <= 1 && y >= 136 && y <= 139;
    if (z > 201 && !(y <= 135 && a <= 2)) { if (y > 135 || a > 2) continue; }
    if (hole) { if (z === 199) put(x, y, z, 'abyss_stone'); else if (y === 136) put(x, y, z, 'rift_water', { level: '0' }); else del(x, y, z); continue; }
    if (z <= 201) put(x, y, z, y === 142 || y === 135 ? 'temple_stone' : a === 3 ? 'temple_pillar' : a === 2 ? 'temple_stone' : y === 141 ? 'temple_carved_brass' : brick(x, y, z), a === 3 && y < 142 && y > 135 ? { axis: 'y' } : {});
    else put(x, y, z, a <= 1 && y === 135 ? 'temple_stone' : 'temple_stone');
  }
  for (let u = OC - 1; u <= OC + 1; u++) { for (const z of [202, 203]) put(CX + s * u, 136, z, 'rift_water', { level: '0' }); for (let y = 133; y <= 136; y++) put(CX + s * u, y, 204, 'rift_water', { level: '0' }); }
}
spur(1); spur(-1);

// =====================================================================
// 7. Quais, joues de l'escalier, chaussee et rond de braise sur l'eau
// =====================================================================
// quais entre le porche et les tours
for (let u = 22; u <= 33; u++) for (let z = 200; z <= 207; z++) {
  const hi = z <= 203 ? 113 : 112;
  for (let y = 110; y <= hi; y++) P(u, y, z, y === hi ? ((u + z) % 3 === 0 ? 'temple_tiles' : 'temple_paving') : slate(CX + u, y, z));
}
for (let u = 22; u <= 33; u++) P(u, 113, 204, 'temple_stone_stairs', st('north'));
P(28, 113, 206, 'polished_rift_slate'); P(28, 114, 206, 'temple_pillar_base'); P(28, 115, 206, 'ember_brazier', EMB);
// joues de l'escalier
for (let z = 212; z <= 218; z++) for (const u of [8, 9]) {
  const top = z <= 216 ? Math.min(121, 120 - (z - 210)) + 1 : 115;
  for (let y = 110; y <= top; y++) P(u, y, z, y === top ? 'temple_stone' : y >= top - 1 ? brick(CX + u, y, z) : slate(CX + u, y, z));
}
for (const u of [8, 9]) { P(u, 116, 218, 'temple_stone'); }
P(8, 117, 218, 'ember_brazier', EMB); P(9, 117, 218, 'ember_brazier', EMB);
// chaussee
const PZc = 231, PR = 10;
const deck = (u, z) => {
  const a = Math.abs(u), d = Math.hypot(u, z - PZc);
  if (d <= PR + .3) {
    if (d < 1) return 'temple_carved_brass'; if (d < 2.3) return 'temple_medallion'; if (d < 3.4) return 'temple_stone';
    if (d >= 6.6 && d < 7.7) return 'ember_channel';
    if (d > PR - .9) return 'polished_rift_slate';
    const an = Math.atan2(z - PZc, u), A = ((an / (Math.PI / 4)) % 1 + 1) % 1; if (d >= 3.4 && d < 6.6 && Math.min(A, 1 - A) * (Math.PI / 4) * d < .55) return 'ember_channel';
    return (Math.floor(d) % 2) ? 'temple_paving' : 'temple_tiles';
  }
  if (a > 6) return null;
  if (a === 6) return 'polished_rift_slate'; if (a === 5) return 'ember_channel'; if (a === 4) return 'temple_tiles';
  return (z % 6 === 0) ? 'temple_tiles' : (a === 0 && z % 6 === 3) ? 'temple_medallion' : 'temple_paving';
};
for (let z = 217; z <= 246; z++) for (let u = 0; u <= PR + 1; u++) {
  const m = deck(u, z); if (!m) continue;
  P(u, 112, z, m, m === 'ember_channel' ? EMB : {});
  for (let y = 110; y <= 111; y++) P(u, y, z, slate(CX + u, y, z));
  for (let y = 113; y <= 118; y++) D(u, y, z);
}
// bornes a brasero le long de la chaussee
for (const z of [220, 243]) for (const u of [6]) { P(u, 113, z, 'rift_slate_bricks'); P(u, 114, z, 'temple_pillar_base'); P(u, 115, z, 'ember_brazier', EMB); }
for (const [u, z] of [[7, PZc - 7], [7, PZc + 7]]) { P(u, 113, z, 'rift_slate_bricks'); P(u, 114, z, 'temple_pillar', { axis: 'y' }); P(u, 115, z, 'temple_pillar_capital'); P(u, 116, z, 'ember_brazier', EMB); }

// deux torcheres plantees dans le bassin
for (let du = -1; du <= 1; du++) for (let dz = -1; dz <= 1; dz++) for (let y = 110; y <= 112; y++) P(21 + du, y, 225 + dz, y === 112 && (du || dz) ? 'polished_rift_slate' : slate(CX + 21 + du, y, 225 + dz));
P(21, 113, 225, 'temple_pillar_base'); for (let y = 114; y <= 117; y++) P(21, y, 225, 'temple_pillar', { axis: 'y' }); P(21, 118, 225, 'temple_pillar_capital'); P(21, 119, 225, 'ember_brazier', EMB);

// =====================================================================
// 8. La vie reprend : herbe, mousse, lierre, arbres
// =====================================================================
const solid = (x, y, z) => { const n = cur(x, y, z); return n && !/water|ivy|grass$|leaves|brazier/.test(n); };
function tree(x, y, z, hgt, sd) {
  for (let i = 0; i < hgt; i++) put(x, y + i, z, 'rift_log', { axis: 'y' });
  for (let a = -3; a <= 3; a++) for (let b = -2; b <= 3; b++) for (let c = -3; c <= 3; c++) { const d = Math.hypot(a, b * 1.25, c) + h3(x + a, y + b, z + c + sd) * 1.1; if (d < 3.1 && !cur(x + a, y + hgt - 1 + b, z + c)) put(x + a, y + hgt - 1 + b, z + c, 'rift_leaves'); }
}
const trees = [];
for (const k of natural) {
  const z = k % 256, y = ((k - z) / 256) % 256, x = Math.floor(k / 65536);
  if (!cur(x, y, z) || !/riftstone$|rift_slate$|banded_stone$/.test(cur(x, y, z))) continue;
  const above = cur(x, y + 1, z), r = h3(x, y, z + 31);
  if (!above && y > 113) {
    let open = true; for (let i = 2; i <= 5; i++) if (cur(x, y + i, z)) open = false;
    if (open) { put(x, y, z, 'rift_grass_block'); if (r < .16) put(x, y + 1, z, r < .13 ? 'rift_short_grass' : 'tall_rift_grass'); if (r > .965 && z >= 202 && Math.abs(x - CX) > 62) trees.push([x, y + 1, z]); }
    else if (r < .6) put(x, y, z, 'rift_moss_block');
  } else if (y <= 114 && r < .5) put(x, y, z, 'mossy_riftstone');
}
trees.forEach(([x, y, z], i) => { if (i % 2 === 0) tree(x, y, z, 3 + (i % 3), i); });
// lierre qui pend sur la maconnerie et la roche (faces sud)
for (let x = 120; x <= 272; x++) for (let z = 199; z <= 214; z++) {
  if (h3(x, 7, z) > .1) continue;
  for (let y = 190; y >= 116; y--) {
    if (cur(x, y, z) || !solid(x, y, z - 1) || !solid(x, y + 1, z - 1) || cur(x, y + 1, z)) continue;
    const n = cur(x, y, z - 1); if (/ember|brass|medallion|crystal|pillar/.test(n)) continue;
    const len = 2 + Math.floor(h3(x, y, z) * 6);
    for (let i = 0; i < len; i++) { if (cur(x, y - i, z) || !solid(x, y - i, z - 1)) break; put(x, y - i, z, 'rift_ivy', { north: 'true' }); }
    y -= 14;
  }
}

};
