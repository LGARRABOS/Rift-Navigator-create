"""Image of the whale for the title screen: python3 whale_title.py <output.png>. Its size goes in RiftBackdrop."""
import sys,numpy as np; import os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from PIL import Image
from whale import sky_whale
from fastview import view
m=sky_whale()[0]; m.paint()
# same viewpoint as the old one: seen from slightly below, head on the right
W,H=370,250
img,b,_=view([m],60,-8,195,(0,38,8),(W,H),fov=32,ss=4); img,b=[q.transpose(Image.FLIP_LEFT_RIGHT) for q in (img,b)]
a=np.asarray(img).astype(float)
bx=img.getbbox(); print(bx)
# glow: added on the whale, semi-transparent around it
g=np.asarray(b).astype(float)*.5
al=a[...,3:]/255; rgb=a[...,:3]*np.where(al>0,1,0)
ga=g.max(-1,keepdims=True)/255*1.0
out_a=al+ga*(1-al)
haze=np.array([112,72,170.])           # mist of the scenery
body=np.clip(rgb*.86+haze*.14+g,0,255)
col=np.where(out_a>0,(body*al+np.clip(g/np.maximum(ga,1e-3),0,255)*ga*(1-al))/np.maximum(out_a,1e-3),0)
o=np.concatenate([col,out_a*255],-1).clip(0,255).astype(np.uint8)
o[o[...,3]<20]=0
o=Image.fromarray(o); bb=o.getbbox(); bb=(bb[0]-1,bb[1]-1,bb[2]+1,bb[3]+1); o=o.crop(bb); print(o.size)
o.save(sys.argv[1])

