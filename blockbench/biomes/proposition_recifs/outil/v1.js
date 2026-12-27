const S=require('./scene.js');const{R,build,shoot}=S;const k=process.argv[2];
const P=S.SPILL[0][1];console.log('chute',P[0],P[P.length-1],P.length);
if(k=='o'){const W=S.world(-70,-330,330,250,20,115);const q=build(W.g);console.log(q.length);const v=(e,a,f,o={})=>shoot(q,`out/${f}.png`,{eye:[e[0]+70,e[1]-20,e[2]+330],at:[a[0]+70,a[1]-20,a[2]+330],w:1600,h:900,ss:2,fog:700,...o});
 v([215,178,-425],[95,88,-215],'ile_nouvelle',{fov:52})}
if(k=='a'){const W=S.worldOld(-70,-330,330,250,20,140);const q=build(W.g);shoot(q,'out/ile_avant.png',{eye:[285,158,-95],at:[165,68,115],w:1600,h:900,ss:2,fog:700,fov:52})}
