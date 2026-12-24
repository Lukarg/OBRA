"""Mantiene los mismos argumentos de obra.py sobre SFTP de OpenSSH."""
import os,subprocess,sys,tempfile
from pathlib import Path
cli=Path(__file__).resolve().with_name('obra.py')
with tempfile.TemporaryDirectory() as tmp:
    def transfer(batch):
        subprocess.run(['sftp','-oStrictHostKeyChecking=yes','-oBatchMode=yes',
                        '-b','-','obra-win'],cwd=tmp,input=batch,text=True,
                       stdout=subprocess.DEVNULL,check=True)
    transfer('get box/site.json site.json\n')
    subprocess.run([sys.executable,str(cli),*sys.argv[1:]],
                   env=dict(os.environ,OBRA_BOX=tmp),check=True)
    if (Path(tmp)/'plan.json').exists():
        transfer('put plan.json box/plan.json\n')
        print('Enviado. Usá /obra ver antes de confirmar.',file=sys.stderr)
