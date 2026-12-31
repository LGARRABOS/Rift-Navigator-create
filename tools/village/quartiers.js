// La petite ville en ruine autour du dirigeable : neuf quartiers, une rue de ceinture, des maisons (choix de Luc, 29 decembre 2026).
// Appele tout a la fin par make_island.js, avec son propre tirage au hasard : ni le village du dirigeable ni le temple ne bougent.
// Grille : origine (540,60,270) de l'ile, 292 x 130 x 220. Ici : artisans, guet, port, auberge ; ville.js : le reste, les rues, les maisons, la ruine.
'use strict';
module.exports=function quartiers(g){const{Kit,D,OP,R4}=require('./kit.js'),ruine=require('./ruine.js'),settle=require('./pose.js');
const avant=g.c.slice(),S0=g.set.bind(g),k=new Kit(g,411),R=ruine(k);
// rien ne change sous l'enveloppe, ni aux braseros du chemin du temple (plan.voie : ils s'allument avec le sommet)
const voie=[[63,11],[65,35],[50,52],[47,76],[30,93]];
const nef=(x,z)=>((x-128)/80)**2+((z-114)/37)**2<1||x>196&&x<212&&Math.abs(z-114)<14,ship=(x,z)=>nef(x,z)||voie.some(([a,b])=>Math.abs(x-a)<2&&Math.abs(z-b)<2);
let refus=0;let protege=(x,y,z)=>ship(x,z);g.set=(x,y,z,n,p,b)=>{if(protege(x,y,z)){refus++;return}S0(x,y,z,n,p,b)};
for(let x=0;x<g.w;x++)for(let z=0;z<g.d;z++){let t=-1;for(let y=75;y>=0;y--){const n=g.name(x,y,z);if(n&&/:(rift_grass_block|rift_dirt|abyss_stone|riftstone|mossy_riftstone|cobbled_riftstone|small_riftstone_bricks|polished_riftstone|riftstone_bricks|.*_ore)$/.test(n)){t=y;break}}k.top[z*g.w+x]=t}
// retire les arbres d'une zone, en entier
const coupe=f=>{const vu=new Set();let n=0;for(let x=1;x<g.w-1;x++)for(let z=1;z<g.d-1;z++)if(f(x,z)&&!ship(x,z))for(let y=k.gy(x,z)+1;y<k.gy(x,z)+22;y++){const b=k.is(x,y,z);if(!b)continue;if(/_leaves$|_log$/.test(b)&&!vu.has(g.i(x,y,z))){const q=[[x,y,z]];vu.add(g.i(x,y,z));for(let i=0;i<q.length;i++){const[a,c,e]=q[i];for(let u=-1;u<2;u++)for(let v=-1;v<2;v++)for(let w=-1;w<2;w++){const X=a+u,Y=c+v,Z=e+w;if(Math.abs(X-x)>16||Math.abs(Z-z)>16||ship(X,Z)||Math.abs(Z-114)<5&&X>205||!/_leaves$|_log$/.test(k.is(X,Y,Z)||'')||vu.has(g.i(X,Y,Z)))continue;vu.add(g.i(X,Y,Z));q.push([X,Y,Z])}}for(const[a,c,e]of q)k.air(a,c,e);n++}else if(/grass$|flower|slab$|roots/.test(b)&&y<k.gy(x,z)+3&&!(Math.abs(z-114)<4&&x>205))k.air(x,y,z)}return n};
// adoucit le sol d'une zone vers une hauteur moyenne
const doux=(cx,cz,rx,rz,force=.75)=>{const h=[],P=[];for(let x=cx-rx-6;x<=cx+rx+6;x++)for(let z=cz-rz-6;z<=cz+rz+6;z++){if(k.gy(x,z)<0||ship(x,z)||Math.abs(z-114)<4&&x>205)continue;const q=Math.hypot((x-cx)/rx,(z-cz)/rz);if(q<1)h.push(k.gy(x,z));P.push([x,z,q])}h.sort((a,b)=>a-b);const m=h[h.length>>1];for(const[x,z,q]of P){const s=Math.max(0,Math.min(1,(1.18-q)/.4))*force,t=k.gy(x,z),y=Math.round(t+(m-t)*s);if(y!=t)k.level(x,z,y)}return m};
const maisons=[],M=(o,q)=>{const h=k.house({shutter:'dusk',...o});h.q=q;maisons.push(h);return h};
const box=h=>{const w=h.ridge=='x'?h.L:h.W,l=h.ridge=='x'?h.W:h.L;return[h.x-3,h.y0,h.z-3,h.x+w+2,h.ye+h.W+3,h.z+l+2]};
const place=(cx,cz,r,mix)=>{for(let x=cx-r-1;x<=cx+r+1;x++)for(let z=cz-r-1;z<=cz+r+1;z++){const q=Math.hypot(x-cx,z-cz)+(k.vn(x/3,z/3)-.5)*3;if(q>r||k.gy(x,z)<0)continue;const y=k.gy(x,z);if(!/grass_block|dirt|stone/.test(k.is(x,y,z)||''))continue;for(let v=y+1;v<y+4;v++)if(/grass$|flower/.test(k.is(x,v,z)||''))k.air(x,v,z);k.put(x,y,z,q<2.2?'polished_riftstone':Math.abs(q-r*.6)<.7?'polished_rift_slate':mix)}};
const pave=['small_riftstone_bricks','small_riftstone_bricks','cobbled_riftstone','riftstone','mossy_riftstone'];
const poteau=(x,z,h)=>{const y=k.gy(x,z);k.put(x,y+1,z,'riftstone_brick_wall',{});for(let q=2;q<=h;q++)k.lg(x,y+q,z,'dusk_log');return y+h};
const ton=(x,z)=>{const y=k.gy(x,z)+1;if(!k.is(x,y,z)&&!ship(x,z))k.put(x,y,z,'minecraft:barrel',{facing:k.pick(['up','up','north','east']),open:false})};
const tas=(x,z,n=5)=>{for(let i=0;i<n;i++){const X=x+k.ri(-1,1),Z=z+k.ri(-1,1);let y=k.gy(X,Z)+1;while(/barrel|planks/.test(k.is(X,y,Z)||''))y++;if(y<k.gy(X,Z)+3&&!k.is(X,y,Z))k.put(X,y,Z,k.pick(['minecraft:barrel','rift_planks','minecraft:barrel','mist_planks']),undefined);if(k.is(X,y,Z)=='minecraft:barrel')k.put(X,y,Z,'minecraft:barrel',{facing:k.pick(['up','north','west']),open:false})}};
const buches=(x,z,ax,n=4)=>{const y=k.gy(x,z)+1;for(let r=0;r<3;r++)for(let i=0;i<3-r;i++)for(let a=0;a<n;a++)k.lg(ax=='x'?x+a:x+i,y+r,ax=='x'?z+i:z+a,k.pick(['dusk_log','rift_log']),ax)};
// coque retournee : grande halle
const coque=(cx,cz,L,B,H)=>{const y0=k.gy(cx,cz);for(let a=-L/2|0;a<=L/2;a++){const s=a/(L/2),w=B/2*Math.sqrt(Math.max(0,1-Math.abs(s)**(s>0?2.4:5))),z=cz+a,top=y0+4+H*(1-.18*s*s)*(s>0?1-s**4*.5:1);if(w<1)continue;const i=(a+L)%5==0;
  for(let x=Math.floor(cx-B/2-1);x<=cx+B/2+1;x++){const u=Math.abs(x-cx)/w;if(u>1)continue;const t=Math.round(y0+3+(top-y0-3)*Math.sqrt(1-u*u*.92)),gx=k.gy(x,z),bord=Math.abs(x-cx)>w-1.2||a==(-L/2|0);for(let y=gx+1;y<=t+3;y++)k.air(x,y,z);for(let y=Math.min(gx,y0);y<=y0;y++)k.put(x,y,z,'small_riftstone_bricks');k.put(x,y0+1,z,bord?pave:'dusk_planks');
   if(bord)for(let y=y0+2;y<t;y++)k.put(x,y,z,i?'dusk_log':y==y0+4&&(a+L)%5!=1&&(a+L)%5!=4?'rift_glass':y<y0+3?pave:k.vn(z/4,y)>.6?'mist_planks':'dusk_planks',i?{axis:'y'}:undefined);
   const t2=u<.2?t+1:t;k.put(x,t,z,i?'brass_hull_plating':k.vn(z/5,x/1.3)>.6?'mist_planks':'dusk_planks');k.put(x,t-1,z,i?'dusk_wood':'dusk_planks',i?{axis:'x'}:undefined);if(x==cx){k.put(x,t+1,z,'brass_hull_plating');if(a%4==0)k.put(x,t+2,z,'dusk_fence',{})}
   for(let q=t-2;q>y0+3&&u>.55;q--){const v=Math.abs(x-cx)/w;if(v>.8)k.soft(x,q,z,'dusk_planks')}
   if(x==cx&&i&&Math.abs(s)<.9){k.put(x,t-2,z,'minecraft:chain',{axis:'y'});k.put(x,t-3,z,'minecraft:chain',{axis:'y'});k.lan(x,t-4,z,true)}}}
 return y0};
const S={};
// ========================= ARTISANS (sud) =========================
{coupe((x,z)=>x>138&&x<208&&z>144&&z<198);doux(172,170,32,22,.8);
 k.path([[159,147],[160,158],[165,169],[178,171],[190,167],[197,152],[196,138]],2.3,pave,.25);k.path([[165,169],[158,178],[160,192]],1.7,pave,.3);k.path([[178,171],[184,184],[186,194]],1.6,pave,.35);place(166,169,7,pave);
 const w={wall:'white_banded_stone',ground:'small_riftstone_bricks'},P=[{...w,roof:'dusk',trim:'rift'},{...w,roof:'rift',trim:'dusk'},{wall:'rift_planks',roof:'rift_slate_brick',trim:'dusk',ground:'small_riftstone_bricks'},{...w,roof:'rift_slate_brick',trim:'dusk'},{wall:'mist_planks',roof:'dusk',trim:'rift'}];
 const H=(i,o)=>M({...P[i],...o},'artisans');
 H(0,{x:142,z:149,L:11,W:7,ridge:'z',floors:2,jetty:'b',door:{side:'b1',at:5},chimney:1});
 H(3,{x:144,z:175,L:11,W:9,ridge:'x',floors:2,jetty:'b',door:{side:'b0',at:7},chimney:-2,dormer:5});
 H(1,{x:163,z:178,L:9,W:7,ridge:'z',floors:3,jetty:'b',door:{side:'a0',at:3},chimney:2,steep:1});
 H(2,{x:173,z:177,L:9,W:7,ridge:'x',floors:2,jetty:'b',door:{side:'b0',at:3},chimney:1});
 H(4,{x:189,z:174,L:11,W:9,ridge:'x',floors:2,jetty:'b',door:{side:'b0',at:4},chimney:-2,dormer:6});
 H(1,{x:200,z:155,L:11,W:7,ridge:'z',floors:2,jetty:'b',door:{side:'b0',at:5},chimney:1});
 H(0,{x:168,z:151,L:9,W:7,ridge:'x',floors:2,jetty:'b',door:{side:'b1',at:5},chimney:1});
 // halle du marche, ouverte
 {const x0=177,z0=160,L=12,W=7,y=k.gy(180,164);for(let a=0;a<=L;a++)for(let b=0;b<=W;b++){const x=x0+a,z=z0+b-1;for(let v=k.gy(x,z)+1;v<y+12;v++)k.air(x,v,z);for(let v=k.gy(x,z);v<=y;v++)k.put(x,v,z,'small_riftstone_bricks');k.put(x,y,z,(a+b)%2?'polished_rift_slate':'polished_riftstone')}
  for(const a of[0,4,8,12])for(const b of[0,W]){const x=x0+a,z=z0+b-1;k.put(x,y+1,z,'riftstone_bricks');for(let v=2;v<6;v++)k.lg(x,y+v,z,'dusk_log');for(const s of[-1,1])if(a+s>=0&&a+s<=12)k.st(x+s,y+5,z,'dusk_stairs',s>0?'west':'east','top')}
  for(let a=0;a<=L;a++)for(const b of[0,W])k.lg(x0+a,y+6,z0+b-1,'dusk_log','x');for(const a of[0,4,8,12]){for(let b=1;b<W;b++)k.lg(x0+a,y+6,z0+b-1,'dusk_log','z');}
  for(let r=0;r<=4;r++)for(let a=-1;a<=L+1;a++){const e=a<0||a>L?'rift':'rift_slate_brick';if(r<4+1){const za=z0-2+r,zb=z0+W-r;if(za<=zb){k.st(x0+a,y+6+r+(r?0:0),za,e+'_stairs','south');k.st(x0+a,y+6+r,zb,e+'_stairs','north')}if(r==4)for(const z of[za+1,zb-1])if(z>za&&z<zb)k.put(x0+a,y+10,z,e=='rift'?'rift_planks':'rift_slate_bricks')}}
  for(const a of[0,L])for(let r=1;r<4;r++)for(let z=z0-2+r+1;z<z0+W-r;z++)k.put(x0+a,y+6+r,z,'rift_planks');
  k.lan(x0+4,y+5,z0+2,true);k.lan(x0+8,y+5,z0+3,true);k.lg(x0+4,y+6,z0+2,'dusk_log','z');for(const[a,b,n]of[[2,1,'barrel'],[3,1,'barrel'],[6,1,'crafting_table'],[7,1,'smithing_table'],[10,5,'barrel'],[9,5,'barrel'],[5,5,'fletching_table']])k.put(x0+a,y+1,z0+b-1,'minecraft:'+n,n=='barrel'?{facing:'up',open:false}:{})}
 // forge ouverte : foyer, grande cheminee
 {const x0=147,z0=163,y=k.gy(151,167);for(let a=0;a<=9;a++)for(let b=0;b<=7;b++){const x=x0+a,z=z0+b;for(let v=k.gy(x,z)+1;v<y+14;v++)k.air(x,v,z);for(let v=Math.min(k.gy(x,z),y);v<=y;v++)k.put(x,v,z,'small_riftstone_bricks');const mur=a==0||b==0;if(mur)for(let v=1;v<5;v++)k.put(x,y+v,z,a==0&&b==0||a%4==0&&b==0||b==7?'riftstone_bricks':v==3&&(a+b)%4==2?'rift_glass_pane':pave,{})}
  for(const[a,b]of[[9,0],[9,7],[5,7]]){for(let v=1;v<5;v++)k.lg(x0+a,y+v,z0+b,'dusk_log')}
  for(let a=-1;a<=10;a++)for(let b=-1;b<=8;b++){const v=y+5+Math.round(Math.min(b+1,8-b)*.5);const n=(b<4);const h=Math.min(b+1,8-b);h%2==0?k.sl(x0+a,y+5+h/2,z0+b,'rift_slate_brick_slab'):k.sl(x0+a,y+5+(h-1)/2,z0+b,'rift_slate_brick_slab','top');if(h%2==0&&h)k.sl(x0+a,y+4+h/2,z0+b,'rift_slate_brick_slab','top')}
  for(let a=0;a<=9;a++)for(const b of[0,7])k.lg(x0+a,y+5,z0+b,'dusk_log','x');for(let b=1;b<7;b++)for(const a of[0,9]){k.lg(x0+a,y+5,z0+b,'dusk_log','z')}
  for(let a=1;a<=4;a++)for(let b=1;b<=3;b++)for(let v=1;v<14-(a==1||a==4||b==3?(a==1||a==4?6:5):0);v++){k.put(x0+a,y+v,z0+b,v>9?'riftstone_bricks':['small_riftstone_bricks','cobbled_riftstone','riftstone_bricks'])}
  for(const a of[2,3]){k.put(x0+a,y+1,z0+3,'minecraft:campfire',{lit:'true',facing:'south'});k.air(x0+a,y+2,z0+3);k.air(x0+a,y+3,z0+3);k.put(x0+a,y+14,z0+2,'riftstone_brick_wall',{});k.put(x0+a,y+13,z0+1,'riftstone_bricks')}
  k.put(x0+6,y+1,z0+4,'minecraft:anvil',{facing:'east'});k.put(x0+1,y+1,z0+5,'minecraft:grindstone',{face:'floor',facing:'east'});k.put(x0+7,y+1,z0+1,'minecraft:blast_furnace',{facing:'south',lit:'false'});k.put(x0+8,y+1,z0+1,'minecraft:smithing_table');k.put(x0+3,y+1,z0+6,'minecraft:water_cauldron',{level:3});k.lan(x0+7,y+4,z0+4,true);k.lg(x0+7,y+5,z0+4,'dusk_log','x')}
 buches(141,164,'z',5);buches(160,196,'x',5);tas(176,157);tas(187,170,4);tas(156,183,4);tas(196,169,4);k.tree(171,173,'mist',7,3,{hang:.1});
 for(const[x,z,f]of[[156,155,'east'],[173,168,'north'],[161,175,'east'],[187,164,'south'],[193,147,'east'],[183,188,'west'],[157,188,'east']])k.lamp(x,z,f);
 S.artisans=[166,k.gy(166,169)+1,169]}
// ========================= GUET (nord) =========================
{coupe((x,z)=>x>92&&x<178&&z>24&&z<78);doux(134,54,38,20,.8);
 k.path([[134,80],[134,66],[133,57],[147,44],[152,30],[150,20]],2.2,pave,.25);k.path([[133,57],[112,58],[96,56],[78,52]],1.7,pave,.35);k.path([[134,58],[160,60],[174,68],[190,72]],1.7,pave,.35);place(134,59,7,['cobbled_rift_slate','small_riftstone_bricks','polished_rift_slate','cobbled_riftstone']);
 // tour ronde
 const TX=126,TZ=44,y=k.gy(TX,TZ),HT=33,st=['rift_slate_bricks','rift_slate_bricks','cobbled_rift_slate','polished_rift_slate'];
 for(let v=-4;v<=HT;v++){const r=v<3?7.3:v<6?6.6:5.7;for(let a=-9;a<=9;a++)for(let b=-9;b<=9;b++){const q=Math.hypot(a,b);if(q>r)continue;const X=TX+a,Z=TZ+b;if(v<=0){k.put(X,y+v,Z,st);k.top[Z*g.w+X]=y;continue}const mur=q>r-1.5||v<6&&q>4.3;if(!mur){(v%8==0)?k.put(X,y+v,Z,'dusk_planks'):k.air(X,y+v,Z);continue}
   const w=(a==0||b==0)&&v>6&&v%8>2&&v%8<6;const band=v%8==0;k.put(X,y+v,Z,w?'rift_glass_pane':band?'polished_rift_slate':v<6?['cobbled_rift_slate','small_riftstone_bricks','cobbled_rift_slate']:st,{})}}
 // porte de la tour
 for(let b=3;b<=8;b++)for(let a=-1;a<=1;a++)for(let v=1;v<=3+(a?0:1);v++)k.air(TX+a,y+v,TZ+b);for(let v=1;v<5;v++)for(const a of[-2,2])k.lg(TX+a,y+v,TZ+7,'dusk_log');for(let a=-2;a<=2;a++)k.lg(TX+a,y+5,TZ+7,'dusk_log','x');k.lan(TX,y+4,TZ+7,true);
 // escalier en vis
 for(let v=1;v<=HT;v++){const t=v*.42;for(const r of[2.6,3.4]){const X=TX+Math.round(Math.cos(t)*r),Z=TZ+Math.round(Math.sin(t)*r);for(let q=1;q<4;q++)if(/planks/.test(k.is(X,y+v+q,Z)||''))k.air(X,y+v+q,Z);k.sl(X,y+v,Z,'dusk_slab',v%2?'bottom':'top')}k.lg(TX,y+v,TZ,'dusk_log')}
 // hourd et beffroi
 const yb=y+HT+1;for(let a=-9;a<=9;a++)for(let b=-9;b<=9;b++){const q=Math.hypot(a,b),X=TX+a,Z=TZ+b;if(q<=8.4&&!(q<4&&q>1.2))k.put(X,yb,Z,q>7.3?'dusk_log':'dusk_planks',q>7.3?{axis:Math.abs(a)>Math.abs(b)?'z':'x'}:undefined);if(q>5.7&&q<=7.3)k.put(X,yb-1,Z,q>6.5&&(a+b)%2?null:'dusk_wood',{axis:Math.abs(a)>Math.abs(b)?'x':'z'});
  if(q>7.3&&q<=8.4){k.put(X,yb+1,Z,(Math.round(Math.atan2(b,a)*8)%2)?'dusk_planks':'mist_planks');if(Math.round(Math.atan2(b,a)*4/Math.PI*2)%2==0&&Math.abs(q-7.9)<.4){for(let v=2;v<5;v++)k.lg(X,yb+v,Z,'dusk_log')}else if(Math.round(Math.atan2(b,a)*8)%2)k.put(X,yb+2,Z,'dusk_fence',{})}
  // toit conique
  }
 for(let v=0;v<=13;v++){const r=9.4*(1-v/13.5)**.85;for(let a=-10;a<=10;a++)for(let b=-10;b<=10;b++){const q=Math.hypot(a,b);if(q<=r&&q>r-1.9||v>11&&q<=r)k.put(TX+a,yb+5+v,TZ+b,v%5==4?'brass_hull_plating':['rift_slate_bricks','polished_rift_slate'])}}for(let v=0;v<4;v++)k.put(TX,yb+19+v,TZ,v<2?'brass_crystal_pillar':'dusk_fence',{axis:'y'});
 // cloche
 for(let a=-5;a<=5;a++)k.lg(TX+a,yb+7,TZ,'dusk_log','x');for(let a=-7;a<=7;a++)for(const b of[0])if(!k.is(TX+a,yb+7,TZ+b)&&Math.hypot(a,b)<7)k.lg(TX+a,yb+7,TZ+b,'dusk_log','x');for(let v=3;v<7;v++)for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){const q=Math.hypot(a,b),r=v==6?1:v==5?1.5:v==4?1.5:2.3;if(q<=r&&!(v<5&&q<r-1))k.put(TX+a,yb+v,TZ+b,'brass_hull_plating')}
 for(const[a,b]of[[6,0],[-6,0],[0,6],[0,-6]]){k.put(TX+a,yb+6,TZ+b,'minecraft:chain',{axis:'y'});k.lan(TX+a,yb+5,TZ+b,true);k.put(TX+a,yb+7,TZ+b,'dusk_log',{axis:a?'x':'z'})}
 // rempart en arc, breche, deux tourelles
 const arc=t=>[134+Math.cos(t)*37,60-Math.sin(t)*31];const vu=new Set();for(let t=.32;t<2.83;t+=.004){const[ax,az]=arc(t);const s=(t-.32)/2.51;if(Math.abs(t-1.12)<.075)continue;const br=k.vn(t*7,3)*.7+k.vn(t*26,9)*.3;for(let e=-1.5;e<=1.5;e+=.5){const X=Math.round(ax+Math.cos(t)*e),Z=Math.round(az-Math.sin(t)*e),q=X+','+Z;if(vu.has(q)||k.gy(X,Z)<0)continue;vu.add(q);const y0=k.gy(X,Z),h=Math.round(br>.66?1+k.r()*2:br>.6?4:7);for(let v=-1;v<=h;v++)k.put(X,y0+v,Z,v==h&&h==7&&Math.abs(e)<1?'dusk_planks':v<2?['cobbled_rift_slate','mossy_riftstone','small_riftstone_bricks']:st);if(h==7&&e>=1&&Math.floor(t*37/2)%2)k.put(X,y0+8,Z,'rift_slate_bricks');if(h==7&&e>=1)k.soft(X,y0+8,Z,'rift_slate_brick_slab',{type:'bottom'})}}
 for(const t of[.32,1.0,1.24,2.83]){const[ax,az]=arc(t).map(Math.round),y0=k.gy(ax,az),r=t<.5||t>2?3:2,h=t<.5||t>2?11:9;for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){const X=ax+a,Z=az+b,c=Math.max(Math.abs(a),Math.abs(b))==r;for(let v=Math.min(-1,k.gy(X,Z)-y0);v<=h;v++)if(c||v<=0||v==h)k.put(X,y0+v,Z,c&&Math.abs(a)==r&&Math.abs(b)==r?'polished_rift_slate':v==h&&!c?'dusk_planks':v==5&&(!a||!b)?'rift_glass_pane':st,{});else k.air(X,y0+v,Z);if(c&&(a+b)%2==0){k.put(X,y0+h+1,Z,'rift_slate_brick_wall',{})}}for(let q=r+1;q>=0;q--)for(let a=-q;a<=q;a++)for(let b=-q;b<=q;b++)if(Math.max(Math.abs(a),Math.abs(b))==q)k.st(ax+a,y0+h+3+(r+1-q),az+b,'dusk_stairs',b==-q?'south':b==q?'north':a==-q?'east':'west');for(const a of[-r,r])for(const b of[-r,r]){k.put(ax+a,y0+h+1,az+b,'dusk_log',{axis:'y'});k.put(ax+a,y0+h+2,az+b,'dusk_log',{axis:'y'})}k.lan(ax,y0+h+1,az)}
 {const[ax,az]=arc(1.12).map(Math.round),y0=k.gy(ax,az);S.porteN=[ax,y0,az]}
 const P=[{wall:'rift_slate_bricks',roof:'dusk',trim:'mist',base:'cobbled_rift_slate'},{wall:'white_banded_stone',ground:'cobbled_rift_slate',roof:'rift_slate_brick',trim:'dusk',base:'cobbled_rift_slate'},{wall:'mist_planks',ground:'cobbled_rift_slate',roof:'rift_slate_brick',trim:'dusk',base:'cobbled_rift_slate'}],H=(i,o)=>M({...P[i],...o},'guet');
 H(1,{x:106,z:45,L:11,W:7,ridge:'x',floors:2,jetty:'b',door:{side:'b1',at:5},chimney:1});
 H(2,{x:104,z:61,L:9,W:7,ridge:'x',floors:1,door:{side:'b0',at:4},chimney:-2,steep:1});
 H(0,{x:148,z:49,L:13,W:7,ridge:'x',floors:2,door:{side:'b1',at:5},chimney:-2});
 H(1,{x:146,z:64,L:11,W:7,ridge:'x',floors:2,jetty:'b',door:{side:'b0',at:4},chimney:1});
 H(2,{x:115,z:64,L:9,W:7,ridge:'z',floors:2,jetty:'b',door:{side:'b1',at:4},chimney:1});
 // rateliers, cibles, feu
 for(const[x,z]of[[141,48],[143,48]]){const y=k.gy(x,z);k.put(x,y+1,z,'dusk_fence',{});k.put(x,y+2,z,'minecraft:target');}
 {const y=k.gy(140,55);k.put(140,y+1,55,'ember_brazier',{lit:'true'})}tas(120,58,4);tas(163,57,5);buches(158,45,'x',5);k.tree(164,46,'dusk',8,3);
 for(const[x,z,f]of[[130,70,'east'],[138,64,'west'],[126,57,'south'],[145,58,'south'],[112,56,'south'],[160,58,'south'],[143,40,'east']])k.lamp(x,z,f);
 S.guet=[134,k.gy(134,59)+1,59]}
