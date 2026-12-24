source env.sh
if [ ! -f build/api.done ]; then
 unzip -p "$F" 'deob*.lzma'|xz --format=lzma -dc >build/map
 javac -cp "$A" -d build Headers.java
 java -cp "build:$A" Headers "$C" "$F"
 touch build/api.done
fi
rm -rf build/obra
javac --release 8 -Xlint:-options -cp "build/api:$D:$L/org/lwjgl/lwjgl/lwjgl/2.9.4-nightly-20150209/lwjgl-2.9.4-nightly-20150209.jar" -d build obra/*.java
cp colores.tsv build/
jar cf Obra.jar -C build obra -C build colores.tsv
