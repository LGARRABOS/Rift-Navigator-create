// Dernier passage de la ville : retire les petits morceaux qui ne tiennent que par une arete ou un coin (Luc les voyait flotter en jeu). Escaliers et
// dalles qui se suivent en marches restent : c'est ainsi que se font un escalier et un toit. Le dirigeable et le chemin du temple ne sont pas touches.
'use strict';
const MOU=/^(?!.*(grass_block|moss_block)).*(grass|flower|carpet|water|sprouts|bush|ivy|roots|roots_plant|mushroom|wheat|berries|cobweb)$/,MARCHE=/_stairs$|_slab$/,F=[[1,0,0],[-1,0,0],[0,1,0],[0,-1,0],[0,0,1],[0,0,-1]];
module.exports=function flottants(g,avant,ship,settle,k,max=14){const{w,h,d}=g,I=(x,y,z)=>(y*d+z)*w+x;let total=0;const gros=[];
 for(let passe=0;passe<6;passe++){const V=new Uint8Array(g.c.length),dur=g.pal.map(([n])=>!MOU.test(n)),C=i=>g.c[i]&&dur[g.c[i]-1];let n=0;gros.length=0;
  for(let s=0;s<V.length;s++){if(V[s]||!C(s))continue;V[s]=1;const f=[s];let tient=false;for(let i=0;i<f.length;i++){const c=f[i],x=c%w,z=((c/w)|0)%d,y=(c/(w*d))|0;if(!x||!z||!y||x==w-1||z==d-1||g.c[c]==avant[c]||ship(x,z))tient=true;for(const[a,b,e]of F){const X=x+a,Y=y+b,Z=z+e;if(X<0||Y<0||Z<0||X>=w||Y>=h||Z>=d)continue;const j=I(X,Y,Z);if(g.c[j]&&/water$/.test(g.pal[g.c[j]-1][0]))tient=true;if(!V[j]&&C(j)){V[j]=1;f.push(j)}}}
   if(tient)continue;if(f.every(c=>MARCHE.test(g.pal[g.c[c]-1][0]))){const S=new Set(f);if(f.some(c=>{const x=c%w,z=((c/w)|0)%d,y=(c/(w*d))|0;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]])for(const e of[-1,1]){const j=I(x+a,y+e,z+b);if(g.c[j]&&!S.has(j)&&MARCHE.test(g.pal[g.c[j]-1][0]))return true}return false}))continue}
   if(f.length>max){const S=new Set(f);let ar=0;for(const c of f){const x=c%w,z=((c/w)|0)%d,y=(c/(w*d))|0;for(let a=-1;a<2;a++)for(let b=-1;b<2;b++)for(let e=-1;e<2;e++)if(Math.abs(a)+Math.abs(b)+Math.abs(e)==2){const j=I(x+a,y+b,z+e);if(C(j)&&!S.has(j))ar++}}if(ar>5){gros.push([f.length,ar,f[0]%w,(f[0]/(w*d))|0,((f[0]/w)|0)%d]);continue}}for(const c of f){g.set(c%w,(c/(w*d))|0,((c/w)|0)%d,null);n++}}
  total+=n;settle(k);if(!n)break}
 console.log('flottants retires',total,'gros morceaux tenus par une arete',JSON.stringify(gros));return total};
