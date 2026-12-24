#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
forge="${OBRA_FORGE:-$PWD/server}"
lw="$forge/libraries/net/minecraft/launchwrapper/1.12/launchwrapper-1.12.jar"
out="$PWD/build/fixture"
mkdir -p "$out"
javac --release 8 -Xlint:-options -cp "build/api:build:$D:$F:$lw" -d "$out" pruebas/forge/*.java
tmp=$(mktemp -d "$PWD/build/forge.XXXXXXXX")
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/mods"
cp Obra.jar "$tmp/mods/"
cp="$out:$forge/forge.jar"
for name in log4j-api log4j-core log4j-slf4j18-impl; do
 cp="$forge/libraries/org/apache/logging/log4j/$name/2.17.1/$name-2.17.1.jar:$cp"
done
export HOME="$tmp/cliente"
bash herramientas/instalar-puente.sh "$HOME/.local/share/obra2"
if [[ "${1:-0}" == 300 ]]; then
 export OBRA_SIMULADA=1
 install -Dm700 pruebas/forge/simular.py "$HOME/.local/bin/codex"
fi
cd "$tmp"
cat > logging.xml <<'XML'
<Configuration status="WARN">
  <Appenders><Console name="Console"><PatternLayout pattern="[%t/%level] [%logger{1}] %msg%n"/></Console></Appenders>
  <Loggers><Root level="info"><AppenderRef ref="Console"/></Root></Loggers>
</Configuration>
XML
timeout 420 "$J" -Dlog4j.configurationFile=logging.xml "-Dobra.size=${1:-0}" "-Duser.home=$HOME" -Djava.awt.headless=true -Dterminal.jline=false -Xms256m -Xmx1250m -cp "$cp" net.minecraft.launchwrapper.Launch --tweakClass taller.fixture.FixtureTweaker 2>&1 | tee output.log
grep -q 'PASS ForgeLab' output.log
mkdir -p ../vistas
for file in plano-*.png; do install -m644 "$file" ../vistas/; done
