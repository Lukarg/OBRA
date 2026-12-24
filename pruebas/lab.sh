#!/usr/bin/env bash
set -e
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
mkdir -p build/labtest
javac --release 8 -Xlint:-options -cp "$C:$D:$F:build" -d build/labtest pruebas/java/Lab.java pruebas/java/obra/WallServerLab.java pruebas/java/obra/RingLab.java pruebas/java/obra/DigLab.java pruebas/java/obra/WandLab.java
if [[ "${1:-}" == dig* || "${1:-}" == walls ]]; then javac -cp "$A" -d build herramientas/LabAdapter.java; java -cp "build:$A" LabAdapter; fi
cd build
"$J" -Djava.awt.headless=true -Xmx768m -cp "labtest:.:vanilla:$C:$D:$F" Lab "$@"
