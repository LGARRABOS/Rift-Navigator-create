// place un .bbmodel (pose fixe) dans une scene
const fs=require('fs'),{TX,decode}=require('./rendu.js');const C={};
const FG={north:[[1,1,0],[0,1,0],[0,0,0],[1,0,0]],south:[[0,1,1],[1,1,1],[1,0,1],[0,0,1]],east:[[1,1,1],[1,1,0],[1,0,0],[1,0,1]],west:[[0,1,0],[0,1,1],[0,0,1],[0,0,0]],up:[[1,1,1],[0,1,1],[0,1,0],[1,1,0]],down:[[1,0,0],[0,0,0],[0,0,1],[1,0,1]]};
const SH={up:1,down:.6,north:.86,south:.86,east:.72,west:.72};
const rot=(p,o,r)=>{let[x,y,z]=p.map((v,i)=>v-o[i]);const[a,b,c]=r.map(v=>v*Math.PI/180);let t=y*Math.cos(a)-z*Math.sin(a);z=y*Math.sin(a)+z*Math.cos(a);y=t;t=x*Math.cos(b)+z*Math.sin(b);z=-x*Math.sin(b)+z*Math.cos(b);x=t;t=x*Math.cos(c)-y*Math.sin(c);y=x*Math.sin(c)+y*Math.cos(c);x=t;return[x+o[0],y+o[1],z+o[2]]};
function mkTex(buf){const t=decode(buf);t.opaque=false;t.trans=false;t.mips=[t];return t}
function load(f){if(C[f])return C[f];const j=JSON.parse(fs.readFileSync(f)),T=mkTex(Buffer.from(j.textures[0].source.split(',')[1],'base64'));const g={},e={};for(const q of j.groups||[])g[q.uuid]=q;for(const q of j.elements)e[q.uuid]=q;
 const gf=f.replace(/([^/]+)\.bbmodel$/,'textures/$1_glow.png');const G=fs.existsSync(gf)?decode(fs.readFileSync(gf)):null;const W=j.resolution.width,H=j.resolution.height,out=[];
 const walk=(n,ch)=>{if(typeof n=='string'){const c=e[n];if(!c||c.export===false)return;const i=c.inflate||0,a=c.from.map(v=>v-i),b=c.to.map(v=>v+i);for(const k in c.faces){const F=c.faces[k];if(F.texture===null)continue;const[u0,v0,u1,v1]=F.uv;if(u0==u1||v0==v1)continue;let P=FG[k].map(p=>p.map((v,q)=>v?b[q]:a[q]));if(c.rotation)P=P.map(p=>rot(p,c.origin,c.rotation));for(const h of ch)P=P.map(p=>rot(p,h.origin,h.rotation||[0,0,0]));
    let gl=0,al=255;if(G){const x=Math.min(G.w-1,Math.floor((u0+u1)/2*G.w/W)),y=Math.min(G.h-1,Math.floor((v0+v1)/2*G.h/H));gl=G.d[(y*G.w+x)*4+3]}al=T.d[(Math.min(T.h-1,Math.floor((v0+v1)/2*T.h/H))*T.w+Math.min(T.w-1,Math.floor((u0+u1)/2*T.w/W)))*4+3];
    out.push({P,U:[[u0/W,v0/H],[u1/W,v0/H],[u1/W,v1/H],[u0/W,v1/H]],k,gl:gl>0,tr:al>20&&al<240})}}else{const h=g[n.uuid]||n;for(const c of n.children||[])walk(c,[h,...ch])}};
 for(const n of j.outliner)walk(n,[]);return C[f]={out,T}}
// l : [ciel, blocs, ao]
exports.mob=(f,[x,y,z],yaw=0,l=[1,0,1],s=1,pitch=0)=>{const{out,T}=load(f);return out.map(q=>({P:q.P.map(p=>{p=rot(p,[0,0,0],[pitch,yaw,0]);return[x+p[0]*s/16,y+p[1]*s/16,z+p[2]*s/16]}),U:q.U,T,L:[l,l,l,l],sh:SH[q.k],glow:q.gl,tr:q.tr,two:1}))};
exports.solid=(c)=>({w:1,h:1,d:new Uint8Array([...c,255]),opaque:true,trans:false,get mips(){return[this]}});
exports.player=(at,yaw,l)=>{const T=exports.solid([170,166,182]),o=[];for(const[a,b]of[[[-4,24,-4],[4,32,4]],[[-4,12,-2],[4,24,2]],[[-8,12,-2],[-4,24,2]],[[4,12,-2],[8,24,2]],[[-4,0,-2],[-.2,12,2]],[[.2,0,-2],[4,12,2]]])for(const k in FG)o.push({P:FG[k].map(p=>{const q=rot(p.map((v,i)=>v?b[i]:a[i]),[0,0,0],[0,yaw,0]);return q.map((v,i)=>v/16+at[i])}),U:[[0,0],[1,0],[1,1],[0,1]],T,L:[l,l,l,l],sh:SH[k],two:1});return o};
