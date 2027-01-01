// Perspective rendering of an area of blocks with the real models and textures (mod, Minecraft, Create). No window.
const fs=require('fs'),path=require('path'),zlib=require('zlib');
const REPO=(require('os').homedir()+'/Desktop/Rift-Navigator-create/'),ROOTS={therift:REPO+'src/main/resources/assets/therift/',minecraft:(require('os').homedir()+'/work/rift-village/assets_src/assets/minecraft/'),create:(require('os').homedir()+'/work/rift-village/assets_src/assets/create/')};
const NEW=__dirname+'/mod/src/main/resources/assets/therift/';const root=(ns,p)=>ns=='therift'&&fs.existsSync(NEW+p)?NEW+p:(ROOTS[ns]||'')+p;
// ---------- PNG ----------
function decode(buf){let p=8,w,h,bd,ct,pal,trns,id=[];while(p<buf.length){const n=buf.readUInt32BE(p),t=buf.toString('latin1',p+4,p+8),d=buf.subarray(p+8,p+8+n);if(t=='IHDR'){w=d.readUInt32BE(0);h=d.readUInt32BE(4);bd=d[8];ct=d[9]}if(t=='PLTE')pal=d;if(t=='tRNS')trns=d;if(t=='IDAT')id.push(d);p+=12+n}
 const raw=zlib.inflateSync(Buffer.concat(id)),ch={0:1,2:3,3:1,4:2,6:4}[ct],bpp=Math.max(1,ch*bd/8),st=Math.ceil(w*ch*bd/8);let prev=Buffer.alloc(st),o=new Uint8Array(w*h*4),q=0;
 for(let y=0;y<h;y++){const f=raw[q++],r=Buffer.from(raw.subarray(q,q+st));q+=st;for(let i=0;i<st;i++){const a=i>=bpp?r[i-bpp]:0,b=prev[i],c=i>=bpp?prev[i-bpp]:0;let v=0;if(f==1)v=a;else if(f==2)v=b;else if(f==3)v=(a+b)>>1;else if(f==4){const e=a+b-c,pa=Math.abs(e-a),pb=Math.abs(e-b),pc=Math.abs(e-c);v=pa<=pb&&pa<=pc?a:pb<=pc?b:c}r[i]=r[i]+v&255}
  for(let x=0;x<w;x++){const k=(y*w+x)*4,s=i=>bd==8?r[x*ch+i]:bd==16?r[(x*ch+i)*2]:(r[(x*bd)>>3]>>(8-bd-(x*bd&7)))&((1<<bd)-1);
   if(ct==3){const i=s(0);o[k]=pal[i*3];o[k+1]=pal[i*3+1];o[k+2]=pal[i*3+2];o[k+3]=trns&&i<trns.length?trns[i]:255}
   else if(ct==0||ct==4){const g=bd<8?s(0)*255/((1<<bd)-1):s(0);o[k]=o[k+1]=o[k+2]=g;o[k+3]=ct==4?s(1):(trns&&bd<=8&&s(0)==trns[1]?0:255)}
   else{o[k]=s(0);o[k+1]=s(1);o[k+2]=s(2);o[k+3]=ct==6?s(3):255}}prev=r}return{w,h,d:o}}
const crcT=[];for(let n=0;n<256;n++){let c=n;for(let k=0;k<8;k++)c=c&1?0xedb88320^(c>>>1):c>>>1;crcT[n]=c>>>0}
function encode(w,h,d){const ck=(t,b)=>{const o=Buffer.alloc(12+b.length);o.writeUInt32BE(b.length,0);o.write(t,4,'latin1');b.copy(o,8);let c=~0;for(let i=4;i<8+b.length;i++)c=crcT[(c^o[i])&255]^(c>>>8);o.writeUInt32BE(~c>>>0,8+b.length);return o};
 const ih=Buffer.alloc(13);ih.writeUInt32BE(w,0);ih.writeUInt32BE(h,4);ih[8]=8;ih[9]=2;const r=Buffer.alloc((w*3+1)*h);for(let y=0;y<h;y++)for(let x=0;x<w*3;x++)r[y*(w*3+1)+1+x]=d[y*w*3+x];
 return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),ck('IHDR',ih),ck('IDAT',zlib.deflateSync(r)),ck('IEND',Buffer.alloc(0))])}
