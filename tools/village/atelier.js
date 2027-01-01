// The workshop: the airship's engine room, in the tail that stayed closed and lies on the ground (asked by the team, 27 December
// 2026; it replaces the northern hangar). Broken condenser in the centre, flywheel and motors, gallery, overhead crane, propeller.
'use strict';
/** e: envelope {A,Ry,Rz,cen,rib}. Places the marker of the condenser and the chests. */
module.exports=function atelier(k,R,e){const X=k.VX,Z=k.VZ,F=74,x0=X+38,x1=X+54;
 const ins=(x,y,z)=>{const s=(x-e.X)/e.A;if(Math.abs(s)>=1)return false;const r=e.rib(s);return Math.hypot((y-e.cen(x))/(e.Ry*r),(z-Z)/(e.Rz*r))<=1.01};
 const skin=(x,y,z)=>ins(x,y,z)&&(!ins(x,y+1,z)||!ins(x,y-1,z)||!ins(x,y,z+1)||!ins(x,y,z-1)||!ins(x+1,y,z));
 const half=(x,y)=>{let q=0;while(ins(x,y,Z+q+1)&&!skin(x,y,Z+q+1))q++;return q}; // last free cell
 for(let x=x0;x<e.X+e.A;x++)for(let y=F-1;y<136;y++)for(let z=Z-36;z<=Z+36;z++){if(!ins(x,y,z))continue;const g=k.gy(x,z),sk=skin(x,y,z),dy=y-e.cen(x),a=Math.atan2(dy/e.Ry,(z-Z)/e.Rz),j=a/Math.PI*14,on=Math.round(j)%2==0&&Math.abs(j-Math.round(j))<.5/(Math.max(3,e.rib((x-e.X)/e.A)*e.Ry)*Math.PI/14);
  if(y<F&&!sk)continue;
  if(x==x0){ // partition towards the street, large open door
   const gate=z>=Z-1&&z<=Z+7&&y<=F+7;if(y<=F){k.put(x,y,z,'dusk_planks');continue}if(gate){k.air(x,y,z);continue}
   const torn=y>F+15&&k.vn(z/2.4,y/2.4)>.56;if(torn&&!sk){k.air(x,y,z);continue}
   if(sk)k.put(x,y,z,'brass_hull_plating');else if((z-Z-3)%5==0)k.lg(x,y,z,'dusk_log');else if(y==F+8||y==F+15)k.lg(x,y,z,'dusk_log','z');else k.put(x,y,z,y<F+3?'brass_hull_plating':k.vn(z/3,y/2)>.62?'mist_planks':'dusk_planks');continue}
  if(sk){if((x-e.X+e.A)%8==0)k.put(x,y,z,'brass_hull_plating');
   else if(y<=F+7){const port=(y==F+4||y==F+5)&&(x-x0)%5>2;k.put(x,y,z,port?(k.ch(.3)?null:'rift_glass'):k.vn(x/4,y/1.5+z)>.5?'dusk_planks':'brass_hull_plating')}
   else if(on)k.lg(x,y,z,'dusk_log','x');
   else{const p=k.ns(Math.floor((x-e.X+e.A)/8)*7+3,Math.floor(j)*5+2);if(p<.1&&k.vn(x/1.8,z/1.8+y)>.3)k.air(x,y,z);else k.put(x,y,z,p>.45?'therift:airship_canvas':'therift:worn_airship_canvas')}continue}
  if(y==F){k.put(x,y,z,(x-x0)%4==0?'brass_hull_plating':k.vn(x/3,z/3)>.66?'rift_planks':'dusk_planks');continue}
  k.air(x,y,z)}
 // frame of the door, leaf fallen inside
 for(const z of[Z-2,Z+8])for(let y=F+1;y<=F+8;y++){k.put(x0,y,z,'brass_hull_plating');k.lg(x0-1,y,z,'dusk_log')}for(let z=Z-2;z<=Z+8;z++){k.put(x0,F+8,z,'brass_hull_plating');k.lg(x0-1,F+8,z,'dusk_log','z')}
 for(let a=0;a<5;a++)for(let b=0;b<3;b++)if(k.ns(a+3,b+5)>.15)k.sl(x0+1+a,F+1,Z+8+b,a==0||a==4?'brass_hull_plating_slab':'dusk_slab');
 // condenser on its platform, in the axis of the door
 const cx=X+43,cz=Z+3;for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){const m=Math.max(Math.abs(a),Math.abs(b));m==2?(Math.abs(a)==2&&Math.abs(b)==2?k.put(cx+a,F+1,cz+b,'brass_hull_plating'):k.st(cx+a,F+1,cz+b,'dusk_stairs',Math.abs(b)==2?(b<0?'south':'north'):(a<0?'east':'west'))):k.put(cx+a,F+1,cz+b,'brass_hull_plating')}
 for(const[a,b,h]of[[-2,-2,4],[2,-2,4],[-2,2,1],[2,2,3]])for(let q=2;q<2+h;q++)k.put(cx+a,F+q,cz+b,'brass_crystal_pillar',{axis:'y'});
 for(let q=-2;q<=2;q++)k.put(cx+q,F+6,cz-2,'brass_hull_plating');k.put(cx+2,F+6,cz-1,'brass_hull_plating');
 k.marker(cx,F+2,cz,'therift:condenser');
 // flywheel and shaft to the propeller
 const vx=X+48,vy=80;for(let y=vy-5;y<=vy+5;y++)for(let z=Z-5;z<=Z+5;z++){const r=Math.hypot(y-vy,z-Z);if(r>=3.9&&r<5.1)k.put(vx,y,z,'brass_hull_plating');else if(r<1.5)k.put(vx,y,z,'brass_hull_plating');else if(r<4&&(y==vy||z==Z||Math.abs(Math.abs(y-vy)-Math.abs(z-Z))<.5))k.put(vx,y,z,'dusk_wood',{axis:'x'})}
 for(let x=vx-1;x<=X+58;x++)k.put(x,vy,Z,x%3==0?'brass_hull_plating':'polished_rift_slate');
 for(const x of[vx+2])for(let y=F+1;y<vy;y++)k.lg(x,y,Z,'dusk_log');
 // two motors lying down, the south one ripped open
 for(const s of[-1,1])for(let x=X+46;x<=X+51;x++){const c=Z+s*8;for(let y=F+1;y<=F+5;y++)for(let z=c-2;z<=c+2;z++){const r=Math.hypot(y-F-3,z-c);if(r>2.5||!ins(x,y,z)||skin(x,y,z))continue;if(s>0&&x<X+49&&y>F+3)continue;const end=x==X+46||x==X+51;k.put(x,y,z,r<1.1&&end?'brass_crystal_pillar':(x-X)%3==1?'brass_hull_plating':'polished_rift_slate',r<1.1&&end?{axis:'x'}:undefined)}}
 k.put(X+47,F+4,Z+8,'dusk_wood',{axis:'x'});k.sl(X+46,F+4,Z+9,'polished_rift_slate_slab');
 // gallery along the walls, broken railing, stairs to the north
 const G=F+6;for(const s of[-1,1])for(let x=x0+1;x<=X+51;x++){const q=half(x,G);for(let i=0;i<3;i++){const z=Z+s*(q-i);if(s>0&&x>X+43&&x<X+47)continue;if(!k.is(x,G,z))k.sl(x,G,z,i==2&&k.ch(.1)?'mist_slab':'dusk_slab','top');if(i==2&&!k.is(x,G+1,z)&&k.ch(.72))k.put(x,G+1,z,'dusk_fence')}if((x-x0)%4==1&&!k.is(x,F+1,Z+s*(q-2)))for(let y=F+1;y<G;y++)if(!k.is(x,y,Z+s*(q-2)))k.lg(x,y,Z+s*(q-2),'dusk_log')}
 {const zz=Z-half(X+45,G)+3;for(let i=0;i<6;i++)for(const b of[0,1]){const x=x0+2+i,y=F+1+i;for(let u=y;u<y+4;u++)k.air(x,u,zz+b);k.st(x,y,zz+b,'dusk_stairs','east');if(i>1&&b==0)k.st(x,y-1,zz+b,'dusk_stairs','west','top')}
  for(let x=x0+7;x<=X+47;x++)for(let z=Z-half(x,G);z<=zz+1;z++){if(!k.is(x,G,z))k.sl(x,G,z,'dusk_slab','top');if(/fence/.test(k.is(x,G+1,z)||'')&&z<=zz)k.air(x,G+1,z);if(z==zz+1&&x>x0+7)k.put(x,G+1,z,'dusk_fence')}}
 // overhead crane: crossbeam, hoist and hanging plate
 {const px=X+42,py=F+16,q=half(px,py);for(let z=Z-q-1;z<=Z+q+1;z++){k.put(px,py,z,'dusk_wood',{axis:'z'});k.put(px,py-1,z,(z-Z)%3?'brass_hull_plating':'dusk_wood',(z-Z)%3?undefined:{axis:'z'})}
  for(let y=py-2;y>F+10;y--)k.put(px,y,Z+5,'minecraft:chain',{axis:'y',waterlogged:false});for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)k.put(px+a,F+10,Z+5+b,a&&b?'brass_hull_plating':'polished_rift_slate');
  for(let y=py-2;y>F+12;y--)k.put(px,y,Z-4,'minecraft:chain',{axis:'y',waterlogged:false})}
 // workbenches, shelving, stores
 const lo=(x,s,n)=>Z+s*(half(x,F+1)-n);
 {const n=lo(x0+1,-1,0),s=lo(x0+1,1,0);k.chest(x0+1,F+1,n+2,'east','warehouse');k.barrel(x0+1,F+1,n+4,'warehouse_parts');k.put(x0+1,F+2,n+4,'minecraft:barrel',{facing:'east',open:false});k.put(x0+1,F+1,n+5,'minecraft:barrel',{facing:'up',open:true});
  k.put(x0+1,F+1,s-1,'minecraft:crafting_table');for(const q of[2,3])k.sl(x0+1,F+1,s-q,'dusk_slab','top');k.put(x0+1,F+2,s-3,'minecraft:candle',{candles:2,lit:false,waterlogged:false});k.barrel(x0+1,F+1,s-4,'warehouse_parts');
  for(let q=1;q<5;q++)k.sl(x0+1,F+3,s-q,'mist_slab')}
 {const x=X+50,z=Z-half(x,G);k.air(x,G+2,z);k.chest(x,G+1,z,'south','warehouse');k.gallery=[x,G+1,z]}
 // ember forge, backed against the south wall: the heart of the hidden temple lights it again (asked by the team, 27 December 2026)
 // placed at the very end (village.js): the random draw of the rest of the village does not move
 k.poseForge=()=>{const fx=X+44,q=half(fx,F+1),bz=Z+q-2,cell=[],P=(x,y,z,n,p)=>{k.put(x,y,z,n,p);cell.push([x,y,z])},Ai=(x,y,z)=>{k.air(x,y,z);cell.push([x,y,z])};
  for(let x=fx-3;x<=fx+3;x++)for(let z=bz-3;z<=bz+2;z++){if(x>=X+46&&z<bz-1)continue;for(let y=F+1;y<=F+5;y++)if(ins(x,y,z)&&!skin(x,y,z))Ai(x,y,z);if(x<X+46||z>bz-2)P(x,F,z,Math.abs(x-fx)==3||z==bz-3?'brass_hull_plating':'polished_rift_slate')}
  // block, hearth between two braziers, hood and duct up to the roof
  for(let y=F+1;y<=F+4;y++)for(let x=fx-2;x<=fx+2;x++)for(let z=bz;z<=bz+2;z++){const bord=Math.abs(x-fx)==2;if(y==F+4&&bord)continue;P(x,y,z,bord?(y==F+3?'polished_rift_slate':'rift_slate_bricks'):y==F+4?'brass_hull_plating':'rift_slate_bricks')}
  for(const e of[-1,1])P(fx+e*2,F+4,bz,'therift:ember_brazier',{lit:false});
  P(fx,F+2,bz,'therift:ember_forge',{facing:'north',lit:false});P(fx,F+1,bz,'engraved_brass');for(const e of[-1,1]){P(fx+e,F+1,bz,'therift:ember_channel',{lit:false});P(fx+e,F+2,bz,'polished_rift_slate');P(fx+e,F+3,bz,'brass_hull_plating')}P(fx,F+3,bz,'engraved_brass');
  let haut=F+5;while(haut<132&&(ins(fx,haut,bz+1)||haut<F+6))haut++;for(let y=F+5;y<=haut+4;y++)for(let a=-1;a<=1;a++)for(let b=0;b<=2;b++){if(!a&&b==1){Ai(fx+a,y,bz+b);continue}P(fx+a,y,bz+b,y%5==0||y==haut+4?'brass_hull_plating':(a+b+y)%4==0?'cobbled_rift_slate':'rift_slate_bricks')}
  P(fx,F+5,bz+1,'therift:ember_channel',{lit:false});
  // anvil, trough and channels on the floor towards the hearth
  P(fx-3,F+1,bz-2,'minecraft:anvil',{facing:'west'});P(fx-3,F+1,bz+1,'minecraft:barrel',{facing:'up',open:false});
  for(let z=bz-3;z<bz;z++)P(fx,F,z,'therift:ember_channel',{lit:false});
  k.forge={p:[fx,F+2,bz],haut:[fx,haut+4,bz+1],cell}};
 // gaps: daylight comes in through the roof, rubble underneath
 R.bite(X+47,106,Z-10,4.5,{frame:.75,deb:.2,min:F+12});R.bite(X+41,100,Z+20,3.5,{frame:.7,deb:.2,min:F+12});
 for(let q=0;q<26;q++){const x=k.ri(x0+1,X+51),z=Z+k.ri(-15,15);if(ins(x,F+1,z)&&!k.is(x,F+1,z)&&k.is(x,F,z)&&Math.abs(z-cz)>1)k.put(x,F+1,z,k.pick(['minecraft:cobweb','rift_moss_carpet','rift_moss_carpet','glow_mushroom']),undefined)}
 // tail propeller: three blades, the bottom one broken in the ground
 {const hx=X+58;for(let a=0;a<2;a++)for(let b=-1;b<=1;b++)for(let c=-1;c<=1;c++)if(Math.abs(b)+Math.abs(c)<2||a==0)k.put(hx+a,vy+b,Z+c,'brass_hull_plating');
  for(const[t,L]of[[.5,14],[2.6,14],[4.72,5]])for(let r=1;r<=L;r+=.5)for(const v of[-.9,0,.9]){if(r<3&&v)continue;const y=Math.round(vy+Math.sin(t)*r+Math.cos(t)*v),z=Math.round(Z+Math.cos(t)*r-Math.sin(t)*v);if(y>k.gy(hx,z))k.put(hx,y,z,r>L-1.2?'brass_hull_plating':'dusk_planks')}}
 k.atelier={x:cx,y:F+1,z:cz};k.inShip=(x,z)=>x>=x0&&ins(x,F+2,z)};
