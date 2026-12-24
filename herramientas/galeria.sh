#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
bash pruebas/limites.sh
mkdir -p docs/ejemplos
for profile in clasico gotico industrial futuro caliza fantasia oriental nether; do
  install -m644 "build/galeria/$profile.png" "docs/ejemplos/$profile.png"
done
