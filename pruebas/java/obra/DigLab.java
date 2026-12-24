package obra;
import java.nio.file.*;
import static obra.Engine.*;
public class DigLab {
 static void run(Excavation d)throws Exception{while(!d.step(600,10000000L)){}}
 public static void run(Grid grid,Object world,int dim)throws Exception{
  Excavation.Access g=(Excavation.Access)Class.forName("obra.WorldDig").getDeclaredConstructors()[0].newInstance(world);
  Path path=Files.createTempDirectory("obra-testing");
  Engine e=new Engine(grid,path,path,dim,new int[]{-256,0,-256,256,255,256});
  e.run("a",new int[]{8,5,8},0,0);
  DigSpec d=new DigSpec();d.w=d.h=5;
  String chest=g.tile(8,10,8);check(chest!=null,"falta cofre");
  for(int flags=0;flags<(dim==0?2:4);flags++){
   d.bottom=(flags&1)>0;d.roof=(flags&2)>0;
   Excavation preview=new Excavation(e,g,"excLeer",d,e.s.token,null,null);run(preview);
   check(preview.s.mobs.size()==1,"item");check(preview.s.tiles.size()==1,"NBT");
   Excavation apply=new Excavation(e,g,"excCavar",null,e.s.token,preview.s.id,Excavation.consent(d));
   run(apply);check(g.entities(preview.s).isEmpty(),"entidad o drop");
   check(g.read(8,10,8)==0&&g.read(8,6,8)==0&&g.read(6,9,6)==1,"forma");
   check(g.read(8,0,8)==(d.bottom?0:7)&&g.read(8,5,8)==(d.bottom?0:1),"fondo");
   check(g.read(8,122,8)==0&&g.read(8,123,8)==(dim==0||d.roof?0:1),"corte");
   check(g.read(8,127,8)==((dim==0?d.bottom:d.roof)?0:7),"bedrock");
   check(g.read(8,128,8)==(dim==0?0:1),"arriba");
   run(new Excavation(e,g,"excVolver",null,e.s.token,null,null));
   check(chest.equals(g.tile(8,10,8))&&g.read(8,127,8)==7&&g.read(8,0,8)==7&&g.read(8,6,8)==(5|2<<12),"restauración");
   System.out.println("PASS Minecraft 1.12.2 dim "+dim+" "+Excavation.consent(d)+" corte, bedrock, item, cofre e inventario, metadata y undo");
  }
  // Include freshly loaded chunks on both sides of the original 64-block sector.
  d.w=137;d.h=11;d.kind=0;d.bottom=false;d.roof=dim==-1;
  grid.write(-57,10,8,1,0);grid.write(73,10,8,1,0);grid.write(-60,10,3,1,0);
  Sweep pass=new Sweep(e,(Sweep.Access)g,d,dim,e.s.token,Excavation.consent(d));
  int ticks=0;
  while(!pass.step(6000000L))if(++ticks>20000)throw new AssertionError();
  check(g.read(8,10,8)==0&&g.read(8,5,8)==1&&g.read(8,0,8)==7,"corte automático");
  check(g.read(8,127,8)==(dim==-1?0:7),"techo automático");
  check(g.read(-57,10,8)==0&&g.read(73,10,8)==0&&g.read(-60,10,3)==1,"extremos y borde");
  check(pass.entities>=1&&pass.percent()==100,"entidad y avance");
  System.out.println("PASS automático 137x11 dim "+dim+" en "+(ticks+1)+" pasos · extremos, cofre, objeto y bedrock");

 }
}
