import socket,struct,sys,time,re
sys.stdout.reconfigure(encoding='utf8')
class R:
    def __init__(s,port):
        s.s=socket.create_connection(('127.0.0.1',port),10); s.s.settimeout(120); s.c('',3,'test')
    def n(s,k):
        b=b''
        while len(b)<k: b+=s.s.recv(k-len(b))
        return b
    def c(s,cmd,t=2,body=None):
        d=struct.pack('<ii',1,t)+(body or cmd).encode()+b'\0\0'; s.s.sendall(struct.pack('<i',len(d))+d)
        l,=struct.unpack('<i',s.n(4)); return s.n(l)[8:-2].decode('utf8','replace')
    def __call__(s,*cs):
        o=''
        for c in cs: o=s.c(c)
        return o
    def set(s,p,b): 
        o=s.c(f'setblock {p[0]} {p[1]} {p[2]} {b}')
        if 'Changed' not in o: print('!! setblock',p,b,o)
    def data(s,p,path=''):
        return s.c(f'data get block {p[0]} {p[1]} {p[2]} {path}')
    def num(s,p,path):
        o=s.data(p,path); m=re.search(r'data: (-?[\d.]+)',o); return float(m[1]) if m else 0
    def items(s,p,path='items.Items'):
        o=s.data(p,path); return re.sub(r'.*?data: ','',o,1) if 'data:' in o else ''
    def count(s,p,item,path='items.Items'):
        t=0
        for e in re.findall(r'\{[^{}]*(?:\{[^{}]*\}[^{}]*)*\}',s.items(p,path)):
            if f'"{item}"' in e: t+=int(re.search(r'count: (\d+)',e)[1])
        return t
    def cells(s,p):
        return sum(int(x) for x in re.findall(r'cell_charge": (\d+)',s.items(p)))
    def step(s,n):
        s('tick step %d'%n); time.sleep(n/20+.3)
    def sprint(s,n):
        s('tick unfreeze'); s('tick sprint %d'%n); 
        g=s.gt()
        for _ in range(600):
            time.sleep(.2)
            if s.gt()-g>=n-2: break
        s('tick freeze'); time.sleep(.2)
    def gt(s): return int(re.search(r'(\d+)',s('time query gametime'))[1])
def ok(name,c,info=''): print(('OK  ' if c else 'KO  ')+name,info)
