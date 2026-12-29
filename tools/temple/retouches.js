// Retouches faites a la main dans la dimension atelier (envois valides de Luc), posees tout a la fin : elles ont le dernier mot sur le dessin des
// autres scripts et ne changent rien a leur tirage au hasard. Un fichier par envoi, retouches/<date>.json, dans l'ordre des dates : lignes
// {avant, apres, p: positions du monde}, reprises du releve.json de l'envoi. Une case dont le bloc d'avant a change depuis est signalee, et posee
// quand meme : le script qui la dessine a bouge, a revoir a la main.
'use strict';
const fs=require('fs'),path=require('path'),O=[-400,16,-384];                      // coin de l'ile (RiftWorld.ISLAND_ORIGIN)
const lire=s=>{const[,n,p]=/^([^[]+)(?:\[(.*)\])?$/.exec(s);return{n,p:p?Object.fromEntries(p.split(',').map(e=>e.split('='))):{}}};
module.exports=function retouches({put,at,air,props},DIR=path.join(__dirname,'retouches')){let n=0;const ecarts=[];if(!fs.existsSync(DIR))return 0;
 for(const f of fs.readdirSync(DIR).filter(f=>f.endsWith('.json')).sort())for(const l of JSON.parse(fs.readFileSync(path.join(DIR,f),'utf8'))){const a=lire(l.avant),b=lire(l.apres);
  for(const p of l.p){const[x,y,z]=p.map((v,i)=>v-O[i]),nom=(at(x,y,z)||'air').replace(/^therift:/,''),q=props(x,y,z)||{};
   if(nom!=a.n||Object.keys(a.p).some(k=>String(q[k])!=a.p[k]))ecarts.push(f+' '+p.join(' ')+' : '+nom+' au lieu de '+l.avant);
   if(b.n=='air')air(x,y,z);else put(x,y,z,b.n,b.p);n++}}
 console.log('retouches :',n,'blocs'+(ecarts.length?', '+ecarts.length+' a revoir :\n  '+ecarts.slice(0,20).join('\n  '):''));
 return n};
