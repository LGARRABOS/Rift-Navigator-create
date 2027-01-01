"""Reads the dungeon from the region files and writes a local volume: volume.bin (u16, x z y) + palette.json. usage: extrait.py world cx cz orientation"""
import sys,zlib,struct,array,json,os
W,CX,CZ,O=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]),int(sys.argv[4])
MIN,SIZE,MY,SY,BASE=-20,240,-20,175,27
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
F={1:('>b',1),2:('>h',2),3:('>i',4),4:('>q',8),5:('>f',4),6:('>d',8)}
def local(x,z):
    dx,dz=x-CX,z-CZ;r=O&3
    lx=[dx,dz,-dx,-dz][r];lz=[dz,-dx,-dz,dx][r]
    return 100+(-lx if O&4 else lx),100+lz
vol=array.array('H',[0])*(SIZE*SIZE*SY);pal={'minecraft:air':0};names=['minecraft:air'];be=[];files={}
for cx in range((CX-128)>>4,((CX+128)>>4)+1):
  for cz in range((CZ-128)>>4,((CZ+128)>>4)+1):
    f=f'{W}/dimensions/therift/rift/region/r.{cx>>5}.{cz>>5}.mca'
    if f not in files: files[f]=open(f,'rb').read() if os.path.exists(f) else b''
    d=files[f]
    if len(d)<8192: continue
    o=struct.unpack_from('>I',d,((cz&31)*32+(cx&31))*4)[0]>>8
    if not o: continue
    l=struct.unpack_from('>I',d,o*4096)[0];c=nbt(zlib.decompress(d[o*4096+5:o*4096+4+l]))
    if c['Status']!='minecraft:full': continue
    for e in c.get('block_entities',[]):
        a,b2=local(e['x'],e['z']);be.append([e['id'],a,e['y']-BASE,b2,e.get('LootTable') or json.dumps(e.get('SpawnData',''))[:90]])
    cols=[(i,)+local(cx*16+(i&15),cz*16+(i>>4)) for i in range(256)]
    for sec in c['sections']:
        bs=sec.get('block_states')
        if not bs: continue
        P=[]
        for q in bs['palette']:
            n=q['Name']+(('['+','.join(f'{k}={v}'for k,v in sorted(q['Properties'].items()))+']') if 'Properties' in q else '')
            if n not in pal: pal[n]=len(names);names.append(n)
            P.append(pal[n])
        if P==[0]: continue
        dat=bs.get('data');bits=max(4,(len(P)-1).bit_length());per=64//bits;m=(1<<bits)-1
        for yy in range(16):
            ly=sec['Y']*16+yy-BASE-MY
            if not 0<=ly<SY: continue
            for i,lx,lz in cols:
                if not(MIN<=lx<MIN+SIZE and MIN<=lz<MIN+SIZE): continue
                k=yy*256+i
                v=P[(dat[k//per]>>(k%per*bits))&m] if dat else P[0]
                if v: vol[((lx-MIN)*SIZE+lz-MIN)*SY+ly]=v
open('volume.bin','wb').write(vol.tobytes());json.dump({'names':names,'be':be},open('palette.json','w'));print(len(names),'etats',len(be),'entites de bloc')
