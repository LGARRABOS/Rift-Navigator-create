// Real blocks of the starting island, read from its tiles. region(x0,x1,z0,z1) -> Grid (local y, whole)
const fs=require('fs'),zlib=require('zlib'),R=require('./rendu.js');
const src=fs.readFileSync(R.REPO+'tools/make_waking_chart.js','utf8');const a=src.indexOf('function tile(file)'),b=src.indexOf('\n}\n',a)+2;
const tile=new Function('fs','zlib',src.slice(a,b)+';return tile')(fs,zlib);
const DIR=R.REPO+'src/main/resources/data/therift/structure/crash_island/';
exports.region=(x0,x1,z0,z1,h=232)=>{const g=new R.Grid(x1-x0,h,z1-z0);
 for(let i=x0>>6;i<=(x1-1)>>6;i++)for(let j=z0>>6;j<=(z1-1)>>6;j++){const f=DIR+`tile_${i}_${j}.nbt`;if(!fs.existsSync(f))continue;const t=tile(f);
  const pal=t.palette.map(p=>/:air$|structure_|light$|barrier/.test(p.Name)?0:g.st(p.Name,p.Properties||{})+1);
  for(const b of t.blocks){const[x,y,z]=b.pos;const X=x+i*64-x0,Z=z+j*64-z0;if(X<0||Z<0||X>=g.w||Z>=g.d||y>=h)continue;g.c[(y*g.d+Z)*g.w+X]=pal[b.state]}}
 return g};
