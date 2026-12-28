// Relief des iles geantes de recifs : l'actuel (copie exacte des formules de GiantTerrain/GiantIslands) et le nouveau.
const M=(1n<<64n)-1n,mask=v=>v&M;let SEED=2026n;
const mix=h=>{h^=h>>31n;h=mask(h*0xBF58476D1CE4E5B9n);h^=h>>29n;return Number(h>>11n)*2**-53};
const C=new Map();
function hash(i,j,s){const k=i+','+j+','+s;let v=C.get(k);if(v===undefined){v=mix(mask(BigInt(i)*0x9E3779B97F4A7C15n+BigInt(j)*0xC2B2AE3D27D4EB4Fn+BigInt(s)*0x165667B19E3779F9n+SEED));C.set(k,v)}return v}
function noise(x,z,sc,s){const fx=x/sc,fz=z/sc,i=Math.floor(fx),j=Math.floor(fz);let u=fx-i,t=fz-j;u=u*u*(3-2*u);t=t*t*(3-2*t);const a=hash(i,j,s)*(1-u)+hash(i+1,j,s)*u,b=hash(i,j+1,s)*(1-u)+hash(i+1,j+1,s)*u;return 2*(a*(1-t)+b*t)-1}
const cl=(v,a,b)=>v<a?a:v>b?b:v,sm=t=>{t=cl(t,0,1);return t*t*(3-2*t)};
const RAD=400,PH=[1.1,4.2,2.7,5.3];
const val=(x,z)=>{const d=Math.hypot(x,z),a=Math.atan2(z,x),r=RAD*(1+.14*Math.sin(3*a+PH[0])+.09*Math.sin(5*a+PH[1])+.05*Math.sin(9*a+PH[2])+.03*Math.sin(17*a+PH[3]));return cl(1-d/r,-1,1)};
function cells(x,z,cell,salt,p,f){const ci=Math.floor(x/cell),cj=Math.floor(z/cell);let b=0;for(let i=ci-1;i<=ci+1;i++)for(let j=cj-1;j<=cj+1;j++)if(hash(i,j,salt)<=p)b=Math.max(b,f(i,j));return b}
function knollsOld(x,z,v){if(v<.12)return 0;return cells(x,z,40,41,.5,(i,j)=>{const px=i*40+8+hash(i,j,42)*24,pz=j*40+8+hash(i,j,43)*24,r=(4+hash(i,j,44)*9)*(1+.2*noise(x,z,7,46)),d=Math.hypot(x-px,z-pz);if(d>=r)return 0;const t=1-d/r;return(8+hash(i,j,45)*22)*Math.min(1,t*2.6)*(.85+.15*t)})}
const old=(x,z)=>100+24*noise(x,z,170,9)+10*noise(x,z,52,10)+3*noise(x,z,17,11)+knollsOld(x,z,val(x,z));
// --- nouveau ---
// mers : une grande (~250 blocs) et trois moyennes, eau parfaitement plate, bord toujours plus haut que l'eau
const SEAS=[{x:-70,z:-40,R:138,L:97,D:26,s:1},{x:165,z:95,R:72,L:101,D:17,s:2},{x:45,z:210,R:64,L:95,D:14,s:3},{x:95,z:-205,R:76,L:99,D:18,s:4}];
const DUNGEON={x:-215,z:215,r:140};
// t : 1 au milieu de la mer, 0 sur le rivage, negatif dehors
function seaAt(x,z){const ox=x,oz=z;x+=13*noise(ox,oz,37,75);z+=13*noise(ox+500,oz,37,76);const V=(val(ox,oz)-.09)*7;let b=null,bt=-9;for(const s of SEAS){const dx=x-s.x,dz=z-s.z,d=Math.hypot(dx,dz);const t=1-d/s.R+.34*noise(x,z,58,70+s.s)+.1*noise(x,z,19,80+s.s);if(t>bt){bt=t;b=s}}return[b,Math.min(bt,V)]}
function coral(x,z,t,v){if(v<.1)return 0;const m=noise(x,z,95,90);const near=t>-.9&&t<.9;return cells(x,z,22,91,near?.62:.3,(i,j)=>{const h=hash(i,j,95),px=i*22+4+hash(i,j,92)*14,pz=j*22+4+hash(i,j,93)*14,r=(2.4+hash(i,j,94)*4.6)*(1+.25*noise(x,z,5,96)),d=Math.hypot(x-px,z-pz);if(d>=r||m<-.25)return 0;const q=1-d/r;return(5+h*h*21)*Math.min(1,q*2.4)*(.8+.2*q)})}
function info(x,z){const v=val(x,z);const[s,t]=seaAt(x,z);const plain=103+9*noise(x,z,170,60)+3.5*noise(x,z,52,61)+.9*Math.sin((x*.55+z*.83+9*noise(x,z,40,62))/3.6);
 let h=plain,ch=0;
 // lits a sec : anciens courants qui se vidaient vers le bord
 const c=Math.abs(noise(x,z,125,63));if(c<.085)ch=sm(1-c/.085)*sm((-t-.42)/.25);h-=9*ch;
 // rivage : remonte au-dessus de l'eau sur tout le tour
 if(t<0){const w=sm(1+t/.55);h=h*(1-w)+(s.L+1.6+5*Math.min(.5,-t))*w;if(t>-.3)h=Math.max(h,s.L+1.05)}
 let dep=0;if(t>=0){dep=Math.min(3,t*34)+(s.D-3)*sm((t-.16)/.5)+3*noise(x,z,24,64)*sm((t-.2)*3);h=s.L-Math.max(.6,dep)}
 let k=coral(x,z,t,v);let top=h+k;if(t>=0&&k>0)top=Math.min(top,s.L-1.5+(hash(Math.floor(x/22),Math.floor(z/22),97)>.7?3:0));
 return{v,s,t,h,k:top-h,top,ch,L:s.L,dep}}
