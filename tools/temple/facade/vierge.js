// Paroi vierge : l'ancienne facade (le visage du geant, ses bras, ses mains) est effacee, il reste une paroi plate, le bassin,
// la porte et sa voute, l'escalier, la grotte secrete. Appele par ../facade.js avant atre.js.
'use strict';
module.exports = function vierge(g) {
const OX = 96, OZ = 120, CX = 196, FZ = 200, GY = 112, HW = 78, YB = 212, ZB = FZ + 46;
const at = (x, y, z) => g.name(x - OX, y, z - OZ);
const put = (x, y, z, q, p) => !g.prot(x - OX, y, z - OZ) && g.set(x - OX, y, z - OZ, q ? 'therift:' + q : null, p || {});
const mou = /log|leaves|wood|grass$|flower|mushroom|fern|carpet|ivy|roots|berry|bulb|cluster/;
const h3 = (x, z, s) => { let h = (x * 374761393 + z * 668265263 + s * 2147483647) | 0; h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; };
const HT = []; for (let x = CX - HW; x <= CX + HW; x++) { let h = YB; while (h > GY && (!at(x, h, FZ - 2) || mou.test(at(x, h, FZ - 2)))) h--; HT[x - CX + HW] = h; }
const kk = (x, y, z) => (x * 512 + y) * 512 + z, KEEP = new Set();
{ const q = [[CX, 125, FZ + 5]], seen = new Set([kk(CX, 125, FZ + 5)]);
  for (let i = 0; i < q.length; i++) { const [x, y, z] = q[i]; for (const [a, b, c] of [[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]]) { const X = x + a, Y = y + b, Z = z + c; if (Math.abs(X - CX) > 14 || Y < 113 || Y > 142 || Z < FZ - 2 || Z > FZ + 9 || at(X, Y, Z) || seen.has(kk(X, Y, Z))) continue; seen.add(kk(X, Y, Z)); q.push([X, Y, Z]); } }
  for (const [x, y, z] of q) for (let a = -2; a <= 2; a++) for (let b = -2; b <= 2; b++) for (let c = -2; c <= 2; c++) if (z + c <= FZ + 9) KEEP.add(kk(x + a, y + b, z + c)); }
const keep = (x, y, z) => g.prot(x - OX, y, z - OZ) || KEEP.has(kk(x, y, z)) || Math.abs(x - CX) <= 7 && y <= 121 && z <= FZ + 16 || x >= CX + 53 && x <= CX + 59 && y <= GY + 5 && z >= FZ + 5 && z <= FZ + 15;
// vide exterieur derriere le plan : atteint depuis le devant sans passer par la boite de la porte
const ext = new Set(), q = [];
for (let x = CX - HW; x <= CX + HW; x++) for (let y = GY + 1; y <= YB; y++) { if (Math.abs(x - CX) <= 14 && y <= 142) continue; if (!at(x, y, FZ - 1) || mou.test(at(x, y, FZ - 1))) { ext.add(kk(x, y, FZ - 1)); q.push([x, y, FZ - 1]); } }
for (let i = 0; i < q.length; i++) { const [x, y, z] = q[i]; for (const [a, b, c] of [[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,-1]]) { const X = x + a, Y = y + b, Z = z + c; if (X < CX - HW || X > CX + HW || Y <= GY || Y > YB || Z < FZ - 10 || Z >= FZ || (Math.abs(X - CX) <= 14 && Y <= 142) || ext.has(kk(X, Y, Z))) continue; const n = at(X, Y, Z); if (n && !mou.test(n)) continue; ext.add(kk(X, Y, Z)); q.push([X, Y, Z]); } }
let f = 0; for (const [x, y, z] of q) if (y <= HT[x - CX + HW]) { put(x, y, z, 'riftstone'); f++; }
// mur plat a FZ-1 la ou il manque
for (let x = CX - HW; x <= CX + HW; x++) for (let y = GY + 1; y <= HT[x - CX + HW]; y++) for (let z = FZ - 3; z < FZ; z++) { const n = at(x, y, z); if (n && mou.test(n)) put(x, y, z, 'riftstone'); }
// devant : tout est retire, le bassin reprend la place
let c = 0;
for (let x = CX - HW; x <= CX + HW; x++) for (let z = FZ; z <= ZB; z++) {
  const X = Math.abs(x - CX), shore = Math.hypot(X / 60, (z - FZ - 12) / 30) + (h3(x >> 2, z >> 2, 140) - .5) * .08;
  for (let y = GY + 1; y <= YB; y++) { if (keep(x, y, z) || !at(x, y, z)) continue; if (shore <= 1.03 || z <= FZ + 18) { put(x, y, z, null); c++; } }
  if (X <= 7 && z <= FZ + 16) continue; if (x >= CX + 53 && x <= CX + 59 && z >= FZ + 5 && z <= FZ + 15) continue;
  if (shore <= 1) { put(x, GY, z, 'rift_water', { level: '0' }); put(x, GY - 1, z, 'rift_water', { level: '0' }); const n = at(x, GY - 2, z); if (!n || /water/.test(n)) put(x, GY - 2, z, 'riftstone'); }
  else if (z <= FZ + 18 && !at(x, GY, z)) put(x, GY, z, 'rift_grass_block');
}
for (let x = CX - HW; x <= CX + HW; x++) for (let y = GY + 1; y <= YB; y++) for (let z = FZ - 2; z < FZ; z++) { const n = at(x, y, z); if (n && !KEEP.has(kk(x, y, z)) && !/water/.test(n) && !(Math.abs(x - CX) <= 14 && y <= 142)) put(x, y, z, 'riftstone'); }
console.log('facade : paroi vierge, combles', f, 'retires', c, 'hauteur', [-70,-40,-20,0,20,40,70].map(i => HT[i + HW]).join(' '));
};
