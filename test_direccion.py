"""Real stdin bridge with an isolated mock CLI. No account, network or actual token billing."""
import base64,json,os,subprocess,sys,tempfile
from pathlib import Path
import direccion as d,pedir
from unittest.mock import patch

def run():
    s=d.preset('gótico',{})
    for k in d.PRESETS:
        assert d.valid(d.preset(k,{})), k
    req=dict(wall=dict(ticket='PRIVADO',token='TOKEN',length=782,bottom=6,top=62,turns=0,water=62,peak=76),
             options={'ban':['251:4'],'use':['1:5']},prompt='Diseñá una muralla gótica de prueba')
    def one(prompt,**kw):
        r=subprocess.run([sys.executable,'pedir.py'],input=json.dumps(dict(req,prompt=prompt,**kw)),
            env={**os.environ,'HOME':str(home)},text=True,capture_output=True,timeout=12,check=True)
        return json.loads(r.stdout)
    with tempfile.TemporaryDirectory() as tmp:
        home=Path(tmp)
        cli=home/'.local/bin/codex';cli.parent.mkdir(parents=True)
        cli.write_text('''#!/usr/bin/env python3
from pathlib import Path
import json,sys
a=sys.argv
assert a[1:3]==['exec','--json'] and '--ephemeral' in a and 'read-only' in a
text=sys.stdin.read()
assert 'PRIVADO' not in text and 'TOKEN' not in text
if '--image' in a:assert Path(a[a.index('--image')+1]).read_bytes().startswith(b'\\x89PNG')
out=Path(a[a.index('-o')+1])
with (Path.home()/'calls').open('a') as f:print(len(text),file=f)
print(json.dumps({'type':'item.completed','secret':'OCULTO'}))
print(json.dumps({'type':'turn.completed','usage':{'input_tokens':478,'cached_input_tokens':88,'output_tokens':201}}))
out.write_text('[]' if 'inválido' in text else '''+repr(json.dumps(s))+''')
''')
        cli.chmod(0o700)
        p=one(req['prompt'],photo=base64.b64encode(b'\x89PNG\r\n\x1a\n').decode())
        assert not p['localEdit'] and p['recipe']['style']==s and p['usage']=='1× 478 in · 201 out',p
        initial=int((home/'calls').read_text())
        assert initial<3000
        req['wall'].update(style=s,module=4,selected=s)
        for prompt,action in [('subí la muralla dos bloques','height'),('separá los pilares cada 28 bloques','spacing'),
            ('pintá los pilares de cuarzo','paint'),('sacá los pilares de este tramo','compose'),
            ('invertí el degradado','paint'),('repetí este paño en todo el perímetro','repeat'),('retirá la muralla','restore')]:
            p=one(prompt);r=p['recipe']
            assert r['action']==action and p['localEdit'] and '0 tokens' in p['usage'],(prompt,p)
            if action=='height':assert r['top']==64
            if action=='spacing':assert r['style']['span']==28
            if action=='compose':assert r['focus'] and r['style']['rib']=='none'
        assert len((home/'calls').read_text().splitlines())==1
        assert one('perfil inválido')['localEdit']
        assert len((home/'calls').read_text().splitlines())==2
        cli.unlink()
        p=one('pared industrial solo aire')
        assert p['localEdit'] and p['recipe']['airOnly'] and '0 tokens' in p['usage']
        log=(home/'.local/share/obra2/uso.jsonl').read_text()
        assert all(w not in log for w in ('OCULTO','TOKEN','PRIVADO','muralla','gót','industrial'))
        print('PASS 1 consulta simulada, 7 ediciones locales, perfil inválido, desconexión y privacidad')
        print('Perfil inicial',initial,'caracteres, sin foto ni esquema')
        site=Path('pruebas/privado/hueco.json')
        if site.exists():
            old=json.loads(site.read_text())
            # Intercept before the process, and pass the legacy wall mode.
            with patch.object(pedir.usage,'call',side_effect=InterruptedError) as call:
                try:pedir.generate(old,req['prompt'],opt=req['options'],stage=dict(muralla=True,columnas=782,piso=6,altura_maxima=57))
                except InterruptedError:pass
                baseline=len(call.call_args.args[1])
            print('Mismo sitio, texto de entrada de muralla anterior',baseline,'caracteres, reducción',round(100*(1-initial/baseline),1),'%')
if __name__=='__main__':run()
