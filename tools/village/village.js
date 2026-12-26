// Le village abandonne de l'ile de crash : une rue de maisons en ruine sous la carcasse d'un dirigeable geant (choix de
// Luc, 26 decembre 2026). Appele par tools/make_island.js sur une zone de l'ile encore sans village.
//
// Lieux : enveloppe eventree (couples de laiton, lisses de bois, lambeaux de toile), nacelle brisee avec le refuge
// (seule lumiere du village, lits, repere therift:village_spawn), huit maisons abimees chacune a sa facon, hangar du
// condensateur au nord (repere therift:condenser), serre au sud-est, cimetiere au sud-ouest, champs en friche au sud,
// quai a l'est. ruine.js : degats et vegetation ; kit.js : maisons, arbres, chemins ; pose.js : ce qui doit tenir en jeu.
'use strict';
const{Kit,D}=require('./kit.js'),ruine=require('./ruine.js'),settle=require('./pose.js');
/** Toile de l'enveloppe, par pans : surtout usee, quelques pans encore clairs. */
const canvas=['therift:airship_canvas','therift:worn_airship_canvas','therift:worn_airship_canvas','therift:worn_airship_canvas'];
/** nbt : fabrique les donnees des coffres, tonneaux et reperes. Rend le kit (reperes et lieux, pour les controles). */
module.exports=function village(grid,nbt){
const k=new Kit(grid,23),X=k.VX,Z=k.VZ;k.markers=[];k.chests=[];
k.marker=(x,y,z,id)=>{k.markers.push({id,x,y,z});k.g.set(x,y,z,'minecraft:structure_block',{mode:'data'},nbt.marker(id))};
k.chest=(x,y,z,f,t)=>{k.chests.push([x,y,z,t]);k.g.set(x,y,z,'minecraft:chest',{facing:f,type:'single',waterlogged:false},nbt.chest(t))};
k.barrel=(x,y,z,t)=>{k.chests.push([x,y,z,t]);k.g.set(x,y,z,'minecraft:barrel',{facing:'up',open:false},nbt.barrel(t))};
// Piste B : le village sous la carcasse

k.clear((x,z)=>Math.hypot((x-X)/1.15,z-Z)<64);
for(let x=X-80;x<X+82;x++)for(let z=Z-70;z<Z+70;z++){const r=Math.hypot((x-X)/1.15,z-Z),t=k.gy(x,z);if(r>=68||t<=0)continue;const e=Math.max(0,(r-54)/14),s=e*e*(3-2*e);k.level(x,z,Math.round((73.7+(k.vn(x/12,z/12)-.5)*2)*(1-s)+t*s))}
// tranchee labouree par le nez, a l'ouest
for(let x=X-66;x<X-30;x++)for(let z=Z-16;z<=Z+16;z++){const e=Math.abs(z-Z)/(5+(x-X+66)*.22);if(e<1&&k.gy(x,z)>0)k.level(x,z,Math.round(k.gy(x,z)-3*(1-e*e)),k.pick(['rift_dirt','rift_dirt','riftstone','rift_grass_block']));else if(e<1.35&&k.gy(x,z)>0)k.level(x,z,k.gy(x,z)+k.ri(1,2),k.pick(['rift_dirt','rift_grass_block']))}
// enveloppe : ellipsoide couche, nez a l'ouest enfonce, queue levee
const A=56,Ry=27,Rz=25,CY=73+3,pitch=.07;const cen=x=>CY+(x-X)*pitch;
const rib=s=>s<0?Math.sqrt(Math.max(0,1-(-s)**2.4)):Math.sqrt(Math.max(0,1-s**2));

const NS=14; // lisses
const hole=(i,j)=>{const v=k.ns(i*3+5,j*7+1);return v};
for(let x=X-A;x<=X+A;x++){const s=(x-X)/A,R=rib(s),c=cen(x),i=Math.floor((x-X+A)/8),onR=(x-X+A)%8==0;const seen=new Set();
 for(let t=0;t<=Math.PI+.001;t+=.012){const y=Math.round(c+Math.sin(t)*Ry*R),z=Math.round(Z+Math.cos(t)*Rz*R),key=y+','+z;if(seen.has(key))continue;seen.add(key);const g=k.gy(x,z);if(g>=0&&y<=g-2)continue;const jj=t/Math.PI*NS,j=Math.floor(jj),onS=Math.abs(jj-Math.round(jj))<.5/ (Math.max(3,R*Ry)*Math.PI/NS)*1.0&&R>.2;
  const nose=s<-.86;
  if(nose){if(k.ns(x,y*31+z)>.12)k.put(x,y,z,onR||onS?'brass_hull_plating':'polished_rift_slate');continue}
  if(onR){k.put(x,y,z,'brass_hull_plating');if(R>.5){const y2=Math.round(c+Math.sin(t)*(Ry*R-1)),z2=Math.round(Z+Math.cos(t)*(Rz*R-1));k.put(x,y2,z2,'dusk_wood',{axis:'x'})}continue}
  if(onS){if(hole(i+50,j)>.12)k.lg(x,y,z,'dusk_log','x');continue}
  // toile : pans entiers, bord bas en lambeaux
  const h=hole(i,j),side=t<Math.PI/2?0:1;const frac=jj-j;const m=k.vn(i*.42+3,j*.33+8),keep=m>.54;if(keep){const low=side?frac:1-frac,jn=side?j+1:j-1,below=k.vn(i*.42+3,jn*.33+8)>.54;const rag=k.vn(x/1.7+j*9,i*3);if(!below&&low>.3+rag*.7)continue;if(k.ns(x*3,y*7+z)<.03)continue;k.put(x,y,z,canvas[k.ns(i*5+2,j*11+3)<.34&&t>.5&&t<2.6?0:1])}}
}
// trous dans l'armature : deux couples rompus, debris au sol
const RR=ruine(k);RR.bite(X+10,101,Z+6,9,{frame:.25,deb:0});RR.bite(X-22,97,Z-10,7,{frame:.3,deb:0});RR.bite(X+30,90,Z+21,7,{frame:.3,deb:0});RR.bite(X-6,92,Z+22,8,{frame:.35,deb:0});RR.bite(X-34,90,Z+17,6,{frame:.4,deb:0});RR.fall(X-58,66,Z-34,X+60,112,Z+34);
// empennage : trois ailerons a la queue
{const x0=X+A-14;for(let a=0;a<17;a++)for(let b=0;b<13;b++){if(b>4+a*.62)continue;const x=x0+a,R=rib(Math.min(1,(x-X)/A)),c=cen(x);const ed=b>=Math.floor(4+a*.62)||a==16||a==0,m=ed?'brass_hull_plating':(a%4==0?'dusk_planks':k.ns(a,b)>.25?canvas[1]:null);if(!m)continue;k.put(x,Math.round(c+R*Ry)+b,Z,m);k.put(x,Math.round(c),Math.round(Z+R*Rz)+b,m);k.put(x,Math.round(c),Math.round(Z-R*Rz)-b,m)}}
// coque (nacelle) : vraie forme de bateau
function hull(cx,cy,cz,L,B,H,roll,o={}){const cr=Math.cos(roll),sr=Math.sin(roll);const ins=(x,y,z)=>{const s=(x-cx)/(L/2);if(Math.abs(s)>1)return null;let v=(y-cy)*cr-(z-cz)*sr,u=(z-cz)*cr+(y-cy)*sr;const f=s>0?1-s**2.6:1-(-s)**5*.55;const sheer=1.8*s*s+(s>0?1.6*s**3:0);const keel=(s>.35?((s-.35)/.65)**2*H*.75:0)+(s<-.8?((-s-.8)/.2)*2:0);const top=H+sheer;if(v<keel||v>top)return null;const q=(v-keel)/(top-keel);const w=B/2*Math.sqrt(Math.max(0,f))*Math.min(1,.34+.72*Math.sqrt(q));if(Math.abs(u)>w)return null;return{s,u,v,w,top,keel}};
 for(let x=Math.floor(cx-L/2);x<=cx+L/2;x++)for(let y=cy-6;y<=cy+H+6;y++)for(let z=cz-B;z<=cz+B;z++){const c=ins(x,y,z);if(!c)continue;const out=!ins(x,y-1,z)||!ins(x,y,z-1)||!ins(x,y,z+1)||!ins(x-1,y,z)||!ins(x+1,y,z);const up=!ins(x,y+1,z),i=x-Math.floor(cx-L/2);if(o.gap&&Math.abs(c.s-o.gap)<.09+k.ns(y,z)*.05)continue;
  if(up&&!out)k.put(x,y,z,'dusk_planks');else if(up)k.put(x,y,z,'brass_hull_plating');else if(out){const wl=Math.abs(c.v-c.top+2)<.6;if(wl){k.put(x,y,z,'rift_planks');continue}if(i%5==0)k.lg(x,y,z,'dusk_log');else if(c.v-c.top<-3.2&&c.v-c.top>-5.4&&i%5>1&&i%5<5&&c.s<.7&&c.s>-.9)k.put(x,y,z,i%5==2||i%5==3?'rift_glass':'dusk_planks');else k.put(x,y,z,c.v<c.keel+1.2?'brass_hull_plating':(k.vn(x/5,y*1.0)>.62?'mist_planks':'dusk_planks'))}
  else if(Math.abs(c.v-3)<.5)k.put(x,y,z,'rift_planks');else k.air(x,y,z)}
 return ins}
const ins=hull(X+14,73,Z-7,44,13,10,.07,{gap:.3});
// chateau arriere sur la nacelle + lanternes
k.house({x:X-6,z:Z-11,y:83,L:10,W:9,ridge:'x',floors:1,low:1,roof:'brass_hull_plating',trim:'dusk',wall:'rift_planks',base:'dusk_planks',door:{side:'a1',at:4},porch:false,noplinth:1});
for(let i=-7;i<=33;i+=5)for(const s of[-1,1]){for(let y=90;y>80;y--)for(let q=8;q>0;q--)if(k.is(X+i,y,Z-7+s*q)=='therift:brass_hull_plating'&&!k.is(X+i,y+1,Z-7+s*q)){k.put(X+i,y+1,Z-7+s*q,'dusk_fence');if(i%10==3||1)k.lan(X+i,y+2,Z-7+s*q);y=0;break}}
// maisons : recuperation, sous la carcasse, collees le long d'une rue
const pal=[{wall:'mist_planks',roof:'brass_hull_plating',trim:'dusk'},{wall:'rift_planks',roof:'dusk',trim:'mist'},{wall:'white_banded_stone',roof:'rift',trim:'dusk'},{wall:'bone_planks',roof:'brass_hull_plating',trim:'rift'},{wall:'mist_planks',roof:'dusk',trim:'rift'}];
const H=[[X-36,Z+7,9,7,'x',2,{side:'b0',at:4},0],[X-25,Z+8,9,7,'z',1,{side:'a0',at:3},1],[X-15,Z+8,11,7,'x',2,{side:'b0',at:5},2],[X+0,Z+10,9,7,'x',1,{side:'b0',at:2},3],[X+20,Z+9,9,7,'z',2,{side:'a0',at:3},4],[X+31,Z+7,9,7,'x',1,{side:'b0',at:4},0],[X-36,Z-13,9,7,'x',1,{side:'b1',at:4},4],[X-24,Z-17,9,7,'z',2,{side:'a1',at:3},3]];
const R=ruine(k);const HS=H.map(([x,z,L,W,r,F,d,p])=>k.house({x,z,L,W,ridge:r,floors:F,door:d,jetty:F>1?'b':0,chimney:1,shutter:'dusk',...pal[p]}));
const bx=h=>{const w=h.ridge=='x'?h.L:h.W,l=h.ridge=='x'?h.W:h.L;return[h.x-3,h.y0,h.z-3,h.x+w+2,h.ye+h.W+3,h.z+l+2]};
// chaque maison a sa facon d'etre detruite : [fraction x, hauteur, fraction z, rayon]
const DG=[ [[.95,1,.1,5.2],[.1,.95,.9,3]], [[.5,1.05,.5,4.6]], [[.05,.8,.2,6.2],[.75,1.05,.4,3.2]], [[.5,.9,.5,7.5]], [[.2,.95,.1,5],[.9,.55,.2,3.4]], [[.85,.9,.3,5.5]], [[.2,1,.8,4.8],[.8,.45,1,3]], [[.9,.85,.9,6.3]] ];
HS.forEach((h,i)=>{const b=bx(h),w=b[3]-b[0]-4,l=b[5]-b[2]-4,ht=h.ye+h.W/2-h.y0;R.wear(b,{lit:i==2||i==6,door:i%3!=0});for(const[a,y,c,r]of DG[i])R.bite(h.x+a*(w-1),h.y0+y*ht,h.z+c*(l-1),r,{sy:.85,min:h.y0+1,frame:i==3?.35:.6,deb:.16});
 // mobilier renverse
 for(let q=0;q<5;q++){const X=h.x+k.ri(1,w-2),Z=h.z+k.ri(1,l-2);if(!k.is(X,h.y0+1,Z)&&k.is(X,h.y0,Z))k.put(X,h.y0+1,Z,...k.pick([['minecraft:barrel',{facing:k.pick(['north','east','up']),open:false}],['minecraft:cobweb',{}],['rift_moss_carpet',{}],['dusk_slab',{type:'bottom',waterlogged:false}]]))}
 R.fall(...b)});
// toiles jetees sur deux toits creves
for(const i of[1,5]){const h=HS[i],w=h.ridge=='x'?h.L:h.W,l=h.ridge=='x'?h.W:h.L;for(let a=-1;a<=w;a++)for(let c=-1;c<=l;c++){if(k.vn(a/2.5+i*9,c/2.5)<.36)continue;const X=h.x+a,Z=h.z+c;let y=h.ye+h.W+2;while(y>h.y0+2&&!k.is(X,y,Z))y--;const m=h.ridge=='x'?Math.abs(c-(l-1)/2):Math.abs(a-(w-1)/2);const want=Math.round(h.ye+3.4-m*.9);if(y<=want+1&&!k.is(X,want,Z))k.put(X,want,Z,canvas);else if(y>want)k.soft(X,y+1,Z,canvas)}}
// nacelle : breches, pont creve, bastingage arrache ; chateau arriere effondre
R.wear([X-9,76,Z-15,X+38,98,Z+2]);
R.bite(X+22,82,Z-7,6,{frame:.5,deb:.2});R.bite(X+31,79,Z-1,4,{frame:.75,deb:.2});
R.bite(X-8,79,Z-4,4.8,{frame:.45,deb:.3});R.bite(X-6,91,Z-12,6,{frame:.6,deb:.25,min:84});R.bite(X+4,92,Z-4,3.5,{frame:.6,min:84});R.fall(X-14,74,Z-19,X+42,98,Z+4);
// ===== refuge : la seule partie de la nacelle encore tenue, seule lumiere du village (reapparition des naufrages) =====
{const x0=X+5,x1=X+18,f=76,shell=(x,y,z)=>ins(x,y,z)&&(!ins(x,y-1,z)||!ins(x,y,z-1)||!ins(x,y,z+1)),top=(x,z)=>{for(let y=92;y>f;y--)if(ins(x,y,z))return y;return-1};
 for(let x=x0;x<=x1;x++)for(let z=Z-16;z<=Z+3;z++)for(let y=70;y<=92;y++){if(!ins(x,y,z))continue;const up=!ins(x,y+1,z),end=x==x0||x==x1;
  if(y<=f){k.put(x,y,z,shell(x,y,z)?(y<f-1?'brass_hull_plating':'dusk_planks'):'rift_planks')}
  else if(up)k.put(x,y,z,shell(x,y,z)&&!ins(x,y,z-1)|!ins(x,y,z+1)?'brass_hull_plating':'dusk_planks');
  else if(shell(x,y,z)||end)k.put(x,y,z,(x-x0)%4==0&&shell(x,y,z)?'dusk_log':k.ns(x*3+y,z*5+y)>.8?'mist_planks':k.ns(x+y*7,z)>.86?'rift_planks':'dusk_planks',(x-x0)%4==0&&shell(x,y,z)?{axis:'y'}:undefined);
  else k.air(x,y,z)}
 // pont au-dessus : debris retires, plafond etanche
 const zi=(x,y,d)=>{let z=Z-7;while(ins(x,y,z+d)&&!shell(x,y,z+d))z+=d;return z};   // derniere case libre
 // hublots
 for(const x of[X+7,X+15])for(const d of[-1,1]){const z=zi(x,80,d)+d;k.put(x,80,z,'rift_glass')}
 // porte sud et porche
 const dx=X+11;let zd=Z-7;while(ins(dx,f+1,zd+1))zd++;let zo=zd;while(ins(dx,f+3,zo+1))zo++;
 for(let z=zd;z<=zo+1;z++)for(let x=dx-1;x<=dx+1;x++)for(let y=f+1;y<=f+3;y++)k.air(x,y,z);
 for(let y=f+1;y<=f+3;y++)for(const s of[-1,1])k.lg(dx+s,y,zd,'dusk_log');k.lg(dx,f+3,zd,'dusk_log','x');
 for(let z=zd+1;z<=zo+1;z++)for(let y=f+1;y<=f+3;y++)for(const s of[-1,1])k.put(dx+s,y,z,'dusk_planks');
 for(let z=zd+1;z<=zo+1;z++)for(let x=dx-1;x<=dx+1;x++)k.put(x,f+4,z,'dusk_planks');
 for(const u of[0,1])k.put(dx,f+1+u,zd,'dusk_door',{facing:'north',half:u?'upper':'lower',hinge:'left',open:false,powered:false});
 const zp=zo+2;for(let z=zd;z<=zp+1;z++)for(let x=dx-2;x<=dx+2;x++){if(z<zo+2&&Math.abs(x-dx)>1)continue;k.put(x,f,z,'dusk_planks');for(let y=f-1;y>k.gy(x,z);y--)if((x+z)%2==0||z<zo+2)k.put(x,y,z,'dusk_log',{axis:'y'})}
 for(const s of[-2,2]){for(let y=f+1;y<=f+3;y++)k.put(dx+s,y,zp+1,'dusk_fence')}
 for(let z=zp;z<=zp+2;z++)for(let x=dx-3;x<=dx+3;x++)k.sl(x,f+4,z,'brass_hull_plating_slab');
 k.lan(dx-1,f+3,zp+1,true);k.lan(dx+1,f+3,zp+1,true);
 for(let i=0;i<6;i++){const y=f-i,z=zp+2+i;if(y<=k.gy(dx,z))break;for(let x=dx-1;x<=dx+1;x++){k.st(x,y,z,'dusk_stairs','north');for(let q=y-1;q>k.gy(x,z);q--)k.put(x,q,z,'dusk_planks');for(let q=y+1;q<y+4;q++)k.air(x,q,z)}}
 k.refuge={door:[dx,f+1,zp+3]};
 // mobilier : six lits, coin cuisine, deux coffres, table
 const bed=(x,z,d,c)=>{const e=d=='north'?-1:1;k.put(x,f+1,z,`minecraft:${c}_bed`,{facing:d,part:'foot',occupied:false});k.put(x,f+1,z+e,`minecraft:${c}_bed`,{facing:d,part:'head',occupied:false})};
 for(const x of[X+7,X+9,X+11,X+13]){const z=zi(x,f+1,-1);bed(x,z+1,'north','purple')}
 {const z=zi(X+7,f+1,1);bed(X+7,z-1,'south','purple')}
 {const zb=zi(X+17,f+1,-1);k.put(X+17,f+1,zb,'minecraft:furnace',{facing:'west',lit:false});k.put(X+17,f+1,zb+1,'minecraft:crafting_table');k.chest(X+17,f+1,zb+3,'west','refuge');k.chest(X+17,f+1,zb+5,'west','refuge');k.put(X+17,f+2,zb+1,'rift_lantern',{hanging:false,waterlogged:false})}
 k.put(X+6,f+1,Z-7,'minecraft:barrel',{facing:'up',open:false});k.put(X+6,f+2,Z-7,'rift_lantern',{hanging:false,waterlogged:false});
 for(const x of[X+9,X+14]){const t=(()=>{let y=f+2;while(!k.is(x,y,Z-7)&&y<92)y++;return y})();k.put(x,t-1,Z-7,'minecraft:chain',{axis:'y',waterlogged:false});k.lan(x,t-2,Z-7,true)}
 k.marker(X+12,f+1,Z-6,'therift:village_spawn');
 // feu de detresse : mat au-dessus du pont, quatre lanternes, visible de loin
 {const mx=X+15,mz=Z-7,t=top(mx,mz),m=108;for(let y=t+1;y<m;y++)k.lg(mx,y,mz,'dusk_log');for(let q=-2;q<=2;q++)for(let r=-2;r<=2;r++){const e=Math.max(Math.abs(q),Math.abs(r));if(e<2){k.put(mx+q,m,mz+r,'brass_hull_plating');for(let u=1;u<4;u++)k.put(mx+q,m+u,mz+r,!q&&!r?'rift_crystal_block':q&&r?'brass_crystal_pillar':'rift_glass',q&&r?{axis:'y'}:undefined);k.put(mx+q,m+4,mz+r,'brass_hull_plating')}else k.sl(mx+q,m+4,mz+r,'brass_hull_plating_slab')}k.sl(mx,m+5,mz,'brass_hull_plating_slab');for(const c in D){const[a,b]=D[c];k.lan(mx+2*a,m+3,mz+2*b,true)}for(const c in D){const[a,b]=D[c];k.st(mx+a,m-1,mz+b,'dusk_stairs',c=='north'?'south':c=='south'?'north':c=='west'?'east':'west','top')}}
}

k.path([[X-62,Z],[X-40,Z+2],[X-10,Z+4],[X+8,Z+5],[X+36,Z+3],[X+66,Z]],2.6,['rift_planks','dusk_planks','dusk_planks','small_riftstone_bricks','cobbled_riftstone','riftstone'],.4);
k.path([[X+8,Z+8],[X+11,Z+30],[X+6,Z+46]],1.7);k.path([[X-14,Z+3],[X-14,Z-20],[X-4,Z-35]],1.7);
// moteurs tombes : helices
for(const[x,z]of[[X-20,Z+34],[X+40,Z-34]]){const y=k.gy(x,z)+3;for(let a=0;a<9;a++)for(let b=-2;b<=2;b++)for(let c=-2;c<=2;c++)if(Math.hypot(b,c)<2.5)k.put(x+a,y+b,z+c,a%4==0?'brass_hull_plating':'polished_rift_slate');for(let q=-6;q<=6;q++){k.put(x-1,y+q,z+Math.round(q*.3),'dusk_planks');k.put(x-1,y-Math.round(q*.3),z+q,'dusk_planks')}k.put(x-2,y,z,'brass_hull_plating')}
for(const[a,b,s,h,r]of[[-58,24,'rift',7,3],[-44,-32,'mist',9,4],[22,-46,'rift',9,5],[56,30,'dusk',9,4],[-6,52,'rift',8,4],[28,50,'mist',9,5]])k.tree(X+a,Z+b,s,h,r,{hang:.05});
for(const[a,b,f]of[[-30,5,'south'],[-4,7,'north'],[28,6,'north'],[-14,0,'south'],[9,20,'east'],[-15,-26,'east'],[44,6,'north']])k.lamp(X+a,Z+b,f);
for(const[a,b,w,l,c]of[[20,28,10,8,'shard_wheat'],[-6,28,9,8,'lantern_berries']]){const x=X+a,z=Z+b,y=k.gy(x+4,z+4);for(let i=0;i<w;i++)for(let j=0;j<l;j++){const e=!i||!j||i==w-1||j==l-1;k.level(x+i,z+j,y,e?'rift_grass_block':i==(w>>1)?'rift_water':'rift_farmland');if(e)k.put(x+i,y+1,z+j,'dusk_fence');else if(i!=(w>>1))k.put(x+i,y+1,z+j,c,{age:k.ri(1,3)})}}
{// couple tombe : arc de laiton couche sur la maison ecrasee
 for(let t=0;t<=1;t+=.012){const x=Math.round(X-6+t*21),z=Math.round(Z+19-t*14),y=Math.round(k.gy(X,Z+12)+1+Math.sin(t*Math.PI*.8)*7.5);for(const e of[0,1])k.put(x,y+e,z,e?'dusk_wood':'brass_hull_plating',e?{axis:'x'}:undefined)}}
// ===== hangar du condensateur, au nord : demi-tonneau de toles, toit perce =====
{const cx=X-3,z0=Z-51,z1=Z-36,x0=cx-11,x1=cx+11,y=74;for(let x=x0-2;x<=x1+2;x++)for(let z=z0-2;z<=z1+3;z++)k.level(x,z,y,x<x0-1||x>x1+1||z<z0-1||z>z1+1?'rift_grass_block':['polished_riftstone','polished_riftstone','cobbled_riftstone','mossy_riftstone'][(k.vn(x/3,z/3)*4)|0]);
 for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++){const u=(x-cx)/11.6,rib=(z-z0)%5==0,roof=y+5+Math.round(7*Math.sqrt(Math.max(0,1-u*u))),side=x==x0||x==x1,end=z==z0||z==z1,gate=z==z1&&Math.abs(x-cx)<=3;
  for(let q=y+1;q<roof;q++){if(side)rib?k.put(x,q,z,'riftstone_pillar',{axis:'y'}):k.put(x,q,z,k.pick(['riftstone_bricks','riftstone_bricks','veined_riftstone_bricks','cobbled_riftstone']));else if(end&&!(gate&&q<y+6)){const w=q<y+4?k.pick(['riftstone_bricks','riftstone_bricks','mossy_riftstone']):Math.abs(x-cx)%4==0?'dusk_log':'mist_planks';k.put(x,q,z,w,w=='dusk_log'?{axis:'y'}:undefined)}}
  k.put(x,roof,z,rib?'dusk_wood':'brass_hull_plating',rib?{axis:'x'}:undefined);if(Math.abs(u)>.75&&!side)k.put(x,roof-1,z,rib?'dusk_wood':'brass_hull_plating',rib?{axis:'x'}:undefined)}
 for(let q=y+1;q<y+6;q++)for(const s of[-4,4])k.lg(cx+s,q,z1,'dusk_log');for(let x=cx-4;x<=cx+4;x++)k.lg(x,y+6,z1,'dusk_log','x');
 for(const x of[cx-7,cx+7])for(const z of[z0,z1])for(let q=y+2;q<y+4;q++)k.put(x,q,z,'rift_glass_pane',{});
 R.bite(cx+6,y+11,z0+6,5.2,{frame:.7,deb:.3,min:y+4});R.bite(x0+1,y+7,z1-2,4,{frame:.8,deb:.25,min:y+2});R.bite(cx+9,y+4,z1-1,3.4,{frame:.7,deb:.3,min:y+1});R.fall(x0-3,y,z0-3,x1+3,y+16,z1+3);
 const kx=cx,kz=z0+5;for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){k.air(kx+a,y+2,kz+b);Math.max(Math.abs(a),Math.abs(b))==2?k.st(kx+a,y+1,kz+b,'riftstone_brick_stairs',Math.abs(b)==2?(b<0?'south':'north'):(a<0?'east':'west')):k.put(kx+a,y+1,kz+b,'chiseled_riftstone')}
 for(const[a,b]of[[-2,-2],[2,-2],[-2,2],[2,2]]){for(let q=1;q<=(b<0?3:1);q++)k.put(kx+a,y+q,kz+b,'brass_crystal_pillar',{axis:'y'})}
 k.marker(kx,y+2,kz,'therift:condenser');
 k.chest(x0+1,y+1,z0+2,'east','warehouse');k.chest(x0+1,y+1,z0+4,'east','warehouse');k.barrel(x1-1,y+1,z0+1,'warehouse_parts');k.barrel(x1-1,y+1,z0+3,'warehouse_parts');
 k.put(x0+1,y+1,z1-2,'minecraft:crafting_table');for(const[a,b]of[[2,1],[3,1],[8,2],[x1-x0-2,9]])k.soft(x0+a,y+1,z0+b,'minecraft:barrel',{facing:k.pick(['up','east','south']),open:false});
 for(let q=0;q<16;q++){const x=k.ri(x0+1,x1-1),z=k.ri(z0+1,z1-1);if(Math.abs(x-cx)>3)k.soft(x,y+1+(q%3==0?0:0),z,k.pick(['minecraft:cobweb','rift_moss_carpet','rift_moss_carpet']))}
 k.hangar={x:kx,y:y+1,z:z1+2};R.green([x0,y,z0,x1,y+12,z1],.55)}
