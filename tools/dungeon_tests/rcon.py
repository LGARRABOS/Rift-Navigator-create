import socket,struct,sys,time
def pkt(s,i,t,b):
    d=struct.pack('<ii',i,t)+b.encode()+b'\0\0'; s.sendall(struct.pack('<i',len(d))+d)
def rd(s):
    def n(k):
        b=b''
        while len(b)<k:
            c=s.recv(k-len(b))
            if not c: raise EOFError
            b+=c
        return b
    l,=struct.unpack('<i',n(4)); d=n(l); return struct.unpack('<ii',d[:8]),d[8:-2].decode('utf8','replace')
port=int(sys.argv[1]); s=socket.create_connection(('127.0.0.1',port),10); s.settimeout(100)
pkt(s,1,3,'test'); rd(s)
sys.stdout.reconfigure(encoding='utf8')
for c in sys.argv[2:]:
    if c.startswith('sleep '): time.sleep(float(c[6:])); continue
    t=time.time(); pkt(s,2,2,c); r=rd(s)[1]
    print(f'> {c}  [{time.time()-t:.1f}s]\n{r[:1500]}')
