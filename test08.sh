#!/usr/bin/env bash
set -eo pipefail
source env.sh
bash test07.sh
python test_isla.py
python test_taller.py
javac --release 8 -Xlint:-options -cp "build/tests:build:$D" -d build/tests NatureTest.java
"$J" -cp "build/tests:build:$D" obra.NatureTest
