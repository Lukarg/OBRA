"""Original building studies. Local south-facing coordinates, y=0 is the finished floor."""
from arquitectura import Builder,transform,number,compile_plan
from materiales import perimeter
import math

TYPES=('molino','patio','observatorio')
# Only massing. Roof and materials come from the request, otherwise a temple and a barn end up alike.
BRIEFS=(
 'Cuerpo alto corrido del centro y un ala baja.',
 'Cuerpos en L o U alrededor de un patio, alturas escalonadas.',
 'Cuerpo principal en el eje y dos menores desiguales a los lados.')
# Whole palettes, so the second and third design of a style do not look like the first. Missing roles keep the style.
PALETTES={
 'bosque':(
  {},
  {'cimiento':'4:0 4:0 1:5','muro':'251:0 251:0 155:0','viga':'17:1','tabla':'5:1','borde':'5:1','losa':'126:1','vidrio':'160:0','acento':'35:14','escalera':'164'},
  {'cimiento':'98:0 1:5 98:0','muro':'5:2 5:2 24:2','viga':'162:1','borde':'5:5','losa':'44:4','vidrio':'160:3','acento':'35:13','escalera':'108'}),
 'gotico':(
  {},
  {'cimiento':'4:0 98:2 4:0','muro':'1:5 1:5 98:0 1:6','viga':'162:1','borde':'5:5','vidrio':'160:14','acento':'35:14'},
  {'cimiento':'1:5 98:2 98:0','muro':'24:2 24:2 24:0','viga':'98:0','tabla':'5:1','borde':'98:0','losa':'44:5','vidrio':'160:11','acento':'251:11','escalera':'109'}),
 'infernal':({},{'muro':'112:0 112:0 215:0','vidrio':'160:1'},{'muro':'215:0 215:0 112:0','viga':'155:0','vidrio':'160:14'}),
 'moderno':(
  {},
  {'cimiento':'1:6 1:4 1:6','muro':'251:8 251:0 251:8','viga':'5:1','borde':'155:0','tabla':'5:1','vidrio':'160:9'},
  {'muro':'155:0 251:0 155:0','viga':'5:5','borde':'251:7','tabla':'5:2','losa':'126:5','vidrio':'160:15','acento':'251:4','escalera':'164'}),
 'desierto':(
  {},
  {'cimiento':'24:2 24:0 24:2','muro':'251:0 155:0 24:2','viga':'179:2','borde':'251:11','losa':'44:1','vidrio':'160:11','acento':'251:3','escalera':'128'},
  {'cimiento':'179:2 179:0 179:2','muro':'159:1 159:1 172:0','viga':'24:2','borde':'24:2','losa':'44:1','vidrio':'160:4','acento':'159:4','escalera':'128'}),
 'marino':(
  {},
  {'muro':'168:2 168:1 168:1','viga':'155:2','borde':'155:0','losa':'44:7','escalera':'156'},
  {'muro':'155:0 168:0 155:0','viga':'168:2','borde':'168:2','vidrio':'160:9','acento':'169:0'}),
 'oriental':(
  {},
  {'muro':'251:0 155:0 251:0','viga':'251:14','borde':'5:5','vidrio':'160:0','acento':'41:0'},
  {'cimiento':'1:6 98:0 1:6','muro':'5:2 5:2 24:2','viga':'162:1','borde':'5:5','vidrio':'160:0','acento':'35:14','escalera':'109','losa':'44:5'}),
 'industrial':(
  {},
  {'cimiento':'98:0 1:5 98:0','muro':'45:0 45:0 1:1','viga':'155:0','borde':'155:0','vidrio':'160:7','acento':'251:1','escalera':'164'},
  {'cimiento':'1:5 1:5 98:0','muro':'251:8 1:5 251:8','viga':'251:15','borde':'251:15','vidrio':'160:3','acento':'251:4','escalera':'164'})}
def configure(b):
    if b.variant<0:return
    for name,states in PALETTES[b.style][b.variant%3].items():
        if name=='escalera':b.stair=int(states)
        else:b.pal[name]=states.split()

def hip(b,x,y,z,X,Z):
    from relieve import contrast,roofing
    trim=contrast(b,'borde');stair=roofing(b)
    for i in range(x,X+1):
        for k in range(z,Z+1):
            d=[i-x,X-i,k-z,Z-k];r=min(d)
            ridge=r==min(X-x,Z-z)//2
            v='losa' if ridge else trim if d.count(r)>1 else f'{stair}:{d.index(r)}'
            b.put((i,y+r,k),v)
            if r==0:b.put((i,y-1,k),'losa')
    if min(X-x,Z-z)>=4:
        for i,k in perimeter(x+1,z+1,X-1,Z-1):b.put((i,y,k),trim)

