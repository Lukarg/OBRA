package obra;
import java.io.*;
import java.util.*;
import com.google.gson.*;
import java.nio.file.*;
import static obra.Engine.*;
public class McpTest {
 static JsonObject call(BufferedReader in,PrintWriter out,String name,String args)throws Exception{
  out.println("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":{\"name\":\""+name+"\",\"arguments\":"+args+"}}");
  return WallStudio.obj(in.readLine()).getAsJsonObject("result");
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory(Paths.get("build/tmp"),"test-mcp");
  WallPath path=WallLab.synthetic(160,1,65,false);
  WallBrief brief=new WallBrief(path,null,"token",null);
  JsonObject data=WallStudio.obj("{\"options\":{\"ban\":[\"251:6\"]},\"seed\":49}");
  data.add("wall",G.toJsonTree(brief));save(root.resolve("context"),data);
  JsonObject spec=StudioAgent.config(root);
  List<String> cmd=new ArrayList<>();cmd.add(spec.get("command").getAsString());
  for(JsonElement el:spec.getAsJsonArray("args"))cmd.add(el.getAsString());
  Process p=new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.INHERIT).start();
  try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"));
      PrintWriter out=new PrintWriter(new OutputStreamWriter(p.getOutputStream(),"UTF-8"),true)){
   out.println("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-11-25\"}}");
   check(in.readLine().contains("serverInfo"),"init");
   out.println("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}");check(in.readLine().contains("extrude"),"list");
   check(!G.toJson(call(in,out,"inspect","{}")).contains("ticket"),"ticket");
   check(!call(in,out,"compose","{\"art\":\"orbital\"}").has("isError"),"compose");
   check(call(in,out,"stage","{}").has("isError"),"sin vista");
   check(!call(in,out,"extrude","{\"rows\":[[4,0,-80,40,80,80,4,3,5]]}").has("isError"),"línea");
   check(call(in,out,"extrude","{\"rows\":[[1,0,0,0,0,0,5,3,4]]}").has("isError"),"fuera");
   check(call(in,out,"extrude","{\"replace\":[1,1],\"rows\":[]}").has("isError"),"Aceptó índice fuera del plano");
   check(!call(in,out,"extrude","{\"replace\":[0,1],\"rows\":[[4,0,-65,45,65,75,3,2,4]]}").has("isError"),"Reemplazar trazos");
   check(load(root.resolve("draft"),WallRecipe.class).style.strokes.length==1,"Duplicó trazos");
   Workshop.Result recovered=new Workshop.Result();
   Path backup=StudioAgent.delivery(root,0,false,65536,recovered);
   check(recovered.recovered&&backup!=null&&new WallDesign(path,load(backup,WallRecipe.class),null,0).changed>0,"Borrador sin stage");
   check(StudioAgent.delivery(root,9,true,65536,new Workshop.Result())!=null,"Perdió borrador en timeout");
   Workshop.Result large=new Workshop.Result();
   check(StudioAgent.delivery(root,0,false,1,large)==null&&large.code==38,"Límite de tamaño");
   for(int n=0;n<25;n++)check(!call(in,out,"inspect","{}").has("isError"),"Corte a 24");
   for(int n=0;n<45;n++)call(in,out,"inspect","{}");
   check(call(in,out,"inspect","{}").has("isError"),"Sin límite");
   check(G.toJson(call(in,out,"preview","{}")).contains("image/png"),"imagen");
   check(!call(in,out,"stage","{}").has("isError"),"entregar");
   check(call(in,out,"stage","{}").has("isError"),"doble");
  }finally{p.destroyForcibly();}
  Workshop.Result complete=new Workshop.Result();
  check(StudioAgent.delivery(root,0,false,65536,complete).equals(root.resolve("proposal"))&&!complete.recovered,"Entrega normal");
  WallRecipe r=load(root.resolve("proposal"),WallRecipe.class);
  Files.delete(root.resolve("proposal"));Files.delete(root.resolve("draft"));
  for(int code:new int[]{31,32,34,36,37}){
   if(code==36)Files.delete(root.resolve("ready"));
   if(code==37){Files.createFile(root.resolve("ready"));Files.delete(root.resolve("status"));}
   Workshop.Result outcome=new Workshop.Result();
   check(StudioAgent.delivery(root,code==32?9:0,code==31,65536,outcome)==null&&outcome.code==code,"Diagnóstico "+code);
  }
  WallDesign d=new WallDesign(path,r,null,0);
  check(d.changed>0,"sin pared");
  System.out.println("PASS MCP por stdio · "+d.summary());
 }
}
