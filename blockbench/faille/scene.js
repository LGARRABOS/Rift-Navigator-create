const fs=require('fs'),{Grid,build,shoot}=require('./rendu.js'),{mob}=require('./mob.js'),{Kit}=require('./kit.js');const T='therift:';
const BB=(require('os').homedir()+'/Desktop/Rift-Navigator-create/blockbench/creatures/');
function kit(w,h,d,seed){const k=Object.create(Kit.prototype);k.g=new Grid(w,h,d);k.s=seed;k.top=new Int16Array(w*d).fill(-1);return k}
const ST={nether:{top:'minecraft:crimson_nylium',dirt:'minecraft:netherrack',st:'minecraft:netherrack',pl:['minecraft:crimson_roots'],tr:['rift'],hang:null},end:{top:'minecraft:end_stone',dirt:'minecraft:end_stone',st:'minecraft:end_stone',pl:['minecraft:air'],tr:['rift'],hang:null},isles:{top:'rift_grass_block',dirt:'rift_dirt',st:'riftstone',pl:['rift_short_grass','rift_short_grass','rift_short_grass','golden_reef_flower','blue_reef_flower'],tr:['rift','rift','mist','dusk'],hang:'hanging_roots_plant'},
 reef:{top:'golden_moss_block',dirt:'rift_dirt',st:'mossy_riftstone',pl:['golden_grass','golden_grass','blue_reef_flower','golden_lantern_flower'],tr:['rift','mist'],hang:'hanging_roots_plant'},
 crystal:{top:'crystal_sand',dirt:'crystal_sandstone',st:'pink_banded_stone',pl:['crystal_sprouts'],tr:['crystal'],hang:null}};
// drop-shaped island: R radius, H thickness
function isle(o){const{R,H,seed,st='isles',trees=3,ax=1,az=1,hill=3,arch}=o,S=ST[st],M=Math.ceil(R*Math.max(ax,az)*1.3)+6,w=M*2+1,k=kit(w,H+hill+46,w,seed),g=k.g,Y=H+4;k.Y=Y;k.M=M;
 for(let x=0;x<w;x++)for(let z=0;z<w;z++){const a=(x-M)/ax,b=(z-M)/az,r=Math.hypot(a,b)/(R*(.78+.44*k.vn(x/7+seed,z/7+3)));if(r>=1)continue;const t=Math.round(Y+hill*(k.vn(x/9+50,z/9+seed)*1.6-.5)*(1-r*r));const e=1-r;const dep=H*(Math.pow(e,.75)*(.55+.75*k.vn(x/4.5+9,z/4.5+seed*2)))+1.5;k.top[z*w+x]=t;
  for(let y=Math.max(1,Math.round(t-dep));y<=t;y++){const D=t-y;let n=D<1?S.top:D<3?S.dirt:!/minecraft/.test(S.st)&&k.vn(x/5+y/6,z/5-y/7+20)>.68?(st=='crystal'?'mauve_banded_stone':k.vn(x/3,y/3)>.5?'cobbled_riftstone':'mossy_riftstone'):S.st;k.put(x,y,z,n,n=='rift_grass_block'?{snowy:false}:{axis:'y'})}
  if(k.ch(.33)&&st!='end')k.soft(x,t+1,z,k.pick(S.pl),{half:'lower'});
  if(S.hang&&k.ch(.16)){const y0=Math.max(1,Math.round(t-dep));for(let q=1;q<=k.ri(1,4)&&y0-q>0;q++)k.put(x,y0-q,z,S.hang)}}
 for(let i=0;i<(/nether|end/.test(st)?0:trees);i++)for(let q=0;q<30;q++){const a=k.r()*6.28,r=Math.sqrt(k.r())*R*.72,x=Math.round(M+Math.cos(a)*r*ax),z=Math.round(M+Math.sin(a)*r*az);if(k.gy(x,z)<0||k.is(x,k.gy(x,z)+3,z))continue;const kd=k.pick(S.tr);const h=k.ri(...(o.th||[5,8]));k.tree(x,z,kd,h,o.tr||k.ri(2,3),{hang:kd=='rift'?.1:0});break}
 if(o.crystals)for(let i=0;i<o.crystals;i++){const a=k.r()*6.28,r=k.r()*R*.7,x=Math.round(M+Math.cos(a)*r*ax),z=Math.round(M+Math.sin(a)*r*az),y=k.gy(x,z);if(y<0)continue;const h=k.ri(3,8);for(let q=0;q<h;q++){k.put(x,y+q,z,'rift_crystal_block');if(q<h*.55)for(const[a,b]of[[1,0],[0,1],[-1,0]])if(k.ch(.75))k.put(x+a,y+q,z+b,'rift_crystal_block')}}
 return k}
