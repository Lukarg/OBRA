"""Offline demo. All placements still go through Builder.finish and server review."""
import math
from arquitectura import Builder

def island(b,cx,y,cz,rx,rz,depth):
    if not (2<=rx<=32 and 2<=rz<=32 and 2<=depth<=32):raise ValueError('Radio o profundidad inválidos')
    for x in range(-rx,rx+1):
        for z in range(-rz,rz+1):
            a=math.atan2(z,x)
            r=math.hypot(x/rx,z/rz)
            edge=1+.055*math.sin(5*a)+.045*math.cos(9*a)
            if r>edge:continue
            n=((x*73856093)^(z*19349663))%17
            height=max(1,min(depth,round(depth*(1-r/edge)**.78+(n-8)*.15)))
            for j in range(height):
                v=('251:13','35:13','159:13','35:5')[n%4] if j==0 else '159:12' if j==1 else ('1:0','1:5','4:0','1:0','48:0','1:5')[(j+n)%6]
                b.put((cx+x,y-j,cz+z),v)

def demo(site,opt):
    if site['design']:raise ValueError('Destino ocupado')
    b=Builder(site,dict(opt,terrain='ignorar',theme='bosque',styled=False))
    def put(name,x,y,z,v):
        b.name=name;b.put((x,y,z),v)
    def build(text):
        for cmd in text.strip().splitlines():b.command(cmd.strip())
    b.name='isla'
    island(b,0,11,0,14,12,10)
    for x,y,z in [(-12,8,-12),(12,10,12)]:
        b.name='islote';island(b,x,y,z,3,3,5)
    build("""
    box piso -3 11 -6 8 11 2 5:1
    box piso 2 11 2 8 11 6 5:1
    fachada casa -3 12 -6 8 21 2
    fachada ala 2 12 2 8 17 6
    box planta -2 16 -5 7 16 1 5:1
    cut paso 4 12 2 5 14 2 -
    portico entrada -3 12 -2 o 7 3 5
    roof techo -4 22 -7 9 3 x escalera losa
    roof anexo 1 18 1 9 7 z escalera losa
    box chimenea 6 21 -4 7 28 -3 45:0
    box remate 6 29 -4 7 29 -3 44:5
    box balcon -5 16 -5 -4 16 1 5:5
    line baranda -5 17 -5 -5 17 1 188:0
    line baranda -4 17 -5 -4 17 -5 188:0
    line baranda -4 17 1 -4 17 1 188:0
    cut puerta -3 17 -3 -3 19 -2 -
    box senda -10 11 -3 -4 11 -1 5:0
    box senda -10 11 -7 -9 11 -3 5:0
    box mirador -12 11 -9 -7 11 -6 5:1
    line valla -12 12 -9 -7 12 -9 188:0
    line valla -12 12 -9 -12 12 -6 188:0
    pillars poste -12 10 -9 -7 10 -6 17:1
    """)
    for j in range(5):
        put('escalera',j,12+j,-5,'134:0')
        for y in range(13+j,17):put('escalera',j,y,-5,'cut')
    from paisaje import basin
    b.name='agua'
    cells={(x,11,z) for x in range(-14,-3) for z in range(2,7)
           if ((x+8)/3.4)**2+((z-4)/2.1)**2<=1 or (x<-7 and 3<=z<=5)}
    cells.update((-15,y,z) for y in range(-9,12) for z in range(3,6))
    basin(b,cells,'20:0','168:2')
    b.command('jardin flores 3 11 8 7 9')
    for x,y,z in [(0,11,8),(10,11,-2),(-5,11,-8),(-12,8,-12),(12,10,12)]:
        for j in range(1,7):put('pinos',x,y+j,z,'17:1')
        for j,r in [(3,2),(4,1),(5,2),(6,1),(7,0)]:
            for i in range(-r,r+1):
                for k in range(-r,r+1):
                    if abs(i)+abs(k)>r+1 or (i==k==0 and j<7):continue
                    put('copa',x+i,y+j,z+k,'18:5' if (i+j+k)%3 else '18:4')
    for x,z in [(-10,-1),(-7,-4),(-12,-9),(-7,-9)]:
        put('farol',x,12,z,'188:0');put('farol',x,13,z,'89:0');put('farol',x,14,z,'126:5')
    return b.finish()
