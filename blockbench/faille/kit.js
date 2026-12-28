const{Grid,build,shoot}=require('./rendu.js');
const T='therift:',M='minecraft:',D={north:[0,-1],south:[0,1],west:[-1,0],east:[1,0]},OP={north:'south',south:'north',east:'west',west:'east'},R4=['north','east','south','west'];
class Kit{
 constructor(seed=7){this.g=Grid.load('terrain.vox');this.s=seed;const g=this.g;this.top=new Int16Array(g.w*g.d).fill(-1);for(let x=0;x<g.w;x++)for(let z=0;z<g.d;z++){for(let y=g.h-1;y>=0;y--){const n=g.name(x,y,z);if(n&&/grass_block|dirt|stone|slate|ore|clay|sand|gravel/.test(n)&&!/slab/.test(n)){this.top[z*g.w+x]=y;break}}}
  this.VX=108;this.VZ=94;this.VY=74}
 r(){this.s=(this.s*1664525+1013904223)>>>0;return this.s/4294967296}ch(p){return this.r()<p}pick(a){return a[(this.r()*a.length)|0]}ri(a,b){return a+((this.r()*(b-a+1))|0)}
 gy(x,z){return x<0||z<0||x>=this.g.w||z>=this.g.d?-1:this.top[z*this.g.w+x]}
 n(b){return b.includes(':')?b:T+b}
 put(x,y,z,b,p){this.g.set(x,y,z,b&&this.n(Array.isArray(b)?this.pick(b):b),p)}
 air(x,y,z){this.g.set(x,y,z,null)}is(x,y,z){return this.g.name(x,y,z)}
 soft(x,y,z,b,p){if(!this.is(x,y,z))this.put(x,y,z,b,p)}
 st(x,y,z,b,f,h='bottom',s='straight'){this.put(x,y,z,b,{facing:f,half:h,shape:s,waterlogged:false})}
 sl(x,y,z,b,t='bottom'){this.put(x,y,z,b,{type:t,waterlogged:false})}
 lg(x,y,z,b,a='y'){this.put(x,y,z,b,{axis:a})}
 td(x,y,z,b,f,o=true,h='bottom'){this.put(x,y,z,b,{facing:f,open:o,half:h,powered:false,waterlogged:false})}
 lan(x,y,z,h=false){this.put(x,y,z,'rift_lantern',{hanging:h,waterlogged:false})}
 leaf(x,y,z,k){this.soft(x,y,z,k+'_leaves',{distance:1,persistent:true,waterlogged:false})}
 fill(x0,y0,z0,x1,y1,z1,b,p){for(let x=Math.min(x0,x1);x<=Math.max(x0,x1);x++)for(let y=Math.min(y0,y1);y<=Math.max(y0,y1);y++)for(let z=Math.min(z0,z1);z<=Math.max(z0,z1);z++)this.put(x,y,z,b,p)}
 // efface les arbres d'une zone et tout ce qui depasse du sol
 clear(f){const g=this.g;for(let x=0;x<g.w;x++)for(let z=0;z<g.d;z++)if(f(x,z)){const t=this.gy(x,z);if(t>=0)for(let y=t+1;y<g.h;y++)if(g.at(x,y,z))this.air(x,y,z)}}
 level(x,z,y,topB='rift_grass_block',under='rift_dirt'){const t=this.gy(x,z);if(t<0)return;for(let k=t+1;k<y;k++)this.put(x,k,z,y-k<4?under:'riftstone');for(let k=y+1;k<=Math.max(t,y)+14;k++)this.air(x,k,z);this.put(x,y,z,topB);if(y>0&&/grass_block/.test(this.is(x,y-1,z)||''))this.put(x,y-1,z,under);this.top[z*this.g.w+x]=y}
 ns(x,z){let h=Math.imul(x*374761393+z*668265263|0,1274126177);h^=h>>>15;return(h>>>0)/4294967296}
 vn(x,z){const i=Math.floor(x),j=Math.floor(z),s=t=>t*t*(3-2*t),u=s(x-i),v=s(z-j);return(this.ns(i,j)*(1-u)+this.ns(i+1,j)*u)*(1-v)+(this.ns(i,j+1)*(1-u)+this.ns(i+1,j+1)*u)*v}
 path(pts,w,mix=['polished_riftstone','small_riftstone_bricks','small_riftstone_bricks','cobbled_riftstone','riftstone','mossy_riftstone'],edge=.35){const C=new Map();for(let i=0;i+1<pts.length;i++){const[a,b]=pts[i],[c,d]=pts[i+1],n=Math.ceil(Math.hypot(c-a,d-b)*2);for(let k=0;k<=n;k++){const px=a+(c-a)*k/n+(this.vn(k/12+a,b)-.5)*2,pz=b+(d-b)*k/n+(this.vn(k/12,b+a+40)-.5)*2;for(let x=Math.floor(px-w-1);x<=px+w+1;x++)for(let z=Math.floor(pz-w-1);z<=pz+w+1;z++){const r=Math.hypot(x-px,z-pz);if(r<=w)C.set(x+','+z,Math.min(C.get(x+','+z)??9,r/w))}}}
  for(const[k,r]of C){const[x,z]=k.split(',').map(Number),y=this.gy(x,z);if(y<0)continue;const b=this.is(x,y,z);if(!/grass_block|dirt|riftstone$|abyss_stone/.test(b||''))continue;if(r>.72&&this.ch(edge))continue;if(this.is(x,y+1,z)&&!/grass|slab/.test(this.is(x,y+1,z)))continue;this.air(x,y+1,z);this.put(x,y,z,mix)}
  // demi-marches
  for(const k of C.keys()){const[x,z]=k.split(',').map(Number),y=this.gy(x,z);if(y<0||this.is(x,y+1,z))continue;for(const f in D){const[dx,dz]=D[f];if(C.has((x+dx)+','+(z+dz))&&this.gy(x+dx,z+dz)==y+1){this.sl(x,y+1,z,'small_riftstone_brick_slab');break}}}}
 // arbre a houppier en boules
 tree(x,z,kind,h,r,o={}){const y=o.y??this.gy(x,z);if(y<0)return;const log=kind+'_log',lf=kind;let cx=x,cz=z;const lean=[(this.r()-.5)*.35,(this.r()-.5)*.35];for(let k=1;k<=h;k++){this.lg(Math.round(cx),y+k,Math.round(cz),log);if(h>8&&k<3)for(const f in D)if(this.ch(.7))this.lg(x+D[f][0],y+k-1+(k==2&&this.ch(.5)?1:0),z+D[f][1],log);cx+=lean[0]*k/h;cz+=lean[1]*k/h}
  const blob=(a,b,c,R)=>{for(let i=-R-1;i<=R+1;i++)for(let j=-R;j<=R;j++)for(let k=-R-1;k<=R+1;k++){const q=Math.hypot(i,j*1.45,k)+(this.r()-.5)*.9;if(q<=R)this.leaf(Math.round(a+i),Math.round(b+j),Math.round(c+k),lf)}};
  blob(cx,y+h+r*.35,cz,r);const n=Math.round(r*1.3);for(let i=0;i<n;i++){const a=i/n*6.28+this.r(),d=r*(.7+this.r()*.45),yy=y+h-r*.2+this.r()*r*.5;const ex=cx+Math.cos(a)*d,ez=cz+Math.sin(a)*d;for(let t=0;t<1;t+=.2)this.lg(Math.round(cx+(ex-cx)*t),Math.round(y+h-1+(yy-y-h+1)*t),Math.round(cz+(ez-cz)*t),log,Math.abs(ex-cx)>Math.abs(ez-cz)?'x':'z');blob(ex,yy,ez,r*.62)}
  if(o.hang)for(let i=-r-2;i<=r+2;i++)for(let k=-r-2;k<=r+2;k++)if(this.ch(o.hang)){for(let yy=y+h+r;yy>y+3;yy--)if(/_leaves/.test(this.is(Math.round(cx)+i,yy,Math.round(cz)+k)||'')&&!this.is(Math.round(cx)+i,yy-1,Math.round(cz)+k)){for(let q=1;q<=this.ri(1,3);q++)this.soft(Math.round(cx)+i,yy-q,Math.round(cz)+k,'hanging_roots_plant');break}}}
 // lampadaire
 lamp(x,z,arm){const y=this.gy(x,z);if(y<0||this.is(x,y+1,z)&&!/grass|slab/.test(this.is(x,y+1,z)))return;this.put(x,y+1,z,'riftstone_brick_wall');for(let k=2;k<=4;k++)this.put(x,y+k,z,'dusk_fence');const[dx,dz]=D[arm||this.pick(R4)];this.put(x,y+5,z,'dusk_fence');this.put(x+dx,y+5,z+dz,'dusk_fence');this.lan(x+dx,y+4,z+dz,true)}
 /** Maison a pans de bois. ridge 'x'|'z' ; (x,z) coin mini ; L le long du faite, W en travers (impair) ; door {side:'a0'|'a1'|'b0'|'b1',at}. */
 house(o){const{x,z,L,W,ridge='x'}=o,F=o.floors||1,H=o.H||4;const at=(a,b)=>ridge=='x'?[x+a,z+b]:[x+b,z+a];const dir=ridge=='x'?{a0:'west',a1:'east',b0:'north',b1:'south'}:{a0:'north',a1:'south',b0:'west',b1:'east'};const AA=ridge,BA=ridge=='x'?'z':'x';
  const base=o.base||['small_riftstone_bricks','small_riftstone_bricks','cobbled_riftstone','mossy_riftstone'],wall=o.wall||'white_banded_stone',fr=o.frame||'dusk_log',roof=o.roof||'rift_slate_brick',trim=o.trim||'dusk',plk=o.floor||'dusk_planks',rfull=o.roofFull||({rift_slate_brick:'rift_slate_bricks',dusk:'dusk_planks',rift:'rift_planks',polished_rift_slate:'polished_rift_slate',small_riftstone_brick:'small_riftstone_bricks',brass_hull_plating:'brass_hull_plating',mist:'mist_planks',cobbled_rift_slate:'cobbled_rift_slate'})[roof],tfull=trim+'_planks';
  let g=o.y;if(g===undefined){g=-1;let s=[];for(let a=0;a<L;a++)for(let b=0;b<W;b++){const q=this.gy(...at(a,b));if(q>=0)s.push(q)}s.sort((a,b)=>a-b);g=s[(s.length*.6)|0]}
  const P=(a,b,y,n,p)=>{const[X,Z]=at(a,b);this.put(X,y,Z,n,p)};
  // socle
  for(let a=0;a<L;a++)for(let b=0;b<W;b++){const[X,Z]=at(a,b),t=this.gy(X,Z);const e=a==0||b==0||a==L-1||b==W-1;if(!o.stilts){for(let y=Math.min(t<0?g:t,g)-1;y<=g;y++)this.put(X,y,Z,base)}for(let y=g+1;y<=g+F*H+W+4;y++)this.air(X,y,Z);P(a,b,g+1-(o.low?1:0),e?base:plk)}
  const y0=g+1-(o.low?1:0); // plancher
  if(o.stilts)for(let a=0;a<L;a+=Math.max(2,Math.floor((L-1)/2)))for(const b of[0,W-1]){const[X,Z]=at(a,b),t=this.gy(X,Z);for(let y=y0-1;y>Math.max(t,y0-(o.pend||12));y--)this.lg(X,y,Z,fr)}
  const wins=[];
  for(let f=0;f<F;f++){const j=f>0&&o.jetty?1:0,yb=y0+f*H; // etage en encorbellement cote a0/a1 et b
   const a0=-j*(o.jetty=='b'?0:1),a1=L-1+j*(o.jetty=='b'?0:1),b0=-j*(o.jetty=='a'?0:1),b1=W-1+j*(o.jetty=='a'?0:1);
   if(f>0){for(let a=a0;a<=a1;a++)for(let b=b0;b<=b1;b++){const e=a==a0||a==a1||b==b0||b==b1;P(a,b,yb,e?fr:plk,e?{axis:(b==b0||b==b1)?AA:BA}:undefined)}
     if(j){for(let a=0;a<L;a+=2){if(b0<0){const[X,Z]=at(a,b0);this.st(X,yb-1,Z,trim+'_stairs',dir.b1,'top')}if(b1>W-1){const[X,Z]=at(a,b1);this.st(X,yb-1,Z,trim+'_stairs',dir.b0,'top')}}for(let b=0;b<W;b+=2){if(a0<0){const[X,Z]=at(a0,b);this.st(X,yb-1,Z,trim+'_stairs',dir.a1,'top')}if(a1>L-1){const[X,Z]=at(a1,b);this.st(X,yb-1,Z,trim+'_stairs',dir.a0,'top')}}}}
   const wm=f==0&&o.ground||wall;
   for(let y=yb+1;y<yb+H+(f==F-1?1:0);y++)for(let a=a0;a<=a1;a++)for(let b=b0;b<=b1;b++){const ea=a==a0||a==a1,eb=b==b0||b==b1;if(!ea&&!eb)continue;const c=ea&&eb;const mid=ea?(b-b0)%4==0&&b1-b>2&&b-b0>2||(b1-b0>7&&b==(b0+b1)/2-0&&false):(a-a0)%4==0&&a1-a>2;if(c||(mid&&!(f==0&&o.ground)))P(a,b,y,fr,{axis:'y'});else if(y==yb+H&&f==F-1)P(a,b,y,fr,{axis:ea?BA:AA});else P(a,b,y,f==0&&y==yb+1&&!o.noplinth?base:wm)}
   // fenetres
   const win=(a,b,side)=>{const[X,Z]=at(a,b),d=dir[side],[dx,dz]=D[d];const y=yb+2;if(o.door&&f==0&&o.door.side==side&&Math.abs((side[0]=='a'?b:a)-o.door.at)<2)return;this.put(X,y,Z,'rift_glass_pane',{});if(H>4||f==0||1)this.put(X,y+1,Z,'rift_glass_pane',{});if(H<=4&&f==F-1&&0)return;const px=dz!=0?1:0,pz=dx!=0?1:0;for(const s of[-1,1])if(!this.is(X+dx+px*s,y,Z+dz+pz*s))for(const q of[0,1])this.td(X+dx+px*s,y+q,Z+dz+pz*s,(o.shutter||'rift')+'_trapdoor',d,true);if(this.ch(.55)&&!this.is(X+dx,y-1,Z+dz)){this.td(X+dx,y-1,Z+dz,trim+'_trapdoor',d,false,'top');this.put(X+dx,y,Z+dz,this.pick(['golden_reef_flower','blue_reef_flower','golden_lantern_flower']))}wins.push([X-dx,y,Z-dz])};
   for(const[sd,b]of[['b0',b0],['b1',b1]])for(let a=a0+2;a<=a1-2;a+=4)win(a,b,sd);
   for(const[sd,a]of[['a0',a0],['a1',a1]]){const w=b1-b0+1;for(const b of w>=9?[b0+2,b1-2]:[(b0+b1)/2|0])win(a,b,sd)}
   const[lx,lz]=at((L/2)|0,(W/2)|0);this.put(lx,yb+H-1,lz,'rift_lamp',{lit:true});if(L>9){const[l2,l3]=at(2,(W/2)|0);this.put(l2,yb+H-1,l3,'rift_lamp',{lit:true})}
   o._b=[a0,a1,b0,b1]}
  // toit
  const[a0,a1,b0,b1]=o._b,ye=y0+F*H+1,s=o.steep?2:1,hw=(b1-b0+1+1)/2;const ov=o.over??1;
  for(let k=0;k<=hw;k++){const bL=b0-1+k,bR=b1+1-k;if(bL>bR)break;const y=ye-1+k*s;for(let a=a0-ov;a<=a1+ov;a++){const ed=a==a0-ov||a==a1+ov,n=(ed?trim:roof)+'_stairs',fl=ed?tfull:rfull;
     if(bL==bR){P(a,bL,y,fl);const[X,Z]=at(a,bL);if(s==2)P(a,bL,y+1,fl);this.sl(X,y+s,Z,(ed?trim:roof)+'_slab');break}
     let[X,Z]=at(a,bL);this.st(X,y+s-1,Z,n,dir.b1);if(s==2)this.put(X,y,Z,fl);if(ed||k==0)this.st(X,y-1,Z,n,dir.b0,'top');
     [X,Z]=at(a,bR);this.st(X,y+s-1,Z,n,dir.b0);if(s==2)this.put(X,y,Z,fl);if(ed||k==0)this.st(X,y-1,Z,n,dir.b1,'top')}
   // pignons
   if(k>0)for(const a of[a0,a1])for(let b=bL;b<=bR;b++)for(let q=0;q<s;q++){const yy=y-s+q+(s==1?0:0);if(b>bL-1&&b<bR+1&&!(this.is(...(p=>[p[0],yy,p[1]])(at(a,b)))))P(a,b,yy,b==(b0+b1)/2?fr:wall,b==(b0+b1)/2?{axis:'y'}:undefined)}}
  if(W>=7){const m=(b0+b1)/2,yy=ye+1+(s==2?1:0);for(const[a,sd]of[[a0,'a0'],[a1,'a1']]){const[X,Z]=at(a,m);if(Number.isInteger(m)){this.put(X,yy,Z,'rift_glass_pane',{});const[dx,dz]=D[dir[sd]];const l=this;}}
   const[X,Z]=at((L/2)|0,Math.floor(m));this.lan(X,yy,Z)}
  // porte
  if(o.door){const{side,at:q}=o.door,a=side=='a0'?0:side=='a1'?L-1:q,b=side=='b0'?0:side=='b1'?W-1:q,[X,Z]=at(a,b),d=dir[side],[dx,dz]=D[d];const k=(o.doorB||trim)+'_door';for(const u of[0,1])this.put(X,y0+1+u,Z,k,{facing:OP[d],half:u?'upper':'lower',hinge:'left',open:false,powered:false});this.put(X,y0+3,Z,fr,{axis:dx?'z':'x'});
   let yy=y0;for(let i=1;i<9;i++){const xx=X+dx*i,zz=Z+dz*i,t=this.gy(xx,zz);if(t<0||t>=yy){break}for(const w of[-1,0,1]){const wx=xx+(dz?w:0),wz=zz+(dx?w:0);if(w&&i>2)continue;this.st(wx,yy,wz,'small_riftstone_brick_stairs',OP[d]);for(let v=yy-1;v>this.gy(wx,wz);v--)this.put(wx,v,wz,base)}yy--}
   const px=dz?1:0,pz=dx?1:0;if(o.porch!==false&&!o.jetty){for(const w of[-1,0,1])this.st(X+dx+px*w,y0+4,Z+dz+pz*w,trim+'_stairs',OP[d]);}this.lan(X+dx+px*2*(q>3?-1:1),y0+3,Z+dz+pz*2*(q>3?-1:1),true);this.put(X+dx+px*2*(q>3?-1:1),y0+4,Z+dz+pz*2*(q>3?-1:1),trim+'_fence');o._door=[X+dx*3,Z+dz*3]}
  // cheminee
  if(o.chimney!==undefined){const a=o.chimney<0?L+o.chimney:o.chimney,[X,Z]=at(a,1);const yt=ye+Math.ceil(hw)*s+2;for(let y=ye-1;y<=yt;y++)this.put(X,y,Z,['small_riftstone_bricks','cobbled_riftstone']);this.put(X,yt+1,Z,'riftstone_brick_wall');}
  // lucarne
  if(o.dormer)for(const a of[].concat(o.dormer))for(const sd of['b0','b1']){const q=sd=='b0'?b0+1:b1-1,i=sd=='b0'?1:-1,yy=ye-1+2*s-(s==2?1:0);for(const w of[-1,0,1]){P(a+w,q,yy,w?fr:'rift_glass_pane',w?{axis:'y'}:{});P(a+w,q,yy+1,w?fr:'rift_glass_pane',w?{axis:'y'}:{});for(let e=1;e<4;e++)if(w)for(const u of[0,1]){const[X,Z]=at(a+w,q+i*e);this.soft(X,yy+u,Z,wall)}}for(let e=-1;e<4;e++){for(const w of[-2,-1,1,2]){const[X,Z]=at(a+w,q+i*e);if(!this.is(X,yy+3-Math.abs(w)+(0),Z)||e<2)this.st(X,yy+3-Math.abs(w)+0,Z,(e<0?trim:roof)+'_stairs',w<0?dir.a1:dir.a0)}const[X,Z]=at(a,q+i*e);this.put(X,yy+2,Z,e<0?tfull:rfull);this.sl(X,yy+3,Z,(e<0?trim:roof)+'_slab')}}
  o.y0=y0;o.at=at;o.ye=ye;return o}
 grass(f,p=.25){const g=this.g;for(let x=0;x<g.w;x++)for(let z=0;z<g.d;z++){if(!f(x,z))continue;const y=this.gy(x,z);if(y<0||!/grass_block/.test(this.is(x,y,z)||'')||this.is(x,y+1,z))continue;const v=this.vn(x/7,z/7);if(!this.ch(p*v*2))continue;const r=this.r();if(r<.8)this.put(x,y+1,z,'rift_short_grass');else if(r<.9)this.put(x,y+1,z,this.pick(['blue_reef_flower','golden_reef_flower']));else{this.put(x,y+1,z,'tall_rift_grass',{half:'lower'});this.put(x,y+2,z,'tall_rift_grass',{half:'upper'})}}}
 finish(){const g=this.g,fl=n=>n&&/_fence$|_pane$|_wall$|iron_bars/.test(n),so=n=>n&&!/_slab|_stairs|fence|lantern|grass$|flower|_door|trapdoor|leaves|pane|_wall|roots|cluster|chain|chest|bed|campfire|water|carpet|ivy|banner|ladder|candle|barrel_|conduit/.test(n);
  for(let y=0;y<g.h;y++)for(let z=0;z<g.d;z++)for(let x=0;x<g.w;x++){const n=g.name(x,y,z);if(!fl(n))continue;const c=(a,b)=>{const m=g.name(x+a,y,z+b);return!!(fl(m)||so(m))},N=c(0,-1),S=c(0,1),W=c(-1,0),E=c(1,0);if(/_wall$/.test(n)){const u=g.name(x,y+1,z),q=v=>v?(u?'tall':'low'):'none';g.set(x,y,z,n,{north:q(N),south:q(S),west:q(W),east:q(E),up:!((N&&S&&!E&&!W)||(E&&W&&!N&&!S))||!!u,waterlogged:false})}else g.set(x,y,z,n,{north:N,south:S,west:W,east:E,waterlogged:false})}}
}
module.exports={Kit,D,OP,R4,build,shoot,Grid};
