// Map of the ten quarters for the invasions: data/therift/village/quarters.json, in coordinates of the island. Heart, cells of the service, arrival
// places of the rifts and accesses are searched on the placed blocks, on foot like a player or a monster: a missing place stops the script.
'use strict';
const VIDE=/_grass$|flower|carpet$|ivy$|roots|leaves$|_door$|rail$|candle|cobweb|mushroom$|sprouts|wheat$|berries$|shadow_roots$|_bush$|fence_gate$|structure_block/,BAS=/fence$|_wall$|pane$|lantern$|chain$|cluster|ladder|brazier|campfire|water$|_lamp$/;
/** Markers of each quarter: service, half-axes of its zone and cells of the service searched as close as possible. */
const Q={market:['trade','marche',[24,31]],gardens:['growth','jardins',[24,30]],watch:['lookout','guet',[42,28]],observatory:['forecast','observatoire',[28,26]],port:['salvage','port',[32,40]],artisans:['repair','artisans',[38,30]],chapel:['healing','chapelle',[38,24]],quarry:['ore','carriere',[28,24]],inn:['meal','auberge',[28,34]],lumber:['timber','bois',[24,22]],warehouse:['store','entrepot',[27,19]]};
const CENTRES={market:[24,94],gardens:[78,56],watch:[134,50],observatory:[202,56],port:[230,114],artisans:[172,170],chapel:[104,178],quarry:[84,207],inn:[40,146],lumber:[42,22],warehouse:[19,205]};
/**
 * Came after the others (31 December 2026): this is the one that moves aside, their outlines and posts do not move.
 */
const DERNIER='warehouse';
/**
 * Building where the invaders settle, one per quarter: box, place of the graft and cell in front of the door searched as close as possible.
 */
