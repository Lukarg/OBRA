"""Sketches: any answer the model can give becomes a building that fits, faces the player and can be walked into."""
import random,time
from collections import Counter
from multiprocessing import get_context
import croquis,etapas,caminar
from arquitectura import STAIRS
from materiales import options,STYLES

def site(half=16,yaw=0,top=48,seed=None,mode='aire'):
    scan={}
    r=random.Random(seed);hills={(r.randint(-half,half),r.randint(-half,half)):r.randint(1,4) for _ in range(12)} if seed else {}
    for x in range(-half,half+1):
        for z in range(-half,half+1):
            h=max((v-abs(x-i)-abs(z-k) for (i,k),v in hills.items()),default=0)
            for y in range(-9,top+1):scan[f'{x},{y},{z}']='1:0' if y<0 else '2:0' if y<=h else '0:0'
    return dict(a=[0,0,0],yaw=yaw,mode=mode,scan=scan,design={},parts={},base={},token='t',world='w',dim=0)
def opts(prompt='casa',variant=0,**k):
    return options(dict(dict(budget=32768,style='auto',detail='detallado',revision='completa',variant=variant,scale=1),**k),prompt)
def blocks(plan):return {tuple(map(int,p.split(','))):v for p,v in plan['blocks'].items() if v!='0:0'}

ROOFS=('dosaguas','cuatroaguas','aguja','almenas','plano');SIDES=tuple(croquis.SIDES)
def sample(n):
    r=random.Random(n);half=r.choice((13,16,24));yaw=r.choice((0,90,180,270,-91,133))
    s=site(half,yaw,seed=n if n%3==0 else None)
    ops=[f'style {r.choice(list(STYLES))}',f'cuerpo casa {r.randint(5,30)} {r.randint(5,30)} {r.randint(1,5)} {r.choice(ROOFS)}'];names=['casa']
    for i in range(r.randint(0,3)):
        other=r.choice(names)
        if r.random()<.5:ops.append(f'cuerpo ala{i} {r.randint(5,14)} {r.randint(5,14)} {r.randint(1,4)} {r.choice(ROOFS)} {r.choice(SIDES)} {other}')
        else:ops.append(f'torre torre{i} {r.choice((7,9,11))} {r.randint(2,6)} {r.choice(ROOFS)} {r.choice(SIDES)} {other}')
        names.append(f'ala{i}' if ops[-1].startswith('cuerpo') else f'torre{i}')
    for op in r.sample(croquis.DETAILS,r.randint(2,7)):
        ops.append(f'{op} {op[:5]} {r.choice(names)} {r.choice(SIDES)} {r.choice((7,12,30))} {r.choice(croquis.TREES)}')
    try:orders,plan=croquis.build(s,ops,opts(variant=n%3,look=n*41))
    except croquis.Full as err:return str(err)
    except Exception as err:return f'{type(err).__name__} {err} {err.__cause__} {n} {ops}'
    b=blocks(plan)
    # Without a single jump, from the edge of the site and over the hills.
    cells=caminar.halves(b)
    solid=lambda u,h,w:(u,h,w) in cells or s['scan'].get(f'{u>>1},{h>>1},{w>>1}','2:0' if h<2 else '0:0')!='0:0'
    m=2*half+3;seen={(u>>1,h>>1,w>>1) for u,h,w in caminar.reach(solid,[(u,2,w) for u in range(-m,m+1) for w in (-m,m)]+[(w,2,u) for u in range(-m,m+1) for w in (-m,m)],lambda u,w:abs(u)<=m and abs(w)<=m,lambda u,h,w:s['scan'].get(f'{u>>1},{h-1>>1},{w>>1}')=='2:0')}
    door=next(o.split() for o in orders if o.startswith('entrada'))
    m=next(o.split() for o in orders if o.startswith('volumen '+door[2]))
    x,y,z,X,Z=map(int,m[2:7])
    if not any((i,y+1,k) in seen for i in range(x+1,X) for k in range(z+1,Z)):return f'no se entra {n} {yaw} {ops}'
    return 'ok'
