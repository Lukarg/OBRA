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
    import subprocess
    def option(name):
        return json.loads(next(v.split('=',1)[1] for v in sys.argv if v.startswith('mcp_servers.obra.'+name+'=')))
    with subprocess.Popen([option('command')]+option('args'),stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True) as mcp:
        def call(method,params):
            print(json.dumps(dict(jsonrpc='2.0',id=1,method=method,params=params)),file=mcp.stdin,flush=True)
            r=json.loads(mcp.stdout.readline())['result']
            assert not r.get('isError'),r
            return r
        call('initialize',dict(protocolVersion='2025-11-25'))
        def tool(name,**args):
            return call('tools/call',dict(name=name,arguments=args))['content'][0]
        data=json.loads(tool('inspect')['text'])
        if 'pabellón' in prompt:
            assert 'mask' not in data and data['floor']==5 and data['columns']>70000
            assert data['bounds']==[-150,-5,-150,149,250,149]
            tool('shape',ops=['caja base 98:0 -4 1 -4 4 1 4','piramide techo 168:2 -5 7 -5 5 11 5'])
            tool('shape',ops=['line columnas 155:2 -3 2 -3 -3 6 -3','line columnas 155:2 3 2 -3 3 6 -3'],repeat=[2,0,0,6])
        else:
            assert data['bottom']==6 and data['top']==63 and len(data['sectors'])==32
            assert 'industrial' in prompt
            tool('compose',art='orbital',span=23)
            tool('extrude',rows=[[3,1,-80,17,80,17,3,4,0]])
        if 'prueba interrumpida' in prompt:
            mcp.stdin.close()
            sys.exit(9)
        assert tool('preview')['type']=='image'
        tool('stage')
        mcp.stdin.close()
    with (Path.home()/('interior_calls' if 'pabellón' in prompt else 'calls')).open('x') as f:f.write(str(len(prompt)))
    print(json.dumps(dict(type='turn.completed',usage=dict(input_tokens=620,output_tokens=120))))
else:sys.exit(7)
