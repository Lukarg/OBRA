package obra;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.command.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import static obra.Engine.check;

/** What the player types after //. Names become numbers here, and Region checks everything again on the server. */
final class Commands {
 /** name, arguments, group. In the arguments: b block or mix, m blocks to look for, n number, d direction, with the name to show after a colon. The rest is literal. */
 static final String[][] LIST={
  {"wand","","Selección"},{"pos1","[cursor]","Selección"},{"pos2","[cursor]","Selección"},{"sel","","Selección"},{"desel","","-"},{"info","","Selección"},{"size","","-"},{"chunk","","Selección"},
  {"expand","n:cuánto|vert d","Selección"},{"contract","n:cuánto d","Selección"},{"outset","n:cuánto","Selección"},{"inset","n:cuánto","Selección"},{"shift","n:cuánto d","Selección"},
  {"set","b","Zona"},{"fill","b","-"},{"replace","m:buscado b:nuevo","Zona"},{"walls","b","Zona"},{"faces","b","Zona"},{"hollow","n:grosor b","Zona"},{"line","b","Zona"},{"drain","","Zona"},{"noiseset","b n:escala n:corte","Zona"},
  {"overlay","b","Terreno"},{"naturalize","","Terreno"},{"smooth","n:veces","Terreno"},{"green","","Terreno"},{"snow","","Terreno"},{"rockify","n:radio n:escala","Terreno"},{"fuzzify","n:radio n:cantidad","Terreno"},
  {"copy","","Copiar"},{"paste","-a|-o","Copiar"},{"flip","x|y|z","Copiar"},{"rotate","90|180|270","Copiar"},{"move","n:cuánto d b","Copiar"},{"stack","n:veces d","Copiar"},
  {"sphere","b n:radio","Formas"},{"vsphere","b n:radio","Formas"},{"cyl","b n:radio n:alto","Formas"},{"hcyl","b n:radio n:alto","Formas"},{"pyramid","b n:alto","Formas"},{"hpyramid","b n:alto","Formas"},{"torus","b n:radio n:tubo -h","Formas"},{"cone","b n:radio n:alto -h|-d","Formas"},{"polygon","b n:lados n:radio n:alto -h","Formas"},{"poly","b n:lados n:radio n:alto -h","-"},
  {"brush","sphere|cyl|smooth|none b n:radio n:alto","Pincel y máscara"},{"gmask","m","Pincel y máscara"},{"mask","m","-"},
  {"count","m","Contar y deshacer"},{"distr","","Contar y deshacer"},{"undo","n:veces","Contar y deshacer"},{"redo","n:veces","Contar y deshacer"},
  {"up","n:cuánto","Moverse"},{"ascend","","Moverse"},{"descend","","Moverse"},{"ceil","n:distancia","Moverse"},{"thru","","Moverse"},{"jumpto","","Moverse"},
  {"help","",""},{"regen","","-"},{"clearhistory","","-"}};
 static final List<String> WAYS=Arrays.asList("up","down","north","south","west","east");
 static final int[][] STEP={{0,1,0},{0,-1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};
 static final Map<String,String> COLORED=new HashMap<>();
 static{
  for(String s:new String[]{"wool","stained_glass","stained_glass_pane","concrete","concrete_powder","carpet"})COLORED.put(s,s);
  COLORED.put("terracotta","stained_hardened_clay");COLORED.put("stained_hardened_clay","stained_hardened_clay");
 }
 static List<String> names;

 /** "wool", "wool:14", "red_wool", "35:14". Without a number after the colon, any variant counts when looking for it. */
 static String block(String raw,boolean any){
  String name=raw.toLowerCase(Locale.ROOT).trim(),meta=null;int c=name.lastIndexOf(':');
  if(c>0&&name.substring(c+1).matches("[0-9]{1,2}")){meta=name.substring(c+1);name=name.substring(0,c);}
  Block b=name.isEmpty()?null:Block.func_149684_b(name);
  if(b==null&&meta==null)for(net.minecraft.item.EnumDyeColor d:net.minecraft.item.EnumDyeColor.values())
   for(String tint:d==net.minecraft.item.EnumDyeColor.SILVER?new String[]{"silver_","light_gray_"}:new String[]{d.func_176610_l()+"_"})
    if(name.startsWith(tint)&&COLORED.containsKey(name.substring(tint.length()))){b=Block.func_149684_b(COLORED.get(name.substring(tint.length())));meta=""+d.func_176765_a();}
  check(b!=null&&(b!=net.minecraft.init.Blocks.field_150350_a||name.matches("(minecraft:)?air|0")),"No conozco el bloque "+raw);
  int id=Block.func_149682_b(b);return id+(meta!=null?":"+Integer.parseInt(meta):any?"":":0");
 }
 static String mix(String raw){
  StringBuilder out=new StringBuilder();
  for(String part:raw.split(",")){
   int c=part.indexOf('%');String n=c<0?"1":part.substring(0,c).trim();check(n.matches("[1-9][0-9]{0,3}"),"Escribí la mezcla así: 70%stone,30%cobblestone");
   out.append(out.length()>0?",":"").append(n).append('%').append(block(part.substring(c+1),false));
  }
  check(out.length()>0,"Falta el bloque");return out.toString();
 }
 static String search(String raw){
  StringBuilder out=new StringBuilder();for(String part:raw.split(","))out.append(out.length()>0?",":"").append(block(part,true));
  check(out.length()>0,"Falta el bloque");return out.toString();
 }
 static String mask(String raw){boolean not=raw.startsWith("!");return (not?"!":"")+search(not?raw.substring(1):raw);}
 static int way(String s,int look){
  if(s==null||s.matches("me|forward"))return look;
  int i=WAYS.indexOf(s);if(i<0&&s.length()==1)i="udnswe".indexOf(s);if(i<0)i=Arrays.asList("arriba","abajo","norte","sur","oeste","este").indexOf(s);
  check(i>=0,"Dirección desconocida: "+s);return i;
 }
 static int number(String s){check(s.matches("-?[0-9]{1,5}"),"Eso no es un número: "+s);return Integer.parseInt(s);}
 static String usage(String name){
  for(String[] c:LIST)if(c[0].equals(name))return ("//"+name+" "+c[1].replaceAll("[bmn]:([a-zá-ú]+)","$1").replaceAll("\\b[bm]\\b","bloque").replaceAll("\\bd\\b","dirección")).trim();
  return "//"+name;
 }
 static String get(String[] a,int i,String other){return i<a.length?a[i].toLowerCase(Locale.ROOT):other;}
 static boolean flag(String[] a,String f){return Arrays.asList(a).contains(f);}
 static final Set<String> BOX=new HashSet<>(Arrays.asList("set","walls","faces","replace","drain","hollow","line","noiseset","overlay","naturalize","smooth","green","snow","copy","move","stack","count","distr"));
 /** Arguments as Region reads them. */
 static String arguments(String op,String[] a,int look){
  int need=op.matches("set|walls|faces|overlay|line|noiseset|count")?1:op.matches("replace|sphere|vsphere|pyramid|hpyramid")?2:op.matches("cyl|hcyl|torus|cone")?3:op.equals("polygon")?4:0;
  check(a.length>=need,"Usá "+usage(op));
  switch(op){
   case "set":case "walls":case "faces":case "overlay":case "line":return mix(a[0]);
   case "replace":return search(a[0])+" "+mix(a[1]);
   case "count":return search(a[0]);
   case "hollow":return get(a,0,"1")+(a.length>1?" "+mix(a[1]):"");
   case "noiseset":return mix(a[0])+" "+get(a,1,"0.1")+" "+get(a,2,"0");
   case "smooth":return get(a,0,"1");
   case "rockify":return get(a,0,"3")+" "+get(a,1,"0.2");
   case "fuzzify":return get(a,0,"3")+" "+get(a,1,"0.4");
   case "sphere":case "vsphere":case "pyramid":case "hpyramid":return mix(a[0])+" "+a[1];
   case "cyl":case "hcyl":return mix(a[0])+" "+a[1]+" "+a[2];
   case "torus":return mix(a[0])+" "+a[1]+" "+a[2]+(flag(a,"-h")?" 1":" 0");
   case "cone":return mix(a[0])+" "+a[1]+" "+a[2]+(flag(a,"-h")?" 1":" 0")+(flag(a,"-d")?" 1":" 0");
   case "polygon":return mix(a[0])+" "+a[1]+" "+a[2]+" "+a[3]+(flag(a,"-h")?" 1":" 0");
   case "paste":return (flag(a,"-a")?"0":"1")+(flag(a,"-o")?" 1":" 0");
   case "flip":return get(a,0,"x");
   case "rotate":return get(a,0,"90");
   case "up":return get(a,0,"1");
   case "ceil":return get(a,0,"0");
   case "move":case "stack":{
    // The last word can be what fills the hole, with the direction left out.
    String word=a.length>1?get(a,1,null):null,fill=a.length>2?a[2]:null;
    if(op.equals("move")&&a.length==2)try{way(word,look);}catch(IllegalArgumentException ex){fill=a[1];word=null;}
    int[] d=STEP[way(word,look)];return get(a,0,"1")+" "+d[0]+" "+d[1]+" "+d[2]+(op.equals("move")&&fill!=null?" "+mix(fill):"");
   }
  }
  return "";
 }
 /** Counts come back as codes, because only the client knows the player's language. */
 static String readable(String m){
  if(!m.startsWith("= "))return m;
  String[] t=m.split(" ");int all=Integer.parseInt(t[1]);StringBuilder s=new StringBuilder(Engine.blocks(all)+" en total");
  for(int i=2;i<t.length;i++){
   if(t[i].startsWith("+")){s.append(" · y ").append(t[i].substring(1)).append(" tipos más");continue;}
   int e=t[i].indexOf('=');String who=t[i].substring(0,e);int n=Integer.parseInt(t[i].substring(e+1));
   StringBuilder name=new StringBuilder();for(String k:who.split(","))name.append(name.length()>0?", ":"").append(k.startsWith("0:")||k.equals("0")?"Aire":Icons.name(k.contains(":")?k:k+":0"));
   s.append(" · ").append(name).append(' ').append(n).append(String.format(Locale.ROOT," (%.1f%%)",n*100.0/Math.max(1,all)));
  }
  return s.toString();
 }
 static List<String> complete(String kind,String typed){
  List<String> all;String before="",low=typed.toLowerCase(Locale.ROOT);
  if(kind.equals("b")||kind.equals("m")){
   if(names==null){names=new ArrayList<>();for(net.minecraft.util.ResourceLocation k:Block.field_149771_c.func_148742_b())names.add(k.toString().replaceFirst("^minecraft:",""));Collections.sort(names);}
   all=names;int cut=Math.max(low.lastIndexOf(','),Math.max(low.lastIndexOf('%'),low.lastIndexOf('!')))+1;before=low.substring(0,cut);low=low.substring(cut);
  }else all=kind.equals("d")?WAYS:kind.equals("n")?Collections.emptyList():Arrays.asList(kind.replaceAll("[\\[\\]]|n:[^|]*\\|","").split("\\|"));
  List<String> out=new ArrayList<>();for(String s:all)if(s.startsWith(low))out.add(before+s);
  return out;
 }

 /** Forge runs these on the client and keeps chat history and Tab working by itself. */
 static final class Typed extends CommandBase {
  final Client client;final String[] spec;
  Typed(Client c,String[] s){client=c;spec=s;}
  public String func_71517_b(){return "/"+spec[0];}
  public String func_71518_a(ICommandSender s){return usage(spec[0]);}
  public int func_82362_a(){return 0;}
  public boolean func_184882_a(MinecraftServer server,ICommandSender s){return true;}
  public void func_184881_a(MinecraftServer server,ICommandSender s,String[] a){client.typed(spec[0],a);}
  public List<String> func_184883_a(MinecraftServer server,ICommandSender s,String[] a,BlockPos p){
   String[] kinds=spec[1].split(" ");int i=a.length-1;
   if(spec[0].equals("brush")&&i>0&&!a[0].matches("sphere|cyl"))return Collections.emptyList();
   if(spec[1].isEmpty()||i>=kinds.length&&!spec[1].contains("-"))return Collections.emptyList();
   return complete(kinds[Math.min(i,kinds.length-1)].replaceFirst("^([bmn]):[^|]*$","$1"),a[i]);
  }
 }
}
