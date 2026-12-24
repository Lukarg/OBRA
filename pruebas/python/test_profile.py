import tempfile
from pathlib import Path
from unittest.mock import patch
import cupo,pedir
with tempfile.TemporaryDirectory() as tmp:
    cli=Path(tmp)/'codex'
    cli.write_text("""#!/usr/bin/env python3
import sys,json
from pathlib import Path
if sys.argv[1]=='exec':
    assert sys.argv[sys.argv.index('--model')+1]=='test-m'
    assert '--no-subagents' in sys.argv and 'read-only' in sys.argv
    data=json.loads(sys.stdin.read().split('sitio:\\n')[-1])
    assert data['pedido']=='pilar'
    Path(sys.argv[sys.argv.index('-o')+1]).write_text(json.dumps({'ops':['box poste 0 1 0 0 1 0 4:0']}))
else:
    events={'initialize':{},'account/read':{'account':{'type':'chatgpt','email':'private@example.invalid'}},
            'model/list':{'data':[{'model':'test-m'},{'model':'hidden','hidden':True}]},
            'account/rateLimits/read':{'rateLimits':{'primary':{'usedPercent':17,'windowDurationMins':300}}}}
    for line in sys.stdin:
        q=json.loads(line)
        if q['method']=='initialized':continue
        print(json.dumps({'id':q['id'],'result':events[q['method']]}),flush=True)
""")
    cli.chmod(0o700)
    with patch.object(cupo,'CODEX',cli),patch.object(pedir,'CODEX',cli):
        p=cupo.query(True)
        assert p['connected'] and p['models']==['test-m'] and 'private' not in str(p)
        assert p['bars'][0]['value']==83
        s=dict(a=[1,1,1],mode='aire',scan={'1,2,1':'0:0'},design={},token='capture')
        assert pedir.generate(s,'pilar',p['models'][0])==dict(blocks={'1,2,1':'4:0'},token='capture',parts={'1,2,1':'poste'})
        print('PASS perfil simulado, selector de modelo, uso y plano')
