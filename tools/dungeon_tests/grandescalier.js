// coupe du grand escalier dans son axe (x = z) : une lettre par case, # plein, . air ; puis hauteur libre au-dessus des marches ; usage : node grandescalier.js
const V=require('./verif.js'),n=(x,y,z)=>V.nm[V.id(x,y,z)]||'';
for(let y=57;y>=20;y--){let s='';for(let k=66;k<=106;k++){const b=n(k,y,k);s+=/air/.test(b)?'.':/lamp/.test(b)?'L':/slab/.test(b)?'_':'#'}console.log(String(y).padStart(3),s)}
let min=99,at;for(let x=76;x<=101;x++)for(let z=76;z<=101;z++){const s=x+z-160;if(s<0||s>40||Math.abs(x-z)>5)continue;let y=42-Math.floor(s/2)-1;while(!/air/.test(n(x,y,z)))y++;let h=0;while(/air|roots|ivy/.test(n(x,y+h,z)))h++;if(h<min){min=h;at=[x,y,z]}}console.log('hauteur libre mini',min,at+'');
