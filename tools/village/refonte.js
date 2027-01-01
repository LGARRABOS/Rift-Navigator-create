// La ville et le dirigeable redessines (31 decembre 2026, choix de Luc) : deux etats seulement, la ruine et le repare. Les dessins sont dans refonte/ :
//   ruine.bin.gz    cases de l'ile a changer, tout a la fin de make_island.js   (bloc d'avant, bloc voulu)
//   repare.bin.gz   de cette ruine a la ville entierement reparee, decoupe par quartier dans niveaux.js
//   places.json     lits et postes de chaque quartier, maisons isolees
// Meme format que village/levels : palette, puis [x, y, z, avant, apres] dans l'ile.
'use strict';
const fs=require('fs'),zlib=require('zlib'),DIR=__dirname+'/refonte/';
const etat=s=>{const m=/^([^[]+)(?:\[(.*)\])?$/.exec(s);return[m[1],Object.fromEntries((m[2]||'').split(',').filter(Boolean).map(e=>e.split('=')))]};
const lireTout=f=>{const b=zlib.gunzipSync(fs.readFileSync(f)),pal=[],T=[];let p=0;const i=()=>(p+=4,b.readInt32BE(p-4)),s=()=>(p+=2,b.readInt16BE(p-2));
 for(let k=i();k>0;k--){const l=b.readUInt16BE(p);p+=2;pal.push(b.toString('utf8',p,p+l));p+=l}for(let k=i();k>0;k--){const x=s(),y=s(),z=s(),a=s(),c=s();T.push([x,y,z,a<0?'':pal[a],c<0?'':pal[c]])}const E=[];for(let k=i();k>0;k--){const x=s(),y=s(),z=s();E.push([x,y,z,pal[s()]])}return[T,E]},lire=f=>lireTout(f)[0],echafaud=f=>lireTout(f)[1];
/** cases : [x, y, z, avant, apres] ; '' = air. echafaud : [x, y, z, bloc]. */
const ecrire=(f,T,echafaud=[])=>{const pal=[],ix=new Map(),st=s=>{if(!s)return-1;if(!ix.has(s)){ix.set(s,pal.length);pal.push(s)}return ix.get(s)},l=T.map(c=>[c[0],c[1],c[2],st(c[3]),st(c[4])]),e=echafaud.map(c=>[c[0],c[1],c[2],st(c[3])]);
 const u16=v=>{const b=Buffer.alloc(2);b.writeInt16BE(v);return b},i32=v=>{const b=Buffer.alloc(4);b.writeInt32BE(v);return b},B=[i32(pal.length)];for(const s of pal){const b=Buffer.from(s);B.push(u16(b.length),b)}
 B.push(i32(l.length));for(const c of l)B.push(...c.map(u16));B.push(i32(e.length));for(const c of e)B.push(...c.map(u16));const o=zlib.gzipSync(Buffer.concat(B),{level:9});fs.writeFileSync(f,o);return o.length};
/** Pose la nouvelle ruine sur l'ile finie. Une case qui ne porte plus le bloc attendu est signalee : le script qui la dessine a bouge. */
const ruine=({at,put,air})=>{const T=lire(DIR+'ruine.bin.gz'),ecarts=[];for(const[x,y,z,a,b]of T){const n=at(x,y,z)||'';if(n!=etat(a||'air')[0]&&!(n==''&&!a))ecarts.push([x,y,z].join(' ')+' : '+n+' au lieu de '+a);if(b)put(x,y,z,...etat(b));else air(x,y,z)}
 console.log('nouvelle ville :',T.length,'cases'+(ecarts.length?', '+ecarts.length+' a revoir :\n  '+ecarts.slice(0,20).join('\n  '):''))};
module.exports={DIR,etat,lire,echafaud,ecrire,ruine};
