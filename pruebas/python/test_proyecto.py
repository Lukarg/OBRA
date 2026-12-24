import json,base64,tempfile,subprocess
from pathlib import Path
from unittest.mock import patch
import etapas
from arquitectura import compile_plan,context
from proyecto import scoped
from vistas import render
s=dict(a=[0,0,0],world='test',dim=0,token='lab',mode='aire',design={},parts={},
       scan={f'{x},{y},{z}':'0:0' if y else '2:0' for x in range(-24,25) for z in range(-16,17) for y in range(20)})
opts=dict(budget=65536)
def reject(f):
    try:f()
    except ValueError:return
    raise AssertionError('Expected rejection')
ops=['zone norte -22 1 -8 -16 12 -2','link norte muro','template bastion',
     'wall base -3 1 -3 3 8 3 98:0','pillars borde -3 1 -3 3 9 3 4:0',
     'window vano -1 3 3 1 6 3 20:0 5:1','roof remate -3 9 -3 3 3 z 134 5:1',
     'box luz 0 8 3 0 8 3 89:0','end','place norte bastion -19 0 -5 0',
     'freeze ala -22 1 -8 -16 12 -2','place sur bastion 19 0 -5 90',
     'box muro -15 1 -5 15 5 -5 98:0','cut puerta -2 1 -5 2 3 -5 -',
     'arch arco -3 3 -4 3 5 -4 5:1','box paso -15 6 -6 15 6 -4 5:1',
     'line borde -15 7 -4 15 7 -4 44:0','pillars columnas -3 1 -4 3 3 -4 17:1']
plan=compile_plan(s,ops,opts)
assert plan['blocks']['-19,8,-2']=='89:0' and plan['blocks']['16,8,-5']=='89:0'
reject(lambda:compile_plan(s,ops+['remove norte'],opts))
reject(lambda:compile_plan(s,ops+['link sur norte'],opts))
reject(lambda:compile_plan(s,ops+['zone sur 0 0 0 1 1 1'],opts))
reject(lambda:compile_plan(s,ops+['place choque bastion 19 0 -5 0'],opts))
print('PASS instancias giradas, sectores congelados, enlaces, límites y colisiones')
out=Path('build');out.mkdir(exist_ok=True)
(out/'fixture.json').write_text(json.dumps(dict(s,design=plan['blocks'],parts=plan['parts'],scan={**s['scan'],**plan['blocks']})))
im=base64.b64decode(render(plan));assert im.startswith(b'\x89PNG')
(out/'vistas.png').write_bytes(im)
site=json.loads((out/'fixture.json').read_text());site['base']={k:'0:0' for k in site['design']}
opt=dict(opts,focus='sur')
assert scoped(site,opt)['bounds'][0][0]==12
assert len(str(scoped(site,opt)))<len(str(context(site)))
reject(lambda:compile_plan(site,['remove norte'],opt))
reject(lambda:compile_plan(site,['move sur -10 0 0'],opt))
edit=compile_plan(site,['move sur 0 2 0'],opt)
assert edit['blocks']['16,10,-5']=='89:0' and edit['blocks']['-19,8,-2']=='89:0'
print('PASS vistas, contexto reducido, edición aislada y rechazo de modificación vecina')
with tempfile.TemporaryDirectory() as tmp,patch.object(etapas,'JOBS',Path(tmp)):
    req=dict(site=s,prompt='torres',options=dict(opts,critique=True,detail='basico'))
    def fake(site,prompt,model,image,opt,stage):
        if stage['numero']==1:return dict(ops=ops[:11],done=False,next='cerrar')
        if stage['numero']==2:return dict(ops=ops[11:],done=True,next='')
        assert image and stage['correccion']=='visual'
        return dict(ops=['box luz 0 8 -4 0 8 -4 89:0'],done=True,next='')
    reviewed=etapas.run(req,fake,lambda:None)
    assert len(reviewed['blocks'])==len(plan['blocks'])+1
    assert reviewed==etapas.run(dict(req,resume=True),None,None)
    def timeout(*args,stage):
        if stage['numero']==3:raise subprocess.TimeoutExpired('test',1)
        return fake(*args,stage)
    fallback=etapas.run(req,timeout,lambda:None)
    from materiales import options
    expected=compile_plan(s,ops,dict(options(dict(opts,detail='basico'),'torres'),variant=1))
    assert fallback.pop('fallback') and fallback==expected
    libre=etapas.run(dict(req,options=dict(opts,critique=True,style='libre')),timeout,lambda:None)
    assert libre.pop('fallback') and libre==plan
    print('PASS crítica opcional, reanudación y respaldo por timeout')
    reject(lambda:etapas.run(dict(req,prompt='@inventada subila'),None,None))
from proyecto import compact
from arquitectura import shortcut
assert shortcut(site,'@sur subila dos bloques',opts)==edit
noisy=dict(s,scan={f'{x},0,{z}':('2:0' if (x+z)%2 else '3:0') for x in range(64) for z in range(64)})
noisy['scan']['0,0,0']='?';noisy['scan']['1,0,0']='9:0'
tiles=compact(noisy,{})['superficie']
assert len(tiles)<=900 and tiles[0][-1]==3
print('PASS atajo local @pieza, reducción de terreno ruidoso y marcas de riesgo')
