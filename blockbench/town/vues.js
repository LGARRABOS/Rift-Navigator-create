// La ville vue de haut pour l'ecran de gestion : la ruine, puis la ville avec chaque quartier repare, d'apres les vrais blocs (tuiles et village/levels).
//   node --max-old-space-size=6000 blockbench/town/vues.js <dessinateur : blockbench/faille/rendu.js, chemins regles> <sortie> [quartier, airship ou ruine], puis python blockbench/town/images.py <sortie>
'use strict';
const fs=require('fs'),zlib=require('zlib'),path=require('path'),R=require(path.resolve(process.argv[2])),REPO=path.join(__dirname,'../..'),OUT=path.resolve(process.argv[3]);fs.mkdirSync(OUT,{recursive:true});
// vue plus large que la ville : le terrain autour, pour qu'aucun quartier ne soit au bord de la coupe
const O=[480,60,250],S=[372,130,300],L=require(REPO+'/tools/village/niveaux/lit.js'),D=REPO+'/src/main/resources/data/therift/',{lire,etat}=require(REPO+'/tools/village/refonte.js');
const base=L.ruine(D+'structure/crash_island',O,S),grille=()=>{const g=new R.Grid(...S);for(let y=0;y<S[1];y++)for(let z=0;z<S[2];z++)for(let x=0;x<S[0];x++){const n=base.name(x,y,z);if(n&&!/air$|structure_|light$|barrier/.test(n))g.set(x,y,z,n,base.props(x,y,z)||{})}return g};
const chantier=(g,id)=>{for(const[x,y,z,,b]of lire(D+`village/levels/${id}_1.bin.gz`)){const[n,p]=b?etat(b):[null];g.set(x-O[0],y-O[1],z-O[2],n&&!/light$|air$/.test(n)?n:null,p)}};
// vue sans perspective : la camera est tres loin
const LOIN=9000,tire=(q,nom,p,t,demi,w,h)=>{const v=p.map((a,i)=>a-t[i]),l=Math.hypot(...v);const I=R.shoot(q,null,{eye:t.map((a,i)=>a+v[i]/l*LOIN),at:t,fov:Math.atan(demi/LOIN)*360/Math.PI,w,h,ss:2,fog:1e9,amb:.3,layer:1,skyC:[1.25,1.2,1.3]});fs.writeFileSync(OUT+`/${nom}.${I.w}x${I.h}.f32`,Buffer.from(I.d.buffer));console.log(nom)};
const loin=(q,nom)=>tire(q,nom,[120,330,440],[194,36,132],112,2200,1300);
const boites=Object.fromEntries(JSON.parse(fs.readFileSync(D+'village/quarters.json')).quarters.map(q=>[q.id,q.box]));
// de pres : le quartier seul, sans ce qui le cache
const pres=(g,nom,id)=>{const b=boites[id],x0=b[0]-O[0]-3,z0=b[2]-O[2]-3,x1=b[3]-O[0]+4,z1=b[5]-O[2]+4,cx=(x0+x1)/2,cz=(z0+z1)/2,cy=(b[1]+Math.min(b[4],b[1]+34))/2-O[1];
 const k=new R.Grid(...S);k.pal=g.pal;k.ix=g.ix;for(let y=Math.max(0,b[1]-O[1]-4);y<S[1];y++)for(let z=Math.max(0,z0);z<Math.min(S[2],z1);z++)for(let x=Math.max(0,x0);x<Math.min(S[0],x1);x++){const X=x+O[0],Z=z+O[2];if(id!='airship'&&((X-668)/80)**2+((Z-384)/37)**2<1.12)continue;k.c[k.i(x,y,z)]=g.c[g.i(x,y,z)]}
 tire(R.build(k),nom,[cx+100,cy+85,cz-(process.env.SUD?-70:70)],[cx,cy,cz],Math.max((x1-x0+z1-z0)*.25,18),960,600)};
const choix=process.argv[4],veut=n=>!choix||choix.split(',').includes(n);
if(veut('ruine'))loin(R.build(grille()),'ruine');
if(veut('airship')){const g=grille();chantier(g,'airship');loin(R.build(g),'airship_1')}
for(const id of Object.keys(boites))if(veut(id)){const g=grille();pres(g,`pres_${id}_0`,id);chantier(g,id);pres(g,`pres_${id}_1`,id);if(!process.env.PRES)loin(R.build(g),id+'_1')}
