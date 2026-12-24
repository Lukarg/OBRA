source env.sh
javac --release 8 -Xlint:-options -cp "$C:$D:build" -d build/labtest Lab.java RingLab.java DigLab.java WandLab.java
if [[ "${1:-}" == dig* ]]; then javac -cp "$A" -d build LabAdapter.java; java -cp "build:$A" LabAdapter; fi
cd build
unzip -oq "$C" "*.class" -d vanilla
"$J" -Xmx768m -cp "labtest:.:vanilla:$C:$D" Lab "$@"
