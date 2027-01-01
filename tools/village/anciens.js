// Worlds where the town was already rebuilt from old plans (before 31 December 2026): everything it had placed there, cell by cell, and today's
// ruin to put back in its place. Writes village/levels/<id>_0.bin.gz, read once per world (town/Builder.correct); the town then rises again by itself.
// node tools/village/anciens.js <folder of the old tiles> <folder of the old village/levels> [<tiles of a later version> <its levels> ...]
// To be run again if the ruin of the tiles changes again, or with the replaced plans if those of the quarters change (then raise TownData.PLAN).
'use strict';
const fs=require('fs'),path=require('path'),R=path.join(__dirname,'../..'),D=R+'/src/main/resources/data/therift/',LV=D+'village/levels/',{ruine}=require('./niveaux/lit.js'),F=require('./refonte.js');
const O=[480,40,230],S=[352,136,300],A=process.argv.slice(2),neuf=ruine(D+'structure/crash_island',O,S),ids={};
const txt=(g,k)=>{const p=k.split(',').map((v,i)=>+v-O[i]),n=g.name(...p);if(!n||/^minecraft:(cave_)?air$/.test(n))return'';const e=Object.entries(g.props(...p)||{}).sort((a,b)=>a[0]<b[0]?-1:1);return n+(e.length&&n!='therift:rift_grass_block'?'['+e.map(a=>a.join('=')).join(',')+']':'')};
const bloc=s=>s.replace(/\[.*/,'');
for(let i=0;i+1<A.length;i+=2){const vieux=ruine(A[i],O,S);for(const f of fs.readdirSync(A[i+1])){const m=/^(\w+?)_(?:fix_)?[1-9]\.bin\.gz$/.exec(f);if(m)(ids[m[1]]??=[]).push([A[i+1]+'/'+f,vieux])}}
for(const[id,files]of Object.entries(ids)){const T=[],vu=new Set(),ajoute=(k,s)=>{const b=txt(neuf,k);if(s==b||vu.has(k+bloc(s)))return;vu.add(k+bloc(s));T.push([...k.split(',').map(Number),s,b])};
 for(const[f,vieux]of files)for(const c of F.lire(f)){const k=c.slice(0,3).join();ajoute(k,txt(vieux,k));ajoute(k,c[3]);ajoute(k,c[4])}
 // the scaffolding of a construction in progress
 for(const[f]of files)for(const[x,y,z,s]of F.echafaud(f))ajoute([x,y,z].join(),s);
 console.log(id,files.length,'anciens plans',T.length,'etats',F.ecrire(LV+id+'_0.bin.gz',T)/1024|0,'Ko')}
