// Monde normal vu dans la faille du menu : overworld_sky, _far, _near. node monde_normal.js, puis copier
// tex/overworld_*.png dans textures/misc/rift. X=... : autre endroit de la plaine.
const {shoot}=require('./rendu.js'),{plaine}=require('./monde.js'),U=require('./ui.js'),fs=require('fs');
const N=512,C=.02,H=58,EA=50,EB=4,B0=-3,OUT='tex/';// C : pente de vue par bloc de faille ; EA, EB : regard du menu ; B0 : hauteur de l'horizon
fs.mkdirSync(OUT,{recursive:true});
// memes nombres que RiftMesh.interior : profondeur, taille, etendue
const cadre=(depth,size,span)=>{const k=depth*.795;return{n:span*H*size*C/(1+k),x:EA*k/(1+k)*C,y:(EB*k/(1+k)-B0)*C}};
const q=(v,s)=>Math.max(0,Math.min(255,Math.round(v/s)*s)),zl=require('zlib');
function ec(n,d){const T=[];for(let i=0;i<256;i++){let c=i;for(let k=0;k<8;k++)c=c&1?0xEDB88320^(c>>>1):c>>>1;T[i]=c>>>0}
 const crc=b=>{let c=~0;for(const x of b)c=T[(c^x)&255]^(c>>>8);return(~c)>>>0},bloc=(t,b)=>{const q=Buffer.concat([Buffer.from(t),b]),l=Buffer.alloc(4),c=Buffer.alloc(4);l.writeUInt32BE(b.length);c.writeUInt32BE(crc(q));return Buffer.concat([l,q,c])};
 const h=Buffer.alloc(13),r=Buffer.alloc((N*4+1)*N);h.writeUInt32BE(N,0);h.writeUInt32BE(N,4);h[8]=8;h[9]=6;for(let y=0;y<N;y++)d.copy(r,y*(N*4+1)+1,y*N*4,(y+1)*N*4);
 fs.writeFileSync(OUT+n+'.png',Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),bloc('IHDR',h),bloc('IDAT',zl.deflateSync(r,{level:9})),bloc('IEND',Buffer.alloc(0))]))}
// --- ciel : degrade, soleil, nuages plats en blocs, montagnes
{const f=cadre(.95,.95,5.2),d=Buffer.alloc(N*N*4),mix=(a,b,t)=>a.map((v,i)=>v+(b[i]-v)*t),cl=U.cl;
 for(let j=0;j<N;j++)for(let i=0;i<N;i++){const x=f.x+((i+.5)/N-.25)*f.n,y=f.y+(.25-(j+.5)/N)*f.n;// decalage 1,3 sur 5,2 = un quart
  let c=mix([190,218,255],[96,150,246],cl(Math.round(y*14)/14*1.5));
  if(Math.abs(x-.015)<.042&&Math.abs(y-.36)<.042)c=[255,248,196];else if(Math.abs(x-.015)<.062&&Math.abs(y-.36)<.062)c=mix(c,[255,244,190],.45);
  if(y>.1&&!(Math.abs(x-.015)<.09&&Math.abs(y-.36)<.09)){const D=60/y,wx=Math.floor((x*D+400)/9),wz=Math.floor(D/9);if(U.fbm(wx/4.2+11,wz/3.1+5)>.57)c=mix(c,[255,255,255],.85*cl((y-.1)*9))}
  const pas=Math.floor(x*70)/70;const m2=-.03+.17*U.fbm(pas*5+3,2)**1.5+.03*U.fbm(pas*19,7),m1=-.09+.13*U.fbm(pas*6+40,9)+.02*U.fbm(pas*24,1);
  if(y<m2){c=[142,170,216];if(y>.085)c=[232,240,252]}if(y<m1)c=[104,150,158];
  const o=(j*N+i)*4;for(let e=0;e<3;e++)d[o+e]=q(c[e],4);d[o+3]=255}
 ec('overworld_sky',d)}
// --- plaine et collines, decoupees en deux distances
const P=plaine(300,{seed:23,relief:15,bosses:2,free:(x,z)=>Math.abs(z-186-Math.sin(x/26)*13)<20||U.h2(x*7,z*3)<.55}),eye=[+(process.env.X||60),52,299];
const rendu=(nom,f,keep,R0)=>{const R=f.n/2+Math.max(Math.abs(f.x),Math.abs(f.y)),W=Math.round(N*2*R/f.n);const S=shoot(P.quads,null,{eye,at:[eye[0],eye[1],0],fov:2*Math.atan(R)*180/Math.PI,w:W,h:W,layer:1,ss:3,keep,fog:420,sky:[[96,150,246],[176,208,250],[120,160,200]],skyC:[1.5,1.5,1.3],amb:.25});
 const p=N/f.n,x0=Math.round(W/2+(f.x-f.n/2)*p),y0=Math.round(W/2-(f.y+f.n/2)*p),d=Buffer.alloc(N*N*4);for(let j=0;j<N;j++)for(let i=0;i<N;i++){const a=((j+y0)*W+i+x0)*4,o=(j*N+i)*4;if(!(S.d[a+3]>.45))continue;for(let e=0;e<3;e++)d[o+e]=q(S.d[a+e]/S.d[a+3]*1.4,4);d[o+3]=255}ec(nom,d)};
const bord=p=>58+14*(U.fbm(p[0]/14+5,3)-.5)*2;
rendu('overworld_far',cadre(.62,.62,3),p=>299-p[2]>44);
rendu('overworld_near',cadre(.27,.5,3),p=>299-p[2]<bord(p));
