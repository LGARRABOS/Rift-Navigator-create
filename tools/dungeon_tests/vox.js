const fs=require('fs'),zlib=require('zlib'),path=require('path');
const ROOT=(require('os').homedir()+'/Desktop/Rift-Navigator-create/'),A=ROOT+'src/main/resources/assets/therift/',TB=A+'textures/block/';
function decode(buf){let p=8,w,h,bd,ct,pal,trns,id=[];while(p<buf.length){const n=buf.readUInt32BE(p),t=buf.toString('latin1',p+4,p+8),d=buf.subarray(p+8,p+8+n);
 if(t=='IHDR'){w=d.readUInt32BE(0);h=d.readUInt32BE(4);bd=d[8];ct=d[9];if(d[12])throw 'interlace'}if(t=='PLTE')pal=d;if(t=='tRNS')trns=d;if(t=='IDAT')id.push(d);p+=12+n}
 const raw=zlib.inflateSync(Buffer.concat(id)),ch={0:1,2:3,3:1,4:2,6:4}[ct],bpp=Math.max(1,ch*bd/8),st=Math.ceil(w*ch*bd/8);let prev=Buffer.alloc(st),o=new Uint8Array(w*h*4),q=0;
 for(let y=0;y<h;y++){const f=raw[q++],r=Buffer.from(raw.subarray(q,q+st));q+=st;for(let i=0;i<st;i++){const a=i>=bpp?r[i-bpp]:0,b=prev[i],c=i>=bpp?prev[i-bpp]:0;let v=0;if(f==1)v=a;else if(f==2)v=b;else if(f==3)v=(a+b)>>1;else if(f==4){const e=a+b-c,pa=Math.abs(e-a),pb=Math.abs(e-b),pc=Math.abs(e-c);v=pa<=pb&&pa<=pc?a:pb<=pc?b:c}r[i]=r[i]+v&255}
  for(let x=0;x<w;x++){const k=(y*w+x)*4,s=i=>bd==8?r[x*ch+i]:bd==16?r[(x*ch+i)*2]:(r[(x*bd)>>3]>>(8-bd-(x*bd&7)))&((1<<bd)-1);
   if(ct==3){const i=s(0);o[k]=pal[i*3];o[k+1]=pal[i*3+1];o[k+2]=pal[i*3+2];o[k+3]=trns&&i<trns.length?trns[i]:255}
   else if(ct==0||ct==4){const g=bd<8?s(0)*255/((1<<bd)-1):s(0);o[k]=o[k+1]=o[k+2]=g;o[k+3]=ct==4?s(1):255}
   else{o[k]=s(0);o[k+1]=s(1);o[k+2]=s(2);o[k+3]=ct==6?s(3):255}}prev=r}return{w,h,d:o}}
let crcT=[];for(let n=0;n<256;n++){let c=n;for(let k=0;k<8;k++)c=c&1?0xedb88320^(c>>>1):c>>>1;crcT[n]=c>>>0}
function encode(w,h,d){const ck=(t,b)=>{const o=Buffer.alloc(12+b.length);o.writeUInt32BE(b.length,0);o.write(t,4,'latin1');b.copy(o,8);let c=~0;for(let i=4;i<8+b.length;i++)c=crcT[(c^o[i])&255]^(c>>>8);o.writeUInt32BE(~c>>>0,8+b.length);return o};
 const ih=Buffer.alloc(13);ih.writeUInt32BE(w,0);ih.writeUInt32BE(h,4);ih[8]=8;ih[9]=2;const r=Buffer.alloc((w*3+1)*h);for(let y=0;y<h;y++)for(let x=0;x<w;x++)for(let c=0;c<3;c++)r[y*(w*3+1)+1+x*3+c]=d[(y*w+x)*3+c];
 return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),ck('IHDR',ih),ck('IDAT',zlib.deflateSync(r)),ck('IEND',Buffer.alloc(0))])}
const cache={};function tex(n){if(n in cache)return cache[n];let f=path.isAbsolute(n)?n:TB+n+'.png';if(!fs.existsSync(f)){if(!/_glow/.test(n))console.log('texture absente',n);return cache[n]=null}const t=decode(fs.readFileSync(f));t.sq=t.w;return cache[n]=t}
// block types: top/side textures
const B={};function def(n,o){B[n]=o}
class World{constructor(){this.m=new Map();this.extra=[];this.marks=[]}
 key(x,y,z){return (x+200)*1000000+(y+200)*1000+(z+200)}
 set(x,y,z,b){const k=this.key(x,y,z);if(b)this.m.set(k,{x,y,z,b});else this.m.delete(k)}
 get(x,y,z){const c=this.m.get(this.key(x,y,z));return c&&c.b}
 fill(x0,y0,z0,x1,y1,z1,b){for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)this.set(x,y,z,typeof b=='function'?b(x,y,z):b)}
 mark(n,x,y,z){this.marks.push({n,x,y,z})}}
