// Maquette n°2 : temple dans la montagne du nord-ouest, gorge depuis la plaine du crash. Coordonnees locales de l'ile.
// node temple2.js <vue>...   vues : facade gorge entree coupe nef sommet voie
const fs=require('fs');const{Grid,build,shoot,decode,encode}=require('../rift-village/rendu.js');
const V=process.argv[2]||'facade';
const BOX={facade:[126,268,60,212,104,300],cote:[126,268,60,212,104,300],haut:[126,268,60,212,104,300],virage:[126,268,60,212,104,300],gorge:[180,300,70,160,196,350],entree:[225,420,70,160,250,440],coupe:[196,262,0,212,92,282],nef:[150,242,80,150,112,200],coeur:[160,232,0,75,116,196],sommet:[120,832,60,170,96,470],voie:[300,420,80,150,300,420]}[V];
const[X0,X1,Y0,Y1,Z0,Z1]=BOX,W=X1-X0,H=Y1-Y0,D=Z1-Z0;
const b=fs.readFileSync('ile.bin'),a=new Uint16Array(b.buffer,b.byteOffset,b.length/2),pal=JSON.parse(fs.readFileSync('ile.pal.json')).map(p=>p=='air'?null:JSON.parse(p));
const i16=f=>{const b=fs.readFileSync(f);return new Int16Array(b.buffer,b.byteOffset,b.length/2)},TOP=i16('top.bin'),LOW=i16('lo.bin');
const g=new Grid(W,H,D);for(let y=Y0;y<Y1;y++)for(let z=Z0;z<Z1;z++)for(let x=X0;x<X1;x++){if(y>175)continue;const s=pal[a[(y*768+z)*832+x]];if(s&&!/structure_block/.test(s[0]))g.set(x-X0,y-Y0,z-Z0,s[0],s[1])}
let sd=23;const r=()=>(sd=(sd*1664525+1013904223)>>>0)/4294967296,pick=q=>q[(r()*q.length)|0],n=q=>q&&(q.includes(':')?q:'therift:'+q);
const put=(x,y,z,q,p)=>g.set(x-X0,y-Y0,z-Z0,n(Array.isArray(q)?pick(q):q),p),at=(x,y,z)=>g.name(x-X0,y-Y0,z-Z0),air=(x,y,z)=>put(x,y,z,null);
const box=(x0,x1,y0,y1,z0,z1,q,p)=>{for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++)for(let x=x0;x<=x1;x++)put(x,y,z,q,p)};
const h3=(x,z,s)=>{let h=(x*374761393+z*668265263+s*2147483647)|0;h=Math.imul(h^(h>>>13),1274126177);return((h^(h>>>16))>>>0)/4294967296};
const vn=(x,z,s)=>{const a=Math.floor(x),b=Math.floor(z),u=x-a,v=z-b,f=t=>t*t*(3-2*t);return(h3(a,b,s)*(1-f(u))+h3(a+1,b,s)*f(u))*(1-f(v))+(h3(a,b+1,s)*(1-f(u))+h3(a+1,b+1,s)*f(u))*f(v)};
const ROC=['riftstone','riftstone','riftstone','riftstone','cobbled_riftstone','mossy_riftstone'],SA='crystal_sandstone',AR=['rift_slate_bricks','rift_slate_bricks','rift_slate_bricks','cobbled_rift_slate','polished_rift_slate'],DAL=['polished_rift_slate','polished_rift_slate','rift_slate_bricks','cobbled_rift_slate'],LA='brass_hull_plating',GR='engraved_brass',EMB='minecraft:shroomlight',CH='minecraft:coal_block',FB=process.env.FEU?EMB:CH;
const CX=196,FZ=200,GY=96;
// ---- la montagne : plus haute au-dessus du temple, plus profonde dessous
for(let z=Z0;z<Z1;z++)for(let x=X0;x<X1;x++){const d=Math.hypot((x-CX)/58,(z-148)/66);const bras=Math.max(0,1-Math.abs(Math.abs(x-CX)-46)/26)*Math.max(0,1-Math.max(0,z-FZ)/42);if(d<1.15&&z<=FZ-1||bras>.02&&z>FZ-20){const e=vn(x/9,z/9,3)*9+vn(x/4,z/4,4)*3,t=TOP[z*832+x],hh=Math.min(172,Math.round(Math.max(z>FZ+2?0:Math.abs(x-CX)<36&&z>FZ-34?Math.max(158-Math.abs(x-CX)*.12+e*.8,150):162-d*d*56+e,bras>.02?t+(152-t)*Math.min(1,bras*1.35)+e*.7-4:0)));
 if(hh>t+1)for(let y=Math.max(t,Y0);y<Y1;y++)if(/log|leaves|wood/.test(at(x,y,z)||''))air(x,y,z);if(hh>t||t<0)for(let y=Math.max(t,86);y<=hh;y++)if(!/log|leaves/.test(at(x,y,z)||''))put(x,y,z,y==hh?'rift_grass_block':y>hh-3?'rift_dirt':ROC);
 if(d>=1.15)continue;const lo=t<0?88:LOW[z*832+x],bb=Math.round(20+d**4*75+vn(x/7,z/7,8)*16);for(let y=bb;y<=Math.max(lo,t<0?90:lo);y++)if(!at(x,y,z))put(x,y,z,ROC)}}
// ---- la gorge
const P=[[196,250],[201,270],[222,282],[236,304],[262,312],[284,330],[312,338],[340,346]];const pts=[];for(let i=0;i<P.length-1;i++)for(let k=0;k<24;k++){const t=k/24,p=[P[i-1]||P[i],P[i],P[i+1],P[i+2]||P[i+1]];pts.push([0,1].map(c=>.5*(2*p[1][c]+(p[2][c]-p[0][c])*t+(2*p[0][c]-5*p[1][c]+4*p[2][c]-p[3][c])*t*t+(3*p[1][c]-p[0][c]-3*p[2][c]+p[3][c])*t*t*t)))}
const gd=(x,z)=>{let m=99,i=0;for(let k=0;k<pts.length;k++){const d=Math.hypot(x-pts[k][0],z-pts[k][1]);if(d<m){m=d;i=k}}return[m,i]};
const cir=(x,z)=>Math.hypot((x-CX)/36,(z-226)/29)+(vn(x/7,z/7,5)-.5)*.16;
const wet=(x,z)=>Math.abs(x-CX)>6&&cir(x,z)<.86&&z>214;
for(let z=Z0;z<Z1;z++)for(let x=X0;x<X1;x++){const t=TOP[z*832+x],c=cir(x,z);let[m,i]=gd(x,z);const w=4.2+vn(x/6,z/6,9)*2.6+(i>150?1.5:0)+(i<26?(26-i)*.28:0);const top=Math.max(t,GY)+26;const inC=c<1&&z>FZ;if(!inC&&m>w+4)continue;
 for(let y=GY+1;y<=Math.min(top,Y1-1);y++){const lean=(y-GY)*(inC?.006:.05)*(1+vn(x/5,y/4,6)),ed=(vn(x/5+z/5,y/3.2,12)-.5)*.17+(vn(x/3-z/4,y/6,13)-.5)*.1;if(inC?c+ed<.97||z<FZ+9&&Math.abs(x-CX)<30:(m<w+lean-(y>GY+9&&y<GY+15?1.2:0)))air(x,y,z)}
 if(inC||m<w){for(let y=GY-6;y<GY;y++)put(x,y,z,ROC);const q=inC?Math.abs(x-CX):m;if(inC&&wet(x,z)){put(x,GY,z,'rift_water',{level:0});put(x,GY-1,z,'rift_water',{level:0})}else put(x,GY,z,q<3.4&&r()<.9?DAL:r()<.4?'cobbled_riftstone':'rift_grass_block');
  if(!inC&&q>=3.4&&r()<.3)put(x,GY+1,z,pick(['tall_none','rift_short_grass','rift_short_grass']).replace('tall_none','rift_short_grass'))}}
