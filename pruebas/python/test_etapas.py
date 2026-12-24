"""Offline integration using the real bridge and a deterministic replacement for the provider."""
import json, os, subprocess, sys, tempfile, time, signal
from pathlib import Path
from unittest.mock import patch
import etapas

def send(req,home):
    env=dict(os.environ,HOME=str(home),OBRA_STATUS='1')
    p=subprocess.Popen([sys.executable,'puente/pedir.py'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,
                       stderr=subprocess.PIPE,text=True,env=env)
    p.stdin.write(json.dumps(req))
    p.stdin.close()
    p.stdin=None
    return p

def finish(p,code):
    out,err=p.communicate(timeout=25)
    assert p.returncode==code,(p.returncode,out[:80],err[-500:])
    if code==0:return json.loads(out)
    assert not out

s=dict(a=[0,0,0],world='laboratorio',dim=0,mode='aire',token='primera',design={},
    scan={f'{x},{y},{z}':'0:0' for x in range(-16,16) for y in range(1,33) for z in range(-16,16)})
req=dict(prompt='Proyecto de prueba',options=dict(budget=32768,quality='maxima',style='libre'),site=s)
with tempfile.TemporaryDirectory() as tmp:
    root=Path(tmp)
    cli=root/'.local/bin/codex'
    cli.parent.mkdir(parents=True)
    cli.write_text("""#!/usr/bin/env python3
import sys,json,time,os
from pathlib import Path
root=Path.home()
if sys.argv[1]=='app-server':
    for l in sys.stdin:
        q=json.loads(l)
        if 'id' in q:print(json.dumps({'id':q['id'],'result':{'account':{'type':'chatgpt'}}}),flush=True)
else:
    request=json.loads(sys.stdin.read().split('sitio:\\n')[-1])
    settings=request['etapa']
    schema=json.loads(Path(sys.argv[sys.argv.index('--output-schema')+1]).read_text())
    assert set(schema['required'])=={'done','next','ops'}
    i=settings['numero']
    with open(root/'calls','a') as f:f.write(str(i))
    if i==2 and not (root/'pause').exists():
        (root/'pause').write_text(str(os.getpid()))
        time.sleep(120)
    assert len(settings['anteriores'])==i-1
    if i>1:assert settings['continuacion']=='siguiente piso'
    h=(i-1)*8+1
    op=f'box piso{i} -16 {h} -16 15 {h+7} 15 98:0'
    Path(sys.argv[sys.argv.index('-o')+1]).write_text(json.dumps({'ops':[op],'done':i==4,'next':'siguiente piso'}))
""")
    cli.chmod(0o700)
    p=send(req,root)
    for _ in range(300):
        if (root/'pause').exists():break
        if p.poll() is not None:raise AssertionError(p.stderr.read())
        time.sleep(.05)
    assert (root/'pause').exists()
    finish(send(req,root),20)
    p.terminate()
    finish(p,15)
    pid=int((root/'pause').read_text())
    assert not Path(f'/proc/{pid}').exists(),'provider left running'
    saved=next((root/'.local/share/obra2/proyectos').glob('*.json'))
    checkpoint=json.loads(saved.read_text())
    assert not checkpoint['done'] and checkpoint['step']==1 and 'scan' not in checkpoint
    print('PASS pausa en etapa 2, sin proceso huérfano, sin propuesta parcial y bloqueo concurrente')
    resume=dict(req,resume=True,prompt='')
    s['token']='segunda'
    s['scan']['0,2,0']='54:0!'
    finish(send(resume,root),17)
    s['scan']['0,2,0']='0:0'
    s['dim']=1
    finish(send(resume,root),16)
    s['dim']=0
    result=finish(send(resume,root),0)
    assert len(result['blocks'])==32768 and result['token']=='segunda'
    assert (root/'calls').read_text()=='12234'
    print('PASS terreno y dimensión, reanudación 2/3/4, 32768 bloques y token actualizado')
    s['token']='tercera'
    result=finish(send(resume,root),0)
    assert result['token']=='tercera' and (root/'calls').read_text()=='12234'
    print('PASS recuperación del resultado sin nueva generación')
    with patch.object(etapas,'JOBS',root/'test'):
        calls=[]
        def fail(*args,stage):
            calls.append(stage)
            if stage['numero']==2:raise subprocess.TimeoutExpired('fake',1200)
            return dict(ops=['box base 0 1 0 2 1 2 4:0'],done=False,next='techo')
        try:etapas.run(req,fail,lambda:None)
        except subprocess.TimeoutExpired:pass
        else:raise AssertionError()
        assert [c['numero'] for c in calls]==[1,2,2] and calls[-1]['correccion']
        def complete(*args,stage):
            assert stage['numero']==2
            return dict(ops=['box techo 0 2 0 2 2 2 5:0'],done=True,next='')
        assert len(etapas.run(resume,complete,lambda:None)['blocks'])==18
        print('PASS timeout, reintento único y reanudación sin repetir etapa 1')
    # One ornament inside the dirt costs one short fix. If it still does not fit it is left out, never the building.
    from copy import deepcopy
    for name,answer,expected,extra in (('arregla','box koi 4 1 4 4 1 4 5:0',[],1),('omite','box koi 5 1 5 5 1 5 5:0',['koi'],0)):
        fish=deepcopy(req);fish['site']['scan']['5,1,5']='3:0'
        (root/name).mkdir()
        with patch.object(etapas,'JOBS',root/name):
            calls=[]
            def infer(*args,stage):
                calls.append(stage)
                if stage.get('arreglo'):
                    assert len(stage['arreglo'])==1 and 'koi' in stage['arreglo'][0]['orden'] and '3:0' in stage['arreglo'][0]['error']
                    return dict(ops=[answer],done=True,next='')
                return dict(ops=['box base 0 1 0 2 1 2 4:0','box koi 5 1 5 5 1 5 5:0'],done=True,next='')
            plan=etapas.run(fish,infer,lambda:None)
            assert len(calls)==2 and len(plan['blocks'])==9+extra and plan.get('omitted',[])==expected,(name,len(calls),plan.get('omitted'))
    print('PASS pieza mal ubicada, arreglo corto u omisión con aviso')
