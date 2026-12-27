import random
from PIL import Image
random.seed(5);im=Image.new('RGB',(16,16))
b=(38,150,158)
P=[(2,2),(10,1),(6,6),(14,7),(2,10),(9,11),(13,14),(5,15)]
for y in range(16):
    for x in range(16):
        d=min(((min(abs(x-a),16-abs(x-a)))**2+(min(abs(y-c),16-abs(y-c)))**2)**.5 for a,c in P)
        c=(170,248,232) if d<.6 else (92,212,206) if d<1.6 else (22,112,126) if d>2.9 else b
        n=random.uniform(.94,1.06);im.putpixel((x,y),tuple(min(255,int(v*n)) for v in c))
im.save('assets/therift/textures/block/turquoise_coral_block.png')
