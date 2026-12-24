source env.sh
mkdir -p build/tests
javac --release 8 -Xlint:-options -cp "build:$D" -d build/tests Safety.java
"$J" -cp "build/tests:build:$D" obra.Safety
