"""Buildings from declared masses. The model says what and where, this decides every wall, window, floor and roof.

Two rules keep a building coherent (Müller et al. 2006). Snap lines: every mass shares floor levels and bays.
Occlusion: nothing is placed where two masses meet. All pending masses are built together, never one by one."""
import interior
from relieve import contrast,roofing
from texturas import light

POINTED=('gotico','infernal')
# No gables, dormers or shutters.
FLAT=('moderno','industrial','desierto')
ROOFS=('dosaguasx','dosaguasz','cuatroaguas','aguja','almenas','plano')
FULL={53:'5:0',134:'5:1',135:'5:2',136:'5:3',163:'5:4',164:'5:5',67:'4:0',108:'45:0',109:'98:0',114:'112:0',
      128:'24:0',156:'155:0',180:'179:0',203:'201:0'}
SIDES={'n':(0,-1),'s':(0,1),'e':(1,0),'o':(-1,0)}
FACING={(0,-1):2,(0,1):3,(1,0):1,(-1,0):0}
AROUND=[(-1,-1),(0,-1),(1,-1),(1,0),(1,1),(0,1),(-1,1),(-1,0)]

WINDOWS=('plain','mullion','arch','narrow')
WALLS=('plain','base','upper')
GABLES=('plain','timber','planks')
SILLS=('stairs','leaves')
POSTS=('all','corners')
DORMERS=('many','one')

def features(look):
    """One number, stored with the job, picks a facade. Resuming or adding a wing keeps it. None is the plain one."""
    if look is None:return 0,'plain','plain','plain','stairs','all','many'
    out=[]
    for options in ((0,-1,1),WINDOWS,WALLS,GABLES,SILLS,POSTS,DORMERS):look,i=divmod(look,len(options));out.append(options[i])
    return out

class Mass:
    def __init__(self,name,cells,box,base,floors,roof):
        self.name,self.cells,self.box,self.base,self.floors,self.roof=name,cells,box,base,floors,roof

class Grid:
    """Shared by the whole building, also by masses added in later stages."""
    def __init__(self,style,look=None):
        step,self.window,self.wall,self.gable,self.sill,self.posts,self.dormers=features(look)
        self.zero=None;self.height=6 if style in POINTED else 5;self.bay=(5 if style in POINTED else 6)+(max(0,step) if style in POINTED else step)
        self.pending=[];self.built=[];self.doors=[];self.entered=False
        self.shafts=[];self.openings=[];self.uses={};self.stale=False
    def level(self,f):return self.zero+f*self.height
    def mask(self,f):
        out={}
        for m in self.built+self.pending:
            if m.base<=f<m.base+m.floors:
                for p in m.cells:out.setdefault(p,m)
        return out

def number(v):
    n=int(v)
    if abs(n)>512:raise ValueError('Coordenada excesiva')
    return n

def command(b,op,a):
    g=b.grid
    if op=='ritmo':
        h,w=map(number,a)
        if g.zero is not None or not (4<=h<=8 and 3<=w<=9):raise ValueError('ritmo va antes del primer volumen, piso 4..8 y vano 3..9')
        g.height,g.bay=h,w;return
    if op=='interior':
        from interior import USES
        name=b.name;use=a[0]
        if use not in USES or name not in [m.name for m in g.pending+g.built]:raise ValueError('interior requiere un volumen ya declarado y '+', '.join(USES))
        g.uses[name]=use;g.stale=True;return
    if op=='entrada':
        name,side=a
        if side not in SIDES or name not in [m.name for m in g.pending+g.built]:raise ValueError('entrada requiere un volumen ya declarado y lado n, s, e u o')
        g.doors.append((b.name,name,side));return
    # Models often leave the height out. The count tells, and the ground is the only sensible answer.
    if len(a)==(6 if op=='volumen' else 5):a=[a[0],g.zero if g.zero is not None else 1,*a[1:]]
    if op=='volumen':
        x,y,z,X,Z,floors=map(number,a[:6]);roof,=a[6:]
        x,X=sorted((x,X));z,Z=sorted((z,Z))
        if min(X-x,Z-z)<4 or max(X-x,Z-z)>96:raise ValueError('volumen requiere lados de 5 a 97')
        cells={(i,k) for i in range(x,X+1) for k in range(z,Z+1)}
    else:
        cx,y,cz,r,floors=map(number,a[:5]);roof,=a[5:]
        if not 2<=r<=20:raise ValueError('torreon requiere radio 2..20')
        x,z,X,Z=cx-r,cz-r,cx+r,cz+r
        cells={(cx+i,cz+k) for i in range(-r,r+1) for k in range(-r,r+1) if i*i+k*k<=(r+.35)**2}
        if roof.startswith('dosaguas'):roof='aguja'
    if roof not in ROOFS or not 1<=floors<=24:raise ValueError('techo '+', '.join(ROOFS)+' y pisos 1..24')
    if g.zero is None:g.zero=y
    # Snap the base to the shared floor levels. A mass one block off is what makes a building look broken.
    base=round((y-g.zero)/g.height)
    if base<0:raise ValueError('El primer volumen tiene que ser el más bajo')
    g.pending.append(Mass(b.name,cells,(x,z,X,Z),base,floors,roof))

