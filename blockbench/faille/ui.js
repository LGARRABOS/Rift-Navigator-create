const fs=require('fs'),{decode,encode}=require('./rendu.js');const AS=(require('os').homedir()+'/Desktop/Rift-Navigator-create/src/main/resources/assets/therift/');
const TF=decode(fs.readFileSync(AS+'textures/font/title.png')),MF=decode(fs.readFileSync('../rift-standalone-outils/ecrans/ascii.png'));
const h2=(x,y)=>{let h=Math.imul((x|0)*374761393+(y|0)*668265263|0,1274126177);h^=h>>>15;return(h>>>0)/4294967296};
const vn=(x,y)=>{const i=Math.floor(x),j=Math.floor(y),s=t=>t*t*(3-2*t),u=s(x-i),v=s(y-j);return(h2(i,j)*(1-u)+h2(i+1,j)*u)*(1-v)+(h2(i,j+1)*(1-u)+h2(i+1,j+1)*u)*v};
const fbm=(x,y)=>vn(x,y)*.5+vn(x*2.1+9,y*2.1)*.28+vn(x*4.3,y*4.3+4)*.15+vn(x*9,y*9+7)*.07;
const mix=(a,b,t)=>a.map((v,i)=>v+(b[i]-v)*t),cl=(v,a=0,b=1)=>v<a?a:v>b?b:v,hex=n=>[n>>16&255,n>>8&255,n&255];
class Full{constructor(w=1920,h=1080){this.w=w;this.h=h;this.d=new Float32Array(w*h*3)}
 each(f){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const c=f(x,y);if(c){const k=(y*this.w+x)*3;this.d[k]=c[0];this.d[k+1]=c[1];this.d[k+2]=c[2]}}return this}
 get(x,y){const k=(y*this.w+x)*3;return[this.d[k],this.d[k+1],this.d[k+2]]}
 add(f){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const c=f(x,y);if(c){const k=(y*this.w+x)*3;for(let i=0;i<3;i++)this.d[k+i]+=c[i]*(1-this.d[k+i]/300)}}return this}
 mul(f){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const v=f(x,y),k=(y*this.w+x)*3;for(let i=0;i<3;i++)this.d[k+i]*=v}return this}
 layer(L,g){for(let i=0;i<this.w*this.h;i++){const a=L.d[i*4+3];if(!a)continue;let t=1,ad=null;if(g){[t,ad]=g(i%this.w,(i/this.w)|0)}for(let c=0;c<3;c++){const v=L.d[i*4+c]*t+(ad?ad[c]*a:0);this.d[i*3+c]=this.d[i*3+c]*(1-a)+v}}return this}
 low(P,s=4){for(let y=0;y<this.h;y++)for(let x=0;x<this.w;x++){const k=(((y/s)|0)*P.w+((x/s)|0))*4,a=P.d[k+3];if(!a)continue;const j=(y*this.w+x)*3;for(let c=0;c<3;c++)this.d[j+c]=this.d[j+c]*(1-a)+P.d[k+c]*a}return this}
 save(f){const o=new Uint8Array(this.w*this.h*3);for(let i=0;i<o.length;i++)o[i]=cl(this.d[i],0,255);fs.writeFileSync(f,encode(this.w,this.h,o))}}
