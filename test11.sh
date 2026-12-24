set -eo pipefail
source env.sh
bash build.sh
bash safety.sh
bash panel-test.sh
bash test-caja.sh
bash wand-test.sh
javac --release 8 -Xlint:-options -cp "build:$D" -d build/tests SweepTest.java
"$J" -cp "build/tests:build:$D" obra.SweepTest
for dim in dig digNether; do timeout 90 bash lab.sh "$dim" |grep PASS; done
