"""Moteur : partition -> MIDI -> fluidsynth (MuseScore_General, MIT/CC0) par pupitre -> mixage numpy."""
import mido, numpy as np, subprocess, os, tempfile, zlib
from concurrent.futures import ThreadPoolExecutor
from scipy.signal import fftconvolve, butter, sosfilt, sosfiltfilt
import soundfile as sf
SR=44100; SF="/usr/share/sounds/sf3/MuseScore_General_Full.sf3"
# nom: (banque, programme, gain dB, pan -1..1, reverb, passe-haut, passe-bas, expr)
P={'vln':(21,48,-3,-.45,.32,180,11000,1),'vln2':(26,48,-4,-.2,.32,180,11000,1),'vla':(31,48,-3,.15,.3,120,9000,1),
'vc':(41,48,0,.35,.26,60,8000,1),'cb':(51,48,1,.45,.22,30,5000,1),'vlnT':(21,44,-5,-.4,.45,180,10000,1),'vlaT':(31,44,-5,.2,.45,120,9000,1),
'vcL':(41,49,-1,.35,.4,55,7000,1),'vlnL':(21,49,-3,-.4,.45,180,10000,1),'cbL':(51,49,1,.4,.3,28,4000,1),
'cor':(17,60,1,-.25,.5,90,6500,1),'tbn':(17,57,-3,.3,.42,60,6000,1),'tuba':(17,58,-1,.35,.35,35,3000,1),'tpt':(17,61,-7,.15,.45,150,7000,1),
'aah':(17,52,-3,0,.65,110,7500,1),'ooh':(17,53,-3,0,.7,90,5000,1),'cel':(0,8,-7,.3,.7,300,9000,0),'cris':(0,98,-13,-.3,.75,300,8000,0),
'taiko':(0,116,2,-.1,.3,35,7000,0),'gc':(8,116,2,0,.3,25,4000,0),'timb':(0,47,-1,.2,.4,40,5000,0),'kit':(128,48,-8,0,.4,120,12000,0),
'cloche':(8,14,-9,.1,.7,100,6000,0),'pizz':(50,45,-2,.4,.2,40,5000,0)}
SYN=.2
GAIN=dict(vc=5,cb=4,vla=8,vln2=6,vlnL=4,vcL=3,vlnT=4,vlaT=4,taiko=4,gc=4,timb=4,aah=3,ooh=6,cel=5,cris=16,tpt=6,kit=8,cor=1,tbn=0,tuba=0,cloche=5,pizz=2,cbL=2)
class Score:
    def __init__(s,bpm): s.bpm=bpm; s.n=[]; s.cc=[]; s.syn=[]; s.off=0; s.rng=np.random.default_rng(1)
    def section(s,name,start): s.off=start; s.rng=np.random.default_rng(zlib.crc32(name.encode()))
    def note(s,p,b,d,k,v,jit=.006):
        if isinstance(k,(list,tuple)):
            for x in k: s.note(p,b,d,x,v,jit)
            return
        j=s.rng.normal(0,jit)*s.bpm/60; v=int(np.clip(v+s.rng.normal(0,4),1,127))
        s.n.append((p,max(0,s.off+b+j),max(.05,d),int(k),v))
    def curve(s,p,b0,b1,x0,x1):  # nuance (CC2, souffle)
        m=max(2,int((b1-b0)*6))
        for i in range(m+1): s.cc.append((p,max(0,s.off+b0+(b1-b0)*i/m-.02),int(np.clip(x0+(x1-x0)*i/m,1,127))))
    def fx(s,b,f,*a): s.syn.append((s.off+b,f,a))
