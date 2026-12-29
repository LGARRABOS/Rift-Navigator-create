import numpy as np,json,sys
from PIL import Image
L=sys.argv[1:];S=Image.new('RGB',(len(L)*700,700),(90,55,140))
for i,n in enumerate(L):
  w,h=json.load(open(f'sp/{n}.json'));a=np.fromfile(f'sp/{n}.f32',np.float32).reshape(h,w,4)
  al=np.clip(a[...,3:],1e-4,1);b=np.concatenate([np.clip(a[...,:3]/al,0,255),a[...,3:]*255],-1).clip(0,255).astype(np.uint8)
  m=Image.fromarray(b);print(n,m.getbbox());m=m.crop(m.getbbox());m.save(f'sp/{n}.png');m.thumbnail((690,690));S.paste(m,(i*700,0),m)
S.save('p.png')
