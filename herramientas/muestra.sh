#!/usr/bin/env bash
# Edificios de muestra en el Minecraft real: build/cliente/m0.png a m7.png. Tarda un minuto. Uso: bash herramientas/muestra.sh [variante 0..2]
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
mkdir -p build/muestra; python3 herramientas/muestra.py build/muestra/muestra.schematic "${1:-0}"
{
  printf '%s\n' "chat /time set 5000" "chat /gamerule doDaylightCycle false" "chat /gamerule doMobSpawning false" "chat /tp 0 40 0 0 60" volar "esperar 80" \
    "colocar muestra.schematic" "esperar 10" soltar "obra editar pegar muestra 0 0 3 0" "esperar 120" "obra caja" limpio "esperar 100"
  for i in 0 1 2 3 4 5 6 7; do
    echo "chat /tp $((-111+62*(i%4))) 17 $((-63+62*(i/4))) -28 17"; echo "esperar 25"; echo "foto m$i"
  done
} >build/muestra/guion.txt
VISTA=10 LIMITE=150 ARCHIVOS=build/muestra bash pruebas/cliente.sh build/muestra/guion.txt | grep -E "aviso|ERROR|FALTA|FIN"
