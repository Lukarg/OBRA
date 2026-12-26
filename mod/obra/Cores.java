package obra;

import java.util.function.IntConsumer;
import java.util.stream.IntStream;

/**
 * Every core at once while the caller waits. The world belongs to the server thread, so this only runs inside its
 * tick: nobody else can touch the world meanwhile, and each unit of work keeps to its own chunk or column.
 */
final class Cores {
 static final int COUNT=Runtime.getRuntime().availableProcessors();
 static void each(int n,IntConsumer work){IntStream.range(0,n).parallel().forEach(work);}

 private static long tick;
 static void begin(){tick=System.nanoTime();}
 /** What is left of this tick for a job, so a quiet server works faster and a busy one keeps its 20 ticks. */
 static long budget(){
  long used=tick==0?0:System.nanoTime()-tick;
  return Math.max(4000000L,Math.min(32000000L,42000000L-used));
 }
}
