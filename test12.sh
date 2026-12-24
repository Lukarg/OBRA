set -eo pipefail
source env.sh
bash build.sh
bash panel-test.sh
python test_texturas.py
python test_retomar.py
python test_isla.py
python test_taller.py
python test_paletas.py
bash lab.sh estados |grep -E 'INVALID|PASS estados' >build/registry.log
cat build/registry.log
! grep -q INVALID build/registry.log
mkdir -p build/tests
javac --release 8 -Xlint:-options -cp "build:$D:$F" -d build/tests Safety.java RegionTest.java WideTest.java
"$J" -cp "build/tests:build:$D:$F" obra.RegionTest
"$J" -Xmx768m -cp "build/tests:build:$D:$F" obra.WideTest
timeout 180 python -u test_ciudad.py
