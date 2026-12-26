package obra;
import java.io.*;
import java.util.*;
import static obra.Engine.check;
public class CompositionTest {
 public static void main(String[] args)throws Exception{
  WallPath path=WallLab.synthetic(160,1,65,false);
  String ask="reemplaza el 77 con otra cosa";
  check(!WallPrompt.inside(ask)&&!WallPrompt.inside("Cambiá el número 123 por una estrella"),"Inscripción enviada al interior");
  check(WallPrompt.inside("Reemplazá el 77:0 por vidrio")&&WallPrompt.inside("Cambiá el piso a Y=77"),"Confundió un material o altura");
  WallRecipe initial=new WallRecipe();initial.style=WallStudio.style("canvas",5);
  initial.style.strokes=new int[][]{
   {3,0,-70,15,70,90,3,4,0},{3,0,-45,70,-5,70,3,0,4},{3,0,-5,70,-35,40,3,0,4},
   {3,0,5,70,45,70,3,0,4},{3,0,45,70,15,40,3,0,4}};
  WallDesign installed=new WallDesign(path,initial,null,0);
  WallDesign changed=InteriorTest.revise(installed,ask);
  check(changed.changed>0&&changed.added+changed.removed+changed.exterior==0,"Cambió volumen");
  changed.out.visit((i,y,v)->{if(v!=installed.out.get(i,y))check(WallBlocks.owner(v)%3==1&&WallDesign.wall(v),"Otro paño");});
  check(WallEmblem.replacement(ask,changed.next.style)==null,"Sigue el letrero");
  System.out.println("PASS inscripción, altura, id y conservación de la pared");
  Set<Integer> depths=new HashSet<>();
  for(String art:WallStudio.ARTS){
   WallRecipe r=new WallRecipe();r.style=WallStudio.style(art,41);
   r.style.strokes=new int[][]{{4,1,-90,5,70,55,3,4,5}};
   WallDesign d=new WallDesign(path,r,null,0);
   WallSheet sheet=new WallSheet(WallView.of(d));
   check(depths.add(Arrays.hashCode(sheet.depth)),"Fachada repetida");
   javax.imageio.ImageIO.write(sheet.image,"png",new File("build/"+art+".png"));
   System.out.println(art+" "+d.summary());
   check(WallStudio.preview(r.style,r,60).getHeight()>0,"vista");
   r.style.strokes[0][6]=5;
   try{r.validate();throw new AssertionError("Profundidad");}catch(IllegalArgumentException ok){}
  }
 }
}
