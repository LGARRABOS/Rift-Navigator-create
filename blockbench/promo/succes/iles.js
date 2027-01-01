const S=require('./scene.js'),fs=require('fs');
function save(n,Q,o){const I=S.shoot(Q,null,{layer:1,ss:2,fog:9000,at:[0,0,-100],eye:[0,0,0],...o});fs.writeFileSync('sp/'+n+'.f32',Buffer.from(I.d.buffer));fs.writeFileSync('sp/'+n+'.json',JSON.stringify([I.w,I.h]));console.log(n)}
const D=170,sh=(n,k,R,yaw,px=1500,dy=-14)=>save(n,S.mv(S.turnQ(S.build(k.g),yaw,[k.M+.5,k.Y-4,k.M+.5]),[0,dy,-D]),{eye:[0,26,0],at:[0,dy+4,-D],fov:2*Math.atan((R*2.6+14)/2/D)*180/Math.PI*1.12,w:px,h:px});
const W=n=>process.argv.length<3||process.argv.includes(n);
const ell=(k,cx,cy,cz,rx,ry,rz,f)=>{for(let x=Math.floor(cx-rx);x<=cx+rx;x++)for(let y=Math.floor(cy-ry);y<=cy+ry;y++)for(let z=Math.floor(cz-rz);z<=cz+rz;z++){const q=Math.hypot((x-cx)/rx,(y-cy)/ry,(z-cz)/rz);if(q<=1)f(x,y,z,q)}};
if(W('village')){const k=S.isle({R:17,H:19,seed:31,st:'isles',trees:0,hill:2,ax:1.35}),M=k.M,Y=k.Y;
 // wreck of the airship, laid along x, nose on the right
 const cy=Y+7,A=19,c=x=>{const s=(x-M)/A;return Math.abs(s)>=1?0:Math.pow(1-Math.abs(s)**2.4,.6)};
 const inn=(x,y,z)=>{const r=c(x);return r&&Math.hypot((y-cy)/(8*r),(z-M+2)/(7.5*r))<=1};
 for(let x=M-A;x<=M+A;x++)for(let z=M-12;z<=M+8;z++){const t=k.gy(x,z);for(let y=t;y<Y+18;y++){if(!inn(x,y,z))continue;if(y>t)k.air(x,y,z);const e=!(inn(x+1,y,z)&&inn(x-1,y,z)&&inn(x,y+1,z)&&inn(x,y-1,z)&&inn(x,y,z+1)&&inn(x,y,z-1));if(!e)continue;const rib=(x-M+60)%6==0,s=(x-M)/A;
   if(!rib&&y>cy-1&&k.vn(x/3+4,(y+z)/3)>.72)continue; const win=z>M&&!rib&&y>=cy&&y<=cy+1&&Math.abs(s)<.75;
   k.put(x,y,z,rib?'dusk_planks':Math.abs(s)>.9?'brass_hull_plating':win?'rift_lamp':Math.abs(y-cy+3)<1.2?'minecraft:purple_wool':k.vn(x/4,z/4+y/3)>.55?'worn_airship_canvas':'airship_canvas',win?{lit:true}:{})}}
 // fins on the left
 for(let i=0;i<8;i++)for(let j=0;j<7;j++){if(j>i+2)continue;const x=M-A+7-i;for(const[a,b]of[[j+3,0],[0,-j-3],[0,j+3]])k.put(x,cy+a,M-2+b,j>5||i==7?'brass_hull_plating':'minecraft:purple_wool')}
 // workshop door, lanterns, path
 for(let q=-2;q<=2;q++)for(let y=0;y<5;y++){const x=M+q,t=k.gy(x,M+5);for(let z=M+4;z<=M+7;z++)if(Math.abs(q)<2&&y<4)k.air(x,t+1+y,z);else if(z==M+6)k.put(x,t+1+y,z,'dusk_log',{axis:y==4?'x':'y'})}
 k.path([[M,M+6],[M+3,M+11],[M+12,M+12]],1.3);
 for(const[x,z]of[[M-5,M+9],[M+7,M+9],[M+15,M+8],[M-13,M+8]])k.lamp(x,z,'south');k.lan(M,k.gy(M,M+5)+4,M+6,true);k.put(M,k.gy(M,M+4)+1,M+3,'rift_lamp',{lit:true});
 k.tree(M-17,M+3,'mist',5,2,{});k.tree(M+19,M+1,'rift',5,2,{hang:.1});
 k.grass(()=>true,.3);k.finish();sh('village',k,20,0)}
