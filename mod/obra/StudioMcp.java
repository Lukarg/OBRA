package obra;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import com.google.gson.*;
import static obra.Engine.*;
import static obra.WallStudio.*;

/** One private stdio process per request. No game, terminal, network or path tools. */
public final class StudioMcp {
 final Path dir;
 final WallBrief brief;
 final WallRecipe recipe;
 final int seed;
 final ModelDraft model;
 final InteriorTools interior;
 final String photo;
 WallStyle design;
 boolean reviewed,done;
 int calls,images;
 StudioMcp(Path root)throws IOException{
  dir=root;
  JsonObject request=load(root.resolve("context"),JsonObject.class);
  brief=G.fromJson(request.get("wall"),WallBrief.class);
  JsonObject opts=request.getAsJsonObject("options");
  model=brief==null?new ModelDraft(G.fromJson(request.get("site"),State.class),opts):null;
  if(model!=null&&request.has("draft")){
   // The land may have changed since then, so it only counts if it is still valid.
   Plan before=G.fromJson(request.get("draft"),Plan.class);
   model.draft.blocks=before.blocks;model.draft.parts=before.parts;
   try{model.validate();save(root.resolve("draft"),model.draft);}
   catch(IllegalArgumentException old){model.draft=new ModelDraft(G.fromJson(request.get("site"),State.class),opts).draft;}
  }
  photo=request.has("photo")?request.get("photo").getAsString():null;
  recipe=brief==null?null:recipe(brief,opts);
  seed=request.get("seed").getAsInt();
  interior=brief!=null&&brief.interior!=null?new InteriorTools(this,request):null;
 }
 static JsonObject tool(String name,String description,String props){
  JsonObject t=new JsonObject();t.addProperty("name",name);t.addProperty("description",description);
  JsonObject schema=obj("{\"type\":\"object\",\"additionalProperties\":false}");
  schema.add("properties",obj("{"+props+"}"));t.add("inputSchema",schema);return t;
 }
 JsonObject list(){
  JsonArray all=new JsonArray();
  if(photo!=null)all.add(tool("reference","Foto aportada por el jugador.",""));
  if(interior!=null){
   interior.list(all);JsonObject r=new JsonObject();r.add("tools",all);return r;
  }
  if(model!=null){
   all.add(tool("inspect","Límites relativos a A (0,0,0), terreno y piezas.",""));
   all.add(tool("shape","Lote de hasta 128 órdenes. Cada una es tipo pieza id:meta x y z X Y Z. Extremos inclusivos relativos a A, crecientes salvo line que admite cualquier dirección. Tipos caja, shell (caja hueca), esfera, cupula, cilindro, cono, piramide, roof (dos aguas con cumbrera Z), line. Pieza en minúsculas sin espacios. Usá - para retirar del diseño o vaciar terreno en modo todo. Última orden gana.",
    "\"ops\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}}"));
   all.add(tool("transform","move, copy, rotate (90 grados), mirror (X), luego desplazamiento [x,y,z] de una pieza.",
    "\"piece\":{\"type\":\"string\"},\"action\":{\"type\":\"string\"},\"delta\":{\"type\":\"array\",\"items\":{\"type\":\"integer\"}}"));
   all.add(tool("preview","Ver planta y dos elevaciones, hasta 8 vistas.",""));
   all.add(tool("stage","Validar y entregar la versión revisada.",""));
   JsonObject r=new JsonObject();r.add("tools",all);return r;
  }
  all.add(tool("inspect","Contorno, terreno y estado editado. El orden de los sectores sigue el borde.",""));
  all.add(tool("catalog","Materiales sólidos válidos id:meta, preferencias y exclusiones.",""));
  all.add(tool("compose","Construye una base. art orbital, cathedral, pagoda, canvas o current. focus solo para modificar el paño apuntado. span 7..48, period 2..12.",
    "\"art\":{\"type\":\"string\"},\"focus\":{\"type\":\"boolean\"},\"span\":{\"type\":\"integer\"},\"period\":{\"type\":\"integer\"}"));
  all.add(tool("extrude","Añade hasta 64 trazos. Cada fila [cada,desfase,x0,y0,x1,y1,profundidad,material,radio]. Cada 1..128 paños, desfase 0..cada-1. X -100..100, Y 0..100 desde base, profundidad 1..4, material 0..5, radio 0 rectángulo o 1..50 línea. reset limpia trazos. replace [inicio desde cero,cantidad] sustituye un rango por rows.",
    "\"rows\":{\"type\":\"array\",\"items\":{\"type\":\"array\",\"items\":{\"type\":\"integer\"}}},\"reset\":{\"type\":\"boolean\"},\"replace\":{\"type\":\"array\",\"items\":{\"type\":\"integer\"}}"));
  all.add(tool("paint","Seis id:meta para zócalo, cuerpo, luz, pilares, cornisas y acentos. gradient -100..100, weather 0..100.",
    "\"colors\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}},\"gradient\":{\"type\":\"integer\"},\"weather\":{\"type\":\"integer\"}"));
  all.add(tool("preview","Render de muestra. Arriba material, abajo relieve. Máximo ocho vistas.",""));
  all.add(tool("stage","Guardar la propuesta revisada para validación de Forge. Finaliza el diseño.",""));
  JsonObject r=new JsonObject();r.add("tools",all);return r;
 }
 static JsonObject content(String value,boolean image){
  JsonObject c=new JsonObject(),result=new JsonObject();JsonArray list=new JsonArray();
  c.addProperty("type",image?"image":"text");c.addProperty(image?"data":"text",value);
  if(image)c.addProperty("mimeType","image/png");
  list.add(c);result.add("content",list);return result;
 }
 // Reserve preview and stage even after the editing budget runs out.
 JsonObject invoke(String name,JsonObject a)throws Exception{
  check(!done,"Sesión finalizada");
  if(!name.equals("stage")&&!name.equals("preview"))
   check(++calls<=64,"Límite de edición. Usá preview y stage ahora.");
  JsonObject answer=perform(name,a);
  if(name.equals("reset"))Files.deleteIfExists(dir.resolve("draft"));
  else if(Arrays.asList("shape","transform","compose","extrude","paint","floor","remove","walls").contains(name)){
   // A checkpoint is never an authorization. The client must validate it
   // again and the player must approve the server's actual diff.
   try{
    if(model!=null){model.validate();save(dir.resolve("draft"),model.draft);}
    else{
     if(interior==null){
      if(design==null||design.art.equals("canvas")&&design.strokes.length==0)return answer;
      recipe.style=design;
     }
     recipe.validate();save(dir.resolve("draft"),recipe);
    }
   }catch(IllegalArgumentException incomplete){Files.deleteIfExists(dir.resolve("draft"));}
  }
  return answer;
 }
 JsonObject perform(String name,JsonObject a)throws Exception{
  if(name.equals("reference")&&photo!=null)return content(photo,true);
  if(interior!=null)return interior.invoke(name,a);
  if(model!=null){
   switch(name){
    case "inspect":return content(model.inspect(),false);
    case "shape":model.batch(a.getAsJsonArray("ops"));break;
    case "transform":model.transform(a.get("piece").getAsString(),a.get("action").getAsString(),G.fromJson(a.get("delta"),int[].class));break;
    case "preview":
     check(images<8,"Límite de vistas");
     ByteArrayOutputStream buf=new ByteArrayOutputStream();ImageIO.write(model.preview(),"png",buf);
     images++;reviewed=true;return content(Base64.getEncoder().encodeToString(buf.toByteArray()),true);
    case "stage":
     check(reviewed,"Revisá la última versión");
     model.validate();save(dir.resolve("proposal"),model.draft);done=true;return content("Propuesta guardada",false);
    default:throw new IllegalArgumentException("Herramienta desconocida");
   }
   reviewed=false;return content("Bloques "+model.draft.blocks.size()+" de "+model.budget,false);
  }
  if(name.equals("inspect")){
   JsonObject info=G.toJsonTree(brief).getAsJsonObject();info.remove("ticket");info.remove("token");info.add("draft",G.toJsonTree(design));
   return content(G.toJson(info),false);
  }
  if(name.equals("catalog")){
   List<String> ids=new ArrayList<>();for(int c:WallPalette.CUBES)ids.add(WallBlocks.state(c));
   return content("Sólidos "+ids+" Preferidos "+Arrays.toString(recipe.use)+" Prohibidos "+Arrays.toString(recipe.ban)+" Estricto "+recipe.strict,false);
  }
  boolean focus=recipe.focus;
  WallStyle s=G.fromJson(G.toJson(design),WallStyle.class);
  check(name.equals("compose")||s!=null,"Usá compose primero");
  switch(name){
   case "compose":
    focus=a.has("focus")&&a.get("focus").getAsBoolean();
    check(!focus||brief.module>0,"Falta paño apuntado");
    String art=a.get("art").getAsString();
    if(art.equals("current")){
     s=G.fromJson(G.toJson(focus?brief.selected:brief.style),WallStyle.class);
     check(s!=null&&!s.art.equals("classic"),"Sin diseño editable de Estudio");
    }else{
     check(Arrays.asList(ARTS).contains(art),"Base desconocida");s=style(art,seed);
    }
    if(a.has("span")&&!focus)s.span=a.get("span").getAsInt();
    if(a.has("period"))s.period=a.get("period").getAsInt();
    break;
   case "extrude":
    List<int[]> rows=new ArrayList<>();
    if(!a.has("reset")||!a.get("reset").getAsBoolean())Collections.addAll(rows,s.strokes);
    int start=rows.size();
    if(a.has("replace")){
     int[] range=G.fromJson(a.get("replace"),int[].class);
     check(range.length==2&&range[0]>=0&&range[0]<rows.size()&&range[1]>0&&range[1]<=rows.size()-range[0],"Rango de trazos inválido");
     start=range[0];rows.subList(start,start+range[1]).clear();
    }
    rows.addAll(start,Arrays.asList(G.fromJson(a.get("rows"),int[][].class)));s.strokes=rows.toArray(new int[0][]);break;
   case "paint":
    if(a.has("colors"))s.colors=G.fromJson(a.get("colors"),String[].class);
    if(a.has("gradient"))s.gradient=a.get("gradient").getAsInt();
    if(a.has("weather"))s.weather=a.get("weather").getAsInt();break;
   case "preview":
    check(images<8,"Límite de vistas");
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    ImageIO.write(preview(s,recipe,brief.top-brief.bottom+1),"png",out);
    reviewed=true;images++;return content(Base64.getEncoder().encodeToString(out.toByteArray()),true);
   case "stage":
    check(reviewed,"Revisá la última versión con preview");
    check(!s.art.equals("canvas")||s.strokes.length>0,"Faltan trazos");
    recipe.style=s;recipe.validate();save(dir.resolve("proposal"),recipe);done=true;return content("Propuesta guardada",false);
   default:throw new IllegalArgumentException("Herramienta desconocida");
  }
  s.checkStyle();new WallPalette(s,recipe);
  design=s;recipe.focus=focus;reviewed=false;
  return content("OK · "+s.art+" · "+s.strokes.length+" trazos",false);
 }
 JsonObject dispatch(JsonObject req){
  if(!req.has("id"))return null;
  JsonObject reply=new JsonObject();reply.addProperty("jsonrpc","2.0");reply.add("id",req.get("id"));
  JsonObject result=new JsonObject();
  try{
   switch(req.get("method").getAsString()){
    case "initialize":
     result=obj("{\"serverInfo\":{\"name\":\"obra\",\"version\":\""+Obra.VERSION+"\"},\"capabilities\":{\"tools\":{}}}");
     String version=req.getAsJsonObject("params").get("protocolVersion").getAsString();
     result.addProperty("protocolVersion",Arrays.asList("2025-11-25","2025-06-18","2025-03-26","2024-11-05").contains(version)?version:"2025-11-25");break;
    case "tools/list":result=list();break;
    case "tools/call":
     JsonObject p=req.getAsJsonObject("params");
     result=invoke(p.get("name").getAsString(),p.has("arguments")?p.getAsJsonObject("arguments"):new JsonObject());break;
    case "ping":break;
    default:reply.add("error",obj("{\"code\":-32601,\"message\":\"Unknown method\"}"));return reply;
   }
  }catch(Exception ex){
   result=content(ex.getClass()==IllegalArgumentException.class?ex.getMessage():"Revisá los parámetros",false);result.addProperty("isError",true);
  }
  reply.add("result",result);return reply;
 }
 public static void main(String[] args)throws Exception{
  StudioMcp server=new StudioMcp(Paths.get(args[0]));
  Files.createFile(server.dir.resolve("ready"));
  BufferedReader reader=new BufferedReader(new InputStreamReader(System.in,"UTF-8"));
  PrintWriter writer=new PrintWriter(new OutputStreamWriter(System.out,"UTF-8"),true);
  String line;
  while((line=reader.readLine())!=null){
   if(line.length()>131072){save(server.dir.resolve("status"),35);return;}
   JsonObject request=obj(line),reply=server.dispatch(request);
   if(reply!=null){
    if("tools/call".equals(request.get("method").getAsString())){
     JsonObject result=reply.getAsJsonObject("result");
     save(server.dir.resolve("status"),result!=null&&result.has("isError")?34:33);
    }
    writer.println(G.toJson(reply));
   }
  }
 }
}