// ===== serre eventree, au sud-est =====
{const x0=X+34,z0=Z+31,w=12,l=9,y=k.gy(x0+5,z0+4);for(let a=-1;a<=w;a++)for(let b=-1;b<=l;b++){const x=x0+a,z=z0+b,e=a==0||b==0||a==w-1||b==l-1,o=a<0||b<0||a==w||b==l;k.level(x,z,y,o?'rift_grass_block':e?'small_riftstone_bricks':a==5?'rift_water':k.ch(.45)?'rift_farmland':k.pick(['rift_dirt','rift_grass_block']));if(o)continue;
  if(!e&&a!=5){const n=k.is(x,y,z);if(/farmland/.test(n)){k.put(x,y,z,'rift_farmland',{moisture:7});if(k.ch(.75))k.put(x,y+1,z,k.pick(['shard_wheat','lantern_berries','shadow_roots']),{age:k.ri(1,3)})}}
  const m=Math.abs(b-(l-1)/2),h=4+Math.round((4-m)*.8);for(let q=1;q<=(e?h:0);q++){if((a==0||a==w-1)&&b==4&&q<3)continue;const c=(a%4==0||a==w-1)&&(b==0||b==l-1)||(a==0||a==w-1)&&b%4==0;if(c)k.lg(x,y+q,z,'rift_log');else if(!k.ch(.38))k.put(x,y+q,z,'rift_glass')}
  if(a%4==0||a==w-1)k.lg(x,y+h+1,z,'rift_log','z');else if(!k.ch(.42))k.put(x,y+h+1,z,'rift_glass')}
 R.bite(x0+8,y+6,z0+2,3.6,{frame:.5,deb:0,min:y+2});R.fall(x0-1,y,z0-1,x0+w,y+12,z0+l);k.put(x0+w-2,y+1,z0+l-2,'minecraft:composter',{level:0});k.tree(x0+3,z0+6,'rift',7,3,{hang:0});k.serre=[x0-2,y+1,z0+4]}
