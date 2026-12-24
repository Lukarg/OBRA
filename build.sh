#!/usr/bin/env bash
set -eo pipefail
cd "$(dirname "$(realpath "$0")")"
source env.sh
if [ ! -f build/api.done ]; then
 unzip -p "$F" 'deob*.lzma'|xz --format=lzma -dc >build/map
 javac -cp "$A" -d build Headers.java
 java -cp "build:$A" Headers "$C" "$F"
 touch build/api.done
fi
tmp=$(mktemp -d build/mod.XXXXXXXX)
trap 'rm -rf "$tmp"' EXIT
javac --release 8 -Xlint:-options -cp "build/api:$D:$L/org/lwjgl/lwjgl/lwjgl/2.9.4-nightly-20150209/lwjgl-2.9.4-nightly-20150209.jar" -d "$tmp" obra/*.java
cp colores.tsv "$tmp/"
# Always package a fresh compilation. Never remove the active JAR during javac.
TZ=UTC jar --create --file "$tmp/Obra.jar" --date=2026-01-01T00:00:00Z -C "$tmp" obra -C "$tmp" colores.tsv
if [[ -d build/obra ]]; then mv build/obra "$tmp/previous"; fi
mv "$tmp/obra" build/obra
mv "$tmp/colores.tsv" build/
mv "$tmp/Obra.jar" Obra.jar
