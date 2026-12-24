#!/usr/bin/env bash
# Exercise the Java 8 process runner without starting a game or billing requests.
set -eu
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cat >"$tmp/TaskTest.java" <<'JAVA'
package obra;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
class Workshop {
 static Path ROOT;
 static class Result {int code;String body;}
}
class TaskTest {
 public static void main(String[] args)throws Exception{
  Workshop.ROOT=Paths.get(args[0]);
  AtomicReference<String> seen=new AtomicReference<>();
  Workshop.Result r=new DesignTask().run("ok",seen::set);
  if(!"Etapa 1".equals(seen.get())||r.code!=0||!"ok".equals(r.body.trim()))throw new AssertionError();
  DesignTask task=new DesignTask();
  CountDownLatch ready=new CountDownLatch(1);
  Thread t=new Thread(()->{
   try{task.run("pause",m->ready.countDown());}
   catch(Exception e){if(!task.paused)throw new RuntimeException(e);}
  });
  t.start();
  if(!ready.await(5,TimeUnit.SECONDS))throw new AssertionError();
  task.pause();t.join(4000);
  if(t.isAlive()||!task.paused)throw new AssertionError();
  System.out.println("PASS progreso y pausa en Java 8");
 }
}
JAVA
cat >"$tmp/pedir.py" <<'PY'
import sys,time
data=sys.stdin.read()
print("OBRA Etapa 1",file=sys.stderr,flush=True)
if data=='pause':time.sleep(45)
print(data)
PY
javac --release 8 -Xlint:-options -d "$tmp" "$tmp/TaskTest.java" mod/obra/DesignTask.java
timeout 15 "$J" -cp "$tmp" obra.TaskTest "$tmp"
