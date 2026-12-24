"""Test the prompt path with a mock CLI, real 1.12.2 blocks and undo."""
import json,os,subprocess,sys,tempfile
from pathlib import Path
from columnas import read
import muralla

def check(home,s,prompt,resume=False):
    r=subprocess.run([sys.executable,'puente/pedir.py'],input=json.dumps(dict(site=s,prompt=prompt,
        options=dict(budget=131072,ban=['98:2']),resume=resume)),env=dict(os.environ,HOME=home,OBRA_STATUS='1'),
        capture_output=True,text=True,timeout=30)
    assert r.returncode==0,(r.returncode,r.stderr)
    plan=json.loads(r.stdout)
    assert plan['summary'] and plan['blocks'] and '98:2' not in plan['blocks'].values()
    return plan

def mock(home):
    cli=Path(home)/'.local/bin/codex'
    cli.parent.mkdir(parents=True)
    cli.write_text("""#!/usr/bin/env python3
import sys,json
from pathlib import Path
if sys.argv[1]=='app-server':
 for line in sys.stdin:
  q=json.loads(line)
  if 'id' in q:print(json.dumps({'id':q['id'],'result':{'account':{'type':'chatgpt'}}}),flush=True)
else:
 request=json.loads(sys.stdin.read().split('sitio:\\n')[-1])
 assert request['etapa']['muralla']
 schema=json.loads(Path(sys.argv[sys.argv.index('--output-schema')+1]).read_text())
 assert 'remate' in schema['required']
 result={} if 'fallo' in request['pedido'] else dict(base='1:5',muro='98:0',mezcla='98:2',pilar='1:6',cornisa='1:4',acento='98:3',ritmo=10,remate='almenas')
 Path(sys.argv[sys.argv.index('-o')+1]).write_text(json.dumps(result))
""")
    cli.chmod(0o700)

def lab(home):
    box=Path('build/obra-box')
    p=subprocess.Popen(['bash','pruebas/lab.sh','mural'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True)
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
        prompt='Genera una linda pared alrededor de todo el perimetro hueco, desde el suelo hasta donde llegue bien todo el terreno.'
        assert not muralla.matches(s,'una casa con paredes de piedra')
        plan=check(home,s,prompt)
        assert not plan['localEdit']
        assert '3,69,20' not in plan['blocks'] and '30,70,12' not in plan['blocks']
        assert '3,65,20' in plan['blocks'] and '19,65,12' in plan['blocks'] and '60,84,20' in plan['blocks']
        assert check(home,s,'',True)['blocks']==plan['blocks']
        assert check(home,s,prompt+' fallo')['localEdit']
        def apply(plan):
            (box/'plan.json').write_text(json.dumps(plan))
            wait('Agregar','ver');wait('bloques ','confirmar')
            assert site()['design']==plan['blocks']
        apply(plan)
        assert read(site(),'3,69,20').startswith('54:')
        revised=check(home,site(),prompt+' fallo nether')
        assert revised['blocks']!=plan['blocks']
        apply(revised)
        wait('bloques ','deshacer')
        assert site()['design']==plan['blocks']
        wait('bloques ','deshacer')
        assert not site()['design'] and read(site(),'3,65,20')=='0:0'
        print('PASS muralla WorldServer 1.12.2',len(plan['blocks']))
    finally:
        if p.poll() is None:
            p.stdin.write('fin\n');p.stdin.flush();p.wait(timeout=10)
def wide():
    columns={f'{x},{z}':('5=1:0;255=0:0;' if 2<=x<=253 and 2<=z<=253
                         else '62=1:0;255=0:0;') for x in range(256) for z in range(256)}
    s=dict(a=[255,5,255],b=[0,62,0],zone=[0,0,0,255,255,255],columns=columns,low=0,
           dim=0,mode='aire',design={},base={},scan={},token='test')
    g=muralla.trace(s)
    assert g[0]==6 and len(g[1])==1004
    style=muralla.fallback('')
    plan=muralla.build(s,dict(budget=131072,strict=True,use=['98:0']),g,style,lambda _:None)
    assert set(plan['blocks'].values())=={'98:0'}
    assert all(f'{x},{y},{z}' in plan['blocks'] for x,z in g[1] for y in range(6,63))
    assert '128,6,128' not in plan['blocks']
    try:muralla.build(s,dict(budget=512),g,style,lambda _:None)
    except ValueError as err:assert str(err)=='Fuera de presupuesto'
    else:raise AssertionError('budget')
    columns['10,10']='255=?;'
    try:muralla.trace(s)
    except ValueError as err:assert str(err)=='Fuera de la captura'
    else:raise AssertionError('unknown')
    print('PASS 256×256, paleta estricta, presupuesto, desconocido',len(plan['blocks']))

if __name__=='__main__':
    wide()
    with tempfile.TemporaryDirectory() as home:
        mock(home)
        lab(home)
