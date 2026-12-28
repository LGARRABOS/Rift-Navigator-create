const{Fx,ramp,world,sm,quant,prof,U,nor,cr,sub,dot}=require('./fx.js');const{fbm,vn,cl,mix}=U;const h2=(i,k)=>{let h=Math.imul((i|0)+0x9E37,0x85EBCA6B)^Math.imul((k|0)+0x3C6F,0xC2B2AE35);h=Math.imul(h^h>>>15,0x2C1B3C6D);h=Math.imul(h^h>>>12,0x297A2D39);h^=h>>>15;return(h>>>0)/4294967296};const ex=Math.exp,TAU=Math.PI*2;
// o : ouverture 0..1 ; q : fermeture 0..1 ; t : secondes
// ================= 1. LA DECHIRURE : le monde se dechire comme une toile, on voit l'autre monde dedans =================
function dechirure(f,o,q,t){const{w,h,s,P,seed}=f;const cq=sm(q),crack=sm(o/.35)*(1-.35*sm((q-.55)/.45)),wide=(.03+.97*sm((o-.35)/.5))*(1-cq*.985),fade=q>.8?1-sm((q-.8)/.2):1;if(crack<=0||fade<=0)return;
 const HH=h/2*crack,tooth=(b,sd)=>{const y0=b/(h/2)*7+seed*7+(sd>0?40:0),y=y0+vn(y0*.8,sd+20)*2.2,i=Math.floor(y),u=y-i;const tri=Math.min(u/.72,(1-u)/.28);return(tri-.5)*(.15+1.5*h2(i,sd>0?5:9)**2)*.19+(vn(y*3.1,sd+9)-.5)*.03};
 const mid=b=>Math.sin(b/h*4.4+seed)*w*.06+(vn(b/h*9+seed,3)-.5)*w*.07*(1-.6*wide);
 const half=(b,sd)=>{const v=b/HH;if(Math.abs(v)>=1)return-.01;return w/2*prof(v)*(wide)*(1+tooth(b,sd)*1.6)+.12*s*(1-Math.abs(v))};
 const dist=(a,b)=>{const x=a-mid(b),sd=x>0?1:-1,v=b/HH;if(Math.abs(v)>1)return-(Math.abs(v)-1)*HH-Math.abs(x);return(half(b,sd)-Math.abs(x))*.86};
 if(f.probe)return{dist,mid,half,wide,fade};
 f.halo(w*(.5+.75*wide),h*.68*crack,.75*fade*(.45+.55*wide),mix(P.mid,P.hot,.55));
 const X=w*.62+3*s,Y=HH+2*s,T=2.6*s*(.3+.7*wide),c=f.cell;
 f.poly([[-X,-Y,0],[X,-Y,0],[X,Y,0],[-X,Y,0]],(a0,b0,_,d)=>{const a=quant(a0,c),b=quant(b0,c),e=dist(a,b);
  if(e<=0){const g=ex(e/(.9*s)),g2=ex(e/(3*s));return[...mix(P.hot,P.lite,g),fade*(g*.62+g2*.18),fade*g*.35]}
  if(e<.34*s)return[...P.rim,fade,.25*fade];
  // epaisseur de la dechirure : tranche lumineuse
  const g=Math.max(.2,Math.abs(d[2]));let k=2;for(let i=1;i<=5;i++){const D=T*i/5;if(dist(quant(a+d[0]/g*D,c),b+d[1]/g*D)<=0){k=i/5;break}}
  if(k<=1){const n=vn(a*1.3/s+b*.4/s,b*2.2/s);return[...mix(mix(P.lite,P.hot,cl(k*1.5)),P.mid,cl(k*1.1-.35)+n*.25),fade]}
  let C=world(f,a,b,d,t);const e2=dist(a+d[0]/g*T,b+d[1]/g*T),gl=ex(-e2/(1.5*s))*.8+.16*ex(-e2/(5*s));C=C.map((v,i)=>v+(P.hot[i]-v)*gl);const fl=o<1&&o>.75?Math.sin((o-.75)*4*Math.PI)*.45:0;return[...mix(C,P.lite,fl),fade]});
 // levres : lambeaux qui s'enroulent vers l'exterieur
 const N=13;for(const sd of[-1,1])for(let i=0;i<N;i++){const r=h2(i,seed+sd*3),kn=j=>((j+(h2(j,sd+44)-.5)*.75)/N*2-1)*HH*.95,b0=kn(i),b1=kn(i+1),bm=b0+(b1-b0)*(.25+.5*r),pv=prof(bm/HH);const Ln=(f.lip||1)*(1.6+6.6*h2(i,sd+20)**1.5)*s*wide*(.35+pv*.9),face=h2(i,sd+31)<.72?1:-1;if(Ln<.25*s)continue;const sw=Math.sin(t*1.7+i*1.3)*.16;
  const pt=(b,k,wd)=>{const bb=bm+(b-bm)*wd,A=k*(1.75+sw),R=Ln/1.75;const E=mid(b)+sd*(half(b,sd));return[E+sd*(Math.sin(A)*R),bb+(k*k)*Ln*.12*(r-.5)*4,face*(1-Math.cos(A))*R*1.25]};
  const M=5;for(let m=0;m<M;m++){const k0=m/M,k1=(m+1)/M,w0=1-k0**1.4,w1=1-k1**1.4;const l0=1-k0;f.poly([pt(b0,k0,w0),pt(b1,k0,w0),pt(b1,k1,w1),pt(b0,k1,w1)],(a,b,cc)=>{const n=vn(quant(a,c)/s*1.2+i*9,quant(b,c)/s*1.6);const lit=cl(1-k0*1.25+n*.3-.08);let C=lit>.75?mix(P.hot,P.rim,(lit-.75)*4):mix(mix(P.deep,P.mid,.35),P.hot,lit/.75);return[...C,fade*(.97-.25*k0)]},{bias:face*0})}
 }
 // fils tendus : ils cassent a l'ouverture, recousent a la fermeture
 const th=q>0?sm(q*2.2)*(1-sm((q-.8)/.2)):o<1?sm((o-.3)/.1)*(1-sm((o-.62)/.33)):0;if(th>0)for(let i=0;i<26;i++){const b=((i+.5)/26*2-1)*HH*.9,p=[mid(b)-half(b,-1),b,0],b2=b+(h2(i,8)-.5)*h*.06,r=[mid(b2)+half(b2,1),b2,0];const br=q>0?1:cl((h2(i,17)*.9+.35-(o-.35)*1.5)*4);const cut=(1-br)*.42;const bow=(k)=>[p[0]+(r[0]-p[0])*k,p[1]+(r[1]-p[1])*k-Math.sin(k*Math.PI)*.8*s*(1-br),.5*s];for(const[k0,k1]of br>=1?[[0,.5],[.5,1]]:[[0,.5-cut],[.5+cut,1]])f.line(bow(k0),bow(k1),.13*s,P.rim,th*.95,th*.4,{bias:2*s})}
 motes(f,t,wide*fade,60,(i)=>{const b=(h2(i,3)*2-1)*h*.5;return[(h2(i,4)*2-1)*w*.75,b]});
}
// poussieres aspirees vers la faille
function motes(f,t,k,n,at){const{s,P}=f;if(k<=.05)return;for(let i=0;i<n;i++){const sd=h2(i,61)<.5?1:-1,D=(9+16*h2(i,62))*s,u=(h2(i,63)+t*(.10+.12*h2(i,64)))%1,[a,b]=at(i),c=sd*D*(1-u)**1.3,sp=1+.9*(1-u);const al=Math.min(1,u*4)*cl((1-u)*5)*k;f.dot([a*sp,b*sp,c],(.13+.2*h2(i,65))*s,h2(i,66)<.35?P.rim:P.hot,al*.95,al*.3)}}
// ================= 2. LE MIROIR BRISE : le ciel casse comme une vitre =================
function brise(f,o,q,t){const{w,h,s,P,seed}=f;const J=15,K=[0,.30,.62,1,1.42,1.95],rad=[];const ang=j=>(j+(h2((j+J)%J,seed)-.5)*.62)/J*TAU;const node=(j,k)=>{j=(j+J)%J;const a=ang(j)+(k>1?(h2(j,k+seed*3)-.5)*.16:0),r=K[k]*(1+(h2(j,k*7+seed)-.5)*(k==3?.42:.3));return[Math.cos(a)*r*w*.5,Math.sin(a)*r*h*.5]};
 const reach=q>0?2:sm(o/.35)*2.05,out=(j,k)=>{const d=.36+.34*h2(j,k+40)+k*.05;return(q>0?1-sm((q-(.1+.35*h2(j,k+90)))/.42):sm((o-d)/(1-d)))};const fade=q>.75?1-sm((q-.75)/.25):1,op=q>0?1-sm(q/.7):sm((o-.4)/.5);
 f.halo(w*.98,h*.8,.55*op,mix(P.mid,P.hot,.4));const tri=(j,k)=>{const j1=j+1;return k==0?[node(j,1),node(j1,1),[0,0]]:[node(j,k),node(j1,k),node(j1,k+1),node(j,k+1)]};
 const eg=(pts,a,b)=>{let m=1e9;for(let i=0;i<pts.length;i++){const p=pts[i],r=pts[(i+1)%pts.length],L=Math.hypot(r[0]-p[0],r[1]-p[1])||1;m=Math.min(m,Math.abs((r[0]-p[0])*(b-p[1])-(r[1]-p[1])*(a-p[0]))/L)}return m};
 for(let j=0;j<J;j++)for(let k=0;k<5;k++){const T=tri(j,k),cx=T.reduce((v,p)=>v+p[0],0)/T.length,cy=T.reduce((v,p)=>v+p[1],0)/T.length,rr=Math.hypot(cx/(w/2),cy/(h/2));const vis=cl((reach-rr)*3+.2);const tone=h2(j,k+11);
  const u=k<3?out(j,k):0;
  if(k<3&&u>0)f.poly(T.map(p=>[p[0],p[1],0]),(a0,b0,_,d)=>{const a=quant(a0,f.cell),b=quant(b0,f.cell);const C=world(f,a,b,d,t);let m=1e9;if(k==2){const p=T[2],r=T[3],L=Math.hypot(r[0]-p[0],r[1]-p[1]);m=Math.abs((r[0]-p[0])*(b0-p[1])-(r[1]-p[1])*(a0-p[0]))/L}if(k<2||out(j,Math.min(2,k+1))>0||1){if(m<.32*s)return[...P.rim,1,.3]}const g=ex(-m/(1.7*s))*.8;return[...mix(C,P.hot,g),1]},{z:1e5});
  if(k>=3||u<1){ // vitre encore en place, fissuree
   if(vis<=0)continue;const al=(k>=3?(k==3?1:.55):1)*vis*fade*(k<3?1-u*.0:1);if(!(k<3&&u>0))f.poly(T.map(p=>[p[0],p[1],0]),(a,b,_,d)=>{const m=eg(T,a,b),ln=ex(-m/(.13*s))*1.25;const gl=(tone-.35)*.34+(Math.sin((a+b*.6)/s*.5+tone*20)>.55?.13:0);const L=cl(ln)*al;if(L>.08)return[...mix(P.hot,P.rim,L),L,L*.3];const G=cl(gl)*al*(k==4?.6:1);return G>.02?[...mix([255,255,255],P.hot,.45+.5*tone),G]:null},{z:1e5-1});
  }
  if(k<3&&u>0&&u<=1){ // eclat detache, il flotte
   const n=h2(j,k+70),sd=n<.6?1:-1,push=u*(1.05-rr*.35+n*.5),A=Math.atan2(cy/h,cx/w);const px=cx*(1-u)+Math.cos(A)*w*(.52+.30*h2(j,k+71))*u,py=cy*(1-u)+Math.sin(A)*h*(.47+.17*h2(j,k+72))*u+Math.sin(t*.8+j*2+k)*.7*s*u,pz=sd*push*(4+7*h2(j,k+73))*s;const rx=u*(h2(j,k+74)*2.4-1.2)+Math.sin(t*.5+j)*.12*u,ry=u*(h2(j,k+75)*3-1.5)+Math.sin(t*.4+k+j)*.15*u,z=1-.45*u;
   const R=p=>{let a=(p[0]-cx)*z,b=(p[1]-cy)*z,c=p[2]||0;[b,c]=[b*Math.cos(rx)-c*Math.sin(rx),b*Math.sin(rx)+c*Math.cos(rx)];[a,c]=[a*Math.cos(ry)+c*Math.sin(ry),-a*Math.sin(ry)+c*Math.cos(ry)];return[a+px,b+py,c+pz]};const Q=T.map(R),fa=q>0?1:1;const E=Q.map((p,i)=>[p,Q[(i+1)%Q.length]]);
   f.poly(Q,(a,b,c,d)=>{const C=world(f,a*1.6+n*20*s,b*1.2,d,t,1);const st=Math.sin((a*1.2+b*.8+c)/s*.55+n*9)>.45?.34:.06;return[...mix(C,mix(P.hot,P.rim,.6),st+.12),.93]});for(const[p,r]of E)f.line(p,r,.1*s,P.rim,.95,.25,{bias:.3*s})}}
 motes(f,t,op,34,i=>[(h2(i,3)*2-1)*w*.7,(h2(i,4)*2-1)*h*.45]);
}
// ================= 3. LE MAELSTROM : un entonnoir de nuages qui tourne =================
function maelstrom(f,o,q,t){const{w,h,s,P,seed}=f;const gr=(q>0?1-sm(q/.85):sm(o/.9)),spin=t*.9+(1-Math.min(1,o))*-7+q*8;const fl=q>0?ex(-(((q-.88)/.09)**2)):ex(-(((o-.12)/.1)**2));
 f.halo(w*(.3+.75*gr),h*(.2+.5*gr),.6*gr+.6*fl,mix(P.mid,P.hot,.3));if(fl>.02){f.halo(w*.5,h*.3,fl*1.4,P.lite);for(let i=0;i<4;i++){const a=i*Math.PI/2;f.line([0,0,0],[Math.cos(a)*w*.55*fl,Math.sin(a)*h*.36*fl,0],.25*s,P.rim,fl,fl*.5)}}
 if(gr<=.02)return;const rx=w*.56*gr,ry=h*.44*gr,D=w*1.05*gr,N=6;{const M=7,SG=40,R=k=>.86*(1-.80*k**.8),Z=k=>-D*k**1.15;for(let m=0;m<M;m++)for(let j=0;j<SG;j++){const k0=m/M,k1=(m+1)/M,a0=j/SG*TAU,a1=(j+1)/SG*TAU,p=(a,k)=>[Math.cos(a)*rx*R(k),Math.sin(a)*ry*R(k),Z(k)];f.poly([p(a0,k0),p(a1,k0),p(a1,k1),p(a0,k1)],(a,b,c)=>{const k=Math.pow(cl(-quant(c,f.cell)/D),1/1.15),th=Math.atan2(quant(b,f.cell)/ry,quant(a,f.cell)/rx),A=th+spin*(.5+k)+k*3.4;const n=fbm(Math.cos(A)*2.4+9,Math.sin(A)*2.4+k*3.2+20),ar=.5+.5*Math.sin(A*3+n*3.6);const dn=cl((.30+n*.85+ar*.4-.42)*2.6)*(1-.25*k);if(dn<.04)return null;return[...ramp(P,Math.round(cl(.10+k*.55+(n-.5)*.9+ar*.16)*10)/10*.95),dn*.95]})}}
 for(let i=0;i<N;i++){const k=i/(N-1),sc=1-.80*k**.8,c=-D*k**1.15,X=rx*sc,Y=ry*sc,ou=i==0?1.42:1.18;f.poly([[-X*ou,-Y*ou,c],[X*ou,-Y*ou,c],[X*ou,Y*ou,c],[-X*ou,Y*ou,c]],(a0,b0)=>{const a=quant(a0,f.cell),b=quant(b0,f.cell),r=Math.hypot(a/X,b/Y);if(r>ou)return null;const th=Math.atan2(b/Y,a/X),A=th+spin*(.5+k*1.3)+Math.log(r+.12)*2.3+k*2.4;const n=fbm(Math.cos(A)*2.3+9+i*.35,Math.sin(A)*2.3+r*2.1+20),arm=.5+.5*Math.sin(A*3+n*3.4);
   const inner=.60-.12*k,ring=sm((r-inner+.12)/.22)*(1-sm((r-(i==0?.86:.9))/((i==0?.52:.24)))) ;let dn=ring*(.34+.95*n*.9+arm*.34)-.22;if(i==0&&r>.95)dn-=(1-arm)*.35;dn=cl(dn*2.3);if(dn<=.03)return null;const lit=cl(.06+k*.62+(1-cl((r-inner)/.42))*.42+(n-.5)*.75+arm*.10);let C=ramp(P,Math.round(lit*10)/10*.92);if(i==0)C=mix(C,[38,24,62],cl((r-.82)*1.7)*.7);return[...C,dn*(i==0?.96:.9)]})}
 // coeur
 const X=rx*.30,Y=ry*.30,c=-D*1.0;f.poly([[-X,-Y,c],[X,-Y,c],[X,Y,c],[-X,Y,c]],(a0,b0,_,d)=>{const a=quant(a0,f.cell),b=quant(b0,f.cell),r=Math.hypot(a/X,b/Y);if(r>1)return null;const A=Math.atan2(b/Y,a/X)+spin*2+Math.log(r+.05)*3;const v=cl(ex(-r*r*5)*1.3+(.5+.5*Math.sin(A*3))*.28*(1-r)+.25);return[...ramp(P,v),cl((1-r)*3)]});
 // eclairs
 for(let i=0;i<5;i++){const sl=Math.floor(t*2.2+i*.37),ph=(t*2.2+i*.37)%1;if(h2(sl,i+7)<.35||ph>.6)continue;const al=(1-ph/.6)*gr;let a=h2(sl,i)*TAU,r=.98,z=.4*s;let p=[Math.cos(a)*rx*r,Math.sin(a)*ry*r,z];for(let m=1;m<=9;m++){a+=(h2(sl*3+m,i)-.35)*.42;r=.98-m*.08+(h2(sl+m,i+3)-.5)*.1;const k=m/9*.55;const n=[Math.cos(a)*rx*r,Math.sin(a)*ry*r,-D*k*.7+.6*s];f.line(p,n,.2*s,P.rim,al,al*.6,{bias:6*s});p=n}}
 // lambeaux de nuages et debris en orbite
 for(let i=0;i<46;i++){const u=(h2(i,3)+t*.05*(1+h2(i,4)))%1,a=h2(i,5)*TAU-t*.55+u*3,r=1.75-u*.9;const p=[Math.cos(a)*rx*r,Math.sin(a)*ry*r,(h2(i,6)-.3)*5*s];const al=Math.min(1,u*4)*cl((1-u)*4)*gr;f.dot(p,(.14+.28*h2(i,8))*s,h2(i,9)<.4?P.lite:P.hot,al*.9,al*.25)}
}
// ================= 4. LA GEODE : des cristaux poussent autour d'une surface liquide =================
function geode(f,o,q,t){const{w,h,s,P,seed}=f;const fill=q>0?1-sm(q/.45):sm((o-.55)/.4),N=34;const E=a=>[Math.cos(a)*w*.43,Math.sin(a)*h*.42];
 const S=(v,k)=>{const y=v/(h*.42);return Math.abs(y)>=1?0:w*.43*Math.pow(1-Math.abs(y)**2.0,.62)};
 const pk=a=>{const v=Math.sin(a)*h*.42*(1),x=S(v)*(Math.cos(a)>0?1:-1);return[x,v]};const gA=q>0?1-sm(q/.8):sm(o/.7);f.halo(w*(.35+.65*gA),h*(.3+.42*gA),.62*Math.max(fill,.4*gA),mix(P.mid,P.hot,.45));
 if(fill>0){const X=w*.44,Y=h*.43;f.poly([[-X,-Y,0],[X,-Y,0],[X,Y,0],[-X,Y,0]],(a0,b0,_,d)=>{const a=quant(a0,f.cell),b=quant(b0,f.cell),e=(S(b)-Math.abs(a))*.9;if(e<=0)return null;const R=Math.hypot(a/(w*.43),b/(h*.42));if(R>fill*1.25)return null;const wv=Math.sin(R*24-t*3.2+vn(a/s*.3,b/s*.3)*5),nx=wv*.05;let C=world(f,a+wv*.55*s,b+wv*.55*s,d,t);const wx=vn(a/s*.13+t*.2,b/s*.10-t*.15)*2.2,wy=vn(a/s*.12+40,b/s*.11+t*.2)*2.2,ri=1-Math.abs(vn(a/s*.17+wx,b/s*.12+wy)-.5)*2,r2=1-Math.abs(vn(a/s*.21-wy+9,b/s*.15+wx)-.5)*2;const cau=Math.max(cl((ri-.93)*14),cl((r2-.95)*14)*.6);C=mix(C,P.mid,.34);C=mix(C,P.hot,cl(wv-.35)*.42);C=mix(C,P.lite,cau*.62+ex(-e/(1.1*s))*.85);if(R>fill*1.25-.1)C=P.rim;return[...C,.97]})}
 // cristaux : prismes a pointe
 const spike=(base,dir,L,R,tone,al)=>{const up=Math.abs(dir[2])>.8?[1,0,0]:[0,0,1],x=nor(cr(dir,up)),y=nor(cr(dir,x));const ring=(k,r)=>[0,1,2,3].map(i=>{const A=i*Math.PI/2+tone*2;return base.map((v,j)=>v+dir[j]*L*k+(x[j]*Math.cos(A)+y[j]*Math.sin(A))*r)});const a=ring(0,R*.8),b=ring(.68,R),tip=base.map((v,j)=>v+dir[j]*L);const lt=nor([.4,.75,.55]);
  const face=(p,k0,k1)=>{let n=nor(cr(sub(p[1],p[0]),sub(p[2],p[0])));const m=[0,1,2].map(i=>(p[0][i]+p[2][i])/2-base[i]-dir[i]*L*.4);if(dot(n,m)<0)n=n.map(v=>-v);const l=.5+.5*dot(n,lt);f.poly(p,(aa,bb,cc)=>{const u=cl(((aa-base[0])*dir[0]+(bb-base[1])*dir[1]+(cc-base[2])*dir[2])/L);const g=vn(quant(aa+cc,f.cell)/s*1.1+tone*50,quant(bb,f.cell)/s*1.1);const v=cl(.18+l*.45+(1-u)*.38*fill+(g-.5)*.22+(u>.9?.2:0));return[...ramp(P,Math.round(v*12)/12),1]},{w:1})};
  for(let i=0;i<4;i++){const j=(i+1)%4;face([a[i],a[j],b[j],b[i]]);face([b[i],b[j],tip])}};
 for(let i=0;i<N;i++)for(let m=0;m<2;m++){const A=(i+(h2(i,m+3)-.5)*.8)/N*TAU,n=h2(i,m+13);const order=(1-Math.sin(A))/2;let g=q>0?1-sm((q-.25*h2(i,m+50))/.35):sm((o-order*.45-.05*m)/.28);if(g<=.03)continue;const[x,y]=pk(A);let d=[Math.cos(A)*1.0+(h2(i,m+21)-.5)*.5,Math.sin(A)*.8+(h2(i,m+22)-.5)*.5,m?(h2(i,24)-.5)*2.4:(h2(i,25)-.5)*1.1];d=nor(d);const big=m?.55:1,L=(3.6+7.4*n**1.6)*s*g*big,R=(.75+.75*n)*s*Math.sqrt(g)*big;spike([x-d[0]*1.2*s,y-d[1]*1.2*s,-d[2]*.8*s],d,L,R,n)}
 if(q>.12){const k=q;for(let i=0;i<150;i++){const A=h2(i,3)*TAU,[x,y]=pk(A),v=cl((k-.1)/.9);const p=[x*(1+.45*v*h2(i,4)),y*(1+.12*v)-v*v*14*s*(.4+h2(i,6)),(h2(i,5)-.5)*12*s*v];const al=1-sm((k-.5)/.5);f.dot(p,(.18+.42*h2(i,8))*s*(1-.5*v),ramp(P,.45+.5*h2(i,9)),al,al*.15)}}
 if(gA>.4)for(let i=0;i<20;i++){const A=i/20*TAU+t*.12,[x,y]=pk(A),n=h2(i,31),d=nor([Math.sin(i*3),1.2,Math.cos(i*5)]);spike([x*(1.5+.35*n),y*(1.14+.12*n)+Math.sin(t+i)*.5*s,(h2(i,32)-.5)*9*s],d,(1+1.4*n)*s*gA,.42*s*gA,n)}
 motes(f,t,fill,34,i=>[(h2(i,3)*2-1)*w*.55,(h2(i,4)*2-1)*h*.4]);
}
// ================= dessin actuel du mod (RiftMesh), pour comparer =================
function actuel(f,o,q,t){const{w,h}=f,N=40,px=h/N,cols=Math.round(w/px),M=[];let dr=0;for(let y=0;y<N;y++){const v=(y+.5)/N*2-1,n=h2(y,5)-.5;dr=dr*.7+n*.25;const half=Math.pow(Math.max(0,Math.sin(Math.PI*Math.pow((v+1)/2,.85))),1.3)*(1+dr+n*.12)*cols/2,c=cols/2+Math.sin(v*2.1+3)*cols*.05;for(let x=0;x<cols;x++)if(Math.abs(x+.5-c)<=half)M[y*99+x]=1}
 const at=(x,y)=>x>=0&&y>=0&&x<cols&&y<N&&M[y*99+x],r=[180,76,255],e=mix(r,[255,255,255],.55);f.poly([[-w/2,-h/2,0],[w/2,-h/2,0],[w/2,h/2,0],[-w/2,h/2,0]],(a,b)=>{const x=Math.floor((a+w/2)/px),y=Math.floor((b+h/2)/px);if(!at(x,y))return null;if(!at(x-1,y)||!at(x+1,y)||!at(x,y-1)||!at(x,y+1))return[...e,1,.5];const u=(x+.5)/cols*2-1,v=(y+.5)/N*2-1,d=Math.hypot(u,v),th=Math.atan2(v,u),T=t*20,de=1/(d+.15),tw=de*1.6-T*.12,lit=.2+.6*(.5+.5*Math.sin(3*th+tw))*(.6+.4*(.5+.5*Math.sin(de*4-T*.3))),ac=.35*Math.max(0,Math.sin(2*th-tw*1.3)),co=Math.pow(cl(1-d/.45),1.6)*.85;let C=mix(r.map(v=>v*.25),e,lit);C=C.map((v,i)=>v+(255-v)*ac*[.5,.7,1][i]);C=mix(C,[255,255,255],co);const g=Math.max(co,(lit-.6)*1.5+ac);return[...C,Math.min(1,.88+co*.4),cl(g)*.5]})
 for(let i=0;i<40;i++){const a=h2(i,2)*TAU,k=(h2(i,3)+t*20*(.012+h2(i,4)*.02))%1,d0=k*k,d1=Math.min(1,d0+.05+.25*k),X=Math.cos(a)*w*.42,Y=Math.sin(a)*h*.42;f.line([X*d0,Y*d0,.05],[X*d1,Y*d1,.05],.04+.08*k,i%4?[217,178,255]:[153,217,255],Math.min(1,k*3)*(1-k*.5)*.8,.3,{bias:3})}
}
// ================= MELANGE : le ciel se fissure comme une vitre, des morceaux sautent, puis la toile se dechire =================
function mel(f,o,q,t,K){const{w,h,s,P,seed}=f;const od=q>0?1:cl((o-.22)/.78);f.probe=1;const T=od>0?dechirure(f,od,q,t):null;f.probe=0;const J=17;
 const wake=q>0?1:sm(o/.30),heal=q>0?1-sm((q-.45)/.5):1,calm=q>0?1:o<1?1:1,rest=K.crack+(1-K.crack)*(q>0?Math.sin(Math.min(1,q*1.6)*Math.PI):1-sm((o-.6)/.4));
 // noeuds : anneaux qui suivent le fuseau final. 0 centre, 1 mi-chemin, 2 bord, 3 et 4 dehors
 const B=[0,.52,1.0,1.42,2.0];const node=(j,k)=>{j=(j+J)%J;const a=(j+(h2(j,seed)-.5)*.6)/J*TAU+.1+(k>1?(h2(j,k+31)-.5)*.13:0),r=B[k]*(1+(h2(j,k*7+seed)-.5)*(k<2?.35:.26));const v=Math.sin(a),x=Math.cos(a);const px=w*.5*(k<=2?Math.sign(x)*Math.pow(Math.abs(x),.95)*(1-.42*Math.abs(v)**2):x*(1-.16*Math.abs(v)));return[px*r+Math.sin(v*2.2)*w*.04,v*h*.5*(k<=2?r:1+(r-1)*.42)]};
 const reach=wake*2.3,poly=(j,k)=>k==0?[node(j,1),node(j+1,1),[0,0]]:[node(j,k),node(j+1,k),node(j+1,k+1),node(j,k+1)];
 const eg=(p,a,b)=>{let m=1e9;for(let i=0;i<p.length;i++){const u=p[i],r=p[(i+1)%p.length],L=Math.hypot(r[0]-u[0],r[1]-u[1])||1;m=Math.min(m,Math.abs((r[0]-u[0])*(b-u[1])-(r[1]-u[1])*(a-u[0]))/L)}return m};
 const flash=q>0?0:ex(-(((o-.27)/.05)**2));if(wake>0)f.halo(w*.95,h*.72,(.18*wake+.8*flash)*heal,mix(P.hot,P.lite,.4));
 for(let j=0;j<J;j++)for(let k=0;k<4;k++){const Q=poly(j,k),cx=Q.reduce((v,p)=>v+p[0],0)/Q.length,cy=Q.reduce((v,p)=>v+p[1],0)/Q.length,rr=Math.hypot(cx/(w/2),cy/(h/2)),tone=h2(j,k+11);const loose=k<2||(k==2&&h2(j,77)<K.outer);
  const st=.30+.10*k+.16*h2(j,k+40);const u=!loose?0:q>0?1-sm((q-.15-.25*h2(j,k+90))/.5):sm((o-st)/(1-st));const vis=cl((reach-rr)*2.5)*heal;
  // vitre fissuree, jamais par-dessus l'interieur de la dechirure
  if(vis>0&&(k>=2||u<=0||q>0)){const far=k==3?.55:1,hole=k==2&&loose&&u>.02;f.poly(Q.map(p=>[p[0],p[1],0]),(a,b)=>{if(T&&T.dist(a,b)>-.25*s)return null;const m=eg(Q,a,b),d=T?T.dist(a,b):-9*s;const near=ex(d/(7*s));const L=cl(ex(-m/((.10+.10*near)*s))*1.35)*vis*far*(k<2?1:rest+(1-rest)*near*.8);if(L>.07)return[...mix(P.hot,P.rim,L),L,L*.35];if(hole)return null;const gl=(tone-.3)*.36+(Math.sin((a+b*.6)/s*.5+tone*20)>.5?.14:0);const G=cl(gl)*vis*far*rest;return G>.02?[...mix([255,255,255],P.hot,.4+.5*tone),G]:null},{z:1e5-1})}
  if(!loose||u<=0)continue;const keep=k==2||h2(j,k+120)<K.shard;const life=keep?1:q>0?0:1-sm((o-.72)/.26);if(life<=0)continue;
  const n=h2(j,k+70),sd=n<.6?1:-1,A=Math.atan2(cy/h,cx/w),ox=(.60+.26*h2(j,k+71)),oy=(.50+.10*h2(j,k+72));const px=cx*(1-u)+Math.cos(A)*w*ox*u,py=cy*(1-u)+Math.sin(A)*h*oy*u+Math.sin(t*.8+j*2+k)*.7*s*u,pz=sd*u*(3.5+6*h2(j,k+73))*s,rx=u*(h2(j,k+74)*2.2-1.1)+Math.sin(t*.5+j)*.12*u,ry=u*(h2(j,k+75)*2.6-1.3)+Math.sin(t*.4+k+j)*.15*u,z=(1-(k==2?.62:.48)*u)*(.4+.6*life);
  const V=Q.map(p=>{let a=(p[0]-cx)*z,b=(p[1]-cy)*z,c=0;[b,c]=[b*Math.cos(rx),b*Math.sin(rx)];[a,c]=[a*Math.cos(ry)+c*Math.sin(ry),-a*Math.sin(ry)+c*Math.cos(ry)];return[a+px,b+py,c+pz]});
  f.poly(V,(a,b,c,d)=>{const C=world(f,a*1.6+n*20*s,b*1.2,d,t);const l=Math.sin((a*1.2+b*.8+c)/s*.55+n*9)>.45?.36:.08;return[...mix(C,mix(P.hot,P.rim,.6),l+.12),.94*life]});V.forEach((p,i)=>f.line(p,V[(i+1)%V.length],.1*s,P.rim,.95*life,.25*life,{bias:.3*s}))}
 if(od>0){f.lip=K.lip;dechirure(f,od,q,t);f.lip=0}}
const dosageA=(f,o,q,t)=>mel(f,o,q,t,{crack:.10,shard:.10,outer:.15,lip:1}),dosageB=(f,o,q,t)=>mel(f,o,q,t,{crack:.85,shard:.30,outer:.55,lip:.7});
module.exports={dosageA,dosageB,actuel,dechirure,brise,maelstrom,geode};
