// La voie des braseros : tetes de pierre a la sortie de la gorge, puis chemin pave autour de l'aire (laissee libre pour les epaves)
// jusqu'au nez du dirigeable du village. Rend les braseros dans l'ordre ou le feu les gagne.
'use strict';
module.exports=function voie(m,ext){const{put,at,air,box,vn,r,F,PEAU,SA,DAL,LA,GR,GY}=m,{bras}=ext;
 const mou=/log|leaves|wood|grass$|flower|mushroom|fern|carpet|ivy|roots|berry|bulb/;
 const sol=(x,z)=>{let y=150;while(y>70&&(!at(x,y,z)||mou.test(at(x,y,z))))y--;return y};
 // ---- tetes de pierre, sœurs du geant ; celle du sud est brisee
 const tete=(cx,cz,brisee)=>{const s=.42,yb=GY-1;for(let x=cx-6;x<=cx+15;x++)for(let z=cz-14;z<=cz+14;z++)for(let y=GY+1;y<GY+42;y++)if(x>cx-2&&y>sol0(x,z))air(x,y,z);
  for(let i=-14;i<=14;i++)for(let j=0;j<=36;j++){const X=i/s,Y=95+j/s,coupe=brisee&&j>17+i*.35+vn(i/3,j/3,61)*3;if(coupe)continue;const f=F(X,Y),h=1-(Math.abs(X)/28.5)**2-((Y-126)/41)**2,front=Y>145+X*X*.012,cote=Math.abs(X)>21.5;let d=f>-3?f*s:-9,q=null;
   if(h>0&&(front||cote)){d=Math.max(d,(front?13.5*Math.sqrt(h)+3:9*Math.sqrt(h)+4)*s);q=front?(Math.floor((Y-X*X*.012-146)/3.5)%2==0?LA:SA):j%4==0?LA:'riftstone_bricks'}
   if(d<-2)continue;for(let k=-9;k<=Math.round(d);k++)put(cx+k,yb+j,cz-i,q||PEAU(i,j,k));const oe=Math.abs(Math.abs(X)-9.2)<2.4&&Math.abs(Y-133)<1.6;if(oe)put(cx+Math.round(d),yb+j,cz-i,'ember_channel')}
  if(brisee)for(let k=0;k<40;k++){const x=cx+8+(r()*13|0),z=cz-8+(r()*16|0),y=sol(x,z);if(y>GY+8)continue;const R=r()<.3?1:0;box(x-R,x+R,y+1,y+1+R,z-R,z+R,k%5?PEAU(x,y,z):LA)}};
 const sol0=()=>GY-1;
 tete(318,322,false);tete(314,357,true);
 // ---- chemin
 const P=[[332,344],[334,330],[336,316],[352,310],[380,309],[410,308],[440,310],[464,316],[474,336],[476,362],[478,386],[500,398],[552,386],[605,374],[626,383]],pts=[];
 for(let i=0;i<P.length-1;i++){const n=Math.ceil(Math.hypot(P[i+1][0]-P[i][0],P[i+1][1]-P[i][1]));for(let k=0;k<n;k++){const t=k/n,p=[P[i-1]||P[i],P[i],P[i+1],P[i+2]||P[i+1]];pts.push([0,1].map(c=>.5*(2*p[1][c]+(p[2][c]-p[0][c])*t+(2*p[0][c]-5*p[1][c]+4*p[2][c]-p[3][c])*t*t+(3*p[1][c]-p[0][c]-3*p[2][c]+p[3][c])*t*t*t)))}}
 // hauteurs adoucies : jamais plus d'une marche
 let h=pts.map(([x,z])=>sol(Math.round(x),Math.round(z)));for(let n=0;n<60;n++)h=h.map((v,i)=>i&&i<h.length-1?(h[i-1]+v*2+h[i+1])/4:v);
 const cases=new Map();pts.forEach(([x,z],i)=>{for(let a=-7;a<=7;a++)for(let b=-7;b<=7;b++){const X=Math.round(x)+a,Z=Math.round(z)+b,d=Math.hypot(X-x,Z-z),k=X*1000+Z;if(d>7)continue;const o=cases.get(k);if(!o||d<o.d)cases.set(k,{X,Z,d,h:h[i],i})}});
 for(const{X,Z,d,h:v}of cases.values()){const s=sol(X,Z),t=d<2.6?Math.round(v):Math.round(v+(s-v)*Math.min(1,(d-2.6)/4.4));if(at(X,s,Z)&&/water/.test(at(X,s,Z)))continue;const dessus=at(X,s,Z);
  if(d<3.4)for(let y=t+1;y<=Math.max(s,t)+9;y++)if(at(X,y,Z)&&!/water/.test(at(X,y,Z)))air(X,y,Z);
  if(t<s)for(let y=t+1;y<=s+1;y++){if(!at(X,y,Z)||!/log/.test(at(X,y,Z)))air(X,y,Z)}else for(let y=s;y<t;y++)put(X,y,Z,'rift_dirt');
  const pave=d<1.8?.88:d<2.7?.5:0;if(t!=s||r()<pave)put(X,t,Z,r()<pave?DAL:dessus&&/stone|slate/.test(dessus)?dessus:'rift_grass_block')}
 const br=[];for(let i=10;i<pts.length-3;i+=21){const[x,z]=pts[i],q=pts[i+1],dx=q[0]-x,dz=q[1]-z,l=Math.hypot(dx,dz)||1,e=br.length%2?1:-1,X=Math.round(x-dz/l*3.6*e),Z=Math.round(z+dx/l*3.6*e),y=sol(X,Z);if(X>335&&X<465&&Z>319&&Z<449)continue;for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)for(let c=1;c<9;c++)if(at(X+a,y+c,Z+b))air(X+a,y+c,Z+b);bras(X,y+1,Z);for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)for(let c=y;c>y-3;c--)if(!at(X+a,c,Z+b))put(X+a,c,Z+b,'rift_dirt');br.push([X,y+5,Z])}
 return{br,pts:pts.map(([x,z],i)=>[Math.round(x),Math.round(h[i]),Math.round(z)])}};