if(W('temple')){const k=S.isle({R:15,H:21,seed:44,st:'isles',trees:0,hill:2,ax:1.2}),M=k.M,Y=k.Y;const B=['temple_stone','temple_stone','cobbled_riftstone','mossy_riftstone','riftstone'];
 // mountain behind, head in front
 for(let x=M-14;x<=M+14;x++)for(let z=M-13;z<=M+3;z++){if(k.gy(x,z)<0)continue;const r=Math.hypot((x-M)/14,(z-M+5)/9.5);const h=Math.round(26*Math.pow(Math.max(0,1-r*r),.75)*(.75+.5*k.vn(x/4+3,z/4)));for(let y=0;y<=h;y++)k.put(x,Y+y,z,y>h-1&&k.ch(.3)&&h<20?'rift_grass_block':B,{snowy:false})}
 const F=M+5,f=(x,y,z,b,p)=>{k.put(M+x,Y+y,F+z,b,p);if(x)k.put(M-x,Y+y,F+z,b,p)};
 for(let y=0;y<=21;y++){const hw=y<4?5+y*.5:y<15?7.4:7.4-(y-14)*.7;for(let x=0;x<=hw;x++){const zz=x>hw-1.5?-1:0;for(let z=-7;z<=zz;z++)f(x,y,z,B)}}
 for(let x=0;x<=8;x++)for(const y of[15,16])f(x,y,1,'temple_bricks'); // arcade
 for(let y=8;y<=15;y++){f(0,y,1,'temple_stone');f(0,y,2,y<13?'temple_stone':null);f(1,y,1,'temple_stone')}f(0,8,3,'temple_stone');f(0,9,3,'temple_stone'); // nose
 for(let x=3;x<=5;x++)for(let y=12;y<=14;y++){f(x,y,0,null);f(x,y,-1,'minecraft:black_concrete')}f(4,12,-1,'rift_crystal_block');f(4,13,-1,'rift_crystal_block');
 for(let x=0;x<=3;x++)for(let y=1;y<=6-(x==3?1:0);y++){for(let z=-3;z<=1;z++)f(x,y,z,null);f(x,y,-4,y<3?'minecraft:magma_block':'minecraft:black_concrete')}for(let x=0;x<=2;x++)f(x,1,-3,'minecraft:shroomlight');
 for(let y=1;y<=6;y++)f(4,y,1,'temple_bricks');for(let x=0;x<=4;x++)f(x,7,1,'temple_bricks');
 for(let y=6;y<17;y++)f(8,y,-1,'temple_bricks');for(let y=8;y<=10;y++)f(8,y,0,'engraved_brass');
 // fire of the summit
 let ty=0;for(let y=k.g.h-1;y>0;y--)if(k.is(M,y,M-5)){ty=y;break}for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)k.put(M+a,ty+1,M-5+b,'temple_bricks');for(const[a,b]of[[-2,-2],[2,-2],[2,2],[-2,2]])for(let q=2;q<5;q++)k.put(M+a,ty+q,M-5+b,'temple_bricks');
 for(let q=0;q<6;q++)for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)if(Math.abs(a)+Math.abs(b)<=(q<3?2:q<4?1:0))k.put(M+a,ty+2+q,M-5+b,q<2?'minecraft:shroomlight':q<4?'minecraft:shroomlight':'minecraft:glowstone');k.fire=[M,ty+4,M-5];
 k.path([[M,F+2],[M+1,F+6],[M+4,M+15]],1.6);for(const s of[-4,4])for(let q=0;q<2;q++){const z=F+3+q*4,x=M+s,t=k.gy(x,z);if(t>0){k.put(x,t+1,z,'temple_bricks');k.put(x,t+2,z,'minecraft:shroomlight')}}
 k.tree(M-13,M+8,'rift',5,2,{hang:.1});k.tree(M+14,M+7,'dusk',4,2,{});k.grass(()=>true,.3);k.finish();sh('temple',k,18,-14)}