def render(s,total):
    """total en temps ; renvoie les pupitres bruts"""
    from scipy.fft import next_fast_len; N=next_fast_len(int((total*60/s.bpm+6)*SR)); out={}
    def one(p):
        bank,prog=P[p][:2]; ch=9 if bank==128 else 0; ev=[]
        ns=[x for x in s.n if x[0]==p]
        # meme hauteur : couper la note precedente avant la suivante
        ns.sort(key=lambda x:x[1]); last={}; ns=[list(x) for x in ns]
        for x in ns:
            q=last.get(x[3])
            if q and q[1]+q[2]>x[1]-.01: q[2]=max(.03,x[1]-q[1]-.01)
            last[x[3]]=x
        for _,b,d,k,v in ns: ev+=[(b,2,('note_on',k,v)),(b+d,0,('note_off',k,0))]
        ev+=[(b,1,('cc',2,x)) for q,b,x in s.cc if q==p]
        ev.sort(key=lambda e:(e[0],e[1]))
        m=mido.MidiFile(ticks_per_beat=960); t=mido.MidiTrack(); m.tracks.append(t)
        t.append(mido.MetaMessage('set_tempo',tempo=mido.bpm2tempo(s.bpm)))
        if ch==0: t.append(mido.Message('control_change',channel=ch,control=0,value=bank))
        t.append(mido.Message('program_change',channel=ch,program=prog))
        t.append(mido.Message('control_change',channel=ch,control=2,value=90))
        cur=0
        for b,_,e in ev:
            T=int(b*960); dt=max(0,T-cur); cur=max(cur,T)
            t.append(mido.Message('control_change',channel=ch,control=e[1],value=e[2],time=dt) if e[0]=='cc' else mido.Message(e[0],channel=ch,note=e[1],velocity=e[2],time=dt))
        t.append(mido.MetaMessage('end_of_track',time=960*8))
        import hashlib,io; bf=io.BytesIO(); m.save(file=bf); os.makedirs('cache',exist_ok=True); cf='cache/'+hashlib.md5(bf.getvalue()+p.encode()).hexdigest()+'.npy'
        if os.path.exists(cf):
            x=np.load(cf); y=np.zeros((N,2),np.float32); y[:min(N,len(x))]=x[:N]; return p,y
        d=tempfile.mkdtemp(dir='cache'); m.save(d+'/a.mid')
        subprocess.run(['fluidsynth','-n','-i','-q','-R','0','-C','0','-g','0.5','-r',str(SR),'-O','float','-T','wav','-F',d+'/a.wav',
          '-o','synth.midi-bank-select=gs','-o','synth.polyphony=512',SF,d+'/a.mid'],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        x,_=sf.read(d+'/a.wav',always_2d=True,dtype='float32'); os.remove(d+'/a.wav'); y=np.zeros((N,2),np.float32); y[:min(N,len(x))]=x[:N]; np.save(cf,y); return p,y
    with ThreadPoolExecutor(4) as ex: out=dict(ex.map(one,sorted({x[0] for x in s.n})))
    return out,N
# ---- couches de synthese (deterministes)
def _env(n,a,d): t=np.arange(n)/SR; return np.minimum(1,t/a)*np.exp(-t/d)
def boom(amp=1,f0=95,f1=36,d=.55):
    n=int(2.2*SR); t=np.arange(n)/SR; f=f1+(f0-f1)*np.exp(-t*18); x=np.sin(2*np.pi*np.cumsum(f)/SR)*_env(n,.002,d)
    r=np.random.default_rng(3).standard_normal(n)*np.exp(-t*60)*.25; return amp*.55*(np.tanh(1.6*x)+r)
def riser(sec,amp=1):
    n=int(sec*SR); t=np.linspace(0,1,n); r=np.random.default_rng(5).standard_normal(n)
    lo=sosfilt(butter(2,[300,1500],'band',fs=SR,output='sos'),r); hi=sosfilt(butter(2,[1500,6000],'band',fs=SR,output='sos'),r)
    e=t**2.6; e[-400:]*=np.linspace(1,0,400); return amp*.22*e*(lo*(1-t)+hi*t)
def crash(amp=1):  # souffle grave de cymbale, sans aigu agressif
    n=int(4*SR); t=np.arange(n)/SR; r=np.random.default_rng(8).standard_normal(n)
    return amp*.10*sosfilt(butter(2,[700,7000],'band',fs=SR,output='sos'),r)*np.exp(-t*1.3)*np.minimum(1,t/.004)
def saw(f,n,det=.004,br=2500):
    t=np.arange(n)/SR; x=0
    for d in (-det,0,det):
        ph=np.zeros(n); m=int(min(40,9000/f,max(3,4*br/f)))
        for h in range(1,m+1): ph+=np.sin(2*np.pi*f*(1+d)*h*t+h*d*90)/h
        x=x+ph
    return x/3
_cache={}
def pulse(k,sec,amp=1,bright=900):
    key=(k,round(sec,3),bright)
    if key not in _cache:
        f=440*2**((k-69)/12); n=int((sec+.12)*SR); x=saw(f,n); a=sosfilt(butter(2,bright,fs=SR,output='sos'),x); b=sosfilt(butter(2,bright*.35,fs=SR,output='sos'),x)
        e=np.exp(-np.arange(n)/SR*14); y=(a*e+b*(1-e))*np.minimum(1,np.arange(n)/60)
        r=int(.1*SR); y[-r:]*=np.linspace(1,0,r)**2; _cache[key]=np.tanh(y*1.3)*.3
    return amp*_cache[key]
def drone(ks,sec,a0,a1,bright=300):
    n=int(sec*SR); x=sum(saw(440*2**((k-69)/12),n,.003,bright) for k in ks)/len(ks); y=sosfilt(butter(2,bright,fs=SR,output='sos'),x)
    e=np.linspace(a0,a1,n); r=min(n//4,int(.5*SR)); e[:r]*=np.linspace(0,1,r); e[-r:]*=np.linspace(1,0,r); return .28*y*e
def ir():
    r=np.random.default_rng(11); n=int(2.8*SR); t=np.arange(n)/SR; o=np.zeros((n,2))
    for c in range(2):
        w=r.standard_normal(n)
        for lo,hi,rt in((80,400,2.6),(400,2000,2.2),(2000,7000,1.3)): o[:,c]+=sosfilt(butter(2,[lo,hi],'band',fs=SR,output='sos'),w)*10**(-3*t/rt)
    p=int(.022*SR); o=np.vstack([np.zeros((p,2)),o]); return o/np.sqrt((o**2).sum(0))
def master(s,total,target=-15.0,refs=(-8.7,-5.1,-7.6,-8.7,-8.7,-11.7,-15.9,-24.9,-35)):
    st,N=render(s,total); dry=np.zeros((N,2)); wet=np.zeros((N,2)); lev={}
    g=lambda d:10**(d/20)
    for p in list(st):
        x=st.pop(p).astype(np.float64)
        _,_,db,pan,rv,hp,lp,_=P[p]; db+=GAIN.get(p,0); x=sosfilt(butter(2,[hp,lp],'band',fs=SR,output='sos'),x,axis=0)*g(db)
        m=x.mean(1,keepdims=True); x=.55*x+.45*m; x=x*np.array([np.sqrt((1-pan)/2),np.sqrt((1+pan)/2)])*1.41
        lev[p]=float(round(20*np.log10(np.sqrt((x**2).mean())+1e-9),1)); dry+=x; wet+=x*rv
    sy=np.zeros((N,2)); syw=np.zeros((N,2)); memo={}
    for b,f,a in s.syn:
        rv,pan=(.12,0) if f is boom else (.05,0) if f is pulse else (.3,0)
        k=(f,a); memo.setdefault(k,f(*a)); y=memo[k]; i=int(b*60/s.bpm*SR); m=min(N-i,len(y))
        if m>0: sy[i:i+m]+=y[:m,None]; syw[i:i+m]+=y[:m,None]*rv
    dry+=sy*SYN; wet+=syw*SYN; lev['synth']=float(20*np.log10(np.sqrt(((sy*SYN)**2).mean())+1e-9))
    I=ir(); w=np.stack([fftconvolve(wet[:,c],I[:,c])[:N] for c in(0,1)],1); x=dry+w*1.0
    # equilibre des frequences rapproche de celui des musiques de boss du mod
    B=[20,60,120,250,500,1000,2000,4000,8000,11000]; X=np.fft.rfft(x,axis=0); fr=np.fft.rfftfreq(N,1/SR); pw=(np.abs(X)**2).sum(1)
    cur=[10*np.log10(pw[(fr>=a)&(fr<b)].sum()/pw.sum()) for a,b in zip(B,B[1:])]; d=np.clip(np.array(refs)-cur,-7,7)*.75
    c=np.sqrt(np.array(B[:-1])*np.array(B[1:])); X*=10**(np.interp(np.log(np.maximum(fr,1)),np.log(c),d)/20)[:,None]; x=np.fft.irfft(X,N,axis=0)
    # compression douce puis limiteur a anticipation
    e=np.sqrt(sosfiltfilt(butter(1,4,fs=SR,output='sos'),(x**2).mean(1)).clip(1e-12)); r=np.sqrt((x**2).mean()); x*=((np.maximum(e,r)/r)**-.35)[:,None]
    sf.write('/tmp/m%d.wav'%os.getpid(),x/np.abs(x).max(),SR,subtype='FLOAT')
    import re
    def lufs(y):
        f='/tmp/m%d.wav'%os.getpid(); sf.write(f,y,SR,subtype='FLOAT'); q=subprocess.run(['ffmpeg','-nostats','-i',f,'-af','ebur128=peak=true','-f','null','-'],capture_output=True,text=True).stderr
        return float(re.findall(r'I:\s+(\S+) LUFS',q)[-1]),float(re.findall(r'Peak:\s+(\S+)',q)[-1])
    for _ in range(3):
        L,pk=lufs(x); x=x*g(target-L); c=.84; a=np.abs(x).max(1); w=int(.005*SR)
        from scipy.ndimage import maximum_filter1d,uniform_filter1d
        gr=np.minimum(1,c/np.maximum(maximum_filter1d(a,2*w+1),1e-9)); x=x*uniform_filter1d(gr,w)[:,None]
    print('niveaux',lev,'\ncorrection dB',d.round(1).tolist(),'final',lufs(x),'reduction max dB',round(20*np.log10(gr.min()),1),flush=True); return x
