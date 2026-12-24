"""Bounded integer geometry for Obra. All coordinates are relative to A."""
import materiales as matlib
import paisaje, columnas, relieve, volumen, interior
from texturas import DOORS,PAIRED
import math
import re
from itertools import product
from collections import Counter

STAIRS={53,67,108,109,114,128,134,135,136,156,163,164,180,203}
PLAIN={22,41,42,57,206,213,214,215,4,20,45,47,48,49,80,85,89,101,102,112,113,121,133,169,172,173,201,188,189,190,191,192}
NAME=re.compile('[a-z][a-z0-9_]{0,19}')
AIR='0:0'
def allowed(v):
    try:i,m=map(int,v.split(':'))
    except (ValueError,AttributeError):return False
    if v!=f'{i}:{m}' or m<0:return False
    if i in (2,14,15,16,21,56,73,82,87,88,91,103,110,123,129,152,153,165,174):return m==0
    if i==3:return m<=2
    if i==26:return m<=3 or 8<=m<=11
    if i in DOORS:return m<=3 or m in (8,9)
    if i==19:return m==1
    if i in (99,100):return m<=10 or m in (14,15)
    if i in (107,183,184,185,186,187) or 235<=i<=250:return m<=3
    if i==167:return m in (0,1,2,3,8,9,10,11)
    if i==170:return m in (0,4,8)
    if i==198:return m<=5
    if v in paisaje.NATURE:return True
    if i in STAIRS:return m<=7
    if i in (182,205):return m in (0,8)
    if i==162:return m in (0,1,4,5,8,9)
    if i in (202,216):return m in (0,4,8)
    if i in PLAIN:return m==0
    if i==126:return m%8<=5 and m<16
    return m<={1:6,5:5,17:11,35:15,44:15,95:15,98:3,139:1,155:4,159:15,160:15,24:2,168:2,179:2,251:15,96:15}.get(i,-1)

def ground(v):
    if v.startswith(("152:","123:","73:")):return False
    return (allowed(v) and v not in paisaje.PLANTS and v!=paisaje.WATER and not v.startswith(PAIRED)) or v in ('2:0','3:0','3:1','3:2','24:0','24:1','24:2','82:0','87:0')

def transform(v,op):
    i,m=map(int,v.split(':'))
    if i in STAIRS or i in (96,167):
        table={'r':[2,3,1,0],'x':[1,0,2,3],'z':[0,1,3,2]}
        if i in (96,167):table={'r':[3,2,0,1],'x':[0,1,3,2],'z':[1,0,2,3]}
        m=(m&~3)+table[op][m&3]
    elif i==26 or i==107 or 183<=i<=187 or 235<=i<=250:m=m&~3|{'r':[1,2,3,0],'x':[0,3,2,1],'z':[2,1,0,3]}[op][m&3]
    elif i in DOORS:
        # The upper half only knows its hinge, and a mirror swaps it.
        m={'r':[1,2,3,0],'x':[2,1,0,3],'z':[0,3,2,1]}[op][m] if m<8 else m^(op!='r')
    elif i in (17,162,202,216,170) and m>=4 and op=='r':m^=12
    elif i==155 and m in (3,4) and op=='r':m=7-m
    return f'{i}:{m}'

def parse(k):return tuple(map(int,k.split(',')))
def key(p):return ','.join(map(str,p))
def add(p,q):return tuple(a+b for a,b in zip(p,q))
def sub(p,q):return tuple(a-b for a,b in zip(p,q))
def cuboids(points):
    """Exactly merge adjacent runs sharing the same footprint and value."""
    boxes=[[*p,*p,v] for p,v in points.items()]
    for axis in (0,2,1):
        def group(k):return tuple(k[j] for j in range(7) if j not in (axis,axis+3))
        merged=[]
        for k in sorted(boxes,key=lambda b:(group(b),b[axis])):
            if merged and group(merged[-1])==group(k) and merged[-1][axis+3]+1==k[axis]:
                merged[-1][axis+3]=k[axis+3]
            else:merged.append(k)
        boxes=merged
    return boxes

