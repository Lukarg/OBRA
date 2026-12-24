from arquitectura import allowed,compile_plan,transform
from materiales import STYLES,options,perimeter
from vistas import render
from pathlib import Path
from base64 import b64decode
import json

states={f'{i}:{m}' for i in range(256) for m in range(16) if allowed(f'{i}:{m}')}
Path('build/estados').write_text('\n'.join(sorted(states)))
for v in states:
    t=v
    for i in range(4):
        t=transform(t,'r')
        assert t in states
    assert t==v
print('PASS',len(states),'estados válidos tras cuatro giros')
site=dict(a=[0,0,0],token='prueba',mode='aire',design={},scan={f'{x},{y},{z}':'0:0' if y else '2:0' for x in range(-16,17) for z in range(-16,17) for y in range(18)})
ops=['fachada sala -6 1 -4 6 6 4','portico puerta 0 1 4 s 7 3 5','roof techo -7 8 -5 7 5 x escalera losa']
seen=set()
for name in STYLES:
    opt=options(dict(style=name),'casa')
    plan=compile_plan(site,ops,opt)
    values=set(plan['blocks'].values())
    assert values<=states and len(values)>=9,(name,values)
    assert all(f'{x},{y},{z}' not in plan['blocks'] for x in range(-1,2) for y in (1,2,3) for z in range(4,8))
    assert plan==compile_plan(site,ops,opt)
    seen.add(tuple(sorted(values)))
    Path('build/'+name+'.png').write_bytes(b64decode(render(plan)))
    print('PASS',name,len(plan['blocks']),'bloques',len(values),'variantes, acceso libre')
assert len(seen)==7
wall=['wall casa -6 1 -4 6 6 4 98:0']
for style,prompt,rich in [('auto','casa',True),('auto','solo piedra',False),('libre','casa',False)]:
    blocks=compile_plan(site,wall,options(dict(style=style),prompt))['blocks']
    assert (len(set(blocks.values()))>1)==rich
for side in 'nseo':
    porch=compile_plan(site,[f'portico puerta 0 1 0 {side} 7 3 5'],{})
    assert len(porch['blocks'])>20
assert len(set(perimeter(0,0,95,95)))==380
bridge=compile_plan(dict(site,b=[15,1,0]),['pasarela paso 5'],options({},'puente marino'))
assert len(set(bridge['blocks'].values()))>=5
assert all(k.split(',')[2] in ('2','-2') or int(k.split(',')[1])<=2 for k in bridge['blocks'])
print('PASS acabados automáticos, respeto del modo libre, cuatro orientaciones y pasarela')
from unittest.mock import patch
import pedir
with patch.object(pedir,'compact',wraps=pedir.compact) as calls,patch.object(pedir,'generate',return_value={}):
    infer=pedir.cached_generator()
    for j in range(4):infer(site,'aldea',None,None,{},dict(numero=j+1))
    assert calls.call_count==1
    pedir.cached_generator()(site,'otro',None,None,{},dict(numero=1))
    assert calls.call_count==2
print('PASS compactación única en 4 etapas y aislamiento entre proyectos')