// parois : lierre
for(let k=0;k<2600;k++){const x=X0+1+(r()*(W-2)|0),z=Z0+1+(r()*(D-2)|0),y=GY+4+(r()*30|0);if(z<FZ+3&&Math.abs(x-CX)<29)continue;if(gd(x,z)[0]>10&&cir(x,z)>1.1)continue;if(at(x,y,z))continue;for(const[f,i,j]of[['north',0,-1],['south',0,1],['west',-1,0],['east',1,0]])if(/stone|dirt|grass_block/.test(at(x+i,y,z+j)||'')){for(let q=0;q<2+r()*6;q++)if(!at(x,y-q,z)&&/stone|dirt/.test(at(x+i,y-q,z+j)||''))put(x,y-q,z,'rift_ivy',{[f]:true});break}}
// rigole de feu eteinte et braseros le long de la gorge
const bras=(x,y,z,lit)=>{box(x-1,x+1,y,y,z-1,z+1,'polished_rift_slate');put(x,y+1,z,'riftstone_pillar',{axis:'y'});put(x,y+2,z,'riftstone_pillar',{axis:'y'});box(x-1,x+1,y+3,y+3,z-1,z+1,LA);put(x,y+4,z,lit?EMB:CH)};
pts.forEach(([x,z],i)=>{if(i%2)return;const q=pts[Math.min(i+1,pts.length-1)],p=pts[Math.max(i-1,0)],dx=q[0]-p[0],dz=q[1]-p[1],l=Math.hypot(dx,dz)||1;const nx=-dz/l,nz=dx/l;for(const e of[0,.5,1])put(Math.round(x+nx*2.6+dx*e*.5),GY,Math.round(z+nz*2.6+dz*e*.5),FB);if(i%2==0){const a=Math.round(x+nx*2.6),c=Math.round(z+nz*2.6);put(a+1,GY,c,FB);put(a,GY,c+1,FB)}});
for(const i of[14,60,108,146]){const[x,z]=pts[i],q=pts[i+1],dx=q[0]-x,dz=q[1]-z,l=Math.hypot(dx,dz);const nx=-dz/l,nz=dx/l;bras(Math.round(x-nx*3.6),GY+1,Math.round(z-nz*3.6),!!process.env.FEU)}
// ---- colosse : gardien de pierre debout, epee plantee, socle en y
function colosse(cx,y,z,s=1){const B='polished_rift_slate',S='rift_slate_bricks';box(cx-5,cx+5,y,y+2,z-4,z+4,S);box(cx-4,cx+4,y+3,y+3,z-3,z+3,SA);y+=4;
 for(const e of[-1,1]){box(cx+e*2-1,cx+e*2+1,y,y+8,z-1,z+1,B);box(cx+e*2-1,cx+e*2+1,y,y+1,z-1,z+2,LA);box(cx+e*2-1,cx+e*2+1,y+5,y+5,z+2,z+2,LA)}
 box(cx-3,cx+3,y+9,y+11,z-2,z+2,S);box(cx-3,cx+3,y+9,y+9,z-2,z+2,LA);box(cx-4,cx+4,y+12,y+17,z-2,z+2,B);box(cx-3,cx+3,y+13,y+16,z+3,z+3,S);box(cx-1,cx+1,y+13,y+15,z+3,z+3,GR);put(cx,y+14,z+4,process.env.FEU?EMB:CH);
 for(const e of[-1,1]){box(cx+e*6-1,cx+e*6+1,y+15,y+18,z-2,z+2,LA);box(cx+e*6-1,cx+e*6+1,y+10,y+14,z-1,z+1,B);box(cx+e*5-1,cx+e*5+1,y+8,y+10,z+1,z+3,B);box(cx+Math.min(e*4,e*2),cx+Math.max(e*4,e*2),y+8,y+9,z+3,z+4,S)}
 box(cx-2,cx+2,y+18,y+18,z-1,z+1,S);box(cx-2,cx+2,y+19,y+23,z-2,z+2,B);box(cx-2,cx+2,y+23,y+24,z-2,z+2,LA);for(const e of[-1,1])put(cx+e,y+21,z+2,CH);put(cx,y+20,z+3,LA);put(cx,y+21,z+3,LA);put(cx,y+22,z+3,LA);put(cx,y+25,z,LA);put(cx,y+26,z,LA);put(cx,y+25,z+1,LA);
 box(cx,cx,y-1,y+7,z+4,z+4,'brass_grate');box(cx-2,cx+2,y+8,y+8,z+5,z+5,LA);box(cx,cx,y+9,y+10,z+4,z+4,GR)}
// ---- la bouche de la gorge : deux colosses, dont un brise ; voie pavee vers la plaine
const sol=(x,z)=>{let y=125;while(y>80&&!/stone|dirt|grass_block|slate/.test(at(x,y,z)||''))y--;return y};
if(X1>330){for(let k=0;k<=90;k++){const x=338+k,z=345+k*.42;for(let q=-3;q<=3;q++){const X=Math.round(x),Z=Math.round(z)+q;const y=sol(X,Z);if(r()<.86-k*.004){put(X,y,Z,DAL);if(/grass|fern/.test(at(X,y+1,Z)||''))air(X,y+1,Z)}}}
 const fc=(cx,cz,cut)=>{for(let x=cx-9;x<=cx+9;x++)for(let z=cz-6;z<=cz+7;z++)for(let y=97;y<130;y++)air(x,y,z);colosse(cx,GY-1,cz);const T=[];for(let y=GY-2;y<GY+32;y++)for(let i=-9;i<=9;i++)for(let j=-6;j<=8;j++){const m=at(cx+i,y,cz+j),p=g.props(cx+i-X0,y-Y0,cz+j-Z0);if(m&&!/dirt|grass|riftstone$|abyss/.test(m))T.push([i,y,j,m]);if(m&&y>GY)air(cx+i,y,cz+j)}for(const[i,y,j,m]of T)if(!(cut&&y>GY+16+((i*7+j*3)%4)))put(cx+j,y,cz-i,m)};
 fc(334,330,0);fc(326,356,1);for(let k=0;k<26;k++)put(334+(r()*14|0),0,0,null);
 const hx=341,hz=361,hy=sol(hx,hz);box(hx-2,hx+2,hy,hy+4,hz-2,hz+2,'polished_rift_slate');box(hx-2,hx+2,hy+4,hy+4,hz-2,hz+2,LA);for(const e of[-1,1])put(hx+2,hy+2,hz+e,CH);box(hx+3,hx+3,hy+1,hy+3,hz,hz,LA);
 for(const[k,e]of[[14,-6],[14,6],[40,-6],[40,6]]){const x=338+k,z=Math.round(345+k*.42+e);bras(x,sol(x,z)+1,z,!!process.env.FEU)}}
