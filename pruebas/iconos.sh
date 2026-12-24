#!/usr/bin/env bash
set -eu
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
# No --release: the test needs sun.misc.Unsafe to skip the window and the sound of a real client.
javac -source 8 -target 8 -nowarn -Xlint:-options -cp build -d "$tmp" pruebas/java/obra/IconosTest.java 2>/dev/null
"$J" -noverify -Djava.awt.headless=true -cp "$tmp:build:build/vanilla:$D:$C" obra.IconosTest build/map
