#!/usr/bin/env bash
# Sólo instala OBRA 2.0 en una instancia separada, sin copiar cuentas, mundos ni mods.
set -euo pipefail
umask 077
cd "$(dirname "$(realpath "$0")")"
P="${PRISM:-$HOME/.local/share/PrismLauncher}"
base="$P/instances/${1:-1.12.2 Forge}"
inst="$P/instances/OBRA 2.0"
root="$HOME/.local/share/obra2"
test -s Obra.jar || { echo 'Falta Obra.jar. Ejecutá bash build.sh'; exit 1; }
test -f "$base/mmc-pack.json" || { echo "Falta la instancia de referencia $base"; exit 1; }
test -x "$HOME/.local/bin/codex" || echo "Aviso: falta ~/.local/bin/codex. Solo estarán disponibles los perfiles locales."
python3 - "$P" "$base" "$inst" <<'PY'
from pathlib import Path
import json,sys,struct
p,base,inst=map(Path,sys.argv[1:])
cfg=json.loads((base/'mmc-pack.json').read_text())
parts={c['uid']:c.get('version') for c in cfg['components']}
if parts.get('net.minecraft')!='1.12.2' or parts.get('net.minecraftforge')!='14.23.5.2859':
    sys.exit('La referencia debe ser 1.12.2 con Forge 14.23.5.2859')
if inst.is_symlink() or inst.exists() and not (inst/'.obra-2').is_file():
    sys.exit('Ya existe otra instancia OBRA 2.0. Se conserva sin cambios.')
if not inst.exists():
    inst.mkdir()
    (inst/'.obra-2').touch()
game=inst/'minecraft'
(game/'mods').mkdir(parents=True,exist_ok=True)
if not (inst/'mmc-pack.json').exists():
    cfg['components']=[c for c in cfg['components'] if c['uid'] in ('org.lwjgl','net.minecraft','net.minecraftforge')]
    (inst/'mmc-pack.json').write_text(json.dumps(cfg,indent=4))
if not (inst/'instance.cfg').exists():
    java=next(iter(sorted((p/'java').glob('azul*z*8.0*/bin/java'))),None)
    settings='[General]\nInstanceType=OneSix\nname=OBRA 2.0\niconKey=grass\nOverrideMemory=true\nMinMemAlloc=512\nMaxMemAlloc=4096\n'
    if java:settings+=f'OverrideJavaLocation=true\nJavaPath={java}\n'
    (inst/'instance.cfg').write_text(settings)
if not (game/'servers.dat').exists():
    def s(text):
        b=text.encode();return struct.pack('>H',len(b))+b
    def string(key,v):return b'\x08'+s(key)+s(v)
    # Uncompressed NBT, TAG_List of TAG_Compound, one loopback entry.
    (game/'servers.dat').write_bytes(b'\x0a'+s('')+b'\x09'+s('servers')+b'\x0a'+struct.pack('>i',1)+
        string('name','OBRA 2.0 local')+string('ip','127.0.0.1:25566')+b'\x00\x00')
PY
mkdir -p "$root/criterios"
for f in muralla.py texturas.py colores.tsv columnas.py pedir.py cupo.py arquitectura.py etapas.py proyecto.py vistas.py materiales.py isla.py paisaje.py taller.py consumo.py direccion.py criterios/*.txt; do
 install -m600 "$f" "$root/$f.new"
 mv "$root/$f.new" "$root/$f"
done
(cd "$root"; python3 -B -c 'import pedir,cupo,direccion; assert direccion.valid(direccion.preset("gótico",{}))')
mods="$inst/minecraft/mods"
install -m644 Obra.jar "$mods/Obra.jar.new"
mv "$mods/Obra.jar.new" "$mods/Obra.jar"
cmp -s "$mods/Obra.jar" Obra.jar
echo "Instalado en $inst. Reiniciá Prism y abrí OBRA 2.0."
