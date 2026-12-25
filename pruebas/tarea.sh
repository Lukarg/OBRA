#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cat >"$tmp/TaskTest.java" <<'JAVA'
package obra;
import java.util.concurrent.TimeUnit;
class TaskTest {
 public static void main(String[] args)throws Exception{
  DesignTask task=new DesignTask();
  task.process=new ProcessBuilder("sleep","40").start();
  task.pause();
  if(!task.paused||!task.process.waitFor(4,TimeUnit.SECONDS))throw new AssertionError("El proceso no terminó");
  System.out.println("PASS pausa de proceso Java 8");
 }
}
JAVA
javac --release 8 -Xlint:-options -cp "build:$D" -d "$tmp" "$tmp/TaskTest.java"
timeout 15 "$J" -cp "$tmp:build:$D" obra.TaskTest
