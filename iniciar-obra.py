#!/usr/bin/env python3
"""Launch the private test server in the foreground terminal and join through Prism."""
from pathlib import Path
import hashlib,json,os,shutil,subprocess,sys,time

ROOT=Path(__file__).resolve().parent
SERVER=ROOT/'server'
PRISM=Path(os.environ.get('PRISM',Path.home()/'.local/share/PrismLauncher'))
# The instance that instalar-cliente.sh makes, or the one from the 2.x versions with its settings.
INSTANCE='OBRA Estudio' if (PRISM/'instances/OBRA Estudio/.obra-estudio').is_file() else 'OBRA 2.0'
ADDRESS='127.0.0.1:25566'
VERSION='3.2.0'
def require(ok,message):
    if not ok:raise ValueError(message)
def settings(path):
    return dict(line.strip().split('=',1) for line in path.read_text(encoding='latin1').splitlines()
                if '=' in line and not line.strip().startswith(('#','!')))
def check(local=True):
    profile=PRISM/'instances'/INSTANCE
    require((profile/'.obra-2').is_file() or (profile/'.obra-estudio').is_file(),'Instalá primero la instancia con bash instalar-cliente.sh.')
    pack=json.loads((profile/'mmc-pack.json').read_text())
    parts={c['uid']:c['version'] for c in pack['components']}
    require(parts.get('net.minecraft')=='1.12.2' and parts.get('net.minecraftforge')=='14.23.5.2859','Revisá Minecraft y Forge en Prism.')
    mod=(ROOT/'Obra.jar').read_bytes()
    require((profile/'minecraft/mods/Obra.jar').read_bytes()==mod,'El cliente debe actualizarse. Ejecutá bash instalar-cliente.sh.')
    bridge=Path.home()/'.local/share/obra2'
    source=ROOT/'puente'
    for path in [] if not bridge.is_dir() else [*source.glob('*.py'),source/'colores.tsv',*(source/'criterios').glob('*.txt')]:
        require((bridge/path.relative_to(source)).read_bytes()==path.read_bytes(),'El puente debe actualizarse. Ejecutá bash herramientas/instalar-puente.sh.')
    require(shutil.which('prismlauncher'),'Falta el ejecutable prismlauncher.')
    print('Prism y puente verificados · '+INSTANCE+' · Forge 1.12.2 · JAR '+hashlib.sha256(mod).hexdigest()[:12],flush=True)
    if not local:return
    require((SERVER/'iniciar.sh').is_file(),'Falta la instalación local del servidor. Para entrar en otro equipo usá --cliente.')
    require((SERVER/'mods/Obra.jar').read_bytes()==mod,'El JAR del servidor difiere del cliente.')
    mc=settings(SERVER/'server.properties')
    for key,value in [('server-ip','127.0.0.1'),('server-port','25566'),('online-mode','true'),('white-list','true'),('enable-rcon','false'),('gamemode','1')]:
        require(mc.get(key)==value,'Revisá '+key+' del servidor local.')
    cfg=settings(SERVER/'obra.properties')
    allowed=json.loads((SERVER/'whitelist.json').read_text())
    players={p.strip() for p in cfg.get('player','').split(',')}
    require(players<={p['uuid'] for p in allowed},'Algún jugador de obra.properties no está en la lista blanca.')
    require((SERVER/cfg['world']).resolve()==(SERVER/mc['level-name']).resolve(),'El nombre del mundo no coincide.')
    print('Servidor local verificado · '+ADDRESS+' · lista blanca y modo online · RCON apagado',flush=True)
def running():
    for proc in Path('/proc').glob('[0-9]*'):
        try:
            if (proc/'cwd').resolve()!=SERVER or (proc/'comm').read_text().strip()!='java':continue
            if b'net.minecraftforge.fml.relauncher.ServerLaunchWrapper' in (proc/'cmdline').read_bytes().split(b'\0'):
                return True
        except (OSError,RuntimeError):pass
    return False
def booted(log,after):
    try:
        if log.stat().st_mtime_ns<after:return False
        with log.open('rb') as f:
            data=f.read(4*1024*1024)
        return (b'Done (' in data and b'For help' in data and
                b'Starting Minecraft server on 127.0.0.1:25566' in data and
                ('[OBRA2] event=ready version='+VERSION+' ').encode() in data)
    except OSError:return False
def open_prism(join=True):
    cmd=['prismlauncher']
    if 'PRISM' in os.environ:cmd+=['--dir',str(PRISM)]
    cmd+=['--launch',INSTANCE]
    if join:cmd+=['--server',ADDRESS]
    print('Abriendo '+INSTANCE+' en Prism…',flush=True)
    subprocess.Popen(cmd,stdin=subprocess.DEVNULL,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,
                     start_new_session=True)
def main(args):
    require(args in ([],['--comprobar'],['--cliente']),'Usá ./iniciar-obra.py [--comprobar|--cliente]')
    check(args!=['--cliente'])
    if args==['--comprobar']:return 0
    if args==['--cliente']:open_prism(False);return 0
    active=running()
    start=0 if active else time.time_ns()
    server=None
    if not active:
        print('Consola de OBRA · Escribí stop para guardar y cerrar el servidor.',flush=True)
        server=subprocess.Popen(['bash','iniciar.sh'],cwd=SERVER)
    else:print('Servidor ya iniciado. Se conserva la consola original.',flush=True)
    until=time.monotonic()+180
    while time.monotonic()<until:
        if server and server.poll() is not None or not server and not running():
            print('El servidor terminó antes de completar el arranque. Revisá server/logs/latest.log.',file=sys.stderr)
            return 1
        if booted(SERVER/'logs/latest.log',start):
            open_prism()
            break
        time.sleep(.5)
    else:
        print('No se confirmó el arranque en 180 s. La consola sigue disponible. Revisá la versión de Obra.',flush=True)
        if server:server.wait()
        return 1
    return server.wait() if server else 0
if __name__=='__main__':
    try:result=main(sys.argv[1:])
    except KeyboardInterrupt:sys.exit(130)
    except (ValueError,OSError,KeyError) as exc:
        print(str(exc) if type(exc)==ValueError else 'Instalación incompleta. Consultá README.md.',file=sys.stderr)
        result=1
    if result and sys.stdin.isatty() and len(sys.argv)==1:
        try:input('Presioná Enter para cerrar la consola…')
        except (KeyboardInterrupt,EOFError):pass
    sys.exit(result)