def study(b,args):
    sx,sy,sz,kind,angle=args
    sx,sy,sz=map(number,(sx,sy,sz))
    if angle not in ('0','90','180','270'):raise ValueError()
    if kind=='auto':kind=TYPES[max(0,b.variant)%3]
    index=TYPES.index(kind)
    m=Builder(b.s,dict(revision='completa',budget=b.max))
    m.pal=b.pal.copy();m.stair=b.stair;m.variant=index;m.style=b.style;m.work=b.work
    if b.variant<0:configure(m)
    m.name='obra'
    def put(x,y,z,v):m.put((x,y,z),v)
    def cmd(lines):
        for line in lines.strip().splitlines():m.command(line.strip())
    def room(x,y,z,X,Y,Z):
        cmd(f'box piso {x} {y} {z} {X} {y} {Z} tabla\nfachada sala {x} {y+1} {z} {X} {Y} {Z}')
    if kind=='molino':
        room(-6,0,-5,2,6,3)
        room(-7,6,-6,3,11,4)
        hip(m,-8,12,-7,4,5)
        room(2,0,-4,8,5,1)
        cmd("""
        roof ala 1 6 -5 9 2 x escalera losa
        cut paso 2 1 -2 2 3 -1 -
        portico puerta -2 1 3 s 7 3 5
        box hogar -5 10 -4 -4 18 -3 45:0
        box tapa -5 19 -4 -4 19 -3 44:5
        box balcon -5 6 5 1 6 6 tabla
        line baranda -5 7 6 1 7 6 baranda
        cut salida -3 7 4 -2 9 4 -
        """)
        for x in (-6,2):
            put(x,5,4,f'{m.stair}:7')
            for j in range(7,12):put(x,j,5,'viga')
        for i in range(6):
            put(i-5,i+1,-4,'134:0')
            for h in range(i+2,7):put(i-5,h,-4,'cut')
        # Side waterwheel, with a wooden axle and alternating paddles.
        for t in range(48):
            a=math.pi*t/24
            for x in (9,10):put(x,4+round(4*math.sin(a)),-1+round(4*math.cos(a)),'5:5' if t%4 else '5:1')
        for i in range(-4,5):
            put(9,4+i,-1,'17:1');put(9,4,-1+i,'17:9')
        put(10,4,-1,'17:5')
    elif kind=='patio':
        room(-8,0,-7,8,5,-1)
        room(-8,0,-1,-4,5,6)
        room(4,0,-1,8,4,3)
        for x,z,X,Z,y in [(-8,-7,8,-1,6),(-8,-1,-4,6,6),(4,-1,8,3,5)]:
            cmd(f'box azotea {x-1} {y} {z-1} {X+1} {y} {Z+1} borde')
            for i,k in perimeter(x,z,X,Z):put(i,y+1,k,'losa')
        room(1,6,-7,7,10,-2)
        hip(m,0,11,-8,8,-1)
        cmd("""
        cut entrada -1 1 -1 1 4 -1 -
        cut puerta -7 1 -1 -6 3 -1 -
        cut puerta 5 1 -1 6 3 -1 -
        cut lateral -4 1 1 -4 3 2 -
        cut lateral 4 1 1 4 3 2 -
        box galeria -3 5 0 3 5 1 tabla
        pillars arco -3 1 1 3 4 1 viga
        arch arco -3 3 1 3 5 1 acento
        box senda -1 0 0 1 0 7 24:2
        box marco -2 0 5 2 0 5 acento
        """)
        for j in range(6):
            put(j,j+1,-5,'156:0')
            for y in range(j+2,7):put(j,y,-5,'cut')
        for x in (-3,3):put(x,4,2,'luz')
    else:
        room(-9,0,-4,-2,5,2)
        hip(m,-10,6,-5,-1,3)
        for x in range(-6,7):
            for z in range(-6,7):
                r=math.hypot(x,z)
                if r>6.45:continue
                X=x+2
                put(X,0,z,'tabla')
                if r>=5.28:
                    for y in range(1,10):
                        v='cimiento' if y<=2 else 'borde' if y in (6,9) else 'viga' if x*z==0 or abs(x)==abs(z) else 'vidrio' if y in (4,5,7,8) else 'muro'
                        put(X,y,z,v)
                top=10+round(math.sqrt(max(0,36-r*r))*.83)
                low=10+round(math.sqrt(max(0,36-(r+1)**2))*.83)
                for y in range(low,top+1):
                    put(X,y,z,'168:2' if x*z==0 or abs(x)==abs(z) else ('168:1' if y<13 else '168:0'))
        cmd("""
        cut paso -5 1 -2 -1 4 -1 -
        cut entrada 1 1 4 3 4 6 -
        arch arco -1 3 7 5 6 7 155:0
        pillars pilar -1 1 7 5 3 7 155:2
        box linterna 1 16 -1 3 17 1 95:4
        box luz 2 16 0 2 17 0 169:0
        box remate 1 18 -1 3 18 1 44:7
        line remate 2 19 0 2 20 0 101:0
        """)
    b.work=m.work
    for (x,y,z),(v,_) in m.data.items():
        for _ in range(int(angle)//90):x,z=-z,x;v=transform(v,'r')
        b.put((sx+x,sy+y,sz+z),v)

def demo(site,opt,n):
    if site['design']:raise ValueError('Destino ocupado')
    ops=[f'vivienda casa 0 1 0 {TYPES[n]} 0','palette piedra 1:5 98:0 4:0 98:2']
    ops+=[
        ['estanque poza 10 2 6 3 2','arbol arce -11 1 -4 9 roble','arbol pino -10 1 6 7 pino',
         'jardin jardin -8 1 7 -5 10','jardin orilla 3 1 5 5 8','box senda -3 1 4 -1 1 10 piedra',
         'box senda -2 1 9 5 1 11 piedra','box senda 4 1 10 6 1 14 piedra'],
        ['estanque patio 0 2 4 1 1','arbol acacia 11 1 6 6 acacia','arbol abedul -11 1 10 8 abedul',
         'jardin flores 4 1 4 7 5','jardin jardin -8 1 7 -4 8','box calle -3 1 7 3 1 10 24:2',
         'box calle 2 1 8 10 1 10 24:0','line borde -3 1 11 10 1 11 179:2'],
        ['estanque reflejo -6 2 6 3 2','arbol pino 11 1 3 12 pino','arbol abedul -11 1 -8 8 abedul',
         'jardin flores 6 1 6 9 10','box puente 0 1 7 4 1 14 155:0','line luz 0 1 7 0 1 14 168:2',
         'line luz 4 1 7 4 1 14 168:2','box patio -8 1 10 0 1 12 piedra']][n]
    return compile_plan(site,ops,dict(opt,variant=n,theme='bosque',terrain='ignorar'))
