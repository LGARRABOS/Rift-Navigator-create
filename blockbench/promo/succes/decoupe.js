// Carves a floating island out of the real blocks of the starting island. o: cx,cz centre; ray(x,z) 0 at the centre, 1 at the edge; y0 ground level; prof
// depth; garde(x,y,z) always kept
const S=require('./scene.js'),{region}=require('./reel.js');
const h2=(a,b)=>{let h=Math.imul(a*374761393+b*668265263|0,1274126177);h^=h>>>15;return(h>>>0)/4294967296};
const vn=(x,y)=>{const i=Math.floor(x),j=Math.floor(y),u=x-i,v=y-j,s=t=>t*t*(3-2*t);return(h2(i,j)*(1-s(u))+h2(i+1,j)*s(u))*(1-s(v))+(h2(i,j+1)*(1-s(u))+h2(i+1,j+1)*s(u))*s(v)};
exports.vn=vn;
exports.taille=(b,o)=>{const[X,X1,Z,Z1]=b.length>3?b:[b[0],0,b[1],0],g=o.grille||region(X,X1,Z,Z1),w=g.w,d=g.d,rock=o.roche||'therift:riftstone',deep=o.fond||'therift:abyss_stone';
 const solid=new Uint8Array(g.pal.length+1);g.pal.forEach(([n],i)=>solid[i+1]=/leaves|log$|wood$|grass$|vine|ivy|sapling|flower|mushroom|cluster/.test(n)?0:1);
 for(let z=0;z<d;z++)for(let x=0;x<w;x++){const ax=x+X,az=z+Z;let r=o.ray(ax,az);r+=(vn(ax/6,az/6)-.5)*.14+(vn(ax/2.5,az/2.5)-.5)*.05;let top=-1;for(let y=g.h-1;y>0;y--){const c=g.c[(y*d+z)*w+x];if(c&&solid[c]){top=y;break}}
  let roc=false;for(let y=Math.min(o.y0-6,g.h-1);y>0&&!roc;y--){const c=g.c[(y*d+z)*w+x];roc=c&&/abyss_stone|riftstone|dirt|slate/.test(g.pal[c-1][0])}
  const fl=r>=1?999:Math.round(o.y0-4-o.prof*Math.pow(1-r,.62)*(.72+.56*vn(ax/9+7,az/9))-6*vn(ax/3,az/3)*(1-r));
  if(r<1&&o.toit){const cap=Math.round(o.toit(r,ax,az)+vn(ax/7,az/7)*22-8+vn(ax/3,az/3)*5);if(top>cap){for(let y=cap+1;y<g.h;y++)g.c[(y*d+z)*w+x]=0;const n=g.name(x,cap,z);if(!n||/stone|dirt|slate/.test(n)){g.set(x,cap,z,'therift:rift_grass_block',{snowy:false});g.set(x,cap-1,z,'therift:rift_dirt')}top=cap}}
  for(let y=0;y<g.h;y++){const k=(y*d+z)*w+x;if(o.garde&&o.garde(ax,y,az))continue;if(r>=1||y<fl||o.net&&r>.8&&y>o.net)g.c[k]=0;
   else if(roc&&r>.86&&y<Math.min(top-1,o.bouche??999)&&(!g.c[k]||/temple_|glass/.test(g.pal[g.c[k]-1][0])))g.set(x,y,z,rock);
   else if(roc&&y<=top&&y<fl+4&&y<Math.min(top,o.y0)&&(!g.c[k]||o.croute&&!/stone|dirt|slate/.test(g.pal[g.c[k]-1][0])))g.set(x,y,z,y<fl+2&&vn(ax/4,az/4)>.6?deep:rock)}}
 // foliage and trunks cut at the edge: removes what no longer touches anything solid
 const seen=new Uint8Array(g.c.length),st=[];const wd=w*d;for(let k=0;k<g.c.length;k++)if(g.c[k]&&solid[g.c[k]]&&!seen[k]){const comp=[k];seen[k]=1;for(let i=0;i<comp.length;i++){const q=comp[i],x=q%w,z=((q/w)|0)%d;for(const[n,ok]of[[q-1,x>0],[q+1,x<w-1],[q-w,z>0],[q+w,z<d-1],[q-wd,q>=wd],[q+wd,q+wd<g.c.length]])if(ok&&g.c[n]&&!seen[n]){seen[n]=1;comp.push(n)}}if(comp.length<(o.miette||400))for(const q of comp)g.c[q]=0}
 for(let k=0;k<g.c.length;k++)if(g.c[k]&&!seen[k])g.c[k]=0;
 return g}
