// The entrance of the great workshop (the team's in-game feedback, 28 December 2026: "the entrance is not great here"). Replaces the porch of grand_atelier.js, which
// had only one leaf, a striped ceiling and floor and stopped dead in the grass: symmetrical porch, two open leaves on their rail, a
// single paving from the threshold to the platform and a forecourt that joins the street. Placed after grand_atelier.js, with its own draw.
'use strict';
module.exports=function entree(k){const F=74,x0=k.VX+38,C=k.VZ+3,seed=k.s;k.s=2812;
 const S='rift_slate_bricks',P='polished_rift_slate',B='brass_hull_plating',W='dusk_planks',L='dusk_log';
 // porch: a = distance in front of the facade, d = distance to the axis
 for(const s of[-1,1])k.air(x0-4,F+8,C+s*7),k.air(x0-4,F+9,C+s*7);
 for(let a=0;a<=3;a++)for(let z=C-7;z<=C+7;z++){const x=x0-a,d=Math.abs(z-C),s=z<C?-1:1,dans=s<0?'north':'south';
  for(let y=F+1;y<=F+9;y++){const u=y-F;
   if(a==0){if(d<=4&&u<=7)k.air(x,y,z);else if(d<=5)k.put(x,y,z,u<=2?S:u>=8||u==7?B:P);else k.put(x,y,z,u<=2?S:P)}
   else if(d>=6)a==2&&d==6&&u>1&&u<9?k.put(x,y,z,u==2||u==8?B:'brass_crystal_pillar',u==2||u==8?undefined:{axis:'y'}):k.put(x,y,z,u<=2?S:u==9?B:P);
   else if(u==9)k.put(x,y,z,a==3?B:W);else k.air(x,y,z)}
  // brass arch on the facade, wooden cornice under the ceiling
  if(a==3&&d==5){k.put(x,F+8,z,B);k.st(x,F+7,z,B+'_stairs',dans,'top')}else if(a==3&&d==4)k.st(x,F+8,z,B+'_stairs',dans,'top');
  else if(a&&a<3&&d==5)k.st(x,F+8,z,'dusk_stairs',dans,'top');else if(a==0&&d==4)k.st(x,F+7,z,B+'_stairs',dans,'top');
  if(a==3){k.put(x,F+10,z,P);if(d>=6){k.st(x-1,F+1,z,'rift_slate_brick_stairs','east')}}}
 // two identical leaves, open, on a wooden rail
 for(let z=C-8;z<=C+8;z++){const x=x0+1,d=Math.abs(z-C);k.lg(x,F+8,z,'dusk_wood','z');if(d<4||d>7)continue;for(let u=1;u<=7;u++)u==1||u==4||u==7?k.put(x,F+u,z,B):d==4||d==7?k.lg(x,F+u,z,L):k.put(x,F+u,z,W)}
 // front posts removed from the platform: the steps and the condenser are seen from the street
 for(const s of[-1,1])for(let y=F+2;y<=F+5;y++)k.air(x0+3,y,C+s*2);
 // a single paving, edged with brass, from the threshold to the platform
 for(let x=x0-3;x<=x0;x++)for(let d=-5;d<=5;d++)k.put(x,F,C+d,Math.abs(d)==5||x==x0?B:(x+C+d)%2?P:S);
 // forecourt: worn slate, brick edge, then slabs rarer and rarer up to the street
 for(let a=4;a<=19;a++)for(let z=C-8;z<=C+8;z++){const x=x0-a,d=Math.abs(z-C),w=a<9?6:a<11?5:a<12?4:2.4+k.ns(a,5);if(d>w||k.gy(x,z)!=F)continue;
  const n=k.is(x,F+1,z);if(n&&!/grass$|flower|mushroom|carpet|slab|cobweb|sprout/.test(n))continue;const t=a<=11?.06:.12+(a-11)*.09;if(k.ch(t))continue;
  k.air(x,F+1,z);k.put(x,F,z,a<=11&&(d>w-1||a==4)?S:k.vn(x/2.3,z/2.3)>.66?'cobbled_rift_slate':(x+z)%2?P:S);if(a>5&&k.ch(.08))k.put(x,F+1,z,'rift_moss_carpet')}
 // two posts at the edge of the forecourt
 for(const s of[-1,1]){const x=x0-8,z=C+s*6;if(k.gy(x,z)==F&&!/log|planks|fence/.test(k.is(x,F+1,z)||'')){k.put(x,F+1,z,P);k.sl(x,F+2,z,B+'_slab')}}
 k.s=seed};
