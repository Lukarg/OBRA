set -e
P=${PRISM:-$HOME/.local/share/PrismLauncher}
L=$P/libraries
C=$L/com/mojang/minecraft/1.12.2/minecraft-1.12.2-client.jar
F=$(echo $L/net/minecraftforge/forge/*2859/*universal.jar)
J=$(echo $P/java/azul*z*8.0*/bin/java)
D=$(python - "$P" <<'PY'
import sys,json,glob
p=sys.argv[1]
for l in json.load(open(p+'/meta/net.minecraft/1.12.2.json'))['libraries']:
 g,a,v=l['name'].split(':')
 for f in glob.glob(p+'/libraries/'+g.replace('.','/')+'/'+a+'/'+v+'/'+a+'-'+v+'.jar'):print(f,end=':')
PY
)
A=$L/org/ow2/asm
A=$A/asm/9.5/asm-9.5.jar:$A/asm-commons/9.5/asm-commons-9.5.jar
mkdir -p build
