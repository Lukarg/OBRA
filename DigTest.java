package obra;
import java.util.*;
import java.nio.file.*;
import static obra.Engine.*;
public class DigTest implements Excavation.Access {
 Map<String,Integer> blocks=new HashMap<>();
 boolean missing;
 public int read(int x,int y,int z){return missing?-1:blocks.getOrDefault(key(x,y,z),0);}
 public String name(int id){return "test"+id;}
 public String tile(int x,int y,int z){return null;}
 public void put(int x,int y,int z,int code,String nbt){blocks.put(key(x,y,z),code);}
 public Map<String,String> entities(Excavation.Snapshot s){return new HashMap<>();}
 public void remove(Map<String,String> entities,Excavation.Snapshot s){}
 public void restore(Map<String,String> entities,Excavation.Snapshot s){}
 interface Job{void run()throws Exception;}
 static void reject(Job job)throws Exception{
  try{job.run();throw new AssertionError("operación aceptada");}
  catch(IllegalArgumentException expected){System.out.println("PASS rechazo "+expected.getMessage());}
 }
 static void run(Excavation d)throws Exception{while(!d.step(25000,20000000L)){}}
 Engine e;
 DigSpec d=new DigSpec();
 Excavation action(String op)throws Exception{return new Excavation(e,this,op,d,e.s.token,Excavation.head(e.dir.resolve("excavaciones/review")),Excavation.consent(d));}
 public static void main(String[] args)throws Exception{new DigTest().test();}
 void test()throws Exception{
  Path root=Files.createTempDirectory("dig");
  Grid grid=new Grid(){
   public String read(int x,int y,int z){return "0:0";}
   public boolean write(int x,int y,int z,int id,int m){throw new AssertionError();}
  };
  e=new Engine(grid,root,root,0,new int[]{-256,0,-256,255,255,255});
  e.run("a",new int[]{0,5,0},0,0);
  d.w=d.h=512;d.kind=1;d.validate(e.s);
  int sum=0;
  for(int i=0;i<64;i++){d.tile=i;sum+=d.columns();}
  check(sum==262144,"512");d.tile=0;
  run(action("excLeer"));check(action("excCavar").n==1024000,"sector");
  System.out.println("PASS 512x512 · 64 sectores, lectura de 1024000 posiciones");
  e.s.a[0]=1;reject(()->action("excLeer"));e.s.a[0]=0;
  d.w=513;reject(()->action("excLeer"));
  d.w=d.h=128;d.kind=5;
  for(int i=10;i<=40;i++)for(int j:new int[]{10,40}){d.bits().set(i+128*j);d.bits().set(j+128*i);}
  d.flood(15,15,true);check(d.columns()==961,"relleno");
  d.flood(15,15,false);check(d.columns()==0,"borrador");
  for(int i=10;i<=40;i++)d.bits().set(128*i+10,128*i+41);d.commit();
  put(-45,9,-45,1,null);put(-45,10,-45,7,null);put(-60,9,-60,1,null);
  missing=true;reject(()->run(action("excLeer")));missing=false;
  run(action("excLeer"));
  d.bottom=true;reject(()->action("excCavar"));d.bottom=false;
  put(-45,9,-45,5,null);reject(()->run(action("excCavar")));put(-45,9,-45,1,null);
  Excavation job=action("excCavar");job.paused=true;job.step(1,100000000L);check(job.cursor==0,"pausa");job.paused=false;
  while(read(-45,9,-45)!=0)job.step(2000,20000000L);
  e=new Engine(grid,root,root,0,e.zone);
  reject(()->action("excLeer"));run(action("excRecuperar"));
  check(read(-45,9,-45)==1,"recuperación");
  run(action("excLeer"));run(action("excCavar"));
  check(read(-45,9,-45)==0&&read(-60,9,-60)==1&&read(-45,10,-45)==7,"contorno");
  Excavation undo=action("excVolver");
  while(read(-45,9,-45)!=1)undo.step(2000,20000000L);
  run(action("excRecuperar"));check(read(-45,9,-45)==0,"recuperación de undo");
  run(action("excVolver"));check(read(-45,9,-45)==1,"undo");
  System.out.println("PASS dibujo libre, relleno, pausa, reinicio parcial, deshacer interrumpido y restauración");
 }
}
