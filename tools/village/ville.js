// Petite ville autour du dirigeable : quartiers en plus, rue de ceinture, maisons de remplissage, ruines.
'use strict';
module.exports=function(c){const{g,k,R,ship,coupe,doux,M,maisons,box,place,pave,tas,buches,S,D}=c;const V={};
const zones=[];const zone=(q,x0,z0,x1,z1)=>zones.push([q,x0,z0,x1,z1]);
const vide=(x0,y0,z0,x1,y1,z1)=>{for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)k.air(x,y,z)};
const socle=(x,z,y,b)=>{for(let v=Math.min(k.gy(x,z),y);v<=y;v++)k.put(x,v,z,b);for(let v=y+1;v<y+22;v++)k.air(x,v,z);k.top[z*g.w+x]=y};
const pierre=['riftstone_bricks','riftstone_bricks','small_riftstone_bricks','mossy_riftstone','cobbled_riftstone'];
// ---------- rues
V.rues=()=>{
 const tour=[[52,108],[56,94],[66,84],[84,76],[100,71],[118,72],[134,72.5],[158,74],[180,76],[200,84],[213,97],[214,112],[212,130],[203,144],[185,152],[172,151],[159,153],[140,157],[125,168],[104,168],[90,160],[74,147],[60,136],[50,122],[50,110]];
 k.path(tour,2.4,pave,.25);
 k.path([[0,120],[8,118],[20,115],[34,111],[52,109]],2.6,pave,.2);
 k.path([[20,115],[18,98],[20,84],[34,78],[52,84],[62,86]],1.7,pave,.3);
 k.path([[70,82],[72,68],[72,52],[82,40],[98,34]],1.8,pave,.3);
 k.path([[180,76],[188,66],[198,64],[210,66],[222,74],[230,78]],1.9,pave,.3);
 k.path([[90,160],[86,176],[86,190],[86,202]],2.1,pave,.3);
 k.path([[125,168],[122,184],[134,190],[158,192]],1.6,pave,.35);
 k.path([[60,136],[62,152],[66,170],[86,182]],1.6,pave,.35);
 k.path([[134,190],[150,203],[172,205],[190,200],[186,194]],1.7,pave,.35);k.path([[122,184],[112,200],[96,192]],1.6,pave,.35);k.path([[34,78],[36,64],[46,54],[62,56]],1.6,pave,.35);k.path([[20,115],[16,130],[14,148],[18,166],[30,180],[42,170]],1.6,pave,.35);k.path([[206,150],[222,148],[236,150]],1.6,pave,.35);k.path([[150,30],[166,34],[178,46],[188,64]],1.6,pave,.35);
 k.path([[42,170],[56,178],[66,172]],1.5,pave,.4)};
