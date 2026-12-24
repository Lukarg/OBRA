package obra;
import java.nio.file.*;
import java.util.*;
class RegionTest {
 public static void main(String[] args)throws Exception{
  Set<String> states=new TreeSet<>(Files.readAllLines(Paths.get("build/estados")));
  for(int i=0;i<256;i++)for(int m=0;m<16;m++){
   String v=i+":"+m;
   if(states.contains(v)!=Engine.material(v))throw new AssertionError(v);
  }
  System.out.println("PASS Java y Python coinciden en 4096 combinaciones");
  Path root=Files.createTempDirectory("region");
  Engine e=new Engine(new Safety.Fake(),root,root,0,new int[]{-25,4,-16,40,30,20});
  e.run("a",new int[]{-9,5,2},0,0);
  for(int n=0;n<2;n++){
   if(n==1)e.run("b",new int[]{28,8,6},0,0);
   int[] actual=Bounds.of(e.s.scan.keySet());
   if(!Arrays.equals(actual,Engine.bounds(e.s)))throw new AssertionError();
   System.out.println("PASS recuadro y captura recortada "+Bounds.size(actual));
  }
  if(!"1×1×1".equals(Bounds.size(Bounds.block(e.s.a))))throw new AssertionError();
 }
}
