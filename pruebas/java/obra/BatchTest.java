package obra;
import java.util.*;
import java.nio.file.*;
public class BatchTest {
 static Safety.Fake grid=new Safety.Fake();
 static Engine e;
 static void require(boolean ok){if(!ok)throw new AssertionError();}
 static void run(String op)throws Exception{e.run(op,null,0,0);}
 static void propose(Engine.Plan p)throws Exception{
  Engine.save(e.box.resolve("plan.json"),p);run("ver");run("confirmar");
 }
 static void tick()throws Exception{
  int before=grid.writes;
  boolean done=e.batch.step(384,4000000L);
  require(grid.writes-before<=384);
  if(done)e.batch=null;
 }
 static void finish()throws Exception{
  int n=0;
  while(e.batch!=null){tick();if(++n>5000)throw new AssertionError();}
  System.out.println("PASS "+n+" pasos, "+e.s.design.size()+" posiciones");
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("batch");
  int[] zone={0,0,0,95,32,31};
  e=new Engine(grid,root,root,0,zone);e.deferred=true;
  e.run("a",new int[]{0,0,0},0,0);e.run("b",new int[]{95,0,31},0,0);
  Engine.Plan p=new Engine.Plan();p.token=e.s.token;p.blocks=new TreeMap<>();
  for(int x=0;x<64;x++)for(int y=1;y<=32;y++)for(int z=0;z<32;z++){
   String k=Engine.key(x,y,z);p.blocks.put(k,"98:0");p.parts.put(k,x<32?"este":"oeste");
  }
  propose(p);while(grid.writes==0)tick();
  int count=grid.writes;e.batch.paused=true;for(int i=0;i<5;i++)tick();require(count==grid.writes);
  e.batch.paused=false;tick();require(grid.writes>count);
  run("recuperar");finish();require(new HashSet<>(grid.map.values()).equals(Collections.singleton("0:0")));
  System.out.println("PASS pausa, reanudación y cancelación con reversión parcial");
  p.token=e.s.token;propose(p);finish();require(e.s.design.equals(p.blocks));
  propose(e.piece("este"));finish();require(e.s.design.size()==32768&&!e.s.parts.containsValue("este"));
  run("deshacer");finish();require(e.s.design.equals(p.blocks));
  run("deshacer");finish();require(e.s.design.isEmpty());
  System.out.println("PASS revertir componente, deshacer revisión y restaurar 65536");
  p.token=e.s.token;propose(p);while(e.batch.phase==0)tick();tick();
  String k=e.batch.order.get(e.batch.cursor);grid.map.put(k,"54:0!");
  try{tick();throw new AssertionError();}catch(IllegalArgumentException ok){}
  require(grid.map.get(k).equals("54:0!"));
  e=new Engine(grid,root,root,0,zone);e.deferred=true;
  try{run("recuperar");finish();throw new AssertionError();}catch(IllegalArgumentException ok){}
  grid.map.remove(k);run("recuperar");finish();
  require(new HashSet<>(grid.map.values()).equals(Collections.singleton("0:0")));
  p.token=e.s.token;p.blocks.clear();p.parts.clear();p.blocks.put("1,1,1","4:0");
  propose(p);finish();propose(e.reset());require(grid.read(1,1,1).equals("4:0"));finish();
  require(grid.read(1,1,1).equals("0:0"));run("deshacer");finish();require(grid.read(1,1,1).equals("4:0"));
  System.out.println("PASS restauración del proyecto reversible");
  System.out.println("PASS cofre sobrevenido, reinicio, conflicto y recuperación");
 }
}
