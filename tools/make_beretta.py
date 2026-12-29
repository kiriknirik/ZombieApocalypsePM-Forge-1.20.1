# Текстуры и модели Beretta. Запуск: pip install pillow numpy; python make_beretta.py
import json, math, numpy as np
from PIL import Image, ImageDraw, ImageFilter
rng=np.random.default_rng(92)
PX=32; ZMAX,YMAX=21,13.5          # 32 px на единицу модели, атлас 1024
def P(z,y): return ((ZMAX-z)*PX*2,(YMAX-y)*PX*2)   # холст x2 для сглаживания

# ---- контуры (z, y); дуло смотрит на -Z ----
SLIDE=[(-1,9.2),(-1,11.1),(-.6,11.6),(17,11.6),(17.8,11),(17.8,9.4),(17.2,9)],
BARREL=[(-1.7,9.7),(-1.7,10.9),(-1,10.9),(-1,9.7)],
FRAME=[(0,7.9),(0,9),(17.2,9),(18.2,8.4),(17.9,7.9),(16.4,7.4),(16.8,6),(10.5,6.4),(10,7.5),(1,7.6)],
GUARD=[(6.6,7.6),(7.6,7.6),(7.5,5.8),(7.9,5),(9,4.8),(11.6,5.1),(11.6,4.4),(8.6,4),(7.3,4.3),(6.7,5.4)],
GRIP=[(10.9,7.2),(16.6,7.6),(16.4,5.8),(17,3.8),(18.2,.8),(18.4,.1),(13.2,.1),(12.5,2),(11.6,4.5)],
MAG=[(13,.1),(18.6,.1),(18.7,-.6),(13,-.6)],
TRIG=[(9.3,7.6),(10.1,7.6),(9.8,6.6),(9.9,5.8),(10.3,5.3),(9.7,5.2),(9.1,6),(9.1,6.8)],
HAMMER=[(17.8,9.9),(17.8,11),(18.6,11.5),(19.1,11.2),(18.5,10.8),(18.5,9.9)],
PANEL=[(11.6,6.6),(15.7,6.9),(15.6,5.4),(17.3,1.2),(13.7,1),(12.3,4.6)],

SW={'steel':(0,(62,70,84)),'matte':(1,(40,42,48)),'wood':(2,(112,58,30)),'black':(3,(14,14,17)),'dot':(4,(245,245,232))}

