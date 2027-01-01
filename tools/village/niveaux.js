// Living town: what changes block by block between the ruin and each repaired quarter, and the places of the residents (beds, workstations, meals, strolls,
// construction). Two states per quarter, never an intermediate state (the team, 31 December 2026). Writes data/therift/village/town.json and village/levels/<id>_1.bin.gz.
// node tools/village/niveaux.js          (20 s; to be run again after any touch-up of the town in the tiles)
'use strict';
const fs=require('fs'),path=require('path'),R=path.join(__dirname,'../..'),V=R+'/src/main/resources/data/therift/village/',TU=R+'/src/main/resources/data/therift/structure/crash_island';
const{ruine,copie}=require('./niveaux/lit.js'),F=require('./refonte.js'),{CASES}=require('./entrepot.js');
const O=[520,60,250],S=[296,140,256],[W,H,D]=S,D4=[[0,-1,'north'],[1,0,'east'],[0,1,'south'],[-1,0,'west']];
const QJ=JSON.parse(fs.readFileSync(V+'quarters.json')).quarters,PL=JSON.parse(fs.readFileSync(F.DIR+'places.json'));
const IDS=['lumber','inn','warehouse','gardens','quarry','artisans','market','chapel','watch','port','observatory'],SHIP=IDS.length,NOMS=[...IDS,'airship'];
const isl=([x,y,z])=>[x+O[0],y+O[1],z+O[2]],loc=([x,y,z])=>[x-O[0],y-O[1],z-O[2]],K=(x,y,z)=>(y*D+z)*W+x,de=k=>[k%W,(k/(W*D))|0,((k/W)|0)%D];
// ---------------------------------------------------------------- on foot (2 high, a step of one block, wooden doors crossed)
const LIBRE=/:(rift_short_grass|tall_rift_grass|golden_grass|.*_flower|.*_sprouts|rift_ivy|hanging_roots|hanging_roots_plant|.*_carpet|glow_mushroom|ash_mushroom|.*_door|shard_wheat|shadow_roots|lantern_berries|rift_berry_bush|mist_bulb_plant|black_fern|.*_sapling|pale_lichen|torch|wall_torch|ladder|rope_ladder|canvas_rug.*|rail|sawdust|pennants.*|hung_laundry.*|canvas_curtain|.*_banner|light|.*_grass|.*_lichen)$/;
const haut=(g,x,y,z)=>{const n=g.name(x,y,z);if(!n||LIBRE.test(n))return 0;const p=g.props(x,y,z)||{};if(/_slab$/.test(n))return p.type=='bottom'?.5:1;if(/_(fence|wall|fence_gate)$/.test(n))return 1.5;if(/_trapdoor$/.test(n))return p.open=='true'?1.2:p.half=='bottom'?.19:1;if(/_farmland$/.test(n))return .94;if(/water|lava|campfire|bed$|bunk|hammock|lantern|lamp|chain|rope|barrier/.test(n))return 1.3;return 1};
const debout=(g,x,y,z)=>{if(x<1||z<1||x>=W-1||z>=D-1||y<2)return false;const f=haut(g,x,y,z);if(f>.5||haut(g,x,y+1,z)>0||f>.3&&haut(g,x,y+2,z)>0)return false;const s=haut(g,x,y-1,z);return f>.3||s>.85&&s<=1};
const marche=(g,[x,y,z],max=1e9)=>{const V=new Map([[K(x,y,z),0]]);let q=[[x,y,z]];while(q.length){const n=[];for(const[a,b,c]of q){const d=V.get(K(a,b,c));if(d>=max)continue;for(const[dx,dz]of D4)for(let dy=1;dy>=-1;dy--){const X=a+dx,Y=b+dy,Z=c+dz,k=K(X,Y,Z);if(V.has(k)||!debout(g,X,Y,Z))continue;if(dy==1&&haut(g,a,b+2,c)>0||dy==-1&&haut(g,X,b+1,Z)>0)continue;V.set(k,d+1);n.push([X,Y,Z])}}q=n}return V};
// ---------------------------------------------------------------- whose each column is: its quarter, its lone house, the airship, otherwise the nearest
// quarter
const own=new Int8Array(W*D).fill(-1),coque=(x,z)=>((x+O[0]-668)/80)**2+((z+O[2]-384)/38)**2;
IDS.forEach((id,i)=>{const q=QJ.find(q=>q.id==id);q.mask.forEach((l,j)=>[...l].forEach((v,k)=>{if(v=='#')own[(q.box[2]+j-O[2])*W+q.box[0]+k-O[0]]=i}))});
for(let z=0;z<D;z++)for(let x=0;x<W;x++)if(own[z*W+x]<0&&coque(x,z)<=1.08)own[z*W+x]=SHIP;
const pres=[];for(let r=0,c=[];r<60;r++){if(!r)own.forEach((o,k)=>{if(o>=0){pres[k]=o;c.push(k)}});const n=[];for(const k of c)for(const e of[1,-1,W,-W]){const u=k+e;if(u<0||u>=W*D||Math.abs(u%W-k%W)>1||pres[u]!==undefined)continue;pres[u]=pres[k];n.push(u)}c=n}
for(const[,,x0,z0,x1,z1]of PL.maisons){const v=new Array(IDS.length).fill(0);for(let x=x0-2;x<=x1+2;x++)for(let z=z0-2;z<=z1+2;z++){const o=pres[(z-O[2])*W+x-O[0]];if(o<SHIP)v[o]++}let b=v.indexOf(Math.max(...v));for(let x=x0-2;x<=x1+2;x++)for(let z=z0-2;z<=z1+2;z++){const k=(z-O[2])*W+x-O[0];if(own[k]<0)own[k]=b}}
for(let k=0;k<W*D;k++)if(own[k]<0)own[k]=pres[k]??SHIP;
// ---------------------------------------------------------------- the ruin of the tiles, and everything the repair changes
// in it
const RU=ruine(TU,O,S),TOUT=F.lire(F.DIR+'repare.bin.gz'),P=copie(RU),lots=NOMS.map(()=>[]);let ecarts=0;const txt=(n,p)=>{const e=Object.entries(p||{}).sort((a,b)=>a[0]<b[0]?-1:1);return n?n+(e.length?'['+e.map(a=>a.join('=')).join(',')+']':''):''};
const mettre=(g,[x,y,z],s)=>{if(!s)g.set(x,y,z,null);else g.set(x,y,z,...F.etat(s))};
for(const[x,y,z,a,b]of TOUT){const p=loc([x,y,z]);if(txt(RU.name(...p),RU.props(...p)).replace('[snowy=false]','')!=a.replace('[snowy=false]','')){if(ecarts++<8)console.log('  ruine changee en',x,y,z,':',txt(RU.name(...p),RU.props(...p)),'au lieu de',a)}mettre(P,p,b);lots[own[p[2]*W+p[0]]].push([x,y,z,a,b])}
if(ecarts)console.log('***',ecarts,'cases : la ruine des tuiles ne correspond plus aux dessins');
// a bed, a door or a two-cell post belongs to only one quarter
{let n=0;const d={north:[0,-1],south:[0,1],east:[1,0],west:[-1,0]};for(const g of[RU,P])for(let y=1;y<H;y++)for(let z=1;z<D-1;z++)for(let x=1;x<W-1;x++){const m=g.name(x,y,z);if(m&&/_bed$|bunk|hammock/.test(m)){const p=g.props(x,y,z);if(p.part=='foot'){const e=d[p.facing];if(own[z*W+x]!=own[(z+e[1])*W+x+e[0]]){n++;console.log('  lit a cheval',isl([x,y,z]).join(' '))}}}}if(n)console.log('***',n,'lits a cheval')}
// ---------------------------------------------------------------- game settings: cost (wood, stone, food, metal, canvas), work in seconds, effects
const REGLE={lumber:{cost:[32,0,0,0,0],work:240,jobs:5,yield:12},inn:{cost:[96,48,0,0,0],work:420,jobs:2,beds:12},
 warehouse:{cost:[128,64,0,0,0],work:480,jobs:2,yield:0,store:999},gardens:{cost:[96,32,8,0,0],work:420,jobs:5,yield:4,canvas:2},
 quarry:{cost:[128,64,0,8,0],work:480,jobs:0},artisans:{cost:[192,96,0,24,0],work:600,jobs:0},market:{cost:[192,64,0,0,24],work:600,jobs:0},chapel:{cost:[160,160,24,0,8],work:600,jobs:0},
 watch:{cost:[160,192,0,24,0],work:660,jobs:0},port:{cost:[256,96,0,24,24],work:720,jobs:0},observatory:{cost:[192,192,0,48,8],work:780,jobs:0}};
