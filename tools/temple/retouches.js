// Touch-ups made by hand in the workshop dimension (batches approved by the team), placed at the very end: they have the last word over the drawing of the
// other scripts and change nothing in their random draws. One file per batch, retouches/<date>.json, in the order of the dates: lines
// {avant, apres, p: world positions}, taken from the batch's releve.json. A cell whose earlier block has changed since is reported, and placed
// anyway: the script that draws it has moved, to be reviewed by hand.
'use strict';
const fs=require('fs'),path=require('path'),O=[-400,16,-384];                      // corner of the island (RiftWorld.ISLAND_ORIGIN)
const lire=s=>{const[,n,p]=/^([^[]+)(?:\[(.*)\])?$/.exec(s);return{n,p:p?Object.fromEntries(p.split(',').map(e=>e.split('='))):{}}};
module.exports=function retouches({put,at,air,props},DIR=path.join(__dirname,'retouches')){let n=0;const ecarts=[];if(!fs.existsSync(DIR))return 0;
 for(const f of fs.readdirSync(DIR).filter(f=>f.endsWith('.json')).sort())for(const l of JSON.parse(fs.readFileSync(path.join(DIR,f),'utf8'))){const a=lire(l.avant),b=lire(l.apres);
  for(const p of l.p){const[x,y,z]=p.map((v,i)=>v-O[i]),nom=(at(x,y,z)||'air').replace(/^therift:/,''),q=props(x,y,z)||{};
   if(nom!=a.n||Object.keys(a.p).some(k=>String(q[k])!=a.p[k]))ecarts.push(f+' '+p.join(' ')+' : '+nom+' au lieu de '+l.avant);
   if(b.n=='air')air(x,y,z);else put(x,y,z,b.n,b.p);n++}}
 console.log('retouches :',n,'blocs'+(ecarts.length?', '+ecarts.length+' a revoir :\n  '+ecarts.slice(0,20).join('\n  '):''));
 return n};