// airship, bow towards +x
function ship(){const L=74,k=kit(L,34,25,5),C=12,X=33,A=26,Yc=21,Ry=7.6,Rz=7.6;const c=(x)=>{const s=(x-X)/A;return Math.abs(s)>=1?0:Math.pow(1-Math.abs(s)**2.3,.62)};
 for(let x=0;x<L;x++){const R=c(x);if(!R)continue;for(let y=0;y<34;y++)for(let z=0;z<25;z++){const q=Math.hypot((y-Yc)/(Ry*R),(z-C)/(Rz*R));if(q>1)continue;const inn=(a,b,d)=>{const r=c(a);return r&&Math.hypot((b-Yc)/(Ry*r),(d-C)/(Rz*r))<=1};if(inn(x+1,y,z)&&inn(x-1,y,z)&&inn(x,y+1,z)&&inn(x,y-1,z)&&inn(x,y,z+1)&&inn(x,y,z-1))continue;
   const s=(x-X)/A,rib=(x-X+60)%9==0;k.put(x,y,z,Math.abs(s)>.9?'create:brass_block':rib?'brass_hull_plating':Math.abs(y-Yc)<=1?'create:purple_sail'.replace('create:purple_sail','minecraft:purple_wool'):'airship_canvas')}}
 // fins
 for(let i=0;i<11;i++)for(let j=0;j<=8-Math.max(0,i-5)*1;j++){const x=X-A+i-3,h=j+3;if(h>10+ (i<6?1:0)||i+2<j-2)continue;for(const[a,b]of[[h,0],[-h,0],[0,h],[0,-h]]){const y=Yc+a,z=C+b;if(!k.is(x,y,z))k.put(x,y,z,i==0||j>=8-Math.max(0,i-5)?'create:brass_block':'minecraft:purple_wool')}}
 // gondola
 const x0=20,x1=48,yb=6;for(let x=x0;x<=x1;x++){const hw=x>x1-5?Math.max(0,x1-x):x<x0+2?2:3;for(let z=C-hw;z<=C+hw;z++){const e=Math.abs(z-C)==hw||x==x0||x==x1;k.put(x,yb,z,'rift_planks');if(Math.abs(z-C)<hw)k.put(x,yb-1,z,'dusk_planks');if(e){k.put(x,yb+1,z,'dusk_planks');k.put(x,yb+2,z,x<44&&x>26?'dusk_log':'dusk_fence',{axis:'x',north:hw==3?false:true,south:false,east:true,west:true})}}}
 for(let x=26;x<=42;x++)for(let y=yb+2;y<=yb+5;y++)for(const z of[C-3,C+3])k.put(x,y,z,y==yb+5?'brass_hull_plating':y==yb+2?'rift_planks':(x-26)%4==0?'dusk_log':'rift_glass',{axis:'y'});for(let x=26;x<=42;x++)for(let z=C-3;z<=C+3;z++)k.put(x,yb+6,z,'dusk_planks');for(const x of[26,42])for(let z=C-2;z<=C+2;z++)for(let y=yb+1;y<=yb+5;y++)if(!(z==C&&y<yb+4))k.put(x,y,z,'rift_planks');
 for(const x of[29,34,39]){k.lan(x,yb+5,C,true);k.put(x,yb+3,C-2,'rift_lamp',{lit:true});k.put(x,yb+3,C+2,'rift_lamp',{lit:true})}
 for(const x of[22,30,38,46])for(const z of[C-2,C+2])for(let y=yb+3;y<Yc;y++){if(k.is(x,y,z))continue;k.put(x,y,z,'minecraft:chain',{axis:'y'})}
 k.put(x1+1,yb+1,C,'rift_emitter_t2',{facing:'east'});k.lan(x1-1,yb+3,C);k.lan(x0,yb+3,C-2);k.lan(x0,yb+3,C+2);
 // engines and propellers
 for(const s of[-1,1]){const z=C+s*6;for(let x=22;x<=27;x++)k.put(x,yb+2,z,'create:brass_casing');k.put(24,yb+2,C+s*4,'dusk_log',{axis:'z'});k.put(24,yb+2,C+s*5,'dusk_log',{axis:'z'});for(let q=-3;q<=3;q++){k.put(21,yb+2+q,z,q?'dusk_planks':'create:brass_block')}}
 return k}
const turnQ=(Q,yaw,piv)=>{const a=yaw*Math.PI/180,c=Math.cos(a),s=Math.sin(a);return Q.map(q=>({...q,P:q.P.map(p=>{const x=p[0]-piv[0],z=p[2]-piv[2];return[x*c+z*s,p[1]-piv[1],-x*s+z*c]})}))};
const mv=(Q,d)=>Q.map(q=>({...q,P:q.P.map(p=>p.map((v,i)=>v+d[i]))}));
// places an object on the screen: u,v as a fraction (-1..1) and depth
const FOV=50,A0=16/9,TH=Math.tan(FOV*Math.PI/360);const pos=(u,v,z)=>[u*z*TH*A0,v*z*TH,-z];
const put=(k,yaw,u,v,z,pv)=>{const g=k.g;return mv(turnQ(build(g),yaw,pv||[k.M+.5,k.Y,k.M+.5]),pos(u,v,z))};
const cam=(Q,o={})=>shoot(Q,null,{eye:[0,0,0],at:[0,0,-1],fov:FOV,w:1920,h:1080,layer:1,fog:600,...o});
module.exports={kit,isle,ship,put,cam,mv,turnQ,pos,mob,BB,Grid,build,shoot,FOV};