// ---------- porte de l'ouest et marche
{coupe((x,z)=>x<50&&z>62&&z<124);doux(24,100,22,20,.7);
 const Y=k.gy(9,118);
 // enceinte de l'ouest, eboulee
 const mur=(P)=>{const vu=new Set();for(let i=0;i+1<P.length;i++){const[a,b]=P[i],[e,f]=P[i+1],n=Math.hypot(e-a,f-b)*3|0;for(let t=0;t<=n;t++){const px=a+(e-a)*t/n,pz=b+(f-b)*t/n,nx=-(f-b),nz=e-a,l=Math.hypot(nx,nz);const br=k.vn(px/9+3,pz/9)*.7+k.vn(px/2.5,pz/2.5)*.3;for(let u=-1;u<=1;u+=.5){const X=Math.round(px+nx/l*u),Z=Math.round(pz+nz/l*u),q=X+','+Z;if(vu.has(q)||k.gy(X,Z)<0||ship(X,Z))continue;vu.add(q);const y=k.gy(X,Z),h=Math.round(br>.6?k.ri(0,2):br>.5?4:7);for(let v=-1;v<=h;v++)k.put(X,y+v,Z,v<2?['cobbled_rift_slate','mossy_riftstone','small_riftstone_bricks']:['rift_slate_bricks','rift_slate_bricks','cobbled_rift_slate','polished_rift_slate']);if(h==7&&u==1)k.ch(.5)&&k.put(X,y+8,Z,'rift_slate_bricks')}}}};
 mur([[9,111],[7,96],[6,80],[12,66],[26,58]]);mur([[9,126],[8,140],[6,156],[8,172],[18,184],[34,190]]);
 for(const[cx,cz,r,h]of[[9,109,3,13],[9,127,3,9],[13,65,3,8],[7,157,3,10],[19,185,3,7]]){const y=k.gy(cx,cz);for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){const X=cx+a,Z=cz+b,e=Math.max(Math.abs(a),Math.abs(b))==r,H=h-Math.round(k.vn(X/2.5,Z/2.5)*7*(h<12?1:.5));socle(X,Z,y,'cobbled_rift_slate');if(e)for(let v=1;v<=H;v++)k.put(X,y+v,Z,Math.abs(a)==r&&Math.abs(b)==r?'polished_rift_slate':v%5==3&&(!a||!b)?'rift_glass_pane':['rift_slate_bricks','rift_slate_bricks','cobbled_rift_slate'],{})}}
 // arche au-dessus de la route
 for(let z=112;z<=124;z++)for(let x=8;x<=10;x++){const u=(z-118)/5.4,y0=Math.round(5+4*Math.sqrt(Math.max(0,1-u*u)));for(let v=Math.abs(u)>=1?1:y0;v<=Math.max(Math.abs(u)>=1?6:y0+2,12-Math.round(k.vn(x/2,z/2)*4));v++)k.put(x,Y+v,z,Math.abs(v-y0)<1?'polished_rift_slate':['rift_slate_bricks','cobbled_rift_slate','rift_slate_bricks'])}
 for(const z of[115,121])k.put(9,Y+7,z,'minecraft:chain',{axis:'y'}),k.lan(9,Y+6,z,true);
 place(20,98,8,pave);S.marche=[17,k.gy(17,99)+1,99];
 // fontaine tarie devenue bac du troc : comptoir rond couvert
 {const cx=24,cz=97,y=k.gy(cx,cz);for(let a=-4;a<=4;a++)for(let b=-4;b<=4;b++){const q=Math.hypot(a,b);if(q>4.4)continue;const X=cx+a,Z=cz+b;socle(X,Z,y,'polished_rift_slate');if(q>2.6&&q<=3.5&&!(a<0&&Math.abs(b)<1))k.put(X,y+1,Z,(a+b)%2?'minecraft:barrel':'dusk_planks',(a+b)%2?{facing:'up',open:false}:undefined)}
  for(let i=0;i<8;i++){const t=i/8*6.283+.39,X=cx+Math.round(Math.cos(t)*4),Z=cz+Math.round(Math.sin(t)*4);for(let v=1;v<6;v++)k.lg(X,y+v,Z,'dusk_log')}
  for(let v=0;v<6;v++){const r=5.4-v*.95;for(let a=-6;a<=6;a++)for(let b=-6;b<=6;b++){const q=Math.hypot(a,b);if(q<=r&&q>r-1.5){const s=Math.floor((Math.atan2(b,a)+3.15)/6.3*8)%2;k.put(cx+a,y+5+v,cz+b,s?'worn_airship_canvas':'dusk_planks')}}}for(let v=5;v<12;v++)k.lg(cx,y+v,cz,'dusk_log');for(let a=-3;a<=3;a++)k.lg(cx+a,y+5,cz,'dusk_log','x');k.lan(cx-1,y+4,cz,true);k.lan(cx+2,y+4,cz,true)}
 // etals de toile
 const etal=(x,z,ax,col,cas)=>{const y=k.gy(x,z),P=(a,b)=>ax=='x'?[x+a,z+b]:[x+b,z+a];for(let a=0;a<5;a++)for(let b=0;b<4;b++){const[X,Z]=P(a,b);socle(X,Z,y,k.ch(.5)?'small_riftstone_bricks':'cobbled_riftstone')}
  for(const a of[0,4])for(const b of[0,3]){if(cas&&a==4)continue;const[X,Z]=P(a,b);for(let v=1;v<(b?4:3);v++)k.put(X,y+v,Z,'dusk_fence',{});}
  for(let a=0;a<5;a++){const[X,Z]=P(a,0);if(k.ch(.8))k.put(X,y+1,Z,k.ch(.4)?'minecraft:barrel':'dusk_planks');for(let b=0;b<4;b++){const[A,B]=P(a,b);if(k.vn(A/2,B/2)<(cas?.45:.72))k.put(A,y+(b>1?4:3)-(cas?a>>1:0),B,(a%2)?'airship_canvas':col)}}if(!cas){const[X,Z]=P(2,2);k.put(X,y+3,Z,'dusk_fence',{});k.lan(X,y+2,Z,true)}};
 etal(12,103,'x','dusk_planks');etal(24,105,'x','mist_planks',1);etal(11,92,'z','brass_hull_plating');etal(18,86,'x','rift_planks');etal(26,86,'x','dusk_planks',1);etal(30,106,'x','rift_planks');
 tas(33,102,6);tas(15,108,5);tas(31,99,4);k.tree(36,88,'mist',7,3,{hang:.1});zone('marche',4,62,47,123)}
