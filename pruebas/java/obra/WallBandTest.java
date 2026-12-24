package obra;

import java.nio.file.*;
import java.util.*;
import static obra.Engine.check;
import static obra.WallBlocks.*;

/** Compare sparse rescans against a full terrain survey, block-for-block, including the aim ray. */
public final class WallBandTest {
 static WallRecipe style(){
  WallRecipe r=new WallRecipe();r.style=new WallStyle();return r;
 }
 static WallTerrain survey(WallDesign previous,double[] ray,boolean reduced){
  WallArea a=previous.a;WallTerrain next=new WallTerrain(a);
  if(reduced)next.limit(previous.next,null,ray);
  Engine.Grid grid=new Engine.Grid(){
   public String read(int x,int y,int z){throw new AssertionError();}
   public boolean write(int x,int y,int z,int id,int m){throw new AssertionError();}
   public void column(int x,int z,int lo,int hi,int[] target){
    int i=a.at(x,z);
    if(previous.out.cells[i]==null&&previous.t.original.cells[i]==null){
     next.columns[i]=previous.t.columns[i];
     int from=lo;
     for(int run:next.columns[i]){
      int end=(run&255)+1;Arrays.fill(target,from,end,run>>8);from=end;
     }
     return;
    }
    for(int y=lo;y<=hi;y++)target[y]=previous.t.result(previous.out,i,y);
   }
  };
  while(!next.step(grid,4000000L)){}
  previous.out.visit((i,y,b)->next.prior(i,y,previous.t.base(i,y),value(b),owner(b)));
  return next;
 }
 static void compare(WallPath p,boolean aim){
  WallDesign old=new WallDesign(p,style(),null,0);WallArea a=p.a;
  double[] ray=aim?new double[]{.5,p.bottom+5,.5,0,0,-1}:null;
  WallTerrain wide=survey(old,ray,false),sparse=survey(old,ray,true);
  WallPath all=new WallPath(wide,null,old.next),part=new WallPath(sparse,null,old.next);
  check(all.water==part.water&&all.highest==part.highest&&all.low==part.low,"Perfil exterior");
  check(Arrays.equals(all.cells,part.cells)&&Arrays.equals(all.depth,part.depth),"Geometría");
  int hit=WallBrief.aim(part,ray);check(hit==WallBrief.aim(all,ray)&&(!aim||hit>0),"Mira incompleta");
  WallRecipe coat=style();coat.action="paint";coat.style.gradient=-96;coat.airOnly=true;
  for(int phase=0;phase<3;phase++){
   if(phase==1){coat.focus=aim;coat.action="compose";coat.style.rib="none";}
   if(phase==2){coat.focus=false;coat.action="height";coat.top=Math.min(255,old.upper+6);coat.airOnly=false;}
   WallDesign expected=new WallDesign(all,coat,old.next,hit);
   WallDesign actual=new WallDesign(part,coat,old.next,hit);
   check(expected.changed==actual.changed&&Arrays.deepEquals(expected.out.cells,actual.out.cells),"Diferencia en "+coat.action);
   if(phase==0)check(actual.upper==old.upper&&actual.out.size==old.out.size,"Pintar cambió volumen o altura");
  }
  if(a.w>=500)check(5*sparse.scanned<wide.scanned,"Demasiadas columnas");
  System.out.printf(Locale.ROOT,"PASS %d celdas · %d de %d columnas (−%.1f%%) · pintura, módulo y altura idénticos%n",
    p.pit.cardinality(),sparse.scanned,wide.scanned,100.0*(wide.scanned-sparse.scanned)/wide.scanned);
 }
 public static void main(String[] args)throws Exception{
  for(int i=0;i<5;i++)compare(WallLab.synthetic(i==0?300:512,i,68,true),true);
  if(Files.exists(Paths.get("pruebas/privado/hueco.json")))compare(new WallPath(WallLab.replay(WallLab.read("hueco.json")),null,null),false);
 }
}