def context(s):
    origin=s['a']
    base=s.get('base',{})
    old=s['design']
    names=s.get('parts',{})
    terrain={sub(parse(k),origin):base.get(k,v) if v==old.get(k) else v for k,v in s['scan'].items()}
    design={sub(parse(k),origin):names.get(k,'obra')+' '+v for k,v in old.items()}
    xyz=list(zip(*terrain))
    if not xyz:raise ValueError('Sin terreno')
    c=dict(a=[0,0,0],yaw=round(s.get('yaw',0)),mode=s['mode'],bounds=[[min(t),max(t)] for t in xyz],
           terrain=cuboids(terrain),design=cuboids(design))
    if s.get('b'):c['b']=sub(s['b'],origin)
    return c

def line(p,q):
    n=max(1,max(abs(a-b) for a,b in zip(p,q)))
    for i in range(n+1):yield tuple(a+round((b-a)*i/n) for a,b in zip(p,q))

def number(s):
    v=int(s)
    if abs(v)>512:raise ValueError('Coordenada excesiva')
    return v

class Builder:
    def __init__(self,s,opt):
        self.s=s
        self.options=opt
        self.origin=s['a']
        self.max=opt.get('budget',2048)
        if self.max not in (512,2048,8192,32768,65536,131072):raise ValueError('Presupuesto inválido')
        self.terrain=opt.get('terrain','adaptar')
        self.rebuild=opt.get('revision')=='completa'
        self.work=800000
        self.data={}
        self.pal={}
        self.variant=opt.get('variant',-1);self.doorways=[]
        self.styled=opt.get('styled',False) and (not s['design'] or self.rebuild) and not opt.get('focus')
        matlib.init(self,opt.get('theme','bosque'))
        self.reliefs=[];self.grid=None;self.houses=set()
        self.names=s.get('parts',{})
        if not self.rebuild:
            for k,v in s['design'].items():self.data[sub(parse(k),self.origin)]=(v,self.names.get(k,'obra'))
    def world(self,p):return key(add(p,self.origin))
    def old(self,p):
        k=self.world(p)
        return self.s.get('base',{}).get(k,columnas.read(self.s,k))
    def spend(self,n):
        self.work-=n
        if self.work<0:raise ValueError('Demasiadas operaciones')
    def put(self,p,v):
        self.spend(1)
        if v=='cut':
            self.data.pop(p,None);return
        x,y,z=p
        if v in self.pal:
            choices=self.pal[v]
            if len(choices)>1 and self.styled and self.options.get('scale',1):
                from texturas import noise
                sample=noise(x+43,y+17,z-19,4 if self.options.get('scale',1)==1 else 9)
                v=choices[min(len(choices)-1,int(sample*len(choices)))]
            else:v=choices[((x*73856093)^(y*19349663)^(z*83492791))%len(choices)]
        if v!=AIR and not allowed(v):raise ValueError('Material inválido '+v[:16])
        self.data[p]=(v,self.name)
    def edit(self,op,name,args):
        group={p:t for p,t in self.data.items() if name=='all' or t[1]==name}
        if not group:raise ValueError('Componente ausente')
        self.spend(len(group))
        if op in ('move','rotate','remove'):
            for p in group:del self.data[p]
        if op=='remove':return
        if op=='repeat':
            n,dx,dy,dz=map(number,args)
            if not 1<=n<=32:raise ValueError()
            for i in range(1,n+1):
                self.spend(len(group))
                for p,t in group.items():self.data[add(p,(i*dx,i*dy,i*dz))]=t
            return
        for (x,y,z),(v,label) in group.items():
            if op=='move':
                dx,dy,dz=map(number,args);p=(x+dx,y+dy,z+dz)
            elif op=='mirror':
                axis,center=args;center=number(center)
                if axis not in ('x','z'):raise ValueError()
                p=(2*center-x,y,z) if axis=='x' else (x,y,2*center-z)
                v=transform(v,axis)
            elif op=='rotate':
                angle=number(args[0]) if args[0]!='270' else 270
                if angle%90:raise ValueError()
                for _ in range((angle//90)%4):
                    x,z=-z,x;v=transform(v,'r')
                p=x,y,z
            if op in ('move','rotate') and p in self.data:raise ValueError('Piezas superpuestas')
            self.data[p]=v,label
    def flush(self):
        """Masses wait for each other, then anything drawn later goes on top."""
        if self.grid:volumen.build(self)
    def command(self,cmd):
        if not isinstance(cmd,str) or len(cmd)>200:raise ValueError()
        op,self.name,*a=cmd.split()
        if not NAME.fullmatch(self.name):raise ValueError()
        if op in ('ritmo','volumen','torreon','entrada') or op=='interior' and self.grid:
            if not self.grid:self.grid=volumen.Grid(self.style,self.options.get('look'))
            volumen.command(self,op,a);return
        if op not in ('style','palette'):self.flush()
        if op=='cerco':volumen.fence(self,a);return
        if op=='cama':interior.bed(self,a,number);return
        if op=='escalera':interior.flight(self,a,number);return
        if op in ('roof','cuatroaguas','jardin') and len(a)>5 and re.fullmatch(r'-?\d+',a[5]):
            # The model often writes a full box here. The upper Y is redundant.
            del a[4]
        if op in ('arbol','jardin','estanque','cascada'):
            paisaje.command(self,op,a,number);return
        if op=='relieve':
            if len(a) not in (6,9):raise ValueError('relieve requiere seis coordenadas y opcionalmente poste, zócalo e ID de escalera')
            post,base,stair=a[6:] or ('viga','cimiento','escalera')
            relieve.add(self,*map(number,a[:6]),post,base,self.stair if stair=='escalera' else number(stair));return
        if '9:0' in a:raise ValueError('Para agua usá estanque o cascada')
        if op in ('wall','fachada','tower','vivienda','barrio'):self.houses.add(self.name)
        if op=='mueble':matlib.cabinet(self,a);return
        if op=='barrio':matlib.district(self,a);return
        if op=='vivienda':
            from taller import study
            study(self,a);return
        if op=='cuatroaguas':
            from taller import hip
            x,y,z,X,Z=map(number,a)
            if not (4<=X-x<=96 and 4<=Z-z<=96):raise ValueError()
            hip(self,x,y,z,X,Z);return
        if op=='isla':
            from isla import island
            if len(a)!=6:raise ValueError()
            island(self,*map(number,a));return
        if op=='box' and len(a)!=7:raise ValueError('box requiere seis coordenadas y material ID:meta')
        if op=='style':
            if a:raise ValueError()
            matlib.init(self,self.name);return
        if op=='palette':
            # Expand references to existing roles, never accept unvalidated states.
            pool=[]
            for token in a:
                for val in token.split(','):
                    if val in self.pal:pool.extend(self.pal[val])
                    elif allowed(val):pool.append(val)
                    else:raise ValueError('Material inválido '+val[:16])
                    if len(pool)>256:raise ValueError('Paleta excesiva')
            if not pool:raise ValueError('Paleta vacía')
            self.pal[self.name]=pool;return
        if op in ('move','rotate','mirror','repeat','remove'):
            self.edit(op,self.name,a);return
        if op=='portico':
            x,y,z,side,width,depth,height=a
            matlib.portico(self,number(x),number(y),number(z),side,number(width),number(depth),number(height));return
        if op=='pasarela':
            width,=map(number,a)
            if width not in (3,5,7,9):raise ValueError()
            dx,dy,dz=sub(self.s['b'],self.origin);n=max(abs(dx),abs(dz))
            if n<3 or abs(dy)>n:raise ValueError()
            for j,(x,y,z) in enumerate(line((0,0,0),(dx,dy,dz))):
                for off in range(-(width//2),width//2+1):
                    i,k=(x,z+off) if abs(dx)>=abs(dz) else (x+off,z)
                    matlib.decorate_bridge(self,(i,y+1,k),j,n,abs(off)==width//2)
            return
        if op=='bridge':
            width,rise=map(number,a[:2]);deck,side=a[2:]
            end=sub(self.s['b'],self.origin)
            dx,dy,dz=end;n=max(abs(dx),abs(dz))
            if width not in (3,5,7,9) or not 0<=rise<=8 or n<3 or abs(dy)+rise*2>n:raise ValueError('Puente demasiado empinado')
            # The walking surface joins both banks; side arches have vertical piers.
            for j,(x,y,z) in enumerate(line((0,0,0),end)):
                lift=round(4*rise*j*(n-j)/(n*n))
                for i in range(-width//2+1,width//2+1):
                    X,Z=(x,z+i) if abs(dx)>=abs(dz) else (x+i,z)
                    self.put((X,y+1,Z),deck)
                    if abs(i)==width//2:
                        self.name='arco'
                        self.put((X,y+2+lift,Z),side)
                        if j%3==0 or j==n:
                            for h in range(lift):self.put((X,y+2+h,Z),side)
                        self.name=cmd.split()[1]
            return
        if op=='tower':
            x,y,z,r,h=map(number,a[:5]);v,=a[5:]
            if not (2<=r<=26 and 1<=h<=256):raise ValueError()
            for i,j in product(range(-r,r+1),repeat=2):
                if r-.75<=math.hypot(i,j)<r+.5:
                    for height in range(h):
                        mat=v
                        if self.styled and v in ('1:0','4:0','98:0') and h>=6:
                            mat='cimiento' if height<2 else 'borde' if height==h-1 else 'viga' if i==0 or j==0 else 'muro'
                        self.put((x+i,y+height,z+j),mat)
            return
        if op=='roof':
            x,y,z,u,w=map(number,a[:5]);axis,stair,trim=a[5:]
            x,u=sorted((x,u));z,w=sorted((z,w))
            themed=stair=='escalera'
            if themed and min(u-x,w-z)>=4:
                # With a single block of overhang, close the two gables one row in.
                for span in range(1,(u-x if axis=='z' else w-z)):
                    height=min(span,(u-x if axis=='z' else w-z)-span)
                    for j in range(y,y+height):
                        for tip in ((z+1,w-1) if axis=='z' else (x+1,u-1)):
                            p=(x+span,j,tip) if axis=='z' else (tip,j,z+span)
                            if p not in self.data:self.put(p,'viga' if j==y+height-1 else 'muro')
                for i,k in matlib.perimeter(x+1,z+1,u-1,w-1):
                    for j in (y-1,y):
                        if (i,j,k) not in self.data:self.put((i,j,k),'tabla' if j==y else 'borde')
            stair=relieve.roofing(self) if themed else number(stair)
            if stair not in STAIRS or axis not in ('x','z'):raise ValueError()
            for i,j in product(range(x,u+1),range(z,w+1)):
                l,r=(i-x,u-i) if axis=='z' else (j-z,w-j)
                m=(0 if axis=='z' else 2)+int(l>r)
                end=j in (z,w) if axis=='z' else i in (x,u)
                self.put((i,y+min(l,r),j),trim if l==r else (relieve.contrast(self,'borde') if themed and end and min(l,r)>0 else f'{stair}:{m}'))
                if l==0 or r==0:self.put((i,y-1,j),f'{stair}:{(m^1)+4}')
            return
        if op=='fachada':
            if len(a)!=6:raise ValueError()
            a.append('muro')
        x,y,z,u,h,w=map(number,a[:6]);v='cut' if op=='cut' else a[6]
        if op=='line':
            for p in line((x,y,z),(u,h,w)):self.put(p,v)
            return
        x,u=sorted((x,u));y,h=sorted((y,h));z,w=sorted((z,w))
        if op=='arch':
            if (x==u)==(z==w):raise ValueError()
            n=max(u-x,w-z)
            prev=None
            for t in range(n+1):
                p=(x+(t if u>x else 0),y+round((h-y)*math.sqrt(max(0,1-(2*t/n-1)**2))),z+(t if w>z else 0))
                for q in line(prev or p,p):self.put(q,v)
                prev=p
            return
        if self.styled and v in ('1:0','4:0','5:0','98:0'):
            if op=='pillars':v='viga'
            if op=='box' and y==h and min(u-x,w-z)>=3 and self.name.startswith(('piso','suelo','plataforma','terraza')):
                for i in range(x,u+1):
                    for k in range(z,w+1):
                        self.put((i,y,k),'borde' if i in (x,u) or k in (z,w) else 'tabla')
                return
            if op=='box' and (x==u or z==w) and h-y>=4 and max(u-x,w-z)>=5 and self.name.startswith(('pared','muro','fachada')):
                matlib.facade(self,x,y,z,u,h,w);relieve.auto(self,x,y,z,u,h,w);return
        if op=='fachada' or (op=='wall' and self.styled and v in ('1:0','4:0','5:0','98:0','muro') and h-y>=4 and max(u-x,w-z)>=5):
            matlib.facade(self,x,y,z,u,h,w);relieve.auto(self,x,y,z,u,h,w);return
        if op=='wall':
            for i,k in matlib.perimeter(x,z,u,w):
                for j in range(y,h+1):self.put((i,j,k),v)
            return
        if op not in ('box','window','pillars','cut'):raise ValueError()
        volume=(u-x+1)*(h-y+1)*(w-z+1)
        if volume>180000:raise ValueError()
        self.spend(volume//4)
        if op=='window' and ((x==u)==(z==w) or len(a)!=8):raise ValueError()
        for i,j,k in product(range(x,u+1),range(y,h+1),range(z,w+1)):
            edge=i in (x,u);end=k in (z,w)
            if op=='pillars' and not(edge and end):continue
            mat=v
            if op=='window' and (j in (y,h) or (edge if x!=u else end)):mat=a[7]
            self.put((i,j,k),'cut' if op=='cut' else mat)
    def support(self):
        if self.terrain=='ignorar':return
        # Only buildings get a footing. Under a tree, a plane or a statue it is a stone pillar nobody asked for.
        houses=self.houses|{m.name for m in self.grid.built if m.name}if self.grid else self.houses
        cols={}
        for (x,y,z),(v,name) in self.data.items():
            if v!=AIR and (self.terrain=='nivelar' or name in houses):cols[x,z]=min(cols.get((x,z),y),y)
        if not cols:return
        base=Counter(cols.values()).most_common(1)[0][0]
        if self.terrain=='nivelar' and self.s['mode']!='todo':raise ValueError('Nivelar requiere Todo seguro')
        self.name='base'
        for (x,z),y in cols.items():
            if y>base:continue
            if self.terrain=='nivelar':
                for j in range(y,y+4):
                    p=x,j,z
                    if p not in self.data and self.old(p) in ('2:0','3:0','3:1','3:2','1:0'):self.put(p,AIR)
            elif (x+z)%4 and all((x+i,z+j) in cols for i,j in [(1,0),(-1,0),(0,1),(0,-1)]):continue
            for j in range(y-1,y-10,-1):
                old=self.old((x,j,z))
                if old!=AIR:
                    if old and ground(old):
                        for t in range(j+1,y):
                            if (x,t,z) not in self.data:self.put((x,t,z),'cimiento')
                    break
    def finish(self):
        if not self.data or len(self.data)>self.max:raise ValueError('Fuera de presupuesto')
        interior.steps(self);interior.pairs(self)
        from texturas import finish
        finish(self)
        paisaje.check(self.data)
        out={};parts={}
        outside={}
        for p,(v,label) in self.data.items():
            if columnas.read(self.s,self.world(p)) is None:outside.setdefault(label,[]).append(p)
        if outside:
            err=ValueError('Fuera de la captura')
            err.piece,cells=next(iter(outside.items()))
            err.detail=f'La pieza {err.piece} se sale del área en '+' '.join(f'{n} {min(t)}..{max(t)}' for n,t in zip('XYZ',zip(*cells)))+'. Achicala o movela para respetar bounds, contando el techo.'
            raise err
        for p,(v,label) in self.data.items():
            k=self.world(p);old=columnas.read(self.s,k)
            if k in self.s['design']:
                if self.s['design'][k]!=old:raise ValueError('Cambio externo')
            elif old!=AIR and (self.s['mode']!='todo' or not ground(old)):
                err=ValueError('Destino ocupado')
                err.obstacle=f'La pieza {label} invade el bloque {old} en {p} relativo a A. Evitá esa posición y respetá el agua y los bloques protegidos.'
                err.piece,err.detail=label,err.obstacle
                raise err
            if v==AIR and self.s['mode']!='todo' and old!=AIR:raise ValueError('Excavación protegida')
            out[k]=v;parts[k]=label
        return dict(token=self.s['token'],blocks=out,parts=parts)

class BadOperation(ValueError):
    def __init__(self,index,cmd):
        op=str(cmd).split()[:1]
        known={'cama','escalera','interior','cerco','volumen','torreon','entrada','ritmo','relieve','barrio','mueble','vivienda','cuatroaguas','arbol','jardin','estanque','cascada','isla','portico','style','fachada','pasarela','place','template','end','freeze','zone','link','palette','move','rotate','mirror','repeat','remove','bridge','tower','roof','line','arch','box','wall','window','pillars','cut'}
        self.label=f"{index} {op[0] if op and op[0] in known else 'desconocida'}"
        super().__init__(self.label)

class Misplaced(BadOperation):
    """Same message as always, but it names the order, so only that one is asked again."""
    def __init__(self,index,cmd,message):
        super().__init__(index,cmd);self.args=(message,)

def compile_plan(s,commands,opt,final=True):
    if not isinstance(commands,list) or not commands or len(commands)>512:raise ValueError()
    from proyecto import execute,protect
    b=Builder(s,opt)
    execute(b,commands,final)
    try:plan=b.finish()
    except ValueError as err:
        name=getattr(err,'piece','').removesuffix('_techo')
        at=[i for i,c in enumerate(commands,1) if c.split()[1:2]==[name] and c.split()[0]!='palette']
        if not at:raise
        placed=Misplaced(at[0],commands[at[0]-1],str(err))
        if hasattr(err,'obstacle'):placed.obstacle=err.obstacle
        raise placed from ValueError(err.detail)
    if opt.get('focus'):protect(s,plan,opt['focus'])
    return plan

def shortcut(s,prompt,opt):
    if not s['design'] or opt.get('revision')=='completa':return None
    text=prompt.lower().strip(' .!¡').translate(str.maketrans('áéíóú','aeiou'))
    focused=re.fullmatch(r'@([a-z][a-z0-9_]{0,19}) (subi|baja)(?:lo|la)? (\d+|un|dos|tres|cuatro)(?: bloques?)?',text)
    if focused and focused[1] in s.get('parts',{}).values():
        text=f'{focused[2]} {focused[1]} {focused[3]}'
        opt=dict(opt,focus=focused[1])
    m=re.fullmatch(r'(?:gira(?:lo|la|r)?|rota(?:lo|la|r)?)(?: todo)? (90|180|270)(?: grados|°)?',text)
    if m:return compile_plan(s,['rotate all '+m[1]],opt)
    m=re.fullmatch(r'(subi|baja)(?: el| la)? ([a-z][a-z0-9_]*) (\d+|un|dos|tres|cuatro)(?: bloques?)?',text)
    if m and m[2] in s.get('parts',{}).values():
        n=int({'un':1,'dos':2,'tres':3,'cuatro':4}.get(m[3],m[3]))
        return compile_plan(s,[f'move {m[2]} 0 {n if m[1]=="subi" else -n} 0'],opt)

def summary(state,plan):
    """Connectivity warning, not a physical simulation. Only count solids."""
    blocks={parse(k) for k,v in plan['blocks'].items() if v!=AIR}
    seen=set()
    unsupported=0
    for start in blocks:
        if start in seen:continue
        seen.add(start)
        queue=[start];supported=False
        while queue:
            x,y,z=queue.pop()
            for other in ((x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z+1),(x,y,z-1)):
                if other in blocks:
                    if other not in seen:
                        seen.add(other);queue.append(other)
                elif other[1]<y and not supported:
                    k=key(other)
                    if plan['blocks'].get(k)!=AIR:
                        v=state.get('base',{}).get(k,columnas.read(state,k,'?'))
                        if ground(v) or v=='7:0':supported=True
        if not supported:unsupported+=1
    if not blocks:return 'Sólo excavación'
    size='×'.join(str(max(a)-min(a)+1) for a in zip(*blocks))
    warning=f' · {unsupported} partes sin apoyo' if unsupported else ''
    states=len(set(plan['blocks'].values())-{AIR})
    return f'{len(blocks)} bloques · {size} · {states} materiales'+warning+' · '+', '.join(sorted(set(plan['parts'].values()))[:5])
