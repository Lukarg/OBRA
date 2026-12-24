from arquitectura import compile_plan,allowed
from materiales import options
from texturas import family,colors,verify,orient,STAIRS,PAIRED
from pathlib import Path
from vistas import render
from base64 import b64decode
from collections import Counter
from etapas import run
import etapas,tempfile
from unittest.mock import patch
from proyecto import compact
from columnas import read

for i in range(256):
    for m in range(16):
        val=f'{i}:{m}'
        if allowed(val) and not val.startswith(PAIRED):assert family(val) in colors(),val
for i in STAIRS:
    for m in range(8):assert orient(f'{i}:{m}','109:0')==f'109:{m}'
s=dict(world='mock',dim=0,mode='aire',a=[0,4,0],scan={},design={},token='prueba',low=4,columns={f'{x},{z}':'4=1:0;45=0:0;' for x in range(-21,22) for z in range(-21,22)})
assert read(s,'0,4,1')=='1:0' and read(s,'0,3,1') is None
scene=compact(s,{})
assert len(scene['superficie'])<=900
commands=['box panel -19 1 0 19 18 0 98:0','line alero -19 19 0 19 19 0 53:5']
opt=options(dict(budget=32768,ban=['98:0','53:0'],use=['1:5','4:0','48:0','109:0'],strict=True),'castillo')
a=compile_plan(s,commands,opt);verify(s,a,opt)
assert set(a['blocks'].values())=={'1:5','4:0','48:0','109:5'}
assert a==compile_plan(s,commands,opt)
assert compile_plan(s,commands,dict(opt,scale=2))!=a
try:compile_plan(s,commands,dict(opt,use=['4:0']))
except ValueError as e:assert str(e)=='Paleta incompatible'
else:raise AssertionError()
print('PASS familias, veta continua, exclusión, preferencia, paleta cerrada y orientaciones')
for j,style in enumerate(('gotico','bosque','industrial')):
    opts=options(dict(style=style,budget=32768,scale=2),'barrio')
    p=compile_plan(s,['barrio casas -16 1 -14 2 2 13 12 3'],opts)
    Path(f'build/barrio{j}.png').write_bytes(b64decode(render(p)))
    print('PASS',style,len(p['blocks']),len(set(p['blocks'].values())),'estados')
with tempfile.TemporaryDirectory() as tmp,patch.object(etapas,'JOBS',Path(tmp)):
    calls=[]
    def mock(*args,stage):
        if stage.get('croquis'):return dict(ops=['completo'],falta='')
        i=stage['numero'];calls.append(i)
        op='box cofre 1 1 1 2 1 1 54:3' if not stage.get('arreglo') else f'mueble banco{i} 0 {i*3} 1 2 x'
        return dict(ops=[op],done=i==2,next='otra habitación')
    p=run(dict(site=s,options={},prompt='interior'),mock,lambda:None)
    assert calls==[1,1,2,2] and '54:3' not in p['blocks'].values()
    print('PASS corrección independiente por etapa, armarios decorativos sin inventario')
p=compile_plan(s,['palette pasto 2:0,3:2 muro','box suelo -4 1 -1 4 1 1 pasto'],dict())
assert '2:0' in p['blocks'].values() and '3:2' in p['blocks'].values()
print('PASS césped, podzol y expansión de paletas')
