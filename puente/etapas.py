"""Local, restartable design jobs. Server tokens are never reused."""
from materiales import options
import fcntl, columnas, muralla
import hashlib
import re
import json
import os
import random
from pathlib import Path
import subprocess
import sys
import tempfile
import time
from arquitectura import compile_plan, BadOperation,Misplaced

JOBS=Path.home()/'.local/share/obra2/proyectos'
MAX_STAGES=8
SECONDS=1200
MAX_OPS=512
class JobError(Exception):
    def __init__(self,code):self.code=code

def progress(text):
    if os.environ.get('OBRA_STATUS')=='1':
        print('OBRA '+text,file=sys.stderr,flush=True)

def digest(obj):
    raw=json.dumps(obj,sort_keys=True,separators=(',',':')).encode()
    return hashlib.sha256(raw).hexdigest()

def store(path,data):
    with tempfile.NamedTemporaryFile(mode='w',dir=path.parent,delete=False) as f:
        json.dump(data,f,ensure_ascii=False)
        f.flush()
        os.fsync(f.fileno())
    os.replace(f.name,path)

def anchor(site):
    # Ignore unrelated block updates, never mix worlds, orientations or revisions.
    return digest({k:v for k,v in site.items() if k not in ('token','scan','columns')})

def footprint(site,plan):
    return digest({k:columnas.read(site,k) for k in plan['blocks'].keys() | site['design'].keys()})

def run(req,infer,authenticate):
    site=req['site']
    # One draft per world, dimension and first mark. Full fingerprint protects
    # against edits, stale captures, different orientations and changed zones.
    slot=digest([site['world'],site['dim'],site['a']])
    fingerprint=digest({k:v for k,v in site.items() if k!='token'})
    JOBS.mkdir(mode=0o700,parents=True,exist_ok=True)
    path=JOBS/(slot+'.json')
    with open(JOBS/(slot+'.lock'),'a') as lock:
        try:fcntl.flock(lock,fcntl.LOCK_EX|fcntl.LOCK_NB)
        except BlockingIOError:raise JobError(20)
        now=time.time()
        for old in JOBS.glob('*.json'):
            try:
                if now-old.stat().st_mtime>7*86400:old.unlink(missing_ok=True)
            except FileNotFoundError:pass
        from proyecto import focus
        photo=req.get('photo')
        def mural(job,photo):
            started=time.monotonic()
            progress('Midiendo el contorno del hueco')
            diagnostic(path,1,started,'muralla_inicio')
            try:
                plan=muralla.design(site,job,photo,infer,progress,lambda:store(path,job))
            except (ValueError,KeyError,TypeError) as err:
                diagnostic(path,1,started,'muralla_fallo',**failure(err,[]))
                raise
            diagnostic(path,1,started,'muralla_lista',blocks=len(plan['blocks']),local=plan['localEdit'])
            return plan
        if req.get('resume'):
            if not path.is_file():raise JobError(16)
            job=json.loads(path.read_text())
            for field in ('use','ban','strict','scale'):
                if field in req.get('options',{}):job['options'][field]=req['options'][field]
            if 'muralla' in job:
                if job['signature']!=fingerprint:raise JobError(17)
                return mural(job,None)
            if job['signature']!=fingerprint:
                if not job['ops'] and not job['step'] and not job['done']:
                    # No geometry to reuse. Restart the original request on this fresh capture.
                    if job['image'] and not photo:raise JobError(18)
                    if job['options'].get('focus')!=focus(site,job['prompt']):raise JobError(17)
                    progress('Reintentando primera etapa con terreno actualizado')
                else:
                    if job.get('anchor')!=anchor(site):raise JobError(17)
                    try:
                        checked=compile_plan(site,job['ops'],job['options'],final=job['done'])
                    except (ValueError,KeyError,IndexError,TypeError,OverflowError):
                        raise JobError(17) from None
                    if footprint(site,checked)!=job.get('footprint'):raise JobError(17)
                    progress('Plano verificado sobre el terreno actualizado')
                job.update(signature=fingerprint,anchor=anchor(site))
            if job['done']:
                progress('Validando plano guardado')
                plan=compile_plan(site,job['ops'],job['options'])
                if job['options'].get('critique') and not job.get('checked'):
                    authenticate()
                    return critique(site,job,plan,infer,path)
                return plan
            if not job['ops'] and job['image'] and not photo:raise JobError(18)
            if job['ops']:photo=None
        else:
            job=dict(signature=fingerprint,anchor=anchor(site),prompt=req['prompt'],model=req.get('model'),
                     options=options(req.get('options',{}),req['prompt']),image=bool(photo),ops=[],step=0,
                     next='',done=False)
        if not req.get('resume'):
            name=focus(site,job['prompt'])
            try:last=json.loads(path.read_text()) if path.is_file() else {}
            except ValueError:last={}
            if job['options']['styled'] and not name and (not site['design'] or job['options'].get('revision')=='completa'):
                job['options'].update(variant=(last.get('options',{}).get('variant',-1)+1)%3,look=random.randrange(1<<16))
            elif site['design'] and last.get('options'):
                # A wing added later belongs to the same building.
                before=last['options'];job['options'].update({k:before[k] for k in ('variant','look') if k in before})
                if job['options'].get('style','auto')=='auto':
                    job['options']['theme']=next((c.split()[1] for c in reversed(last['ops']) if c.startswith('style ')),before.get('theme',job['options']['theme']))
            if name:job['options']=dict(job['options'],focus=name,revision='parcial')
        progress('Comprobando cuenta')
        authenticate()
        if not req.get('resume'):store(path,job)
        if not job['ops'] and muralla.matches(site,job['prompt']):
            return mural(job,photo)
        return critique(site,job,advance(site,job,photo,infer,path),infer,path)

