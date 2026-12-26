package obra;

import java.util.*;
import java.util.regex.*;
import static obra.WallPrompt.*;
import static obra.WallBlocks.*;
import static obra.WallStudio.*;

/** Exact shortcuts for unambiguous requests. Custom layouts and reference
 * images go through the same MCP tools, without an extra menu. */
final class InteriorStudio {
 static final String INSTRUCTIONS="Sos arquitecto de Minecraft Java 1.12.2. Usá solo herramientas de obra. Primero inspect, después floor para un revestimiento continuo o shape para geometría libre por lotes. El perímetro ya está excavado. No rehagas la pared. El origen [0,0,0] es el centro del piso medido, Y=1 es el primer bloque libre. Centrá el conjunto salvo indicación explícita: los extremos de su planta deben dejar márgenes opuestos iguales (un bloque de diferencia si cambia la paridad). Norte es Z negativa. spans muestra cortes [z,xMin,xMax], terrain muestras [x,z,y,id*16+meta]. target es la mira relativa si la pide. pieces muestra [x,y,z,X,Y,Z,cantidad]. El recorte sigue el contorno real. Podés sustituir bloques y abrir espacio con - dentro de la obra salvo restricciones del usuario. Conservá lo ajeno al pedido. Para una revisión reemplazá las piezas por nombre con remove y reconstruí esas piezas. Usá nombres cortos, volúmenes variados, capas, recorridos, iluminación, texturas, escaleras y losas en id:meta 1.12.2. Aprovechá todo el espacio y altura disponibles según el pedido. Inspeccioná preview, corregí y terminá con stage. Pedido del jugador: ";
 static boolean simple(String s){
  return !words(s,"(foto|imagen|referencia|logotipo|logo|pixelart|dibujo|letras?|simbolo|dragon|car[a-z]* de|escudo|espiral|mapa|tablero de juego|patron de|dorado y|degradado|nombre|escribe|escribi|rosas?|flor(es)?|lag[oa]|cascada|iluminaci[oó]n oculta|ruinas|ciudad|serpiente|montana|estilo [a-z]+ de)")&&
    !s.matches("(?s).*(\\d+ ?[x×] ?\\d+|[xz] *[=:] *-?\\d+|\\d+ bloques (al|hacia|de) (norte|sur|este|oeste)).*");
 }
 static final String[][] MATERIALS={
  {"ladrillos de piedra","98:0"},{"cuarzo","155:0"},{"piedra","1:0"},{"andesita","1:5"},
  {"vidrio|cristal","20:0"},{"obsidiana","49:0"},{"madera|roble","5:0"},{"prismarina","168:0"},
  {"hormigon blanco|concreto blanco","251:0"},{"hormigon negro|concreto negro","251:15"}};
 // Only consume a floor request locally when we can account for its details.
 // Unknown motifs, materials, dimensions and placements must reach the agent.
 static boolean localFloor(String s){
  String t=Preserve.REQUEST.matcher(s).replaceAll(" ");
  t=t.replaceAll("\\b(?:y\\s*[=:]?\\s*|capa\\s+|altura\\s+)(\\d{1,3})\\b"," ");
  for(String[] m:MATERIALS)t=t.replaceAll("\\b(?:"+m[0]+")\\b"," ");
  t=t.replaceAll("\\b(?:ciencia ficcion|sci.fi|industrial|espacial|futurist[ao]|orbital|gotic[oa]|oscuro|japones[a]?|oriental|pagoda|nether|infernal|catedral)\\b"," ");
  t=t.replaceAll("\\b(?:hac[eé](?:me|r)?|hacerme|haz(?:me)?|pon[eé](?:me|r)?|disena(?:me|r)?|genera(?:me|r)?|crea(?:me|r)?|construi(?:me|r)?|coloca(?:me|r)?|cambia(?:me|r)?|revesti(?:me|r)?|pavimenta\\w*|adoquina\\w*|quiero|que|hagas|sea|me|por favor|dale|tipo|estilo|del?|el|la|las|los|un[ao]?|en|al|a|para|por|y|con|todo[s]?|toda[s]?|solo|aire|nada|sin|reemplazar|borrar|tocar|usar|completo|entero|actual|nuevo|bien|muy|detallado|lindo|abajo|encima|arriba|sobre)\\b"," ");
  t=t.replaceAll("\\b(?:piso|suelo|pavimento|solado|baldosas?|floor|terreno|pozo|perimetro|fondo|interior|hueco|patron|ajedrez\\w*|damero|cuadros|tablero|liso|uniforme|plano|circuitos?|lineas? de luz|tecnic[oa]|estrellas?|rosa de los vientos|anillos?|circulos?|concentric\\w*|cuadricula|cuadrados?|blanc[ao]s?|negr[ao]s?)\\b"," ");
  return t.matches("[\\s,.!?¡¿]*");
 }
 static String[] palette(WallBrief b,WallRecipe r,String art){
  List<String> pool=new ArrayList<>();
  for(String k:r.use)if(InteriorPlan.floorBlock(k)&&InteriorPlan.allowed(code(k),r))pool.add(k);
  WallStyle basis=art!=null?style(art,0):b.style;
  String[] base=basis==null?"1:5 98:0 251:7 155:0 168:2 169:0".split(" "):
    new String[]{basis.colors[1],basis.colors[3],basis.colors[0],basis.colors[2],basis.colors[5],"169:0"};
  if(pool.isEmpty())for(String k:base)if(InteriorPlan.floorBlock(k)&&InteriorPlan.allowed(code(k),r))pool.add(k);
  if(pool.isEmpty()&&!r.strict)for(int v:WallPalette.CUBES)if(InteriorPlan.allowed(v,r))pool.add(state(v));
  Engine.check(!pool.isEmpty(),"Falta un material habilitado para el piso");
  String[] out=new String[6];for(int j=0;j<6;j++)out[j]=pool.get(j%pool.size());
  return out;
 }
 static String pattern(String s,String art){
  if(words(s,"ajedrez\\w*|damero|cuadros|tablero"))return "checker";
  if(words(s,"liso|plano de|uniforme|solo de|sin patron"))return "plain";
  if(words(s,"circuitos?|lineas? de luz|tecnic[oa]"))return "circuit";
  if(words(s,"estrellas?|rosa de los vientos"))return "star";
  if(words(s,"anillos?|circulos?|concentric\\w*"))return "rings";
  if(words(s,"baldosas?|cuadricula|cuadrados?"))return "tiles";
  return "orbital".equals(art)?"circuit":"cathedral".equals(art)?"cloister":"pagoda".equals(art)?"tatami":"star";
 }
 static String local(String text,WallBrief b,WallRecipe r,int seed){
  InteriorBrief area=b.interior;String s=plain(text).replaceAll("[!.]+$","");
  boolean floor=floor(s),level=level(s),outside=exterior(s);
  boolean objects=words(s,"torres?|obeliscos?|casas?|castillos?|plazas?|puentes?|escaleras?|fuentes?|templos?|plataformas?|edificios?|jardines?|jardin|estatuas?|islas?|maquinas?|bosques?|bases?|taller|granjas?|monumentos?|portales?|arbol(es)?|columnas? de|faroles?|pilares? de|estanque|estacion|escultura|caminos?|senderos?|catedral|piramide");
  boolean remove=words(s,"borra|saca|elimina|retira|quita|desarma");
  InteriorPlan p=new InteriorPlan();
  r.inside=p;r.action="inside";
  if(s.matches("(retira|borra|saca|quita|elimina|desarma) (los )?muros (interiores|internos|de adentro)")){
   p.remove=area.pieces.keySet().stream().filter(k->k.matches("muro_[0-9]+")).toArray(String[]::new);
   Engine.check(p.remove.length>0,"No hay piezas de muro interior");
   return "Retirar "+p.remove.length+" muros interiores";
  }
  p.edit=InteriorEdit.prompt(s,area);
  if(p.edit!=null)return "Pieza";
  if(remove&&s.matches("(borra|saca|elimina|retira|quita|desarma) (el |la )?(piso|[a-z][a-z0-9_]{0,19})")){
   String k=s.substring(s.lastIndexOf(' ')+1);
   if(k.equals("piso")||area.pieces.containsKey(k)){p.remove=new String[]{k};return "Retirar "+k;}
  }
  if(combined(s)||!simple(s)||remove&&floor||words(s,"arriba de|sobre el piso|piso (superior|de arriba|de abajo)|segundo piso|primer piso|sin piso|no (toques|cambies) el piso"))return null;
  Matcher height=Pattern.compile("\\b(?:y\\s*[=:]?\\s*|capa\\s+|altura\\s+)(\\d{1,3})\\b").matcher(s);
  if(level&&(!objects||words(s,"columnas de (piedra|tierra|terreno)"))&&
     !words(s,"disena\\w*|decora\\w*|pavimenta\\w*|revesti\\w*|piso de|piso con|y (?:hace|pone|crea|construi|genera)\\w*")){
   p.grade=grade(s);
   p.level=!outside||floor||words(s,"interior|dentro|adentro|centro|fondo");
   if(height.find()){
    if(outside)return null;
    p.lift=Integer.parseInt(height.group(1))-area.floor;
    p.grade=false;
   }
   return "Nivelar";
  }
  if(floor&&!objects&&localFloor(s)){
   String spec=Preserve.REQUEST.matcher(s).replaceAll(" ").trim();
   String art=theme(spec);
   p.surface=pattern(spec,art!=null?art:b.style==null?null:b.style.art);
   p.colors=palette(b,r,art);
   List<String> materials=new ArrayList<>();
   for(String[] pair:MATERIALS)if(words(spec,pair[0])){
    materials.add(pair[1]);spec=spec.replaceAll("\\b(?:"+pair[0]+")\\b"," ");
   }
   if(words(spec,"negro y blanco|blanco y negro|blancas y negras|negras y blancas")){
    p.colors=new String[]{"251:0","251:15"};
   }else if(materials.size()==1){
    if(art==null&&!words(spec,"ajedrez\\w*|damero|tablero|cuadros|baldosas?|estrellas?|anillos?|circulos?|circuitos?|cuadricula|tecnic[oa]")){
     p.surface="plain";p.colors=new String[]{materials.get(0)};
    }else p.colors[0]=materials.get(0);
   }else if(!materials.isEmpty()){
    if(!"checker".equals(p.surface)||materials.size()!=2)return null;
    p.colors=materials.toArray(new String[0]);
   }
   if(height.find())p.lift=Integer.parseInt(height.group(1))-area.floor;
   else if(r.airOnly||words(s,"encima|arriba|sobre el terreno"))p.lift=1;
   p.grade=level&&outside;
   return "Piso";
  }
  // Offline examples remain ordinary, editable shape recipes.
  if(!floor&&s.matches("(?s)(hace|pone|construi|coloca|crea|genera|disena)? ?(un |una )?(obelisco|torre)( de (piedra|cuarzo))?( en el centro( del perimetro)?| (adentro|dentro) del perimetro)?")){
   int h=Math.min(area.high-area.floor,Math.max(8,Math.min(area.rim-area.floor-2,Math.min(area.width,area.length)/3)));
   if(h<8)return null;
   String main=s.contains("cuarzo")?"155:0":"98:0";
   if(s.contains("torre"))p.ops=new String[]{
     "cilindro torre 1:5 -5 1 -5 5 1 5","aro torre "+main+" -4 2 -4 4 "+(h-4)+" 4",
     "caja torre - -1 2 3 1 4 4","cilindro torre 5:5 -5 "+(h-3)+" -5 5 "+(h-3)+" 5",
     "aro torre 85:0 -5 "+(h-2)+" -5 5 "+(h-2)+" 5","cono torre 168:2 -6 "+(h-1)+" -6 6 "+h+" 6"};
   else p.ops=new String[]{
     "caja obelisco 1:5 -3 1 -3 3 1 3","caja obelisco "+main+" -2 2 -2 2 3 2",
     "caja obelisco "+main+" -1 4 -1 1 "+(h-2)+" 1","line obelisco 169:0 0 4 -1 0 "+(h-2)+" -1",
     "piramide obelisco 41:0 -1 "+(h-1)+" -1 1 "+h+" 1"};
   return "Centro";
  }
  return null;
 }
}
