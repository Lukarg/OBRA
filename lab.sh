source env.sh
javac --release 8 -Xlint:-options -cp "$C:$D:$F:build" -d build/labtest Lab.java WallServerLab.java RingLab.java DigLab.java WandLab.java
if [[ "${1:-}" == dig* || "${1:-}" == walls ]]; then javac -cp "$A" -d build LabAdapter.java; java -cp "build:$A" LabAdapter; fi
cd build
unzip -oq "$C" "*.class" -d vanilla
"$J" -Djava.awt.headless=true -Xmx768m -cp "labtest:.:vanilla:$C:$D:$F" Lab "$@"
