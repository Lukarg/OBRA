package obra;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.check;
public class WandLab {
 public interface Ray{boolean hits(double[] start,double[] end,int[] block);}
 static void reject(Runnable fn){
  try{fn.run();throw new AssertionError("Aceptó un punto inválido");}
  catch(IllegalArgumentException expected){}
 }
 public static void run(Engine.Grid grid,Ray ray)throws Exception{
  Path path=Files.createTempDirectory("obra-wand");
  Engine e=new Engine(grid,path,path,0,new int[]{-32,0,-32,32,255,32});
  for(int flags=0;flags<16;flags++)for(int button=-1;button<=3;button++){
   boolean consumed=Wand.handles((flags&1)!=0,(flags&2)!=0,(flags&4)!=0,(flags&8)!=0,button);
   check(consumed==(flags==15&&(button==0||button==1)),"Mouse");
  }
  reject(()->Wand.protect(null,"marcaB"));
  System.out.println("PASS 80 combinaciones de botones, modo, foco, herramienta y pulsación");
  int[] a={8,10,8},b={10,10,8};
  double[] eye={9.5,13.5,8.5};
  Wand[] clicks={new Wand(0,0,a,new double[]{8.5,11,8.5}),new Wand(1,0,b,new double[]{10.5,10.875,8.5})};
  String original=grid.read(10,10,8);
  check(original.startsWith("54:")&&original.endsWith("!"),"cofre");
  for(Wand click:clicks){
   Wand.protect(e.s,click.op);
   double[] end=Wand.end(e.dim,click.dim,click.block,click.hit,eye);
   check(ray.hits(eye,end,click.block),"Rayo a "+click.op);
   e.run(click.op.equals("marcaA")?"a":"b",click.block,0,0);
  }
  e=new Engine(grid,path,path,0,e.zone);
  check(Arrays.equals(e.s.a,a)&&Arrays.equals(e.s.b,b)&&original.equals(grid.read(10,10,8))&&grid.read(8,10,8).equals("1:0"),"marcas o terreno");
  System.out.println("PASS 1.12.2 rayo a piedra A y cofre B, selección persistente y terreno intacto");
  reject(()->Wand.end(-1,0,a,clicks[0].hit,eye));
  reject(()->Wand.end(0,0,a,clicks[0].hit,0,0,0));
  reject(()->Wand.end(0,0,b,clicks[0].hit,eye));
  reject(()->Wand.end(0,0,b,new double[]{Double.NaN,10,8},eye));
  Engine.State s=e.s;s.prev="active";reject(()->Wand.protect(s,"marcaA"));
  grid.write(8,11,8,1,0);
  check(!ray.hits(eye,Wand.end(0,0,a,clicks[0].hit,eye),a),"Obstáculo");
  System.out.println("PASS dimensión, distancia, clic inválido, obra activa y bloque interpuesto");
 }
}
