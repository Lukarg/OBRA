from pathlib import Path
from unittest.mock import patch
import json, tempfile, subprocess,sys,base64
import etapas
from arquitectura import compile_plan,BadOperation
s=dict(a=[0,0,0],dim=0,world='test',token='no-registrar',mode='aire',design={},
       scan={f'{x},{y},{z}':'0:0' for x in range(-16,17) for y in range(-10,33) for z in range(-16,17)})
opts=dict(budget=32768,terrain='ignorar')
def local(site):
    r=subprocess.run([sys.executable,'puente/pedir.py'],input=json.dumps(dict(site=site,options=opts,prompt='isla de prueba',photo='sin-foto')),text=True,capture_output=True,check=True)
    p=json.loads(r.stdout)
    assert p['localEdit'] and len(p['blocks'])>3000 and p['preview']
    assert all(site['scan'][k]=='0:0' for k in p['blocks'])
    return p
plan=local(s)
print('PASS isla local, revisión sin proveedor y sin tocar el anclaje')
with tempfile.TemporaryDirectory() as tmp,patch.object(etapas,'JOBS',Path(tmp)):
    def fake(*args,stage):
        if stage.get('croquis'):return dict(ops=['completo'],falta='')
        if not stage['correccion']:
            return dict(ops=['box base 0 1 0 0 1 0 1:0']*17+['box agua 0 2 0 0 3 0 9:0'],done=True,next='')
        assert '9:0' in stage['correccion'] and '18 box' in stage['correccion']
        return dict(ops=['isla roca 0 10 0 14 12 9','box vidrio 0 11 0 0 12 0 95:3'],done=True,next='')
    p=etapas.run(dict(site=s,prompt='pedido privado',options=opts),fake,lambda:None)
    log=next(Path(tmp).glob('*.log'))
    events=[json.loads(line) for line in log.read_text().splitlines()]
    events=[e for e in events if e['event']!='croquis_no']
    assert events[1]['order']=='18 box' and events[1]['material']=='9:0' and events[-1]['event']=='validado'
    assert not log.stat().st_mode&0o077 and 'pedido privado' not in log.read_text() and s['token'] not in log.read_text()
    print('PASS simulación de error 18 box, registro privado, reintento y validación')
for cmd in ['box uno 0 1 0 0 1 0','box dos 0 1 0 0 1 0 5:0 extra','box tres 0 1 0 0 1 0 9:0']:
    try:compile_plan(s,[cmd],opts)
    except BadOperation:continue
    raise AssertionError()
print('PASS sintaxis y rechazo de líquidos')
