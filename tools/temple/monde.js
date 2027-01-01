// Common access to the island's blocks for the temple scripts: drawing tools, noise, fixed randomness.
'use strict';
/** brut: {SX,SY,SZ, nom(x,y,z), props(x,y,z), pose(x,y,z,nom,props,nbt)} in local coordinates of the island. */
module.exports=function monde(brut){const{SX,SY,SZ}=brut;let sd=23;
 const r=()=>(sd=(Math.imul(sd,1664525)+1013904223)>>>0)/4294967296,pick=q=>q[(r()*q.length)|0],n=q=>q&&(q.includes(':')?q:'therift:'+q);
 const inb=(x,y,z)=>x>=0&&y>=0&&z>=0&&x<SX&&y<SY&&z<SZ;
 const touche=new Uint8Array(SX*SY*SZ>>3);
 const put=(x,y,z,q,p,nbt)=>{if(!inb(x,y,z))return;const k=(y*SZ+z)*SX+x;touche[k>>3]|=1<<(k&7);brut.pose(x,y,z,n(Array.isArray(q)?pick(q):q)||null,p||undefined,nbt)};
 const at=(x,y,z)=>inb(x,y,z)?brut.nom(x,y,z):null,air=(x,y,z)=>put(x,y,z,null);
 const box=(x0,x1,y0,y1,z0,z1,q,p)=>{for(let y=Math.min(y0,y1);y<=Math.max(y0,y1);y++)for(let z=Math.min(z0,z1);z<=Math.max(z0,z1);z++)for(let x=Math.min(x0,x1);x<=Math.max(x0,x1);x++)put(x,y,z,q,p)};
 const h3=(x,z,s)=>{let h=(x*374761393+z*668265263+s*2147483647)|0;h=Math.imul(h^(h>>>13),1274126177);return((h^(h>>>16))>>>0)/4294967296};
 const vn=(x,z,s)=>{const a=Math.floor(x),b=Math.floor(z),u=x-a,v=z-b,f=t=>t*t*(3-2*t);return(h3(a,b,s)*(1-f(u))+h3(a+1,b,s)*f(u))*(1-f(v))+(h3(a,b+1,s)*(1-f(u))+h3(a+1,b+1,s)*f(u))*f(v)};
 const TOP=new Int16Array(SX*SZ).fill(-1),LOW=new Int16Array(SX*SZ).fill(-1);
 // height of the ground, without trees or plants
 for(let z=0;z<SZ;z++)for(let x=0;x<SX;x++){let y=SY-1;while(y>=0&&(!at(x,y,z)||/log|leaves|wood|grass$|flower|mushroom|fern|carpet|ivy|roots/.test(at(x,y,z))))y--;TOP[z*SX+x]=y;if(y>=0){let b=0;while(!at(x,b,z))b++;LOW[z*SX+x]=b}}
 return{SX,SY,SZ,r,pick,put,at,air,box,vn,h3,TOP,LOW,inb,touche,props:(x,y,z)=>brut.props(x,y,z),yeux:[],CX:196,FZ:200,GY:112,
  ROC:['riftstone','riftstone','riftstone','riftstone','cobbled_riftstone','mossy_riftstone'],SA:'crystal_sandstone',
  AR:['rift_slate_bricks','rift_slate_bricks','rift_slate_bricks','cobbled_rift_slate','polished_rift_slate'],
  DAL:['polished_rift_slate','polished_rift_slate','rift_slate_bricks','cobbled_rift_slate'],LA:'brass_hull_plating',GR:'engraved_brass'}};