// ===== cimetiere des naufrages, au sud-ouest =====
{const cx=X-38,cz=Z+39,y=k.gy(cx,cz);for(let a=-8;a<=8;a++)for(let b=-6;b<=6;b++){const e=Math.abs(a)==8||Math.abs(b)==6;k.level(cx+a,cz+b,y,k.ch(.2)?'rift_dirt':'rift_grass_block');if(e&&!(b==-6&&Math.abs(a)<2)){k.ch(.72)?k.put(cx+a,y+1,cz+b,(a+b)%4==0?'riftstone_brick_wall':'dusk_fence',{}):0}}
 for(const s of[-2,2]){for(let q=1;q<4;q++)k.put(cx+s,y+q,cz-6,'riftstone_pillar',{axis:'y'});k.sl(cx+s,y+4,cz-6,'riftstone_brick_slab')}for(let a=-1;a<=1;a++)k.put(cx+a,y+4,cz-6,'dusk_fence',{});
 for(let a=-6;a<=6;a+=3)for(const b of[-3,1,5]){if(Math.abs(a)<2&&b==5||k.ch(.12)||b==5&&k.ch(.4))continue;const gx=cx+a,gz=cz+b-1,u=k.r();k.put(gx,y+1,gz,u<.4?'chiseled_riftstone':u<.7?'veined_riftstone_bricks':'mossy_riftstone');if(u<.5)k.sl(gx,y+2,gz,'riftstone_brick_slab');else if(u<.75)k.put(gx,y+2,gz,'minecraft:candle',{candles:k.ri(1,3),lit:false,waterlogged:false});if(b<5){k.put(gx,y,gz+1,'rift_dirt');k.sl(gx,y+1,gz+1,u>.8?'cobbled_riftstone_slab':'riftstone_slab')}}
 k.tree(cx+5,cz+3,'dusk',8,3,{hang:.0});k.cim=[cx,y+1,cz-8]}
