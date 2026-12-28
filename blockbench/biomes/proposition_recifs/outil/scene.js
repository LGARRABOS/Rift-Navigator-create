const R=require('./relief.js'),{Grid,build,shoot,tex,TX,decode}=require('./rendu.js'),{hash,noise,cl,sm}=R;const T='therift:';
// deversoirs : du rivage au bord de l'ile
function spill(s,ang){let P=[],st=0;for(let r=0;r<500;r++){const w=3*Math.sin(r/9),x=s.x+Math.cos(ang)*r-Math.sin(ang)*w,z=s.z+Math.sin(ang)*r+Math.cos(ang)*w,i=R.info(x,z);if(i.v<=-.012)break;if(i.t<.02||st)P.push([x,z]),st=1}return P}
const SPILL=[[R.SEAS[3],spill(R.SEAS[3],Math.atan2(-80,28))]];
function stream(x,z){let b=9,u=0,L=0;for(const[s,P]of SPILL)for(let i=0;i<P.length;i++){const d=Math.hypot(P[i][0]-x,P[i][1]-z);if(d<b){b=d;u=i/P.length;L=s.L-Math.floor(Math.max(0,u-.12)*7)}}return[b,L]}
const rn=mk=>{let s=mk>>>0;return()=>{s=(Math.imul(s,1664525)+1013904223)>>>0;return s/4294967296}};
function world(ox,oz,w,d,y0,h,o={}){const g=new Grid(w,h,d),H=new Int16Array(w*d),W=new Int16Array(w*d),I=[];
 const S=(x,y,z,n,p)=>g.set(x-ox,y-y0,z-oz,n&&T+n,p),A=(x,y,z)=>{const n=g.name(x-ox,y-y0,z-oz);return n?n.slice(8):null};
 const soft=n=>!n||/water|kelp|coral$|anemone|sponge|grass|flower|carpet/.test(n);
 for(let z=oz;z<oz+d;z++)for(let x=ox;x<ox+w;x++){const i=R.info(x,z);I.push(i);const k=(z-oz)*w+x-ox;if(i.v<=0){H[k]=-99;W[k]=-99;
   continue}
  let t=Math.floor(i.h),wl=i.t>=0?i.L:-99;const[sd,sL]=stream(x,z);let bank=0;if(i.t<.03&&sd<9){if(sd<2.7){t=sL-1;wl=sL}else if(sd<5){t=Math.max(Math.min(t,sL+2),sL+1);bank=1}else if(t>sL+2)t=Math.round(sL+2+(t-sL-2)*(sd-5)/4)}
  H[k]=t;W[k]=wl;const bot=Math.floor(R.bottom(x,z,i.v,t));const wet=i.t>=0,sh=i.t>-.27,gr=noise(x,z,30,66)>.45,rocky=bank;
  for(let y=Math.max(y0,bot);y<=t;y++){const D=t-y;let n;if(wet)n=D<3?(i.dep>19&&noise(x,z,9,67)>-.2?'riftstone':gr?'shell_gravel':'reef_sand'):D<6?'reef_sandstone':'riftstone';else if(rocky)n=D<1&&hash(x,z,5)>.4?'golden_moss_block':'mossy_riftstone';else if(sh||i.ch>.35)n=D<3?(gr?'shell_gravel':'reef_sand'):D<7?'reef_sandstone':'riftstone';else n=D<1?'golden_moss_block':D<3?'rift_dirt':D<5?'reef_sand':D<8?'reef_sandstone':'riftstone';
   if(n=='riftstone'&&noise(x+y*.7,z-y*.4,11,68)>.25)n='mossy_riftstone';S(x,y,z,n,{axis:'y'})}
  for(let y=t+1;y<=wl;y++)S(x,y,z,'rift_water',{level:0})}
 const at=(x,z)=>{const a=x-ox,b=z-oz;return a<0||b<0||a>=w||b>=d?null:[H[b*w+a],W[b*w+a],I[b*w+a]]};
 // chutes dans le vide
 for(const[,P]of SPILL){const e=P[P.length-1];for(let a=-4;a<=4;a++)for(let b=-4;b<=4;b++){const x=Math.round(e[0])+a,z=Math.round(e[1])+b,c=at(x,z);if(!c||c[0]!=-99||stream(x,z)[0]>2.9)continue;let nb=0;for(const[p,q]of[[1,0],[-1,0],[0,1],[0,-1]]){const n=at(x+p,z+q);if(n&&n[0]>-99&&n[1]>-99)nb=n[1]}if(!nb)continue;for(let y=y0;y<=nb-0;y++)if(soft(A(x,y,z)))S(x,y,z,'rift_water',{level:8})}}
 // petites flaques de maree
 for(let i=Math.floor(ox/30)-1;i<=(ox+w)/30;i++)for(let j=Math.floor(oz/30)-1;j<=(oz+d)/30;j++)if(hash(i,j,130)<.5){const px=i*30+hash(i,j,131)*30,pz=j*30+hash(i,j,132)*30,r=2.5+hash(i,j,133)*3.5;let m=999,ok=1;const cs=[];for(let a=-8;a<=8;a++)for(let b=-8;b<=8;b++){const x=Math.round(px)+a,z=Math.round(pz)+b,q=Math.hypot(a,b)+1.4*noise(x,z,5,134);const c=at(x,z);if(q<r+1.6){if(!c||c[0]<0||c[1]>-99||c[2].v<.05){ok=0;continue}m=Math.min(m,c[0]);if(q<r)cs.push([x,z,q])}}if(!ok||!cs.length)continue;
  for(const[x,z,q]of cs){const c=at(x,z),dp=q<r-1.6?2:1;for(let y=m-dp+1;y<=c[0];y++)S(x,y,z,null);S(x,m-dp,z,q<r-1?'shell_gravel':'reef_sand');for(let y=m-dp+1;y<=m;y++)S(x,y,z,'rift_water',{level:0});const k=(z-oz)*w+x-ox;H[k]=m-dp;W[k]=m;if(q<r-1.6&&hash(x,z,135)<.25)S(x,m-dp+1,z,['rose_coral','sea_anemone','turquoise_coral'][hash(x,z,136)*3|0])}}
 // coraux batis
 const G=22;for(let i=Math.floor(ox/G)-1;i<=(ox+w)/G+1;i++)for(let j=Math.floor(oz/G)-1;j<=(oz+d)/G+1;j++){const px=Math.round(i*G+4+hash(i,j,92)*14),pz=Math.round(j*G+4+hash(i,j,93)*14),I0=R.info(px,pz);if(o.no&&o.no(px,pz))continue;if(I0.v<.07||(I0.dep>17&&hash(i,j,98)<.5))continue;const near=I0.t>-.75;if(hash(i,j,91)>(near?.74:.36)||stream(px,pz)[0]<8)continue;if(noise(px,pz,95,90)<-.35&&!near)continue;
  const r=rn(hash(i,j,99)*4e9),live=I0.t>-.6,col=live?['rose','amber','turquoise'][r()*3|0]:'bleached',B=col+'_coral_block',P=col+'_coral',base=Math.floor(I0.h),ty=r();let maxY=I0.t>=0?(r()<.25?I0.L+4:I0.L-1):999;
  const put=(x,y,z)=>{x=Math.round(x);y=Math.round(y);z=Math.round(z);if(y<=maxY&&soft(A(x,y,z))&&at(x,z)&&at(x,z)[0]>0)S(x,y,z,B)};
  const disc=(cx,y,cz,q)=>{for(let a=-Math.ceil(q);a<=q+1;a++)for(let b=-Math.ceil(q);b<=q+1;b++)if(Math.hypot(a,b)<=q*(1+.13*noise(cx+a,cz+b,3,140)))put(cx+a,y,cz+b)};
  if(ty<.3){const n=1+r()*3|0,ht=4+r()*9*(1+(I0.dep>8?.8:0));let cx=px,cz=pz;for(let y=-2;y<=ht;y++)disc(cx,base+y,cz,1.1+Math.max(0,1.4-y*.4));for(let k=0;k<n;k++){const y=ht-k*3.5,q=3.2+r()*3.6-k*.3;disc(px+(r()-.5)*3,base+y,pz+(r()-.5)*3,q);disc(px,base+y-1,pz,q*.45)}}
  else if(ty<.55){const q=2.5+r()*3.4;for(let a=-7;a<=7;a++)for(let b=-7;b<=7;b++)for(let y=-3;y<=7;y++)if(Math.hypot(a,y*1.15,b)<q*(1+.12*noise(px+a,pz+b+y,3,141)))put(px+a,base+y+.4,pz+b)}
  else if(ty<.8){const n=4+r()*4|0;for(let k=0;k<n;k++){const an=k/n*6.28+r(),L=4+r()*7;let x=px,z=pz,y=base-1;for(let q=0;q<L*2;q++){put(x,y,z);if(q<5)put(x+1,y,z);y+=.5+(q/L)*.12;x+=Math.cos(an)*.34;z+=Math.sin(an)*.34;if(q>L&&q%3==0)put(x+Math.cos(an+1.5),y,z+Math.sin(an+1.5))}}}
  else{const ht=8+r()*(live?11:16);for(let y=-2;y<=ht;y++){const f=y/ht;disc(px+1.6*Math.sin(y/3.4),base+y,pz+1.6*Math.cos(y/4),(1.4+1.9*(1-f))*(1+.35*Math.sin(y*1.3)))}}
  // brins poses sur le massif et autour
  for(let a=-9;a<=9;a++)for(let b=-9;b<=9;b++){const x=px+a,z=pz+b,c=at(x,z);if(!c||c[0]<0)continue;for(let y=c[0]+24;y>c[0];y--){const u=A(x,y-1,z);if(u==B){if(soft(A(x,y,z))&&hash(x*3+y,z,142)<.3)S(x,y,z,!live?(hash(x,z,143)<.75?'golden_moss_carpet':P):hash(x,z,143)<.7?P:c[1]>-99?'sea_anemone':P);break}}}}
 // plantes
 for(let z=oz;z<oz+d;z++)for(let x=ox;x<ox+w;x++){const c=at(x,z),[t,wl,i]=c;if(t<0)continue;const a=A(x,t+1,z),q=hash(x,z,150);if(a&&a!='rift_water')continue;if(stream(x,z)[0]<3)continue;
  if(wl>-99){if(i.t<0)continue;const dp=wl-t;const f=noise(x,z,26,151);if(dp>4&&f>.06&&q<.1){const top=Math.min(wl-1,t+3+Math.floor(hash(x,z,152)*dp));for(let y=t+1;y<=top;y++){const n=A(x,y,z);if(n&&n!='rift_water')break;S(x,y,z,y==top?'rift_kelp_top':(y-t)%5==4?'rift_kelp_bulb':'rift_kelp')}}
   else if(q<.05&&dp>1)S(x,t+1,z,['rose_coral','amber_coral','turquoise_coral','tube_sponge','sea_anemone'][hash(x,z,153)*5|0])}
  else if(i.t>-.27||i.ch>.35){if(q<.02)S(x,t+1,z,['bleached_coral','rose_coral','tube_sponge'][hash(x,z,155)*3|0])}
  else{if(q<.2)S(x,t+1,z,'golden_grass');else if(q<.235)S(x,t+1,z,['golden_reef_flower','blue_reef_flower','golden_lantern_flower'][hash(x,z,154)*3|0]);else if(q<.29)S(x,t+1,z,'golden_moss_carpet')}}
 // arbres : la meme densite moyenne qu'aujourd'hui, en bosquets, jamais sur le sable
 for(let i=Math.floor(ox/7);i<=(ox+w)/7;i++)for(let j=Math.floor(oz/7);j<=(oz+d)/7;j++){const x=i*7+Math.floor(hash(i,j,121)*6),z=j*7+Math.floor(hash(i,j,122)*6);if(!R.tree(i,j,x,z)||o.no&&o.no(x,z)||stream(x,z)[0]<9)continue;const c=at(x,z);if(!c||c[0]<0||c[1]>-99||A(x,c[0],z)!='golden_moss_block'||/coral_block/.test(A(x,c[0]+2,z)||''))continue;const t=c[0],e=hash(i,j,126)<.5?'rift':'mist',ht=5+hash(i,j,127)*4|0;for(let y=1;y<=ht;y++)S(x,t+y,z,e+'_log',{axis:'y'});for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++)for(let y=-2;y<=2;y++)if(Math.hypot(a,y*1.2,b)<2.7+hash(x+a,z+b+y,128)*.6&&(a||b||y>0)&&soft(A(x+a,t+ht+y,z+b)))S(x+a,t+ht+y,z+b,e+'_leaves',{})}
 return{g,at,S,A,H,W,I,y0,ox,oz}}
