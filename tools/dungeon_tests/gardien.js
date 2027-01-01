// draws the model from GuardianModels.java: same frame and same operations as Minecraft
const fs=require('fs'),zlib=require('zlib'),{tex}=require('./vox.js');
const R=(require('os').homedir()+'/Desktop/Rift-Navigator-create/src/main/'),J=fs.readFileSync(R+'java/team/useless/therift/dimension/client/GuardianModels.java','utf8');
const N='(-?[\\d.]+)F',nums=s=>s.match(/-?\d+\.\d+(?=F)/g).map(Number);
function model(fn,anim){const body=J.split(`LayerDefinition ${fn}()`)[1].split('LayerDefinition.create(')[0],P={root:{c:[],b:[],pose:[0,0,0,0,0,0]}},by={};
 for(const st of body.split(';')){const m=st.match(/PartDefinition (\w+) = (\w+)\.addOrReplaceChild\("(\w+)"/);if(!m)continue;const p={n:m[3],c:[],b:[],pose:nums(st.split('offsetAndRotation(')[1])};
  for(const b of st.matchAll(/texOffs\((\d+), (\d+)\)(\.mirror\(\))?\.addBox\(([^)]*?)\)/g))p.b.push({u:+b[1],v:+b[2],m:!!b[3],q:nums(b[4])});P[m[1]]=p;by[m[3]]=p;P[m[2]].c.push(p)}
 const A={};for(const b of J.split('map.put(').slice(1)){const n=b.match(/"(\w+)"/)[1];A[n]=A[n]||[];if((anim=='rise')!=(n=='rise'))continue;for(const c of b.split('.build()')[0].split('.addAnimation(').slice(1)){A[n].push({bone:c.match(/"(\w+)"/)[1],t:c.match(/Targets\.(\w+)/)[1],k:[...c.matchAll(/Keyframe\((-?[\d.]+)F, KeyframeAnimations\.(\w+)\(([^)]*)\)/g)].map(k=>({t:+k[1],f:k[2],v:nums(k[3])}))})}}
 return{root:P.root,by,A}}
