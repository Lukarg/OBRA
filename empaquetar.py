"""Build a distribution from tracked sources and the built mod only."""
from pathlib import Path
from hashlib import sha256
import subprocess,zipfile,os
root=Path(__file__).resolve().parent
os.chdir(root)
files=[Path(os.fsdecode(v)) for v in subprocess.check_output(['git','ls-files','-z']).split(b'\0') if v]
files.append(Path('Obra.jar'))
dest=Path('OBRA-2.0.zip')
with zipfile.ZipFile(dest,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for p in files:
        assert not p.is_symlink() and p.is_file()
        assert not p.parts[0] in ('server','pruebas','build','obra-box','.codex')
        assert p.suffix in ('.tsv','.py','.sh','.java','.md','.txt','.html','.png','.example') or str(p) in ('.gitignore','Obra.jar'),p
        z.write(p,'OBRA 2.0/'+str(p))
    z.writestr('OBRA 2.0/SHA256SUMS',''.join(sha256(p.read_bytes()).hexdigest()+'  '+str(p)+'\n' for p in files))
with zipfile.ZipFile(dest) as z:
    assert z.testzip() is None and z.read('OBRA 2.0/Obra.jar')==Path('Obra.jar').read_bytes()
    print(len(z.namelist()),'archivos',dest.stat().st_size,'bytes')
