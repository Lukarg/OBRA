package obra;
import com.google.gson.*;
import java.nio.file.*;
import static obra.Engine.*;
import static obra.WallStudio.*;
public class ModelTest{
 public static void main(String[] args)throws Exception{
  State s=WallLab.selection(20);s.token=uuid();
  for(int x=-10;x<10;x++)for(int z=-10;z<10;z++)for(int y=65;y<=83;y++)s.scan.put(key(x,y,z),y==65?"2:0":AIR);
  JsonObject context=obj("{\"seed\":2,\"options\":{\"budget\":4096,\"quality\":\"maxima\",\"style\":\"bosque\",\"ban\":[\"35:5\"]}}");
  context.add("site",G.toJsonTree(s));
  Path dir=Files.createTempDirectory(Paths.get("build/tmp"),"model");
  save(dir.resolve("context"),context);StudioMcp server=new StudioMcp(dir);
  server.invoke("shape",obj("{\"ops\":[\"shell casa 5:1 0 1 0 8 6 8\",\"caja puerta - 4 1 0 4 2 0\",\"roof techo 5:5 0 7 0 8 11 8\",\"caja arco 98:0 10 1 2 13 3 3\"]}"));
  Plan before=server.model.draft;
  server.invoke("transform",obj("{\"piece\":\"arco\",\"action\":\"move\",\"delta\":[0,2,0]}"));
  check(server.model.draft.blocks.get(key(0,70,-8)).equals("98:0"),"Arco");
  for(String k:before.blocks.keySet())if(!before.parts.get(k).equals("arco"))check(before.blocks.get(k).equals(server.model.draft.blocks.get(k)),"Otro bloque");
  for(String op:new String[]{"caja x 35:5 0 1 0 1 1 1","caja x 1:0 21 0 1 21 3 1","caja x 1:0 0 0 0 2 1 2"}){
   try{server.invoke("shape",obj("{\"ops\":[\""+op+"\"]}"));throw new AssertionError(op);}catch(IllegalArgumentException expected){}
  }
  server.invoke("preview",new JsonObject());server.invoke("stage",new JsonObject());
  check(load(dir.resolve("proposal"),Plan.class).blocks.equals(server.model.draft.blocks),"Guardado");
  s.mode="todo";s.scan.put(key(-10,65,-10),"5:4");
  ModelDraft clear=new ModelDraft(s,obj("{}"));
  clear.batch(obj("{\"ops\":[\"caja entrada - 0 0 0 3 0 1\"]}").getAsJsonArray("ops"));
  check(clear.draft.blocks.size()==8&&AIR.equals(clear.draft.blocks.get(key(-10,65,-10))),"No abrió la entrada");
  ModelDraft shapes=new ModelDraft(s,obj("{}"));
  shapes.batch(obj("{\"ops\":[\"line diagonal 1:0 12 3 0 0 3 12\",\"cilindro pila 4:0 0 4 0 4 6 11\"]}").getAsJsonArray("ops"));
  for(int x=0;x<=12;x++)check("diagonal".equals(shapes.draft.parts.get(key(-10+x,68,2-x))),"Diagonal descendente");
  for(int x=0;x<5;x++)for(int z=0;z<12;z++){
   String v=shapes.draft.blocks.get(key(-10+x,70,-10+z));
   check(java.util.Objects.equals(v,shapes.draft.blocks.get(key(-6-x,70,1-z))),"Cilindro descentrado");
  }
  ModelDraft keep=new ModelDraft(s,obj("{\"keepBuildings\":true}"));
  keep.batch(obj("{\"ops\":[\"caja entrada - 0 0 0 3 0 1\"]}").getAsJsonArray("ops"));
  check(keep.draft.blocks.size()==7&&!keep.draft.blocks.containsKey(key(-10,65,-10)),"No conservó la construcción existente");
  String fixed=key(-10,65,-10);
  s.design.put(fixed,"5:4");s.parts.put(fixed,"viga");
  ModelDraft untouched=new ModelDraft(s,obj("{\"preserve\":[84]}"));
  try{untouched.transform("viga","move",new int[]{2,2,0});throw new AssertionError("Movió madera protegida");}catch(IllegalArgumentException expected){}
  check(untouched.draft.blocks.equals(s.design),"Se perdió la viga al fallar el movimiento");
  untouched.draft.blocks.clear();untouched.draft.blocks.put(key(1,67,1),"1:0");
  try{untouched.validate();throw new AssertionError("El borrador omitió una pieza protegida");}catch(IllegalArgumentException expected){}
  System.out.println("PASS modelo · selección, zona, exclusión, techo, arco +2, revisión y entrega");
 }
}