const full=b=>{const o=B[b]||{};return!o.cross&&!o.model&&!o.slab&&!o.clear};
function render(w,file,o={}){const S=o.S||16,H=S*1.2247;const amb=o.ambient??.42,tint=o.tint||[1,1,1];
 const pr=(x,y,z)=>[(x-z)*S,(x+z)*S/2-y*H,x+y+z];
 // light
 const L=new Map(),q=[];for(const c of w.m.values()){const l=(B[c.b]||{}).light;if(l){L.set(w.key(c.x,c.y,c.z),l);q.push([c.x,c.y,c.z,l])}}
 for(const e of o.lights||[]){L.set(w.key(...e),e[3]);q.push(e)}
 const D=[[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]];
 for(let i=0;i<q.length;i++){const[x,y,z,l]=q[i];if(l<=1)continue;for(const d of D){const a=x+d[0],b=y+d[1],c=z+d[2],k=w.key(a,b,c),g=w.get(a,b,c);if(g&&full(g))continue;if((L.get(k)||0)<l-1){L.set(k,l-1);q.push([a,b,c,l-1])}}}
 const quads=[];const Q=(P,U,V,t,uv,sh,lx,glow)=>quads.push({P,U,V,t,uv,sh,lx,glow});
 const lit=(x,y,z)=>{const l=(L.get(w.key(x,y,z))||0)/15;return l};
 const boxQ=(x,y,z,b,tt,ts,g,l,vis)=>{const[x0,y0,z0,x1,y1,z1]=b;
  if(vis[0])Q([x+x0,y+y1,z+z0],[x1-x0,0,0],[0,0,z1-z0],tt,[x0*16,z0*16,x1*16,z1*16],1,g?2:l[0]);
  if(vis[1])Q([x+x0,y+y1,z+z1],[x1-x0,0,0],[0,y0-y1,0],ts,[x0*16,16-y1*16,x1*16,16-y0*16],.8,g?2:l[1]);
  if(vis[2])Q([x+x1,y+y1,z+z1],[0,0,z0-z1],[0,y0-y1,0],ts,[(1-z1)*16,16-y1*16,(1-z0)*16,16-y0*16],.62,g?2:l[2])};
 for(const c of w.m.values()){const{x,y,z,b}=c,d=B[b]||{};const own=lit(x,y,z);
  if(d.cross){const t=tex(d.cross),g=d.light;for(const v of[[[x+.1,y+1,z+.1],[.8,0,.8]],[[x+.1,y+1,z+.9],[.8,0,-.8]]])Q(v[0],v[1],[0,-1,0],t,[0,0,16,16],.95,g?2:own);continue}
  if(d.model){model(d.model,x,y,z,own,Q,d.yaw||0);continue}
  const T=tex(d.top||d.tex||b),Sd=tex(d.side||d.tex||b),g=d.light>9;
  if(d.slab){boxQ(x,y,z,d.slab,T,Sd,g,[own,own,own],[1,1,1]);continue}
  const v=[[0,1,0],[0,0,1],[1,0,0]].map(e=>{const n=w.get(x+e[0],y+e[1],z+e[2]);return !n||!full(n)||(d.clear&&0)});
  if(d.clear&&0);boxQ(x,y,z,[0,0,0,1,1,1],T,Sd,g,[lit(x,y+1,z),lit(x,y,z+1),lit(x+1,y,z)],v)}
 for(const e of w.extra)entity(e,Q,lit);
 let a=1e9,b=1e9,c=-1e9,dd=-1e9;for(const q of quads)for(const[i,j]of[[0,0],[1,0],[0,1],[1,1]]){const p=pr(q.P[0]+i*q.U[0]+j*q.V[0],q.P[1]+i*q.U[1]+j*q.V[1],q.P[2]+i*q.U[2]+j*q.V[2]);a=Math.min(a,p[0]);c=Math.max(c,p[0]);b=Math.min(b,p[1]);dd=Math.max(dd,p[1])}
 const M=o.margin||40,W=Math.ceil(c-a+2*M),HH=Math.ceil(dd-b+2*M),ox=M-a,oy=M-b,im=new Float32Array(W*HH*3),zb=new Float32Array(W*HH).fill(-1e9);
 const bg=o.bg||[[18,11,32],[46,20,66]];for(let y=0;y<HH;y++)for(let x=0;x<W;x++)for(let k=0;k<3;k++)im[(y*W+x)*3+k]=bg[0][k]+(bg[1][k]-bg[0][k])*y/HH;
 let rs=7;const rnd=()=>(rs=(rs*16807)%2147483647)/2147483647;for(let i=0;i<W*HH/9000;i++){const x=rnd()*W|0,y=rnd()*HH|0,v=60+rnd()*110;for(let k=0;k<3;k++)im[(y*W+x)*3+k]+=v*(k==1?.75:1)}
 quads.sort((m,n)=>(m.t&&m.t.tr?1:0)-(n.t&&n.t.tr?1:0));
 for(const q of quads){const t=q.t;if(!t)continue;const p=pr(...q.P),u=pr(...q.U),v=pr(...q.V),det=u[0]*v[1]-u[1]*v[0];if(Math.abs(det)<1e-6)continue;
  const px=p[0]+ox,py=p[1]+oy,xs=[px,px+u[0],px+v[0],px+u[0]+v[0]],ys=[py,py+u[1],py+v[1],py+u[1]+v[1]];
  const x0=Math.max(0,Math.floor(Math.min(...xs))),x1=Math.min(W-1,Math.ceil(Math.max(...xs))),y0=Math.max(0,Math.floor(Math.min(...ys))),y1=Math.min(HH-1,Math.ceil(Math.max(...ys)));
  const sx=t.w/(t.uw||16),sy=(t.uh?t.h/t.uh:t.w/16);
  let l=q.lx;const br=l>=2?1.12:q.sh*(amb+(1.08-amb)*Math.pow(l,1.1)),tn=l>=2?[1,1,1]:tint.map(k=>1+(k-1)*Math.min(1,l*1.1));
  for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++){const dx=x+.5-px,dy=y+.5-py,s=(dx*v[1]-dy*v[0])/det,r=(u[0]*dy-u[1]*dx)/det;if(s<-1e-6||r<-1e-6||s>=1||r>=1)continue;
   const z=p[2]+s*u[2]+r*v[2],i=y*W+x;if(z<=zb[i])continue;
   let tx=Math.floor((q.uv[0]+s*(q.uv[2]-q.uv[0]))*sx),ty=Math.floor((q.uv[1]+r*(q.uv[3]-q.uv[1]))*sy);tx=Math.max(0,Math.min(t.w-1,tx));ty=Math.max(0,Math.min(t.h-1,ty));
   const k=(ty*t.w+tx)*4,al=t.d[k+3]/255;if(al<.1)continue;let f=br,tt=tn;if(q.glow&&q.glow.d[k+3]>20){f=1.15;tt=[1,1,1]}
   for(let c=0;c<3;c++)im[i*3+c]=im[i*3+c]*(1-al)+Math.min(255,t.d[k+c]*f*tt[c])*al;if(al>.6)zb[i]=z}}
 // halo
 const R=S*.9|0,gl=new Float32Array(W*HH*3);for(let i=0;i<W*HH*3;i++)gl[i]=Math.max(0,im[i]-205);
 for(let pass=0;pass<2;pass++){for(const[st,n,ln]of[[1,HH,W],[W,W,HH]]){for(let a=0;a<n;a++)for(let c=0;c<3;c++){const base=(st==1?a*W:a),buf=new Float32Array(ln);let s=0;for(let i=0;i<ln+R;i++){if(i<ln)s+=gl[(base+i*st)*3+c];if(i-2*R-1>=0)s-=gl[(base+(i-2*R-1)*st)*3+c];if(i-R>=0)buf[i-R]=s/(2*R+1)}for(let i=0;i<ln;i++)gl[(base+i*st)*3+c]=buf[i]}}}
 const out=new Uint8Array(W*HH*3);for(let i=0;i<out.length;i++)out[i]=Math.min(255,im[i]+gl[i]*1.6);
 fs.writeFileSync(file,encode(W,HH,out));
 fs.writeFileSync(file.replace('.png','.json'),JSON.stringify(w.marks.map(m=>{const p=pr(m.x,m.y,m.z);return{n:m.n,x:Math.round(p[0]+ox),y:Math.round(p[1]+oy)}})));console.log(file,W,HH,quads.length)}
