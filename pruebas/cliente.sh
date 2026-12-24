#!/usr/bin/env bash
# El Minecraft de verdad, sin pantalla: corre un guion y deja capturas en build/cliente/.
#   bash pruebas/cliente.sh pruebas/cliente/editor.txt
# Necesita gamescope y las bibliotecas que Prism ya bajó. Usa una carpeta y un usuario de prueba, nunca tu instancia.
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
guion=$(realpath "$1"); repo=$PWD
source herramientas/env.sh
command -v gamescope >/dev/null || { echo "SKIP cliente · falta gamescope"; exit 0; }
juego=$repo/build/cliente; nat=$repo/build/nativas
rm -rf "$juego"; mkdir -p "$juego/mods" "$nat" "$juego/clases"
python3 - "$P" "$nat" >"$juego/classpath" <<'PY'
import json,os,sys,zipfile
P,out=sys.argv[1:];seen={}
for c in ('net.minecraftforge/14.23.5.2859','org.lwjgl/2.9.4-nightly-20150209','net.minecraft/1.12.2'):
    d=json.load(open(f'{P}/meta/{c}.json'))
    for l in d.get('libraries',[])+([d['mainJar']] if 'mainJar' in d else []):
        g,a,v,*rest=l['name'].split(':');base=f"{P}/libraries/{g.replace('.','/')}/{a}/{v}/{a}-{v}"
        if 'linux' in l.get('natives',{}) and os.path.exists(base+f"-{l['natives']['linux']}.jar"):
            with zipfile.ZipFile(base+f"-{l['natives']['linux']}.jar") as z:
                for n in z.namelist():
                    if n.endswith('.so') and '/' not in n:z.extract(n,out)
        f=base+(f'-{rest[0]}' if rest else '')+'.jar'
        if os.path.exists(f):seen.setdefault((g,a),f)
print(':'.join(seen.values()))
PY
lw=$(tr ':' '\n' <"$juego/classpath" | grep '/lwjgl-2')
javac --release 8 -Xlint:-options -cp "build/api:build:$D:$F:$lw" -d "$juego/clases" pruebas/cliente/ClienteLab.java 2>&1 | { grep -v '^Note' || true; }
cp Obra.jar "$juego/mods/"; jar --update --file "$juego/mods/Obra.jar" -C "$juego/clases" .
cp "$guion" "$juego/guion.txt"
[[ -n "${ARCHIVOS:-}" ]] && { mkdir -p "$juego/schematics"; cp "$ARCHIVOS"/*.{schematic,litematic} "$juego/schematics/" 2>/dev/null || true; }
# MODS=carpeta suma los mods de una instancia, copiados, para ver que convivan.
[[ -n "${MODS:-}" ]] && cp "$MODS"/*.jar "$juego/mods/" && jar --update --file "$juego/mods/Obra.jar" -C "$juego/clases" .
printf '%s\n' pauseOnLostFocus:false guiScale:2 "renderDistance:${VISTA:-6}" maxFps:60 lang:es_AR soundCategory_master:0.0 tutorialStep:none >"$juego/options.txt"
bash herramientas/instalar-puente.sh "$juego/casa/.local/share/obra2" >/dev/null
cd "$juego"
timeout "${LIMITE:-120}" gamescope --backend headless -W 1280 -H 720 -w 1280 -h 720 -- \
 "$J" -Xmx1500m -Djava.library.path="$nat" -Duser.home="$juego/casa" -Dsemilla="${SEMILLA:-42}" \
 -Dfml.ignoreInvalidMinecraftCertificates=true -Dfml.ignorePatchDiscrepancies=true -cp "$(cat classpath)" \
 net.minecraft.launchwrapper.Launch --username Prueba --version 1.12.2 --gameDir "$juego" --assetsDir "$P/assets" --assetIndex 1.12 \
 --uuid 00000000000040008000000000000001 --accessToken 0 --userType legacy --versionType Forge \
 --tweakClass net.minecraftforge.fml.common.launcher.FMLTweaker --width 1280 --height 720 >registro.txt 2>&1 || true
grep -E '\[LAB\]|\[OBRA2\]' registro.txt | sed 's/.*\]: //'
grep -q '\[LAB\] FIN' registro.txt || { echo "ERROR el guion no terminó · build/cliente/registro.txt"; exit 1; }
! grep -qE '\[LAB\] (ERROR|FALTA|\?\?)' registro.txt
