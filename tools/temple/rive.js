// Rives du bassin (28 decembre 2026, retour de Luc : une coupe droite de chaque cote du visage). L'eau s'arrete en courbe, une berge en gradins
// monte vers la colline, et la falaise autour des cascades perd ses murs d'aplomb. Le visage, ses mains et ses bras ne bougent pas.
'use strict';
module.exports=function rive({put,at,air,vn,r,ROC,CX,FZ,GY},sacre){
 const mou=/log|leaves|wood|grass$|flower|mushroom|fern|carpet|ivy|roots|berry|bulb|cluster/,D=74,Z0=FZ+8,Z1=FZ+58,eau=(x,y,z)=>/water/.test(at(x,y,z)||'');
 const top=(x,z)=>{let y=GY+72;while(y>GY-6&&(!at(x,y,z)||mou.test(at(x,y,z))||eau(x,y,z)))y--;return y};
 for(const e of[-1,1]){
  const dans=(X,z)=>{const x=CX+e*X,n=(vn(x/6,z/6,140)-.5)*.34+(vn(x/2.6,z/2.6,141)-.5)*.12;if(X<30)return true;
   return Math.hypot(X/51,(z-FZ-12)/24.5)+n*Math.min(1,(X-28)/8)<1||Math.hypot(X-54.5,z-FZ-20)<6.3+n*8||X>42&&X<56&&Math.abs(z-FZ-19-(56-X)*.12)<3.6+n*5};
  const lac=[],cle=(X,z)=>X*512+z,L=new Set();for(let X=0;X<D;X++)for(let z=Z0;z<Z1;z++)if(eau(CX+e*X,GY,z)&&!at(CX+e*X,GY+1,z)&&dans(X,z)||X>=30&&z>FZ+16&&z<FZ+33&&dans(X,z)&&top(CX+e*X,z)<=GY+1){L.add(cle(X,z));lac.push([X,z])}
  const bord=lac.filter(([X,z])=>[[1,0],[-1,0],[0,1],[0,-1]].some(([a,b])=>!L.has(cle(X+a,z+b)))),H=new Map(),A=new Map();
  for(let X=30;X<D;X++)for(let z=Z0;z<Z1;z++){const x=CX+e*X;if(L.has(cle(X,z)))continue;if(z<=FZ+16&&Math.abs(X-56)<=2+(vn(x/2,z/2,146)>.5?1:0))continue;let s=0;for(let y=GY-1;y<GY+50&&!s;y++)s=sacre.has((x*512+y-16)*512+z);if(s)continue;
   let d=99;for(const[a,b]of bord)d=Math.min(d,Math.hypot(a-X,b-z));if(d>34)continue;
   const v=z-FZ,p=v>=30?.72:v>=22?.72+(30-v)*.13:v>=15?1.76+(22-v)*.75:7+(15-v)*2.5,b=(d-.6)*p*(.75+vn(x/7,z/7,142)*.6)+(vn(x/3,z/3,143)-.5)*2*Math.max(1,p),g=3+vn(x/9,z/9,144)*2,q=b/g,h=b<=2?b:(Math.floor(q)+Math.min(1,(q-Math.floor(q))*1.8))*g;
   const t=top(x,z),c=Math.max(GY,Math.round(GY+Math.max(0,h)));A.set(cle(X,z),t);H.set(cle(X,z),t<=GY?eau(x,GY,z)?Math.min(GY+1+Math.round(d*.75),Math.max(GY+(d<2?0:1),c)):t:Math.min(t,c))}
  // pas de colonne isolee : un sommet ne depasse ses voisins que d'un bloc
  for(let q=0;q<4;q++)for(const[k,h]of[...H]){const X=k>>9,z=k&511,v=[[1,0],[-1,0],[0,1],[0,-1]].map(([a,b])=>H.get(cle(X+a,z+b))??(L.has(cle(X+a,z+b))?GY:top(CX+e*(X+a),z+b))).sort((a,b)=>b-a);if(h>v[1]+1)H.set(k,v[1]+1)}
  for(const[k,h]of H){const X=k>>9,z=k&511,x=CX+e*X,t=A.get(k);if(h==t&&!eau(x,GY,z)&&!eau(x,GY+1,z))continue;
   const pente=Math.max(...[[1,0],[-1,0],[0,1],[0,-1]].map(([a,b])=>h-(H.get(cle(X+a,z+b))??h)));
   for(let y=h+1;y<=GY+72;y++){const n=at(x,y,z);if(n&&!/leaves|log/.test(n)||n&&y<h+3)air(x,y,z)}
   const herbe=pente<=2&&vn(x/4,z/4,145)>.24;for(let y=GY-3;y<=h;y++)if(!at(x,y,z)||eau(x,y,z)||mou.test(at(x,y,z))||y>h-4)put(x,y,z,herbe?y==h?'rift_grass_block':y>h-3?'rift_dirt':ROC:y==h&&pente<=2?['mossy_riftstone','cobbled_rift_slate','rift_dirt']:['rift_slate','rift_slate','riftstone','cobbled_rift_slate','mossy_riftstone']);
   if(herbe&&r()<.12)put(x,h+1,z,'rift_short_grass')}
  for(const[X,z]of lac)if(X>=30){const x=CX+e*X;let s=0;for(let y=GY+1;y<GY+50&&!s;y++)s=sacre.has((x*512+y-16)*512+z);if(!s&&z>FZ+16)for(let y=GY+1;y<=GY+60;y++){const n=at(x,y,z);if(n&&!/leaves|log/.test(n))air(x,y,z)}for(let y=GY-2;y<GY;y++)if(!at(x,y,z))put(x,y,z,ROC);put(x,GY,z,'rift_water',{level:0})}
  // eboulis au pied de la falaise
  for(let k=0;k<16;k++){const X=36+r()*32|0,z=FZ+17+r()*18|0,h=H.get(cle(X,z));if(h===undefined||h>GY+9)continue;const R=r()<.25?1.9:1.1;for(let i=-2;i<=2;i++)for(let j=-1;j<=2;j++)for(let l=-2;l<=2;l++)if(Math.hypot(i,j,l)<R+r()*.3){const f=H.get(cle(X+i,z+l));if(f!==undefined&&h+j>f&&h+j<f+3&&(j<=0||at(CX+e*(X+i),h+j-1,z+l))&&(at(CX+e*(X+i),h+j-1,z+l)))put(CX+e*(X+i),h+j,z+l,['rift_slate','cobbled_rift_slate','mossy_riftstone'])}}
  // lierre et racines qui ne tiennent plus a rien
  for(let X=28;X<D+2;X++)for(let z=Z0-2;z<Z1+2;z++)for(let y=GY+70;y>GY;y--){const x=CX+e*X,n=at(x,y,z);if(!n||!mou.test(n)||/log|leaves/.test(n))continue;const s=(a,b,c)=>{const q=at(x+a,y+b,z+c);return q&&!mou.test(q)&&!/water/.test(q)};if(/ivy/.test(n)?!(s(1,0,0)||s(-1,0,0)||s(0,0,1)||s(0,0,-1)):/roots/.test(n)?!at(x,y+1,z):!s(0,-1,0))air(x,y,z)}
 }
 // dos de la montagne : le bloc derriere la tete finissait par un coin a angle droit ; un talus le fond dans la colline
 {const sol=(x,z)=>{let y=212;while(y>90&&(!at(x,y,z)||mou.test(at(x,y,z))||eau(x,y,z)))y--;return y},S=[];
  for(let x=CX-35;x<=CX+35;x++)S.push([x,FZ-33]);for(let z=FZ-32;z<FZ-18;z++)S.push([CX-35,z],[CX+35,z]);const Q=S.map(([x,z])=>[x,z,sol(x,z)]),N=[];
  for(let z=FZ-66;z<FZ-12;z++)for(let x=CX-64;x<=CX+64;x++){if(z>=FZ-33&&Math.abs(x-CX)<=35)continue;const t=sol(x,z);if(t<120)continue;const p=1.25+vn(x/9,z/9,150)*1.1,j=(vn(x/3,z/3,151)-.5)*3;let h=0;for(const[a,b,y]of Q)h=Math.max(h,y-Math.hypot(a-x,b-z)*p);h=Math.round(h+j-.5);if(h>t)N.push([x,z,t,h])}
  for(const[x,z,t,h]of N){for(let y=t+1;y<=h+3;y++)if(y>h?!/log|leaves/.test(at(x,y,z)||'log'):1)y>h?air(x,y,z):/_log/.test(at(x,y,z)||'')?0:put(x,y,z,y==h?'rift_grass_block':y>h-3?'rift_dirt':ROC);if(/grass_block/.test(at(x,t,z)||''))put(x,t,z,'rift_dirt');if(r()<.1&&!at(x,h+1,z))put(x,h+1,z,'rift_short_grass')}}
};
