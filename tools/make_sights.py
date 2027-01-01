# Виды прицеливания: у каждого оружия своя форма и своя текстура (атлас 512x512, тайлы 128px).
# Линия прицеливания: x=8, y=12.2. Запуск из корня репозитория.
import json, random, math
from PIL import Image, ImageDraw
M='src/main/resources/assets/zombieapocalypsepm/'
MOD='zombieapocalypsepm:item/'
Y=12.2
def cl(c,k): return tuple(max(0,min(255,int(v*k))) for v in c)+(255,)

def tile(kind,c,seed):
    im=Image.new('RGBA',(128,128),cl(c,1)); d=ImageDraw.Draw(im)
    if kind!='dot':
        for y in range(128): d.line([0,y,127,y],fill=cl(c,1.18-.36*y/127))
    return im

class Gun:
    def __init__(s,name,mats):
        s.name=name; s.E=[]; s.ix={}
        s.tex=Image.new('RGBA',(512,512),(0,0,0,0))
        for i,(k,kind,c) in enumerate(mats):
            s.ix[k]=i; s.tex.paste(tile(kind,c,i+len(name)),((i%4)*128,(i//4)*128))
    def box(s,x1,y1,z1,x2,y2,z2,m):
        i=s.ix[m]; u,v=(i%4)*4,(i//4)*4
        F={k:{'uv':[u+.05,v+.05,u+3.95,v+3.95],'texture':'#0'} for k in ('north','south','east','west','up','down')}
        s.E.append({'m':m,'from':[round(n,3) for n in (x1,y1,z1)],'to':[round(n,3) for n in (x2,y2,z2)],'faces':F})
    def mid(s,w,y1,y2,z1,z2,m,x=8): s.box(x-w/2,y1,z1,x+w/2,y2,z2,m)
    def disc(s,cx,cy,R,z1,z2,m,r=0,n=20):   # круг или кольцо из полос
        h=2*R/n
        for i in range(n):
            a=cy-R+i*h; t=a+h/2-cy; o=math.sqrt(R*R-t*t)
            if abs(t)<r:
                q=math.sqrt(r*r-t*t); s.box(cx-o,a,z1,cx-q,a+h,z2,m); s.box(cx+q,a,z1,cx+o,a+h,z2,m)
            else: s.box(cx-o,a,z1,cx+o,a+h,z2,m)

def stack(g,layers,z1,z2,m,top=None):   # тонкие слои (ширина, низ, верх): плавный профиль
    for i,(w,a,b) in enumerate(layers):
        g.mid(w,a,b,z1,z2,top if top and i==len(layers)-1 else m)

def pal(name,main,light,grip,dot):
    return Gun(name,[('main','f',main),('light','f',light),('sight','f',(20,21,25)),('dark','f',(11,11,13)),
        ('grip','f',grip),('dot','dot',dot),('hull','dot',tuple(int(v*1.04) for v in main)),('hull_dark','dot',(18,19,22)),('hull_metal','f',(70,74,84)),('hull_skin','f',(172,122,94)),('hull_shade','f',(132,90,68)),('hull_sleeve','f',(66,74,56)),('frame','f',tuple(int(v*.75) for v in main))])

def glock():   # узкий угловатый затвор с фаской, белая скоба
    g=pal('glock_17',(52,55,61),(92,97,106),(40,42,45),(236,240,230))
    stack(g,[(2.0,9.5,11.15),(1.82,11.15,11.3),(1.6,11.3,11.45)],5,14,'main','light')
    g.mid(1.6,9.7,11.05,14,14.04,'frame'); g.mid(.6,10.1,10.75,14.04,14.08,'dark')
    g.mid(1.8,8.9,9.5,5,14.2,'frame'); g.mid(1.5,5,8.9,11.8,13.8,'grip')
    g.mid(.95,11.45,11.7,13,13.7,'sight')
    for x in (7.4,8.2): g.box(x,11.7,13.2,x+.4,Y,13.7,'sight')
    for x in (7.72,8.2): g.box(x,11.74,13.7,x+.08,Y-.05,13.73,'dot')
    g.mid(.56,11.66,11.74,13.7,13.73,'dot')
    g.mid(.5,11.45,Y,5,5.6,'sight'); g.mid(.18,Y-.2,Y-.06,5.6,5.63,'dot')
    return g

def aps():     # круглый воронёный затвор, курок, деревянные щёчки, красная мушка
    g=pal('aps',(50,60,82),(104,116,142),(134,72,36),(240,70,44))
    stack(g,[(2.1,9.5,10.7),(2.02,10.7,10.84),(1.88,10.84,10.98),(1.68,10.98,11.12),(1.4,11.12,11.26),(1.0,11.26,11.38)],5,14,'main','light')
    g.mid(.62,9.7,10.7,14,14.08,'dark')
    g.mid(.34,10.0,10.95,14.08,14.45,'light'); g.mid(.5,10.95,11.1,14.25,14.45,'main')
    g.mid(1.9,8.9,9.5,5,14.2,'frame'); g.mid(1.4,5,8.9,11.8,13.8,'frame'); g.mid(1.86,5.2,8.5,12.1,13.7,'grip')
    g.box(9.05,10.15,13.2,9.3,10.4,14.3,'light')                       # предохранитель
    g.mid(1.1,11.38,11.62,13,13.7,'sight')
    for sg in (-1,1):                                                   # скруглённые плечи, U-паз
        for o,w,h in ((.19,.12,Y),(.31,.14,Y-.07),(.45,.12,Y-.18)):
            a,b=sorted((8+sg*o,8+sg*(o+w))); g.box(a,11.62,13.3,b,h,13.7,'sight')
    for z,h in ((6.2,11.55),(5.8,11.72),(5.4,11.86)): g.mid(.4,11.38,h,z-.4,z,'sight')
    g.mid(.44,11.7,Y,5,5.4,'sight'); g.mid(.14,Y-.18,Y-.04,5.4,5.43,'dot')
    return g

def mp5():     # маленький диоптр на широком основании, мушка в тонком кольце
    g=pal('mp5',(44,46,52),(86,91,100),(34,35,38),(236,240,230))
    stack(g,[(2.3,9.3,10.6),(2.14,10.6,10.82),(1.86,10.82,11.02),(1.5,11.02,11.16)],5,14,'main','light')
    g.mid(2.4,8.4,9.3,9,14.2,'frame'); g.mid(1.4,5,8.4,11.8,13.6,'grip')
    g.mid(1.45,11.16,11.45,13,13.8,'main'); g.mid(1.0,11.45,11.68,13.2,13.75,'main')
    R,lo,top,h=.36,11.1,Y+.66,.04      # обтекаемый целик: расширяется к корпусу, верх дугой
    y=lo
    while y<top-1e-6:
        c=y+h/2
        W=.74*math.sqrt(max(0,1-((c-Y)/(top-Y))**2)) if c>Y else .74+.32*((Y-c)/(Y-lo))**2
        d=c-Y; q=math.sqrt(R*R-d*d) if abs(d)<R else 0
        for a,b in ((8-W,8-q),(8+q,8+W)): g.box(a,y,13.4,b,y+h,13.75,'hull')
        y+=h
    g.disc(8,Y,R+.08,13.75,13.77,'hull_dark',r=R,n=36)
    for x in (6.38,9.34):                              # направляющие сложенного приклада
        g.box(x,9.55,9,x+.28,9.95,14.5,'hull_metal')
    for w,a,b in ((2.5,8.85,9.2),(3.0,8.45,8.85),(3.2,8.05,8.45),(2.9,7.7,8.05)):   # затыльник приклада
        g.mid(w,a,b,14.2,14.55,'hull')
    for y in (7.95,8.3,8.65): g.mid(2.2,y,y+.12,14.55,14.58,'hull_dark')
    g.mid(.5,9.35,9.75,14.2,14.3,'hull_metal')         # штифт крепления
    g.box(6.2,9.1,13.2,6.6,9.45,14.3,'hull_metal')     # переводчик огня
    g.mid(.6,11.0,11.55,2,3,'main')
    g.disc(8,Y,.58,2.3,2.55,'sight',r=.44,n=40)
    g.mid(.2,11.5,Y,2.35,2.5,'sight')
    return g

for g in (glock(),aps(),mp5()):
    if g.name!='mp5':      # насечка на тыльной стороне рукояти, чтобы низ не был гладким столбом
        for i in range(9): g.mid(1.3,8.3-i*.55,8.42-i*.55,14.0,14.03,'hull_dark')
    for e in g.E:          # МП5: маленький прицел на широком корпусе; пистолеты без изменения размеров
        a,b=e['from'],e['to']
        hull=e['m'].startswith('hull'); sight=e.pop('m') in ('sight','dot') or b[1]>11.46 or a[2]<5 or (a[1]>=11.15 and a[2]>=13)
        if a[1] in (5,5.2):
            k=1.9 if g.name=='mp5' else 1.4
            for p in (a,b): p[0]=round(8+(p[0]-8)*k,3)
            a[1]=2       # рукоять уходит за край экрана
        if g.name!='mp5' or hull: continue
        for p in (a,b):
            if sight: p[0]=round(8+(p[0]-8)*.9,3); p[1]=round(Y+(p[1]-Y)*.9,3)
            else: p[0]=round(8+(p[0]-8)*1.2,3)
    z=1.0 if g.name=='mp5' else 1.1
    if True:               # увеличение вокруг точки прицеливания: линия прицеливания не меняется
        for e in g.E:
            for p in (e['from'],e['to']):
                p[0]=round(max(-16,min(32,8+(p[0]-8)*z)),3); p[1]=round(max(-16,min(32,Y+(p[1]-Y)*z)),3)
    n=g.name; g.tex.save(M+f'textures/item/{n}_aim.png')
    disp=json.load(open(M+f'models/item/{n}.json'))['display']
    disp['firstperson_righthand']={'rotation':[0,0,0],'translation':[-8.96,round(8.32-.75*(Y-8),3),0],'scale':[.75]*3}
    # forge:separate_transforms: в руке вид прицела, а в хотбаре, на земле и в рамке обычное оружие
    tex={'0':MOD+n+'_aim','particle':MOD+n+'_aim'}
    for suffix,src in (('_aim',n),('_silenced_aim',n+'_silenced')):
        json.dump({'loader':'forge:separate_transforms','gui_light':'side','textures':{'particle':tex['particle']},
                   'base':{'textures':tex,'elements':g.E,'display':disp},
                   'perspectives':{k:{'parent':MOD+src} for k in ('gui','ground','fixed')}},
                  open(M+f'models/item/{n}{suffix}.json','w'))
    path=M+f'models/item/{n}.json'; main=json.load(open(path))
    main['overrides']=[{'predicate':{'zombieapocalypsepm:silenced':1},'model':MOD+n+'_silenced'},
        {'predicate':{'zombieapocalypsepm:aiming':1},'model':MOD+n+'_aim'},
        {'predicate':{'zombieapocalypsepm:silenced':1,'zombieapocalypsepm:aiming':1},'model':MOD+n+'_silenced_aim'}]
    json.dump(main,open(path,'w'))
    print(n,len(g.E))
