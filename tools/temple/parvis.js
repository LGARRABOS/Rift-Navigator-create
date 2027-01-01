// Forecourt: the cirque in front of the face is no longer a hole. The edges join the terrain in a gentle slope, stairs go down to the
// path.
'use strict';
module.exports=function parvis(m){const{put,at,air,box,vn,r,CX,FZ,GY,ROC,DAL,LA,GR,SA,SX,bras}=m;
 const mou=/log|leaves|wood|grass$|flower|mushroom|fern|carpet|ivy|roots|berry|bulb/,sol=(x,z,h=196)=>{let y=h;while(y>70&&(!at(x,y,z)||mou.test(at(x,y,z))))y--;return y};
 const cir=(x,z)=>Math.hypot((x-CX)/36,(z-226)/29)+(vn(x/7,z/7,5)-.5)*.16,sm=t=>t<=0?0:t>=1?1:t*t*(3-2*t);
 for(let z=FZ+30;z<300;z++)for(let x=CX-74;x<=CX+74;x++){const c=cir(x,z);if(c<1)continue;const e=(c-1)*32,s=sol(x,z);if(e>20||s<80)continue;const k=sm(Math.max(0,e-1)/19),h=Math.round(GY+(s-GY)*k);if(h==s)continue;
  if(h<s){for(let y=h+1;y<=s+12;y++)air(x,y,z)}else{for(let y=s+1;y<=h;y++)put(x,y,z,y>h-3?'rift_dirt':ROC);for(let y=h+1;y<h+12;y++)if(mou.test(at(x,y,z)||''))air(x,y,z)}
  put(x,h,z,'rift_grass_block');if(r()<.12)put(x,h+1,z,'rift_short_grass')}
 return{sol}};
