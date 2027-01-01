// The temple path: from the nose of the village's airship to the forecourt, by the north, halfway between the edge of the island
// and the crash area (asked by the team on 27 December 2026: one must first think of going to the village). Returns the braziers, from the temple to the village.
'use strict';
module.exports=function voie(m){const{put,at,air,r,vn,DAL,GY,bras,CX}=m;
 const mou=/log|leaves|wood|grass$|flower|mushroom|fern|carpet|ivy|roots|berry|bulb/;
 const sol=(x,z)=>{let y=196;while(y>70&&(!at(x,y,z)||mou.test(at(x,y,z))))y--;return y};
 // the path stops in front of the airship's nose and touches no column where the village has placed something
 const nat=/grass|dirt|sand$|clay$|gravel$|stone$|_ore$|water|log|leaves|wood|mushroom|flower|fern|roots|berry|bulb|cluster|moss|sprouts|ivy|cobbled_riftstone/,memo=new Map(),bati=(x,z)=>{if(x<560)return false;const k=x*1000+z;if(!memo.has(k)){let o=false;for(let y=70;y<197&&!o;y++){const n=at(x,y,z);o=!!n&&!nat.test(n)}memo.set(k,o)}return memo.get(k)},pres=(x,z)=>{for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)if(bati(x+a,z+b))return true;return false};
 const P=[[196,247],[196,262],[206,271],[234,269],[266,252],[298,224],[334,192],[376,176],[420,177],[460,187],[500,190],[540,200],[573,207],[600,220],[612,248],[606,286],[594,324],[580,350],[574,368],[581,378]],pts=[];
 for(let i=0;i<P.length-1;i++){const n=Math.ceil(Math.hypot(P[i+1][0]-P[i][0],P[i+1][1]-P[i][1]));for(let k=0;k<n;k++){const t=k/n,p=[P[i-1]||P[i],P[i],P[i+1],P[i+2]||P[i+1]];pts.push([0,1].map(c=>.5*(2*p[1][c]+(p[2][c]-p[0][c])*t+(2*p[0][c]-5*p[1][c]+4*p[2][c]-p[3][c])*t*t+(3*p[1][c]-p[0][c]-3*p[2][c]+p[3][c])*t*t*t)))}}
 // smoothed heights: never more than one step
 let h=pts.map(([x,z])=>sol(Math.round(x),Math.round(z)));const mare=pts.map(([x,z],i)=>/water/.test(at(Math.round(x),h[i],Math.round(z))||'')?h[i]+1:0);h[0]=GY;for(let n=0;n<220;n++)h=h.map((v,i)=>i&&i<h.length-1?(h[i-1]+v*2+h[i+1])/4:v);
 for(let i=1;i<h.length;i++)h[i]=Math.max(h[i-1]-.5,Math.min(h[i-1]+.5,h[i]));
 mare.forEach((q,i)=>{if(q)for(let k=-5;k<=5;k++)if(h[i+k]!==undefined)h[i+k]=Math.max(h[i+k],q)});
 const cases=new Map();pts.forEach(([x,z],i)=>{for(let a=-9;a<=9;a++)for(let b=-9;b<=9;b++){const X=Math.round(x)+a,Z=Math.round(z)+b,d=Math.hypot(X-x,Z-z),k=X*1000+Z;if(d>9||Z<247&&X<252||pres(X,Z))continue;const o=cases.get(k);if(!o||d<o.d)cases.set(k,{X,Z,d,h:h[i],i})}});
 for(const{X,Z,d,h:v}of cases.values()){const s=sol(X,Z),w=2.7+(vn(X/5,Z/5,63)-.5)*.9,q=Math.min(1,Math.max(0,d-w)/(9-w)),t=Math.round(v+(s-v)*q*q*(3-2*q));const dessus=at(X,s,Z)||'';if(/water/.test(dessus)){if(d<2.6)put(X,Math.max(s+1,Math.round(v)),Z,'polished_rift_slate');else if(d<3.4)put(X,Math.max(s+1,Math.round(v)),Z,'polished_rift_slate_slab',{type:'bottom',waterlogged:false});continue}
  if(d<4)for(let y=t+1;y<=Math.max(s,t)+9;y++)if(at(X,y,Z)&&!/water/.test(at(X,y,Z)))air(X,y,Z);
  if(t<s)for(let y=t+1;y<=s+1;y++){if(!at(X,y,Z)||!/log/.test(at(X,y,Z)))air(X,y,Z)}else for(let y=s;y<t;y++)put(X,y,Z,'rift_dirt');
  const u=vn(X/6,Z/6,64),pave=d<w-1?.72+u*.5:d<w?.55:0;                      // slabs in the middle, border that falls apart in the grass
  if(t!=s||r()<pave)put(X,t,Z,r()<pave?(d>w-1.2&&d<w?['cobbled_rift_slate','cobbled_riftstone','mossy_riftstone']:DAL):/stone|slate/.test(dessus)?dessus:'rift_grass_block')}
 const br=[];for(let i=26;i<pts.length-4;i+=22){const[x,z]=pts[i],q=pts[i+1],dx=q[0]-x,dz=q[1]-z,l=Math.hypot(dx,dz)||1,e=br.length%2?1:-1,X=Math.round(x-dz/l*4.4*e),Z=Math.round(z+dx/l*4.4*e),y=sol(X,Z);if(pres(X,Z))continue;for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)for(let c=1;c<8;c++)if(at(X+a,y+c,Z+b))air(X+a,y+c,Z+b);for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)for(let c=y;c>y-3;c--)if(!at(X+a,c,Z+b))put(X+a,c,Z+b,'rift_dirt');bras(X,y+1,Z);br.push([X,y+4,Z])}
 // the road from the crash area to the village, without braziers: from the edge of the clearing to the nose, where it joins
 // the temple path
 const route=()=>{let sd=71;const al=()=>(sd=(Math.imul(sd,1664525)+1013904223)>>>0)/4294967296,Q=[[456,391],[478,391],[500,397],[526,395],[552,387],[568,381],[582,378]],p2=[];
  for(let i=0;i<Q.length-1;i++){const n=Math.ceil(Math.hypot(Q[i+1][0]-Q[i][0],Q[i+1][1]-Q[i][1]));for(let k=0;k<n;k++){const t=k/n,p=[Q[i-1]||Q[i],Q[i],Q[i+1],Q[i+2]||Q[i+1]];p2.push([0,1].map(c=>.5*(2*p[1][c]+(p[2][c]-p[0][c])*t+(2*p[0][c]-5*p[1][c]+4*p[2][c]-p[3][c])*t*t+(3*p[1][c]-p[0][c]-3*p[2][c]+p[3][c])*t*t*t)))}}
  const h0=p2.map(([x,z])=>sol(Math.round(x),Math.round(z)));let h=h0.slice();for(let n=0;n<120;n++)h=h.map((v,i)=>i&&i<h.length-1?(h[i-1]+v*2+h[i+1])/4:v);for(let i=1;i<h.length;i++)h[i]=Math.max(h[i-1]-.5,Math.min(h[i-1]+.5,h[i]));
  const c=new Map();p2.forEach(([x,z],i)=>{for(let a=-8;a<=8;a++)for(let b=-8;b<=8;b++){const X=Math.round(x)+a,Z=Math.round(z)+b,d=Math.hypot(X-x,Z-z),k=X*1000+Z;if(d>8||pres(X,Z))continue;const o=c.get(k);if(!o||d<o.d)c.set(k,{X,Z,d,h:h[i],i})}});
  for(const{X,Z,d,h:v,i}of c.values()){const s=sol(X,Z),w=2.6+(vn(X/5,Z/5,67)-.5)*.9,q=Math.min(1,Math.max(0,d-w)/(8-w)),t=Math.round(v+(s-v)*q*q*(3-2*q)),dessus=at(X,s,Z)||'';if(/water/.test(dessus))continue;
   if(d<4)for(let y=t+1;y<=Math.max(s,t)+9;y++)if(at(X,y,Z))air(X,y,Z);
   if(t<s)for(let y=t+1;y<=s+1;y++){if(!/log/.test(at(X,y,Z)||''))air(X,y,Z)}else for(let y=s;y<t;y++)put(X,y,Z,'rift_dirt');
   const pave=(d<w-1?.8+vn(X/6,Z/6,68)*.3:d<w?.55:0)*Math.min(1,.35+i/14),ok=al()<pave;if(t!=s||ok)put(X,t,Z,ok?(d>w-1.2?['cobbled_rift_slate','cobbled_riftstone','mossy_riftstone']:DAL)[al()*(d>w-1.2?3:4)|0]:/stone|slate/.test(dessus)?dessus:'rift_grass_block')}
  // stone posts, once on the left, once on the right, some of them broken
  let e=1;for(let i=8;i<p2.length-6;i+=18,e=-e){const[x,z]=p2[i],n=p2[i+1],dx=n[0]-x,dz=n[1]-z,l=Math.hypot(dx,dz)||1,X=Math.round(x-dz/l*4.2*e),Z=Math.round(z+dx/l*4.2*e),y=sol(X,Z);if(pres(X,Z)||/water/.test(at(X,y,Z)||''))continue;for(let v=1;v<7;v++)if(at(X,y+v,Z))air(X,y+v,Z);const H=[3,2,3,1][i/18&3];put(X,y+1,Z,'polished_rift_slate');for(let v=2;v<=H;v++)put(X,y+v,Z,'riftstone_pillar',{axis:'y'});if(H==3)put(X,y+4,Z,'chiseled_riftstone')}
  return p2.map(([x,z],i)=>[Math.round(x),Math.round(h[i]),Math.round(z)])};
 return{route,br,pts:pts.map(([x,z],i)=>[Math.round(x),Math.round(h[i]),Math.round(z)])}};
