package obra;
import java.nio.file.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import static obra.Engine.check;

/** An isolated level with the same flat layers as the local server. */
final class LargeGame {
 final InMemoryGame game;
 final WorldServer world;
 LargeGame(InMemoryGame g){game=g;world=g.world;}
 int id(int x,int y,int z){return Block.func_149682_b(world.func_180495_p(new BlockPos(x,y,z)).func_177230_c());}
 void run(int size)throws Exception{
  int radius=size/2;
  Files.write(Paths.get("obra.properties"),("player="+game.player.func_110124_au()+"\nworld=lab\nbox=exchange\ndim=0\nzone=-320,0,-320,319,255,319\n").getBytes("UTF-8"));
  int reach=(radius+31)/16;
  for(int cx=-reach;cx<reach;cx++)for(int cz=-reach;cz<reach;cz++)world.func_72964_e(cx,cz);
  int height=0;for(int y=255;y>=0;y--)if(id(0,y,0)!=0){height=y;break;}
  check(height==63,"Altura del mundo de prueba "+height);
  InMemoryGame.Desktop app=game.new Desktop();
  app.click(0,0,63,0);
  app.dig.kind=size==512?1:0;app.dig.w=app.dig.h=size;
  long start=System.nanoTime();
  app.send("excTodo");app.settle();
  check(app.site.excavated&&app.site.b==null&&id(0,5,0)==1&&id(0,6,0)==0&&id(0,0,0)==7&&id(radius,63,0)==2,"El corte no conservó piso y borde");
  System.out.println("PASS Vaciar "+size+" · "+(System.nanoTime()-start)/1000000+"ms");
  String prompt="Revestí el perímetro con una muralla de estilo industrial";
  app.ask(prompt);app.settle();
  check(app.review!=null&&app.ghost!=null&&app.wallBrief.bottom==6&&app.wallBrief.top==63,"Falta vista en corte completo: "+app.info);
  if(size==300){
   check(!app.fallback&&!app.lastLocal&&app.usage.equals("1× 620 in · 120 out"),"No se usó la CLI simulada: "+app.info);
   String chars=new String(Files.readAllBytes(Paths.get(System.getProperty("user.home"),"calls")),"UTF-8");
   System.out.println("PASS CLI simulada · "+chars+" caracteres");
  }
  check(app.wallBrief.scanned*4<app.wallBrief.total,"Se volvió a leer todo el corte");
  check(id(0,6,0)==0&&id(0,6,-radius)==0,"Escritura prematura");
  System.out.println("PASS contorno · "+app.wallBrief.scanned+" / "+app.wallBrief.total+" columnas");
  app.exportView(size+"-base");
  start=System.nanoTime();app.commit();
  int blocks=app.site.count;
  check(blocks>80000&&id(0,6,-radius)!=0&&id(0,20,0)==0,"Pared o centro incorrectos");
  System.out.println("PASS aplicar "+blocks+" posiciones · "+(System.nanoTime()-start)/1000000+"ms");
  app.ask("Invertí el degradado");app.settle();
  check(app.review!=null&&app.lastLocal&&!app.fallback&&app.usage.contains("0 tokens"),"No se aplicó revisión local");
  app.exportView(size+"-color");app.commit();
  for(int j=0;j<2;j++){app.send("deshacer");app.settle();check(app.info.contains("deshecha"),"Fallo al deshacer");}
  check(app.site.count==0&&app.site.excavated,"Se perdió la selección de Vaciar");
  int free=0;
  for(int x=-radius;x<radius;x++)for(int z=-radius;z<radius;z++)if(app.dig.contains(x+radius,z+radius)){
   check(id(x,5,z)==1,"Alteración del piso");
   for(int y=6;y<=63;y++){check(id(x,y,z)==0,"Quedan bloques de muro");free++;}
  }
  System.out.println("PASS escala "+size+" · "+free+" celdas restauradas · "+game.received+" paquetes");
 }
}
