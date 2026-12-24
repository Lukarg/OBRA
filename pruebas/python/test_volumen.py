"""Coherent masses: shared levels, clear windows, one connected body and every floor reachable on foot."""
import random
from collections import Counter
from multiprocessing import get_context
from arquitectura import compile_plan,STAIRS,Builder
from materiales import options,STYLES
from relieve import contrast,light,roofing
from proyecto import execute

N=30
scan={f'{x},{y},{z}':'2:0' if y==0 else '0:0' for x in range(-N,N+1) for z in range(-N,N+1) for y in range(0,71)}
SITE=dict(a=[0,0,0],yaw=0,mode='aire',scan=scan,design={},parts={},base={},token='t',world='w',dim=0)
def opts(prompt='casa',style='auto',variant=0):
    return options(dict(budget=65536,style=style,detail='detallado',revision='completa',variant=variant,scale=1),prompt)
def build(ops,**k):
    r=compile_plan(SITE,ops,opts(**k))
    return {tuple(map(int,p.split(','))):v for p,v in r['blocks'].items() if v!='0:0'},r['parts']
def ident(v):return int(v.split(':')[0])

def walk(blocks,start):
    """Cells where a player can stand, climbing one block at a time."""
    def solid(p):return p[1]<=0 or p in blocks
    def stand(p):return max(map(abs,(p[0],p[2])))<=N and not solid(p) and not solid((p[0],p[1]+1,p[2])) and solid((p[0],p[1]-1,p[2]))
    seen={start};todo=[start]
    while todo:
        x,y,z=todo.pop()
        for i,k in ((1,0),(-1,0),(0,1),(0,-1)):
            for j in (0,1,-1,-2,-3):
                q=(x+i,y+j,z+k)
                if q in seen or not stand(q):continue
                if j==1 and solid((x,y+2,z)) or j<0 and any(solid((x+i,y+t,z+k)) for t in range(j,2)):continue
                seen.add(q);todo.append(q)
    return seen

open_terrace=[]
def check(ops,masses,height,label,terraces=(),**k):
    blocks,parts=build(ops,**k)
    # One body, nothing floating. Corners count, a spire tip may only touch diagonally.
    left=set(blocks);todo=[p for p in left if p[1]==1];left-=set(todo)
    while todo:
        x,y,z=todo.pop()
        for i in (-1,0,1):
            for j in (-1,0,1):
                for q in ((x+i,y+j,z+k) for k in (-1,0,1)):
                    if q in left:left.remove(q);todo.append(q)
    assert not left,(label,'flota',len(left),sorted(left)[:4])
    seen=walk(blocks,(N,1,-N))
    for x,z,X,Z,base,floors in masses:
        for f in range(base,base+floors):
            ok=any((i,1+f*height+1,j) in seen for i in range(x+1,X) for j in range(z+1,Z))
            if (x,z,f) in terraces:open_terrace.append(ok)
            else:assert ok,(label,'piso inaccesible',(x,z,X,Z),f,ops)
    return blocks

# A base two blocks off snaps to the shared level, so floors line up.
a,_=build(['volumen uno -8 1 0 0 8 2 plano','volumen dos 0 1 0 8 8 1 plano'])
b,_=build(['volumen uno -8 1 0 0 8 2 plano','volumen dos 0 3 0 8 8 1 plano'])
assert a==b
c,_=build(['volumen uno -8 0 0 8 2 plano','volumen dos 0 0 8 8 1 plano'])
assert a==c
c,_=build(['ritmo 5 6','volumen uno -8 0 0 8 2 plano','volumen dos 0 0 8 8 1 plano'])
assert a==c