class Low{constructor(w=480,h=270){this.w=w;this.h=h;this.d=new Float32Array(w*h*4)}
 px(x,y,c,a=1){x|=0;y|=0;if(x<0||y<0||x>=this.w||y>=this.h||a<=0)return;const k=(y*this.w+x)*4,A=this.d[k+3],o=a+A*(1-a);for(let i=0;i<3;i++)this.d[k+i]=(c[i]*a+this.d[k+i]*A*(1-a))/o;this.d[k+3]=o}
 rect(x,y,w,h,c,a=1){for(let j=0;j<h;j++)for(let i=0;i<w;i++)this.px(x+i,y+j,c,a)}
 mtext(s,x,y,c=[255,255,255],o={}){for(const ch of s){const n=ch.charCodeAt(0);if(ch==' '){x+=4;continue}const cx=n%16*8,cy=(n>>4)*8;let w=0;for(let j=0;j<8;j++)for(let i=0;i<8;i++)if(MF.d[((cy+j)*MF.w+cx+i)*4+3]>100)w=Math.max(w,i+1);if(!o.dry)for(let j=0;j<8;j++)for(let i=0;i<8;i++)if(MF.d[((cy+j)*MF.w+cx+i)*4+3]>100){this.px(x+i+1,y+j+1,c.map(v=>v/4),o.a??1)}if(!o.dry)for(let j=0;j<8;j++)for(let i=0;i<8;i++)if(MF.d[((cy+j)*MF.w+cx+i)*4+3]>100)this.px(x+i,y+j,c,o.a??1);x+=w+1}return x}
 // the mod's font
 ttext(s,x,y,top=[255,250,255],bot=[196,170,232],o={}){const R=["ABCDEFGHIJKLMNOP","QRSTUVWXYZ'-.:!?","0123456789ÉÈÊÀÇÔ"];const put=[];for(const ch of s.toUpperCase()){if(ch==' '){x+=4;continue}let r=R.findIndex(q=>q.includes(ch));if(r<0)continue;const cx=R[r].indexOf(ch)*8,cy=r*12;let w=0;for(let j=0;j<12;j++)for(let i=0;i<8;i++)if(TF.d[((cy+j)*128+cx+i)*4+3]>100){w=Math.max(w,i+1);put.push([x+i,y+j,j])}x+=w+1}if(o.dry)return x-1;for(const[a,b]of put)for(const[i,j]of[[1,0],[-1,0],[0,1],[0,-1],[1,1]])this.px(a+i,b+j,o.dark||[24,10,44],1);for(const[a,b,j]of put)this.px(a,b,mix(top,bot,cl((j-2)/9)));return x-1}
 tw(s){return this.ttext(s,0,0,0,0,{dry:1})}mw(s){return this.mtext(s,0,0,[0,0,0],{dry:1})}}
// ---------- the rift (profile and mask of RiftShape) ----------
const prof=v=>Math.max(0,Math.sin(Math.PI*Math.pow(cl((v+1)/2),.85)))**1.3;
function rift(P,cx,cy,W,H,seed=3,o={}){const m=[];let dr=0;for(let y=0;y<H;y++){const v=(y+.5)/H*2-1,n=h2(y,seed)-.5;dr=dr*.8+n*.09;const half=prof(-v)*(1+dr+n*.03)*W/2,c=Math.sin(v*2.1+seed)*W*.05;m.push([c-half,c+half])}
 const inn=(x,y)=>y>=0&&y<H&&x>=m[y][0]&&x<=m[y][1];const A=o.pal||[[34,8,66],[118,44,196],[226,120,255],[255,240,255]];
 for(let y=0;y<H;y++)for(let x=-W;x<=W;x++){if(!inn(x,y))continue;const e=!inn(x-1,y)||!inn(x+1,y)||!inn(x,y-1)||!inn(x,y+1),e2=!inn(x-3,y)||!inn(x+3,y)||!inn(x,y-3)||!inn(x,y+3);
  const u=x/(W/2),v=(y-H/2)/(H/2),r=Math.hypot(u*1.15,v),a=Math.atan2(v,u);const sp=Math.sin(a*2+Math.log(r+.05)*6.5+vn(x/9,y/9)*2.4)*.5+.5,ring=fbm(a*1.9+r*4+20,r*7);let t=cl(.12+sp*.42+ring*.42-.1+Math.pow(1-r,4)*1.5);t=Math.round(t*7)/7;let c=t<.33?mix(A[0],A[1],t/.33):t<.72?mix(A[1],A[2],(t-.33)/.39):mix(A[2],A[3],(t-.72)/.28);if(e)c=[255,236,255];else if(e2)c=mix(c,[255,170,255],.55);P.px(cx+x,cy-H/2+y,c)}
 // shards
 for(let i=0;i<(o.sp??90);i++){const y=h2(i,seed+50)*H|0,s=h2(i,seed+51)<.5?0:1,dd=h2(i,seed+52)**2*34+2,x=m[y][s]+(s?dd:-dd);const z=h2(i,seed+53)<.25?2:1;P.rect(cx+x,cy-H/2+y+(h2(i,seed+54)-.5)*20,z,z,h2(i,9)<.4?[255,240,255]:[222,130,255],.9-dd/50)}}