const GESTE=t=>/foyer|fourneau|cuisine|conserverie|cantine|comptoir des bocaux/.test(t)?'cook':/tas|grumes|buches|arbre/.test(t)?'chop':/champ|semis|plates|potager|rigole|jardin/.test(t)?'farm':/etabli|enclume|lame|banc|machine|treuil|meule|taille|nacelle|echafaud|bloc|filon|front|forge/.test(t)?'hammer':'idle';
const vers=(a,b)=>{const dx=b[0]-a[0],dz=b[2]-a[2];return Math.abs(dx)>Math.abs(dz)?dx>0?'east':'west':dz>0?'south':'north'};
const espace=(l,k,e)=>{const s=[];for(const p of l){if(s.length>=k)break;if(s.every(o=>Math.hypot(o[0]-p[0],o[2]-p[2])>=e))s.push(p)}return s};
const tri=T=>{const fin=c=>/_bed|bunk|hammock|_door|lantern|lamp|grass|flower|torch|water|shard_wheat|berries|pane|carpet|rug|pennants|laundry|curtain|sawdust|ladder|potted|cluster|banner/.test(c[4])?1:0;return[...T.filter(c=>!c[4]).sort((a,b)=>b[1]-a[1]),...T.filter(c=>c[4]).sort((a,b)=>fin(a)-fin(b)||a[1]-b[1]||a[0]-b[0]||a[2]-b[2])]};
const cote=(A,lits)=>{for(const[x,y,z]of lits)for(const[a,b]of D4)for(const e of[0,1,-1])if(A.has(K(x+a,y+e,z+b)))return[x+a,y+e,z+b];return null};
const out={comment:'Ecrit par tools/village/niveaux.js. Ressources : bois, pierre, vivres, metal, toile. Places : [x, y, z, regard] dans l\'ile.',quarters:[]};
fs.mkdirSync(V+'levels',{recursive:true});for(const f of fs.readdirSync(V+'levels'))if(!/_0\.bin/.test(f))fs.unlinkSync(V+'levels/'+f);
IDS.forEach((id,qi)=>{const q=QJ.find(q=>q.id==id),heart=loc(q.heart),L=REGLE[id],g=copie(RU);for(const c of lots[qi])mettre(g,loc(c),c[4]);
 const mien=(x,z)=>own[z*W+x]==qi,chez=(x,z)=>{const l=q.mask[z+O[2]-q.box[2]];return!!l&&l[x+O[0]-q.box[0]]=='#'};
 const interdit=new Set();const garde=(p,h=2)=>{const[x,y,z]=loc(p);for(let v=-1;v<=h;v++)interdit.add(K(x,y+v,z))};garde(q.heart);for(const u of q.useful)garde(u);for(const b of q.gates)garde(b);garde(q.stronghold.graft,3);garde(q.stronghold.door);
 // what can be reached on foot, whether the rest of the town is still in ruins or already repaired
 const seul=marche(g,heart,260),fini=marche(P,heart,260),A=new Map([...seul].filter(([k])=>fini.has(k)));
 const tout=[...A].map(([k,d])=>[...de(k),d]).filter(p=>chez(p[0],p[2])&&!interdit.has(K(p[0],p[1],p[2]))),pr=tout.slice().sort((a,b)=>a[3]-b[3]);
 const pose=(l,geste)=>l.map(p=>[...isl(p),p[4],geste]);
 // beds: those the drawing has placed
 const source=PL.quartiers[id]?.lits.map(l=>l.map(loc))??(()=>{const o=[];for(let y=20;y<H;y++)for(let z=0;z<D;z++)for(let x=0;x<W;x++)if(chez(x,z)&&/_bed$|bunk|hammock/.test(g.name(x,y,z)||'')){const p=g.props(x,y,z);if(p.part=='foot'){const e=D4.find(d=>d[2]==p.facing);o.push([[x,y,z],[x+e[0],y,z+e[1]]])}}return o})();
 let beds=source.map(l=>{const s=cote(A,l);if(!s)console.log('  lit inaccessible',id,isl(l[0]).join(' '));return s&&[...isl(l[0]),...isl(s),vers(l[0],l[1])]}).filter(Boolean);const nb=beds.length;if(L.beds)beds=beds.slice(0,L.beds);
 // workstations: those of the drawing, turned towards their work
 let work=(PL.quartiers[id]?.travail||[]).map(([c,r,t])=>{const p=loc(c);const k=[0,1,-1].map(v=>K(p[0],p[1]+v,p[2])).find(k=>A.has(k));if(k===undefined){console.log('  poste inaccessible',id,t,c.join(' '));return null}return[...isl(de(k)),vers(c,r),GESTE(t)]}).filter(Boolean);
 if(id=='gardens'){const c=pr.map(p=>{const d=D4.find(([a,b])=>/shard_wheat|lantern_berries|shadow_roots/.test(g.name(p[0]+a,p[1],p[2]+b)||''));return d&&!/farmland/.test(g.name(p[0],p[1]-1,p[2])||'')?[...p,d[2]]:null}).filter(Boolean);c.sort((a,b)=>((a[0]*7+a[2]*13)%17)-((b[0]*7+b[2]*13)%17));work=[...pose(espace(c,8,5),'farm'),...work.filter(w=>w[4]!='farm')]}
 if(id=='lumber'){const nm=(x,y,z)=>g.name(x,y,z)||'',BATI=/_(planks|slab|stairs|fence|door|trapdoor|wall|bricks|pane|glass|canvas|bed)$|lantern|lamp|chain|rope/;
  const arbre=(x,y,z)=>{for(let v=0;v<4;v++)if(!/_log$/.test(nm(x,y+v,z)))return false;let f=0;for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++)for(let v=-1;v<14;v++){const m=nm(x+a,y+v,z+b);if(BATI.test(m))return false;if(/_leaves$/.test(m))f++}return f>=15};
  const t=[...A].map(([k,d])=>[...de(k),d]).filter(p=>p[3]<70&&own[p[2]*W+p[0]]==qi).map(p=>{const d=D4.find(([a,b])=>arbre(p[0]+a,p[1],p[2]+b));return d?[...p,d[2]]:null}).filter(Boolean);work.push(...pose(espace(t,4,6),'chop'))}
 if(id=='warehouse'){const c=pr.filter(p=>p[1]==108-O[1]&&p[2]==478-O[2]&&p[0]>543-O[0]&&p[0]<567-O[0]).map(p=>[...p,'south']);work=pose(espace(c,5,4),'carry')}
 const eat=[];if(id=='inn'){const u=loc(q.useful[0]),c=pr.filter(p=>Math.abs(p[1]-u[1])<=1&&Math.abs(p[0]-u[0])+Math.abs(p[2]-u[2])<=3).map(p=>[...p,vers(p,u)]);work=pose(espace(c,3,2),'cook');
  // at the table: next to a table or a counter, otherwise around the cooking pot
  const t=pr.map(p=>{const e=D4.find(([a,b])=>/castaway_table|counter|_table$/.test(g.name(p[0]+a,p[1],p[2]+b)||''));return e?[...p,e[2]]:null}).filter(Boolean);eat.push(...pose(espace(t,16,1.4),'eat'));
  if(eat.length<16)eat.push(...pose(espace(pr.filter(p=>{const d=Math.hypot(p[0]-u[0],p[2]-u[2]);return d>=3.4&&d<9&&Math.abs(p[1]-u[1])<=2}).map(p=>[...p,vers(p,u)]),16-eat.length,1.9),'eat'))}
 const prom=tout.filter(p=>{for(let v=2;v<20;v++)if(g.name(p[0],p[1]+v,p[2]))return false;return D4.every(([a,b])=>A.has(K(p[0]+a,p[1],p[2]+b)))&&!/farmland/.test(g.name(p[0],p[1]-1,p[2])||'')});prom.sort((a,b)=>((a[0]*31+a[2]*17)%101)-((b[0]*31+b[2]*17)%101));
 const stroll=pose(espace(prom,8,6).map(p=>[...p,'south']),'talk');
 // no trade in this place: the workstations serve the strollers, so the quarter is alive
 if(!L.jobs){const c=espace(work,10,4);stroll.push(...c.map(w=>[...w.slice(0,4),w[4]=='hammer'||w[4]=='chop'?'idle':w[4]]));work=[]}
 // workstations and scaffolding of the construction: against the walls that change
 const Aa=marche(RU,heart,200),mont=new Int16Array(W*D);for(const[x,y,z,,b]of lots[qi]){const p=loc([x,y,z]);if(b&&p[1]>=30&&haut(g,...p)>=1)mont[p[2]*W+p[0]]++}
 const bord=pr.map(p=>{if(!Aa.has(K(p[0],p[1],p[2])))return null;const d=D4.find(([a,b])=>mont[(p[2]+b)*W+p[0]+a]>=2);return d?[...p,d[2]]:null}).filter(Boolean);bord.sort((a,b)=>((a[0]*13+a[2]*29)%67)-((b[0]*13+b[2]*29)%67));const build=pose(espace(bord,8,4),'hammer');
 const ech=[],vus=[],vide=(x,y,z)=>!g.name(x,y,z)&&!RU.name(x,y,z);
 for(const p of bord){if(ech.length>260)break;const d=D4.find(e=>e[2]==p[4]),t=[d[1],d[0]];if(vus.some(k=>Math.hypot(k[0]-p[0],k[2]-p[2])<9))continue;const l=[];let bon=true;for(let i=-3;i<=3&&bon;i++){const X=p[0]+t[0]*i,Z=p[2]+t[1]*i,y=p[1];for(let v=0;v<8;v++)if(!vide(X,y+v,Z)||interdit.has(K(X,y+v,Z)))bon=false;if(!haut(g,X,y-1,Z)||!haut(RU,X,y-1,Z))bon=false;for(const e of[3,6])l.push([X,y+e,Z,'therift:dusk_slab[type=top,waterlogged=false]']);if(i%3==0&&i)for(let v=0;v<8;v++)if(v!=3&&v!=6)l.push([X,y+v,Z,'therift:dusk_fence[east=false,north=false,south=false,waterlogged=false,west=false]'])}if(!bon)continue;vus.push(p);ech.push(...l)}
 const T=tri(lots[qi]),ko=F.ecrire(V+`levels/${id}_1.bin.gz`,T,ech.map(c=>[...isl(c),c[3]]))/1024|0;
 const{beds:max,...reste}=L,lv={...reste,places:{beds,work,eat,stroll,build}};
 console.log(id,'blocs',T.length,'| a pied',A.size,'avant',Aa.size,'| lits',beds.length+'/'+nb,'postes',work.length,'repas',eat.length,'promenade',stroll.length,'chantier',build.length,'echafaud',ech.length,ko+' Ko');
 if(work.length<L.jobs)console.log('   *** MANQUE des postes');if(!A.has(K(...loc(q.stronghold.graft))))console.log('   *** greffe inaccessible',q.stronghold.graft);
 for(const b of q.gates)for(const[e,h]of[['seul',g],['tout repare',P]])if(!debout(h,...loc(b)))console.log('   *** borne bouchee',e,b.join(' '));
 for(const o of QJ)if(!marche(g,heart).has(K(...loc(o.heart))))console.log('   *** COUPE de',o.id);
 // harvests to bring back: three cells abreast against a wall, two high, in plain sight, without cutting the way
 let tas={};if(L.yield){const pris=new Set([...work,...eat,...stroll,...build,...beds.map(b=>b.slice(3))].map(p=>K(...loc(p)))),B=marche(g,heart,60);let bon=null;
  for(const[x,y,z]of pr.filter(p=>p[3]>4&&p[3]<60)){for(const[a,b,f]of D4){const l=[-1,0,1].map(i=>[x+b*i,y,z+a*i]),dv=l.map(([p,,r])=>[p-a,y,r-b]);
   if(!l.every(([p,,r])=>A.has(K(p,y,r))&&!pris.has(K(p,y,r))&&!interdit.has(K(p,y,r))&&chez(p,r)&&haut(g,p,y-1,r)==1&&!/farmland|canvas/.test(g.name(p,y-1,r))&&!g.name(p,y,r)&&!g.name(p,y+1,r)&&haut(g,p+a,y,r+b)>=1&&!/_door$|_log$/.test(g.name(p+a,y,r+b)||'')&&[-1,0,1].every(v=>[-1,0,1].every(w=>!/_door$/.test(g.name(p+v,y,r+w)||''))))||!dv.every(p=>A.has(K(...p)))||![-1,0,1].every(i=>[1,2,3].every(v=>{const X=x+b*i-a*v,Z=z+a*i-b*v;return[0,1,2].every(h=>haut(g,X,y+h,Z)==0||h==0&&v==3)})))continue;
   const av=l.map(p=>g.c[g.i(...p)]);l.forEach(p=>g.set(...p,'therift:dusk_log',{axis:'y'}));const apres=marche(g,heart,60).size;l.forEach((p,i)=>{g.c[g.i(...p)]=av[i]});if(B.size-apres<=3){bon={l,dv,f};break}}if(bon)break}
  if(!bon)console.log('  *** AUCUNE PLACE pour les recoltes',id);else{const xs=bon.l.map(p=>p[0]),zs=bon.l.map(p=>p[2]),y=bon.l[0][1];tas={pile:[...isl([Math.min(...xs),y,Math.min(...zs)]),...isl([Math.max(...xs),y+1,Math.max(...zs)])],front:[...isl(bon.dv[1]),bon.f,'idle']};console.log(id,'recoltes',tas.pile.join(' '),'a',A.get(K(...bon.dv[1])),'pas du coeur')}}
 if(id=='warehouse')for(const[n,a,b]of CASES)for(let x=a;x<=b;x++)for(let z=479;z<=482;z++)for(let y=107;y<=111;y++){const p=[x+540-O[0],y-O[1],z-O[2]];if(y==107?haut(g,...p)!=1:g.name(...p))console.log('   *** case de la reserve genee',n,isl(p).join(' '),g.name(...p))}
 out.quarters.push({id,...tas,...(id=='warehouse'?{stock:CASES.map(([,a,b])=>[a+540,108,479,b+540,111,482])}:{}),levels:[lv]})});
