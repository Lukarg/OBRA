package obra;
import java.io.*;
import java.util.*;
import static obra.Engine.check;
public class CompositionTest {
 public static void main(String[] args)throws Exception{
  WallPath path=WallLab.synthetic(160,1,65,false);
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
