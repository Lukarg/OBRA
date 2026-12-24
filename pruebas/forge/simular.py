#!/usr/bin/env python3
"""Fixture installed only in the throwaway HOME for the 300-wide Forge world."""
import json,os,sys
from pathlib import Path
assert os.environ.get('OBRA_SIMULADA')=='1'
assert not {'OPENAI_API_KEY','CODEX_API_KEY','OPENAI_BASE_URL'}.intersection(os.environ)
if sys.argv[1]=='app-server':
    for raw in sys.stdin:
        q=json.loads(raw)
        if 'id' not in q:continue
        result={'account':{'type':'chatgpt'}} if q['method']=='account/read' else {}
        print(json.dumps(dict(id=q['id'],result=result)),flush=True)
elif sys.argv[1]=='exec':
    assert '--json' in sys.argv and 'read-only' in sys.argv and '--ephemeral' in sys.argv
    prompt=sys.stdin.read()
    assert len(prompt)<4500 and all(x not in prompt for x in ('"ticket"','"token"','"blocks"','"anchor"','"uuid"'))
    data=json.loads(prompt[prompt.rindex('{"pedido"'):])
    assert data['medidas']['bottom']==6 and data['medidas']['top']==63
    assert 'industrial' in data['pedido']
    style=data['referencia']
    style['span']=23
    Path(sys.argv[sys.argv.index('-o')+1]).write_text(json.dumps(style))
    with (Path.home()/'calls').open('x') as f:f.write(str(len(prompt)))
    print(json.dumps(dict(type='turn.completed',usage=dict(input_tokens=620,output_tokens=120))))
else:sys.exit(7)