// ---------- textures ----------
const TX={};const miss=new Set();
function tex(id){if(TX[id])return TX[id];let[ns,p]=id.includes(':')?id.split(':'):['minecraft',id];const f=root(ns,'textures/'+p+'.png');let t;
 if(!fs.existsSync(f)){miss.add('tex '+id);t={w:1,h:1,d:new Uint8Array([255,0,255,255])}}else{t=decode(fs.readFileSync(f));if(fs.existsSync(f+'.mcmeta')&&t.h>t.w)t={w:t.w,h:t.w,d:t.d.slice(0,t.w*t.w*4)}}
 let minA=255,mid=0;for(let i=3;i<t.d.length;i+=4){minA=Math.min(minA,t.d[i]);if(t.d[i]>25&&t.d[i]<230)mid++}t.opaque=minA>250;t.trans=mid>t.w*t.h*.15;
 t.mips=[t];let m=t;while(m.w>1&&m.h>1&&t.mips.length<5){const w=m.w>>1,h=m.h>>1,d=new Uint8Array(w*h*4);for(let y=0;y<h;y++)for(let x=0;x<w;x++){let a=0,c=[0,0,0];for(const[i,j]of[[0,0],[1,0],[0,1],[1,1]]){const k=((y*2+j)*m.w+x*2+i)*4,A=m.d[k+3];a+=A;for(let q=0;q<3;q++)c[q]+=m.d[k+q]*A}const k=(y*w+x)*4;for(let q=0;q<3;q++)d[k+q]=a?c[q]/a:0;d[k+3]=a/4}m={w,h,d};t.mips.push(m)}
 return TX[id]=t}
// ---------- models ----------
const MD={};function jload(ns,kind,p){const f=root(ns,kind+'/'+p+'.json');if(!fs.existsSync(f)){miss.add(kind+' '+ns+':'+p);return null}return JSON.parse(fs.readFileSync(f,'utf8'))}
function model(id){if(MD[id]!==undefined)return MD[id];const[ns,p]=id.includes(':')?id.split(':'):['minecraft',id];if(p.startsWith('builtin')||p=='block/block')return MD[id]={textures:{}};const j=jload(ns,'models',p);if(!j)return MD[id]=null;let par=j.parent?model(j.parent):null;
 const o={textures:{...(par&&par.textures||{}),...(j.textures||{})},elements:j.elements||par&&par.elements};
 if(j.children){o.elements=[];for(const c of Object.values(j.children)){const m=c.parent?model(c.parent):c;if(m&&m.elements)for(const e of m.elements)o.elements.push({...e,_t:{...m.textures,...(c.textures||{})}})}}
 return MD[id]=o}
