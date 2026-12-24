set -e
P=${PRISM:-$HOME/.local/share/PrismLauncher}
L=$P/libraries
C=$L/com/mojang/minecraft/1.12.2/minecraft-1.12.2-client.jar
F=$(echo $L/net/minecraftforge/forge/*2859/*universal.jar)
J=${OBRA_JAVA8:-$(echo $P/java/azul*z*8.0*/bin/java)}
D=$(python - "$P" <<'PY'
import sys,json,glob
p=sys.argv[1]
for l in json.load(open(p+'/meta/net.minecraft/1.12.2.json'))['libraries']:
 g,a,v=l['name'].split(':')
 for f in glob.glob(p+'/libraries/'+g.replace('.','/')+'/'+a+'/'+v+'/'+a+'-'+v+'.jar'):print(f,end=':')
PY
)
A=$L/org/ow2/asm
# Prism downloads whichever ASM its instances need. Any recent version can read these classes.
V=$(ls $A/asm-commons|sort -V|tail -1)
A=$A/asm/$V/asm-$V.jar:$A/asm-commons/$V/asm-commons-$V.jar
mkdir -p build
# Test worlds are left behind by the JVM. In /tmp they filled the disk quota.
mkdir -p build/tmp;export JAVA_TOOL_OPTIONS="-Djava.io.tmpdir=$PWD/build/tmp"
