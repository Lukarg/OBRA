"""Coherent masses: shared levels, clear windows, one connected body and every floor reachable on foot."""
import random
from collections import Counter
from multiprocessing import get_context
from arquitectura import compile_plan,STAIRS,Builder
from materiales import options,STYLES
from relieve import contrast,light,roofing
from texturas import DOORS
from proyecto import execute
import caminar

N=30
scan={f'{x},{y},{z}':'2:0' if y==0 else '0:0' for x in range(-N,N+1) for z in range(-N,N+1) for y in range(0,71)}
SITE=dict(a=[0,0,0],yaw=0,mode='aire',scan=scan,design={},parts={},base={},token='t',world='w',dim=0)
def opts(prompt='casa',style='auto',variant=0,look=None):
    return options(dict(budget=65536,style=style,detail='detallado',revision='completa',variant=variant,scale=1,look=look),prompt)
def build(ops,**k):
    r=compile_plan(SITE,ops,opts(**k))
    return {tuple(map(int,p.split(','))):v for p,v in r['blocks'].items() if v!='0:0'},r['parts']
def ident(v):return int(v.split(':')[0])

def walk(blocks):
    """Cells a player reaches from the ground without a single jump."""
    X=[p[0] for p in blocks];Z=[p[2] for p in blocks];a,c,A,C=2*min(X)-4,2*min(Z)-4,2*max(X)+5,2*max(Z)+5
    cells=caminar.halves(blocks)
    seen=caminar.reach(lambda u,h,w:h<2 or (u,h,w) in cells,[(a,2,c)],lambda u,w:a<=u<=A and c<=w<=C)
    return {(u>>1,h>>1,w>>1) for u,h,w in seen}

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
    seen=walk(blocks)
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
    blocks=check(ops,masses,6 if style in ('gotico','infernal') else 5,(n,style),{(-w//2,0,f)} if top=='almenas' else (),style=style,variant=n%3,look=n*37)
    return list(open_terrace)
with get_context('fork').Pool(4) as pool:terraces=sum(pool.map(sample,range(400),20),[])
assert len(terraces)>50 and sum(terraces)>=.9*len(terraces)

# The same house in 24 looks. Same rooms and roof shape, clearly different fronts, and nothing in front of the glass.
faces=set()
for look in range(24):
    t,_=build(['volumen casa -9 1 0 9 12 2 dosaguasx'],style='bosque',look=random.Random(look).randrange(1<<16))
    front=tuple(t.get((x,y,z)) for x in range(-9,10) for y in range(1,15) for z in (-1,0));faces.add(front)
    for (x,y,z),v in t.items():
        if ident(v)==160 and z==0 and y<11:assert (x,y,-1) not in t and (x,y,-2) not in t,(look,x,y)
assert len(faces)>=16,len(faces)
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

# Long gable roofs get dormers, light walls get shutters that lie flat against them.
for axis in 'xz':
    b=(-9,0,9,12) if axis=='x' else (-6,0,6,18)
    r=compile_plan(SITE,[f'volumen casa {b[0]} 1 {b[1]} {b[2]} {b[3]} 2 dosaguas{axis}'],opts(variant=1,style='bosque'))['blocks']
    t={tuple(map(int,k.split(','))):v for k,v in r.items()}
    assert sum(ident(v)==160 and p[1]>13 and b[0]<p[0]<b[2] and b[1]<p[2]<b[3] for p,v in t.items())>=4,axis
    shut=[(p,int(v.split(':')[1])) for p,v in t.items() if ident(v)==96 and not (b[0]<=p[0]<=b[2] and b[1]<=p[2]<=b[3])]
    assert len(shut)>8
    for (x,y,z),m in shut:
        i,k=((0,1),(0,-1),(1,0),(-1,0))[m-4];assert ident(t[x+i,y,z+k]) in (251,155),(x,y,z,m)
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

# Climbs drawn with full blocks become stairs. A lone step, a wide slope and a wall stay as they were.
def ground(ops):return build(ops,style='bosque')[0]
up=['palette p 5:1']+[f'box subida 0 {1+i} {i} 2 {1+i} {i} p' for i in range(5)]+['box piso -3 5 5 5 5 10 p']
t=ground(up);assert all(t[1,1+i,i]=='134:2' for i in range(1,5)) and t[1,5,7]=='5:1'
assert any(p[1]==6 and p[2]>6 for p in walk(t))
t=ground(['palette p 5:1','box a 0 1 0 6 1 6 p','box a 2 2 2 4 2 4 p']);assert set(t.values())=={'5:1'}
t=ground(['palette p 5:1']+[f'box loma -12 {1+i} {i} 12 {1+i} {i} p' for i in range(6)]);assert not {ident(v) for v in t.values()}&STAIRS
# The explicit order opens the floor above and is walkable in the four directions.
for side,(i,k) in dict(n=(0,-1),s=(0,1),e=(1,0),o=(-1,0)).items():
    # Without supports, they would wall in the space under the floor.
    r=compile_plan(SITE,['palette p 5:1','box piso -9 6 -9 9 6 9 p',f'escalera sube 0 1 0 {side} 6 3'],dict(opts(),terrain='ignorar'))
    seen=walk({tuple(map(int,p.split(','))):v for p,v in r['blocks'].items()})
    assert (i*7,7,k*7) in seen,side

# Furniture: rooms are used, windows stay clear, and it leaves with one order or with plain detail.
t,parts=build(['volumen casa -7 1 -5 7 6 2 dosaguasx','entrada p casa n']);used=[p for p,n in parts.items() if n=='casa_int']
assert 60<len(used)<250 and '47:0' in t.values()
for x,y,z in [p for p,v in t.items() if ident(v)==160]:
    assert all((x+i,y,z+k) not in t for i,k in ((0,1),(0,-1),(1,0),(-1,0)) if -7<x+i<7 and -5<z+k<6 and y<11),(x,y,z)
_,parts=build(['volumen casa -7 1 -5 7 6 2 dosaguasx','interior casa vacio']);assert 'casa_int' not in parts.values()
t,_=build(['volumen casa -7 1 -8 7 9 1 dosaguasz','jardin j -20 1 -20 -16 1 -16','interior casa nave']);assert sum(v.startswith(('134:','164:','53:')) and p[1]==2 for p,v in t.items())>20

# Real beds: both halves, never one alone, turned with the building, and none where they explode.
# Every building gets a real door: two halves, a frame, and it survives turns. Fixed palettes keep the open doorway.
def leaves(t):return {p:v for p,v in t.items() if ident(v) in DOORS}
def paired(t):
    d=leaves(t)
    return bool(d) and all((d.get((x,y+(-1 if int(v.split(':')[1])>7 else 1),z),'0:0').split(':')[0]==v.split(':')[0]) for (x,y,z),v in d.items())
for style in STYLES:
    for side in 'nseo':
        t,_=build(['volumen casa -7 1 -8 7 8 2 cuatroaguas',f'entrada puerta casa {side}'],style=style,variant=1);assert paired(t),(style,side)
        (x,y,z),v=next((p,v) for p,v in leaves(t).items() if v.split(':')[1]<'8')
        i,k={'n':(0,1),'s':(0,-1),'e':(-1,0),'o':(1,0)}[side]
        assert (i,k)==[(1,0),(0,1),(-1,0),(0,-1)][int(v.split(':')[1])],(style,side,v)
        assert (x+i,y,z+k) not in t and (x-i,y,z-k) not in t,(style,side)
house2=['volumen casa -7 1 -8 7 8 1 plano','entrada puerta casa n']
for op in ('rotate casa 90','mirror casa x 3'):assert paired(build(house2+[op.replace('casa','all')])[0]),op
assert not leaves(build(house2+['box tapa -9 2 -9 9 2 9 5:1'])[0])
def beds(t):return {p:int(v[3:]) for p,v in t.items() if ident(v)==26}
def whole(t):
    c=beds(t);D=((0,1),(-1,0),(0,-1),(1,0))
    return c and all(c.get((p[0]+D[m&3][0]*(1 if m<8 else -1),p[1],p[2]+D[m&3][1]*(1 if m<8 else -1)))==m^8 for p,m in c.items())
house=['volumen casa -7 1 -5 7 6 2 dosaguasx']
assert whole(build(house)[0])
for side in 'nseo':assert whole(build([f'cama c 0 1 0 {side}','rotate c 90','mirror c x 3'])[0]),side
assert not beds(build(['cama c 0 1 0 n','box tapa 0 1 -1 0 1 -1 5:1'])[0])
r=compile_plan(dict(SITE,dim=-1),house,opts());assert not any(ident(v)==26 for v in r['blocks'].values())
print('PASS volumen')
