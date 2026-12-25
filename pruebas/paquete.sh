#!/usr/bin/env bash
# Laboratorio local con datos de ejemplo. No lee cuentas ni archivos de Prism.
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/herramientas" "$tmp/docs"
cp .gitignore obra.properties.example "$tmp/"
cp herramientas/empaquetar.py "$tmp/herramientas/"
git archive HEAD docs/galeria.html docs/ejemplos docs/interfaz.png | tar -xf - -C "$tmp"
cd "$tmp"
export HOME="$tmp" GIT_CONFIG_NOSYSTEM=1
git init -q
commit(){ git -c user.name=Test -c user.email=test@example.invalid commit -qm prueba; }
git add -- .gitignore obra.properties.example herramientas docs
commit
printf 'JAR de ensayo' >Obra.jar
mkdir -p .codex docs/ejemplos server/world/region
for file in obra.properties .codex/auth.json docs/ejemplos/privada.png server/world/region/r.0.0.mca; do
    printf 'privado' >"$file"
    git check-ignore -q "$file"
done
printf 'destino protegido' >control
ln -s control OBRA-2.0.zip
ln -s control OBRA-2.0-galeria.html
python3 herramientas/empaquetar.py
grep -qx 'destino protegido' control
unzip -tq OBRA-2.0.zip
unzip -Z1 OBRA-2.0.zip >lista
grep -Fxq 'OBRA 2.0/obra.properties.example' lista
if grep -Eq 'obra\.properties$|auth.json|privada.png|\.mca$' lista; then exit 1; fi
sha256sum OBRA-2.0.zip >anterior
rechazar(){
    if python3 -O herramientas/empaquetar.py >resultado 2>&1; then exit 1; fi
    grep -Fq "$1" resultado
    sha256sum --quiet -c anterior
}
echo cambio >>obra.properties.example
rechazar 'cambios'
git restore -- obra.properties.example
mv Obra.jar prueba.jar
ln -s prueba.jar Obra.jar
rechazar 'enlace'
mv -f prueba.jar Obra.jar
git add -f -- .codex/auth.json obra.properties
commit
rechazar 'archivos locales'
echo 'PASS privacidad del ZIP, enlaces, exclusiones y galería'
