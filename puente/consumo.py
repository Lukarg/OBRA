"""Count CLI calls and numeric usage only. Never serialize a CLI event or a prompt."""
import json,os,subprocess,time
from pathlib import Path
from collections import Counter
ROOT=Path.home()/'.local/share/obra2'
FIELDS=('input_tokens','cached_input_tokens','output_tokens','reasoning_output_tokens')
def client_env():
    # This integration uses ChatGPT or Claude subscriptions. Do not silently bill API credentials from Prism.
    return {k:v for k,v in os.environ.items()
            if k not in {'OPENAI_API_KEY','CODEX_API_KEY','OPENAI_BASE_URL','OPENAI_ORG_ID','OPENAI_PROJECT_ID',
                         'ANTHROPIC_API_KEY','ANTHROPIC_AUTH_TOKEN','ANTHROPIC_BASE_URL',
                         'CLAUDE_CODE_USE_BEDROCK','CLAUDE_CODE_USE_VERTEX','CLAUDE_CODE_USE_FOUNDRY'}}
class Usage:
    def __init__(self):
        self.total=Counter()
    def call(self,cmd,data,timeout,cwd,kind,claude=None):
        # claude carries the stdin of its CLI. data is still the text that gets counted.
        answer=None
        start=time.monotonic()
        row=dict(calls=1,chars=len(data),reported=0)
        self.total['calls']+=1
        self.total['chars']+=len(data)
        try:
            result=subprocess.run(cmd if claude else [*cmd[:2],'--json',*cmd[2:]],input=(claude or data).encode(),timeout=timeout,
                                  cwd=cwd,env=client_env(),stdout=subprocess.PIPE,stderr=subprocess.DEVNULL)
            for line in result.stdout.splitlines():
                try:event=json.loads(line)
                except (ValueError,UnicodeError):continue
                if not isinstance(event,dict) or event.get('type')!=('result' if claude else 'turn.completed'):continue
                if claude and not event.get('is_error'):answer=event.get('structured_output')
                report=event.get('usage')
                if not isinstance(report,dict):continue
                if claude:
                    cached=report.get('cache_read_input_tokens') or 0
                    report=dict(input_tokens=(report.get('input_tokens') or 0)+(report.get('cache_creation_input_tokens') or 0)+cached,
                                cached_input_tokens=cached,output_tokens=report.get('output_tokens'))
                if all(type(report.get(k))==int and report[k]>=0 for k in ('input_tokens','output_tokens')):
                    row['reported']=1
                    for k in FIELDS:
                        if type(report.get(k))==int and report[k]>=0:row[k]=row.get(k,0)+report[k]
            row['exit']=result.returncode
            result.check_returncode()
            return answer
        except OSError:
            self.total['calls']-=1
            self.total['chars']-=len(data)
            row.update(calls=0,chars=0,unavailable=True)
            raise
        finally:
            for k in (*FIELDS,'reported'):
                if k in row:self.total[k]+=row[k]
            row['ms']=round(1000*(time.monotonic()-start))
            self.log(kind,row)
    def log(self,kind,values):
        try:
            ROOT.mkdir(mode=0o700,parents=True,exist_ok=True)
            dest=ROOT/'uso.jsonl'
            if dest.exists() and dest.stat().st_size>1048576:dest.replace(ROOT/'uso-anterior.jsonl')
            with os.fdopen(os.open(dest,os.O_APPEND|os.O_CREAT|os.O_WRONLY,0o600),'a') as f:
                print(json.dumps(dict(ts=int(time.time()),kind=kind,**values),separators=(',',':')),file=f)
        except OSError:pass
    def summary(self):
        n=self.total['calls']
        if not n:return 'Local · 0 tokens'
        if self.total['reported']!=n:return f'{n} consulta(s) · uso s/d'
        return f"{n}× {self.total['input_tokens']} in · {self.total['output_tokens']} out"
usage=Usage()