// ---------- jardins : serre et moulin
{coupe((x,z)=>x>58&&x<95&&z>28&&z<88);doux(78,58,18,24,.8);
 // serre : voute de verre brisee
 {const x0=77,x1=93,z0=54,W=9,y=k.gy(84,58);for(let x=x0;x<=x1;x++)for(let b=0;b<W;b++){const z=z0+b,e=x==x0||x==x1,s=b==0||b==W-1,u=(b-4)/4.4,h=Math.round(3+5*Math.sqrt(1-u*u)),rib=(x-x0)%4==0;socle(x,z,y,e||s?'small_riftstone_bricks':'rift_dirt');
   if(s||e)for(let v=1;v<=2;v++)k.put(x,y+v,z,pierre);const tr=k.vn(x/3,z/3)>.6;const pose=v=>rib?k.lg(x,y+v,z,'dusk_log',v>5?'z':'y'):!tr&&k.put(x,y+v,z,'rift_glass');
   if(e){for(let v=3;v<=h;v++)if(b==4&&v<4)0;else b%4==0?k.lg(x,y+v,z,'dusk_log'):!tr&&k.put(x,y+v,z,'rift_glass')}
   else{const h2=Math.round(3+5*Math.sqrt(Math.max(0,1-((Math.abs(b-4)+1)/4.4)**2)));for(let v=s?3:Math.max(3,Math.min(h,h2+1));v<=h;v++)pose(v)}
   if(!e&&!s){if(b==4)k.put(x,y,z,'cobbled_riftstone');else if(x%6==2)k.put(x,y,z,'rift_water',{level:0});else{k.put(x,y,z,'rift_farmland',{moisture:7});if(k.ch(.7))k.put(x,y+1,z,b<4?'shard_wheat':'lantern_berries',{age:k.ri(1,3)})}}}
  for(const x of[x0,x1])for(let v=1;v<4;v++)k.air(x,y+v,z0+4);for(const x of[x0+4,x0+12])k.lan(x,y+7,z0+4,true)}
 // moulin
 {const cx=66,cz=47,y=k.gy(cx,cz);for(let v=0;v<=17;v++){const r=5.6-v*.11;for(let a=-6;a<=6;a++)for(let b=-6;b<=6;b++){const q=Math.hypot(a,b);if(q>r)continue;if(v==0){socle(cx+a,cz+b,y,'small_riftstone_bricks');continue}q>r-1.2?k.put(cx+a,y+v,cz+b,(a==0||b==0)&&v%6>2&&v%6<5?'rift_glass_pane':v>11?['white_banded_stone','bone_planks']:v>5?['white_banded_stone','white_banded_stone','cobbled_riftstone']:pierre,{}):v%6==0&&k.put(cx+a,y+v,cz+b,'dusk_planks')}}
  for(let v=1;v<4;v++)for(let a=4;a<7;a++)k.air(cx+a,y+v,cz);for(let v=0;v<8;v++){const r=5.6-v*.75;for(let a=-6;a<=6;a++)for(let b=-6;b<=6;b++){const q=Math.hypot(a,b);if(q<=r&&q>r-1.7)k.put(cx+a,y+18+v,cz+b,v%4==3?'brass_hull_plating':'dusk_planks')}}
  k.lan(cx,y+5,cz,true);k.lan(cx,y+11,cz,true)}
 // parcelles en gradins, cloturees, a moitie en friche
 for(const[x0,z0,x1,z1,n]of[[78,66,92,72,.75],[64,61,69,76,.4],[78,40,92,49,.3]]){for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const y=k.gy(x,z);if(y<0||ship(x,z)||!/grass_block|dirt/.test(k.is(x,y,z)||'')||k.is(x,y+1,z)&&!/grass|flower|slab/.test(k.is(x,y+1,z)))continue;k.air(x,y+1,z);k.air(x,y+2,z);const e=x==x0||x==x1||z==z0||z==z1;if(e){if(k.ch(.7))k.put(x,y+1,z,'mist_fence',{})}else if((x-x0)%5==3)k.put(x,y,z,'rift_water',{level:0});else if(k.ch(n)){k.put(x,y,z,'rift_farmland',{moisture:7});k.put(x,y+1,z,z%4<2?'shard_wheat':'shadow_roots',{age:k.ri(0,3)})}else if(k.ch(.5))k.put(x,y+1,z,'rift_short_grass')}}
 place(72,52,5,pave);S.jardins=[72,k.gy(72,52)+1,52];tas(74,58,5);k.tree(90,78,'rift',6,3);k.tree(94,44,'mist',7,3,{hang:.1});zone('jardins',60,30,97,82)}