# Mixed heights, roofs, round towers and all styles.
def sample(n):
    random.seed(n);open_terrace.clear()
    style=list(STYLES)[n%7];r=random.choice
    w,d,f=r((8,10,12,14)),r((8,10,12)),r((1,2,3))
    top=r(('dosaguasx','dosaguasz','cuatroaguas','plano','almenas'))
    ops=[f'volumen principal {-w//2} 1 0 {w-w//2} {d} {f} {top}']
    masses=[(-w//2,0,w-w//2,d,0,f+(top=='almenas'))]
    x=w-w//2-r((0,1,2));z=r((2,3,4));e=r((6,7,8));g=r((1,2,3))
    ops.append(f'volumen ala {x} 1 {z} {x+e} {z+7} {g} '+r(('dosaguasx','cuatroaguas','plano')));masses.append((x,z,x+e,z+7,0,g))
    if n%2:
        q=r((3,4));t=r((2,3,4));cx=-w//2
        ops.append(f'torreon torre {cx} 1 {d} {q} {t} '+r(('aguja','almenas')));masses.append((cx-q+1,d-q+1,cx+q-1,d+q-1,0,t))
    ops.append('entrada puerta principal n')
    blocks=check(ops,masses,6 if style in ('gotico','infernal') else 5,(n,style),{(-w//2,0,f)} if top=='almenas' else (),style=style,variant=n%3)
    return list(open_terrace)
with get_context('fork').Pool(4) as pool:terraces=sum(pool.map(sample,range(400),20),[])
assert len(terraces)>50 and sum(terraces)>=.9*len(terraces)

# Windows are never blocked from outside.
blocks,_=build(['volumen casa -7 1 0 7 10 2 dosaguasx','volumen anexo 5 1 5 13 16 1 dosaguasz'])
glass=[p for p,v in blocks.items() if ident(v)==160 and p[1]<11]
assert len(glass)>30
for x,y,z in glass:
    assert any(all((x+i*s,y,z+k*s) not in blocks for s in range(1,4)) for i,k in ((1,0),(-1,0),(0,1),(0,-1))),(x,y,z)

# Nether brick is for hell. It used to be the default roof of every gothic and oriental building.
for prompt in ('una catedral gótica','castillo medieval','templo japonés','casa'):
    r=compile_plan(SITE,['volumen a -5 1 0 5 9 2 cuatroaguas','torreon b 6 1 9 3 3 aguja'],opts(prompt))
    assert not {ident(v) for v in r['blocks'].values()}&{112,113,114,215},prompt
assert opts('castillo del infierno')['theme']=='infernal'

# Trim and roof always read against the wall, unless the player fixed the material.
for style in STYLES:
    for variant in range(3):
        b=Builder(SITE,opts(style=style,variant=variant));wall=light(b.pal['muro'])
        assert abs(light([f'{roofing(b)}:0'])-wall)>=20,(style,variant)
        assert abs(light(b.pal.get(contrast(b,'viga'),[contrast(b,'viga')]))-wall)>=20,(style,variant)
b.command('palette techo 53:0');assert roofing(b)==53

# Old trees: tapered, irregular, inside the capture and never cutting a building.
for h,kind in ((19,'roble'),(40,'roble'),(50,'pino'),(26,'oscuro'),(30,'acacia'),(24,'abedul')):
    t,_=build([f'arbol viejo 0 1 0 {h} {kind}']);wood=[p for p,v in t.items() if ident(v) in (17,162)]
    level=Counter(p[1] for p in wood)
    assert h*.8<=max(p[1] for p in t)<=h+3 and level[1]>level[h//2] and len(wood)<len(t)
house=['volumen casa -7 1 0 7 10 2 dosaguasx'];alone,_=build(house)
both,_=build(house+['arbol viejo 14 1 5 36 roble'])
assert all(both.get(p)==v for p,v in alone.items())
for bad in ('volumen a 0 1 0 2 9 1 plano','volumen a 0 1 0 9 9 1 cupula','entrada p nada n','arbol a 0 1 0 90 roble'):
    try:build([bad])
    except ValueError:pass
    else:raise AssertionError(bad)
# Leaving the capture names the order, so the bridge repairs one line and not the whole plan.
from arquitectura import BadOperation
try:build(['volumen casa 0 1 0 8 8 1 plano','volumen lejos 25 1 0 40 8 1 plano'])
except BadOperation as err:assert str(err)=='Fuera de la captura' and err.label=='2 volumen' and 'X 31..' in str(err.__cause__),(err.label,str(err.__cause__))
else:raise AssertionError('captura')
build([f'volumen borde {N-8} 1 0 {N} 8 1 dosaguasz'])
print('PASS volumen')
