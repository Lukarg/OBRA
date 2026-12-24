"""Paletas por función arquitectónica. Los estados son de Java 1.12.2."""
import re

# Weighted, ordered lists. One row per style, one column per architectural role.
ROLES='cimiento muro viga tabla borde losa vidrio baranda luz acento escalera'.split()
STYLES={
 'bosque':'98:0,98:0,4:0,98:1 5:0,5:0,5:0,5:1 17:1 5:1 5:5 126:5 160:4 188:0 89:0 159:12 134',
 'gotico':'98:0,98:0,98:2,1:5 98:0,98:0,98:0,1:5 1:6 5:5 5:5 126:5 160:10 101:0 89:0 251:7 164',
 # Nether brick only belongs where the request asks for hell.
 'infernal':'112:0,112:0,87:0 112:0,112:0,112:0,215:0 98:0 5:5 215:0 44:6 160:14 113:0 89:0 213:0 109',
 'moderno':'1:6,1:6,1:5 251:0,251:0,251:0,155:0 251:7 5:2 155:0 44:7 160:3 102:0 169:0 251:9 156',
 'desierto':'24:2,24:2,24:0 24:0,24:0,24:2,159:0 179:2 5:4 179:0 182:0 160:9 192:0 89:0 159:1 180',
 'marino':'168:2,168:2,168:1 168:0,168:0,168:1 155:2 5:2 201:0 205:0 160:3 102:0 169:0 168:2 203',
 'oriental':'98:0,98:0,1:5 155:0,155:0,159:0 17:1 5:5 5:5 126:5 160:0 191:0 89:0 251:14 164',
 'industrial':'1:5,1:5,1:6 45:0,45:0,45:0,1:1 251:15 5:5 1:6 44:5 160:8 101:0 169:0 251:4 109'}
def choose(prompt):
    for style,pat in [('infernal','infern|infierno|nether|demon|diab'),('moderno','modern|minimal|futur|laboratorio|espacial'),('gotico','gótic|gotic|oscuro|catedral|castillo'),('marino','marin|océan|ocean|acuát|atlant'),('oriental','japon|pagoda|oriental|asiát'),('industrial','industr|fábrica|steampunk|deposito'),('desierto','desiert|árabe|egip|arenisca')]:
        if re.search(pat,prompt.lower()):return style
    return 'bosque'

def init(b,style):
    b.style=style
    for role,states in zip(ROLES,STYLES[style].split()):
        if role=='escalera':b.stair=int(states)
        else:b.pal[role]=states.split(',')

    if b.variant>=0:
        from taller import configure
        configure(b)

def perimeter(x,z,u,w):
    for i in range(x,u+1):
        yield i,z
        if w!=z:yield i,w
    for k in range(z+1,w):
        yield x,k
        if u!=x:yield u,k