// ---------- observatoire
{coupe((x,z)=>x>176&&x<228&&z>32&&z<80);doux(200,54,22,20,.8);
 const cx=199,cz=51,y=k.gy(cx,cz);for(let v=0;v<=19;v++)for(let a=-11;a<=11;a++)for(let b=-11;b<=11;b++){const q=Math.hypot(a,b);if(v==0){if(q<=10.4)socle(cx+a,cz+b,y,q<9?((Math.round(q)%3==0)?'polished_rift_slate':'polished_riftstone'):'small_riftstone_bricks');continue}
   if(v<=9){if(q<=9.4&&q>8.1){const t=(Math.atan2(b,a)+6.3)*16/6.283,w=Math.floor(t)%2==0&&v>2&&v<8;k.put(cx+a,y+v,cz+b,v==9?'polished_rift_slate':w?'rift_glass':v<3?pierre:['white_banded_stone','white_banded_stone','riftstone_bricks'])}else if(v<4&&q<=10.4&&q>9.4&&Math.abs(Math.atan2(b,a)*8/3.1416%1)<.35)k.put(cx+a,y+v,cz+b,'riftstone_bricks')}
   else{const h=v-9,q3=Math.hypot(q,h);if(q3<=9.6&&q3>8.4){const fente=Math.abs(b)<=1&&a>-1;if(!fente&&k.vn((a+20)/4,(b+v)/4)<.71)k.put(cx+a,y+v,cz+b,(Math.round(Math.atan2(b,a)*12/3.1416)%3==0)?'dusk_wood':'brass_hull_plating',(Math.round(Math.atan2(b,a)*12/3.1416)%3==0)?{axis:'y'}:undefined)}}}
 for(let v=1;v<5;v++)for(let b=-1;b<=1;b++)for(let a=8;a<=11;a++)if(v<4||!b)k.air(cx-a,y+v,cz+b);for(let v=1;v<5;v++)for(let b=-1;b<=1;b++)for(let e=8;e<=11;e++)if(v<4||!b)k.air(cx+b,y+v,cz+e);
 // lunette de laiton
 for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)for(let v=1;v<6;v++)if(v<3||!a&&!b||v==5)k.put(cx+a,y+v,cz+b,v<3?'polished_rift_slate':'brass_hull_plating');for(let r=-3;r<=15;r+=.4){const X=cx+r*.75,Yy=y+8+r*.62,w=r>9?1.6:1.2;for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)if(Math.hypot(a,b)<=w)k.put(Math.round(X-a*.62),Math.round(Yy+a*.75),cz+b,Math.floor(r)%5==4||r>14?'brass_crystal_pillar':'brass_hull_plating',Math.floor(r)%5==4||r>14?{axis:'x'}:undefined)}
 for(const[a,b]of[[-6,-4],[-6,4],[4,-6],[4,6],[0,-7],[-4,6]])for(let v=1;v<4;v++)k.put(cx+a,y+v,cz+b,'minecraft:bookshelf');k.lg(cx-3,y+9,cz,'dusk_log','x');for(let a=-9;a<0;a++)k.lg(cx+a,y+9,cz,'dusk_log','x');k.lan(cx-5,y+8,cz,true);
 // cadran de pierres dehors
 place(198,68,6,['polished_rift_slate','small_riftstone_bricks','polished_riftstone']);S.observatoire=[198,k.gy(198,68)+1,68];for(let i=0;i<9;i++){const t=i/9*6.283,X=198+Math.round(Math.cos(t)*7),Z=68+Math.round(Math.sin(t)*7),h=k.ri(1,4);if(i%3!=1)for(let v=1;v<=h;v++)k.put(X,k.gy(X,Z)+v,Z,v==h&&h>2?'chiseled_riftstone':'riftstone_bricks')}
 tas(188,62,4);k.tree(216,60,'mist',8,4,{hang:.1});k.tree(184,42,'dusk',7,3);zone('observatoire',178,34,226,80)}
// ---------- chapelle et dispensaire
{const f=(x,z)=>x>68&&x<140&&z>164&&z<196||x>66&&x<101&&z>150&&z<166;coupe(f);doux(104,180,32,12,.8);
 const x0=94,L=27,z0=174,W=13,y=k.gy(106,180),cz=z0+6;for(let a=0;a<L;a++)for(let b=0;b<W;b++){const x=x0+a,z=z0+b,e=a==0||a==L-1||b==0||b==W-1;socle(x,z,y,e?'small_riftstone_bricks':(a+b)%2?'polished_rift_slate':'polished_riftstone');const cas=k.vn(a/5+2,b/9+4)*.75+k.vn(a/2,b/2)*.25,H=Math.round(cas>.62?2+k.r()*2:cas>.5?6:10);
   if(e){const w=(b==0||b==W-1)&&a%4==2||(a==L-1)&&Math.abs(b-6)<3;for(let v=1;v<=H;v++)k.put(x,y+v,z,w&&v>2&&v<9?(k.ch(.45)?'rift_glass':null):v==10?'polished_rift_slate':pierre)}
   if((b==0||b==W-1)&&a%4==0)for(const s of[1,2]){const Z=z+(b?s:-s);socle(x,Z,y,'small_riftstone_bricks');for(let v=1;v<=Math.min(H,s==1?8:4);v++)k.put(x,y+v,Z,'riftstone_bricks')}}
 // arcs restants de la charpente
 for(const a of[4,8,12,20,24]){const ca=a==12?.55:1;for(let b=1;b<W-1;b++){const u=(b-6)/6.4,h=Math.round(7+8*Math.sqrt(1-u*u));if(b/(W-1)>ca)break;const h2=b<6?Math.round(7+8*Math.sqrt(1-((b-7)/6.4)**2)):h;for(let v=Math.min(h,b<=1||b>=W-2?8:h-1);v<=h;v++)k.lg(x0+a,y+v,z0+b,'dusk_log','z')}for(const b of[0,W-1])if(b/(W-1)<=ca)for(let v=1;v<=10;v++)k.put(x0+a,y+v,z0+b,'riftstone_bricks')}
 // lambeaux de toit
 for(let a=0;a<L;a++)for(let b=0;b<W;b++){if(k.vn(a/4+9,b/4)<.53||!(a<10||a>18))continue;const u=(b-6)/6.8,h=Math.round(8.4+8*Math.sqrt(1-u*u));k.put(x0+a,y+h,z0+b,'rift_slate_bricks')}
 // clocher tronque a l'ouest
 {const X0=x0-7,Z0=cz-4;for(let a=0;a<9;a++)for(let b=0;b<9;b++){const e=a==0||b==0||a==8||b==8,co=(a==0||a==8)&&(b==0||b==8),H=Math.round(27-9*k.vn(a/4+1,b/4)-(a>4?3:0));socle(X0+a,Z0+b,y,'small_riftstone_bricks');if(!e)k.top[(Z0+b)*g.w+X0+a]=y;for(let v=1;v<=H;v++)if(e)k.put(X0+a,y+v,Z0+b,co?'polished_rift_slate':(Math.abs(a-4)<2||Math.abs(b-4)<2)&&(v>16&&v<22||v>8&&v<12&&(a==4||b==4))?null:pierre);else k.air(X0+a,y+v,Z0+b)}
  for(let v=1;v<6;v++)for(let b=3;b<=5;b++)if(v<5||b==4){k.air(X0,y+v,Z0+b);k.air(X0+8,y+v,Z0+b);k.air(x0,y+v,Z0+b)}for(let a=0;a<9;a++)k.lg(X0+a,y+16,Z0+4,'dusk_log','x');k.put(X0+4,y+15,Z0+4,'minecraft:chain',{axis:'y'});k.lan(X0+4,y+14,Z0+4,true)}
 // autel, bancs
 for(let b=-1;b<=1;b++)k.put(x0+L-4,y+1,cz+b,'polished_rift_slate');k.put(x0+L-4,y+2,cz,'large_rift_crystal_cluster',{facing:'up'});for(const a of[7,10,13,16])for(const s of[-3,3])for(let e=-1;e<=1;e++)if(k.ch(.7))k.st(x0+a,y+1,cz+s+e,'dusk_stairs','west');for(const[a,b]of[[9,4],[17,9]])k.put(x0+a,y+1,z0+b,'ember_brazier',{lit:'true'});
 // bassin de soin, devant le clocher
 place(80,176,6,pave);{const bx=78,bz=170,Yb=k.gy(bx,bz);for(let a=-4;a<=4;a++)for(let b=-4;b<=4;b++){const q=Math.hypot(a,b);if(q>4.3)continue;socle(bx+a,bz+b,Yb,'polished_rift_slate');if(q>3.1)k.put(bx+a,Yb+1,bz+b,'small_riftstone_bricks');else if(q>.8)k.put(bx+a,Yb+1,bz+b,'rift_water',{level:0})}for(let v=1;v<3;v++)k.put(bx,Yb+v,bz,'riftstone_bricks');S.bassin=[bx,Yb+3,bz];for(const f of['north','south','east','west'])k.put(bx+D[f][0],Yb+2,bz+D[f][1],'medium_rift_crystal_cluster',{facing:f})}
 S.chapelle=[80,k.gy(80,177)+1,177];k.tree(72,182,'mist',8,4,{hang:.15});k.tree(126,176,'dusk',7,3);zone('chapelle',68,152,140,194)}
