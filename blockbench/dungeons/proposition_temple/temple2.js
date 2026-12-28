// Maquette n°2 : temple dans la montagne du nord-ouest, gorge depuis la plaine du crash. Coordonnees locales de l'ile.
// node temple2.js <vue>...   vues : facade gorge entree coupe nef sommet voie
const fs=require('fs');const{Grid,build,shoot,decode,encode}=require('../rift-village/rendu.js');
const V=process.argv[2]||'facade';
const BOX={facade:[130,268,60,175,104,300],gorge:[180,300,70,160,196,350],entree:[225,420,70,160,250,440],coupe:[196,262,0,175,92,282],nef:[150,242,80,150,112,200],coeur:[160,232,0,75,116,196],sommet:[120,832,60,170,96,470],voie:[300,420,80,150,300,420]}[V];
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
box(CX-29,CX+29,GY+1,Y1-1,FZ,FZ+3,null);box(CX-29,CX+29,GY-2,144,FZ-3,FZ-1,SA);
const st=(x,y,z,f,q='polished_rift_slate_stairs',half='bottom')=>put(x,y,z,q,{facing:f,half,shape:'straight',waterlogged:false});
box(CX-28,CX+28,GY-2,GY+8,FZ,FZ+8,AR);box(CX-28,CX+28,GY+8,GY+8,FZ,FZ+8,DAL);for(let x=CX-28;x<=CX+28;x++)put(x,GY+7,FZ+8,SA);
for(let i=0;i<8;i++)for(let x=CX-8;x<=CX+8;x++){box(x,x,GY,GY+7-i,FZ+9+i,FZ+9+i,AR);if(Math.abs(x-CX)==8){box(x,x,GY,GY+9-i,FZ+9+i,FZ+9+i,SA)}else st(x,GY+8-i-0,FZ+9+i,'north')}
const PY=GY+9; // sol du perron = PY
const colonne=(cx,z,y0,y1)=>{box(cx-2,cx+2,y0,y0,z-2,z+2,'polished_rift_slate');box(cx-1,cx+1,y0+1,y1-3,z-1,z+1,SA);for(const[i,j]of[[-2,0],[2,0],[0,2],[0,-2]])box(cx+i,cx+i,y0+1,y0+1,z+j,z+j,SA);box(cx-1,cx+1,y0+2,y0+2,z-1,z+1,LA);box(cx-1,cx+1,y1-2,y1-2,z-1,z+1,LA);box(cx-2,cx+2,y1-1,y1,z-2,z+2,SA);for(let x=cx-2;x<=cx+2;x++)put(x,y1-1,z+2,GR)};
for(const o of[8,15,22])for(const e of[-1,1])colonne(CX+e*o,FZ+4,PY,PY+21);
for(const e of[-1,1])box(CX+e*27-1,CX+e*27+1,PY,PY+21,FZ,FZ+3,SA);
// niches sombres entre les colonnes
for(const o of[11,18])for(const e of[-1,1]){box(CX+e*o-1-(o>12?0:0),CX+e*o+1,PY+2,PY+12,FZ-2,FZ-1,null);box(CX+e*o-1,CX+e*o+1,PY+2,PY+12,FZ-3,FZ-3,'rift_slate_bricks');box(CX+e*o-1,CX+e*o+1,PY+13,PY+13,FZ-1,FZ-1,GR);put(CX+e*o,PY+2,FZ-2,'polished_rift_slate');put(CX+e*o,PY+3,FZ-2,'rift_crystal_block');put(CX+e*o,PY+4,FZ-2,'medium_rift_crystal_cluster',{facing:'up'})}
// porte
box(CX-6,CX+6,PY,PY+17,FZ-1,FZ,'polished_rift_slate');for(let y=PY;y<=PY+15;y++)for(let x=CX-4;x<=CX+4;x++){const q=y>PY+10?Math.hypot(x-CX,(y-PY-10)*.95):Math.abs(x-CX);if(q<=4.2)box(x,x,y,y,FZ-6,FZ,null);if(q>3.5&&q<=5.3)put(x,y,FZ,LA)}for(let y=PY;y<=PY+10;y++)for(const e of[-5,5])put(CX+e,y,FZ,LA);for(let x=CX-5;x<=CX+5;x++)for(let y=PY+10;y<=PY+16;y++){const q=Math.hypot(x-CX,(y-PY-10)*.95);if(q>4.2&&q<=5.6)put(x,y,FZ,LA)}
box(CX-1,CX+1,PY+15,PY+17,FZ+1,FZ+1,GR);
// entablement
box(CX-28,CX+28,PY+22,PY+22,FZ-1,FZ+6,SA);box(CX-28,CX+28,PY+23,PY+24,FZ-1,FZ+5,'polished_rift_slate');for(let x=CX-28;x<=CX+28;x++)put(x,PY+23+(x&1),FZ+5,x%4<2?LA:GR);box(CX-29,CX+29,PY+25,PY+25,FZ-1,FZ+7,SA);for(let x=CX-29;x<=CX+29;x++)if(x%3)st(x,PY+24,FZ+6,'north','crystal_sandstone_stairs','top');
// etage : rotonde au coeur, demi-frontons
const TY=PY+26;box(CX-29,CX+29,TY,150,FZ,FZ+7,null);
for(const e of[-1,1]){for(const o of[13,19,25])colonne(CX+e*o,FZ+2,TY,TY+10);box(CX+(e<0?-28:11),CX+(e<0?-11:28),TY+11,TY+12,FZ-1,FZ+4,SA);for(let x=11;x<=28;x++){const y=TY+13+Math.round((28-x)*.45);box(CX+e*x,CX+e*x,TY+13,y-1,FZ-1,FZ+2,'polished_rift_slate');box(CX+e*x,CX+e*x,y,y,FZ-1,FZ+4,SA)}}
for(let y=TY;y<=TY+20;y++)for(let x=CX-9;x<=CX+9;x++)for(let z=FZ-1;z<=FZ+6;z++){const q=Math.hypot(x-CX,(y-TY-9));const R=9.4-(z>FZ+3?0:0);if(z<=FZ+2&&(q<=R||(y<TY+9&&Math.abs(x-CX)<=9)))put(x,y,z,SA);if(z==FZ+3){if(q<=9.4&&q>7.4)put(x,y,z,LA);else if(q<=7.4&&q>6.4)put(x,y,z,GR);else if(q<=6.4)put(x,y,z,'polished_rift_slate')}if(z==FZ+4&&q<=9.4&&q>8.4)put(x,y,z,LA)}
{const C=['..xx.xx..','.xxxxxxx.','.xxxxxxx.','.xxxxxxx.','..xxxxx..','...xxx...','....x....'];C.forEach((s,j)=>[...s].forEach((c,i)=>{if(c=='x')put(CX-4+i,TY+12-j,FZ+4,process.env.FEU?EMB:CH)}));for(let k=0;k<12;k++){const t=k*Math.PI/6;put(Math.round(CX+Math.cos(t)*11),Math.round(TY+9+Math.sin(t)*11),FZ+2,LA)}}
box(CX-1,CX+1,TY+19,TY+22,FZ,FZ+2,LA);put(CX,TY+23,FZ+1,GR);
// colosses de part et d'autre de l'escalier
colosse(CX-15,GY+1,FZ+16);colosse(CX+15,GY+1,FZ+16);for(const e of[-1,1]){box(CX+e*15-6,CX+e*15+6,GY-3,GY,FZ+9,FZ+22,AR)}
for(const e of[-1,1])for(const z of[226,240])bras(CX+e*7,GY+1,z,!!process.env.FEU);
// cascades
for(const e of[-1,1]){const x=CX+e*33;for(let w=-2;w<=2;w++){for(let z=FZ-6;z<=FZ+3;z++){const y=138;for(let k=y+1;k<y+16;k++)air(x+w,k,z);put(x+w,y-1,z,'riftstone');put(x+w,y,z,'rift_water',{level:0})}box(x+w,x+w,GY-1,138,FZ+4,FZ+4,'rift_water',{level:8});for(let y=GY;y<137;y++)if(!at(x+w,y,FZ+3))put(x+w,y,FZ+3,ROC);for(let y=GY+1;y<150;y++)for(let z=FZ+5;z<FZ+9;z++)air(x+w,y,z)}for(let i=-4;i<=4;i++)for(let z=FZ+4;z<FZ+12;z++)if(cir(x+i,z)<1.12){put(x+i,GY,z,'rift_water',{level:0});for(let y=GY+1;y<GY+20;y++)if(z>FZ+4||Math.abs(i)>2)air(x+i,y,z)}}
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
const v=VV[V],f=(process.env.OUT||V)+'.png';const w=+(process.env.PW||1400),h=+(process.env.PH||900);const p=shoot(q,f,{w,h,fov:v.fov,fog:v.fog,eye:S(v.eye),at:S(v.at)}).project;
{const t=decode(fs.readFileSync(f)),o=new Uint8Array(t.w*t.h*3);for(let i=0;i<t.w*t.h;i++)for(let c=0;c<3;c++)o[i*3+c]=255*(t.d[i*4+c]/255)**v.G;fs.writeFileSync(f,encode(t.w,t.h,o))}
if(V=='coupe')for(const[l,y,z]of[['gorge',110,262],['cirque',104,232],['facade',134,206],['vest',113,184],['nef',116,152],['desc',74,186],['coeur',62,144],['chem',90,112],['sommet',156,112]])console.log(l,p([1,y-Y0,z-Z0]).slice(0,2).map(Math.round).join());
