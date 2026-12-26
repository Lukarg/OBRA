"""Exercise the local launcher with fake Java and Prism, never open a window from tests."""
import importlib.util, os, tempfile
from pathlib import Path
from unittest.mock import patch, Mock
spec=importlib.util.spec_from_file_location('inicio',Path(__file__).resolve().parents[2]/'iniciar-obra.py')
app=importlib.util.module_from_spec(spec)
spec.loader.exec_module(app)
assert 'VERSION="'+app.VERSION+'"' in Path('mod/obra/Obra.java').read_text()
with tempfile.TemporaryDirectory() as tmp:
    app.SERVER=Path(tmp)
    log=app.SERVER/'logs/latest.log'
    log.parent.mkdir()
    assert not app.booted(log,0)
    start='Starting Minecraft server on '+app.ADDRESS
    done='[Server thread/INFO] [net.minecraft.server.dedicated.DedicatedServer]: Done (1.25s)! For help, type "help" or "?"'
    ready='[OBRA2] event=ready version='+app.VERSION+' protocol=2'
    for lines in ([start,ready],[start,done],[start,ready.replace(app.VERSION,'0.0.1'),done],[start.replace('25566','25565'),ready,done]):
        log.write_text('\n'.join(lines)); assert not app.booted(log,0)
    log.write_text('\n'.join([ready,start,done]))
    assert app.booted(log,0) and not app.booted(log,log.stat().st_mtime_ns+1)
    with patch.object(app,'check') as check,patch.object(app,'running',return_value=False) as running,patch.object(app.subprocess,'Popen') as spawn,patch.object(app.time,'time_ns',return_value=0):
        child=Mock();child.wait.return_value=0;child.poll.return_value=None
        spawn.return_value=child
        assert app.main([])==0 and spawn.call_count==2
        assert spawn.call_args_list[0].args[0]==['bash','iniciar.sh']
        assert spawn.call_args.args[0][-4:]==['--launch',app.INSTANCE,'--server',app.ADDRESS]
        spawn.reset_mock();running.return_value=True
        assert app.main([])==0 and spawn.call_count==1 and spawn.call_args.args[0][0]=='prismlauncher'
        spawn.reset_mock();running.return_value=False
        assert app.main(['--comprobar'])==0 and not spawn.called
        assert app.main(['--cliente'])==0 and '--server' not in spawn.call_args.args[0]
        spawn.reset_mock();child.poll.return_value=1
        assert app.main([])==1 and spawn.call_count==1
print('PASS consola local, instancia activa, solo cliente, puerto, versión y rechazo de un inicio fallido')