const rot=(v,r)=>{let[x,y,z]=v;const[a,b,c]=r.map(k=>k*Math.PI/180);[y,z]=[y*Math.cos(a)-z*Math.sin(a),y*Math.sin(a)+z*Math.cos(a)];[x,z]=[x*Math.cos(b)+z*Math.sin(b),-x*Math.sin(b)+z*Math.cos(b)];[x,y]=[x*Math.cos(c)-y*Math.sin(c),x*Math.sin(c)+y*Math.cos(c)];return[x,y,z]};
const add=(a,b)=>a.map((v,i)=>v+b[i]),sub=(a,b)=>a.map((v,i)=>v-b[i]);
// faces of a cube: top left corner, U, V (seen from outside)
function faces(f,t){const[x0,y0,z0]=f,[x1,y1,z1]=t;return{north:[[x1,y1,z0],[x0-x1,0,0],[0,y0-y1,0]],south:[[x0,y1,z1],[x1-x0,0,0],[0,y0-y1,0]],east:[[x1,y1,z1],[0,0,z0-z1],[0,y0-y1,0]],west:[[x0,y1,z0],[0,0,z1-z0],[0,y0-y1,0]],up:[[x0,y1,z0],[x1-x0,0,0],[0,0,z1-z0]],down:[[x0,y0,z1],[x1-x0,0,0],[0,0,z0-z1]]}}
const NRM={north:[0,0,-1],south:[0,0,1],east:[1,0,0],west:[-1,0,0],up:[0,1,0],down:[0,-1,0]};
const shade=n=>Math.max(.45,n[1]>0?.7+.3*n[1]*n[1]+0*n[0]:.72)*(1-.25*Math.max(0,n[0])-.05*Math.max(0,n[2]));
const mc={};function model(n,x,y,z,l,Q,yaw){let m=mc[n];if(!m){m=mc[n]=JSON.parse(fs.readFileSync(A+'models/block/'+n+'.json'));}
 for(const e of m.elements||[]){const F=faces(e.from,e.to);for(const k in e.faces){let t=e.faces[k].texture;while(t[0]=='#')t=m.textures[t.slice(1)];const T=tex(t.replace('therift:block/',''));if(!T)continue;
  const r=[0,yaw,0],o=[8,8,8];let q=F[k];const P=add(rot(sub(q[0],o),r),o).map(v=>v/16),n=rot(NRM[k],r);
  Q(add([x,y,z],P),rot(q[1],r).map(v=>v/16),rot(q[2],r).map(v=>v/16),T,e.faces[k].uv||[0,0,16,16],shade(n),e.shade===false?2:l)}}}
