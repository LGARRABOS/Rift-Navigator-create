// L'entrepot de la ville (demande de Luc, 31 decembre 2026), au sud-ouest, au bord de la route de l'aire : grande halle a cinq cases, tour a grain, grue
// et cour de chargement. Un seul dessin pour les trois etats : 0 ruine (dans les tuiles), 1 habite, 2 rebati (niveaux de la ville).
'use strict';
const D4={north:[0,-1],south:[0,1],west:[-1,0],east:[1,0]};
const X0=3,X1=27,Z0=203,Z1=213,F=47,CX=15,CZ=208,E=F+7;            // halle : murs, sol, bas du toit
const SX=33,SZ=207,SR=4;                                          // tour a grain
const CASES=[['bois',4,6],['pierre',8,10],['vivres',12,18],['metal',20,22],['toile',24,26]]; // une case par ressource, contre le mur du fond
const COUR=[3,190,29,202];
module.exports=function entrepot(k,etat,plein=etat==2?.8:etat==1?.3:0){
 const ru=etat==0,pierre=ru?['small_riftstone_bricks','small_riftstone_bricks','cobbled_riftstone','mossy_riftstone']:etat==1?['small_riftstone_bricks','small_riftstone_bricks','small_riftstone_bricks','cobbled_riftstone']:'small_riftstone_bricks';
 const veg=n=>/grass$|flower|leaves|roots|_log$/.test(n||''),P=(x,y,z,b,p)=>k.put(x,y,z,b,p);
 // etendue des degats : le toit est creve au sud-est et au-dessus de l'entree de l'ouest
 const trou=(x,z)=>(x-22)**2*.5+(z-209)**2+k.vn(x/1.6,z/1.6)*14<27||(x-7)**2+(z-204)**2*.8+k.vn(x/1.5+9,z/1.5)*8<12;
 const mord=(x,y,z)=>ru&&y>F+3&&k.vn(x/2.2+y*.6,z/2.2+y*.4)>.7;
 // ---- terrain : la cour de plain-pied, la halle calee dans la pente
 for(let x=X0-2;x<=X1+3;x++)for(let z=COUR[1]-1;z<=Z1+2;z++){const t=k.gy(x,z);if(t<0)continue;const cour=z<Z0,y=cour?Math.min(F,Math.max(46,Math.round(46.6+(x>20?.4:0)+(z>198?.4:0)))):F;
  for(let v=Math.min(t,y)+1;v<y+34;v++)k.air(x,v,z);if(z>Z1+1&&t>F){for(let v=F;v<=t;v++)P(x,v,z,v==t?'rift_grass_block':'rift_dirt');k.top[z*k.g.w+x]=t;continue}k.level(x,z,y)}
 // soutenement derriere la halle
 for(let x=X0-1;x<=X1+1;x++){const t=k.gy(x,Z1+2);for(let v=F;v<=Math.max(F,t);v++)P(x,v,Z1+1,pierre)}
 // cour pavee
 for(let x=COUR[0];x<=COUR[2];x++)for(let z=COUR[1];z<=COUR[3];z++){const y=k.gy(x,z),e=Math.min(x-COUR[0],COUR[2]-x,z-COUR[1])+k.vn(x/3,z/3)*4;if(e<2.2)continue;const u=k.vn(x/2.6,z/2.6);
  if(ru&&u>.52||etat==1&&u>.74)continue;const voie=Math.abs(x-CX)==3||Math.abs(x-CX)<1&&z%3==0;P(x,y,z,ru?['small_riftstone_bricks','cobbled_riftstone','mossy_riftstone']:voie?'polished_rift_slate':k.vn(x/1.7+5,z/1.7)>.72?'cobbled_riftstone':'small_riftstone_bricks')}
 // ---- halle : sol, piles, murs
 const pile=x=>x==X0||x==7||x==11||x==19||x==23||x==X1;
 for(let x=X0;x<=X1;x++)for(let z=Z0;z<=Z1;z++){const b=x==X0||x==X1||z==Z0||z==Z1;for(let v=Math.min(k.gy(x,z),F-1);v<F;v++)P(x,v,z,pierre);
  P(x,F,z,b?'small_riftstone_bricks':z<208?(ru&&k.vn(x/2,z/2)>.62?['cobbled_riftstone','mossy_riftstone']:(x+z)%4==0?'polished_rift_slate':'polished_riftstone'):ru&&k.vn(x/2+3,z/2)>.66?'rift_dirt':'dusk_planks')}
 const mur=(x,y,z,d)=>{const h=y-F;return h<=2?pierre:h==3?'polished_rift_slate':k.vn(x/3+z,y/3)>.86&&ru?'mist_planks':'white_banded_stone'};
 for(let h=1;h<=7;h++){const y=F+h;for(let x=X0;x<=X1;x++)for(const z of[Z0,Z1]){const a=Math.abs(x-CX);if(mord(x,y,z))continue;
   if(pile(x)){h<3?P(x,y,z,'riftstone_bricks'):k.lg(x,y,z,'dusk_log');continue}if(h==7){k.lg(x,y,z,'dusk_wood','x');continue}
   if(z==Z0){if(a<4){if(h<6-(a==3?1:0))continue;if(a==3&&h==5){k.st(x,y,z,'dusk_stairs',x<CX?'west':'east','top');continue}}else{const m=(x-X0)%4;if(x!=5&&x!=25&&0)continue;if((x>7&&x<11||x>19&&x<23)&&h<5){if(h==4&&m!=2)k.st(x,y,z,'dusk_stairs',m==1?'west':'east','top');continue}
     if(m==2&&(h==4||h==5)){if(!ru)P(x,y,z,'rift_glass_pane',{});continue}}}
   else if((x-X0)%4==2&&h==5&&a>3){if(!ru)P(x,y,z,'rift_glass_pane',{});continue}
   P(x,y,z,mur(x,y,z))}
  for(let z=Z0+1;z<Z1;z++)for(const x of[X0,X1]){if(mord(x,y,z))continue;const b=Math.abs(z-CZ);if(b==3||b==0&&h>4){k.lg(x,y,z,'dusk_log');continue}if(h==7){k.lg(x,y,z,'dusk_wood','z');continue}if(x==X1&&z>=206&&z<=207&&h<4)continue;if(b==1&&(h==4||h==5)){if(!ru)P(x,y,z,'rift_glass_pane',{});continue}P(x,y,z,mur(x,y,z))}}
 // pignons
 for(const x of[X0,X1])for(let q=1;q<=5;q++)for(let z=Z0+q;z<=Z1-q;z++){const y=E+q;if(mord(x,y,z)||ru&&x==X1&&z>CZ)continue;const b=z-CZ;b==0||Math.abs(b)==3?k.lg(x,y,z,'dusk_log'):Math.abs(b)==1&&(q==2||q==3)?(ru||P(x,y,z,'rift_glass_pane',{})):P(x,y,z,'white_banded_stone')}
 // fermes : entraits, poincons, jambes
 for(const x of[7,11,19,23]){for(let z=Z0+1;z<Z1;z++)if(!(ru&&x>19&&z>206))k.lg(x,E,z,'dusk_log','z');for(let y=E+1;y<E+5;y++)if(!(ru&&x>19))k.lg(x,y,CZ,'dusk_log');if(!ru)for(const z of[205,210])k.lan(x,E-1,z,true)}
 // toit d'ardoise, bords de bois
 for(let x=X0-1;x<=X1+1;x++)for(let q=0;q<=6;q++){const ed=x<X0||x>X1,n=ed?'dusk':'rift_slate_brick',pl=ed?'dusk_planks':'rift_slate_bricks',y=E+q;for(const s of q==6?[0]:[-1,1]){const z=CZ+s*(6-q),t=trou(x,z);if(t&&ru)continue;
   if(t&&etat==1){P(x,y,z,k.vn(x/2,z/2)>.72?'dusk_planks':(x+z)%5==0?'worn_airship_canvas':'airship_canvas');continue}
   if(q==6){P(x,y-1,z,pl);k.sl(x,y,z,n+'_slab');continue}k.st(x,y,z,n+'_stairs',s<0?'south':'north');if(q)k.st(x,y-1,z,n+'_stairs',s<0?'north':'south','top')}}
 // ---- grande lucarne a palan au-dessus du portail
 {const a0=CX-4,a1=CX+4,zf=Z0-1,B=E;for(let q=0;q<=5;q++)for(let z=zf-1;z<=CZ-1;z++)for(const s of q==5?[0]:[-1,1]){const x=CX+s*(5-q),y=B+q+1;if(z>Z0-1+q+1&&k.is(x,y,z)&&z>Z0+q+1)continue;if(z>Z0+q+1)continue;const ed=z<zf,n=ed?'dusk':'rift_slate_brick';if(ru&&k.vn(x/1.8+20,z/1.8)>.63)continue;
    if(q==5){P(x,y-1,z,ed?'dusk_planks':'rift_slate_bricks');k.sl(x,y,z,n+'_slab')}else{k.st(x,y,z,n+'_stairs',s<0?'east':'west');if(q||ed)k.st(x,y-1,z,n+'_stairs',s<0?'west':'east','top')}}
  for(let q=0;q<=4;q++)for(let x=a0+q;x<=a1-q;x++){const y=B+1+q,b=Math.abs(x-CX);if(mord(x,y,zf))continue;if(b<2&&q<3){if(q==2&&b==1)k.st(x,y,zf,'dusk_stairs',x<CX?'west':'east','top');continue}P(x,y,zf,b==2&&q<3?'dusk_log':'white_banded_stone',b==2&&q<3?{axis:'y'}:undefined)}
  for(let x=a0;x<=a1;x++){k.lg(x,B,zf,'dusk_wood','x');if((x-CX)%2==0)k.st(x,B-1,zf,'dusk_stairs','south','top');for(let z=Z0;z<Z0+3;z++)P(x,B,z,'dusk_planks')}
  if(!ru)for(const x of[CX-2,CX+2])k.lan(x,B-1,Z0+2,true);
  // potence et charge
  for(let z=zf;z>zf-4;z--)k.lg(CX,B+4,z,'dusk_wood','z');k.st(CX,B+3,zf-1,'dusk_stairs','south','top');for(let y=B+3;y>(ru?B+1:F+5);y--)P(CX,y,zf-3,'minecraft:chain',{axis:'y'});if(!ru){for(let a=0;a<2;a++)P(CX,F+4+a,zf-3,a?'dusk_slab':'minecraft:barrel',a?{type:'bottom',waterlogged:false}:{facing:'up',open:false})}
 }
 // auvents des deux portes laterales
 for(const c of[9,21])for(let x=c-2;x<=c+2;x++){if(ru&&k.vn(x,c)>.5)continue;k.st(x,F+6,Z0-1,'rift_slate_brick_stairs','south');if(Math.abs(x-c)==2)k.st(x,F+5,Z0-1,'dusk_stairs','south','top')}
 // vantaux coulissants du portail, ranges contre le mur
 for(const s of[-1,1])for(let h=1;h<=4;h++)for(let i=0;i<3;i++){if(ru&&s>0&&(h>2||i>1))continue;const x=CX+s*(4+i);P(x,F+h,Z0-1,h==1||h==4||i!=1?'dusk_planks':'rift_planks')}
 // ---- cases : cloisons basses, enseigne de couleur, et la reserve qui monte avec le stock
 for(const x of[7,11,19,23])for(let z=208;z<Z1;z++){if(ru&&k.vn(x,z/2)>.6)continue;P(x,F+1,z,'dusk_planks');if(z>209)k.sl(x,F+2,z,'dusk_slab')}
 if(!ru)for(const[id,a,b]of CASES)for(let x=a;x<=b;x++){const h=t=>k.vn(x*1.3+a,t*1.7),N=Math.round(plein*4);for(let z=209;z<Z1;z++){const n=Math.max(0,N-(z<210?2:z<211?1:0)-(h(z)>.72?1:0));for(let y=F+1;y<=F+n;y++){
   if(id=='bois')k.lg(x,y,z,['rift_log','mist_log','dusk_log'][(y+(x>>1))%3],'z');
   else if(id=='pierre')P(x,y,z,y%2?'riftstone_bricks':x%2?'polished_riftstone':'cobbled_riftstone');
   else if(id=='vivres')(x+y*2)%5<2?P(x,y,z,'minecraft:hay_block',{axis:'y'}):P(x,y,z,'minecraft:barrel',{facing:(x+y)%3?'north':'up',open:false});
   else if(id=='metal')P(x,y,z,y%2?'brass_hull_plating':'minecraft:iron_block');
   else P(x,y,z,(x+y)%3==0?'worn_airship_canvas':'airship_canvas')}}}
 // comptoir du magasinier et balance, pres du portail
 if(!ru){for(let x=20;x<=22;x++)k.sl(x,F+1,206,'dusk_slab','top');P(20,F+2,206,'minecraft:lectern'.replace('lectern','candle'),{candles:3,lit:true,waterlogged:false});P(4,F+1,204,'minecraft:barrel',{facing:'up',open:false});P(4,F+1,205,'minecraft:barrel',{facing:'up',open:false});P(4,F+2,204,'minecraft:barrel',{facing:'north',open:false})}
 // ---- tour a grain
 {const t0=Math.min(k.gy(SX,SZ),k.gy(SX-SR,SZ),k.gy(SX,SZ-SR)),H=F+15;for(let a=-SR-1;a<=SR+1;a++)for(let b=-SR-1;b<=SR+1;b++){const q=Math.hypot(a,b),x=SX+a,z=SZ+b;if(q>SR+1.2)continue;for(let y=Math.max(F+1,k.gy(x,z)+1);y<H+16;y++)k.air(x,y,z);if(q>SR+.4)continue;const mur=q>SR-.7;
   for(let y=Math.min(t0,F)-1;y<=H;y++){if(!mur&&y>F&&y!=F+7)continue;const v=y-F;if(mur&&ru&&y>F+8+(a+b)*.8+k.vn(a/1.5+30,b/1.5)*4)continue;if(etat==1&&mur&&y>F+12)continue;if(v>0&&v<4&&a==-SR&&Math.abs(b)<1)continue;
    P(x,y,z,!mur?(y==F+7?'dusk_planks':'polished_riftstone'):v<4?pierre:v==4||v==9||v==14?'polished_rift_slate':v%5==2&&(Math.abs(a)==0||b==0)&&v>5?'rift_glass_pane':ru&&k.vn(x,y)>.7?'mossy_riftstone':'white_banded_stone',v%5==2&&(a==0||b==0)&&v>5&&mur?{}:undefined)}}
  if(etat==2){for(let r=0;r<=SR+1;r++)for(let a=-SR-2;a<=SR+2;a++)for(let b=-SR-2;b<=SR+2;b++){const q=Math.hypot(a,b),R=SR+1.3-r;if(q>R||q<=R-1.6)continue;const y=H+1+r*2;for(let h=0;h<2;h++)if(!(r==SR+1&&h))P(SX+a,y+h,SZ+b,r==0&&h==0?'dusk_planks':'rift_slate_bricks')}P(SX,H+11,SZ,'brass_hull_plating');P(SX,H+12,SZ,'dusk_fence',{});P(SX,H+13,SZ,'rift_crystal_block')}
  if(etat==1)for(let a=-SR;a<=SR;a++)for(let b=-SR;b<=SR;b++){const q=Math.hypot(a,b);if(q<=SR+.4)P(SX+a,F+13+(q<2.4?1:0),SZ+b,(a+b)%4?'airship_canvas':'worn_airship_canvas')}
  // passage couvert de la halle a la tour
  for(let x=X1+1;x<SX-SR;x++)for(let z=205;z<=208;z++){for(let v=k.gy(x,z)+1;v<F+6;v++)k.air(x,v,z);P(x,F,z,'dusk_planks');for(let v=1;v<4;v++)k.air(x,F+v,z);if(z==205||z==208){for(let v=1;v<4;v++)if(!ru||k.vn(x,z+v)<.55)P(x,F+v,z,v==2?'dusk_fence':'mist_planks',v==2?{}:undefined)}if(!ru||x==X1+1)P(x,F+4,z,'dusk_planks')}
  for(let z=206;z<=207;z++)for(let v=1;v<4;v++){k.air(X1,F+v,z);k.air(SX-SR,F+v,z)}
 }
 // ---- grue de la cour
 {const x=6,z=192,y=k.gy(x,z),h=ru?6:10;for(let a=-1;a<=2;a++)for(let b=-1;b<=2;b++)P(x+a,y,z+b,'polished_rift_slate');for(let a=0;a<2;a++)for(let b=0;b<2;b++)for(let v=1;v<=h-(ru?(a+b):0);v++)k.lg(x+a,y+v,z+b,v%4==0?'dusk_wood':'dusk_log');
  if(ru){for(let i=0;i<8;i++)k.lg(x+3+i,k.gy(x+3+i,z)+1,z+(i>4?1:0),'dusk_wood','x')}else{for(let t=-4;t<=7;t++){k.lg(x+t,y+h+1,z,'dusk_wood','x');if(t>1&&t<6)P(x+t,y+h+2,z,'dusk_fence',{})}for(let v=2;v<5;v++)k.lg(x,y+h+v,z,'dusk_log');for(let a=-4;a<-2;a++)for(let b=0;b<2;b++)P(x+a,y+h,z+b,'brass_hull_plating');for(let v=0;v<5;v++)P(x+6,y+h-v,z,'minecraft:chain',{axis:'y'});for(let b=-2;b<=2;b++)k.lg(x+6,y+h-5,z+b,'rift_log','z');for(const s of[[2,0,'west'],[-1,0,'east'],[0,-1,'south'],[0,2,'north']])k.st(x+s[0],y+1,z+s[1],'dusk_stairs',s[2])}}
 const libre=(x,z)=>{const n=k.is(x,k.gy(x,z)+1,z);return!n||veg(n)};
 const caisse=(x,z,h)=>{const y=k.gy(x,z);for(let v=1;v<=h;v++)P(x,y+v,z,(x+z+v)%3?'minecraft:barrel':'rift_planks',(x+z+v)%3?{facing:'up',open:false}:undefined)};
 const chariot=(x,z,b)=>{const y=k.gy(x,z)+1;for(let a=0;a<4;a++)for(let c=0;c<3;c++){k.sl(x+a,y,z+c,'dusk_slab','top');if(b&&(a+c)%4!=3)k.lg(x+a,y+1,z+c,b,'x')}for(const a of[0,3])for(const c of[-1,3])P(x+a,y,z+c,'minecraft:grindstone',{face:'floor',facing:'east'})};
 if(etat==2){chariot(20,196,'rift_log');chariot(9,199,'mist_log');for(const[x,z,h]of[[25,200,2],[26,200,3],[26,199,1],[27,201,2],[4,201,2],[5,201,1],[4,200,1],[27,192,2],[26,192,1]])caisse(x,z,h);
  // mur d'enceinte bas, pilier a lanterne a chaque entree de la cour
  for(let x=COUR[0];x<=COUR[2];x++){const z=COUR[1]-1;if(x>12&&x<19)continue;const y=k.gy(x,z);if(!libre(x,z))continue;P(x,y+1,z,'small_riftstone_bricks');k.sl(x,y+2,z,'rift_slate_brick_slab')}
  for(const x of[12,19]){const z=COUR[1]-1,y=k.gy(x,z);for(let v=1;v<6;v++)P(x,y+v,z,'riftstone_bricks');P(x,y+6,z,'brass_hull_plating');k.lan(x,y+7,z)}
  for(let x=12;x<=19;x++)k.lg(x,k.gy(12,189)+6,189,'dusk_wood','x');for(const x of[14,17])k.lan(x,k.gy(12,189)+5,189,true);
  for(const x of[11,19])P(x,F+5,Z0-1,'minecraft:cyan_wall_banner',{facing:'north'})}
 if(etat==1){for(const[x,z,h]of[[25,200,2],[26,200,1],[4,201,2],[5,201,1]])caisse(x,z,h);chariot(20,195,null);
  {const x=22,z=191,y=k.gy(x,z);for(let c=0;c<5;c++)for(let a=0;a<3;a++)for(const q of[a,4-a])P(x+q,y+1+a,z+c,(c+a)%4==1?'worn_airship_canvas':'airship_canvas');k.lan(x+2,y+2,z+4,true)}
  {const x=16,z=194,y=k.gy(x,z);P(x,y+1,z,'minecraft:campfire',{lit:true,facing:'north'});k.lg(x-2,y+1,z,'dusk_log','z');k.lg(x+2,y+1,z,'dusk_log','z')}
  for(const x of[11,19]){const y=k.gy(x,201);for(let v=1;v<4;v++)P(x,y+v,201,'dusk_fence',{});k.lan(x,y+4,201)}}
 if(ru){// caisses crevees, eboulis, chariot sans roue
  for(let i=0;i<46;i++){const x=k.ri(X0+1,X1-1),z=k.ri(Z0+1,Z1-1);if(!trou(x,z)&&k.ch(.7)||k.is(x,F+1,z)||Math.abs(x-CX)<4&&z<208)continue;if(x==21&&z==206)continue;const b=k.pick(['rift_slate_brick','dusk','cobbled_riftstone','mist']);k.ch(.6)?k.sl(x,F+1,z,b+'_slab'):k.st(x,F+1,z,b+'_stairs',k.pick(['north','south','east','west']))}
  for(const[x,z,h]of[[5,211,2],[9,212,1],[13,212,1],[14,212,2],[25,211,1],[26,200,1]])caisse(x,z,h);chariot(20,196,null);
  for(let i=0;i<26;i++){const x=k.ri(X1+2,SX+7),z=k.ri(SZ-7,SZ+7);if(Math.hypot(x-SX,z-SZ)<SR+1||!libre(x,z)||z<209&&x<SX)continue;k.sl(x,k.gy(x,z)+1,z,k.pick(['small_riftstone_brick','cobbled_riftstone']) +'_slab')}
  const R=require('./ruine.js')(k);R.green([X0,F+1,Z0,X1,E+8,Z1],.45);R.green([SX-SR,F+1,SZ-SR,SX+SR,F+16,SZ+SR],.5)}
 return{coeur:[CX,F+1,206],cases:CASES};
};
module.exports.CASES=CASES;
