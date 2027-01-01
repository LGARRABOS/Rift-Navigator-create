const V=require('./verif.js'),{World,B,def,render}=require('./vox.js');require('./blocs.js');
const fs=require('fs'),TB=(require('os').homedir()+'/Desktop/Rift-Navigator-create/src/main/resources/assets/therift/textures/block/');
const van={bookshelf:'bone_planks',bone_block:'bone_log',barrel:'mist_planks',chest:'mist_planks',iron_bars:'forest_dungeon_pillar',stone:'rift_slate'};
function reg(n,b){if(B[n])return;let t=van[b]||b;const s=k=>fs.existsSync(TB+k+'.png');const o={};
 if(/_slab$|_stairs$|_wall$|_fence$/.test(t)){t=t.replace(/_(slab|stairs|wall|fence)$/,'');for(const c of[t,t+'s',t+'_planks',t+'es'])if(s(c)){t=c;break}}
 if(!s(t)){for(const c of[t+'_side',t+'_top',t+'_still',t.replace('_wood','_log'),t+'_broken',t+'_sealed'])if(s(c)){t=c;break}}
 if(!s(t))t='rift_slate';o.tex=t;if(s(t+'_top'))o.top=t+'_top';
 if(/cluster|bush|sprouts|(ash|glow)_mushroom|grass$|flower|roots|lichen|ivy|fern|candle/.test(b)){if(!s(b)&&!s(b+'_lit'))return B[n]={skip:1};B[n]={cross:s(b)?b:b+'_lit',light:/cluster|glow/.test(b)?5:0};return}
 if(/_slab/.test(b))o.slab=/type=top/.test(n)?[0,.5,0,1,1,1]:/double/.test(n)?undefined:[0,0,0,1,.5,1];
 if(/_wall|fence|bars|conduit/.test(b))o.slab=[.3,0,.3,.7,1,.7];if(/_layer|carpet/.test(b))o.slab=[0,0,0,1,.12,1];if(/chest/.test(b))o.slab=[.06,0,.06,.94,.88,.94];
 if(/lamp|crystal_block|lantern/.test(b))o.light=15;if(/water/.test(b))o.light=3;B[n]=o}
module.exports=function(file,keep,o,step){const w=new World();for(let x=-20;x<220;x++)for(let z=-20;z<220;z++)for(let y=-20;y<155;y++){if(!keep(x,y,z))continue;const i=V.id(x,y,z);if(!i)continue;const n=V.names[i],b=V.nm[i];if(/air$/.test(b))continue;reg(n,b);if(B[n].skip)continue;
  o.rot?w.set(200-x,y,200-z,n):w.set(x,y,z,n)}for(const e of (o.extra||[]))w.extra.push(e);render(w,file,o)};
if(require.main===module){const v=module.exports,k=process.argv[2];
 if(k=='arbre')v('v_arbre.png',(x,y,z)=>y>66&&x<90&&z<90,{S:7,ambient:.8});
 if(k=='caverne')v('v_caverne.png',(x,y,z)=>y>34&&y<78&&x>-6&&z>-6&&x<97&&z<97&&(y<43||y<=42+Math.max(0,60-(x+z))*.9||(x+z<75&&y<75&&x+z<60)),{S:8,ambient:.6});
 if(k=='n1')v('v_n1.png',(x,y,z)=>y>38&&y<49&&(x>96||z>96||1)&&!(y==48),{S:6,ambient:.75});
 if(k=='n2')v('v_n2.png',(x,y,z)=>y>16&&y<28&&x>62&&z>62,{S:7,ambient:.75});
 if(k=='temple')v('v_temple.png',(x,y,z)=>y>18&&y<36&&x>78&&z>78&&x<134&&z<134&&!(y>21&&(x>=131&&z>95&&(z<119||z>132)||z>=131)),{S:12,ambient:.6});
 if(k=='arene')v('v_arene.png',(x,y,z)=>y>-2&&y<17&&Math.hypot(x-168,z-168)<33&&!(y>0&&Math.hypot(x-168,z-168)>28.5&&x-168+z-168>-6),{S:14,ambient:.75});
}
if(require.main===module){const v=module.exports,k=process.argv[2];
 const cut=(x0,z0,x1,z1,y,h)=>(x,Y,z)=>x>=x0&&x<=x1&&z>=z0&&z<=z1&&Y>=y-1&&Y<y+h&&(Y<y+1||(x<x1-1&&z<z1-1))&&(Y<y+h-1);
 if(k=='s1')v('v_s1.png',(x,y,z)=>y>38&&y<52&&x>95&&z<58&&!(y>42&&y>=49),{S:11,ambient:.8});
 if(k=='s2')v('v_s2.png',(x,y,z)=>y>38&&y<49&&z>95&&x<58,{S:11,ambient:.8});
 if(k=='s3')v('v_s3.png',(x,y,z)=>y>17&&y<29&&x>136&&z>66&&z<121,{S:12,ambient:.8});
 if(k=='s4')v('v_s4.png',(x,y,z)=>y>17&&y<29&&z>136&&x>66&&x<121,{S:12,ambient:.8});
 if(k=='puits')v('v_puits.png',(x,y,z)=>y>-2&&y<34&&x>122&&z>122&&z<152&&x<152&&(y<1||(x-138)+(z-138)<3),{S:14,ambient:.8});
 if(k=='visage')v('v_visage.png',(x,y,z)=>y>-1&&y<30&&Math.hypot(x-138,z-138)<13&&(y<1||(x-138)+(z-138)>-1),{S:14,ambient:.9,flip:1});
 if(k=='porte')v('v_porte.png',(x,y,z)=>y>19&&y<37&&x<136&&z<136&&x>100&&z>100&&x+z>=216&&(y<35||x+z>244)&&!(y>=35&&x+z<250),{S:16,ambient:.8,rot:1});
 if(k=='temple2')v('v_temple2.png',(x,y,z)=>y>19&&y<36&&x>94&&z>94&&x<136&&z<136&&(y<21||x+z>208||y<26)&&!(y>20&&(x<98||z<98)),{S:14,ambient:.75,rot:1});
 if(k=='escalier')v('v_escalier.png',(x,y,z)=>{const q=Math.max(0,Math.min(42,x+z-160)),f=42-q/2;return x>70&&z>70&&x<118&&z<118&&x-z<7&&x-z>-10&&x+z>156&&x+z<206&&y>f-3&&y<f+6&&(x-z>-7||1)},{S:14,ambient:.45});
}
if(require.main===module){const v=module.exports,k=process.argv[2],o=process.argv[3]||'';
 if(k=='coeur')v('v_coeur'+o+'.png',(x,y,z)=>y>19&&y<27&&x>95&&z>95&&x<133&&z<133&&!(y>20&&(x>131||z>131||Math.abs(x-122.5)<1&&Math.abs(z-104.5)<1&&y>23)),{S:17,ambient:.75});
 if(k=='forge')v('v_forge.png',(x,y,z)=>y>19&&y<27&&x>66&&z>136&&x<94&&z<162&&!(y>20&&(x>91||z>159)),{S:20,ambient:.8});
 if(k=='levier'){let p=null;for(let x=-20;x<220&&!p;x++)for(let z=-20;z<220&&!p;z++)for(let y=-20;y<155;y++)if(/lever/.test(V.nm[V.id(x,y,z)]||'')){p=[x,y,z];break}console.log('levier',p);v('v_levier'+o+'.png',(x,y,z)=>y>p[1]-4&&y<p[1]+5&&Math.abs(x-p[0])<9&&Math.abs(z-p[2])<9,{S:22,ambient:.8,rot:0})}
}
