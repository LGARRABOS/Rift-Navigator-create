// lumiere des blocs dans une boite : node lumiere.js x0 y0 z0 x1 y1 z1 ; cases ou un joueur tient et lumiere < 7
const V=require('./verif.js'),[x0,y0,z0,x1,y1,z1]=process.argv.slice(2).map(Number),n=(x,y,z)=>V.nm[V.id(x,y,z)]||'';
const open=s=>/air|ivy|roots|cluster|chain|grate|slab|carpet|sprouts|web|mushroom|lichen|chest|fence|wall|stair|generator|flower|water/.test(s)&&!/dungeon_bricks$/.test(s);
const L=new Map(),q=[];for(let x=x0-15;x<=x1+15;x++)for(let y=y0-4;y<=y1+15;y++)for(let z=z0-15;z<=z1+15;z++)if(/lamp$/.test(n(x,y,z))){L.set([x,y,z]+'',15);q.push([x,y,z,15])}
for(const[x,y,z,l]of q)if(l>1)for(const[a,b,c]of[[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]]){const k=[x+a,y+b,z+c]+'';if(!L.has(k)&&open(n(x+a,y+b,z+c))){L.set(k,l-1);q.push([x+a,y+b,z+c,l-1])}}
let t=0,min=16;const bad=[];for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)for(let y=y0;y<=y0+2;y++)if(/air/.test(n(x,y,z))&&/air/.test(n(x,y+1,z))&&!open(n(x,y-1,z))){const l=L.get([x,y,z]+'')||0;t++;min=Math.min(min,l);if(l<7)bad.push([x,y,z,l])}
console.log('cases',t,'lumiere mini',min,'sous 7 :',bad.length,JSON.stringify(bad.slice(0,8)));
