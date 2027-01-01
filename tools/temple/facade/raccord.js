// Joins of the facade with the island (1 January 2027, the team's captures). vierge.js clears a clean rectangle in front of the mountain
// (x 118 to 274, z 200 to 218): outside the two rocky spurs it left a pit with sheer walls, a blade of stone along the basin and, to the
// west, a strip of grass hanging over the void. Here the ground between spur, mountain and hill is stretched like a sheet from what
// surrounds it: the pits are filled, the blades lowered, the coast gets its rock back. Called by ../facade.js after atre.js.
'use strict';
module.exports = function raccord(g) {
  const OX = 96, OZ = 120, CX = 196, GY = 112, Z0 = 200, Z1 = 231, U0 = 60, U1 = 92, OC = 56;
  const at = (x, y, z) => g.name(x - OX, y, z - OZ);
  const put = (x, y, z, q, p) => !g.prot(x - OX, y, z - OZ) && g.set(x - OX, y, z - OZ, q ? 'therift:' + q : null, p || {});
  const soft = /log|leaves|wood|grass$|flower|mushroom|fern|carpet|ivy|roots|berry|bulb|cluster|lichen|sprouts/, water = /water/;
  const h3 = (x, y, z) => { let h = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 506952113); h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
  const vn = (x, z, s) => { const a = Math.floor(x), b = Math.floor(z), f = (t) => t * t * (3 - 2 * t), u = f(x - a), v = f(z - b); return (h3(a, b, s) * (1 - u) + h3(a + 1, b, s) * u) * (1 - v) + (h3(a, b + 1, s) * (1 - u) + h3(a + 1, b + 1, s) * u) * v; };
  const solid = (x, y, z) => { const n = at(x, y, z); return n && !soft.test(n) && !water.test(n); };
  const top = (x, z) => { let y = 200; while (y >= 0 && !solid(x, y, z)) y--; return y; };
  const low = (x, z) => { let y = 0; while (y < 200 && !solid(x, y, z)) y++; return y; };
  const rock = (x, y, z) => { const r = h3(x, y, z), b = Math.floor(y + 3 * vn(x / 19, z / 9, 40) + .5) % 13; return b === 0 ? 'rift_slate' : b === 6 && r < .5 ? 'mauve_banded_stone' : r < .12 ? 'cobbled_riftstone' : r < .24 ? 'mossy_riftstone' : 'riftstone'; };
  const S = [[1, 0], [-1, 0], [0, 1], [0, -1]];
  let n = 0;
  for (const e of [-1, 1]) {
    // the stream kept spilling over the outer side of the spur, towards the pit: that side now holds the water
    const sTop = (z) => z <= 204 ? 136 : z <= 208 ? 131 : z <= 212 ? 126 : z <= 214 ? 123 : 120;
    for (let z = 204; z <= 215; z++) for (let y = sTop(z) - 2; y <= sTop(z - 1); y++) { const x = CX + e * (OC + 2); if (!solid(x, y, z)) { put(x, y, z, y === sTop(z - 1) && !at(x, y + 1, z) ? 'rift_grass_block' : rock(x, y, z)); n++; } }
    const k = (u, z) => u * 512 + z, M = new Map(), B = new Map();
    // west, the island stops here: the coast goes from the flank of the mountain to the hill
    const coast = (z) => 80 + (z - 200) * .42 + (vn(z / 5, 3, 160) - .5) * 4;
    for (let u = U0 - 1; u <= U1 + 1; u++) for (let z = Z0; z <= Z1 + 1; z++) {
      const x = CX + e * u, t = top(x, z), empty = t < 0;
      const wet = !empty && (water.test(at(x, t + 1, z) || '') || water.test(at(x, GY, z) || '') && t < GY) && u < 70;
      const fixed = wet || u < U0 || u > U1 || z > Z1 || u < 66 && z < 212 || e > 0 && u <= 66 && z <= 218;     // spur, access to the secret cave
      if (empty && !(e < 0 && z <= 219 && u <= coast(z))) continue;
      if (fixed) { if (!empty) B.set(k(u, z), [wet ? GY : t, low(x, z)]); } else M.set(k(u, z), { u, z, x, t, b: empty ? 200 : low(x, z), h: empty ? 118 : t, l: empty ? 104 : Math.min(low(x, z), 104) });
    }
    // against the mountain the ground climbs towards its top
    const wall = (u) => 127 + Math.min(10, Math.max(0, u - 64) * .7) + (vn(u / 4, 9, 161) - .5) * 3;
    for (let i = 0; i < 900; i++) for (const c of M.values()) {
      let s = 0, q = 0, l = 0;
      for (const [a, b] of S) { const key = k(c.u + a, c.z + b), m = M.get(key), f = B.get(key); if (m) { s += m.h; l += m.l; q++; } else if (f) { s += f[0]; l += Math.min(110, f[1]); q++; } else if (c.z + b < Z0) { s += wall(c.u); l += 106; q++; } }
      if (!q) continue;
      // inside: free sheet; towards the outer limits, more and more held by the ground that was there
      const hold = c.t < 0 ? 0 : Math.max(0, (c.z - 222) / 10, (c.u - 83) / 9); c.h = s / q * (1 - hold) + c.t * hold; c.l = l / q;
    }
    const H = new Map();
    for (const c of M.values()) { const d = Math.min(1, (c.z - 199) / 4) * (c.z < 226 && c.u < 88 ? 1 : .3); H.set(k(c.u, c.z), Math.round(c.h + (vn(c.x / 5, c.z / 5, 162) - .5) * 3.4 * d + (vn(c.x / 2.3, c.z / 2.3, 163) - .5) * 1.4 * d)); }
    const hAt = (u, z) => H.get(k(u, z)) ?? (B.get(k(u, z)) || [null])[0];
    // no lone column nor lone hole
    for (let i = 0; i < 3; i++) for (const c of M.values()) { const v = S.map(([a, b]) => hAt(c.u + a, c.z + b)).filter((y) => y !== null).sort((a, b) => a - b), h = H.get(k(c.u, c.z)); if (v.length < 3) continue; if (h > v[v.length - 2] + 1) H.set(k(c.u, c.z), v[v.length - 2] + 1); else if (h < v[1] - 1) H.set(k(c.u, c.z), v[1] - 1); }
    // whole trees that stood in the reworked ground go away
    const touched = [...M.values()].filter((c) => H.get(k(c.u, c.z)) !== c.t || c.t < 0);
    { const gone = new Set(), id = (x, y, z) => (x * 512 + y) * 512 + z, q = [];
      for (const c of touched) for (let y = Math.max(GY, Math.min(c.t, H.get(k(c.u, c.z)))); y <= 160; y++) if (/_log$/.test(at(c.x, y, c.z) || '')) q.push([c.x, y, c.z]);
      for (let i = 0; i < q.length; i++) { const [x, y, z] = q[i]; if (gone.has(id(x, y, z))) continue; gone.add(id(x, y, z)); for (let a = -1; a <= 1; a++) for (let b = -1; b <= 1; b++) for (let d = -1; d <= 1; d++) if (/_log$/.test(at(x + a, y + b, z + d) || '')) q.push([x + a, y + b, z + d]); }
      // crowns that touch go together: no tree cut in half
      const leaf = new Set(), all = [...gone];
      for (let i = 0; i < all.length; i++) { const v = all[i], X = Math.floor(v / 262144), Y = Math.floor(v / 512) % 512, Z = v % 512; for (let a = -8; a <= 8; a++) for (let b = -8; b <= 8; b++) for (let d = -8; d <= 8; d++) { const m = at(X + a, Y + b, Z + d) || '', j = id(X + a, Y + b, Z + d); if (/_leaves$/.test(m)) { if (b >= -2 && Math.hypot(a, b, d) <= 4.3) leaf.add(j); } else if (/_log$/.test(m) && !gone.has(j) && Z + d <= 226 && Math.abs(X + a - CX) >= U0 - 5) { gone.add(j); all.push(j); } } }
      for (const v of leaf) put(Math.floor(v / 262144), Math.floor(v / 512) % 512, v % 512, null);
      for (const v of gone) put(Math.floor(v / 262144), Math.floor(v / 512) % 512, v % 512, null); }
    for (const c of touched) {
      const h = H.get(k(c.u, c.z)), { x, z } = c, slope = Math.max(...S.map(([a, b]) => { const y = hAt(c.u + a, c.z + b); return y === null ? 0 : Math.abs(h - y); }));
      const grass = slope <= 2 || slope === 3 && h3(x, 1, z) < .5, l = Math.min(Math.round(c.l + (vn(x / 3, z / 3, 164) - .5) * 5), h - 3);
      for (let y = h + 1; y <= 160; y++) { const m = at(x, y, z); if (!m) continue; if (z <= 211 && solid(x, y, z) && y > c.h + 1 && z <= 209 && c.u <= 78) break; put(x, y, z, null); n++; }      // the cliff above stays
      for (let y = Math.min(l, c.b); y <= h; y++) {
        if (y < l && !at(x, y, z)) continue;
        if (y > h - 4 || !solid(x, y, z) || /grass_block|moss/.test(at(x, y, z))) { put(x, y, z, grass ? y === h ? (h3(x, 5, z) < .06 ? 'mossy_riftstone' : 'rift_grass_block') : y > h - 3 ? 'rift_dirt' : rock(x, y, z) : rock(x, y, z)); n++; }
      }
      if (grass && !at(x, h + 1, z) && at(x, h, z) === 'therift:rift_grass_block' && h3(x, 2, z) < .17) put(x, h + 1, z, 'rift_short_grass');
    }
    // plants around that lost their hold
    for (let u = U0 - 4; u <= U1 + 3; u++) for (let z = Z0 - 1; z <= Z1 + 3; z++) for (let y = 165; y > GY; y--) { const x = CX + e * u, m = at(x, y, z); if (!m || !soft.test(m) || /log|leaves|wood/.test(m)) continue; const s = (a, b, c) => solid(x + a, y + b, z + c); if (/ivy/.test(m) ? !(S.some(([a, b]) => s(a, 0, b))) : /roots/.test(m) ? !at(x, y + 1, z) : !s(0, -1, 0)) put(x, y, z, null); }
    // three trees on the new slope
    const spots = [...M.values()].filter((c) => c.z >= 206 && c.z <= 224 && c.u >= 68 && c.u <= 78 && at(c.x, H.get(k(c.u, c.z)), c.z) === 'therift:rift_grass_block').sort((a, b) => h3(a.x, 7, a.z) - h3(b.x, 7, b.z)), done = [];
    for (const c of spots) { if (done.length === 3) break; if (done.some((d) => Math.hypot(d.x - c.x, d.z - c.z) < 8)) continue; const y = H.get(k(c.u, c.z)) + 1, hgt = 4 + done.length % 2; let free = true; for (let a = -3; a <= 3 && free; a++) for (let b = -3; b <= 3 && free; b++) for (let j = hgt - 2; j < hgt + 3; j++) if (at(c.x + a, y + j, c.z + b)) { free = false; break; } if (!free) continue; done.push(c);
      for (let a = -3; a <= 3; a++) for (let j = -2; j <= 3; j++) for (let b = -3; b <= 3; b++) if (Math.hypot(a, j * 1.25, b) + h3(c.x + a, y + j, c.z + b) * 1.1 < 3.1) put(c.x + a, y + hgt - 1 + j, c.z + b, 'rift_leaves', { distance: '1', persistent: 'false', waterlogged: 'false' });
      for (let j = 0; j < hgt; j++) put(c.x, y + j, c.z, 'rift_log', { axis: 'y' }); }
  }
  return n;
};
