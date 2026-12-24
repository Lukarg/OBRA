"""Bridge with an isolated mock of the Claude CLI. No account, network or token billing."""
import base64,json,os,subprocess,sys,tempfile
from pathlib import Path
import claude,direccion as d
style=d.preset('gótico',{})
PNG=base64.b64encode(b'\x89PNG\r\n\x1a\n').decode()
MOCK='''#!/usr/bin/env python3
import json,os,sys
from pathlib import Path
a=sys.argv
assert not any(k in os.environ for k in ('ANTHROPIC_API_KEY','ANTHROPIC_AUTH_TOKEN','OPENAI_API_KEY'))
if a[1:]==['auth','status']:
    print(json.dumps(dict(loggedIn=True,authMethod='console' if (Path.home()/'other').exists() else 'claude.ai',email='PRIVADO')));sys.exit()
assert a[a.index('--tools')+1]=='' and '--no-session-persistence' in a and '--safe-mode' in a
with (Path.home()/'calls').open('a') as f:print(a[a.index('--model')+1] if '--model' in a else 'auto',file=f)
content=json.loads(sys.stdin.readline())['message']['content']
text=content[-1]['text']
if 'con foto' in text:assert content[0]['source']['media_type']=='image/png'
wall='span' in json.loads(a[a.index('--json-schema')+1])['properties']
out=STYLE if wall else dict(ops=['box pilar 0 1 0 0 4 0 98:0'],done=True,next='')
print(json.dumps(dict(type='assistant',secret='OCULTO')))
print(json.dumps(dict(type='result',is_error=False,structured_output=None if 'zzz' in text else out,
    usage=dict(input_tokens=2,cache_creation_input_tokens=400,cache_read_input_tokens=76,output_tokens=201))))
'''
with tempfile.TemporaryDirectory() as tmp:
    home=Path(tmp);cli=home/'.local/bin/claude';cli.parent.mkdir(parents=True)
    cli.write_text(MOCK.replace('STYLE',repr(style)));cli.chmod(0o700)
    env={**os.environ,'HOME':tmp,'ANTHROPIC_API_KEY':'NO','OPENAI_API_KEY':'NO'}
    def bridge(req,code=0):
        r=subprocess.run([sys.executable,'puente/pedir.py'],input=json.dumps(req),env=env,text=True,capture_output=True,timeout=20)
        assert r.returncode==code,(r.returncode,r.stderr)
        return json.loads(r.stdout) if not code else None
    wall=dict(wall=dict(ticket='T',token='K',length=782,bottom=6,top=62,turns=0,water=62,peak=76),options={})
    p=bridge(dict(wall,prompt='Muralla gótica con foto',photo=PNG,model='sonnet'))
    assert not p['localEdit'] and p['recipe']['style']==style and p['usage']=='1× 478 in · 201 out',p
    assert 'perfil' in bridge(dict(wall,prompt='muralla industrial zzz',model='sonnet'))['summary']
    # Codex is not installed in this home, so an empty model must also reach Claude.
    site=dict(a=[0,0,0],world='test',dim=0,mode='aire',token='S',design={},parts={},
              scan={f'{x},{y},{z}':'2:0' if y==0 else '0:0' for x in range(-6,7) for z in range(-6,7) for y in range(0,11)})
    p=bridge(dict(site=site,options={},prompt='hacé un poste alto de piedra',model=''))
    assert len(p['blocks'])==4,p
    # Two walls, then a sketch the mock answers badly, then the full guide.
    assert (home/'calls').read_text().split()==['sonnet']*4
    account=lambda:json.loads(subprocess.check_output([sys.executable,'puente/cupo.py','--profile'],env=env,text=True))
    q=account();assert q['connected'] and q['models']==claude.MODELS and 'PRIVADO' not in str(q)
    (home/'other').touch()
    assert 'cuenta' in bridge(dict(wall,prompt='muralla industrial',model='opus'))['summary']
    bridge(dict(site=site,options={},prompt='hacé otro poste de piedra',model='opus'),4)
    assert len((home/'calls').read_text().split())==4
    log=(home/'.local/share/obra2/uso.jsonl').read_text()
    assert all(w not in log for w in ('OCULTO','PRIVADO','muralla','piedra'))
    codex=home/'.local/bin/codex';codex.touch()
    assert not claude.wanted('',codex) and not claude.wanted('gpt-5',codex) and claude.wanted('claude-opus-5-6',codex)
print('PASS Claude simulado, muralla con foto, taller, elección por modelo, cuenta, privacidad y sin facturación por API')
