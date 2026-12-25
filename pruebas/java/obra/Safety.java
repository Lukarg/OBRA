package obra;
import java.nio.file.*;
import java.util.*;
class Safety {
 static class Fake implements Engine.Grid {
  Map<String,String> map=new HashMap<>();
  int writes,fail;
  public String read(int x,int y,int z){return map.getOrDefault(Engine.key(x,y,z),"0:0");}
  public boolean write(int x,int y,int z,int id,int meta){
   if(++writes==fail)return false;
   map.put(Engine.key(x,y,z),id+":"+meta);return true;
  }
 }
 static Fake f=new Fake();
 static Engine e;
 static void op(String c)throws Exception{e.run(c,new int[]{1,1,1},0,0);}
 static void reject(String c)throws Exception{
  try{op(c);throw new AssertionError(c);}catch(IllegalArgumentException ok){System.out.println("PASS "+ok.getMessage());}
 }
 static void proposal(String... keys)throws Exception{
  Engine.Plan p=new Engine.Plan();p.token=e.s.token;p.blocks=new TreeMap<>();
  for(String k:keys)p.blocks.put(k,"5:1");
  Engine.save(e.box.resolve("plan.json"),p);
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("safety");
  int[] zone={0,0,0,4,4,4};
  String a="1,1,1",b="1,2,1";
  f.map.put(a,"3:1");f.map.put("2,1,1","54:2!");f.map.put("3,1,1","?");
  e=new Engine(f,root,root,0,zone);
  op("a");
  String before=e.s.token;
  for(String mark:new String[]{"a","b"}){
   try{e.run(mark,new int[]{1,1,5},0,0);throw new AssertionError();}
   catch(IllegalArgumentException ex){
    if(!ex.getMessage().contains("Z=5")||!ex.getMessage().contains("0 a 4")||!before.equals(e.s.token))throw ex;
    System.out.println("PASS "+ex.getMessage());
   }
  }
  if(e.hasPlan())throw new AssertionError("Plan inexistente");
  proposal(a);if(!e.hasPlan())throw new AssertionError("Reemplazo por defecto");
  op("aire");proposal(a);reject("ver");op("todo");reject("ver");
  if(e.hasPlan())throw new AssertionError("Plan viejo");
  Engine.Plan large=new Engine.Plan();large.blocks=new HashMap<>();large.token=e.s.token;
  for(int i=0;i<=Engine.MAX;i++)large.blocks.put(""+i,"4:0");
  try{e.validatePlan(large);throw new AssertionError();}
  catch(IllegalArgumentException err){if(!err.getMessage().contains("supera"))throw err;System.out.println("PASS "+err.getMessage());}
  proposal(a,b);if(!e.hasPlan())throw new AssertionError("Falta el plano correcto");
  for(String k:new String[]{"2,1,1","3,1,1","6,1,1"}){proposal(k);reject("ver");}
  proposal(a,b);op("ver");f.map.put(b,"1:0");reject("confirmar");
  if(f.writes!=0)throw new AssertionError();
  f.map.remove(b);f.fail=2;reject("confirmar");
  e=new Engine(f,root,root,0,zone);reject("a");op("recuperar");
  if(!f.map.get(a).equals("3:1"))throw new AssertionError();
  proposal(a,b);op("ver");op("confirmar");op("deshacer");
  if(!f.map.get(a).equals("3:1"))throw new AssertionError();
  System.out.println("PASS recovery and metadata");
 }
}