def noise(h,w,s): return rng.normal(0,s,(h,w))[...,None]
def paint(dot):
    W,H=2048,2048
    base=Image.new('RGBA',(W,H),(0,0,0,0))
    def mat(poly,col,stops,grain=3,wood=False):
        pts=[P(*p) for p in poly]; xs=[p[0] for p in pts]; ys=[p[1] for p in pts]
        x0,y0,x1,y1=int(min(xs))-8,int(min(ys))-8,int(max(xs))+8,int(max(ys))+8
        h,w=y1-y0,x1-x0
        t=np.clip((np.arange(h)-8)/max(1,h-16),0,1)
        k=np.interp(t,[s[0] for s in stops],[s[1] for s in stops])[:,None,None]
        a=np.array(col)*k*np.ones((h,w,3))
        if wood:
            yy,xx=np.mgrid[0:h,0:w]
            g=np.sin((xx+yy*.38+14*np.sin(yy/37)+7*np.sin(xx/23+yy/61))/8.5)
            a=a*(1+.22*g+.10*np.sin(xx/3.1+yy/9))[...,None]
        streak=np.repeat(rng.normal(0,grain,(h,w//12+1)),12,axis=1)[:,:w,None]
        a=np.clip(a+streak+noise(h,w,grain*.6),0,255).astype(np.uint8)
        im=Image.fromarray(a,'RGB').convert('RGBA')
        m=Image.new('L',(W,H),0); ImageDraw.Draw(m).polygon(pts,fill=255)
        base.paste(im,(x0,y0),m.crop((x0,y0,x1,y1)))
    steel=SW['steel'][1]; matte=SW['matte'][1]
    mat(SLIDE[0],steel,[(0,1.9),(.08,1.25),(.3,.95),(.42,1.5),(.5,1.05),(.8,.7),(1,.95)])
    mat(BARREL[0],(96,102,114),[(0,.8),(.3,1.5),(.6,.9),(1,.5)])
    mat(FRAME[0],matte,[(0,1.6),(.15,1.05),(1,.75)])
    mat(GUARD[0],matte,[(0,1.2),(1,.8)])
    mat(GRIP[0],matte,[(0,1.1),(1,.8)])
    mat(MAG[0],(30,31,36),[(0,1.7),(.3,1),(1,.7)])
    mat(TRIG[0],(70,73,82),[(0,1.3),(1,.6)])
    mat(HAMMER[0],(55,58,66),[(0,1.6),(1,.8)])
    mat(PANEL[0],SW['wood'][1],[(0,1.25),(.5,1),(1,.7)],4,True)
    d=ImageDraw.Draw(base)
    def line(a,b,c,w=3): d.line([P(*a),P(*b)],fill=c,width=w)
    dark=(10,11,14,255); hi=(150,162,184,255)
    # затвор: фаски, долы, насечки, окно
    line((-.6,11.5),(17,11.5),hi,4); line((-1,9.2),(17.3,9.2),(118,128,148,255)); line((0,9),(17.2,9),dark,7)
    line((.3,10.4),(11.8,10.4),dark,8); line((.3,10.22),(11.8,10.22),hi,3)
    for i in range(9):
        z=13+i*.42
        line((z,9.35),(z+.35,11.2),dark,11); line((z+.17,9.35),(z+.52,11.2),(125,136,158,255),4)
    d.rounded_rectangle([*P(11.6,11.35),*P(8,10.55)],14,fill=dark,outline=hi,width=3)
    line((11.5,10.75),(8.2,10.75),(105,110,122,255),12)
    # рамка: органы управления
    def pin(z,y,r):
        x,yy=P(z,y); r*=PX*2
        d.ellipse([x-r,yy-r,x+r,yy+r],fill=(72,76,87,255),outline=dark,width=4)
        d.arc([x-r+5,yy-r+5,x+r-5,yy+r-5],180,300,fill=hi,width=4)
        d.line([x-r*.5,yy+r*.3,x+r*.5,yy-r*.3],fill=dark,width=5)
    line((0,8.45),(8,8.45),dark,5); line((0,8.32),(8,8.32),(96,100,112,255),2)
    d.rounded_rectangle([*P(11.9,8.75),*P(9,8.15)],8,fill=(54,57,66,255),outline=dark,width=4)
    for i in range(5): line((9.3+i*.22,8.22),(9.3+i*.22,8.68),dark,4)
    for z,y,r in ((7,8.35,.38),(12.8,8.2,.24),(11.4,6.9,.34)): pin(z,y,r)
    # деревянная щёчка: кант, насечка ромбами, винты, медальон
    pts=[P(*p) for p in PANEL[0]]
    m=Image.new('L',(W,H),0); ImageDraw.Draw(m).polygon([P(*p) for p in [(12.6,5.6),(15.2,5.8),(16.4,2),(14,1.8),(13,4.4)]],fill=255)
    ck=Image.new('RGBA',(W,H),(0,0,0,0)); c=ImageDraw.Draw(ck)
    for k in range(-2048,4096,17):
        c.line([k,0,k+1200,2048],fill=(45,20,8,210),width=4); c.line([k,0,k-1200,2048],fill=(45,20,8,210),width=4)
        c.line([k+5,0,k+1205,2048],fill=(190,120,70,90),width=2)
    base.paste(ck,(0,0),Image.composite(ck.split()[3],Image.new('L',(W,H),0),m))
    d.line(pts+pts[:2],fill=(40,18,8,255),width=7,joint='curve')
    d.line([P(*p) for p in [(11.75,6.45),(15.5,6.75),(15.4,5.4),(17.05,1.35)]],fill=(196,130,80,255),width=3)
    for z,y in ((13.6,5.9),(15.6,1.75)): pin(z,y,.36)
    x,y=P(14.4,3.8)
    for r,col in ((38,(120,100,55)),(32,(222,196,120)),(24,(40,34,24)),(14,(206,180,108)),(6,(255,236,170))):
        d.ellipse([x-r,y-r,x+r,y+r],fill=col+(255,))
    small=base.resize((1024,1024),Image.LANCZOS)
    a=np.array(small); a[...,3]=255; small=Image.fromarray(a)
    # образцы материалов для торцов и верха (нижняя полоса атласа)
    for i,col in SW.values():
        col=dot if i==4 else col
        k=np.interp(np.linspace(0,1,128),[0,.15,.5,.85,1],[.75,1.1,1.4,1.1,.75] if i!=4 else [1]*5)
        t=np.clip(np.array(col)*k[None,:,None]*np.ones((128,128,3))+noise(128,128,2 if i!=4 else 0),0,255)
        small.paste(Image.fromarray(t.astype(np.uint8)),(i*128,896))
    return small
paint(SW['dot'][1]).save('beretta.png')
paint((110,255,150)).save('beretta_aim.png')

# ---- геометрия: контур режется на тонкие слои, соседние сливаются ----
E=[]
def U(z): return round((ZMAX-z)/2,4)      # UV: 16 единиц = 32 единицы модели
def V(y): return round((YMAX-y)/2,4)
def sw(n): i=SW[n][0]; return [i*2+.1,14.1,i*2+1.9,15.9]
def box(f,t,m,side=True):
    (x1,y1,z1),(x2,y2,z2)=f,t
    faces={k:{'uv':sw(m),'texture':'#0'} for k in ('north','south','up','down','east','west')}
    if side:
        faces['east']['uv']=[U(z2),V(y2),U(z1),V(y1)]
        faces['west']['uv']=[U(z1),V(y2),U(z2),V(y1)]
    E.append({'from':[round(v,3) for v in f],'to':[round(v,3) for v in t],'faces':faces})
def spans(poly,y):
    xs=sorted(a[0]+(y-a[1])*(b[0]-a[0])/(b[1]-a[1]) for a,b in zip(poly,poly[1:]+poly[:1]) if (a[1]>y)!=(b[1]>y))
    return [(round(xs[i]*8)/8,round(xs[i+1]*8)/8) for i in range(0,len(xs),2)]
def extrude(poly,w,m,step=.25,side=True):
    lo=min(p[1] for p in poly); hi=max(p[1] for p in poly); n=max(1,round((hi-lo)/step)); h=(hi-lo)/n
    live={}
    for i in range(n+1):
        cur=spans(poly,lo+(i+.5)*h) if i<n else []
        for s in list(live):
            if s not in cur:
                box((8-w/2,live.pop(s),s[0]),(8+w/2,lo+i*h,s[1]),m,side)
        for s in cur:
            if s[1]>s[0]: live.setdefault(s,lo+i*h)
extrude(SLIDE[0],2.9,'steel')
box((6.8,11.6,-.4),(9.2,11.85,4),'steel',False)          # скруглённый верх
box((6.8,11.6,11.8),(9.2,11.85,17),'steel',False)
box((7.35,11.6,4),(8.65,11.75,11.8),'steel',False)       # открытый участок ствола
extrude(BARREL[0],1.3,'steel')
box((7.7,10.05,-1.75),(8.3,10.55,-1.7),'black',False)
extrude(FRAME[0],2.6,'matte')
extrude(GUARD[0],1.0,'matte')
extrude(TRIG[0],.6,'black',.2)
extrude(HAMMER[0],.8,'black',.2)
extrude(GRIP[0],2.4,'matte')
extrude(PANEL[0],3.1,'wood')
extrude(MAG[0],2.8,'matte',.35)
box((6.25,10,14.6),(9.75,10.5,16.4),'black',False)       # предохранитель
box((6.4,8.3,6.4),(9.6,8.75,7.8),'black',False)          # защёлка разборки
# прицельные приспособления
box((7.75,11.85,0),(8.25,12.6,.8),'black',False)
box((6.9,11.85,15.6),(9.1,12.05,16.8),'black',False)
box((6.9,12.05,15.9),(7.55,12.6,16.7),'black',False)
box((8.45,12.05,15.9),(9.1,12.6,16.7),'black',False)
for x,z in ((7.88,.8),(7.1,16.7),(8.66,16.7)):
    box((x,12.2,z),(x+.24,12.44,z+.04),'dot',False)

def disp(t,s,r=(0,0,0)): return {'rotation':list(r),'translation':t,'scale':[s]*3}
S=.7; SIGHT_Y=12.45
display={'firstperson_righthand':disp([0,1.6,0],S),'firstperson_lefthand':disp([0,1.6,0],S),
 'thirdperson_righthand':disp([0,1,-1],.55),'thirdperson_lefthand':disp([0,1,-1],.55),
 'gui':disp([0,1,0],.75,(0,90,0)),'ground':disp([0,2,0],.45),'fixed':disp([0,1,0],.85,(0,90,0))}
ads=disp([-8.96,round(8.32-S*(SIGHT_Y-8),3),0],S)
tex=lambda n:{'0':n,'particle':n}
json.dump({'texture_size':[1024,1024],'textures':tex('mymod:item/beretta'),'elements':E,'display':display},open('beretta.json','w'))

json.dump({'parent':'mymod:item/beretta','textures':tex('mymod:item/beretta_aim'),'display':{**display,'firstperson_righthand':ads}},open('beretta_aim.json','w'))

# ---- превью: маленький растеризатор с z-буфером ----
def render(tex,project,size,bg):
    W,H=size; T=np.array(Image.open(tex).convert('RGB'),float)
    yy=np.linspace(0,1,H)[:,None,None]
    img=np.array(bg[0],float)*(1-yy)+np.array(bg[1],float)*yy; img=img*np.ones((H,W,3)); zb=np.full((H,W),1e9)
    for e in E:
        (x1,y1,z1),(x2,y2,z2)=e['from'],e['to']
        Q={'west':((x1,y2,z1),(x1,y2,z2),(x1,y1,z1)),'east':((x2,y2,z2),(x2,y2,z1),(x2,y1,z2)),
           'north':((x2,y2,z1),(x1,y2,z1),(x2,y1,z1)),'south':((x1,y2,z2),(x2,y2,z2),(x1,y1,z2)),
           'up':((x1,y2,z1),(x2,y2,z1),(x1,y2,z2)),'down':((x1,y1,z2),(x2,y1,z2),(x1,y1,z1))}
        for k,(a,b,c) in Q.items():
            d=tuple(b[i]+c[i]-a[i] for i in range(3))
            p=np.array([project(v) for v in (a,b,d,c)]); 
            if sum(p[i,0]*p[(i+1)%4,1]-p[(i+1)%4,0]*p[i,1] for i in range(4))<=0: continue
            x0,y0=np.maximum(np.floor(p[:,:2].min(0)),0).astype(int)
            xe,ye=np.minimum(np.ceil(p[:,:2].max(0))+1,[W,H]).astype(int)
            if xe<=x0 or ye<=y0: continue
            gx,gy=np.meshgrid(np.arange(x0,xe)+.5,np.arange(y0,ye)+.5)
            u1,v1,u2,v2=[q*64 for q in e['faces'][k]['uv']]
            sh={'up':1.1,'down':.55,'north':.75,'south':.8}.get(k,1)
            for ids,uvs in (((0,1,2),((0,0),(1,0),(1,1))),((0,2,3),((0,0),(1,1),(0,1)))):
                A,B,C=p[list(ids)]
                den=(B[1]-C[1])*(A[0]-C[0])+(C[0]-B[0])*(A[1]-C[1])
                if abs(den)<1e-9: continue
                l1=((B[1]-C[1])*(gx-C[0])+(C[0]-B[0])*(gy-C[1]))/den
                l2=((C[1]-A[1])*(gx-C[0])+(A[0]-C[0])*(gy-C[1]))/den; l3=1-l1-l2
                w=l1/A[2]+l2/B[2]+l3/C[2]; z=1/w
                inside=(l1>=-1e-4)&(l2>=-1e-4)&(l3>=-1e-4)&(z<zb[y0:ye,x0:xe])
                uu=(l1*uvs[0][0]/A[2]+l2*uvs[1][0]/B[2]+l3*uvs[2][0]/C[2])/w
                vv=(l1*uvs[0][1]/A[2]+l2*uvs[1][1]/B[2]+l3*uvs[2][1]/C[2])/w
                tx=np.clip(u1+(u2-u1)*np.clip(uu,.001,.999),0,1023).astype(int)
                ty=np.clip(v1+(v2-v1)*np.clip(vv,.001,.999),0,1023).astype(int)
                img[y0:ye,x0:xe][inside]=np.clip(T[ty,tx]*sh,0,255)[inside]; zb[y0:ye,x0:xe][inside]=z[inside]
    return Image.fromarray(img.astype(np.uint8))
yaw,pit=math.radians(-72),math.radians(12)
def side(p):
    x,y,z=p[0]-8,p[1]-6,p[2]-8.5
    x,z=x*math.cos(yaw)+z*math.sin(yaw),-x*math.sin(yaw)+z*math.cos(yaw)
    y,z=y*math.cos(pit)-z*math.sin(pit),y*math.sin(pit)+z*math.cos(pit)
    k=100*80/(80-z); return (1200+x*k,800-y*k,80-z)
render('beretta.png',side,(2400,1600),((92,100,116),(24,27,34))).resize((1200,800),Image.LANCZOS).save('preview.png')
F=800/math.tan(math.radians(35))
def fp(p):   # как видит игрок при прицеливании (FOV 70)
    o=(.56,-.52,-.72); t=ads['translation']
    x,y,z=[o[i]+t[i]/16+S*(p[i]-8)/16 for i in range(3)]
    d=max(-z,.05); return (1200+F*x/d,800-F*y/d,d)
render('beretta_aim.png',fp,(2400,1600),((150,185,225),(96,120,80))).resize((1200,800),Image.LANCZOS).save('preview_aim.png')
print(len(E))

# ---- установка в мод ----
import os
ASSETS='src/main/resources/assets'  # папка assets в репозитории
MODID='zombieapocalypsepm'                       # id мода
NAME='beretta_92fs'                      # имя модели и текстуры пистолета
AIM='beretta_92fs_aim'                   # имя модели и текстуры прицеливания
tx=f'{ASSETS}/{MODID}/textures/item'; md=f'{ASSETS}/{MODID}/models/item'
os.makedirs(tx,exist_ok=True); os.makedirs(md,exist_ok=True)
for src,dst in (('beretta',NAME),('beretta_aim',AIM)):
    Image.open(f'{src}.png').save(f'{tx}/{dst}.png')
    t=open(f'{src}.json').read()
    t=t.replace('mymod:item/beretta_aim',f'{MODID}:item/{AIM}').replace('mymod:item/beretta',f'{MODID}:item/{NAME}')
    open(f'{md}/{dst}.json','w').write(t)
    os.remove(f'{src}.png'); os.remove(f'{src}.json')

import json
R='src/main/resources/assets/zombieapocalypsepm/models/item/'
d=json.load(open(R+'beretta_92fs.json'))
d.pop('overrides',None)
def part(f,t):
    d['elements'].append({'from':f,'to':t,'faces':{k:{'uv':[6.1,14.1,7.9,15.9],'texture':'#0'} for k in ('north','south','east','west','up','down')}})
part([7.3,9.55,-9],[8.7,11.05,-1.7])
part([7.55,9.35,-8.8],[8.45,11.25,-1.9])
part([7.1,9.8,-8.8],[8.9,10.8,-1.9])
json.dump(d,open(R+'beretta_92fs_silenced.json','w'))

# ---- тонкое прицеливание Beretta ----
import json
from PIL import Image, ImageDraw
M='src/main/resources/assets/zombieapocalypsepm/'
# палитра 8 плиток по 16 px в ряд: (свет, тень)
pal=[((150,160,178),(112,121,139)),((100,108,124),(72,79,94)),((62,67,80),(42,46,56)),((28,30,37),(14,15,19)),
     ((150,86,46),(96,50,26)),((188,120,70),(140,82,44)),((170,255,205),(110,235,170)),((190,198,214),(150,160,178))]
im=Image.new('RGBA',(128,128),(0,0,0,255)); d=ImageDraw.Draw(im)
for i,(a,b) in enumerate(pal):
    for y in range(16):
        d.line([i*16,y,i*16+15,y],fill=tuple(int(p+(q-p)*y/15) for p,q in zip(a,b))+(255,))
im.save(M+'textures/item/beretta_92fs_aim.png')
E=[]
def box(x,y1,y2,z1,z2,c):   # симметрично относительно середины, ширина x
    part(8-x/2,8+x/2,y1,y2,z1,z2,c)
def part(x1,x2,y1,y2,z1,z2,c):
    uv=[c*2+.25,.25,c*2+1.75,1.75]
    E.append({'from':[round(x1,3),y1,z1],'to':[round(x2,3),y2,z2],'faces':{k:{'uv':uv,'texture':'#0'} for k in ('north','south','east','west','up','down')}})
# затвор: округлый верх из тонких слоёв
box(2.1,9.5,10.8,5,14,2)
for i,(w,c) in enumerate(((2.04,1),(1.94,1),(1.8,1),(1.6,1),(1.36,0))):
    box(w,round(10.8+i*.12,2),round(10.92+i*.12,2),5,14,c)
# задняя стенка затвора и курок
box(1.7,9.7,10.95,14,14.04,1); box(1.3,10.95,11.2,14,14.04,1)
box(.62,9.7,10.8,14.04,14.08,3)
box(.34,10.1,10.85,14.08,14.4,2); box(.34,10.85,10.97,14.2,14.4,0)
# рамка и рукоять
box(1.9,8.9,9.5,5,14.2,3); box(1.3,8.6,8.9,11,14.5,3)
box(1.5,5.0,8.6,11.8,13.8,3); box(1.9,5.4,8.3,12,13.6,4); box(.9,5.0,8.6,13.8,13.86,3)
# целик и мушка
box(.92,11.42,11.55,13,13.7,3)
for x in (7.55,8.31): part(x,x+.14,11.55,12,13.3,13.7,3)
for x in (7.58,8.34): part(x,x+.08,11.8,11.9,13.7,13.73,6)
box(.34,11.4,12,5.2,5.7,3); box(.15,11.8,11.94,5.7,5.73,6)
S=.6; SIGHT_Y=12.0
def disp(t,s): return {'rotation':[0,0,0],'translation':t,'scale':[s]*3}
old=json.load(open(M+'models/item/beretta_92fs.json'))['display']
tex='zombieapocalypsepm:item/beretta_92fs_aim'
json.dump({'texture_size':[128,128],'textures':{'0':tex,'particle':tex},'elements':E,
  'display':{**old,'firstperson_righthand':disp([-8.96,round(8.32-S*(SIGHT_Y-8),3),0],S)}},
  open(M+'models/item/beretta_92fs_aim.json','w'))
