// Hidden temple of the crash island (27 December 2026, asked by the team; redone the same evening after the team's first try): mountain with the
// face, forecourt level with the terrain, path to the village, interior. Called by tools/make_island.js.
// brut: access to the blocks (monde.js); data: data of the chests.
'use strict';
const S=16;                                                                    // the giant and its mountain are raised by sixteen blocks
// rocks of the cirque that are too thin: a column less than five blocks wide goes down to the height of what surrounds
// it
function amincir({at,air,put,CX,FZ,GY},sacre0){const X0=CX-60,X1=CX+60,Z0=208,Z1=252,W=X1-X0+1,L=Z1-Z0+1,mol=/log|leaves|wood|grass$|flower|mushroom|fern|carpet|ivy|roots|water/,H=new Int16Array(W*L);
 for(let z=Z0;z<=Z1;z++)for(let x=X0;x<=X1;x++){let y=GY;for(let v=GY;v<GY+3;v++)if(at(x,v,z)&&!mol.test(at(x,v,z)))y=v;while(y<GY+46&&at(x,y,z)&&!mol.test(at(x,y,z)))y++;H[(z-Z0)*W+x-X0]=y-1;
  // in front of the face, nothing above a void: pieces of terraces left hanging
  if(z>=FZ+22&&Math.abs(x-CX)<42)for(let v=y+1;v<GY+46;v++){const n=at(x,v,z);if(n&&!/water|log|leaves/.test(n)&&!sacre0.has((x*512+v-S)*512+z))air(x,v,z)}}
 const f=(A,g)=>A.map((v,k)=>{const x=k%W,z=k/W|0;let m=v;for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++){const p=x+a,q=z+b;if(p>=0&&q>=0&&p<W&&q<L)m=g(m,A[q*W+p])}return m}),O=f(f(H,Math.min),Math.max);
 for(let k=0;k<H.length;k++){const x=X0+k%W,z=Z0+(k/W|0),t=Math.max(GY-1,O[k]);if(H[k]-t<2||H[k]>=GY+45||Math.abs(Math.abs(x-CX)-56)<5&&z<FZ+22)continue;let sacre=0;for(let y=t+1;y<=H[k];y++)if(sacre0.has((x*512+y-S)*512+z))sacre=1;if(sacre)continue;const dessus=at(x,H[k],z);for(let y=t+1;y<=H[k]+2;y++)if(y<=H[k]||mol.test(at(x,y,z)||''))air(x,y,z);if(t<GY)put(x,GY,z,'rift_water',{level:0});else if(/grass_block/.test(dessus)&&/stone|dirt|slate/.test(at(x,t,z)||''))put(x,t,z,dessus)}}
