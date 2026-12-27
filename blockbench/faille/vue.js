// node vue.js <style> <vue> [o] [q] [t] [kind]
const R=require('./rendu.js'),{plaine}=require('./monde.js'),{Fx,S,U}=require('./fx.js'),ST=require('./styles.js'),fs=require('fs');
const DAY={sky:[[82,132,226],[186,214,246],[170,200,226]],cloud:[90,80,60],skyC:[1,.98,.94],fog:760},NIGHT={sky:[[8,10,26],[26,32,60],[12,14,30]],cloud:[14,16,24],skyC:[.17,.2,.36],fog:760,amb:.03};
const C=[150,64,160],BIG={C,w:26,h:58,cell:.22,res:260};let P;
function player(at,yaw){const c=Math.cos(yaw),s=Math.sin(yaw),q=[];const box=(x0,y0,z0,x1,y1,z1,col)=>{const T={w:1,h:1,d:new Uint8Array([...col,255])};T.mips=[T];const F={n:[[x1,y1,z0],[x0,y1,z0],[x0,y0,z0],[x1,y0,z0],.8],s:[[x0,y1,z1],[x1,y1,z1],[x1,y0,z1],[x0,y0,z1],.8],e:[[x1,y1,z1],[x1,y1,z0],[x1,y0,z0],[x1,y0,z1],.62],w:[[x0,y1,z0],[x0,y1,z1],[x0,y0,z1],[x0,y0,z0],.62],u:[[x0,y1,z0],[x1,y1,z0],[x1,y1,z1],[x0,y1,z1],1]};for(const k in F){const f=F[k];q.push({P:f.slice(0,4).map(([x,y,z])=>[at[0]+(x*c-z*s)*.9/16,at[1]+y*.94/16,at[2]+(x*s+z*c)*.9/16]),U:[[0,0],[1,0],[1,1],[0,1]],T,L:[[1,0,1],[1,0,1],[1,0,1],[1,0,1]],sh:f[4],two:1})}};
 box(-4,0,-2,0,12,2,[58,54,140]);box(0,0,-2,4,12,2,[52,48,128]);box(-4,12,-2,4,24,2,[30,160,160]);box(-8,12,-2,-4,24,2,[176,124,96]);box(4,12,-2,8,24,2,[176,124,96]);box(-4,24,-4,4,30,4,[176,124,96]);box(-4.2,28,-4.2,4.2,32.4,4.2,[62,42,26]);return q}
function scene(view,o={}){P=P||plaine(300,{free:(x,z)=>Math.hypot(x-150,z-160)<14});const V={
 hero:{eye:[92,70,206],at:[139,63,163],fov:68,w:1500,h:900,ship:1},
 strip:{eye:[90,60,192],at:[150,64,160],fov:57,w:244,h:340},
 side:{eye:[132,62,240],at:[132,63,160],fov:52,w:560,h:400,ship:1},
 far:{eye:[20,34,296],at:[146,54,166],fov:42,w:560,h:400},
 back:{eye:[205,66,120],at:[150,64,160],fov:58,w:494,h:400},close:{eye:[146,60,158],at:[151,66,161],fov:70,w:494,h:400},graze:{eye:[149.2,58,118],at:[150.4,62,160],fov:70,w:494,h:400},
 small:{small:1,w:364,h:400,fov:52},
 night:{eye:[88,58,190],at:[150,62,160],fov:58,w:494,h:400},nether:{eye:[88,58,190],at:[150,62,160],fov:58,w:494,h:400},end:{eye:[88,58,190],at:[150,62,160],fov:58,w:494,h:400},
 comp:{eye:[88,58,190],at:[150,62,160],fov:50,w:300,h:420},anim:{eye:[92,58,196],at:[150,64,160],fov:54,w:250,h:340}}[view];
 let rift={...BIG,...o},ex=[];if(V.small){const x=150,z=160,y=P.top[z*P.N+x]+1;rift={C:[x,y+2.15,z],w:2.5,h:4,yaw:0,cell:1/26,res:150,...o};V.eye=[x-4.6,y+1.9,z+4.4];V.at=[x-.3,y+1.9,z+.1];ex=player([x-2.3,P.top[(z)*P.N+x-2]+1,z+.9],-Math.PI/2)}
 if(V.ship)ex=S.mv(S.turnQ(R.build(S.ship().g),0,[36,14,12]),[C[0]-(view=='side'?45:43),C[1]-1,C[2]]);
 // la proue regarde vers +x, la faille est face au vaisseau : normale vers -x
 rift.yaw=180;const SS=o.ss||2;const B=R.shoot([...P.quads,...ex],null,{...(o.night?NIGHT:DAY),...V,ss:SS,raw:1});return{B,rift,V}}
function clone(B){return{...B,im:B.im.slice(),zb:B.zb.slice()}}
function out(B){const w=B.W/B.SS,h=B.H/B.SS,s=B.SS,o=new Uint8Array(w*h*3),n=s*s;for(let y=0;y<h;y++)for(let x=0;x<w;x++)for(let c=0;c<3;c++){let v=0;for(let j=0;j<s;j++)for(let i=0;i<s;i++)v+=Math.min(255,Math.max(0,B.im[((y*s+j)*B.W+x*s+i)*3+c]));o[(y*w+x)*3+c]=v/n}return{w,h,d:o}}
function draw(sc,style,o=1,q=0,t=3.2){const B=clone(sc.B),f=new Fx(B,sc.rift);ST[style](f,o,q,t);f.flush();return out(B)}
module.exports={scene,draw,out};
if(require.main===module){const[,,st,v,o=1,q=0,t=3.2,kind='rift',night=0]=process.argv;const sc=scene(v,{kind,night:+night});const I=draw(sc,st,+o,+q,+t);fs.writeFileSync(`v_${st}_${v}.png`,R.encode(I.w,I.h,I.d))}
