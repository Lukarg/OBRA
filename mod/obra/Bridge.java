package obra;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import com.google.gson.JsonObject;
import static obra.Engine.*;

/** The short route, optional. One plan from the local Python bridge instead of a conversation with tools. */
final class Bridge {
 static boolean installed(){return Files.isRegularFile(Workshop.ROOT.resolve("pedir.py"));}
 /** Boxes between A and B that become houses. Only the bridge knows how to do it. */
 static boolean boxes(JsonObject req){
  JsonObject site=req.getAsJsonObject("site");String t=WallStudio.plain(req.get("prompt").getAsString());
  return site.has("b")&&(!site.has("design")||site.getAsJsonObject("design").size()==0)&&
    t.matches("(?s).*\\b(cajas?|cubos?|volumenes)\\b.*")&&
    t.matches("(?s).*\\b(conver\\w*|transform\\w*|volve\\w*|pasa\\w*|hace\\w*|haz|casas?|edificios?)\\b.*");
 }
 /** Orders about what has to stay need the checks of the tools. */
 static boolean takes(JsonObject req){
  if(req.has("wall")||!req.has("site")||!installed())return false;
  JsonObject o=req.getAsJsonObject("options");
  if(o.has("keepBuildings")||o.has("preserve")&&o.getAsJsonArray("preserve").size()>0)return false;
  return boxes(req)||o.has("quality")&&"rapida".equals(o.get("quality").getAsString());
 }
 static Workshop.Result run(DesignTask job,JsonObject req,Consumer<String> report)throws Exception{
  Path tmp=Files.createTempFile("obra-job",".json");
  Process p=null;
  try{
   ProcessBuilder b=new ProcessBuilder("python3",Workshop.ROOT.resolve("pedir.py").toString());
   b.environment().put("OBRA_STATUS","1");
   p=job.process=b.redirectOutput(tmp.toFile()).start();
   Workshop.Result r=new Workshop.Result();
   if(job.paused){r.code=15;return r;}
   try(OutputStream out=p.getOutputStream()){out.write(G.toJson(req).getBytes("UTF-8"));}
   try(BufferedReader events=new BufferedReader(new InputStreamReader(p.getErrorStream(),"UTF-8"))){
    String line;while((line=events.readLine())!=null)if(line.startsWith("OBRA ")&&line.length()<110)report.accept(line.substring(5));
   }
   r.code=p.waitFor();
   check(Files.size(tmp)<=20000000,"Plano demasiado grande");
   r.body=new String(Files.readAllBytes(tmp),"UTF-8");return r;
  }finally{
   if(p!=null&&p.isAlive()){p.destroy();if(!p.waitFor(5,TimeUnit.SECONDS))p.destroyForcibly();}
   Files.deleteIfExists(tmp);
  }
 }
}
