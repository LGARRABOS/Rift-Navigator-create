// Dessin des quatre styles de faille par-dessus un rendu (couleur + profondeur). Repere local : a = largeur, b = hauteur, c = vers le vaisseau.
const U=require('./ui.js'),S=require('./scene.js');const{fbm,vn,h2,cl,mix}=U;
const sm=v=>{v=cl(v);return v*v*(3-2*v)},ex=Math.exp,sub=(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]],dot=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],nor=a=>{const l=Math.hypot(...a)||1;return a.map(v=>v/l)},cr=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
const PAL={rift:{deep:[16,7,40],mid:[104,38,190],hot:[222,112,255],lite:[255,226,255],rim:[255,240,255]},nether:{deep:[34,5,6],mid:[170,34,14],hot:[255,120,34],lite:[255,226,150],rim:[255,244,214]},end:{deep:[10,14,22],mid:[70,120,96],hot:[172,240,186],lite:[240,255,232],rim:[250,255,244]}};
const ramp=(P,t)=>t<.35?mix(P.deep,P.mid,t/.35):t<.72?mix(P.mid,P.hot,(t-.35)/.37):mix(P.hot,P.lite,cl((t-.72)/.28));
// ---------- paysage vu dans la faille : ciel + deux couches d'iles ----------
const PC={};
function layers(kind){if(PC[kind])return PC[kind];const isl=(o,yaw,x,y,z)=>S.put(S.isle(o),yaw,x/(16/9),y,z);
 const cam=(Q,fog,sky)=>S.cam(Q,{w:1100,h:1100,fog,sky});const K={rift:[[60,34,110],[172,110,210],[80,50,120]],nether:[[80,16,10],[210,70,30],[90,20,10]],end:[[20,26,34],[110,150,130],[30,40,44]]}[kind];
 const st=kind=='rift'?['isles','reef','crystal']:kind=='nether'?['nether','nether','nether']:['end','end','end'];
 const far=cam([...isl({R:12,H:17,seed:21,st:st[0],trees:3,hill:5},30,-.30,.30,330),...isl({R:9,H:14,seed:22,st:st[0],trees:2},10,.22,-.02,300),...isl({R:9,H:16,seed:23,st:st[2],trees:0,crystals:kind=='rift'?6:0},0,.10,.55,320),...isl({R:9,H:12,seed:24,st:st[1],trees:1},0,-.18,-.12,340),...isl({R:9,H:13,seed:25,st:st[0],trees:2},0,.62,.28,320),...isl({R:12,H:16,seed:26,st:st[0],trees:3},0,-.66,-.02,320),...isl({R:7,H:12,seed:28,st:st[1],trees:1},0,.02,-.62,330),...isl({R:9,H:14,seed:29,st:st[0],trees:2},0,-.5,.72,330)],330,K);
 const big=isl({R:14,H:21,seed:37,st:st[1],trees:4,hill:6,ax:1.25},-20,-.52,-.62,190);const near=cam([...big,...isl({R:17,H:24,seed:31,st:st[0],trees:5,hill:7,ax:1.3},25,.30,-.52,190),...isl({R:10,H:15,seed:33,st:st[1],trees:2,hill:4},0,-.34,-.24,190),...isl({R:7,H:11,seed:35,st:st[0],trees:1,hill:3},0,.24,.34,200),...isl({R:12,H:18,seed:36,st:st[2],trees:0,crystals:kind=='rift'?7:0,hill:4},0,-.62,.40,190)],420,K);
 return PC[kind]=[far,near]}