const DN=['down','up','north','south','west','east'],DV={down:[0,-1,0],up:[0,1,0],north:[0,0,-1],south:[0,0,1],west:[-1,0,0],east:[1,0,0]};
function faceQ(f,t){const[x0,y0,z0]=f,[x1,y1,z1]=t;return{north:[[x1,y1,z0],[x0,y1,z0],[x0,y0,z0],[x1,y0,z0]],south:[[x0,y1,z1],[x1,y1,z1],[x1,y0,z1],[x0,y0,z1]],east:[[x1,y1,z1],[x1,y1,z0],[x1,y0,z0],[x1,y0,z1]],west:[[x0,y1,z0],[x0,y1,z1],[x0,y0,z1],[x0,y0,z0]],up:[[x0,y1,z0],[x1,y1,z0],[x1,y1,z1],[x0,y1,z1]],down:[[x0,y0,z1],[x1,y0,z1],[x1,y0,z0],[x0,y0,z0]]}}
const defUV=(k,[x0,y0,z0],[x1,y1,z1])=>({north:[16-x1,16-y1,16-x0,16-y0],south:[x0,16-y1,x1,16-y0],east:[16-z1,16-y1,16-z0,16-y0],west:[z0,16-y1,z1,16-y0],up:[x0,z0,x1,z1],down:[x0,16-z1,x1,16-z0]})[k];
const rx=(p,n)=>{let[x,y,z]=p;for(let i=0;i<n;i++)[y,z]=[z,-y];return[x,y,z]},ry=(p,n)=>{let[x,y,z]=p;for(let i=0;i<n;i++)[x,z]=[-z,x];return[x,y,z]};
function dirOf(v){let b=0,k='up';for(const d of DN){const s=DV[d][0]*v[0]+DV[d][1]*v[1]+DV[d][2]*v[2];if(s>b+1e-6){b=s;k=d}}return k}
function bake(ref){const m=model(ref.model.includes(':')?ref.model:'minecraft:'+ref.model);const out=[];if(!m||!m.elements)return out;const X=((ref.x||0)/90)&3,Y=((ref.y||0)/90)&3;
 for(const e of m.elements){const T={...m.textures,...(e._t||{})};const F=faceQ(e.from,e.to);for(const k in e.faces){const fc=e.faces[k];let t=fc.texture,g=0;while(t&&t[0]=='#'&&g++<9)t=T[t.slice(1)];if(!t)continue;let uv=fc.uv||defUV(k,e.from,e.to);let U=[[uv[0],uv[1]],[uv[2],uv[1]],[uv[2],uv[3]],[uv[0],uv[3]]];const r=((fc.rotation||0)/90)&3;U=U.map((_,i)=>U[(i+4-r)%4]);
   let P=F[k];let n=DV[k];
   if(e.rotation){const{origin:o,axis,angle,rescale}=e.rotation,a=angle*Math.PI/180,c=Math.cos(a),s=Math.sin(a),sc=rescale?1/Math.cos(a):1;const R=(p,S)=>{let[x,y,z]=p;if(axis=='x')[y,z]=[(y*c-z*s)*S,(y*s+z*c)*S];else if(axis=='y')[x,z]=[(x*c+z*s)*S,(-x*s+z*c)*S];else[x,y]=[(x*c-y*s)*S,(x*s+y*c)*S];return[x,y,z]};P=P.map(p=>R(p.map((v,i)=>v-o[i]),sc).map((v,i)=>v+o[i]));n=R(n,1)}
   P=P.map(p=>ry(rx(p.map(v=>v-8),X),Y).map(v=>(v+8)/16));n=ry(rx(n,X),Y);
   const nf=(e.neoforge_data||fc.neoforge_data||{}).block_light;
   out.push({P,U:U.map(u=>[u[0]/16,u[1]/16]),t,n,dir:dirOf(n),cull:fc.cullface?dirOf(ry(rx(DV[fc.cullface]||[0,1,0],X),Y)):null,tint:fc.tintindex!==undefined,shade:e.shade!==false,glow:nf>=10||e.light_emission>9})}}
 return out}
const box=(f,t,tx,uvs)=>{const F=faceQ(f,t),o=[];for(const k in F){const uv=uvs&&uvs[k]||defUV(k,f,t);o.push({P:F[k].map(p=>p.map(v=>v/16)),U:[[uv[0],uv[1]],[uv[2],uv[1]],[uv[2],uv[3]],[uv[0],uv[3]]].map(u=>[u[0]/16,u[1]/16]),t:tx,n:DV[k],dir:k,cull:null,shade:true})}return o};
const turn=(qs,n)=>qs.map(q=>{const nn=ry(q.n,n);return{...q,P:q.P.map(p=>ry(p.map((v,i)=>v-.5),n).map(v=>v+.5)),n:nn,dir:dirOf(nn)}});
const YR={north:0,east:1,south:2,west:3};
function special(name,pr){const b=name.split(':')[1];
 if(/structure_block|^air$|barrier|marker/.test(b))return[];
 if(b=='chest'||b=='trapped_chest'){const T='minecraft:entity/chest/normal',s=(u,v,w,h)=>[u/4,v/4,(u+w)/4,(v+h)/4];
  return turn([...box([1,0,1],[15,10,15],T,{north:s(14,43,14,-10),south:s(42,43,14,-10),east:s(0,43,14,-10),west:s(28,43,14,-10),up:s(28,19,14,14),down:s(14,19,14,14)}),...box([1,9,1],[15,14,15],T,{north:s(14,19,14,-5),south:s(42,19,14,-5),east:s(0,19,14,-5),west:s(28,19,14,-5),up:s(28,0,14,14),down:s(14,0,14,14)}),...box([7,7,0],[9,11,1],T,{north:s(1,1,2,4),south:s(1,1,2,4),east:s(1,1,1,4),west:s(1,1,1,4),up:s(1,0,2,1),down:s(1,0,2,1)})],YR[pr.facing||'north'])}
 if(/_bed$/.test(b)){const T='minecraft:entity/bed/'+b.slice(0,-4),h=pr.part=='head',v=h?0:22,s=(a,c,w,hh)=>[a/4,c/4,(a+w)/4,(c+hh)/4];
  return turn(box([0,3,0],[16,9,16],T,{up:s(6,v+6,16,16),down:s(28,v+6,16,16),north:s(6,v,16,6),south:s(6,v,16,6),east:s(0,v+6,6,6),west:s(0,v+6,6,6)}),YR[pr.facing||'north'])}
 if(/_wall_banner$/.test(b))return turn(box([1,-14,14.4],[15,14,15.2],'minecraft:block/'+b.replace('_wall_banner','_wool'),{}),YR[pr.facing||'north']);
 if(/_banner$/.test(b))return[...box([1,2,7],[15,30,7.8],'minecraft:block/'+b.replace('_banner','_wool')),...box([7.4,0,8],[8.6,31,9],'minecraft:block/spruce_planks')];
 if(/water$/.test(b)){const T=b=='water'?'minecraft:block/water_still':'therift:block/rift_water_still',q=box([0,0,0],[16,14.2,16],T,{});for(const k of q)k.fluid=1;return q}
 return null}
