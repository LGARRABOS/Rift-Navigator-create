// can one climb from the bottom of the shaft to the great door without jumping? steps of 0.5 at most, to a quarter of a
// block
const V=require('./verif.js');const N=V.names,nm=V.nm;
// the orientations read are those of the world: back to the dungeon's frame through two known steps
const F=n=>/facing=(\w+)/.exec(n)[1],O={west:'east',east:'west',north:'south',south:'north'},M={};
const w=F(N[V.id(138,12,130)]),n0=F(N[V.id(130,12,138)]);M[w]='west';M[O[w]]='east';M[n0]='north';M[O[n0]]='south';console.log(M);
const top=(i,a,b)=>{const c=V.H[i];if(!/stairs/.test(nm[i]))return c;const f=M[F(N[i])];return ({east:a,west:1-a,south:b,north:1-b})[f]?1:.5};
const hi=(X,f,Z)=>{const x=X>>1,z=Z>>1,a=X&1,b=Z&1;for(let y=Math.ceil(f+.5)-1;y>=f-4;y--){const c=top(V.id(x,y,z),a,b);if(c>0){const g=y+c;if(g>f+.5)return null;for(let k=Math.floor(g);k<g+1.8;k++){const d=top(V.id(x,k,z),a,b);if(d>0&&k+d>g)return null}return g}}return null};
const seen=new Map(),q=[[2*145,1,2*145]];const go=()=>{for(const[X,f,Z]of q)for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const g=hi(X+a,f,Z+b);if(g===null||X<200||Z<200||X>306||Z>306)continue;const k=X+a+','+(Z+b)+','+g;if(!seen.has(k)){seen.set(k,1);q.push([X+a,g,Z+b])}}};go();
const m=Math.max(...q.map(p=>p[1]));console.log('hauteur atteinte sans sauter',m,'cases',q.length,'dans le temple',q.filter(p=>p[1]==21&&p[0]+p[2]<500).length);
for(let y of [17,16,12,8,7,4,3,2,1]){console.log('y',y);for(let z=127;z<=149;z++){let s='';for(let x=127;x<=149;x++){const b=nm[V.id(x,y,z)],n=N[V.id(x,y,z)];s+=/^(cave_|void_)?air$/.test(b)?'.':/stairs/.test(b)?({west:'<',east:'>',north:'^',south:'v'})[M[F(n)]]+'':/slab/.test(b)?'_':/_wall/.test(b)?'|':/lamp/.test(b)?'*':'#'}console.log(s)}}
