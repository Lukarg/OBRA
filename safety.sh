source env.sh
mkdir -p build/tests
javac --release 8 -Xlint:-options -cp "build:$D" -d build/tests Safety.java NatureTest.java
"$J" -cp "build/tests:build:$D" obra.Safety
"$J" -cp "build/tests:build:$D" obra.NatureTest
