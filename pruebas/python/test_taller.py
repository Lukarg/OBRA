from pathlib import Path
import sys
import subprocess,json,base64
from arquitectura import compile_plan
from paisaje import PLANTS
s=dict(a=[0,0,0],world='test',dim=0,token='test',mode='aire',design={},scan={f'{x},{y},{z}':'0:0' for x in range(-16,17) for z in range(-16,17) for y in range(-10,33)})
o=dict(budget=8192,terrain='ignorar')
footprints=set()
for i in range(4):
    req=dict(site=s,prompt=f'casa de prueba {i}' if i else 'isla de prueba',options=o)
    p=json.loads(subprocess.check_output([sys.executable,'puente/pedir.py'],input=json.dumps(req).encode()))
    assert p['localEdit'] and '9:0' in p['blocks'].values() and PLANTS.intersection(p['blocks'].values())
    Path(f'build/prueba{i}.png').write_bytes(base64.b64decode(p['preview']))
    footprints.add(frozenset(p['blocks']))
    print('PASS',req['prompt'],len(p['blocks']),len(set(p['blocks'].values())),'variantes')
assert len(footprints)==4
for kind in ('molino','patio','observatorio'):
    for a in (0,90,180,270):
        p=compile_plan(s,[f'vivienda casa 0 1 0 {kind} {a}'],o)
        assert len(p['blocks'])>400
for ops in [['estanque uno 0 1 0 3 2','cut fuga 0 0 0 0 0 0 -'],['box flor 0 1 0 0 1 0 38:0'],['cascada uno 1 22 0 22 4','cut rotura 0 17 0 0 17 0 -']]:
    try:compile_plan(s,ops,o)
    except ValueError:continue
    raise AssertionError(ops)
print('PASS 12 orientaciones, rechazo de fugas y plantas sin soporte')
from tempfile import TemporaryDirectory
from unittest.mock import patch
import etapas
with TemporaryDirectory() as td,patch.object(etapas,'JOBS',Path(td)):
    seen=[]
    def fixed(site,prompt,model,image,opt,stage):
        if stage.get('croquis'):return dict(ops=['completo'],falta='')
        seen.append(opt['variant'])
        return dict(ops=['vivienda casa 0 1 0 auto 0'],done=True,next='')
    req=dict(site=s,prompt='casa con personalidad',options=o)
    shapes=[]
    for _ in range(3):
        plan=etapas.run(req,fixed,lambda:None)
        assert plan==etapas.run(dict(req,resume=True),None,None)
        shapes.append(set(plan['blocks']))
    assert seen==[0,1,2] and all(len(a^b)>500 for a,b in zip(shapes,shapes[1:]+shapes[:1]))
    print('PASS mismo pedido y misma orden, tres geometrías distintas; Retomar conserva la original')
