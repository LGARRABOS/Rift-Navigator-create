// Temple cache de l'ile de crash (27 decembre 2026, demande de Luc) : montagne au visage, gorge, voie des braseros, interieur, ilot secret.
// Appele par tools/make_island.js. brut : acces aux blocs (monde.js) ; data : donnees des coffres.
'use strict';
module.exports=function temple(brut,data){const m=require('./monde.js')(brut),{put,at,air,box,vn,r,TOP,LOW,ROC,CX,GY,SX,SY}=m;
 // massif elargi : il cache les ailes, au nord et a l'ouest du sommet
 for(let z=60;z<222;z++)for(let x=108;x<286;x++){const d=Math.hypot((x-CX)/78,(z-142)/72)+(vn(x/11,z/11,1)-.5)*.16+(vn(x/4,z/4,2)-.5)*.05;if(d>=1)continue;const t=TOP[z*SX+x],h=Math.round(138-d**6*22+(vn(x/9,z/9,7)-.5)*9-Math.max(0,z-186)*1.1),b=Math.round(26+d**4*72+vn(x/7,z/7,8)*16);
  if(h>t){for(let y=Math.max(t,b);y<=h;y++)put(x,y,z,y==h?'rift_grass_block':y>h-3?'rift_dirt':ROC);TOP[z*SX+x]=h}const lo=t<0?h-2:LOW[z*SX+x];for(let y=b;y<Math.min(lo,h-2);y++)if(!at(x,y,z))put(x,y,z,ROC);LOW[z*SX+x]=t<0?b:Math.min(lo,b)}
 const ext=require('./exterieur.js')(m),plan=require('./interieur.js')(m,data);
 const v=require('./voie.js')(m,ext);
 // marche du seuil, dans la bouche
 for(let x=CX-4;x<=CX+4;x++)put(x,GY+9,200,'polished_rift_slate_stairs',{facing:'north',half:'bottom',shape:'straight',waterlogged:false});
 // ---- deux coffres pour qui a le grappin et le planeur
 {const X=100,Y=102,Z=122;for(let x=X-9;x<=X+9;x++)for(let z=Z-9;z<=Z+9;z++){const q=Math.hypot(x-X,z-Z)/(7.5+vn(x/3,z/3,71)*2);if(q>=1)continue;const h=Math.round((1-q**2)*11+vn(x/2,z/2,72)*3);for(let y=Y-h;y<=Y;y++)put(x,y,z,y==Y?'rift_grass_block':y>Y-3?'rift_dirt':ROC)}
  for(const[x,z,h]of[[X-4,Z-3,5],[X-4,Z+3,3],[X+3,Z-4,2]]){put(x,Y+1,z,'polished_rift_slate');for(let q=2;q<=h;q++)put(x,Y+q,z,'riftstone_pillar',{axis:'y'})}put(X-3,Y+1,Z,'minecraft:chest',{facing:'east',type:'single',waterlogged:false},data.chest('temple_secret'));put(X-5,Y+1,Z,'ember_brazier',{lit:false});plan.coffres.push([X-3,Y+1,Z]);plan.ilot=[X-5,Y+1,Z]}
 {const[x0,z0]=ext.gorge[84],[x1,z1]=ext.gorge[86],l=Math.hypot(x1-x0,z1-z0),nx=(z1-z0)/l,nz=-(x1-x0)/l,Y=GY+19;let d=5;while(d<26&&!at(Math.round(x0+nx*d),Y+1,Math.round(z0+nz*d)))d++;for(let k=d-1;k<d+6;k++)for(let a=-2;a<=2;a++)for(let y=Y;y<Y+4;y++){const x=Math.round(x0+nx*k-nz*a),z=Math.round(z0+nz*k+nx*a);if(y==Y){for(const[i,j]of[[0,0],[1,0],[0,1]])put(x+i,y,z+j,'cobbled_rift_slate')}else for(const[i,j]of[[0,0],[1,0],[0,1]])air(x+i,y,z+j)}
  const x=Math.round(x0+nx*(d+4)),z=Math.round(z0+nz*(d+4));put(x,Y+1,z,'minecraft:chest',{facing:Math.abs(nx)>Math.abs(nz)?(nx>0?'west':'east'):(nz>0?'north':'south'),type:'single',waterlogged:false},data.chest('temple_secret'));plan.coffres.push([x,Y+1,z]);plan.grotte=[x,Y+1,z]}
 // ---- tout ce qui s'allume dehors, dans l'ordre du feu : sommet, visage, gorge, voie
 const eteint=(x,y,z)=>{const n=at(x,y,z);if(/ember_(channel|brazier)$/.test(n||'')&&!(m.props(x,y,z)||{}).lit)put(x,y,z,n,{lit:false})};
 const X0=90,X1=640,Z0=60,Z1=400,vus=new Set(),k3=p=>p.join();for(const l of[...plan.feux,plan.foyer,plan.fut,plan.sommet,plan.vasques])for(const p of l)vus.add(k3(p));
 const dehors=[];for(let y=20;y<SY;y++)for(let z=Z0;z<Z1;z++)for(let x=X0;x<X1;x++){const n=at(x,y,z);if(!n||!/ember_(channel|brazier)$/.test(n))continue;eteint(x,y,z);if(!vus.has(x+','+y+','+z)&&!plan.D.has((y*768+z)*832+x)&&(z>198||x<120)&&!(x==100&&z==122))dehors.push([x,y,z])}
 const rang=([x,y,z])=>{if(z<232&&x<240)return 0+(170-y)*.2;let b=1e9,i=0;ext.gorge.forEach(([a,c],k)=>{const d=Math.hypot(a-x,c-z);if(d<b){b=d;i=k}});if(b<16)return 40+i;b=1e9;v.pts.forEach(([a,,c],k)=>{const d=Math.hypot(a-x,c-z);if(d<b){b=d;i=k}});return 40+ext.gorge.length+i};
 plan.voie=dehors.map(p=>[...p,Math.round(rang(p))]).sort((a,b)=>a[3]-b[3]);plan.chemin=[...ext.gorge.filter((_,i)=>i%8==0).map(([x,z])=>[Math.round(x),GY,Math.round(z)]),...v.pts.filter((_,i)=>i%10==0)];plan.yeux=m.yeux;
 console.log('temple :',plan.salles.length,'salles,',plan.coffres.length,'coffres,',plan.voie.length,'feux dehors,',v.br.length,'braseros sur la voie,',plan.D.size,'cases');
 return{plan,m}};
