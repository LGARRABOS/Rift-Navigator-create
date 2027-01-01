"""Map of the ground heights around a dungeon and largest steps. usage: haut.py world cx cz -> haut.png"""
import sys,re,collections
src=open(__import__('os').path.expanduser('~/work/rift-donjons/extrait.py'),encoding='utf8').read()
head=src[:src.index('vol=array')]
sys.argv=sys.argv[:4]+['0']; exec(head)
files={};H={}
for cx in range((CX-256)>>4,((CX+256)>>4)+1):
  for cz in range((CZ-256)>>4,((CZ+256)>>4)+1):
    f=f'{W}/dimensions/therift/rift/region/r.{cx>>5}.{cz>>5}.mca'
    if f not in files: files[f]=open(f,'rb').read() if os.path.exists(f) else b''
    d=files[f]
    if len(d)<8192: continue
    o=struct.unpack_from('>I',d,((cz&31)*32+(cx&31))*4)[0]>>8
    if not o: continue
    l=struct.unpack_from('>I',d,o*4096)[0];c=nbt(zlib.decompress(d[o*4096+5:o*4096+4+l]))
    if c['Status']!='minecraft:full': continue
    secs={}
    for sec in c['sections']:
        bs=sec.get('block_states')
        if bs: secs[sec['Y']]=(bs['palette'],bs.get('data'))
    T=re.compile('riftstone|abyss_stone|rift_dirt|rift_grass_block|slate$|rift_ash$|ash_gravel|moss_block')
    done=[False]*256
    for y in range(140,60,-1):
        s=secs.get(y>>4)
        if not s: continue
        P,D=s;n=max(4,(len(P)-1).bit_length());per=64//n;ok=[bool(T.search(q['Name'])) for q in P]
        for i in range(256):
            if done[i]: continue
            k=(y&15)*256+i;v=0 if not D else (D[k//per]>>(k%per*n))&((1<<n)-1)
            if ok[v]: done[i]=True;H[cx*16+(i&15),cz*16+(i>>4)]=y
edge=collections.Counter();tot=collections.Counter()
for (x,z),h in H.items():
    for ax,(a,b) in enumerate((((x+1,z),x-CX),((x,z+1),z-CZ))):
        g=H.get(a)
        if g is not None and abs((z-CZ,x-CX)[ax])<=119: tot[ax,b]+=1;edge[ax,b]+=abs(g-h)
m=sorted(((edge[k]/tot[k],k) for k in tot if tot[k]>100),reverse=True)[:6]
print('marche moyenne la plus forte (ligne, axe/distance au centre):',[(round(a,2),k) for a,k in m])
print('au bord de l emprise :',[(k,round(edge[k]/tot[k],2)) for k in ((0,-120),(0,119),(1,-120),(1,119)) if tot[k]], 'colonnes',len(H))
try:
    from PIL import Image
except Exception: Image=None
import zlib as Z
w=512;raw=b''
for z in range(CZ-256,CZ+256):
    raw+=b'\0'+bytes(max(0,min(255,(H.get((x,z),60)-60)*4)) for x in range(CX-256,CX+256))
def ch(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',Z.crc32(t+d))
open(__import__('os').path.expanduser('~/work/rift-donjons/haut.png'),'wb').write(b'\x89PNG\r\n\x1a\n'+ch(b'IHDR',struct.pack('>IIBBBBB',w,w,8,0,0,0,0))+ch(b'IDAT',Z.compress(raw))+ch(b'IEND',b''))
