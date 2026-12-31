const S=require('./scene.js'),fs=require('fs'),{taille,vn}=require('./decoupe.js');
const W=n=>process.argv.length<3||process.argv.includes(n),PX=+process.env.PX||1600;
function tire(n,g,c,yaw,D,o){const q=S.mv(S.turnQ(S.build(g,{dessous:10}),yaw,c),[0,0,-D]);const I=S.shoot(q,null,{layer:1,ss:2,amb:o.amb??.17,fog:99999,skyC:[1.12,1.06,1.16],eye:[0,o.haut,0],at:[0,o.vise||0,-D],fov:o.fov,w:PX,h:PX});fs.writeFileSync('sp/'+n+'.f32',Buffer.from(I.d.buffer));fs.writeFileSync('sp/'+n+'.json',JSON.stringify([I.w,I.h]));console.log(n)}
if(W('temple')){const b=[100,292,64,290];
 const g=taille(b,{ray:(x,z)=>Math.hypot((x-196)/75,z<176?(z-176)/108:(z-176)/84),y0:110,prof:44,toit:(r,x,z)=>z>184&&Math.abs(x-196)<64?999:112+64*Math.pow(Math.max(0,1-Math.abs(x-196)/75)/.42,.75),garde:(x,y,z)=>y<78&&Math.hypot(x-196,y-54,z-140)<24});
 tire('temple',g,[196-100,110,176-64],-16,700,{haut:140,vise:0,fov:19})}

if(W('village')){const b=[545,820,275,505];
 const g=taille(b,{ray:(x,z)=>Math.hypot((x-684)/(x<684?122:140),(z-392)/(z<392?108:98)),y0:98,prof:52});
 tire('village',g,[684-545,105,392-275],+(process.env.YAW||-28),900,{haut:330,vise:-4,fov:20.5})}

if(W('reef')){const b=[1024,1400,512,888],G=require('./rendu.js').Grid;
 const g=taille(b,{grille:G.load('recif.grid'),miette:4000,ray:(x,z)=>Math.pow(Math.abs((x-1212)/146)**3.2+Math.abs((z-662)/(z<662?142:134))**3.2,1/3.2),y0:100,prof:58,net:128,garde:(x,y,z)=>Math.hypot(x-1151,z-722)<62&&y>8&&y<100});
 tire('reef',g,[1212-1024,105,668-512],+(process.env.YAW||38),1000,{haut:400,vise:-12,fov:22,amb:.38})}

if(W('forest')){const b=[-960,-512,-3300,-2852],G=require('./rendu.js').Grid,cx=-770,cz=-2990;const G0=G.load('foret.grid');const a=78,g0=new G(a*2,256,a*2);g0.pal=G0.pal;g0.ix=G0.ix;
 for(let y=0;y<256;y++)for(let z=0;z<a*2;z++)for(let x=0;x<a*2;x++)g0.c[(y*a*2+z)*a*2+x]=G0.at(x+cx-a-b[0],y,z+cz-a-b[2]);
 let y0=0;for(let y=200;y>0&&!y0;y--)if(g0.at(a+50,y,a+45)&&/ash|slate/.test(g0.name(a+50,y,a+45)))y0=y;console.log('sol',y0);
 const g=taille([cx-a,cz-a],{grille:g0,roche:'therift:rift_slate',fond:'therift:rift_slate',ray:(x,z)=>Math.hypot((x-cx)/50,(z-cz)/48),y0,prof:34,croute:1});
 for(const yaw of(process.env.YAW||'-30').split(','))tire(process.env.YAW?'forest'+yaw:'forest',g,[a,y0,a],+yaw,500,{haut:105,vise:12,fov:17,amb:.34})}