// foliage without a trunk, cut trunks and small bits of terrain in the air: nothing must float after the cuts (outside the village)
function menage({at,air,props,SX,SY,SZ}){const X1=640,Z1=420,Y0=70,H=SY-Y0,W=X1,id=(x,y,z)=>((y-Y0)*Z1+z)*W+x,K=new Uint8Array(W*Z1*H),dedans=(x,z)=>x<560||z<300,mol=/grass$|flower|mushroom$|fern|carpet|ivy|roots|berry|bulb|cluster|lichen|sprouts|rift_cloud/;
 for(let y=Y0;y<SY;y++)for(let z=0;z<Z1;z++)for(let x=0;x<X1;x++){const n=at(x,y,z);K[id(x,y,z)]=!n?0:/_leaves$/.test(n)?2:/_log$/.test(n)?3:mol.test(n)?4:/water/.test(n)?5:/^therift:(rift_grass_block|rift_dirt|riftstone|mossy_riftstone|cobbled_riftstone|abyss_stone|\w+_ore)$|dirt|podzol/.test(n)?6:1}
 const N=[[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]],bon=(x,y,z)=>x>=0&&z>=0&&x<X1&&z<Z1&&y>=Y0&&y<SY,dist=new Uint8Array(K.length).fill(99);let q=[],n=0;
 for(let y=Y0+1;y<SY;y++)for(let z=0;z<Z1;z++)for(let x=0;x<X1;x++){const i=id(x,y,z),b=K[id(x,y-1,z)];if(K[i]==3&&(b==1||b==6)){dist[i]=0;q.push([x,y,z])}}
 for(let k=0;k<q.length;k++){const[x,y,z]=q[k],d=dist[id(x,y,z)];for(const[a,b,c]of N){const X=x+a,Y=y+b,Z=z+c;if(!bon(X,Y,Z))continue;const j=id(X,Y,Z),e=K[j]==3?0:K[j]==2?d+1:99;if(e<8&&e<dist[j]){dist[j]=e;q.push([X,Y,Z])}}}
 const ote=(x,y,z)=>{air(x,y,z);K[id(x,y,z)]=0;n++;for(const[a,b,c]of N){const X=x+a,Y=y+b,Z=z+c;if(bon(X,Y,Z)&&K[id(X,Y,Z)]==4&&(b==1||/ivy|roots/.test(at(X,Y,Z))))ote(X,Y,Z)}};
 for(let y=Y0;y<SY;y++)for(let z=0;z<Z1;z++)for(let x=0;x<X1;x++){const i=id(x,y,z);if((K[i]==2||K[i]==3)&&dist[i]>7&&(dedans(x,z)||K[i]==2&&x<600))ote(x,y,z)}
 { // stumps: standing trunks that no longer have a leaf
  const v=new Uint8Array(K.length);for(let y=Y0;y<SY;y++)for(let z=0;z<Z1;z++)for(let x=0;x<X1;x++){if(K[id(x,y,z)]!=3||v[id(x,y,z)]||!dedans(x,z))continue;const c=[[x,y,z]];v[id(x,y,z)]=1;let f=0;for(let k=0;k<c.length;k++)for(const[a,b,e]of N){const X=c[k][0]+a,Y=c[k][1]+b,Z=c[k][2]+e;if(!bon(X,Y,Z))continue;const j=id(X,Y,Z);if(K[j]==2)f=1;else if(K[j]==3&&!v[j]){v[j]=1;c.push([X,Y,Z])}}if(!f)for(const p of c)ote(...p)}}
 const vu=new Int32Array(K.length);let no=0;for(let y=Y0;y<SY;y++)for(let z=0;z<Z1;z++)for(let x=0;x<X1;x++){if(K[id(x,y,z)]!=6||vu[id(x,y,z)]||!dedans(x,z))continue;const c=[[x,y,z]];vu[id(x,y,z)]=++no;let libre=1;for(let k=0;k<c.length&&libre;k++)for(const[a,b,e]of N){const X=c[k][0]+a,Y=c[k][1]+b,Z=c[k][2]+e;if(!bon(X,Y,Z)){libre=0;break}const j=id(X,Y,Z);if(K[j]==1||K[j]==5||c.length>40||K[j]==6&&vu[j]&&vu[j]!=no){libre=0;break}if(K[j]==6&&!vu[j]){vu[j]=no;c.push([X,Y,Z])}}if(libre)for(const p of c)ote(...p)}
 return n}
