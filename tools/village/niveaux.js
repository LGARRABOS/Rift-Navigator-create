// Niveaux des quartiers (ville vivante) : ce qui change bloc par bloc entre la ruine, le niveau 1 (habite) et le niveau 2 (rebati), et les places
// des habitants (lits, postes, repas, promenade, chantier). Ecrit data/therift/village/town.json et data/therift/village/levels/<id>_<n>.bin.gz.
//   node tools/village/niveaux.js          (15 s ; a relancer apres toute retouche de la ville dans les tuiles)
'use strict';
const fs=require('fs'),zlib=require('zlib'),path=require('path'),R=path.join(__dirname,'../..'),V=R+'/src/main/resources/data/therift/village/',TU=R+'/src/main/resources/data/therift/structure/crash_island';
const{O,S}=require('./niveaux/lit.js'),{lit}=require('./niveaux/quartiers.js');
const C=require('./niveaux/construit.js')(TU),DEF=require('./niveaux/quartiers.js'),QJ=JSON.parse(fs.readFileSync(V+'quarters.json')),IDS=['lumber','inn','warehouse','gardens'];
const CASES=require('./entrepot.js').CASES;
const[W,H,D]=S,D4=[[0,-1,'north'],[1,0,'east'],[0,1,'south'],[-1,0,'west']];
// ---------------------------------------------------------------- marche a pied (2 de haut, une marche d'un bloc, portes de bois franchies)
const LIBRE=/:(rift_short_grass|tall_rift_grass|golden_grass|.*_flower|.*_sprouts|crystal_sprouts|rift_ivy|hanging_roots|hanging_roots_plant|.*_carpet|glow_mushroom|ash_mushroom|.*_door|shard_wheat|shadow_roots|lantern_berries|rift_berry_bush|mist_bulb_plant|black_fern|.*_sapling|pale_lichen|torch|wall_torch|ladder|.*_grass|.*_lichen)$/;
const haut=(g,x,y,z)=>{const n=g.name(x,y,z);if(!n||LIBRE.test(n))return 0;const p=g.props(x,y,z)||{};if(/_slab$/.test(n))return p.type=='bottom'?.5:1;if(/_(fence|wall|fence_gate)$/.test(n))return 1.5;if(/_trapdoor$/.test(n))return p.open=='true'?1.2:p.half=='bottom'?.19:1;if(/_farmland$/.test(n))return .94;if(/water|lava|campfire|bed$|lantern|chain/.test(n))return 1.3;return 1};
const debout=(g,x,y,z)=>{if(x<1||z<1||x>=W-1||z>=D-1||y<2)return false;const f=haut(g,x,y,z);if(f>.5||haut(g,x,y+1,z)>0||f>.3&&haut(g,x,y+2,z)>0)return false;const s=haut(g,x,y-1,z);return f>.3||s>.85&&s<=1};
const K=(x,y,z)=>(y*D+z)*W+x;
const marche=(g,[x,y,z],max=1e9,dehors)=>{const V=new Map([[K(x,y,z),0]]);let q=[[x,y,z]];while(q.length){const n=[];for(const[a,b,c]of q){const d=V.get(K(a,b,c));if(d>=max)continue;for(const[dx,dz]of D4)for(let dy=1;dy>=-1;dy--){const X=a+dx,Y=b+dy,Z=c+dz,k=K(X,Y,Z);if(V.has(k)||!debout(g,X,Y,Z))continue;if(dy==1&&haut(g,a,b+2,c)>0||dy==-1&&haut(g,X,b+1,Z)>0)continue;V.set(k,d+1);n.push([X,Y,Z])}}q=n}return V};
const de=k=>[k%W,(k/(W*D))|0,((k/W)|0)%D];
const isl=([x,y,z])=>[x+O[0],y+O[1],z+O[2]],loc=([x,y,z])=>[x-O[0],y-O[1],z-O[2]];
// ---------------------------------------------------------------- a qui est chaque colonne : le quartier le plus proche, a 5 blocs au plus de son contour
const dist=IDS.map(id=>{const q=QJ.quarters.find(q=>q.id==id),d=new Int16Array(W*D).fill(99);let c=[];q.mask.forEach((l,j)=>[...l].forEach((v,i)=>{if(v=='#'){const x=q.box[0]+i-O[0],z=q.box[2]+j-O[2];if(x>=0&&z>=0&&x<W&&z<D){d[z*W+x]=0;c.push([x,z])}}}));for(let r=1;r<8;r++){const n=[];for(const[x,z]of c)for(const[a,b]of D4){const X=x+a,Z=z+b;if(X>=0&&Z>=0&&X<W&&Z<D&&d[Z*W+X]>r){d[Z*W+X]=r;n.push([X,Z])}}c=n}return d});
const autres=new Uint8Array(W*D);for(const q of QJ.quarters)if(!IDS.includes(q.id))q.mask.forEach((l,j)=>[...l].forEach((v,i)=>{if(v=='#'){const x=q.box[0]+i-O[0],z=q.box[2]+j-O[2];if(x>=0&&z>=0&&x<W&&z<D)autres[z*W+x]=1}}));
const mien=(i,x,z)=>{const d=dist[i][z*W+x];if(d>6||autres[z*W+x])return false;for(let j=0;j<IDS.length;j++)if(j!=i&&dist[j][z*W+x]<d)return false;return((x-128)/80)**2+((z-114)/37)**2>=1.06};
const txt=(n,p)=>{const e=Object.entries(p||{});return n+(e.length?'['+e.map(a=>a.join('=')).join(',')+']':'')};
const meme=(g,a,h,b)=>{const p=g.c[a],q=h.c[b];if(!p||!q)return p==q;const A=g.pal[p-1],B=h.pal[q-1];return A[0]==B[0]&&JSON.stringify(A[1])==JSON.stringify(B[1])};
// ---------------------------------------------------------------- reglages de jeu : couts (bois, pierre, vivres, metal, toile), travail en secondes, effets
const REGLE={lumber:[{cost:[0,0,0,0,0],work:100,jobs:3,yield:8},{cost:[96,64,0,0,0],work:480,jobs:5,yield:16}],
 inn:[{cost:[48,0,0,0,0],work:200,jobs:1,beds:6},{cost:[128,64,0,16,0],work:720,jobs:2,beds:12}],
 // store : place pour chaque ressource
 warehouse:[{cost:[64,32,0,0,0],work:300,jobs:1,yield:0,store:400},{cost:[128,96,0,16,8],work:720,jobs:2,yield:0,store:999}],
 gardens:[{cost:[48,0,8,0,0],work:200,jobs:3,yield:3},{cost:[96,48,0,8,0],work:600,jobs:5,yield:5,canvas:2}]};
