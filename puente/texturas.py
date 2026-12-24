"""Material selection and continuous voxel shading after geometry compilation."""
from pathlib import Path
from functools import lru_cache
import math
STAIRS={53,67,108,109,114,128,134,135,136,156,163,164,180,203}
@lru_cache(None)
def family(v):
    i,m=map(int,v.split(':'))
    if i in STAIRS or i in (96,107,167,170,183,184,185,186,187,198,202,216) or 235<=i<=250:m=0
    elif i in (17,162):m%=4
    elif i in (44,126,182,205):m%=8
    elif i==155 and m>=2:m=2
    # Mushroom metadata only says which faces show the cap. Pores and stem are the same in both.
    elif i in (99,100):return '100:0' if m==0 else '100:15' if m in (10,15) else f'{i}:14'
    return f'{i}:{m}'

@lru_cache(None)
def colors():
    rows=Path(__file__).with_name('colores.tsv').read_text().splitlines()
    return {key:tuple(bytes.fromhex(rgb)) for key,rgb,_ in (row.split() for row in rows)}

def light(states):
    """Mean lightness 0..255 of a material or a whole palette."""
    known=[colors()[family(v)] for v in states if family(v) in colors()]
    return sum(.3*r+.59*g+.11*b for r,g,b in known)/max(1,len(known))

# Wooden doors by plank data. Two blocks that only exist together, like beds.
DOORS=(64,193,194,195,196,197)
PAIRED=('26:',*(f'{i}:' for i in DOORS))

@lru_cache(None)
def shape(v):
    i=int(v.split(':')[0])
    if i in DOORS:return 'door'
    if i in STAIRS:return 'stairs'
    if i in (44,126,182,205):return 'slab'
    if i in (17,162):return 'log'
    if i in (95,20):return 'glass'
    if i in (102,160,101):return 'pane'
    if i in (85,113,188,189,190,191,192):return 'fence'
    if i in (107,183,184,185,186,187):return 'gate'
    if i in (18,161):return 'leaf'
    if i in (37,38,31):return 'plant'
    if i in (89,169,91):return 'lamp'
    if i in (96,167,139,9,198,3):return str(i)
    return 'cube'

def orient(v,target):
    if family(v)==target:return v
    i,m=map(int,v.split(':'));j,n=map(int,target.split(':'))
    if i in STAIRS and j in STAIRS or shape(v)==shape(target)=='gate':n=m
    if shape(v)==shape(target)=='slab':n|=m&8
    if shape(v)==shape(target)=='log':n|=m&12
    if 235<=i<=250 and 235<=j<=250:n=m
    return f'{j}:{n}'

@lru_cache(32768)
def cell(x,y,z):
    h=(x*73856093 ^ y*19349663 ^ z*83492791)&0xffffffff
    h=((h^(h>>16))*0x45d9f3b)&0xffffffff
    return ((h^(h>>16))&65535)/65535

def noise(x,y,z,size):
    # Interpolated 3D field, continuous at corners and across repeated modules.
    a,u=divmod(x,size);b,v=divmod(y,size);c,w=divmod(z,size)
    u/=size;v/=size;w/=size
    def plane(k):
        return (1-v)*((1-u)*cell(a,b,k)+u*cell(a+1,b,k))+v*((1-u)*cell(a,b+1,k)+u*cell(a+1,b+1,k))
    return (1-w)*plane(c)+w*plane(c+1)

RAMPS={}
for ramp in ('48:0 4:0 1:0 1:5 1:6','98:1 98:2 98:0 98:0 1:6','1:1 1:2 45:0 45:0',
             '24:0 24:0 24:2 121:0','179:0 179:0 179:2 159:1','168:2 168:0 168:1',
             '87:0 112:0 112:0 215:0','251:8 1:3 1:4 155:0 251:0 80:0',
             '5:5 5:1 5:0 5:2','5:3 5:4','251:15 251:7 1:6 251:8'):
    vals=ramp.split()
    for i,val in enumerate(vals):
        # Wear is a change of texture. A jump in lightness reads as a wrong block.
        near=lambda s:[n for n in s if abs(light([n])-light([val]))<=20]
        RAMPS.setdefault(val,near(vals[max(0,i-1):i])+[val]*2+near(vals[i+1:i+2]))

def finish(builder):
    opts=builder.options
    ban=set(opts.get('ban',[])); preferred=set(opts.get('use',[]))-ban
    strict=opts.get('strict',False)
    scale=opts.get('scale',1)
    styled=scale and builder.styled
    if not (styled or ban or preferred or strict):return
    if not (preferred|ban)<=colors().keys() or strict and not preferred:raise ValueError('Paleta incompatible')
    # Existing unchanged blocks remain owned by their previous revision.
    current=builder.s['design']
    choices={}
    for pos,(v,name) in builder.data.items():
        if v=='0:0' or v.startswith(PAIRED) or current and current.get(builder.world(pos))==v:continue
        key=family(v)
        if key not in choices:
            group=shape(key)
            picks=sorted((s for s in preferred if shape(s)==group),key=lambda k:sum(colors()[k]))
            if picks:
                # Preferences dominate ordinary surfaces, leave functional accents intact.
                pool=picks
                if not strict and group=='cube' and key not in ban and key not in picks:
                    pool=[key] if int(key.split(':')[0]) in (47,41,57,152,213) else [key]+picks*2
            elif strict:
                raise ValueError('Paleta incompatible')
            else:
                pool=[s for s in (RAMPS.get(key,[key]) if styled else [key]) if s not in ban]
                if not pool:
                    candidates=[s for s in colors() if s not in ban and shape(s)==group]
                    if not candidates:raise ValueError('Paleta incompatible')
                    pool=[min(candidates,key=lambda s:sum((a-b)**2 for a,b in zip(colors()[key],colors()[s])))]
            choices[key]=pool
        pool=choices[key]
        if len(pool)==1:target=pool[0]
        else:
            x,y,z=pos
            f=noise(x,y,z,4 if scale==1 else 9) if scale else .5
            # Dark, weathered foundations and brighter capstones, with small patches.
            if scale:f=.75*f+.13*cell(x,y,z)+.12*min(1,max(0,y/10))
            target=pool[min(len(pool)-1,int(f*len(pool)))]
        builder.data[pos]=orient(v,target),name

def verify(site,plan,opts):
    banned=set(opts.get('ban',[]))
    strict=opts.get('strict')
    if not banned and not strict:return
    use=set(opts.get('use',[]))
    for k,v in plan['blocks'].items():
        if v=='0:0' or site['design'].get(k)==v:continue
        if family(v) in banned or strict and family(v) not in use:raise ValueError('Paleta incompatible')
