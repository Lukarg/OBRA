"""Run-length encoded vertical columns for large selections."""
from functools import lru_cache
from collections import Counter
from math import ceil

@lru_cache(16384)
def runs(raw):
    return tuple((int(top),v) for top,v in (pair.split('=',1) for pair in raw.split(';') if pair))

def read(s,k,default=None):
    if k in s['scan']:return s['scan'][k]
    if not s.get('columns'):return default
    x,y,z=k.split(',');y=int(y)
    if y<s['low']:return default
    for high,v in runs(s['columns'].get(x+','+z,'')):
        if y<=high:return v
    return default

def areas(cells,step):
    """Join equal neighbor tiles into rectangles [x,z,X,Z,...]. Same information, far fewer tokens on flat ground."""
    left=dict(cells);out=[]
    for x,z in sorted(cells):
        if (x,z) not in left:continue
        value=left[x,z];X=x;Z=z
        while left.get((x,Z+step))==value:Z+=step
        while all(left.get((X+step,k))==value for k in range(z,Z+1,step)):X+=step
        for i in range(x,X+1,step):
            for k in range(z,Z+1,step):del left[i,k]
        out.append([x,z,X+step-1,Z+step-1,*value])
    return out

def summary(s,opt):
    from proyecto import index,region
    a,b,c=s['a']
    box=region(s,opt['focus']) if opt.get('focus') else None
    cols=[]
    for key,raw in s['columns'].items():
        x,z=map(int,key.split(','));x-=a;z-=c
        if box and not (box[0]<=x<=box[3] and box[2]<=z<=box[5]):continue
        cols.append((x,z,raw))
    if not cols:raise ValueError('Sin terreno')
    X,_,Z=zip(*((x,0,z) for x,z,_ in cols))
    lo,hi=min(X),max(X);left,right=min(Z),max(Z)
    step=1
    while ceil((hi-lo+1)/step)*ceil((right-left+1)/step)>900:step+=1
    cells={}
    bottom=s['low']-b;top=bottom
    for x,z,raw in cols:
        label='0:0';height=bottom-1;flags=0
        for y,v in runs(raw):
            top=max(top,y-b)
            if v=='0:0':continue
            if v in ('?','error') or v.endswith('!'):flags|=1
            if v.split(':')[0] in ('8','9','10','11'):flags|=2
            height,label=y-b,v
        tile=(lo+(x-lo)//step*step,left+(z-left)//step*step)
        row=cells.setdefault(tile,[height,height,label,flags])
        row[0]=min(row[0],height)
        if height>row[1]:row[1:3]=[height,label]
        row[3]|=flags
    scene=dict(a=[0,0,0],yaw=round(s.get('yaw',0)),mode=s['mode'],bounds=[[lo,hi],[bottom,top],[left,right]],
               terrain=[],design=[],paso=step,superficie=areas(cells,step))
    if s.get('b'):scene['b']=[x-y for x,y in zip(s['b'],s['a'])]
    if s['design'] and opt.get('revision')!='completa':scene.update(indice=index(s),diseno_resumido=True)
    if box:scene['solo']=opt['focus']
    return scene