// ---------------------------------------------------------------- the airship, without construction to pay for: it repairs itself as the town progresses
// (asked by the team)
{const g=copie(RU);for(const c of lots[SHIP])mettre(g,loc(c),c[4]);const T=tri(lots[SHIP]),debut=loc([700,107,378]),A=marche(g,debut),B=marche(RU,debut);console.log('dirigeable blocs',T.length,(F.ecrire(V+'levels/airship_1.bin.gz',T)/1024|0)+' Ko, a pied',A.size,'avant',B.size);
 // Varga has the last bed; the three leaders, who arrived first, have their cabin
 const lits=(h,M,l)=>l.map(([x,y,z])=>{const n=h.name(...loc([x,y,z])),p=h.props(...loc([x,y,z]));if(!/bunk|hammock|_bed$/.test(n||'')){console.log('   *** pas de lit',x,y,z,n);return null}const f=D4.find(d=>d[2]==p.facing),s=p.part=='head'?-1:1,s2=cote(M,[loc([x,y,z]),loc([x+f[0]*s,y,z+f[1]*s])]);if(!s2){console.log('   *** lit inaccessible',x,y,z);return null}return[x,y,z,...isl(s2),p.facing]}).filter(Boolean);
 const place=e=>{if(![1,0,-1].some(v=>{const p=loc(e);return A.has(K(p[0],p[1]+v,p[2]))}))console.log('   *** place inaccessible',e.join(' '));return e};
 out.refuge=lits(RU,B,[[694,107,380],[694,110,373],[696,110,373],[694,107,373],[696,107,373]]);
 out.airship=[{desk:[682,114,377,'east'],captain:place([679,114,377,'east','talk']),council:[place([681,114,373,'south','talk']),place([681,114,381,'north','talk']),place([679,114,379,'east','talk'])],beds:lits(g,A,[[708,107,373],[710,107,373],[712,107,373],[694,107,380],[694,110,373],[696,110,373],[694,107,373],[696,107,373],[712,107,380]])}]}