// ---------- logo: the I is the rift ----------
const LET={R:[33,[[0,0],[25,0],[32,7],[32,19],[26,26],[34,44],[23,44],[16,28],[10,28],[10,40],[5,44],[0,40]],[[10,9],[19,9],[22,12],[22,17],[19,20],[10,20]]],F:[29,[[0,0],[30,0],[25,9],[10,9],[10,18],[23,18],[19,27],[10,27],[10,40],[5,44],[0,40]]],T:[35,[[-1,0],[36,0],[32,9],[22,9],[22,40],[17,44],[12,40],[12,9],[4,9]]],H:[0]};
const inP=(p,x,y)=>{let c=false;for(let i=0,j=p.length-1;i<p.length;j=i++){const[a,b]=p[i],[d,e]=p[j];if((b>y)!=(e>y)&&x<(d-a)*(y-b)/(e-b)+a)c=!c}return c};
function logo(P,x,y,k=1,o={}){const G=5*k,m=new Map(),K=(a,b)=>a*2000+b;let cx=x;const pal=o.pal||[[255,248,255],[205,168,250],[122,72,196],[62,28,118]];const I=[];
 const sub=o.the!==false;const ty=y;if(sub)y+=17;
 for(const L of['R','I','F','T']){if(L=='I'){I.push(cx+8*k);cx+=16*k+G;continue}const[w,out,hole]=LET[L];for(let j=0;j<44*k;j++)for(let i=-2*k;i<38*k;i++){const a=(i+.5)/k,b=(j+.5)/k;if(inP(out,a,b)&&!(hole&&inP(hole,a,b)))m.set(K(Math.round(cx+i),Math.round(y+j)),[a,b,L])}cx+=w*k+G}
 const has=(a,b)=>m.has(K(a,b)),W=cx-G-x;const cells=[...m.keys()].map(q=>[Math.floor(q/2000),q%2000,m.get(q)]);
 for(const[a,b]of cells)for(let i=-2;i<=2;i++)for(let j=-2;j<=3;j++)if(Math.abs(i)+Math.abs(j)<4)P.px(a+i,b+j,[20,7,40]);
 for(const[a,b,q]of cells){let t=q[1]/44;let c=t<.45?mix(pal[0],pal[1],t/.45):mix(pal[1],pal[2],(t-.45)/.55);
  // crystal facets
  const f=Math.sin((q[0]*.9+q[1]*.55+(q[2]=='F'?9:q[2]=='T'?17:0))*.23)>.25;if(f)c=mix(c,pal[0],.28);if(h2(a*7+b*31,b*13+a*5)<.03)c=mix(c,[255,255,255],.4);
  if(!has(a,b-1)||!has(a-1,b))c=mix(c,[255,255,255],.75);else if(!has(a,b-2)||!has(a-2,b))c=mix(c,[255,255,255],.3);if(!has(a,b+1)||!has(a+1,b))c=mix(pal[3],c,.15);else if(!has(a,b+2)||!has(a+2,b))c=mix(c,pal[3],.4);P.px(a,b,c)}
 // the rift
 const ix=Math.round(I[0]),HH=Math.round(66*k),iy=Math.round(y+22*k);const T=new Low(P.w,P.h);rift(T,ix,iy,Math.round(17*k),HH,3,{sp:26,pal:[[96,24,160],[190,80,245],[250,176,255],[255,250,255]]});for(let j=0;j<P.h;j++)for(let i=ix-12*k|0;i<ix+12*k;i++){const q=(j*P.w+i)*4;if(T.d[q+3]>.95&&Math.abs(j-iy)<=HH/2)for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1],[2,0],[-2,0]])P.px(i+a,j+b,[20,7,40])}for(let i=0;i<P.w*P.h;i++)if(T.d[i*4+3])P.px(i%P.w,i/P.w|0,T.d.slice(i*4,i*4+3),T.d[i*4+3]);
 if(sub){const w=P.tw('THE');const tx=x+1;P.ttext('T H E',tx,ty+1,[255,232,190],[228,183,99],{dark:[40,16,30]});const s=tx+P.tw('T H E')+5,e=ix-9*k;for(let i=s;i<e;i++){P.px(i,ty+8,[20,7,40]);P.px(i,ty+7,[228,183,99]);P.px(i,ty+6,[20,7,40])}for(let i=ix+9*k;i<x+W;i++){P.px(i,ty+8,[20,7,40]);P.px(i,ty+7,[228,183,99]);P.px(i,ty+6,[20,7,40])}}
 return{w:W,h:44*k+17,ix,iy}}
