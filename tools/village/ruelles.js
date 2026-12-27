// Les deux ruelles derriere la nacelle et les maisons (demande de Luc, 27 decembre 2026 : vides et sombres). Echoppes
// abandonnees adossees a la paroi, fontaine, barque, linge, chemin, et des champignons lumineux.
'use strict';
const{D}=require('./kit.js');
/** e : enveloppe {X,A,Ry,Rz,cen,rib}. Remplit k.ruelles (cases a atteindre, pour les controles). */
module.exports=function ruelles(k,e){const X=k.VX,Z=k.VZ;k.ruelles=[];
 const q=(x,y,z)=>{const s=(x-e.X)/e.A,r=e.rib(s);return Math.abs(s)>=1?9:Math.hypot((y-e.cen(x))/(e.Ry*r),(z-Z)/(e.Rz*r))};
 const mou=n=>!n||/grass$|flower|carpet|mushroom|cobweb|roots|ivy/.test(n);
 // place libre et presque plate ? rend la hauteur du sol, ou -1
 const place=(x0,x1,z0,z1,h=5)=>{const G=[];for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)G.push(k.gy(x,z));G.sort((a,b)=>a-b);const g=G[G.length>>1];if(G[0]<g-2||G[G.length-1]>g+2)return-1;
  for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){if(q(x,g+h,z)>.96)return-1;for(let y=k.gy(x,z)+1;y<=g+h;y++)if(!mou(k.is(x,y,z)))return-1}
  for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){for(let y=k.gy(x,z)+1;y<=g+h;y++)k.air(x,y,z);const t=k.gy(x,z);for(let y=t+1;y<=g;y++)k.put(x,y,z,'rift_dirt');for(let y=g+1;y<=t;y++)k.air(x,y,z);k.put(x,g,z,k.pick(['dusk_planks','small_riftstone_bricks','rift_planks','mossy_riftstone']));k.top[z*k.g.w+x]=g}
  return g};
 // echoppe de cinq sur trois ; s : cote de la paroi ; la devanture regarde la rue
 const echoppe=(cx,s,genre)=>{const x=X+cx;for(let d=29;d>=22;d--){const zf=Z+s*d,zb=zf+s*2,g=place(x-2,x+2,Math.min(zf,zb),Math.max(zf,zb));if(g<0)continue;
   const toit=genre%2?'airship_canvas':'brass_hull_plating',f=s>0?'north':'south';
   for(const a of[-2,2]){for(let y=1;y<4;y++){k.put(x+a,g+y,zf,'dusk_fence',{});k.lg(x+a,g+y,zb,'dusk_log')}}
   for(let a=-2;a<=2;a++){for(let r=0;r<3;r++)if(k.ns(x+a,zf+r*7)>.14)k.put(x+a,g+4+(r==2?1:0),zf+s*r,r==0&&a%2==0&&!(genre%2)?'dusk_planks':toit);if(Math.abs(a)<2)for(let y=1;y<5;y++)if(k.ns(x+a,y*9)>.2)k.put(x+a,g+y,zb,y==4?'dusk_planks':'mist_planks')}
   for(const a of[-1,0])k.sl(x+a,g+1,zf,'dusk_slab','top');                              // comptoir, entree a cote
   const zi=zf+s;
   if(genre==0){k.put(x-1,g+1,zi,'minecraft:barrel',{facing:'up',open:true});k.put(x-1,g+2,zf,'minecraft:candle',{candles:3,lit:false,waterlogged:false})}
   if(genre==1){k.put(x-1,g+1,zi,'airship_canvas');k.put(x-1,g+2,zi,'worn_airship_canvas')}
   if(genre==2){k.put(x-1,g+1,zi,'minecraft:furnace',{facing:f,lit:false});k.put(x-1,g+2,zi,'small_riftstone_bricks');k.put(x-1,g+3,zi,'small_riftstone_bricks')}
   if(genre==3){k.put(x-1,g+1,zi,'rift_moss_block');k.put(x-1,g+2,zi,'golden_lantern_flower')}
   k.put(x+3,g+1,zb,'minecraft:barrel',{facing:k.pick(['north','up','east']),open:false});if(k.gy(x+3,zb)!=g)k.air(x+3,g+1,zb);
   k.ruelles.push([x+1,g+1,zi]);return true}
  return false};
 // carreaux dans le plancher des terrasses basses : le jour descend jusqu'au sol
 for(const[y,s,x0,x1,z]of[[88,1,X-36,X+30,19],[92,-1,X-3,X+32,19],[100,-1,X-44,X-14,13]])for(let x=x0;x<=x1;x++)if((x-x0)%7<4)for(let r=0;r<3;r++){const zz=Z+s*(z+r);if(/planks$/.test(k.is(x,y,zz)||'')&&mou(k.is(x,y+1,zz))&&!k.is(x,y-1,zz)&&k.ns(x,zz)>.1){k.put(x,y,zz,'rift_glass');if(k.is(x,y+1,zz))k.air(x,y+1,zz)}}
 // chemins de ruelle
 const sol=['cobbled_riftstone','mossy_riftstone','riftstone','small_riftstone_bricks','dusk_planks'];
 k.path([[X-34,Z-20],[X-14,Z-21],[X+8,Z-22],[X+33,Z-20]],1.6,sol,.4);k.path([[X-38,Z+20],[X-14,Z+22],[X+11,Z+21],[X+33,Z+20]],1.6,sol,.4);
 const ok=[];const G=[[2,-1,0],[10,-1,1],[18,-1,2],[27,-1,3],[-22,-1,1],[-34,-1,0],[-33,1,2],[-24,1,0],[-3,1,1],[5,1,3],[19,1,0],[27,1,2]];
 for(const g of G)ok.push(echoppe(...g));k.echoppes=ok.filter(Boolean).length;
 // fontaine, au bout de la ruelle nord : bassin et colonne de cristal
 {const cx=X-7,cz=Z-23,g=place(cx-2,cx+2,cz-2,cz+2);k.fontaine=g>=0;if(g>=0){for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){const m=Math.max(Math.abs(a),Math.abs(b));k.put(cx+a,g,cz+b,'small_riftstone_bricks');k.put(cx+a,g+1,cz+b,m==2?k.pick(['white_banded_stone','white_banded_stone','mossy_riftstone']):m?'rift_water':'riftstone_pillar',m==1?{level:0}:m?undefined:{axis:'y'})}
  k.put(cx,g+2,cz,'riftstone_pillar',{axis:'y'});k.put(cx,g+3,cz,'rift_crystal_block');k.ruelles.push([cx,g+1,cz+3])}}
 // barque de sauvetage echouee, dans la ruelle sud
 for(const[a,b]of[[-13,25],[-12,24],[9,25]]){const x=X+a,z=Z+b,g=place(x-4,x+4,z-1,z+2,4);if(g<0)continue;for(let i=-4;i<=4;i++)for(let j=-1;j<=2;j++){const bout=Math.abs(i)==4;if(bout&&(j==-1||j==2))continue;const bord=bout||j==-1||j==2;if(i==1&&j==2)continue;k.put(x+i,g+1,z+j,bord?'dusk_planks':'rift_planks');if(bord&&k.ch(.85))k.sl(x+i,g+2,z+j,'brass_hull_plating_slab')}k.put(x-2,g+2,z,'minecraft:barrel',{facing:'up',open:false});k.barque=true;break}
 // linge : une corde tendue entre deux perches, deux toiles qui pendent
 for(const[a,b]of[[6,-19],[22,-19],[-27,19],[14,24]]){const x=X+a,z=Z+b,g=k.gy(x,z);let bon=Math.abs(k.gy(x+5,z)-g)<2;for(let i=0;i<=5;i++)for(let y=Math.max(g,k.gy(x+i,z))+1;y<=g+4;y++)if(!mou(k.is(x+i,y,z)))bon=false;if(!bon)continue;
  for(const i of[0,5])for(let y=k.gy(x+i,z)+1;y<=g+4;y++)k.put(x+i,y,z,'dusk_fence',{});for(let i=1;i<5;i++){k.put(x+i,g+4,z,'minecraft:chain',{axis:'x',waterlogged:false});if(i==1||i==3)k.put(x+i,g+3,z,i==1?'airship_canvas':'worn_airship_canvas')}}
 // champignons lumineux : ils poussent la ou il fait sombre
 for(const s of[-1,1])for(let n=0,i=0;i<600&&n<44;i++){const x=X+k.ri(-40,34),z=Z+s*k.ri(18,29),y=k.gy(x,z);if(q(x,y+1,z)>.95||!mou(k.is(x,y+1,z))||k.is(x,y+2,z)||!/planks$|stone$|bricks$|grass_block|dirt/.test(k.is(x,y,z)||''))continue;let pres=false;for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)if(/glow_mushroom/.test(k.is(x+a,k.gy(x+a,z+b)+1,z+b)||''))pres=true;if(pres)continue;k.put(x,y+1,z,'glow_mushroom',{lit:true});n++}
};
