import cupo, json, tempfile
from pathlib import Path
from unittest.mock import patch
sample={'rateLimitsByLimitId':{'codex':{'limitId':'codex',
    'primary':{'usedPercent':9,'windowDurationMins':300,'resetsAt':1797739755},
    'secondary':{'usedPercent':1,'windowDurationMins':10080,'resetsAt':1798326555}}}}
with tempfile.TemporaryDirectory() as tmp:
    stub=Path(tmp)/'app'
    stub.write_text("""#!/usr/bin/env python3
import json,sys
for method in ['initialize','initialized','account/rateLimits/read']:
    req=json.loads(input())
    assert req['method']==method
    if 'id' in req:
        print(json.dumps({'id':req['id'],'result':"""+repr(sample)+"""}),flush=True)
""")
    stub.chmod(0o700)
    with patch.object(cupo,'CODEX',stub):
        v=cupo.display(cupo.query())
        assert v['shortText']=='Queda 5h 91% · Semana 99%' and 'reinicia' in v['detail']
        print(v)
for invalid in [{},{'rateLimits':{}},{'rateLimits':{'primary':{'usedPercent':-1}}}]:
    try:cupo.display(invalid)
    except (ValueError,KeyError):continue
    raise AssertionError()
print("PASS RPC simulado, ventanas y datos ausentes")
