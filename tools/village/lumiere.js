// Lumiere du ciel et des blocs, comme dans le jeu : une culture sous 8 se casse, on la retire donc d'avance.
'use strict';
module.exports=function lumiere(k){const g=k.g,W=g.w,H=g.h,Q=g.d,L=new Uint8Array(W*H*Q),I=(x,y,z)=>(y*Q+z)*W+x,q=[];
 const M=new Map(),op=n=>{if(!n)return 0;let v=M.get(n);if(v===undefined){v=/leaves|water/.test(n)?1:/glass|fence|pane|_wall$|slab|stairs|lantern|chain|roots|grass$|flower|carpet|cobweb|mushroom$|wheat|berries|bush|ladder|door|candle|ivy|bed$|chest|farmland|composter|campfire/.test(n)?0:15;M.set(n,v)}return v};
 for(let x=0;x<W;x++)for(let z=0;z<Q;z++)for(let y=H-1;y>=0&&!op(g.name(x,y,z));y--){L[I(x,y,z)]=15;q.push(x,y,z)}
 for(let i=0;i<q.length;i+=3){const x=q[i],y=q[i+1],z=q[i+2],l=L[I(x,y,z)];if(l<2)continue;for(const[a,b,c]of[[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]]){const u=x+a,v=y+b,w=z+c;if(u<0||v<50||w<0||u>=W||v>=H||w>=Q)continue;const n=l-Math.max(1,op(g.name(u,v,w)));if(n>L[I(u,v,w)]){L[I(u,v,w)]=n;q.push(u,v,w)}}}
 let n=0;for(let y=60;y<H;y++)for(let z=0;z<Q;z++)for(let x=0;x<W;x++)if(/shard_wheat$|lantern_berries$|shadow_roots$/.test(g.name(x,y,z)||'')&&L[I(x,y,z)]<9){k.air(x,y,z);n++}
 return n};
