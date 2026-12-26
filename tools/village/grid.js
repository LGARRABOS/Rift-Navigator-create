// Zone de blocs de travail du village : etats en palette, donnees d'entite de bloc a part
'use strict';
class Grid{constructor(w,h,d){this.w=w;this.h=h;this.d=d;this.c=new Uint16Array(w*h*d);this.pal=[];this.ix=new Map();this.nbt=new Map()}
 st(n,p={}){const e=Object.keys(p).sort().map(k=>[k,String(p[k])]),k=n+JSON.stringify(e);let i=this.ix.get(k);if(i===undefined){i=this.pal.length;this.pal.push([n,Object.fromEntries(e)]);this.ix.set(k,i)}return i}
 i(x,y,z){return(y*this.d+z)*this.w+x}inb(x,y,z){return x>=0&&y>=0&&z>=0&&x<this.w&&y<this.h&&z<this.d}
 set(x,y,z,n,p,nbt){if(!this.inb(x,y,z))return;const k=this.i(x,y,z);if(nbt)this.nbt.set(k,nbt);else this.nbt.delete(k);this.c[this.i(x,y,z)]=!n||n=='minecraft:air'?0:this.st(n,p)+1}
 at(x,y,z){return this.inb(x,y,z)?this.c[this.i(x,y,z)]:0}name(x,y,z){const s=this.at(x,y,z);return s?this.pal[s-1][0]:null}props(x,y,z){const s=this.at(x,y,z);return s?this.pal[s-1][1]:null}
}
module.exports = { Grid };