def along_side(i,x,X):return i in (x,X)

def fence(b,a):
    """Curtain wall with merlons, corner turrets and a gate at the given border cell."""
    x,y,z,X,Z,gx,gz=map(number,a);trim=contrast(b,'borde')
    if X-x<8 or Z-z<8:raise ValueError('cerco requiere lados de 9 o más')
    ring=[(i,k) for i in range(x,X+1) for k in range(z,Z+1) if i in (x,X) or k in (z,Z)]
    along=0 if gz in (z,Z) else 1
    for i,k in ring:
        off=abs((i,k)[along]-(gx,gz)[along]) if (i,k)[1-along]==(gx,gz)[1-along] else 99
        if off<=1:
            b.put((i,y+4,k),trim);b.put((i,y+5,k),'muro');continue
        tall=6 if off in (2,3) else 4
        for j in range(tall):b.put((i,y+j,k),'cimiento' if j==0 else trim if j==tall-1 else 'muro')
        if off in (2,) or tall==4 and (i+k)%2:b.put((i,y+tall,k),'muro' if tall==4 else 'luz')
    # Buttresses outside, so a long wall is not a blank strip.
    for i,k in ring:
        d=(-1 if i==x else 1,0) if along_side(i,x,X) else (0,-1 if k==z else 1)
        off=abs(i-gx) if d[1] else abs(k-gz)
        if (i-x if d[1] else k-z)%5 or i in (x,x+1,X-1,X) and k in (z,z+1,Z-1,Z) or off<5:continue
        for j in range(4):
            p=(i+d[0],y+j,k+d[1])
            if p not in b.data and b.old(p)=='0:0':b.put(p,'cimiento' if j<3 else f'{b.stair if b.styled else 109}:{FACING[d]^1}')
    for i in (x,X-2):
        for k in (z,Z-2):
            for u in range(3):
                for w in range(3):
                    for j in range(7):b.put((i+u,y+j,k+w),'cimiento' if j==0 else trim if j==6 else 'muro')
                    if (u+w)%2==0 and (u,w)!=(1,1):b.put((i+u,y+7,k+w),'muro')

def bays(length,lines,width):
    """Post positions 0..length. Corners of touching masses split the run, then an odd count keeps a center bay if it fits."""
    marks=[0]
    for m in sorted(lines):
        if m-marks[-1]>=3 and length-m>=3:marks.append(m)
    marks.append(length);posts=set(marks)
    for a,c in zip(marks,marks[1:]):
        n=max(1,round((c-a)/width))
        if n%2==0:n=next((k for k in (n-1,n+1) if 4<=(c-a)/k<=width*1.6),n)
        for i in range(n+1):posts.add(a+round(i*(c-a)/n))
    return sorted(posts)

def runs(mask,edge):
    """Straight stretches of outer wall, as (cells, outward)."""
    out=[]
    for d in SIDES.values():
        along=(1,0) if d[1] else (0,1)
        flat={p for p in edge if (p[0]+d[0],p[1]+d[1]) not in mask}
        for p in sorted(flat):
            if (p[0]-along[0],p[1]-along[1]) in flat:continue
            line=[p]
            while (line[-1][0]+along[0],line[-1][1]+along[1]) in flat:line.append((line[-1][0]+along[0],line[-1][1]+along[1]))
            out.append((line,d))
    return out

