#!/usr/bin/env bash
set -eo pipefail
source env.sh
bash test06.sh
python test_paletas.py
javac --release 8 -Xlint:-options -cp "build/tests:build:$D" -d build/tests RegionTest.java
"$J" -cp "build/tests:build:$D" obra.RegionTest
bash lab.sh estados |grep -E 'INVALID|PASS estados' >build/registry.log
cat build/registry.log
! grep -q INVALID build/registry.log
bash test-caja.sh