const hash=(x,y,z)=>{let h=(x*3129871)^(z*116129781)^y;h=Math.imul(h,h)*42317861+h*11;return(h>>>16)&0x7fff};
const BS={};function stateRefs(name,pr){const[ns,p]=name.split(':');const j=BS[name]??(BS[name]=jload(ns,'blockstates',p));if(!j)return[];
 const ok=(c,o)=>Object.entries(o).every(([k,v])=>String(v).split('|').includes(String(pr[k]??(['north','south','east','west','up','down','waterlogged','powered','lit','open'].includes(k)?'false':''))));
 if(j.variants){for(const k in j.variants){if(k==''||k.split(',').every(e=>{const[a,b]=e.split('=');return pr[a]===undefined||String(pr[a])===b}))return[[].concat(j.variants[k])]}return[[].concat(Object.values(j.variants)[0])]}
 const out=[];for(const m of j.multipart||[]){const w=m.when;const t=!w||(w.OR?w.OR.some(o=>ok(0,o)):w.AND?w.AND.every(o=>ok(0,o)):ok(0,w));if(t)out.push([].concat(m.apply))}return out}
const LIGHT=[[/kelp_bulb|anemone/,8],[/turquoise_coral$/,5],[/crystal_block|_lamp$|campfire|shroomlight|glowstone|sea_lantern/,15],[/rift_lantern|soul_lantern|lantern$|torch/,14],[/pulse_mushroom_block|glow_mushroom/,10],[/lantern_berries|golden_lantern_flower/,9],[/candle/,7],[/rift_gate_stone_lit|keystone|veil|condenser$|protector|conduit|battery/,9],[/crystal_cluster|drift_core/,6],[/rift_water$/,3],[/pale_lichen|ember/,6]];
function lightOf(n,pr){if(pr.lit==='false')return 0;if(/campfire/.test(n)&&pr.lit!=='true')return 0;if(/candle/.test(n)&&pr.lit!=='true')return 0;if(pr.broken==='true')return 0;for(const[r,l]of LIGHT)if(r.test(n))return l;return 0}
// ---------- grid ----------
class Grid{constructor(w,h,d){this.w=w;this.h=h;this.d=d;this.c=new Uint16Array(w*h*d);this.pal=[];this.ix=new Map()}
 st(n,p={}){const e=Object.keys(p).sort().map(k=>[k,String(p[k])]),k=n+JSON.stringify(e);let i=this.ix.get(k);if(i===undefined){i=this.pal.length;this.pal.push([n,Object.fromEntries(e)]);this.ix.set(k,i)}return i}
 i(x,y,z){return(y*this.d+z)*this.w+x}inb(x,y,z){return x>=0&&y>=0&&z>=0&&x<this.w&&y<this.h&&z<this.d}
 set(x,y,z,n,p){if(this.inb(x,y,z))this.c[this.i(x,y,z)]=!n||n=='minecraft:air'?0:this.st(n,p)+1}
 at(x,y,z){return this.inb(x,y,z)?this.c[this.i(x,y,z)]:0}name(x,y,z){const s=this.at(x,y,z);return s?this.pal[s-1][0]:null}props(x,y,z){const s=this.at(x,y,z);return s?this.pal[s-1][1]:null}
 save(f){fs.writeFileSync(f,zlib.gzipSync(Buffer.concat([Buffer.from(JSON.stringify({w:this.w,h:this.h,d:this.d,pal:this.pal})+'\n'),Buffer.from(this.c.buffer,this.c.byteOffset,this.c.byteLength)]),{level:1}))}
 static load(f){const b=zlib.gunzipSync(fs.readFileSync(f)),n=b.indexOf(10),j=JSON.parse(b.toString('utf8',0,n)),g=new Grid(j.w,j.h,j.d);const q=b.subarray(n+1);g.c=new Uint16Array(q.buffer.slice(q.byteOffset,q.byteOffset+q.length));for(const[a,p]of j.pal)g.st(a,p);return g}}
