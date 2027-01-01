// islands and airship at large size, transparent background (premultiplied)
const S=require('./scene.js'),fs=require('fs');const what=process.argv[2];
function save(n,Q,o){const I=S.shoot(Q,null,{layer:1,ss:2,fog:9000,at:[0,0,-100],eye:[0,0,0],...o});fs.writeFileSync('sp/'+n+'.f32',Buffer.from(I.d.buffer));fs.writeFileSync('sp/'+n+'.json',JSON.stringify([I.w,I.h]));console.log(n)}
const isle=(n,o,yaw,px=1300)=>{const k=S.isle(o),D=170;save(n,S.mv(S.turnQ(S.build(k.g),yaw,[k.M+.5,k.Y-4,k.M+.5]),[0,-22,-D]),{eye:[0,4,0],at:[0,-22,-D],fov:2*Math.atan((o.R*2.1+8)/D)*180/Math.PI,w:px,h:px})};
if(what=='ship')for(const[n,yaw,ey]of[['ship',14,-10],['ship34',42,-22]]){const k=S.ship();save(n,S.mv(S.turnQ(S.build(k.g),yaw,[37,15,12]),[0,0,-90]),{eye:[0,ey,0],at:[0,0,-90],fov:36,w:2400,h:1300})}
else isle(...{a:['isle_a',{R:15,H:22,seed:31,st:'isles',trees:5,hill:6,ax:1.25},25],b:['isle_b',{R:12,H:19,seed:37,st:'reef',trees:3,hill:4,ax:1.2},-20],c:['isle_c',{R:10,H:17,seed:36,st:'crystal',trees:0,crystals:7,hill:4},0,1000],d:['isle_d',{R:9,H:15,seed:26,st:'isles',trees:3,hill:3},10,900]}[what]);
