"""Claude CLI as an alternative to Codex. The model name picks the provider, so nothing else needs configuring."""
import base64,json,re,subprocess
from pathlib import Path
from consumo import usage,client_env

CLI=Path.home()/'.local/bin/claude'
MODELS=['opus','sonnet','haiku']

def wanted(model,codex):
    """Codex stays the default. Without a chosen model, use Claude only when Codex is not installed."""
    if model:return bool(re.fullmatch(r'(opus|sonnet|haiku|fable|claude-[a-z0-9.-]{1,80})',model))
    return not Path(codex).exists() and CLI.exists()

def connected():
    # Same rule as the ChatGPT account: subscription only, never silent API billing.
    try:
        raw=subprocess.run([str(CLI),'auth','status'],env=client_env(),stdin=subprocess.DEVNULL,
                           stdout=subprocess.PIPE,stderr=subprocess.DEVNULL,timeout=8).stdout
        info=json.loads(raw)
        return info.get('loggedIn') is True and info.get('authMethod')=='claude.ai'
    except (OSError,ValueError,AttributeError,subprocess.SubprocessError):return False

def ask(guide,data,schema,photo,model,effort,timeout,cwd,kind):
    """One request without tools, project files, MCP servers or a saved session. Returns the structured answer.
    The guide never changes between requests, so as a system prompt the provider reuses it from cache."""
    content=[dict(type='text',text=data)]
    if photo:content.insert(0,dict(type='image',source=dict(type='base64',media_type='image/png',data=photo)))
    cmd=[str(CLI),'-p','--safe-mode','--restricted','--strict-mcp-config','--disable-slash-commands','--tools','',
         '--no-session-persistence','--input-format','stream-json','--output-format','stream-json','--verbose',
         '--effort',effort,'--system-prompt',guide,
         '--json-schema',json.dumps(schema,separators=(',',':')),
         # Measured on the same castle: sonnet 59 s, the account default 147 s with twice the tokens.
         '--model',model or 'sonnet']
    raw=json.dumps(dict(type='user',message=dict(role='user',content=content)))+'\n'
    answer=usage.call(cmd,guide+data,timeout,cwd,kind,claude=raw)
    if not isinstance(answer,dict):raise ValueError('Respuesta sin datos')
    return answer