if __name__=='__main__':
    with get_context('fork').Pool(4) as pool:done=Counter(pool.map(sample,range(240),10))
    assert done['ok']>=228,done

    # The front looks at the player, whichever way they face.
    for yaw,side in ((0,'n'),(90,'e'),(180,'s'),(-90,'o')):
        orders,_=croquis.build(site(yaw=yaw),['cuerpo casa 11 9 2 dosaguas'],opts());assert f'entrada puerta casa {side}' in orders
    # Swapped arguments, unknown words and invalid names are understood.
    a,_=croquis.build(site(),['cuerpo casa 11 9 2 dosaguas','cuerpo ala 7 7 1 dosaguas e casa'],opts())
    b,_=croquis.build(site(),['cuerpo casa 11 9 2 dosaguas','cuerpo ala 7 7 1 casa lado e dosaguas','dragon x 1 2'],opts());assert a==b
    croquis.build(site(),['cuerpo 1 11 9 2 plano','torre 2 7 3 aguja ne 1','chimenea 3 1'],opts())
    # The roof as a bare number, like the guide names it. A made up material only loses its line.
    a,_=croquis.build(site(),['palette techo 164:0','cuerpo casa 11 9 2 dosaguas'],opts());assert 'palette techo 164:0' in a
    b,_=croquis.build(site(),['palette techo 164','palette muro 999:3','cuerpo casa 11 9 2 dosaguas'],opts());assert a==b
    # Two towers on one corner end up on two.
    o,_=croquis.build(site(24),['cuerpo casa 15 15 2 almenas','torre a 7 3 aguja no casa','torre b 7 3 aguja no casa'],opts())
    at=[c.split()[2:5] for c in o if c.startswith('torreon')];assert len(at)==2 and at[0]!=at[1]
    # A pillar in the way moves the building. Too much building for the budget shrinks it.
    s=site()
    for y in range(1,13):s['scan'][f'0,{y},0']='1:0'
    _,p=croquis.build(s,['cuerpo casa 9 9 2 plano'],opts());assert '0,1,0' not in p['blocks']
    _,p=croquis.build(site(24),['cuerpo casa 40 40 6 almenas'],opts(budget=2048));assert len(p['blocks'])<=2048
    for bad in (['completo'],[],['camino a'],'casa',['cuerpo casa']):
        try:croquis.build(site(),bad,opts())
        except croquis.Full:pass
        else:raise AssertionError(bad)

    # In the pipeline: one short query, or a second one only for what is missing, or the full guide.
    from tempfile import TemporaryDirectory
    from pathlib import Path
    from unittest.mock import patch
    sketch=['style bosque','cuerpo casa 11 9 2 dosaguas']
    def run(answers,**k):
        calls=[]
        def infer(s,prompt,model,photo,opt,stage):
            calls.append(stage);return answers[len(calls)-1]
        with TemporaryDirectory() as tmp,patch.object(etapas,'JOBS',Path(tmp)):
            req=dict(site=site(),options=dict(budget=8192,**k),prompt='casa');plan=etapas.run(req,infer,lambda:None)
            again=etapas.run(dict(req,resume=True),None,lambda:None);assert again['blocks']==plan['blocks']
        return calls,plan
    calls,_=run([dict(ops=sketch,falta='')]);assert len(calls)==1 and calls[0]['croquis']
    more=dict(ops=['box estatua 13 1 13 13 4 13 1:6'],done=True,next='')
    calls,p=run([dict(ops=sketch,falta='una estatua'),more])
    assert len(calls)==2 and 'estatua' in calls[1]['continuacion'] and any(o.startswith('volumen') for o in calls[1]['anteriores']) and '13,4,13' in p['blocks']
    calls,p=run([dict(ops=['completo'],falta=''),more]);assert len(calls)==2 and calls[1]['numero']==1 and len(p['blocks'])==4
    # Maximum quality starts from the same sketch and asks apart for what is only this building's.
    calls,p=run([dict(ops=sketch,falta=''),more],quality='maxima');assert len(calls)==2 and calls[0]['croquis'] and 'detalle' in calls[1]['continuacion'] and '13,4,13' in p['blocks']
    # A change on a finished building keeps its palette and its facade.
    with TemporaryDirectory() as tmp,patch.object(etapas,'JOBS',Path(tmp)):
        seen=[]
        def infer(s,prompt,model,photo,opt,stage):seen.append(opt);return dict(ops=['style gotico','cuerpo casa 11 9 2 dosaguas'],falta='') if stage.get('croquis') else more
        s=site();one=etapas.run(dict(site=s,options=dict(budget=8192),prompt='casa'),infer,lambda:None)
        built=dict(s,design=one['blocks'],parts=one['parts'],scan={**s['scan'],**one['blocks']},base={k:s['scan'][k] for k in one['blocks']})
        etapas.run(dict(site=built,options=dict(budget=8192),prompt='agregale una estatua'),infer,lambda:None)
        assert len(seen)==2 and seen[1]['theme']=='gotico' and all(seen[0][k]==seen[1][k] for k in ('variant','look')),seen
        etapas.run(dict(site=s,options=dict(budget=8192),prompt='casa'),infer,lambda:None);assert seen[2]['look']!=seen[0]['look']
    print('PASS croquis',dict(done))
