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
   check(G.toJson(call(in,out,"preview","{}")).contains("image/png"),"imagen");
   check(!call(in,out,"stage","{}").has("isError"),"entregar");
   check(call(in,out,"stage","{}").has("isError"),"doble");
  }finally{p.destroyForcibly();}
  WallRecipe r=load(root.resolve("proposal"),WallRecipe.class);
  WallDesign d=new WallDesign(path,r,null,0);
  check(d.changed>0,"sin pared");
  System.out.println("PASS MCP por stdio · "+d.summary());
 }
}
