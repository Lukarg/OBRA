"""Build a distribution from tracked sources and the built mod only."""
from pathlib import Path
from hashlib import sha256
import subprocess,zipfile,os
root=Path(__file__).resolve().parents[1]
os.chdir(root)
files=[Path(os.fsdecode(v)) for v in subprocess.check_output(['git','ls-files','-z']).split(b'\0') if v]
files.append(Path('Obra.jar'))
dest=Path('OBRA-2.0.zip')
with zipfile.ZipFile(dest,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for p in files:
        assert not p.is_symlink() and p.is_file()
        assert not p.parts[0] in ('server','build','obra-box','.codex') and p.parts[:2]!=('pruebas','privado')
        assert p.suffix in ('.tsv','.py','.sh','.java','.md','.txt','.html','.png','.example') or str(p) in ('.gitignore','LICENSE','Obra.jar'),p
        z.write(p,'OBRA 2.0/'+str(p))
    z.writestr('OBRA 2.0/SHA256SUMS',''.join(sha256(p.read_bytes()).hexdigest()+'  '+str(p)+'\n' for p in files))
with zipfile.ZipFile(dest) as z:
    assert z.testzip() is None and z.read('OBRA 2.0/Obra.jar')==Path('Obra.jar').read_bytes()
    print(len(z.namelist()),'archivos',dest.stat().st_size,'bytes')

# A single offline file works even when opened outside the extracted directory.
import base64,json,struct
images={}
for p in sorted(Path('docs/ejemplos').glob('*.png')):
    data=p.read_bytes()
    assert p in files and data.startswith(b'\x89PNG\r\n\x1a\n') and struct.unpack('>II',data[16:24])==(1000,520),p
    source=Path('build')/('vistas' if p.name.startswith('plano-') else 'galeria')/p.name
    if source.is_file():assert source.read_bytes()==data, f'Regenerá {p}'
    images[str(p.relative_to('docs'))]='data:image/png;base64,'+base64.b64encode(data).decode()
assert len(images)==14
gallery=Path('docs/galeria.html').read_text()
for path,uri in images.items():
    gallery=gallery.replace('src="'+path+'"','src="'+uri+'"')
gallery=gallery.replace('<script>','<script>\nconst images='+json.dumps(images)+'\n')
gallery=gallery.replace("src='ejemplos/'+files[index]+'.png'","src=images['ejemplos/'+files[index]+'.png']")
assert 'src="ejemplos/' not in gallery and 'src=images[' in gallery
Path('OBRA-2.0-galeria.html').write_text(gallery)
