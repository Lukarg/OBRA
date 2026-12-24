package obra;
import java.util.*;
import java.nio.file.*;
import static obra.Engine.*;
public class RingLab {
 public static void run(Grid grid)throws Exception{
  Path root=Files.createTempDirectory("ring-lab");
  int[] zone={-256,0,-256,256,255,256};
  try{
   Engine e=new Engine(grid,root,root,0,zone);
   e.run("a",new int[]{0,120,0},0,0);
   int[] spec={150,64,0,0,0};
   Map<String,String> all=new HashMap<>();
   for(int i=0;i<Ring.count(spec);i++){
    spec[4]=i;Ring.select(e,spec);
    String err=Ring.prepare(e);if(err!=null)throw new AssertionError(err);
    e.run("ver",null,0,0);e.run("confirmar",null,0,0);
    for(Map.Entry<String,String> block:e.s.design.entrySet())
     if(all.put(block.getKey(),block.getValue())!=null)throw new AssertionError();
   }
   for(Map.Entry<String,String> block:all.entrySet())if(!block.getValue().equals(e.read(block.getKey())))throw new AssertionError(block.getKey());
   if(all.size()!=119888||!AIR.equals(e.read("0,140,0")))throw new AssertionError();
   System.out.println("PASS WorldServer · R150, 32 tramos, "+all.size()+" bloques leídos tras colocar y centro libre");
   e=new Engine(grid,root,root,0,zone);
   for(int i=0;i<Ring.count(spec);i++){
    spec[4]=i;Ring.select(e,spec);e.run("deshacer",null,0,0);
   }
   for(String k:all.keySet())if(!AIR.equals(e.read(k)))throw new AssertionError();
   System.out.println("PASS WorldServer · restaurados los 32 tramos de R150");
  }finally{
   try(java.util.stream.Stream<Path> paths=Files.walk(root)){
    for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(p);
   }
  }
 }
}
