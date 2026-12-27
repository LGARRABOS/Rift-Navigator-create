// Paysage de plaine de l'Overworld (blocs et textures de Minecraft) pour les planches de la faille.
const {Grid,build}=require('./rendu.js'),U=require('./ui.js');
const M='minecraft:';
function plaine(N=240,o={}){const g=new Grid(N,60,N);let s=o.seed||11;const r=()=>(s=(Math.imul(s,1664525)+1013904223)>>>0)/4294967296;const top=new Int16Array(N*N);
 const H=(x,z)=>{const a=U.fbm(x/70+3,z/70+8),b=U.fbm(x/22+30,z/22);let h=8+a*(o.relief||22)+b*(o.bosses??5);const riv=Math.abs(z-N*.62-Math.sin(x/26)*13-Math.sin(x/9)*2);h=riv<16?h+(11-h)*(1-riv/16)**.7:h;return riv<5?Math.min(h,9+riv/3):h};
 for(let x=0;x<N;x++)for(let z=0;z<N;z++){const h=Math.round(H(x,z));top[z*N+x]=h;for(let y=Math.max(0,h-5);y<=h;y++)g.set(x,y,z,M+(h<12?'sand':y==h?'grass_block':y>h-3?'dirt':'stone'),y==h&&h>=12?{snowy:false}:{});for(let y=h+1;y<=11;y++)g.set(x,y,z,M+'water',{level:0});
  if(h>=12){const q=r(),f=U.fbm(x/14+70,z/14);if(q<.22)g.set(x,h+1,z,M+'short_grass');else if(q<.225+(f>.6?.05:0))g.set(x,h+1,z,M+['poppy','dandelion','cornflower','oxeye_daisy'][(r()*4)|0])}}
 const tree=(x,z)=>{const h=top[z*N+x];if(h<12)return;const b=r()<.3?'birch':'oak',t=4+((r()*3)|0);for(let y=1;y<=t+1;y++)g.set(x,h+y,z,M+b+'_log',{axis:'y'});for(let y=t-2;y<=t+1;y++){const R=y<t?2:1;for(let i=-R;i<=R;i++)for(let k=-R;k<=R;k++){if(Math.abs(i)==R&&Math.abs(k)==R&&(R==1?y>t:r()<.5))continue;if(!g.at(x+i,h+y+1,z+k))g.set(x+i,h+y+1,z+k,M+b+'_leaves',{distance:1,persistent:true})}}};
 for(let i=0;i<N*N/70;i++){const x=3+(r()*(N-6))|0,z=3+(r()*(N-6))|0;if(U.fbm(x/34+9,z/34+4)<.5+(r()<.07?-1:0))continue;if(o.free&&o.free(x,z))continue;tree(x,z)}
 return{g,top,N,quads:build(g)}}
module.exports={plaine};
