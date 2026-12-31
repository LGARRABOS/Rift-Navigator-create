// Paliers du dirigeable : ce qui change d'un palier au suivant, et les places de ceux qui y vivent. Appele par niveaux.js. Aucun chantier a payer : il
// se repare quand la ville avance (demande de Luc). intacte_dirigeable.bin.gz : le village d'avant les degats, dirigeable compris.
'use strict';
const L=require('./lit.js'),{Kit}=require('../kit.js'),D4=[[0,-1,'north'],[1,0,'east'],[0,1,'south'],[-1,0,'west']];
const SOL=/:(rift_grass_block|rift_dirt|rift_farmland|abyss_stone|riftstone|mossy_riftstone|cobbled_riftstone|small_riftstone_bricks|polished_riftstone|polished_rift_slate|riftstone_bricks|.*_ore)$/;
module.exports=(dir,{marche,debout,haut,K,de})=>{const ru=L.ruine(dir),nf=L.intacte('intacte_dirigeable'),top=new Int16Array(ru.w*ru.d).fill(-1);
 for(let x=0;x<ru.w;x++)for(let z=0;z<ru.d;z++)for(let y=62;y>=15;y--)if(SOL.test(nf.name(x,y,z)||ru.name(x,y,z)||'')&&SOL.test(nf.name(x,y-1,z)||ru.name(x,y-1,z)||'')){top[z*ru.w+x]=y;break}
 // un mur rebati ne coupe jamais un chemin de la ruine : la case du passage reste comme elle etait
 const DEB=[160,47,105],avant=marche(ru,DEB),ouvre=g=>{for(let tour=0;tour<12;tour++){const A=marche(g,DEB),vus=new Set(),cibles=new Set();for(const k of avant.keys()){if(A.has(k)||vus.has(k))continue;const p=de(k);if(!debout(g,...p))continue;const B=marche(g,p);for(const e of B.keys())vus.add(e);if(B.size>=25)cibles.add(k)}
   if(!cibles.size)break;let n=0;for(const c of cibles){let k=c;for(;;){const d=avant.get(k),[x,y,z]=de(k);if(!A.has(k)&&(!debout(g,x,y,z)||tour>3))for(let v=-1;v<3;v++){const nom=ru.name(x,y+v,z);if(nom!=g.name(x,y+v,z)&&(v>=0?haut(g,x,y+v,z)>haut(ru,x,y+v,z):!haut(g,x,y+v,z))){g.set(x,y+v,z,nom,ru.props(x,y+v,z));n++}}
     if(!d)break;let s=null;for(const[a,b]of D4)for(const e of[0,1,-1]){const q=K(x+a,y+e,z+b);if(avant.get(q)===d-1&&s===null){const h=e==1?haut(ru,x,y+2,z):e==-1?haut(ru,x+a,y+1,z+b):0;if(!h)s=q}}if(s===null)break;k=s}}
   if(!n)break}return g};
 const N=[ru];for(const n of[1,2,3]){const g=L.copie(ru),k=Object.create(Kit.prototype);k.g=g;k.s=3;k.top=top;require('./dirigeable.js')(n,g,nf,ru,k);N.push(ouvre(g))}return N};
// places, dans la ville : table, capitaine, conseil (dans l'ordre bucherons, auberge, jardins), lits [tete, chevet, sens] : Varga a le dernier
module.exports.places=n=>({desk:[142,54,107,'east'],captain:[139,54,107,'east','talk'],council:[[141,54,103,'south','talk'],[141,54,111,'north','talk'],[139,54,109,'east','talk']],
 // les couchettes du refuge servent des le premier palier ; Varga dort dans la derniere
 beds:[...(n>1?[[168,103,169],[170,103,171],[172,103,173]]:[]),[157,103,158],[159,103,160],[161,103,162],...(n>1?[[155,103,156],[155,110,156],[172,110,171]]:[[155,103,156],[155,110,156]])].map(([x,z,c])=>[[x,47,z],[c,47,z],z==103?'north':'south'])});
