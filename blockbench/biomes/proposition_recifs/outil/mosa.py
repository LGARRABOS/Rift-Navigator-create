import sys
from PIL import Image,ImageDraw,ImageFont
out,cols,w,h=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]),int(sys.argv[4]);it=[a.split('|') for a in sys.argv[5:]]
F=ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf',22);b=44;rows=-(-len(it)//cols)
c=Image.new('RGB',(cols*(w+12)+12,rows*(h+b+12)+12),(24,18,36));d=ImageDraw.Draw(c)
for i,(f,t) in enumerate(it):
    x=12+i%cols*(w+12);y=12+i//cols*(h+b+12);c.paste(Image.open(f).convert('RGB').resize((w,h),Image.LANCZOS),(x,y));d.text((x+4,y+h+7),t,font=F,fill='white')
c.save(out)