k.path([[X-16,Z+6],[X-24,Z+24],[X-38,Z+32]],1.5);k.path([[X+30,Z+4],[X+31,Z+24],[X+32,Z+35]],1.5);
// ===== quai d'amarrage, a l'est, au-dessus du vide =====
{const y=75;k.clear((x,z)=>x>X+56&&Math.abs(z-Z)<7);for(let x=X+58;x<=X+132;x++){const o=x-X,over=k.gy(x,Z)<0,far=Math.max(0,(o-100)/32);if(o>112&&k.ch(.1+far*.35))continue;const cut=o>=118&&o<=120;if(cut)continue;
  for(let b=-2;b<=2;b++){const g=k.gy(x,Z+b);if(g>=y)for(let q=y;q<y+5;q++)k.air(x,q,Z+b);if(over&&Math.abs(b)>0&&k.ch(.05+far*.3))continue;Math.abs(b)==2?k.sl(x,y,Z+b,'dusk_slab','top'):k.put(x,y,Z+b,k.vn(x/3,b)>.66?'mist_planks':'dusk_planks')}
  if(o%6==0)for(const b of[-2,2]){const g=k.gy(x,Z+b);if(g>=0)for(let q=y-1;q>g;q--)k.lg(x,q,Z+b,'dusk_log');else for(let q=1;q<=k.ri(2,6);q++)k.lg(x,y-q,Z+b,'dusk_log');k.lg(x,y,Z+b,'dusk_log');if(k.ch(.75)){k.lg(x,y+1,Z+b,'dusk_log');if(k.ch(.5))k.put(x,y+2,Z+b,'dusk_fence',{})}}
  else if(o%6!=0)for(const b of[-2,2])if(k.is(x,y,Z+b)&&k.ch(.45))k.put(x,y+1,Z+b,'dusk_fence',{})}
 // potence d'amarrage et sa chaine rompue
 for(const o of[84,108]){if(!k.is(X+o,y,Z-2))k.put(X+o,y,Z-2,'dusk_planks');for(let q=1;q<=8;q++)k.lg(X+o,y+q,Z-2,'dusk_log');for(let b=-1;b<=3;b++)k.lg(X+o,y+8,Z+b,'dusk_log','z');for(let q=1;q<=k.ri(2,4);q++)k.put(X+o,y+8-q,Z+3,'minecraft:chain',{axis:'y',waterlogged:false})}
 k.chest(X+72,y+1,Z-1,'south','house');k.put(X+73,y+1,Z-1,'minecraft:barrel',{facing:'up',open:false});k.quai=[X+100,y+1,Z]}

