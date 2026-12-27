// La ferme du village (demande de Luc, 27 decembre 2026) : dans le nez du dirigeable, sous les verrieres. Trois gradins de
// culture de chaque cote du chemin, une rigole par gradin, une cascade de l'un a l'autre. En friche, encore exploitable.
'use strict';
/** e : enveloppe {X,A,Ry,Rz,cen,rib}. Remplit k.ferme (cases a atteindre, pour les controles). */
module.exports=function ferme(k,e){const X=k.VX,Z=k.VZ;k.ferme=[];
 const q=(x,y,z)=>{const s=(x-e.X)/e.A,r=e.rib(s);return Math.abs(s)>=1?9:Math.hypot((y-e.cen(x))/(e.Ry*r),(z-Z)/(e.Rz*r))};
 const mur=()=>k.pick(['white_banded_stone','white_banded_stone','white_banded_stone','bone_planks','mossy_riftstone']);
 // colonne montee a la hauteur y ; l'enveloppe n'est jamais entamee
 const col=(x,z,y,b,p)=>{if(q(x,y+1,z)>.97)return false;for(let v=k.gy(x,z)+1;v<y;v++)k.put(x,v,z,'rift_dirt');if(/grass_block/.test(k.is(x,y-1,z)||''))k.put(x,y-1,z,'rift_dirt');
  for(let v=y+1;v<y+5;v++)if(!/ladder|dusk_log|canvas|plating|slate/.test(k.is(x,v,z)||''))k.air(x,v,z);k.put(x,y,z,b,p);k.top[z*k.g.w+x]=y;return true};
 const mou=n=>!n||/grass$|flower|carpet|mushroom|roots/.test(n);
 const eau=[],CR=['shard_wheat','lantern_berries','shadow_roots'];
 // deux blocs : le premier pres du village, le second plus bas, vers le nez (au nord seulement : verger en face)
 for(const[B,x0,x1,CX,SX,cotes]of[[74,X-61,X-41,X-50,X-57,[-1,1]],[72,X-83,X-65,X-73,X-79,[-1]]])for(const s of cotes){const z0=s>0?8:6;
  for(let t=0;t<3;t++){const y=B+2*t,crop=CR[(t+(s>0?0:1)+(B<74?1:0))%3],deep=t==2?8:6;
   for(let x=x0;x<=x1;x++)for(let r=0;r<deep;r++){const z=Z+s*(z0+t*6+r),end=x==x0||x==x1||r==0||q(x,y+1,z+s)>.97||q(x-1,y+1,z)>.97;
    if(end){if(col(x,z,y,t||r?mur():'cobbled_riftstone')&&t&&r==0&&Math.abs(x-CX)>1&&Math.abs(x-SX-.5)>1.5&&k.ch(.55))k.put(x,y+1,z,'dusk_fence',{});continue}
    if(r==3||x==CX&&r>3&&t<2){if(col(x,z,y,'rift_water',{level:0}))eau.push([x,y,z]);continue}
    const f=k.vn(x/3+t*7,z/3+s*5)*.7+k.r()*.3;                       // friche par taches
    if(f>.7){col(x,z,y,k.ch(.7)?'rift_grass_block':'rift_dirt');continue}
    if(col(x,z,y,'rift_farmland',{moisture:7})&&k.ch(.9))k.put(x,y+1,z,k.ch(.86)?crop:k.pick(CR),{age:k.pick([1,2,3,3])})}
   // reste d'ombre entre le gradin et la toile : comble en pierre
   for(let x=x0;x<=x1;x++)for(let r=0;r<deep+3;r++){const z=Z+s*(z0+t*6+r);if(q(x,y,z)<1.02&&k.gy(x,z)<y&&(r<deep?q(x,y+1,z)>.97:t==2))for(let v=k.gy(x,z)+1;v<=y;v++)if(!k.is(x,v,z)||/grass$|flower|water/.test(k.is(x,v,z)))k.put(x,v,z,'cobbled_riftstone')}
   if(!t){k.ferme.push([x0+7,y+1,Z+s*(z0+1)]);continue}
   const zw=Z+s*(z0+t*6);
   // cascade : une source dans le mur, qui tombe dans la rigole du dessous
   for(const r of[0,1,2])if(col(CX,zw+s*r,y,'rift_water',{level:0}))eau.push([CX,y,zw+s*r]);k.put(CX,y,zw-s,'rift_water',{level:1});k.put(CX,y-1,zw-s,'rift_water',{level:8});
   for(const a of[-1,1])k.put(CX+a,y+1,zw,'riftstone_brick_wall',{});
   // marches, deux de large
   for(const a of[0,1]){for(let v=y;v<y+4;v++)k.air(SX+a,v,zw);for(let v=y-1;v<y+3;v++)k.air(SX+a,v,zw-s);k.put(SX+a,y-2,zw-s,'cobbled_riftstone');k.st(SX+a,y-1,zw-s,'small_riftstone_brick_stairs',s>0?'south':'north');k.st(SX+a,y,zw,'small_riftstone_brick_stairs',s>0?'south':'north');for(const r of[1])col(SX+a,zw+s*r,y,'cobbled_riftstone')}
   k.ferme.push([SX,y+1,zw+s])}}
 // verger : arbres en rangs, buissons a baies, cloture rompue
 for(let x=X-84;x<=X-65;x++)for(let z=Z+7;z<=Z+26;z++){if(q(x,75,z)>.96)continue;const b=z==Z+7||x==X-84||x==X-65,y=k.gy(x,z);for(let v=y+1;v<y+4;v++)if(mou(k.is(x,v,z)))k.air(x,v,z);if(b){if(k.ch(.6)&&Math.abs(x-X+74)>1&&!k.is(x,y+1,z))k.put(x,y+1,z,'dusk_fence',{});continue}
  if((z-Z)%6==4&&k.ch(.62)&&!k.is(x,y+1,z)){k.put(x,y,z,'rift_dirt');k.put(x,y+1,z,'rift_berry_bush',{age:k.ri(1,3)})}}
 for(const[a,b,e2]of[[-80,13,'rift'],[-73,13,'mist'],[-68,13,'rift'],[-79,19,'mist'],[-72,19,'rift'],[-67,20,'mist']])if(q(X+a,80,Z+b)<.85)k.tree(X+a,Z+b,e2,5,2,{hang:.03});
 k.ferme.push([X-74,73,Z+10]);
 // l'eau ne doit pouvoir couler que dans la cascade
 for(const[x,y,z]of eau){if(!/water/.test(k.is(x,y,z)||''))continue;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const n=k.is(x+a,y,z+b);if(!n||/stairs|fence|grass$|flower/.test(n))k.put(x+a,y,z+b,'cobbled_riftstone')}if(!k.is(x,y-1,z))k.put(x,y-1,z,'rift_dirt')}
 // epouvantails, compost, outils et recoltes oubliees au bord du chemin
 for(const[a,b]of[[-46,10],[-53,-13],[-45,22],[-70,-14]]){const x=X+a,z=Z+b,y=k.gy(x,z);if(/water/.test(k.is(x,y,z)||''))continue;k.put(x,y,z,'rift_dirt');k.put(x,y+1,z,'dusk_fence',{});k.put(x,y+2,z,'worn_airship_canvas');for(const w of[-1,1]){k.put(x+w,y+2,z,'dusk_fence',{})}k.put(x,y+3,z,'rift_planks');k.sl(x,y+4,z,'dusk_slab')}
 for(const[a,b,n,p]of[[-42,-5,'minecraft:composter',{level:3}],[-43,-5,'minecraft:barrel',{facing:'up',open:true}],[-42,7,'minecraft:composter',{level:0}],[-44,7,'minecraft:barrel',{facing:'east',open:false}],[-59,-5,'minecraft:barrel',{facing:'up',open:false}],[-66,-5,'minecraft:composter',{level:5}],[-83,-5,'minecraft:barrel',{facing:'west',open:false}]]){const y=k.gy(X+a,Z+b);k.air(X+a,y+2,Z+b);k.put(X+a,y+1,Z+b,n,p)}
};