// ---------- light + mesh ----------
function build(g,o={}){const{w,h,d,c}=g,N=c.length,S=g.pal.length+1;
 const variants=[],opq=new Uint8Array(S),lum=new Uint8Array(S),dim=new Uint8Array(S);
 g.pal.forEach(([n,p],i)=>{const sp=special(n,p);const v=sp?[[sp]]:stateRefs(n,p).map(a=>a.map(bake));variants[i+1]=v;const q=v.length?v[0][0]||[]:[];
  const full=new Set();for(const f of q)if(f.cull&&tex(f.t).opaque&&!f.fluid){const xs=f.P.map(a=>a.join());full.add(f.cull)}
  opq[i+1]=full.size==6&&!/leaves|glass|stairs|slab|wall$|fence|pane|scaffold/.test(n)||(/slab$/.test(n)&&p.type=='double')?1:0;lum[i+1]=lightOf(n,p);dim[i+1]=/leaves|water/.test(n)?2:1});
 const sky=new Uint8Array(N),blk=new Uint8Array(N);let q=[];
 for(let x=0;x<w;x++)for(let z=0;z<d;z++){let l=15;for(let y=h-1;y>=0;y--){const k=g.i(x,y,z);if(opq[c[k]])break;if(c[k]&&dim[c[k]]>1)l=Math.max(0,l-1);sky[k]=l;if(l)q.push(k)}}
 const wd=w*d;const flood=(L,q)=>{let i=0;while(i<q.length){const k=q[i++],l=L[k]-1;if(l<=0)continue;const x=k%w,z=((k/w)|0)%d,y=(k/wd)|0;
   if(x>0&&!opq[c[k-1]]&&L[k-1]<l){L[k-1]=l;q.push(k-1)}if(x<w-1&&!opq[c[k+1]]&&L[k+1]<l){L[k+1]=l;q.push(k+1)}if(z>0&&!opq[c[k-w]]&&L[k-w]<l){L[k-w]=l;q.push(k-w)}if(z<d-1&&!opq[c[k+w]]&&L[k+w]<l){L[k+w]=l;q.push(k+w)}if(y>0&&!opq[c[k-wd]]&&L[k-wd]<l){L[k-wd]=l;q.push(k-wd)}if(y<h-1&&!opq[c[k+wd]]&&L[k+wd]<l){L[k+wd]=l;q.push(k+wd)}}};
 flood(sky,q);q=[];for(let k=0;k<N;k++)if(c[k]&&lum[c[k]]){blk[k]=lum[c[k]];q.push(k)}flood(blk,q);
 const quads=[];const SH={up:1,down:.55,north:.82,south:.82,east:.66,west:.66};
 const smp=(x,y,z)=>{if(x<0||z<0||x>=w||z>=d||y>=h)return[15,0,1];if(y<0)return[0,0,1];const k=g.i(x,y,z);return opq[c[k]]?[0,0,0]:[sky[k],blk[k],1]};
 for(let y=0;y<h;y++)for(let z=0;z<d;z++)for(let x=0;x<w;x++){const s=c[g.i(x,y,z)];if(!s)continue;
  const X=[x+1,x-1],hid=x>0&&x<w-1&&y>0&&y<h-1&&z>0&&z<d-1&&opq[c[g.i(x+1,y,z)]]&&opq[c[g.i(x-1,y,z)]]&&opq[c[g.i(x,y+1,z)]]&&opq[c[g.i(x,y-1,z)]]&&opq[c[g.i(x,y,z+1)]]&&opq[c[g.i(x,y,z-1)]];if(hid)continue;
  const nm=g.pal[s-1][0];for(const alt of variants[s]){const m=alt.length>1?alt[hash(x,y,z)%alt.length]:alt[0];if(!m)continue;
  for(const f of m){let dv=DV[f.dir];if(f.cull||f.fluid){const v=DV[f.cull||f.dir],a=x+v[0],b=y+v[1],e=z+v[2];const t=g.at(a,b,e);if(opq[t]||b<0)continue;if(t===s&&(/glass|water/.test(nm)))continue;if(f.fluid&&t&&/water|kelp|coral$|anemone|tube_sponge/.test(g.pal[t-1][0]))continue}
   const T=tex(f.t);const flat=Math.abs(f.n[0])+Math.abs(f.n[1])+Math.abs(f.n[2])>1.01;const L=[];const sm=!flat&&opq[s];
   for(const p of f.P){let sk=0,bl=0,ao=1;if(sm){const ax=dv[0]?0:dv[1]?1:2,u=(ax+1)%3,v=(ax+2)%3,b=[x+dv[0],y+dv[1],z+dv[2]];let n=0,occ=0;for(const i of[p[u]>.5?1:-1,0])for(const j of[p[v]>.5?1:-1,0]){const e=[...b];e[u]+=i;e[v]+=j;const r=smp(...e);if(r[2]){sk+=r[0];bl+=r[1];n++}else occ++}if(n){sk/=n;bl/=n}ao=[1,.78,.6,.45,.4][occ]}
    else{const r=smp(x,y,z);sk=r[0];bl=r[1];if(opq[s]){const r2=smp(x+dv[0],y+dv[1],z+dv[2]);sk=r2[0];bl=r2[1]}}
    L.push([sk/15,bl/15,ao])}
   quads.push({P:f.P.map(p=>[p[0]+x,p[1]+y,p[2]+z]),U:f.U,T,L,sh:f.shade&&!flat?SH[f.dir]:.92,glow:f.glow||/_glow$/.test(f.t)||(lum[s]>=14&&/crystal_block|_lamp$|lantern/.test(nm)),tr:T.trans||f.fluid,tint:f.tint&&nm.startsWith('minecraft:')?(/water/.test(nm)?[.32,.5,.95]:(/birch_leaves/.test(nm)?[.52,.68,.36]:/leaves/.test(nm)?[.40,.66,.24]:[.56,.76,.36])):null,two:flat})}}}
 return quads}