const out={comment:'Ecrit par tools/village/niveaux.js. Ressources : bois, pierre, vivres, metal, toile. Places : [x, y, z, regard] dans l\'ile.',quarters:[]};
fs.mkdirSync(V+'levels',{recursive:true});
IDS.forEach((id,qi)=>{const q=QJ.quarters.find(q=>q.id==id),r=C(id),N=r.niveaux,heart=loc(q.heart),lv=[];
 const interdit=new Set();const garde=(p,h=2,b=1)=>{const[x,y,z]=loc(p);for(let v=-b;v<=h;v++)interdit.add(K(x,y+v,z))};garde(q.heart);for(const u of q.useful)garde(u,2);for(const g of q.gates)garde(g.slice(0,3),2);
 if(q.stronghold){garde(q.stronghold.graft,3);garde(q.stronghold.door,2)}
 for(let n=1;n<=2;n++){r.kits[n].k.finish()}
 // limite au quartier, garde ce qui ne doit pas changer
 for(let n=1;n<=2;n++){const g=N[n],mp=[0];const st=c=>{if(!c)return 0;return mp[c]??(mp[c]=g.st(...N[0].pal[c-1])+1)};let hors=0;for(let z=0;z<D;z++)for(let x=0;x<W;x++){const m=mien(qi,x,z);for(let y=0;y<H;y++){const i=K(x,y,z);if(m&&!interdit.has(i)&&!N[0].nbt.has(i))continue;if(m&&!meme(g,i,N[0],i))hors++;g.c[i]=st(N[0].c[i])}}
  // plus rien ne pend dans le vide au bord de la zone : plantes et portes orphelines
  for(let z=1;z<D-1;z++)for(let x=1;x<W-1;x++)if(mien(qi,x,z))for(let y=1;y<H-1;y++){const m=g.name(x,y,z);if(m&&/grass$|_flower$|_sprouts$|mushroom$/.test(m)&&!g.name(x,y-1,z))g.set(x,y,z,null);if(m&&/_door$/.test(m)){const u=(g.props(x,y,z)||{}).half=='upper',o=g.name(x,y+(u?-1:1),z);if(o!=m)g.set(x,y,z,null)}}}
 // lits : dans les tentes et les maisons, sans couper le passage
 const pris=new Set(),reg=REGLE[id];
 const lits=n=>{const g=N[n],need=reg[n-1].beds||(id=='lumber'?1:0),L=[];if(!need)return L;let A=marche(g,heart,140);
  const toit=(x,y,z)=>{for(let v=2;v<14;v++)if(g.name(x,y+v,z)&&haut(g,x,y+v,z)>0)return v;return 0};
  const cand=[...A.entries()].map(([k,d])=>[...de(k),d]).filter(([x,y,z])=>mien(qi,x,z)&&toit(x,y,z)&&haut(g,x,y,z)==0&&haut(g,x,y-1,z)==1&&!interdit.has(K(x,y,z)));
  const score=([x,y,z])=>{let m=0;for(const[a,b]of D4)if(haut(g,x+a,y,z+b)>=1&&haut(g,x+a,y+1,z+b)>=1)m++;return m};cand.sort((a,b)=>score(b)-score(a)||a[3]-b[3]);
  const sg=q.stronghold.box;for(const c of cand){if(L.length>=need)break;const[x,y,z]=c;for(const[a,b,f]of D4){const X=x+a,Z=z+b;if(score(c)<1||g.name(x,y,z)||g.name(X,y,Z)||!A.has(K(X,y,Z))||haut(g,X,y-1,Z)!=1||interdit.has(K(X,y,Z))||g.name(x,y+1,z)||g.name(X,y+1,Z))continue;if(![[x,z],[X,Z]].every(([p,o])=>D4.some(([u,v])=>haut(g,p+u,y,o+v)>=1&&haut(g,p+u,y+1,o+v)>=1)))continue;
    // pas devant une porte
    if([[x,z],[X,Z]].some(([p,o])=>D4.some(([u,v])=>/_door$/.test(g.name(p+u,y,o+v)||''))))continue;
    const av=g.c[K(x,y,z)],bv=g.c[K(X,y,Z)];lit({k:{put:(p,h,o,b,pr)=>g.set(p,h,o,b,pr)}},x,y,z,f,n==1?'brown':['purple','magenta','yellow'][L.length%3]);const A2=marche(g,heart,140),perdu=A.size-A2.size;const cote=[[x,z],[X,Z]].flatMap(([p,o])=>D4.map(([u,v])=>[p+u,y,o+v])).filter(p=>A2.has(K(...p)));
    if(perdu>3||!cote.length){g.c[K(x,y,z)]=av;g.c[K(X,y,Z)]=bv;continue}A=A2;L.push({bed:isl([x,y,z]),side:isl(cote[0]),face:f});break}}
  if(L.length<need)console.log('  MANQUE des lits',id,n,L.length,'/',need);return L};
 for(let n=1;n<=2;n++){const g=N[n],A0=lits(n),A=marche(g,heart,200),ok=p=>A.has(K(...p))&&mien(qi,p[0],p[2])&&!interdit.has(K(...p)),L=reg[n-1];
  const vers=(p,re,h=[0,1])=>D4.filter(([a,b])=>h.some(v=>re.test(g.name(p[0]+a,p[1]+v,p[2]+b)||''))).map(d=>d[2])[0];
  const espace=(l,k,e)=>{const s=[];for(const p of l){if(s.length>=k)break;if(s.every(o=>Math.hypot(o[0]-p[0],o[2]-p[2])>=e))s.push(p)}return s};
  const tout=[...A.entries()].map(([k,d])=>[...de(k),d]).filter(p=>ok(p)),pr=tout.slice().sort((a,b)=>a[3]-b[3]);const pose=(l,geste)=>l.map(p=>[...isl(p),p[4],geste]);
  let work=[];
  if(id=='lumber'){// un billot isole, pose pour fendre le bois, ou un vrai arbre : jamais une cabane, une pile ou une poutre
   const nm=(x,y,z)=>g.name(x,y,z)||'',BATI=/_(planks|slab|stairs|fence|fence_gate|door|trapdoor|wall|bricks|pane|glass|canvas|bed)$|lantern|chain/;
   const seul=(x,y,z)=>!nm(x,y+1,z)&&haut(g,x,y-1,z)==1&&!/_log$|_wood$/.test(nm(x,y-1,z))&&D4.every(([a,b])=>!/_log$|_wood$/.test(nm(x+a,y,z+b))&&!BATI.test(nm(x+a,y,z+b)))&&[2,3].every(v=>!nm(x,y+v,z));
   const arbre=(x,y,z)=>{for(let v=0;v<4;v++)if(!/_log$/.test(nm(x,y+v,z)))return false;let f=0;for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++)for(let v=-1;v<14;v++){const m=nm(x+a,y+v,z+b);if(BATI.test(m))return false;if(/_leaves$/.test(m))f++}return f>=15};
   const face=(p,t)=>{const d=D4.find(([a,b])=>t(p[0]+a,p[1],p[2]+b));return d?[...p,d[2]]:null},b=pr.map(p=>face(p,(x,y,z)=>/dusk_log$/.test(nm(x,y,z))&&seul(x,y,z))).filter(Boolean),t=[...A.entries()].map(([k,d])=>[...de(k),d]).filter(p=>dist[qi][p[2]*W+p[0]]<14&&!autres[p[2]*W+p[0]]).map(p=>face(p,arbre)).filter(Boolean);
   work=[...pose(espace(b,n==1?3:4,3),'chop'),...pose(espace(t,4,6),'chop')]}
  if(id=='gardens'){const c=pr.map(p=>{const f=vers(p,/shard_wheat|lantern_berries|shadow_roots/,[0]);return f&&!/farmland/.test(g.name(p[0],p[1]-1,p[2])||'')?[...p,f]:null}).filter(Boolean);c.sort((a,b)=>((a[0]*7+a[2]*13)%17)-((b[0]*7+b[2]*13)%17));work=pose(espace(c,n==1?4:9,n==1?3:5),'farm')}
  if(id=='inn'){const u=loc(q.useful[0]);const c=pr.filter(p=>Math.abs(p[1]-u[1])<=1).map(p=>{const dx=u[0]-p[0],dz=u[2]-p[2];if(Math.abs(dx)+Math.abs(dz)>3)return null;return[...p,Math.abs(dx)>Math.abs(dz)?dx>0?'east':'west':dz>0?'south':'north']}).filter(Boolean);work=pose(espace(c,3,2),'cook')}
  // les magasiniers vont d'une case a l'autre, une caisse dans les bras
  if(id=='warehouse'){const c=pr.filter(p=>p[1]==48&&p[2]==208&&p[0]>3&&p[0]<27).map(p=>[...p,'south']);work=pose(espace(c,5,4),'carry')}
  const eat=[];if(id=='inn'){const u=loc(q.useful[0]);const c=pr.filter(p=>{const d=Math.hypot(p[0]-u[0],p[2]-u[2]);return d>=3.4&&d<9&&Math.abs(p[1]-u[1])<=2&&(()=>{for(let v=2;v<9;v++)if(g.name(p[0],p[1]+v,p[2]))return d<6;return true})()}).map(p=>{const dx=u[0]-p[0],dz=u[2]-p[2];return[...p,Math.abs(dx)>Math.abs(dz)?dx>0?'east':'west':dz>0?'south':'north']});eat.push(...pose(espace(c.sort((a,b)=>Math.hypot(a[0]-u[0],a[2]-u[2])-Math.hypot(b[0]-u[0],b[2]-u[2])),16,1.9),'eat'))}
  const libre=p=>{for(let v=2;v<20;v++)if(g.name(p[0],p[1]+v,p[2]))return false;return D4.every(([a,b])=>A.has(K(p[0]+a,p[1],p[2]+b)))};
  const prom=tout.filter(libre).filter(p=>!/farmland/.test(g.name(p[0],p[1]-1,p[2])||''));prom.sort((a,b)=>((a[0]*31+a[2]*17)%101)-((b[0]*31+b[2]*17)%101));const stroll=pose(espace(prom,8,6).map(p=>[...p,'south']),'talk');
  // postes et echafaudages du chantier : contre les murs qui changent
  const av=N[n-1],Aa=marche(av,heart,200),mont=new Int16Array(W*D);for(let z=0;z<D;z++)for(let x=0;x<W;x++)if(mien(qi,x,z)){let c=0;for(let y=30;y<H;y++){const i=K(x,y,z);if(g.c[i]&&!meme(g,i,av,i)&&haut(g,x,y,z)>=1)c++}mont[z*W+x]=c}
  const bord=pr.map(p=>{if(!Aa.has(K(p[0],p[1],p[2])))return null;const d=D4.find(([a,b])=>mont[(p[2]+b)*W+p[0]+a]>=2);return d?[...p,d[2]]:null}).filter(Boolean);bord.sort((a,b)=>((a[0]*13+a[2]*29)%67)-((b[0]*13+b[2]*29)%67));const build=pose(espace(bord,8,4),'hammer');
  const ech=[];const vide=(x,y,z)=>!g.name(x,y,z)&&!av.name(x,y,z);const vus=new Set();let ne=0;
  for(const p of bord){if(ne>260)break;const d=D4.find(e=>e[2]==p[4]),t=[d[1],d[0]];if([...vus].some(k=>{const[a,,c]=de(k);return Math.hypot(a-p[0],c-p[2])<9}))continue;const L2=[];let pr2=true;const hm=3;for(let i=-3;i<=3;i++){const X=p[0]+t[0]*i,Z=p[2]+t[1]*i;let y=p[1];for(let v=0;v<8;v++)if(!vide(X,y+v,Z)){pr2=false;break}if(!haut(g,X,y-1,Z)||!haut(av,X,y-1,Z))pr2=false;if(!pr2)break;for(const e of[3,6]){L2.push([X,y+e,Z,'therift:dusk_slab[type=top,waterlogged=false]'])}if(i%3==0&&i)for(let v=0;v<8;v++)if(v!=3&&v!=6)L2.push([X,y+v,Z,'therift:dusk_fence[east=false,north=false,south=false,waterlogged=false,west=false]'])}
   if(!pr2||L2.some(c=>interdit.has(K(c[0],c[1],c[2]))))continue;vus.add(K(p[0],p[1],p[2]));ne+=L2.length;ech.push(...L2)}
  // ---- fichier des changements, dans l'ordre du chantier
  const pal=[],ix=new Map(),P=(h,i)=>{const c=h.c[i];if(!c)return-1;const s=txt(...h.pal[c-1]);let k=ix.get(s);if(k===undefined){k=pal.length;pal.push(s);ix.set(s,k)}return k};const ch=[];
  for(let y=0;y<H;y++)for(let z=0;z<D;z++)for(let x=0;x<W;x++){const i=K(x,y,z);if(!meme(g,i,av,i))ch.push([x,y,z,P(av,i),P(g,i)])}
  const ot=ch.filter(c=>c[4]<0).sort((a,b)=>b[1]-a[1]),mo=ch.filter(c=>c[4]>=0),fin=c=>/_bed|_door|lantern|grass|flower|torch|water|shard_wheat|berries|pane|carpet/.test(pal[c[4]])?1:0;mo.sort((a,b)=>fin(a)-fin(b)||a[1]-b[1]||a[0]-b[0]||a[2]-b[2]);const T=[...ot,...mo];const sc=ech.map(([x,y,z,s])=>{let k=ix.get(s);if(k===undefined){k=pal.length;pal.push(s);ix.set(s,k)}return[x,y,z,k]});
  const u16=v=>{const b=Buffer.alloc(2);b.writeInt16BE(v);return b},i32=v=>{const b=Buffer.alloc(4);b.writeInt32BE(v);return b},B=[i32(pal.length)];for(const s of pal){const b=Buffer.from(s);B.push(u16(b.length),b)}B.push(i32(T.length));for(const[x,y,z,a,b]of T){const p=isl([x,y,z]);B.push(...p.map(u16),u16(a),u16(b))}B.push(i32(sc.length));for(const[x,y,z,k]of sc)B.push(...isl([x,y,z]).map(u16),u16(k));
  const f=V+`levels/${id}_${n}.bin.gz`;fs.writeFileSync(f,zlib.gzipSync(Buffer.concat(B),{level:9}));
  lv.push({...L,places:{beds:A0.map(b=>[...b.bed,...b.side,b.face]),work,eat,stroll,build}});
  console.log(id,n,'blocs',T.length,'dont retires',ot.length,'| a pied',A.size,'avant',Aa.size,'| lits',A0.length,'postes',work.length,'repas',eat.length,'promenade',stroll.length,'chantier',build.length,'echafaud',sc.length,(fs.statSync(f).size/1024|0)+' Ko');
  for(const o of QJ.quarters)if(IDS.includes(o.id)){const p=loc(o.heart);if(!marche(N[n],heart).has(K(...p)))console.log('   COUPE de',o.id)}
  if(q.stronghold&&!A.has(K(...loc(q.stronghold.graft))))console.log('   greffe inaccessible',q.stronghold.graft);
  for(const g2 of q.gates)if(!debout(N[n],...loc(g2.slice(0,3)))&&debout(N[0],...loc(g2.slice(0,3))))console.log('   borne bouchee',g2)}
 // recoltes a rapporter : trois cases de front contre un mur, deux de haut, bien en vue, libres aux deux niveaux, sans couper le passage
 let tas={};if(id=='lumber'||id=='gardens'){const A=[1,2].map(n=>marche(N[n],heart,60)),pris=new Set(lv.flatMap(l=>[...l.places.work,...l.places.eat,...l.places.stroll,...l.places.build,...l.places.beds.map(b=>b.slice(3))].map(p=>K(...loc(p)))));
  const c=[...A[0].entries()].map(([k,d])=>[...de(k),d]).filter(p=>p[3]>4&&mien(qi,p[0],p[2])).sort((a,b)=>a[3]-b[3]);let bon=null;
  for(const[x,y,z]of c){for(const[a,b,f]of D4){const l=[-1,0,1].map(i=>[x+b*i,y,z+a*i]),dv=l.map(([p,,r])=>[p-a,y,r-b]);
    if(![1,2].every(n=>{const g=N[n];return l.every(([p,,r])=>A[n-1].has(K(p,y,r))&&!pris.has(K(p,y,r))&&!interdit.has(K(p,y,r))&&mien(qi,p,r)&&haut(g,p,y-1,r)==1&&!/farmland/.test(g.name(p,y-1,r))&&!g.name(p,y,r)&&!g.name(p,y+1,r)&&haut(g,p+a,y,r+b)>=1&&!/_door$|_log$/.test(g.name(p+a,y,r+b)||'')&&[-1,0,1].every(v=>[-1,0,1].every(w=>!/_door$/.test(g.name(p+v,y,r+w)||''))))&&dv.every(p=>A[n-1].has(K(...p)))&&[-1,0,1].every(i=>[1,2,3].every(v=>{const X=x+b*i-a*v,Z=z+a*i-b*v;return[0,1,2,3].every(h=>haut(g,X,y+h,Z)==0||h==0&&haut(g,X,y,Z)<=1&&v==3)}))&&[2,3,4,5,6].every(v=>!g.name(x,y+v,z))}))continue;
    if([1,2].every(n=>{const g=N[n],av=l.map(p=>g.c[K(...p)]);l.forEach(p=>g.set(...p,'therift:dusk_log',{axis:'y'}));const apres=marche(g,heart,60).size;l.forEach((p,i)=>{g.c[K(...p)]=av[i]});return A[n-1].size-apres<=3})){bon={l,dv,f};break}}if(bon)break}
  if(!bon)console.log('  AUCUNE PLACE pour les recoltes',id);else{const xs=bon.l.map(p=>p[0]),zs=bon.l.map(p=>p[2]),y=bon.l[0][1];tas={pile:[...isl([Math.min(...xs),y,Math.min(...zs)]),...isl([Math.max(...xs),y+1,Math.max(...zs)])],front:[...isl(bon.dv[1]),bon.f,'idle']};console.log(id,'recoltes',tas.pile.join(' '),'a',A[0].get(K(...bon.dv[1])),'pas du coeur')}}
 out.quarters.push({id,...tas,...(id=='warehouse'?{stock:CASES.map(([,a,b])=>[...isl([a,48,209]),...isl([b,51,212])])}:{}),levels:lv});module.exports[id]=N});
