// Terrain du village : plateau doucement bossele, aires planes fondues dans la pente, tranchee d'impact du nez.
// Aucune marche de plus d'un bloc entre deux colonnes voisines : on calcule une surface lisse, puis on l'arrondit.
'use strict';
const sm=t=>{t=Math.max(0,Math.min(1,t));return t*t*(3-2*t)};
/** pads : rectangles plans [x0,z0,x1,z1,y]. Rend le facteur de terre labouree par colonne (0 a 1). */
module.exports=function sol(k,pads){const{w,d}=k.g,X=k.VX,Z=k.VZ,S=w*d,h=new Float32Array(S),fix=new Uint8Array(S),dig=new Float32Array(S);
 for(let x=0;x<w;x++)for(let z=0;z<d;z++){const i=z*w+x,t=k.gy(x,z);h[i]=t;if(t<0){fix[i]=1;continue}
  const r=Math.hypot((x-X)/1.15,z-Z),s=1-sm((r-50)/16);h[i]=t+(74+(k.vn(x/12,z/12)-.5)*1.5-t)*s;
  // tranchee : nait en pente douce a l'ouest, se creuse vers le nez, bourrelets de terre rejetee de chaque cote
  const u=(x-(X-107))/18,l=sm(u)*(1-sm((x-(X-99))/14));if(l>0){const q=Math.abs(z-Z)+(k.vn(x/5,z/5+30)-.5)*2.4,hw=5+Math.max(0,x-X+104)*.3,e=q/hw;
   if(e<1.05)dig[i]=l*Math.min(1,(1.05-e)*4);
   h[i]+=l*(e<1?-3.2*(1-e*e)*(1-e*e*.3):0)+l*1.7*Math.exp(-(((e-1.35)/.24)**2))}
  if(r>66&&(l<=0||Math.abs(z-Z)>40)&&Math.hypot((x-X+20)/88,(z-Z)/46)>1)fix[i]=1}
 for(const[x0,z0,x1,z1,y]of pads)for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const i=z*w+x;if(k.gy(x,z)>=0){h[i]=y;fix[i]=1;dig[i]=0}}
 // lissage : les aires planes restent fixes, la pente se repartit autour
 const o=h.slice();for(let n=0;n<14;n++)for(let x=1;x<w-1;x++)for(let z=1;z<d-1;z++){const i=z*w+x;if(fix[i])continue;let s=0,c=0;for(const j of[i-1,i+1,i-w,i+w])if(k.gy(j%w,(j/w)|0)>=0){s+=h[j];c++}if(c)h[i]=h[i]*.5+s/c*.4+o[i]*.1}
 for(let x=0;x<w;x++)for(let z=0;z<d;z++){const i=z*w+x,t=k.gy(x,z);if(t<0)continue;const y=Math.round(h[i]);const b=k.is(x,t,z)||'',v=k.vn(x/3.5,z/3.5)*.7+k.vn(x/1.6+9,z/1.6)*.3;
  const top=dig[i]>.35&&v<.2+dig[i]*.42?(k.vn(x/2.2+4,z/2.2+8)>.74?'riftstone':'rift_dirt'):null;
  if(y!=t)k.level(x,z,y,top||(/grass_block|dirt/.test(b)?'rift_grass_block':b.replace('therift:','')||'rift_grass_block'));else if(top)k.put(x,t,z,top)}
 return dig};
