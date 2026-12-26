#!/usr/bin/env bash
# A separate Prism instance. Never touch an unmanaged instance or the source.
set -euo pipefail
umask 077
cd "$(dirname "$(realpath "$0")")"
P=${PRISM:-$HOME/.local/share/PrismLauncher}
base="$P/instances/${1:-1.12.2 Forge}"
inst="$P/instances/OBRA Estudio"
game="$inst/minecraft"
test -s Obra.jar || { echo 'Falta Obra.jar'; exit 1; }
test ! -L "$inst" && { test ! -e "$inst" || test -f "$inst/.obra-estudio"; } || { echo 'Esa instancia ya existe y no pertenece a Estudio.'; exit 1; }
pack="$base/mmc-pack.json"
if [[ -s "$inst/mmc-pack.json" ]]; then pack="$inst/mmc-pack.json"; fi
jq -e 'any(.components[]; .uid=="net.minecraft" and .version=="1.12.2") and any(.components[]; .uid=="net.minecraftforge" and .version=="14.23.5.2859")' "$pack" >/dev/null || { echo 'Falta una instancia con Forge 14.23.5.2859 y Minecraft 1.12.2'; exit 1; }
mkdir -p "$game/mods"
touch "$inst/.obra-estudio"
if [[ ! -f "$inst/mmc-pack.json" ]];then
 jq '.components |= map(select(.uid=="org.lwjgl" or .uid=="net.minecraft" or .uid=="net.minecraftforge"))' "$pack" > "$inst/mmc-pack.json"
fi
if [[ ! -f "$inst/instance.cfg" ]];then
 {
  printf '%s\n' '[General]' 'InstanceType=OneSix' 'name=OBRA Estudio' 'iconKey=grass' 'OverrideMemory=true' 'MinMemAlloc=512' 'MaxMemAlloc=4096'
  for java in "$P"/java/azul*z*8.0*/bin/java;do
   if [[ -x "$java" ]]; then printf 'OverrideJavaLocation=true\nJavaPath=%s\n' "$java";break;fi
  done
 } > "$inst/instance.cfg"
fi
install -m644 Obra.jar "$game/mods/Obra.jar.new"
mv "$game/mods/Obra.jar.new" "$game/mods/Obra.jar"
cmp -s "$game/mods/Obra.jar" Obra.jar
# The short route. Without Python everything else works the same.
if command -v python3 >/dev/null;then bash herramientas/instalar-puente.sh;fi
echo "Instalado en $inst. Usá el mismo JAR en el servidor."
