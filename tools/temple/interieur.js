// Interior of the temple, redone on 27 December 2026 after the team's first try. Everything is laid on a grid of eight blocks: pilasters
// and pillars on the lines (multiples of 8), doors, braziers and statues in the middle of the bays. The axis of the temple is x = 196.
// The four wings are large rooms seen at a glance from their door, the brazier at the back, in an apse.
// Heights tuned to The Rift's gravity: jump 1.87 blocks; fall onto a cloud of 6 / 9 / 13 / 17 / 24 blocks -> bounce of 4.5 / 6.1 / 7.7 / 9.5 / 12.
'use strict';
module.exports=function interieur(m,data){const{put:pose,at,air,vn,r,CX,FZ,GY}=m,PY=GY+9,NY=GY-4,TY=NY-17,KY=62,HZ=140,SX=832,SZ=768;
 const poses=new Set(),put=(x,y,z,...q)=>{poses.add((y*SZ+z)*SX+x);pose(x,y,z,...q)},box=(x0,x1,y0,y1,z0,z1,q,p)=>{for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++)put(x,y,z,q,p)};
 const SA='crystal_sandstone',LA='brass_hull_plating',GR='engraved_brass',PO='polished_rift_slate',BQ='rift_slate_bricks',VI='riftstone_bricks',LP='crystal_dungeon_lamp';
 const plan={portes:{},vasques:[],feux:[[],[],[],[]],veilleurs:[],souffles:[],salles:[],coffres:[],foyer:[],nuages:[],relais:[],courants:[],feuxNuages:[],sceaux:[],braises:[],temoins:[],ponts:[],flambeaux:[],sources:[]};
 const brasero=(l,x,y,z)=>{put(x,y,z,'ember_brazier',{lit:false});plan[l].push([x,y,z])};
 // Dressing: the rooms are traced with the first blocks, then each one takes the block of the temple's family that suits its place
 // (floor, ceiling, wall, foot or head of a pillar). What is not placed here (mountain, facade) does not change. Sculpted brass: always alone, never in a line nor in a sheet (asked by the team).
 const habille=()=>{const nom=(x,y,z)=>at(x,y,z)||'',neuf=[],L=(x,y,z)=>at(x,y,z)=='therift:'+LA,
   // brass: plate as soon as a visible face is two blocks wide and high, otherwise a band in the direction of the line
   laiton=(x,y,z)=>{const pl=(u,v,w)=>{for(const a of[-1,1])for(const b of[-1,1]){const c=[[0,0],[a,0],[0,b],[a,b]].map(([i,j])=>[x+u[0]*i+v[0]*j,y+u[1]*i+v[1]*j,z+u[2]*i+v[2]*j]);if(c.every(p=>L(...p))&&[-1,1].some(e=>c.every(p=>vide(p[0]+w[0]*e,p[1]+w[1]*e,p[2]+w[2]*e))))return true}return false},X=[1,0,0],Y=[0,1,0],Z=[0,0,1];
    const zf=vide(x,y,z+1)||vide(x,y,z-1),xf=vide(x+1,y,z)||vide(x-1,y,z),h=L(x+1,y,z)||L(x-1,y,z),d=L(x,y,z+1)||L(x,y,z-1),v=L(x,y+1,z)||L(x,y-1,z);
    if(v&&(zf&&h||xf&&d)||(zf||xf?(!zf||pl(X,Y,Z))&&(!xf||pl(Z,Y,X)):pl(X,Z,Y)))return['temple_brass_plate',{}];
    return['temple_brass_trim',{axis:v&&!(zf&&h)&&!(xf&&!zf&&d)?'y':zf||xf?(zf?'x':'z'):d&&!h?'z':'x'}]},
   seul=(x,y,z)=>![[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1],[1,0,1],[1,0,-1],[-1,0,1],[-1,0,-1]].some(([a,b,c])=>at(x+a,y+b,z+c)=='therift:'+GR),court=n=>n.replace('therift:','');
  for(const k of poses){const x=k%m.SX,y=Math.floor(k/m.SX/m.SZ),z=Math.floor(k/m.SX)%m.SZ,n=court(nom(x,y,z));if(!n)continue;const haut=vide(x,y+1,z),bas=vide(x,y-1,z),cote=vide(x+1,y,z)||vide(x-1,y,z)||vide(x,y,z+1)||vide(x,y,z-1),sol=haut&&!cote,plafond=bas&&!cote&&!haut,sur=court(nom(x,y+1,z));let q=null,p=m.props(x,y,z)||{};
   const t=/^(crystal_sandstone|polished_rift_slate|rift_slate_brick|brass_hull_plating)_(slab|stairs|wall)$/.exec(n);
   if(t)q=(t[1]=='brass_hull_plating'?'temple_brass_trim_':'temple_stone_')+t[2];
   else if(n==SA)q=sol?'temple_paving':'temple_stone';else if(n==LA)[q,p]=laiton(x,y,z);else if(n==GR)q=sol?'temple_medallion':seul(x,y,z)?'temple_carved_brass':'temple_brass_plate';else if(n==LP)q='temple_lamp';else if(n=='rift_glass')q='temple_glass';
   else if(n=='riftstone_pillar')q=sur!='riftstone_pillar'?'temple_pillar_capital':'temple_pillar';
   else if(n==PO)q=sol?'temple_tiles':plafond?'temple_ceiling':sur=='riftstone_pillar'||sur==LA&&court(nom(x,y+2,z))=='riftstone_pillar'?'temple_pillar_base':'temple_stone';
   else if(n==BQ||n==VI)q=sol?'temple_tiles':plafond?'temple_ceiling':'temple_bricks';else if(n=='mossy_riftstone')q=sol?'temple_tiles':'mossy_temple_bricks';else if(n=='cobbled_rift_slate')q=sol?'temple_tiles':'cracked_temple_bricks';
   if(q)neuf.push([x,y,z,q,/_capital$|_base$/.test(q)?{}:q=='temple_pillar'||q=='temple_brass_trim'||t?p:{}])}
  for(const c of neuf)pose(...c)};
 const D=new Set(),kk=(x,y,z)=>(y*SZ+z)*SX+x,vide=(x,y,z)=>D.has(kk(x,y,z)),cr=(x,y,z)=>{air(x,y,z);D.add(kk(x,y,z))};
 const dig=(x0,x1,y0,y1,z0,z1)=>{for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++)cr(x,y,z)};
 const st=(x,y,z,f,q=PO+'_stairs',half='bottom')=>put(x,y,z,q,{facing:f,half,shape:'straight',waterlogged:false});
 const sl=(x,y,z,q,t='bottom')=>put(x,y,z,q,{type:t,waterlogged:false}),pil=(x,y,z)=>put(x,y,z,'riftstone_pillar',{axis:'y'});
 const chain=(x,y0,y1,z)=>{for(let y=y0;y<=y1;y++)put(x,y,z,'minecraft:chain',{axis:'y',waterlogged:false})};
 const use=(x,y,z,q)=>{const w=vn(x/3+z/3,y/3,41);return w>.8?'mossy_riftstone':w<.16?'cobbled_rift_slate':q};
 // bay line: distance to the middle of the bay of eight
 const g8=v=>((v%8)+8)%8;
 // floor: light lines on the grid, border, square in the middle of each bay, lamps set into the crossings (one in two)
 const sol=(x0,x1,F,z0,z1,lampes=1,gx=g8)=>{for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const a=gx(x),b=g8(z),bord=x==x0||x==x1||z==z0||z==z1,i=Math.abs(a-4)+Math.abs(b-4);put(x,F,z,bord?(lampes==2&&(b==4&&(x==x0||x==x1)||a==4&&(z==z0||z==z1))?LP:PO):a==0&&b==0?(lampes?LP:GR):a==0||b==0?SA:i==0?GR:i<=2?VI:i==3?PO:use(x,F,z,BQ));put(x,F-1,z,BQ)}};
 // wall of a bay: base course, blind arch one block deep, cornice. u: place along the wall, p: depth in the wall
 function coque(x0,x1,F,C,z0,z1,o={}){const gx=o.gx||g8;
  for(let y=F-1;y<=C+3;y++)for(let z=z0-3;z<=z1+3;z++)for(let x=o.ouest?x0:x0-3;x<=x1+3;x++){if(vide(x,y,z))continue;const inn=x>=x0&&x<=x1&&z>=z0&&z<=z1&&y>F&&y<=C;if(inn)cr(x,y,z);else put(x,y,z,y>C?PO:use(x,y,z,BQ))}
  const face=(put1,air1,U0,U1,plat,gu=g8)=>{for(let u=U0;u<=U1;u++){const a=gu(u),t=Math.min(a,8-a);for(let y=F+1;y<=C;y++){const h=y-F,H=C-F;let q=null;
     if(h<=2)q=h==2?SA:PO;else if(h==H)q=SA;else if(h==H-1)q=LA;else if(h==H-2)q=SA;
     const arc=!plat&&t>=2&&h>=3&&h<=H-4-(t==2?1:0);
     if(arc){air1(u,y);put1(u,y,1,h==3?PO:'temple_panel');if(t==4&&h==5&&!o.sombre)put1(u,y,1,LP);if(t==4&&(h==4||h==6))put1(u,y,1,GR)}
     else put1(u,y,0,q||(t<2?SA:use(u,y,U0,BQ)))}}};
  const w=(x,y,z,q)=>{if(!vide(x,y,z))put(x,y,z,q)},a1=(x,y,z)=>{if(!vide(x,y,z))cr(x,y,z)};
  if(!o.nord)face((u,y,p,q)=>w(u,y,z0-1-p,q),(u,y)=>a1(u,y,z0-1),x0,x1,false,gx);if(!o.sud)face((u,y,p,q)=>w(u,y,z1+1+p,q),(u,y)=>a1(u,y,z1+1),x0,x1,false,gx);
  if(!o.ouest)face((u,y,p,q)=>w(x0-1-p,y,u,q),(u,y)=>a1(x0-1,y,u),z0,z1,o.plat==-1);if(!o.est)face((u,y,p,q)=>w(x1+1+p,y,u,q),(u,y)=>a1(x1+1,y,u),z0,z1,o.plat==1);
  // pilasters on the grid
  const pl=(x,z)=>{for(let y=F+1;y<=C;y++){const h=y-F,H=C-F;if(h<=2)put(x,y,z,PO);else if(h==3||h==H-3)put(x,y,z,LA);else if(h>=H-2)put(x,y,z,SA);else pil(x,y,z)}};
  for(let x=x0;x<=x1;x++)if(!gx(x)){pl(x,z0);pl(x,z1)}for(let z=z0+8;z<z1;z+=8){pl(x0,z);pl(x1,z)}
  // cornice between the pilasters and coffered ceiling
  for(let x=x0+1;x<x1;x++)if(gx(x)){st(x,C,z0,'north',SA+'_stairs','top');st(x,C,z1,'south',SA+'_stairs','top')}for(let z=z0+1;z<z1;z++)if(g8(z)){st(x0,C,z,'west',SA+'_stairs','top');st(x1,C,z,'east',SA+'_stairs','top')}
  if(!o.voute)for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const a=gx(x),b=g8(z),t=Math.min(a,8-a,b,8-b);if(t==0){put(x,C+1,z,SA);if(at(x,C,z)==null)put(x,C,z,a==0&&b==0?LP:SA+'_slab',a==0&&b==0?undefined:{type:'top',waterlogged:false})}else if(t==1)put(x,C+1,z,PO);else{cr(x,C+1,z);put(x,C+2,z,t==4?LA:t==2?PO:VI)}}
  if(!o.sansSol)sol(x0,x1,F,z0,z1,o.lampes??1,gx)}
 function salle(nom,x0,x1,F,C,z0,z1,o){coque(x0,x1,F,C,z0,z1,o);plan.salles.push({nom,b:[x0,F,z0,x1,C,z1]})}
 // chandelier: cage of brass and crystal, hung in the axis
 const lustre=(x,y,z)=>{let t=y+3;while(!at(x,t,z)&&t<y+40)t++;put(x,y,z,LP);put(x,y+1,z,LA);sl(x,y-1,z,LA+'_slab','top');for(const[i,j]of[[1,0],[-1,0],[0,1],[0,-1]])sl(x+i,y+1,z+j,LA+'_slab');chain(x,y+2,t-1,z)};
 // door: cells placed closed, removed (or placed, for a bridge) by the game
 const porte=(nom,x0,x1,y0,y1,z0,z1,bloc,ouverte,f)=>{const c=[];for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++){if(f&&!f(x,y,z))continue;if(!ouverte)put(x,y,z,bloc);else air(x,y,z);D.add(kk(x,y,z));c.push([x,y,z])}plan.portes[nom]={pont:!!ouverte,axe:'x',c:c.map(p=>[...p,bloc])}};
 // ornate door with two leaves (the team, 28 December 2026: no more grates): brass frame, lock in the middle, sun and panels; the game slides it into the walls
 // u0..u1: width along the axis, w: place of the door on the other axis, haut(t): clear height at t blocks from the middle
 const vantaux=(nom,ax,u0,u1,w,F,haut)=>{const m=(u0+u1)/2,W=(u1-u0)/2,H=haut(0),C=Math.round(H*.6)+(W>3?1:0),R=W>3?2.6:W>2?1.9:1.2,c=[];
  for(let h=1;h<=H;h++)for(let u=u0;u<=u1;u++){const t=u-m,T=Math.abs(t);if(h>haut(T))continue;const d=Math.hypot(t,h-C);let q='temple_stone',a='';
   if(d<.5)q=W>3?'temple_carved_brass':'ember_channel';else if(W>3&&T==2&&Math.abs(h-C)==1)q='ember_channel';else if(d<=R)q='temple_brass_plate';
   else if(T==0||T==W&&W>2){q='temple_brass_trim';a='y'}else if(h==1||h==4&&C>5||h==haut(T)&&T<W){q='temple_brass_trim';a=ax}else if(h<4||h>C+R)q='temple_panel';
   const p=ax=='x'?[u,F+h,w]:[w,F+h,u];put(...p,q,q=='ember_channel'?{lit:false}:a?{axis:a}:undefined);D.add(kk(...p));c.push([...p,a?q+'[axis='+a+']':q])}
  plan.portes[nom]={pont:false,axe:ax,c}};
 // vaulted passage in a wall, axis x or z, centre c, half-width w, height h; sandstone and brass frame on both sides
 const passage=(ax,a0,a1,c,w,F,h,cadres)=>{const A=Math.min(a0,a1),B=Math.max(a0,a1),pt=(a,t,y,q,p)=>ax=='x'?put(a,y,c+t,q,p):put(c+t,y,a,q,p),pa=(a,t,y)=>ax=='x'?cr(a,y,c+t):cr(c+t,y,a),hh=t=>h-(Math.abs(t)==w?2:Math.abs(t)==w-1?1:0);
  for(let a=A;a<=B;a++)for(let t=-w-2;t<=w+2;t++)for(let y=F-1;y<=F+h+2;y++){const T=Math.abs(t);if(T<=w&&y>F&&y<=F+hh(t)){pa(a,t,y);continue}if(ax=='x'?vide(a,y,c+t):vide(c+t,y,a))continue;const e=cadres.includes(a),b=(a-A)%4==0;
    pt(a,t,y,y<=F?(T==0?SA:T<=w?PO:BQ):T==w+1&&y<=F+h-1||y>F+hh(t)&&T<=w&&y<=F+hh(t)+1?(e?(y>F+h&&T==0?GR:LA):b?SA:PO):e&&y<=F+h+2?SA:BQ)}
  for(let a=A;a<=B;a++)if((a-A)%4==2)for(const t of[-w-1,w+1])pt(a,t,F+3,LP)};
 const vasque=(i,x,y,z)=>{for(const[a,b,f]of[[1,0,'west'],[-1,0,'east'],[0,1,'north'],[0,-1,'south']])st(x+a,y,z+b,f,LA+'_stairs');for(const[a,b]of[[1,1],[1,-1],[-1,1],[-1,-1]])sl(x+a,y,z+b,PO+'_slab');put(x,y,z,PO);put(x,y+1,z,GR);put(x,y+2,z,'ember_brazier',{lit:false});plan.vasques[i]=[x,y+2,z]};
 // an ember on the floor in front of the brazier for each fire to win in the wing: one sees what is missing
 const temoins=(i,l)=>{for(const p of l)put(...p,'ember_channel',{lit:false});plan.temoins[i]=l};
 // stand from which an unlit torch is taken (the team, 28 December 2026)
 const support=(x,y,z)=>{put(x,y,z,'temple_torch_stand',{filled:true});plan.flambeaux.push([x,y,z])};
