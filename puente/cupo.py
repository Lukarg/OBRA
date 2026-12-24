"""Read only account usage windows and the available models. No credentials or RPC payloads are logged."""
import datetime as dt
import json, subprocess, sys, signal
from pathlib import Path
from tempfile import TemporaryDirectory
from consumo import client_env
import claude
CODEX=Path.home()/'.local/bin/codex'

def query(profile=False):
    with TemporaryDirectory() as tmp:
        p=subprocess.Popen([str(CODEX),'app-server'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,
                           stderr=subprocess.DEVNULL,text=True,cwd=tmp,env=client_env())
        def send(method,params=None,n=None):
            obj=dict(method=method)
            if n is not None:obj['id']=n
            if params is not None:obj['params']=params
            p.stdin.write(json.dumps(obj)+'\n')
            p.stdin.flush()
            if n is not None:
                for line in p.stdout:
                    msg=json.loads(line)
                    if msg.get('id')==n and 'method' not in msg:return msg['result']
                raise EOFError()
        try:
            send('initialize',{'clientInfo':{'name':'obra','version':'2.0','title':'Obra'},'capabilities':None},1)
            send('initialized')
            if not profile:return send('account/rateLimits/read',{'excludeResetCreditDetails':True},2)
            account=send('account/read',{'refreshToken':False},2).get('account')
            if not account or account.get('type')!='chatgpt':return dict(connected=False)
            if profile=="auth":return dict(connected=True)
            out=dict(connected=True,models=[],shortText='Cupo no disponible',detail='',bars=[])
            try:
                rows=send('model/list',{'limit':100},3)['data']
                out['models']=[r['model'] for r in rows if not r.get('hidden')]
            except (KeyError,ValueError):pass
            try:
                usage=send('account/rateLimits/read',{'excludeResetCreditDetails':True},4)
                out.update(display(usage))
            except (KeyError,ValueError,TypeError):pass
            return out
        finally:
            p.terminate()
            try:p.wait(timeout=1)
            except subprocess.TimeoutExpired:p.kill();p.wait()

def display(response):
    limits=(response.get('rateLimitsByLimitId') or {}).get('codex') or response['rateLimits']
    if limits.get('limitId') not in (None,'codex'):raise ValueError()
    short=[];detail=[];bars=[]
    for key,name in [('primary','Principal'),('secondary','Secundaria')]:
        w=limits.get(key)
        if not w:continue
        mins=w.get('windowDurationMins')
        if mins:name='Semana' if mins==10080 else (f'{mins//60}h' if mins%60==0 else f'{mins}m')
        used=w['usedPercent']
        if not 0<=used<=100:raise ValueError()
        left=100-used
        pct=f'{left:g}%'
        item=f'{name} {pct}'
        bars.append(dict(label=name,value=left))
        short.append(item)
        reset=w.get('resetsAt')
        if reset:item+=dt.datetime.fromtimestamp(reset).strftime(' (reinicia %d/%m %H:%M)')
        detail.append(item)
    if not short:raise ValueError()
    if response.get('ordinaryUsageAllowed') is False:
        short.insert(0,'Uso limitado')
        detail.insert(0,'Uso ordinario no disponible')
    return dict(bars=bars,shortText="Queda "+' · '.join(short),detail="Restante "+' · '.join(detail))

def profile():
    """Codex account plus the Claude models. Either one is enough to be connected."""
    extra=claude.connected()
    try:out=query(True)
    except Exception:
        if not extra:raise
        out=dict(connected=False)
    if extra:
        if not out['connected']:out=dict(models=[],bars=[],detail='',shortText='Claude conectado · Codex sin sesión')
        out.update(connected=True,models=out['models']+claude.MODELS)
    return out

def timeout(*args):raise TimeoutError()
if __name__=='__main__':
    signal.signal(signal.SIGALRM,timeout)
    if '--login' in sys.argv:
        try:
            subprocess.run([str(CODEX),'login'],env=client_env(),timeout=180,check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        except (OSError,subprocess.SubprocessError):sys.exit(1)
    signal.alarm(25)
    try:print(json.dumps(profile() if '--profile' in sys.argv else display(query())))
    except Exception:sys.exit(1)