def diagnostic(path,step,started,event,**values):
    # Only structured technical metadata. Never log provider output, prompt, photos or tokens.
    try:
        target=path.with_suffix('.log')
        if target.exists() and target.stat().st_size>131072:target.replace(target.with_suffix('.old.log'))
        row=dict(time=time.strftime('%Y-%m-%dT%H:%M:%S%z'),stage=step,event=event,
                 seconds=round(time.monotonic()-started,2),**values)
        with os.fdopen(os.open(target,os.O_APPEND|os.O_CREAT|os.O_WRONLY,0o600),'a') as stream:
            print(json.dumps(row,ensure_ascii=False),file=stream)
    except OSError:pass

def failure(exc,commands):
    info=dict(error=type(exc).__name__)
    if isinstance(exc,BadOperation):
        info['order']=exc.label
        idx=int(exc.label.split()[0])-1
        cmd=commands[idx] if idx<len(commands) else None
        args=cmd.split() if isinstance(cmd,str) and len(cmd)<=200 else []
        cause=str(exc.__cause__)
        if cause.startswith('Material inválido'):info['reason']='Material no admitido o paleta sin definir'
        elif cause.startswith('box requiere'):info['reason']=cause
        elif cause.startswith(('La pieza','volumen','torreon','entrada','ritmo','techo','altura de','El primer','Falta el nombre')):info['reason']=cause
        elif cause.startswith('invalid literal'):info['reason']='Coordenada no entera'
        elif cause=='Coordenada excesiva':info['reason']=cause
        else:info['reason']='Revisá sintaxis y argumentos'
        if args and args[0]=='palette' and cause.startswith('Material inválido '):
            invalid=cause.rsplit(' ',1)[-1]
            if re.fullmatch(r'[0-9]{1,3}:[0-9]{1,2}',invalid):info['material']=invalid
        if args and args[0]=='box':
            info['arity']=len(args)-2
            info['coordinates']=[a if re.fullmatch(r'-?[0-9]{1,4}',a) else '?' for a in args[2:8]]
            if len(args)==9 and re.fullmatch(r'[0-9]{1,3}:[0-9]{1,2}',args[-1]):info['material']=args[-1]
    elif str(exc) in ('Destino ocupado','Fuera de la captura','Fuera de presupuesto','Piezas superpuestas','Plano vacío','Cambio externo'):
        info['reason']=str(exc)
    return info

def repair(site,job,ops,infer,n,photo):
    """Fix only the orders that do not compile. A full redo costs the whole answer again."""
    bad={};misplaced=False
    while True:
        kept=[(i,c) for i,c in enumerate(ops) if i not in bad]
        commands=job['ops']+[c for _,c in kept]
        try:compile_plan(site,commands,job['options'],final=False)
        except BadOperation as exc:
            at=int(exc.label.split()[0])-1-len(job['ops'])
            if not 0<=at<len(kept) or len(bad)==24:return None
            i,cmd=kept[at];info=failure(exc,commands);misplaced|=isinstance(exc,Misplaced)
            bad[i]=dict(orden=str(cmd)[:200],error=info['reason'] if not str(exc.__cause__).startswith('Material') else str(exc.__cause__)+' no existe. Usá un rol, una paleta ya definida o ID:meta de CATÁLOGO')
        except (ValueError,KeyError,TypeError,IndexError,OverflowError):break
        else:break
    # A misplaced piece with nothing else to keep is a new design, and it needs the photo.
    if not bad or len(bad)==len(ops) and misplaced:return None
    progress(f'Corrigiendo {len(bad)} de {len(ops)} órdenes')
    order=sorted(bad)
    stage=dict(numero=n,ultima=True,max_ordenes=len(bad),anteriores=[],continuacion='',correccion='',arreglo=[bad[i] for i in order])
    try:fixed=infer(site,job['prompt'],job['model'],photo,job['options'],stage=stage)['ops']
    except (ValueError,KeyError,TypeError,subprocess.TimeoutExpired):return None
    if not isinstance(fixed,list) or len(fixed)!=len(order):return None
    ops=list(ops)
    for i,cmd in zip(order,fixed):ops[i]=cmd
    return ops

