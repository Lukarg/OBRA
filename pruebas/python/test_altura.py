"""WorldServer offline test from the ground through the highest legal layer."""
import json,subprocess
from pathlib import Path
from arquitectura import compile_plan
from columnas import read
from proyecto import compact

box=Path('build/obra-box')
p=subprocess.Popen(['bash','pruebas/lab.sh','tall'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True)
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
    assert s['a'][1]==64 and s['b'][1]==255
    assert compact(s,{})['bounds'][1]==[0,191]
    opt=dict(budget=32768,terrain='ignorar')
    plan=compile_plan(s,['tower torre 12 1 12 4 191 98:0'],opt)
    assert '16,255,12' in plan['blocks']
    try:compile_plan(s,['tower torre 12 1 12 4 192 98:0'],opt)
    except ValueError as err:assert str(err)=='Fuera de la captura'
    else:raise AssertionError('Y=256')
    (box/'plan.json').write_text(json.dumps(plan))
    wait('Agregar','ver');wait('bloques ','confirmar')
    t=site()
    assert t['design']==plan['blocks'] and read(t,'16,255,12')=='98:0'
    wait('bloques ','deshacer')
    assert read(site(),'16,255,12')=='0:0' and not site()['design']
    print('PASS WorldServer 1.12.2 · torre de 191 bloques hasta Y=255, rechazo de Y=256 y deshacer')
finally:
    if p.poll() is None:
        p.stdin.write('fin\n');p.stdin.flush();p.wait(timeout=10)
