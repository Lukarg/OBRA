#!/usr/bin/env bash
# Edición a mano. La tabla de giros sale del puente, para que las dos no se separen nunca.
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
PYTHONPATH=puente python3 - >build/giros.txt <<'PY'
from arquitectura import transform
from texturas import STAIRS,DOORS
ids={*STAIRS,*DOORS,1,5,17,26,44,96,107,126,155,162,167,170,202,216,*range(183,188),*range(235,251)}
for i in sorted(ids):
    for m in range(16):
        v=f'{i}:{m}'
        # Bark on every side has no direction, and quartz above 4 does not exist.
        if i==155 and m>4 or i in (17,162,170,202,216) and m>11 or i in DOORS and m not in (0,1,2,3,8,9):continue
        print(v,*(transform(v,o) for o in 'rxz'))
PY
bash pruebas/unidad.sh EditorTest build/giros.txt
