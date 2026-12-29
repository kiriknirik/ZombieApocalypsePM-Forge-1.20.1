# Glock 17, MP5, АПС: модели, текстуры и прицеливание. Запуск из корня репозитория.
import json, random
from PIL import Image, ImageDraw
M='src/main/resources/assets/zombieapocalypsepm/'
MOD='zombieapocalypsepm:item/'
SW=[(58,62,72),(36,37,42),(18,18,21),(104,58,32),(96,104,118),(140,255,190),(46,48,52)]  # сталь,матовый,чёрный,дерево,светлая сталь,точка,полимер
U=lambda z:(26-z)/2; V=lambda y:(12-y)/2
def P(z,y): return ((26-z)*32,(12-y)*32)          # холст 1024x1024, потом 512
def cl(c,k): return tuple(max(0,min(255,int(v*k))) for v in c)+(255,)
def rect(z1,y1,z2,y2): return [(z1,y1),(z1,y2),(z2,y2),(z2,y1)]
def spans(p,y):
    x=sorted(a[0]+(y-a[1])*(b[0]-a[0])/(b[1]-a[1]) for a,b in zip(p,p[1:]+p[:1]) if (a[1]>y)!=(b[1]>y))
    return [(round(x[i]*8)/8,round(x[i+1]*8)/8) for i in range(0,len(x),2)]
def cube(E,f,t,c,side=False):
    uv=[c*2+.2,14.2,c*2+1.8,15.8]
    F={k:{'uv':uv,'texture':'#0'} for k in ('north','south','east','west','up','down')}
    if side:
        F['east']={'uv':[U(t[2]),V(t[1]),U(f[2]),V(f[1])],'texture':'#0'}
        F['west']={'uv':[U(f[2]),V(t[1]),U(t[2]),V(f[1])],'texture':'#0'}
    E.append({'from':[round(v,3) for v in f],'to':[round(v,3) for v in t],'faces':F})

def build(parts,marks,dot):
    random.seed(7)
    im=Image.new('RGBA',(1024,1024),(0,0,0,0)); d=ImageDraw.Draw(im); E=[]
    for poly,w,c in parts:
        lo=min(p[1] for p in poly); hi=max(p[1] for p in poly); n=max(1,round((hi-lo)/.25)); h=(hi-lo)/n
        # покраска: градиент, блик, шум
        m=Image.new('L',(1024,1024),0); ImageDraw.Draw(m).polygon([P(*p) for p in poly],fill=255)
        g=Image.new('RGBA',(1024,1024)); gd=ImageDraw.Draw(g)
        y0,y1=int((12-hi)*32),int((12-lo)*32)
        for y in range(y0,y1+1):
            t=(y-y0)/max(1,y1-y0); k=1.55-1.6*t if t<.25 else 1.15-.45*t
            if .38<t<.48: k+=.3
            gd.line([0,y,1023,y],fill=cl(SW[c],k))
        for _ in range(2600):
            x,y=random.randrange(1024),random.randint(y0,y1); p=g.getpixel((x,y))
            gd.line([x,y,x+random.randint(4,30),y],fill=cl(p[:3],random.uniform(.9,1.14)),width=1)
        im.paste(g,(0,0),m)
        live={}
        for i in range(n+1):
            cur=spans(poly,lo+(i+.5)*h) if i<n else []
            for s in list(live):
                if s not in cur: cube(E,(8-w/2,live.pop(s),s[0]),(8+w/2,lo+i*h,s[1]),c,True)
            for s in cur:
                if s[1]>s[0]: live.setdefault(s,lo+i*h)
    for kind,a,b,w,col in marks:    # гравировка: 'l' линия, 'o' винт/штифт
        if kind=='l': d.line([P(*a),P(*b)],fill=col+(255,),width=w)
        else:
            x,y=P(*a); d.ellipse([x-w,y-w,x+w,y+w],fill=col+(255,),outline=(8,8,10,255),width=4)
            d.line([x-w/2,y+w/3,x+w/2,y-w/3],fill=(8,8,10,255),width=4)
    im=im.resize((512,512),Image.LANCZOS); d=ImageDraw.Draw(im)
    for i,c in enumerate(SW):
        c=dot if i==5 else c
        for y in range(64):
            d.line([i*64,448+y,i*64+63,448+y],fill=cl(c,1 if i==5 else 1.3-.6*y/63))
    return im,E

K=(8,8,10); H=(150,160,180)
def serr(z,y1,y2,n): return [('l',(z+i*.5,y1),(z+i*.5+.3,y2),10,K) for i in range(n)]+[('l',(z+i*.5+.15,y1),(z+i*.5+.45,y2),3,H) for i in range(n)]
def checker(z1,y1,z2,y2,col):
    out=[]; y=y1
    while y<=y2: out.append(('l',(z1,y),(z2,y),3,col)); y+=.45
    return out

