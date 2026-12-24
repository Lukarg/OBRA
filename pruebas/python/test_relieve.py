"""Relieve de fachadas y corrección de órdenes sueltas, sin IA."""
import tempfile
from pathlib import Path
from unittest.mock import patch
from arquitectura import compile_plan
import etapas

def site(**extra):
    scan={f'{x},{y},{z}':'2:0' if y==0 else '0:0' for x in range(-14,15) for z in range(-14,15) for y in range(24)}
    return dict(a=[0,0,0],world='w',dim=0,mode='aire',token='t',design={},parts={},base={},scan={**scan,**extra})
opt=dict(budget=8192,revision='parcial',terrain='ignorar')
wall=['wall casa -5 1 -4 5 6 4 98:0','box vidrio -3 3 4 -2 4 4 160:4','cut puerta 0 1 4 1 3 4 -']
plain=compile_plan(site(),wall,opt)['blocks']
rich=compile_plan(site(),wall+['relieve casa -5 1 -4 5 6 4 17:1 4:0 109'],opt)['blocks']
assert {k:rich[k] for k in plain}==plain,'el relieve no cambia la pared'
assert rich['-5,1,5']=='4:0' and rich['-5,4,5']=='17:1','zócalo y pilastra en la esquina'
assert rich['-3,6,5']=='109:7','cornisa invertida contra la pared'
assert rich['-3,2,5']=='109:7' and rich['-3,5,5']=='109:3','alféizar y dintel'
assert not any(f'{x},{y},5' in rich for x in (0,1) for y in (1,2,3)),'la puerta queda libre'
assert not any(k in rich for k in ('0,3,0','-4,3,-3')),'nada adentro'
print('PASS relieve por fuera, puerta libre y pared intacta')
busy=compile_plan(site(**{'-5,4,5':'54:0!'}),wall+['relieve casa -5 1 -4 5 6 4 17:1 4:0 109'],opt)['blocks']
assert '-5,4,5' not in busy
tight=compile_plan(site(),wall+['zone casa -5 1 -4 5 6 4','relieve casa -5 1 -4 5 6 4'],opt)['blocks']
assert '-5,4,5' not in tight
styled=dict(opt,styled=True,theme='bosque')
auto=compile_plan(site(),['fachada casa -5 1 -4 5 6 4'],styled)['blocks']
assert '-5,4,5' in auto and '-5,4,5' not in compile_plan(site(),['fachada casa -5 1 -4 5 6 4'],opt)['blocks']
plano=compile_plan(site(),['template mod','wall m 0 1 0 6 5 4 98:0','relieve m 0 1 0 6 5 4','end','place copia mod -9 0 -9 90'],opt)['blocks']
assert len(plano)>len(compile_plan(site(),['template mod','wall m 0 1 0 6 5 4 98:0','end','place copia mod -9 0 -9 90'],opt)['blocks'])
print('PASS respeta terreno ajeno, zonas y plantillas; automático sólo con acabado')
for bad,good in (('roof t -5 6 -4 5 10 4 z 134 5:1','roof t -5 6 -4 5 4 z 134 5:1'),('cuatroaguas t -5 6 -4 5 9 4','cuatroaguas t -5 6 -4 5 4'),('jardin t -5 1 -4 5 1 4','jardin t -5 1 -4 5 4')):
    assert compile_plan(site(),[bad],opt)['blocks']==compile_plan(site(),[good],opt)['blocks']
print('PASS caja completa aceptada en roof, cuatroaguas y jardin')
with tempfile.TemporaryDirectory() as tmp,patch.object(etapas,'JOBS',Path(tmp)):
    calls=[]
    def infer(*args,stage):
        calls.append(stage)
        if stage.get('arreglo'):return dict(ops=['box b 0 2 0 2 2 2 5:0','box d 0 4 0 2 4 2 5:0'],done=True,next='')
        return dict(ops=['box a 0 1 0 2 1 2 4:0','box b 0 2 0 2 2 5:0','box c 0 3 0 2 3 2 4:0','box d 0 4 0 2 4 2 54:0'],done=True,next='')
    plan=etapas.run(dict(site=site(),prompt='x',options=dict(opt,detail='basico')),infer,lambda:None)
    assert len(plan['blocks'])==36 and len(calls)==2 and [a['orden'][:5] for a in calls[1]['arreglo']]==['box b','box d'],calls
print('PASS se corrigen sólo las dos órdenes rotas, en una consulta corta')
import random,columnas
random.seed(4)
for step in (1,3):
    cells={(x,z):[0,0,'2:0' if random.random()<.9 else '3:0',0] for x in range(-6,24,step) for z in range(-6,24,step)}
    back={(x,z):v for X0,Z0,X1,Z1,*v in columnas.areas(cells,step) for x in range(X0,X1+1,step) for z in range(Z0,Z1+1,step)}
    assert back==cells and len(columnas.areas(cells,step))<len(cells)*.6
print('PASS terreno en rectángulos sin perder información')