const thick=(x,z,v)=>v<=0?0:6+140*v*.8+18*noise(x,z,16,30)*v+cl(6*v,0,1)*(34+26*noise(x,z,64,31)+14*Math.abs(noise(x,z,16,30)));
const floor=(x,z)=>46-18*noise(x,z,64,31)-10*Math.abs(noise(x,z,16,30));
const bottom=(x,z,v,top)=>Math.max(top-thick(x,z,v),floor(x,z));
const tree=(i,j,x,z)=>{const n=info(x,z);return n.v>.03&&n.t<-.3&&n.ch<.2&&hash(i,j,120)<cl(.14+.26*noise(x,z,75,160),.02,.36)};
module.exports={tree,noise,hash,val,old,info,SEAS,DUNGEON,bottom,cl,sm,seaAt};
if(require.main===module){const{encode}=require('./rendu.js'),fs=require('fs');const W=880,o=440;let water=0,land=0,vol=0,shore=0,mx=0;const A=new Uint8Array(W*W*3),B=new Uint8Array(W*W*3);
 const put=(P,x,y,c,l)=>{for(let i=0;i<3;i++)P[(y*W+x)*3+i]=cl(c[i]*l,0,255)};
 const H1=new Float32Array(W*W),H2=new Float32Array(W*W),I=[];
 for(let y=0;y<W;y++)for(let x=0;x<W;x++){const X=x-o,Z=y-o,i=info(X,Z);I.push(i);H1[y*W+x]=i.v>0?old(X,Z):0;H2[y*W+x]=i.v>0?i.top:0}
 for(let y=1;y<W;y++)for(let x=1;x<W;x++){const X=x-o,Z=y-o,i=I[y*W+x],k=y*W+x;if(i.v<=0){put(A,x,y,[34,22,58],1);put(B,x,y,[34,22,58],1);continue}
  const l1=1+cl((H1[k]-H1[k-1-W])*.09,-.45,.4),l2=1+cl((H2[k]-H2[k-1-W])*.09,-.45,.4);
  {const st=Math.abs(H1[k]-H1[k-1])+Math.abs(H1[k]-H1[k-W]);const tr=cells(X,Z,7,120,.32,(a,b)=>Math.hypot(X-a*7-hash(a,b,121)*6,Z-b*7-hash(a,b,122)*6)<2.6?1:0),lk=cells(X,Z,36,123,.4,(a,b)=>Math.hypot(X-a*36-hash(a,b,124)*36,Z-b*36-hash(a,b,125)*36)<4.5?1:0);put(A,x,y,lk?[140,90,230]:tr?[132,72,176]:st>2.2?[96,90,116]:[206,150,48],l1*(.95+(H1[k]-100)/170))}
  land++;const L=Math.floor(i.L);if(i.t>=0&&i.top<L){water++;vol+=L-Math.floor(i.top);mx=Math.max(mx,L-i.top);const d=cl((L-i.top)/26,0,1);put(B,x,y,[150-90*d,110-70*d,235-70*d],1)}
  else{let c=[226,194,150];if(i.k>1.5)c=i.t>-.6?[222,96,130]:[214,206,204];else if(i.t>-.27||i.ch>.35)c=noise(X,Z,30,66)>.45?[198,168,152]:[226,194,150];else{c=[206,150,48];for(let a=Math.floor(X/7)-1;a<=Math.floor(X/7)+1;a++)for(let b=Math.floor(Z/7)-1;b<=Math.floor(Z/7)+1;b++){const p=a*7+Math.floor(hash(a,b,121)*6),q=b*7+Math.floor(hash(a,b,122)*6);if(Math.hypot(X-p,Z-q)<2.7&&tree(a,b,p,q))c=hash(a,b,126)<.5?[132,72,176]:[120,150,190]}}put(B,x,y,c,l2*(.86+(H2[k]-95)/170))}
  if(i.t>=0!==I[k-1].t>=0)shore++}
 fs.writeFileSync('out/carte_avant.png',encode(W,W,A));fs.writeFileSync('out/carte_apres.png',encode(W,W,B));console.log({land,water,pct:(100*water/land).toFixed(1),vol,profMax:mx.toFixed(1)});
 for(const s of SEAS){let a=1e9,b=-1e9,c=1e9,e=-1e9,n=0,vv=0;for(let q=0;q<I.length;q++){const i=I[q];if(i.s===s&&i.v>0&&i.t>=0&&i.top<Math.floor(s.L)){const x=q%W-o,z=(q/W|0)-o;a=Math.min(a,x);b=Math.max(b,x);c=Math.min(c,z);e=Math.max(e,z);n++;vv+=Math.floor(s.L)-Math.floor(i.top)}}console.log(s.L,'largeur',b-a,'x',e-c,'surface',n,'volume',vv)}
 // controle : aucune case voisine de l'eau plus basse que l'eau
 let leak=0;for(let y=1;y<W-1;y++)for(let x=1;x<W-1;x++){const i=I[y*W+x];if(!(i.v>0&&i.t>=0&&i.top<i.L))continue;for(const d of[1,-1,W,-W]){const n=I[y*W+x+d];if(!(n.t>=0)&&(n.v<=0||Math.floor(n.top)<i.L))leak++}}console.log('fuites',leak)}