// ---------- carriere
{const cx=84,cz=208,Y=46;coupe((x,z)=>Math.hypot(x-cx,z-cz)<24&&z>186);
 for(let x=cx-20;x<=cx+20;x++)for(let z=cz-22;z<=Math.min(219,cz+12);z++){const t=k.gy(x,z);if(t<0)continue;const q=Math.hypot((x-cx)/1.15,z-cz)+(k.vn(x/4,z/4)-.5)*3,ouv=z<cz&&Math.abs(x-cx)<9;const lim=q<8.5?Y:q<11?Y+3:q<13.5?Y+6:99;const y=ouv&&q<24?Math.min(t,Math.max(Y,q<13?Y:lim==99?Y:lim)):Math.min(t,lim);if(y>=t&&!(q<13.5&&t<=Y))continue;for(let v=y+1;v<=t+1;v++)k.air(x,v,z);
  k.put(x,y,z,k.pick(['riftstone','riftstone','cobbled_riftstone','riftstone','rift_dirt']));k.top[z*g.w+x]=y}
 // parois : roche et minerais
 for(let x=cx-20;x<=cx+20;x++)for(let z=cz-22;z<=218;z++){const t=k.gy(x,z);if(t<0||x<1)continue;for(const f in D){const o=k.gy(x+D[f][0],z+D[f][1]);if(o>=0&&o<t-1)for(let v=o;v<=t;v++){if(v==t&&/grass_block/.test(k.is(x,v,z)||''))continue;const m=k.vn(x/2.2+v,z/2.2+v*.7);k.put(x,v,z,m>.83?k.pick(['rift_iron_ore','rift_copper_ore','ember_crystal_ore']):m<.14?'rich_rift_ore':'riftstone')}}}
 // entree de mine au fond
 {const mz=cz+9;let zf=mz;while(k.gy(cx,zf)<Y+4&&zf<216)zf++;for(let z=zf-1;z<Math.min(219,zf+8);z++)for(let a=-2;a<=2;a++)for(let v=1;v<=4;v++)k.air(cx+a,Y+v,z);for(let z=zf-1;z<218;z+=3){for(const a of[-2,2])for(let v=1;v<=4;v++)k.lg(cx+a,Y+v,z,'dusk_log');for(let a=-3;a<=3;a++)k.lg(cx+a,Y+5,z,'dusk_log','x');k.lan(cx+1,Y+4,z,true)}
  for(let z=cz-14;z<zf+7&&z<218;z++){const y=k.gy(cx-0,z);if(!k.is(cx,Y+1,z)&&k.is(cx,Y,z)&&k.ch(.85))k.put(cx,Y+1,z,'minecraft:rail',{shape:'north_south',waterlogged:false})}}
 // echafaudage et grue
 {const x=cx+8,z=cz-1,y=k.gy(x,z);for(let v=1;v<=9;v++)for(const[a,b]of[[0,0],[3,0],[0,3],[3,3]])k.lg(x+a,y+v-(k.gy(x+a,z+b)>y?0:0),z+b,'dusk_log');for(const v of[4,9])for(let a=0;a<=3;a++)for(let b=0;b<=3;b++)k.ch(.85)&&k.put(x+a,y+v,z+b,'dusk_planks');for(let a=-9;a<=5;a++)k.lg(x+a,y+11,z+1,'dusk_log','x');for(let v=10;v<12;v++)k.lg(x+1,y+v,z+1,'dusk_log');for(let v=10;v>5;v--)k.put(x-9,y+v,z+1,'minecraft:chain',{axis:'y'});for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)k.put(x-9+a,y+5,z+1+b,'riftstone');k.lan(x-4,y+10,z+1,true)}
 for(const[a,b]of[[-7,-4],[6,-9],[-6,5],[7,6]]){const y=k.gy(cx+a,cz+b);k.put(cx+a,y+1,cz+b,'ember_brazier',{lit:'true'})}
 S.carriere=[84,k.gy(84,200)+1,200];tas(77,196,5);tas(90,192,5);buches(74,190,'x',5);zone('carriere',62,186,108,219)}
