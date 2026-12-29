# python rendre.py piste_a | piste_b : ecrit out/*.wav (alerte, boucle, victoire, defaite), convertis ensuite par ffmpeg -c:a libvorbis -q:a 4 ; apt install fluidsynth, pip install mido numpy scipy soundfile
import os; os.makedirs('out',exist_ok=True)
import sys,importlib,subprocess,re; from moteur import *
q=importlib.import_module(sys.argv[1]).PIECE; s=q['s']; al,bo=q['al'],q['bo']; a,b,v,d=q['f']; gap=8; fin=28
a(0); b(al); b(al+bo); v(al+2*bo); o2=al+2*bo+fin+gap; b(o2); d(o2+bo); o3=o2+bo+fin+gap; a(o3)
x=master(s,o3+al+gap); T=lambda t:int(round(t*60/s.bpm*SR)); n=q['nom']
def fade(y,i=.0,o=.0):
    y=y.copy(); k=int(i*SR); m=int(o*SR)
    if k: y[:k]*=np.linspace(0,1,k)[:,None]
    if m: y[-m:]*=(np.linspace(1,0,m)**2)[:,None]
    return y
A=x[:T(al)]; L=x[T(al+bo):T(al+2*bo)]; ends=[fade(x[T(z):T(z)+int(14.5*SR)],0,3) for z in(al+2*bo,o2+bo)]
L1=x[T(al):T(al+bo)]
# raccord : le debut entendu apres la fin de boucle doit etre celui d'une vraie repetition
j=int(.5*SR); saut=np.abs(L[0]-L[-1]).max(); typ=np.percentile(np.abs(np.diff(L[:,0])),99.9)
print(n,'boucle s',len(L)/SR,'saut au raccord',saut.round(4),'pas normal 99.9%',typ.round(4),'ecart fin rep1/rep2 (dB)',round(20*np.log10(np.sqrt(((L1[-j*4:]-L[-j*4:])**2).mean()/(L[-j*4:]**2).mean())),1))
sil=np.zeros((int(1.5*SR),2)); last=fade(x[T(o2+bo-bo//(4 if bo==128 else 6)):T(o2+bo)],.4,0)
seule=fade(x[T(o3):T(o3+al)+int(2.5*SR)],0,2.3)
demo=np.vstack([A,L1,ends[0],sil,last,ends[1]])
for k,y in dict(ecoute=demo,alerte=seule,boucle=L,victoire=ends[0],defaite=ends[1]).items():
    f=f'out/{n}_{k}'; sf.write(f+'.wav',y,SR,subtype='PCM_16')
print('ecoute s',len(demo)/SR,'reperes',[round(z,1) for z in np.cumsum([len(y)/SR for y in(A,L1,ends[0],sil,last)])])
