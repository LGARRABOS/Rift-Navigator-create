// Mock-up of the temple hidden under the crash island. Local coordinates of the island (x+(-400), y+16, z+(-384) in the
// world).
const fs=require('fs');const{Grid,build,shoot}=require('../rift-village/rendu.js');
const X0=596,Z0=330,CUT=+(process.env.CUT||397),W=170,H=165,D=CUT-Z0;
const b=fs.readFileSync('ile.bin'),a=new Uint16Array(b.buffer,b.byteOffset,b.length/2),pal=JSON.parse(fs.readFileSync('ile.pal.json')).map(p=>p=='air'?null:JSON.parse(p));
const g=new Grid(W,H,D);for(let y=0;y<H;y++)for(let z=0;z<D;z++)for(let x=0;x<W;x++){const s=pal[a[(y*768+z+Z0)*832+x+X0]];if(s&&!/structure_block/.test(s[0]))g.set(x,y,z,s[0],s[1])}
let sd=11;const r=()=>(sd=(sd*1664525+1013904223)>>>0)/4294967296,pick=q=>q[(r()*q.length)|0];
const n=q=>q&&(q.includes(':')?q:'therift:'+q);
const put=(x,y,z,q,p)=>g.set(x-X0,y,z-Z0,n(Array.isArray(q)?pick(q):q),p),at=(x,y,z)=>g.name(x-X0,y,z-Z0),air=(x,y,z)=>put(x,y,z,null);
const WALL=['rift_slate_bricks','rift_slate_bricks','rift_slate_bricks','rift_slate_bricks','rift_slate_bricks','cobbled_rift_slate','polished_rift_slate'],FLOOR=['polished_rift_slate','polished_rift_slate','polished_rift_slate','rift_slate_bricks','cobbled_rift_slate'],EMB='minecraft:shroomlight',PIL='riftstone_pillar';
// room: shell of 2, hollow inside; the back is at z=zb
function room(x0,x1,y0,y1,zb,o={}){for(let x=x0-2;x<=x1+2;x++)for(let y=y0-2;y<=y1+2;y++)for(let z=zb-2;z<CUT;z++){const inn=x>=x0&&x<=x1&&y>y0&&y<=y1&&z>=zb;if(inn)air(x,y,z);else put(x,y,z,y<=y0&&x>=x0&&x<=x1?FLOOR:(o.wall||WALL))}
 for(let x=x0;x<=x1;x++)put(x,y1-3>y0+4?y1-2:y1,zb-1,'x');for(let x=x0;x<=x1;x++)put(x,y1-3>y0+4?y1-2:y1,zb-1,'brass_hull_plating');
 if(o.pil)for(let x=x0+o.pil;x<x1;x+=o.pil){for(let y=y0+1;y<=y1;y++)put(x,y,zb,PIL,{axis:'y'});put(x,y0+1,zb+1,'chiseled_riftstone');put(x,y1,zb+1,'chiseled_riftstone')}
 if(o.lamp)for(let x=x0+(o.lamp>>1);x<x1;x+=o.lamp)put(x,y1-1,zb,o.lt||'rift_lamp',{lit:true})}
