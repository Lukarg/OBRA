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
 static void rotate(boolean conflict)throws Exception{
  Safety.Fake g=new Safety.Fake();Path root=Files.createTempDirectory("rotate");
  Engine e=new Engine(g,root,root,0,new int[]{0,0,0,31,4,10});
  e.run("a",new int[]{15,1,3},0,0);
  Engine.Plan trees=new Engine.Plan();trees.token=e.s.token;trees.blocks=new TreeMap<>();
  trees.blocks.put("16,2,4","18:4");trees.blocks.put("15,2,4","53:0");
  e.change(e.s,e.validatePlan(trees),false,false);
  Engine.Plan p=new Engine.Plan();p.token=e.s.token;p.blocks=new TreeMap<>();
  for(int x=15;x<=16;x++)for(int[] d:Nature.OFFSET)p.blocks.put(Engine.key(x+d[0],2+d[1],4+d[2]),"20:0");
  p.blocks.put("15,2,4","9:0");p.blocks.put("16,2,4","9:0");
  e.deferred=true;e.change(e.s,e.validatePlan(p),false,false);
  while(e.batch.phase==0||e.batch.cursor<e.batch.firstWater)e.batch.step(1,1);
  if(conflict){
   g.map.put("16,2,4","1:0");
   try{e.batch.step(1,1);throw new AssertionError();}catch(IllegalArgumentException expected){}
   require(!g.map.containsValue("9:0"));return;
  }
  while(!e.batch.step(1,1)){}
  require("9:0".equals(g.map.get("16,2,4"))&&"9:0".equals(g.map.get("15,2,4")));
  Engine.Plan garden=new Engine.Plan();garden.token=e.s.token;garden.blocks=new TreeMap<>();
  garden.blocks.put("15,1,4","3:1");garden.blocks.put("15,2,4","38:2");
  e.change(e.s,e.validatePlan(garden),false,false);
  while(!e.batch.step(1,1)){}
  require("38:2".equals(g.map.get("15,2,4"))&&!g.map.containsValue("9:0"));
 }
 public static void main(String[] args)throws Exception{
  rotate(false);rotate(true);
  System.out.println("PASS estanque sobre follaje y escalera, cambio externo aborta antes de llenar");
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
