#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/../puente"
umask 077
root="${1:-$HOME/.local/share/obra2}"
mkdir -p "$root/criterios"
for f in *.py colores.tsv criterios/*.txt; do
 install -m600 "$f" "$root/$f.new"
 mv "$root/$f.new" "$root/$f"
done
(cd "$root"; python3 -B -c 'import pedir,cupo,direccion; assert direccion.valid(direccion.preset("gótico",{}))')