fs.writeFileSync(V+'town.json',JSON.stringify(out).replace(/\{"id"/g,'\n{"id"').replace(/"(beds|work|eat|stroll|build|airship)":\[\[/g,'\n  "$1":[[')+'\n');
// ---------------------------------------------------------------- pieces that hold on to nothing when a single quarter is repaired
if(process.argv[2]=='--controle'){const voisins=[];for(const a of[-1,0,1])for(const b of[-1,0,1])for(const c of[-1,0,1])if(a||b||c)voisins.push(K(a,b,c));const petits=g=>{const s=new Uint8Array(g.c.length),r=new Map();for(let i=0;i<g.c.length;i++){if(!g.c[i]||s[i])continue;const st=[i];s[i]=1;let n=0;while(st.length){const j=st.pop();n++;for(const d of voisins){const u=j+d;if(u>=0&&u<g.c.length&&g.c[u]&&!s[u]){s[u]=1;st.push(u)}}}if(n<400)r.set(i,n)}return r};
 const base=petits(RU),fin=petits(P);NOMS.forEach((id,qi)=>{for(const[t,dep,sens]of[['seul',RU,4],['tous sauf lui',P,3]]){const g=copie(dep);for(const c of lots[qi])mettre(g,loc(c),c[sens]);const p=[...petits(g)].filter(([k,n])=>base.get(k)!=n&&fin.get(k)!=n);if(p.length)console.log(id,t,'morceaux en l\'air',p.length,p.slice(0,6).map(([k,n])=>n+' en '+isl(de(k)).join(' ')).join(' ; '))}})}
