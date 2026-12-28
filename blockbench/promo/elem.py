import sys,os,json,math,numpy as np
RACINE=os.path.abspath(os.path.dirname(os.path.abspath(__file__))+'/../..')+'/'
sys.path[:0]=[RACINE+'blockbench/creatures/outil']
from PIL import Image
R=RACINE+'src/main/resources/assets/therift/textures/gui/title/'
def load(n):
    """premultiplie, flottant 0..255 + alpha 0..1 ; recadre"""
    w,h=json.load(open(f'sp/{n}.json')); a=np.fromfile(f'sp/{n}.f32',np.float32).reshape(h,w,4)
    ref=np.fromfile('sp/riftd.f32',np.float32).reshape(h,w,4) if n in('rift_nu','rift_monde') else a  # meme cadre avec ou sans vitre
    ys,xs=np.nonzero(ref.max(-1)>.02); return a[ys.min():ys.max()+1,xs.min():xs.max()+1]
def whale(n,yaw,pitch,dist,tgt,size,fov=30,pose=None,flip=False,bloom=.55):
    from whale import sky_whale; from fastview import view
    m=sky_whale()[0]; m.paint()
    for b in m.bones:
        if pose and b.name in pose: b.rot=[p+q for p,q in zip(b.rot,pose[b.name])]
    img,b,_=view([m],yaw,pitch,dist,tgt,size,fov=fov,ss=3)
    a=np.asarray(img).astype(np.float32); al=a[...,3:]/255
    g=np.asarray(b).astype(np.float32)*bloom
    o=np.concatenate([a[...,:3]*al+g,al],-1)
    if flip:o=o[:,::-1]
    o.tofile(f'sp/{n}.f32'); json.dump([size[0],size[1]],open(f'sp/{n}.json','w')); print(n)
W={'profil':(68,4,235,(0,46,8),(2300,1800),38,{'tail':(-6,0,0),'fluke':(-12,0,0),'fin_left':(0,0,-12)},True),
   'troisq':(42,8,215,(0,46,2),(2300,2000),40,{'tail':(-5,14,0),'fluke':(-10,0,0),'fin_left':(0,0,-14),'fin_right':(0,0,14)},True),
   'saut':(58,-16,225,(0,46,6),(2300,1900),40,{'tail':(10,0,0),'tail_mid':(8,0,0),'fluke':(14,0,0),'fin_left':(0,0,14),'fin_right':(0,0,-14)},True),
   'face':(20,6,190,(0,46,-6),(2100,2100),42,{'fin_left':(0,0,-10),'fin_right':(0,0,10),'tail':(0,10,0)},True)}
# --- logo texte : portage de RiftSwirl pour le « I »
def h2(x,y):
    h=((x*374761393+y*668265263)*1274126177)&0xffffffff; h^=h>>15; return h/4294967296
def noise(x,y):
    i,j=math.floor(x),math.floor(y);u,v=x-i,y-j;u=u*u*(3-2*u);v=v*v*(3-2*v)
    return (h2(i,j)*(1-u)+h2(i+1,j)*u)*(1-v)+(h2(i,j+1)*(1-u)+h2(i+1,j+1)*u)*v
def swirl(wide,H,seed,pal,t):
    cl=lambda v:max(0,min(1,v)); prof=lambda v:max(0,math.sin(math.pi*cl((v+1)/2)**.85))**1.3
    W=wide*3//2//2*2; L=[];Rr=[];dr=0
    for y in range(H):
        v=(y+.5)/H*2-1;n=h2(y,seed)-.5;dr=dr*.8+n*.09;half=prof(-v)*(1+dr+n*.03)*wide/2;c=math.sin(v*2.1+seed)*wide*.05;L.append(c-half);Rr.append(c+half)
    ins=lambda x,y:0<=y<H and L[y]<=x<=Rr[y]
    ring=lambda x,y,d:not ins(x-d,y) or not ins(x+d,y) or not ins(x,y-d) or not ins(x,y+d)
    cld=lambda x,y:noise(x,y)*.5+noise(x*2.1+9,y*2.1)*.28+noise(x*4.3,y*4.3+4)*.15+noise(x*9,y*9+7)*.07
    mix=lambda a,b,k:tuple(p+(q-p)*k for p,q in zip(a,b)); hx=lambda c:(c>>16&255,c>>8&255,c&255); P=[hx(c) for c in pal]
    o=np.zeros((H,W,4),np.uint8)
    for y in range(H):
        for i in range(W):
            x=i-W//2
            if not ins(x,y):continue
            z=3 if ring(x,y,1) else 2 if ring(x,y,3) else 1
            u=x/(wide/2);v=(y-H/2)/(H/2);r=math.hypot(u*1.15,v);a=math.atan2(v,u)
            if z==3:c=(255,236,255)
            else:
                tu=a*2+math.log(r+.05)*6.5+noise(x/9,y/9)*2.4;s=math.sin(tu+t*1.3)*.5+.5;k=cld(math.cos(a)*1.9+r*4+20,math.sin(a)*1.9+r*7+t*.35)
                l=cl(.02+s*.42+k*.42+max(0,1-r)**4*1.5);l=round(l*7)/7
                c=mix(P[0],P[1],l/.33) if l<.33 else mix(P[1],P[2],(l-.33)/.39) if l<.72 else mix(P[2],P[3],(l-.72)/.28)
                if z==2:c=mix(c,(255,170,255),.55)
            o[y,i]=[*map(int,c),255]
    return Image.fromarray(o)
def logotype(k):
    l=Image.open(R+'logo.png').convert('RGBA'); s=swirl(19,74,3,(0x6018A0,0xBE50F5,0xFAB0FF,0xFFFAFF),2.0)
    # dans le menu : logo en (left-2, top+3), lettre centree en (left+52, top+42)
    c=Image.new('RGBA',(150,84)); c.alpha_composite(l,(0,2)); c.alpha_composite(s,(54-s.width//2,41-s.height//2)); c=c.crop(c.getbbox())
    return c.resize((c.width*k,c.height*k),Image.NEAREST)
if __name__=='__main__':
    n=sys.argv[1]
    if n=='logo':logotype(12).save('sp/logotype.png')
    else:whale('w_'+n,*W[n][:6],pose=W[n][6],flip=W[n][7])
