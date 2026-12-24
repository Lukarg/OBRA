#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$(realpath "$0")")"
root="${1:-$HOME/.local/share/obra2}"
mkdir -p "$root/criterios"
for f in muralla.py texturas.py colores.tsv columnas.py pedir.py cupo.py arquitectura.py etapas.py proyecto.py vistas.py materiales.py isla.py paisaje.py taller.py consumo.py claude.py direccion.py criterios/*.txt; do
 install -m600 "$f" "$root/$f.new"
 mv "$root/$f.new" "$root/$f"
done
(cd "$root"; python3 -B -c 'import pedir,cupo,direccion; assert direccion.valid(direccion.preset("gótico",{}))')