def prune(site,job,ops):
    """An ornament that still does not fit is left out. It should not cost the whole building."""
    ops=list(ops);omitted=[]
    while True:
        try:compile_plan(site,job['ops']+ops,job['options'],final=False);return ops,omitted
        except BadOperation as exc:
            at=int(exc.label.split()[0])-1-len(job['ops'])
            if len(omitted)==3 or not 0<=at<len(ops) or exc.label.split()[1] not in ('box','line','wall','pillars','arch','window','arbol','jardin','estanque','cascada','mueble','relieve'):raise
            cmd=ops.pop(at).split();omitted.append(cmd[1] if len(cmd)>1 else cmd[0])

def sketch(site,job,infer,path):
    """One short answer with no coordinates. Anything it cannot express returns None and takes the full guide."""
    import croquis
    started=time.monotonic();progress('Croquis · unos segundos')
    try:
        result=infer(site,job['prompt'],job['model'],None,job['options'],stage=dict(numero=1,croquis=True))
        ops,plan=croquis.build(site,result['ops'],job['options'])
    except (ValueError,KeyError,TypeError,IndexError,AttributeError,OverflowError,subprocess.TimeoutExpired) as exc:
        diagnostic(path,1,started,'croquis_no',error=type(exc).__name__,reason=str(exc)[:60] if isinstance(exc,croquis.Full) else '')
        return None
    missing=str(result.get('falta') or '').strip()[:300]
    if job['options'].get('quality')=='maxima':
        # Sketches share a compiler, so what makes this one unique is asked for separately.
        missing+=(' y ' if missing else '')+('de 6 a 24 órdenes de detalle que cuenten qué es este edificio y no saldrían en otro: un remate, un taller afuera, un muelle, un cartel de bloques, carga apilada, un patio. '
            'Usá las coordenadas de las órdenes anteriores. No tapes puertas, ventanas ni el camino, y no repitas lo que ya está')
    diagnostic(path,1,started,'croquis',orders=len(ops),blocks=len(plan['blocks']))
    job.update(ops=ops,step=1,done=not missing,anchor=anchor(site),footprint=footprint(site,plan),
               next='El edificio ya está terminado. Agregá únicamente: '+missing if missing else '')
    store(path,job);progress(f"Croquis listo · {len(plan['blocks'])} bloques")
    return plan

