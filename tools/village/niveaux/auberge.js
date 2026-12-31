// L'auberge au niveau 1 : la grande maison bachee, trois tentes, le reste encore en ruine mais degage
'use strict';
module.exports=(u,ru,ba,Q)=>{const{k}=u,n1=k.g,inb=(x,z,b)=>x>=b[0]&&z>=b[1]&&x<=b[2]&&z<=b[3],H=[[17,134,33,167],[48,143,62,160],[21,121,36,132],[44,161,59,173]],T='therift:';
 for(let x=8;x<78;x++)for(let z=112;z<182;z++){const h=H.some(b=>inb(x,z,b)),m=inb(x,z,[17,134,33,154]);for(let y=30;y<110;y++){const a=ba.name(x,y,z),r=ru.name(x,y,z);if(a==r)continue;
  if(!h){n1.set(x,y,z,a,ba.props(x,y,z)||{});continue}
  if(m&&a){if(/_(stairs|slab)$/.test(a)&&y>54&&!r||/planks$|bricks$/.test(a)&&y>58&&!r){const f=(x+z*3)%11;n1.set(x,y,z,f==0&&z%2?T+'dusk_planks':f>8?T+'worn_airship_canvas':T+'airship_canvas',{})}else{const p=(x*7+z*3+y)%9<2&&/stone|planks/.test(a);n1.set(x,y,z,p?T+'rift_planks':a,p?{}:ba.props(x,y,z)||{})}}}}
 for(const t of[[48,126],[57,137],[51,133]])u.tente(...t)};