const em={};function entity(e,Q,lit){const{file,x,y,z,yaw=180,scale=1}=e;
 if(file=='player'){const T=em.p||(em.p={w:1,h:1,uw:16,d:new Uint8Array([176,172,190,255])});for(const b of[[-4,0,-2,4,12,2],[-8,12,-2,8,24,2],[-4,24,-4,4,32,4]]){const F=faces(b.slice(0,3),b.slice(3));for(const k in F)Q(add([x,y,z],rot(F[k][0],[0,yaw,0]).map(v=>v/16)),rot(F[k][1],[0,yaw,0]).map(v=>v/16),rot(F[k][2],[0,yaw,0]).map(v=>v/16),T,[0,0,16,16],shade(rot(NRM[k],[0,yaw,0])),1)}return}
 let m=em[file];if(!m){m=em[file]=JSON.parse(fs.readFileSync(ROOT+'blockbench/creatures/'+file+'.bbmodel'));m.T={...tex(ROOT+'blockbench/creatures/textures/'+file+'.png')};m.T.uw=m.resolution.width;m.T.uh=m.resolution.height;m.G=tex(ROOT+'blockbench/creatures/textures/'+file+'_glow.png');m.E=Object.fromEntries(m.elements.map(v=>[v.uuid,v]));m.GR=Object.fromEntries((m.groups||[]).map(v=>[v.uuid,v]))}
 const l=e.light??Math.max(.55,lit(Math.floor(x),Math.floor(y+1),Math.floor(z)));
 const walk=(nodes,ch)=>{for(const n of nodes){if(typeof n=='string'){const c=m.E[n];if(!c||c.type&&c.type!='cube')continue;const inf=c.inflate||0,F=faces(c.from.map(v=>v-inf),c.to.map(v=>v+inf)),C=[[c.origin||[0,0,0],c.rotation||[0,0,0]],...ch];
    for(const k in c.faces){const f=c.faces[k];if(f.texture==null)continue;let[P,U,V]=F[k],N=NRM[k];for(const[o,r]of C){P=add(rot(sub(P,o),r),o);U=rot(U,r);V=rot(V,r);N=rot(N,r)}
     const R=[0,yaw,0],s=scale/16;Q(add([x,y,z],rot(P,R).map(v=>v*s)),rot(U,R).map(v=>v*s),rot(V,R).map(v=>v*s),m.T,f.uv,shade(rot(N,R)),l,m.G)}}
   else{const g=m.GR[n.uuid]||n;walk(n.children||[],[[g.origin||[0,0,0],g.rotation||[0,0,0]],...ch])}}};walk(m.outliner,[])}
module.exports={World,render,def,B,tex};
