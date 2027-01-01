// watertightness, accessibility on foot, sections
const fs=require('fs'),V=new Uint16Array(fs.readFileSync('volume.bin').buffer),{names,be}=JSON.parse(fs.readFileSync('palette.json'));
const MIN=-20,S=240,MY=-20,SY=175;
const id=(x,y,z)=>x<MIN||z<MIN||x>=MIN+S||z>=MIN+S||y<MY||y>=MY+SY?0:V[((x-MIN)*S+z-MIN)*SY+y-MY];
const nm=names.map(n=>n.replace(/\[.*/,'').replace(/.*:/,''));
const soft=/^(air|cave_air|void_air|.*cluster|.*bush|.*sprouts|.*mushroom|rift_ivy|pale_lichen|hanging_roots.*|.*grass|.*flower|.*fern|candle|.*vine|abyss_tendrils.*|rail|ladder|chain|.*candle)$/;
// collision height: 0 empty, .5 bottom slab, 1 full, 1.5 wall, -1 water
const H=names.map((n,i)=>{const b=nm[i];if(b.startsWith('pulse_mushroom'))return 1;if(soft.test(b))return 0;if(/water/.test(b))return -1;if(/final_dungeon_door/.test(b))return 0;if(/_layer|carpet/.test(b))return 0;if(/_slab$/.test(b))return /type=bottom/.test(n)?.5:/type=top/.test(n)?1:1;if(/stairs/.test(b))return .5;if(/_wall$|fence|bars/.test(b))return 1.5;return 1});
const h=(x,y,z)=>H[id(x,y,z)];
// walking: position = height of the feet in half-blocks
const free=(x,f,z)=>{ // body from f to f+1.8
 for(let y=Math.floor(f);y<f+1.8;y++){const c=h(x,y,z);if(c>0&&y+c>f&&!(/type=top/.test(names[id(x,y,z)])&&y+.5>=f+1.8))return false;if(c<0&&y>=f)return false}return true};
const support=(x,f,z)=>{const y=Math.ceil(f)-1,c=h(x,y,z);return c>0&&y+c==f};
const stand=(x,f,z)=>support(x,f,z)&&free(x,f,z);
module.exports={id,nm,names,be,h,stand,H};
if(require.main===module){
const key=(x,f,z)=>((x+20)*256+z+20)*512+f*2+100;
let start=null;for(let f=76;f<80&&!start;f+=.5)for(let x=30;x<36&&!start;x++)if(stand(x,f,32))start=[x,f,32];
console.log('depart',start);
const seen=new Set([key(...start)]),q=[start];
let i0=0;const bfs=()=>{for(;i0<q.length;i0++){const[x,f,z]=q[i0];if(f>95)continue;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){for(let g=f+1;g>=f-3;g-=.5){if(stand(x+a,g,z+b)){if(g>f+.5&&!free(x,f+1,z))break;const k=key(x+a,g,z+b);if(!seen.has(k)){seen.add(k);q.push([x+a,g,z+b])}break}if(!free(x+a,Math.min(g,f),z+b)&&g<=f)break}}}};bfs();
/*ladders*/for(;;){let add=0;for(const[x,f,z]of[...q]){for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1],[0,0]]){let y=Math.floor(f);if(nm[id(x+a,y,z+b)]!='ladder')continue;while(nm[id(x+a,y,z+b)]=='ladder')y++;for(const[c,d]of[[1,0],[-1,0],[0,1],[0,-1]])if(stand(x+a+c,y,z+b+d)){const k=key(x+a+c,y,z+b+d);if(!seen.has(k)){seen.add(k);q.push([x+a+c,y,z+b+d]);add++}}}}if(!add)break;bfs()}
const zone=(n,x0,y0,z0,x1,y1,z1)=>{let c=0,t=0;for(let x=x0;x<=x1;x++)for(let z=z0;z<=z1;z++)for(let f=y0;f<=y1;f+=.5)if(stand(x,f,z)){t++;if(seen.has(key(x,f,z)))c++}console.log(n.padEnd(24),c+'/'+t)};
zone('caverne',4,42,4,88,43,88);
const R1=[[98,2,122,26],[127,4,151,24],[156,4,180,24],[127,28,151,50],[156,28,186,56]],R2=[[138,68,160,92],[165,68,189,92],[140,98,166,118]];
R1.forEach((r,i)=>{zone('cryptes '+i,r[0],42,r[1],r[2],42,r[3]);zone('galeries '+i,r[1],42,r[0],r[3],42,r[2])});
R2.forEach((r,i)=>{zone('archives '+i,r[0],21,r[1],r[2],21,r[3]);zone('prisons '+i,r[1],21,r[0],r[3],21,r[2])});
zone('temple',97,21,97,131,21,131);zone("arene",140,1,140,196,1,196);zone("puits",128,1,128,148,1,148);zone("chant",122,1,161,134,1,175);zone("conduit",161,1,122,175,1,134);zone("steles",161,1,202,175,1,214);
for(const e of be){if(!/chest|generator|barrel/.test(e[0]))continue;const[,x,y,z]=e;let ok=0;for(let a=-2;a<=2;a++)for(let b=-2;b<=2;b++)for(let f=y-2;f<=y+1;f+=.5)if(seen.has(key(x+a,f,z+b)))ok=1;if(!ok)console.log('INACCESSIBLE',e.join(' '))}
const cnt={};for(const e of be)cnt[e[0]+' '+(/chest|barrel/.test(e[0])?e[4]:(e[4].match(/therift:\w+/)||['?'])[0])]=(cnt[e[0]+' '+(/chest|barrel/.test(e[0])?e[4]:(e[4].match(/therift:\w+/)||['?'])[0])]||0)+1;console.log(cnt);
// leak: air connected to the outside without going through the tree
const flood=new Uint8Array(S*S*SY),fq=[];const I=(x,y,z)=>((x-MIN)*S+z-MIN)*SY+y-MY;const push=(x,y,z)=>{if(x<MIN||z<MIN||x>=MIN+S||z>=MIN+S||y<MY||y>=70)return;const i=I(x,y,z);if(flood[i]||h(x,y,z)==1||h(x,y,z)==-1)return;flood[i]=1;fq.push([x,y,z])};
push(168,5,168);push(60,44,34);let out=0,ex=[];for(let i=0;i<fq.length;i++){const[x,y,z]=fq[i];if(x==MIN||z==MIN||x==MIN+S-1||z==MIN+S-1||y==MY){out++;if(ex.length<5)ex.push([x,y,z])}push(x+1,y,z);push(x-1,y,z);push(x,y+1,z);push(x,y-1,z);push(x,y,z+1);push(x,y,z-1)}
console.log('volume d air relie',fq.length,'sorties hors emprise',out,JSON.stringify(ex));
}
