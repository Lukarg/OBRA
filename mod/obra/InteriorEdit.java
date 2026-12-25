package obra;
import java.io.IOException;
import java.util.*;
import java.util.regex.*;
import static obra.Engine.*;
import static obra.WallBlocks.*;

/** Reuse the hand editor on a frozen subset of a perimeter. A click cannot
 * select the retaining shell, the grading or the floor as part of "todo". */
final class InteriorEdit {
 static final String PIECE="[a-z][a-z0-9_]{0,19}";
 static final String NUMBER="(\\d{1,3}|un|uno|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez)";
 static final List<String> NUMBERS=Arrays.asList("cero","uno","dos","tres","cuatro","cinco","seis","siete","ocho","nueve","diez");
 static boolean supports(String order){
  return order!=null&&order.length()<=120&&order.matches("(mover|girar|espejar|copiar|repetir|borrar|cambiar|forma|linea|texto|estampar|pegar) .+");
 }
 static boolean named(String order){
  return order!=null&&order.matches("(mover|girar|espejar|copiar|repetir|borrar|cambiar|estampar) .+");
 }
 static boolean export(String order){
  return order!=null&&order.matches("guardar "+PIECE);
 }
 static State select(WallJob.Survey survey,String name){
  State source=new State();WallPath path=survey.path;WallArea area=path.a;
  WallMemory prior=survey.memory;
  source.mode=survey.brief.airOnly?"aire":"todo";
  source.zone=area.bounds();source.dim=area.dim;
  if(prior!=null){
   source.wallPieces=prior.pieces.values().toArray(new String[0]);
   if(name!=null)path.t.previous.visit((i,y,v)->{
    String part=prior.pieces.get(owner(v));
    if(part==null||!name.equals("todo")&&!part.equals(name)||value(v)==0)return;
    check(source.design.size()<MAX,"La pieza supera el máximo de edición manual");
    String key=key(area.x(i),y,area.z(i));
    source.design.put(key,state(value(v)));source.parts.put(key,part);
   });
  }
  if(name!=null)check(!source.design.isEmpty(),"No existe esa pieza en el interior");
  return source;
 }
 static String resolve(String name,InteriorBrief b){
  if(name==null||name.isEmpty())return b.pieces.size()==1?b.pieces.keySet().iterator().next():null;
  if(b.pieces.containsKey(name))return name;
  String hit=null;
  for(String n:b.pieces.keySet())if(n.startsWith(name+"_")){
   if(hit!=null)return null;
   hit=n;
  }
  return hit;
 }
 static String prompt(String text,InteriorBrief b){
  if(b.pieces.isEmpty())return null;
  String s=text.replaceAll(" +"," ");
  String piece="(?: (?:el |la )?@?("+PIECE+"))?";
  Matcher turn=Pattern.compile("(?:gira|rota)(?:lo|la|me)?"+piece+" (90|180|270)(?: grados|°|º)?").matcher(s);
  if(turn.matches()){
   String k=resolve(turn.group(1),b);
   return k==null?null:"girar "+k+" "+turn.group(2);
  }
  Matcher move=Pattern.compile("(subi|baja|eleva|levanta|move|desplaza|copia)(?:lo|la|me)?"+piece+" "+NUMBER+"(?: bloques?)?(?: (?:al |hacia el |hacia )?(norte|sur|este|oeste|arriba|abajo))?").matcher(s);
  if(!move.matches())return null;
  String verb=move.group(1),k=resolve(move.group(2),b),count=move.group(3),dir=move.group(4);
  if(k==null)return null;
  if(dir==null){
   if(verb.matches("move|desplaza|copia"))return null;
   dir=verb.equals("baja")?"abajo":"arriba";
  }
  int n=count.equals("un")?1:NUMBERS.contains(count)?NUMBERS.indexOf(count):Integer.parseInt(count);
  int x=dir.equals("este")?n:dir.equals("oeste")?-n:0;
  int y=dir.equals("arriba")?n:dir.equals("abajo")?-n:0;
  int z=dir.equals("sur")?n:dir.equals("norte")?-n:0;
  return (verb.equals("copia")?"copiar ":"mover ")+k+" "+x+" "+y+" "+z;
 }
 final State before;
 final Plan after;
 InteriorEdit(Engine e,WallJob.Survey survey,String order)throws IOException{
  check(supports(order),"Orden de interior desconocida");
  WallPath path=survey.path;WallArea area=path.a;
  before=select(survey,named(order)?order.trim().split(" +")[1]:null);
  Editor editor=new Editor(e,before,order,key->{
   int[] at=pos(key);int i=area.at(at[0],at[2]);
   check(i>=0&&path.interior.get(i)&&at[1]>=area.lo&&at[1]<=area.hi,"La pieza sale del perímetro");
   int raw=path.t.raw(i,at[1]);
   check(raw>=0,"Hay un bloque protegido en la pieza");
   return state(raw);
  });
  after=editor.plan();
 }
 void apply(InteriorBuild build){
  WallDesign d=build.d;WallArea a=d.a;
  // Discard the original only in the scratch drawing. A failed placement
  // never reaches the archive, even for a partially obstructed move.
  for(String k:before.design.keySet()){
   if(Objects.equals(before.design.get(k),after.blocks.get(k))&&Objects.equals(before.parts.get(k),after.parts.get(k)))continue;
   int[] at=pos(k);int i=a.at(at[0],at[2]);
   check(!d.request.protects(d.t.raw(i,at[1]))&&!d.request.keepBuildings,"La pieza contiene un bloque a conservar");
   build.release(i,at[1]);
  }
  for(Map.Entry<String,String> cell:after.blocks.entrySet()){
   String k=cell.getKey(),name=after.parts.get(k);
   if(Objects.equals(before.design.get(k),cell.getValue())&&Objects.equals(before.parts.get(k),name))continue;
   int[] at=pos(k);int i=a.at(at[0],at[2]),y=at[1],block=code(cell.getValue());
   check(i>=0&&d.p.interior.get(i)&&y>=a.lo&&y<=a.hi,"La pieza sale del perímetro");
   check(name!=null&&!name.equals("piso")&&material(cell.getValue())&&placeable(block)&&
     !Nature.paired(cell.getValue())&&InteriorPlan.allowed(block,d.request),"Material no apto para esa pieza");
   int occupied=d.out.get(i,y);
   check(occupied==0||value(occupied)==0,"La pieza chocaría con el piso, una pared u otra pieza");
   check(!build.air||d.t.raw(i,y)==0||before.design.containsKey(k),"Solo aire impide reemplazar el destino");
   int part=build.piece(name);
   build.put(i,y,part,block);
   check(d.out.get(i,y)==packed(part,block),"No se puede completar la pieza en ese lugar");
  }
 }
}
