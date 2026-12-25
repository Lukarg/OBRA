package obra;
import java.nio.file.*;
import static obra.Engine.check;
import static obra.WallArchive.*;
import static obra.WallTxTest.*;

public class GrassTest {
 public static void main(String[] args)throws Exception{
  int n=64;
  WallPath p=WallLab.synthetic(n,1,70,false);
  WallTerrain t=p.t;
  World w=new World(t);
  Path root=Files.createTempDirectory(Paths.get("build/tmp"),"grass");
  Engine.State s=WallLab.selection(n);
  Engine e=new Engine(w,root,root,0,s.zone);s.world=e.world;e.publish(s);
  WallRecipe r=new WallRecipe();r.style=new WallStyle();r.top=63;
  WallDesign d=new WallDesign(p,r,null,0);
  int col=-1;
  for(int i=0;i<t.a.n();i++)if(d.out.get(i,70)==1){col=i;break;}
  check(col>=0,"Falta ladera");
  int x=t.a.x(col),z=t.a.z(col);
  int[] ys=new int[256];
  for(int y=0;y<256;y++)ys[y]=t.raw(col,y);
  ys[70]=48;ys[71]=175*16+2;ys[72]=175*16+10;ys[73]=18*16+8;t.set(col,ys);
  for(int y=71;y<=73;y++)d.out.put(col,y,1);
  WallArchive a=WallArchive.save(e,d);
  w.write(x,70,z,2,0);w.write(x,72,z,175,11);w.write(x,73,z,18,0);
  w.write(x,70,z,54,0);
  try{run(edit(e,load(e,a.h),false));throw new AssertionError("cofre");}
  catch(IllegalArgumentException ok){check(w.writes==4,"tocó terreno");}
  w.write(x,70,z,2,0);
  run(edit(e,load(e,a.h),false));
  check(w.packed(x,70,z)==0,"no quitó");
  e=new Engine(w,root,root,0,s.zone);
  run(edit(e,load(e,a.h),true));
  check(w.packed(x,70,z)==32&&w.packed(x,72,z)==2811&&w.packed(x,73,z)==288,"estado incorrecto");
  System.out.println("PASS ladera, cofre, reinicio, deshacer");
 }
}