// ---------- buttons ----------
function button(P,x,y,w,h,txt,o={}){const on=o.on,st=o.style||'glass';const lai=[228,183,99],lh=[255,235,140],ld=[112,66,36];
 if(st=='glass'){P.rect(x,y,w,h,[14,5,28],.92);for(let j=1;j<h-1;j++)for(let i=1;i<w-1;i++){const t=j/h;let c=on?mix([128,66,196],[66,28,122],t):mix([66,40,104],[36,20,64],t);if(h2(x+i>>1,y+j>>1)<.12)c=mix(c,[255,255,255],.05);P.px(x+i,y+j,c,on?.95:.84)}for(let i=1;i<w-1;i++){P.px(x+i,y+1,on?[236,190,255]:[118,86,164]);P.px(x+i,y+h-2,on?[70,24,128]:[26,12,48])}
  for(const[a,b,s,t]of[[0,0,1,1],[w-1,0,-1,1],[0,h-1,1,-1],[w-1,h-1,-1,-1]])for(let q=0;q<5;q++){P.px(x+a+s*q,y+b,q?lai:lh);P.px(x+a,y+b+t*q,q?lai:lh);if(q<3){P.px(x+a+s*(q+1),y+b+t,ld)}}
  }else{P.rect(x,y,w,h,[10,6,16]);for(let j=1;j<h-1;j++)for(let i=1;i<w-1;i++){let c=mix([84,74,108],[58,50,80],j/h);const bx=(i+(((j/6|0)%2)*8))%16==0||j%6==0;if(bx)c=mix(c,[30,24,46],.55);if(h2(x+i,y+j)<.2)c=mix(c,[120,108,150],.25);if(on)c=mix(c,[170,96,240],.42);P.px(x+i,y+j,c)}for(let i=1;i<w-1;i++){P.px(x+i,y+1,on?[240,200,255]:[140,128,170]);P.px(x+i,y+h-2,[36,28,54])}for(let j=1;j<h-1;j++){P.px(x+1,y+j,on?[240,200,255]:[128,116,158]);P.px(x+w-2,y+j,[40,32,60])}}
 if(o.icon){for(let j=-4;j<=4;j++)for(let i=-2;i<=2;i++)if(Math.abs(i)*2+Math.abs(j)<=4)P.px(x+o.icon+i,y+h/2+j-.5,i<0?[255,235,255]:[226,130,255])}
 const tw=P.tw(txt),tx=o.left!==undefined?x+o.left:x+(w-tw)/2|0;P.ttext(txt,tx,y+(h-12)/2|0,on?[255,255,255]:[240,228,250],on?[255,206,255]:[184,160,216])}
function sq(P,x,y,g,o={}){button(P,x,y,18,18,'',o);const G={globe:['..###..','.#.#.#.','#######','#..#..#','#######','.#.#.#.','..###..'],acc:['...#...','.#####.','...#...','..###..','..#.#..','.#...#.','.#...#.'],cube:['...#...','.##.##.','#.....#','##...##','#.###.#','##.#.##','..###..'],rift:['...#...','...#...','..###..','..###..','..###..','...#...','...#...'],note:['..#####','..#...#','..#...#','..#...#','.##..##','###.###','.#...#.']}[g];G.forEach((r,j)=>[...r].forEach((c,i)=>{if(c=='#'){P.px(x+6+i,y+6+j,[20,8,36]);P.px(x+5+i,y+5+j,[244,226,255])}}))}
// eye: drawing of GazeClient.pixel, open
function eye(P,cx,cy,k,gx=0,gy=-2,open=1){const C=.8*0+1.24;for(let j=-30*k;j<26*k;j++)for(let i=-52*k;i<=52*k;i++){const q=Math.max(1,Math.round(k));const x=(Math.floor(i/q)+.5)*q/k,y=-(Math.floor(j/q)+.5)*q/k;const e=Math.sqrt(Math.max(0,1-x*x/2116)),p=e**1.3,hi=19*p,lo=-14*p,se=-6*p,top=se+(hi-se)*open,bo=se+(lo-se)*open;let c=null;
  if(Math.abs(x)<46&&y<top&&y>bo){if(y>top-2.6||y<bo+2)c=[156,90,140];else{const ix=x-gx,iy=y-gy,d=Math.hypot(ix,iy);if(Math.abs(ix)<2.6*Math.sqrt(Math.max(0,1-iy*iy/169)))c=[11,6,18];else if(d<14)c=d>11.5?[122,63,208]:((Math.floor(Math.atan2(iy,ix)*9)%3)+3)%3?[176,108,255]:[240,102,240];else c=[210,205,216].map(v=>v*.8*cl(1-Math.abs(x)/60,.3,1))}}
  else if(Math.abs(x)<50){const lt=hi+4,lb=lo-3;if(y<lt&&y>lb){const up=y>se;const n=h2(x*3|0,(y*3|0)+900);c=up?mix([150,72,176],[110,50,138],n):mix([86,38,112],[64,28,92],n);c=c.map(v=>v*(.75+.25*(1-Math.abs(x)/50)))}}
  if(c)P.px(cx+i,cy+j,c)}}
module.exports={Full,Low,rift,logo,button,sq,eye,fbm,vn,h2,mix,cl,prof};
