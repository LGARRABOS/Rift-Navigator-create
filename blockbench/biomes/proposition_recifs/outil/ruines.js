// wreck of a sea ship and whale skeleton
const T='therift:';
// S(x,y,z,name,props) in world coordinates; long hull of L blocks, lying tilted by `lean`, half buried in sand, full of
// holes
exports.ship=(S,cx,cy,cz,ang,o={})=>{const L=o.L||40,Bw=5.6,ca=Math.cos(ang),sa=Math.sin(ang),lean=o.lean??.3,cl=Math.cos(lean),sl=Math.sin(lean);const h=(a,b,c)=>{let v=Math.imul(a,374761393)+Math.imul(b,668265263)+Math.imul(c,1440662683)|0;v=Math.imul(v^v>>>13,1274126177);return((v^v>>>16)>>>0)/4294967296};
 const P=(u,v,w,n,p)=>{const v2=v*cl-w*sl,w2=v*sl+w*cl;S(Math.round(cx+u*ca-w2*sa),Math.round(cy+v2),Math.round(cz+u*sa+w2*ca),n,p)};const st=.45;
 const wd=u=>{const f=u/L*2;return Bw*(f>0?Math.pow(1-f*f*f,.6):1-.28*f*f)};
 for(let u=-L/2;u<=L/2;u+=st){const f=u/L*2,b=wd(u),keel=f>.72?(f-.72)*15:0,top=8+(f>.5?(f-.5)*7:0)+(f<-.55?4.5:0);
  for(let v=keel;v<=top;v+=st){const w=b*Math.pow(Math.min(1,(v-keel+.5)/6),.45);const hole=(Math.hypot(u-3,(v-4)*1.5)<4.5)||(v>6&&f<.5&&f>-.55&&h(Math.round(u/3),7,1)<.42);
   for(const s of[-1,1]){if(hole&&s>0||(v>5.5&&s<0&&f<.45&&f>-.5&&h(Math.round(u/4),9,2)<.4)){if(Math.abs(u%5)<.5)P(u,v,s*w,'bone_log',{axis:'y'});continue}P(u,v,s*w,Math.abs(v-top)<.5?'dusk_planks':'hull')}}
  for(let w=-b*.5;w<=b*.5;w+=st)P(u,keel,w,'hull');
  if(f<.8)for(let w=-b+.6;w<=b-.6;w+=st){const d=f<-.55?10.5:6;if(h(Math.round(u/2),Math.round(w/2),3)>(f<-.55?.12:.4))P(u,d,w,'dusk_planks')}
  if(f<-.55&&f>-.6)for(let w=-b+.6;w<=b-.6;w+=st)for(let v=6;v<10.5;v+=st)if(Math.abs(w)>1)P(u,v,w,'hull')}
 for(let v=1;v<=(o.mast||19);v+=st){P(1,v,0,'dusk_log',{axis:'y'});if(v<8)P(-11,v,0,'dusk_log',{axis:'y'})}
 for(let w=-6;w<=6;w+=st)P(1,15,w,'dusk_log',{axis:'y'});
 for(let k=0;k<9;k+=st)P(L/2-1+k,11+k*.45,0,'dusk_log',{axis:'x'});};
exports.whale=(S,cx,H,cz,ang,L=46)=>{const ca=Math.cos(ang),sa=Math.sin(ang);const at=(u,w)=>[Math.round(cx+u*ca-w*sa),Math.round(cz+u*sa+w*ca)];const B=(u,y,w,ax)=>{const[x,z]=at(u,w);S(x,Math.round(y),z,'bone_log',{axis:ax||'y'})};const g=H(cx,cz);
 for(let u=-L/2;u<=L/2;u+=.5){const f=(u+L/2)/L,y=g+7.5*Math.sin(Math.PI*Math.min(1,f*1.15+.05))-(f>.8?(f-.8)*18:0);if(!(f>.55&&f<.6))B(u,y,0,'x'),f<.7&&B(u,y,1,'x');
  if(f>.12&&f<.68&&Math.abs(u%4)<.3){const r=7.5*Math.sin(Math.PI*(f-.02)/.8);for(let a=.15;a<2.6;a+=.07)for(const s of[-1,1]){if(s>0&&Math.abs(u-2)<2.4&&a>1.1)continue;const w=s*r*Math.sin(a),yy=y-(r*1.12)*(1-Math.cos(a))*.62;const[x,z]=at(u,w);if(yy>H(x,z)-1)B(u,yy,w)}}}
 for(let u=0;u<13;u+=.5){const w=4.2*(1-u/15);for(let q=-w;q<=w;q+=.5){B(-L/2-u,g+5.2-u*.32+(Math.abs(q)<1?1:0),q,'x')}for(const s of[-1,1]){const[x,z]=at(-L/2-u,s*w);S(x,H(x,z)+1,z,'bone_log',{axis:'x'});if(u<3)for(let y=H(x,z)+1;y<g+5;y++)S(x,y,z,'bone_log',{axis:'y'})}}
 for(const s of[-1,1])for(let k=0;k<8;k+=.5){const[x,z]=at(L/2-1+k*.45,s*k);S(x,H(x,z)+1,z,'bone_log',{axis:'x'})}};
