package obra;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.check;
import static obra.WallArchive.*;
import static obra.WallBlocks.*;
public class WallTxTest {
 static final class World implements Engine.Grid {
  final WallTerrain start;final WallCells live;
  int writes;int fail=-1;long max;
  World(WallTerrain t){start=t;live=new WallCells(t.a.n());}
  public String read(int x,int y,int z){return state(packed(x,y,z));}
  public int packed(int x,int y,int z){
   int i=start.a.at(x,z),v=live.get(i,y);return v==0?start.raw(i,y):value(v);
  }
  public boolean write(int x,int y,int z,int b,int m){
   if(writes++==fail)return false;
   int i=start.a.at(x,z),v=b*16+m;
   live.put(i,y,v==start.raw(i,y)?0:WallBlocks.packed(0,v));
   return true;
  }
 }
 static void run(WallBatch b)throws Exception{
  int n=0;
  while(!b.step(4000000L))check(++n<100000,"Límite de tiempo");
 }
 static WallBatch edit(Engine e,WallArchive r,boolean undo)throws Exception{
  return new WallBatch(e,r,new Frame(r.h.id,e.s.token,undo),false);
 }
 static void test(WallPath path,int size)throws Exception{
  WallTerrain t=path.t;
  World w=new World(t);
  Path root=Files.createTempDirectory(Paths.get("build"),"tx");
  Engine.State s=WallLab.selection(size);
  Engine e=new Engine(w,root,root,0,s.zone);s.world=e.world;e.publish(s);
  WallDesign d=WallLab.compile(path);WallArchive r=WallArchive.save(e,d);
  WallArchive data=WallArchive.load(e,head(e,r.h.id));
  check(data.at.length==d.changed,"Cantidad de cambios inesperada");
  int x=t.a.x(data.i(0)),y=data.y(0),z=t.a.z(data.i(0));
  w.write(x,y,z,54,0);
  try{run(edit(e,data,false));throw new AssertionError("conflicto");}
  catch(IllegalArgumentException good){check(w.writes==1&&!pending(e),"Escritura antes de validar");}
  w.write(x,y,z,data.before(0)>>4,data.before(0)&15);
  WallBatch b=edit(e,data,false);
  while(b.phase==0)b.step(1000000);
  b.step(3000000);
  check(pending(e)&&w.live.size>0,"Falta diario");
  e=new Engine(w,root,root,0,s.zone);
  run(new WallBatch(e,data,Engine.load(e.dir.resolve(PENDING),Frame.class),true));
  check(w.live.size==0&&!pending(e),"Rollback falló");
  run(edit(e,data,false));
  check(w.live.size==d.changed&&e.s.wall.equals(data.h.id),"Resultado incorrecto");
  check(WallArchive.find(e).equals(e.s.wall),"Identidad perdida");
  // Crash after the durable commit, before on-disk indices are refreshed.
  Frame committed=new Frame(r.h.id,s.token,false);committed.commit=e.s.token;
  Engine.save(e.dir.resolve(PENDING),committed);
  Files.delete(e.dir.resolve(location(e.s)));
  e=new Engine(w,root,root,0,s.zone);
  check(!pending(e)&&Files.isRegularFile(e.dir.resolve(location(e.s)))&&e.s.wall.equals(r.h.id),"Commit incompleto");
  WallBatch undo=edit(e,data,true);
  w.fail=w.writes+77;
  try{run(undo);throw new AssertionError("Se ignoró el fallo");}
  catch(IllegalArgumentException expected){undo.checkpoint();}
  check(Engine.load(e.dir.resolve(PENDING),Frame.class).through==78,"Punto de recuperación incorrecto");
  e=new Engine(w,root,root,0,s.zone);
  run(new WallBatch(e,data,Engine.load(e.dir.resolve(PENDING),Frame.class),true));
  check(w.live.size==d.changed&&!pending(e),"Falló la recuperación de deshacer");
  run(edit(e,data,true));check(w.live.size==0&&e.s.wall==null,"No restauró");
  System.out.println("PASS "+size+"² conflicto, reinicio, recuperar, aplicar y deshacer "+d.changed);
 }
 public static void main(String[] args)throws Exception{test(WallLab.synthetic(512,1,68,false),512);}
}
