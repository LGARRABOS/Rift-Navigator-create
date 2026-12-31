// Construit en memoire la ville a chaque niveau : ruine, 1 (habite), 2 (rebati)
'use strict';
const L=require('./lit.js'),{Grid}=require('../grid.js'),{Kit}=require('../kit.js'),U=require('./outils.js'),Q=require('./quartiers.js');
const SOL=/:(rift_grass_block|rift_dirt|rift_farmland|abyss_stone|riftstone|mossy_riftstone|cobbled_riftstone|small_riftstone_bricks|polished_riftstone|polished_rift_slate|riftstone_bricks|.*_ore)$/;
module.exports=dir=>{const ru=L.ruine(dir),ba=L.intacte(),W=ru.w,D=ru.d;
 const sol=(g)=>{const t=new Int16Array(W*D).fill(-1);for(let x=0;x<W;x++)for(let z=0;z<D;z++)for(let y=62;y>=15;y--){const n=g.name(x,y,z)||'';if(!SOL.test(n))continue;if(!/rift_grass|dirt|farmland/.test(n)){let v=y;while(v>15&&SOL.test(g.name(x,v-1,z)||''))v--;if(y-v<2){y=v;continue}}t[z*W+x]=y;break}return t};
 const tb=sol(ba),kit=(g,s,box)=>{const k=Object.create(Kit.prototype);k.g=g;k.s=s;k.top=tb.slice();k.VX=108;k.VZ=94;k.VY=74;return k};
 return id=>{const q=Q[id],n1=L.copie(ru),n2=L.copie(ba);const u1=U(kit(n1,3),ba,ru);
  if(id=='inn')require('./auberge.js')(u1,ru,ba,Q);else q.n1(u1);const u2=U(kit(n2,5),ba,ru);q.n2(u2);return{ru,niveaux:[ru,n1,n2],top:tb,kits:[null,u1,u2]}}};
