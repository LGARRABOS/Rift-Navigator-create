// node animv.js <part> <parts> : meme animation que les planches, avec le vrai code
const fs=require('fs'),{scene,dump,line,paint}=require('./vrai.js');const[,,a,b]=process.argv,sc=scene('anim'),n=84,L=[],F=[];const i0=Math.floor(n*a/b),i1=Math.floor(n*(+a+1)/b);
for(let i=i0;i<i1;i++){const o=Math.min(1,(i+1)/40),q=i<68?0:(i-67)/15,f='dump/a'+i;F.push([f,q>=1]);L.push(line(sc,q>=1?.0001:o,q>=1?0:Math.min(q,.99),i/10,f,3))}console.log(dump(L).split('\n').slice(-2)[0]);
fs.writeFileSync('animv.'+a,Buffer.concat(F.map(([f])=>{const I=paint(sc,f);fs.unlinkSync(f);return Buffer.from(I.d)})));
