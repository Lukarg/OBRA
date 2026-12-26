#!/usr/bin/env bash
# Keep the server in the user's foreground terminal.
set -euo pipefail
cd "$(dirname "$(realpath "$0")")"
version=$(sed -n 's/.*VERSION="\([^"]*\)".*/\1/p' mod/obra/Obra.java)
P=${PRISM:-$HOME/.local/share/PrismLauncher}
cmp -s Obra.jar "$P/instances/OBRA Estudio/minecraft/mods/Obra.jar" || { echo 'Instalá el cliente con bash instalar-cliente.sh'; exit 1; }
prism=(prismlauncher --dir "$P" --launch "OBRA Estudio")
if [[ ${1:-} == --cliente ]];then exec "${prism[@]}";fi
cmp -s Obra.jar server/mods/Obra.jar || { echo 'El servidor requiere el mismo Obra.jar.';exit 1; }
for line in server-ip=127.0.0.1 server-port=25566 white-list=true online-mode=true enable-rcon=false gamemode=1;do
 grep -Fxq "$line" server/server.properties || { echo "Revisá $line";exit 1; }
done
if [[ ${1:-} == --comprobar ]];then echo 'Cliente y servidor coinciden';exit 0;fi
test -t 0 && test -t 1 || exec kitty --title "OBRA Estudio" bash "$PWD/iniciar-estudio.sh"
timestamp=$(mktemp)
echo 'Consola de Forge. Usá stop para guardar y cerrar.'
(
 for ((n=0;n<180;n++));do
  if [[ server/logs/latest.log -nt "$timestamp" ]] && grep -q 'Done (' server/logs/latest.log && grep -Fq "event=ready version=$version " server/logs/latest.log;then
   "${prism[@]}" --server 127.0.0.1:25566 </dev/null >/dev/null 2>&1 &
   break
  fi
  sleep 1
 done
) &
watcher=$!
trap 'kill "$watcher" 2>/dev/null || true; rm -f "$timestamp"' EXIT
bash server/iniciar.sh
