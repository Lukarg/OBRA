package obra;
import java.nio.file.*;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import static obra.Engine.check;

/** Real secondary WorldServer sharing the overworld save, with controlled test layers. */
final class NetherGame {
 final InMemoryGame g;
 NetherGame(InMemoryGame game){g=game;}
 int block(int x,int y,int z){return Block.func_149682_b(g.world.func_180495_p(new BlockPos(x,y,z)).func_177230_c());}
 void run()throws Exception{
  g.player.field_71093_bK=-1;
  Files.write(Paths.get("obra.properties"),("player="+g.player.func_110124_au()+"\nworld=lab\nbox=exchange\ndim=0\nzone=-32,0,-32,31,255,31\nzoneNether=0,0,0,63,127,63\n").getBytes("UTF-8"));
  for(int cx=0;cx<4;cx++)for(int cz=0;cz<4;cz++)g.world.func_72964_e(cx,cz);
  for(int x=0;x<64;x++)for(int z=0;z<64;z++){
   for(int y=0;y<128;y++)if(x>=16&&x<48&&z>=16&&z<48||y>=120)
    g.set(x,y,z,y==0||y==127?7:87,0);
  }
  InMemoryGame.Desktop app=g.new Desktop();app.dimension=-1;
  app.click(0,32,127,32);
  check(app.site.dim==-1,"Selección en dimensión incorrecta");
  app.dig.kind=1;app.dig.w=app.dig.h=32;
  app.send("excTodo");app.settle();
  check(app.site.excavated&&block(32,5,32)==87&&block(32,6,32)==0&&block(32,122,32)==0&&block(32,123,32)==87&&block(32,127,32)==7,"Corte del Nether: "+app.info);
  app.ask("Muralla del perímetro en estilo infernal");app.settle();
  check(app.review!=null&&app.ghost!=null&&app.wallBrief.bottom==6&&app.wallBrief.top==122,"Vista del Nether: "+app.info);
  app.exportView("nether");app.commit();int count=app.site.count;
  check(count>9000&&block(32,6,16)!=0&&block(32,60,32)==0,"Centro o muro en el Nether");
  app.ask("Revestí el piso de obsidiana");app.settle();
  check(app.review!=null&&app.ghost.interior()&&app.wallBrief.interior.floor==5,"Plano de piso "+app.info);
  app.commit();
  check(block(32,5,32)==49&&block(32,6,16)!=0&&block(32,123,32)==87,"Piso del Nether");
  app.send("deshacer");app.settle();
  check(block(32,5,32)==87&&app.site.count==count,"Se perdió el muro");
  app.send("deshacer");app.settle();
  for(int x=16;x<48;x++)for(int z=16;z<48;z++)for(int y=0;y<=127;y++){
   int expected=y==0||y==127?7:y<6||y>122?87:0;
   check(block(x,y,z)==expected,"No se restauró el corte en el Nether");
  }
  check(!Files.exists(Paths.get("lab/obra-0/current")),"Se alteró el mundo principal");
  System.out.println("PASS Nether dimensión -1 · "+count+" bloques · 131072 celdas, piso y techo comprobados");
 }
}
