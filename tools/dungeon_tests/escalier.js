// from the floor of the crypts to the forgotten workshop and back: steps of 0.5 at most going up (stairs opened before gen.sh
// / extrait.py)
const V=require('./verif.js'),N=V.names,nm=V.nm,F=n=>/facing=(\w+)/.exec(n)[1],O={west:'east',east:'west',north:'south',south:'north'},M={};
// first known steps: x 111 goes up towards the east; next flight (107, z 17) goes up towards the north (decreasing z)
const e=F(N[V.id(110,39,14)]),n0=F(N[V.id(107,36,17)]);M[e]='east';M[O[e]]='west';M[n0]='north';M[O[n0]]='south';
const top=(i,a,b)=>{const c=V.H[i];if(!/stairs/.test(nm[i]))return c;return ({east:a,west:1-a,south:b,north:1-b})[M[F(N[i])]]?1:.5};
const hi=(X,f,Z)=>{const x=X>>1,z=Z>>1,a=X&1,b=Z&1;for(let y=Math.ceil(f+.5)-1;y>=f-4;y--){const c=top(V.id(x,y,z),a,b);if(c>0){const g=y+c;if(g>f+.5)return null;for(let k=Math.floor(g);k<g+1.8;k++){const d=top(V.id(x,k,z),a,b);if(d>0&&k+d>g)return null}return g}}return null};
const walk=(s,ok)=>{const seen=new Set([s+'']),q=[s];for(const[X,f,Z]of q)for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const g=hi(X+a,f,Z+b);if(g===null||X<150||X>344||Z<-10||Z>100)continue;const k=[X+a,g,Z+b];if(!seen.has(k+'')){seen.add(k+'');q.push(k)}}return q.some(ok)};
console.log('montee sans sauter',walk([2*130,8,2*20],p=>p[1]==42),'| descente',walk([2*100,42,2*12],p=>p[1]==8&&p[0]>260));

// mine (floor 11) from the crypts; library (floor 1) and its gallery (floor 7) from the arena: never one through the
// other
const go=(s,y,x0,x1,z0,z1)=>{const seen=new Set([s+'']),q=[s];for(const[X,f,Z]of q)for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const g=hi(X+a,f,Z+b);if(g===null||X>438||Z>438||X<150||Z<-10)continue;const k=[X+a,g,Z+b];if(!seen.has(k+'')){seen.add(k+'');q.push(k)}}return q.some(p=>p[1]==y&&p[0]>2*x0&&p[0]<2*x1&&p[2]>2*z0&&p[2]<2*z1)};
console.log('mine',go([2*100,42,2*12],11,80,100,5,25));for(const y of[1,7])console.log('bibliotheque sol',y,'depuis l arene',go([2*168,1,2*160],y,202,216,157,179),'depuis l atelier',go([2*130,8,2*20],y,202,216,157,179));