def window(style,n,height,shape='plain'):
    """(width, first row, last row) of the glass in a bay with n free cells."""
    if n<1:return 0,0,0
    if style=='moderno':return n,2 if shape=='arch' else 1,height-2
    if shape=='narrow':return 1 if n%2 else 2,2,height-2 if style in POINTED else 3
    # An even bay has no middle for a post, so it gets a picture window.
    if shape=='mullion' and n%2==0 and n>=4:return 4,2,3
    if style in POINTED:return (1 if n%2 else 2),2,height-2
    return min(n,3 if n%2 else 2),2,3

def build(b):
    g=b.grid
    if not g.pending:
        if g.stale and g.built:
            name=b.name;interior.furnish(b,g);b.name=name;g.stale=False
        return
    name=b.name;H=g.height;fresh=list(g.pending);old={id(m) for m in g.built}
    # Reuse the contrast pick for every trim, so the whole building has a single accent.
    post=contrast(b,'viga');trim='borde' if b.style=='moderno' else contrast(b,'borde');stair=roofing(b)
    top=max(m.base+m.floors for m in fresh)
    masks=[g.mask(f) for f in range(top+1)]
    everything=g.built+g.pending
    def fill(m,f):
        # The ground floor or the ones above it in a second material. A single floor has nothing to tell apart.
        if g.wall=='base' and f==m.base==0 and m.floors>1:return 'cimiento'
        return 'tabla' if g.wall=='upper' and f>0 else 'muro'
    def inside(x,y,z):
        f=(y-g.zero)//H
        return 0<=f<len(masks) and (x,z) in masks[f]
    def free(p):
        return p not in b.data and not inside(*p) and b.old(p)=='0:0'
    def put(m,p,v,suffix=''):
        # An eave one block past the captured area is trimmed, a wall there is an error.
        if suffix and p[0:3:2] not in m.cells and b.old(p) is None:return
        b.name=m.name[:20-len(suffix)]+suffix;b.put(p,v)
    edges=[]
    for f,mask in enumerate(masks):
        edges.append({p for p in mask if any((p[0]+i,p[1]+k) not in mask for i,k in AROUND)})
    # Shell: floor slabs, walls and posts.
    openings=[];relief=[]
    for f,mask in enumerate(masks[:top]):
        y=g.level(f);edge=edges[f]
        for p,m in mask.items():
            if id(m) in old:continue
            x,z=p
            outer=p in edge
            put(m,(x,y,z),('cimiento' if f==0 else trim) if outer else 'tabla')
            if outer:
                for j in range(1,H):put(m,(x,y+j,z),fill(m,f))
            else:
                for j in range(1,H):b.data.pop((x,y+j,z),None)
        for line,d in runs(mask,edge):
            m=mask[line[0]] if len(line)<3 else mask[line[len(line)//2]]
            if id(m) in old:continue
            axis=0 if d[1] else 1;start=line[0][axis];last=len(line)-1
            if last<2:
                # Curved or tiny faces: one slit, only where the wall is a face and not a corner.
                if last==0 and len(m.cells)<3 or f==0:continue
                mid=line[last//2] if last in (0,2) else None
                if mid and mid[axis]==(m.box[axis]+m.box[axis+2])/2:openings.append((m,[mid],d,y,2,min(H-2,4)))
                continue
            touching=set()
            for o in everything:
                lo,hi=o.box[axis],o.box[axis+2];wall=line[0][1-axis];a,c=o.box[1-axis],o.box[3-axis]
                if a-1<=wall<=c+1:touching|={lo-start,hi-start}
            posts=bays(last,[t for t in touching if 0<t<last],g.bay)
            curved=len(m.cells)<(m.box[2]-m.box[0]+1)*(m.box[3]-m.box[1]+1)
            for t in posts:
                if g.posts=='corners' and t not in (0,last):continue
                x,z=line[t]
                if not curved:
                    for j in range(1,H):put(m,(x,y+j,z),post)
                    if b.style!='moderno':relief.append((m,'post',(x,y,z),d,f))
            for a,c in zip(posts,posts[1:]):
                n=c-a-1;wide,first,end=window(b.style,n,H,g.window)
                if not wide:continue
                lead=a+1+(n-wide)//2
                openings.append((m,line[lead:lead+wide],d,y,first,end))
            if f==0 and not curved:relief.append((m,'base',line,d,y))
    # Roofs, clipped by any taller mass and by the attic of a higher roof.
    slabs={}
    def rise(m,x,z,over=1):
        x0,z0,X,Z=m.box
        if m.roof=='dosaguasx':return min(z-z0,Z-z)+over
        if m.roof=='dosaguasz':return min(x-x0,X-x)+over
        return min(x-x0,X-x,z-z0,Z-z)+over
    def hidden(m,x,y,z):
        if inside(x,y,z):return True
        for o in everything:
            # An eave never hangs over somebody else's terrace.
            if o is not m and (x,z) in o.cells and (x,z) not in m.cells and o.roof in ('almenas','plano') and y>=g.level(o.base+o.floors):return True
            if o is not m and (x,z) in o.cells and o.roof in ROOFS[:3] and m.roof in ROOFS[:3]:
                t=g.level(o.base+o.floors);r=t+rise(o,x,z)
                if t<=y<r or y==r and everything.index(o)<everything.index(m):return True
        return False
    for m in fresh:
        y=g.level(m.base+m.floors);x0,z0,X,Z=m.box
        over=masks[m.base+m.floors] if m.base+m.floors<len(masks) else {}
        ring={p for p in m.cells if any((p[0]+i,p[1]+k) not in m.cells for i,k in AROUND)}
        for x,z in m.cells:
            if (x,z) not in over:put(m,(x,y,z),trim if (x,z) in ring else 'tabla')
        if m.roof in ('almenas','plano'):
            # Terraces at the same height share one parapet around both.
            joint={p for o in everything if o.roof in ('almenas','plano') and o.base+o.floors==m.base+m.floors for p in o.cells}
            for x,z in ring:
                if (x,z) in over or all((x+i,z+k) in joint for i,k in AROUND):continue
                put(m,(x,y+1,z),trim if m.roof=='plano' else 'muro','_techo')
                if m.roof=='almenas' and ((x+z-x0-z0)%2==0):put(m,(x,y+2,z),'muro','_techo')
            if m.roof=='almenas':
                for x,z in m.cells:
                    for i,k in SIDES.values():
                        q=(x+i,y,z+k)
                        if (x+i,z+k) not in m.cells and free(q):put(m,q,f'{stair}:{FACING[i,k]+4}','_techo')
            continue
        if m.roof=='aguja':
            cx,cz=(x0+X)/2,(z0+Z)/2;R=min(X-x0,Z-z0)/2;tall=max(5,round(R*2.6));disc=len(m.cells)<(X-x0+1)*(Z-z0+1)
            for j in range(tall+1):
                r=(R+1)*(1-j/tall)
                for x in range(x0-1,X+2):
                    for z in range(z0-1,Z+2):
                        u,v=abs(x-cx),abs(z-cz);e=(u*u+v*v)**.5 if disc else max(u-(X-x0)/2+R,v-(Z-z0)/2+R)
                        if r-1.1<e<=r+.15 and not hidden(m,x,y+1+j,z):
                            put(m,(x,y+1+j,z),trim if not disc and abs(u-v)<.6 and r>1 or j==0 else FULL.get(stair,'98:0'),'_techo')
            for x in {int(cx),int(cx+.5)}:
                for z in {int(cz),int(cz+.5)}:
                    for j in range(3):put(m,(x,y+tall+1+j,z),trim if j<2 else 'baranda','_techo')
            continue
        gable=m.roof!='cuatroaguas';axis=0 if m.roof=='dosaguasx' else 1
        for x in range(x0-1,X+2):
            for z in range(z0-1,Z+2):
                d=[x-x0+1,X+1-x,z-z0+1,Z+1-z]
                sides=(d[2:] if axis==0 else d[:2]) if gable else d
                r=min(sides);h=y+r
                tip=gable and (x in (x0-1,X+1) if axis==0 else z in (z0-1,Z+1))
                if hidden(m,x,h,z):continue
                k=sides.index(r)+((2 if axis==0 else 0) if gable else 0)
                ridge=sides.count(r)>1 if gable else sides.count(r)>2 or d[0]==d[1]==r or d[2]==d[3]==r
                hipline=not gable and sides.count(r)>1
                put(m,(x,h,z),'losa' if ridge and not tip else trim if tip or hipline else f'{stair}:{k}','_techo')
                if r==0 and free((x,h-1,z)) and not tip:put(m,(x,h-1,z),f'{stair}:{(k^1)+4}','_techo')
                if gable and (x in (x0,X) if axis==0 else z in (z0,Z)):
                    for j in range(y+1,h):
                        if hidden(m,x,j,z):continue
                        timber=g.gable=='timber' and (ridge or j==y+2)
                        put(m,(x,j,z),post if j==h-1 else 'vidrio' if ridge and y+1<j<h-2 and not timber else trim if timber else 'tabla' if g.gable=='planks' else 'muro')
    if b.style not in FLAT and b.options.get('detail')!='basico':
        for m in fresh:
            if m.roof in ROOFS[:2]:dormers(b,g,m,put,hidden,post,stair)
    # Windows last, once every roof exists. A blocked window becomes wall.
    glazed=[]
    for m,cells,d,y,first,end in openings:
        front=[(x+d[0]*s,y+j,z+d[1]*s) for x,z in cells for j in range(first,end+1) for s in (1,2)]
        if any(p in b.data or inside(*p) or b.old(p) not in ('0:0',None) for p in front):continue
        for x,z in cells:
            for j in range(first,end+1):put(m,(x,y+j,z),'vidrio')
        wide=len(cells)
        if g.window=='mullion' and wide>2 and wide!=4:
            for x,z in cells[wide//2:wide//2+1] if wide<6 else cells[2:-1:3]:
                for j in range(first,end+1):put(m,(x,y+j,z),post)
        if g.window=='arch' and wide in (2,3) and b.style not in FLAT:
            for (x,z),low in ((cells[0],True),(cells[-1],False)):
                put(m,(x,y+end,z),f"{stair}:{((1 if low else 0) if d[1] else 3 if low else 2)+4}")
        glazed.append((m,cells,d,y,first,end))
    core(b,g,fresh,masks,edges,put)
    if b.options.get('detail')!='basico':
        for m,kind,at,d,f in relief:
            if kind=='post':
                x,y,z=at
                for j in range(H):
                    p=(x+d[0],y+j,z+d[1])
                    if free(p):put(m,p,'cimiento' if f==0 and j<1 else post)
        # Only a sill. With a lintel too, trim covers more of the bay than the wall does.
        for m,cells,d,y,first,end in glazed if b.style!='moderno' else ():
            for x,z in cells:
                p=(x+d[0],y+first-1,z+d[1])
                if free(p):put(m,p,'18:4' if g.sill=='leaves' and b.style not in (*FLAT,*POINTED) else f'{stair}:{FACING[d]+4}')
        if b.style not in (*FLAT,'gotico','infernal') and abs(light(['5:0'])-light(b.pal['muro']))>=22:
            # Open shutters, flat against the wall.
            for m,cells,d,y,first,end in glazed:
                along=(1,0) if d[1] else (0,1);state=f"96:{ {(0,-1):0,(0,1):1,(-1,0):2,(1,0):3}[d]+4}"
                for (x,z),s in ((cells[0],-1),(cells[-1],1)):
                    q=(x+s*along[0],z+s*along[1])
                    if len(cells)<2 or not all(b.data.get((q[0],y+j,q[1]),('',))[0] in b.pal['muro']+b.pal['tabla'] for j in range(first,end+1)):continue
                    for j in range(first,end+1):
                        p=(q[0]+d[0],y+j,q[1]+d[1])
                        if free(p):put(m,p,state)
        for m,kind,line,d,y in relief:
            if kind=='base':
                for x,z in line:
                    p=(x+d[0],y,z+d[1])
                    if free(p):put(m,p,'cimiento')
    g.built+=g.pending;g.pending=[]
    doors(b,g,masks,edges,fresh)
    interior.furnish(b,g);g.stale=False
    b.name=name

def dormers(b,g,m,put,hidden,post,stair):
    """Small gabled windows on the long slopes. A big plain roof is what makes a house look unfinished."""
    x0,z0,X,Z=m.box;axis=0 if m.roof=='dosaguasx' else 1
    span=(Z-z0 if axis==0 else X-x0)+1;last=X-x0 if axis==0 else Z-z0
    if span<9 or last<8:return
    tall=2 if span>=11 else 1;y=g.level(m.base+m.floors)+2;posts=bays(last,[],g.bay)
    middles=[(a+c)//2 for a,c in zip(posts,posts[1:]) if a+c>=6 and a+c<=2*last-6]
    spots=[]
    for t in [last//2] if g.dormers=='one' else middles[::2] if len(middles)%2 else middles[:1]+middles[-1:]:
        if not spots or t-spots[-1]>=6:spots.append(t)
    for side in (-1,1):
        for t in spots:
            cells=[]
            for s in range(-1,tall+2):
                # s counts inwards from the face, which stands one block inside the wall below.
                def at(i,h):
                    along,deep=t+i,1+s
                    return (x0+along,y+h,(z0+deep if side<0 else Z-deep)) if axis==0 else ((x0+deep if side<0 else X-deep),y+h,z0+along)
                roof=s
                for i in (-2,-1,0,1,2):
                    for h in range(roof+1,tall+3):
                        if h==tall+(2 if abs(i)==0 else 1 if abs(i)==1 else 0):
                            if i:
                                up=(1,0) if axis==0 else (0,1)
                                way={(1,0):0,(-1,0):1,(0,1):2,(0,-1):3}[tuple(-c if i>0 else c for c in up)]
                                cells.append((at(i,h),f'{stair}:{way}'))
                            else:cells.append((at(i,h),'losa'))
                        elif h<=tall and abs(i)==1 and s>=0:cells.append((at(i,h),post if s==0 else 'muro'))
                        elif h==tall+1 and i==0 and s>=0:cells.append((at(i,h),post))
                        elif h<=tall and i==0 and s==0:cells.append((at(i,h),'vidrio'))
            if any(p in b.data or hidden(m,*p) or b.old(p)!='0:0' for p,_ in cells):continue
            for p,v in cells:put(m,p,v,'_techo')

def core(b,g,fresh,masks,edges,put):
    """One spiral stair per mass, in the same place on every floor, and lamps in the ceilings."""
    H=g.height;served=[];taken=set()
    reached={}
    def covered(m):
        """Earlier stairs already let you walk into most of every upper floor of m."""
        rooms=[(f,m.cells-edges[f]) for f in range(max(m.base,1),m.base+m.floors)]
        return all(len(reached.get(f,set())&r)*2>=len(r) for f,r in rooms)
    # Highest first. One stair serves everything it touches, and a battlement needs a way up.
    for m in sorted(fresh,key=lambda m:(-m.base-m.floors,-len(m.cells))):
        for f in range(m.base+1,m.base+m.floors+1):
            y=g.level(f)
            for x,z in m.cells:
                if (x-m.box[0])%5==2 and (z-m.box[1])%5==2 and (x,z) not in taken and (x,z) not in edges[f-1] and b.data.get((x,y,z),('',))[0]!='':
                    put(m,(x,y,z),'luz')
        top=m.base+m.floors+(m.roof=='almenas')
        if top-m.base<2:continue
        if m.roof!='almenas' and any(m.base>=o.base and top<=o.base+o.floors for o in served) and covered(m):continue
        own={p for p in m.cells if all((p[0]+i,p[1]+k) in m.cells for i,k in AROUND)}
        if m.roof=='almenas':
            own-={p for o in g.built+g.pending if o is not m and o.base+o.floors>=top-1 for p in o.cells}
        inner=set(own if m.roof=='almenas' else m.cells)
        for f in range(m.base,m.base+m.floors):inner-=edges[f]
        spots=[(x,z) for x,z in inner if all((x+i,z+k) in inner and (x+i,z+k) not in taken for i,k in AROUND)]
        # Leave a way around earlier stairs. A terrace without room for one stays closed, a floor does not.
        clear=[(x,z) for x,z in spots if not any((x+i,z+k) in taken for i in range(-2,3) for k in range(-2,3))]
        if not clear and m.roof=='almenas' and served and covered(m):continue
        spots=clear or spots
        if not spots:continue
        low,high=g.level(m.base),g.level(top-1)
        rooms=[set(masks[f])-edges[f] if f<m.base+m.floors else own-set(masks[f]) for f in range(m.base,top)]
        rooms=[frozenset(r-taken) for r in rooms]
        seen={}
        def around(p,room):
            """(largest walkable area near the shaft, whether the shaft leaves it in one piece)"""
            at=(p,room)
            if at not in seen:
                near=[(i,k) for i in range(p[0]-8,p[0]+9) for k in range(p[1]-8,p[1]+9) if (i,k) in room and max(abs(i-p[0]),abs(k-p[1]))>1]
                parts=interior.areas(near);seen[at]=max(parts,key=len,default=set()),len(parts)<=1
            return seen[at]
        def exits(x,z,turn):
            """Floors where the spiral lets you out, without a jump, into the room and not into a corner of it."""
            good=0
            for f,room in zip(range(m.base,top),rooms):
                n=g.level(f)-low-1;big,_=around((x,z),room)
                for t in (1,2,3) if f==top-1 else (0,1):
                    i,k=AROUND[(n+t+turn)%8]
                    if any((x+i+u,z+k+v) in big for u,v in SIDES.values()):good+=1;break
            return good
        def away(p):return abs(p[0]-(m.box[0]+m.box[2])/2)+abs(p[1]-(m.box[1]+m.box[3])/2),p
        def whole(p):return sum(around(p,room)[1] for room in rooms)
        spots={p:whole(p) for p in sorted(spots,key=away)[-200:]}
        x,z,turn=max(((*p,t) for p in spots for t in range(8)),
                     key=lambda q:(exits(*q)+spots[q[:2]],away(q[:2]),q))
        steps=AROUND[turn:]+AROUND[:turn]
        g.shafts.append(({(x+i,z+k) for i,k in AROUND}|{(x,z)},m.base,top))
        served.append(m);taken|={(x+i,z+k) for i,k in AROUND}|{(x,z)}
        for f,room in zip(range(m.base,top),rooms):
            n=g.level(f)-low-1;out=set()
            for t in (1,2,3) if f==top-1 else (0,1):
                i,k=steps[(n+t)%8];out|={(x+i+u,z+k+v) for u,v in SIDES.values()}
            for part in interior.areas(room-taken):
                if part&out:reached.setdefault(f,set()).update(part)
        for f in range(m.base+1,top):
            for i,k in AROUND:b.data.pop((x+i,g.level(f),z+k),None)
        for j in range(low+1,high+1):put(m,(x,j,z),'viga')
        for n,j in enumerate(range(low+1,high+1)):
            i,k=steps[n%8];u,v=steps[(n+1)%8]
            facing={(1,0):0,(-1,0):1,(0,1):2,(0,-1):3}[u-i,v-k]
            put(m,(x+i,j,z+k),f'{b.stair}:{facing}')
        # A landing on each floor where the climb goes through it.
        for f in range(m.base+1,top):
            n=g.level(f)-low-1;y=g.level(f)
            for t in range(1,4):
                i,k=steps[(n+t)%8]
                if f==top-1:put(m,(x+i,y,z+k),'tabla')

def doors(b,g,masks,edges,fresh):
    import materiales as matlib
    wanted=[d for d in g.doors if d[1] in {m.name for m in fresh}]
    if not wanted and not g.entered:
        yaw=round(b.s.get('yaw',0)/90)%4
        main=max((m for m in fresh if m.base==0),key=lambda m:len(m.cells),default=None)
        if main:wanted=[('entrada',main.name,'neso'[yaw])]
    for name,owner,side in wanted:
        m=next(m for m in fresh if m.name==owner);d=SIDES[side]
        lines=[l for l,o in runs(masks[m.base],edges[m.base]) if o==d and any(p in m.cells for p in l) and len(l)>=3]
        if not lines:continue
        line=max(lines,key=len);x,z=line[len(line)//2]
        width=7 if len(line)>=15 else 5
        y=g.level(m.base)+1
        for i in range(-(width//2),width//2+1):
            for j in range(-1,5):
                for s in (1,2,3):b.data.pop((x+(i if d[1] else d[0]*s),y+j,z+(i if d[0] else d[1]*s)),None)
        g.openings.append(((x,z),m.base))
        b.name=name
        if b.style in FLAT:matlib.portico(b,x,y,z,side,width,2 if width==5 else 3,4)
        else:matlib.porch(b,x,y,z,side,width//2,2 if width==5 else 3)
        interior.door(b,x,y,z,d,width==7 or b.style in FLAT)
        # A step down, so the threshold is reachable from the ground.
        for i in (-1,0,1):
            for s in range(1,4 if width==7 else 3):
                p=(x+(i if d[1] else d[0]*s),y-1,z+(i if d[0] else d[1]*s))
                if b.old(p)=='0:0':b.put(p,'cimiento')
            # On a slope the flight goes on down to the ground.
            for t in range(24):
                s=(4 if width==7 else 3)+t;p=(x+(i if d[1] else d[0]*s),y-1-t,z+(i if d[0] else d[1]*s))
                if b.old(p)!='0:0':break
                b.put(p,f'{b.stair}:{FACING[d]}')
        g.entered=True
