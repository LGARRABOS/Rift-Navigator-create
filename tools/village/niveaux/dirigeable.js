// Le dirigeable se repare par paliers (demande de Luc, 30 decembre 2026) : 1 habitable, 2 repare, 3 remis a neuf. La nacelle devient la maison de
// ville : cale (refuge, pierre d'eveil, reserve), escalier, salle du conseil a l'arriere (capitaine, une place par quartier), cabines a la proue.
// Rien de ce qui sert a la progression ne bouge : forge et condensateur (queue, x >= 183), coffres, malle, pierre d'eveil.
'use strict';
const D4=[[0,-1],[1,0],[0,1],[-1,0]];
/** g : grille a modifier (palier precedent ou ruine), nf : la meme ville sans degats, ru : la ruine, k : outils poses sur g. */
module.exports=(n,g,nf,ru,k)=>{const A=76,EX=128,Ry=54,Rz=34,CZ=114,cen=x=>47+(x-148)*.07,rib=s=>Math.sqrt(Math.max(0,1-Math.abs(s)**(s<0?2.9:2.6)));
 const q=(x,y,z)=>{const s=(x-EX)/A;if(Math.abs(s)>=1)return 9;const r=rib(s);return Math.hypot((y-cen(x))/(Ry*r),(z-CZ)/(Rz*r))};
 const fixe=(x,y,z)=>ru.nbt.has(ru.i(x,y,z))||x>=160&&x<=166&&z>=109&&z<=112&&y>=46&&y<=53||x>=164&&x<=165&&z>=102&&z<=109&&y>=47&&y<=49;
 const P=(x,y,z,b,p)=>{if(!fixe(x,y,z))k.put(x,y,z,b,p)},ST=(x,y,z,b,f,h='bottom')=>P(x,y,z,b,{facing:f,half:h,shape:'straight',waterlogged:false}),SL=(x,y,z,b,t='bottom')=>P(x,y,z,b,{type:t,waterlogged:false}),LG=(x,y,z,b='dusk_log',a='y')=>P(x,y,z,b,{axis:a}),LA=(x,y,z,h=true)=>P(x,y,z,'rift_lantern',{hanging:h,waterlogged:false}),AI=(x,y,z)=>{if(!fixe(x,y,z))g.set(x,y,z,null)};
 const F=(x0,y0,z0,x1,y1,z1,b,p)=>{for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)b?P(x,y,z,b,p):AI(x,y,z)};
 // ---------------------------------------------------------------- la ville sous l'enveloppe, etage par etage
 const haut=[52,73,140][n-1],bas=n==1;
 for(let z=70;z<160;z++)for(let x=50;x<183;x++)for(let y=30;y<130;y++){const e=q(x,y,z);if(e>.965||y>haut)continue;if(fixe(x,y,z))continue;const a=ru.name(x,y,z),b=nf.name(x,y,z);
  if(bas){ // palier 1 : la rue seulement, debarrassee et eclairee
   const t=k.gy(x,z);if(Math.abs(z-CZ)>9||y>t+7)continue;if(/cobweb|moss_carpet|_slab$|_stairs$|glow_mushroom/.test(a||'')&&!b&&y>t)AI(x,y,z);if(y==t&&b&&/planks|brick|cobbled|polished/.test(b)&&!/house/.test(b)&&/grass|dirt|mossy/.test(a||''))P(x,y,z,b,nf.props(x,y,z));if(/lantern$|dusk_fence|brick_wall/.test(b||'')&&!a&&y<=t+6)P(x,y,z,b,nf.props(x,y,z));continue}
  if(/chest$/.test(b||'')){if(!ru.nbt.has(ru.i(x,y,z)))P(x,y,z,'minecraft:barrel',{facing:'up',open:false});continue}
  if(ru.nbt.has(ru.i(x,y-1,z))){AI(x,y,z);continue}
  g.set(x,y,z,b,nf.props(x,y,z))}
 // ---------------------------------------------------------------- l'enveloppe
 {const NS=18;for(let x=EX-A;x<=EX+A;x++){const s=(x-EX)/A,R=rib(s),c=cen(x),bay=(x-EX+A)%8,i=Math.floor((x-EX+A)/8),seen=new Set();
  for(let t=-Math.PI/2;t<=Math.PI*1.5;t+=.006){const y=Math.round(c+Math.sin(t)*Ry*R),z=Math.round(CZ+Math.cos(t)*Rz*R),key=y+','+z;if(seen.has(key))continue;seen.add(key);const gy=k.gy(x,z);if(gy>=0&&y<=gy)continue;
   const a=ru.name(x,y,z),jj=((t+Math.PI*2)%(Math.PI*2))/Math.PI*NS,j=Math.floor(jj),onS=Math.abs(jj-Math.round(jj))<.13;
   if(a&&!/canvas|rift_glass$|plating$|dusk_(log|wood|planks)$|ivy|moss|roots|polished_rift_slate$/.test(a))continue;
   if(!a&&(y<gy+11||x>180&&y<66||x<62&&Math.abs(z-CZ)<11&&y<60))continue; // portes, passages, facade de l'atelier
   if(x>180&&y<64)continue;
   if(n==1){if(!a&&s>-.86&&bay&&!onS&&t>0&&t<Math.PI&&k.vn(x/9,(y+z)/9)>.45)P(x,y,z,k.ns(x>>2,y>>2)>.6?'airship_canvas':'worn_airship_canvas');continue}
   if(s<-.86){P(x,y,z,bay==0||onS?'brass_hull_plating':'polished_rift_slate');continue}
   if(bay==0){P(x,y,z,'brass_hull_plating');continue}if(t<0||t>Math.PI){if(!a||/ivy|moss/.test(a))P(x,y,z,onS?'dusk_wood':'dusk_planks',onS?{axis:'x'}:undefined);continue}
   if(onS){LG(x,y,z,'dusk_log','x');continue}
   const verre=(i>=2&&i<=5&&j>=5&&j<=NS-6)||j==3||j==NS-4||(i>6&&i<16&&Math.abs(j-NS/2+.5)<1);
   if(verre&&bay>1&&bay<7){P(x,y,z,bay==4?'brass_hull_plating':'rift_glass');continue}
   const raye=j==5||j==NS-6;const u=k.vn(x/2.4+j*5,(y+z)/2.4),v=((i*73+j*151+i*j*37)%23)/23;
   if(n==2){P(x,y,z,v<.13?'dusk_planks':v<.2?'rift_planks':u>.8?'worn_airship_canvas':v>.72?'worn_airship_canvas':'airship_canvas')}
   else P(x,y,z,raye?'minecraft:purple_wool':j==1||j==NS-2?'minecraft:purple_wool':'airship_canvas')}}}
 // ---------------------------------------------------------------- la nacelle : coque entiere
 for(let x=138;x<=186;x++)for(let z=96;z<=116;z++)for(let y=36;y<=53;y++){if(fixe(x,y,z))continue;const b=nf.name(x,y,z),a=ru.name(x,y,z);if(/ivy|moss|roots|cobweb/.test(a||''))AI(x,y,z);if(z<99&&!b)continue;if(b&&/plating$|_planks$|dusk_log$|rift_glass$/.test(b)&&x<184&&(z>98&&z<114))g.set(x,y,z,b,nf.props(x,y,z))}
 const M=n==1?0:n-1,mur=n==1?'rift_planks':'mist_planks';
 // pont : plan et propre
 for(let x=139;x<=183;x++)for(let z=99;z<=115;z++)for(let y=52;y<=57;y++){const a=g.name(x,y,z);if(!a||x==163&&z==107)continue;if(y>53&&/moss|ivy|fence|slab|lantern|cobweb|stairs/.test(a)&&!(x>158&&x<162&&y>55))AI(x,y,z)}
 // ---- cale arriere : reserve de la ville et grand escalier
 const dedans=(x,z)=>{for(let y=47;y<52;y++)if(!nf.name(x,y,z)||!nf.name(x-1,y,z)||!nf.name(x+1,y,z)||!nf.name(x,y,z-1)||!nf.name(x,y,z+1))return false;return true};
 for(let x=141;x<=152;x++)for(let z=100;z<=112;z++)if(dedans(x,z)){for(let y=47;y<=52;y++)AI(x,y,z);P(x,46,z,(x+z)%5?'rift_planks':'dusk_planks');P(x,53,z,'dusk_planks')}
 F(152,47,105,153,50,107,null);for(let z=105;z<=107;z++)P(152,46,z,'dusk_planks'),P(153,46,z,'dusk_planks');for(const z of[104,108])for(let y=47;y<=50;y++)LG(153,y,z);F(153,51,104,153,51,108,'dusk_log',{axis:'z'});AI(154,47,107);AI(154,48,107);
 for(let i=0;i<8;i++){const x=151-i,y=47+i;for(let z=106;z<=108;z++){for(let v=y+1;v<y+5;v++)AI(x,v,z);ST(x,y,z,n==3?'brass_hull_plating_stairs':'dusk_stairs','west');if(n==3&&z==107)ST(x,y,z,'dusk_stairs','west');if(y>47)ST(x,y-1,z,'dusk_stairs','east','top')}}
 for(const z of[104,105])for(let y=47;y<=49;y++)AI(151,y,z); // du refuge a la reserve, a cote de l'escalier
 // murs de la cale
 for(let x=141;x<=152;x++)for(const s of[-1,1]){let z=107;while(z>99&&z<114&&dedans(x,z))z+=s;if(x==146||x==150)P(x,49,z,'rift_glass')}
 // caisses de la reserve : de plus en plus pleine
 const pile=[[150,102,'rift_log'],[149,102,'rift_log'],[148,102,'mist_log'],[151,103,'b'],[147,102,'b'],[146,102,'b'],[151,111,'c'],[150,111,'c'],[149,111,'w'],[148,111,'b'],[147,111,'b'],[143,104,'b'],[143,105,'c'],[143,109,'b'],[143,110,'b']];
 pile.forEach(([x,z,b],i)=>{if(i%3>=n||!dedans(x,z))return;for(let v=0;v<Math.min(3,1+((i+n)%n));v++)b=='b'?P(x,47+v,z,'minecraft:barrel',{facing:v%2?'south':'up',open:false}):b=='c'?P(x,47+v,z,'airship_canvas'):b=='w'?P(x,47+v,z,'cobbled_riftstone'):LG(x,47+v,z,b,'x')});
 LA(149,52,103);LA(149,52,110);LA(145,52,104);if(n>1)LA(145,52,110);
 // ---- refuge : memes meubles, murs repris
 for(let x=154;x<=166;x++)for(let z=99;z<=112;z++)for(let y=47;y<=52;y++){const a=g.name(x,y,z);if(!a||!/_planks$/.test(a))continue;if(n==1){if(/mist/.test(a))P(x,y,z,'dusk_planks');if(y==49&&x%4==2)P(x,y,z,'rift_lamp',{lit:true});continue}if(y==49&&x%4==2){P(x,y,z,'rift_lamp',{lit:true});continue}P(x,y,z,y==47?'dusk_planks':y>50?'dusk_planks':x%4==0&&n==3&&y==49?'engraved_brass':x%4==0&&n==3?'brass_hull_plating':'mist_planks')}
 for(let x=154;x<=165;x++)for(let z=102;z<=110;z++){if(!g.name(x,46,z)||g.name(x,47,z))continue;const e=n==3&&x>=155&&x<=163&&z>=106&&z<=107;if(n>1)P(x,46,z,(z==105||z==108)?'dusk_planks':'rift_planks');if(e)P(x,47,z,'minecraft:purple_carpet')}
 LA(156,52,106);LA(162,52,106);if(n>1){LA(159,52,104);LA(156,52,109)}
 // ---- cabines de la proue
 const plein=(x,z)=>nf.name(x,47,z)||nf.name(x,48,z);for(let x=167;x<=177;x++)for(const s of[-1,1])for(let z=107;Math.abs(z-107)<6&&!plein(x,z);z+=s)if(!g.name(x,46,z)||n>1)P(x,46,z,'rift_planks');
 for(let y=47;y<=48;y++)AI(166,y,105);if(n>1)LA(166,49,105); // on y passe depuis le refuge
 if(n>1){const lit=(x,z,f)=>{const d=f=='north'?-1:1;P(x,47,z,'minecraft:purple_bed',{facing:f,part:'foot',occupied:false});P(x,47,z+d,'minecraft:purple_bed',{facing:f,part:'head',occupied:false});for(const a of[0,d])P(x,49,z+a,'dusk_slab',{type:'bottom',waterlogged:false})};for(const x of[168,170,172])lit(x,104,'north');lit(172,109,'south');LA(171,51,107);LA(175,50,107);P(169,47,110,'minecraft:barrel',{facing:'up',open:false});LA(169,48,110,false)}
 // ================================================================ la salle du conseil, sur le pont arriere
 const X0=138,X1=157,Z0=100,Z1=114,Y=53,H=6,m=107;
 for(let x=X0-3;x<=X1+1;x++)for(let z=Z0-1;z<=Z1+1;z++)for(let y=Y+1;y<=Y+17;y++)if(!(y>Y+8&&(z<Z0+1||z>Z1-1)))if(!/chain/.test(g.name(x,y,z)||'')||y<Y+15)AI(x,y,z);
 for(let x=X0;x<=X1;x++)for(let z=Z0;z<=Z1;z++){const e=x==X0||x==X1||z==Z0||z==Z1;const trou=x>=145&&x<=150&&z>=106&&z<=108;if(trou)continue;if(x<=144&&z>=106&&z<=108&&x>=144)continue;
  P(x,Y,z,e?'dusk_log':n==3?((z==105||z==109)&&x<X1-1?'brass_hull_plating':(x+z)%2?'dusk_planks':'rift_planks'):(x*3+z)%7?'dusk_planks':'mist_planks',e?{axis:z==Z0||z==Z1?'x':'z'}:undefined);
  if((z==Z0||z==Z1)&&x%3==0){ST(x,Y-1,z,'dusk_stairs',z==Z0?'south':'north','top')}if(x<142&&(z-Z0)%7==0)ST(x,Y-1,z,'dusk_stairs','east','top')}
 for(let z=106;z<=108;z++){ST(144,Y+1,z,'dusk_stairs','west');AI(144,Y+1,z);ST(144,Y,z,n==3?'brass_hull_plating_stairs':'dusk_stairs','west')}
 // le soutien de la poupe : console de coque sous la salle
 for(let x=X0;x<=142;x++)for(let z=Z0+2;z<=Z1-2;z++)for(let y=Y-1;y>Y-7;y--){const r=(Y-y)+Math.abs(z-m)*.35-(x-X0)*1.6;if(r>1.2||g.name(x,y,z))continue;P(x,y,z,y==Y-1?'brass_hull_plating':'dusk_planks')}
 // murs longs : une travee par quartier
 const long=n==1?['rift_planks','dusk_planks','mist_planks']:[mur];
 for(let x=X0;x<=X1;x++)for(const z of[Z0,Z1])for(let v=1;v<=H;v++){const y=Y+v,c=(x-X0)%4,po=c==0||x==X1;if(v==H){LG(x,y,z,'dusk_log','x');continue}if(po){LG(x,y,z);continue}
  if(v>=3&&v<=4&&c==2){n==1&&(x+z)%5==0?P(x,y,z,'worn_airship_canvas'):P(x,y,z,'rift_glass');continue}if(v==1&&n==3){P(x,y,z,'brass_hull_plating');continue}P(x,y,z,long[(x*7+y*3+z)%long.length])}
 // pignons et toit
 const roof=n==1?null:'brass_hull_plating';
 for(let r=0;r<=8;r++){const a=Z0-1+r,b=Z1+1-r,y=Y+H+r;for(let x=X0-1;x<=X1+1;x++){const bord=x<X0||x>X1;if(a==b){P(x,y,a,bord||n==1?'dusk_planks':'brass_hull_plating');if(n==3&&!bord)SL(x,y+1,a,'brass_hull_plating_slab');continue}if(a>b)continue;
   if(n==1&&!bord){const w=(x*5+r*3)%13;const t=w<2?'dusk_planks':w<5?'worn_airship_canvas':'airship_canvas';P(x,y,a,t);P(x,y,b,t)}else{if(n==3&&!bord&&(r==5||r==6)&&(x-X0)%4){P(x,y,a,'rift_glass');P(x,y,b,'rift_glass');continue}const s=bord?'dusk_stairs':'brass_hull_plating_stairs';ST(x,y,a,s,'south');ST(x,y,b,s,'north')}}
  for(const x of[X0,X1])for(let z=a+1;z<b;z++){if(r==0)continue;P(x,y,z,z==m?'dusk_log':x==X0?'rift_glass':long[(z+y)%long.length],z==m?{axis:'y'}:undefined)}
  // fermes de charpente
  if(r==1)for(const x of[142,146,150,154])for(let z=a+1;z<b;z++)LG(x,y-1,z,'dusk_log','z');if(r>1&&r<7)for(const x of[142,146,150,154]){P(x,y-1,m,'dusk_log',{axis:'y'})}}
 // grande verriere de poupe, ventrue, tournee vers la rue
 for(let z=Z0;z<=Z1;z++)for(let v=1;v<=H;v++){const y=Y+v,c=Math.abs(z-m),mont=c%3==0&&c||c==7;if(c==7){LG(X0,y,z);continue}AI(X0,y,z);const x=X0-(c<=5?(v<6?2:1):0)+(c==5||c==6?1:0);const b=v==1?'dusk_planks':v==H?'dusk_planks':mont?(n==1?'dusk_log':'brass_hull_plating'):n==1&&(z*3+v)%7==0?'dusk_planks':'rift_glass';P(x,y,z,b,b=='dusk_log'?{axis:'y'}:undefined);for(let u=x+1;u<=X0;u++){if(v==1){P(u,Y,z,'dusk_planks');AI(u,y,z)}if(v==H)P(u,y,z,'dusk_planks')}P(x,Y,z,n==1?'dusk_planks':'brass_hull_plating');if(v==1&&n>1)ST(x,Y-1,z,'brass_hull_plating_stairs','east','top')}
 // facade sur le pont : porte double
 for(let z=Z0+1;z<Z1;z++)for(let v=1;v<=H;v++){const y=Y+v,c=Math.abs(z-m);if(c<=1&&v<=3){AI(X1,y,z);continue}if(c==2||c==5||v==H||v==4&&c<2){LG(X1,y,z,'dusk_log',v==H||v==4&&c<2?'z':'y');continue}if((v==3||v==2)&&(c==3||c==4)){P(X1,y,z,'rift_glass');continue}P(X1,y,z,v==1&&n==3?'brass_hull_plating':long[(z+y)%long.length])}
 for(const z of[104,110]){P(X1+1,Y+4,z,'dusk_fence',{});LA(X1+1,Y+3,z)}
 // garde-corps de l'escalier
 for(let x=145;x<=151;x++)for(const z of[105,109])P(x,Y+1,z,n==3?'brass_grate':'dusk_fence',{});for(const z of[105,109])for(const x of[145,151]){if(n==3)P(x,Y+1,z,'brass_crystal_pillar',{});}for(let z=106;z<=108;z++)P(151,Y+1,z,n==3?'brass_grate':'dusk_fence',{});if(n<3)for(const z of[105,109])LA(151,Y+2,z,false);
 // table du conseil : la carte de la ville au milieu, le capitaine derriere
 for(let z=104;z<=110;z++){const b=z==104||z==110;for(const x of[141,142])b?P(x,Y+1,z,n==3?'brass_hull_plating':'dusk_planks'):SL(x,Y+1,z,'dusk_slab','top')}
 P(141,Y+1,107,n==3?'engraved_brass':'minecraft:cartography_table');P(141,Y+2,104,'rift_lantern',{hanging:false,waterlogged:false});if(n>1)P(141,Y+2,110,'rift_lantern',{hanging:false,waterlogged:false});
 // une place par quartier : pupitre, banniere a sa couleur si le quartier est ouvert, toile roulee sinon
 const C={lumber:'orange',inn:'yellow',gardens:'lime',market:'pink',port:'light_blue',craftsmen:'brown',watch:'red',observatory:'blue',chapel:'white',quarry:'gray'},ouvert=n==1?['lumber']:['lumber','inn','gardens'];
 Object.keys(C).forEach((id,i)=>{const x=X0+2+((i>>1)*4)-(0),s=i%2?1:-1,z=s<0?Z0+1:Z1-1,wz=s<0?Z0:Z1;if(x>X1-1)return;const on=ouvert.includes(id);
  if(!on&&n>1)for(const a of[-1,1]){P(x+a,Y+5,wz,'minecraft:light_gray_wool');if(n==3)P(x+a,Y+4,wz,'minecraft:light_gray_wool')}if(on)for(const a of[-1,1]){for(let v=2;v<=5;v++)P(x+a,Y+v,wz,'minecraft:'+(v==2||v==5?(n==3?'yellow':C[id]):C[id])+'_wool')}
  if(n>1||on){P(x-1,Y+1,z,'minecraft:barrel',{facing:s<0?'south':'north',open:false});SL(x,Y+1,z,'dusk_slab','top');if(on)LA(x,Y+2,z,false)}
  if(n==3&&!on)P(x+1,Y+1,z,'minecraft:barrel',{facing:'up',open:false})});
 // lumieres et etoffes : lampes prises dans les poutres et les panneaux du plafond
 const LP=(x,y,z)=>P(x,y,z,'rift_lamp',{lit:true});for(const x of n==1?[146]:[142,146,150,154])for(const z of n==1?[104,110]:[103,107,111])if(!(z==107&&x==146))LP(x,Y+H,z);
 for(const[x,z]of n==1?[[149,105]]:[[143,107],[149,104],[149,110],[143,103],[151,107]])if(dedans(x,z)&&!(z>=106&&z<=108&&x<150&&x>144))LP(x,52,z);
 for(const[x,z]of n==1?[]:[[157,104],[161,104],[157,108],[161,108],[155,106],[164,106]])LP(x,g.name(x,52,z)?52:53,z);
 if(n>1)for(const[x,z]of[[170,107],[175,107]])LP(x,g.name(x,52,z)?52:51,z);
 for(const x of n==1?[146,154]:[142,146,150,154])for(const z of n==1?[107]:[103,111]){LA(x,Y+H-1,z)}
 if(n>1){for(const x of[148])for(const z of[m]){for(let y=Y+H+2;y<Y+H+7;y++)P(x,y,z,'minecraft:chain',{axis:'y',waterlogged:false});for(const[a,b]of[[0,0],[1,0],[-1,0],[0,1],[0,-1]])P(x+a,Y+H+1,z+b,a||b?(n==3?'brass_hull_plating_slab':'dusk_fence'):'rift_crystal_block',a||b?(n==3?{type:'bottom',waterlogged:false}:{}):undefined);for(const[a,b]of[[2,0],[-2,0],[0,2],[0,-2]]){P(x+a,Y+H+1,z+b,'dusk_fence',{});LA(x+a,Y+H,z+b)}}}
 if(n==3){for(let x=152;x<=156;x++)for(let z=106;z<=108;z++)P(x,Y+1,z,'minecraft:purple_carpet');for(let z=104;z<=110;z++)P(140,Y+1,z,'minecraft:purple_carpet');}
 if(n==3)for(const x of[142,146,150,154])for(const z of[Z0+1,Z1-1]){P(x,Y+1,z,'brass_hull_plating');for(let v=2;v<5;v++)LG(x,Y+v,z,'dusk_wood');P(x,Y+5,z,'rift_lamp',{lit:true})}
 for(let x=X0+4;x<X1;x+=4)for(const z of[Z0,Z1])LP(x,Y+4,z);
 if(n>1)for(const z of[Z0+3,Z1-3])for(let v=2;v<=5;v++)P(X1-1,Y+v,z,'minecraft:'+(v==2||v==5?'yellow':'purple')+'_wool');
 // carte en relief : la montagne, le dirigeable et les quartiers
 for(let z=105;z<=109;z++)for(const x of[141,142]){const u=(x*3+z*5)%7;if(z==107){P(x,Y+2,z,'brass_hull_plating_slab',{type:'bottom',waterlogged:false})}else if(u<2)P(x,Y+2,z,'small_rift_crystal_cluster',{facing:'up',waterlogged:false});else if(u<4&&n>1)P(x,Y+2,z,'minecraft:potted_azure_bluet')}
 for(const x of[141,142])AI(x,Y+2,107);AI(142,Y+1,107); // la table de la ville : le jeu la pose, face au conseil
 // le pont devant la salle : garde-corps, fanaux, plantes
 for(let x=158;x<=182;x++)for(const s of[-1,1]){let z=m;while(z>97&&z<116&&g.name(x,53,z)||z==m&&x<182&&Math.abs(z-m)<1)z+=s;z-=s;let y=54;while(y>50&&!g.name(x,y-1,z))y--;if(Math.abs(z-m)<2||g.name(x,y,z)||x>158&&x<162&&z<m)continue;x%5==0?(P(x,y,z,n==1?'dusk_log':'brass_hull_plating',n==1?{axis:'y'}:undefined),P(x,y+1,z,'rift_lantern',{hanging:false,waterlogged:false})):P(x,y,z,'dusk_fence',{})}
 k.finish()};
