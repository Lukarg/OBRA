import json, tempfile
from pathlib import Path
import pedir
s=dict(a=[13,3,0],scan={},design={},mode='aire',token='prueba')

s["scan"]={f"{s['a'][0]},{h},{s['a'][2]}":"0:0" for h in range(s["a"][1]+1,s["a"][1]+11)}
x,y,z=s['a']
with tempfile.TemporaryDirectory() as tmp:
    pedir.CODEX=Path(tmp)/'codex'
    pedir.CODEX.write_text("""#!/usr/bin/env python3
import sys, json
from pathlib import Path
data=json.loads(sys.stdin.read().split('sitio:\\n')[-1])
assert data['pedido']=='hacé un pilar de piedra'
x,y,z=data['sitio']['a']
assert [0,1,0,0,10,0,'0:0'] in data['sitio']['terrain']
Path(sys.argv[sys.argv.index('-o')+1]).write_text(json.dumps({'ops':['box pilar 0 1 0 0 4 0 98:0']}))
""")
    pedir.CODEX.chmod(0o700)
    r=pedir.generate(s,'hacé un pilar de piedra')
    assert r['token']==s['token'] and len(r['blocks'])==4
    for b in ['box t 0 0 0 0 0 0 98:0','box t 0 1 0 0 1 0 54:0','box t 0 1 0 500 1 0 1:0']:
        try:pedir.compile_plan(s,[b],{})
        except ValueError:continue
        raise AssertionError(b)
print('PASS CLI simulada, captura compacta, terreno, material y límites')