// ========================= PORT (est) =========================
{coupe((x,z)=>x>209&&x<262&&z>62&&z<168);
 k.path([[213,114],[224,118],[232,122],[236,134],[230,150]],2.2,pave,.25);k.path([[232,122],[238,112],[240,98],[238,84],[230,74]],2,pave,.3);k.path([[213,116],[212,130],[205,140],[197,150]],1.6,pave,.35);place(231,121,6,pave);
 coque(225,91,27,14,8);{const y=k.gy(225,91);for(let a=-1;a<=1;a++)for(let v=2;v<=5;v++)for(let q=101;q<108;q++)k.air(225+a,y+v,q);
  // grande porte sur le cote est
  for(let q=-2;q<=2;q++)for(let e=3;e<9;e++)for(let v=2;v<6;v++)k.air(225+e,y+v,92+q);for(const q of[-3,3])for(let v=1;v<7;v++)k.lg(232,y+v,92+q,'dusk_log');for(let q=-3;q<=3;q++)k.lg(232,y+6,92+q,'dusk_log','z');for(let q=-2;q<=2;q++){for(let e=230;e<233;e++)k.put(e,y+1,92+q,'dusk_planks');k.st(233,y+1,92+q,'small_riftstone_brick_stairs','west')}k.lan(233,y+5,89,true);k.lg(233,y+6,89,'dusk_log','x');k.lan(233,y+5,95,true);k.lg(233,y+6,95,'dusk_log','x');for(const[a,b]of[[-4,-6],[-4,-5],[-3,-6],[3,-7],[-4,6],[3,6],[-4,0]])k.put(225+a,y+2,91+b,'minecraft:barrel',{facing:'up',open:false})}
 // plate-forme le long du vide
 const DY=45,bord=z=>{let x=262;while(x>200&&k.gy(x,z)<0)x--;return x};const quai=(z)=>[Math.min(bord(z)-3,244),bord(z)+7-(Math.abs(z-112)>24?2:0)];
 for(let z=80;z<=146;z++){const[a,b]=quai(z);for(let x=a;x<=b;x++){if(Math.abs(z-114)<=2)continue;const t=k.gy(x,z);if(t>=DY){for(let v=DY+1;v<DY+5;v++)if(/grass|dirt|stone/.test(k.is(x,v,z)||''))k.air(x,v,z)}const e=x==b||x==a||z==80||z==146;k.put(x,DY,z,e?'dusk_log':k.vn(x/2,z/5)>.62?'mist_planks':k.vn(x/3+5,z/3)>.75?'rift_planks':'dusk_planks',e?{axis:z==80||z==146?'x':'z'}:undefined);if((z-80)%6==0&&(x==b||x==b-5||x==a)){if(t>=0)for(let v=t+1;v<DY;v++)k.lg(x,v,z,'dusk_log');else for(let v=1;v<=(x==b?5:7);v++)k.lg(x,DY-v,z,'dusk_log')}else if((z-80)%6==0&&x<b&&t<DY-1)k.lg(x,DY-1,z,'dusk_log','x');
   if(x==b&&!(z>94&&z<101))(z-80)%6==0?k.lg(x,DY+1,z,'dusk_log'):k.put(x,DY+1,z,'dusk_fence',{})}
  // raccord au sol : marches
  const t=k.gy(a-1,z);if(t>0&&t<DY){for(let q=0,y=DY-1;y>k.gy(a-1-q,z)&&q<5;q++,y--){for(let v=k.gy(a-1-q,z)+1;v<y;v++)k.put(a-1-q,v,z,'rift_dirt');k.put(a-1-q,y,z,k.ch(.4)?'rift_grass_block':pave);k.top[z*g.w+a-1-q]=y}}}
 for(let z=80;z<=146;z+=6){const b=quai(z)[1];if((z-80)%12==0&&Math.abs(z-114)>3&&!(z>94&&z<101)){k.lg(b,DY+2,z,'dusk_log');k.lg(b,DY+3,z,'dusk_log');k.lg(b-1,DY+4,z,'dusk_log','x');k.lg(b,DY+4,z,'dusk_log','x');k.lan(b-1,DY+3,z,true)}}
 // grue
 {const x=quai(136)[1]-3,z=136;for(let v=1;v<13;v++)for(const[a,b]of[[0,0],[2,0],[0,2],[2,2]])if(v<9||!a)k.lg(x+a,DY+v,z+b,'dusk_log');for(let v of[4,8])for(let a=0;a<3;a++)for(let b=0;b<3;b++)if(a!=1||b!=1)k.lg(x+a,DY+v,z+b,'dusk_wood',a==1?'x':'z');for(let a=-3;a<=10;a++){k.lg(x+a,DY+9+Math.max(0,Math.round(a*.45)),z+1,'dusk_log','x');k.put(x+a,DY+8+Math.max(0,Math.round(a*.45)),z+1,a%2?'brass_hull_plating':'dusk_planks')}for(let v=11;v>4;v--)k.put(x+10,DY+v,z+1,'minecraft:chain',{axis:'y'});for(let a=9;a<=11;a++)for(let b=0;b<=2;b++)k.put(x+a,DY+4,z+b,'rift_planks');for(let v=0;v<3;v++)for(let b=0;b<3;b++)for(let a=-4;a<-1;a++)if(v<2)k.put(x+a,DY+8-v,z+b,'riftstone_bricks')}
 // petit dirigeable amarre, enchaine au quai
 {const cx=quai(98)[1]+7,cz=98,cy=DY-1;for(let a=-9;a<=9;a++){const s=a/9.5,w=3.4*Math.sqrt(1-Math.abs(s)**2.6);for(let b=-4;b<=4;b++)for(let v=0;v<5;v++){const u=Math.abs(b)/(w*(.5+.5*Math.sqrt(v/4))+.01);if(u>1||v<s*s*2)continue;const e=u>1-1/w||v==Math.ceil(s*s*2);if(e&&!(v==4&&u<1-1.2/w))k.put(cx+b,cy+v-2,cz+a,v==4?'brass_hull_plating':(a+20)%4==0?'dusk_log':k.vn(a/3,v)>.6?'mist_planks':'dusk_planks',(a+20)%4==0&&v<4?{axis:'y'}:undefined);else if(v==3)k.put(cx+b,cy+v-2,cz+a,'rift_planks')}}
  const by=cy+16;for(let a=-13;a<=13;a++){const s=a/13.5,r=5.6*Math.sqrt(1-Math.abs(s)**2.4);for(let b=-6;b<=6;b++)for(let v=-6;v<=6;v++){const q=Math.hypot(b,v);if(q<=r&&q>r-1.25||Math.abs(a)>=12&&q<=r){k.put(cx+b,by+v,cz+a,(a+26)%6==1?'brass_hull_plating':Math.abs(v)<1.5&&k.vn(a/3,b)>.3?'worn_airship_canvas':'airship_canvas')}}}
  for(const a of[-6,0,6])for(const b of[-2,2]){for(let v=3;v<12;v++)if(!k.is(cx+b,cy+v,cz+a))k.put(cx+b,cy+v,cz+a,'minecraft:chain',{axis:'y'})}
  for(let v=-5;v<=5;v++)for(let a=11;a<=16;a++)if(Math.abs(v)<a-9)k.put(cx,by+v,cz-a,'rift_planks'),Math.abs(v)<5&&k.put(cx+v,by,cz-a,'mist_planks');
  for(let x=quai(98)[1]+1;x<=cx-3;x++)for(let b=-1;b<=1;b++)k.put(x,DY,cz+b,'dusk_planks');for(let x=quai(98)[1]+1;x<=cx-3;x++)for(const b of[-6,6])k.put(x,DY+1,cz+b,'minecraft:chain',{axis:'x'});k.lan(cx,cy+2,cz-5);k.lan(cx,cy+2,cz+5)}
 const P=[{wall:'mist_planks',roof:'brass_hull_plating',trim:'dusk'},{wall:'rift_planks',roof:'brass_hull_plating',trim:'dusk'},{wall:'white_banded_stone',roof:'mist',trim:'dusk',ground:'small_riftstone_bricks'},{wall:'bone_planks',roof:'dusk',trim:'rift'}],H=(i,o)=>M({...P[i],...o},'port');
 H(2,{x:217,z:124,L:9,W:9,ridge:'z',floors:3,jetty:'b',door:{side:'b1',at:3},chimney:1});
 H(0,{x:216,z:140,L:11,W:7,ridge:'x',floors:2,jetty:'b',door:{side:'b0',at:7},chimney:1});
 H(3,{x:224,z:152,L:9,W:7,ridge:'x',floors:1,door:{side:'b0',at:5},chimney:1,steep:1});
 H(1,{x:236,z:138,L:9,W:7,ridge:'z',floors:2,door:{side:'b0',at:2},chimney:1});
 // maisons sur le quai, au-dessus du vide
 {const hut=(i,o)=>{const t=Object.create(k);t.gy=()=>DY;const h=t.house({...P[i],shutter:'dusk',y:DY,low:1,floors:1,noplinth:1,base:'dusk_planks',porch:false,...o});k.s=t.s;h.q='port';maisons.push(h)};const e=z=>quai(z)[1];
  hut(1,{x:e(122)-6,z:119,L:7,W:7,ridge:'x',floors:2,door:{side:'a0',at:3}});hut(3,{x:e(86)-7,z:82,L:9,W:7,ridge:'z',door:{side:'b0',at:4}});hut(0,{x:e(106)-6,z:103,L:7,W:7,ridge:'x',door:{side:'a0',at:3}})}
 tas(238,116,6);tas(236,104,5);tas(241,130,5);tas(223,108,4);tas(230,136,4);k.tree(219,72,'mist',9,4,{hang:.1});k.tree(212,150,'rift',7,3);
 for(const[x,z,f]of[[226,113,'south'],[226,122,'east'],[237,108,'west'],[236,82,'west'],[214,122,'south'],[232,130,'west'],[232,147,'west']])k.lamp(x,z,f);
 S.port=[231,k.gy(231,121)+1,121]}
