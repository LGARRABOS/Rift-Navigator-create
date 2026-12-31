// Corrige le dirigeable deja repare d'un monde joue avec d'anciens plans : data/therift/village/levels/airship_fix_<palier>.bin.gz, meme format que les
// paliers (ancien bloc, bloc voulu). Lu une fois par monde (town/Builder.correct). A relancer apres toute retouche des paliers, puis monter
// TownData.PLAN d'un cran :  node tools/village/correctif.js <dossier des anciens airship_1..3.bin.gz> [autres dossiers plus anciens]
'use strict';
const fs=require('fs'),zlib=require('zlib'),path=require('path'),R=path.join(__dirname,'../..'),V=R+'/src/main/resources/data/therift/village/levels/';
const lit=f=>{const b=zlib.gunzipSync(fs.readFileSync(f)),pal=[],T=[];let p=0;const i=()=>(p+=4,b.readInt32BE(p-4)),s=()=>(p+=2,b.readInt16BE(p-2));for(let k=i();k>0;k--){const l=b.readUInt16BE(p);p+=2;pal.push(b.toString('utf8',p,p+l));p+=l}for(let k=i();k>0;k--){const x=s(),y=s(),z=s(),a=s(),c=s();T.push([x+','+y+','+z,a<0?'':pal[a],c<0?'':pal[c]])}return T};
const paliers=d=>[1,2,3].map(n=>lit(`${d}/airship_${n}.bin.gz`)),neuf=paliers(V),vieux=process.argv.slice(2).map(paliers);
// etat de chaque case a chaque palier (0 : ruine)
const etats=P=>{const m=new Map();P.forEach((T,n)=>T.forEach(([k,a,b])=>{if(!m.has(k))m.set(k,[a,a,a,a]);const e=m.get(k);for(let i=n+1;i<4;i++)e[i]=b}));return m};
const N=etats(neuf),O=vieux.map(etats);
for(const n of[1,2,3]){const pal=[],ix=new Map(),st=s=>{if(!s)return-1;if(!ix.has(s)){ix.set(s,pal.length);pal.push(s)}return ix.get(s)},out=[],vus=new Set();
 for(const o of O)for(const k of new Set([...o.keys(),...N.keys()])){const r=(o.get(k)||N.get(k))[0],a=o.get(k)||[r,r,r,r],b=N.get(k)||[r,r,r,r];if(a.every((v,i)=>v===b[i]))continue;for(const v of new Set(a))if(v!==b[n]&&!vus.has(k+v)){vus.add(k+v);out.push([k,st(v),st(b[n])])}}
 const u16=v=>{const b=Buffer.alloc(2);b.writeInt16BE(v);return b},i32=v=>{const b=Buffer.alloc(4);b.writeInt32BE(v);return b},B=[i32(pal.length)];for(const s of pal){const b=Buffer.from(s);B.push(u16(b.length),b)}B.push(i32(out.length));for(const[k,a,b]of out)B.push(...k.split(',').map(v=>u16(+v)),u16(a),u16(b));B.push(i32(0));
 fs.writeFileSync(V+`airship_fix_${n}.bin.gz`,zlib.gzipSync(Buffer.concat(B),{level:9}));console.log('palier',n,out.length,'cases')}
