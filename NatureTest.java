package obra;
import java.util.*;
import java.nio.file.*;
class NatureTest {
 static void require(boolean v){if(!v)throw new AssertionError();}
 static class Monitored extends Safety.Fake {
  boolean disturb;
  public boolean write(int x,int y,int z,int id,int m){
   if(id==9){
    require("20:0".equals(read(x,y-1,z)));
    for(int[] d:Nature.OFFSET)require("20:0".equals(read(x+d[0],y+d[1],z+d[2])));
   }
   if(id==0&&!"9:0".equals(read(x,y,z)))require(!map.containsValue("9:0"));
   return super.write(x,y,z,id,m);
  }
 }
 public static void main(String[] args)throws Exception{
  Monitored g=new Monitored();Path root=Files.createTempDirectory("water");
  Engine e=new Engine(g,root,root,0,new int[]{0,0,0,31,4,10});
  e.run("a",new int[]{15,1,3},0,0);
  Engine.Plan p=new Engine.Plan();p.token=e.s.token;p.blocks=new TreeMap<>();
  String k="16,2,4";p.blocks.put(k,"9:0");
  try{e.validatePlan(p);throw new AssertionError();}catch(IllegalArgumentException expected){}
  for(int[] d:Nature.OFFSET)p.blocks.put(Engine.key(16+d[0],2+d[1],4+d[2]),"20:0");
  Engine.State t=e.validatePlan(p);e.deferred=true;e.change(e.s,t,false,false);
  while(e.batch.phase<2)e.batch.step(1,1);
  require(g.map.containsValue("9:0"));
  e.run("recuperar",null,0,0);
  while(!e.batch.step(1,1)){}
  require(!g.map.containsValue("9:0"));
  System.out.println("PASS rechazo de fuente suelta, colocación entre chunks y drenaje al cancelar");
  p.token=e.s.token;t=e.validatePlan(p);e.change(e.s,t,false,false);
  while(e.batch.phase==0||e.batch.cursor<5)e.batch.step(1,1);
  g.map.put("15,2,4","0:0");
  try{e.batch.step(1,1);throw new AssertionError();}catch(IllegalArgumentException expected){}
  require(!g.map.containsValue("9:0"));
  System.out.println("PASS muro retirado durante la aplicación bloquea el agua");
 }
}
