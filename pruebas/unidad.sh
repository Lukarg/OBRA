#!/usr/bin/env bash
# Una prueba de Java sin abrir el juego: bash pruebas/unidad.sh DigTest [argumentos]
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
name="$1"; shift
tmp=$(mktemp -d build/unidad.XXXXXXXX)
trap 'rm -rf "$tmp"' EXIT
javac --release 8 -Xlint:-options -cp "build:$D:$F" -sourcepath pruebas/java -d "$tmp" "pruebas/java/obra/$name.java"
"$J" -Djava.awt.headless=true -ea -Xmx1g -cp "$tmp:build:$D:$F" "obra.$name" "$@"
