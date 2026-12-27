// Interieur du temple : vestibule, nef, quatre ailes, descente, chambre du coeur, cheminee, belvedere. Coordonnees locales de l'ile.
// Tout ce que le jeu doit connaitre (portes, vasques, statues, tuyaux...) part dans le plan, lu par dimension/temple/TempleLayout.
// Hauteurs reglees sur la gravite de The Rift : saut 1,87 bloc ; chute sur un nuage de 6 / 9 / 13 / 24 / 39 blocs -> rebond de 4,5 / 6,1 / 7,7 / 12 / 16.
'use strict';
module.exports=function interieur(m,data){const{put,at,air,vn,r,pick,box,CX,FZ,GY,SA,AR,DAL,LA,GR}=m,PY=GY+9,NY=GY-4,KY=46;
 const plan={portes:{},vasques:[],feux:[[],[],[],[]],veilleurs:[],souffles:[],tuyaux:[],salles:[],coffres:[],foyer:[],nuages:[]};
 const D=new Set(),kk=(x,y,z)=>(y*768+z)*832+x;                                 // cases vides de l'interieur
 const dig=(x0,x1,y0,y1,z0,z1)=>{for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++){air(x,y,z);D.add(kk(x,y,z))}};
 const st=(x,y,z,f,q='polished_rift_slate_stairs',half='bottom')=>put(x,y,z,q,{facing:f,half,shape:'straight',waterlogged:false});
 const sl=(x,y,z,q,t='bottom')=>put(x,y,z,q,{type:t,waterlogged:false});
 const mur=(x,y,z,y0,y1)=>y<=y0+1?'polished_rift_slate':y==y1-3?LA:y>=y1-1?SA:vn(x/4+z/4,y/3,41)>.74?'mossy_riftstone':vn(x/3-z/3,y/3,42)>.72?'cobbled_rift_slate':'rift_slate_bricks';
 // salle vide avec sa coque de deux blocs ; ne mord jamais sur une salle deja creusee
 function salle(nom,x0,x1,F,y1,z0,z1,o={}){for(let y=F-1;y<=y1+2;y++)for(let z=z0-2;z<=z1+2;z++)for(let x=x0-2;x<=x1+2;x++){if(D.has(kk(x,y,z)))continue;const inn=x>=x0&&x<=x1&&z>=z0&&z<=z1&&y>F&&y<=y1;if(inn){air(x,y,z);D.add(kk(x,y,z))}else put(x,y,z,y<=F?((x-x0)%6==0||(z-z0)%6==0?'polished_rift_slate':DAL):y>y1?'rift_slate_bricks':mur(x,y,z,F,y1))}
  plan.salles.push({nom,b:[x0,F,z0,x1,y1,z1]});
  const pas=o.pas||6;if(o.nu)return;
  // pilastres, consoles et lanternes
  const pil=(x,z,dx,dz)=>{for(let y=F+1;y<=y1;y++)put(x,y,z,y==F+1?'polished_rift_slate':y==y1-3?GR:y==y1?SA:'riftstone_pillar',y>F+1&&y<y1&&y!=y1-3?{axis:'y'}:undefined);st(x+dx,y1,z+dz,dx>0?'west':dx<0?'east':dz>0?'north':'south','crystal_sandstone_stairs','top')};
  let n=0;for(let x=x0+3;x<=x1-3;x+=pas){pil(x,z0,0,1);pil(x,z1,0,-1);if(n++%2==0)for(const[z,d]of[[z0+1,1],[z1-1,-1]])lum(x,y1-5,z,F)}
  n=0;for(let z=z0+3;z<=z1-3;z+=pas){pil(x0,z,1,0);pil(x1,z,-1,0)}}
 // lanterne pendue a une chaine sous la console
 function lum(x,y,z,F){let t=y;while(!at(x,t+1,z)&&t<y+12)t++;for(let q=t;q>y;q--)put(x,q,z,'minecraft:chain',{axis:'y',waterlogged:false});put(x,y,z,'rift_lantern',{hanging:true,waterlogged:false})}
 const disc=(cx,cy,cz,R,h,q)=>{for(let x=cx-R;x<=cx+R;x++)for(let z=cz-R;z<=cz+R;z++)if(Math.hypot(x-cx,z-cz)<=R+.3)for(let y=cy;y<cy+h;y++)put(x,y,z,q)};
 const chain=(x,y0,y1,z)=>{for(let y=y0;y<=y1;y++)put(x,y,z,'minecraft:chain',{axis:'y',waterlogged:false})};
 const nuage=(x0,x1,y,z0,z1,coins=1)=>{for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)if(!(coins&&(x==x0||x==x1)&&(z==z0||z==z1)))put(x,y,z,'rift_cloud')};
 // porte : cases posees fermees, retirees (ou posees, pour un pont) par le jeu ; ouvre la paroi sur toute son epaisseur avant
 const porte=(nom,x0,x1,y0,y1,z0,z1,bloc,ouverte)=>{const c=[];for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++){if(!ouverte)put(x,y,z,bloc);else air(x,y,z);D.add(kk(x,y,z));c.push([x,y,z])}plan.portes[nom]={bloc:'therift:'+bloc,pont:!!ouverte,c}};
 // encadrement d'une ouverture (plan x ou z)
 const cadre=(ax,c,a0,a1,y0,y1,q=LA)=>{for(let y=y0;y<=y1+1;y++)for(let a=a0-1;a<=a1+1;a++)if(y==y1+1||a==a0-1||a==a1+1)ax=='x'?put(c,y,a,y==y1+1&&a==(a0+a1>>1)?GR:q):put(a,y,c,y==y1+1&&a==(a0+a1>>1)?GR:q)};
 const vasque=(i,x,y,z)=>{box(x-1,x+1,y,y,z-1,z+1,'polished_rift_slate');put(x,y+1,z,'riftstone_pillar',{axis:'y'});put(x,y+2,z,'ember_brazier',{lit:false});plan.vasques[i]=[x,y+2,z]};
 const coffre=(x,y,z,f,t)=>{put(x,y,z,'minecraft:chest',{facing:f,type:'single',waterlogged:false},data.chest(t));plan.coffres.push([x,y,z])};
 // tete de pierre qui souffle le feu : bouche en (x,y,z), tournee vers dir
 const tete=(x,y,z,dir,h)=>{const R=h;for(let i=-R-2;i<=R+2;i++)for(let j=-R;j<=R+4;j++)for(let k=-6;k<=5;k++){const q=1-(i/(R+1.2))**2-((j-1.5)/(R+2.6))**2;if(q<=0)continue;let d=4.2*Math.sqrt(q);const X=Math.abs(i);if(j==3&&X<R)d+=1;if(j==2&&X>0&&X<3.5)d-=1.4;if(X==0&&j<3&&j>0)d+=1.3;if(Math.hypot(i/2.2,j/1.6)<1)d=-2;if(k>Math.round(d))continue;const[p,s]=dir=='n'?[x+i,z-k]:dir=='s'?[x+i,z+k]:dir=='e'?[x+k,z+i]:[x-k,z+i];const bande=j>=R+1&&j%2==0;put(p,y+j,s,j==2&&(X==2||X==1)&&k==Math.round(d)?'ember_channel':bande?LA:Math.hypot(i/2.2,j/1.6)<1?'ember_channel':vn(i/2+k,j/2,44)>.6?'cobbled_rift_slate':'rift_slate')}};

 // ---- salles
 salle('vestibule',184,208,PY,PY+15,176,193,{pas:5});salle('nef',172,220,NY,NY+38,124,170,{nu:1});
 salle('nuages_1',138,166,NY,104,126,140);salle('nuages_2',138,166,68,118,102,122,{pas:7});
 salle('conduits_1',150,166,NY,102,146,158);salle('conduits_2',140,146,NY,100,146,158,{nu:1});salle('conduits_3',140,166,NY,108,161,186);
 salle('veilleurs_1',226,256,NY,106,126,140);salle('veilleurs_2',226,256,NY,110,102,122);
 salle('souffle_1',226,239,NY,102,146,158);salle('souffle_2',242,256,NY,108,146,188);
 salle('descente_1',178,203,79,88,177,190,{pas:5});salle('descente_2',178,189,65,76,178,190,{nu:1});salle('descente_3',192,214,54,63,177,190,{pas:5});
 // ---- entree : la bouche mene au vestibule
 dig(CX-4,CX+4,PY+1,PY+11,192,FZ-1);dig(CX-6,CX+6,PY+1,PY+11,170,176);box(CX-6,CX+6,PY,PY,170,176,DAL);cadre('z',175,CX-6,CX+6,PY+1,PY+11);cadre('z',194,CX-4,CX+4,PY+1,PY+11);
 // fresque : la montagne au visage, la voie des braseros, la forge du village
 {const F=['....................','......##............','.....####......##...','....##oo##....####..','...##o##o##..######.','..####vv####.##ff##.','.#####vv#####.#ff#..','bbbbbbbbbbbbbbbffbbb'],C={'#':'rift_slate','.':'crystal_sandstone','o':'ember_channel','v':'ember_channel','b':LA,'f':'minecraft:orange_terracotta'};
  for(const e of[-1,1])F.forEach((l,j)=>[...l].forEach((c,i)=>{const z=175+i;if(z>=177&&z<=192)put(e<0?183:209,PY+11-j,e<0?z:367-z,C[c])}));for(const x of[184,208])for(const z of[179,184,189])for(let y=PY+3;y<PY+12;y++)air(x,y,z)}
 // ---- nef
 for(let i=0;i<13;i++)for(let x=CX-7;x<=CX+7;x++){box(x,x,NY+1,PY-1-i,170-i,170-i,AR);if(Math.abs(x-CX)==7)box(x,x,PY-i,PY-i,170-i,170-i,'polished_rift_slate');else st(x,PY-i,170-i,'south')}
 for(const e of[-1,1])for(const z of[126,136,146,156,166]){const x=CX+e*18;box(x-1,x+1,NY+1,NY+36,z-1,z+1,SA);box(x-2,x+2,NY+1,NY+2,z-2,z+2,'polished_rift_slate');box(x-2,x+2,NY+33,NY+35,z-2,z+2,SA);box(x-1,x+1,NY+4,NY+4,z-1,z+1,LA);box(x-1,x+1,NY+31,NY+31,z-1,z+1,LA);for(const q of[12,24])put(x-e,NY+q,z,'crystal_dungeon_lamp');for(let q=0;q<8;q++){const y=NY+36-Math.round(q*q*.12);box(x-e*(9-q),x-e*(9-q),y,NY+38,z-1,z+1,q<7?SA:LA)}}
 // chevets de la nef : bandes et niches sur les longs murs
 for(const x of[171,221])for(let z=125;z<170;z++)for(let y=NY+12;y<NY+38;y++)if((z-126)%10>3&&(z-126)%10<8&&y<NY+30)put(x,y,z,y==NY+12||y==NY+29?LA:vn(z/3,y/3,46)>.7?'mossy_riftstone':'cobbled_rift_slate');
 const HZ=142;disc(CX,NY,HZ,12,1,'rift_slate_bricks');disc(CX,NY+1,HZ,9,1,'polished_rift_slate');disc(CX,NY+2,HZ,6,4,LA);disc(CX,NY+5,HZ,7,1,GR);for(let x=CX-5;x<=CX+5;x++)for(let z=HZ-5;z<=HZ+5;z++)if(Math.hypot(x-CX,z-HZ)<=5.3){put(x,NY+5,z,'ember_channel',{lit:false});plan.foyer.push([x,NY+5,z])}
 disc(CX,NY+22,HZ,5,1,LA);disc(CX,NY+21,HZ,3,1,GR);chain(CX,NY+23,NY+38,HZ);for(const[i,j]of[[-4,0],[4,0],[0,-4],[0,4]])chain(CX+i,NY+23,NY+38,HZ+j);
 // rigoles, du foyer vers chaque aile, puis portes ; ordre des ailes : nuages, conduits, veilleurs, souffle
 [[-1,132],[-1,151],[1,132],[1,151]].forEach(([e,z],i)=>{for(let x=24;x>=7;x--)for(let q=0;q<2;q++){const c=[CX+e*x,NY,z+q];put(...c,'ember_channel',{lit:false});plan.feux[i].push(c)}
  const a=e<0?167:221,b=e<0?171:225;dig(a,b,NY+1,NY+7,z-2,z+3);box(a,b,NY,NY,z-2,z+3,DAL);for(const c of e<0?[171]:[221])cadre('x',c,z-2,z+3,NY+1,NY+7);
  for(let q=0;q<2;q++)for(let x=a;x<=b;x++){const c=[x,NY,z+q];put(...c,'ember_channel',{lit:false});plan.feux[i].push(c)}});

 // ---- aile des nuages
 for(let x=144;x<=158;x++)for(let z=126;z<=140;z++){for(let y=85;y<=NY;y++){air(x,y,z);D.add(kk(x,y,z))}put(x,84,z,DAL);put(x,85,z,'rift_cloud');put(x,86,z,'rift_cloud')}
 for(let y=84;y<NY;y++)for(let a=125;a<=141;a++)for(const x of[143,159])put(x,y,a,mur(x,y,a,84,96));for(let y=84;y<NY;y++)for(let x=143;x<=159;x++)for(const z of[125,141])put(x,y,z,mur(x,y,z,84,96));
 nuage(147,150,89,129,137);nuage(144,146,90,132,136);nuage(144,146,91,128,131);
 dig(139,143,NY+1,98,123,125);box(139,143,NY,NY,123,125,DAL);cadre('z',125,139,143,NY+1,98);
 // la tour : filet de nuages, corniches qui montent en tournant, plongeoir, alcove de la vasque
 for(let x=138;x<=166;x++)for(let z=102;z<=122;z++){put(x,71,z,'rift_cloud');put(x,72,z,'rift_cloud')}
 {const tour=[];for(let z=119;z>=103;z-=5)tour.push([139,z]);for(let x=143;x<=165;x+=5)tour.push([x,103]);for(let z=107;z<=121;z+=5)tour.push([165,z]);for(let x=161;x>=147;x-=5)tour.push([x,121]);
  box(138,146,NY,NY,120,122,DAL);box(138,146,NY-1,NY-1,121,122,SA);let y=NY;tour.forEach(([x,z],i)=>{if(i)y++;for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++){const X=x+a,Z=z+b;if(X<138||X>166||Z<102||Z>122)continue;put(X,y,Z,i%3==2?'rift_cloud':a||b?'polished_rift_slate':LA)}if(i%3!=2)for(const[a,b]of x==139?[[-1,0]]:x==165?[[1,0]]:z==103?[[0,-1]]:[[0,1]])if(!at(x+a,y-1,z+b))put(x+a,y-1,z+b,SA)});
  plan.nuages=[y];box(146,148,y,y,111,120,'brass_hull_plating');box(147,147,y,y,111,113,GR)}
 for(let i=0;i<20;i++)for(const z of[121,122]){const x=166-i,y=73+i;for(let q=73;q<y;q++)put(x,q,z,AR);st(x,y,z,'west');for(let q=y+1;q<y+4;q++)if(/pillar|stairs/.test(at(x,q,z)||''))air(x,q,z)}
 dig(167,176,85,90,106,114);box(167,176,84,84,106,114,DAL);box(167,176,91,92,105,115,'rift_slate_bricks');for(let y=84;y<=91;y++)for(let x=167;x<=177;x++){put(x,y,105,mur(x,y,105,84,94));put(x,y,115,mur(x,y,115,84,94));if(x==177)for(let z=105;z<=115;z++)put(x,y,z,mur(x,y,z,84,94))}
 box(162,166,93,93,103,117,'polished_rift_slate');for(let z=103;z<=117;z++)st(162,92,z,'east','crystal_sandstone_stairs','top');cadre('x',167,106,114,85,90);vasque(0,173,85,110);coffre(175,85,107,'south','temple');
 for(let i=0;i<8;i++)for(let x=173;x<=175;x++){const z=115+i,y=85+i;for(let q=y+1;q<y+5;q++){air(x,q,z);D.add(kk(x,q,z))}put(x,y-1,z,AR);st(x,y,z,'south');put(x,y+5,z,'rift_slate_bricks')}for(let i=0;i<8;i++)for(const x of[172,176])for(let q=84+i;q<90+i;q++)if(!D.has(kk(x,q,115+i)))put(x,q,115+i,'rift_slate_bricks');
 dig(173,175,NY+1,NY+4,122,123);box(173,175,NY,NY,122,123,DAL);cadre('z',123,173,175,NY+1,NY+4);porte('sortie_0',173,175,NY+1,NY+4,123,123,'brass_grate');

 // ---- aile des conduits
 const tuyau=(x,y,z)=>put(x,y,z,'rift_conduit_t2');
 // petit panneau : mur nord de la premiere salle, le courant va vers l'ouest
 box(150,161,93,98,145,145,'polished_rift_slate');for(let x=155;x<=162;x++)for(let y=93;y<=97;y++)air(x,y,146);for(let y=94;y<=96;y++)for(let x=156;x<=158;x++)air(x,y,145);box(155,161,93,97,144,144,LA);
 plan.tuyaux.push({nom:'petit',o:[158,94,145],a:'west',b:'up',w:3,h:3,entree:1,sorties:[1],source:[[159,95,145],[160,95,145]],lignes:[[155,154,153,152,151,150].map(x=>[x,95,145])]});
 for(const x of[150,151,152,153,154,155,159,160]){air(x,95,145);put(x,95,144,LA)}put(161,95,145,'ember_channel');
 dig(147,149,NY+1,NY+4,150,154);box(147,149,NY,NY,150,154,DAL);cadre('x',149,150,154,NY+1,NY+4);porte('conduits_1',149,149,NY+1,NY+4,150,154,'brass_grate');dig(141,145,NY+1,NY+5,159,160);box(141,145,NY,NY,159,160,DAL);cadre('z',160,141,145,NY+1,NY+5);lum(143,98,150,NY);
 // fosse, pont, grille
 for(let x=140;x<=166;x++)for(let z=168;z<=177;z++){for(let y=83;y<=NY;y++){air(x,y,z);D.add(kk(x,y,z))}put(x,82,z,'rift_cloud');put(x,81,z,'rift_cloud');put(x,80,z,DAL)}
 for(let y=80;y<NY;y++)for(let x=139;x<=167;x++)for(const z of[167,178])put(x,y,z,mur(x,y,z,80,96));for(let y=80;y<NY;y++)for(let z=167;z<=178;z++)for(const x of[139,167])put(x,y,z,mur(x,y,z,80,96));
 for(let i=0;i<9;i++)for(const x of[140,141]){const z=177-i,y=83+i;for(let q=83;q<y;q++)put(x,q,z,AR);st(x,y,z,'north')}box(140,141,NY,NY,168,168,DAL);
 porte('pont',151,155,NY,NY,168,177,'brass_grate',1);for(const x of[150,156])for(const z of[167,178]){box(x,x,NY+1,NY+2,z,z,SA);put(x,NY+3,z,GR)}
 for(let y=NY+1;y<=100;y++)for(let x=147;x<=159;x++)for(let z=182;z<=186;z++)if(x==147||x==159||z==182||y>97)put(x,y,z,y>97?'polished_rift_slate':mur(x,y,z,NY,102));
 for(let y=NY+1;y<=97;y++)for(let z=183;z<=186;z++)for(let x=148;x<=158;x++)air(x,y,z);cadre('z',182,151,155,NY+1,NY+4);porte('grille',151,155,NY+1,NY+4,182,182,'brass_grate');
 vasque(1,153,NY+1,185);coffre(149,NY+1,185,'east','temple');
 // grand panneau : mur est, trois sorties (feu en bas, grille au milieu, pont en haut)
 box(168,168,93,99,161,181,LA);for(let z=161;z<=167;z++)for(let y=93;y<=99;y++){air(166,y,z);put(167,y,z,'polished_rift_slate')}for(let z=162;z<=166;z++)for(let y=94;y<=98;y++)air(167,y,z);
 const L=[94,96,98].map(y=>{const c=[];for(let z=167;z<=180;z++){air(167,y,z);c.push([167,y,z])}return c});air(167,96,161);put(168,96,161,LA);box(166,166,93,93,161,167,'brass_grate_slab',{type:'bottom',waterlogged:false});
 plan.tuyaux.push({nom:'grand',o:[167,94,162],a:'south',b:'up',w:5,h:5,entree:2,sorties:[0,2,4],source:[[167,96,161]],lignes:L});put(167,96,160,'ember_channel');
 [['ember_channel',94],['brass_grate',96],['rift_slate_bricks',98]].forEach(([b,y])=>put(167,y,181,b));
 // retour vers la nef
 box(159,167,NY+1,98,182,186,'rift_slate_bricks');dig(159,176,NY+1,NY+4,184,186);box(159,177,NY,NY,183,187,DAL);box(168,177,NY+5,NY+6,183,187,'rift_slate_bricks');dig(174,176,NY+1,NY+4,171,186);for(let z=171;z<=186;z++)for(let y=NY;y<=NY+6;y++)for(let x=172;x<=178;x++)if(!D.has(kk(x,y,z))&&z>171)put(x,y,z,y==NY?DAL:'rift_slate_bricks');
 for(let y=NY+1;y<=NY+4;y++)for(let x=168;x<=177;x++)for(const z of[183,187])if(!D.has(kk(x,y,z)))put(x,y,z,'rift_slate_bricks');cadre('z',171,174,176,NY+1,NY+4);porte('sortie_1',174,176,NY+1,NY+4,171,171,'brass_grate');lum(172,NY+4,185,NY);

 // ---- aile des veilleurs
 const socle=(x,y,z,yaw,salle)=>{box(x-1,x+1,y,y,z-1,z+1,'polished_rift_slate');put(x,y,z,GR);plan.veilleurs.push({salle,p:[x,y+1,z],yaw})};
 const niche=(x,z0,dz)=>{for(let y=NY+1;y<=NY+7;y++)for(let i=-2;i<=2;i++)for(let k=0;k<=1;k++){const z=z0+dz*k;if(y<NY+7||Math.abs(i)<2){air(x+i,y,z);D.add(kk(x+i,y,z))}}for(let y=NY+1;y<=NY+8;y++)for(let i=-3;i<=3;i++)put(x+i,y,z0+dz*2,y==NY+7?LA:'cobbled_rift_slate');for(let i=-3;i<=3;i++)put(x+i,NY+8,z0,Math.abs(i)<1?GR:LA)};
 for(const x of[231,251]){niche(x,125,-1);socle(x,NY,125,0,'decor')}for(const x of[231,241,251]){niche(x,141,1);socle(x,NY,141,180,x==241?'veilleurs_1':'decor')}
 dig(239,243,NY+1,NY+5,123,125);box(239,243,NY,NY,123,125,DAL);cadre('z',125,239,243,NY+1,NY+5);cadre('z',123,239,243,NY+1,NY+5);porte('veilleurs_1',239,243,NY+1,NY+5,124,124,'engraved_brass');
 disc(241,NY,112,8,1,'rift_slate_bricks');for(let a=0;a<64;a++)put(Math.round(241+Math.cos(a/64*6.283)*7),NY,Math.round(112+Math.sin(a/64*6.283)*7),LA);
 for(const[x,z,w]of[[230,106,-45],[252,106,45],[230,118,-135],[252,118,135]])socle(x,NY+1,z,w,'veilleurs_2');
 box(237,245,NY+1,NY+1,102,105,'polished_rift_slate');for(let x=237;x<=245;x++)st(x,NY+1,106,'north');vasque(2,241,NY+2,103);coffre(245,NY+2,103,'west','temple');
 dig(217,225,NY+1,NY+4,109,111);dig(217,219,NY+1,NY+4,109,123);for(let y=NY;y<=NY+6;y++)for(let x=215;x<=225;x++)for(let z=107;z<=123;z++)if(!D.has(kk(x,y,z))&&(z<=113||x<=221)&&z<123)put(x,y,z,y==NY?DAL:'rift_slate_bricks');cadre('x',225,109,111,NY+1,NY+4);cadre('z',123,217,219,NY+1,NY+4);porte('sortie_2',217,219,NY+1,NY+4,123,123,'brass_grate');lum(221,NY+4,110,NY);

 // ---- aile du souffle
 tete(233,96,146,'s',3);for(let x=230;x<=236;x++)for(let z=149;z<=158;z++)if((x+z)%2==0)put(x,NY,z,'minecraft:coal_block');for(const x of[229,237])box(x,x,NY+1,NY+1,149,154,SA);box(229,229,NY+1,NY+1,150,153,null);box(237,237,NY+1,NY+1,150,153,null);
 plan.souffles.push({nom:'petit',bouche:[233,NY+4,149],b:[230,149,236,158],y:NY+1,h:9,piliers:[]});
 dig(240,241,NY+1,NY+5,149,154);box(240,241,NY,NY,149,154,DAL);cadre('x',240,149,154,NY+1,NY+5);
 tete(249,98,186,'n',6);box(242,256,NY+1,NY+2,184,188,'rift_slate_bricks');const pil=[[245,156],[253,163],[246,169],[252,175]];for(const[x,z]of pil){box(x-1,x+1,NY+1,NY+9,z-1,z+1,'cobbled_rift_slate');box(x-1,x+1,NY+1,NY+1,z-1,z+1,'polished_rift_slate');box(x-1,x+1,NY+7,NY+7,z-1,z+1,LA);put(x,NY+10,z,GR)}
 for(let x=242;x<=256;x++)for(let z=154;z<=181;z++)if(vn(x/2.5,z/2.5,47)>.62)put(x,NY,z,'minecraft:coal_block');
 plan.souffles.push({nom:'grand',bouche:[249,NY+5,181],b:[242,151,256,181],y:NY+1,h:10,piliers:pil.map(([x,z])=>[x-1,z-1,x+1,z+1])});
 vasque(3,254,NY+1,181);coffre(255,NY+1,178,'west','temple');
 dig(216,241,NY+1,NY+4,179,181);dig(216,218,NY+1,NY+4,171,181);for(let y=NY;y<=NY+6;y++)for(let x=214;x<=241;x++)for(let z=172;z<=183;z++)if(!D.has(kk(x,y,z))&&(z>=177||x<=220))put(x,y,z,y==NY?DAL:'rift_slate_bricks');cadre('x',241,179,181,NY+1,NY+4);cadre('z',171,216,218,NY+1,NY+4);porte('sortie_3',216,218,NY+1,NY+4,171,171,'brass_grate');lum(226,NY+4,180,NY);

 // ---- descente
 for(let y=NY+1;y<=NY+8;y++)for(let x=203;x<=211;x++)put(x,y,171,y==NY+8||x<205||x>209?(y%3==0?LA:SA):'rift_slate_bricks');for(const x of[204,210])put(x,NY+6,171,'ember_channel');
 for(let i=0;i<=13;i++)for(let x=203;x<=211;x++){const z=172+i,y=NY-Math.max(0,i-0);if(x<205||x>209){for(let q=y-1;q<=y+7;q++)if(!D.has(kk(x,q,z)))put(x,q,z,mur(x,q,z,y-1,y+20));continue}for(let q=y+1;q<=y+6;q++){air(x,q,z);D.add(kk(x,q,z))}put(x,y+7,z,'rift_slate_bricks');put(x,y-1,z,AR);i?st(x,y,z,'north'):put(x,y,z,DAL)}
 for(let y=78;y<=87;y++)for(let z=185;z<=192;z++)for(let x=204;x<=211;x++){const inn=x>=205&&x<=209&&z<=190&&y>79&&y<86;if(inn){air(x,y,z);D.add(kk(x,y,z))}else if(!D.has(kk(x,y,z)))put(x,y,z,y<=79?DAL:'rift_slate_bricks')}dig(204,204,80,84,186,190);
 dig(205,209,NY+1,NY+6,171,171);cadre('z',171,205,209,NY+1,NY+6,GR);porte('descente',205,209,NY+1,NY+6,171,171,'engraved_brass');
 // premier palier : souffle
 tete(179,84,183,'e',3);{const P=[[197,180],[192,187],[186,181]];for(const[x,z]of P){box(x-1,x+1,80,88,z-1,z+1,'cobbled_rift_slate');box(x-1,x+1,86,86,z-1,z+1,LA)}box(184,184,80,88,186,190,'cobbled_rift_slate');
  plan.souffles.push({nom:'descente',bouche:[182,83,183],b:[182,177,203,190],y:80,h:8,piliers:[...P.map(([x,z])=>[x-1,z-1,x+1,z+1]),[184,186,184,190]]})}
 dig(179,183,77,79,186,190);
 // deuxieme : nuages
 for(let x=178;x<=189;x++)for(let z=178;z<=190;z++){put(x,65,z,'rift_cloud');put(x,66,z,'rift_cloud')}for(let i=0;i<8;i++)for(const x of[178,179]){const z=189-i,y=67+i;for(let q=67;q<y;q++)put(x,q,z,AR);st(x,y,z,'north')}box(178,180,74,74,179,181,DAL);
 dig(190,191,71,75,181,188);box(190,191,70,70,181,188,DAL);cadre('x',190,181,188,71,75);
 for(let y=55;y<=77;y++)for(let z=179;z<=190;z++)for(let x=192;x<=199;x++){const inn=x<=197&&z>=181&&z<=188;if(y<64)continue;if(inn&&y<=75){air(x,y,z);D.add(kk(x,y,z))}else if(!D.has(kk(x,y,z)))put(x,y,z,mur(x,y,z,50,80))}nuage(192,197,55,181,188,0);nuage(192,197,56,181,188,0);
 // troisieme : deux veilleurs
 socle(208,55,180,90,'descente');socle(208,55,187,90,'descente');box(198,214,54,54,183,184,LA);
 dig(198,202,55,59,173,176);box(198,202,54,54,173,176,DAL);cadre('z',176,198,202,55,59);porte('coeur',198,202,55,59,175,175,'engraved_brass');
 for(let i=0;i<8;i++)for(let x=196;x<=204;x++){const z=172-i,y=54-i;if(x<198||x>202){for(let q=y-1;q<=y+7;q++)if(!D.has(kk(x,q,z)))put(x,q,z,mur(x,q,z,y-1,y+20));continue}for(let q=y+1;q<=y+6;q++){air(x,q,z);D.add(kk(x,q,z))}put(x,y+7,z,'rift_slate_bricks');put(x,y-1,z,AR);st(x,y,z,'south')}

 // ---- chambre du coeur, ouverte sur le vide
 for(let x=CX-27;x<=CX+27;x++)for(let z=114;z<=174;z++)for(let y=0;y<=77;y++){const q=Math.hypot((x-CX)/22,(z-144)/22),k=y>54?1-((y-54)/22)**3*.4:1+(54-y)*.008+(vn(x/4+z/4,y/4,48)-.5)*.1;if(D.has(kk(x,y,z)))continue;if(q<k&&y<=75){air(x,y,z);if(y>8)D.add(kk(x,y,z))}else if(q<k+.14&&y>18&&at(x,y,z))put(x,y,z,y%9==0?SA:vn(x/3-z/3,y/3,49)>.6?'cobbled_rift_slate':'cobbled_riftstone')}
 disc(CX,KY,144,11,1,DAL);for(let a=0;a<90;a++)put(Math.round(CX+Math.cos(a/90*6.283)*9),KY,Math.round(144+Math.sin(a/90*6.283)*9),LA);disc(CX,KY-1,144,10,1,'rift_slate_bricks');disc(CX,KY-2,144,8,1,'rift_slate_bricks');disc(CX,KY-3,144,5,1,LA);disc(CX,KY-5,144,2,2,GR);
 for(const[i,j]of[[-8,-6],[8,-6],[-8,6],[8,6]]){put(CX+i,KY+1,144+j,GR);chain(CX+i,KY+2,72,144+j);for(let y=60;y<78;y++)if(at(CX+i,y,144+j)&&!/chain/.test(at(CX+i,y,144+j)))break;else put(CX+i,y,144+j,'minecraft:chain',{axis:'y',waterlogged:false})}
 disc(CX,KY+1,144,2,1,'polished_rift_slate');put(CX,KY+2,144,'heart_plinth',{heart:true});plan.socle=[CX,KY+2,144];for(const[i,j]of[[-2,0],[2,0],[0,-2],[0,2]]){put(CX+i,KY+1,144+j,'ember_channel',{lit:false})}
 // pont sud, pont nord
 for(let z=153;z<=166;z++)for(let x=198;x<=202;x++){put(x,KY,z,x==198||x==202?SA:DAL);if(z%3==0)put(x,KY-1,z,SA)}for(let z=164;z<=166;z++)for(let y=KY+1;y<=KY+6;y++)for(let x=198;x<=202;x++){air(x,y,z);D.add(kk(x,y,z))}
 for(let z=118;z<=135;z++)for(let x=194;x<=198;x++)put(x,KY,z,x==194||x==198?SA:DAL);dig(194,198,KY+1,KY+5,117,124);for(let y=KY-1;y<=KY+7;y++)for(let x=192;x<=200;x++)for(let z=117;z<=121;z++)if(!D.has(kk(x,y,z)))put(x,y,z,'rift_slate_bricks');cadre('z',121,194,198,KY+1,KY+5);porte('cheminee',194,198,KY+1,KY+5,120,120,'engraved_brass');
 for(const[x,z,w]of[[188,137,-45],[204,137,45],[188,151,-135],[205,150,135]])socle(x,KY,z,w,'coeur');
 // filet de nuages et marches de nuages pour remonter
 for(let x=CX-21;x<=CX+21;x++)for(let z=123;z<=165;z++){const q=Math.hypot(x-CX,z-144);if(q<21&&!at(x,22,z))put(x,22,z,'rift_cloud');if(q<17&&!at(x,21,z)&&vn(x/5,z/5,50)>.35)put(x,21,z,'rift_cloud')}
 for(let i=0;i<23;i++){const a=1.33-(22-i)*.4,x=Math.round(CX+Math.cos(a)*15.5),z=Math.round(144+Math.sin(a)*15.5);nuage(x-1,x+1,23+i,z-1,z+1,i<22?1:0)}
 // ---- cheminee : escalier autour d'un fut ou le feu remonte
 const QZ=112,S=150;plan.fut=[];for(let y=KY-1;y<=S+14;y++)for(let x=CX-10;x<=CX+10;x++)for(let z=QZ-10;z<=QZ+10;z++){const q=Math.hypot(x-CX,z-QZ);if(D.has(kk(x,y,z)))continue;if(y<=KY)q<=9&&put(x,y,z,DAL);else if(q<=7.2){air(x,y,z);if(y<S)D.add(kk(x,y,z))}else if(q<=9.2&&y<=S)put(x,y,z,y%12==0?LA:mur(x,y,z,KY,S+30));else if(y>S&&q<=10)air(x,y,z)}
 for(let y=KY+1;y<=S;y++)for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++){if(i&&j){put(CX+i,y,QZ+j,'riftstone_pillar',{axis:'y'});continue}if(i||j)put(CX+i,y,QZ+j,y%4==0?LA:'ember_channel',y%4==0?undefined:{lit:false});else put(CX,y,QZ,LA);if((i||j)&&y%4)plan.fut.push([CX+i,y,QZ+j])}
 const tour0=Math.PI/2,rise=9;for(let x=CX-8;x<=CX+8;x++)for(let z=QZ-8;z<=QZ+8;z++){const q=Math.hypot(x-CX,z-QZ);if(q<1.6||q>7.3)continue;let a=(Math.atan2(z-QZ,x-CX)-tour0)/(2*Math.PI);if(a<0)a++;for(let t=0;t<13;t++){const v=KY+1+(a+t)*rise,h=Math.round(v*2)/2;if(h>S+1)break;const y=Math.ceil(h)-1;if(y<=KY)continue;const demi=h%1!=0;if(Math.abs(x-CX)<=1&&Math.abs(z-QZ)<=1)continue;demi?sl(x,y,z,'rift_slate_brick_slab'):put(x,y,z,'rift_slate_bricks')}}
 for(let y=KY+8;y<S-4;y+=9)for(const[i,j]of[[-7,-3],[7,3]])put(CX+i+Math.sign(i),y,QZ+j,'crystal_dungeon_lamp');
 // ---- belvedere
 for(let x=CX-14;x<=CX+14;x++)for(let z=QZ-22;z<=QZ+12;z++){const q=Math.min(Math.hypot(x-CX,z-QZ)-1,Math.hypot(x-CX,z-QZ+11)),b=11+vn(x/4,z/4,51)*2;if(q>b)continue;for(let y=S+1;y<S+16;y++)if(!(Math.hypot(x-CX,z-QZ)<=7.2&&y<=S))air(x,y,z);if(Math.hypot(x-CX,z-QZ)<=7.2)continue;for(let y=S;y>S-30;y--){if(y<S-3&&at(x,y,z)&&/stone|dirt|slate/.test(at(x,y,z)))break;if(D.has(kk(x,y,z)))break;put(x,y,z,y==S?(q>b-2?'rift_grass_block':DAL):y>S-3?'rift_slate_bricks':'riftstone')}}
 for(const[a,h]of[[.2,7],[1,4],[1.8,7],[2.6,2],[3.5,6],[4.4,7],[5.2,3]]){const x=Math.round(CX+Math.cos(a+2.9)*9.5),z=Math.round(QZ-8+Math.sin(a+2.9)*10.5);if(Math.hypot(x-CX,z-QZ)<9)continue;put(x,S+1,z,'polished_rift_slate');for(let q=2;q<=h;q++)put(x,S+q,z,'riftstone_pillar',{axis:'y'});if(h>6)put(x,S+h+1,z,SA)}
 plan.sommet=[];box(CX-2,CX+2,S+1,S+1,QZ-14,QZ-10,'polished_rift_slate');box(CX-1,CX+1,S+2,S+2,QZ-13,QZ-11,LA);for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++){put(CX+i,S+3,QZ-12+j,'ember_channel',{lit:false});plan.sommet.push([CX+i,S+3,QZ-12+j])}
 plan.belvedere=[CX,S+1,QZ-9];plan.entree=[CX,PY+1,FZ+4];plan.nef=[CX,NY+1,158];
 plan.D=D;return plan};