if(W('reef')){const k=S.isle({R:16,H:18,seed:37,st:'reef',trees:0,hill:2,ax:1.3}),M=k.M,Y=k.Y;
 for(let x=0;x<k.g.w;x++)for(let z=0;z<k.g.d;z++){const t=k.gy(x,z);if(t<0)continue;const r=Math.hypot((x-M+1)/12,(z-M-4)/6.8)+(k.vn(x/4,z/4)-.5)*.3;if(r<1.3){for(let y=Y-3;y<Y+8;y++)k.air(x,y,z);if(r<1){k.put(x,Y-4,z,'reef_sand');k.put(x,Y-3,z,'reef_sand');for(const y of[Y-2,Y-1])k.put(x,y,z,'rift_water',{level:0});k.top[z*k.g.w+x]=-1}else{for(let y=Y-4;y<=Y-1;y++)k.put(x,y,z,'reef_sand');k.top[z*k.g.w+x]=Y-1}}}
 // glass bell of the arena
 const cx=M-6,cz=M-6,cy=Y+1;ell(k,cx,cy,cz,9,11,9,(x,y,z,q)=>{if(y<cy)return;const o=Math.hypot((x-cx)/8,(y-cy)/10,(z-cz)/8);const rib=x==cx||z==cz||y==cy||y==cy+6;if(o>1)k.put(x,y,z,rib?'reef_bronze':'rift_glass');else if(y==cy)k.put(x,y,z,'reef_dungeon_tiles')});for(let q=0;q<3;q++)k.put(cx,cy+11+q,cz,'reef_bronze');
 for(let q=1;q<5;q++)for(const[a,b]of[[4,4],[-4,4],[4,-4]])k.put(cx+a,cy+q,cz+b,q==4?'reef_dungeon_lamp':'reef_dungeon_bricks',{lit:true});
 try{k.mobs=S.mob(S.BB.replace((require('os').homedir()+'/Desktop/Rift-Navigator-create'),'/home/user/Rift-Navigator-create')+'reef_hermit.bbmodel',[cx+.5,cy+1,cz+.5],0,[1,.5,1],.8)}catch(e){console.log(e.message)}
 // corals
 const cor=(x,z,b,h)=>{const t=Math.max(k.gy(x,z),Y-3);for(let y=1;y<=h;y++){k.put(x,t+y,z,b);if(y>h/2)for(const[a,c]of[[1,0],[-1,0],[0,1],[0,-1]])if(k.ch(.45)){k.put(x+a,t+y,z+c,b);if(k.ch(.4))k.put(x+a*2,t+y+1,z+c*2,b)}}};
 const cb=['amber_coral_block','turquoise_coral_block','violet_coral_block','rose_coral_block'].filter(b=>fs.existsSync('/home/user/Rift-Navigator-create/src/main/resources/assets/therift/blockstates/'+b+'.json'));console.log(cb);
 for(const[x,z,h]of[[8,-2,9],[13,1,6],[11,-7,7],[-14,6,6],[-9,11,4],[3,1,5],[16,5,4],[6,12,3]])cor(M+x,M+z,k.pick(cb),h);
 k.tree(M+4,M-10,'rift',7,3,{hang:.1});k.finish();const Q=S.build(k.g);if(k.mobs)Q.push(...k.mobs);const b=S.build;save('reef',S.mv(S.turnQ(Q,14,[k.M+.5,k.Y-4,k.M+.5]),[0,-14,-D]),{eye:[0,34,0],at:[0,-10,-D],fov:2*Math.atan((19*2.6+14)/2/D)*180/Math.PI*1.12,w:1500,h:1500})}
