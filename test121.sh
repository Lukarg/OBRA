set -eo pipefail
source env.sh
bash build.sh
bash safety.sh
javac --release 8 -Xlint:-options -cp "build/tests:build:$D:$F" -d build/tests HeightTest.java WideTest.java
"$J" -cp "build/tests:build:$D" obra.HeightTest
timeout 120 python -u test_altura.py
"$J" -Xmx768m -cp "build/tests:build:$D:$F" obra.WideTest
bash ring-test.sh
bash wand-test.sh
