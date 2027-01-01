"""Terrain of the underside of the island, seen from below: height of the lowest block of each column. usage: dessous.py <world> <cx> <cz> <image.png> [radius]
Also prints the cliffs (two neighbouring columns whose bottoms differ by 12 blocks or more), inside and at the edge of the dungeon's bounds."""
import sys,os,zlib,struct,re
from multiprocessing import Pool
F={1:('>b',1),2:('>h',2),3:('>i',4),4:('>q',8),5:('>f',4),6:('>d',8)}
def nbt(b):
    p=0
    def s():
        nonlocal p
        n=struct.unpack_from('>H',b,p)[0];p+=2;v=b[p:p+n].decode('utf8','replace');p+=n;return v
    def val(t):
        nonlocal p
        if t in F:
            f,n=F[t];v=struct.unpack_from(f,b,p)[0];p+=n;return v
        if t==8:return s()
        if t in(7,11,12):
            n=struct.unpack_from('>i',b,p)[0];p+=4;c,z={7:('b',1),11:('i',4),12:('Q',8)}[t];v=struct.unpack_from(f'>{n}{c}',b,p);p+=n*z;return v
        if t==9:
            k=b[p];n=struct.unpack_from('>i',b,p+1)[0];p+=5;return[val(k)for _ in range(n)]
        if t==10:
            d={}
            while True:
                k=b[p];p+=1
                if k==0:return d
                n=s();d[n]=val(k)
    p=1;s();return val(10)
def chunk(a):
    W,cx,cz=a
    f=f'{W}/dimensions/therift/rift/region/r.{cx>>5}.{cz>>5}.mca'
    if not os.path.exists(f): return cx,cz,None
    with open(f,'rb') as h:
        h.seek(((cz&31)*32+(cx&31))*4);o=struct.unpack('>I',h.read(4))[0]>>8
        if not o: return cx,cz,None
        h.seek(o*4096);l=struct.unpack('>I',h.read(4))[0];h.read(1);c=nbt(zlib.decompress(h.read(l-1)))
    if c['Status']!='minecraft:full': return cx,cz,None
    low=[None]*256
    for sec in sorted(c['sections'],key=lambda s:s['Y']):
        bs=sec.get('block_states')
        if not bs: continue
        air=[bool(re.search('air$|vine|ivy|roots|lichen|cloud',q['Name'])) for q in bs['palette']]
        if all(air): continue
        d=bs.get('data');bits=max(4,(len(air)-1).bit_length());per=64//bits;m=(1<<bits)-1
        for i in range(256):
            if low[i] is None:
                for y in range(16):
                    k=y*256+i
                    if not air[(d[k//per]>>(k%per*bits))&m if d else 0]: low[i]=sec['Y']*16+y;break
        if None not in low: break
    return cx,cz,low
if __name__=='__main__':
    W,CX,CZ,OUT=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]),sys.argv[4];R=int(sys.argv[5]) if len(sys.argv)>5 else 200
    N=2*R;H=[[None]*N for _ in range(N)]
    with Pool(5) as p:
        for cx,cz,low in p.imap_unordered(chunk,[(W,x,z) for x in range((CX-R)>>4,((CX+R-1)>>4)+1) for z in range((CZ-R)>>4,((CZ+R-1)>>4)+1)],16):
            for i in range(256):
                x,z=cx*16+(i&15)-CX+R,cz*16+(i>>4)-CZ+R
                if low and 0<=x<N and 0<=z<N: H[z][x]=low[i]
    import json;json.dump(H,open(OUT+'.json','w'))  # for dessous_vue.js
    S=2;rows=[];cliff={'dedans':0,'bord':0,'dehors':0}
    for z in range(N):
        row=b''
        for x in range(N):
            h=H[z][x]
            if h is None: row+=bytes((40,0,60))*S;continue
            a=H[z][min(N-1,x+1)] or h;b=H[min(N-1,z+1)][x] or h
            d=max(abs(x-R),abs(z-R));w='bord' if 117<=d<=121 else 'dedans' if d<117 else 'dehors'
            cliff[w]+=(abs(a-h)>=12 and a<130 and h<130)+(abs(b-h)>=12 and b<130 and h<130)
            v=max(0,min(1,.5+.09*(a-h)+.06*(b-h)));t=max(0,min(1,(h-5)/110))
            c=[int((q0*(1-t)+q1*t)*(.35+.9*v)) for q0,q1 in ((90,235),(200,200),(220,120))]
            if d==119 and (x+z)%8<2: c=[255,60,60]
            row+=bytes(min(255,q) for q in c)*S
        rows+=[b'\0'+row]*S
    ck=lambda t,b:struct.pack('>I',len(b))+t+b+struct.pack('>I',zlib.crc32(t+b))
    open(OUT,'wb').write(b'\x89PNG\r\n\x1a\n'+ck(b'IHDR',struct.pack('>IIBBBBB',N*S,N*S,8,2,0,0,0))+ck(b'IDAT',zlib.compress(b''.join(rows)))+ck(b'IEND',b''))
    print('falaises de 12 blocs ou plus :',cliff,'; colonnes lues',sum(h is not None for r in H for h in r),'sur',N*N)
