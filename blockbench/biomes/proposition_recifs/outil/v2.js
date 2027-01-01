const S=require('./scene.js');const{R,build,shoot}=S,{hash}=R;const{mob,player}=require('./mob.js'),ru=require('./ruines.js');const k=process.argv[2],D='mob/',CR=(require('os').homedir()+'/Desktop/Rift-Navigator-create/blockbench/creatures/');
const L=[1,0,1],U=[.62,.12,1];
const mk=(ox,oz,w,d,y0,h,o)=>{const W=S.world(ox,oz,w,d,y0,h,o);W.p=(x,y,z)=>[x-ox,y-y0,z-oz];W.top=(x,z)=>{const c=W.at(Math.floor(x),Math.floor(z));return c?c[0]+1:0};return W};
function rendu(W,Q,f,eye,at,o={}){if(o.before)o.before(W);const q=build(W.g);if(o.min)for(const a of q)a.L=a.L.map(l=>[Math.max(l[0],o.min),l[1],l[2]]);shoot(q,`out/${f}.png`,{eye:W.p(...eye),at:W.p(...at),w:1600,h:900,ss:2,fog:420,fov:65,quads:Q,...o})}
if(k=='shore'){const s=R.SEAS[3],W=mk(-10,-300,210,190,50,75);const Q=[];const M=(n,a,b,dy,yaw,l=L,sc=1)=>Q.push(...mob((n.includes('/')?n:D+n)+'.bbmodel',W.p(a,W.top(a,b)+dy,b),yaw,l,sc));
 const an=7*.785+.3,c=Math.cos(an),t=Math.sin(an);let r=0;while(R.info(s.x+c*r,s.z+t*r).t>-.12)r++;const e=[s.x+c*r,0,s.z+t*r];e[1]=W.top(e[0],e[2])+5.6;const a=[s.x+c*r*.2+t*22,99,s.z+t*r*.2-c*22];const n=Math.hypot(a[0]-e[0],a[2]-e[2]),f=(a[0]-e[0])/n,g=(a[2]-e[2])/n;
 const land=(d,lat,rad=1)=>{for(let q=lat;q<40;q+=.5){const x=e[0]+f*d-g*q,z=e[2]+g*d+f*q;if([-rad,rad].every(o=>[-rad,rad].every(p=>{const w=W.at(Math.floor(x+o),Math.floor(z+p));return w&&w[1]==-99&&!/coral_block/.test(W.A(Math.floor(x+o),w[0]+2,Math.floor(z+p))||'')})))return[x,z]}return[e[0],e[2]]};
 const yaw=Math.atan2(-f,-g)*180/Math.PI;const P=(nm,d,lat,dy,y,l,sc,rad)=>{const[x,z]=land(d,lat,rad);M(nm,x,z,dy,yaw+y,l,sc)};
 P('coralback_turtle',15,2.5,1,165,L,1,1.6);P('tide_grazer',9,3,0,120);P('tide_grazer',11.5,6.4,0,215);P('tide_grazer',20,7,0,150);P('mist_seahorse',23,5,.3,130);
 for(let i=0;i<20;i++){const d=12+hash(i,1,1)*10,q=-7+hash(i,2,1)*9;Q.push(...mob(D+'air_minnow.bbmodel',W.p(e[0]+f*d-g*q,s.L+4+hash(i,3,1)*4.5,e[2]+g*d+f*q),yaw+95+hash(i,4,1)*20,L));}
 const q0=Q.length;const x=e[0]+f*34+g*10,z=e[2]+g*34-f*10;Q.push(...mob(CR+'rift_ray.bbmodel',W.p(x,s.L+11,z),yaw+110,L,1.4));
 rendu(W,Q,'rive',e,a,{fov:66})}
if(k=='sea'){const s=R.SEAS[3];const W=mk(-10,-300,210,190,50,75);const Q=[];const c=[s.x-6,0,s.z+8];const F=(n,a,y,b,yaw,l=[.9,.1,1],sc=1,pi)=>Q.push(...mob((n.includes('/')?n:D+n)+'.bbmodel',W.p(a,y,b),yaw,l,sc,pi));
 const e=[s.x-34,s.L-5,s.z],a=[s.x,s.L-9.5,s.z+13];const dir=[a[0]-e[0],0,a[2]-e[2]],n=Math.hypot(dir[0],dir[2]);const f=dir[0]/n,g=dir[2]/n;const at=(d,r)=>[e[0]+f*d-g*r,e[2]+g*d+f*r];
 const pl=(nm,d,r,y,yaw,...o)=>{const[x,z]=at(d,r);F(nm,x,Math.max(W.top(x,z)+.2,s.L+y),z,yaw,...o)};
 pl('lantern_jelly',9,-4.6,-5.5,10);pl('lantern_jelly',14,-1.5,-3.8,40);pl('lantern_jelly',19,5,-5,0);pl('lantern_jelly',24,-7,-7,0);
 for(let i=0;i<13;i++)pl('reef_angelfish_'+(1+i%3),8+hash(i,1,2)*9,-1+hash(i,2,2)*7,-8.6+hash(i,3,2)*3.4,60+hash(i,4,2)*30);
 {const[x,z]=at(9.5,-1);F('rift_moray',x,W.top(x,z)+.4,z,70,[1,.1,1],1.2)}pl(CR+'rift_ray',24,3,-5.5,120,[.9,.1,1],1.3);
 rendu(W,Q,'sous_l_eau',e,a,{fog:75,fov:70,min:.78,sky:[[150,104,232],[92,66,176],[46,32,104]]})}
if(k=='wreck'){const cx=255,cz=-60;console.log(R.info(cx,cz).v,R.info(cx,cz).t);const W=mk(cx-70,cz-65,230,160,60,85,{no:(x,z)=>Math.abs(x-cx)<46&&z>cz-30&&z<cz+78});const G=(x,z)=>Math.floor(R.info(Math.round(x),Math.round(z)).h);
 const gy=G(cx,cz);for(let x=cx-29;x<cx+29;x++)for(let z=cz-14;z<cz+14;z++)for(let y=G(x,z)+1;y<gy+28;y++)W.S(x,y,z,null);
 ru.ship(W.S,cx,gy-1,cz,.28);ru.whale(W.S,cx+4,(x,z)=>G(x,z),cz+36,-.2);
 for(let x=cx-30;x<cx+30;x++)for(let z=cz-14;z<cz+14;z++){const g=G(x,z);W.S(x,g,z,Math.hypot((x-cx)/30,(z-cz)/13)<.8+.2*hash(x,z,7)?'reef_sand':'golden_moss_block')}
 const Q=[];const M=(n,a,b,dy,yaw,l=L,s=1)=>Q.push(...mob((n.includes('/')?n:D+n)+'.bbmodel',W.p(a,G(a,b)+1+dy,b),yaw,l,s));
 for(let i=0;i<22;i++)M('air_minnow',cx-14+hash(i,1,3)*16,cz+14+hash(i,2,3)*9,5+hash(i,3,3)*5,60+hash(i,4,3)*24);
 M('coralback_turtle',cx-19,cz+21,0,40);M('mist_seahorse',cx-25,cz+31,.3,-40);Q.push(...player(W.p(cx-9,G(cx-9,cz+17)+1,cz+17),150,L));
 M(CR+'sky_whale',cx+30,cz-40,40,60,L,1);
 rendu(W,Q,'epave',[cx-36,gy+15,cz+66],[cx+3,gy+5,cz+16],{fov:62})}
