// Batiments ou les envahisseurs s'installent quand un quartier est pris (idee de Luc, 29 decembre 2026) : une halle en ruine pour le marche, et des entrees
// elargies a la grande auberge, a la serre et dans la scierie. Pose apres toute la ville avec son propre tirage : rien d'autre ne bouge.
'use strict';
module.exports=function repaires({g,top,ship}){const{Kit}=require('./kit.js'),k=new Kit(g,2029);k.top=top;const T='therift:';
 // ---- halle du marche : arcades de pierre, deux pignons de bois, grand toit creve au sud-ouest, clocheton
 {const X0=30,X1=42,Z0=103,Z1=115,CX=36,Y=40,E=Y+6,pierre=['small_riftstone_bricks','small_riftstone_bricks','cobbled_riftstone','mossy_riftstone'],bois=(a,b)=>k.vn(a/3,b/3)>.5?'mist_planks':'bone_planks';
  const trou=(x,z)=>(x-31)**2+(z-113)**2*.55+k.vn(x/1.5,z/1.5)*9<15||k.vn(x/1.7+40,z/1.7)>.86;
  for(let x=X0-2;x<=X1+2;x++)for(let z=Z0-2;z<=Z1+2;z++){const dedans=x>=X0&&x<=X1&&z>=Z0&&z<=Z1,ici=x>X0-2&&x<X1+2&&z>Z0-2&&z<Z1+2;if(ship(x,z))continue;if(ici)for(let y=Y+1;y<Y+17;y++)k.air(x,y,z);
   if(!dedans){if(ici&&k.gy(x,z)>Y){k.level(x,z,Y)}continue}
   const t=k.gy(x,z);if(t>Y)k.level(x,z,Y);for(let y=Math.max(30,Math.min(t,Y-1));y<Y;y++)k.put(x,y,z,pierre);const bord=x==X0||x==X1||z==Z0||z==Z1;k.put(x,Y,z,bord?'small_riftstone_bricks':(x-CX)%4==0||(z-109)%4==0?'polished_rift_slate':k.vn(x/2+9,z/2)>.72?['mossy_riftstone','cobbled_riftstone']:'polished_riftstone')}
  // piles des longs cotes, muret bas entre elles, arceaux
  const casse=(x,z)=>x==X0&&z==111;
  for(const x of[X0,X1])for(let z=Z0;z<=Z1;z+=4){const h=casse(x,z)?2:6;for(let v=1;v<=h;v++)v<4?k.put(x,Y+v,z,pierre):k.lg(x,Y+v,z,'dusk_log');if(casse(x,z))continue;for(const s of[-1,1]){const Z=z+s;if(Z<Z0||Z>Z1||x==X0&&Z>107)continue;k.st(x,Y+5,Z,'dusk_stairs',s<0?'south':'north','top')}}
  for(const x of[X0,X1])for(let z=Z0;z<=Z1;z++){if(!(x==X0&&z>107&&z<115))k.lg(x,E,z,'dusk_wood','z');const b=(z-Z0)%4,q=(z-Z0)>>2;if(b&&(x==X1?q!=1:q==0))k.put(x,Y+1,z,b==2&&k.ch(.4)?'cobbled_riftstone':'small_riftstone_bricks')}
  // pignons : arche de trois de large, bardage, cadran de laiton au-dessus
  for(const z of[Z0,Z1])for(let x=X0+1;x<X1;x++){const a=Math.abs(x-CX);for(let v=1;v<=12;v++){const y=Y+v;if(a>12-v+.5)continue;
    if(v<=6){if(a<=1&&v<5||a<=0&&v==5)continue;if(a==2)v<5?k.put(x,y,z,pierre):k.put(x,y,z,'polished_rift_slate');else if(a<2)v==5?k.st(x,y,z,'small_riftstone_brick_stairs',x<CX?'west':'east','top'):k.put(x,y,z,'polished_rift_slate');
      else if(v==6)k.lg(x,y,z,'dusk_wood','x');else if(v<3)k.put(x,y,z,pierre);else if(!(z==Z1&&x<CX-1&&k.vn(x/1.4,v/1.4)>.45))k.put(x,y,z,a==4&&v<5?'rift_glass_pane':bois(x,v+z),a==4&&v<5?{}:undefined)}
    else if(!(z==Z1&&x<CX-2)){const q=Math.hypot(x-CX,v-9);k.put(x,y,z,q<1?'polished_rift_slate':q<1.6?'brass_hull_plating':a==3&&v<9?'dusk_planks':bois(x,v+z))}}}
  // fermes : entrait, poincon, lanternes
  for(const z of[107,111]){for(let x=X0;x<=X1;x++)if(!(z==111&&x<34))k.lg(x,E,z,'dusk_log','x');for(let y=E+1;y<E+6;y++)k.lg(CX,y,z,'dusk_log')}
  k.lg(34,E,111,'dusk_log','x');for(const[x,z]of[[33,107],[39,107],[39,111]])k.lan(x,E-1,z,true);
  // toit
  for(let z=Z0-1;z<=Z1+1;z++)for(let q=0;q<=7;q++){const y=E+q,ed=z<Z0||z>Z1,n=ed||q%4==3?'dusk':'mist';if(q==7){if(!trou(CX,z)){k.put(CX,y-1,z,n+'_planks');k.sl(CX,y,z,n+'_slab')}continue}
   if(q==6&&0)continue;for(const s of[-1,1]){const x=CX+s*(7-q);if(q==0&&s<0&&z>107||trou(x,z))continue;k.st(x,y,z,n+'_stairs',s<0?'east':'west');if(q&&!ed||q&&ed)k.st(x,y-1,z,n+'_stairs',s<0?'west':'east','top')}}
  // clocheton au nord du faitage, sa cloche muette
  {const z=106,y=E+7;for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++){for(let v=-1;v<1;v++)if(!k.is(CX+a,y+v,z+b)||v==0)k.put(CX+a,y+v,z+b,'dusk_planks');if(a&&b){for(let v=1;v<4;v++)k.lg(CX+a,y+v,z+b,'dusk_log')}else if(a||b)k.put(CX+a,y+1,z+b,'dusk_fence',{});k.put(CX+a,y+4,z+b,'dusk_planks')}
   for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){const m=Math.max(Math.abs(a),Math.abs(b));if(m==2&&!(Math.abs(a)==2&&Math.abs(b)==2))k.st(CX+a,y+4,z+b,'mist_stairs',Math.abs(a)==2?(a<0?'east':'west'):b<0?'south':'north');if(m==1)k.st(CX+a,y+5,z+b,'mist_stairs',a?(a<0?'east':'west'):b<0?'south':'north')}
   k.put(CX,y+5,z,'dusk_planks');k.put(CX,y+6,z,'brass_hull_plating');k.put(CX,y+3,z,'minecraft:bell',{attachment:'ceiling',facing:'north',powered:false})}
  // eboulis sous le trou, bancs de vente le long des murs
  for(let x=30;x<=33;x++)for(let z=110;z<=114;z++){const d=Math.hypot(x-30.5,z-112.5);if(d<1.5)k.put(x,Y+1,z,pierre);if(d<.8)k.put(x,Y+2,z,'cobbled_riftstone');else if(d>=1.5&&d<2.3&&k.ch(.6))k.sl(x,Y+1,z,k.pick(['mist_slab','riftstone_slab']))}
  k.lg(32,Y+1,109,'dusk_log','z');k.lg(32,Y+1,110,'dusk_log','z');
  for(let z=104;z<=106;z++){k.put(31,Y+1,z,z==105?'minecraft:barrel':'dusk_planks',z==105?{facing:'up',open:false}:undefined)}k.put(31,Y+2,104,'minecraft:candle',{candles:2,lit:'true'});
  for(let z=112;z<=114;z++)k.sl(41,Y+1,z,'dusk_slab','top');k.put(41,Y+1,113,'minecraft:barrel',{facing:'up',open:false});
  for(const[x,z]of[[29,104],[43,114]])if(!k.is(x,Y+1,z))k.leaf(x,Y+1,z,'mist')}
 // ---- grande auberge : porte charretiere
 {const y=44;for(let z=141;z<=143;z++)for(const x of[30,31])for(let v=0;v<3;v++)k.air(x,y+v,z);for(const z of[140,144])for(let v=0;v<3;v++){k.lg(30,y+v,z,'dusk_log');if(/trapdoor|ivy|stairs/.test(k.is(31,y+v,z)||''))k.air(31,y+v,z)}k.st(31,46,140,'dusk_stairs','west','top');k.st(31,46,144,'dusk_stairs','west','top');k.air(31,45,140);k.lan(31,45,140,true);k.lan(31,45,144,true);
  for(let z=140;z<=144;z++){k.sl(31,43,z,'small_riftstone_brick_slab');k.air(32,43,z);k.put(32,42,z,['small_riftstone_bricks','cobbled_riftstone','mossy_riftstone'])}}
 // ---- serre : deux grandes entrees, allee centrale et rond degage
 {const y=43;for(const x of[77,93]){for(let z=57;z<=59;z++)for(let v=1;v<4;v++)k.air(x,y+v,z);for(const z of[56,60])for(let v=1;v<5;v++)k.lg(x,y+v,z,'dusk_log');for(let z=56;z<=60;z++)k.lg(x,y+4,z,'dusk_wood','z')}
  for(let x=77;x<=93;x++)for(let z=55;z<=61;z++){const a=Math.abs(z-58);if(a<=1||Math.hypot(x-85,z-58)<3.3){if(/farmland|water/.test(k.is(x,y-1,z)||''))k.put(x,y-1,z,'rift_dirt');k.put(x,y,z,['cobbled_riftstone','cobbled_riftstone','small_riftstone_bricks','mossy_riftstone']);if(!/lantern/.test(k.is(x,y+1,z)||''))k.air(x,y+1,z)}}}
 // ---- scierie : les outils laissent la place le long du mur
 {const y=43;for(const[x,z]of[[37,12],[36,13],[37,13]])k.air(x,y,z);k.put(29,y,3,'minecraft:crafting_table');k.put(29,y,4,'minecraft:grindstone',{face:'floor',facing:'east'})}
 return{k}};
