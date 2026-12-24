"""Inside of the buildings: climbs without jumping and furniture that never blocks the way.

Zero tokens. The model only names what a room is for, or nothing at all. Rules from Merrell et al. 2011:
big pieces against a wall, nothing tall over a window, free space in front of each piece and one connected walkway."""
from texturas import cell,DOORS,PAIRED

STEP={(1,0):0,(-1,0):1,(0,1):2,(0,-1):3}
BED={(0,1):0,(-1,0):1,(0,-1):2,(1,0):3}
SIDES=((1,0),(-1,0),(0,1),(0,-1))
USES=('salon','comedor','cocina','dormitorio','biblioteca','nave','trono','deposito','vacio')
WOOL={'bosque':13,'gotico':14,'infernal':14,'moderno':9,'desierto':1,'marino':11,'oriental':14,'industrial':7}
# Full blocks people build steps with, and their stair.
MATCH={'5:0':53,'5:1':134,'5:2':135,'5:3':136,'5:4':163,'5:5':164,'4:0':67,'48:0':67,'45:0':108,'112:0':114,'215:0':114,'24:0':128,'24:1':128,'24:2':128,
       '155:0':156,'155:1':156,'179:0':180,'179:1':180,'179:2':180,'201:0':203,'98:0':109,'98:1':109,'98:2':109,'98:3':109,'1:5':109,'1:6':109}
OPEN={'31','37','38','9'}
WORDS=(('nave','nave|catedral|iglesia|capilla|templo|santuario'),('trono','trono|castillo|palacio|fortaleza'),('cocina','cocina|taberna|panaderia'),
       ('comedor','comedor|posada'),('dormitorio','dormitorio|cuarto|habitacion'),('biblioteca','biblioteca|estudio|torre|homenaje|campanario|observatorio'),
       ('deposito','deposito|granero|almacen|bodega|establo|galpon|taller|cripta'))

def solid(b,p):
    v=b.data.get(p)
    if v:return v[0]!='0:0' and v[0].split(':')[0] not in OPEN
    old=b.old(p)
    return old not in ('0:0',None) and old.split(':')[0] not in OPEN

def steps(b):
    """Climbs drawn with full blocks become stairs. One rise alone is an edge, two in a row are a climb."""
    design=b.s['design'];tops={}
    def tread(p):
        if p not in tops:
            x,y,z=p;tops[p]=solid(b,p) and not solid(b,(x,y+1,z)) and not solid(b,(x,y+2,z))
        return tops[p]
    rises={}
    for p,(v,name) in b.data.items():
        if v not in MATCH or name.endswith('_techo') or name.startswith(('techo','aguja','cubierta','arbol')) or design.get(b.world(p))==v:continue
        if not tread(p):continue
        x,y,z=p
        for d in SIDES:
            q=(x-d[0],y-1,z-d[1])
            # Head room over the lower one, or nobody climbs here.
            if tread(q) and not solid(b,(q[0],y+2,q[2])):rises.setdefault(p,[]).append(d)
    def narrow(p,d):
        """A wide slope is a hill, a roof or a stepped pyramid."""
        x,y,z=p;wide=1
        for s in (1,-1):
            t=s
            while wide<9 and d in rises.get((x+t*d[1],y,z+t*d[0]),()):wide+=1;t+=s
        return wide<9
    climbs={p:[d for d in dirs if narrow(p,d)] for p,dirs in rises.items()};out={}
    for p,dirs in climbs.items():
        x,y,z=p
        for d in dirs:
            on=[((x+i,y+1,z+k),(i,k)) for i,k in SIDES if (i,k)!=(-d[0],-d[1])]
            if climbs.get((x-d[0],y-1,z-d[1])) or any(e in climbs.get(q,()) for q,e in on):out[p]=d;break
    for p,d in out.items():
        v,name=b.data[p];b.data[p]=(f'{MATCH[v]}:{STEP[d]}',name)