def advance(site,job,photo,infer,path):
    import croquis
    plan=sketch(site,job,infer,path) if job['step']==0 and croquis.wanted(site,job,photo) else None
    while not job['done']:
        retry_left=True
        n=job['step']+1
        if n>MAX_STAGES:raise JobError(19)
        correction=''
        while True:
            remaining=MAX_OPS-len(job['ops'])
            if remaining<1:raise JobError(19)
            limit=min(remaining,32 if correction else 64)
            label='Corrigiendo' if correction else 'Etapa'
            progress(f"{label} {n} · {len(job['ops'])} órdenes guardadas")
            stage=dict(numero=n,ultima=n==MAX_STAGES or remaining<=limit,
                       max_ordenes=limit,anteriores=job['ops'],continuacion=job['next'],
                       correccion=correction)
            if len(job['ops'])>96:
                from proyecto import index
                if plan is None:plan=compile_plan(site,job['ops'],job['options'],final=False)
                stage['indice']=index(dict(site,design=plan['blocks'],parts=plan['parts']))
                stage['anteriores']=[c for c in job['ops'][:-48] if c.split()[0] in ('style','template','freeze','link','zone','palette')]+job['ops'][-48:]
                stage['resumen']=True
            started=time.monotonic()
            commands=[]
            diagnostic(path,n,started,'inicio',retry=bool(correction))
            try:
                result=infer(site,job['prompt'],job['model'],photo if n==1 else None,
                             job['options'],stage=stage)
                ops=result['ops']
                if not isinstance(ops,list) or not ops:raise ValueError('Plano vacío')
                if len(ops)>limit:raise ValueError('Demasiadas órdenes en la etapa')
                done=result['done']
                if type(done)!=bool or not isinstance(result['next'],str):raise ValueError('Formato')
                if not done and (stage['ultima'] or not result['next'].strip()):
                    raise ValueError('Terminá el plano en esta etapa')
                progress(f'Validando etapa {n}')
                commands=job['ops']+ops
                try:plan=compile_plan(site,commands,job['options'],final=done)
                except BadOperation as exc:
                    diagnostic(path,n,started,'orden',**failure(exc,commands))
                    ops=repair(site,job,ops,infer,n,None) if retry_left else None
                    if ops is None:raise
                    ops,left=prune(site,job,ops)
                    commands=job['ops']+ops
                    plan=compile_plan(site,commands,job['options'],final=done)
                    if left:job['omitted']=job.get('omitted',[])+left
                if not done and len(commands)>=MAX_OPS:raise ValueError('Terminá el plano')
                break
            except (subprocess.CalledProcessError,OSError) as exc:
                diagnostic(path,n,started,'fallo',error=type(exc).__name__,code=getattr(exc,'returncode',None))
                raise
            except (ValueError,KeyError,TypeError,IndexError,OverflowError,subprocess.TimeoutExpired) as exc:
                info=failure(exc,commands)
                diagnostic(path,n,started,'fallo',**info)
                if not retry_left or str(exc)=='Paleta incompatible':raise
                retry_left=False
                if isinstance(exc,subprocess.TimeoutExpired):
                    correction='La llamada anterior agotó el tiempo. Simplificá la etapa con operaciones amplias.'
                else:
                    reason='Orden inválida '+exc.label if isinstance(exc,BadOperation) else str(exc)[:80]
                    correction='Rehacé únicamente esta etapa. Error de validación: '+reason
                    if hasattr(exc,'obstacle'):
                        correction+=' '+exc.obstacle
                    if isinstance(exc,BadOperation):
                        if exc.label.endswith(' line') and not hasattr(exc,'obstacle'):
                            correction+=' line requiere nombre, seis coordenadas enteras y un material. Ejemplo: line viga 0 5 0 4 5 0 17:4.'
                        correction+=' '+json.dumps(info,ensure_ascii=False)
                        if info.get('material','').startswith(('54:', '146:', '61:', '62:')):
                            correction+=' Sin cofres ni hornos reales. Usá mueble para simular almacenamiento.'
                        if info.get('material') in ('8:0','9:0','18:0'):
                            correction+=' Usá estanque o cascada para agua, jardin para plantas o arbol para hojas.'
        diagnostic(path,n,started,'validado',orders=len(commands),blocks=len(plan['blocks']),variants=len(set(plan['blocks'].values())))
        job.update(ops=commands,step=n,done=done,next=result['next'][:1800],
                   anchor=anchor(site),footprint=footprint(site,plan))
        store(path,job)
        progress(f"Etapa {n} guardada · {len(plan['blocks'])} bloques")
    if job.get('omitted'):plan['omitted']=job['omitted']
    return plan

def critique(site,job,plan,infer,path):
    """Only replace a validated checkpoint with another complete, valid plan."""
    if not job['options'].get('critique') or job.get('checked'):return plan
    from vistas import render
    from arquitectura import summary
    progress('Revisión visual · segunda consulta')
    image=render(plan)
    if not image:return plan
    stage=dict(numero=job['step']+1,ultima=True,max_ordenes=min(32,MAX_OPS-len(job['ops'])),
               anteriores=job['ops'],continuacion=summary(site,plan),correccion='visual')
    try:
        result=infer(site,job['prompt']+' Revisá las vistas del plano actual, no son referencia externa. Corregí sólo fallos claros de proporción, apoyos o accesos mediante órdenes adicionales. Si está bien, ops vacía.',job['model'],image,job['options'],stage=stage)
        extra=result['ops'];omitted=plan.get('omitted')
        if extra and result['done'] is True and len(extra)<=stage['max_ordenes']:
            commands=job['ops']+extra
            plan=compile_plan(site,commands,job['options'])
            if omitted:plan['omitted']=omitted
            job['ops']=commands
        job['checked']=True
        job['footprint']=footprint(site,plan)
        store(path,job)
    except (ValueError,KeyError,IndexError,TypeError,OverflowError,subprocess.SubprocessError,OSError):
        progress('Revisión fallida · conservando original')
        plan['fallback']=True
    return plan
