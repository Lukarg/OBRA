set -eo pipefail
source env.sh
bash test09.sh
javac --release 8 -Xlint:-options -cp "build:$D" -d build/tests DigTest.java
"$J" -cp "build/tests:build:$D" obra.DigTest
for dim in dig digNether; do timeout 90 bash lab.sh "$dim" |grep PASS; done