const QG={market:[[29,40,102,43,60,116],[37,41,109],[36,41,100]],gardens:[[77,43,54,93,52,62],[85,44,58],[74,44,58]],watch:[[119,45,37,133,85,51],[126,46,47],[126,45,54]],observatory:[[190,45,41,208,65,61],[205,46,54],[198,46,64]],port:[[218,44,77,232,58,105],[225,45,90],[225,44,108]],artisans:[[147,45,163,156,60,171],[151,46,167],[159,46,167]],chapel:[[94,46,174,120,62,186],[107,47,180],[91,47,180]],quarry:[[81,46,211,87,51,218],[84,47,215],[84,47,208]],inn:[[20,42,137,31,58,151],[25,44,144],[34,43,142]],lumber:[[27,42,1,39,56,15],[36,43,11],[33,40,20]],warehouse:[[3,47,203,27,60,213],[15,48,206],[15,48,200]]};
module.exports=function carte(g,S,nef,avant){
 // witness block, buried under the watchtower: as long as it is not there, this world does not have the town yet
 const preuve={p:[126,S.guet[1]-4,44],b:'therift:polished_rift_slate'};g.set(...preuve.p,preuve.b);if(avant[g.i(...preuve.p)]==g.c[g.i(...preuve.p)])throw Error('temoin : meme bloc qu avant');
 S.utile={market:[21,S.marche[1],97],watch:[129,S.guet[1],54],observatory:[196,S.observatoire[1],51],port:[236,S.port[1],111],artisans:[183,46,163],chapel:S.bassin,inn:[44,S.auberge[1],138],lumber:[40,S.bois[1],22],warehouse:[21,48,206]};const N=(x,y,z)=>g.name(x,y,z)||'',W=g.w,Z=g.d,H=g.h,I=(x,y,z)=>(y*Z+z)*W+x;
 // free cell / floor: a bottom slab placed on a block is not in the way
 const C=new Uint8Array(W*H*Z);{const M=g.pal.map(([n,p])=>VIDE.test(n)?0:BAS.test(n)?2:/_slab$/.test(n)&&p.type=='bottom'||/_stairs$/.test(n)&&p.half!='top'?3:1);for(let i=0;i<C.length;i++)C[i]=g.c[i]?M[g.c[i]-1]:0}
 const c=(x,y,z)=>x<0||y<0||z<0||x>=W||y>=H||z>=Z?2:C[I(x,y,z)],libre=(x,y,z)=>{const v=c(x,y,z);return!v||v==3&&c(x,y-1,z)==1};
 const sol=(x,y,z)=>{const v=c(x,y-1,z);return v==1||v==3};
 const large=(x,y,z)=>{let s=0;for(let a=0;a<2;a++)for(let b=0;b<2;b++){for(let v=0;v<3;v++)if(!libre(x+a,y+v,z+b))return false;if(sol(x+a,y,z+b))s++;else if(!sol(x+a,y-1,z+b)||!libre(x+a,y-1,z+b))return false}return s>0};
 const marche=(d,ok)=>{const v=new Int32Array(W*H*Z).fill(-1),q=[];for(const p of d)if(ok(...p)){v[I(...p)]=0;q.push(p)}for(let i=0;i<q.length;i++){const[x,y,z]=q[i],n=v[I(x,y,z)]+1;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]])for(const e of[0,1,-1]){const X=x+a,Y=y+e,O=z+b;if(X<0||O<0||X>W-3||O>Z-3||Y<1||Y>H-4||v[I(X,Y,O)]>=0||!ok(X,Y,O))continue;v[I(X,Y,O)]=n;q.push([X,Y,O]);break}}return{v,q}};
 const pres=(x,y,z,r,f)=>{let b=null;for(let a=-r;a<=r;a++)for(let e=-r;e<=r;e++)for(let v=-4;v<=5;v++){const d=Math.hypot(a,e)+Math.abs(v)*.4;if(f(x+a,y+v,z+e)&&(!b||d<b[0]))b=[d,[x+a,y+v,z+e]]}return b&&b[1]};
 const carre=(x,y,z,r,h,part=.6)=>{let s=0;for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++){for(let v=0;v<h;v++)if(C[I(x+a,y+v,z+b)]&&!(v==0&&libre(x+a,y,z+b)))return false;if(sol(x+a,y,z+b))s++;else if(!sol(x+a,y-1,z+b))return false}return s>=(2*r+1)**2*part};
 // real soil under a rift: neither a dock on stilts, nor the deck of the small airship
 const terre=([x,y,z])=>{for(let v=1;v<9;v++)if(!C[I(x,y-v,z)])return false;return true};
 const ids=Object.keys(Q),manque=[],liste=[],dedans=new Map();
 const masque=(x,z)=>{let b=null;for(const i of ids){const[X,Y]=CENTRES[i],[a,e]=Q[i][2],d=((x-X)/a)**2+((z-Y)/e)**2;if(d<1&&(!b||d<b[0]))b=[d,i]}return b&&!nef(x,z)&&!nef(x+3,z)&&!nef(x-3,z)&&!nef(x,z+3)&&!nef(x,z-3)?b[1]:null};
 for(let x=0;x<W;x++)for(let z=0;z<Z;z++){const i=masque(x,z);if(i)dedans.set(z*W+x,i)}
 // never two quarters stuck together (the team, 29 December 2026): both edges move back together, one cell at a time, until they leave ECART blocks. Heart, service
 // and stronghold stay inside
 const ECART=12,tenu=new Set(),brut=new Map(dedans);{const tient=(id,x0,z0,x1,z1,m)=>{for(let x=x0-m;x<=x1+m;x++)for(let z=z0-m;z<=z1+m;z++)if(dedans.get(z*W+x)==id)tenu.add(z*W+x)};
  for(const id of ids){const[B,G,P]=QG[id],s=S[Q[id][1]],u=S.utile[id];tient(id,B[0],B[2],B[3],B[5],1);tient(id,P[0],P[2],P[0],P[2],3);tient(id,s[0],s[2],s[0],s[2],5);if(u)tient(id,u[0],u[2],u[0],u[2],4)}tient('quarry',74,200,101,216,1);
  const V=[];for(let a=-ECART;a<=ECART;a++)for(let b=-ECART;b<=ECART;b++)if(a*a+b*b<=ECART*ECART)V.push([a,b]);
  for(let t=0;t<ECART*2;t++){const ote=[];for(const[c2,i]of dedans){if(tenu.has(c2))continue;const x=c2%W,z=c2/W|0;if([1,-1,W,-W].every(e=>dedans.get(c2+e)==i))continue;
    if(V.some(([a,b])=>{const X=x+a,O=z+b;if(X<0||O<0||X>=W||O>=Z)return false;const o=dedans.get(O*W+X);return o&&o!=i&&(o!=DERNIER)}))ote.push(c2)}if(!ote.length)break;for(const c2 of ote)dedans.delete(c2)}
  // a single piece per quarter, without a spike
  for(const id of ids){let maj=[];const vus=new Set();for(const[c2,i]of dedans){if(i!=id||vus.has(c2))continue;const f=[c2];vus.add(c2);for(let n=0;n<f.length;n++)for(const e of[1,-1,W,-W])if(dedans.get(f[n]+e)==id&&!vus.has(f[n]+e)){vus.add(f[n]+e);f.push(f[n]+e)}if(f.length>maj.length)maj=f}const M2=new Set(maj);for(const c2 of vus)if(!M2.has(c2))dedans.delete(c2)}
  for(let t=0;t<4;t++)for(const c2 of[...dedans.keys()])if(!tenu.has(c2)&&[1,-1,W,-W].filter(e=>dedans.get(c2+e)==dedans.get(c2)).length<2)dedans.delete(c2);
  // softened edge: hollows filled as long as the gap remains, spikes removed
  const R=[];for(let a=-5;a<=5;a++)for(let b=-5;b<=5;b++)if(a*a+b*b<=27)R.push([a,b]);const part=(x,z,i)=>{let n=0;for(const[a,b]of R)if(x+a>=0&&x+a<W&&dedans.get((z+b)*W+x+a)==i)n++;return n/R.length},loin=(x,z,i)=>!V.some(([a,b])=>{if(a*a+b*b>=100||x+a<0||x+a>=W)return false;const o=dedans.get((z+b)*W+x+a);return o&&o!=i&&o!=DERNIER});
  for(let t=0;t<6;t++){const plus=[],moins=[];for(const[c2,i]of brut){const x=c2%W,z=c2/W|0,la=dedans.get(c2)==i;if(la?tenu.has(c2):0)continue;const q=part(x,z,i);if(!la&&q>.5&&loin(x,z,i))plus.push([c2,i]);else if(la&&q<.36&&[1,-1,W,-W].some(e=>!brut.has(c2+e)||dedans.get(c2+e)!=i))moins.push(c2)}for(const[c2,i]of plus)dedans.set(c2,i);for(const c2 of moins)dedans.delete(c2)}
  let min=1e9,qui='';const E=[...dedans].filter(([c2,i])=>[1,-1,W,-W].some(e=>dedans.get(c2+e)!=i));for(const[c2,i]of E)for(const[c3,j]of E)if(i<j){const d=Math.hypot(c2%W-c3%W,(c2/W|0)-(c3/W|0));if(d<min){min=d;qui=i+' '+j}}console.log('  ecart entre quartiers',min.toFixed(1),qui);if(min<8)manque.push('quartiers trop proches : '+qui+' '+min.toFixed(1))}
 for(const id of ids){const[service,cle]=Q[id],s=S[cle],coeur=pres(s[0],s[1],s[2],7,(x,y,z)=>carre(x,y,z,1,4,1)&&large(x,y,z));if(!coeur){manque.push(id+' : coeur');continue}
  let x0=1e9,z0=1e9,x1=-1,z1=-1,y0=1e9,y1=-1;for(const[c2,i]of dedans)if(i==id){const x=c2%W,z=c2/W|0;x0=Math.min(x0,x);x1=Math.max(x1,x);z0=Math.min(z0,z);z1=Math.max(z1,z);for(let y=H-1;y>=30;y--)if(g.c[I(x,y,z)]){y1=Math.max(y1,y);break}for(let y=30;y<H;y++)if(g.c[I(x,y,z)]!=avant[I(x,y,z)]){y0=Math.min(y0,y);break}}
  const mask=[];for(let z=z0;z<=z1;z++){let l='';for(let x=x0;x<=x1;x++)l+=dedans.get(z*W+x)==id?'#':'.';mask.push(l)}
  // accesses two wide, three high: to the outside and into the airship
  const{v,q}=marche([coeur],large);const dehors=q.some(([x,,z])=>!x||x<2),nav=q.filter(([x,,z])=>((x-128)/76)**2+((z-114)/33)**2<1).length;
  if(!dehors)manque.push(id+' : pas d acces depuis la route de l aire');if(nav<20)manque.push(id+' : pas d acces depuis le dirigeable');
  // rifts: 5 x 5, 7 high, 26-46 steps from the heart, far from one another
  const cand=q.map(p=>[p,Math.hypot(p[0]-coeur[0],p[2]-coeur[2])]).filter(([p,d])=>d>=25&&d<=45&&!nef(p[0],p[2])&&terre(p)&&p[0]>4&&p[2]>4&&p[0]<246&&p[2]<Z-4&&carre(p[0],p[1],p[2],2,7));
  const arr=[];while(arr.length<3){let b=null;for(const[p,d]of cand){const m=arr.length?Math.min(...arr.map(o=>Math.hypot(o[0]-p[0],o[2]-p[2]))):d;if(m>=16&&(!b||m>b[0]))b=[m,p]}if(!b)break;arr.push(b[1])}
  if(arr.length<2)manque.push(id+' : '+arr.length+' place(s) d arrivee');
  const autre=(x,z)=>Math.max(Math.abs(x-coeur[0]),Math.abs(z-coeur[2]))>1;let utile=[];
  if(service=='ore'){const P=[];for(const[x,y,z]of q){if(Math.hypot(x-84,z-207)>20)continue;for(const[a,b]of[[2,0],[-1,0],[0,2],[0,-1]])for(const e of[0,1]){const X=x+a,O=z+b,Y=y+e;if(/:(riftstone|cobbled_riftstone|.*_ore)$/.test(N(X,Y,O))&&/:(riftstone|cobbled_riftstone|.*_ore)$/.test(N(X,Y+1,O))&&!P.some(p=>Math.hypot(p[0]-X,p[1]-Y,p[2]-O)<4))P.push([X,Y,O])}}utile=P.slice(0,12);if(utile.length<8)manque.push(id+' : '+utile.length+' filons')
   for(const p of utile)g.set(...p,null)}
  else if(service!='growth'){const u=S.utile[id];const p=id=='chapel'?u:pres(...u,4,(x,y,z)=>!C[I(x,y,z)]&&!C[I(x,y+1,z)]&&c(x,y-1,z)==1&&autre(x,z));if(!p)manque.push(id+' : case du service');else{utile=[p];g.set(...p,null)}}
  liste.push({id,service,box:[x0,Math.max(0,y0-1),z0,x1,Math.min(H-1,y1+2),z1],mask,heart:coeur,useful:utile,arrivals:arr});
  console.log(' ',id,service,'coeur',coeur.join(' '),'cases',utile.map(p=>p.join(' ')).join(', '),'failles',arr.map(p=>p.join(' ')).join(', '),'atteint',q.length,'dirigeable',nav)}
 // posts: on each side of the streets, on the edge of the zone, off the paving; placed by the game, never in the tiles
 {const PAVE=/:(small_riftstone_bricks|cobbled_riftstone|mossy_riftstone|riftstone|polished_riftstone|polished_rift_slate|riftstone_bricks|small_riftstone_brick_slab|dusk_planks)$/,reel=marche([liste[0].heart],large).v,toutes=[],voie=[[63,11],[65,35],[50,52],[47,76],[30,93]];
  const surf=(x,z)=>{for(let y=75;y>30;y--)if(reel[I(x,y,z)]>=0)return y;return-1},rue=(x,z)=>{const y=surf(x,z);return y>0&&(PAVE.test(N(x,y-1,z))||PAVE.test(N(x,y,z)))};
  const occupe=new Set();for(const l of liste)for(const p of[l.heart,...l.useful,...(l.id==DERNIER?[]:l.arrivals)])for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++)occupe.add((p[2]+b)*W+p[0]+a);
  const pied=(x,z)=>{for(let y=75;y>30;y--)if(C[I(x,y-1,z)]==1){for(let v=0;v<3;v++)if(C[I(x,y+v,z)])return-1;return/grass_block|_dirt$|riftstone|slate|planks$|moss_block/.test(N(x,y-1,z))?y:-1}return-1};
  for(const l of liste){const bord=[];for(const[c2,i]of dedans){if(i!=l.id)continue;const x=c2%W,z=c2/W|0;if(x<2||z<2||x>W-3||z>Z-3)continue;if([[1,0],[-1,0],[0,1],[0,-1]].some(([a,b])=>dedans.get((z+b)*W+x+a)!=l.id))bord.push([x,z])}
   const E=[],R=bord.filter(([x,z])=>rue(x,z)),vus=new Set();for(const p of R){if(vus.has(p))continue;vus.add(p);const q=[p];for(let i=0;i<q.length;i++)for(const o of R)if(!vus.has(o)&&Math.max(Math.abs(o[0]-q[i][0]),Math.abs(o[1]-q[i][1]))<=2){vus.add(o);q.push(o)}if(q.length>1)E.push(q)}
   E.sort((a,b)=>b.length-a.length);l.gates=[];
   for(const q of E){if(l.gates.length>8)break;const mx=q.reduce((s,p)=>s+p[0],0)/q.length,mz=q.reduce((s,p)=>s+p[1],0)/q.length,K=[];
    for(const[x,z]of bord)for(const[a,b]of[[0,0],[1,0],[-1,0],[0,1],[0,-1]]){const X=x+a,O=z+b,d=Math.hypot(X-mx,O-mz);if(dedans.get(O*W+X)!=l.id||d>q.length/2+6||occupe.has(O*W+X)||nef(X,O)||voie.some(v=>Math.abs(v[0]-X)<2&&Math.abs(v[1]-O)<2)||PAVE.test(N(X,(pied(X,O)||1)-1,O))||toutes.some(t=>Math.hypot(t[0]-X,t[2]-O)<3))continue;const y=pied(X,O),yr=surf(Math.round(mx),Math.round(mz));if(y<0||yr>0&&Math.abs(y-yr)>4)continue;K.push([d,[X,y,O]])}
    K.sort((a,b)=>a[0]-b[0]);if(!K.length)continue;const u=K[0][1],w=K.map(e=>e[1]).find(p=>(p[0]-mx)*(u[0]-mx)+(p[2]-mz)*(u[2]-mz)<0&&Math.hypot(p[0]-u[0],p[2]-u[2])>=4);for(const p of w?[u,w]:[u]){l.gates.push(p);toutes.push(p)}}
   // not enough streets at the edge: posts spread apart from one another, where people walk
   while(l.gates.length<5){let b=null;for(const[x,z]of bord){const y=pied(x,z);if(y<0||surf(x,z)!=y||occupe.has(z*W+x)||nef(x,z)||voie.some(v=>Math.abs(v[0]-x)<2&&Math.abs(v[1]-z)<2))continue;const m=Math.min(99,...toutes.map(t=>Math.hypot(t[0]-x,t[2]-z)));if(m>=9&&(!b||m>b[0]))b=[m,[x,y,z]]}if(!b)break;l.gates.push(b[1]);toutes.push(b[1])}
   if(l.gates.length<4)manque.push(l.id+' : '+l.gates.length+' borne(s)')}
  // with the posts placed, everything stays accessible in width
  for(const p of toutes)for(let v=0;v<3;v++)C[I(p[0],p[1]+v,p[2])]=1;const{v}=marche([liste[0].heart],large);
  for(const l of liste){for(const p of[l.heart,...l.arrivals])if(v[I(...p)]<0)manque.push(l.id+' : bornes en travers de '+p.join(' '));console.log(' ',l.id,'bornes',l.gates.map(p=>p.join(' ')).join(', '))}
  for(const p of toutes)for(let v=0;v<3;v++)C[I(p[0],p[1]+v,p[2])]=0}
 // strongholds: the graft has room around it, and one goes from it to the door then to the heart over two wide and three high
 for(const l of liste){const[B,G,P]=QG[l.id],dans=(x,y,z)=>x>=B[0]&&x<=B[3]&&y>=B[1]&&y<=B[4]&&z>=B[2]&&z<=B[5],place=(x,y,z)=>{let n=0;for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)if(large(x+a,y,z+b)||large(x+a-1,y,z+b)||large(x+a,y,z+b-1)||large(x+a-1,y,z+b-1))n++;return n};
  let gr=null;for(let x=B[0]+1;x<B[3];x++)for(let y=B[1];y<=B[1]+4;y++)for(let z=B[2]+1;z<B[5];z++)if(!C[I(x,y,z)]&&!C[I(x,y+1,z)]&&!C[I(x,y+2,z)]&&c(x,y-1,z)==1&&!l.useful.some(u=>Math.hypot(u[0]-x,u[2]-z)<2.5)){const s=place(x,y,z)-Math.hypot(x-G[0],z-G[2])*1.5-Math.abs(y-G[1])*4;if(!gr||s>gr[0])gr=[s,[x,y,z],place(x,y,z)]}
  if(!gr){manque.push(l.id+' : greffe');continue}const p=gr[1],porte=pres(...P,4,(x,y,z)=>large(x,y,z)&&!dans(x,y,z)&&!dans(x+1,y,z+1));if(!porte){manque.push(l.id+' : porte du repaire');continue}
  C[I(...p)]=1;C[I(p[0],p[1]+1,p[2])]=1;const{v,q}=marche([porte],large),ici=q.filter(o=>dans(...o)&&dans(o[0]+1,o[1],o[2]+1)&&Math.hypot(o[0]+.5-p[0],o[2]+.5-p[2])<=6&&Math.hypot(o[0]+.5-p[0],o[2]+.5-p[2])>=1.5),loin=ici.length?Math.min(...ici.map(o=>v[I(...o)])):-1;
  if(ici.length<8)manque.push(l.id+' : '+ici.length+' places autour de la greffe');if(v[I(...l.heart)]<0)manque.push(l.id+' : de la porte du repaire au coeur');C[I(...p)]=C[I(p[0],p[1]+1,p[2])]=0;
  for(const[n,o]of[['coeur',l.heart],['greffe',p],...l.useful.map(o=>['service',o])])if(dedans.get(o[2]*W+o[0])!=l.id)manque.push(l.id+' : '+n+' hors du quartier');
  l.stronghold={box:B,graft:p,door:porte};console.log(' ',l.id,'repaire greffe',p.join(' '),'libre',gr[2]+'/25','porte',porte.join(' '),'places',ici.length,'pas greffe-porte',loin,'porte-coeur',v[I(...l.heart)])}
 return{liste,manque,preuve,marche,libre,sol,large}};
