"""Offline WorldServer test, real capture and validated geometry, no external inference."""
import json,subprocess,time
from pathlib import Path
from arquitectura import compile_plan
from materiales import options
from proyecto import compact
from vistas import render
from base64 import b64decode
box=Path('build/obra-box')
p=subprocess.Popen(['bash','pruebas/lab.sh','city'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True)
def wait(needle,cmd=None):
    if cmd:p.stdin.write(cmd+'\n');p.stdin.flush()
    for line in p.stdout:
        if needle in line:return
        if 'Exception' in line or 'Error:' in line:raise AssertionError(line)
    raise AssertionError(needle)
def site():return json.loads((box/'site.json').read_text())
try:
    wait('READY large')
    s=site()
    assert len(s['columns'])==65536
    opt=options(dict(budget=131072,detail='avanzado',scale=2,ban=['4:0','98:1','53:0']),'barrio gótico')
    start=time.monotonic()
    scene=compact(s,opt)
    assert len(scene['superficie'])<=900 and scene['b']==[255,0,255]
    print('PASS 256×256 ·',len(s['columns'])*33,'celdas,',len(scene['superficie']),'teselas')
    plan=compile_plan(s,['barrio puerto 4 1 4 5 5 15 13 3','barrio mercado 138 1 139 5 5 15 15 3'],opt)
    print('Compilación',round(time.monotonic()-start,2),'s',len(plan['blocks']),'bloques',len(set(plan['blocks'].values())),'estados')
    assert len(plan['blocks'])>65536 and not set(opt['ban'])&set(plan['blocks'].values())
    Path('build/ciudad.png').write_bytes(b64decode(render(plan)))
    (box/'plan.json').write_text(json.dumps(plan))
    wait('Agregar','ver');wait('bloques ','confirmar')
    assert site()['design']==plan['blocks']
    wait('bloques ','deshacer')
    after=site()
    assert not after['design'] and all(v=='0:0' for k,v in after['scan'].items() if k in plan['blocks'])
    print('PASS WorldServer · 50 edificios, verificación y deshacer')
finally:
    if p.poll() is None:
        p.stdin.write('fin\n');p.stdin.flush();p.wait(timeout=10)
