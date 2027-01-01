// portico of the great stairs, seen from the square: portique.js <image>
const v=require('./vues.js'),V=require('./verif.js');
v(process.argv[2],(x,y,z)=>x>60&&z>60&&x+z>132&&x+z<178&&Math.abs(x-z)<30&&y>34&&y<56&&(y<42||!/slate|stone$|dirt|_ore|clus|root/.test(V.nm[V.id(x,y,z)])||/dungeon/.test(V.nm[V.id(x,y,z)])),{S:20,ambient:.7,rot:1});