// ---------- maisons de remplissage
const STY={marche:[{wall:'bone_planks',roof:'mist',trim:'dusk'},{wall:'white_banded_stone',ground:'small_riftstone_bricks',roof:'dusk',trim:'mist'}],jardins:[{wall:'mist_planks',roof:'mist',trim:'dusk'},{wall:'white_banded_stone',ground:'small_riftstone_bricks',roof:'rift',trim:'dusk'}],observatoire:[{wall:'white_banded_stone',ground:'riftstone_bricks',roof:'rift_slate_brick',trim:'mist'},{wall:'riftstone_bricks',roof:'rift_slate_brick',trim:'dusk'}],chapelle:[{wall:'white_banded_stone',ground:'riftstone_bricks',roof:'rift_slate_brick',trim:'dusk'},{wall:'rift_planks',roof:'dusk',trim:'rift',ground:'small_riftstone_bricks'}],carriere:[{wall:'dusk_planks',roof:'cobbled_rift_slate',trim:'dusk',ground:'cobbled_riftstone'},{wall:'riftstone_bricks',roof:'dusk',trim:'rift'}],faubourg:[{wall:'white_banded_stone',ground:'small_riftstone_bricks',roof:'dusk',trim:'rift'},{wall:'mist_planks',ground:'small_riftstone_bricks',roof:'rift_slate_brick',trim:'dusk'},{wall:'bone_planks',roof:'mist',trim:'dusk'},{wall:'rift_planks',roof:'rift',trim:'dusk'}]};
V.remplir=(q,x0,z0,x1,z1,n,ess=6000)=>{const pav=(x,z)=>/bricks$|polished|cobbled/.test(k.is(x,k.gy(x,z),z)||'');let faits=0;for(let i=0;i<ess&&faits<n;i++){const ridge=k.pick(['x','z']),L=k.pick([7,9,9,11,11,13]),W=k.pick([7,7,9]),w=ridge=='x'?L:W,l=ridge=='x'?W:L,x=k.ri(x0,x1-w),z=k.ri(z0,z1-l);let ok=true,mi=99,ma=-1,libre=0;
  for(let X=x-2;X<x+w+2&&ok;X++)for(let Z=z-2;Z<z+l+2;Z++){const t=k.gy(X,Z);if(t<0||ship(X,Z)||((X-128)/83)**2+((Z-114)/40)**2<1){ok=false;break}mi=Math.min(mi,t);ma=Math.max(ma,t);if(X>=x-1&&X<=x+w&&Z>=z-1&&Z<=z+l&&pav(X,Z)){ok=false;break}for(let v=1;v<6;v++){const b=k.is(X,t+v,Z);if(b&&!/grass$|flower|leaves|_log$|roots|slab$|bush/.test(b)){ok=false;break}if(b&&/farmland/.test(b))ok=false}if(/farmland|water/.test(k.is(X,t,Z)||''))ok=false;if(!ok)break}
  if(!ok||ma-mi>4)continue;
  // cote le plus proche d'une rue
  let best=null;for(const[sd,dx,dz,cx,cz]of[['n',0,-1,x+(w>>1),z],['s',0,1,x+(w>>1),z+l-1],['w',-1,0,x,z+(l>>1)],['e',1,0,x+w-1,z+(l>>1)]])for(let r=2;r<13;r++)if(pav(cx+dx*r,cz+dz*r)){if(!best||r<best[1])best=[sd,r];break}
  if(!best)continue;coupe((X,Z)=>X>=x-2&&X<x+w+2&&Z>=z-2&&Z<z+l+2);
  const s=best[0],side=ridge=='x'?{n:'b0',s:'b1',w:'a0',e:'a1'}[s]:{n:'a0',s:'a1',w:'b0',e:'b1'}[s],F=k.pick([1,2,2,2]);
  M({...k.pick(STY[q]||STY.faubourg),x,z,L,W,ridge,floors:F,jetty:F>1&&k.ch(.7)?'b':undefined,door:{side,at:side[0]=='a'?W>>1:k.pick([3,L-4])},chimney:k.pick([1,-2]),steep:F==1&&k.ch(.6)?1:undefined,dormer:F>1&&L>9&&k.ch(.4)?L>>1:undefined},q);{const h=maisons[maisons.length-1],[dx,dz]=h._door||[x,z];let bb=null;for(let r=1;r<15&&!bb;r++)for(let a=-r;a<=r&&!bb;a++)for(const[X,Z]of[[dx+a,dz-r],[dx+a,dz+r],[dx-r,dz+a],[dx+r,dz+a]])if(pav(X,Z)&&(X<x-1||X>x+w||Z<z-1||Z>z+l)){bb=[X,Z];break}if(bb)k.path([[dx,dz],bb],1.1,pave,.3)}faits++}return faits};
