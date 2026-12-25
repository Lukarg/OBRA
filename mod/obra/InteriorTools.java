package obra;

import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import com.google.gson.*;
import static obra.Engine.*;
import static obra.StudioMcp.*;

/** The inside tool set deliberately exposes neither a world coordinate nor an executable command. */
final class InteriorTools {
 final StudioMcp host;
 final InteriorBrief b;
 final WallRecipe r;
 final boolean combined,grade;
 InteriorTools(StudioMcp host,JsonObject req){
  this.host=host;b=host.brief.interior;r=host.recipe;
  r.inside=new InteriorPlan();r.action="inside";
  r.airOnly=req.has("airOnly")&&req.get("airOnly").getAsBoolean();
  r.keepBuildings=req.has("keepBuildings")&&req.get("keepBuildings").getAsBoolean();
  combined=req.has("combined")&&req.get("combined").getAsBoolean();
  grade=req.has("grade")&&req.get("grade").getAsBoolean();
 }
 void list(JsonArray all){
  all.add(tool("inspect","Piso medido y caja relativa al centro, contorno muestreado, obstáculos, piezas y paleta.",""));
  all.add(tool("catalog","Materiales de Minecraft 1.12.2 habilitados para el interior.",""));
  all.add(tool("floor","Revestí la figura completa. pattern plain, tiles, rings, star, circuit, tatami, cloister o checker. colors de 1 a 6 id:meta para base, sombra, línea, moldura, acento y luz. lift respecto al piso, scale en bloques.",
    "\"pattern\":{\"type\":\"string\"},\"colors\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}},\"lift\":{\"type\":\"integer\"},\"scale\":{\"type\":\"integer\"}"));
  all.add(tool("shape","Hasta 128 órdenes por lote, 512 por propuesta. tipo pieza id:meta x y z X Y Z. Coordenadas inclusivas relativas al centro, extremos crecientes excepto line. caja, shell, esfera, cupula, cilindro, aro, cono, piramide, roof, line. - para vaciar. Pieza en minúsculas hasta 20 caracteres, sin espacios, piso reservado. Última orden gana. repeat opcional [cantidad total,dx,dy,dz].",
    "\"ops\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}},\"repeat\":{\"type\":\"array\",\"items\":{\"type\":\"integer\"}}"));
  all.add(tool("remove","Retirar piezas instaladas por nombre o piso antes de aplicar las nuevas figuras.","\"pieces\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}}"));
  if(combined)all.add(tool("walls","Componer además las paredes. art orbital, cathedral o pagoda. Seis colores opcionales.","\"art\":{\"type\":\"string\"},\"colors\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}}"));
  all.add(tool("reset","Descartar los trazos de esta propuesta sin tocar el mundo.",""));
  all.add(tool("preview","Planta, frente y lateral de los trazos propuestos. El servidor verifica el terreno real al revisar.",""));
  all.add(tool("stage","Entregar al servidor la propuesta revisada.",""));
 }
 JsonObject inspect(){
  JsonObject info=G.toJsonTree(b).getAsJsonObject();
  info.remove("mask");info.add("bounds",G.toJsonTree(b.box()));
  info.add("prefer",G.toJsonTree(r.use));info.add("ban",G.toJsonTree(r.ban));
  info.addProperty("strict",r.strict);info.addProperty("airOnly",r.airOnly);
  info.addProperty("keepBuildings",r.keepBuildings);
  if(host.brief.style!=null)info.add("wallColors",G.toJsonTree(host.brief.style.colors));
  info.addProperty("ops",r.inside.ops.length);
  return content(G.toJson(info),false);
 }
 void shapes(InteriorPlan p,JsonObject a){
  String[] batch=G.fromJson(a.get("ops"),String[].class);
  check(batch!=null&&batch.length>0&&batch.length<=128,"De 1 a 128 operaciones");
  int[] repeat=a.has("repeat")?G.fromJson(a.get("repeat"),int[].class):new int[]{1,0,0,0};
  check(repeat!=null&&repeat.length==4&&repeat[0]>0&&repeat[0]<=512&&p.ops.length+repeat[0]*batch.length<=512,"Repetición fuera de rango");
  for(int n:repeat)check(n>=-512&&n<=512,"Desplazamiento fuera de rango");
  List<String> out=new ArrayList<>(Arrays.asList(p.ops));
  for(int k=0;k<repeat[0];k++)for(String line:batch){
   InteriorPlan.Op op=new InteriorPlan.Op(line);
   int x=repeat[1]*k,y=repeat[2]*k,z=repeat[3]*k;
   String row=op.type+" "+op.name+" "+(op.block==0?"-":WallBlocks.state(op.block))+" "+(op.x+x)+" "+(op.y+y)+" "+(op.z+z)+" "+(op.X+x)+" "+(op.Y+y)+" "+(op.Z+z);
   InteriorPlan.Op part=new InteriorPlan.Op(row);
   check(part.block==0||InteriorPlan.allowed(part.block,r),"Material excluido");
   check(Math.min(part.y,part.Y)+b.floor>=b.low&&Math.max(part.y,part.Y)+b.floor<=b.high,"Pieza fuera de altura");
   out.add(row);
  }
  p.ops=out.toArray(new String[0]);
 }
 JsonObject invoke(String name,JsonObject args)throws IOException{
  InteriorPlan p=G.fromJson(G.toJson(r.inside),InteriorPlan.class);
  switch(name){
   case "inspect":return inspect();
   case "catalog":{
    List<String> materials=new ArrayList<>();
    for(Palette.Entry e:Palette.ALL)if(Engine.material(e.key)&&!Nature.paired(e.key)&&WallBlocks.placeable(WallBlocks.code(e.key))&&InteriorPlan.allowed(WallBlocks.code(e.key),r))materials.add(e.key);
    return content(G.toJson(materials),false);
   }
   case "floor":
    p.surface=args.get("pattern").getAsString();
    p.colors=args.has("colors")?G.fromJson(args.get("colors"),String[].class):InteriorStudio.palette(host.brief,r,null);
    p.lift=args.has("lift")?args.get("lift").getAsInt():r.airOnly?1:0;
    p.scale=args.has("scale")?args.get("scale").getAsInt():0;
    p.grade=grade;break;
   case "shape":shapes(p,args);break;
   case "remove":
    check(!r.airOnly,"Solo aire no permite quitar piezas");
    String[] names=G.fromJson(args.get("pieces"),String[].class);
    for(String k:names)check(k.equals("piso")||b.pieces.containsKey(k),"Pieza desconocida");
    p.remove=names;break;
   case "walls":{
    check(combined,"Las paredes no son parte de este pedido");
    String art=args.get("art").getAsString();
    check(Arrays.asList("orbital","cathedral","pagoda").contains(art),"Estilo inválido");
    WallStyle next=WallStudio.style(art,host.seed);
    if(args.has("colors"))next.colors=G.fromJson(args.get("colors"),String[].class);
    next.checkStyle();r.style=next;r.action="compose";host.reviewed=false;
    return content("Se incluirán las paredes",false);
   }
   case "reset":
    r.inside=new InteriorPlan();r.style=null;r.action="inside";host.reviewed=false;
    return content("Borrador vacío",false);
   case "preview":{
    check(host.images<4,"Límite de vistas");
    r.validate();
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    ImageIO.write(InteriorImage.preview(b,r),"png",out);
    host.images++;host.reviewed=true;return content(Base64.getEncoder().encodeToString(out.toByteArray()),true);
   }
   case "stage":
    check(host.reviewed,"Revisá la última versión con preview");r.validate();
    save(host.dir.resolve("proposal"),r);host.done=true;return content("Propuesta guardada",false);
   default:throw new IllegalArgumentException("Herramienta desconocida");
  }
  p.validate();r.inside=p;host.reviewed=false;
  return content("OK · "+p.ops.length+" trazos"+(p.surface==null?"":" · "+p.surface),false);
 }
}