GUNS={
'glock_17':dict(
  parts=[([(-1,9.2),(-1,11),(-.4,11.6),(17,11.6),(17,9.2)],2.8,0),
    (rect(-1.6,9.7,-1,10.9),1.2,4),
    ([(0,7.8),(0,9.2),(17.6,9.2),(17.8,8.4),(16.2,7.6),(10,6.6),(9.6,7.6),(1,7.6)],2.6,6),
    ([(6.4,7.6),(7.2,7.6),(7.2,4.9),(11.6,4.9),(11.6,4.2),(6.4,4.2)],1.0,6),
    ([(9.2,7.6),(9.9,7.6),(10,5.6),(9.3,5.2),(9,6.4)],.6,2),
    ([(10.8,7.2),(16.2,7.6),(16.2,5.6),(18.2,.4),(13,.4),(12.4,2.6),(11.6,4.2)],2.5,6),
    (rect(12.8,-.4,18.6,.4),2.7,2)],
  marks=serr(12.6,9.5,11.2,7)+[('l',(5,10.9),(10,10.9),22,K),('l',(-1,9.25),(17,9.25),7,K),('l',(.5,8.3),(6,8.3),10,K),
    ('o',(8,8.3),None,9,(60,62,70)),('o',(12.6,8.2),None,7,(60,62,70))]+checker(12.9,1.2,16.4,5.2,(14,14,17)),
  sight=12.2, rear=(17,2.8), front=0, disp=.75, stock=False),
'aps':dict(
  parts=[([(-2,9.2),(-2,11),(-1.4,11.5),(16.6,11.5),(17.4,10.8),(17.4,9.2)],2.8,0),
    (rect(-2.8,9.7,-2,10.9),1.3,4),
    ([(-1,8),(-1,9.2),(17.6,9.2),(18.4,8.4),(16.6,7.2),(10.4,6.4),(10,7.8),(0,7.8)],2.7,1),
    ([(5.8,7.8),(6.7,7.8),(7.2,5),(11.6,4.8),(11.6,4.1),(6.8,4.2)],1.0,1),
    ([(9,7.8),(9.8,7.8),(9.6,6),(10.3,5.2),(9.4,5.1),(8.8,6.2)],.6,2),
    ([(17.4,9.8),(17.4,11),(18.4,11.6),(19,11),(18.3,9.8)],.8,2),
    ([(10.8,7.2),(16.8,7.4),(16.8,4.6),(18.8,-.6),(13,-.6),(11.6,4.2)],2.4,1),
    ([(11.6,6.4),(15.8,6.6),(15.8,4.4),(17.5,0),(13.6,0),(12.2,4)],3.1,3),
    (rect(12.8,-1.3,19.2,-.6),2.9,2)],
  marks=serr(12.4,9.5,11.1,8)+[('l',(0,10.6),(11,10.6),14,K),('l',(0,10.42),(11,10.42),3,H),('l',(-2,9.25),(17,9.25),7,K),
    ('o',(14.4,10),None,14,(70,74,84)),('o',(7,8.5),None,10,(70,74,84)),('o',(13.8,5.2),None,9,(90,92,100)),('o',(15.4,1),None,9,(90,92,100))]
    +checker(13.4,.8,16,4.2,(46,22,10)),
  sight=12.2, rear=(17,2.8), front=-1, disp=.75, stock=False),
'mp5':dict(
  parts=[([(2,8),(2,10.6),(3,11.2),(17,11.2),(18.4,10.2),(18.4,8)],2.6,0),
    ([(-1,7),(-1,9.4),(0,9.9),(7,9.9),(7,7),(6,6.6),(0,6.6)],3.0,1),
    (rect(-5,8.3,-1,9.4),1.0,4),(rect(-5.8,8.1,-5,9.6),1.3,2),
    (rect(-2,9.9,8,10.7),1.2,0),(rect(-3,9.4,-2,11.6),1.0,2),
    ([(7,6.6),(7,8),(17,8),(17,6.8),(12,6.2),(11,6.6)],2.4,1),
    ([(7.4,6.8),(9.8,6.8),(9,3),(7.6,0),(5.2,.8),(6.6,3.6)],1.8,2),
    ([(10.4,6.6),(10.9,6.6),(11.1,4.4),(13.2,4.4),(13.2,3.9),(10.5,3.9)],1.0,1),
    ([(11.6,6.4),(12.2,6.4),(12,5),(11.4,5.2)],.6,2),
    ([(13,6.6),(15.4,6.8),(16.6,1.8),(14,1.4),(13,4)],2.2,6),
    ([(18.4,10),(25,9.6),(26,9),(26,4.6),(24.6,4.6),(21,7.6),(18.4,8.2)],2.0,6),
    (rect(15.6,11.2,17,11.8),1.6,2)],
  marks=[('l',(i*.9,7.2),(i*.9,9),9,K) for i in range(7)]+serr(3.5,9.9,10.6,2)+[('l',(8.5,10.3),(12.5,10.3),24,K),
    ('l',(2,8.1),(18,8.1),6,K),('o',(14,8.9),None,11,(70,74,84)),('o',(3.4,8.6),None,8,(70,74,84)),('o',(17,8.7),None,8,(70,74,84))]
    +[('l',(5.6+i*.45,1+i*.9),(7.8+i*.3,.4+i*.9),5,(60,62,70)) for i in range(5)]+checker(13.6,2.4,15.6,5.6,(16,16,19)),
  sight=12.4, rear=(17,2.6), front=-2.5, disp=.62, stock=True)}

