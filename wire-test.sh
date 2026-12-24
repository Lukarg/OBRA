source env.sh
mkdir -p build/tests
javac --release 8 -Xlint:-options -cp "build:$D:$F" -d build/tests WireTest.java
"$J" -cp "build/tests:build:$D:$F" obra.WireTest "${1:-obra-box/site.json}"