// fire that always burns, next to a stand: in each room one takes a torch and lights it on the spot (the team, 28 December 2026)
const feuSource=(x,y,z)=>{put(x,y,z,PO);for(const[a,b,f]of[[1,0,'west'],[-1,0,'east'],[0,1,'north'],[0,-1,'south']])st(x+a,y,z+b,f,LA+'_stairs');put(x,y+1,z,'ember_brazier',{lit:true});plan.sources.push([x,y+1,z])};
 const coffre=(x,y,z,f,t)=>{put(x,y,z,'minecraft:chest',{facing:f,type:'single',waterlogged:false},data.chest(t));plan.coffres.push([x,y,z])};
 // semicircular apse at the end of a wing: e = -1 to the west, 1 to the east; brass sun at the back
 const abside=(xb,e,cz,F,H)=>{const R=6;for(let a=0;a<=R+3;a++)for(let t=-R-3;t<=R+3;t++)for(let y=F-1;y<=F+H+3;y++){const x=xb+e*a,z=cz+t,dy=Math.max(0,y-F-H+R-1),q=Math.hypot(a,t,dy);if(vide(x,y,z))continue;if(y>F&&q<=R+.3){cr(x,y,z);continue}
   const an=Math.round(Math.atan2(t,a)*6/Math.PI*2);put(x,y,z,y<=F?(Math.round(Math.hypot(a,t))==5?LA:Math.round(Math.hypot(a,t))==3?SA:PO):dy>0?(Math.abs(an)%4==0?LA:SA):y==F+H-R+1?LA:y<=F+2?PO:an%4==0?SA:'temple_panel')}
  for(const[a,t]of[[2,7],[5,5],[7,2],[7,-2],[5,-5],[2,-7]])for(const y of[F+3,F+4]){let k=0;while(k<4&&vide(xb+e*(a+k*(a>3?1:0)),y,cz+t+(Math.abs(t)>4?Math.sign(t)*k:0)))k++;put(xb+e*(a+k*(a>3?1:0)),y,cz+t+(Math.abs(t)>4?Math.sign(t)*k:0),y==F+3?SA:LP)}put(xb+e*2,F+H,cz,LP);
  // arch of the apse on the back wall; the two middle pilasters give way so that it is seen from the door
  for(const t of[-4,4])for(let y=F+1;y<=F+H;y++)if(at(xb-e,y,cz+t))cr(xb-e,y,cz+t);
  for(let t=-R-3;t<=R+3;t++)for(let y=F+1;y<=F+H+1;y++){const q=Math.hypot(t,Math.max(0,y-F-H+R-1));if(q>R+.3&&q<=R+2.3)put(xb,y,cz+t,y<=F+2?PO:q<R+1.3?LA:SA)}};
 // stone mask with an open mouth, symmetrical, from the centre to the edge. Letter = material, digit = projection.
 const MASQUE=['L2 L2 L1','P3 L2 L2 L1','L3 L3 L3 L2 L1 L1','A2 A2 A2 A2 A2 A1 L1','A2 A3 A3 A3 A3 A2 L1 L1','A3 S3 S3 S3 S3 S2 A1 L1','A3 A1 E1 E1 A1 S2 A1 L1','A4 A1 E1 E1 A1 A2 A1 L1','A4 A2 S2 S2 S2 A2 A1 L1','A5 A4 A2 A3 A3 A2 A1 L1','A4 A3 A2 A3 A3 A2 A1 L1','S3 S3 S3 S3 A2 A2 A1 L1','B0 B0 B0 S3 A2 A1 L1','B0 B0 B0 S3 A2 A1 L1','B0 B0 B0 S3 A2 A1','S3 S3 S3 S3 A2 A1','A2 A2 A2 A2 A1'].map(l=>l.split(' ')),MAT={L:LA,P:LP,A:VI,S:SA,E:'ember_channel'};
 const masque=(cx,F,cz,dir)=>{const P=(t,y,d,q)=>dir=='n'?put(cx+t,y,cz-d,q):put(cx-d,y,cz+t,q),H=MASQUE.length;MASQUE.forEach((l,j)=>l.forEach((c,t)=>{const y=F+H-j,b=c[0]=='B',d=+c[1];for(const e of t?[-1,1]:[1])for(let k=-3;k<=(b?-1:d);k++)P(e*t,y,k,b?(k==-1?'ember_channel':PO):k==d?MAT[c[0]]:c[0]=='S'?SA:VI)}))};
 const eclaire=(cx,F,cz,dir,w)=>{for(const s of[-1,1])for(const k of[3,6]){const[x,z]=dir=='n'?[cx+s*w,cz-k]:[cx-k,cz+s*w];put(x,F,z,LP)}};
 // ================= rooms
 // vestibule
 salle('vestibule',184,208,PY,PY+13,176,192);
 // nave: great hall, barrel vault, two rows of pillars
 {const x0=168,x1=224,z0=112,z1=168,F=NY,C=NY+38;coque(x0,x1,F,NY+22,z0,z1,{voute:1,lampes:2});plan.salles.push({nom:'nef',b:[x0,F,z0,x1,C,z1]});
  for(let y=F+23;y<=C+3;y++)for(let z=z0-3;z<=z1+3;z++)for(let x=x0-3;x<=x1+3;x++){const dx=Math.abs(x-CX),v=dx<20?C-Math.round(11*(1-Math.sqrt(1-(dx/20)**2))):0;if(z>=z0&&z<=z1&&dx<20&&y<=v)cr(x,y,z);else if(z>=z0&&z<=z1&&dx<20&&y<=v+2){put(x,y,z,g8(z)==0?(y==v+1?SA:PO):dx==0?LA:(dx%5==0)?PO:VI)}else if(!vide(x,y,z))put(x,y,z,BQ)}
  // flat ceiling of the aisles and high wall pierced with stained glass
  for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++){const dx=Math.abs(x-CX);if(dx<19)continue;for(let y=F+19;y<=F+27;y++){if(dx<=21){if(y<F+19)continue;const t=Math.min(g8(z),8-g8(z)),fen=t>=2&&y>=F+22&&y<=F+26-(t==2?1:0);put(x,y,z,y==F+19?SA:y==F+20?LA:fen?(dx==19?null:dx==20?'rift_glass':LP):y>=F+27?SA:use(x,y,z,BQ))}else if(y>=F+20)put(x,y,z,BQ);else put(x,y,z,y==F+19?(g8(z)==0?SA:VI):null)}}
  // pillars of three by three, flared capital, arch from one pillar to the next
  for(const e of[-1,1])for(let z=z0;z<=z1;z+=8){if(z==z1)continue;const x=CX+e*20;for(let y=F+1;y<=F+18;y++)for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++){if(z+j<z0||z+j>z1)continue;const h=y-F;if(h<=2)put(x+i,y,z+j,PO);else if(h==3||h==14)put(x+i,y,z+j,LA);else if(h>=15)put(x+i,y,z+j,SA);else if(i&&j)pil(x+i,y,z+j);else put(x+i,y,z+j,h==9?LP:h==8||h==10?GR:SA)}
   for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++){if(z+j<z0||z+j>z1||Math.max(Math.abs(i),Math.abs(j))<2)continue;if(!at(x+i,F+1,z+j)){if(Math.abs(i)==2&&Math.abs(j)==2)sl(x+i,F+1,z+j,PO+'_slab');else st(x+i,F+1,z+j,i==2?'west':i==-2?'east':j==2?'north':'south')}if(Math.abs(i)<2||Math.abs(j)<2)st(x+i,F+18,z+j,i==2?'west':i==-2?'east':j==2?'north':'south',SA+'_stairs','top')}
   if(z<z1-8)for(let j=2;j<=6;j++)for(let i=-1;i<=1;i++){put(x+i,F+18,z+j,SA);if(j==2||j==6)st(x+i,F+17,z+j,j==2?'north':'south',SA+'_stairs','top')}}
  // transverse arches
  for(let z=z0;z<=z1;z+=8)for(let x=CX-19;x<=CX+19;x++){const dx=Math.abs(x-CX),v=C-Math.round(11*(1-Math.sqrt(1-(dx/20)**2)));put(x,v,z,dx%6==0?(dx==0||dx==12?LP:LA):SA);if(dx>14)put(x,v-1,z,SA)}}
 // ---- wings
 salle('nuages',120,160,NY,NY+14,112,136,{sansSol:1,plat:-1});salle('flamme',120,160,NY,NY+14,144,168,{plat:-1});
 salle('veilleurs_1',232,248,NY,NY+14,112,136,{est:1});salle('veilleurs_2',248,272,NY,NY+14,112,136,{ouest:1,plat:1});salle('souffle',232,272,NY,NY+14,144,168,{plat:1});
 // ---- entrance: the mouth leads to the vestibule, then to the balcony of the nave
 for(let z=195;z<FZ+8;z++)for(let x=CX-4;x<=CX+4;x++)for(let y=PY+1;y<=PY+11;y++)if(z<FZ-6||at(x,y,z))cr(x,y,z);
 passage('z',193,195,CX,4,PY,9,[193,195]);passage('z',169,175,CX,4,PY,8,[169,175]);
 // great door: two leaves, eleven blocks by seventeen, a lock in the middle; the game slides it (TempleDoor). The vault of the mouth
 // is dug behind the lip of the face, which does not change: from the bottom of the steps the whole door is seen
 {const Z=FZ+3,Y=GY+9,M=[],HP=17,ajoute=(x,y,q,p={})=>{put(x,y,Z,q,p);D.add(kk(x,y,Z));M.push([x,y,Z,q,p.axis||''])};
  for(let z=Z;z<=Z+4;z++)for(let y=Y;y<=Y+HP+1;y++)for(let t=-7;t<=7;t++)if(at(CX+t,y,z)&&(Math.abs(t)<7||y<Y+HP))air(CX+t,y,z);
  // never less than four blocks from the skin of the face
  {const peau=(x,y,z)=>{for(let k=1;k<=4;k++)if(!at(x,y,z+k))return 1;return 0},c=[];for(let z=Z+5;z<=Z+10;z++)for(let y=Y+7;y<=Y+HP+4-(z-Z);y++)for(let t=-7;t<=7;t++)if(at(CX+t,y,z)&&!peau(CX+t,y,z))c.push([CX+t,y,z]);for(const p of c)air(...p)}
  for(let y=Y;y<=Y+HP+1;y++)for(let t=-8;t<=8;t++)for(const z of[Z,Z+1]){const T=Math.abs(t),x=CX+t,h=y-Y;if(T<=5&&h<HP)continue;if(T==8&&z>Z)continue;
   put(x,y,z,h>=HP?(h==HP?LA:T==0&&z>Z?GR:SA):T==6?(h<2?PO:h==HP-1?LA:SA):h<2?PO:h==2||h==HP-2?LA:T==7?'riftstone_pillar':SA,T==7&&h>2&&h<HP-2?{axis:'y'}:undefined)}
  for(const e of[-1,1])for(const h of[4,9,14])put(CX+e*6,Y+h,Z+1,LP);
  // back: arch of the passage, behind the leaves
  for(let y=Y;y<=Y+HP;y++)for(let t=-6;t<=6;t++)if(at(CX+t,y,Z-1)){const T=Math.abs(t),h=y-Y;put(CX+t,y,Z-1,T==5&&h<=12||h==12?LA:T==6||h>15?SA:h>12?'temple_panel':SA)}
  for(let h=0;h<HP;h++)for(let t=-5;t<=5;t++){const T=Math.abs(t),y=Y+h,x=CX+t,d=Math.hypot(t,h-10),ang=Math.round(Math.atan2(h-10,T)*4/Math.PI);
   if(d<1.2||T==2&&h>=2&&h<=4||T==0&&Math.abs(h-10)==3||T==3&&h==10||T==2&&Math.abs(h-10)==2)ajoute(x,y,'ember_channel');else if(d<3.7)ajoute(x,y,'temple_brass_plate');
   else if(T==5||T==0)ajoute(x,y,'temple_brass_trim',{axis:'y'});else if(h==0||h==HP-1||h==5||h==HP-3&&T>2)ajoute(x,y,'temple_brass_trim',{axis:'x'});else if(h<5&&T>1&&T<4||h==HP-2)ajoute(x,y,'temple_panel');else ajoute(x,y,'temple_stone')}
  // room between the door and the vestibule: vault, pilasters, a niche on each side (the team, 28 December 2026: the raw rock was visible behind the door)
  {const F=PY,H=t=>F+15-(t==7?4:t==6?2:t==5?1:0);for(let z=Z-7;z<=Z-1;z++)for(let t=-10;t<=10;t++)for(let y=F-1;y<=F+18;y++){const T=Math.abs(t),x=CX+t,h=y-F,bout=z==Z-1;if(T<=7&&h>0&&y<=H(T)&&(!bout||T<=5&&h<=12)){cr(x,y,z);continue}if(bout&&T<=6&&h>=0&&h<=HP)continue;
    const cote=T==8&&h>0,rib=z==Z-7||z==Z-2,niche=T>=8&&!rib&&z>Z-7&&z<Z-2&&h>=3&&h<=8;
    if(niche&&T==8){cr(x,y,z);continue}
    put(x,y,z,h<=0?(h<0?BQ:T==0?SA:z==Z-7||bout||T==7?PO:(T+z)%4==0&&T==4?GR:BQ):niche?(z==Z-4&&T==9&&h==5?LP:'temple_panel'):h==1?PO:h==2?SA:cote?(h==11?LA:h==10||h==12||rib?SA:use(x,y,z,BQ)):rib?SA:T==0?LA:PO)}
   for(const e of[-1,1])for(const z of[Z-7,Z-2])for(let h=1;h<=11;h++)h<=2?put(CX+e*7,F+h,z,PO):h==3||h==10?put(CX+e*7,F+h,z,LA):h==11?put(CX+e*7,F+h,z,SA):pil(CX+e*7,F+h,z);
   // wall of the vestibule, above the passage
   for(let t=-7;t<=7;t++)for(let y=F+1;y<=F+15;y++){const T=Math.abs(t),h=y-F;if(vide(CX+t,y,Z-8))continue;if(T<=6&&h<=11)continue;put(CX+t,y,Z-8,h<=2?PO:h==12?LA:h==14&&T==0?GR:SA)}
   for(let x=CX-5;x<=CX+5;x++){put(x,F-1,Z-1,BQ);st(x,F,Z-1,'north')}lustre(CX,F+11,Z-4)}
  plan.grandePorte=M;plan.clef=[CX,Y+HP+1,Z+1]}
 { // balcony and its double flight
  // nine blocks on either side of the axis: the flight ends five blocks from the wall, and passes behind the pillars of the nave
  // without touching them
  const B=9,X0=CX-B,X1=CX+B;for(let x=X0;x<=X1;x++)for(let z=161;z<=169;z++){for(let y=NY+1;y<PY;y++)put(x,y,z,z==161||z<169&&Math.abs(x-CX)==B?use(x,y,z,BQ):BQ);put(x,PY,z,z==161||x==X0||x==X1?SA:Math.abs(x-CX)==4&&z==164?LP:PO)}
  for(let x=X0;x<=X1;x++){put(x,PY+1,161,SA+'_wall',{up:true,north:'none',south:'none',east:x<X1?'low':'none',west:x>X0?'low':'none',waterlogged:false});put(x,PY-1,161,LA)}
  for(const x of[X0,X1]){put(x,PY+1,162,SA+'_wall',{up:true,north:'low',south:'low',east:'none',west:'none',waterlogged:false});put(x,PY-1,162,LA);put(x,PY+1,163,SA)}
  for(const x of[X0,192,200,X1]){put(x,PY+1,161,SA);put(x,PY+2,161,'rift_lantern',{hanging:false,waterlogged:false});for(let y=NY+1;y<PY-1;y++)put(x,y,160,y<=NY+2?PO:y==PY-2?SA:'riftstone_pillar',y>NY+2&&y<PY-2?{axis:'y'}:undefined);put(x,PY-1,160,SA)}
  for(const e of[-1,1])for(let i=0;i<13;i++){const x=CX+e*(B+1+i),y=PY-i;for(let z=163;z<=169;z++){if(z==169&&at(x,y+1,z)&&at(x,NY+3,z))continue;for(let q=NY+1;q<y;q++)put(x,q,z,z==163?(q==NY+1?PO:q==y-1?SA:use(x,q,z,BQ)):BQ);if(z==163){put(x,y,z,SA);put(x,y+1,z,SA+'_slab',{type:'bottom',waterlogged:false})}else if(z==169){if(y>NY)put(x,y,z,BQ)}else if(!(z==168&&g8(x)==0))st(x,y,z,e<0?'east':'west')}}
  // great door under the balcony: the four lines of fire go down there
  passage('z',160,167,CX,4,NY,9,[]);for(let y=NY+1;y<=NY+11;y++)for(let x=CX-7;x<=CX+7;x++){const t=Math.abs(x-CX),q=Math.max(t-4,0),arc=t<=4&&y<=NY+9-(t==4?2:t==3?1:0);if(arc){if(!vide(x,y,160))cr(x,y,160)}else if(t<=6)put(x,y,160,t==5||y==NY+10&&t<5?LA:SA)}
  vantaux('descente','x',CX-4,CX+4,163,NY,T=>9-(T==4?2:T==3?1:0))}
 // ---- hearth of the nave
 {const rond=(R,y,q)=>{for(let x=CX-R-1;x<=CX+R+1;x++)for(let z=HZ-R-1;z<=HZ+R+1;z++){const d=Math.hypot(x-CX,z-HZ);if(d<=R+.4)put(x,y,z,q(d,x,z))}};
  rond(15,NY,(d,x,z)=>d>14.4?LA:d>13.4?SA:d>10.5?(Math.round(Math.atan2(z-HZ,x-CX)*16/Math.PI)%4==0?SA:PO):BQ);
  rond(9,NY+1,d=>d>8.3?SA:PO);rond(7,NY+2,d=>d>6.3?SA:PO);rond(5,NY+3,d=>LA);rond(5,NY+4,d=>LA);
  for(let x=CX-4;x<=CX+4;x++)for(let z=HZ-4;z<=HZ+4;z++)if(Math.hypot(x-CX,z-HZ)<=4.4){put(x,NY+4,z,'ember_channel',{lit:false});plan.foyer.push([x,NY+4,z])}
  for(let k=0;k<8;k++){const a=(k+.5)*Math.PI/4;put(Math.round(CX+Math.cos(a)*12),NY,Math.round(HZ+Math.sin(a)*12),LP)}
  // crown of lamps above the hearth
  const Y=NY+21;for(let k=0;k<96;k++){const a=k/96*2*Math.PI;put(Math.round(CX+Math.cos(a)*8),Y,Math.round(HZ+Math.sin(a)*8),LA)}for(let k=0;k<8;k++){const a=k/4*Math.PI,x=Math.round(CX+Math.cos(a)*8),z=Math.round(HZ+Math.sin(a)*8);put(x,Y,z,GR);put(x,Y-1,z,LP);sl(x,Y-2,z,LA+'_slab','top');let t=Y+1;while(!at(x,t,z)&&t<Y+30)t++;chain(x,Y+1,t-1,z)}}
 // sun of the north wall, facing the entrance
 {const Y=NY+17;for(let x=CX-17;x<=CX+17;x++)for(let y=NY+3;y<=NY+34;y++){const dx=x-CX,dy=y-Y,d=Math.hypot(dx,dy),a=Math.atan2(dy,dx),n=Math.round(a*8/Math.PI);let q=null,p=0;if(d<=3.3){q='ember_channel';p=2}else if(d<=4.6){q=LA;p=2}else if(d<=6.3){q=n%2?SA:LP;p=1}else if(d<=7.5){q=SA;p=1}else if(d<13.5-(n%2?3:0)&&Math.abs(a*8/Math.PI-n)*d<3.1-(d-7.5)*.32){q=LA;p=1}else if(Math.abs(d-14.5)<.55){q=SA;p=1}if(!q){if(d<14.6){put(x,y,111,'temple_panel');put(x,y,110,VI)}continue}for(let k=0;k<=p;k++)put(x,y,111+k,k==p?q:SA)}
  // altar at the foot
  box(CX-5,CX+5,NY+1,NY+1,113,116,PO);for(let x=CX-5;x<=CX+5;x++)st(x,NY+1,117,'north');box(CX-2,CX+2,NY+2,NY+2,113,114,LA);for(const e of[-1,1]){put(CX+e*4,NY+2,114,SA);put(CX+e*4,NY+3,114,LP)}}
 // channels of fire: from the hearth to each wing, at right angles, edged with brass; and the doors of the wings
 [[-1,124],[-1,156],[1,124],[1,156]].forEach(([e,z],i)=>{const c=[],s=z<HZ?-1:1,pose=(x,w)=>{const p=[x,NY,w];if(!c.some(q=>q.join()==p.join()))c.push(p)};for(let k=9;k<=16;k++)pose(CX+e*4,HZ+s*k);for(let x=4;x<=36;x++)pose(CX+e*x,z);
  for(const[x,y,w]of c)for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]])if(at(x+a,y,w+b)&&!/ember/.test(at(x+a,y,w+b))&&Math.abs(x+a-CX)<27&&Math.hypot(x+a-CX,w+b-HZ)>9)put(x+a,y,w+b,LA);plan.feux[i]=c});
 [[-1,124],[-1,156],[1,124],[1,156]].forEach(([e,z])=>passage('x',CX+e*29,CX+e*35,z,2,NY,7,[CX+e*29,CX+e*35]));
 for(const l of plan.feux)for(const p of l)put(...p,'ember_channel',{lit:false});

 // ================= wing of the clouds: the higher one falls from, the higher one bounces. Clouds at F-17 (feet); jumping from the threshold bounces to F-7.5,
 // from the diving board to F-5.6, from the first tower to F-10
 {const F=NY,B=NY-20;for(let x=120;x<=160;x++)for(let z=112;z<=136;z++){const haut=x>=152;if(haut){put(x,F,z,g8(z)==0&&(x==152||x==160)?LP:g8(z)==4&&x==156?GR:x==152?SA:g8(z)==0||g8(x)==0?SA:Math.abs(z-124)<2?PO:use(x,F,z,BQ));if(x==152)for(let y=B+1;y<F;y++)put(x,y,z,g8(z)==0?SA:y==F-1?LA:use(x,y,z,VI));continue}for(let y=B+1;y<=F;y++)cr(x,y,z);put(x,B,z,PO);put(x,B+1,z,g8(x)==0&&g8(z)==0?LP:'rift_cloud');put(x,B+2,z,'rift_cloud')}
  for(let y=B;y<=F;y++){for(let x=119;x<152;x++)for(const z of[111,137])if(!vide(x,y,z))put(x,y,z,y==F?SA:y==F-1?LA:g8(x)==0||g8(x)==1||g8(x)==7?SA:use(x,y,z,VI));for(let z=111;z<=137;z++)if(!vide(119,y,z))put(119,y,z,y==F?SA:g8(z)==0||g8(z)==1||g8(z)==7?SA:use(119,y,z,VI))}
  for(let x=120;x<152;x+=8)for(const z of[112,136]){for(let y=B+3;y<=F;y++)y==F-8?put(x,y,z,LP):y==F-9||y==F-7?put(x,y,z,GR):pil(x,y,z)}for(const z of[120,128])for(let y=B+3;y<=F-14;y++)pil(120,y,z);
  // tower of RX by RZ blocks on either side of its middle, set at the bottom of the pit
  const tour=(cx,cz,RX,RZ,Y)=>{for(let y=B+1;y<=Y;y++)for(let i=-RX;i<=RX;i++)for(let j=-RZ;j<=RZ;j++){const c=Math.abs(i)==RX&&Math.abs(j)==RZ,b=Math.abs(i)==RX||Math.abs(j)==RZ;put(cx+i,y,cz+j,y==Y?(b?SA:i||j?PO:GR):y==Y-1?LA:y==Y-4&&b&&(i==0||j==0)?LP:c?'riftstone_pillar':use(cx+i,y,cz+j,BQ),c&&y<Y-1?{axis:'y'}:undefined)}};
  tour(137,124,1,3,F-10);brasero('feuxNuages',137,F-9,127);                                    // one bounce from the threshold
  tour(129,115,2,1,F-8);brasero('feuxNuages',127,F-7,115);                                    // too high from the threshold: the diving board is needed
  tour(128,132,1,1,F-13);brasero('feuxNuages',127,F-12,133);                                  // behind the screen: one bounce from one of the two towers
  for(let z=128;z<=136;z++)for(let y=B+1;y<=F-4;y++)put(133,y,z,y==F-4?SA:y==F-5?LA:y<=B+4?PO:z==128?SA:(z-128)%4==2&&(y-B)%5>1?'temple_panel':use(133,y,z,BQ));
  // diving board: stairs along the north wall, a board above the pit
  for(let i=0;i<6;i++)for(let z=113;z<=115;z++){const x=159-i;st(x,F+1+i,z,'west');for(let y=F+1;y<F+1+i;y++)put(x,y,z,z==115?(y==F+1?PO:y==F+i?SA:use(x,y,z,BQ)):BQ)}
  for(let x=149;x<=153;x++)for(let z=113;z<=115;z++){put(x,F+6,z,x==149||z==115?SA:PO);put(x,F+5,z,x==149?null:LA);if(x>=151)put(x,F+4,z,BQ);if(x>=152)for(let y=F+1;y<=F+3;y++)put(x,y,z,y==F+1?PO:y==F+3&&x==153&&z==115?LP:use(x,y,z,BQ))}
  for(let z=113;z<=115;z++)if(at(149,F+5,z))air(149,F+5,z);
  for(let y=F-14;y<=F-13;y++)for(let x=119;x<=123;x++)for(let z=118;z<=130;z++)if(!vide(x,y,z)||x>119)put(x,y,z,y==F-13?(x==123?SA:PO):LA);
  abside(119,-1,124,F-13,13);vasque(0,115,F-12,124);temoins(0,[[119,F-13,122],[119,F-13,124],[119,F-13,126]]);coffre(116,F-12,120,'south','temple');
  // the room has its own fire: the flame lasts long enough there to cross
  put(156,F+1,124,PO);for(const[a,b,f]of[[1,0,'west'],[-1,0,'east'],[0,1,'north'],[0,-1,'south']])st(156+a,F+1,124+b,f,LA+'_stairs');put(156,F+2,124,'ember_brazier',{lit:true});plan.sourceNuages=[156,F+2,124];support(158,F+1,119);support(158,F+1,129);
  // two curtains of vines in one piece, from the cloud to the threshold, on either side of the bridge; a few shorter strands
  // around
  for(const e of[-1,1])for(const[d,l]of[[2,99],[3,99],[4,99],[5,9],[6,4]])for(let y=F;y>=Math.max(B+3,F-l);y--)if(!at(151,y,124+e*d))put(151,y,124+e*d,'rift_ivy',{east:true});
  lustre(134,F+7,124);lustre(146,F+7,124);
  // way back, which unrolls when the brazier burns: half slabs to the first tower, then real steps to the threshold
  {const c=[],pas=(x,y,b)=>{for(let z=123;z<=125;z++){air(x,y,z);D.add(kk(x,y,z));c.push([x,y,z,b])}},dalle='temple_stone_slab[type=bottom,waterlogged=false]',plein='temple_stone_slab[type=double,waterlogged=false]';
   for(let i=1;i<=12;i++){const h=Math.round(6*i/13)/2;h%1?pas(123+i,F-12+Math.floor(h),dalle):pas(123+i,F-13+h,plein)}
   for(let i=1,h=0;i<=13;i++){const n=Math.round(10*i/13);n>h?pas(138+i,F-9+h,'temple_stone_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]'):pas(138+i,F-10+n,plein);h=n}
   plan.portes.retour={pont:true,axe:'x',c}}plan.nuages=[F-2]}

 // ================= wing of the flame: carry an ember from relay to relay
 {const F=NY;put(156,F+1,156,PO);for(const[a,b,f]of[[1,0,'west'],[-1,0,'east'],[0,1,'north'],[0,-1,'south']])st(156+a,F+1,156+b,f,LA+'_stairs');put(156,F+2,156,'ember_brazier',{lit:true});plan.source=[156,F+2,156];
  const ecran=(x,ouv)=>{for(let z=144;z<=168;z++)for(let y=F+1;y<=F+8;y++){const t=Math.min(g8(z),8-g8(z)),bay=(z-144)>>3,o=ouv.includes(bay)&&t>=2&&y<=F+6-(t==2?1:0);if(o)continue;put(x,y,z,y==F+8?SA:y==F+7?LA:t==0&&y>F+2?'riftstone_pillar':t<2&&y<=F+2?PO:t==1?SA:y==F+1?PO:!ouv.includes(bay)&&t>=2&&y>=F+2&&y<=F+5?'brass_grate':use(x,y,z,VI),t==0&&y>F+2&&y<F+7?{axis:'y'}:undefined)}for(const z of[144,152,160,168]){put(x,F+9,z,GR);put(x,F+10,z,LP)}};
  ecran(148,[0,2]);ecran(140,[1]);ecran(132,[0,2]);
  for(const[x,z]of[[144,148],[144,164],[136,156],[126,148],[126,164]]){put(x,F+1,z,PO);put(x,F+2,z,'ember_brazier',{lit:false});for(const[a,b,f]of[[1,0,'west'],[-1,0,'east'],[0,1,'north'],[0,-1,'south']])st(x+a,F+1,z+b,f);plan.relais.push([x,F+2,z])}
  // mouths of wind in the walls of the corridors
  for(const x of[136,144]){for(const[z,s]of[[143,1],[169,-1]]){box(x-1,x+1,F+2,F+4,z,z,'brass_grate');plan.courants.push([x,F+3,z+s])}}
  abside(119,-1,156,F,12);vasque(1,115,F+1,156);temoins(1,[152,154,156,158,160].map(z=>[118,F,z]));coffre(116,F+1,152,'south','temple');support(158,F+1,151);support(158,F+1,161)}

 // ================= wing of the watchers: they move only when nobody looks at them
 const socle=(x,y,z,yaw,s)=>{for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++)put(x+i,y,z+j,i||j?PO:GR);for(let i=-2;i<=2;i++)for(const[a,b,f]of[[i,2,'north'],[i,-2,'south'],[2,i,'west'],[-2,i,'east']])if(!at(x+a,y,z+b)&&Math.abs(i)<2)st(x+a,y,z+b,f);plan.veilleurs.push({salle:s,p:[x,y+1,z],yaw})};
 // wall between the two rooms: one block thick, right on the grid line, to leave the neighbouring niches whole; the portal itself projects by one block
 {const F=NY,C=F+14;for(let z=112;z<=136;z++)for(let y=F+1;y<=C;y++){const t=Math.abs(z-124),h=y-F;if(t<=3&&h<=7-(t==3?1:0))continue;
   const pan=t>=8&&t<=10&&h>=3&&h<=8;put(248,y,z,h>12?SA:h==12?LA:h==1?PO:h==2?SA:pan?(t==9&&h==5?LP:t==9&&(h==4||h==6)?GR:'temple_panel'):SA);
   for(const x of[247,249])if(t<=5&&h<=11){if(t==5)h<=2?put(x,y,z,PO):h==3||h==9?put(x,y,z,LA):h>9?put(x,y,z,SA):pil(x,y,z);else put(x,y,z,h>=10?SA:h<=2?PO:t==4||h==(t==3?7:8)?LA:SA)}else if(h==14&&g8(z))st(x,C,z,x==247?'east':'west',SA+'_stairs','top')}
  for(const x of[247,249]){for(let z=118;z<=130;z++)sl(x,F+12,z,LA+'_slab');put(x,F+10,124,GR)}
  dig(247,249,F+1,F+7,122,126);dig(247,249,F+1,F+6,121,127);vantaux('veilleurs_1','z',121,127,248,F,T=>7-(T==3?1:0));for(let x=247;x<=249;x++)for(let z=121;z<=127;z++)put(x,F,z,z==124?SA:PO);
  socle(243,F+1,124,90,'veilleurs_1');for(const z of[116,132])socle(236,F+1,z,90,'decor');
  for(const x of[256,266])for(const z of[117,131])socle(x,F+1,z,90,'veilleurs_2');
  // three seals on the floor: only a watcher's hammer blow lights them again
  for(const[x,z]of[[254,124],[261,117],[261,131]]){const c=[];for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++){const d=Math.max(Math.abs(i),Math.abs(j));if(d==1){put(x+i,F,z+j,'ember_channel',{lit:false});c.push([x+i,F,z+j])}else put(x+i,F,z+j,d?(Math.abs(i)==2&&Math.abs(j)==2?SA:LA):GR)}plan.sceaux.push(c)}
  abside(273,1,124,F,12);vasque(2,277,F+1,124);temoins(2,[122,124,126].map(z=>[274,F,z]));coffre(276,F+1,120,'south','temple');support(276,F+1,128);feuSource(273,F+1,129);feuSource(273,F+1,119)}

 // ================= wing of the blast: take shelter when the mask spits
 {const F=NY;abside(273,1,156,F,13);const abri=(x,z)=>{for(let y=F+1;y<=F+9;y++)for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++){const h=y-F;put(x+i,y,z+j,h<=2||h==9?PO:h==3||h==8?LA:i&&j?'riftstone_pillar':use(x+i,y,z+j,BQ),i&&j&&h>3&&h<8?{axis:'y'}:undefined)}put(x,F+10,z,LP)},P=[];
  for(const[x,z]of[[240,156],[248,148],[248,164],[256,156],[264,148],[264,164]]){abri(x,z);P.push([x-1,z-1,x+1,z+1])}
  for(const[x,z]of[[244,151],[252,162],[260,150]]){put(x,F+1,z,PO);for(const[a,b,f]of[[1,0,'west'],[-1,0,'east'],[0,1,'north'],[0,-1,'south']])st(x+a,F+1,z+b,f);brasero('braises',x,F+2,z)}
  masque(275,F,156,'o');eclaire(275,F,156,'o',3);eclaire(275,F,156,'o',5);lustre(267,F+10,152);lustre(267,F+10,160);vasque(3,268,F+1,156);temoins(3,[154,156,158].map(z=>[265,F,z]));plan.souffles.push({nom:'grand',bouche:[273,F+3,156],b:[236,145,272,167],y:F+1,h:10,piliers:P});coffre(270,F+1,146,'south','temple');support(270,F+1,166);
 // at the entrance, out of reach of the blast
 for(const e of[-1,1]){feuSource(234,F+1,156+e*8);support(234,F+1,156+e*5)}}

 // ================= under the balcony: descent in the axis
 for(let i=0;i<17;i++)for(let x=CX-6;x<=CX+6;x++){const z=165+i,y=NY-i;const t=Math.abs(x-CX);for(let q=y-2;q<=y+10;q++){if(t<=4&&q>y&&q<=y+8)cr(x,q,z);else if(!vide(x,q,z)&&(q<=NY+9||z>167))put(x,q,z,q<=y?(t==5&&q==y?PO:BQ):t==5&&q<=y+2?PO:i%4==0?(q==y+4&&t==5?LP:SA):q>y+8?PO:use(x,q,z,VI))}if(t<=4){t==0||t==4?st(x,y,z,'north',SA+'_stairs'):st(x,y,z,'north')}}
 // room of the trials: mask at the back, two watchers, three shelters
 salle('epreuves',184,208,TY,TY+12,184,216);dig(CX-4,CX+4,TY+1,TY+8,182,183);for(let x=CX-4;x<=CX+4;x++)for(let z=182;z<=183;z++)put(x,TY,z,PO);passage('z',182,183,CX,4,TY,8,[183]);
 // the last step, which the wall of the room had replaced with a full block
 for(let x=CX-4;x<=CX+4;x++)x==CX||Math.abs(x-CX)==4?st(x,TY+1,181,'north',SA+'_stairs'):st(x,TY+1,181,'north');

 masque(CX,TY-3,216,'n');eclaire(CX,TY,216,'n',3);eclaire(CX,TY,216,'n',7);{const P=[];for(const[x,z]of[[CX,192],[188,200],[204,200],[CX,208]]){for(let y=TY+1;y<=TY+7;y++)for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++)put(x+i,y,z+j,y<=TY+1||y==TY+7?PO:y==TY+6?LA:i&&j?SA:use(x+i,y,z+j,BQ));put(x,TY+8,z,LP);P.push([x-1,z-1,x+1,z+1])}
  plan.souffles.push({nom:'descente',bouche:[CX,TY+2,212],b:[185,186,207,216],y:TY+1,h:9,piliers:P})}for(const[x,z,w]of[[187,191,180],[205,191,180],[CX,200,180],[187,210,180],[205,210,180]])socle(x,TY+1,z,w,'descente');
 // two twin stairs lead back north, under the nave
 for(const e of[-1,1]){passage('x',CX+e*13,CX+e*15,212,2,TY,6,[CX+e*13]);const c=CX+e*18;for(let x=c-4;x<=c+4;x++)for(let z=207;z<=217;z++)for(let y=TY-2;y<=TY+9;y++){const inn=Math.abs(x-c)<=2&&z>=209&&z<=215&&y>TY&&y<=TY+7;if(inn)cr(x,y,z);else if(!vide(x,y,z))put(x,y,z,y==TY?PO:use(x,y,z,VI))}
  for(let i=0;i<29;i++)for(let x=c-4;x<=c+4;x++){const z=208-i,y=TY-i,t=Math.abs(x-c);for(let q=y-2;q<=y+10;q++){if(t<=2&&q>y&&q<=y+7)cr(x,q,z);else if(!vide(x,q,z))put(x,q,z,q<=y?(t==3&&q==y?PO:BQ):i%6==0?(q==y+3&&t==3?LP:SA):q>y+7?PO:use(x,q,z,VI))}if(t<=2)st(x,y,z,'south')}}
 salle('seuil',176,216,KY,KY+9,168,176);for(let x=180;x<=212;x+=8)put(x,KY,172,LP);
 for(const e of[-1,1]){const c=CX+e*18;dig(c-2,c+2,KY+1,KY+7,177,179);for(let x=c-2;x<=c+2;x++)for(let z=177;z<=179;z++)put(x,KY,z,PO)}
 // ================= chamber of the heart: a glass lantern hung under the island, closed forever
 {const Y0=54,R=22;for(let x=CX-R-3;x<=CX+R+3;x++)for(let z=HZ-R-3;z<=HZ+R+3;z++)for(let y=Y0-R-2;y<=KY+31;y++){if(vide(x,y,z))continue;const h=Math.hypot(x-CX,z-HZ),dy=y<Y0?Y0-y:y>KY+10?(y-KY-10)*1.12:0,d=Math.hypot(h,dy);if(d<=R+.2){cr(x,y,z);continue}if(d>R+(y<Y0?1.35:2.6))continue;const a=((Math.atan2(z-HZ,x-CX)/Math.PI*8)%1+1)%1,cote=Math.min(a,1-a)*Math.PI/8*h<.75,ann=y==Y0||y==Y0-1||y==Y0-13;
   if(y<Y0)put(x,y,z,cote&&ann&&y==Y0-13||h<1.5?LP:cote||ann||h<3?LA:'rift_glass');else put(x,y,z,y==Y0?SA:cote?((y==KY+5||y==KY+15)&&a>=0&&Math.min(a,1-a)*Math.PI/8*h<.5?LP:SA):y%8==6?LA:y>KY+22?PO:use(x,y,z,VI))}
  plan.coque={c:[CX,Y0,HZ],r:R};for(let k=0;k<16;k++){const a=k*Math.PI/8;put(Math.round(CX+Math.cos(a)*(R+.6)),Y0-1,Math.round(HZ+Math.sin(a)*(R+.6)),LP)}
  for(let x=CX-46;x<=CX+46;x++)for(let z=HZ-46;z<=HZ+46;z++){const h=Math.hypot(x-CX,z-HZ);for(let y=20;y<Y0+4;y++){const d=Math.hypot(h,Math.max(0,Y0-y));if(d>R+1.35&&h<Math.max(R+4+(Y0-y)*.6,R+4+(Y0-y)*.75+(vn(x/6,z/6+y*.1,57)-.5)*7+Math.max(0,Y0-8-y)*.6)&&!(y>=Y0&&h<R+3)&&/stone$|dirt|grass|_ore$|ivy|roots|moss/.test(at(x,y,z)||'')&&!vide(x,y,z))air(x,y,z)}}
  // island of the heart
  const rond=(R,y,q)=>{for(let x=CX-R-1;x<=CX+R+1;x++)for(let z=HZ-R-1;z<=HZ+R+1;z++){const d=Math.hypot(x-CX,z-HZ);if(d<=R+.4)put(x,y,z,q(d,x,z))}};
  rond(11,KY,(d,x,z)=>d>10.4?SA:d>9.4?LA:d>6?(Math.abs(d-8)<.36&&Math.abs(Math.atan2(z-HZ,x-CX)*4/Math.PI-Math.round(Math.atan2(z-HZ,x-CX)*4/Math.PI))<.07?LP:Math.round(Math.atan2(z-HZ,x-CX)*8/Math.PI)%2==0?SA:PO):d>5?LA:PO);rond(10,KY-1,()=>BQ);rond(8,KY-2,()=>PO);rond(5,KY-3,()=>LA);rond(2,KY-4,()=>GR);put(CX,KY-5,HZ,LP);
  rond(3,KY+1,d=>d>2.4?PO:LA);put(CX,KY+2,HZ,'heart_plinth',{heart:true});plan.socle=[CX,KY+2,HZ];for(const[i,j]of[[-2,0],[2,0],[0,-2],[0,2]])put(CX+i,KY+1,HZ+j,'ember_channel',{lit:false});
  for(const[i,j]of[[-7,-7],[7,-7],[-7,7],[7,7]]){put(CX+i,KY+1,HZ+j,SA);put(CX+i,KY+2,HZ+j,LP);put(CX+i,KY+3,HZ+j,GR);let t=KY+4;while(!at(CX+i,t,HZ+j)&&t<KY+34)t++;chain(CX+i,KY+4,t-1,HZ+j)}
  // bridges in the axis, to the south and to the north
  for(const e of[-1,1])for(let k=11;k<=24;k++)for(let x=CX-2;x<=CX+2;x++){const z=HZ+e*k;put(x,KY,z,Math.abs(x-CX)==2?SA:k%4==0?(x==CX?LP:LA):PO);put(x,KY-1,z,Math.abs(x-CX)==2?LA:BQ);if(k<21&&Math.abs(x-CX)==2)put(x,KY+1,z,k%4==0?SA:SA+'_wall',k%4==0?undefined:{up:true,north:'low',south:'low',east:'none',west:'none',waterlogged:false})}
  // the bridges collapse when the heart is taken; a balcony is left at each door
  for(const e of[-1,1])for(let k=12;k<=19;k++)for(let x=CX-2;x<=CX+2;x++)for(let y=KY-1;y<=KY+1;y++)if(at(x,y,HZ+e*k)){plan.ponts.push([x,y,HZ+e*k]);D.add(kk(x,y,HZ+e*k))}
  passage('z',HZ+22,167,CX,2,KY,6,[HZ+22,167]);vantaux('coeur','x',CX-2,CX+2,165,KY,T=>6-T);
  for(const[x,z,w]of[[CX-6,HZ-4,-45],[CX+6,HZ-4,45],[CX-6,HZ+4,-135],[CX+6,HZ+4,135]]){put(x,KY,z,GR);plan.veilleurs.push({salle:'coeur',p:[x,KY+1,z],yaw:w})}
  // net of clouds at the bottom of the lantern, steps of clouds to climb back
  for(let x=CX-21;x<=CX+21;x++)for(let z=HZ-21;z<=HZ+21;z++){const h=Math.hypot(x-CX,z-HZ);for(const y of[39,40])if(vide(x,y,z)&&(y==39||h<13||vn(x/5,z/5,50)>.3))put(x,y,z,'rift_cloud')}
  // one dives from the island, the net bounces back onto the ledge under the south door
  {
   for(let x=CX-9;x<=CX+9;x++)for(let z=HZ+13;z<=HZ+22;z++){const h=Math.hypot(x-CX,z-HZ);if(h<14.6||h>21.4)continue;for(let y=47;y<=49;y++)if(vide(x,y,z))put(x,y,z,y==49?(h<15.6?LA:Math.abs(x-CX)==4&&z==HZ+17?LP:PO):y==48?(h<15.6?SA:BQ):h>17?BQ:null)}
   // stairs of half slabs clinging to the wall (the team, 28 December 2026: going from cloud to cloud was impossible): from the net to the ledge by the west, from
   // the ledge to the north balcony by the east
   {const paroi=y=>y<Y0?Math.sqrt(R*R-(Y0-y)**2):R,volee=(a0,a1,h0,h1)=>{for(let x=CX-R;x<=CX+R;x++)for(let z=HZ-R;z<=HZ+R;z++){const r=Math.hypot(x-CX,z-HZ);let a=Math.atan2(z-HZ,x-CX)*180/Math.PI;if(a1>a0&&a<a0-90)a+=360;const t=(a-a0)/(a1-a0);if(t<0||t>1)continue;const h=Math.round(2*(h0+(h1-h0)*t))/2,y=Math.ceil(h)-1,W=paroi(y);if(r<W-3.4)continue;
      if(!vide(x,y,z)||at(x,y,z)&&at(x,y,z)!='therift:rift_cloud')continue;sl(x,y,z,PO+'_slab',h%1?'bottom':'double');for(let k=1;k<=(r>W-1.5?3:r>W-2.5?2:1);k++)if(vide(x,y-k,z)&&(!at(x,y-k,z)||at(x,y-k,z)=='therift:rift_cloud'))put(x,y-k,z,k==1?SA:BQ)}};
    volee(118,222,50,41.5);volee(62,-81,50,63);
    // the last step touches the balcony: a block was missing between the two
    for(const z of[HZ-21,HZ-20])if(!at(CX+3,62,z)&&vide(CX+3,62,z))sl(CX+3,62,z,PO+'_slab','double')}
   // during the fight only: a cloud on each side to come back from the north balcony to the island
   plan.marches=[];for(const[x,z]of[[CX-4,HZ-13],[CX+4,HZ-13]])for(let p=-1;p<=1;p++)for(let q=-4;q<=1;q++)plan.marches.push([x+p,KY,z+q])}}
 // ================= chimney: stairs around a shaft where the fire rises
 const QZ=99,S=166;plan.fut=[];for(let y=KY-1;y<=S+14;y++)for(let x=CX-10;x<=CX+10;x++)for(let z=QZ-10;z<=QZ+10;z++){const q=Math.hypot(x-CX,z-QZ);if(vide(x,y,z))continue;if(y<=KY)q<=9&&put(x,y,z,PO);else if(q<=7.2){air(x,y,z);if(y<S)D.add(kk(x,y,z))}else if(q<=9.2&&y<=S){const a=Math.round(Math.atan2(z-QZ,x-CX)*4/Math.PI*2);put(x,y,z,(y-KY)%12==0?LA:(y-KY)%12==1?SA:a%4==0&&q<8.3?SA:use(x,y,z,VI))}else if(y>S&&q<=10)air(x,y,z)}
 for(let y=KY+1;y<=S;y++)for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++){if(i&&j){put(CX+i,y,QZ+j,y%4==0?LA:SA);continue}if(i||j)put(CX+i,y,QZ+j,y%4==0?LA:'ember_channel',y%4==0?undefined:{lit:false});else put(CX,y,QZ,LA);if((i||j)&&y%4)plan.fut.push([CX+i,y,QZ+j])}
 {const t0=Math.PI/2,rise=9,haut=new Map(),dessous=[];for(let x=CX-8;x<=CX+8;x++)for(let z=QZ-8;z<=QZ+8;z++){const q=Math.hypot(x-CX,z-QZ);if(q<1.6||q>7.3)continue;let a=(Math.atan2(z-QZ,x-CX)-t0)/(2*Math.PI);if(a<0)a++;for(let t=0;t<14;t++){const v=KY+1+(a+t)*rise,h=Math.round(v*2)/2;if(h>S+1)break;const y=Math.ceil(h)-1;if(y<=KY)continue;if(Math.abs(x-CX)<=1&&Math.abs(z-QZ)<=1)continue;h%1!=0?sl(x,y,z,'rift_slate_brick_slab'):put(x,y,z,q>6.2?SA:BQ);haut.set(x*1000+z,h);if(y-1>KY)dessous.push([x,y-1,z])}}
  // two blocks thick (daylight showed between the steps), and a floor above the void that the last flight left at the top
  for(const[x,y,z]of dessous)if(!at(x,y,z)||/_slab$/.test(at(x,y,z)))put(x,y,z,BQ);
  // the last flight is open to the sky, at least seven blocks high everywhere; parapet around the hole, except in front of the last
  // step
  const plein=new Set(),ouvert=new Set();for(const[k,h]of haut)(S+1-h>=8?plein:ouvert).add(k);
  for(const k of plein){const x=Math.floor(k/1000),z=k%1000;put(x,S,z,PO);put(x,S-1,z,'temple_ceiling')}
  for(let x=CX-9;x<=CX+9;x++)for(let z=QZ-9;z<=QZ+9;z++){const k=x*1000+z;if(ouvert.has(k)||Math.hypot(x-CX,z-QZ)<1.6||Math.hypot(x-CX,z-QZ)>8.6)continue;let creux=0,pas=0;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const h=haut.get((x+a)*1000+z+b);if(!ouvert.has((x+a)*1000+z+b))continue;if(S+1-h>1)creux=1;else pas=1}if(creux&&!pas)plan.parapet=(plan.parapet||[]).concat([[x,S+1,z]])}
  // the bottom of the first flight is solid: no nook under the steps
  for(const[x,y,z]of dessous)if(y<KY+4)for(let v=y;v>KY;v--)if(!at(x,v,z))put(x,v,z,BQ);
  for(let k=0;;k++){const a=t0+k*Math.PI/2+.4,y=Math.round(KY+1+(k*.25+.064)*rise)+3;if(y>S-3)break;put(Math.round(CX+Math.cos(a)*7.7),y,Math.round(QZ+Math.sin(a)*7.7),LP)}}
 {const X=CX+4;let b=null;for(let z=QZ+1;z>QZ-3&&!b;z--){let y=S-5;while(!at(X,y,z))y--;if(!/_slab$/.test(at(X,y,z)))b=[X,y+1,z]}plan.montee=b;plan.pied=[CX,KY+1,QZ]}
 passage('z',107,HZ-22,CX,2,KY,6,[107,HZ-22]);
 for(let z=QZ+5;z<=QZ+7;z++)for(let t=-3;t<=3;t++){const T=Math.abs(t);if(Math.hypot(t,z-QZ)<=7.2)continue;for(let y=KY+1;y<=KY+8;y++)if(!vide(CX+t,y,z))T<=2&&y<=KY+6-T?cr(CX+t,y,z):put(CX+t,y,z,T==3&&y<=KY+5||y==KY+7-T?LA:SA);if(T<3)put(CX+t,KY,z,PO)}vantaux('cheminee','x',CX-2,CX+2,113,KY,T=>6-T);
 // ================= belvedere
 for(let x=CX-14;x<=CX+14;x++)for(let z=QZ-22;z<=QZ+12;z++){const q=Math.min(Math.hypot(x-CX,z-QZ)-1,Math.hypot(x-CX,z-QZ+11)),b=11+vn(x/4,z/4,51)*2;if(q>b)continue;for(let y=S+1;y<S+16;y++)air(x,y,z);const fut=Math.hypot(x-CX,z-QZ);if(fut<=7.2)continue;for(let y=S;y>S-34;y--){if(fut<=9.2&&y<S)break;if(y<S-3&&at(x,y,z)&&/stone|dirt|slate/.test(at(x,y,z)))break;if(vide(x,y,z))break;put(x,y,z,y==S?(q>b-2?'rift_grass_block':g8(x)==4?SA:PO):y>S-3?BQ:'riftstone')}}
 for(const e of[-1,1])for(const[i,j,h]of[[10,4,7],[11,-4,e<0?4:7],[10,-12,7],[6,-19,e<0?7:3]]){const x=CX+e*i,z=QZ+j;put(x,S+1,z,PO);for(let q=2;q<=h;q++)pil(x,S+q,z);if(h>6)put(x,S+h+1,z,SA)}
 for(let x=CX-34;x<=CX+34;x++)for(let z=QZ-40;z<=QZ+14;z++){const q=Math.min(Math.hypot(x-CX,z-QZ),Math.hypot(x-CX,z-QZ+11));if(q<=11)continue;const h=Math.round(S-2-(q-11)**1.12*1.55-vn(x/5,z/5,58)*7);let y=h,bas=h-60;while(y>bas&&!at(x,y,z))y--;if(y==bas||y==h||vide(x,y,z))continue;for(let v=y;v<=h;v++)if(!vide(x,v,z)&&(v>y||/grass|dirt/.test(at(x,v,z)||'')))put(x,v,z,v==h?'rift_grass_block':v>h-3?'rift_dirt':'riftstone')}
 for(const p of plan.parapet)put(...p,SA+'_wall',{up:true,north:'none',south:'none',east:'none',west:'none',waterlogged:false});for(const[x,y,z]of plan.parapet){const v=(a,b)=>/_wall$/.test(at(x+a,y,z+b)||'')?'low':'none';put(x,y,z,SA+'_wall',{up:true,north:v(0,-1),south:v(0,1),east:v(1,0),west:v(-1,0),waterlogged:false})}delete plan.parapet;
 plan.sommet=[];box(CX-2,CX+2,S+1,S+1,QZ-14,QZ-10,PO);box(CX-1,CX+1,S+2,S+2,QZ-13,QZ-11,LA);for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++){put(CX+i,S+3,QZ-12+j,'ember_channel',{lit:false});plan.sommet.push([CX+i,S+3,QZ-12+j])}
 plan.corniche=[CX,49,HZ+17];plan.balcon=[CX,KY,HZ-22];
 plan.belvedere=[CX,S+1,QZ-9];plan.entree=[CX,PY+1,FZ+4];plan.nef=[CX,NY+1,158];

 for(const l of plan.feux)for(const p of l)put(...p,'ember_channel',{lit:false}); // the floors placed after the channels cover some of them
 plan.D=D;habille();
 // blocks of the bridges, as the game will have to put them back
 plan.ponts=plan.ponts.map(p=>{const q=m.props(...p)||{},k=Object.keys(q);return[...p,at(...p).replace('therift:','')+(k.length?'['+k.map(n=>n+'='+q[n]).join(',')+']':'')]});
 return plan};