const mul=(a,b)=>{const o=[];for(let i=0;i<3;i++)for(let j=0;j<4;j++)o.push(a[i*4]*b[j]+a[i*4+1]*b[4+j]+a[i*4+2]*b[8+j]+(j==3?a[i*4+3]:0));return o};
const T=(x,y,z)=>[1,0,0,x,0,1,0,y,0,0,1,z],RX=a=>{const c=Math.cos(a),s=Math.sin(a);return[1,0,0,0,0,c,-s,0,0,s,c,0]},RY=a=>{const c=Math.cos(a),s=Math.sin(a);return[c,0,s,0,0,1,0,0,-s,0,c,0]},RZ=a=>{const c=Math.cos(a),s=Math.sin(a);return[c,-s,0,0,s,c,0,0,0,0,1,0]};
const W=2400,H=1560,img=new Float32Array(W*H*3).fill(.1),Z=new Float32Array(W*H).fill(1e9);
function draw(fn,texture,anim,time,ox,oy,S,yaw,open){const m=model(fn,anim),t=tex(R+'resources/assets/therift/textures/entity/'+texture+'.png'),g=tex(R+'resources/assets/therift/textures/entity/'+texture+'_glow.png');
 for(const p of Object.values(m.by)){p.p=[...p.pose];p.s=[1,1,1]}
 for(const a of m.A[anim]||[]){const p=m.by[a.bone];let i=a.k.findIndex(k=>k.t>time);let v;if(i<0)v=a.k.at(-1).v;else if(!i)v=a.k[0].v;else{const q=a.k[i-1],w=a.k[i],f=(time-q.t)/(w.t-q.t);v=q.v.map((x,j)=>x+(w.v[j]-x)*f)}
  if(a.t=='ROTATION')v.forEach((x,j)=>p.p[3+j]+=x*Math.PI/180);if(a.t=='POSITION'){p.p[0]+=v[0];p.p[1]-=v[1];p.p[2]+=v[2]}if(a.t=='SCALE')p.s=v}
 if(open){m.by.heart_bark_left.p[4]=1.83;m.by.heart_bark_right.p[4]=-1.83}
 // to the screen: the model has y down and its front at -z
 const view=mul(T(ox,oy,0),mul([S,0,0,0,0,S,0,0,0,0,S,0],mul(RX(.35),mul(RY(yaw),T(0,-24,0)))));
 (function walk(p,M){if(p.p){M=mul(M,mul(T(p.p[0],p.p[1],p.p[2]),mul(RZ(p.p[5]),mul(RY(p.p[4]),mul(RX(p.p[3]),[p.s[0],0,0,0,0,p.s[1],0,0,0,0,p.s[2],0])))))}
  for(const b of p.b){let[x,y,z,w,h,d]=b.q,X=x+w,Y=y+h,Q=z+d,u=b.u,v=b.v;if(b.m)[x,X]=[X,x];
   // faces of ModelPart.Cube
   const f=[[[X,y,Q],[x,y,Q],[x,y,z],u+d,v,w,d],[[X,Y,z],[x,Y,z],[x,Y,Q],u+d+w,v+d,w,-d],[[x,y,z],[x,y,Q],[x,Y,Q],u,v+d,d,h,1],[[X,y,z],[x,y,z],[x,Y,z],u+d,v+d,w,h],[[X,y,Q],[X,y,z],[X,Y,z],u+d+w,v+d,d,h],[[x,y,Q],[X,y,Q],[X,Y,Q],u+2*d+w,v+d,w,h]];
   for(const[a,bb,cc,fu,fv,fw,fh,west]of f){const pt=q=>[0,1,2].map(i=>M[i*4]*q[0]+M[i*4+1]*q[1]+M[i*4+2]*q[2]+M[i*4+3]);let A=pt(a),B=pt(bb),C=pt(cc);// A=(u2,v1) B=(u1,v1) C=(u1,v2)
    let U0=fu,U1=fu+fw;if(west)[A,B,C]=[pt([x,y,z]),pt([x,y,Q]),pt([x,Y,Q])];
    const e1=A.map((q,i)=>q-B[i]),e2=C.map((q,i)=>q-B[i]),n=[e1[1]*e2[2]-e1[2]*e2[1],e1[2]*e2[0]-e1[0]*e2[2],e1[0]*e2[1]-e1[1]*e2[0]],l=Math.hypot(...n)||1,sh=.62+.3*Math.abs(n[1]/l)*(1)+.12*Math.abs(n[2]/l);
    const det=e1[0]*e2[1]-e1[1]*e2[0];if(Math.abs(det)<1e-6)continue;const D=[A[0]+e2[0],A[1]+e2[1]],xs=[A[0],B[0],C[0],D[0]],ys=[A[1],B[1],C[1],D[1]];
    for(let py=Math.max(0,Math.floor(Math.min(...ys)));py<=Math.min(H-1,Math.max(...ys));py++)for(let px=Math.max(0,Math.floor(Math.min(...xs)));px<=Math.min(W-1,Math.max(...xs));px++){const dx=px+.5-B[0],dy=py+.5-B[1],s=(dx*e2[1]-dy*e2[0])/det,r=(e1[0]*dy-e1[1]*dx)/det;if(s<0||s>=1||r<0||r>=1)continue;const zz=B[2]+s*e1[2]+r*e2[2],k=py*W+px;if(zz>=Z[k])continue;
     const tu=Math.floor(U0+s*(U1-U0)),tv=Math.floor(fv+r*fh-(fh<0?1e-6:0)),o=(tv*t.w+tu)*4,px4=t.d||t.data;if(px4[o+3]<30)continue;Z[k]=zz;const gg=g&&(g.d||g.data)[o+3]>0;for(let c=0;c<3;c++)img[k*3+c]=px4[o+c]/255*(gg?1.1:sh)}}}
  for(const c of p.c)walk(c,M)})(m.root,view)}
const L=[['idle',0],['walk',.5],['sleep',0],['wake',2.5],['slam',.8],['slam',1.1],['sweep',.8],['sweep',1],['roots',.5],['exhausted',.4],['roar',1],['charge',.2],['stunned',.8],['death',2.8],['idle',0,1]];
L.forEach(([a,t,o],i)=>draw('sylvanGuardian','sylvan_guardian',a,t,150+(i%8)*300,560+Math.floor(i/8)*680,2.9,.45,o));draw('petrifiedRootSpike','petrified_root_spike','rise',.7,2250,1240,6,.45);
const raw=Buffer.alloc((W*3+1)*H);for(let y=0;y<H;y++)for(let x=0;x<W*3;x++)raw[y*(W*3+1)+1+x]=Math.min(255,img[y*W*3+x]*255);
const crc=b=>{let c=~0;for(const q of b){c^=q;for(let k=0;k<8;k++)c=c>>>1^(c&1?0xEDB88320:0)}return~c>>>0},ck=(t,b)=>{const o=Buffer.alloc(12+b.length);o.writeUInt32BE(b.length,0);o.write(t,4,'latin1');b.copy(o,8);o.writeUInt32BE(crc(o.subarray(4,8+b.length)),8+b.length);return o},ih=Buffer.alloc(13);ih.writeUInt32BE(W,0);ih.writeUInt32BE(H,4);ih[8]=8;ih[9]=2;
fs.writeFileSync('v_gardien.png',Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),ck('IHDR',ih),ck('IDAT',zlib.deflateSync(raw)),ck('IEND',Buffer.alloc(0))]));
