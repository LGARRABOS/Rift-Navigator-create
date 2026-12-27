// Les etages du village (demande de Luc, 27 decembre 2026) : terrasses de bois accrochees a l'armature du dirigeable, maisons
// dessus, escaliers, passerelles au-dessus de la rue, et tout en haut une vigie au-dessus de l'enveloppe.
'use strict';
const{D}=require('./kit.js');
/** e : enveloppe {A,Ry,Rz,cen,rib}. Rend les maisons posees (dk : hauteur du plancher, coffre : a un coffre). */
module.exports=function etages(k,R,e,pal){const X=k.VX,Z=k.VZ,HS=[];k.libre=[];
 const q=(x,y,z)=>{const s=(x-e.X)/e.A;if(Math.abs(s)>=1)return 9;const r=e.rib(s);return Math.hypot((y-e.cen(x))/(e.Ry*r),(z-Z)/(e.Rz*r))};
 const post=(x,y,z)=>{let b=y-1;while(b>k.gy(x,z)&&!k.is(x,b,z))b--;if(b>k.gy(x,z)&&!/grass$|flower|carpet|roots/.test(k.is(x,b,z)))return false;for(let v=k.gy(x,z)+1;v<y;v++)k.lg(x,v,z,'dusk_log');
  for(const f in D)if(!k.is(x+D[f][0],y-1,z+D[f][1])&&!k.is(x+D[f][0],y-2,z+D[f][1]))k.st(x+D[f][0],y-1,z+D[f][1],'dusk_stairs',{north:'south',south:'north',east:'west',west:'east'}[f],'top');return true};
 const chain=(x,y,z)=>{let t=y+1;while(t<145&&!k.is(x,t,z))t++;if(t>=145||t-y<5)return;for(let v=y+1;v<t;v++)k.put(x,v,z,'minecraft:chain',{axis:'y',waterlogged:false})};
 // terrasse : de x0 a x1, du bord z=a (cote rue) jusqu'a la paroi, cote s (-1 nord, 1 sud)
 const deck=(y,x0,x1,a,s,open=[])=>{for(let x=x0;x<=x1;x++)for(let d=0;d<40;d++){const z=Z+a+s*d;if(q(x,y,z)>1.0)break;const end=q(x,y,z+s)>1.0,edge=d==0||x==x0||x==x1;
   if(d>3&&x>x0+3&&x<x1-3&&!end&&k.vn(x/2.1+y,z/2.1)>.86)continue;
   k.put(x,y,z,edge?'dusk_log':(x-e.X+e.A)%8==0?'brass_hull_plating':k.vn(x/3+y,z/3)>.66?'mist_planks':k.vn(x/2,z/4+y)>.7?'rift_planks':'dusk_planks',edge?{axis:d==0?'x':'z'}:undefined);
   for(let v=y+1;v<y+4;v++)if(!end&&/roots|canvas/.test(k.is(x,v,z)||''))k.air(x,v,z);
   if(!edge&&(x-e.X+e.A)%8==0&&!k.is(x,y-1,z))k.lg(x,y-1,z,'dusk_log','z')}
  for(let x=x0;x<=x1;x++){const z=Z+a;if((x-x0)%8==4){if(!post(x,y,z))chain(x,y,z)}
   if(open.some(([m,n])=>x>=m&&x<=n)||k.is(x,y+1,z))continue;if(k.vn(x/2.6,y+3)<.72)k.put(x,y+1,z,'dusk_fence',{})}
  for(const x of[x0,x1])for(let d=1;d<40;d++){const z=Z+a+s*d;if(q(x,y,z)>.95)break;if(open.some(([m,n,u,v])=>u!==undefined&&x>=m&&x<=n&&z-Z>=u&&z-Z<=v))continue;if(!k.is(x,y+1,z)&&k.ch(.8))k.put(x,y+1,z,'dusk_fence',{})}};
 // escalier de n marches a partir de (x,y,z), large de deux
 const OP={north:'south',south:'north',east:'west',west:'east'};
 const flight=(x,y,z,f,n)=>{const[a,c]=D[f],px=c?1:0,pz=a?1:0;for(let i=0;i<n;i++)for(let w=0;w<2;w++){const X1=x+a*i+px*w,Z1=z+c*i+pz*w,Y=y+i;for(let v=Y+1;v<Y+5;v++){k.air(X1,v,Z1);if(v<Y+4)k.libre.push([X1,v,Z1])}k.st(X1,Y,Z1,'dusk_stairs',f);if(i)k.st(X1,Y-1,Z1,'dusk_stairs',OP[f],'top');
   if(i>1&&i%2==0){const s=w?1:-1,rx=X1+px*s,rz=Z1+pz*s;if(!k.is(rx,Y+1,rz)&&!k.is(rx,Y,rz)){k.lg(rx,Y,rz,'dusk_wood');k.put(rx,Y+1,rz,'dusk_fence',{})}}
   if(i%5==3&&w==0)post(X1,Y-1,Z1)}};
 // passerelle en z, large de deux, suspendue
 const bridge=(x,y,z0,z1)=>{for(let z=z0;z<=z1;z++){for(let w=0;w<2;w++){if(w==(z>>2&1)&&k.ns(z,y)>.84)continue;k.put(x+w,y,z,k.ns(z+w,y)>.7?'mist_planks':'dusk_planks');for(let v=y+1;v<y+4;v++){k.air(x+w,v,z);if(v<y+3)k.libre.push([x+w,v,z])}}
   for(const w of[-1,2]){if((z-z0)%5==0){k.lg(x+w,y,z,'dusk_log','x');k.put(x+w,y+1,z,'dusk_fence',{});if((z-z0)%10==5)chain(x+w,y+1,z)}else if(k.ch(.8)){k.sl(x+w,y,z,'dusk_slab','top');if(k.ch(.8))k.put(x+w,y+1,z,'dusk_fence',{})}}}};
 const hut=(x,z,L,W,r,y,door,p,o={})=>{const t=Object.create(k);t.gy=()=>y;const h=t.house({x:X+x,z:Z+z,L,W,ridge:r,floors:1,low:1,y,door,noplinth:1,base:'dusk_planks',shutter:'dusk',porch:false,...pal[p]});k.s=t.s;h.dk=y;h.coffre=o.c;HS.push(h);
  const w=r=='x'?L:W,l=r=='x'?W:L,b=[h.x-2,74,h.z-2,h.x+w+1,h.ye+W+3,h.z+l+1];R.wear([b[0],y+1,b[2],...b.slice(3)],{door:!o.nd});for(const[a,u,c,rr]of o.dg||[])R.bite(h.x+a*(w-1),y+u*(h.ye+W/2-y),h.z+c*(l-1),rr,{min:y+1,frame:.6,deb:.2});
  // rien ne depasse de l'enveloppe
  for(let i=b[0];i<=b[3];i++)for(let v=y+1;v<=b[4];v++)for(let j=b[2];j<=b[5];j++)if(k.is(i,v,j)&&q(i,v,j)>1.02&&!/canvas|plating|dusk_(log|wood)/.test(k.is(i,v,j)))k.air(i,v,j);
  R.fall(...b)};
 // --- la tour : escalier en carre, douze marches par tour, une galerie a chaque etage
 const TX=X-20,TZ=Z+2,NIV=[88,100,112,124];
 {const S=[];for(let x=-2;x<=1;x++)S.push([x,-3,'east']);for(let z=-2;z<=1;z++)S.push([3,z,'south']);for(let x=2;x>=-1;x--)S.push([x,3,'west']);for(let z=2;z>=-1;z--)S.push([-3,z,'north']);
  // quatre cotes de trois marches ; paliers aux coins
  const base=k.gy(TX,TZ)+1;for(let x=-4;x<=4;x++)for(let z=-4;z<=4;z++){for(let y=k.gy(TX+x,TZ+z)+1;y<=128;y++)k.air(TX+x,y,TZ+z);for(let y=k.gy(TX+x,TZ+z)+1;y<=base;y++)k.put(TX+x,y,TZ+z,'small_riftstone_bricks');for(let y=k.gy(TX+x,TZ+z);y<=base;y++)if(Math.max(Math.abs(x),Math.abs(z))==4&&(x==0||z==0||Math.abs(x)==1||Math.abs(z)==1)&&y==base)k.st(TX+x,y,TZ+z,'small_riftstone_brick_stairs',x==4?'west':x==-4?'east':z==4?'north':'south')}
  // marche i (1..12) d'un tour : cote et rang ; largeur deux (rayon 2 et 3)
  const cell=(i)=>{const c=((i-1)/3)|0,r=(i-1)%3-1;return[c,r]};
  const at=(c,a,b)=>c==0?[a,-b]:c==1?[b,a]:c==2?[-a,b]:[-b,-a],DIR=['east','south','west','north'];
  let y0=76;for(let y=base+1;y<=76;y++)for(let a=-3;a<=-2;a++)for(let b=-3;b<=-2;b++)k.put(TX+a,y,TZ+b,'small_riftstone_bricks');
  if(base<76)for(let y=76-1;y>=base+1;y--){const d=76-y;for(const b of[-3,-2])k.st(TX-3-d,y,TZ+b,'small_riftstone_brick_stairs','east')}
  for(let n=0;n<4;n++,y0+=12){for(let i=1;i<=12;i++){const[c,r]=cell(i),y=y0+i;for(const b of[2,3]){const[x,z]=at(c,r,b);k.st(TX+x,y,TZ+z,'dusk_stairs',DIR[c]);k.st(TX+x,y-1,TZ+z,'dusk_stairs',{east:'west',west:'east',north:'south',south:'north'}[DIR[c]],'top')}
     if(i%3==0)for(const a of[2,3])for(const b of[2,3]){const[x,z]=at(c,a,b);k.put(TX+x,y,TZ+z,k.ch(.3)?'mist_planks':'dusk_planks')}}}
  // noyau et murs a pans de bois, grandes ouvertures
  for(let y=base+1;y<=127;y++)for(let x=-4;x<=4;x++)for(let z=-4;z<=4;z++){const ax=Math.abs(x),az=Math.abs(z),X1=TX+x,Z1=TZ+z;if(ax==1&&az==1||ax==4&&az==4){k.lg(X1,y,Z1,'dusk_log');continue}
   const e=Math.max(ax,az)==4;if(!e||y<82)continue;const m=Math.min(ax,az),q=(y-76)%12;const wall=y<88?'white_banded_stone':y<100?'mist_planks':y<112?'rift_planks':'bone_planks';
   if(q==0||q==6)k.lg(X1,y,Z1,'dusk_log',az==4?'x':'z');else if(y>124)k.put(X1,y,Z1,q==1?'dusk_fence':null,{});else if(m<2&&q>7&&q<11)k.put(X1,y,Z1,m==0||k.ch(.6)?'rift_glass_pane':null,{});else if(k.vn(X1/2+y,Z1/2+y/3)<.8)k.put(X1,y,Z1,wall)}
  // galeries et portes : palier du coin nord-ouest
  for(const L of NIV){for(let x=-6;x<=6;x++)for(let z=-6;z<=6;z++){const m=Math.max(Math.abs(x),Math.abs(z));if(m<5)continue;k.put(TX+x,L,TZ+z,m==6?'dusk_log':k.ch(.25)?'mist_planks':'dusk_planks',m==6?{axis:Math.abs(z)==6?'x':'z'}:undefined);for(let y=L+1;y<L+4;y++)k.air(TX+x,y,TZ+z);if(m==6)k.put(TX+x,L+1,TZ+z,'dusk_fence',{});if(m==5&&(x+z)%2==0)k.st(TX+x,L-1,TZ+z,'dusk_stairs',x==5?'west':x==-5?'east':z==5?'north':'south','top')}
   for(const[x,z]of[[-4,-3],[-4,-2],[-3,-4],[-2,-4]])for(let y=L;y<L+4;y++)if(y==L)k.put(TX+x,y,TZ+z,'dusk_planks');else if(y<L+3){k.air(TX+x,y,TZ+z);k.libre.push([TX+x,y,TZ+z])}else k.lg(TX+x,y,TZ+z,'dusk_log',Math.abs(z)==4?'x':'z')}
  // toit pointu sous l'enveloppe
  for(let r=5,y=128;r>=0;r--,y++)for(let x=-r;x<=r;x++)for(let z=-r;z<=r;z++){const m=Math.max(Math.abs(x),Math.abs(z));if(m!=r||q(TX+x,y,TZ+z)>.97)continue;if(!r){k.put(TX,y,TZ,'dusk_planks');continue}k.st(TX+x,y,TZ+z,'brass_hull_plating_stairs',z==-r?'south':z==r?'north':x==-r?'east':'west')}}
 // ouvre la rambarde d'une galerie et tire une passerelle jusqu'a une terrasse
 const span=(x,y,z,f,n)=>{const[a,c]=D[f],px=c?1:0,pz=a?1:0;for(let i=0;i<n;i++)for(let w=-1;w<=2;w++){const X1=x+a*i+px*w,Z1=z+c*i+pz*w;if(w==0||w==1){k.put(X1,y,Z1,k.ns(Z1+w,X1+y)>.7?'mist_planks':'dusk_planks');for(let v=y+1;v<y+4;v++){k.air(X1,v,Z1);if(v<y+3)k.libre.push([X1,v,Z1])}}else if(!k.is(X1,y,Z1)){i%4==0?k.lg(X1,y,Z1,'dusk_log',c?'x':'z'):k.sl(X1,y,Z1,'dusk_slab','top');if(i%4==0||k.ch(.85))k.put(X1,y+1,Z1,'dusk_fence',{});if(i%6==2&&w==-1)chain(X1,y+1,Z1)}}};
 // --- premier etage (88), au sud, derriere les toits de la rue ; escalier direct depuis la rue
 deck(88,X-38,X+32,17,1,[[X+3,X+6],[X+11,X+12],[X-21,X-20]]);
 flight(X+17,k.gy(X+17,Z+15)+1,Z+15,'west',88-k.gy(X+17,Z+15));
 hut(-37,21,9,7,'x',88,{side:'b0',at:4},0,{dg:[[.1,1,.8,3]]});hut(-13,21,9,7,'x',88,{side:'b0',at:5},1,{c:1,dg:[[.9,.9,.2,2.6]]});hut(-1,21,7,7,'z',88,{side:'a0',at:3},2,{});hut(18,21,9,7,'x',88,{side:'b0',at:3},4,{dg:[[.5,1,.6,3.4]]});
 span(TX,88,TZ+6,'south',10);
 // --- premier etage au nord (92), au-dessus de la nacelle
 bridge(X+11,88,Z-12,Z+16);
 deck(92,X-6,X+34,-17,-1,[[X+11,X+12],[X-6,X-6,-19,-18]]);
 flight(X+11,89,Z-13,'north',4);
 hut(-2,-28,9,7,'x',92,{side:'b1',at:4},2,{dg:[[.9,1,.3,3]]});hut(20,-28,9,7,'x',92,{side:'b1',at:3},3,{c:1,dg:[[.05,.9,.7,2.6]]});
 // --- deuxieme etage (100) : deux terrasses vers le nez, une au nord-est sur la premiere
 deck(100,X-46,X-12,-11,-1,[[X-46,X-46,-14,-13],[X-21,X-20],[X-12,X-12,-19,-18]]);flight(X-7,93,Z-19,'west',5);flight(X-12,98,Z-19,'west',3);
 hut(-44,-19,7,5,'x',100,{side:'b1',at:4},1,{c:1,dg:[[.1,1,.5,2.2]]});hut(-32,-23,9,7,'x',100,{side:'b1',at:4},0,{});
 span(TX,100,TZ-6,'north',7);
 deck(100,X-46,X-8,14,1,[[X-46,X-46,16,17],[X-21,X-20],[X-8,X-8,16,17]]);span(TX,100,TZ+6,'south',7);
 hut(-44,17,7,5,'x',100,{side:'b0',at:3},4,{c:1,dg:[[.9,1,.6,2.4]]});hut(-32,19,9,7,'x',100,{side:'b0',at:4},3,{});
 deck(100,X+2,X+33,19,1,[[X+2,X+2,20,21]]);for(let x=X-8;x<=X+2;x++)for(const w of[-1,0,1,2]){const z=Z+20+w;if(q(x,100,z)>1)continue;if(w==0||w==1){k.put(x,100,z,k.ch(.3)?'mist_planks':'dusk_planks');for(let v=101;v<104;v++){k.air(x,v,z);if(v<103)k.libre.push([x,v,z])}}else if(!k.is(x,100,z)){k.sl(x,100,z,'dusk_slab','top');k.put(x,101,z,'dusk_fence',{})}}
 hut(17,22,7,5,'x',100,{side:'b0',at:4},2,{dg:[[.9,1,.6,2]]});
 // --- galerie au-dessus de la ferme : relie les deux terrasses du nez, bacs suspendus, echelle vers les champs
 span(X-47,100,Z-14,'west',9);span(X-47,100,Z+16,'west',9);span(X-55,100,Z-14,'south',32);
 for(const[a,b]of[[-58,-7],[-58,7],[-51,0],[-51,9]]){for(let x=-1;x<=1;x++)for(let z=-2;z<=2;z++){const r=Math.abs(x)==1||Math.abs(z)==2;if(q(X+a+x,101,Z+b+z)>.97)continue;k.put(X+a+x,99,Z+b+z,'dusk_planks');k.put(X+a+x,100,Z+b+z,r?'dusk_planks':z?'rift_farmland':'rift_water',r?undefined:z?{moisture:7}:{level:0});if(!r&&z)k.put(X+a+x,101,Z+b+z,'lantern_berries',{age:3});else k.air(X+a+x,101,Z+b+z);if(r&&k.ch(.6))for(let v=1;v<=k.ri(1,4);v++)k.put(X+a+x,99-v,Z+b+z,'hanging_roots_plant')}for(const z of[-2,2])chain(X+a,100,Z+b+z)}
 {const x=X-53,z=Z-9;for(let y=k.gy(x,z)+1;y<=100;y++){k.lg(x,y,z,'dusk_log');k.put(x+1,y,z,'minecraft:ladder',{facing:'east',waterlogged:false})}for(const v of[101,102])for(const w of[0,1])k.libre.push([x+w,v,z]);k.galerie=[X-54,101,Z]}
 // --- deux cabanes suspendues dans le vide, au-dessus de la nacelle
 const nid=(cx,y,cz,p,s,at=3)=>{for(let a=-4;a<=4;a++)for(let b=-4;b<=4;b++){const m=Math.max(Math.abs(a),Math.abs(b));if(Math.abs(a)==4&&Math.abs(b)==4)continue;k.put(X+cx+a,y,Z+cz+b,m==4?'dusk_log':'dusk_planks',m==4?{axis:Math.abs(b)==4?'x':'z'}:undefined);if(m<3)k.put(X+cx+a,y-1,Z+cz+b,'brass_hull_plating');if(m==4&&k.ch(.9))k.put(X+cx+a,y+1,Z+cz+b,'dusk_fence',{})}
  for(const[a,b]of[[-4,-3],[4,-3],[-4,3],[4,3]]){k.put(X+cx+a,y+1,Z+cz+b,'dusk_fence',{});chain(X+cx+a,y+1,Z+cz+b)}hut(cx-3,cz-2,7,5,'x',y,{side:s,at},p,{dg:[]})};
 // au bout d'une passerelle, au-dessus de la ferme : la cabane du guetteur, face au nez
 nid(-72,100,0,0,'a1',2);span(X-57,100,Z,'west',12);
 nid(2,106,-4,1,'b0');nid(27,106,2,3,'b1');
 // --- troisieme etage (112)
 deck(112,X-30,X+8,-9,-1,[[X-21,X-20],[X+8,X+8,-12,-11]]);span(TX,112,TZ-6,'north',5);
 hut(-31,-16,7,5,'x',112,{side:'b1',at:4},4,{c:1});hut(-8,-19,9,7,'x',112,{side:'b1',at:4},0,{dg:[[.9,1,.4,3]]});
 deck(112,X-24,X+30,12,1,[[X-21,X-20],[X+16,X+17]]);span(TX,112,TZ+6,'south',5);
 hut(-9,14,7,5,'x',112,{side:'b0',at:3},2,{dg:[[.1,1,.6,2.2]]});hut(5,14,9,7,'x',112,{side:'b0',at:4},1,{});hut(20,14,7,5,'x',112,{side:'b0',at:3},3,{dg:[]});
 // des terrasses du troisieme, on redescend aux cabanes suspendues
 {const stairDown=(x,z,f,n,y)=>{const[a,c]=D[f];for(let i=0;i<n;i++)for(let w=0;w<2;w++){const X1=x+a*i+(c?w:0),Z1=z+c*i+(a?w:0),Y=y-i;for(let v=Y+1;v<Y+4;v++){k.air(X1,v,Z1);k.libre.push([X1,v,Z1])}k.st(X1,Y,Z1,'dusk_stairs',OP[f]);k.st(X1,Y-1,Z1,'dusk_stairs',f,'top')}};
  stairDown(X+27,Z+11,'north',6,112);for(const w of[0,1])for(let v=113;v<115;v++)k.air(X+27+w,v,Z+12);
  for(const w of[0,1])for(const v of[109,110])k.libre.push([X+27+w,v,Z+5]);stairDown(X+1,Z-8,'south',5,112);for(const w of[0,1])for(let v=113;v<115;v++)k.air(X+1+w,v,Z-9)}
 // --- quatrieme etage (124), sous le faite, puis la vigie au-dessus de l'enveloppe
 const mx=X+15,mz=Z-7,V=124,S=133;
 for(let x=X-14;x<=X+24;x++)for(let z=Z-12;z<=Z+12;z++){const px=x-X,pz=z-Z,jour=px>-9&&px<11&&pz>-6&&pz<7;if(x==mx&&z==mz||q(x,V,z)>1||jour&&px>-8&&px<10&&pz>-5&&pz<6)continue;const ed=jour||x==X-14||x==X+24||q(x,V,z+1)>1||q(x,V,z-1)>1||Math.abs(pz)==12;
  if(k.is(x,V,z)&&x<=X-14)continue;k.put(x,V,z,ed?'dusk_log':k.vn(x/3,z/3)>.6?'mist_planks':'dusk_planks',ed?{axis:'x'}:undefined);for(let v=V+1;v<V+4;v++)if(/roots|chain|fence/.test(k.is(x,v,z)||''))k.air(x,v,z);if(ed&&x>X-13&&k.ch(.85))k.put(x,V+1,z,'dusk_fence',{})}
 for(const z of[Z-1,Z,Z+1,Z+2])for(const x of[X-14,X-13])for(let v=V+1;v<V+4;v++){k.air(x,v,z);k.libre.push([x,v,z])}
 {// coin de la vigie : couchage et coffre, sous un auvent de toile
  const x=X+18,z=Z+3;for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)k.put(x+a,V,z+b,'dusk_planks');for(const[a,b]of[[-2,-2],[2,-2],[-2,2],[2,2]])for(let y=V+1;y<V+4;y++)if(q(x+a,y,z+b)<1)k.put(x+a,y,z+b,'dusk_fence',{});for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)if(k.ns(a+9,b+4)>.15&&!k.is(x+a,V+4,z+b))k.put(x+a,V+4,z+b,'therift:worn_airship_canvas');
  k.chest(x+1,V+1,z+1,'north','house');k.put(x-1,V+1,z,'minecraft:brown_bed',{facing:'south',part:'foot',occupied:false});k.put(x-1,V+1,z+1,'minecraft:brown_bed',{facing:'south',part:'head',occupied:false});k.put(x+1,V+1,z-1,'minecraft:barrel',{facing:'up',open:false});k.vigie=[x,V+1,z]}
 for(let b=0;b<=1;b++)for(let y=V+1;y<S;y++)if(b)k.air(mx,y,mz+b);
 for(let a=-4;a<=4;a++)for(let b=-4;b<=4;b++){const m=Math.max(Math.abs(a),Math.abs(b));if(!a&&!b||a==0&&b==1||Math.abs(a)+Math.abs(b)>6)continue;const ed=m==4||Math.abs(a)+Math.abs(b)==6;k.put(mx+a,S,mz+b,ed?'brass_hull_plating':'dusk_planks');for(let y=S+1;y<S+4;y++)k.air(mx+a,y,mz+b);if(ed)k.put(mx+a,S+1,mz+b,'dusk_fence',{})}
 for(const[a,b]of[[-3,-3],[3,-3],[-3,3],[3,3]]){let y=S-1;while(y>V&&!k.is(mx+a,y,mz+b)){k.lg(mx+a,y,mz+b,'dusk_log');y--}}
 for(let y=V-1;y<S+4;y++)k.lg(mx,y,mz,'dusk_log');k.put(mx,V,mz+1,'dusk_planks');for(let y=V+1;y<=S;y++)k.put(mx,y,mz+1,'minecraft:ladder',{facing:'south',waterlogged:false});k.belv=[mx+2,S+1,mz+2];
 // longues toiles tombees du faite, dans le vide central
 for(const[a,b,n]of[[-7,-4,17],[9,4,22],[0,5,14],[22,-9,20]])for(let i=1;i<=n;i++)for(let w=0;w<3;w++){if(i>n-4&&k.ch((i-n+4)*.25))continue;const x=X+a+w;if(!k.is(x,V-i,Z+b))k.put(x,V-i,Z+b,'therift:'+(i>n*.6?'worn_':'')+'airship_canvas');else if(i>1){i=99;break}}
 for(const[a,b,n]of[[-64,-6,15],[-80,4,12],[-62,9,18]]){let y=99;while(y<140&&!/canvas|glass|plating|dusk_(log|wood)$/.test(k.is(X+a,y,Z+b)||''))y++;if(y<140)for(let i=1;i<=n;i++)for(let w=0;w<3;w++)if(!k.is(X+a+w,y-i,Z+b)&&(i<n-3||k.ch(.6)))k.put(X+a+w,y-i,Z+b,'therift:'+(i>n*.6?'worn_':'')+'airship_canvas')}
 // racines sous les terrasses, mousse dessus
 for(let i=0;i<220;i++){const x=X+k.ri(-44,33),z=Z+k.ri(-29,29),y=[88,92,100,112,124][i%5];if(k.is(x,y,z)&&/planks|log/.test(k.is(x,y,z))&&!k.is(x,y-1,z)&&i%2)for(let v=1;v<=k.ri(2,6);v++){if(k.is(x,y-v,z))break;k.put(x,y-v,z,'hanging_roots_plant')}
  else if(k.is(x,y,z)&&!k.is(x,y+1,z)&&k.ch(.5))k.put(x,y+1,z,k.pick(['rift_moss_carpet','minecraft:cobweb']))}
 // champignons lumineux : la carcasse fermee serait trop sombre
 for(const y of[88,92,100,112,124])for(let i=0,n=0;i<900&&n<16;i++){const x=X+k.ri(-46,34),z=Z+k.ri(-31,31);if(/planks$/.test(k.is(x,y,z)||'')&&!k.is(x,y+1,z)){n++;k.put(x,y+1,z,'glow_mushroom',{lit:true})}}
 return HS};