// monde d'aujourd'hui, pour comparer
function worldOld(ox,oz,w,d,y0,h){const g=new Grid(w,h,d);const S=(x,y,z,n,p)=>g.set(x-ox,y-y0,z-oz,n&&T+n,p);const H=(x,z)=>Math.floor(R.old(x,z));
 for(let z=oz;z<oz+d;z++)for(let x=ox;x<ox+w;x++){const v=R.val(x,z);if(v<=0)continue;const t=H(x,z),st=Math.max(Math.abs(t-H(x+1,z)),Math.abs(t-H(x-1,z)),Math.abs(t-H(x,z+1)),Math.abs(t-H(x,z-1)));for(let y=Math.max(y0,Math.floor(R.bottom(x,z,v,t)));y<=t;y++)S(x,y,z,t-y>3||st>2?(noise(x+y*.7,z-y*.4,11,68)>0?'mossy_riftstone':'riftstone'):t==y?'golden_moss_block':'rift_dirt',{axis:'y'});
  const q=hash(x,z,150);if(st<=2){if(q<.3)S(x,t+1,z,'golden_grass');else if(q<.33)S(x,t+1,z,['golden_reef_flower','blue_reef_flower','golden_lantern_flower'][hash(x,z,154)*3|0]);else if(q<.42)S(x,t+1,z,'golden_moss_carpet')}}
 for(let i=Math.floor(ox/7);i<=(ox+w)/7;i++)for(let j=Math.floor(oz/7);j<=(oz+d)/7;j++)if(hash(i,j,120)<.13){const x=i*7+Math.floor(hash(i,j,121)*6),z=j*7+Math.floor(hash(i,j,122)*6);if(R.val(x,z)<.03)continue;const t=H(x,z),e=hash(i,j,126)<.5?'rift':'mist',ht=5+hash(i,j,127)*4|0;for(let y=1;y<=ht;y++)S(x,t+y,z,e+'_log',{axis:'y'});for(let a=-3;a<=3;a++)for(let b=-3;b<=3;b++)for(let y=-2;y<=2;y++)if(Math.hypot(a,y*1.2,b)<2.7+hash(x+a,z+b+y,128)*.6&&(a||b||y>0))S(x+a,t+ht+y,z+b,e+'_leaves',{})}
 return{g,H}}
module.exports={world,worldOld,stream,SPILL,R,build,shoot,Grid,tex,TX,decode,T};
