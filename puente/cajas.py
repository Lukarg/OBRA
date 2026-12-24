"""Rough boxes between A and B become finished buildings. No model call: the player already drew the idea.

One box is one volume, boxes that touch are one building, and a round one is a tower."""
import re
import columnas,volumen
from arquitectura import AIR,Builder,compile_plan,ground,key,parse
from croquis import quarter

NATURAL={0,1,2,3,6,7,8,9,10,11,12,13,14,15,16,17,18,21,31,32,37,38,39,40,56,59,73,74,78,79,81,83,99,100,106,110,111,127,129,161,162,174,175}
SIDES=('s','e','n','o')

class NoBoxes(ValueError):pass
class Fixed(ValueError):pass

def matches(site,prompt):
    t=prompt.lower().translate(str.maketrans('áéíóú','aeiou'))
    return bool(site.get('b') and not site.get('design') and re.search(r'\b(cajas?|cubos?|volumenes)\b',t) and
                re.search(r'\b(conver\w*|transform\w*|volve\w*|pasa\w*|hace\w*|haz|hacer\w*|casas?|edificios?)\b',t))

def solid(site):
    """Placed blocks in every box the marked rectangle touches. Hills, plants and trees do not count."""
    (x,_,z),(X,_,Z)=site['a'],site['b'];x,X=sorted((x,X));z,Z=sorted((z,Z));out={}
    def keep(p,v):
        if re.fullmatch(r'\d+:\d+',v) and int(v.split(':')[0]) not in NATURAL:out[p]=v
    for k,raw in (site.get('columns') or {}).items():
        i,k=map(int,k.split(','));low=site['low']
        for high,v in columnas.runs(raw):
            for y in range(low,high+1):keep((i,y,k),v)
            low=high+1
    for k,v in site['scan'].items():keep(parse(k),v)
    # The marks often land on the boxes themselves, so half a box means the whole one.
    return {p:out[p] for part in pieces(out) if any(x<=p[0]<=X and z<=p[2]<=Z for p in part) for p in part}

def pieces(cells):
    """Blocks of one material that touch each other."""
    left=dict(cells)
    while left:
        start,v=next(iter(left.items()));part=[];todo=[start];del left[start]
        while todo:
            p=todo.pop();part.append(p)
            for i in range(3):
                for s in (-1,1):
                    q=(*p[:i],p[i]+s,*p[i+1:])
                    if left.get(q)==v:del left[q];todo.append(q)
        yield part

def filled(cols):
    """A box without a lid is still a box."""
    X=[p[0] for p in cols];Z=[p[1] for p in cols];lo,hi,l,h=min(X)-1,max(X)+1,min(Z)-1,max(Z)+1
    seen={(lo,l)};todo=[(lo,l)]
    while todo:
        x,z=todo.pop()
        for q in ((x+1,z),(x-1,z),(x,z+1),(x,z-1)):
            if lo<=q[0]<=hi and l<=q[1]<=h and q not in seen and q not in cols:seen.add(q);todo.append(q)
    tall=max(cols.values(),key=lambda v:v[1])
    return {**{(x,z):tall for x in range(lo,hi+1) for z in range(l,h+1) if (x,z) not in seen},**cols}

def rectangle(cells):
    """The largest full rectangle."""
    best=(0,)
    for x,z in cells:
        Z=None;X=x
        while (X,z) in cells:
            k=z
            while (X,k+1) in cells and (Z is None or k<Z):k+=1
            Z=k if Z is None else min(Z,k);best=max(best,((X-x+1)*(Z-z+1),-x,-z,x,z,X,Z));X+=1
    return best[3:]

def masses(cells):
    out=[]
    for part in pieces(cells):
        cols={}
        for x,y,z in part:
            a,b=cols.get((x,z),(y,y));cols[x,z]=min(a,y),max(b,y)
        cols=filled(cols);levels={}
        for p,v in cols.items():levels.setdefault(v,set()).add(p)
        for (low,high),flat in levels.items():
            X=[p[0] for p in flat];Z=[p[1] for p in flat];box=min(X),min(Z),max(X),max(Z);w,d=box[2]-box[0]+1,box[3]-box[1]+1
            corners=[(i,k) for i in box[::2] for k in box[1::2]]
            if w==d and w%2 and w>=5 and not any(c in flat for c in corners) and .7<len(flat)/(w*d)<.92:
                out.append(dict(box=box,low=low,high=high,round=True));continue
            while flat:
                x,z,X,Z=rectangle(flat);flat-={(i,k) for i in range(x,X+1) for k in range(z,Z+1)}
                if min(X-x,Z-z)>=2 and high-low>=2:out.append(dict(box=(x,z,X,Z),low=low,high=high,round=False))
    return out

