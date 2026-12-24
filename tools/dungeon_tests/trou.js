const {id,nm,names,stand}=require('./verif.js');
const n={};for(let x=118;x<=132;x++)for(let z=253-x;z<=254-x;z++)for(let y=21;y<=31;y++){const w=Math.abs(z-x)*.7071;if(w>5.7||y>21+Math.round(10.2-.7*Math.pow(Math.max(0,w-1),1.2)))continue;const m=nm[id(x,y,z)];n[m]=(n[m]||0)+1}console.log(n);
// chemin le plus court temple -> arene
const k=(x,f,z)=>x+','+f+','+z,free=(x,f,z)=>true;const s=[];for(let f=21;f<23&&!s.length;f+=.5)if(stand(105,f,120))s.push([105,f,120]);console.log(s);const p={[k(...s[0])]:null},q=[s[0]];let e;
for(let i=0;i<q.length&&!e;i++){const[x,f,z]=q[i];if(Math.hypot(x-168,z-168)<20&&f<6){e=q[i];break}for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]])for(let g=f+1;g>=f-3;g-=.5)if(stand(x+a,g,z+b)){const c=k(x+a,g,z+b);if(!(c in p)){p[c]=q[i];q.push([x+a,g,z+b])}break}}
if(e){const t=[];while(e){t.push(e.join(' '));e=p[k(...e)]}console.log(t.reverse().filter((_,i)=>i%6==0).join(' | '))}else console.log('aucun chemin');
