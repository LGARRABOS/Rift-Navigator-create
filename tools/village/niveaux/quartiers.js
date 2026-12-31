// Ce que chaque quartier devient, niveau par niveau. u = outils.js ; coordonnees de la grille de la ville (ile - [540,60,270]).
'use strict';
const veg=n=>!n||/leaves|grass$|flower|roots|sprouts|fern|mushroom$|ivy|tendrils/.test(n);
// gravats : petits morceaux poses a meme le sol, hors des batiments
const gravats=(u,[x0,z0,x1,z1],garde=()=>false)=>{const{k}=u;for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++){const y=k.gy(x,z);if(y<0||garde(x,z))continue;let h=0;while(h<4&&k.is(x,y+1+h,z)&&!veg(k.is(x,y+1+h,z)))h++;
 if(h==0||h>3||k.is(x,y+1+h,z)&&!veg(k.is(x,y+1+h,z)))continue;let ok=true;for(let v=1;v<=h;v++)if(!/^therift:(.*_(planks|bricks|slab|stairs|log|wood)|cobbled_riftstone|mossy_riftstone|white_banded_stone|worn_airship_canvas|airship_canvas)$/.test(k.is(x,y+v,z)))ok=false;if(!ok)continue;
 let mur=0;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const n=k.is(x+a,k.gy(x+a,z+b)+4,z+b);if(n&&!veg(n))mur++}if(mur)continue;for(let v=1;v<=h;v++)k.air(x,y+v,z)}};
const lit=(u,x,y,z,f,c)=>{const D={north:[0,-1],south:[0,1],west:[-1,0],east:[1,0]}[f];u.k.put(x,y,z,'minecraft:'+c+'_bed',{facing:f,part:'foot',occupied:false});u.k.put(x+D[0],y,z+D[1],'minecraft:'+c+'_bed',{facing:f,part:'head',occupied:false})};
// billot de bucheron : on y fend le bois
const billot=(u,x,z)=>{const y=u.gy(x,z);for(let v=1;v<4;v++)u.k.air(x,y+v,z);u.k.lg(x,y+1,z,'dusk_log')};
const lampe=(u,x,z)=>{const{k}=u,y=u.gy(x,z);for(let v=1;v<6;v++)k.air(x,y+v,z);for(let v=1;v<4;v++)k.put(x,y+v,z,'dusk_fence',{});k.lan(x,y+4,z)};
// champ : rangs semes separes par des planches, d'ou l'on travaille
const champ=(u,a,b,c,d,t,age=3)=>{const{k}=u;for(let x=a;x<=c;x++)for(let z=b;z<=d;z++){const y=k.gy(x,z);if(y<0)continue;for(let v=1;v<5;v++)k.air(x,y+v,z);(z-b)%4==3?k.put(x,y,z,'dusk_planks'):(k.put(x,y,z,'rift_farmland',{moisture:7}),k.put(x,y+1,z,t,{age}))}};
module.exports={gravats,lit,
lumber:{box:[19,1,65,43],ordre:1,
 n1:u=>{u.habite([17,0,65,48],[[26,0,41,16],[36,31,51,40]]);gravats(u,[40,8,64,40]);u.tente(52,33);u.feu(50,36);u.caisses(43,12);u.pile(48,18,'x',5,3);billot(u,46,22);billot(u,53,24);billot(u,47,28);lampe(u,44,19);lampe(u,56,29)},
 n2:u=>{gravats(u,[40,8,64,40]);const{k}=u;u.halle(47,9,13,7,{roof:'mist',H:4});u.pile(49,11,'x',5,3);u.pile(56,24,'x',6,3);u.pile(58,33,'z',5,3,['mist_planks','rift_planks']);billot(u,46,22);billot(u,53,24);billot(u,47,28);billot(u,52,29);lampe(u,44,19);lampe(u,56,29);lampe(u,50,34);u.caisses(43,12)}},
inn:{box:[13,125,67,179],ordre:2,
 n1:null,n2:u=>{}},
// meme tirage que la ruine : les bouts de toile du toit bouchent ses trous
warehouse:{box:[0,187,44,219],ordre:3,
 n1:u=>{u.k.s=31;require('../entrepot.js')(u.k,1,0)},
 n2:u=>{u.k.s=31;require('../entrepot.js')(u.k,2,0)}},
gardens:{box:[55,27,94,84],ordre:4,
 n1:u=>{u.habite([52,25,98,84],[[59,39,73,54],[75,52,95,64]]);gravats(u,[55,55,94,80]);u.tente(57,57);u.feu(66,58);u.caisses(72,62);champ(u,77,41,86,46,'shard_wheat')},
 n2:u=>{u.serre(77,54,94,63,4);champ(u,77,41,95,50,'shard_wheat');champ(u,77,66,94,73,'lantern_berries');champ(u,56,56,64,61,'shard_wheat')}}};