for(const h of HS){R.green(bx(h),.55)}R.green([X-9,73,Z-15,X+37,84,Z+1],.4);
for(let q=0;q<150;q++){const x=X+k.ri(-46,46),z=Z+k.ri(-22,24);if(k.is(x,k.gy(x,z)+1,z))continue;R.drop(x,z,k.pick(['brass','dusk','dusk','mist','riftstone','rift_planks']),k.gy(x,z)+2)}
// ---- abandon ----
const g=k.g,near=(x,z)=>Math.abs(x-X)<60&&Math.abs(z-Z)<52;
// lumieres : plus une lanterne allumee, sauf une devant la nacelle ; chaines cassees qui pendent
for(let x=X-60;x<X+60;x++)for(let z=Z-52;z<Z+52;z++)for(let y=50;y<g.h;y++){const n=k.is(x,y,z);if(!n)continue;if(/rift_lantern$/.test(n)){if(!(x>X+4&&x<X+19&&z<Z+7&&z>Z-14))k.air(x,y,z)}else if(/rift_lamp$/.test(n))k.put(x,y,z,'rift_lamp',{lit:false});}
for(let q=0;q<26;q++){const x=X+k.ri(-40,38),z=Z+k.ri(-14,16);let y=g.h-1;while(y>85&&!k.is(x,y,z))y--;if(y<=88)continue;while(k.is(x,y-1,z))y--;const n=k.ri(3,9);for(let e=1;e<=n;e++){if(k.is(x,y-e,z))break;k.put(x,y-e,z,q%3?'hanging_roots_plant':'minecraft:chain',q%3?undefined:{axis:'y'})}}
// rues mangees par l'herbe et la terre
for(let x=X-64;x<X+64;x++)for(let z=Z-52;z<Z+52;z++){const y=k.gy(x,z);if(y<0||!/planks|bricks|cobbled|polished|mossy|^therift:riftstone$/.test(k.is(x,y,z)||'')||k.is(x,y+1,z))continue;const v=k.vn(x/3.2,z/3.2)*.65+k.r()*.35;if(v>.6)k.put(x,y,z,'rift_grass_block');else if(v>.5)k.put(x,y,z,'rift_dirt');else if(v>.42)k.put(x,y,z,'mossy_riftstone')}
// champs en friche : clotures cassees, plants retournes a l'herbe
for(let x=X-10;x<X+34;x++)for(let z=Z+26;z<Z+38;z++){const y=k.gy(x,z),n=k.is(x,y,z)||'',u=k.is(x,y+1,z)||'';if(/fence/.test(u)&&k.ch(.45))k.air(x,y+1,z);if(/farmland/.test(n)){if(k.ch(.55)){k.put(x,y,z,k.pick(['rift_grass_block','rift_dirt','rift_grass_block']));k.air(x,y+1,z)}else if(k.ch(.6))k.air(x,y+1,z)}if(/water/.test(n)&&k.ch(.7))k.put(x,y,z,'rift_dirt')}
// arbres qui ont pousse a travers les maisons et la rue
k.tree(X+4,Z+14,'rift',9,4,{y:k.gy(X+4,Z+14),hang:.2});k.tree(X-20,Z-13,'dusk',11,3,{hang:.2});k.tree(X-39,Z+2,'rift',5,2,{hang:.1});k.tree(X+27,Z+3,'mist',7,3,{hang:.2});
// interieurs et rue : affaires laissees, toiles d'araignee, champignons, lit defait
for(let q=0;q<170;q++){const h=k.pick(HS),b=bx(h),x=k.ri(b[0]+3,b[3]-3),z=k.ri(b[2]+3,b[5]-3);for(let y=h.y0;y<h.ye;y++)if(k.is(x,y,z)&&!k.is(x,y+1,z)&&/planks/.test(k.is(x,y,z))){const u=k.r();if(u<.35)k.put(x,y+1,z,'minecraft:cobweb');else if(u<.6)k.put(x,y+1,z,'rift_moss_carpet');else if(u<.7)k.put(x,y+1,z,'glow_mushroom',{lit:true});else if(u<.85)k.put(x,y+1,z,'rift_moss_carpet');break}}
for(let q=0;q<40;q++){const x=X+k.ri(-44,44),z=Z+k.ri(-22,24),y=k.gy(x,z);if(!k.is(x,y+1,z)&&/grass_block|dirt/.test(k.is(x,y,z)||''))k.put(x,y+1,z,'glow_mushroom',{lit:true})}
// ===== affaires laissees et coffres a butin =====
{const free=(x,y,z)=>!k.is(x,y,z)||/cobweb|carpet|mushroom|grass$/.test(k.is(x,y,z));
 // passage degage de la porte au milieu de chaque maison
 for(const h of HS){const[ax,az]=h._door,w=h.ridge=='x'?h.L:h.W,l=h.ridge=='x'?h.W:h.L,cx=h.x+(w>>1),cz=h.z+(l>>1);let x=ax,z=az;const alongX=ax<h.x||ax>=h.x+w;for(let q=0;q<20&&(alongX?x!=cx:z!=cz);q++){alongX?x+=Math.sign(cx-x):z+=Math.sign(cz-z);const inn=x>=h.x&&x<h.x+w&&z>=h.z&&z<h.z+l;if(!inn){for(let y=k.gy(x,z)+1;y<h.y0+3;y++)if(!/_stairs$|bricks|cobbled|mossy_riftstone$/.test(k.is(x,y,z)||''))k.air(x,y,z);continue}for(const u of[1,2])if(!/_door$/.test(k.is(x,h.y0+u,z)||''))k.air(x,h.y0+u,z);if(!k.is(x,h.y0,z))k.put(x,h.y0,z,'dusk_planks')}}
 HS.forEach((h,i)=>{const w=h.ridge=='x'?h.L:h.W,l=h.ridge=='x'?h.W:h.L,C=[];for(let x=h.x+1;x<h.x+w-1;x++)for(let z=h.z+1;z<h.z+l-1;z++)if(/planks/.test(k.is(x,h.y0,z)||'')&&free(x,h.y0+1,z)&&free(x,h.y0+2,z)){let s=0;for(const c in D)if(k.is(x+D[c][0],h.y0+1,z+D[c][1]))s++;C.push([s+k.r()*.5,x,z])}C.sort((a,b)=>b[0]-a[0]);if(!C.length)throw Error('maison sans place '+i);
  const put=(n,fn)=>{const c=C[n];if(c){k.air(c[1],h.y0+2,c[2]);fn(c[1],h.y0+1,c[2])}};const dir=(x,z)=>{for(const c in D)if(free(x+D[c][0],h.y0+1,z+D[c][1]))return c;return'north'};
  put(0,(x,y,z)=>k.chest(x,y,z,dir(x,z),'house'));put(2,(x,y,z)=>k.put(x,y,z,k.pick(['minecraft:crafting_table','minecraft:barrel']),undefined));for(const n of[2])put(n,(x,y,z)=>{if(k.is(x,y,z)=='minecraft:barrel')k.put(x,y,z,'minecraft:barrel',{facing:'up',open:false})});
  if(i%2)for(const c of C.slice(3)){const[,x,z]=c,e=C.find(q=>q[1]==x+1&&q[2]==z);if(e&&free(x,h.y0+1,z)&&free(x+1,h.y0+1,z)){k.put(x,h.y0+1,z,'minecraft:brown_bed',{facing:'east',part:'foot',occupied:false});k.put(x+1,h.y0+1,z,'minecraft:brown_bed',{facing:'east',part:'head',occupied:false});break}}});
 for(const[x,z,b,p]of[[X-29,Z+4,'barrel',{facing:'east',open:false}],[X-17,Z+5,'barrel',{facing:'north',open:false}],[X+17,Z+6,'barrel',{facing:'up',open:true}],[X-46,Z+3,'barrel',{facing:'south',open:false}],[X-5,Z+6,'campfire',{facing:'north',lit:false,signal_fire:false,waterlogged:false}]]){const y=k.gy(x,z);k.air(x,y+2,z);k.put(x,y+1,z,'minecraft:'+b,p)}
 // pieces pres du moteur tombe, coffre dans la proue brisee
 {const x=X-22,z=Z+38,y=k.gy(x,z);k.barrel(x,y+1,z,'warehouse_parts')}
 // breche praticable jusqu'au fond de la proue
 {const x=X+27,f=76;let z=Z-7;while(ins(x,f,z+1)||ins(x,f+2,z+1))z++;for(let q=Z-8;q<=z+1;q++)for(const e of[0,1])for(let y=f+1;y<f+4;y++)k.air(x+e,y,q);for(let q=Z-8;q<=z;q++)for(const e of[0,1])k.put(x+e,f,q,k.pick(['rift_planks','dusk_planks']));for(const e of[0,1]){for(let y=k.gy(x+e,z+1)+1;y<f;y++)k.put(x+e,y,z+1,'cobbled_riftstone');for(let y=f;y<f+3;y++)k.air(x+e,y,z+2);if(k.gy(x+e,z+2)<f-2)k.put(x+e,f-2,z+2,'cobbled_riftstone')}k.air(x,f+1,Z-9);k.put(x,f,Z-9,'rift_planks');k.chest(x,f+1,Z-9,'south','house')}}

k.grass((x,z)=>near(x,z)&&Math.abs(z-Z)<26,.75);k.grass((x,z)=>1,.22);
settle(k);k.finish();return k};
