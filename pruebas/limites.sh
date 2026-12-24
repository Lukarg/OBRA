#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
PYTHONPATH=puente python3 - <<'PY'
import direccion as d,json
with open('build/styles.json','w') as file:json.dump({key:d.preset(key,{}) for key in d.PRESETS},file)
PY
mkdir -p build/tests build/galeria
javac --release 8 -Xlint:-options -cp "build:$D:$F" -d build/tests pruebas/java/obra/WallLab.java pruebas/java/obra/WallServerLab.java pruebas/java/obra/WallLimitsTest.java
"$J" -Djava.awt.headless=true -Xmx768m -cp "build/tests:build:$D:$F" obra.WallLimitsTest