const ST=require('./scene.js').ST;
const smp=(L,x,y)=>{const i=((x+1)/2*L.w)|0,j=((1-y)/2*L.h)|0;if(x<=-1||y<=-1||i>=L.w||j>=L.h||i<0||j<0)return null;const k=(j*L.w+i)*4;return L.d[k+3]>.02?[L.d[k],L.d[k+1],L.d[k+2],L.d[k+3]]:null};
function sky(P,x,y,t){const r=Math.hypot(x*1.25,y*.8+.05),A=Math.atan2(y+.12,x*1.1)+1.6/(r+.45)-t*.06;const n=fbm(Math.cos(A)*r*3.4+7,Math.sin(A)*r*3.4+3),m=fbm(x*3+20+n*1.6,y*3+n*1.2-t*.03);let l=.10+.60*cl((n-.36)*2.5)*cl(1.25-r*.7)+.40*cl((m-.52)*3.4)*cl(1.4-r)+.85*ex(-r*r*4.5);l=Math.round(l*14)/14;let c=ramp(P,cl(l));const s=h2(Math.floor(x*170),Math.floor(y*170));if(s>.9965&&l<.55)c=mix(c,[255,240,255],.85);return c}
/** Couleur du monde d'en face pour le point (a,b) du plan et le rayon local d. H = hauteur de la faille. */
function world(G,a,b,d,t,near=1){const H=G.h,P=G.P,k=d[2]<0?1:-1,g=Math.max(.22,Math.abs(d[2])),x=d[0]/g*k*0+d[0]/g,y=d[1]/g;const q=v=>Math.floor(v*G.res)/G.res;
 const at=(D,s)=>{let u=(a+x*D*H)/(H*s),v=(b+y*D*H)/(H*s);return[k>0?u:-u,v]};
 const fo=x=>{x=((x+1.3)%5.2+5.2)%5.2;return(x>2.6?5.2-x:x)-1.3},wr=x=>((x+1)%2+2)%2-1;let[u,v]=at(.95,.95);u=q(u);v=q(v);let c=sky(P,fo(u),fo(v),t);const L=layers(G.kind);let[u1,v1]=at(.62,.62);let s=smp(L[0],wr(q(u1)),q(v1));if(s)c=c.map((e,i)=>e*(1-s[3])+s[i]*.95);[u1,v1]=at(.27,.50);s=smp(L[1],wr(q(u1)),q(v1));if(s&&near)c=c.map((e,i)=>e*(1-s[3])+s[i]*1.1);return c}
