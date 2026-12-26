// Ce qui doit tenir une fois pose en jeu : retire ou corrige lierre, plantes, racines, tapis, portes, lanternes sans support.
'use strict';
const{D}=require('./kit.js');
const SOIL=/:(rift_dirt|rift_grass_block|golden_moss_block|rift_moss_block|abyss_moss|veined_abyss_moss)$/,BIOME=/:(rift_dirt|rift_grass_block|rift_moss_block|mossy_riftstone|riftstone|rift_slate|abyss_stone|white_banded_stone)$/;
const PART=/_slab$|_stairs$|fence|lantern$|_grass$|flower|_door$|trapdoor|leaves$|pane$|_wall$|roots|cluster|chain$|chest$|_bed$|campfire|water$|carpet$|ivy$|ladder|candle|cobweb|mushroom|farmland|wheat|berries|structure_block|composter/;
module.exports=function settle(k){const g=k.g,full=(x,y,z)=>{const n=g.name(x,y,z);return!!n&&!PART.test(n)},up=(x,y,z)=>{const n=g.name(x,y,z),p=g.props(x,y,z);return full(x,y,z)||/_slab$/.test(n||'')&&p.type!='bottom'||/_stairs$/.test(n||'')&&p.half=='top'||/composter/.test(n||'')};
 let total=0;for(let pass=0;pass<12;pass++){let n=0;const rm=(x,y,z)=>{g.set(x,y,z,null);n++};
  for(let y=1;y<g.h;y++)for(let z=0;z<g.d;z++)for(let x=0;x<g.w;x++){const b=g.name(x,y,z);if(!b)continue;const p=g.props(x,y,z),u=g.name(x,y-1,z)||'';
   if(/rift_ivy$/.test(b)){const f={};for(const c in D)f[c]=p[c]=='true'&&(full(x+D[c][0],y,z+D[c][1])||(/rift_ivy/.test(g.name(x,y+1,z)||'')&&g.props(x,y+1,z)[c]=='true'));if(!Object.values(f).some(Boolean))rm(x,y,z);else{const q={...f,up:false};if(Object.keys(q).some(c=>String(q[c])!=p[c])){g.set(x,y,z,b,q);n++}}}
   else if(/tall_rift_grass$/.test(b)){if(p.half=='upper'?!/tall_rift_grass/.test(u):!SOIL.test(u)||!/tall_rift_grass/.test(g.name(x,y+1,z)||''))rm(x,y,z)}
   else if(/rift_short_grass$/.test(b)){if(!SOIL.test(u))rm(x,y,z)}
   else if(/_flower$|ash_mushroom$/.test(b)){if(!BIOME.test(u))rm(x,y,z)}
   else if(/glow_mushroom$/.test(b)){if(!up(x,y-1,z))rm(x,y,z)}
   else if(/carpet$/.test(b)){if(!u||/carpet|grass$|flower|cobweb/.test(u))rm(x,y,z)}
   else if(/shard_wheat$|lantern_berries$|shadow_roots$/.test(b)){if(!/farmland/.test(u))rm(x,y,z)}
   else if(/hanging_roots(_plant)?$/.test(b)){const a=g.name(x,y+1,z)||'';if(!/hanging_roots/.test(a)&&!full(x,y+1,z)){rm(x,y,z);continue}const e=/hanging_roots/.test(u);const w=e?'therift:hanging_roots_plant':'therift:hanging_roots';if(w!=b){g.set(x,y,z,w,e?{}:{age:25});n++}else if(!e&&p.age!='25'){g.set(x,y,z,w,{age:25});n++}}
   else if(/rift_lantern$/.test(b)){const a=g.name(x,y+1,z)||'';if(p.hanging=='true'?!(full(x,y+1,z)||/fence$|chain$|_wall$|_slab$/.test(a)):!(up(x,y-1,z)||/fence$|_wall$|barrel|crafting/.test(u)))rm(x,y,z)}
   else if(/_door$/.test(b)){if(p.half=='upper'?!/_door$/.test(u):!up(x,y-1,z)||!/_door$/.test(g.name(x,y+1,z)||''))rm(x,y,z)}
   else if(/candle$/.test(b)){if(!full(x,y-1,z))rm(x,y,z)}
   else if(/ladder$/.test(b)){const o={north:'south',south:'north',east:'west',west:'east'}[p.facing];if(!full(x+D[o][0],y,z+D[o][1]))rm(x,y,z)}
   else if(/_bed$/.test(b)){const s=p.part=='foot'?1:-1,[a,c]=D[p.facing];if(!/_bed$/.test(g.name(x+a*s,y,z+c*s)||''))rm(x,y,z)}
   else if(/rift_grass_block$/.test(b)&&full(x,y+1,z)){g.set(x,y,z,'therift:rift_dirt');n++}}
  total+=n;if(!n)return total}
 throw Error('pose instable')};
