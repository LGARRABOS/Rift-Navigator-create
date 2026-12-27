// node essai.js <vue> <sortie> <o> <q> <t> <graine> [kind] [annonce]
const R=require('./rendu.js'),V=require('./vrai.js');const[,,v,f,o,q,t,s,k='rift',p=0]=process.argv;const I=V.draw(V.scene(v,{kind:k}),'mod',+o,+q,+t,+s,+p);R.encode&&require('fs').writeFileSync(f,R.encode(I.w,I.h,I.d))