// ---------------------------------------------------------------- le dirigeable, sans chantier a payer : ses paliers suivent la ville
{const PA=require('./niveaux/paliers.js'),N=PA(TU,{marche,debout,haut,K,de}),lv=[];let sol=0;const chez=new Set();for(const q of QJ.quarters)q.mask.forEach((l,j)=>[...l].forEach((v,i)=>{if(v=='#')chez.add((q.box[2]+j-O[2])*W+q.box[0]+i-O[0])}));
 for(let n=1;n<N.length;n++){const g=N[n],av=N[n-1],pal=[],ix=new Map(),P=(h,i)=>{const c=h.c[i];if(!c)return-1;const s=txt(...h.pal[c-1]);let k=ix.get(s);if(k===undefined){k=pal.length;pal.push(s);ix.set(s,k)}return k};const ch=[];
  for(let y=0;y<H;y++)for(let z=0;z<D;z++)for(let x=0;x<W;x++){const i=K(x,y,z);if(!meme(g,i,av,i)){if(chez.has(z*W+x))sol++;ch.push([x,y,z,P(av,i),P(g,i)])}}
  const ot=ch.filter(c=>c[4]<0).sort((a,b)=>b[1]-a[1]),fin=c=>/_bed|_door|lantern|grass|flower|torch|water|shard_wheat|berries|pane|carpet|potted|cluster/.test(pal[c[4]])?1:0,mo=ch.filter(c=>c[4]>=0).sort((a,b)=>fin(a)-fin(b)||a[1]-b[1]||a[0]-b[0]||a[2]-b[2]),T=[...ot,...mo];
  const u16=v=>{const b=Buffer.alloc(2);b.writeInt16BE(v);return b},i32=v=>{const b=Buffer.alloc(4);b.writeInt32BE(v);return b},B=[i32(pal.length)];for(const s of pal){const b=Buffer.from(s);B.push(u16(b.length),b)}B.push(i32(T.length));for(const[x,y,z,a,b]of T)B.push(...isl([x,y,z]).map(u16),u16(a),u16(b));B.push(i32(0));
  fs.writeFileSync(V+`levels/airship_${n}.bin.gz`,zlib.gzipSync(Buffer.concat(B),{level:9}));const p=PA.places(n),A=marche(g,[160,47,105]),va=e=>[...isl(e),...e.slice(3)];for(const e of[p.captain,...p.council,...p.beds.map(b=>b[1])])if(![1,0,-1].some(v=>A.has(K(e[0],e[1]+v,e[2]))))console.log('   place inaccessible',n,e);
  lv.push({desk:va(p.desk),captain:va(p.captain),council:p.council.map(va),beds:p.beds.map(([b,c,f])=>[...isl(b),...isl(c),f])});console.log('dirigeable',n,'blocs',T.length,'dont retires',ot.length)}
 if(sol)console.log('   DANS UN QUARTIER',sol);out.airship=lv;module.exports.airship=N}
fs.writeFileSync(V+'town.json',JSON.stringify(out).replace(/\{"id"/g,'\n{"id"').replace(/"(beds|work|eat|stroll|build|airship)":\[\[/g,'\n  "$1":[[')+'\n');
