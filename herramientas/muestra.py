"""Ocho croquis fijos compilados y juntos en un .schematic, para mirarlos en el juego. No consulta a ninguna IA.
muestra.py SALIDA.schematic [variante 0..2]"""
import sys,gzip,struct,time
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'puente'))
import croquis
R=30
CASOS=[
 ['style bosque','cuerpo casa 13 11 2 dosaguas','cuerpo ala 9 9 1 dosaguas e casa','chimenea hogar casa','balcon frente casa s','camino senda','faroles luces','jardin flores o','arbol roble e 8 roble'],
 ['style bosque','cuerpo posada 17 11 3 dosaguas','cuerpo establo 9 11 1 dosaguas o posada','cuerpo cocina 7 9 1 cuatroaguas e posada','chimenea humo cocina','balcon mirador posada s','camino senda','faroles luces','estanque agua se'],
 ['style gotico','cuerpo nave 11 25 2 dosaguas','cuerpo crucero 23 9 2 dosaguas n nave','torre a 7 4 aguja so nave','torre b 7 4 aguja se nave','contrafuertes c nave','camino senda','faroles luces'],
 ['style gotico','cuerpo torreon 15 15 3 almenas','cuerpo salon 11 13 2 dosaguas e torreon','torre a 7 4 aguja no torreon','torre b 7 4 almenas ne torreon','torre c 7 4 aguja so torreon','estandartes e torreon','muralla m','camino senda'],
 ['style moderno','cuerpo casa 19 11 2 plano','cuerpo estudio 11 9 1 plano e casa','cuerpo alto 9 7 3 plano no casa','balcon b casa s','camino senda','estanque pileta se','jardin verde o','faroles l'],
 ['style oriental','cuerpo templo 17 13 2 cuatroaguas','cuerpo anexo 9 9 1 cuatroaguas e templo','portal torii','camino senda','faroles luces','estanque koi so','jardin zen e','arbol sakura o 9 abedul'],
 ['style desierto','cuerpo palacio 17 15 2 plano','torre minarete 7 4 aguja no palacio','torre m2 7 4 aguja ne palacio','cuerpo patio 11 9 1 almenas s palacio','camino senda','faroles l','estanque oasis se'],
 ['style industrial','cuerpo fabrica 21 13 2 dosaguas','cuerpo oficina 9 9 3 plano e fabrica','torre silo 9 3 aguja o fabrica','chimenea c1 fabrica','camino senda','faroles l'],
]
scan={f'{x},{y},{z}':'2:0' if y==60 else '0:0' for x in range(-R,R+1) for z in range(-R,R+1) for y in range(60,110)}
todo={}
for i,ops in enumerate(CASOS):
    s=dict(a=[0,60,0],world='t',dim=0,mode='todo',token='T',design={},parts={},scan=scan,yaw=0)
    t=time.time();o,p=croquis.build(s,ops,dict(styled=True,budget=131072,variant=(i+int(sys.argv[2] if len(sys.argv)>2 else 0))%3,style='auto',detail='detallado'))
    n=len(p['blocks']);print(i,ops[0],n,'bloques',round(time.time()-t,1),'s',file=sys.stderr)
    dx,dz=(i%4)*62,(i//4)*62
    for k,v in p['blocks'].items():
        x,y,z=map(int,k.split(','));todo[x+dx+R,y-60,z+dz+R]=v
W,H,L=62*4,max(k[1] for k in todo)+1,62*2
# Un marco fijo, así cada edificio cae siempre en el mismo lugar.
for x,z in ((0,0),(W-1,0),(0,L-1),(W-1,L-1)):todo.setdefault((x,0,z),'1:0')
ids=bytearray(W*H*L);data=bytearray(W*H*L)
for (x,y,z),v in todo.items():
    a,b=map(int,v.split(':'));j=(y*L+z)*W+x;ids[j]=a;data[j]=b
def tag(t,n,b):return bytes([t])+struct.pack('>H',len(n))+n.encode()+b
out=b'\x0a'+struct.pack('>H',9)+b'Schematic'+b''.join(tag(2,n,struct.pack('>h',v)) for n,v in (('Width',W),('Height',H),('Length',L)))
out+=b''.join(tag(7,n,struct.pack('>i',len(v))+bytes(v)) for n,v in (('Blocks',ids),('Data',data)))+b'\x00'
gzip.open(sys.argv[1],'wb').write(out);print(len(todo),'bloques en total',W,H,L,file=sys.stderr)
