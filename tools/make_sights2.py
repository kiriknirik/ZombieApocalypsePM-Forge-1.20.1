# Прицеливание: P90, СКС, Винторез, АКС-74У, карабин М1, Mosberg 500.
# Запуск из корня проекта: python tools/make_sights2.py  (нужен Pillow)
import json, math, random, colorsys
from PIL import Image, ImageDraw
A='src/main/resources/assets/zombieapocalypsepm/'
J='src/main/java/com/kiriknirik/zombieapocalypsepm/client/'
MOD='zombieapocalypsepm:item/'
Y=12.2   # линия прицеливания: x=8, y=12.2

def colors(n):
    """Цвета берутся из нынешней текстуры оружия, чтобы прицел с ней совпадал."""
    im=Image.open(A+f'textures/item/{n}.png').convert('RGBA'); metal=[]; wood=[]
    for r,g,b,a in (im.getpixel((x,y)) for y in range(im.height) for x in range(im.width)):
        if a<200 or r+g+b<45: continue
        h,s,v=colorsys.rgb_to_hsv(r/255,g/255,b/255)
        if s>.45 and h<.12 and v>.2: wood.append((r,g,b))
        elif s<.35 and v<.6: metal.append((r,g,b))
    mid=lambda p,d: sorted(p,key=sum)[len(p)//2] if p else d
    return mid(metal,(58,60,64)), mid(wood,(112,60,30))

def tile(kind,c,seed):
    r=random.Random(seed); im=Image.new('RGBA',(128,128)); d=ImageDraw.Draw(im)
    cl=lambda k: tuple(max(0,min(255,int(v*k))) for v in c)+(255,)
    if kind=='flat': d.rectangle([0,0,127,127],fill=cl(1)); return im
    for y in range(128): d.line([0,y,127,y],fill=cl(1.16-.32*y/127))
    if kind=='metal':
        for _ in range(500):
            x,y=r.randrange(128),r.randrange(128); d.line([x,y,x+r.randint(1,7),y],fill=cl((1.16-.32*y/127)*r.uniform(.92,1.1)))
    if kind=='wood':
        for y in range(3,128,6):
            p=[(x,y+2.5*math.sin(x/21+y)) for x in range(0,132,6)]
            d.line(p,fill=cl(r.uniform(.72,.9)),width=r.randint(1,3))
    d.line([0,1,127,1],fill=cl(1.5),width=3); d.line([0,126,127,126],fill=cl(.6),width=3)
    return im

class Gun:
    def __init__(s,n):
        metal,wood=colors(n); k=lambda c,f: tuple(min(255,int(v*f)) for v in c)
        mats=[('metal','metal',metal),('light','metal',k(metal,1.45)),('dark','metal',k(metal,.65)),
              ('black','flat',(16,17,20)),('wood','wood',wood),('wood2','wood',k(wood,.72)),
              ('brass','metal',(196,156,78)),('red','flat',(255,62,40)),('white','flat',(232,236,226))]
        s.name=n; s.E=[]; s.ix={}; s.tex=Image.new('RGBA',(512,512),(0,0,0,0))
        for i,(m,kind,c) in enumerate(mats):
            s.ix[m]=i; s.tex.paste(tile(kind,c,i+len(n)),((i%4)*128,(i//4)*128))
    def box(s,x1,y1,z1,x2,y2,z2,m):
        i=s.ix[m]; u,v=(i%4)*4,(i//4)*4
        F={k:{'uv':[u+.05,v+.05,u+3.95,v+3.95],'texture':'#0'} for k in ('north','south','east','west','up','down')}
        s.E.append({'from':[round(a,3) for a in (x1,y1,z1)],'to':[round(a,3) for a in (x2,y2,z2)],'faces':F})
    def mid(s,w,y1,y2,z1,z2,m): s.box(8-w/2,y1,z1,8+w/2,y2,z2,m)
    def pair(s,a,b,y1,y2,z1,z2,m):   # симметричная пара на расстоянии a..b от центра
        s.box(8-b,y1,z1,8-a,y2,z2,m); s.box(8+a,y1,z1,8+b,y2,z2,m)
    def ring(s,R,r,z1,z2,m,n=36):
        h=2*R/n
        for i in range(n):
            a=Y-R+i*h; t=a+h/2-Y; o=math.sqrt(R*R-t*t)
            if abs(t)<r: s.pair(math.sqrt(r*r-t*t),o,a,a+h,z1,z2,m)
            else: s.mid(2*o,a,a+h,z1,z2,m)
    def arch(s,w,top,y0,m,z1=13.4,z2=13.8,steps=5):  # скруглённый верх корпуса
        for i in range(steps):
            a=y0+(top-y0)*i/steps; b=y0+(top-y0)*(i+1)/steps
            s.mid(w*math.sqrt(1-(i/steps)**2*.75),a,b,z1-7,z2,m)
    def bottom(s,w,top,m,groove=True):   # приклад, расширяющийся книзу: без тонкой "палки"
        y=top; i=0
        while y>1.5:
            k=min(1.75,1+i*.17)
            s.mid(w*k,y-.45,y,11.6,13.9,m)
            if groove and i>1: s.mid(w*k*.7,y-.3,y-.2,13.9,13.93,'black')
            y-=.45; i+=1
        s.mid(w+.25,top-.2,top+.05,11.5,14.1,'dark')
        s.mid(.5,top-.75,top-.4,13.9,14.0,'light')
    def front(s,z=0,ears=True,y0=10.9,dot='white'):   # мушка
        s.mid(.24,y0,Y,z,z+.4,'black'); s.mid(.12,Y-.14,Y-.02,z+.4,z+.43,dot)
        s.mid(1.3,y0-.3,y0,z-.3,z+.6,'metal')
        if ears: s.pair(.52,.68,y0,Y+.15,z,z+.4,'metal')

def p90(g):       # кольцевой коллиматор, золотистый магазин сверху, широкий корпус
    g.bottom(3.4,9.0,'black')
    g.mid(3.0,9.0,10.0,6,14,'metal'); g.mid(2.5,10.0,10.45,6,14,'light')
    g.mid(1.5,10.45,10.6,2,13,'brass')
    g.mid(1.7,10.6,11.15,12.9,13.8,'metal')
    w,r=1.0,.72
    y=11.15
    while y<Y+.95:
        t=y+.03-Y; q=math.sqrt(r*r-t*t) if abs(t)<r else 0
        half=w if t<.45 else w*math.sqrt(max(.05,1-((t-.45)/.52)**2))
        g.pair(q,half,y,y+.06,13.2,13.8,'metal'); y+=.06
    g.ring(.32,.26,13.45,13.47,'red',n=24); g.mid(.09,Y-.045,Y+.045,13.45,13.47,'red')
    g.pair(1.0,1.25,10.6,11.4,12.9,13.8,'dark')

def sks(g):       # прорезь на деревянной накладке, мушка в кольце, крышка коробки
    g.bottom(2.3,9.2,'wood')
    g.mid(2.4,9.2,10.2,7,14,'metal'); g.arch(2.2,11.05,10.2,'metal')
    g.mid(.5,11.05,11.12,8,13.85,'light')
    g.mid(1.9,10.4,11.0,3,7,'wood2')
    g.mid(1.2,11.0,11.55,13.2,13.75,'dark')
    g.pair(.22,.62,11.55,Y,13.35,13.75,'black'); g.pair(.62,.8,11.55,Y-.18,13.35,13.75,'black')
    g.front(0,ears=False); g.ring(.72,.6,0,.35,'black')
    g.box(9.2,10.2,11,9.7,10.55,12.2,'light')

def vss(g):       # оптика ПСО: труба с кольцом и галочкой
    g.bottom(2.4,8.9,'wood')
    g.mid(2.5,8.9,9.9,7,14,'metal'); g.arch(2.3,10.6,9.9,'metal')
    g.pair(1.2,1.4,9.0,9.9,10,13.9,'wood2')
    g.mid(.9,10.6,10.95,9,13.6,'dark')
    g.ring(1.38,1.08,13.0,13.8,'black',n=44); g.ring(1.5,1.38,13.0,13.4,'metal',n=44)
    z=(13.1,13.12)
    for i in range(6):                      # прицельная галочка, вершина на линии прицеливания
        g.pair(i*.04,i*.04+.05,Y-(i+1)*.05,Y-i*.05,*z,'red')
    g.mid(.05,Y-1.08,Y-.42,*z,'black'); g.pair(.45,1.08,Y-.025,Y+.025,*z,'black')
    g.box(9.35,11.9,13.0,9.9,12.5,13.6,'dark'); g.mid(.6,13.6,14.0,13.0,13.6,'dark')

def aks_74u(g):   # открытая прорезь, мушка с боковыми ушками, оранжевое цевьё
    g.bottom(2.2,9.1,'wood')
    g.mid(2.4,9.1,10.1,7,14,'metal'); g.arch(2.25,11.0,10.1,'metal')
    for i in range(4): g.mid(.9,11.0,11.04,8+i*1.3,8.6+i*1.3,'light')
    g.pair(.9,1.35,9.6,10.5,2,7,'wood')
    g.mid(1.3,11.0,11.5,13.2,13.8,'dark')
    g.pair(.24,.66,11.5,Y,13.4,13.8,'black'); g.mid(1.32,11.5,11.62,13.8,13.82,'light')
    g.front(-.5)
    g.box(9.15,9.7,11.5,9.4,10.0,14.2,'light')

def m1_carbine(g):  # диоптр между защитными ушками, деревянное ложе
    g.bottom(2.3,9.0,'wood')
    g.mid(2.7,9.0,9.8,7,14,'wood'); g.mid(2.0,9.8,10.6,7,14,'metal'); g.arch(1.8,11.0,10.6,'metal')
    g.mid(1.5,11.0,11.4,13.0,13.8,'dark')
    g.ring(.62,.4,13.45,13.75,'black')
    for sg in (1,-1):
        for i,(o,h) in enumerate(((.66,12.55),(.74,12.9),(.86,13.05))):
            a,b=sorted((8+sg*o,8+sg*(o+.2))); g.box(a,11.2,13.3,b,h-i*.1,13.8,'metal')
    g.front(0)

def mosberg_500(g):  # целика нет: ровная коробка с канавкой и латунная мушка-шарик
    g.bottom(2.5,9.0,'black')
    g.mid(2.9,9.0,10.5,7,14,'metal'); g.arch(2.7,11.35,10.5,'metal')
    g.pair(.22,.36,11.35,11.5,9,13.8,'light'); g.mid(.44,11.35,11.37,9,13.82,'black')
    g.mid(.85,10.8,11.55,-6,7,'dark'); g.mid(.3,11.55,11.9,-6,-5.4,'metal')
    g.ring(.3,0,-5.4,-5.1,'brass',n=12)
    g.box(9.4,9.9,11,9.55,10.6,13,'black')

GUNS={'p90':(p90,'P90'),'sks':(sks,'SKS'),'vss':(vss,'VSS'),'aks_74u':(aks_74u,'AKSU_74U'),
      'm1_carbine':(m1_carbine,'M1_CARBINE'),'mosberg_500':(mosberg_500,'MOSBERG_500')}

for n,(build,_) in GUNS.items():
    g=Gun(n); build(g); g.tex.save(A+f'textures/item/{n}_aim.png')
    path=A+f'models/item/{n}.json'; main=json.load(open(path))
    disp=dict(main.get('display',{}))
    disp['firstperson_righthand']={'rotation':[0,0,0],'translation':[-8.96,5.17,0],'scale':[.75]*3}
    ov=[o for o in main.get('overrides',[]) if 'zombieapocalypsepm:aiming' not in o['predicate']]
    sil=any('zombieapocalypsepm:silenced' in o['predicate'] for o in ov)
    tex={'0':MOD+n+'_aim','particle':MOD+n+'_aim'}
    for suffix,src in [('_aim',n)]+([('_silenced_aim',n+'_silenced')] if sil else []):
        json.dump({'loader':'forge:separate_transforms','gui_light':main.get('gui_light','side'),
                   'textures':{'particle':tex['particle']},
                   'base':{'textures':tex,'elements':g.E,'display':disp},
                   # в хотбаре, на земле, в рамке и от третьего лица остаётся обычное оружие
                   'perspectives':{k:{'parent':MOD+src} for k in ('gui','ground','fixed')}},
                  open(A+f'models/item/{n}{suffix}.json','w'))
    ov.append({'predicate':{'zombieapocalypsepm:aiming':1},'model':MOD+n+'_aim'})
    if sil: ov.append({'predicate':{'zombieapocalypsepm:silenced':1,'zombieapocalypsepm:aiming':1},'model':MOD+n+'_silenced_aim'})
    main['overrides']=ov; json.dump(main,open(path,'w'))
    print(n,'готово')

# Включаем прицельные модели в коде (повторный запуск ничего не дублирует)
p=J+'PMClientEvents.java'; s=open(p,encoding='utf-8').read()
if 'item == ModItems.M1_CARBINE.get()' not in s:
    old='return item == ModItems.GLOCK_17.get()'
    assert s.count(old)==1, 'не найден isNewWeaponAimItem'
    new='return '+'\n                || '.join(f'item == ModItems.{c}.get()' for c in ('P90','SKS','VSS','AKSU_74U','MOSBERG_500','M1_CARBINE'))
    s=s.replace(old,new+'\n                || item == ModItems.GLOCK_17.get()')
    open(p,'w',encoding='utf-8').write(s)
p=J+'PMClientModEvents.java'; s=open(p,encoding='utf-8').read()
old='''            ItemProperties.register(
                    ModItems.PP19_BIZON.get(),'''
assert s.count(old)==1, 'не найдена регистрация PP19_BIZON'
add=''
for _,(_,c) in GUNS.items():
    if f'getNewWeaponAimModelProperty(entity, ModItems.{c}.get())' in s: continue
    add+=f'''            ItemProperties.register(
                    ModItems.{c}.get(),
                    new ResourceLocation(ZombieApocalypsePM.MOD_ID, "aiming"),
                    (stack, level, entity, seed) ->
                            PMClientEvents.getNewWeaponAimModelProperty(entity, ModItems.{c}.get()));

'''
open(p,'w',encoding='utf-8').write(s.replace(old,add+old))
print('Java обновлён')
