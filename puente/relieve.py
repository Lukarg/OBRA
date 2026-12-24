"""Facade relief, one block outside a wall: plinth, pilasters, window trim and cornice. Costs no model tokens."""
from texturas import STAIRS,light,shape

def contrast(b,role):
    """A trim as dark as the wall disappears. Keep the role if it reads, otherwise take the one that reads best."""
    if not b.styled or 'muro' not in b.pal:return role
    wall=light(b.pal['muro'])
    def gap(r):return abs(light(b.pal[r])-wall)
    if gap(role)>=22:return role
    best=max((r for r in ('viga','borde','cimiento') if r in b.pal),key=gap)
    return best if gap(best)>=30 else '98:0' if wall<85 else '5:5'

def roofing(b):
    """Stair ID for roofs. An explicit 'palette techo' always wins."""
    if b.pal.get('techo') and int(b.pal['techo'][0].split(':')[0]) in STAIRS:return int(b.pal['techo'][0].split(':')[0])
    if not b.styled or 'muro' not in b.pal:return b.stair
    wall=light(b.pal['muro'])
    if abs(light([f'{b.stair}:0'])-wall)>=22:return b.stair
    return next((i for i in (164,114,109,156) if abs(light([f'{i}:0'])-wall)>=35),b.stair)

def add(b,x,y,z,X,Y,Z,post,base,stair):
    x,X=sorted((x,X));y,Y=sorted((y,Y));z,Z=sorted((z,Z))
    if stair not in STAIRS or Y-y<3 or max(X-x,Z-z)<2:raise ValueError('relieve requiere una pared de 4 de alto y 3 de largo')
    b.reliefs.append((b.name,(x,y,z,X,Y,Z),post,base,stair))

def auto(b,x,y,z,X,Y,Z):
    if b.styled and Y-y>=3 and max(X-x,Z-z)>=2:add(b,x,y,z,X,Y,Z,contrast(b,'viga'),contrast(b,'cimiento'),b.stair)

def sides(b,box):
    """Wall columns and outward direction. A single plane faces away from the rest of the building."""
    x,_,z,X,_,Z=box
    if x==X or z==Z:
        axis=0 if x==X else 2
        mean=sum(p[axis] for p in b.data)/max(1,len(b.data))
        d=1 if box[axis]>=mean else -1
        if axis:return [([(i,z) for i in range(x,X+1)],0,d)]
        return [([(x,k) for k in range(z,Z+1)],d,0)]
    return [([(i,z) for i in range(x,X+1)],0,-1),([(i,Z) for i in range(x,X+1)],0,1),
            ([(x,k) for k in range(z,Z+1)],-1,0),([(X,k) for k in range(z,Z+1)],1,0)]

def apply(b,allowed=lambda name,p:True,world=True):
    """Runs after every order, so doors and roofs already exist. Only fills free cells next to a finished wall."""
    if b.options.get('strict'):b.reliefs=[]
    for name,box,post,base,stair in b.reliefs:
        b.name=name;y,Y=box[1],box[4]
        for cols,dx,dz in sides(b,box):
            facing={(0,-1):2,(0,1):3,(1,0):1,(-1,0):0}[dx,dz]
            last=len(cols)-1
            bays=max(1,round(last/(5,6,4)[max(0,b.variant)%3]))
            posts={round(n*last/bays) for n in range(bays+1)}
            for t,(i,k) in enumerate(cols):
                wall=[b.data.get((i,j,k),('0:0',))[0] for j in range(y,Y+1)]
                kind=['open' if v=='0:0' else 'glass' if shape(v) in ('glass','pane') else 'solid' if shape(v) in ('cube','log','lamp') else 'other' for v in wall]
                pilaster=t in posts and all(v=='solid' for v in kind)
                for n,v in enumerate(kind):
                    if v!='solid':continue
                    if n==len(kind)-1:mat=f'{stair}:{facing+4}'
                    elif pilaster:mat=base if n<(2 if len(kind)>7 else 1) else post
                    elif kind[n+1]=='glass':mat=f'{stair}:{facing+4}'
                    elif n and kind[n-1]=='glass':mat=f'{stair}:{facing}'
                    elif n==0:mat=f'{stair}:{facing}'
                    else:continue
                    p=(i+dx,y+n,k+dz)
                    if p in b.data or not allowed(name,p) or world and b.old(p)!='0:0':continue
                    if len(b.data)>=b.max:return
                    b.put(p,mat)
