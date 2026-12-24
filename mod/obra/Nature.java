package obra;
import java.util.*;
import static obra.Engine.*;

/** Only stable sources surrounded by the project itself. No external fluid edits. */
final class Nature {
 static final String WATER="9:0";
 static final Set<String> PLANTS=new HashSet<>(Arrays.asList("31:1","31:2","37:0","38:0","38:1","38:2","38:3","38:4","38:5","38:6","38:7","38:8"));
 static final Set<String> WALL=new HashSet<>(Arrays.asList("1","3","4","5","17","20","24","45","48","49","89","95","98","112","155","159","162","168","169","172","179","201","206","215","251"));
 static boolean solid(String v){return v!=null&&v.contains(":")&&WALL.contains(v.substring(0,v.indexOf(':')));}
 static boolean bed(String v){return v!=null&&v.startsWith("26:");}
 static boolean door(String v){return v!=null&&v.matches("(64|19[3-7]):[0-9]+!?");}
 /** Two blocks that only exist together. */
 static boolean paired(String v){return bed(v)||door(v);}
 static boolean halfDoor(Map<String,String> all,String k){
  String v=all.get(k);if(!door(v))return false;int[] p=pos(k);boolean top=Editor.meta(v)>7;
  String other=all.get(key(p[0],p[1]+(top?-1:1),p[2]));return !door(other)||Editor.id(other)!=Editor.id(v)||Editor.meta(other)>7==top;
 }
 static boolean sensitive(String v){return WATER.equals(v)||PLANTS.contains(v);}
 static int rank(String from,String to,boolean soilFirst){
  // Water can become a flower during rotation. Put its solid substrate in place
  // before draining the source. The substrate also closes the old pond.
  if(soilFirst&&"3:1".equals(to))return -2;
  if(WATER.equals(to))return 3;
  if(WATER.equals(from))return -1;
  if(sensitive(to))return 2;
  if(sensitive(from))return 0;
  return 1;
 }
 static final int[][] OFFSET={{0,-1,0},{-1,0,0},{1,0,0},{0,0,-1},{0,0,1}};
 static void checkCell(State state,String k,Engine live,State from,boolean preflight){
  String v=state.design.get(k);
  if(!sensitive(v))return;
  boolean water=WATER.equals(v);
  int[] p=pos(k);
  for(int[] d:OFFSET){
   String neighbor=key(p[0]+d[0],p[1]+d[1],p[2]+d[2]);
   String block=state.design.get(neighbor);
   if(water){
    check(solid(block)||WATER.equals(block),"Agua sin contención en "+neighbor);
    if(live!=null){
     String actual=live.read(neighbor);
     if(!WATER.equals(block)||(!preflight&&d[1]<0))check(block.equals(actual),"Contención modificada "+neighbor);
     // Every future source in this group is checked against the snapshot before
     // any water is placed. A rotation can move the pond onto leaves or stairs.
     else check(WATER.equals(actual)||actual.equals(value(from,neighbor)),"Conflicto de agua "+neighbor);
    }
   }else{
    check("3:1".equals(block),"Planta sin tierra estéril propia en "+neighbor);
    if(live!=null)check(block.equals(live.read(neighbor)),"Suelo modificado "+neighbor);
    break;
   }
  }
 }
 static void validate(State state){
  check(state.dim!=-1||!state.design.containsValue(WATER),"No se admite agua en el Nether");
  check(Collections.frequency(state.design.values(),WATER)<=256,"Máximo 256 fuentes por plano");
  for(String k:state.design.keySet())checkCell(state,k,null,null,false);
  for(String k:state.design.keySet())check(!halfDoor(state.design,k),"Puerta incompleta en "+k);
  // Half a bed breaks with the first neighbor update. Outside the overworld a bed explodes.
  for(Map.Entry<String,String> e:state.design.entrySet())if(bed(e.getValue())){
   check(state.dim==0,"Las camas explotan fuera del mundo normal");
   int m=Integer.parseInt(e.getValue().substring(3)),s=m<8?1:-1;int[] p=pos(e.getKey());
   String other=key(p[0]+s*new int[]{0,-1,0,1}[m&3],p[1],p[2]+s*new int[]{1,0,-1,0}[m&3]);
   check(("26:"+(m^8)).equals(state.design.get(other)),"Cama incompleta en "+e.getKey());
  }
 }
}
