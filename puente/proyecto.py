"""Bounded project instructions. No model-provided code is evaluated."""
from arquitectura import Builder, NAME, AIR, add, sub, parse, number, transform, context, BadOperation
import re, relieve, columnas

def bounds(points):
    axes=list(zip(*points))
    return tuple(min(a) for a in axes)+tuple(max(a) for a in axes)

def inside(p,r):
    return all(r[i]<=p[i]<=r[i+3] for i in range(3))

def index(site):
    parts={}
    for k in site['design']:
        parts.setdefault(site.get('parts',{}).get(k,'obra'),[]).append(sub(parse(k),site['a']))
    return {name:bounds(points) for name,points in parts.items()}

def focus(site,prompt):
    match=re.match(r'^@([a-z][a-z0-9_]{0,19})(?:\s|$)',prompt)
    if not match:
        if prompt.startswith('@'):raise ValueError('Componente desconocido')
        return
    name=match[1]
    if name not in index(site):raise ValueError('Componente desconocido')
    return name

def region(site,name):
    r=index(site)[name]
    return tuple(n+(-4 if i<3 else 4) for i,n in enumerate(r))

def scoped(site,opt):
    name=opt.get('focus')
    if not name:return context(site)
    r=region(site,name)
    def clip(m):
        return {k:v for k,v in m.items() if inside(sub(parse(k),site['a']),r)}
    c=context(dict(site,scan=clip(site['scan']),design=clip(site['design'])))
    c.update(solo=name,indice=index(site))
    return c

def protect(site,plan,name):
    r=region(site,name)
    for k in site['design'].keys()|plan['blocks'].keys():
        old=site.get('parts',{}).get(k,'obra')
        new=plan['parts'].get(k)
        if (site['design'].get(k),old)==(plan['blocks'].get(k),new):continue
        if (k in site['design'] and old!=name) or new not in (None,name) or not inside(sub(parse(k),site['a']),r):
            raise ValueError('Fuera del componente '+name)

def execute(b,commands,final):
    templates={};zones={};links=[];locks=[]
    local=None
    for i,cmd in enumerate(commands,1):
        try:
            if not isinstance(cmd,str) or len(cmd)>200:raise ValueError()
            op,*args=cmd.split()
            if op=='end':
                if args or not local or not local.data:raise ValueError()
                local.flush();relieve.apply(local,world=False)
                templates[template]=local.data
                b.work=local.work
                local=None
                continue
            if op=='ritmo' and len(args)==2:args=['ritmo',*args];cmd=' '.join([op,*args])
            name,*a=args
            if not NAME.fullmatch(name):raise ValueError('Falta el nombre después de '+op)
            if local:
                if op in ('bridge','pasarela','place','template'):raise ValueError()
                local.command(cmd)
                continue
            if op in ('template','place','zone','freeze','link'):b.flush()
            if op=='template':
                if a or name in templates:raise ValueError()
                template=name
                local=Builder(b.s,dict(revision='completa',budget=b.max))
                local.variant=b.variant;local.style=b.style;local.stair=b.stair;local.pal=b.pal.copy();local.work=b.work
            elif op=='place':
                source,x,y,z,angle=a
                shift=tuple(map(number,(x,y,z)))
                if angle not in ('0','90','180','270'):raise ValueError()
                if source in templates:group=templates[source]
                else:
                    b.spend(len(b.data))
                    group={p:t for p,t in b.data.items() if t[1]==source}
                if not group:raise ValueError()
                b.name=name
                for (x,y,z),(v,_) in group.items():
                    for _ in range(int(angle)//90):
                        x,z=-z,x
                        v=transform(v,'r')
                    p=add((x,y,z),shift)
                    if p in b.data:raise ValueError('Piezas superpuestas')
                    b.put(p,v)
            elif op in ('zone','freeze'):
                r=tuple(map(number,a))
                if len(r)!=6 or not inside(r[:3],r):raise ValueError()
                if op=='zone':
                    if name in zones:raise ValueError()
                    zones[name]=r
                else:
                    b.spend(len(b.data))
                    locks.append((r,{p:t for p,t in b.data.items() if inside(p,r)}))
            elif op=='link':
                other,=a
                if not NAME.fullmatch(other):raise ValueError()
                links.append((name,other))
            else:b.command(cmd)
        except (ValueError,KeyError,TypeError,IndexError) as err:
            if str(err)=='Piezas superpuestas':raise
            raise BadOperation(i,cmd) from err
    if local:raise ValueError('Falta end')
    b.flush()
    relieve.apply(b,lambda name,p:(name not in zones or inside(p,zones[name])) and not any(inside(p,r) for r,_ in locks))
    if not b.s['design'] or b.rebuild:b.support()
    for r,frozen in locks:
        if frozen!={p:t for p,t in b.data.items() if inside(p,r)}:raise ValueError('Sector congelado')
    touches=set()
    for p,(v,n) in b.data.items():
        if n in zones and not inside(p,zones[n]):raise ValueError('Fuera de zona '+n)
        if v==AIR or not links:continue
        for d in ((1,0,0),(0,1,0),(0,0,1)):
            q=b.data.get(add(p,d))
            if q and q[0]!=AIR:touches.add((n,q[1]))
    if final:
        for n,m in links:
            if (n,m) not in touches and (m,n) not in touches:raise ValueError('Unión ausente '+n+' '+m)

def compact(site,opt):
    """For very noisy captures use conservative surface tiles. Full scan stays local."""
    if site.get('columns'):
        from columnas import summary
        return summary(site,opt)
    scene=scoped(site,opt)
    if len(scene['terrain'])+len(scene['design'])<=1800:return scene
    if len(scene['design'])>800:
        scene['indice']=index(site)
        scene['design']=[]
        scene['diseno_resumido']=True
    if len(scene['terrain'])<=1000:return scene
    cols={}
    for x,y,z,X,Y,Z,v in scene['terrain']:
        if v==AIR:continue
        for i in range(x,X+1):
            for j in range(z,Z+1):
                old=cols.get((i,j))
                if old is None or old[0]<Y:cols[i,j]=(Y,v)
    # Include unknown and liquid flags even if hidden under the surface.
    step=1
    (x,X),_,(z,Z)=scene['bounds']
    while ((X-x)//step+1)*((Z-z)//step+1)>900:step+=1
    tiles={}
    for (i,j),(y,v) in cols.items():
        tile=(x+((i-x)//step)*step,z+((j-z)//step)*step)
        row=tiles.setdefault(tile,[y,y,v,0])
        row[0]=min(row[0],y)
        if y>row[1]:row[1:3]=[y,v]
    for i,_,j,I,_,J,v in scene['terrain']:
        flag=1 if v in ('?','error') or v.endswith('!') else 2 if v.split(':')[0] in ('8','9','10','11') else 0
        if flag:
            for a in range((i-x)//step,(I-x)//step+1):
                for b in range((j-z)//step,(J-z)//step+1):
                    tiles[x+a*step,z+b*step][3]|=flag
    scene.update(terrain=[],paso=step,superficie=columnas.areas(tiles,step))
    return scene