// ========================= AUBERGE (sud-ouest) =========================
{coupe((x,z)=>x>14&&x<72&&z>116&&z<178);doux(42,146,24,26,.8);
 k.path([[34,106],[36,118],[41,130],[43,142]],2.1,pave,.25);k.path([[43,142],[45,130],[42,118],[44,108]],1.7,pave,.35);k.path([[43,142],[44,156],[42,170]],1.6,pave,.35);place(44,142,7,pave);
 const P=[{wall:'white_banded_stone',ground:'small_riftstone_bricks',roof:'mist',trim:'dusk'},{wall:'bone_planks',roof:'mist',trim:'dusk'},{wall:'mist_planks',roof:'rift',trim:'dusk'}],H=(i,o)=>M({...P[i],...o},'auberge');
 H(0,{x:20,z:137,L:15,W:11,ridge:'z',floors:3,jetty:'b',door:{side:'b1',at:5},chimney:2,dormer:[4,10]});
 H(0,{x:21,z:152,L:13,W:9,ridge:'x',floors:2,jetty:'b',door:{side:'a1',at:4},chimney:-3,dormer:7});
 H(2,{x:51,z:145,L:13,W:9,ridge:'z',floors:1,H:5,door:{side:'b0',at:4},steep:1});
 H(1,{x:24,z:123,L:9,W:7,ridge:'x',floors:2,jetty:'b',door:{side:'b1',at:6},chimney:1});
 H(2,{x:47,z:163,L:9,W:7,ridge:'x',floors:2,jetty:'b',door:{side:'b0',at:3},chimney:1});
 // la grande marmite, au bord de la place
 {const x=47,z=139,y=k.gy(x,z);for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){const q=Math.hypot(a,b);if(q<2.7)k.put(x+a,y,z+b,'polished_rift_slate');if(q<1.5)k.put(x+a,y+1,z+b,'minecraft:campfire',{lit:'true',facing:'north'})}
  for(let v=2;v<5;v++)for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){const q=Math.hypot(a,b),r=v==2?1.6:2.4;if(q<=r)k.put(x+a,y+v,z+b,v>2&&q<1.6?(v==4?'rift_water':'polished_rift_slate'):'polished_rift_slate',v==4&&q<1.6?{level:0}:undefined)}
  for(const[a,b]of[[-3,-3],[3,-3],[-3,3],[3,3]]){for(let v=1;v<9;v++)k.lg(x+a,y+v,z+b,'dusk_log')}for(let a=-4;a<=4;a++)for(let b=-4;b<=4;b++){const m=Math.max(Math.abs(a),Math.abs(b));if(m==4)k.st(x+a,y+9,z+b,'brass_hull_plating_stairs',b==-4?'south':b==4?'north':a==-4?'east':'west');if(m==3)k.st(x+a,y+10,z+b,'brass_hull_plating_stairs',b==-3?'south':b==3?'north':a==-3?'east':'west'),Math.abs(a)==3&&Math.abs(b)==3||k.lg(x+a,y+8,z+b,'dusk_log',Math.abs(b)==3?'x':'z');if(m==2)k.sl(x+a,y+11,z+b,'brass_hull_plating_slab')}
  for(const[a,b]of[[-3,0],[3,0],[0,3],[0,-3]])k.lan(x+a,y+7,z+b,true)}
 // tables sous la treille
 for(let b=0;b<3;b++){const z=134+b*5,x=35,y=k.gy(x,z);for(const[a,c]of[[0,0],[1,0]])k.put(x+a,y+1,z+c,'dusk_fence',{}),k.put(x+a,y+2,z+c,'dusk_slab',{type:'bottom'});for(const c of[-1,1])k.st(x,y+1,z+c,'mist_stairs',c<0?'north':'south'),k.st(x+1,y+1,z+c,'mist_stairs',c<0?'north':'south');if(b!=1)k.put(x,y+3,z,'minecraft:candle',{candles:3,lit:'true'})}
 // potager
 for(let x=20;x<=35;x++)for(let z=164;z<=174;z++){const e=x==20||x==35||z==164||z==174,y=k.gy(x,z);if(ship(x,z)||y<0)continue;for(let v=y+1;v<y+3;v++)k.air(x,v,z);if(e){if(!(z>167&&z<170&&x==35))k.put(x,y+1,z,'dusk_fence',{})}else if((x-20)%5==3){k.put(x,y,z,'rift_water',{level:0})}else if(z==169)k.put(x,y,z,'cobbled_riftstone');else{k.put(x,y,z,'rift_farmland',{moisture:7});k.put(x,y+1,z,z<169?'lantern_berries':'shard_wheat',{age:3})}}
 // puits
 {const x=39,z=153,y=k.gy(x,z);for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++){k.put(x+a,y+1,z+b,a||b?'small_riftstone_bricks':'rift_water',a||b?undefined:{level:0});k.put(x+a,y,z+b,'small_riftstone_bricks');k.sl(x+a,y+5,z+b,'rift_slab')}for(const[a,b]of[[-1,-1],[1,1],[-1,1],[1,-1]])for(let v=2;v<5;v++)k.put(x+a,y+v,z+b,'dusk_fence',{});k.put(x,y+4,z,'minecraft:chain',{axis:'y'});k.put(x,y+5,z,'rift_planks')}
 buches(50,160,'x',5);tas(49,152,4);tas(37,131,4);tas(44,164,3);k.tree(60,160,'mist',8,4,{hang:.15});k.tree(15,160,'rift',7,3);k.tree(38,122,'rift',6,3);
 for(const[x,z,f]of[[39,117,'west'],[45,130,'west'],[38,146,'east'],[47,152,'west'],[57,140,'west'],[31,120,'east'],[37,168,'east'],[40,163,'east'],[32,108,'south']])k.lamp(x,z,f);
 S.auberge=[41,k.gy(41,142)+1,142]}
