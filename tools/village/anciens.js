// Mondes ou la ville etait deja rebatie d'apres d'anciens plans (avant le 31 decembre 2026) : tout ce qu'elle y avait pose, case par case, et la ruine
// d'aujourd'hui a remettre a la place. Ecrit village/levels/<id>_0.bin.gz, lu une fois par monde (town/Builder.correct) ; la ville remonte ensuite seule.
//   node tools/village/anciens.js <dossier des anciennes tuiles> <dossier des anciens village/levels>
// A relancer si la ruine des tuiles change encore, ou avec les plans remplaces si ceux des quartiers changent (monter alors TownData.PLAN).
'use strict';
const fs=require('fs'),path=require('path'),R=path.join(__dirname,'../..'),D=R+'/src/main/resources/data/therift/',LV=D+'village/levels/',{ruine}=require('./niveaux/lit.js'),F=require('./refonte.js');
const[TA,VA]=process.argv.slice(2),O=[480,40,230],S=[352,136,300],vieux=ruine(TA,O,S),neuf=ruine(D+'structure/crash_island',O,S);
const txt=(g,k)=>{const p=k.split(',').map((v,i)=>+v-O[i]),n=g.name(...p);if(!n||/^minecraft:(cave_)?air$/.test(n))return'';const e=Object.entries(g.props(...p)||{}).sort((a,b)=>a[0]<b[0]?-1:1);return n+(e.length?'['+e.map(a=>a.join('=')).join(',')+']':'')};
const bloc=s=>s.replace(/\[.*/,''),ids={};for(const f of fs.readdirSync(VA)){const m=/^(\w+?)_(?:fix_)?\d\.bin\.gz$/.exec(f);if(m&&!/_0\.bin/.test(f))(ids[m[1]]??=[]).push(f)}
for(const[id,files]of Object.entries(ids)){const T=[],vu=new Set(),ajoute=(k,s)=>{const b=txt(neuf,k);if(s==b||vu.has(k+bloc(s)))return;vu.add(k+bloc(s));T.push([...k.split(',').map(Number),s,b])};
 for(const f of files)for(const c of F.lire(VA+'/'+f)){const k=c.slice(0,3).join();ajoute(k,txt(vieux,k));ajoute(k,c[3]);ajoute(k,c[4])}
 // les echafaudages d'un chantier en cours
 for(const f of files)for(const[x,y,z,s]of F.echafaud(VA+'/'+f))ajoute([x,y,z].join(),s);
 console.log(id,files.length,'anciens plans',T.length,'etats',F.ecrire(LV+id+'_0.bin.gz',T)/1024|0,'Ko')}
