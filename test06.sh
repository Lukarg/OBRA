#!/usr/bin/env bash
set -eo pipefail
source env.sh
bash build.sh
bash safety.sh
javac --release 8 -Xlint:-options -cp "build/tests:build:$D" -d build/tests BatchTest.java
"$J" -Xmx1g -cp "build/tests:build:$D" obra.BatchTest
for test in test_etapas test_pedir test_profile test_arquitectura test_cupo test_proyecto; do python "$test.py"; done
bash photo-test.sh
bash wire-test.sh build/fixture.json |grep PASS
timeout 60 python -u test_mundo05.py |grep PASS
timeout 60 python -u test.py |grep PASS
timeout 120 python -u test_mundo06.py
bash test-task.sh