V.maisons=()=>{const r={};const Z2=Object.fromEntries(zones.map(z=>[z[0],z]));for(const[q,n]of[['marche',7],['jardins',4],['observatoire',5],['chapelle',6],['carriere',4]])r[q]=V.remplir(...Z2[q],n);
 r.faubourg=0;for(const[a,b,c2,d,n]of[[140,142,212,200,4],[110,186,202,216,9],[44,122,74,186,5],[94,66,180,82,3],[118,150,150,196,3],[200,64,250,90,3],[46,40,64,104,3],[10,124,44,200,7],[94,160,140,174,2],[14,50,58,86,4],[142,24,190,50,4],[206,140,246,166,2],[60,160,82,200,3],[96,186,130,214,3]])r.faubourg+=V.remplir('faubourg',a,b,c2,d,n);return r};
// ---------- ruine
V.ruine=()=>{let i=0;const n=[0,0,0,0];for(const h of maisons){const b=box(h),quai=h.y!==undefined&&h.low,u=k.r(),lv=quai?1:h.lv??(h.L==15?2:u<.2?1:u<.72?2:3);h.lv=lv;n[lv]++;const[x0,,z0,x1,,z1]=b,mx=(x0+x1)/2,mz=(z0+z1)/2,H=h.H||4,haut=h.ye+3,lx=x1-x0,lz=z1-z0;
  if(lv==1){for(let t=0;t<2;t++)R.bite(mx+(k.r()-.5)*lx*.6,h.ye+k.ri(1,3),mz+(k.r()-.5)*lz*.6,2.4+k.r()*1.3,{min:h.ye-1})}
  if(lv==2){const sx=k.pick([-1,1]),sz=k.pick([-1,1]),r=5+k.r()*2;R.bite(mx+sx*lx*.36,h.ye+.5,mz+sz*lz*.36,r,{min:h.y0+2,frame:.45,sy:.75,deb:.22});R.bite(mx-sx*lx*.2,h.ye+3,mz-sz*lz*.15,2.6+k.r()*1.4,{min:h.ye-1})}
  if(lv==3){const deb=[];for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const cut=h.y0+1.5+k.vn(x/3.2+h.x,z/3.2)*(h.floors>1?9.5:6.5);for(let y=b[4]+6;y>cut;y--){const m=k.is(x,y,z);if(!m||y<=k.gy(x,z))continue;if(/_log$/.test(m)&&y<h.ye&&y<cut+4&&k.ch(.6))continue;if(/bricks$|cobbled/.test(m)&&y>h.ye&&k.is(x,y-1,z)&&y<h.ye+3)continue;if(k.ch(.07))deb.push([x,z,m]);k.air(x,y,z)}}for(const[x,z,m]of deb)R.drop(x+k.ri(-1,1),z+k.ri(-1,1),m,h.y0+6)}
  R.wear(b,{lit:true,door:lv>1&&k.ch(.7)?false:undefined});
  R.fall(b[0]-1,Math.max(1,b[1]-2),b[2]-1,b[3]+1,Math.min(g.h-1,b[4]+8),b[5]+1);
  // l'herbe revient dans les maisons ouvertes au ciel
  if(lv>1)for(let x=x0+3;x<=x1-3;x++)for(let z=z0+3;z<=z1-3;z++){if(/dusk_planks$/.test(k.is(x,h.y0,z)||'')&&!k.is(x,h.y0+1,z)){let ciel=true;for(let y=h.y0+1;y<b[4]+6;y++)if(k.is(x,y,z)){ciel=false;break}if(ciel){const v=k.vn(x/2,z/2);if(v>.5){k.put(x,h.y0,z,v>.62?'rift_grass_block':'cobbled_riftstone');if(v>.62&&k.ch(.5))k.put(x,h.y0+1,z,k.pick(['rift_short_grass','rift_short_grass','golden_reef_flower']))}else if(v<.25)k.put(x,h.y0+1,z,'rift_moss_carpet')}}}
  if(lv==3&&k.ch(.45)){const X=Math.round(mx),Z=Math.round(mz);if(!k.is(X,h.y0+1,Z)&&k.is(X,h.y0,Z)){k.put(X,h.y0,Z,'rift_dirt');k.tree(X,Z,k.pick(['rift','mist','dusk']),k.ri(6,8),2,{y:h.y0})}}
  // tas de pierres au pied des murs
  for(let t=0;t<(lv-1)*7;t++){const X=k.ri(x0,x1),Z=k.ri(z0,z1),y=k.gy(X,Z);if(y>0&&!ship(X,Z)&&/grass_block|dirt/.test(k.is(X,y,Z)||'')&&(!k.is(X,y+1,Z)||/grass$/.test(k.is(X,y+1,Z)))){k.air(X,y+2,Z);k.ch(.5)?k.sl(X,y+1,Z,k.pick(['cobbled_riftstone_slab','dusk_slab','cobbled_rift_slate_slab'])):k.put(X,y+1,Z,k.pick(['cobbled_riftstone','mossy_riftstone','cobbled_rift_slate']))}}
 }
 // grands batiments : morsures
 const Mo=(x,y,z,r,o)=>R.bite(x,y,z,r,{frame:.4,deb:.12,...o});
 const yT=k.gy(126,44);Mo(131,yT+44,40,6);Mo(121,yT+37,48,3.5,{min:yT+30});Mo(131,yT+20,46,2.6);Mo(232,57,84,4);Mo(220,56,97,4,{min:50});Mo(186,56,166,4,{min:49});Mo(179,55,161,2.5,{min:49});Mo(155,54,170,3,{min:48});Mo(66,k.gy(66,47)+24,50,4.5);Mo(61,k.gy(66,47)+13,45,3);Mo(193,k.gy(199,51)+15,57,4.5);Mo(207,k.gy(199,51)+8,45,3);Mo(51,53,142,2.6,{min:50});
 for(let j=0;j<9;j++)Mo(258+k.ri(-5,5),60+k.ri(-4,5),88+k.ri(0,20),1.3+k.r()*1.5,{deb:0});
 R.fall(60,38,28,96,90,60);R.fall(180,40,34,222,90,72);R.fall(112,38,30,140,115,58);
 R.green([4,30,60,46,60,188],.3);R.green([60,30,30,97,75,80],.35);R.green([184,30,38,214,70,66],.35);R.green([84,30,170,124,75,190],.45);
 return n};
