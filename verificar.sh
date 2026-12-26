#!/usr/bin/env bash
# Todas las pruebas, sin consultas reales a la IA. Nada toca el puente instalado ni tus mundos.
set -uo pipefail
cd "$(dirname "$(realpath "$0")")"
# Cada tanda vuelve a compilar y genera sus propios datos. No reutiliza resultados.
grupo=todo
if (( $# )); then
  if [[ $# != 2 || $1 != --grupo || ! ${2:-} =~ ^(juego|taller|editor|forge|radio150|escala512)$ ]]; then
    echo 'Uso: bash verificar.sh [--grupo juego|taller|editor|forge|radio150|escala512]' >&2
    exit 2
  fi
  grupo=$2
fi
serie=juego
export PRISM="${PRISM:-$HOME/.local/share/PrismLauncher}" PYTHONPATH="$PWD/puente"
tmp=$(mktemp -d)
rm -rf build/tmp;trap 'rm -rf "$tmp" build/tmp' EXIT
export HOME="$tmp"
mkdir -p build/pruebas
prueba(){
  local name="$1";shift
  if [[ $grupo != todo && $grupo != "$serie" && $name != compilar ]];then return 0;fi
  if timeout 240 "$@" >"build/pruebas/$name.log" 2>&1;then
    echo "PASS $name"
  else
    echo "ERROR $name";tail -5 "build/pruebas/$name.log" | cut -c1-200;touch "$tmp/fallo"
  fi
}
prueba compilar bash build.sh
[[ -e "$tmp/fallo" ]] && exit 1
py=pruebas/python
# Dos grupos a la vez. Los del laboratorio comparten build/ y van en fila.
{
  prueba paletas python3 $py/test_paletas.py
  prueba estados bash -c 'bash pruebas/lab.sh estados >build/registry.log && grep -q "PASS estados" build/registry.log && ! grep INVALID build/registry.log'
  prueba regiones bash pruebas/unidad.sh RegionTest
  prueba minecraft bash pruebas/lab.sh walls
  prueba vaciar bash pruebas/lab.sh dig
  prueba inframundo bash pruebas/lab.sh digNether
  prueba anillo bash pruebas/lab.sh ring
  prueba hacha bash pruebas/hacha.sh
  serie=taller
  for t in muralla ciudad altura mundo05 mundo06; do prueba $t python3 -u $py/test_$t.py; done
} &
juego=$!
{
  prueba panel bash pruebas/panel.sh
  prueba caja bash pruebas/caja.sh
  prueba iconos bash pruebas/iconos.sh
  prueba foto bash pruebas/foto.sh
  prueba tarea bash pruebas/tarea.sh
  for t in inicio direccion claude cupo profile etapas pedir; do prueba $t python3 $py/test_$t.py; done
  serie=taller
  for t in volumen croquis arquitectura texturas apoyos cajas retomar isla taller relieve; do prueba $t python3 $py/test_$t.py; done
  serie=editor
  # proyecto genera build/fixture.json para WireTest en esta misma tanda.
  prueba proyecto python3 $py/test_proyecto.py
  prueba editor bash pruebas/editor.sh
  prueba comandos bash pruebas/unidad.sh CommandsTest
  prueba pinceles bash pruebas/unidad.sh BrushTest
  prueba archivos bash pruebas/unidad.sh SchematicTest
  for t in Safety NatureTest BatchTest DigTest SweepTest RingTest HeightTest WideTest WallLab WallTxTest GrassTest WallTickTest CompositionTest McpTest AgentTest ModelTest InteriorTest WallBandTest; do prueba $t bash pruebas/unidad.sh $t; done
  prueba red bash pruebas/unidad.sh WireTest build/fixture.json
  if [[ -f pruebas/privado/hueco.json ]]; then prueba paquetes bash pruebas/unidad.sh WireTest pruebas/privado/hueco.json; fi
  prueba limites bash pruebas/limites.sh
} &
editor=$!
wait "$juego" || touch "$tmp/fallo"
wait "$editor" || touch "$tmp/fallo"
# Forge usa mucha memoria, así que corre después y de a uno.
if [[ -f "${OBRA_FORGE:-$PWD/server}/forge.jar" ]]; then
  serie=forge
  prueba forge bash pruebas/forge-lab.sh
  prueba forgeNether bash pruebas/forge-lab.sh -1
  prueba luz bash pruebas/forge-lab.sh -2
  serie=radio150
  prueba radio150 bash pruebas/forge-lab.sh 300
  serie=escala512
  prueba escala512 bash pruebas/forge-lab.sh 512
elif [[ $grupo == todo ]];then
  echo "SKIP Forge · hace falta el servidor Forge 1.12.2 en OBRA_FORGE"
elif [[ $grupo =~ ^(forge|radio150|escala512)$ ]];then
  echo "ERROR $grupo · hace falta el servidor Forge 1.12.2 en OBRA_FORGE" >&2
  exit 1
fi
[[ ! -e "$tmp/fallo" ]]