def flight(b,a,number):
    """escalera N x y z lado alto [ancho]. First tread at x y z, going up toward that side."""
    from volumen import SIDES as NAMED,FULL
    x,y,z=map(number,a[:3]);side=a[3];n=number(a[4]);wide=number(a[5]) if len(a)>5 else 3
    if side not in NAMED or not 1<=n<=64 or not 1<=wide<=9:raise ValueError('escalera requiere lado n, s, e u o, alto 1..64 y ancho 1..9')
    dx,dz=NAMED[side]
    for t in range(n):
        for w in range(-(wide//2),wide-wide//2):
            i,j,k=x+dx*t+dz*w,y+t,z+dz*t+dx*w
            for up in range(1,4):
                if b.old((i,j+up,k)) in ('0:0',None):b.data.pop((i,j+up,k),None)
            b.put((i,j,k),f'{b.stair}:{STEP[dx,dz]}')
            if t and (i,j-1,k) not in b.data and b.old((i,j-1,k))=='0:0':b.put((i,j-1,k),FULL[b.stair])

def bed(b,a,number):
    """cama N x y z lado. Feet at x y z, pillow toward that side."""
    from volumen import SIDES as NAMED
    if len(a)!=4 or a[3] not in NAMED:raise ValueError('cama requiere x y z y lado n, s, e u o')
    if b.s.get('dim',0)!=0:raise ValueError('Las camas explotan fuera del mundo normal')
    x,y,z=map(number,a[:3]);d=NAMED[a[3]]
    b.put((x,y,z),f'26:{BED[d]}');b.put((x+d[0],y,z+d[1]),f'26:{BED[d]|8}')

def door(b,x,y,z,d,glass):
    """Fills a doorway of 3 by 3 on the wall plane: a real door, its frame and a transom."""
    if b.options.get('strict'):return
    wood=next((int(v[2:]) for v in b.pal.get('tabla',()) if v.startswith('5:')),1)
    i=DOORS[wood];along=(1,0) if d[1] else (0,1)
    for s in (-1,1):
        for j in range(3):b.put((x+s*along[0],y+j,z+s*along[1]),'vidrio' if glass or j==2 else 'borde')
    # It opens inwards, so its data is the way in: east, south, west, north.
    b.put((x,y,z),f'{i}:{ {(-1,0):0,(0,-1):1,(1,0):2,(0,1):3}[d]}');b.put((x,y+1,z),f'{i}:8');b.put((x,y+2,z),'vidrio')
    b.doorways.append(((x,y,z),d,along))

def pairs(b):
    """A later order may have covered half a bed or a door. The other half goes too."""
    for (x,y,z),d,along in b.doorways:
        # Stairs or a wall right behind the door: the wide open doorway is the only way in.
        if b.data.get((x,y,z),('',))[0].startswith(PAIRED[1:]) and any((x-d[0],y+j,z-d[1]) in b.data for j in (0,1)):
            for s in (-1,0,1):
                for j in range(3):b.data.pop((x+s*along[0],y+j,z+s*along[1]),None)
    for p,(v,_) in list(b.data.items()):
        if v.startswith(PAIRED[1:]):
            top=int(v.split(':')[1])>7;other=b.data.get((p[0],p[1]+(-1 if top else 1),p[2]),('0:0',))[0]
            if other.split(':')[0]!=v.split(':')[0] or (int(other.split(':')[1])>7)==top:del b.data[p]
    back={m:d for d,m in BED.items()}
    for p,(v,_) in list(b.data.items()):
        if v.startswith('26:'):
            m=int(v[3:]);s=1 if m<8 else -1;d=back[m&3]
            if b.data.get((p[0]+s*d[0],p[1],p[2]+s*d[1]),('',))[0]!=f'26:{m^8}':del b.data[p]

def pieces(b):
    """(width, [(along, out from the wall, up, block)]). + is a stair rising toward the wall, - toward the room."""
    top='126:13' if b.style in ('gotico','infernal','oriental','bosque') else '126:8'
    def row(n,*at):return [(i,*rest) for i in range(n) for rest in at]
    return dict(
        sofa=(3,row(3,(0,0,'+'))),
        banco=(2,row(2,(0,0,'+'))),
        estante=(3,row(3,(0,0,'47:0'),(0,1,'47:0'),(0,2,'losa'))),
        repisa=(2,row(2,(0,0,'47:0'),(0,1,'47:0'))),
        armario=(2,row(2,(0,0,'tabla'),(0,1,'tabla'),(1,0,'T'),(1,1,'T'))),
        # Real beds only where sleeping in them does not blow up.
        cama=(3,[(0,0,0,'C8'),(0,1,0,'C0'),(1,0,0,'C8'),(1,1,0,'C0'),(2,0,0,top)]) if b.s.get('dim',0)==0 else (2,row(2,(0,0,'+'))),
        mesita=(1,[(0,0,0,top)]),
        escritorio=(3,row(3,(0,0,top))+[(1,1,0,'-')]),
        mesada=(4,row(4,(0,0,'1:6'))+[(0,0,1,'losa'),(3,0,1,'47:0')]),
        hogar=(3,[(0,0,0,'45:0'),(1,0,0,'213:0'),(2,0,0,'45:0'),(0,0,1,'45:0'),(2,0,1,'45:0'),*row(3,(0,2,'45:0'))]),
        barriles=(2,[(0,0,0,'17:1'),(1,0,0,'17:1'),(0,0,1,'17:1')]),
        fardos=(2,[(0,0,0,'170:0'),(1,0,0,'170:0'),(0,1,0,'170:0')]),
        cajas=(2,[(0,0,0,'5:1'),(1,0,0,'5:0'),(1,0,1,'5:1')]))
WANT=dict(salon=('hogar','sofa','estante','mesa','mesita','banco','armario'),comedor=('mesa','mesa','hogar','armario','banco','mesada'),
          cocina=('mesada','hogar','mesa','barriles','armario','cajas'),dormitorio=('cama','armario','mesita','escritorio','cama','repisa','banco'),
          biblioteca=('estante','escritorio','estante','repisa','estante','sofa','repisa'),deposito=('barriles','cajas','fardos','barriles','cajas','fardos'),
          nave=('repisa','repisa'),trono=('estante','banco','banco','armario'))

def areas(cells):
    """Separate walkable areas."""
    left=set(cells);out=[]
    while left:
        todo=[left.pop()];part=set(todo);out.append(part)
        while todo:
            x,z=todo.pop()
            for i,k in SIDES:
                q=x+i,z+k
                if q in left:left.remove(q);part.add(q);todo.append(q)
    return out
def split(cells):return len(areas(cells))

class Room:
    def __init__(self,b,g,m,f,mask,edge):
        self.b,self.m,self.y=b,m,g.level(f)+1;self.edge=edge
        self.wool=f"35:{WOOL.get(b.style,14)}"
        floor={p for p,o in mask.items() if p not in edge}
        shafts=[c for c,lo,hi in g.shafts if lo<=f<hi];closed=set().union(*shafts) if shafts else set()
        self.walk=floor-closed
        # Anything already inside, such as the first tread or the frame of the door.
        self.walk-={p for p in self.walk if solid(b,(p[0],self.y,p[1])) or solid(b,(p[0],self.y+1,p[1]))}
        own={p for p in self.walk if mask[p] is m}
        near=lambda p,r:{(p[0]+i,p[1]+k) for i in range(-r,r+1) for k in range(-r,r+1)}
        keep=set().union(*(near(p,1) for p in closed),*(near(p,2) for p,lo in g.openings if lo==f),
                         *(near(p,1) for p in floor if mask[p] is not m)) if floor else set()
        self.own=own;self.free=own-keep;self.areas=split(self.walk);self.used=0
    def put(self,p,v):
        self.b.name=self.m.name[:16]+'_int';self.b.put(p,v)
    def fits(self,foot,front):
        if not foot<=self.free or not front<=self.walk:return False
        return split(self.walk-foot)<=self.areas
    def take(self,foot,front):
        self.walk-=foot;self.free-=foot|front;self.used+=len(foot)
    def wall(self,name,piece,salt):
        """Best place along the walls."""
        width,blocks=piece;best=None
        tall=max(c for _,_,c,_ in blocks)
        for x,z in sorted(self.free):
            for dx,dz in SIDES:
                if (x-dx,z-dz) not in self.edge:continue
                at=lambda a,o,x=x,z=z,dx=dx,dz=dz:(x+dx*o+dz*a,z+dz*o+dx*a)
                backs=[at(a,-1) for a in range(width)]
                if not all(p in self.edge for p in backs):continue
                if any(self.b.data.get((p[0],self.y+j,p[1]),('',))[0].split(':')[0] in ('160','95','20','102','') for p in backs for j in range(1 if tall else 0,min(tall,2)+1)):continue
                foot={at(a,o) for a,o,_,_ in blocks};deep=max(o for _,o,_,_ in blocks)+1
                front={at(a,deep) for a in range(width)}
                corner=at(-1,0) in self.edge or at(width,0) in self.edge
                score=(corner if name!='hogar' else not corner,cell(x+salt,self.y,z+dx))
                if (best is None or score>best[0]) and self.fits(foot,front):best=(score,at,(dx,dz),foot,front)
        if not best:return False
        _,at,(dx,dz),foot,front=best
        for a,o,c,v in blocks:
            x,z=at(a,o)
            if v=='+':v=f'{self.b.stair}:{STEP[-dx,-dz]}'
            elif v=='-':v=f'{self.b.stair}:{STEP[dx,dz]}'
            elif v[0]=='C':v=f'26:{int(v[1])|BED[-dx,-dz]}'
            elif v=='T':v='96:'+str({(0,-1):4,(0,1):5,(-1,0):6,(1,0):7}[dx,dz])
            self.put((x,self.y+c,z),v)
        self.take(foot,front);return True
    def table(self):
        """Table with a chair on each side, on a rug, with a walkway all around."""
        x0,x1=min(x for x,_ in self.own),max(x for x,_ in self.own);z0,z1=min(z for _,z in self.own),max(z for _,z in self.own)
        for n in (7,5,3,1):
            for along in ((1,0),(0,1)) if x1-x0>=z1-z0 else ((0,1),(1,0)):
                dx,dz=along;best=None
                for x,z in self.free:
                    at=lambda a,o,x=x,z=z,dx=dx,dz=dz:(x+dx*a+dz*o,z+dz*a+dx*o)
                    foot={at(a,o) for a in range(n) for o in (-1,0,1)}
                    ring={at(a,o) for a in range(-1,n+1) for o in (-2,-1,0,1,2)}-foot
                    mx,mz=at((n-1)/2,0);score=abs(mx-(x0+x1)/2)+abs(mz-(z0+z1)/2)
                    if (best is None or score<best[0]) and foot<=self.free and ring<=self.walk and self.fits(foot,ring):best=(score,at,foot,ring)
                if best and best[0]<=max(3,(x1-x0+z1-z0)/4):
                    _,at,foot,ring=best;dx,dz=along
                    for a in range(n):
                        x,z=at(a,0);self.put((x,self.y,z),'126:13' if self.b.style!='moderno' else '126:10')
                        for o in (-1,1):
                            x,z=at(a,o);self.rug(x,z)
                            if a%2==0:self.put((x,self.y,z),f'{self.b.stair}:{STEP[dz*o,dx*o]}')
                        self.rug(*at(a,0))
                    self.take(foot,ring);return True
        return False
    def rug(self,x,z):
        p=(x,self.y-1,z)
        if p in self.b.data and (x,z) not in self.edge:self.put(p,self.wool)
    def hall(self,door,throne):
        """Pews or a carpet toward the far end. The aisle starts at the door."""
        x0,x1=min(x for x,_ in self.own),max(x for x,_ in self.own);z0,z1=min(z for _,z in self.own),max(z for _,z in self.own)
        axis=0 if x1-x0>=z1-z0 else 1;lo,hi=((x0,x1),(z0,z1))[axis];a,c=((z0,z1),(x0,x1))[axis]
        if c-a<4 or hi-lo<6:return False
        far=1 if door is None or door[axis]<=(lo+hi)/2 else -1;end=hi if far>0 else lo;start=lo if far>0 else hi;mid=(a+c)//2
        at=lambda t,s:(t,s) if axis==0 else (s,t)
        d=at(far,0)
        # The seat or altar goes on the last free spot of the axis.
        for t in range(end,start,-far):
            foot={at(t,mid+s) for s in (-1,0,1)};front={at(t-far,mid+s) for s in (-1,0,1)}
            if self.fits(foot,front):break
        else:return False
        for s in (-1,0,1):
            x,z=at(t,mid+s)
            if throne:
                for j in range(1 if s==0 else 3):self.put((x,self.y+j,z),f'{self.b.stair}:{STEP[d]}' if s==0 else 'viga' if j<2 else 'luz')
            else:
                self.put((x,self.y,z),'155:0')
                if s:self.put((x,self.y+1,z),'luz')
        self.take(foot,front);wide=1 if c-a>=6 else 0
        for u in range(start,t,far):
            for s in range(-wide,wide+1):
                p=at(u,mid+s)
                if p in self.walk:self.rug(*p);self.free.discard(p)
        if throne:return True
        for u in range(start+2*far,t-3*far,2*far):
            for side in (-1,1):
                foot={at(u,mid+side*s) for s in range(wide+1,(c-a)//2)}
                if foot and self.fits(foot,set()):
                    for x,z in foot:self.put((x,self.y,z),f'{self.b.stair}:{STEP[-d[0],-d[1]]}')
                    self.walk-=foot;self.free-=foot;self.used+=len(foot)
        return True

def purpose(m,f,masses):
    import re
    for use,words in WORDS:
        if re.search(words,m.name):
            # Only the ground floor is the great hall.
            return use if f==m.base or use not in ('nave','trono','cocina','comedor') else ('dormitorio' if use!='nave' else 'biblioteca')
    if len(m.cells)<(m.box[2]-m.box[0]+1)*(m.box[3]-m.box[1]+1):return 'deposito' if f==m.base else 'biblioteca'
    if f==m.base:return 'salon' if m is masses[0] else 'cocina'
    return 'dormitorio' if (f-m.base)%2 else 'biblioteca'

def furnish(b,g):
    """Everything again on each build, because a new mass may have opened a wall behind a shelf."""
    levels={g.level(f) for m in g.built for f in range(m.base,m.base+m.floors)}
    for p in [p for p,(_,name) in b.data.items() if name.endswith('_int')]:
        name=b.data.pop(p)[1]
        if p[1] in levels:b.name=name[:-4];b.put(p,'tabla')
    if b.options.get('detail')=='basico' or b.options.get('strict'):return
    kit=pieces(b);top=max(m.base+m.floors for m in g.built);masks=[g.mask(f) for f in range(top)]
    from volumen import AROUND
    for f,mask in enumerate(masks):
        edge={p for p in mask if any((p[0]+i,p[1]+k) not in mask for i,k in AROUND)}
        for m in g.built:
            if not m.base<=f<m.base+m.floors:continue
            use=g.uses.get(m.name) or purpose(m,f,g.built)
            if g.uses.get(m.name) in ('nave','trono') and f>m.base:use='biblioteca'
            # Furniture is the first thing to go when blocks are short.
            if use=='vacio' or len(b.data)>.9*b.max:continue
            room=Room(b,g,m,f,mask,edge)
            if len(room.own)<6:continue
            if use in ('nave','trono'):
                door=next((p for p,lo in g.openings if lo==f),None);room.hall(door,use=='trono')
            area=len(room.own);salt=f*31+g.built.index(m)*7
            for n,name in enumerate(WANT[use]*(1+area//70)):
                if room.used>.3*area:break
                if name=='mesa':room.table()
                else:room.wall(name,kit[name],salt+n)