// ---------- image ----------
function shoot(quads,file,o){const SS=o.ss||2,W=(o.w||1600)*SS,H=(o.h||900)*SS,eye=o.eye,at=o.at,night=o.night||0;
 const sub=(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]],nor=a=>{const l=Math.hypot(...a);return a.map(v=>v/l)},cr=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]],dot=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2];
 const F=nor(sub(at,eye)),R=nor(cr(F,[0,1,0])),Up=cr(R,F),foc=H/2/Math.tan((o.fov||60)*Math.PI/360);
 const im=new Float32Array(W*H*3),zb=new Float32Array(W*H).fill(1e9),ab=new Float32Array(W*H);
 const top=night?[26,14,52]:[70,42,128],hor=night?[58,34,92]:[176,136,206],low=night?[20,12,36]:[96,66,140];if(o.sky){[0,1,2].forEach(i=>{top[i]=o.sky[0][i];hor[i]=o.sky[1][i];low[i]=o.sky[2][i]})}
 const vn=(x,y)=>{const f=(a,b)=>{let h=Math.imul(a*374761393+b*668265263|0,1274126177);h^=h>>>15;return(h>>>0)/4294967296},xi=Math.floor(x),yi=Math.floor(y),u=x-xi,v=y-yi,s=t=>t*t*(3-2*t);return(f(xi,yi)*(1-s(u))+f(xi+1,yi)*s(u))*(1-s(v))+(f(xi,yi+1)*(1-s(u))+f(xi+1,yi+1)*s(u))*s(v)};
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){const dx=(x-W/2)/foc,dy=(H/2-y)/foc;const v=[F[0]+R[0]*dx+Up[0]*dy,F[1]+R[1]*dx+Up[1]*dy,F[2]+R[2]*dx+Up[2]*dy],l=Math.hypot(...v),e=v[1]/l;const t=e>0?Math.min(1,e*1.9):Math.min(1,-e*2.2),B=e>0?top:low,k=(y*W+x)*3;let cl=0;if(Math.abs(e)>.02){const px=v[0]/Math.abs(v[1])*2.2,pz=v[2]/Math.abs(v[1])*2.2;cl=Math.max(0,vn(px,pz)*.5+vn(px*2.3+9,pz*2.3)*.3+vn(px*5,pz*5+4)*.2-.48)*1.6*Math.min(1,Math.abs(e)*5)}if(o.jeu){const J=o.jeu.reef,kk=e>=0?.72+(.26-.72)*e**.6:.72+(.06-.72)*(-e)**.5,g=[.75,.54,.85].map(v=>v*kk),t2=e>=0?Math.min(1,e*1.9):Math.min(1,-e*2.2),E=e>=0?[.275,.165,.5]:[.375,.26,.55],H0=[.69,.53,.81];for(let c=0;c<3;c++){let s=g[c]+(H0[c]+(E[c]-H0[c])*t2-g[c])*J;const D=[.63,.75,.53][c]*(1-.7*J)*cl*.6,Li=[.75,.45,.95][c]*(1-.55*J)*cl*.35;s=s*(1-D)+Li;im[k+c]=255*s}}else for(let c=0;c<3;c++)im[k+c]=hor[c]+(B[c]-hor[c])*t+cl*(o.cloud||[70,45,80])[c]*(night?.6:1)}
 const fogD=o.fog||420;const FC=o.jeu?[0,1,2].map(i=>255*([.565,.44,.72][i]*.82+([.69,.53,.81][i]-[.565,.44,.72][i]*.82)*o.jeu.reef)):hor.map(v=>v*.92);const lm=(S,B)=>{const cv=v=>v/(4-3*v),s=cv(S),b=cv(B)*1.45;let c=[b+s,b*((b*.6+.4)*.6+.4)+s,b*(b*b*.6+.4)+s].map(v=>Math.min(1,v+(.75-v)*.04));c[1]*=1-.12*S;if(o.jeu.reef&&S>0){const u=.1*S+.95*S*Math.sqrt(S);c=c.map((v,i)=>v+(Math.max(v,Math.min(1,u*(i==1?.96:1)))-v)*o.jeu.reef)}return c.map(v=>{const n=1-(1-v)**4,g=v+(n-v)*.5;return Math.min(1,g+(.75-g)*.04)})};const skyC=o.skyC||(night?[.2,.17,.36]:[1.0,.95,1.06]),blkC=[1.12,.86,1.1],amb=night?.05:.1;
 const pro=p=>{const q=sub(p,eye);return[dot(q,R),dot(q,Up),dot(q,F)]};
 const tri=(a,b,c,q,blend)=>{ // vertices: [sx,sy,1/z,u/z,v/z,r/z,g/z,b/z]
  const ar=(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);if(Math.abs(ar)<1e-6)return;const x0=Math.max(0,Math.ceil(Math.min(a[0],b[0],c[0])-.5)),x1=Math.min(W-1,Math.floor(Math.max(a[0],b[0],c[0])-.5)),y0=Math.max(0,Math.ceil(Math.min(a[1],b[1],c[1])-.5)),y1=Math.min(H-1,Math.floor(Math.max(a[1],b[1],c[1])-.5));
  const iz=(a[2]+b[2]+c[2])/3,ppb=foc*iz;let lv=0,m=q.T;while(lv<q.T.mips.length-1&&ppb<q.T.w*.75/(1<<lv))lv++;m=q.T.mips[lv];const cut=lv?90:128;
  for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++){const px=x+.5,py=y+.5;const w1=((px-a[0])*(c[1]-a[1])-(py-a[1])*(c[0]-a[0]))/ar,w2=((b[0]-a[0])*(py-a[1])-(b[1]-a[1])*(px-a[0]))/ar,w0=1-w1-w2;if(w0<-1e-5||w1<-1e-5||w2<-1e-5)continue;
   const i=y*W+x,r=w0*a[2]+w1*b[2]+w2*c[2],z=1/r;if(z>=zb[i]*(q.glow?1.0005:1))continue;const u=(w0*a[3]+w1*b[3]+w2*c[3])*z,v=(w0*a[4]+w1*b[4]+w2*c[4])*z;let tx=Math.floor(u*m.w),ty=Math.floor(v*m.h);tx=tx<0?0:tx>=m.w?m.w-1:tx;ty=ty<0?0:ty>=m.h?m.h-1:ty;const k=(ty*m.w+tx)*4,al=m.d[k+3];if(blend?al<8:al<cut)continue;
   const f=Math.min(1,Math.max(0,(z-fogD*.25)/fogD))**1.3*.85,A=blend?al/255:1;for(let e=0;e<3;e++){const col=Math.min(255,m.d[k+e]*(w0*a[5+e]+w1*b[5+e]+w2*c[5+e])*z);const cc=col+(FC[e]-col)*f;im[i*3+e]=im[i*3+e]*(1-A)+cc*A}ab[i]=1-(1-ab[i])*(1-A);if(!blend)zb[i]=z}};
 if(o.quads)quads=quads.concat(o.quads);
 const one=(q,blend)=>{const V=q.P.map((p,i)=>{const s=pro(p),L=q.L[i];const col=[0,1,2].map(e=>{let l=o.jeu?(q.glow?1:lm(L[0],L[1])[e]*({1:1,.55:.5,.82:.8,.66:.6}[q.sh]??1)*(.2+.8*(L[2]))):q.glow?1.12:Math.min(1.12,((o.amb??amb)+Math.pow(L[0],1.5)*skyC[e]*(night?1:.95)+Math.pow(L[1],1.6)*blkC[e]*(night?1:.75))*(q.sh)*(.35+.65*L[2]));if(q.tint)l*=q.tint[e];return l});return[...s,q.U[i][0],q.U[i][1],...col]});
  if(V.every(v=>v[2]<.1))return;let poly=V;if(V.some(v=>v[2]<.1)){poly=[];for(let i=0;i<4;i++){const a=V[i],b=V[(i+1)%4],ia=a[2]>=.1,ib=b[2]>=.1;if(ia)poly.push(a);if(ia!=ib){const t=(.1-a[2])/(b[2]-a[2]);poly.push(a.map((v,k)=>v+(b[k]-v)*t))}}}
  const S=poly.map(v=>{const r=1/v[2];return[W/2+v[0]*foc*r,H/2-v[1]*foc*r,r,v[3]*r,v[4]*r,v[5]*r,v[6]*r,v[7]*r]});let mx=1e9,Mx=-1e9,my=1e9,My=-1e9;for(const s of S){mx=Math.min(mx,s[0]);Mx=Math.max(Mx,s[0]);my=Math.min(my,s[1]);My=Math.max(My,s[1])}if(Mx<0||My<0||mx>W||my>H)return;for(let i=1;i+1<S.length;i++)tri(S[0],S[i],S[i+1],q,blend)};
 if(o.layer)im.fill(0);const T=[];for(const q of quads){if(o.keep&&!o.keep(q.P[0]))continue;if(!q.two&&!q.tr){const n=cr(sub(q.P[1],q.P[0]),sub(q.P[3],q.P[0]));if(dot(n,sub(q.P[0],eye))<0===!o.flipcull&&false)continue}if(q.tr)T.push(q);else one(q,false)}
 const dd=q=>{const p=[0,1,2].map(i=>(q.P[0][i]+q.P[2][i])/2);return Math.hypot(...sub(p,eye))};T.map(q=>[dd(q),q]).sort((a,b)=>b[0]-a[0]).forEach(([,q])=>one(q,true));
 if(o.raw)return{W,H,SS,im,zb,pro,foc,F,R,Up,eye};const w=W/SS,h=H/SS,out=new Uint8Array(w*h*3);const lo=new Float32Array(w*h*3);for(let y=0;y<H;y++)for(let x=0;x<W;x++){const k=(((y/SS)|0)*w+((x/SS)|0))*3,j=(y*W+x)*3;for(let c=0;c<3;c++)lo[k+c]+=im[j+c]/(SS*SS)}if(o.layer){const al=new Float32Array(w*h);for(let y=0;y<H;y++)for(let x=0;x<W;x++)al[((y/SS)|0)*w+((x/SS)|0)]+=ab[y*W+x]/(SS*SS);const O=new Float32Array(w*h*4);for(let i=0;i<w*h;i++){O[i*4+3]=al[i];for(let c=0;c<3;c++)O[i*4+c]=lo[i*3+c]}return{w,h,d:O,project:p=>{const s=pro(p);return[(W/2+s[0]*foc/s[2])/SS,(H/2-s[1]*foc/s[2])/SS,s[2]]}}}for(let i=0;i<out.length;i++)out[i]=Math.max(0,Math.min(255,lo[i]));
 fs.writeFileSync(file,encode(w,h,out));if(miss.size){console.log([...miss].slice(0,30).join(' | '));miss.clear()}
 return{project:p=>{const s=pro(p);return[(W/2+s[0]*foc/s[2])/SS,(H/2-s[1]*foc/s[2])/SS,s[2]]}}}
module.exports={tex,TX,decode,Grid,build,shoot,REPO,encode,decode};