// ---------- trace ----------
class Fx{constructor(B,o){this.B=B;const y=(o.yaw||0)*Math.PI/180;this.C=o.C;this.n=[Math.cos(y),0,Math.sin(y)];this.A=[-this.n[2],0,this.n[0]];this.w=o.w;this.h=o.h;this.s=o.h/58;this.kind=o.kind||'rift';this.P=PAL[this.kind];this.res=o.res||230;this.cell=o.cell||.2;this.seed=o.seed||3;this.night=o.night||0;this.q=[]}
 W(p){return[0,1,2].map(i=>this.C[i]+this.A[i]*p[0]+(i==1?p[1]:0)+this.n[i]*p[2])}
 L(v){return[dot(v,this.A),v[1],dot(v,this.n)]}
 /** Polygone convexe : sh(a,b,c,rayon local) -> [r,g,b,alpha,additif]. o.w : ecrit la profondeur. */
 poly(pts,sh,o={}){const c=[0,1,2].map(i=>pts.reduce((s,p)=>s+p[i],0)/pts.length);this.q.push({pts,sh,o,d:o.z!==undefined?o.z:Math.hypot(...sub(this.W(c),this.B.eye))-(o.bias||0)})}
 flush(){this.q.sort((a,b)=>(b.o.w?1:0)-(a.o.w?1:0)||b.d-a.d);for(const q of this.q)this.ras(q);this.q=[]}
 ras({pts,sh,o}){const B=this.B;let V=pts.map(p=>B.pro(this.W(p)));if(V.every(v=>v[2]<.1))return;if(V.some(v=>v[2]<.1)){const r=[];for(let i=0;i<V.length;i++){const a=V[i],b=V[(i+1)%V.length];if(a[2]>=.1)r.push(a);if((a[2]>=.1)!=(b[2]>=.1)){const t=(.1-a[2])/(b[2]-a[2]);r.push(a.map((v,k)=>v+(b[k]-v)*t))}}V=r}
  const X=V.map(v=>[B.W/2+v[0]*B.foc/v[2],B.H/2-v[1]*B.foc/v[2],1/v[2]]);const eL=this.L(sub(B.eye,this.C));
  for(let i=1;i+1<X.length;i++){const a=X[0],b=X[i],c=X[i+1],ar=(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);if(Math.abs(ar)<1e-6)continue;const x0=Math.max(0,Math.ceil(Math.min(a[0],b[0],c[0])-.5)),x1=Math.min(B.W-1,Math.floor(Math.max(a[0],b[0],c[0])-.5)),y0=Math.max(0,Math.ceil(Math.min(a[1],b[1],c[1])-.5)),y1=Math.min(B.H-1,Math.floor(Math.max(a[1],b[1],c[1])-.5));
   for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++){const px=x+.5,py=y+.5,w1=((px-a[0])*(c[1]-a[1])-(py-a[1])*(c[0]-a[0]))/ar,w2=((b[0]-a[0])*(py-a[1])-(b[1]-a[1])*(px-a[0]))/ar,w0=1-w1-w2;if(w0<0||w1<0||w2<=0&&i+2<X.length&&w2<0||w2<0)continue;const z=1/(w0*a[2]+w1*b[2]+w2*c[2]),k=y*B.W+x;if(z>=B.zb[k])continue;
    const dx=(px-B.W/2)/B.foc,dy=(B.H/2-py)/B.foc,d=[0,1,2].map(j=>B.F[j]+B.R[j]*dx+B.Up[j]*dy),l=this.L(d);const r=sh(eL[0]+l[0]*z,eL[1]+l[1]*z,eL[2]+l[2]*z,nor(l),px,py);if(!r)continue;const A=r[3],q=k*3;
    if(A>0||r[4]){const ad=r[4]||0;for(let j=0;j<3;j++){const v=B.im[q+j]*(1-A)+r[j]*A;B.im[q+j]=ad?v+r[j]*ad*(1-Math.min(1,v/330)):v}}if(o.w&&A>.5)B.zb[k]=z}}}
 /** Trait lumineux face a la camera. */
 line(p,q,wd,col,al,ad=0,o={}){const e=this.L(sub(this.B.eye,this.C)),m=p.map((v,i)=>(v+q[i])/2),s=nor(cr(sub(q,p),sub(e,m))).map(v=>v*wd);this.poly([[p[0]-s[0],p[1]-s[1],p[2]-s[2]],[p[0]+s[0],p[1]+s[1],p[2]+s[2]],[q[0]+s[0],q[1]+s[1],q[2]+s[2]],[q[0]-s[0],q[1]-s[1],q[2]-s[2]]],()=>[...col,al,ad],o)}
 dot(p,r,col,al,ad=0){const e=this.B,R=this.L(e.R).map(v=>v*r),V=this.L(e.Up).map(v=>v*r);this.poly([[-1,-1],[1,-1],[1,1],[-1,1]].map(([i,j])=>p.map((v,k)=>v+R[k]*i+V[k]*j)),()=>[...col,al,ad])}
 halo(rx,ry,k,col,c=0){const X=rx*1,Y=ry*1;this.poly([[-X,-Y,c],[X,-Y,c],[X,Y,c],[-X,Y,c]],(a,b)=>{const r=Math.hypot(a/X,b/Y);if(r>=1)return null;const g=(1-r)**2.2*k;return[...col,g*(this.night?.35:.62),g*(this.night?.8:.4)]},{z:1e6})}
}
const quant=(v,c)=>(Math.floor(v/c)+.5)*c;
const prof=v=>Math.abs(v)>=1?0:Math.pow(Math.sin(Math.PI*Math.pow((v+1)/2,.88)),1.15);
module.exports={Fx,PAL,ramp,world,layers,sky,sm,quant,prof,U,S,sub,dot,nor,cr,ST};
