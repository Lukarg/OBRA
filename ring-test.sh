set -eo pipefail
source env.sh
javac --release 8 -Xlint:-options -cp "build/tests:build:$D" -d build/tests RingTest.java
"$J" -Xmx1g -cp "build/tests:build:$D" obra.RingTest
