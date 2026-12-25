"""Build a distribution from tracked sources and the built mod only."""
from pathlib import Path
from hashlib import sha256
import subprocess,zipfile,os,tempfile
root=Path(__file__).resolve().parents[1]
os.chdir(root)
def tracked(*args):
    return [Path(os.fsdecode(v)) for v in subprocess.check_output(['git','ls-files','-z',*args]).split(b'\0') if v]

# Validate before opening the output, including when Python runs with -O.
if tracked('-ci','--exclude-per-directory=.gitignore'):
    raise SystemExit('Hay archivos locales agregados a Git. Revisá git ls-files -ci --exclude-per-directory=.gitignore')
if subprocess.run(['git','diff','--quiet','HEAD','--']).returncode:
    raise SystemExit('Guardá los cambios de los archivos versionados en un commit antes de empaquetar.')
files=tracked()
for p in files:
    if p.suffix in ('.png','.jpg'):
        allowed=p==Path('docs/interfaz.png') or p.parent==Path('docs/ejemplos')
    else:
        allowed=p.suffix in ('.tsv','.py','.sh','.java','.md','.txt','.html') or str(p) in ('.gitignore','LICENSE','obra.properties.example')
    if not allowed or any(part.startswith('.') and part!='.gitignore' for part in p.parts):
        raise SystemExit('Archivo fuera de la distribución pública. Revisá git ls-files.')
files.append(Path('Obra.jar'))
for p in files:
    if not p.is_file() or p.resolve()!=root/p:
        raise SystemExit('Falta un archivo o hay un enlace simbólico en el paquete.')
dest=Path('OBRA-2.0.zip')
with tempfile.TemporaryDirectory(dir=root) as tmp:
    archive=Path(tmp)/dest
    with zipfile.ZipFile(archive,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
        for p in files:
            z.write(p,'OBRA 2.0/'+str(p))
        z.writestr('OBRA 2.0/SHA256SUMS',''.join(sha256(p.read_bytes()).hexdigest()+'  '+str(p)+'\n' for p in files))
    with zipfile.ZipFile(archive) as z:
        if z.testzip() or z.read('OBRA 2.0/Obra.jar')!=Path('Obra.jar').read_bytes():
            raise SystemExit('Paquete inválido')
    archive.replace(dest)
    print(len(files)+1,'archivos',dest.stat().st_size,'bytes')

# A single offline file works even when opened outside the extracted directory.
import base64,json,struct
images={}
for p in sorted(p for p in files if p.parent==Path('docs/ejemplos') and p.suffix=='.png'):
    data=p.read_bytes()
    assert p in files and data.startswith(b'\x89PNG\r\n\x1a\n') and struct.unpack('>II',data[16:24])==(1000,520),p
    images[str(p.relative_to('docs'))]='data:image/png;base64,'+base64.b64encode(data).decode()
assert len(images)==14
gallery=Path('docs/galeria.html').read_text()
for path,uri in images.items():
    gallery=gallery.replace('src="'+path+'"','src="'+uri+'"')
gallery=gallery.replace('<script>','<script>\nconst images='+json.dumps(images)+'\n')
gallery=gallery.replace("src='ejemplos/'+files[index]+'.png'","src=images['ejemplos/'+files[index]+'.png']")
assert 'src="ejemplos/' not in gallery and 'src=images[' in gallery
with tempfile.TemporaryDirectory(dir=root) as tmp:
    out=Path(tmp)/'OBRA-2.0-galeria.html'
    out.write_text(gallery)
    out.replace(out.name)