// ---- facade
const ST=process.env.STYLE||'A',PY=GY+9,FEU=!!process.env.FEU;
const JO=process.env.JOIN||'1';const st=(x,y,z,f,q='polished_rift_slate_stairs',half='bottom')=>put(x,y,z,q,{facing:f,half,shape:'straight',waterlogged:false});
const nz=(x,y,z,k,s)=>vn(x/k+z*.37,y/k-z*.21,s);
box(CX-29,CX+29,GY+1,Y1-1,FZ,FZ+26,null);
if(ST=='A'){ // visage taille dans la falaise, la bouche est la porte
 const PEAU=(x,y,z)=>{const a=nz(x,y,z,5,31),b=nz(x,y,z,3,32);return a>.7?'mossy_riftstone':b>.72?'cobbled_rift_slate':r()<.1?'cobbled_rift_slate':'rift_slate'};
 const el=(x,y,cx,cy,rx,ry)=>1-((x-cx)/rx)**2-((y-cy)/ry)**2,pos=v=>v>0?v:0;
 const EY=133;
 const F=(x,y)=>{const X=Math.abs(x);let q=el(X,y,0,124,24,36);if(q<=0)return -9;let d=13*Math.sqrt(q);
  d+=3.6*Math.exp(-(((y-(EY+5.5+X*.12))/2.1)**2))*(X<17?1:0);              // arcade
  d-=6*Math.sqrt(pos(el(X,y,9.2,EY,6.4,3.9)));                            // orbites
  d+=3.4*Math.sqrt(pos(el(X,y,9.2,EY-.6,4.6,2.7)));                       // paupieres
  if(y>116&&y<EY+5){const w=1.6+(EY+5-y)*.17;if(X<w+1.6)d+=(2+(EY+5-y)*.32)*Math.min(1,(w+1.6-X)/1.7)}  // nez
  if(y<=118&&y>114)d+=2.6*Math.sqrt(pos(el(X,y,4.2,116.6,2.6,2.4)));      // narines
  d+=2.6*Math.sqrt(pos(el(X,y,15,120,7,8)));                              // pommettes
  const lev=Math.abs(Math.hypot(X/8.6,(y-103.5)/8.2)-1);if(y>98)d+=2.8*Math.exp(-((lev/.17)**2)); // levres
  d-=1.6*Math.exp(-(((X-(14+(118-y)*.1))/1.1)**2))*(y<119&&y>102?1:0);       // rides
  return d};
 for(let x=-29;x<=29;x++)for(let y=GY-2;y<=162;y++){const d=F(x,y);if(d<-3)continue;const m=Math.round(d);for(let z=-7;z<=m;z++)put(CX+x,y,FZ+z,PEAU(x,y,z))}
 // coiffe : bandes de laiton et de grès, retombees de chaque cote
 for(let x=-29;x<=29;x++)for(let y=GY;y<=166;y++){const X=Math.abs(x),h=el(X,y,0,126,28.5,41);if(h<=0)continue;const front=y>145+X*X*.012,cote=X>21.5-(y<120?(120-y)*.05:0);if(!front&&!cote)continue;const d=Math.round(front?13.5*Math.sqrt(h)+3:9*Math.sqrt(h)+4),bd=front?(y-Math.round(X*X*.012)-146):y+((X/3)|0);for(let z=-7;z<=d;z++)put(CX+x,y,FZ+z,front&&bd<3?(bd==1?GR:LA):bd%4==0?LA:nz(x,y,z,4,40)>.66?'mossy_riftstone':'riftstone_bricks')}
 // diademe
 for(let k=-2;k<=2;k++)for(let w=0;w<9-Math.abs(k)*2.4;w++){const y=149+w,z=Math.round(F(k*5,146)>0?19-w*.5-Math.abs(k)*1.6:12);for(let q=-4;q<=0;q++)for(let e=-1;e<=1;e++)if(Math.abs(e)<1||w<7-Math.abs(k)*2.4)put(CX+k*5+e,y,FZ+z+q,e==0&&w<6&&k==0?(FEU?EMB:'magenta_crystal_block'):LA)}
 // yeux : braise morte
 for(const e of[-1,1])for(let x=-3;x<=3;x++)for(let y=-1;y<=1;y++)if(Math.abs(x)+Math.abs(y)*1.5<4){const X=e*9+x,d=Math.round(F(X,EY+y));for(let z=d;z<=d+3;z++)air(CX+X,EY+y,FZ+z);put(CX+X,EY+y,FZ+d,FEU?EMB:CH)}
 // bouche
 for(let x=-9;x<=9;x++)for(let y=GY+1;y<=113;y++){if(Math.hypot(x/7.4,(y-103.5)/8)<1||(y<103.5&&Math.abs(x)<7.4))for(let z=-7;z<=26;z++)air(CX+x,y,FZ+z)}
 for(let x=-6;x<=6;x+=2){const y=Math.round(103.5+8*Math.sqrt(1-(x/7.6)**2));for(let k=0;k<(Math.abs(x)==4?4:2);k++)for(const z of[8,9])put(CX+x,y-k,FZ+z,SA)}
 for(let i=0;i<8;i++)for(let x=-7;x<=7;x++){box(CX+x,CX+x,GY-2,GY+7-i,FZ+8+i,FZ+8+i,AR);st(CX+x,GY+8-i,FZ+8+i,'north');if(Math.abs(x)==7){put(CX+x,GY+9-i,FZ+8+i,'polished_rift_slate')}}box(CX-7,CX+7,GY-2,GY+8,FZ-6,FZ+7,DAL);
 // mains posees dans le bassin
 for(const e of[-1,1])for(let f=0;f<5;f++){const x=CX+e*(14+f*3.2),L=f==0?6:[0,9,10,9,7][f];for(let k=0;k<L;k++)for(let w=0;w<2;w++)for(let y=GY-1;y<=GY+3-(k>L-3?1:0)-(k>L-2?1:0);y++)put(Math.round(x)+w,y,FZ+16+k,PEAU(x,y,k));put(Math.round(x),GY+3,FZ+18,LA);put(Math.round(x)+1,GY+3,FZ+18,LA)}
 for(const e of[-1,1])for(let x=13;x<=29;x++)for(let z=10;z<=17;z++)for(let y=GY-2;y<=GY+5-Math.round((z-10)*.2);y++)put(CX+e*x,y,FZ+z,PEAU(x,y,z));
}
if(ST=='B'){ // cathedrale-forge, haute et sombre
 const M=['riftstone_bricks','riftstone_bricks','riftstone_bricks','small_riftstone_bricks','polished_riftstone'],T='polished_rift_slate',VI='rift_glass',LU=FEU?EMB:'magenta_crystal_block';
 box(CX-29,CX+29,GY-2,GY+8,FZ-3,FZ+9,AR);box(CX-29,CX+29,GY+8,GY+8,FZ,FZ+9,DAL);
 for(let i=0;i<8;i++)for(let x=-8;x<=8;x++){box(CX+x,CX+x,GY-2,GY+7-i,FZ+10+i,FZ+10+i,AR);st(CX+x,GY+8-i,FZ+10+i,'north')}
 const ogive=(X,y,w,h)=>{ // vrai si dans l'arc brise de demi-largeur w, naissance h
  if(y<h)return X<=w;return Math.hypot(X+w*.75,y-h)<=w*1.75};
 box(CX-29,CX+29,PY,PY+34,FZ-4,FZ,M);
 // corps central a pignon
 for(let x=-12;x<=12;x++)for(let y=PY;y<=PY+58;y++){const X=Math.abs(x);if(y>PY+32&&X>12-(y-PY-32)*.48)continue;for(let z=-4;z<=3;z++)put(CX+x,y,FZ+z,M);if(y>PY+31&&X>10.6-(y-PY-32)*.48){put(CX+x,y,FZ+4,LA);put(CX+x,y,FZ+3,T)}}
 // portail : cinq voussures
 for(let k=0;k<5;k++){const w=8.6-k,h=PY+11-k*.4,z=FZ+5-k*2;for(let x=-10;x<=10;x++)for(let y=PY;y<=PY+27;y++){const X=Math.abs(x),inn=ogive(X,y,w-1,h),out=ogive(X,y,w,h);if(inn)for(let q=0;q<2;q++)air(CX+x,y,z-q);else if(out)for(let q=0;q<2;q++)put(CX+x,y,z-q,[T,LA,T,SA,LA][k]);else if(k==0&&ogive(X,y,w+1.4,h))for(let q=0;q<2;q++)put(CX+x,y,z-q,M)}}
 for(let x=-4;x<=4;x++)for(let y=PY;y<=PY+16;y++)if(ogive(Math.abs(x),y,4,PY+9))for(let z=-7;z<=5;z++)air(CX+x,y,FZ+z);else for(let z=-5;z<=-4;z++)put(CX+x,y,FZ+z,VI);
 // rosace
 const RY=PY+36;for(let x=-9;x<=9;x++)for(let y=-9;y<=9;y++){const q=Math.hypot(x,y),t=Math.atan2(y,x);if(q>8.4)continue;for(let z=1;z<=5;z++)air(CX+x,RY+y,FZ+z);const ray=Math.abs(Math.sin(t*4))<.9/Math.max(q,1);put(CX+x,RY+y,FZ+1,q>7.3?LA:q<1.7?(FEU?EMB:CH):Math.abs(q-4.4)<.5||ray?LA:q>4.4?LU:(FEU?'minecraft:orange_stained_glass':'rift_crystal_block'));if(q>7.3)for(let z=2;z<=4;z++)put(CX+x,RY+y,FZ+z,T)}
 // tours
 for(const e of[-1,1]){const c=CX+e*21;for(let y=PY;y<=PY+44;y++)for(let x=-5;x<=5;x++)for(let z=-3;z<=6;z++){const X=Math.abs(x),ang=X>=4&&(z>=5||z<-2);if(X==5&&z>-3&&z<5&&!ang)continue;if(z==6&&!ang)continue;put(c+x,y,FZ+z,ang?T:M)}
  for(const[y0,h,w]of[[PY+3,12,2],[PY+21,17,2.6]])for(let x=-3;x<=3;x++)for(let y=y0;y<=y0+h+6;y++){const X=Math.abs(x);if(ogive(X,y,w,y0+h-3)){for(let z=3;z<=5;z++)air(c+x,y,FZ+z);put(c+x,y,FZ+2,x==0||(y-y0)%6==5?LA:LU)}else if(ogive(X,y,w+1,y0+h-3))put(c+x,y,FZ+5,LA)}
  for(const y of[PY+18,PY+44])box(c-6,c+6,y,y,FZ-3,FZ+7,T);for(const y of[PY+19,PY+45])for(let x=-6;x<=6;x+=2)for(const z of[7])put(c+x,y,FZ+z,LA);
  for(let k=0;k<21;k++){const R=5-k*.25;for(let x=-5;x<=5;x++)for(let z=-5;z<=5;z++)if(Math.abs(x)+Math.abs(z)*.6<=R*1.25&&Math.max(Math.abs(x),Math.abs(z))<=R)put(c+x,PY+45+k,FZ+2+z,k%5==4?LA:'rift_slate_bricks')}box(c,c,PY+66,PY+68,FZ+2,FZ+2,LA);
  for(const i of[-5,5])for(const j of[-2,6]){for(let k=0;k<8;k++)put(c+i,PY+45+k,FZ+j,k<5?T:LA)}
  // baies hautes entre tour et corps
  const m=CX+e*14;for(let x=-1;x<=1;x++)for(let y=PY+5;y<=PY+27;y++)if(ogive(Math.abs(x),y,1.2,PY+24)){air(m+x,y,FZ);put(m+x,y,FZ-1,LU)}box(m-1,m+1,PY+31,PY+31,FZ,FZ+3,LA)}
 for(let k=0;k<6;k++)put(CX,PY+57+k,FZ,LA);
}
if(ST=='C'){ // temple a degres avale par un arbre geant
 const M=(x,y,z)=>{const a=nz(x,y,z,5,51);return a>.66?'mossy_riftstone':a<.26?'cobbled_riftstone':r()<.7?'riftstone_bricks':'small_riftstone_bricks'};
 const LV=[[29,20,PY-1],[26,14,PY+9],[21,9,PY+18],[16,5,PY+26],[11,2,PY+33]];
 let pv=GY-2;for(const[w,d,h]of LV){const er=x=>Math.max(0,Math.round((nz(x,h,0,6,61)-.68)*16));for(let x=-w;x<=w;x++)for(let z=-7;z<=d;z++)for(let y=pv;y<=h-er(x*(z>d-3?1:.5));y++)put(CX+x,y,FZ+z,M(x,y,z));
  for(let x=-w;x<=w;x++)for(let z=-7;z<=d;z++){if(at(CX+x,h,FZ+z)){if(z==d||Math.abs(x)==w)put(CX+x,h,FZ+z,'chiseled_riftstone');else if(r()<.62)put(CX+x,h,FZ+z,nz(x,z,0,4,62)>.45?'golden_moss_block':'rift_grass_block');if(z<d&&r()<.16)put(CX+x,h+1,FZ+z,pick(['golden_grass','rift_short_grass','golden_reef_flower','blue_reef_flower']))}}
  if(h>PY)for(let x=-w+3;x<=w-3;x+=5)if(Math.abs(x)>8){for(let y=pv+2;y<=h-2;y++)for(let q=0;q<2;q++)air(CX+x+q,y,FZ+d);put(CX+x,pv+2,FZ+d-1,FEU?EMB:'rift_crystal_block')}
  for(let x=-w;x<=w;x++)if(r()<.35&&Math.abs(x)>6)for(let q=0;q<2+r()*6;q++)if(!at(CX+x,h-1-q,FZ+d+1))put(CX+x,h-1-q,FZ+d+1,'rift_ivy',{north:true});pv=h+1}
 // escalier et porte
 for(let i=0;i<10;i++)for(let x=-7;x<=7;x++){box(CX+x,CX+x,GY-2,PY-2-i,FZ+20+i-9+8,FZ+20+i-9+8,AR);if(PY-1-i>GY)st(CX+x,PY-1-i,FZ+19+i,'north','cobbled_riftstone_stairs')}
 for(let x=-6;x<=6;x++)for(let y=PY;y<=PY+15;y++){const X=Math.abs(x),k=Math.max(0,y-PY-9)*.75;for(let z=-7;z<=20;z++)if(X<=5-k)air(CX+x,y,FZ+z);else if(X<=6.9-k){if(z<=15)put(CX+x,y,FZ+z,z==15?LA:'polished_riftstone')}}
 box(CX-7,CX+7,PY+16,PY+17,FZ+12,FZ+15,'chiseled_riftstone');box(CX-2,CX+2,PY+15,PY+18,FZ+15,FZ+16,LA);box(CX-1,CX+1,PY+16,PY+17,FZ+16,FZ+16,FEU?EMB:CH);
 // arbre : tronc, racines qui coulent sur les degres, couronne
 const TOPY=PY+34,lg='petrified_wood',bl=(x,y,z,R,q)=>{for(let i=-R;i<=R;i++)for(let j=-R;j<=R;j++)for(let k=-R;k<=R;k++)if(i*i+j*j+k*k<=R*R+.6)put(CX+Math.round(x)+i,Math.round(y)+j,FZ+Math.round(z)+k,q,{axis:'y'})};
 for(let k=0;k<26;k++)bl(Math.sin(k*.16)*2,TOPY+k-2,-3+Math.sin(k*.1)*1.5,k<5?4:k<14?3:2,lg);
 const solz=(x,y)=>{for(let z=22;z>-7;z--)if(at(CX+Math.round(x),Math.round(y),FZ+z)&&!/ivy|grass$|flower/.test(at(CX+Math.round(x),Math.round(y),FZ+z)))return z;return -7};
 for(const[x0,x1,w,ph]of[[-3,-10,2,0],[3,9,2,1],[-4,-19,1.4,2],[4,20,1.5,3],[-5,-26,1,4],[5,27,1,5],[-2,-14,1,1.4]])for(let k=0;k<=130;k++){const t=k/130,y=TOPY+1-(TOPY-GY+1)*t,x=x0+(x1-x0)*Math.pow(t,.62)+Math.sin(t*9+ph)*1.7,z=solz(x,y);bl(x,y,z+.6,w>1.7&&t<.8||w>1.2&&t<.4?1:0,lg);if(w<=1.5){put(CX+Math.round(x)+1,Math.round(y),FZ+Math.round(z)+1,lg,{axis:'y'})}}
 const BR=[[0,24,-2,8],[-11,19,1,7],[11,20,0,7],[-19,14,3,5],[19,15,2,5],[-6,26,3,6],[7,27,2,6],[0,20,7,6],[-14,24,-3,6],[14,25,-3,6]];
 for(const[x,y,z,R]of BR){for(let k=0;k<=20;k++)bl(x*k/20,TOPY+8+(y-8)*k/20,-2+(z+2)*k/20,1,lg);for(let i=-R-1;i<=R+1;i++)for(let j=-R;j<=R;j++)for(let k=-R-1;k<=R+1;k++){const q=Math.hypot(i/(R+1),j/(R*.62),k/(R+1));if(q<.8+r()*.28&&!at(CX+x+i,TOPY+y+j,FZ+z+k))put(CX+x+i,TOPY+y+j,FZ+z+k,(x+20)%7<3?'dusk_leaves':'rift_leaves')}
  for(let q=0;q<9;q++){const i=((r()*2-1)*R)|0,k=((r()*2-1)*R)|0;let yy=TOPY+y-Math.round(R*.55);while(yy<Y1&&!/leaves/.test(at(CX+x+i,yy,FZ+z+k)||''))yy++;if(/leaves/.test(at(CX+x+i,yy,FZ+z+k)||''))for(let n=1;n<4+r()*7;n++)if(!at(CX+x+i,yy-n,FZ+z+k))put(CX+x+i,yy-n,FZ+z+k,'hanging_roots_plant')}}
}
for(const e of[-1,1])for(const z of[232])if(ST!='C')bras(CX+e*7,GY+1,z,FEU);
// ---- la falaise enserre le visage
const sm=t=>t<=0?0:t>=1?1:t*t*(3-2*t);
if(ST=='A'){
 const VIS=new Set(),vk=(x,y,z)=>(x*512+y)*512+z;for(let x=CX-29;x<=CX+29;x++)for(let y=GY-1;y<=170;y++)for(let z=FZ;z<=FZ+30;z++)if(at(x,y,z)&&!/water/.test(at(x,y,z)))VIS.add(vk(x,y,z));
 const XC=JO=='1'?56:55,ZC=JO=='1'?16:20,ht=X=>X<28.4?126+41*Math.sqrt(1-(X/28.5)**2):0;
 const cime=(x,z)=>{const X=Math.abs(x-CX),cr=1-Math.abs(vn(x/19,z/23,71)*2-1),dz=FZ-14-z;return 181-Math.max(0,X-10)*.5-(dz<0?-dz*.95:dz*.5)+cr*10-5+vn(x/7,z/7,72)*4-2};
 const strate=(x,y,z)=>{const t=(y+vn(x/26,z/26,73)*12)/13;return t-Math.floor(t)};
 const prof=(x,y)=>{const X=Math.abs(x-CX),E=y>126?28.5*Math.sqrt(Math.max(0,1-((y-126)/41)**2)):y>104?28.5-(126-y)*.16:25-(104-y)*.45,u=X-E;
  const larg=vn(x/11,y/19,74)*9-4.5+(vn(x/4,y/6,75)-.5)*6+(vn(x/2.2,y/3,76)-.5)*2.4,led=strate(x,y,0),coif=y>158?1:0;
  let q=-9;
  if(JO=='1'){
   if(u>=-2.5)q=6.5+sm((u-4)/24)*17*(1-.3*(y-GY)/75)+larg*sm((u-1)/12)-Math.max(0,led-.55)*8*sm((u-2)/8)-Math.max(0,y-150)*.35*sm((u-2)/8);
   if(y>157&&u<4)q=Math.max(q,Math.min(13,5+(y-157)*1.1)-Math.max(0,y-166)*.55+(vn(x/5,y/4,86)-.5)*7);   // la montagne mord sur l'arriere de la coiffe
  }else{
   if(u>=-2.5||y>166)q=y<172&&X<47?7+0:7+(X>=47?sm((X-46)/7)*17+larg:0)+(y>=172?3+larg*.6-(y-172)*.6:0);
   if(X<47&&y<GY+9)q=Math.max(q,9);
  }
  if(y<112&&JO=='1')q+=(112-y)*.3*sm((u+3)/6);
  if(X>=XC-3&&X<=XC+3&&y<146)q=Math.min(q,ZC-1);
  return q};
 const roc=(x,y,z)=>{const X=Math.abs(x-CX),b=y+vn(x/22,z/22,91)*12+vn(x/6,z/6,92)*2,t=((b/13)%1+1)%1,w=vn(x/8+z*.12,y/8,93),far=Math.max(0,Math.hypot(Math.max(0,X-24),Math.max(0,z-FZ-16)*.7,Math.max(0,y-158))+5)*.036;
  if(w>.8)return'mossy_riftstone';if(t<.1)return'cobbled_riftstone';if(w*.7+t*.3<far)return r()<.07?'cobbled_riftstone':'riftstone';return t>.9?'cobbled_rift_slate':'rift_slate'};
 const PM=new Map(),PR=(x,y)=>{const k=x*512+y;let v=PM.get(k);if(v===undefined)PM.set(k,v=prof(x,y));return v};
 const BR=new Set(),PEAUX=(x,y,z)=>{const a=vn(x/5+z*.37,y/5-z*.21,31),b=vn(x/3+z*.37,y/3-z*.21,32);return a>.7?'mossy_riftstone':b>.72||r()<.1?'cobbled_rift_slate':'rift_slate'};
 // on ouvre la fente : l'ancienne paroi droite collee aux joues disparait
 for(let x=CX-62;x<=CX+62;x++){const X=Math.abs(x-CX);if(X<30)continue;for(let z=FZ;z<FZ+32;z++){if(cir(x,z)>1.62+vn(z/5,X/5,89)*.12)continue;let bas=0;for(let y=GY+1;y<Y1-2;y++)if(z>FZ+PR(x,y)+(vn(z/6,y/6,88)-.5)*3){if(at(x,y,z))air(x,y,z);if(y<GY+3)bas=1}if(bas)for(let y=GY-1;y<=GY;y++)put(x,y,z,'rift_water',{level:0})}}
 // montagne derriere et au-dessus
 for(let x=CX-66;x<=CX+66;x++)for(let z=FZ-46;z<FZ+34;z++){if(x<X0||x>=X1)continue;const c=Math.min(Y1-2,Math.round(Math.max(cime(x,z),JO=='2'&&Math.abs(x-CX)<50&&z>FZ-16&&z<FZ+12?170-Math.max(0,z-FZ-7)*2:0)));const X=Math.abs(x-CX);
  for(let y=GY-2;y<=c;y++){if(z<FZ-1){if(y>140&&!at(x,y,z)||/dirt|grass/.test(at(x,y,z)||'')&&y<c-1)put(x,y,z,roc(x,y,z))}else if(X<64&&z<=FZ+PR(x,y)&&!at(x,y,z))put(x,y,z,roc(x,y,z))}}
 if(JO=='1'){ // epaules, bras, avant-bras : le geant sort de la montagne jusqu'au menton
  const seg=(p,q,ra,rb)=>{const n=26;for(let k=0;k<=n;k++){const t=k/n,cx=p[0]+(q[0]-p[0])*t,cy=p[1]+(q[1]-p[1])*t,cz=p[2]+(q[2]-p[2])*t,R=ra+(rb-ra)*t;for(let i=-Math.ceil(R);i<=R;i++)for(let j=-Math.ceil(R);j<=R;j++)for(let l=-Math.ceil(R);l<=R;l++)if(Math.hypot(i,j,l)<=R+(vn((cx+i)/4,(cy+j)/4+l*.2,90)-.5)*(ra>9?3.4:.8)+(ra>9?(vn((cx+i)/9,(cy+j)/9,84)-.5)*4:0))for(const e of[-1,1]){const x=Math.round(CX+e*cx)+i,y=Math.round(cy)+j,z=Math.round(cz)+l;if(Math.abs(x-CX)>10&&y>=GY-1&&!VIS.has(vk(x,y,z))){put(x,y,z,k%26==9&&ra<9&&Math.hypot(i,j,l)>R-1.6?'rift_slate':PEAUX(x,y,z));BR.add(vk(x,y,z))}}}};
  seg([27,121,FZ-5],[41,118,FZ+1],14,12);seg([41,117,FZ+1],[45,104,FZ+11],11.4,7.5);seg([45,102,FZ+12],[24,99,FZ+14],7,4.6);
  for(const e of[-1,1])for(const[cx,w]of[[29,1]])for(let y=GY-1;y<GY+16;y++)for(let z=FZ+2;z<FZ+30;z++)for(let i=0;i<=w;i++){const x=CX+e*(cx+i);if(at(x,y,z)&&BR.has(vk(x,y,z))&&(!at(x,y+1,z)||!at(x,y,z+1)))put(x,y,z,LA)}
 }else{ // paroi taillee, corniche et piedroits uses
  for(let x=CX-48;x<=CX+48;x++){const X=Math.abs(x-CX);for(let y=GY;y<=173;y++){const z=FZ+Math.round(PR(x,y)),us=vn(x/7,y/7,87);if(X>29&&X<48)for(let k=0;k<=7;k++)if(!at(x,y,FZ+k))put(x,y,FZ+k,'rift_slate');if(!at(x,y,FZ+7)||VIS.has(vk(x,y,FZ+7)))continue;if(X<42)for(let k=8;k<14;k++)if(y>GY+9&&at(x,y,FZ+k)&&!VIS.has(vk(x,y,FZ+k)))air(x,y,FZ+k);if(X>41&&X<47&&y<166&&us>.12){for(let k=1;k<=3;k++)put(x,y,FZ+7+k,(y-GY)%12==0?GR:'riftstone_bricks')}else if(y>164&&y<172&&X<48&&us>.12){for(let k=1;k<=(y>168?5:3);k++)if(!at(x,y,FZ+7+k))put(x,y,FZ+7+k,y==168?LA:'riftstone_bricks')}else if(X<48)put(x,y,FZ+7,us>.8?(r()<.5?'cobbled_rift_slate':'mossy_riftstone'):(y%6==0||(x+((y/6|0)%2)*5)%10==0)?'polished_rift_slate':'rift_slate_bricks')}}}
 // parois du cirque en gradins
 for(let x=X0+1;x<X1-1;x++)for(let z=FZ+9;z<268;z++){const X=Math.abs(x-CX),c=cir(x,z);if(c>1.12||c<.6||gd(x,z)[0]<10||z>246)continue;const dx=x-CX,dz=(z-226)*1.2,dl=Math.hypot(dx,dz)||1,ox=Math.round(x+dx/dl*7),oz=Math.round(z+dz/dl*7);let cap=GY+50;while(cap>GY&&!/stone|dirt|grass_block|slate/.test(at(ox,cap,oz)||''))cap--;cap-=2+vn(x/4,z/4,85)*5;for(let y=GY-1;y<Math.min(cap,GY+44);y++){if(at(x,y,z)&&!/water/.test(at(x,y,z)))continue;const k=Math.floor((y+vn(x/9,z/9,80)*9-GY)/9);const lim=.8+k*.055+(vn(x/5+z/5,y/5,81)-.5)*.14;if(c>lim&&!(X>=XC-3&&X<=XC+3&&z<FZ+24)&&y<150&&(X>30||z>228)&&!(z<FZ+34&&X<62&&JO)&&c>1.0-(z-FZ-34)*.02)put(x,y,z,roc(x,y,z))}}
 // eboulis : blocs tombes au pied, dont un eclat de la coiffe
 for(let k=0;k<70;k++){const e=r()<.5?-1:1,an=r()*1.9-.35,R=.74+r()*.22,x=Math.round(CX+e*Math.cos(an)*36*R),z=Math.round(226+Math.sin(an)*-29*R*(r()<.7?1:-.8));if(Math.abs(x-CX)<11||z<FZ+20&&Math.abs(x-CX)<31||z>250||gd(x,z)[0]<9)continue;const q=r()<.2?2.6:r()<.5?1.6:.9;for(let i=-3;i<=3;i++)for(let j=-2;j<=3;j++)for(let l=-3;l<=3;l++)if(Math.hypot(i,j*1.2,l)<q+r()*.4)put(x+i,GY+j,z+l,k%3?'rift_slate':roc(x,GY,z))}
 for(let x=X0+1;x<X1-1;x++)for(let z=FZ-50;z<256;z++)for(let y=GY+1;y<Y1-2;y++){const q=at(x,y,z);if(!q||VIS.has(vk(x,y,z))||BR.has(vk(x,y,z))||JO=='2'&&Math.abs(x-CX)<48&&z>=FZ&&z<FZ+14&&y<174||!/riftstone$|abyss_stone|_ore|rift_dirt|rift_slate$/.test(q))continue;if(/dirt/.test(q)&&(!at(x,y+1,z)||!at(x,y+2,z)))continue;if(!at(x,y,z+1)||!at(x+1,y,z)||!at(x-1,y,z)||!at(x,y+1,z))if(z>=FZ-1||y>140)put(x,y,z,roc(x,y,z))}
 // terre, herbe, arbres sur chaque replat
 const arbre=(x,y,z,h,q)=>{for(let k=0;k<h;k++)put(x,y+k,z,q+'_log',{axis:'y'});const R=2+(h>5?1:0);for(let i=-R;i<=R;i++)for(let j=-2;j<=2;j++)for(let l=-R;l<=R;l++)if(Math.hypot(i,j*1.5,l)<R+.2+r()*.6-.3&&!at(x+i,y+h+j-1,z+l))put(x+i,y+h+j-1,z+l,q+'_leaves')};
 const pied=[];
 for(let x=X0+2;x<X1-2;x++)for(let z=FZ-48;z<270;z++){const X=Math.abs(x-CX),front=z>=FZ-1;let vu=0;for(let y=Y1-3;y>GY;y--){const q=at(x,y,z);if(q){if(!vu&&/riftstone$|rift_slate$|cobbled_rift|mossy_rift|dirt|grass_block/.test(q)){const nu=vn(x/5,z/5+y*.1,82);const pente=!at(x,y-2,z+1)&&!at(x,y-3,z+1);
   const tete=VIS.has(vk(x,y,z))||BR.has(vk(x,y,z))&&(y<112||r()<.75)||X<30&&z<=FZ+24&&y<ht(X)+1&&y>GY+6||X<31&&z>FZ&&z<FZ+29&&y<=GY+7;
   if(!tete&&nu>(y>150?.3:.4)&&!(pente&&r()<.5)){put(x,y,z,'rift_grass_block');if(/stone|slate/.test(at(x,y-1,z)||''))put(x,y-1,z,'rift_dirt');const w=r();if(w<.13)put(x,y+1,z,w<.02?'golden_reef_flower':'rift_short_grass');if(y>GY+5&&!pente)pied.push([x,y,z])}else if(!tete&&r()<.35)put(x,y,z,'mossy_riftstone')}vu=1}else vu=0}}
 const pl=[];for(let k=0;k<5000&&pl.length<62;k++){const[x,y,z]=pick(pied);if(pl.some(p=>Math.hypot(p[0]-x,p[1]-y,p[2]-z)<6.5)||Math.abs(Math.abs(x-CX)-XC)<5&&y<150&&z<FZ+20||x<X0+5||x>X1-5)continue;let ok=1;for(let j=2;j<8;j++)if(at(x,y+j,z)||at(x+1,y+j,z)||at(x-1,y+j,z))ok=0;if(!ok)continue;pl.push([x,y,z]);const f=z>FZ-2&&y<150;arbre(x,y+1,z,f?3+(r()*2|0):5+(r()*4|0),vn(x/18,z/18,83)>.45?'rift':'dusk')}
 // racines et lierre qui descendent sur la coiffe et la paroi
 for(let k=0;k<9000;k++){const x=CX-46+(r()*93|0),y=GY+8+(r()*90|0);let z=FZ+30;while(z>FZ-20&&!at(x,y,z))z--;if(!/stone|slate|brick|dirt/.test(at(x,y,z)||'')||at(x,y,z+1))continue;const X=Math.abs(x-CX);if(VIS.has(vk(x,y,z))||JO=='2'&&Math.abs(x-CX)<48&&r()<.8)continue;if(vn(x/5,y/9,84)<.6)continue;for(let q=0;q<2+r()*8;q++)if(!at(x,y-q,z+1)&&/stone|slate|brick|dirt/.test(at(x,y-q,z)||''))put(x,y-q,z+1,'rift_ivy',{north:true})}
 // cascades dans leur ravine
 for(const e of[-1,1])for(let w=-1;w<=1;w++){const x=CX+e*XC+w,top=e<0?141:133;for(let y=GY+1;y<top+9;y++)for(let z=FZ+ZC;z<FZ+ZC+9;z++)if(!/leaves/.test(at(x,y,z)||'')||1)air(x,y,z);for(let y=top+1;y<top+7-Math.abs(w);y++)for(let z=FZ+3;z<FZ+ZC;z++)air(x,y,z);for(let z=FZ+3;z<FZ+ZC;z++){put(x,top-1,z,'riftstone');put(x,top,z,'rift_water',{level:0})}for(let y=GY-1;y<=top;y++){put(x,y,FZ+ZC,'rift_water',{level:8});if(!at(x,y,FZ+ZC-1))put(x,y,FZ+ZC-1,'riftstone')}
  for(let i=-1;i<=1;i++)for(let z=FZ+ZC;z<FZ+ZC+13;z++){const X=x+i-e*Math.max(0,(z-FZ-ZC-7)>>1);put(X,GY,z,'rift_water',{level:0});for(let y=GY+1;y<GY+6;y++)if(z>FZ+ZC)air(X,y,z)}}
}
// cascades
if(ST!='A')for(const e of[-1,1]){const x=CX+e*33;for(let w=-2;w<=2;w++){for(let z=FZ-6;z<=FZ+3;z++){const y=138;for(let k=y+1;k<y+16;k++)air(x+w,k,z);put(x+w,y-1,z,'riftstone');put(x+w,y,z,'rift_water',{level:0})}box(x+w,x+w,GY-1,138,FZ+4,FZ+4,'rift_water',{level:8});for(let y=GY;y<137;y++)if(!at(x+w,y,FZ+3))put(x+w,y,FZ+3,ROC);for(let y=GY+1;y<150;y++)for(let z=FZ+5;z<FZ+9;z++)air(x+w,y,z)}for(let i=-4;i<=4;i++)for(let z=FZ+4;z<FZ+12;z++)if(cir(x+i,z)<1.12){put(x+i,GY,z,'rift_water',{level:0});for(let y=GY+1;y<GY+20;y++)if(z>FZ+4||Math.abs(i)>2)air(x+i,y,z)}}
// cristaux dans la falaise
for(const[x,y,z,q,l]of[[156,97,214,'rift_crystal_block',9],[160,97,220,'cyan_crystal_block',6],[236,97,216,'rift_crystal_block',8],[231,97,240,'cyan_crystal_block',6],[164,97,240,'rift_crystal_block',7],[230,97,221,'magenta_crystal_block',5]])for(let k=0;k<l;k++){const e=x<CX?1:-1,R=k<l*.5?1:0;box(x+(e*k*.35|0)-R,x+(e*k*.35|0)+R,y+k-1,y+k-1,z-R,z+R,q)}
// ---- interieur
function salle(x0,x1,y0,y1,z0,z1,o={}){for(let y=y0-2;y<=y1+2;y++)for(let z=z0-2;z<=z1+2;z++)for(let x=x0-2;x<=x1+2;x++){const inn=x>=x0&&x<=x1&&z>=z0&&z<=z1&&y>y0&&y<=y1;if(inn)air(x,y,z);else put(x,y,z,y<=y0?DAL:y>y1?'rift_slate_bricks':(y==y1-3?LA:AR))}}
salle(184,208,PY-1,PY+15,176,193);box(CX-4,CX+4,PY,PY+11,193,FZ,null);
const NY=GY-4;salle(172,220,NY,NY+38,124,170);box(CX-6,CX+6,PY,PY+11,170,176,null);
for(let i=0;i<13;i++)for(let x=CX-7;x<=CX+7;x++){box(x,x,NY+1,PY-2-i,170-i,170-i,AR);st(x,PY-1-i,170-i,'south')}
for(const e of[-1,1])for(const z of[126,136,146,156,166]){const x=CX+e*18;box(x-1,x+1,NY+1,NY+36,z-1,z+1,SA);box(x-2,x+2,NY+1,NY+2,z-2,z+2,'polished_rift_slate');box(x-2,x+2,NY+33,NY+35,z-2,z+2,SA);box(x-1,x+1,NY+4,NY+4,z-1,z+1,LA);box(x-1,x+1,NY+31,NY+31,z-1,z+1,LA);put(x-e*2,NY+12,z,'rift_lamp',{lit:true});for(let q=0;q<8;q++){const y=NY+36-Math.round(q*q*.12);box(Math.min(x-e*(9-q),x-e*(9-q)),x-e*(9-q),y,NY+38,z-1,z+1,q<8?SA:LA)}}
const disc=(cx,cy,cz,R,h,q)=>{for(let x=cx-R;x<=cx+R;x++)for(let z=cz-R;z<=cz+R;z++)if(Math.hypot(x-cx,z-cz)<=R+.3)for(let y=cy;y<cy+h;y++)put(x,y,z,q)};
const chain=(x,y0,y1,z)=>{for(let y=y0;y<=y1;y++)put(x,y,z,'minecraft:chain',{axis:'y',waterlogged:false})};
const HZ=142;disc(CX,NY,HZ,12,1,'rift_slate_bricks');disc(CX,NY+1,HZ,9,1,'polished_rift_slate');disc(CX,NY+2,HZ,6,4,LA);disc(CX,NY+5,HZ,7,1,GR);disc(CX,NY+5,HZ,5,1,CH);disc(CX,NY+22,HZ,5,1,LA);disc(CX,NY+21,HZ,3,1,GR);chain(CX,NY+23,NY+38,HZ);for(const[i,j]of[[-4,0],[4,0],[0,-4],[0,4]])chain(CX+i,NY+23,NY+38,HZ+j);
for(const e of[-1,1])for(const z of[132,151]){const lit=e<0&&z==151;for(let x=8;x<=24;x++)for(let q=0;q<2;q++)put(CX+e*x,NY,z+q,lit?EMB:CH);box(CX+e*24-(e<0?3:0),CX+e*24+(e<0?0:3),NY+1,NY+7,z-2,z+3,null);for(let y=NY+1;y<=NY+9;y++)for(let q=-3;q<=4;q++)if(y>NY+7||q==-3||q==4)put(CX+e*24,y,z+q,y==NY+9||q==0?LA:SA)}
// chambre du coeur, sous la nef, ouverte sur le vide
const KY=46;for(let x=CX-26;x<=CX+26;x++)for(let z=116;z<=172;z++)for(let y=0;y<=76;y++){const q=Math.hypot((x-CX)/22,(z-144)/24),k=y>54?1-((y-54)/22)**3*.4:1+(54-y)*.008;if(q<k)air(x,y,z);else if(q<k+.09&&y>30&&at(x,y,z)&&y<70)put(x,y,z,'cobbled_riftstone')}
disc(CX,KY,144,8,1,DAL);disc(CX,KY-1,144,7,1,'rift_slate_bricks');disc(CX,KY-2,144,5,1,'rift_slate_bricks');disc(CX,KY-3,144,3,1,LA);disc(CX,KY+1,144,2,1,GR);for(const[i,j]of[[-6,-4],[6,-4],[-6,4],[6,4]])chain(CX+i,KY+1,76,144+j);
for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++)for(let k=-2;k<=2;k++){const d=Math.abs(i)+Math.abs(j)+Math.abs(k);if(d<3)put(CX+i,KY+5+k,144+j,d<2?EMB:'minecraft:orange_stained_glass')}
const cloud=(x0,x1,y,z0,z1)=>{for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)if(!((x==x0||x==x1)&&(z==z0||z==z1)))put(x,y,z,'rift_cloud')};cloud(188,200,24,128,138);cloud(200,212,20,150,160);cloud(192,206,16,140,150);
// descente (nef vers chambre) et cheminee vers le sommet
for(let i=0;i<46;i++){const z=168-Math.floor(i*.0),q=i;}
for(let i=0;i<44;i++){const y=NY-i,z=172-(i%22<11?i%11:0);}
const D2=(x,y,z)=>{for(let k=1;k<=5;k++)air(x,y+k,z)};
for(let i=0;i<=45;i++){const y=NY-i,k=i%20,z=k<10?174+k:184-(k-10);for(let x=CX-0;x<=CX+4;x++){box(x,x,y-2,y,z,z,AR);}for(let x=CX;x<=CX+4;x++)D2(x,y,z);for(let x=CX;x<=CX+4;x++)st(x,y,z,k<10?'north':'south')}
box(CX,CX+4,NY+1,NY+6,171,174,null);
box(CX,CX+4,KY+1,KY+6,153,181,null);for(let z=152;z<=181;z++)for(let x=CX-1;x<=CX+4;x++)if(z>153)put(x,KY,z,DAL);
const QZ=112;for(let y=KY+1;y<=170;y++)for(let x=CX-10;x<=CX+10;x++)for(let z=QZ-10;z<=QZ+10;z++){const q=Math.hypot(x-CX,z-QZ);if(q<=7)air(x,y,z);else if(q<=8.6&&at(x,y,z)&&y<146)put(x,y,z,AR)}
disc(CX,KY,QZ,7,1,DAL);box(CX-2,CX+2,KY+1,KY+6,117,124,null);box(CX-2,CX+2,KY,KY,117,136,DAL);
for(let i=0;i<240;i++){const t=i*.2,y=KY+1+Math.floor(i*.45);if(y>148)break;for(const R of[5.2,6.2,6.8])put(Math.round(CX+Math.cos(t)*R),y,Math.round(QZ+Math.sin(t)*R),'rift_slate_brick_slab',{type:i%2?'top':'bottom',waterlogged:false});if(i%13==5)put(Math.round(CX+Math.cos(t)*7.4),y+3,Math.round(QZ+Math.sin(t)*7.4),'rift_lamp',{lit:true})}
// lumieres de maquette, invisibles
const li=(x,y,z)=>{if(!at(x,y,z))put(x,y,z,'maquette_lamp')},L=(x0,x1,y0,y1,z0,z1,s)=>{for(let x=x0;x<=x1;x+=s)for(let y=y0;y<=y1;y+=s)for(let z=z0;z<=z1;z+=s)li(x,y,z)};
L(198,206,PY+3,PY+13,178,192,7);L(192,192,PY+3,PY+13,178,196,8);L(176,218,NY+6,NY+36,127,168,7);L(180,214,34,74,122,166,8);L(196,199,KY+3,KY+5,156,180,7);L(192,200,52,150,108,116,9);for(let i=0;i<46;i+=4){const k=i%20;li(CX+2,NY-i+3,k<10?174+k:184-(k-10))}
const q=build(g),S=e=>[e[0]-X0,e[1]-Y0,e[2]-Z0];
const VV={facade:{eye:[197.5,102.5,254],at:[195.5,125,200],fov:74,G:.72,fog:900},gorge:{eye:[232,99.6,300],at:[219,108,280],fov:82,G:.62},entree:{eye:[371,106,357],at:[330,108,341],fov:66,G:.8},coupe:{eye:[40,84,196],at:[196,91,188],fov:58,G:.8,fog:1200},nef:{eye:[199,PY+3,167],at:[194,NY+12,140],fov:92,G:.62},coeur:{eye:[208,KY+9,163],at:[194,KY+1,142],fov:88,G:.66},sommet:{eye:[190,166,120],at:[420,90,330],fov:80,G:.8,fog:1500}};
VV.cote={eye:[222,109,243],at:[190,124,202],fov:78,G:.72,fog:900};VV.haut={eye:[214,178,276],at:[195,128,203],fov:68,G:.75,fog:900};VV.virage={eye:[197,98.7,251],at:[196,124,203],fov:84,G:.72,fog:900};
const v=VV[V],f=(process.env.OUT||V)+'.png';const w=+(process.env.PW||1400),h=+(process.env.PH||900);const p=shoot(q,f,{w,h,fov:v.fov,fog:v.fog,eye:S(v.eye),at:S(v.at)}).project;
{const t=decode(fs.readFileSync(f)),o=new Uint8Array(t.w*t.h*3);for(let i=0;i<t.w*t.h;i++)for(let c=0;c<3;c++)o[i*3+c]=255*(t.d[i*4+c]/255)**v.G;fs.writeFileSync(f,encode(t.w,t.h,o))}
if(V=='coupe')for(const[l,y,z]of[['gorge',110,262],['cirque',104,232],['facade',134,206],['vest',113,184],['nef',116,152],['desc',74,186],['coeur',62,144],['chem',90,112],['sommet',156,112]])console.log(l,p([1,y-Y0,z-Z0]).slice(0,2).map(Math.round).join());
