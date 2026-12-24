#!/usr/bin/env bash
# All model calls are mocked. Keep even telemetry isolated from the installed bridge.
set -euo pipefail
cd "$(dirname "$(realpath "$0")")"
export PRISM="${PRISM:-$HOME/.local/share/PrismLauncher}"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export HOME="$tmp"
mkdir -p build/pruebas
failed=0
testgroup(){
  name="$1";shift
  if timeout 240 "$@" >"build/pruebas/$name.log" 2>&1;then
    echo "PASS $name"
  else
    echo "ERROR $name";tail -5 "build/pruebas/$name.log" | cut -c1-200;failed=1
  fi
}
testgroup arranque python3 test_inicio.py
testgroup perfil python3 test_direccion.py
testgroup geometria bash walls.sh
testgroup limites bash limites.sh
testgroup minecraft bash lab.sh walls
testgroup taller bash test12.sh
testgroup altura bash test121.sh
testgroup proceso bash test-task.sh
testgroup caja bash test-caja.sh
testgroup imagen bash photo-test.sh
if test -f pruebas/privado/hueco.json; then testgroup paquetes bash wire-test.sh pruebas/privado/hueco.json; fi
for t in claude cupo profile etapas pedir arquitectura proyecto muralla; do testgroup "$t" python3 "test_$t.py";done
testgroup vaciar bash lab.sh dig
testgroup inframundo bash lab.sh digNether
if [[ -f "${OBRA_FORGE:-$PWD/server}/forge.jar" ]]; then
  testgroup forge bash forge-lab.sh
  testgroup forgeNether bash forge-lab.sh -1
  testgroup radio150 bash forge-lab.sh 300
  testgroup escala512 bash forge-lab.sh 512
else
  echo "SKIP ForgeLab · hace falta el servidor Forge 1.12.2 en OBRA_FORGE"
fi
exit "$failed"