V.ailes=()=>{const cx=66,cz=47,y=k.gy(72,47)>0?k.gy(cx,cz):0;
  const hy=y+16,hx=cx+7;for(let a=2;a<=7;a++)k.lg(cx+a,hy,cz,'dusk_log','x');for(let i=0;i<4;i++){const t=.5+i*1.571,L=i==1?5:i==2?9:12;for(let r=0;r<=L;r+=.5){const b=Math.cos(t)*r,v=Math.sin(t)*r;k.lg(hx,Math.round(hy+v),cz+Math.round(b),'dusk_log',Math.abs(Math.cos(t))>.7?'z':'y');if(r>2.5)for(let w=1;w<=3;w++){const B=Math.round(b-Math.sin(t)*w),U=Math.round(v+Math.cos(t)*w);if(k.vn(B/2+i*9,U/2)<.78)k.put(hx,hy+U,cz+B,w==3||r%3==0?'dusk_planks':'worn_airship_canvas')}}}
};
V.lampes=()=>{for(const[x,z]of[[193,73],[203,63],[205,71]]){const y=k.gy(x,z);if(!k.is(x,y+1,z)||/grass$|flower/.test(k.is(x,y+1,z))){k.air(x,y+2,z);k.put(x,y+1,z,'polished_rift_slate');k.put(x,y+2,z,'ember_brazier',{lit:'true'})}}
 const P=[[172,68],[204,140],[212,108],[60,36],[84,156],[92,180],[100,164],[206,66],[140,76],[170,76],[148,22],[161,166],[171,174],[86,175],[75,179],[129,63],[139,57],[212,132],[196,76],[56,97],[67,81],[84,73],[104,68],[122,69],[160,71],[182,79],[203,81],[210,98],[209,128],[199,148],[180,149],[160,150],[141,160],[126,164],[105,171],[87,163],[71,148],[57,138],[47,124],[34,107],[22,111],[4,115],[16,96],[18,80],[36,75],[52,81],[69,66],[75,50],[84,37],[190,63],[211,63],[222,77],[83,172],[89,186],[82,190],[119,186],[134,187],[65,155],[63,170],[56,175],[150,200],[172,202],[188,197],[113,196],[38,64],[48,56],[14,136],[12,150],[20,168],[31,177],[220,146],[166,37],[178,49]];let n=0;for(const[x,z]of P){for(const[a,b]of[[0,0],[1,0],[-1,0],[0,1],[0,-1],[2,0],[-2,0],[0,2],[0,-2]]){const X=x+a,Z=z+b,y=k.gy(X,Z);if(y<0||ship(X,Z)||k.is(X,y+1,Z)&&!/grass$|flower/.test(k.is(X,y+1,Z)))continue;k.air(X,y+1,Z);k.air(X,y+2,Z);k.lamp(X,Z);n++;break}}return n};
V.zones=zones;return V};
