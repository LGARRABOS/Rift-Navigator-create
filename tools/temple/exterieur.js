// Outside of the temple: mountain, gorge, cirque, giant of the cliff. Taken from the mock-up chosen by the team on 27 December 2026
// ("jointure 1": the giant comes out of the mountain down to the shoulders). Local coordinates of the island; not one line of the face changes without the team.
'use strict';
module.exports=function exterieur(m){const{put,at,air,box,vn,r,pick,TOP,LOW,CX,FZ,GY,ROC,SA,AR,DAL,LA,GR}=m;
let X0=110,X1=362,Y0=1,Y1=m.SY-2,Z0=60,Z1=364,W=X1-X0,D=Z1-Z0;const bornes=(a,b,c,d)=>{X0=a;X1=b;Z0=c;Z1=d;W=X1-X0;D=Z1-Z0};const CH='minecraft:coal_block';
// ---- the mountain: higher above the temple, deeper underneath
for(let z=Z0;z<Z1;z++)for(let x=X0;x<X1;x++){const d=Math.hypot((x-CX)/58,(z-138)/72);const bras=Math.max(0,1-Math.abs(Math.abs(x-CX)-46)/(Math.abs(x-CX)>46?38:26))*Math.max(0,1-Math.max(0,z-FZ)/42)*Math.max(0,Math.min(1,(z-FZ+58)/40));if(d<1.15&&z<=FZ-1||bras>.02&&z>FZ-58){const e=vn(x/9,z/9,3)*9+vn(x/4,z/4,4)*3,t=TOP[z*832+x],hh=Math.min(172,Math.round(Math.max(z>FZ+2?0:Math.abs(x-CX)<36&&z>FZ-34?Math.max(158-Math.abs(x-CX)*.12+e*.8,150):162-d*d*56+e,bras>.02?t+(152-t)*Math.min(1,bras*1.35)+e*.7-4:0)));
 if(hh>t+1)for(let y=Math.max(t,Y0);y<Y1;y++)if(/log|leaves|wood/.test(at(x,y,z)||''))air(x,y,z);if(hh>t||t<0)for(let y=Math.max(t,86);y<=hh;y++)if(!/log|leaves/.test(at(x,y,z)||''))put(x,y,z,y==hh?'rift_grass_block':y>hh-3?'rift_dirt':ROC);
 if(d>=1.15)continue;const lo=t<0?88:LOW[z*832+x],bb=Math.round(20+d**4*75+vn(x/7,z/7,8)*16);for(let y=bb;y<=Math.max(lo,t<0?90:lo);y++)if(!at(x,y,z))put(x,y,z,ROC)}}
// ---- the gorge
const P=[[196,250],[201,270],[222,282],[236,304],[262,312],[284,330],[312,338],[340,346]];const pts=[];for(let i=0;i<P.length-1;i++)for(let k=0;k<24;k++){const t=k/24,p=[P[i-1]||P[i],P[i],P[i+1],P[i+2]||P[i+1]];pts.push([0,1].map(c=>.5*(2*p[1][c]+(p[2][c]-p[0][c])*t+(2*p[0][c]-5*p[1][c]+4*p[2][c]-p[3][c])*t*t+(3*p[1][c]-p[0][c]-3*p[2][c]+p[3][c])*t*t*t)))}
const gd=(x,z)=>{return[99,0];let m=99,i=0;for(let k=0;k<pts.length;k++){const d=Math.hypot(x-pts[k][0],z-pts[k][1]);if(d<m){m=d;i=k}}return[m,i]};
const cir=(x,z)=>Math.hypot((x-CX)/36,(z-226)/29)+(vn(x/7,z/7,5)-.5)*.16;
const wet=(x,z)=>Math.abs(x-CX)>6&&cir(x,z)<.86&&z>214;
for(let z=Z0;z<Z1;z++)for(let x=X0;x<X1;x++){const t=TOP[z*832+x],c=cir(x,z);let[m,i]=gd(x,z);const w=4.2+vn(x/6,z/6,9)*2.6+(i>150?1.5:0)+(i<26?(26-i)*.28:0);const top=Math.max(t,GY)+26;const inC=c<1&&z>FZ;if(!inC&&m>w+4)continue;
 for(let y=GY+1;y<=Math.min(top,Y1-1);y++){const lean=(y-GY)*(inC?.006:.05)*(1+vn(x/5,y/4,6)),ed=(vn(x/5+z/5,y/3.2,12)-.5)*.17+(vn(x/3-z/4,y/6,13)-.5)*.1;if(inC?c+ed<.97||z<FZ+9&&Math.abs(x-CX)<30:(m<w+lean-(y>GY+9&&y<GY+15?1.2:0)))air(x,y,z)}
 if(inC||m<w){for(let y=GY-6;y<GY;y++)put(x,y,z,ROC);const q=inC?Math.abs(x-CX):m;if(inC&&wet(x,z)){put(x,GY,z,'rift_water',{level:0});put(x,GY-1,z,'rift_water',{level:0})}else put(x,GY,z,q<3.4&&r()<.9?DAL:r()<.4?'cobbled_riftstone':'rift_grass_block');
  if(!inC&&q>=3.4&&r()<.3)put(x,GY+1,z,pick(['tall_none','rift_short_grass','rift_short_grass']).replace('tall_none','rift_short_grass'))}}
// walls: ivy
for(let k=0;k<11000;k++){const x=X0+1+(r()*(W-2)|0),z=Z0+1+(r()*(D-2)|0),y=GY+4+(r()*30|0);if(z<FZ+3&&Math.abs(x-CX)<29)continue;if(gd(x,z)[0]>10&&cir(x,z)>1.1)continue;if(at(x,y,z))continue;for(const[f,i,j]of[['north',0,-1],['south',0,1],['west',-1,0],['east',1,0]])if(/stone|dirt|grass_block/.test(at(x+i,y,z+j)||'')){for(let q=0;q<2+r()*6;q++)if(!at(x,y-q,z)&&/stone|dirt/.test(at(x+i,y-q,z+j)||''))put(x,y-q,z,'rift_ivy',{[f]:true});break}}
// unlit fire channel and braziers along the gorge
const bras=(x,y,z)=>{put(x,y-1,z,'polished_rift_slate');put(x,y,z,'polished_rift_slate');for(const[i,j,f]of[[1,0,'west'],[-1,0,'east'],[0,1,'north'],[0,-1,'south']])put(x+i,y,z+j,'polished_rift_slate_stairs',{facing:f,half:'bottom',shape:'straight',waterlogged:false});put(x,y+1,z,'riftstone_pillar',{axis:'y'});put(x,y+2,z,GR);put(x,y+3,z,'ember_brazier')};
if(0)pts.forEach(([x,z],i)=>{if(i%2)return;const q=pts[Math.min(i+1,pts.length-1)],p=pts[Math.max(i-1,0)],dx=q[0]-p[0],dz=q[1]-p[1],l=Math.hypot(dx,dz)||1;const nx=-dz/l,nz=dx/l;for(const e of[0,.5,1])put(Math.round(x+nx*2.6+dx*e*.5),GY,Math.round(z+nz*2.6+dz*e*.5),'ember_channel');if(i%2==0){const a=Math.round(x+nx*2.6),c=Math.round(z+nz*2.6);put(a+1,GY,c,'ember_channel');put(a,GY,c+1,'ember_channel')}});
for(const i of[]){const[x,z]=pts[i],q=pts[i+1],dx=q[0]-x,dz=q[1]-z,l=Math.hypot(dx,dz);const nx=-dz/l,nz=dx/l;bras(Math.round(x-nx*3.6),GY+1,Math.round(z-nz*3.6),0)}
const sol=(x,z)=>{let y=125;while(y>80&&!/stone|dirt|grass_block|slate/.test(at(x,y,z)||''))y--;return y};
// ---- facade
const PY=GY+9;
const st=(x,y,z,f,q='polished_rift_slate_stairs',half='bottom')=>put(x,y,z,q,{facing:f,half,shape:'straight',waterlogged:false});
const nz=(x,y,z,k,s)=>vn(x/k+z*.37,y/k-z*.21,s);
box(CX-29,CX+29,GY+1,Y1-1,FZ,FZ+26,null);
{ // face carved in the cliff, the mouth is the door
 const PEAU=(x,y,z)=>{const a=nz(x,y,z,5,31),b=nz(x,y,z,3,32);return a>.7?'mossy_riftstone':b>.72?'cobbled_rift_slate':r()<.1?'cobbled_rift_slate':'rift_slate'};
 const el=(x,y,cx,cy,rx,ry)=>1-((x-cx)/rx)**2-((y-cy)/ry)**2,pos=v=>v>0?v:0;
 const EY=133;
 const F=(x,y)=>{const X=Math.abs(x);let q=el(X,y,0,124,24,36);if(q<=0)return -9;let d=13*Math.sqrt(q);
  d+=3.6*Math.exp(-(((y-(EY+5.5+X*.12))/2.1)**2))*(X<17?1:0);              // arcade
  d-=6*Math.sqrt(pos(el(X,y,9.2,EY,6.4,3.9)));                            // eye sockets
  d+=3.4*Math.sqrt(pos(el(X,y,9.2,EY-.6,4.6,2.7)));                       // eyelids
  if(y>116&&y<EY+5){const w=1.6+(EY+5-y)*.17;if(X<w+1.6)d+=(2+(EY+5-y)*.32)*Math.min(1,(w+1.6-X)/1.7)}  // nose
  if(y<=118&&y>114)d+=2.6*Math.sqrt(pos(el(X,y,4.2,116.6,2.6,2.4)));      // nostrils
  d+=2.6*Math.sqrt(pos(el(X,y,15,120,7,8)));                              // cheekbones
  const lev=Math.abs(Math.hypot(X/8.6,(y-103.5)/8.2)-1);if(y>98)d+=2.8*Math.exp(-((lev/.17)**2)); // lips
  d-=1.6*Math.exp(-(((X-(14+(118-y)*.1))/1.1)**2))*(y<119&&y>102?1:0);       // wrinkles
  return d};m.F=F;m.PEAU=PEAU;
 for(let x=-29;x<=29;x++)for(let y=GY-2;y<=162;y++){const d=F(x,y);if(d<-3)continue;const m=Math.round(d);for(let z=-7;z<=m;z++)put(CX+x,y,FZ+z,PEAU(x,y,z))}
 // headdress: bands of brass and sandstone, hanging down on each side
 for(let x=-29;x<=29;x++)for(let y=GY;y<=166;y++){const X=Math.abs(x),h=el(X,y,0,126,28.5,41);if(h<=0)continue;const front=y>145+X*X*.012,cote=X>21.5-(y<120?(120-y)*.05:0);if(!front&&!cote)continue;const d=Math.round(front?13.5*Math.sqrt(h)+3:9*Math.sqrt(h)+4),bd=front?(y-Math.round(X*X*.012)-146):y+((X/3)|0);for(let z=-7;z<=d;z++)put(CX+x,y,FZ+z,front&&bd<3?(bd==1?GR:LA):bd%4==0?LA:nz(x,y,z,4,40)>.66?'mossy_riftstone':'riftstone_bricks')}
 // diadem
 for(let k=-2;k<=2;k++)for(let w=0;w<9-Math.abs(k)*2.4;w++){const y=149+w,z=Math.round(F(k*5,146)>0?19-w*.5-Math.abs(k)*1.6:12);for(let q=-4;q<=0;q++)for(let e=-1;e<=1;e++)if(Math.abs(e)<1||w<7-Math.abs(k)*2.4)put(CX+k*5+e,y,FZ+z+q,e==0&&w<6&&k==0?('ember_channel'):LA)}
 // eyes: dead ember
 for(const e of[-1,1])for(let x=-3;x<=3;x++)for(let y=-1;y<=1;y++)if(Math.abs(x)+Math.abs(y)*1.5<4){const X=e*9+x,d=Math.round(F(X,EY+y));for(let z=d;z<=d+3;z++)air(CX+X,EY+y,FZ+z);put(CX+X,EY+y,FZ+d,'ember_channel');m.yeux.push([CX+X,EY+y,FZ+d])}
 // mouth
 for(let x=-9;x<=9;x++)for(let y=GY+1;y<=113;y++){if(Math.hypot(x/7.4,(y-103.5)/8)<1||(y<103.5&&Math.abs(x)<7.4))for(let z=-7;z<=26;z++)air(CX+x,y,FZ+z)}
 for(let i=0;i<8;i++)for(let x=-7;x<=7;x++){box(CX+x,CX+x,GY-2,GY+7-i,FZ+8+i,FZ+8+i,AR);st(CX+x,GY+8-i,FZ+8+i,'north');if(Math.abs(x)==7){put(CX+x,GY+9-i,FZ+8+i,'polished_rift_slate')}}box(CX-7,CX+7,GY-2,GY+8,FZ-6,FZ+7,DAL);
 // hands resting in the basin
 for(const e of[-1,1])for(let f=0;f<5;f++){const x=CX+e*(14+f*3.2),L=f==0?6:[0,9,10,9,7][f];for(let k=0;k<L;k++)for(let w=0;w<2;w++)for(let y=GY-1;y<=GY+3-(k>L-3?1:0)-(k>L-2?1:0);y++)put(Math.round(x)+w,y,FZ+16+k,PEAU(x,y,k));put(Math.round(x),GY+3,FZ+18,LA);put(Math.round(x)+1,GY+3,FZ+18,LA)}
 for(const e of[-1,1])for(let x=13;x<=29;x++)for(let z=10;z<=17;z++)for(let y=GY-2;y<=GY+5-Math.round((z-10)*.2);y++)put(CX+e*x,y,FZ+z,PEAU(x,y,z));
}
// ---- the cliff encloses the face
const sm=t=>t<=0?0:t>=1?1:t*t*(3-2*t);
const sacres=new Set();                                                        // face, hands, arms: not to be touched any more
{
 const VIS=new Set(),vk=(x,y,z)=>(x*512+y)*512+z;for(let x=CX-29;x<=CX+29;x++)for(let y=GY-1;y<=170;y++)for(let z=FZ;z<=FZ+30;z++)if(at(x,y,z)&&!/water/.test(at(x,y,z)))VIS.add(vk(x,y,z));
 const XC=56,ZC=16,ht=X=>X<28.4?126+41*Math.sqrt(1-(X/28.5)**2):0;
 const cime=(x,z)=>{const X=Math.abs(x-CX),cr=1-Math.abs(vn(x/19,z/23,71)*2-1),dz=FZ-14-z;return 181-Math.max(0,X-10)*.5-(dz<0?-dz*.95:dz*.5)+cr*10-5+vn(x/7,z/7,72)*4-2};
 const strate=(x,y,z)=>{const t=(y+vn(x/26,z/26,73)*12)/13;return t-Math.floor(t)};
 const prof=(x,y)=>{const X=Math.abs(x-CX),E=y>126?28.5*Math.sqrt(Math.max(0,1-((y-126)/41)**2)):y>104?28.5-(126-y)*.16:25-(104-y)*.45,u=X-E;
  const larg=vn(x/11,y/19,74)*9-4.5+(vn(x/4,y/6,75)-.5)*6+(vn(x/2.2,y/3,76)-.5)*2.4,led=strate(x,y,0),coif=y>158?1:0;
  let q=-9;
  {
   if(u>=-2.5)q=6.5+sm((u-4)/24)*17*(1-.3*(y-GY)/75)+larg*sm((u-1)/12)-Math.max(0,led-.55)*8*sm((u-2)/8)-Math.max(0,y-150)*.35*sm((u-2)/8);
   if(y>157&&u<4)q=Math.max(q,Math.min(13,5+(y-157)*1.1)-Math.max(0,y-166)*.55+(vn(x/5,y/4,86)-.5)*7);   // the mountain bites into the back of the headdress
  }
  if(y<112)q+=(112-y)*.3*sm((u+3)/6);
  if(X>=XC-3&&X<=XC+3&&y<146)q=Math.min(q,ZC-1);
  return q};
 const roc=(x,y,z)=>{const X=Math.abs(x-CX),b=y+vn(x/22,z/22,91)*12+vn(x/6,z/6,92)*2,t=((b/13)%1+1)%1,w=vn(x/8+z*.12,y/8,93),far=Math.max(0,Math.hypot(Math.max(0,X-24),Math.max(0,z-FZ-16)*.7,Math.max(0,y-158))+5)*.036;
  if(w>.8)return'mossy_riftstone';if(t<.1)return'cobbled_riftstone';if(w*.7+t*.3<far)return r()<.07?'cobbled_riftstone':'riftstone';return t>.9?'cobbled_rift_slate':'rift_slate'};
 const PM=new Map(),PR=(x,y)=>{const k=x*512+y;let v=PM.get(k);if(v===undefined)PM.set(k,v=prof(x,y));return v};
 const BR=new Set(),PEAUX=(x,y,z)=>{const a=vn(x/5+z*.37,y/5-z*.21,31),b=vn(x/3+z*.37,y/3-z*.21,32);return a>.7?'mossy_riftstone':b>.72||r()<.1?'cobbled_rift_slate':'rift_slate'};
 // the slit is opened: the old straight wall stuck to the cheeks disappears
 for(let x=CX-62;x<=CX+62;x++){const X=Math.abs(x-CX);if(X<30)continue;for(let z=FZ;z<FZ+32;z++){if(cir(x,z)>1.62+vn(z/5,X/5,89)*.12)continue;let bas=0;for(let y=GY+1;y<Y1-2;y++)if(z>FZ+PR(x,y)+(vn(z/6,y/6,88)-.5)*3+sm((X-46)/17)**1.4*(26+(y-GY)*.12)*(X>59||y>GY+3?1:.6)+(X>46?(vn(x/3,y/4+z/5,87)-.5)*5:0)){if(at(x,y,z))air(x,y,z);if(y<GY+3)bas=1}if(bas)for(let y=GY-1;y<=GY;y++)put(x,y,z,'rift_water',{level:0})}}
 // mountain behind and above
 for(let x=CX-66;x<=CX+66;x++)for(let z=FZ-46;z<FZ+34;z++){if(x<X0||x>=X1)continue;const c=Math.min(Y1-2,Math.round(Math.max(cime(x,z)-sm((Math.abs(x-CX)-34+vn(z/9,x/9,78)*9)/30)*74-sm((FZ-26-z)/22)*40,0)));const X=Math.abs(x-CX);
  for(let y=GY-2;y<=c;y++){if(z<FZ-1){if(y>140&&!at(x,y,z)||/dirt|grass/.test(at(x,y,z)||'')&&y<c-1)put(x,y,z,roc(x,y,z))}else if(X<64&&z<=FZ+PR(x,y)&&!at(x,y,z))put(x,y,z,roc(x,y,z))}}
 { // shoulders, arms, forearms: the giant comes out of the mountain up to the chin
  const seg=(p,q,ra,rb)=>{const n=26;for(let k=0;k<=n;k++){const t=k/n,cx=p[0]+(q[0]-p[0])*t,cy=p[1]+(q[1]-p[1])*t,cz=p[2]+(q[2]-p[2])*t,R=ra+(rb-ra)*t;for(let i=-Math.ceil(R);i<=R;i++)for(let j=-Math.ceil(R);j<=R;j++)for(let l=-Math.ceil(R);l<=R;l++)if(Math.hypot(i,j,l)<=R+(vn((cx+i)/4,(cy+j)/4+l*.2,90)-.5)*(ra>9?3.4:.8)+(ra>9?(vn((cx+i)/9,(cy+j)/9,84)-.5)*4:0))for(const e of[-1,1]){const x=Math.round(CX+e*cx)+i,y=Math.round(cy)+j,z=Math.round(cz)+l;if(Math.abs(x-CX)>10&&y>=GY-1&&!VIS.has(vk(x,y,z))){put(x,y,z,k%26==9&&ra<9&&Math.hypot(i,j,l)>R-1.6?'rift_slate':PEAUX(x,y,z));BR.add(vk(x,y,z))}}}};
  seg([27,121,FZ-5],[41,118,FZ+1],14,12);seg([41,117,FZ+1],[45,104,FZ+11],11.4,7.5);seg([45,102,FZ+12],[24,99,FZ+14],7,4.6);
  for(const e of[-1,1])for(const[cx,w]of[[29,1]])for(let y=GY-1;y<GY+16;y++)for(let z=FZ+2;z<FZ+30;z++)for(let i=0;i<=w;i++){const x=CX+e*(cx+i);if(at(x,y,z)&&BR.has(vk(x,y,z))&&(!at(x,y+1,z)||!at(x,y,z+1)))put(x,y,z,LA)}
 }
 // walls of the cirque in tiers
 for(let x=X0+1;x<X1-1;x++)for(let z=FZ+9;z<268;z++){const X=Math.abs(x-CX),c=cir(x,z);if(c>1.12||c<.6||gd(x,z)[0]<10||z>246)continue;const dx=x-CX,dz=(z-226)*1.2,dl=Math.hypot(dx,dz)||1,ox=Math.round(x+dx/dl*7),oz=Math.round(z+dz/dl*7);let cap=GY+50;while(cap>GY&&!/stone|dirt|grass_block|slate/.test(at(ox,cap,oz)||''))cap--;cap-=2+vn(x/4,z/4,85)*5;for(let y=GY-1;y<Math.min(cap,GY+44);y++){if(at(x,y,z)&&!/water/.test(at(x,y,z)))continue;const k=Math.floor((y+vn(x/9,z/9,80)*9-GY)/9);const lim=.8+k*.055+(vn(x/5+z/5,y/5,81)-.5)*.14;if(c>lim&&!(X>=XC-3&&X<=XC+3&&z<FZ+24)&&y<150&&(X>30||z>228)&&!(z<FZ+34&&X<62)&&c>1.0-(z-FZ-34)*.02)put(x,y,z,roc(x,y,z))}}
 // scree: fallen blocks at the foot, including a shard of the headdress
 for(let k=0;k<70;k++){const e=r()<.5?-1:1,an=r()*1.9-.35,R=.74+r()*.22,x=Math.round(CX+e*Math.cos(an)*36*R),z=Math.round(226+Math.sin(an)*-29*R*(r()<.7?1:-.8));if(Math.abs(x-CX)<11||z<FZ+20&&Math.abs(x-CX)<31||z>250||gd(x,z)[0]<9)continue;const q=r()<.2?2.6:r()<.5?1.6:.9;for(let i=-3;i<=3;i++)for(let j=-2;j<=3;j++)for(let l=-3;l<=3;l++)if(Math.hypot(i,j*1.2,l)<q+r()*.4)put(x+i,GY+j,z+l,k%3?'rift_slate':roc(x,GY,z))}
 for(let x=X0+1;x<X1-1;x++)for(let z=FZ-50;z<256;z++)for(let y=GY+1;y<Y1-2;y++){const q=at(x,y,z);if(!q||VIS.has(vk(x,y,z))||BR.has(vk(x,y,z))||!/riftstone$|abyss_stone|_ore|rift_dirt|rift_slate$/.test(q))continue;if(/dirt/.test(q)&&(!at(x,y+1,z)||!at(x,y+2,z)))continue;if(!at(x,y,z+1)||!at(x+1,y,z)||!at(x-1,y,z)||!at(x,y+1,z))if(z>=FZ-1||y>140)put(x,y,z,roc(x,y,z))}
 // earth, grass, trees on each ledge
 const arbre=(x,y,z,h,q)=>{for(let k=0;k<h;k++)put(x,y+k,z,q+'_log',{axis:'y'});const R=2+(h>5?1:0);for(let i=-R;i<=R;i++)for(let j=-2;j<=2;j++)for(let l=-R;l<=R;l++)if(Math.hypot(i,j*1.5,l)<R+.2+r()*.6-.3&&!at(x+i,y+h+j-1,z+l))put(x+i,y+h+j-1,z+l,q+'_leaves')};
 const pied=[];
 for(let x=X0+2;x<X1-2;x++)for(let z=FZ-48;z<270;z++){const X=Math.abs(x-CX),front=z>=FZ-1;let vu=0;for(let y=Y1-3;y>GY;y--){const q=at(x,y,z);if(q){if(!vu&&/riftstone$|rift_slate$|cobbled_rift|mossy_rift|dirt|grass_block/.test(q)){const nu=vn(x/5,z/5+y*.1,82);const pente=!at(x,y-2,z+1)&&!at(x,y-3,z+1);
   const tete=VIS.has(vk(x,y,z))||BR.has(vk(x,y,z))&&(y<112||r()<.75)||X<30&&z<=FZ+24&&y<ht(X)+1&&y>GY+6||X<31&&z>FZ&&z<FZ+29&&y<=GY+7;
   if(!tete&&nu>(y>150?.3:.4)&&!(pente&&r()<.5)){put(x,y,z,'rift_grass_block');if(/stone|slate/.test(at(x,y-1,z)||''))put(x,y-1,z,'rift_dirt');const w=r();if(w<.13)put(x,y+1,z,w<.02?'golden_reef_flower':'rift_short_grass');if(y>GY+5&&!pente)pied.push([x,y,z])}else if(!tete&&r()<.35)put(x,y,z,'mossy_riftstone')}vu=1}else vu=0}}
 const pl=[];for(let k=0;k<5000&&pl.length<62;k++){const[x,y,z]=pick(pied);if(pl.some(p=>Math.hypot(p[0]-x,p[1]-y,p[2]-z)<6.5)||Math.abs(Math.abs(x-CX)-XC)<5&&y<150&&z<FZ+20||x<X0+5||x>X1-5)continue;let ok=1;for(let j=2;j<8;j++)if(at(x,y+j,z)||at(x+1,y+j,z)||at(x-1,y+j,z))ok=0;if(!ok)continue;pl.push([x,y,z]);const f=z>FZ-2&&y<150;arbre(x,y+1,z,f?3+(r()*2|0):5+(r()*4|0),vn(x/18,z/18,83)>.45?'rift':'dusk')}
 // roots and ivy hanging down over the headdress and the wall
 for(let k=0;k<9000;k++){const x=CX-46+(r()*93|0),y=GY+8+(r()*90|0);let z=FZ+30;while(z>FZ-20&&!at(x,y,z))z--;if(!/stone|slate|brick|dirt/.test(at(x,y,z)||'')||at(x,y,z+1))continue;const X=Math.abs(x-CX);if(VIS.has(vk(x,y,z)))continue;if(vn(x/5,y/9,84)<.6)continue;for(let q=0;q<2+r()*8;q++)if(!at(x,y-q,z+1)&&/stone|slate|brick|dirt/.test(at(x,y-q,z)||''))put(x,y-q,z+1,'rift_ivy',{north:true})}
 // cascades in their ravine
 for(const e of[-1,1])for(let w=-1;w<=1;w++){const x=CX+e*XC+w,top=e<0?141:133;for(let y=GY+1;y<top+9;y++)for(let z=FZ+ZC;z<FZ+ZC+9;z++)if(!/leaves/.test(at(x,y,z)||'')||1)air(x,y,z);for(let y=top+1;y<top+7-Math.abs(w);y++)for(let z=FZ+3;z<FZ+ZC;z++)air(x,y,z);for(let z=FZ+3;z<FZ+ZC;z++){put(x,top-1,z,'riftstone');put(x,top,z,'rift_water',{level:0})}for(let y=GY-1;y<=top;y++){put(x,y,FZ+ZC,'rift_water',{level:8});if(!at(x,y,FZ+ZC-1))put(x,y,FZ+ZC-1,'riftstone')}
  if(w==1)for(let z=FZ+2;z<FZ+ZC;z++)for(const b of z==FZ+2?[-2,-1,0,1,2]:[-2,2])for(let y=top;y>top-14;y--){const q=at(CX+e*XC+b,y,z);if(q&&!/water|leaves|grass$|flower|ivy|roots|fern/.test(q))break;put(CX+e*XC+b,y,z,y==top?['mossy_riftstone','riftstone','cobbled_riftstone']:'riftstone')} // banks: the water falls only at the front
  for(let i=-1;i<=1;i++)for(let z=FZ+ZC;z<FZ+ZC+13;z++){const X=x+i-e*Math.max(0,(z-FZ-ZC-7)>>1);put(X,GY,z,'rift_water',{level:0});for(let y=GY+1;y<GY+6;y++)if(z>FZ+ZC)air(X,y,z)}}
 for(const k of VIS)sacres.add(k);for(const k of BR)sacres.add(k);
}
return{gorge:pts,sacres,bras,sol}};
