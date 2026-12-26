// Degats : morsures, poutres a nu, gravats, blocs flottants retires, vegetation
const{D}=require('./kit.js');const FR=/_log$|_wood$/;
module.exports=function(k){const g=k.g;const R={};
 // morsure irreguliere ; les poutres resistent, les debris tombent
 R.bite=(cx,cy,cz,r,o={})=>{const deb=[];for(let x=Math.floor(cx-r-1);x<=cx+r+1;x++)for(let y=Math.floor(cy-r-1);y<=cy+r+1;y++)for(let z=Math.floor(cz-r-1);z<=cz+r+1;z++){const n=k.is(x,y,z);if(!n||y<=k.gy(x,z)||(o.min&&y<o.min))continue;const q=Math.hypot(x-cx,(y-cy)*(o.sy||1),z-cz)/r+(k.vn(x/1.6+y,z/1.6+y*.7)-.5)*.7;if(q>1)continue;if(FR.test(n)&&k.ch(o.frame??.6)&&q>.35)continue;deb.push([x,z,n]);k.air(x,y,z)}
  for(const[x,z,n]of deb)if(k.ch(o.deb??.13))R.drop(x+k.ri(-2,2),z+k.ri(-2,2),n,cy)};
 R.drop=(x,z,n,y0)=>{let y=Math.floor(y0);while(y>0&&!k.is(x,y,z))y--;const b=k.is(x,y,z);if(y<=0||/water|fence|pane|slab|stairs|lantern|door|flower|crop|wheat|berries/.test(b||''))return;const m=/brass/.test(n)?'brass_hull_plating':/slate/.test(n)?'cobbled_rift_slate':/bone/.test(n)?'bone_plank':/mist/.test(n)?'mist':/rift_(planks|stairs|slab)/.test(n)?'rift':/dusk/.test(n)?'dusk':/riftstone/.test(n)?'cobbled_riftstone':/white_b/.test(n)?'cobbled_riftstone':null;if(!m)return;const u=k.r();if(u<.6)k.sl(x,y+1,z,m+'_slab');else if(u<.85)k.st(x,y+1,z,m+'_stairs',k.pick(['north','south','east','west']));else k.lg(x,y+1,z,'dusk_log',k.pick(['x','z']))};
 // retire ce qui ne tient plus au sol
 R.fall=(x0,y0,z0,x1,y1,z1)=>{const S=new Set(),q=[],key=(x,y,z)=>(y*g.d+z)*g.w+x,inb=(x,y,z)=>x>=x0&&x<=x1&&y>=y0&&y<=y1&&z>=z0&&z<=z1;for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)for(let y=y0;y<=y1;y++)if(k.is(x,y,z)&&(y<=k.gy(x,z)+1||x==x0||x==x1||z==z0||z==z1||y==y1)){S.add(key(x,y,z));q.push([x,y,z])}
  while(q.length){const[x,y,z]=q.pop();for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)for(let c=-1;c<=1;c++){if(Math.abs(a)+Math.abs(b)+Math.abs(c)>2)continue;const X=x+a,Y=y+b,Z=z+c;if(inb(X,Y,Z)&&k.is(X,Y,Z)&&!S.has(key(X,Y,Z))){S.add(key(X,Y,Z));q.push([X,Y,Z])}}}
  let n=0;for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)for(let y=y0;y<=y1;y++)if(k.is(x,y,z)&&!S.has(key(x,y,z))){k.air(x,y,z);n++}
  // portes, volets, fleurs, lanternes sans support
  for(let p=0;p<3;p++)for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)for(let y=y0;y<=y1;y++){const b=k.is(x,y,z);if(!b)continue;const s=(a,e,c)=>{const m=k.is(x+a,y+e,z+c);return m&&!/trapdoor|flower|lantern$|_door|grass$/.test(m)};if(/flower/.test(b)&&!k.is(x,y-1,z)||/_trapdoor/.test(b)&&!(s(1,0,0)||s(-1,0,0)||s(0,0,1)||s(0,0,-1))||/_lantern$/.test(b)&&!k.is(x,y+1,z)&&!k.is(x,y-1,z)||/_pane$/.test(b)&&[[1,0],[-1,0],[0,1],[0,-1]].filter(e=>s(e[0],0,e[1])).length<2&&!s(0,1,0))k.air(x,y,z)}return n};
 // usure generale d'une maison
 R.wear=(b,p={})=>{const[x0,y0,z0,x1,y1,z1]=b;for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)for(let z=z0;z<=z1;z++){const n=k.is(x,y,z);if(!n||y<=k.gy(x,z))continue;const v=k.vn(x/2.3+y*.5,z/2.3+y*.3);
   if(/glass_pane$/.test(n)){if(k.ch(.65))k.air(x,y,z)}else if(/trapdoor/.test(n)){if(k.ch(.55))k.air(x,y,z)}else if(/_door$/.test(n)){if(p.door===false){k.air(x,y,z)}}else if(/rift_lamp/.test(n)){if(!p.lit)k.put(x,y,z,'rift_lamp',{lit:false})}else if(/flower/.test(n))k.air(x,y,z);
   else if(/_stairs$|_slab$/.test(n)&&y>y0+4&&v>.66)k.air(x,y,z);
   else if(/white_banded|mist_planks|rift_planks|bone_planks/.test(n)){if(v>.76)k.air(x,y,z);else if(v>.66)k.put(x,y,z,k.pick(['dusk_planks','cobbled_riftstone']))}
   else if(/small_riftstone_bricks/.test(n)&&k.ch(.35))k.put(x,y,z,k.pick(['mossy_riftstone','veined_riftstone_bricks','cobbled_riftstone']))}};
 // lierre et mousse contre les murs
 R.green=(b,p=.5)=>{const[x0,y0,z0,x1,y1,z1]=b;for(let x=x0-1;x<=x1+1;x++)for(let z=z0-1;z<=z1+1;z++)for(const f in D){const[a,c]=D[f];if(k.vn(x/2.5+7,z/2.5)<1-p)continue;const h=k.ri(2,7);let ok=0;for(let y=k.gy(x,z)+1;y<k.gy(x,z)+1+h&&y<=y1;y++){if(k.is(x,y,z)){if(/grass$/.test(k.is(x,y,z)))k.air(x,y,z);else break}const n=k.is(x+a,y,z+c);if(!n||/pane|slab|stairs|fence|door|lantern|grass$|ivy/.test(n))continue;k.put(x,y,z,'rift_ivy',{[f]:'true'})}}
  for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)for(let y=y1;y>k.gy(x,z)+1;y--){const n=k.is(x,y,z);if(n&&/planks|slate|riftstone|log|plating$/.test(n)&&!/slab|stairs|wall/.test(n)&&!k.is(x,y+1,z)&&k.vn(x/2,z/2+y)>.62){k.put(x,y+1,z,'rift_moss_carpet');break}if(n)break}};
 return R};