const V=require('./ville.js')({g,k,R,ship,coupe,doux,M,maisons,box,place,pave,tas,buches,S,D});V.rues();const plus=V.maisons();
// ---- jardinets clos derriere les maisons
const jardin=(x0,z0,x1,z1,ouv)=>{for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const y=k.gy(x,z);if(y<0||ship(x,z)||k.is(x,y+1,z)&&!/grass$|flower/.test(k.is(x,y+1,z))||!/grass_block|dirt/.test(k.is(x,y,z)||''))continue;k.air(x,y+1,z);k.air(x,y+2,z);const e=x==x0||x==x1||z==z0||z==z1;if(e){if(!(ouv&&Math.abs(x-ouv[0])+Math.abs(z-ouv[1])<2)&&k.ch(.92))k.put(x,y+1,z,'mist_fence',{})}else{const u=k.r();if((x+z)%3&&u<.75)k.put(x,y+1,z,k.pick(['golden_reef_flower','blue_reef_flower','golden_lantern_flower','rift_short_grass']));else if(u>.93)k.put(x,y+1,z,'rift_berry_bush',{age:3})}}};
jardin(143,186,154,191,[149,191]);jardin(173,186,181,191,[177,191]);jardin(190,185,199,190,[194,190]);jardin(209,156,213,165,[213,160]);jardin(149,67,157,71,[153,71]);jardin(163,64,167,71,[165,71]);jardin(98,61,102,67,[98,64]);jardin(210,137,214,145,[210,141]);jardin(12,138,18,150,[12,144]);jardin(57,162,63,169,[63,166]);
// ---- patine, verdure
for(const h of maisons){const b=box(h);for(let x=b[0];x<=b[3];x++)for(let y=b[1];y<=b[4];y++)for(let z=b[2];z<=b[5];z++){const n=k.is(x,y,z)||'';if(/small_riftstone_bricks$/.test(n)&&k.ch(.2))k.put(x,y,z,k.pick(['mossy_riftstone','cobbled_riftstone']));else if(/white_banded_stone$/.test(n)&&k.vn(x/2+y,z/2+y)>.86)k.put(x,y,z,'bone_planks')}R.green(b,.3)}
R.green([90,30,24,176,56,60],.35);
const lv=V.ruine();V.ailes();V.lampes();console.log('ajoutees',JSON.stringify(plus),'niveaux',lv);
k.grass((x,z)=>{for(const q of[[20,96,26,34],[78,60,22,34],[202,56,26,24],[104,176,38,24],[84,196,26,16],[156,200,50,18],[24,156,22,40],[134,50,44,28],[172,170,38,28],[232,114,26,54],[42,146,30,32]])if(((x-q[0])/q[2])**2+((z-q[1])/q[3])**2<1)return!ship(x,z);return false},.35);
for(const h of maisons){const b=box(h);for(let x=b[0];x<=b[3];x++)for(let y=b[1];y<=b[4];y++)for(let z=b[2];z<=b[5];z++)if(/rift_lamp$/.test(k.is(x,y,z)||'')&&!k.is(x,y+1,z)){if(h.lv>2||k.ch(h.lv==1?.35:.7)){k.air(x,y,z);continue}const[a,c]=h.ridge=='x'?[0,1]:[1,0];k.lan(x,y,z,true);for(const s of[-1,1])for(let q=s<0?1:0;q<7;q++){const X=x+a*q*s,Z=z+c*q*s;if(k.is(X,y+1,Z))break;k.lg(X,y+1,Z,'dusk_wood',a?'x':'z')}}}
// retire tout morceau neuf detache du sol (contact par face ou arete)
protege=(x,y,z)=>nef(x,z);let enl=settle(k),det=0;for(let p=0;p<4;p++){const{w,h,d}=g,N=w*h*d,V=new Uint8Array(N);let q=[];for(let y=0;y<h;y++)for(let z=0;z<d;z++)for(let x=0;x<w;x++)if(y<3||!x||!z||x==w-1||z==d-1){const i=(y*d+z)*w+x;if(g.c[i]){V[i]=1;q.push(i)}}while(q.length){const n=[];for(const i of q){const x=i%w,z=((i/w)|0)%d,y=(i/(w*d))|0;for(let a=-1;a<2;a++)for(let b=-1;b<2;b++)for(let e=-1;e<2;e++){if(Math.abs(a)+Math.abs(b)+Math.abs(e)>2)continue;const X=x+a,Y=y+b,Z=z+e;if(X<0||Y<0||Z<0||X>=w||Y>=h||Z>=d)continue;const j=(Y*d+Z)*w+X;if(g.c[j]&&!V[j]){V[j]=1;n.push(j)}}}q=n}let m=0;for(let i=0;i<N;i++)if(g.c[i]&&!V[i]&&g.c[i]!=avant[i]){const x=i%w,z=((i/w)|0)%d;if(ship(x,z))continue;k.air(x,(i/(w*d))|0,z);m++}det+=m;enl+=settle(k);if(!m)break}console.log('detaches',det);k.finish();
// une eau neuve qui coulerait par le cote ou par dessous est rebouchee
{const fuit=n=>!n||/_grass$|flower|carpet$|roots|wheat$|berries$|candle|cobweb|mushroom$|ivy$|rail$|cluster/.test(n);let n=0;for(let y=1;y<g.h-1;y++)for(let z=1;z<g.d-1;z++)for(let x=1;x<g.w-1;x++)if(g.c[g.i(x,y,z)]!=avant[g.i(x,y,z)]&&/rift_water$/.test(g.name(x,y,z)||'')&&[[1,0,0],[-1,0,0],[0,0,1],[0,0,-1],[0,-1,0]].some(([a,b,c])=>fuit(g.name(x+a,y+b,z+c)))){k.put(x,y,z,k.pick(['mossy_riftstone','cobbled_riftstone']));if(/_grass$|flower/.test(g.name(x,y+1,z)||''))k.air(x,y+1,z);n++}console.log('eaux rebouchees',n)}
const B=require('./bucherons.js')({g,top:k.top,ship,coupe,doux});const Q=require('./repaires.js')({g,top:k.top,ship});const EK=new(require('./kit.js').Kit)(g,31);EK.top=k.top;require('./entrepot.js')(EK,0);S.entrepot=[15,47,197];require('./flottants.js')(g,avant,ship,settle,B.k);B.k.finish();Q.k.finish();EK.finish();S.bois=[37,B.k.gy(37,25)+1,25];console.log('bucherons : souches',B.souches);
g.set=S0;const carte=require('./carte.js')(g,S,nef,avant);if(carte.manque.length)throw Error('quartiers : '+carte.manque.join(' ; '));return{k,S,maisons,refus,enl,carte}};
