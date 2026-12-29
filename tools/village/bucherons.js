// Site de coupe du bois, en ruine, au bord de l'etang du nord-ouest (demande de Luc, 29 decembre 2026) : scierie a roue sur le ruisseau, parc a grumes,
// glissoire, grue, cabane, souches. Pose apres toute la ville avec son propre tirage : aucun autre bloc de la ville ne bouge. Simple decor, pas un quartier.
'use strict';
module.exports=function bucherons({g,top,ship,coupe,doux}){const{Kit}=require('./kit.js'),k=new Kit(g,1977);k.top=top;const R=require('./ruine.js')(k);
 const dans=(x,z)=>((x-44)/19)**2+((z-19)/20)**2<1&&!ship(x,z),libre=(x,z)=>!k.is(x,k.gy(x,z)+1,z)||/grass$|flower/.test(k.is(x,k.gy(x,z)+1,z));
 // les arbres de la pente ont ete abattus : une souche a la place de chacun
 const souches=[];for(let x=26;x<64;x++)for(let z=0;z<40;z++)if(dans(x,z)&&/_log$/.test(k.is(x,k.gy(x,z)+1,z)||''))souches.push([x,z,k.is(x,k.gy(x,z)+1,z)]);
 coupe(dans);doux(41,26,6,10,.7);
 for(let x=26;x<48;x++)for(let z=0;z<40;z++)if(k.gy(x,z)>0)for(let y=k.gy(x,z)+1;y<k.gy(x,z)+4;y++)if(/grass$|flower/.test(k.is(x,y,z)||''))k.air(x,y,z);
 const pave=['small_riftstone_bricks','cobbled_riftstone','mossy_riftstone','riftstone','rift_dirt'],F=42,X0=28,X1=38,Z0=2,Z1=14,CX=33;
 // ---- halle de la scierie
 for(let x=X0;x<=X1;x++)for(let z=Z0;z<=Z1;z++){const e=x==X0||x==X1||z==Z0||z==Z1,t=k.gy(x,z);for(let y=F+1;y<F+17;y++)k.air(x,y,z);for(let y=Math.min(t,F-1);y<F;y++)k.put(x,y,z,['small_riftstone_bricks','cobbled_riftstone','mossy_riftstone']);
  k.put(x,F,z,e?['small_riftstone_bricks','cobbled_riftstone','mossy_riftstone']:k.vn(x/2,z/2)>.7?'mist_planks':'dusk_planks')}
 // mur de soutenement cote pente
 for(let z=Z0-1;z<=Z1+1;z++){const t=Math.min(F+4,k.gy(X1+1,z));for(let y=F;y<=Math.max(t,F+1);y++)k.put(X1,Math.min(y,t+1),z<Z0?Z0:z>Z1?Z1:z,['small_riftstone_bricks','mossy_riftstone'])}
 for(const z of[2,6,10,14]){for(const x of[X0,X1])for(let y=F+1;y<=F+5;y++)k.lg(x,y,z,'dusk_log');for(let x=X0;x<=X1;x++)k.lg(x,F+6,z,'dusk_log','x');for(let y=F+7;y<=F+11;y++)k.lg(CX,y,z,'dusk_log');for(const s of[-1,1]){k.st(CX+s*4,F+5,z,'dusk_stairs',s<0?'west':'east','top')}}
 for(const x of[X0,X1])for(let z=Z0;z<=Z1;z++)k.lg(x,F+6,z,'dusk_log','z');
 // murs : bardage bas a l'ouest, haut au nord
 for(let z=Z0+1;z<Z1;z++)if((z-2)%4){for(let y=F+1;y<F+6;y++)if(y<F+3||k.vn(z/2,y/2)>.55)k.put(X0,y,z,k.vn(z/3,y)>.5?'mist_planks':'rift_planks')}
 for(let x=X0+1;x<X1;x++)for(let y=F+1;y<F+12;y++)if(Math.abs(x-CX)<=F+12-y&&!k.is(x,y,Z0))k.put(x,y,Z0,y==F+3&&Math.abs(x-CX)%3==1?'rift_glass_pane':k.vn(x/2,y/2+9)>.5?'mist_planks':'rift_planks',y==F+3&&Math.abs(x-CX)%3==1?{}:undefined);
 // toit
 for(let z=Z0-1;z<=Z1+1;z++)for(let q=0;q<=6;q++){const ed=z<Z0||z>Z1,n=ed?'dusk':'mist',y=F+6+q;if(q==6){k.put(CX,y-1+1,z,n+'_planks');k.sl(CX,y+1,z,n+'_slab');continue}k.st(X0-1+q,y,z,n+'_stairs','east');k.st(X1+1-q,y,z,n+'_stairs','west');if(q&&ed){k.st(X0-1+q,y-1,z,n+'_stairs','west','top');k.st(X1+1-q,y-1,z,n+'_stairs','east','top')}}
 // ---- ligne de sciage : bati, grume engagee, lame dans son cadre, planches
 for(let z=4;z<=13;z++){for(const x of[CX-1,CX+1])k.lg(x,F+1,z,'dusk_wood','z');if(z<9)k.lg(CX,F+2,z,'rift_log','z');else if(z>9)k.sl(CX,F+1,z,'rift_slab','top')}
 for(let z=4;z<9;z++)k.lg(CX,F+1,z,'dusk_wood','z');for(let z=11;z<14;z++)k.sl(CX,F+2,z,'rift_slab');
 k.put(CX,F+1,9,'minecraft:stonecutter',{facing:'east'});k.put(CX,F+1,10,'minecraft:stonecutter',{facing:'east'});
 for(const x of[CX-2,CX+2])for(let y=F+1;y<=F+5;y++)k.lg(x,y,9,'dusk_log');for(let x=CX-1;x<=CX+1;x++)k.lg(x,F+5,9,'dusk_wood','x');for(let y=F+2;y<F+5;y++)k.put(CX,y,9,'minecraft:iron_bars',{});
 // piles de planches et etabli
 for(let z=4;z<8;z++)for(let x=36;x<38;x++)for(let y=0;y<(z<6?3:2);y++)k.put(x,F+1+y,z,['rift_planks','rift_planks','mist_planks']);k.sl(36,F+4,4,'rift_slab');k.put(37,F+1,12,'minecraft:crafting_table');k.put(36,F+1,13,'minecraft:grindstone',{face:'floor',facing:'north'});k.put(37,F+1,13,'minecraft:barrel',{facing:'up',open:false});
 // ---- roue a aubes sur le ruisseau et son arbre
 const WX=22,WY=44,WZ=8,H=5;for(let a=-H;a<=H;a++)for(let v=-H;v<=H;v++){const q=Math.hypot(a,v),y=WY+v,z=WZ+a;if(q>5.45)continue;const casse=a<-1&&v>1&&q>2;
  for(const x of[WX,WX+2])if(q>4.4&&!casse)k.lg(x,y,z,'dusk_wood',Math.abs(v)>Math.abs(a)?'z':'y');else if(q<=4.4&&(a==0||v==0||Math.abs(a)==Math.abs(v))&&!(casse&&q>3))k.put(x,y,z,'dusk_planks');
  if(q>3.6&&(Math.abs(a)+Math.abs(v))%2&&!casse)k.put(WX+1,y,z,'mist_planks')}
 for(let x=WX-3;x<=30;x++)k.lg(x,WY,WZ,'dusk_wood','x');for(let y=k.gy(WX-3,WZ)+1;y<WY;y++)k.lg(WX-3,y,WZ,'dusk_log');k.put(WX-3,WY,WZ,'brass_hull_plating');
 for(let a=-2;a<=2;a++)for(let v=-2;v<=2;v++){const q=Math.hypot(a,v);if(q<2.4&&(q>1.5||!a||!v)&&WY+v>F)k.put(30,WY+v,WZ+a,q>1.5?'brass_hull_plating':'dusk_planks')}
 // ---- rampe vers le parc
 for(let x=31;x<=35;x++)for(let q=0;q<5;q++){const z=Z1+1+q,y=F-q>>0;if(y<=k.gy(x,z))break;k.st(x,y,z,'dusk_stairs','north');for(let v=y-1;v>k.gy(x,z);v--)k.lg(x,v,z,x==31||x==35?'dusk_log':'dusk_wood')}
 // ---- piles de grumes
 const pile=(x,z,ax,L,n,trou)=>{const hs=[];for(let i=0;i<n;i++)for(let a=0;a<L;a++)hs.push(k.gy(ax=='x'?x+a:x+i,ax=='x'?z+i:z+a));hs.sort((a,b)=>a-b);const y0=hs[hs.length>>2];for(let i=-1;i<=n;i++)for(let a=-1;a<=L;a++){const X=ax=='x'?x+a:x+i,Z=ax=='x'?z+i:z+a,e=i<0||a<0||i==n||a==L,t=k.gy(X,Z);if(!e||t>y0+1)k.level(X,Z,e?y0+1:y0,e?'rift_grass_block':'rift_dirt')}
  for(let r=0;r<n;r++)for(let i=0;i<n-r;i++){if(trou&&trou(r,i))continue;const b=k.pick(['rift_log','rift_log','mist_log','dusk_log']),d=k.ri(0,1);for(let a=d;a<L-k.ri(0,1);a++)k.lg(ax=='x'?x+a:x+i+(r>>1),y0+1+r,ax=='x'?z+i+(r>>1):z+a,b,ax)}};
 pile(42,17,'z',7,4);pile(36,28,'z',6,3,(r,i)=>r>0&&i==0);
 // grumes a la derive, une echouee
 for(const[x,z,ax,L,b]of[[26,22,'x',5,'mist_log'],[29,24,'x',4,'dusk_log'],[28,27,'z',4,'mist_log'],[31,19,'z',3,'rift_log'],[22,30,'x',5,'dusk_log'],[31,27,'x',3,'mist_log'],[19,24,'z',4,'mist_log']])for(let a=0;a<L;a++){const X=ax=='x'?x+a:x,Z=ax=='x'?z:z+a;if(/water$/.test(k.is(X,39,Z)||''))k.lg(X,39,Z,b,ax)}
 // ---- glissoire a grumes, rompue au milieu
 {const z=26,A=40,B=58,ya=k.gy(A,z)+2,yb=k.gy(B,z)+1;for(let x=A;x<=B;x++){const y=Math.round(ya+(yb-ya)*(x-A)/(B-A)),c=x>46&&x<50;if(c)continue;for(let b=-1;b<=1;b++){for(let v=k.gy(x,z+b)+1;v<y+3;v++)if(/grass$|flower/.test(k.is(x,v,z+b)||''))k.air(x,v,z+b);if(k.gy(x,z+b)<y||!b)k.put(x,y,z+b,b?'dusk_wood':'rift_planks',b?{axis:'x'}:undefined);if(b)k.sl(x,y+1,z+b,'dusk_slab')}
   if((x-A)%4==0||x==46||x==50)for(const b of[-1,1])for(let v=k.gy(x,z+b)+1;v<y;v++)k.lg(x,v,z+b,'dusk_log')}
  for(let x=54;x<57;x++){const y=Math.round(ya+(yb-ya)*(55-A)/(B-A));if(!k.is(x,y+1,z))k.lg(x,y+1,z,'rift_log','x')}for(const[x,b,ax]of[[47,-1,'x'],[48,1,'z'],[49,0,'x']])k.lg(x,k.gy(x,z+b)+1,z+b,'dusk_log',ax)}
 // ---- grue du parc, une grume encore au bout de sa chaine
 {const x=36,z=21,y=k.gy(x,z);for(let v=1;v<=9;v++)k.lg(x,y+v,z,'dusk_log');for(const[a,b]of[[1,0],[0,1],[0,-1]]){k.st(x+a,y+1,z+b,'dusk_stairs',a?'west':b>0?'north':'south')}for(let a=-7;a<=2;a++)k.lg(x+a,y+9,z,'dusk_wood','x');k.st(x-1,y+8,z,'dusk_stairs','east','top');k.put(x+2,y+8,z,'cobbled_riftstone');for(let v=8;v>4;v--)k.put(x-6,y+v,z,'minecraft:chain',{axis:'y'});for(let b=-2;b<=2;b++)k.lg(x-6,y+4,z+b,'rift_log','z')}
 // ---- cabane des bucherons
 const h=k.house({shutter:'dusk',x:38,z:33,L:9,W:7,ridge:'x',floors:1,wall:'rift_planks',ground:'rift_planks',roof:'mist',trim:'dusk',door:{side:'b0',at:4},chimney:1,steep:1});
 // ---- chemins
 k.path([[33,19],[37,24],[41,29],[47,31],[55,32],[63,31]],1.7,pave,.35);k.path([[42,30],[42,32]],1.2,pave,.3);
 // chariot charge
 {const x=50,z=29,y=k.gy(x,z)+1;for(let a=0;a<5;a++)for(let b=0;b<3;b++){for(let v=0;v<4;v++)k.air(x+a,y+v,z+b);if(k.gy(x+a,z+b)>=y)k.level(x+a,z+b,y-1);k.sl(x+a,y,z+b,'dusk_slab','top');if(a<4&&b!=1||a==1)k.lg(x+a,y+1,z+b,'rift_log','x')}for(const a of[0,3])for(const b of[-1,3]){for(let v=0;v<2;v++)k.air(x+a,y+v,z+b);k.put(x+a,y-1,z+b,'rift_dirt');k.put(x+a,y,z+b,'minecraft:grindstone',{face:'floor',facing:'east'})}}
 // ---- souches, troncs couches, jeunes arbres epargnes
 for(const[x,z,b]of souches)if(libre(x,z))k.lg(x,k.gy(x,z)+1,z,b);
 const pris=(x,z,r=1)=>{for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){const n=k.is(x+a,k.gy(x+a,z+b)+1,z+b);if(n&&!/grass$|flower/.test(n)||!/grass_block|rift_dirt/.test(k.is(x+a,k.gy(x+a,z+b),z+b)||''))return true}return false};
 let n=0;for(let t=0;t<900&&n<34;t++){const x=k.ri(40,61),z=k.ri(1,36);if(!dans(x,z)||pris(x,z))continue;const b=k.pick(['rift_log','rift_log','mist_log']),y=k.gy(x,z)+1,gros=k.ch(.25)&&!pris(x,z,2)&&k.gy(x+1,z)==y-1&&k.gy(x,z+1)==y-1&&k.gy(x+1,z+1)==y-1;for(const[a,c]of gros?[[0,0],[1,0],[0,1],[1,1]]:[[0,0]])k.lg(x+a,y,z+c,b);if(k.ch(.3))k.put(x,y+1,z,k.ch(.5)?'rift_moss_carpet':'glow_mushroom',undefined);n++}
 const couche=(x,z,L,b)=>{let y=0;for(let a=0;a<L;a++)y=Math.max(y,k.gy(x,z+a)+1);if(!k.is(x,k.gy(x,z-2)+1,z-2))k.lg(x,k.gy(x,z-2)+1,z-2,b+'_log');for(let a=0;a<L;a++){for(let v=k.gy(x,z+a)+1;v<y;v++)k.put(x,v,z+a,'rift_dirt');k.lg(x,y,z+a,b+'_log','z')}for(let i=-3;i<=3;i++)for(let v=0;v<=3;v++)for(let c=-3;c<=3;c++)if(Math.hypot(i,v*1.1,c)+k.r()*.8<3.2&&y+v>k.gy(x+i,z+L+c))k.leaf(x+i,y+v,z+L+c,b)};
 couche(54,9,7,'rift');couche(47,10,6,'mist');
 for(const[x,z,b,H,r]of[[60,6,'rift',9,4],[50,2,'mist',8,3],[62,20,'rift',7,3],[42,3,'rift',8,4],[58,37,'mist',7,3]])if(!ship(x,z)&&!pris(x,z))k.tree(x,z,b,H,r,{hang:.1});
 // ---- ruine
 R.bite(37,51,4,4.2,{frame:.75,deb:.2,min:F+4});R.bite(29,49,12,2.8,{frame:.7,deb:.15,min:F+4});R.bite(45,h.ye+4,38,3,{frame:.6,min:h.y0+2});R.wear([37,h.y0,32,47,h.ye+8,40],{});R.green([X0,F-3,Z0,X1,F+12,Z1],.45);R.green([37,h.y0-1,32,47,h.ye+8,40],.45);R.fall(19,30,0,62,75,41);
 // ---- lumieres
 for(const[x,z]of[[31,2.5],[35,6],[30,10],[36,10],[33,14],[31,14]])k.lan(x,F+5,Math.ceil(z)==3?6:z,true);k.lan(31,43,3);k.lan(37,44,12);k.lan(36,k.gy(36,22)+3,22,false);k.lan(42,h.ye-1,36,true);if(!k.is(42,h.ye,36))k.lg(42,h.ye,36,'dusk_wood','z');
 for(const[x,z,f]of[[38,19,'south'],[40,29,'west'],[48,33,'north'],[56,30,'south'],[36,37,'north'],[52,20,'west'],[45,9,'south'],[27,18,'west'],[36,25,'west'],[41,24,'north'],[58,14,'west']])k.lamp(x,z,f);
 k.grass((x,z)=>dans(x,z)&&x>38,.22);return{k,souches:souches.length+n}};
