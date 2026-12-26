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
  int wall=id(0,6,-radius);
  app.ask("Hacé un piso de ciencia ficción en el perímetro");app.settle();
  check(app.review!=null&&app.ghost.interior()&&app.wallBrief.interior.floor==5&&app.lastLocal,"Falta piso "+app.info);
  check(app.ghost.get(app.ghost.a.at(0,0),5)!=0&&id(0,5,0)==1,"Falta vista en el centro o escritura prematura");
  app.exportView(size+"-floor");app.commit();
  check(id(0,5,0)==169&&id(0,6,-radius)==wall&&id(radius,5,0)==1,"Material, pared o borde");
  if(size==300){
   String partial="Un pabellón central de prueba interrumpida";
   app.ask(partial);app.permit=new BuildPermit(app,partial);app.settle();
   check(app.review!=null&&app.fallback&&app.permit==null&&id(0,6,0)==0,"Recuperación sin Auto "+app.info);
   System.out.println("PASS borrador interrumpido en revisión manual sin colocar");
   app.ask("Un pabellón con cuatro columnas en el centro");app.settle();
   check(app.review!=null&&app.ghost.interior()&&!app.lastLocal&&!app.fallback,"MCP de interior "+app.info);
   app.commit();check(id(0,6,0)==98&&id(3,9,3)==155&&id(0,5,0)==169,"Pabellón");
   check(Arrays.asList(app.site.pieces).containsAll(Arrays.asList("base","columnas","techo")),"Faltan piezas en el inspector");
   app.ask("Subí el techo dos bloques");app.settle();
   check(app.review!=null&&app.lastLocal&&app.ghost.interior()&&id(0,12,0)==168,"No revisó el movimiento local "+app.info);
   app.commit();check(id(0,12,0)==0&&id(0,14,0)==168&&id(3,9,3)==155,"El techo no subió solo");
   app.edit("mover techo 18 0 0");app.settle();
   check(id(0,14,0)==0&&id(18,14,0)==168&&app.review==null,"Mover con un botón "+app.info);
   app.edit("mover techo 180 0 0");app.settle();
   check(id(18,14,0)==168&&app.review==null&&app.info.contains("perímetro"),"Movimiento fuera de la máscara "+app.info);
   app.hold=Hold.move("techo");
   app.edit("mover techo 2 0 0");app.settle();
   check(app.review!=null&&app.ghost!=null&&id(13,14,0)==168,"La rueda no esperó al clic "+app.info);
   app.hold=null;app.send("deshacer");app.settle();app.send("deshacer");app.settle();
   check(id(0,12,0)==168&&id(18,14,0)==0&&id(0,5,0)==169,"Deshacer en orden");
   app.edit("forma caja 5:4 3 4 0 20 5 20");app.settle();
   check(id(20,6,20)==5&&Arrays.asList(app.site.pieces).contains("caja_1"),"Forma dentro del perímetro "+app.info);
   app.edit("repetir caja_1 1 0 0");app.settle();
   check(id(23,6,20)==5&&Arrays.asList(app.site.pieces).contains("caja_2"),"Copia de la pieza "+app.info);
   app.edit("guardar caja_2");app.settle();Path saved=Paths.get("schematics/caja_2.schematic");
   for(int j=0;j<200&&!Files.isRegularFile(saved);j++)Thread.sleep(20);
   check(Files.isRegularFile(saved)&&Files.size(saved)>30,"Guardar una pieza del perímetro "+app.info);
   app.send("deshacer");app.settle();app.send("deshacer");app.settle();
   check(id(20,6,20)==0&&id(23,6,20)==0&&id(0,6,-radius)==wall,"Se perdió el perímetro");
   System.out.println("PASS cambios locales del techo, rueda, límite circular, formas, copias y deshacer");
   app.send("deshacer");app.settle();
   check(id(0,6,0)==0&&id(0,5,0)==169,"Deshacer modificó el piso");
  }
  app.send("deshacer");app.settle();
  check(id(0,5,0)==1&&id(0,6,-radius)==wall,"Deshacer modificó la pared");
  System.out.println("PASS piso completo "+size+" · dentro del mismo sitio, pared intacta");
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
