#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$(realpath "$0")")"
instance="${1:-1.12.2 Forge}"
mods="${PRISM:-$HOME/.local/share/PrismLauncher}/instances/$instance/minecraft/mods"
test -d "$mods" || { echo "No se encontró $mods"; exit 1; }
test -x "$HOME/.local/bin/codex" || { echo "Falta ~/.local/bin/codex"; exit 1; }
root="$HOME/.local/share/obra"
mkdir -p "$root"
for f in muralla.py texturas.py colores.tsv columnas.py pedir.py cupo.py arquitectura.py etapas.py proyecto.py vistas.py materiales.py isla.py paisaje.py taller.py; do
 install -m600 "$f" "$root/$f.new"
 mv "$root/$f.new" "$root/$f"
done
install -m644 Obra.jar "$mods/Obra.jar.new"
mv "$mods/Obra.jar.new" "$mods/Obra.jar"
echo "Instalado en $mods. Reiniciá Minecraft."