def touch(m,o,gap=1):
    a,b=m['box'],o['box'];return a[0]-gap<=b[2] and b[0]-gap<=a[2] and a[1]-gap<=b[3] and b[1]-gap<=a[3]

def groups(all):
    left=sorted(all,key=lambda m:(m['box'],m['low']))
    while left:
        team=[left.pop(0)]
        for m in team:
            for o in [o for o in left if touch(m,o)]:left.remove(o);team.append(o)
        yield team

def orders(site,team,others,n,style):
    a,b,c=site['a'];floor=min(m['low'] for m in team);H=volumen.Grid(style).height;flat=style in volumen.FLAT
    ops=[];team=sorted(team,key=lambda m:(m['low']-floor>=3,-(m['box'][2]-m['box'][0]+1)*(m['box'][3]-m['box'][1]+1)))
    for i,m in enumerate(team):
        x,z,X,Z=m['box'];tall=m['high']-m['low']+1;m['name']='casa' if i==0 else f'cuerpo_{i}'
        # The smallest room that works is five wide.
        while X-x<4:x,X=(x,X+1) if (X-x)%2 else (x-1,X)
        while Z-z<4:z,Z=(z,Z+1) if (Z-z)%2 else (z-1,Z)
        m['grown']=x,z,X,Z;m['floors']=max(1,min(24,round(tall/H)));w,d=X-x+1,Z-z+1
        y=floor-b+round((m['low']-floor)/H)*H
        if flat:roof='plano'
        elif m['round'] or tall>=1.8*min(w,d) and max(w,d)<=11:roof='aguja'
        elif max(w,d)<1.25*min(w,d) and (n+i)%2:roof='cuatroaguas'
        else:roof='dosaguas'+('x' if w>=d else 'z')
        if m['round']:ops.append(f"torreon {m['name']} {(x+X)//2-a} {y} {(z+Z)//2-c} {w//2} {m['floors']} {roof}")
        else:ops.append(f"volumen {m['name']} {x-a} {y} {z-c} {X-a} {Z-c} {m['floors']} {roof}")
    # A door on the main body, on the side with room in front of it.
    ahead=quarter(site);order=[SIDES[(-ahead+k)%4] for k in (0,1,3,2)]
    def free(m,s):
        i,k={'s':(0,1),'n':(0,-1),'e':(1,0),'o':(-1,0)}[s];x,z,X,Z=m['grown'];u,w=(x+X)//2,(z+Z)//2
        lane=dict(box=((X+1 if i>0 else x-4),w-2,(X+4 if i>0 else x-1),w+2) if i else (u-2,(Z+1 if k>0 else z-4),u+2,(Z+4 if k>0 else z-1)))
        return not any(o is not m and touch(lane,dict(box=o.get('grown',o['box'])),0) for o in team+others)
    m,s=next(((m,s) for m in team if not m['round'] and m['low']-floor<3 for s in order if free(m,s)),(team[0],order[0]))
    if not m['round']:ops.append(f"entrada puerta {m['name']} {s}")
    return ops

def build(site,opt):
    cells=solid(site);teams=list(groups(masses(cells)))
    if not teams:raise NoBoxes('Sin cajas')
    if site.get('mode')!='todo':raise Fixed('Modo aire')
    # The player already chose the size. The setting only limits what a model may invent.
    opt=dict(opt,budget=131072)
    used={m['box'] for t in teams for m in t}
    # The boxes themselves go away, so the buildings are designed as if they were air.
    gone={p for p in cells if any(b[0]<=p[0]<=b[2] and b[1]<=p[2]<=b[3] for b in used)}
    empty=dict(site,scan={**site['scan'],**{key(p):AIR for p in gone}})
    plan=dict(token=site['token'],blocks={},parts={});owner={};made=[]
    for n,team in enumerate(teams):
        look=dict(opt,variant=(opt.get('variant',0)+n)%3,look=opt.get('look',0)+n*89);others=[m for t in teams if t is not team for m in t]
        ops=orders(site,team,others,n,Builder(empty,look).style);made.append((n,ops,compile_plan(empty,ops,look)))
        for m in team:
            x,z,X,Z=m['grown'];owner.update({(i,k):n for i in range(x,X+1) for k in range(z,Z+1)})
    for n,ops,one in made:
        for k,v in one['blocks'].items():
            x,_,z=parse(k)
            if owner.get((x,z),n)!=n or k in plan['blocks']:continue
            plan['blocks'][k]=v;label=one['parts'][k];plan['parts'][k]=label if len(made)==1 else f'{label[:16]}_{n+1}'
    for p in gone:
        k=key(p)
        if k not in plan['blocks']:
            if not ground(cells[p]):raise ValueError('Destino ocupado')
            plan['blocks'][k]=AIR;plan['parts'][k]='cajas'
    if len(plan['blocks'])>opt['budget']:raise ValueError('Fuera de presupuesto')
    return plan,len(teams)
