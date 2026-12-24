import json, subprocess, sys
from pathlib import Path
from arquitectura import compile_plan,shortcut
p=subprocess.Popen(['bash','pruebas/lab.sh'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True)
def wait(tag):
    for line in p.stdout:
        if 'Exception' in line or 'Error:' in line:raise AssertionError(line)
        if tag in line:
            print(line.strip());return
    raise RuntimeError('No llegó '+tag)
def send(cmd,tag):
    p.stdin.write(cmd+'\n');p.stdin.flush();wait(tag)
box=Path('build/obra-box')
def site():return json.loads((box/'site.json').read_text())
def apply(plan):
    (box/'plan.json').write_text(json.dumps(plan))
    send('ver','Agregar');send('confirmar','bloques ')
    s=site()
    assert s['design']==plan['blocks'] and s['parts']==plan['parts']
    assert all(s['scan'][k]==v for k,v in plan['blocks'].items())
    return s
try:
    wait('B [15, 6, 8]')
    plan=compile_plan(site(),['bridge piso 5 2 5:1 98:0','roof techo 0 9 -3 10 3 x 134 126:1',
        'pillars poste 0 3 -2 10 7 2 17:1','line valla 0 4 -2 10 4 -2 85:0',
        'box alero 0 6 2 10 6 2 96:12','box luz 5 8 0 5 8 0 169:0'],{})
    s=apply(plan)
    assert s['scan']['10,4,8']=='9:0' and s['scan']['10,14,5']=='134:2'
    payload=json.dumps(dict(site=s,prompt='subí el techo dos bloques'))
    result=json.loads(subprocess.check_output([sys.executable,'puente/pedir.py'],input=payload.encode()))
    assert result['localEdit'] and result['blocks']==shortcut(s,'subí el techo dos bloques',{})['blocks']
    print('PASS atajo local',result['summary'])
    raised=apply(result)
    assert raised['scan']['10,14,5']=='0:0' and raised['scan']['10,16,5']=='134:2'
    send('deshacer','bloques ');send('check1','PASS revision 1')
    send('deshacer','bloques 0');send('check0','PASS terrain')
finally:
    p.stdin.close();p.wait(timeout=8)