module.exports=function temple(brut,data){const m=require('./monde.js')(brut),{put,at,air,box,vn,r,TOP,LOW,ROC,CX,SX,SY,SZ}=m;
 const sm=t=>t<=0?0:t>=1?1:t*t*(3-2*t);
 // the hill covering the wings, blended into the relief over thirty-five blocks
 for(let z=52;z<232;z++)for(let x=70;x<326;x++){const dx=Math.max(108-x,0,x-284),dz=Math.max(82-z,0,z-184),u=Math.hypot(dx,dz)+(vn(x/13,z/13,1)-.5)*16+(vn(x/5,z/5,2)-.5)*5,t=TOP[z*SX+x],k=1-sm(u/(t<0?26:36));if(k<=0)continue;
  const but=131+(vn(x/17,z/17,7)-.3)*13+(vn(x/6,z/6,6)-.5)*3,d=Math.hypot((x-CX)/100,(z-140)/86),b=Math.round(44+d**4*62+vn(x/7,z/7,8)*15);
  const h=Math.round(t<0?b+4+(but-b-4)*k**.6:t+(but-t)*k);if(t<0&&(k<.12||h<b+4))continue;
  if(h>t){for(let y=t<0?b:t+1;y<=h+22;y++)if(y>h?/log|leaves|wood|grass|flower|mushroom|fern|ivy/.test(at(x,y,z)||''):1)y>h?air(x,y,z):put(x,y,z,y==h?'rift_grass_block':y>h-3?'rift_dirt':ROC);if(t>=0)for(let y=t-3;y<=t;y++)put(x,y,z,ROC);TOP[z*SX+x]=h}
  const lo=t<0?b:LOW[z*SX+x];if(k>.3)for(let y=b;y<lo;y++)if(!at(x,y,z))put(x,y,z,ROC);LOW[z*SX+x]=k>.3?Math.min(lo,b):lo}
 // the giant and the mountain are drawn in a lowered frame: not one line changes
 const TB=TOP.map(v=>v<0?-1:v-S),LB=LOW.map(v=>v<0?-1:v-S),b2={...m,SY:SY-S,GY:m.GY-S,TOP:TB,LOW:LB,yeux:[],put:(x,y,z,q,p,n)=>put(x,y+S,z,q,p,n),at:(x,y,z)=>at(x,y+S,z),air:(x,y,z)=>air(x,y+S,z),box:(a,b,c,d,e,f,q,p)=>box(a,b,c+S,d+S,e,f,q,p)};
 const ext=require('./exterieur.js')(b2);m.bras=(x,y,z)=>ext.bras(x,y-S,z);m.yeux=b2.yeux.map(([x,y,z])=>[x,y+S,z]);
 require('./parvis.js')(m);amincir(m,ext.sacres);
 require('./rive.js')(m,ext.sacres);
 const v=require('./voie.js')(m);
 const plan=require('./interieur.js')(m,data);
 // ---- two chests for whoever already has the grapple and the glider: an islet to the west, a cave behind the east
 // cascade
 {const i=require('./ilot.js')(m,data);plan.coffres.push(i.coffre);plan.ilot=i.feu}
 {const X=CX+56,Z=m.FZ+16,Y=m.GY;for(let z=Z-9;z<Z;z++)for(let x=X-2;x<=X+2;x++)for(let y=Y;y<=Y+4;y++){if(y==Y)put(x,y,z,'cobbled_rift_slate');else if(!(Math.abs(x-X)==2&&y==Y+4)&&(z<Z-1||Math.abs(x-X)<2))air(x,y,z)}put(X-2,Y+1,Z-6,'medium_rift_crystal_cluster',{facing:'up',waterlogged:false});put(X,Y+1,Z-8,'minecraft:chest',{facing:'south',type:'single',waterlogged:false},data.chest('temple_secret'));plan.coffres.push([X,Y+1,Z-8]);plan.grotte=[X,Y+1,Z-8]}
 plan.route=v.route().filter((_,i)=>i%6==0);
 console.log('menage :',menage(m),'blocs en l\'air retires');
 // ---- the facade: the Temple of the Hearth replaces the giant's face (31 December 2026, the team's choice); no more eyes to
 // open
 require('./facade.js')(m,plan.D);m.yeux=[];
 // the sun of embers lights first, where the face used to open its eyes
 for(let y=153;y<=169;y++)for(let x=CX-8;x<=CX+8;x++)if(Math.hypot(x-CX,y-161)<8&&/ember_channel$/.test(at(x,y,206)||''))m.yeux.push([x,y,206]);
 // ---- everything that lights outside, in the order of the fire: summit, face, then the path
 {const vus=new Set();for(const l of[...plan.feux,plan.foyer,plan.fut,plan.sommet,plan.vasques,plan.relais,[plan.source],[plan.ilot]])for(const p of l)vus.add(p.join());const dehors=[];
  for(let y=60;y<SY;y++)for(let z=150;z<400;z++)for(let x=90;x<640;x++){const n=at(x,y,z);if(!n||!/ember_(channel|brazier)$/.test(n))continue;if(!(m.props(x,y,z)||{}).lit)put(x,y,z,n,{lit:false});if(!vus.has(x+','+y+','+z)&&!plan.D.has((y*SZ+z)*SX+x)&&(z>198||x>285))dehors.push([x,y,z])}
  // the path comes back north of the facade (x > 285): its braziers are included too (forgotten until 28 December 2026, they stayed unlit)
  const rang=([x,y,z])=>{if(z<232&&x<285)return Math.max(0,212-y)*.2;let b=1e9,i=0;v.pts.forEach(([a,,c],k)=>{const d=Math.hypot(a-x,c-z);if(d<b){b=d;i=k}});return 24+i};
  // the brazier of the secret islet answers the summit right after the face: it is noticed from the mountain
  plan.voie=[...dehors.map(p=>[...p,Math.round(rang(p))]),[...plan.ilot,20]].sort((a,b)=>a[3]-b[3])}
 require('./retouches.js')(m);                                                     // last: what the team redid by hand in the workshop
 plan.yeux=m.yeux;plan.chemin=v.pts.filter((_,i)=>i%10==0);
 console.log('temple :',plan.salles.length,'salles,',plan.coffres.length,'coffres,',v.br.length,'braseros sur le chemin,',plan.D.size,'cases');
 return{plan,m}};
