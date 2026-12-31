// Lit une tuile de structure (nbt compresse) et les grilles de blocs des niveaux
'use strict';
const zlib=require('zlib'),fs=require('fs'),{Grid}=require('../grid.js');
const O=[540,60,270],S=[292,130,220]; // la ville dans l'ile : origine et taille de la grille
const nbt=f=>{const b=zlib.gunzipSync(fs.readFileSync(f));let p=0;const s=()=>{const n=b.readUInt16BE(p);p+=2;const r=b.toString('utf8',p,p+n);p+=n;return r};
 const v=t=>{let r,n;switch(t){case 1:return b.readInt8(p++);case 2:r=b.readInt16BE(p);p+=2;return r;case 3:r=b.readInt32BE(p);p+=4;return r;case 4:r=b.readBigInt64BE(p);p+=8;return r;case 5:r=b.readFloatBE(p);p+=4;return r;case 6:r=b.readDoubleBE(p);p+=8;return r;case 7:n=b.readInt32BE(p);p+=4+n;return null;case 8:return s();
  case 9:{const e=b[p];n=b.readInt32BE(p+1);p+=5;const a=[];for(let i=0;i<n;i++)a.push(v(e));return a}case 10:{const o={};for(;;){const e=b[p++];if(!e)return o;const k=s();o[k]=v(e)}}case 11:n=b.readInt32BE(p);p+=4+4*n;return null;case 12:n=b.readInt32BE(p);p+=4+8*n;return null}};
 p=1;s();return v(10)};
/** La ville d'aujourd'hui, en ruine, telle que les tuiles la posent. */
const ruine=(dir,o=O,s=S)=>{const g=new Grid(...s),[x0,y0,z0]=o,[w,,d]=s;for(let i=x0>>6;i<=(x0+w-1)>>6;i++)for(let j=z0>>6;j<=(z0+d-1)>>6;j++){const f=`${dir}/tile_${i}_${j}.nbt`;if(!fs.existsSync(f))continue;const t=nbt(f),P=t.palette.map(e=>g.st(e.Name,e.Properties||{})+1);
  for(const b of t.blocks){const x=b.pos[0]+i*64-x0,y=b.pos[1]-y0,z=b.pos[2]+j*64-z0;if(g.inb(x,y,z)){g.c[g.i(x,y,z)]=/^minecraft:(air|structure_block)$/.test(g.pal[P[b.state]-1][0])?0:P[b.state];if(b.nbt)g.nbt.set(g.i(x,y,z),b.nbt)}}}return g};
/** La meme ville, dessinee entiere avant d'etre abimee (tools/village/niveaux/intacte.bin.gz). */
const intacte=(f='intacte')=>{const b=zlib.gunzipSync(fs.readFileSync(__dirname+`/${f}.bin.gz`)),n=b.readUInt32LE(0),g=new Grid(...S),mp=JSON.parse(b.toString('utf8',4,4+n)).map(([a,p])=>/^minecraft:(air|structure_block)$/.test(a)?0:g.st(a,p)+1);for(let i=0;i<g.c.length;i++){const v=b.readUInt16LE(4+n+i*2);g.c[i]=v?mp[v-1]:0}return g};
const copie=g=>{const n=Object.assign(Object.create(Grid.prototype),g);n.c=g.c.slice();n.nbt=new Map();n.pal=g.pal.slice();n.ix=new Map(g.ix);return n};
module.exports={O,S,nbt,ruine,intacte,copie};
