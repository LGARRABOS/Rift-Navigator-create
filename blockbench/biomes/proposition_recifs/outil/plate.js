const{shoot,Grid,build}=require('./rendu.js'),{mob,player}=require('./mob.js');const D='mob/',l=[1,0,1];
const g=new Grid(3,2,3);const q=build(g);const N=['tide_grazer','air_minnow','coralback_turtle','mist_seahorse','lantern_jelly','rift_moray'];
const dist={tide_grazer:5.2,air_minnow:4.2,coralback_turtle:9,mist_seahorse:6.2,lantern_jelly:4.2,rift_moray:7.5,reef:4.6};
for(const n of[...N,'reef']){let Q=[],d=dist[n];const h={air_minnow:.9,lantern_jelly:1,reef:1}[n]||0;
 if(n=='reef')for(let k=0;k<3;k++)Q.push(...mob(D+`reef_angelfish_${k+1}.bbmodel`,[-.9+k*.95,h*.7-(k%2)*.35,k*.2],35+k*12,l,1));
 else if(n=='air_minnow')for(const[a,b,c,y]of[[0,1,0,40],[-1,.6,.5,34],[.9,.7,.6,46],[-.3,1.55,.9,38],[.9,1.5,-.4,44],[-1.2,1.5,-.2,36]])Q.push(...mob(D+n+'.bbmodel',[a,b-.4,c],y,l));
 else if(n=='rift_moray')Q=mob(D+n+'.bbmodel',[-.6,0,-1],38,l);else Q=mob(D+n+'.bbmodel',[0,h*.5,0],n=='mist_seahorse'?68:38,l);
 const s=n=='coralback_turtle'?2.6:n=='rift_moray'?2.4:1.75;Q.push(...player([s,0,.4],20,l));
 const ty={coralback_turtle:1.1,mist_seahorse:1.15}[n]||.85;shoot(q,`out/m_${n}.png`,{eye:[.5,ty+d*.3,-d],at:[.5,ty,0],w:800,h:560,ss:3,fov:40,fog:900,quads:Q,sky:[[44,30,78],[74,52,116],[30,20,54]]})}
const CR=(require('os').homedir()+'/Desktop/Rift-Navigator-create/blockbench/creatures/');for(const[n,d,s,ty]of[['rift_ray',7,2.6,1],['sky_whale',17,6.4,3]]){const Q=[...mob(CR+n+'.bbmodel',[-.4,n=='rift_ray'?.7:.6,0],42,l),...player([s,0,.4],20,l)];shoot(q,`out/m_${n}.png`,{eye:[.5,ty+d*.3,-d],at:[.5,ty,0],w:800,h:560,ss:3,fov:40,fog:900,quads:Q,sky:[[44,30,78],[74,52,116],[30,20,54]]})}
