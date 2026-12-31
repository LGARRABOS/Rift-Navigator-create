// La ville vue de haut pour l'ecran de gestion : la ruine, puis la ville avec chaque quartier a chaque niveau, d'apres les vrais blocs (tuiles et village/levels).
//   node blockbench/town/vues.js <dossier du dessinateur : modele.js, mesh.js, photo.js, hors du depot> <sortie>, puis python blockbench/town/images.py <sortie>
'use strict';
const fs=require('fs'),zlib=require('zlib'),path=require('path'),{execFileSync}=require('child_process');
const R=path.join(__dirname,'../..'),V=path.resolve(process.argv[2]),OUT=path.resolve(process.argv[3]);fs.mkdirSync(OUT,{recursive:true});
// vue plus large que la ville : le terrain autour, pour qu'aucun quartier ne soit au bord de la coupe
const L=require(R+'/tools/village/niveaux/lit.js'),M0=[60,0,20],O=L.O.map((v,i)=>v-M0[i]),S=[372,130,300],M=require(V+'/modele.js')(R),D=R+'/src/main/resources/data/therift/';
const etat=s=>{const m=/^([^[]+)(?:\[(.*)\])?$/.exec(s);return[m[1],Object.fromEntries((m[2]||'').split(',').filter(Boolean).map(e=>e.split('=')))]};
const chantier=(g,id,n)=>{const b=zlib.gunzipSync(fs.readFileSync(D+`village/levels/${id}_${n}.bin.gz`));let p=0;const i=()=>(p+=4,b.readInt32BE(p-4)),s=()=>(p+=2,b.readInt16BE(p-2)),pal=[];
 for(let k=i();k>0;k--){const l=b.readUInt16BE(p);p+=2;pal.push(etat(b.toString('utf8',p,p+l)));p+=l}
 for(let k=i();k>0;k--){const x=s()-O[0],y=s()-O[1],z=s()-O[2];s();const t=s();t<0?g.set(x,y,z,null):g.set(x,y,z,pal[t][0],pal[t][1])}};
const vue=f=>[{f,p:[60+M0[0],330,420+M0[2]],t:[134+M0[0],36,112+M0[2]],ortho:112,w:2200,h:1300,clair:1}];
const ruine=()=>L.ruine(D+'structure/crash_island',O,S);
// de pres, pour l'avant et l'apres : cadre, bloc le plus bas dessine
const B={lumber:[17,0,66,46],inn:[11,122,70,181],gardens:[52,24,97,87],warehouse:[0,184,48,220]};for(const b of Object.values(B)){b[0]+=M0[0];b[2]+=M0[0];b[1]+=M0[2];b[3]+=M0[2]}
const pres=(id,f)=>{const b=B[id],cx=(b[0]+b[2])/2,cz=(b[1]+b[3])/2;return[{f,p:[cx+100,135,cz-70],t:[cx,50,cz],ortho:28,w:1000,h:800,clair:1}]};
const photo=(g,nom,id)=>{const b=B[id];require(V+'/mesh.js')(g,M,V+'/ville_'+nom,b?{box:[b[0],20,b[1],b[2],130,b[3]],coupe:(x,y,z)=>y<38||id=='inn'&&((x-M0[0]-128)/80)**2+((z-M0[2]-114)/37)**2<1.12}:{});fs.writeFileSync(OUT+'/v.json',JSON.stringify((id?pres(id,OUT+'/'+nom+'.png'):vue(OUT+'/'+nom+'.png'))));execFileSync('node',['photo.js','ville_'+nom,OUT+'/v.json'],{cwd:V});for(const e of['bin','json','png'])fs.unlinkSync(V+`/ville_${nom}.${e}`);console.log(nom)};
const choix=process.argv[4]; // un seul quartier, airship ou ruine
if(!choix||choix=='ruine')photo(ruine(),'ruine');
if(!choix||choix=='airship'){const g=ruine();for(const n of[1,2,3]){chantier(g,'airship',n);photo(g,'airship_'+n)}}
for(const q of JSON.parse(fs.readFileSync(D+'village/town.json')).quarters)if(!choix||choix==q.id){const g=ruine();photo(g,`pres_${q.id}_0`,q.id);q.levels.forEach((_,k)=>{chantier(g,q.id,k+1);photo(g,`${q.id}_${k+1}`);photo(g,`pres_${q.id}_${k+1}`,q.id)})}
