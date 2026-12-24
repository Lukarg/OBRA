#!/bin/bash
set -euo pipefail
source env.sh
bash build.sh
mkdir -p build/tests
javac --release 8 -Xlint:-options -cp "build:$D:$F" -d build/tests WallLab.java WallTxTest.java WallBandTest.java
"$J" -Djava.awt.headless=true -ea -Xmx768m -cp "build/tests:build:$D:$F" obra.WallLab "$@"
"$J" -Djava.awt.headless=true -ea -Xmx768m -cp "build/tests:build:$D:$F" obra.WallTxTest
"$J" -Djava.awt.headless=true -ea -Xmx768m -cp "build/tests:build:$D:$F" obra.WallBandTest
