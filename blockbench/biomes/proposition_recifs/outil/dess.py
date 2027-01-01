import json,math
from PIL import Image,ImageDraw,ImageFont
F=lambda s:ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf',s)
def lab(d,x,y,t,f,a='mm',fill='white',bg=(24,16,40)):
    b=d.textbbox((x,y),t,font=f,anchor=a);d.rounded_rectangle((b[0]-9,b[1]-5,b[2]+9,b[3]+7),8,fill=bg);d.text((x,y),t,font=f,anchor=a,fill=fill)
Y=(255,209,92)
# blocks
im=Image.open('out/blocs0.png').convert('RGB');d=ImageDraw.Draw(im)
for i,(x,y,t) in enumerate(json.load(open('out/blocs.json'))):
    w=t.split(' ');s=t if len(w)<2 else w[0]+'\n'+' '.join(w[1:])
    y+=(34 if y>380 else -40);b=d.multiline_textbbox((x,y),s,font=F(19),anchor='ma',align='center');d.rounded_rectangle((b[0]-8,b[1]-5,b[2]+8,b[3]+6),8,fill=(24,16,40));d.multiline_text((x,y),s,font=F(19),anchor='ma',align='center',fill='white')
im.save('out/planche_blocs.png')
# section
J=json.load(open('out/coupe.json'));o=J['o'];L=J['L'];k=9;y0,y1=38,122;W=len(o)*k;H=(y1-y0)*k
im=Image.new('RGB',(W,H),(96,66,150));d=ImageDraw.Draw(im);R=lambda i,a,b,c:d.rectangle((i*k,(y1-b-1)*k,i*k+k-1,(y1-a)*k-1),fill=c)
for y in range(H):d.line((0,y,W,y),fill=tuple(int(a+(b-a)*y/H) for a,b in zip((70,42,128),(120,86,170))))
last=0
for i,c in enumerate(o):
    if not c:continue
    t,w,b=c;last=i;wet=w>-99
    R(i,b,t,(92,86,118));
    if wet:R(i,t-8,t-3,(132,104,150));R(i,t-2,t,(226,194,150));R(i,t+1,w,(116,74,214))
    else:R(i,t-6,t-3,(196,164,126));R(i,t-2,t,(226,194,150))
ed=last+1
d.rectangle((ed*k,(y1-(o[last][1]))*k,(ed+3)*k,H),fill=(138,96,232))
f=F(25)
wx=[i for i,c in enumerate(o) if c and c[1]==L];mid=(wx[0]+wx[-1])//2
deep=min((c[0],i) for i,c in enumerate(o) if c and c[1]==L)
lab(d,mid*k,(y1-L)*k-46,'Niveau fixe, eau immobile : aucun calcul quand rien ne bouge',f)
lab(d,deep[1]*k,(y1-deep[0]+15)*k,'Croûte de roche pleine : aucune grotte ne perce le fond',f)
lab(d,20,(y1-L)*k-120,'Rivage toujours plus haut que l’eau',f,'lm')
lab(d,W-20,(y1-L)*k-120,'Un seul déversoir, puis la chute',f,'rm')
lab(d,mid*k,(y1-(L+deep[0])//2)*k,'%d blocs de fond ici'%(L-deep[0]),f,bg=(70,40,150))
d.line((150,(y1-L)*k-95,(wx[0]-2)*k,(y1-L)*k-14),fill=Y,width=4);d.line((W-200,(y1-L)*k-95,(ed-6)*k,(y1-L)*k-4),fill=Y,width=4)
im.save('out/coupe.png')
# map
a=Image.open('out/carte_avant.png').convert('RGB');b=Image.open('out/carte_apres.png').convert('RGB');c=Image.new('RGB',(1780,940),(24,18,36));c.paste(a,(0,60));c.paste(b,(900,60));d=ImageDraw.Draw(c);d.text((10,10),'Aujourd’hui',font=F(32),fill='white');d.text((910,10),'Proposition',font=F(32),fill='white')
X=lambda x:900+440+x;Z=lambda z:60+440+z
d.ellipse((X(-215)-138,Z(190)-138,X(-215)+138,Z(190)+138),outline=Y,width=5)
g=F(22);lab(d,X(-215),Z(190),'Place du temple',g,fill=Y);lab(d,X(-70),Z(-40),'Grande mer\n'.strip(),g);lab(d,X(-70),Z(-6),'320 x 290, 28 de fond',F(18))
lab(d,X(130),Z(-285),'Cascade dans le vide',g,fill=Y);d.line((X(121),Z(-270),X(108),Z(-240)),fill=(150,110,235),width=6)
lab(d,X(255),Z(-60),'Épave et baleine',g,fill=Y)
c.save('out/cartes.png')