const lan=(x,y,z)=>put(x,y,z,'rift_lantern',{hanging:true,waterlogged:false});
const chain=(x,y0,y1,z)=>{for(let y=y0;y<=y1;y++)put(x,y,z,'minecraft:chain',{axis:'y',waterlogged:false})};
const disc=(cx,cy,cz,R,h,q)=>{for(let x=cx-R;x<=cx+R;x++)for(let z=cz-R;z<=cz+R;z++)if(Math.hypot(x-cx,z-cz)<=R+.3)for(let y=cy;y<cy+h;y++)put(x,y,z,q)};
const cloud=(x0,x1,y,z0,z1)=>{for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)if(!((x==x0||x==x1)&&(z==z0||z==z1)))put(x,y,z,'rift_cloud')};
const stairs=(x,y,z,f,q='rift_slate_brick_stairs')=>put(x,y,z,q,{facing:f,half:'bottom',shape:'straight',waterlogged:false});
// ---- 1 well
const PZ=388;room(630,650,78,90,378,{pil:5,lamp:10});
for(let y=91;y<=106;y++)for(let x=634;x<=640;x++)for(let z=PZ-3;z<=PZ+3;z++){const m=Math.max(Math.abs(x-637),Math.abs(z-PZ));if(m<=2)air(x,y,z);else if(y<=105)put(x,y,z,y>102?'cobbled_riftstone':['cobbled_riftstone','mossy_riftstone','riftstone'])}
for(let y=91;y<=104;y++)put(637,y,PZ-2,'minecraft:ladder',{facing:'south',waterlogged:false});for(let y=79;y<91;y++)chain(637,y,y,PZ-2);
disc(637,79,PZ,2,1,'rift_moss_carpet');
// fresco of the vestibule
for(let x=642;x<=649;x++)for(let y=81;y<=86;y++){const c=Math.hypot(x-645.5,y-83.5);put(x,y,378,c<1.2?EMB:c<3?'engraved_brass':'chiseled_riftstone')}
// ---- 2 great nave
room(660,702,66,92,364,{pil:7,lamp:7});
for(let y=79;y<=84;y++)for(let z=384;z<=390;z++)for(let x=651;x<=660;x++)air(x,y,z);
for(let i=0;i<=12;i++)for(let z=383;z<=391;z++){const x=660+i,y=78-i;for(let k=67;k<y;k++)put(x,k,z,WALL);put(x,y,z,'rift_slate_brick_stairs',{facing:'west',half:'bottom',shape:'straight',waterlogged:false})}
// giant hearth, unlit, three channels
const FX=684,FZ=378;disc(FX,66,FZ,9,1,'rift_slate_bricks');disc(FX,67,FZ,6,1,'polished_rift_slate');disc(FX,68,FZ,4,3,'brass_hull_plating');disc(FX,71,FZ,5,1,'engraved_brass');disc(FX,71,FZ,3,1,'minecraft:coal_block');
for(const s of[-1,1]){for(let y=67;y<=86;y++)for(let q=0;q<3;q++)put(FX+s*(9+(y>80?-(y-80)>>1:0))+q*s*0,y,FZ-6+q,PIL,{axis:'y'});}
for(let x=FX-9;x<=FX+9;x++)for(let q=0;q<3;q++){put(x,87,FZ-6+q,'chiseled_riftstone');put(x,88,FZ-6+q,'brass_hull_plating')}
disc(FX,82,FZ-2,3,1,'brass_hull_plating');chain(FX,83,92,FZ-2);disc(FX,80,FZ-2,1,2,'engraved_brass');
for(let x=661;x<=701;x++)if(Math.abs(x-FX)>6)put(x,66,386,x<FX?EMB:(x%2?'brass_crystal_pillar':'brass_grate'),x<FX?undefined:{axis:'x'});
for(let z=364;z<372;z++)put(FX,66,z,'brass_grate');
// ---- 3 wing of the clouds, to the east: vertical tower
room(712,725,50,92,376,{lamp:7});for(let y=60;y<92;y+=9)for(const x of[712,725])put(x,y,377,'rift_lamp',{lit:true});
for(let y=67;y<=73;y++)for(let x=702;x<=712;x++)for(let z=383;z<=389;z++)air(x,y,z);
cloud(713,717,55,380,385);cloud(720,724,61,381,387);cloud(714,718,68,379,384);cloud(719,723,75,382,388);cloud(713,717,82,380,386);
for(let x=718;x<=725;x++)for(let z=376;z<=382;z++)put(x,86,z,FLOOR);put(722,87,378,'brass_crystal_pillar',{axis:'y'});put(722,88,378,EMB);
// ---- 4 wing of the conduits, under the vestibule
room(616,652,52,66,374,{pil:9,lamp:9});for(let x=628;x<=638;x++)for(let z=374;z<CUT;z++){for(let y=44;y<=52;y++)air(x,y,z);put(x,43,z,'riftstone')}
for(let y=43;y<=52;y++)for(let z=372;z<CUT;z++)for(const x of[627,639])put(x,y,z,WALL);for(let y=44;y<=52;y++)for(let x=627;x<=639;x++)put(x,y,373,WALL);
for(let x=628;x<=638;x++)for(let z=382;z<=385;z++)put(x,52,z,x<634?'brass_grate':null);
const C=(x,y,f)=>put(x,y,375,'rift_conduit_t2',f);const H1={west:true,east:true},V1={up:true,down:true};
for(let x=619;x<=648;x++)C(x,59,H1);for(const[x,y0,y1]of[[623,55,58],[632,60,63],[644,55,58]])for(let y=y0;y<=y1;y++)C(x,y,V1);C(623,59,{west:true,east:true,down:true});C(644,59,{west:true,east:true,down:true});C(632,59,{west:true,east:true,up:true});
put(618,59,375,'rift_gate_stone_lit',{});put(623,54,375,'brass_hull_plating');put(644,54,375,'brass_hull_plating');for(let y=53;y<=57;y++)for(let z=383;z<=389;z++){put(653,y,z,'brass_grate');put(654,y,z,null)}
for(let y=53;y<=60;y++)for(let x=655;x<=659;x++)for(let z=383;z<=389;z++)air(x,y,z);
for(let i=0;i<=13;i++)for(let z=384;z<=388;z++){const x=655+i,y=53+i;for(let k=y;k<=y+5;k++)if(k<66||x>=660)air(x,k,z);put(x,y-1,z,WALL);stairs(x,y,z,'east')}
// ---- 5 gallery of the watchers, under the nave
room(672,702,49,60,372,{pil:6,lamp:12});
for(let x=675;x<=699;x+=6){for(let q=-1;q<=1;q++)for(let w=0;w<3;w++)put(x+q,50,375+w,'polished_rift_slate');put(x-1,51,376,PIL,{axis:'y'});put(x+1,51,376,PIL,{axis:'y'});put(x-1,52,376,PIL,{axis:'y'});put(x+1,52,376,PIL,{axis:'y'});for(let q=-1;q<=1;q++)for(let y=53;y<=54;y++)put(x+q,y,376,q?'brass_hull_plating':'engraved_brass');for(const q of[-2,2])for(let y=52;y<=54;y++)put(x+q,y,376,'polished_rift_slate');put(x,55,376,'chiseled_riftstone');put(x,56,376,'brass_hull_plating')}
for(let x=703;x<=712;x++)for(let y=51;y<=55;y++)for(let z=383;z<=388;z++)air(x,y,z);
// ---- 6 chamber of the heart, open onto the void
const HX=714,HZ=384;for(let x=690;x<=738;x++)for(let z=354;z<CUT;z++)for(let y=0;y<=45;y++){const q=Math.hypot((x-HX)/20,(z-HZ)/24),k=y>28?1-((y-28)/17)**3*.35:1+(28-y)*.012;if(q<k)air(x,y,z)}
for(let x=694;x<=734;x++)for(let z=358;z<CUT;z++)for(let y=44;y<=47;y++)if(Math.hypot((x-HX)/20,(z-HZ)/24)<1&&y>=46)put(x,y,z,WALL);
disc(HX,30,HZ,7,1,'polished_rift_slate');disc(HX,29,HZ,6,1,'rift_slate_bricks');disc(HX,28,HZ,4,1,'rift_slate_bricks');disc(HX,27,HZ,2,1,'brass_hull_plating');disc(HX,31,HZ,2,1,'engraved_brass');
for(const[i,j]of[[-6,-3],[6,-3],[-6,3],[6,3]])chain(HX+i,31,45,HZ+j);
for(const[i,j]of[[-2,-2],[2,-2],[-2,2],[2,2]])for(let y=32;y<=34;y++)put(HX+i,y,HZ+j,PIL,{axis:'y'});
for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++)for(let k=0;k<3;k++)if(Math.abs(i)+Math.abs(j)+Math.abs(k-1)<3)put(HX+i,33+k,HZ+j,i==0&&j==0?EMB:'minecraft:orange_stained_glass');put(HX,34,HZ+1,EMB);put(HX+1,34,HZ,EMB);put(HX-1,34,HZ,EMB);put(HX,35,HZ,EMB);put(HX,34,HZ,EMB);
for(let x=694;x<=706;x++)for(let z=383;z<=385;z++)put(x,30,z,x%4?'brass_grate':'polished_rift_slate');
cloud(700,708,18,374,382);cloud(716,726,15,378,388);cloud(706,718,12,386,394);
// ---- 7 chimney, from the chamber to the workshop
const CX=736,CZ=386;for(let y=31;y<=104;y++)for(let x=CX-7;x<=CX+7;x++)for(let z=CZ-9;z<CUT;z++){const q=Math.hypot(x-CX,z-CZ),R=y>98?2.3:6;if(q<=R)air(x,y,z);else if(q<=R+2&&at(x,y,z)||q<=R+1.6)put(x,y,z,y>102&&q>R+1?undefined&&0||WALL:WALL)}
for(let x=721;x<=731;x++)for(let y=31;y<=36;y++)for(let z=382;z<=387;z++)air(x,y,z);for(let x=721;x<=742;x++)for(let z=382;z<=387;z++)if(x<731||Math.hypot(x-CX,z-CZ)<=6)put(x,30,z,FLOOR);disc(CX,30,CZ,6,1,FLOOR);
for(let i=0;i<150;i++){const t=i*.23+2,y=31+Math.floor(i*.45);if(y>98)break;for(const R of[4.6,5.4]){const x=Math.round(CX+Math.cos(t)*R),z=Math.round(CZ+Math.sin(t)*R);if(z<CUT)put(x,y,z,'rift_slate_brick_slab',{type:i%2?'top':'bottom',waterlogged:false})}if(i%14==7){const x=Math.round(CX+Math.cos(t)*6.3),z=Math.round(CZ+Math.sin(t)*6.3);if(z<CUT)put(x,y+3,z,'rift_lamp',{lit:true})}}
for(const[y,s]of[[56,-1],[74,1]])for(let x=CX+s*7-2;x<=CX+s*7+2;x++)for(let q=0;q<4;q++)for(let z=CZ-3;z<=CZ+1;z++)if(Math.abs(x-CX)>5)q?air(x,y+q,z):put(x,y,z,'polished_rift_slate');put(CX-8,57,CZ-1,'minecraft:chest',{facing:'east',type:'single',waterlogged:false});put(CX+8,75,CZ-1,'minecraft:chest',{facing:'west',type:'single',waterlogged:false});
// dead forge in the workshop, above the chimney
if(!process.env.SANSFORGE){const lit=process.env.FORGE;const fx=730,fz=368,y=105;for(let x=fx-3;x<=fx+3;x++)for(let z=fz-2;z<=fz+2;z++)for(let q=0;q<9;q++)air(x,y+q,z);
for(let x=fx-3;x<=fx+3;x++)for(let z=fz-2;z<=fz+1;z++){put(x,y,z,'rift_slate_bricks');const m=Math.abs(x-fx);if(m>=2||z<fz)for(let q=1;q<=3;q++)put(x,y+q,z,m==3?'brass_hull_plating':'rift_slate_bricks');put(x,y+4,z,'engraved_brass');if(m<3)put(x,y+5,z,'brass_hull_plating');if(m<2&&z<fz+1)for(let q=6;q<11;q++)put(x,y+q,z,'rift_slate_bricks')}
for(let x=fx-1;x<=fx+1;x++)put(x,y+1,fz,lit?EMB:'minecraft:coal_block');if(lit){for(const q of[-1,0,1])put(fx+q,y+2,fz-1,EMB);put(fx,y+2,fz,'minecraft:orange_stained_glass');for(const q of[-3,3])for(let k=1;k<4;k++)put(fx+q,y+k,fz+1,k==2?EMB:'brass_hull_plating')}for(let q=1;q<6;q++)for(let w=-1;w<2;w++)air(fx+w,y+q,fz+4);put(fx-2,y+1,fz+3,'minecraft:anvil',{facing:'north'});}
// opening in front of the shaft and the chimney, mock-up lighting (invisible sources)
if(!process.env.SANSCOUPE){for(let z=PZ+1;z<CUT;z++)for(let y=91;y<=106;y++)for(let x=633;x<=641;x++)air(x,y,z);for(let z=CZ+1;z<CUT;z++)for(let y=31;y<=112;y++)for(let x=CX-8;x<=CX+8;x++)if(y<103||Math.abs(x-CX)<3)air(x,y,z)}
const li=(x,y,z)=>{if(x>=X0&&y>0&&z<CUT&&!at(x,y,z))put(x,y,z,'maquette_lamp')},K=+(process.env.K||1);
if(K){const L=(x0,x1,y0,y1,z0,z1,s)=>{for(let x=x0;x<=x1;x+=s)for(let y=y0;y<=y1;y+=s)for(let z=z0;z<=z1;z+=s)li(x,y,z)};
L(632,648,81,88,382,394,7);L(664,700,72,91,368,395,8);L(714,724,54,90,380,394,7);L(618,650,55,64,378,394,7);L(632,634,47,50,380,390,6);L(674,700,52,59,378,394,7);L(698,732,8,42,364,394,9);L(731,741,34,96,382,390,6);L(635,639,92,103,386,390,4)}
module.exports={g,X0,Z0,CUT,build,shoot};
if(require.main===module){const q=build(g);const S=(e)=>[e[0]-X0,e[1],e[2]-Z0];const V={
 coupe:{eye:S([690,82,528]),at:S([686,69,384]),fov:52,fog:900},
 coeur:{eye:S([702,41,396]),at:S([716,31,381]),fov:88},
 nef:{eye:S([664,81,392]),at:S([686,74,374]),fov:85},
 nuages:{eye:S([719,58,396]),at:S([718,72,378]),fov:95},
 conduits:{eye:S([646,57,395]),at:S([626,57,376]),fov:85},
 forge:{eye:S([728.2,108.6,378.5]),at:S([730.6,108,368]),fov:80}};
 for(const k of process.argv.slice(2)){const v=V[k];const p=shoot(q,(process.env.OUT||k)+'.png',{w:1400,h:900,...v}).project;{const G=+(process.env.G||(k=='coupe'?.86:.66)),{decode,encode}=require('../rift-village/rendu.js'),f=(process.env.OUT||k)+'.png',t=decode(fs.readFileSync(f)),o=new Uint8Array(t.w*t.h*3);for(let i=0;i<t.w*t.h;i++)for(let c=0;c<3;c++)o[i*3+c]=255*(t.d[i*4+c]/255)**G;fs.writeFileSync(f,encode(t.w,t.h,o))}
 if(k=='coupe'){for(const[l,x,y]of[['1',637,98],['2',645,84],['3',684,80],['4',718,80],['5',634,60],['6',687,56],['7',714,34],['8',736,66],['9',736,109]])console.log(l,p([x-X0,y,CUT-Z0]).map(Math.round).join())}}}