def aim_parts(g):      # узкий вид сзади: корпус, рукоять, тонкие целик и мушка
    E=[]; z,w=g['rear']; f=g['front']; y=g['sight']; top=11.2 if g['stock'] else 11.5
    def box(x,y1,y2,z1,z2,c): cube(E,(8-x/2,y1,z1),(8+x/2,y2,z2),c)
    box(w*.78,9.2,top-.45,5,z,0)
    for i,k in enumerate((.72,.64,.52)): box(w*k,top-.45+i*.15,top-.3+i*.15,5,z,0 if i<2 else 4)
    box(w*.62,9.6,top-.6,z,z+.04,1); box(.5,9.7,top-.5,z+.04,z+.08,2)
    box(w*.7,8.6,9.2,5,z,1); box(w*.5,5,8.6,z-4,z-2,2); box(w*.62,5.4,8.2,z-3.8,z-2.2,6 if g['stock'] else 3)
    box(.92,top,y-.45,z-1,z-.3,2)
    for x in (7.55,8.31): cube(E,(x,y-.45,z-1),(x+.14,y+.1,z-.3),2)
    for x in (7.58,8.34): cube(E,(x,y-.1,z-.3),(x+.08,y,z-.27),5)
    box(.34,top-.3,y,f,f+.5,2); box(.15,y-.2,y-.06,f+.5,f+.53,5)
    if g['stock']:     # кольцо мушки MP5
        for x in (7.35,8.51): cube(E,(x,y-.6,f),(x+.14,y+.4,f+.5),2)
        box(1.3,y+.4,y+.54,f,f+.5,2)
    return E

def disp(t,s,r=(0,0,0)): return {'rotation':list(r),'translation':t,'scale':[s]*3}
def save(name,tex,E,display,overrides=None):
    d={'textures':{'0':MOD+tex,'particle':MOD+tex},'elements':E,'display':display}
    if overrides: d['overrides']=overrides
    json.dump(d,open(M+f'models/item/{name}.json','w'))

for n,g in GUNS.items():
    im,E=build(g['parts'],g['marks'],(235,240,232)); im.save(M+f'textures/item/{n}.png')
    aim,_=build(g['parts'],g['marks'],(140,255,190)); aim.save(M+f'textures/item/{n}_aim.png')
    y=g['sight']
    for x in (7.55,8.31): cube(E,(x,y-.6,g['rear'][0]-1),(x+.14,y,g['rear'][0]-.2),2)
    cube(E,(7.83,11.2 if g['stock'] else 11.5,g['front']),(8.17,y,g['front']+.6),2)
    S=g['disp']; z=-2 if g['stock'] else 0
    display={'firstperson_righthand':disp([0,1.5,z],S),'firstperson_lefthand':disp([0,1.5,z],S),
      'thirdperson_righthand':disp([0,1,-1],S*.75),'thirdperson_lefthand':disp([0,1,-1],S*.75),
      'gui':disp([-2.5 if g['stock'] else 0,1,0],.48 if g['stock'] else .75,(0,90,0)),
      'ground':disp([0,2,0],.4),'fixed':disp([0,1,0],.5 if g['stock'] else .85,(0,90,0))}
    p=M+f'models/item/{n}.json'
    old=[o for o in json.load(open(p)).get('overrides',[]) if 'zombieapocalypsepm:aiming' not in o['predicate']]
    save(n,n,E,display,old+[{'predicate':{'zombieapocalypsepm:aiming':1},'model':MOD+n+'_aim'}])
    save(n+'_aim',n+'_aim',aim_parts(g),{**display,'firstperson_righthand':disp([-8.96,round(8.32-.6*(y-8),3),0],.6)})
    S2=list(E); m=g['front']-(4.6 if g['stock'] else 2.6); bar=9.4 if n=='mp5' else 10.3
    cube(S2,(7.3,bar-.7,m-5),(8.7,bar+.7,g['front']-(2.8 if n=='mp5' else .8)),2)
    save(n+'_silenced',n,S2,display)