def facade(b,x,y,z,u,h,w,windows=True):
    """Keep all detail within the requested shell. Local axes also work in templates."""
    for i,k in perimeter(x,z,u,w):
        along_x=k in (z,w) and x!=u
        length,pos=(u-x,i-x) if along_x else (w-z,k-z)
        rhythm=(5,6,4)[max(0,b.variant)%3]
        bays=max(1,round(length/rhythm))
        # Evenly distributed timber posts, with a distinct center in each bay.
        bay=min(bays-1,pos*bays//max(1,length))
        lo=round(bay*length/bays);hi=round((bay+1)*length/bays)
        post=pos in (0,length,lo,hi)
        if length and round(round(pos*bays/length)*length/bays)==pos:post=True
        center=abs(2*pos-lo-hi)
        for j in range(y,h+1):
            a=j-y
            if j==y:mat='cimiento'
            elif post:mat='viga'
            elif j==h:mat='borde'
            elif b.variant==1 and a==1:mat='cimiento'
            elif b.variant==1 and a%5 in (2,3,4) and center<=1:mat='vidrio'
            elif b.variant==2 and a%5==4:mat='acento'
            elif b.variant==2 and a%5 in (2,3):mat='vidrio'
            elif a%5==0:mat='tabla'
            elif windows and hi-lo>=4 and center<=2 and a%5 in (2,3):mat='vidrio'
            elif windows and hi-lo>=4 and center<=2 and a%5==1:mat='acento'
            elif windows and hi-lo>=4 and center<=1 and a%5==4:mat='luz'
            else:mat='muro'
            b.put((i,j,k),mat)

def decorate_bridge(b,p,j,n,edge):
    x,y,z=p
    b.put(p,'borde' if edge else 'tabla')
    if edge:
        b.put((x,y+1,z),'baranda' if j%5 and j!=n else 'acento')
        if j%5==0 or j==n:b.put((x,y+2,z),'luz')

def options(opt,prompt):
    opt=opt.copy()
    mode=opt.get('style','auto')
    opt['styled']=mode!='libre' and opt.get('detail')!='basico' and not re.search(
        r'\b(solo|sólo|únicamente|unicamente|exclusivamente|monocrom\w*|sin ventanas|sin adornos)\b',prompt.lower())
    opt['theme']=mode if mode in STYLES else choose(prompt)
    return opt

def portico(b,x,y,z,side,width,depth,height):
    """Door on the centerline. Posts, projected beam, upper slab canopy, stair brackets."""
    if width not in (5,7,9,11,13,15) or not 2<=depth<=6 or not 4<=height<=10:raise ValueError()
    dx,dz={'n':(0,-1),'s':(0,1),'e':(1,0),'o':(-1,0)}[side]
    facing={'n':2,'s':3,'e':1,'o':0}[side]
    r=width//2
    def setblock(i,j,k,v):
        b.put((x+i*dz+k*dx,y+j,z-i*dx+k*dz),v)
    for i in range(-r,r+1):
        for k in range(1,depth+1):
            setblock(i,height-1,k,'losa')
            if k==depth:setblock(i,height-2,k,'borde' if abs(i)<r-1 else 'acento')
    for i in (-r+1,r-1):
        for j in range(height-2):
            setblock(i,j,depth,'cimiento' if j==0 else 'viga')
        setblock(i,height-3,depth-1,f'{b.stair}:{facing+4}')
    setblock(0,max(3,height-2),1,'luz')
    for i in (-1,0,1):
        for j in range(3):setblock(i,j,0,'cut')

def porch(b,x,y,z,side,r,depth):
    """Low gable over the door, posts at the corners and a lamp under the beam."""
    dx,dz={'n':(0,-1),'s':(0,1),'e':(1,0),'o':(-1,0)}[side]
    def put(i,j,k,v):b.put((x+i*dz+k*dx,y+j,z-i*dx+k*dz),v)
    # Stairs climb towards the middle, whichever way the door looks.
    climb={(1,0):0,(-1,0):1,(0,1):2,(0,-1):3}
    for k in range(1,depth+2):
        for s in (-1,1):
            way=climb[-s*dz,s*dx]
            put(s*r,2,k,f'{b.stair}:{way}');put(s*(r-1),3,k,f'{b.stair}:{way}')
            if k<=depth:put(s*(r-1),2,k,f'{b.stair}:{(way^1)+4}')
        for i in range(2-r,r-1):put(i,3,k,'borde')
    for s in (-1,1):
        for j in range(2):put(s*r,j,depth,'cimiento' if j==0 else 'viga')
    put(0,3,depth,'luz')
    for i in (-1,0,1):
        for j in range(3):put(i,j,0,'cut')

def cabinet(b,args):
    x,y,z,width=map(int,args[:4]);axis=args[4]
    if not 1<=width<=12 or axis not in ('x','z'):raise ValueError()
    for i in range(width):
        a=x+i*(axis=='x');c=z+i*(axis=='z')
        b.put((a,y,c),'tabla')
        b.put((a,y+1,c),'losa')
        b.put((a+(axis=='z'),y,c+(axis=='x')),'96:7' if axis=='z' else '96:5')

def district(b,args):
    """Generate occupiable lots with setbacks, varied massing, rooflines, stairs and balconies."""
    from taller import hip
    x,y,z,nx,nz,width,depth,levels=map(int,args)
    if not (1<=nx<=16 and 1<=nz<=16 and nx*nz<=100 and 9<=width<=31 and 9<=depth<=31 and 1<=levels and levels*5<256):raise ValueError()
    from texturas import cell
    from taller import configure
    name,variant=b.name,b.variant
    pal,stair=b.pal,b.stair
    if len(name)>14:raise ValueError('Nombre de barrio demasiado largo')
    for j in range(nz):
        for i in range(nx):
            b.name=f'{name}_{i}_{j}'
            seed=int(cell(i+x,17+max(0,variant),z+j)*1000003)
            b.variant=seed%3
            b.pal=pal.copy();b.stair=stair
            configure(b)
            if b.style in ('gotico','infernal'):
                b.stair=(109,114 if b.style=='infernal' else 134,164,67)[seed//13%4]
                b.pal['borde']=[('215:0','5:5','168:2','112:0')[seed//17%4]]
                b.pal['viga']=[('17:1','162:1','1:6')[seed//31%3]]
                b.pal['vidrio']=[('160:4','160:9','160:10')[seed//41%3]]
            roof=seed//7%4
            x1=x+i*(width+6);z1=z+j*(depth+6)
            X=x1+width-1;Z=z1+depth-1
            X-=min(width-9,seed//23%3)
            Z-=min(depth-9,seed//29%3)
            z1+=min(Z-z1-8,seed//61%3)
            floors=max(1,levels-int(seed%5==2))
            mid=(x1+X)//2
            for level in range(floors):
                h=y+level*5
                for u in range(x1,X+1):
                    for v in range(z1,Z+1):
                        b.put((u,h,v),'borde' if u in (x1,X) or v in (z1,Z) else 'tabla')
                facade(b,x1,h+1,z1,X,h+5,Z)
                for u in (x1,X):
                    for v in range(h,h+5):b.put((u,v,z1-1),'viga')
                for u in range(mid-1,mid+2):
                    for v in range(h+1,h+4):b.put((u,v,z1),'cut')
                    b.put((u,h+4,z1-1),f'{b.stair}:7')
                if level:
                    for u in range(mid-2,mid+3):
                        for v in (z1-1,z1-2):b.put((u,h,v),'tabla')
                        b.put((u,h+1,z1-2),'baranda')
                    for k in (mid-2,mid+2):b.put((k,h+1,z1-1),'baranda')
                    for k in range(3,6):b.put((x1+1,h,z1+k),'cut')
                if level+1<floors:
                    for k in range(5):b.put((x1+1,h+1+k,z1+1+k),f'{b.stair}:2')
                b.put((X-1,h+2,Z-1),'luz')
                b.put((X-1,h+1,Z-1),'47:0')
                for u in range(x1+1,X):
                    if (u-x1)%4==2:b.put((u,h+2,z1-1),'losa')
                # Sills and projected ribs on the sides and rear, not just the front.
                for side,dx in ((x1,-1),(X,1)):
                    for t in range(z1+2,Z-1,4):
                        for r in range(1,5):b.put((side+dx,h+r,t),'viga')
                        for k in (t-1,t+1):b.put((side+dx,h+1,k),'losa')
                for u in range(x1+1,X):
                    b.put((u,h+4,Z+1),'losa' if (u-x1)%4 else 'viga')
                if level==0:
                    for u in (mid-2,mid+2):
                        b.put((u,y+1,z1-1),'cimiento')
                        for r in (2,3):b.put((u,y+r,z1-1),'viga')
                        b.put((u,y+4,z1-1),'luz')
            h=y+floors*5+1
            if roof==0:hip(b,x1-1,h,z1-1,X+1,Z+1)
            elif roof==1:
                b.command(f'roof {b.name} {x1-1} {h} {z1-1} {X+1} {Z+1} x escalera losa')
            elif roof==2:
                b.command(f'roof {b.name} {x1-1} {h} {z1-1} {X+1} {Z+1} z escalera losa')
            else:
                for u in range(x1-1,X+2):
                    for v in range(z1-1,Z+2):b.put((u,h,v),'losa')
                for u,v in perimeter(x1,z1,X,Z):b.put((u,h+1,v),'baranda')
            if roof!=3:
                for r in range(h-1,h+6):
                    b.put((X-1,r,Z-2),'45:0' if r<h+5 else '44:5')
            else:
                # Recessed rooftop pavilion, with overhang.
                facade(b,x1+2,h+1,z1+2,X-2,h+4,Z-2)
                hip(b,x1+1,h+5,z1+1,X-1,Z-1)
            for k in range(1,4):
                for u in range(mid-1,mid+2):b.put((u,y,z1-k),'cimiento')
    b.name=name;b.variant=variant;b.pal=pal;b.stair=stair