if(W('forest')){const k=S.isle({R:15,H:21,seed:52,st:'isles',trees:0,hill:3,ax:1.25}),M=k.M,Y=k.Y;const g=k.g;
 for(let x=0;x<g.w;x++)for(let z=0;z<g.d;z++){const t=k.gy(x,z);if(t<0)continue;k.air(x,t+1,z);for(let y=t;y>0&&k.is(x,y,z);y--){const n=k.is(x,y,z);if(/hanging/.test(n)){k.air(x,y,z);continue}k.put(x,y,z,t-y<2?'rift_ash':k.vn(x/4+y/5,z/4)>.6?'cobbled_rift_slate':'rift_slate',{axis:'y'})}for(let y=t;y>0;y--)if(/hanging/.test(k.is(x,y,z)||''))k.air(x,y,z);const r=k.r();if(r<.06)k.put(x,t+1,z,'dead_rift_bush');else if(r<.3)k.put(x,t+1,z,'rift_ash_layer',{layers:k.ri(1,4)});else if(r<.33)k.put(x,t+1,z,'ash_mushroom')}
 const ln=(a,b,r0,r1)=>{const n=Math.ceil(Math.hypot(...a.map((v,i)=>b[i]-v))*2);for(let q=0;q<=n;q++){const t=q/n,p=a.map((v,i)=>v+(b[i]-v)*t),r=r0+(r1-r0)*t;ell(k,...p.map(Math.round),r+.4,r+.4,r+.4,(x,y,z)=>k.put(x,y,z,k.ch(.12)?'petrified_wood':'petrified_log',{axis:Math.abs(b[1]-a[1])>8?'y':'x'}))}};
 const G=Y+1;ln([M,G,M-2],[M-1,G+13,M-3],3.6,2.6);ln([M-1,G+13,M-3],[M+1,G+22,M-3],2.4,1.4);
 for(const[a,b,c]of[[-9,20,-1],[9,19,-5],[-5,27,-6],[7,28,0],[1,30,-3]]){const s=[M,G+(b<21?11:19),M-3],e=[M+a,G+b,M+c];ln(s,e,1.5,.5);for(let i=0;i<3;i++)ln(e,[e[0]+Math.sign(a||1)*k.ri(1,5),e[1]+k.ri(1,5),e[2]+k.ri(-4,4)],.4,.1)}
 for(let i=0;i<7;i++){const a=i/7*6.28+.3;ln([M,G+3,M-2],[M+Math.cos(a)*9,k.gy(Math.round(M+Math.cos(a)*9),Math.round(M-2+Math.sin(a)*8))+0,M-2+Math.sin(a)*8],1.6,.5)}
 for(let q=0;q<5;q++)for(let w=-1;w<=1;w++){for(let z=0;z<4;z++)k.air(M+w,G+q,M+z+1);k.put(M+w,G+q,M,'minecraft:black_concrete')}k.put(M,G+1,M,'forest_dungeon_lamp',{lit:true});for(const w of[-2,2])for(let q=0;q<5;q++)k.put(M+w,G+q,M+2,'forest_dungeon_pillar',{axis:'y'});for(let w=-2;w<=2;w++)k.put(M+w,G+5,M+2,'forest_dungeon_bricks');k.put(M,G+5,M+3,'chiseled_forest_dungeon_bricks');
 for(const[x,z,h]of[[-14,2,8],[13,4,7],[-10,-8,9],[14,-5,10]]){const t=k.gy(M+x,M+z);if(t>0){ln([M+x,t,M+z],[M+x,t+h,M+z],.3,.1);ln([M+x,t+h-3,M+z],[M+x+3,t+h,M+z],.1,.1)}}
 for(const[x,z]of[[7,6],[-7,7],[-12,-2],[10,-1],[4,10]]){const t=k.gy(M+x,M+z);if(t>0)for(let q=1;q<k.ri(3,5);q++)k.put(M+x,t+q,M+z,q%2?'rift_crystal_block':'cyan_crystal_block')}
 k.finish();sh('forest',k,19,-10,1500,-20)}
if(W('crystal')){const k=S.isle({R:11,H:17,seed:36,st:'crystal',trees:0,crystals:9,hill:4,ax:1.2});sh('crystal',k,13,0,800)}
