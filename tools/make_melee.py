# Объёмные модели и текстуры мачете и лома. Запуск из корня: python tools/make_melee.py (нужен Pillow)
import json, math, random
from PIL import Image, ImageDraw
A='src/main/resources/assets/zombieapocalypsepm/'

def tile(kind,c,seed):
    r=random.Random(seed); im=Image.new('RGBA',(128,128)); d=ImageDraw.Draw(im)
    cl=lambda k,b=c: tuple(max(0,min(255,int(v*k))) for v in b)+(255,)
    for y in range(128): d.line([0,y,127,y],fill=cl(1.15-.3*y/127))
    if kind in ('steel','paint'):
        for _ in range(420):
            x,y=r.randrange(128),r.randrange(128); d.line([x,y,x,y+r.randint(2,14)],fill=cl(r.uniform(.9,1.16)))
    if kind=='paint':                      # сколы краски до металла
        for _ in range(38):
            x,y=r.randrange(124),r.randrange(124); w,h=r.randint(2,7),r.randint(2,6)
            d.ellipse([x,y,x+w,y+h],fill=(112,110,108,255)); d.point((x+1,y+1),fill=(178,176,170,255))
    if kind=='steel':                      # пятна ржавчины
        for _ in range(16):
            x,y=r.randrange(122),r.randrange(122)
            d.ellipse([x,y,x+r.randint(2,8),y+r.randint(2,6)],fill=(128,78,48,255))
    if kind=='wrap':                       # обмотка рукояти
        for y in range(-128,128,18):
            d.line([0,y,127,y+64],fill=cl(.55),width=6); d.line([0,y+7,127,y+71],fill=cl(1.45),width=2)
    d.line([1,0,1,127],fill=cl(1.4),width=3); d.line([126,0,126,127],fill=cl(.6),width=3)
    return im

class Item:
    def __init__(s,mats,seed):
        s.E=[]; s.ix={}; s.tex=Image.new('RGBA',(512,512),(0,0,0,0))
        for i,(m,kind,c) in enumerate(mats):
            s.ix[m]=i; s.tex.paste(tile(kind,c,seed+i),((i%4)*128,(i//4)*128))
    def box(s,x1,y1,x2,y2,t,m):            # t = толщина по z
        i=s.ix[m]; u,v=(i%4)*4,(i//4)*4
        F={}
        for k,w,h in (('north',x2-x1,y2-y1),('south',x2-x1,y2-y1),('east',t,y2-y1),('west',t,y2-y1),('up',x2-x1,t),('down',x2-x1,t)):
            F[k]={'uv':[u+.05,v+.05,round(u+min(3.95,max(.6,w)),3),round(v+min(3.95,max(.6,h)),3)],'texture':'#0'}
        s.E.append({'from':[round(x1,3),round(y1,3),round(8-t/2,3)],'to':[round(x2,3),round(y2,3),round(8+t/2,3)],'faces':F})

def machete():
    g=Item([('steel','steel',(138,146,152)),('edge','steel',(206,212,216)),('spine','steel',(86,92,98)),
            ('wrap','wrap',(72,62,44)),('black','flat',(30,30,32)),('brass','steel',(160,128,70))],11)
    g.box(6.8,-3,9.2,-2,1.6,'black')                  # навершие
    g.box(7.0,-2,9.0,4.4,1.3,'wrap')
    for y in (-1.2,3.2): g.box(7.7,y,8.3,y+.6,1.45,'brass')
    g.box(6.2,4.4,9.8,5.2,1.6,'black')                # гарда
    y=5.2; n=30; h=.5
    for i in range(n):                                # клинок: расширяется кверху, остриё скошено
        f=i/(n-1); left=7.0-.25*f; right=8.9+1.5*min(1,f/.8)
        if f>.8:
            k=(f-.8)/.2; right=10.4-2.7*k*k; left=7.0-.25*f+.35*k*k
        g.box(left,y,left+.35,y+h,.5,'spine')
        g.box(left+.35,y,right-.45,y+h,.42,'steel')
        g.box(right-.45,y,right,y+h,.18,'edge')
        y+=h
    g.box(7.7,6,8.0,15,.5,'spine')                    # дол
    return g

def crowbar():
    g=Item([('red','paint',(150,36,30)),('dark','paint',(104,26,24)),('steel','steel',(132,136,140)),
            ('wrap','wrap',(34,34,36))],23)
    def bar(x1,y1,x2,y2,m,t=1.3): g.box(x1,y1,x2,y2,t,m)
    bar(7.3,-1,8.7,18,'red')
    bar(7.75,-1,8.25,18,'dark',1.42)                  # грани шестигранника
    bar(7.15,-.5,8.85,5,'wrap',1.55)
    for a,b,y1,y2,t,m in ((7.5,9.0,-1.9,-1,1.1,'red'),(7.9,9.5,-2.7,-1.9,.8,'steel'),(8.4,10.0,-3.3,-2.7,.45,'steel')):
        bar(a,y1,b,y2,m,t)                            # плоская лопатка снизу
    cx,cy,R=10.6,18,2.6                               # изогнутый крюк
    n=22
    for i in range(n+1):
        a=math.pi-i*math.pi*1.12/n
        x,y=cx+R*math.cos(a),cy+R*math.sin(a)
        m='red' if i<n-5 else 'steel'
        w=.68 if i<n-5 else max(.28,.68-(i-(n-5))*.08)
        bar(x-w,y-w,x+w,y+w,m,max(.5,w*1.9))
    return g

DISPLAY={'thirdperson_righthand':{'rotation':[0,-90,10],'translation':[0,4,.5],'scale':[.85]*3},
 'thirdperson_lefthand':{'rotation':[0,90,-10],'translation':[0,4,.5],'scale':[.85]*3},
 'firstperson_righthand':{'rotation':[0,-90,-20],'translation':[1.13,3.2,1.13],'scale':[.68]*3},
 'firstperson_lefthand':{'rotation':[0,90,20],'translation':[1.13,3.2,1.13],'scale':[.68]*3},
 'gui':{'rotation':[0,0,-45],'translation':[-.8,-.8,0],'scale':[.72]*3},
 'ground':{'rotation':[0,0,0],'translation':[0,3,0],'scale':[.5]*3},
 'fixed':{'rotation':[0,180,-45],'translation':[0,0,0],'scale':[.72]*3},
 'head':{'rotation':[0,180,0],'translation':[0,13,7],'scale':[1]*3}}

for n,build in (('machete',machete),('crowbar',crowbar)):
    g=build(); g.tex.save(A+f'textures/item/{n}_model.png')
    t=f'zombieapocalypsepm:item/{n}_model'
    json.dump({'gui_light':'front','textures':{'0':t,'particle':t},'elements':g.E,'display':DISPLAY},
              open(A+f'models/item/{n}.json','w'))
    print(n,'готово,',len(g.E),'элементов')
