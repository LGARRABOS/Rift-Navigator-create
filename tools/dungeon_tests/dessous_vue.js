// Vue en perspective du dessous de l'ile. usage : node dessous_vue.js <image.png> <x> <y> <z> <vers x> <vers y> <vers z> <carte.json> [autre carte.json]
// Coordonnees de la carte (0..2R) ; les cartes sont ecrites par dessous.py. Deux cartes : avant a gauche, apres a droite.
const fs=require('fs'),zlib=require('zlib');const [,,out,...a]=process.argv,[X,Y,Z,U,V,W]=a.slice(0,6).map(Number),maps=a.slice(6).map(f=>JSON.parse(fs.readFileSync(f)));
const w=720,h=480,D=Buffer.alloc((w*maps.length*3+1)*h);const n=v=>{const l=Math.hypot(...v);return v.map(q=>q/l)},cr=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
const f=n([U-X,V-Y,W-Z]),r=n(cr(f,[0,1,0])),u=cr(r,f);
maps.forEach((H,m)=>{const N=H.length;for(let j=0;j<h;j++)for(let i=0;i<w;i++){const s=(i-w/2)/(h/2)*.8,t=(h/2-j)/(h/2)*.8,d=n(f.map((q,k)=>q+r[k]*s+u[k]*t));
 let x=Math.floor(X),y=Math.floor(Y),z=Math.floor(Z),c=[96,72,120],face=-1;const st=d.map(Math.sign),dt=d.map(q=>Math.abs(1/q)),p=[X,Y,Z],q=[x,y,z],tm=p.map((v,k)=>(st[k]>0?q[k]+1-v:v-q[k])*dt[k]);let L=0;
 for(let g=0;g<900;g++){const k=tm[0]<tm[1]?(tm[0]<tm[2]?0:2):(tm[1]<tm[2]?1:2);L=tm[k];q[k]+=st[k];tm[k]+=dt[k];if(q[0]<0||q[2]<0||q[0]>=N||q[2]>=N||q[1]<0||q[1]>110)break;const b=H[q[2]][q[0]];if(b!==null&&q[1]>=b){face=k;break}}
 if(face>=0){const g=[.95,.5,.72][face]*(.93+.14*((q[0]*7+q[1]*13+q[2]*29)%5)/5),e=Math.min(.75,L/330);c=[122,140,158].map((v,k)=>v*g*(1-e)+[96,72,120][k]*e)}
 const o=j*(w*maps.length*3+1)+1+(m*w+i)*3;for(let k=0;k<3;k++)D[o+k]=m&&i<3?255:c[k]}});
const T=[];for(let i=0;i<256;i++){let c=i;for(let k=0;k<8;k++)c=c&1?0xedb88320^(c>>>1):c>>>1;T[i]=c>>>0}
const ck=(t,b)=>{const o=Buffer.alloc(12+b.length);o.writeUInt32BE(b.length,0);o.write(t,4,'latin1');b.copy(o,8);let c=~0;for(let i=4;i<8+b.length;i++)c=T[(c^o[i])&255]^(c>>>8);o.writeUInt32BE(~c>>>0,8+b.length);return o};
const I=Buffer.alloc(13);I.writeUInt32BE(w*maps.length,0);I.writeUInt32BE(h,4);I[8]=8;I[9]=2;fs.writeFileSync(out,Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),ck('IHDR',I),ck('IDAT',zlib.deflateSync(D)),ck('IEND',Buffer.alloc(0))]));
