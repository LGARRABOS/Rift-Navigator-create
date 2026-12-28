// Le grand atelier (demande de Luc, 28 decembre 2026 : « de l'exterieur ca fait juste un mur au fond, et l'interieur est pas ouf »).
// Il habille la salle des machines d'atelier.js : facade en relief avec portail, rosace en engrenage, colonnes d'echappement et balcon ;
// dedans, une grande roue dans sa fosse, des engrenages, deux cuves de cristal, un pont roulant et deux niveaux de galerie.
// Pose apres tout le reste, avec son propre tirage : aucun autre bloc du village ne bouge. Condensateur, coffres et forge gardent leur place.
'use strict';
const{D}=require('./kit.js');
/** e : enveloppe {X,A,Ry,Rz,cen,rib}. */
module.exports=function grandAtelier(k,e){const g=k.g,X=k.VX,Z=k.VZ,F=74,x0=X+38,C=Z+3,seed=k.s;k.s=4127;
 const S='rift_slate_bricks',P='polished_rift_slate',B='brass_hull_plating',W='dusk_planks',L='dusk_log';
 const ins=(x,y,z)=>{const s=(x-e.X)/e.A;if(Math.abs(s)>=1)return false;const r=e.rib(s);return Math.hypot((y-e.cen(x))/(e.Ry*r),(z-Z)/(e.Rz*r))<=1.01};
 const skin=(x,y,z)=>ins(x,y,z)&&(!ins(x,y+1,z)||!ins(x,y-1,z)||!ins(x,y,z+1)||!ins(x,y,z-1)||!ins(x+1,y,z));
 const half=(x,y)=>{let q=0;while(ins(x,y,Z+q+1)&&!skin(x,y,Z+q+1))q++;return q};
 const room=(x,y,z)=>x>x0&&y>F&&ins(x,y,z)&&!skin(x,y,z);
 const inn=(x,y,z,n,p)=>{if(room(x,y,z))k.put(x,y,z,n,p)};
 const OP={north:'south',south:'north',east:'west',west:'east'};
 // ce qui doit rester a sa place
 const keep=[];for(const[x,y,z]of[...k.chests.filter(c=>c[0]>x0&&ins(c[0],c[1],c[2])),...k.markers.filter(m=>/condenser/.test(m.id)).map(m=>[m.x,m.y,m.z])])keep.push([x,y,z,g.name(x,y,z),g.props(x,y,z),g.nbt.get(g.i(x,y,z))]);
 // ---- coque : panneaux de toile propres, lisses de bois continues, couples de laiton
 const lisse=new Set();for(let j=0;j<=28;j++){const a=j/14*Math.PI-Math.PI/2;let py=null,pz=null;for(let x=x0;x<e.X+e.A;x++){const r=e.rib((x-e.X)/e.A),y=Math.round(e.cen(x)+Math.sin(a)*e.Ry*r*.985),z=Math.round(Z+Math.cos(a)*e.Rz*r*.985);if(r<.2)break;
  if(py!==null){const n=Math.max(Math.abs(y-py),Math.abs(z-pz),1);for(let i=0;i<=n;i++)lisse.add(x+','+Math.round(py+(y-py)*i/n)+','+Math.round(pz+(z-pz)*i/n))}else lisse.add(x+','+y+','+z);py=y;pz=z}}
 for(let x=x0+1;x<e.X+e.A;x++)for(let y=F;y<136;y++)for(let z=Z-36;z<=Z+36;z++){if(!ins(x,y,z))continue;
  if(!skin(x,y,z)){k.air(x,y,z);continue}
  if(!/canvas|dusk_(log|planks)|plating|glass|^$/.test(k.is(x,y,z)||''))continue;
  const bay=(x-e.X+e.A)%8;if(bay==0){k.put(x,y,z,B);continue}
  if(y<=F+7){const w=(y==F+4||y==F+5)&&bay>2&&bay<6;k.put(x,y,z,w?(k.ch(.25)?null:'rift_glass'):y==F+7||y==F+3?B:W);continue}
  if(lisse.has(x+','+y+','+z)){k.lg(x,y,z,L,'x');continue}
  const i=Math.floor((x-e.X+e.A)/8),j=Math.floor((Math.atan2((y-e.cen(x))/e.Ry,(z-Z)/e.Rz)+Math.PI/2)/Math.PI*14);
  // verrieres du toit, comme dans le reste du dirigeable : le jour tombe sur les machines
  if((j==9||j==10||j==17||j==18||j==13||j==14)&&bay>1&&bay<7&&x<X+53){k.put(x,y,z,bay==4?B:k.vn(x/2+j,y/2+z/3)>.24?'rift_glass':null);continue}
  if(Math.abs(z-Z)>5&&k.ns(i*7+3,j*5+2)<.12&&k.vn(x/1.8,z/1.8+y)>.42){k.air(x,y,z);continue}
  k.put(x,y,z,'therift:'+(k.ns(i*7+1,j*5+9)<.5?'':'worn_')+'airship_canvas')}
 // ---- facade ----
 // corps : soubassement d'ardoise, bardage de bois a montants reguliers, corniches de laiton
 const pil=z=>{const d=Math.abs(z-C);return d>14&&(d-14)%6==1};
 const R=9,RY=F+24;                                               // rosace : rayon, hauteur du centre
 for(let y=F+1;y<126;y++)for(let z=Z-36;z<=Z+36;z++){if(!ins(x0,y,z))continue;const d=Math.abs(z-C),r=Math.hypot(y-RY,z-C);
  if(skin(x0,y,z)){k.put(x0,y,z,B);continue}
  if(d<=4&&y<=F+8){k.air(x0,y,z);continue}
  if(r<=R+.4)continue;
  // hautes fenetres d'usine dans les ailes, deux rangs
  const u=((d-15)%6+6)%6,win=d>15&&u>=2&&u<=4&&ins(x0,y+2,z)&&!skin(x0,y,z+1)&&!skin(x0,y,z-1),h1=y>=F+4&&y<=F+10,h2=y>=F+17&&y<=F+25;
  if(win&&(h1||h2)){const top=h1?F+10:F+25;if(y==top&&u!=3){k.st(x0,y,z,S+'x'==0?'':'rift_slate_brick_stairs',(z-C>0)==(u==2)?'north':'south','top');continue}
   if((y-F)%4==(h1?3:1)&&u!=3||0){k.put(x0,y,z,B);continue}k.put(x0,y,z,k.vn(z*1.3,y*.8)>.68?null:'rift_glass_pane',{});continue}
  if(y<=F+3)k.put(x0,y,z,y==F+3?P:S);
  else if(y==F+12||y==F+13)k.put(x0,y,z,y==F+12?B:P);
  else if(y==F+28)k.put(x0,y,z,B);
  else if(pil(z))k.lg(x0,y,z,L);
  else if(win&&(y==F+3||y==F+11||y==F+16||y==F+26))k.lg(x0,y,z,L,'z');
  else k.put(x0,y,z,y<F+12?S:W)}
 // trouee : l'aile nord s'est ouverte en haut, on voit la charpente
 for(let y=F+21;y<F+36;y++)for(let z=Z-22;z<Z-8;z++){const q=Math.hypot((z-Z+15)/5,(y-F-29)/5)+(k.vn(z/1.7,y/1.7)-.5)*.6;if(q<1&&!skin(x0,y,z)&&!(pil(z)&&k.ns(z,y)>.12))k.air(x0,y,z)}
 // montants en relief et corniches saillantes
 const front=(x,y,z,n,p)=>{if(ins(x0,y,z)&&(!k.is(x,y,z)||/grass|flower|mushroom|ivy|roots|carpet|fence|slab|canvas|chain|cobweb/.test(k.is(x,y,z))))k.put(x,y,z,n,p)};
 for(let z=Z-24;z<=Z+24;z++){const d=Math.abs(z-C);if(pil(z)){for(let y=k.gy(x0-1,z)+1;y<120&&ins(x0,y+1,z);y++)front(x0-1,y,z,y<=F+3?S:y==F+12||y==F+28?B:L,y<=F+3||y==F+12||y==F+28?undefined:{axis:'y'});front(x0-2,F+1,z,S);if(ins(x0,F+2,z)&&!k.is(x0-2,F+2,z))k.st(x0-2,F+2,z,'rift_slate_brick_stairs','east')}
  else if(d>12)for(const[y,n]of[[F+12,B],[F+28,B]])if(ins(x0,y+1,z)&&!k.is(x0-1,y,z))k.st(x0-1,y,z,n+'_stairs','east','top')}
 // colonnes d'echappement, de part et d'autre du portail
 for(const s of[-1,1]){const c=C+s*11;let y=F+1;for(;y<118;y++){let ok=true;for(let b=-2;b<=2;b++)if(!ins(x0,y+1,c+b))ok=false;if(!ok)break;const ring=(y-F)%7==0||(y-F)%7==1&&y<F+3;
   for(let a=0;a<3;a++)for(let b=-2;b<=2;b++){const x=x0-a,z=c+b;if(a==2&&Math.abs(b)==2)continue;if(a&&k.is(x,y,z)&&y<90&&s<0&&/planks|plating|glass|slab/.test(k.is(x,y,z)))continue;const core=a==2&&b==0;
    k.put(x,y,z,core&&!ring&&y>F+4?'brass_crystal_pillar':ring||y<=F+4?(y<=F+4?S:B):P,core&&!ring&&y>F+4?{axis:'y'}:undefined)}
   if(ring&&y>F+4)for(const b of[-1,0,1])if(!k.is(x0-3,y,c+b))k.sl(x0-3,y,c+b,B+'_slab','top')}
  // coude : la colonne rentre dans la voute
  for(let a=0;a<3;a++)for(let b=-1;b<=1;b++)if(ins(x0,y,c+b)){k.put(x0-a,y,c+b,B)}}
 // portail : ebrasement de quatre blocs, arc et marquise
 for(let a=0;a<=3;a++){const x=x0-a;for(const s of[-1,1])for(let y=(k.gy(x,C+s*5)>0?Math.min(k.gy(x,C+s*5),F):F)+1;y<=F+9;y++){const o=a<2?5:6;k.put(x,y,C+s*o,y<=F+2?S:a%2?P:B);if(a>=2)k.put(x,y,C+s*7,y<=F+2?S:P);if(a>=1&&a<2)k.put(x,y,C+s*6,S)}
  const w=a<2?4:5;for(let z=C-w;z<=C+w;z++){for(let y=F+1;y<=F+8;y++)k.air(x,y,z)}
  for(const s of[-1,1]){k.st(x,F+8,C+s*w,'brass_hull_plating_stairs',s<0?'north':'south','top')}
  for(let z=C-7;z<=C+7;z++){k.put(x,F+9,z,a%2?P:B)}}
 for(let z=C-w5();z<=C+w5();z++){k.put(x0-3,F+10,z,B);if(Math.abs(z-C)<=5){k.put(x0-3,F+11,z,Math.abs(z-C)<=3&&(z-C)%3==0?'engraved_brass':P)}}
 function w5(){return 7}
 for(let z=C-6;z<=C+6;z++)k.put(x0-3,F+12,z,B);
 for(const s of[-1,1]){k.st(x0-3,F+11,C+s*6,B+'_stairs',s<0?'south':'north');k.lg(x0-4,F+9,C+s*7,L,'x');k.put(x0-4,F+8,C+s*7,'minecraft:chain',{axis:'y',waterlogged:false})}
 // seuil et dallage
 for(let a=0;a<=5;a++)for(let z=C-5;z<=C+5;z++){const x=x0-a;if(a>3&&(Math.abs(z-C)>4||k.ch(.3)))continue;const t=k.gy(x,z);if(t<0)continue;for(let y=t+1;y<=F+8;y++)if(/grass|flower|mushroom|slab|carpet/.test(k.is(x,y,z)||''))k.air(x,y,z);if(Math.abs(z-C)<=4||a<2||1)k.put(x,Math.min(t,F),z,(z-C)%4==0?B:k.ch(.14)?'cobbled_rift_slate':P)}
 // vantaux sur rail : celui du nord reste entrouvert, l'autre est tombe dedans
 for(let y=F+1;y<=F+7;y++)for(let z=C-4;z<=C-2;z++)k.put(x0,y,z,y==F+1||y==F+7||y==F+4?B:(z==C-3?'rift_planks':W));
 // rosace : un engrenage de laiton, en relief d'un bloc
 for(let y=RY-R-3;y<=RY+R+3;y++)for(let z=C-R-3;z<=C+R+3;z++){const dy=y-RY,dz=z-C,r=Math.hypot(dy,dz),a=Math.atan2(dy,dz),t=((a/Math.PI*6)%1+1)%1;const tooth=t<.25||t>.75;
  if(r<=R+.4&&r>R-1.1){k.put(x0,y,z,P);k.put(x0-1,y,z,B)}
  else if(r>R+.4&&r<=R+2.3&&tooth&&y>F+13)front(x0-1,y,z,B);
  else if(r<=R-1.1){const sp=Math.min(Math.abs(dy),Math.abs(dz),Math.abs(Math.abs(dy)-Math.abs(dz)))<.5;
   if(r<2.3){k.put(x0,y,z,P);k.put(x0-1,y,z,r<1.2?(r<.5?'rift_crystal_block':B):P)}
   else if(sp)k.put(x0,y,z,'dusk_wood',{axis:dz==0?'y':'z'});
   else{const cas=k.vn(z/2+3,y/2+1)>.7;k.put(x0,y,z,cas?null:'rift_glass')}}}
 // fronton : rayons de bois au-dessus de la rosace
 for(let y=RY+R;y<124;y++)for(let z=Z-20;z<=Z+20;z++){if(!ins(x0,y,z)||skin(x0,y,z)||Math.hypot(y-RY,z-C)<=R+.4||Math.abs(z-C)>8)continue;const a=Math.atan2(y-RY,z-C)/Math.PI*14;if(Math.abs(a-Math.round(a))<.22)k.lg(x0,y,z,L);else k.put(x0,y,z,W)}
 // balcon devant la rosace : de la terrasse sud (88) a la terrasse nord (92)
 const Y=88,bx=[x0-5,x0-4,x0-3],plank=(x,y,z)=>k.put(x,y,z,k.ns(x*3,z+y)>.8?'mist_planks':W);
 const libre=(x,y,z)=>{for(let v=y+1;v<y+4;v++)if(k.is(x,v,z)&&!/pillar|slab/.test(k.is(x,v,z)))k.air(x,v,z)};
 for(let z=Z+23;z>=Z-10;z--)for(let i=0;i<4;i++){const x=x0-6+i;if(z>Z+16&&x<X+33&&k.is(x,Y,z))continue;if(!ins(x0,Y,z))continue;const bord=i==0;if(Math.abs(Math.abs(z-C)-11)<=2&&i==3){if(k.is(x,Y,z)&&!/slab/.test(k.is(x,Y,z)))continue}
  bord?k.lg(x,Y,z,L,'z'):plank(x,Y,z);libre(x,Y,z);if(bord&&!(z>Z+16))k.put(x,Y+1,z,'dusk_fence',{})}
 for(let z=Z+15;z>=Z-9;z-=1){const d=Math.abs(z-C);if(d==9||d==3)for(let i=0;i<4;i++){const x=x0-6+i;k.is(x,Y-1,z)||k.lg(x,Y-1,z,L,'x')}}
 for(const s of[-1,1])for(let q=0;q<3;q++){const x=x0-4-q+1,y=Y-4+q;if(!k.is(x,y,C+s*9))k.st(x,y,C+s*9,'dusk_stairs','east','top')}
 // bout sud : la rambarde de la terrasse s'ouvre
 for(let z=Z+17;z<=Z+20;z++)for(let x=X+31;x<=X+33;x++){if(!k.is(x,Y,z))plank(x,Y,z);libre(x,Y,z)}
 // quatre marches vers la terrasse nord
 for(let i=0;i<4;i++)for(let a=1;a<4;a++){const x=x0-6+a,z=Z-11-i,y=Y+1+i;k.st(x,y,z,'dusk_stairs','north');k.st(x,y-1,z,'dusk_stairs','south','top');libre(x,y,z);k.lg(x0-6,y,z,L,'z');k.put(x0-6,y+1,z,'dusk_fence',{})}
 for(let z=Z-15;z>=Z-20;z--)for(let a=0;a<4;a++){const x=x0-6+a;if(!ins(x0,92,z))continue;plank(x,92,z);libre(x,92,z)}
 for(let z=Z-17;z>=Z-20;z--)for(let x=X+32;x<=X+35;x++)libre(x,92,z);for(let a=0;a<3;a++)k.put(x0-6+a,93,Z-15,'dusk_fence',{});k.air(x0-5,93,Z-15);k.air(x0-4,93,Z-15);k.air(x0-3,93,Z-15);
 // porte haute, au nord : du balcon a la galerie du dedans
 const DZ=Z-5-1;                                                  // passage de deux blocs entre rosace et colonne
 // ---- dedans ----
 // sol : ardoise dans l'axe, bois ailleurs, bordure de laiton
 for(let x=x0+1;x<e.X+e.A;x++)for(let z=Z-30;z<=Z+30;z++){if(!ins(x,F,z)||skin(x,F,z))continue;const d=Math.abs(z-C);k.put(x,F,z,x<=X+46&&d<=5?(d==5?B:(x+z)%2?P:S):x==X+46&&d<16?B:k.ns(x,z)>.94?'rift_planks':W)}
 // estrade du condensateur : octogone d'ardoise, quatre bornes de cristal
 const cx=X+43,cz=C;for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++){const m=Math.max(Math.abs(a),Math.abs(b)),n=Math.abs(a)+Math.abs(b);if(n>4)continue;if(m==3)k.st(cx+a,F+1,cz+b,'polished_rift_slate_stairs',Math.abs(b)==3?(b<0?'south':'north'):(a<0?'east':'west'));else if(n<4)k.put(cx+a,F+1,cz+b,n==0?'engraved_brass':m==2?P:B)}
 for(const[a,b,h]of[[-2,-2,2],[2,-2,5],[-2,2,1],[2,2,5]]){k.put(cx+a,F+1,cz+b,P);k.put(cx+a,F+2,cz+b,B);for(let q=3;q<3+h;q++)k.put(cx+a,F+q,cz+b,'brass_crystal_pillar',{axis:'y'});if(h>4)k.put(cx+a,F+3+h,cz+b,B)}
 for(let b=-2;b<=2;b++)k.put(cx+2,F+9,cz+b,b%2?P:B);k.lg(cx+2,F+10,cz,L);k.put(cx+1,F+9,cz,B);k.put(cx,F+9,cz,P);k.put(cx,F+8,cz,'rift_crystal_block');
 // la grande roue, a moitie dans sa fosse
 const vx=X+48,vy=80,VR=8;
 for(let x=vx-1;x<=vx+1;x++)for(let z=Z-VR-1;z<=Z+VR+1;z++)for(let y=vy-VR-1;y<=F;y++){const bord=Math.abs(z-Z)==VR+1||y==vy-VR-1;if(bord)k.put(x,y,z,y==F?B:S);else k.air(x,y,z)}
 // o : dents n, rayons s, angle a, m couronne, c rayons
 const roue=(x,yc,zc,r,o={})=>{const m=o.m||B,n=o.n||12,s=o.s||6;for(let y=Math.floor(yc-r-2);y<=yc+r+2;y++)for(let z=Math.floor(zc-r-2);z<=zc+r+2;z++){const dy=y-yc,dz=z-zc,q=Math.hypot(dy,dz),a=Math.atan2(dy,dz)+(o.a||0),t=((a/Math.PI/2*n)%1+1)%1,sp=((a/Math.PI/2*s)%1+1)%1,da=Math.min(sp,1-sp)/s*Math.PI*2*q;
   if(!(ins(x,y,z)&&!skin(x,y,z))&&y>F)continue;const b=q>r+.5?(q<=r+1.5&&(t<.25||t>.75)?m:null):q>r-.6?m:q<(r>5?2.3:1.2)?(q<.6?'engraved_brass':m==B?P:B):da<.55?o.c||m:null;if(b)k.put(x,y,z,b)}};
 roue(vx,vy,Z,VR-1,{n:14,s:8,c:P});roue(vx-1,vy,Z,2);                  // roue dentee, dans sa fosse
 roue(vx+1,vy+15,Z+7,6,{n:12,s:6,c:P});                            // roue de renvoi, derriere la rosace
 roue(vx,vy+10,Z-9,4,{n:8,s:4,c:P,a:.4});
 // arbre jusqu'a l'helice, sur deux paliers
 for(let x=vx-2;x<=X+58;x++)k.put(x,vy,Z,x%3==0?B:P);k.put(vx-3,vy,Z,B);
 for(const x of[vx-3,vx+3])for(let y=F+1;y<vy;y++)for(const s of x<vx?[0]:[-1,0,1])inn(x,y,Z+s,y==vy-1||s==0?P:'rift_slate_brick_wall');
 // passerelle de grille devant la fosse, garde-corps
 for(let z=Z-VR;z<=Z+VR;z++){for(const x of[vx-1,vx+1])k.put(x,F,z,'brass_grate');if(z!=Z&&z!=Z-1&&(z-Z)%4)inn(vx-2,F+1,z,'dusk_fence',{});else if(z!=Z)inn(vx-2,F+1,z,B)}
 // axes des petits engrenages, tenus par une potence de bois
 for(const[y,z,b]of[[vy+15,Z+7,0],[vy+10,Z-9,0]])for(let x=vx+2;x<X+56&&room(x,y,z);x++)k.lg(x,y,z,L,'x');
 // deux cuves de cristal ; celle du nord est vide et fendue
 for(const s of[-1,1]){const tx=X+50,tz=Z+s*11,h=12;for(let y=F+1;y<=F+h+2;y++)for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++){const q=Math.hypot(a,b);if(q>3.2)continue;const x=tx+a,z=tz+b;if(!room(x,y,z))continue;const cap=y<=F+2||y>=F+h+1,ring=y==F+7;
   if(cap)k.put(x,y,z,q>2.3?B:P);else if(q>2.3){const rib=Math.abs(a)==3&&b==0||Math.abs(b)==3&&a==0;k.put(x,y,z,ring?B:rib?B:s<0&&k.vn(a/1.5+y,b/1.5+y/2)>.55?null:'rift_glass')}
   else if(s>0&&q<1.5&&y<F+3+Math.round(6-q*2.5))k.put(x,y,z,'rift_crystal_block');else if(s>0&&q<1.5&&y==F+3+Math.round(6-q*2.5))k.put(x,y,z,'large_rift_crystal_cluster',{facing:'up',waterlogged:false});
   else if(s<0&&y==F+3)k.put(x,y,z,k.pick(['small_rift_crystal_cluster','medium_rift_crystal_cluster',null]),{facing:'up',waterlogged:false})}
  // conduite de la cuve a l'estrade
  for(let x=cx+3;x<=tx-3;x++)k.put(x,F,tz-s*2,'brass_crystal_pillar',{axis:'x'});for(let z=Math.min(cz+s*3,tz-s*2);z<=Math.max(cz+s*3,tz-s*2);z++)k.put(cx+3,F,z,'brass_crystal_pillar',{axis:'z'});
  for(let y=F+h+3;y<F+h+12&&room(tx,y,tz);y++)k.put(tx,y,tz,y%4?P:B)}
 // galerie basse (80) : le long des parois et de la facade nord ; galerie haute (88) derriere la rosace
 const G=F+6;const dal=(x,y,z)=>k.is(x,y,z)||k.sl(x,y,z,k.ns(x,z)>.9?'mist_slab':'dusk_slab','top');
 const rail=(x,y,z)=>{if(room(x,y,z)&&!k.is(x,y,z))k.put(x,y,z,'dusk_fence',{})};
 for(const s of[-1,1])for(let x=x0+1;x<=X+51;x++){const q=half(x,G);if(s>0&&x>X+40)continue;for(let i=0;i<4;i++)dal(x,G,Z+s*(q-i));if(!(s<0&&x<x0+4))rail(x,G+1,Z+s*(q-3));if(x==x0+1||x==X+46){for(let y=F+1;y<G;y++)inn(x,y,Z+s*(q-3),L,{axis:'y'});for(const c of[-1,1])if(room(x+c,G-1,Z+s*(q-3)))k.st(x+c,G-1,Z+s*(q-3),'dusk_stairs',c<0?'east':'west','top')}}
 for(let x=x0+1;x<=x0+3;x++)for(let z=Z-half(x0+1,G)+3;z<=Z-14;z++)dal(x,G,z);for(let z=Z-19;z<=Z-14;z++)rail(x0+4,G+1,z);
 // volee de la galerie basse a la haute, contre la facade
 for(let i=0;i<8;i++)for(const x of[x0+1,x0+2]){const z=Z-14+i,y=G+1+i;for(let v=y+1;v<y+4;v++)k.air(x,v,z);k.st(x,y,z,'dusk_stairs','south');k.st(x,y-1,z,'dusk_stairs','north','top')}
 for(let i=0;i<8;i++){k.put(x0+3,G+1+i,Z-14+i,'dusk_slab',{type:'top',waterlogged:false});rail(x0+3,G+2+i,Z-14+i)}
 for(let z=Z-6;z<=Z+16;z++)for(const x of[x0+1,x0+2,x0+3]){if(!room(x,Y,z))continue;x==x0+3?k.lg(x,Y,z,L,'z'):dal(x,Y,z);for(let v=Y+1;v<Y+4;v++)k.air(x,v,z);if(x==x0+3)rail(x,Y+1,z);else if(z==Z+16)rail(x,Y+1,z)}
 for(let z=Z-6;z<=Z+16;z+=11)for(let y=Y-1;y>=Y-3;y--){const a=y-(Y-3);for(let x=x0+1;x<=x0+1+a;x++)if(!k.is(x,y,z))k.st(x,y,z,'dusk_stairs','west','top')}
 // porte entre balcon et galerie haute, a gauche et a droite de la rosace
 for(const s of[-1,1])for(const q of[7,8]){const z=C+s*q;for(let v=Y+1;v<Y+3;v++){k.air(x0,v,z);k.air(x0-1,v,z);k.air(x0-2,v,z)}k.put(x0,Y,z,P);if(!k.is(x0-1,Y,z)||/slab|stairs/.test(k.is(x0-1,Y,z)))k.put(x0-1,Y,z,W);k.put(x0-2,Y,z,W);k.put(x0,Y+3,z,B)}
 for(let z=C-8;z<=C+8;z++)for(const x of[x0-1,x0-2])if(!k.is(x,Y,z))k.put(x,Y,z,W);
 // escalier du sol a la galerie basse, au nord
 for(let i=0;i<6;i++)for(const b of[0,1]){const z=Z-half(x0+5,G)+4+b,x=x0+3+i,y=F+1+i;for(let v=y+1;v<y+4;v++)k.air(x,v,z);k.st(x,y,z,'dusk_stairs','east');if(i)k.st(x,y-1,z,'dusk_stairs','west','top')}
 {const z=Z-half(x0+5,G)+4;for(let x=x0+9;x<=x0+10;x++)for(const b of[0,1]){dal(x,G,z+b);k.air(x,G+1,z+b)}for(let x=x0+9;x<=x0+10;x++)for(let q=z-3;q<z;q++)if(/fence/.test(k.is(x,G+1,q)||''))k.air(x,G+1,q);for(let x=x0+9;x<=x0+10;x++)rail(x,G+1,z+2);rail(x0+11,G+1,z);rail(x0+11,G+1,z+1)}
 // pont roulant : deux poutres, chariot, un engrenage pendu
 {const py=F+31,px=X+42;for(const a of[0,3])for(let z=Z-24;z<=Z+24;z++)if(ins(px+a,py,z)&&!skin(px+a,py,z)){k.put(px+a,py,z,'dusk_wood',{axis:'z'});if((z-Z)%6==0)k.put(px+a,py,z,B);}
  for(let a=0;a<4;a++)for(let b=0;b<3;b++)k.put(px+a,py+1,Z-10+b,b==1?P:B);for(let y=py-1;y>F+22;y--)for(const a of[1])if(room(px+a,y,Z-9))k.put(px+a,y,Z-9,'minecraft:chain',{axis:'y',waterlogged:false});
  roue(px+1,F+18,Z-9,3,{n:8,s:4,c:P})}
 // atelier du nord : helice en chantier, etabli long, rayonnages
 {const z=Z-half(x0+6,F+1);const hx=x0+5,hz=Z-13;for(let y=F+1;y<=F+3;y++)k.put(hx,y,hz,y==F+1?P:L,y==F+1?undefined:{axis:'y'});k.put(hx,F+4,hz,B);for(const[a,b]of[[1,0],[-1,0],[0,1]])for(let q=1;q<=3;q++)k.sl(hx+a*q,F+4,hz+b*q,q==3?B+'_slab':'dusk_slab','top');
  for(let q=0;q<4;q++){k.sl(X+46+q,F+1,Z-half(X+46+q,F+1),'polished_rift_slate_slab','top')}k.put(X+46,F+2,Z-half(X+46,F+2),'minecraft:candle',{candles:3,lit:false,waterlogged:false});k.put(X+47,F+1,Z-half(X+47,F+1),'minecraft:smithing_table');k.put(X+49,F+2,Z-half(X+49,F+2),'minecraft:barrel',{facing:'south',open:false})}
 // reserve du sud, contre la facade : caisses, plaques, rouleau de toile
 {const s=Z+half(x0+1,F+1);for(let q=0;q<4;q++)for(let y=0;y<(q<2?3:1+q%2);y++)if(!k.is(x0+1,F+1+y,s-6-q))k.put(x0+1,F+1+y,s-6-q,q==3?B:'minecraft:barrel',q==3?undefined:{facing:'east',open:(q+y)%4==1});for(let x=x0+2;x<=x0+4;x++){k.put(x,F+1,s-1,'airship_canvas');}k.put(x0+3,F+2,s-1,'worn_airship_canvas');k.put(x0+1,F+1,s-1,'minecraft:crafting_table')}
 // coffres et condensateur remis
 for(const[x,y,z,n,p,b]of keep){k.g.set(x,y,z,n,p,b);if(/chest|barrel/.test(n)&&k.is(x,y+1,z))k.air(x,y+1,z)}
 // le temps a passe : lierre sur la facade, mousse, champignons, rideau de racines a la trouee
 for(let i=0;i<70;i++){const z=Z+k.ri(-23,23),s=k.ri(0,1)?F+1:F+13;let y=s;const h=k.ri(2,7);for(let q=0;q<h;q++,y++){const n=k.is(x0-1,y,z);if(n||!k.is(x0,y,z)||Math.abs(z-C)<9||/glass|pane|stairs/.test(k.is(x0,y,z)))break;k.put(x0-1,y,z,'rift_ivy',{east:'true'})}}
 for(let i=0;i<46;i++){const x=x0+k.ri(1,13),z=Z+k.ri(-20,20),b=k.is(x,F,z);if(b&&/planks|slate/.test(b)&&!k.is(x,F+1,z)&&Math.abs(z-C)>2)k.put(x,F+1,z,k.pick(['rift_moss_carpet','rift_moss_carpet','minecraft:cobweb','glow_mushroom']))}
 for(let z=Z-20;z<Z-9;z++){let y=F+34;while(y>F+22&&k.is(x0,y-1,z))y--;if(k.is(x0,y,z)&&!k.is(x0,y-1,z)&&k.ch(.6))for(let q=1;q<=k.ri(2,6)&&!k.is(x0,y-q,z);q++)k.put(x0,y-q,z,'hanging_roots_plant')}
 k.s=seed};
