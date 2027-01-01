// The town and the airship redrawn (31 December 2026, the team's choice): only two states, the ruin and the repaired one. The drawings are in refonte/:
// ruine.bin.gz    cells of the island to change, at the very end of make_island.js   (earlier block, wanted block)
// repare.bin.gz   from this ruin to the entirely repaired town, split by quarter in niveaux.js
// places.json     beds and workstations of each quarter, lone houses
// Same format as village/levels: palette, then [x, y, z, before, after] in the island.
'use strict';
const fs=require('fs'),zlib=require('zlib'),DIR=__dirname+'/refonte/';
const etat=s=>{const m=/^([^[]+)(?:\[(.*)\])?$/.exec(s);return[m[1],Object.fromEntries((m[2]||'').split(',').filter(Boolean).map(e=>e.split('=')))]};
const lireTout=f=>{const b=zlib.gunzipSync(fs.readFileSync(f)),pal=[],T=[];let p=0;const i=()=>(p+=4,b.readInt32BE(p-4)),s=()=>(p+=2,b.readInt16BE(p-2));
 for(let k=i();k>0;k--){const l=b.readUInt16BE(p);p+=2;pal.push(b.toString('utf8',p,p+l));p+=l}for(let k=i();k>0;k--){const x=s(),y=s(),z=s(),a=s(),c=s();T.push([x,y,z,a<0?'':pal[a],c<0?'':pal[c]])}const E=[];for(let k=i();k>0;k--){const x=s(),y=s(),z=s();E.push([x,y,z,pal[s()]])}return[T,E]},lire=f=>lireTout(f)[0],echafaud=f=>lireTout(f)[1];
/** cells: [x, y, z, before, after]; '' = air. echafaud: [x, y, z, block]. */
const ecrire=(f,T,echafaud=[])=>{const pal=[],ix=new Map(),st=s=>{if(!s)return-1;if(!ix.has(s)){ix.set(s,pal.length);pal.push(s)}return ix.get(s)},l=T.map(c=>[c[0],c[1],c[2],st(c[3]),st(c[4])]),e=echafaud.map(c=>[c[0],c[1],c[2],st(c[3])]);
 const u16=v=>{const b=Buffer.alloc(2);b.writeInt16BE(v);return b},i32=v=>{const b=Buffer.alloc(4);b.writeInt32BE(v);return b},B=[i32(pal.length)];for(const s of pal){const b=Buffer.from(s);B.push(u16(b.length),b)}
 B.push(i32(l.length));for(const c of l)B.push(...c.map(u16));B.push(i32(e.length));for(const c of e)B.push(...c.map(u16));const o=zlib.gzipSync(Buffer.concat(B),{level:9});fs.writeFileSync(f,o);return o.length};
/**
 * Places the new ruin on the finished island. A cell that no longer holds the expected block is reported: the script that draws it has moved.
 */
const ruine=({at,put,air})=>{const T=lire(DIR+'ruine.bin.gz'),ecarts=[];for(const[x,y,z,a,b]of T){const n=at(x,y,z)||'';if(n!=etat(a||'air')[0]&&!(n==''&&!a))ecarts.push([x,y,z].join(' ')+' : '+n+' au lieu de '+a);if(b)put(x,y,z,...etat(b));else air(x,y,z)}
 console.log('nouvelle ville :',T.length,'cases'+(ecarts.length?', '+ecarts.length+' a revoir :\n  '+ecarts.slice(0,20).join('\n  '):''))};
module.exports={DIR,etat,lire,echafaud,ecrire,ruine};
