// Secret islet west of the temple (28 December 2026, asked by the team: one could not tell what this island was). The same giant as at the
// temple, small and in ruins: brazier in the mouth, chest in front, broken stairs turned towards the mountain. Reached by grapple or glider.
// Its own randomness: the rest of the island does not move when it is retouched.
'use strict';
module.exports=function ilot(m,data){const{put,at,air,vn,ROC}=m;let sd=2812;const r=()=>(sd=(Math.imul(sd,1664525)+1013904223)>>>0)/4294967296,un=l=>l[(r()*l.length)|0];
 const X=62,Y=120,Z=150,H=new Map(),cle=(x,z)=>x*1000+z,sol=(x,z)=>H.get(cle(x,z)),libre=(x,y,z)=>!at(x,y,z);
 // ---- land: irregular edge, bump behind the head, spiky underside
 for(let x=X-17;x<=X+17;x++)for(let z=Z-17;z<=Z+17;z++){const a=x-X,b=z-Z,q=Math.hypot(a/13.5,b/12.5)/(.74+vn(x/4,z/4,71)*.42);if(q>=1)continue;
  const plat=Math.abs(b)<4&&a>-7,h=Y+(plat?0:Math.round(Math.max(0,(-a-3)/5)*(1-q)*2.2+(vn(x/5,z/5,75)-.45)*1.6*(q<.85?1:0)-(q>.86&&vn(x/3,z/3,76)>.5?1:0)));
  const d=Math.round(3+(1-q)*(9+vn(x/2.5,z/2.5,72)*9)+(vn(x/1.6,z/1.6,73)>.72?4*(1-q)+1:0));H.set(cle(x,z),h);
  for(let y=Y-d;y<=h;y++)put(x,y,z,y==h?'rift_grass_block':y>h-3?'rift_dirt':un(ROC))}
 // ---- the head: the face of the facade, turned towards the temple, half buried
 const T=['L2 L2 L1','A3 L2 L2 L1','L3 L3 L3 L2 L1 L1','A2 A2 A2 A2 A2 A1 L1','A2 A3 A3 A3 A3 A2 A1 A0','A3 S3 S3 S3 S3 S2 A1 A0','A3 A1 E0 E0 A1 S2 A1 A0','A4 A1 E0 E0 A1 A2 A1 A0','A4 A2 S2 S2 S2 A2 A1 A0','A5 A4 A2 A3 A3 A2 A1 A0','A4 A3 A2 A3 A3 A2 A1 A0','S3 S3 S3 S3 A2 A2 A1 A0','B0 B0 B0 S3 A2 A1 A0','B0 B0 B0 S3 A2 A1 A0','B0 B0 B0 S3 A2 A1','S3 S3 S3 S3 A2 A1','A2 A2 A2 A2 A1'].map(l=>l.split(' '));
 const C=57,F=Y-2,peau=(y,z)=>{const n=vn(z/2.5,y/2.5,81);return n>.68?'mossy_riftstone':r()<.16?'cobbled_rift_slate':'rift_slate'};
 // break: the top of the north temple of the head is missing, on a slant
 const casse=(t,y)=>y>F+15.5+t*.95+(vn(t/2,y/2,83)-.5)*2.4;
 T.forEach((l,j)=>l.forEach((c,t)=>{const y=F+T.length-j,d=+c[1];for(const e of t?[-1,1]:[1]){if(casse(e*t,y))continue;const dos=-Math.round(5.5*Math.sqrt(Math.max(0,1-(t/8.4)**2-((y-F-7)/12.5)**2)))-1;
  for(let k=dos;k<=d;k++){const z=Z+e*t,B=c[0]=='B';if(B&&k>=-1){air(C+k,y,z);continue}
   put(C+k,y,z,B&&k==-2?'polished_rift_slate':k==d&&c[0]=='S'?'crystal_sandstone':k==d&&c[0]=='L'?'temple_brass_plate':k==d&&c[0]=='E'?'polished_rift_slate':peau(y,z+k))}}}));
 // ---- offering: brazier in the mouth, chest in front (same places as before)
 for(let z=Z-2;z<=Z+2;z++)for(let x=C-1;x<=C+3;x++)put(x,Y,z,'temple_paving');
 put(59,Y+1,Z,'ember_brazier',{lit:false});put(61,Y+1,Z,'minecraft:chest',{facing:'east',type:'single',waterlogged:false},data.chest('temple_secret'));
 // ---- worn forecourt, a medallion, two rows of broken columns
 for(let x=61;x<=74;x++)for(let z=Z-3;z<=Z+3;z++){if(sol(x,z)===undefined)continue;const b=Math.abs(z-Z);if(b==3?r()<.35:b==2?r()<.75:r()<.93)put(x,Y,z,b==2?un(['temple_tiles','cracked_temple_bricks','mossy_temple_bricks']):un(['temple_paving','temple_tiles','temple_tiles','mossy_temple_bricks','cracked_temple_bricks']))}
 put(66,Y,Z,'temple_medallion');
 const col=(x,z,h,cap)=>{const y=sol(x,z);if(y===undefined)return;put(x,y,z,'temple_bricks');put(x,y+1,z,'temple_pillar_base');for(let q=2;q<=h;q++)put(x,y+q,z,'temple_pillar',{axis:'y'});if(cap)put(x,y+h+1,z,'temple_pillar_capital')};
 col(64,Z-6,5,1);col(65,Z+6,4,1);col(69,Z-5,2);col(70,Z+5,3);
 // piece of lintel left on the north column
 for(const[b,q]of[[-7,'temple_stone'],[-6,'temple_stone'],[-5,'temple_stone_slab']])put(64,sol(64,Z-6)+7,Z+b,q,/slab/.test(q)?{type:'bottom',waterlogged:false}:undefined);
 // shaft fallen in the grass and shard of the headdress, to the north: what the head is missing
 const pose=(x,z,q,p)=>{const y=sol(x,z);if(y!==undefined&&libre(x,y+1,z))put(x,y+1,z,q,p)};
 for(let x=66;x<=70;x++)pose(x,Z-8,'temple_pillar',{axis:'x'});
 for(const[x,z,h,q]of[[60,-9,2,'rift_slate'],[61,-9,1,'temple_brass_plate'],[60,-8,1,'rift_slate'],[61,-10,1,'cobbled_rift_slate'],[59,-9,1,'mossy_riftstone']])for(let k=1;k<=h;k++){const y=sol(x,Z+z);if(y!==undefined)put(x,y+k,Z+z,q)}
 // ---- stairs that rose towards the mountain, broken. Thirteen blocks of void: impossible to jump (The Rift's gravity included)
 let bout=66;while(sol(bout+1,Z)!==undefined&&sol(bout+1,Z-1)!==undefined&&sol(bout+1,Z+1)!==undefined)bout++;
 for(let k=0;k<6;k++){const x=bout-4+k,y=Y+1+k;for(let b=-1;b<=1;b++){if(k==5&&b!=1||k==4&&b==-1)continue;put(x,y,Z+b,'temple_stone_stairs',{facing:'east',half:'bottom',shape:'straight',waterlogged:false});const e=sol(x,Z+b)!==undefined?y-Y+1:Math.max(1,5-(k>>1));for(let q=1;q<=e;q++)if(libre(x,y-q,Z+b))put(x,y-q,Z+b,un(['temple_bricks','temple_bricks','cracked_temple_bricks','mossy_temple_bricks']))}}
 for(const b of[-2,2]){const y=sol(bout-5,Z+b);if(y!==undefined){put(bout-5,y+1,Z+b,'temple_stone');put(bout-5,y+2,Z+b,b<0?'temple_pillar_base':'temple_stone_slab',b<0?undefined:{type:'bottom',waterlogged:false})}}
 // the other end, clinging to the edge of the mountain
 {let x0=0,y0=0;for(let x=84;x<110&&!x0;x++){let y=150;while(y>110&&!/grass_block|dirt|stone|slate/.test(at(x,y,Z)||''))y--;if(y>115){x0=x;y0=y}}
  for(let x=x0-1;x<=x0+5;x++)for(let b=-1;b<=1;b++){if(x==x0-1&&b==1)continue;if(x>x0+1){let y=y0+4;while(!/grass_block|dirt|stone/.test(at(x,y,Z+b)||''))y--;if(r()<1.1-(x-x0)*.14)put(x,y,Z+b,un(['temple_paving','temple_tiles','mossy_temple_bricks']));continue}for(let y=y0+1;y<y0+5;y++)if(at(x,y,Z+b))air(x,y,Z+b);put(x,y0,Z+b,un(['temple_paving','temple_tiles','mossy_temple_bricks']));for(let q=1;q<(x<x0?2:4);q++)if(x<x0+1)put(x,y0-q,Z+b,un(['temple_bricks','cracked_temple_bricks','mossy_temple_bricks']))}
  for(const[b,h]of[[-2,4],[2,2]]){for(let q=-2;q<=0;q++)put(x0+1,y0+q,Z+b,'temple_bricks');put(x0+1,y0+1,Z+b,'temple_pillar_base');for(let q=2;q<=h;q++)put(x0+1,y0+q,Z+b,'temple_pillar',{axis:'y'});if(h>3)put(x0+1,y0+h+1,Z+b,'temple_pillar_capital')}}
 // ---- trees: one in the break of the head, one at the south edge, a small one behind
 const arbre=(x,y,z,h,R,q,pen)=>{let a=x,c=z;for(let k=0;k<h;k++){put(a,y+k,c,q+'_log',{axis:'y'});if(pen&&k&&k%2==0&&k<h-1){a+=pen[0];c+=pen[1];put(a,y+k,c,q+'_log',{axis:'y'})}}const s=y+h-1;
  for(let i=-R;i<=R;i++)for(let j=-2;j<=2;j++)for(let l=-R;l<=R;l++)if(Math.hypot(i,j*1.45,l)<R+.15-r()*.5&&libre(a+i,s+j,c+l))put(a+i,s+j,c+l,q+'_leaves')};
 const dehors=(x,z,h,R,q,p)=>arbre(x,sol(x,z)+1,z,h,R,q,p);
 {let y=F+20;while(y>Y&&libre(C-2,y,Z+4))y--;put(C-2,y,Z+4,'rift_grass_block');put(C-2,y-1,Z+4,'rift_dirt')}
 {let y=F+20;while(y>Y&&libre(C-2,y,Z-4))y--;put(C-2,y,Z-4,'rift_dirt');arbre(C-2,y+1,Z-4,4,3,'rift',[-1,-1])}
 dehors(66,Z+8,6,3,'rift',[0,1]);if(sol(51,Z+5)!==undefined)dehors(51,Z+5,4,2,'dusk');
 // ---- ivy on the head and the columns, moss, grasses, mushrooms
 const D=[['north',0,-1],['south',0,1],['west',-1,0],['east',1,0]],dur=n=>n&&/slate$|riftstone$|sandstone$|temple_(stone|bricks|pillar|brass_plate)$/.test(n);
 for(let k=0;k<420;k++){const x=50+(r()*22|0),z=Z-10+(r()*21|0),y=Y+3+(r()*14|0),[f,a,b]=un(D);if(!libre(x,y,z)||!dur(at(x+a,y,z+b)))continue;if(f=='west'&&Math.abs(z-Z)<6&&x>C&&r()<.82)continue;if(x<C+4&&vn(z/3+x/3,y/6,84)<.45)continue;
  for(let q=0;q<2+r()*5;q++){if(!libre(x,y-q,z)||!dur(at(x+a,y-q,z+b)))break;put(x,y-q,z,'rift_ivy',{[f]:true})}}
 for(const[k,h]of H){const x=k/1000|0,z=k%1000;if(at(x,h,z)!='therift:rift_grass_block'||!libre(x,h+1,z))continue;const w=r(),pres=vn(x/3,z/3,85);
  if(w<.05)put(x,h+1,z,un(['golden_reef_flower','blue_reef_flower','golden_lantern_flower']));else if(w<.13&&pres>.45&&libre(x,h+2,z)){put(x,h+1,z,'tall_rift_grass',{half:'lower'});put(x,h+2,z,'tall_rift_grass',{half:'upper'})}else if(w<.17+pres*.35)put(x,h+1,z,'rift_short_grass')}
 for(const[x,b]of[[54,-7],[63,7],[56,8]]){const y=sol(x,Z+b);if(y!==undefined&&(libre(x,y+1,Z+b)||/grass$|flower/.test(at(x,y+1,Z+b))))if(!/tall/.test(at(x,y+1,Z+b)||''))put(x,y+1,Z+b,'glow_mushroom',{lit:true})}
 // ---- roots hanging under the land
 for(const[k]of H){const x=k/1000|0,z=k%1000;if(r()>.16)continue;let y=Y-24;while(libre(x,y,z))y++;const n=1+(r()*4|0);if(!/riftstone|dirt/.test(at(x,y,z)))continue;for(let q=1;q<=n;q++)put(x,y-q,z,q==n?'hanging_roots':'hanging_roots_plant')}
 return{coffre:[61,Y+1,Z],feu:[59,Y+1,Z]}};
