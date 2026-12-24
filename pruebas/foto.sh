#!/usr/bin/env bash
set -e
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
javac --release 8 -Xlint:-options -cp "build:$C:$D" -d "$tmp" pruebas/java/obra/PhotoTest.java pruebas/java/FieldTest.java
"$J" -Djava.awt.headless=true -cp "$tmp:build/vanilla:$C:$D:$L/org/lwjgl/lwjgl/lwjgl/2.9.4-nightly-20150209/lwjgl-2.9.4-nightly-20150209.jar" FieldTest
cat >"$tmp/wl-paste" <<'SH'
#!/bin/bash
if [ "$1" = --list-types ];then echo image/png;else cat "$PHOTO";fi
SH
chmod +x "$tmp/wl-paste"
export PHOTO="$tmp/photo.png"
PATH="$tmp:$PATH" "$J" -Djava.awt.headless=true -cp "build:$tmp" obra.PhotoTest "$PHOTO"
PYTHONPATH=puente python3 - <<'PY'
import pedir,os,base64
from pathlib import Path
from unittest.mock import patch
p=Path(os.environ['PHOTO'])
s=dict(a=[0,0,0],mode='aire',scan={'0,1,0':'0:0'},design={},token='test')
paths=[]
def fake(cmd,**kw):
    path=Path(cmd[cmd.index('--image')+1])
    paths.append(path)
    assert path.read_bytes()==p.read_bytes()
    assert b'puente' in kw['input']
    Path(cmd[cmd.index('-o')+1]).write_text('{"ops":["box base 0 1 0 0 1 0 4:0"]}')
    assert '--json' in cmd
    return pedir.subprocess.CompletedProcess(cmd,0,stdout=b'')
with patch.object(pedir.subprocess,'run',fake):
    out=pedir.generate(s,'puente',photo=base64.b64encode(p.read_bytes()).decode())
assert out['blocks']=={'0,1,0':'4:0'} and not paths[0].exists()
print('PASS argumento --image, diseño simulado y eliminación del archivo')
PY
