package obra;

import com.google.gson.JsonObject;
import java.util.*;
import java.util.function.Consumer;
import static obra.Engine.*;

/** A request owns one CLI process. Local edits never start a provider. */
final class DesignTask {
 volatile Process process;
 volatile boolean paused;
 void pause(){
  paused=true;
  Process p=process;
  if(p!=null)p.destroy();
 }
 Workshop.Result run(JsonObject request,Consumer<String> report)throws Exception{
  if(!request.has("wall")&&request.has("site")&&request.has("prompt")){
   String text=request.get("prompt").getAsString();
   request.getAsJsonObject("options").add("preserve",G.toJsonTree(Preserve.states(text)));
   if(WallPrompt.air(text))request.getAsJsonObject("site").addProperty("mode","aire");
   else if(WallPrompt.keepBuildings(text))request.getAsJsonObject("options").addProperty("keepBuildings",true);
  }
  boolean resume=request.has("resume")&&request.get("resume").getAsBoolean();
  if(!resume&&!request.has("wall")&&!request.has("photo")){
   Workshop.Result result=local(request);
   if(result!=null)return result;
  }
  if(Bridge.takes(request))return Bridge.run(this,request,report);
  return StudioAgent.run(this,request,report);
 }
 Workshop.Result local(JsonObject request)throws Exception{
  String text=WallStudio.plain(request.get("prompt").getAsString());
  boolean house=text.matches("casa de prueba [123]");
  boolean rotate=text.matches("(gira(lo|la)?|rota(lo|la)?) (90|180|270)( grados)?[.!]?");
  if(!house&&!rotate)return null;
  State s=G.fromJson(request.get("site"),State.class);
  ModelDraft m=new ModelDraft(s,request.getAsJsonObject("options"));
  if(house){
   int variation=text.charAt(text.length()-1)-'1',w=8+variation*2;
   String wood=variation==0?"5:1":variation==1?"5:5":"5:2";
   List<String> ops=new ArrayList<>();
   ops.add("caja suelo 98:0 0 1 0 "+w+" 1 8");
   ops.add("shell casa "+wood+" 0 2 0 "+w+" 6 8");
   for(int i:new int[]{0,w})for(int j:new int[]{0,8})ops.add("caja pilar 17:1 "+i+" 2 "+j+" "+i+" 6 "+j);
   ops.add("caja entrada - 3 2 0 4 4 0");
   ops.add("caja ventana 20:0 1 3 0 2 4 0");
   ops.add("caja ventana 20:0 5 3 0 7 4 0");
   ops.add("roof techo 5:5 -1 7 -1 "+(w+1)+" 14 9");
   ops.add("caja chimenea 45:0 2 7 6 2 13 6");
   m.batch(G.toJsonTree(ops).getAsJsonArray());
  }else{
   int turns=text.contains("270")?3:text.contains("180")?2:1;
   Plan p=new Plan();p.token=s.token;p.blocks=new TreeMap<>();
   for(Map.Entry<String,String> e:s.design.entrySet()){
    int[] at=pos(e.getKey());String v=e.getValue();
    for(int i=0;i<turns;i++){
     int x=at[0];at[0]=s.a[0]-(at[2]-s.a[2]);at[2]=s.a[2]+x-s.a[0];v=Editor.transform(v,'r');
    }
    String k=key(at[0],at[1],at[2]);p.blocks.put(k,v);
    if(s.parts.containsKey(e.getKey()))p.parts.put(k,s.parts.get(e.getKey()));
   }
   m.draft=p;
  }
  m.validate();
  m.draft.preview=Photo.encode(m.preview()).png;m.draft.localEdit=true;m.draft.usage="Local · 0 tokens";
  Workshop.Result out=new Workshop.Result();out.body=G.toJson(m.draft);return out;
 }
}
