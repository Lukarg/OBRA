package obra;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import com.google.gson.*;

/** Only the provider's CLI participates in sign-in. Credentials stay in its store. */
final class Providers {
 static final Path BIN=Paths.get(System.getProperty("user.home"),".local","bin");
 static ProcessBuilder command(List<String> cmd,Path dir){
  ProcessBuilder pb=new ProcessBuilder(cmd).directory(dir.toFile()).redirectError(new File("/dev/null"));
  pb.environment().keySet().removeIf(k->k.startsWith("OPENAI_")||k.startsWith("ANTHROPIC_")||
   k.startsWith("CLAUDE_CODE_USE_")||k.equals("CODEX_API_KEY"));
  return pb;
 }
 static boolean claude(String model){
  return model.matches("opus|sonnet|haiku|fable|claude-.*")||model.isEmpty()&&!Files.isExecutable(BIN.resolve("codex"));
 }
 static boolean signed(Path dir,boolean claude)throws Exception{
  if(claude){
   Process p=command(Arrays.asList(BIN.resolve("claude").toString(),"auth","status","--json"),dir).start();
   try{
    if(!p.waitFor(10,TimeUnit.SECONDS)||p.exitValue()!=0)return false;
    JsonObject obj=new JsonParser().parse(new InputStreamReader(p.getInputStream(),"UTF-8")).getAsJsonObject();
    return obj.get("loggedIn").getAsBoolean()&&"claude.ai".equals(obj.get("authMethod").getAsString());
   }finally{p.destroyForcibly();}
  }
  return codex(dir,null);
 }
 static boolean codex(Path dir,JsonObject info)throws Exception{
  Process p=command(Arrays.asList(BIN.resolve("codex").toString(),"app-server"),dir).start();
  Timer timer=new Timer(true);timer.schedule(new TimerTask(){public void run(){p.destroyForcibly();}},25000);
  try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"));
      PrintWriter out=new PrintWriter(new OutputStreamWriter(p.getOutputStream(),"UTF-8"),true)){
   String[] methods={"initialize","account/read","model/list","account/rateLimits/read"};
   String[] params={"{\"clientInfo\":{\"name\":\"obra\",\"title\":\"Obra\",\"version\":\"3.0\"}}","{\"refreshToken\":false}","{\"limit\":100}","{}"};
   for(int i=0;i<methods.length;i++){
    out.println("{\"id\":"+i+",\"method\":\""+methods[i]+"\",\"params\":"+params[i]+"}");
    JsonObject msg;
    do{msg=WallStudio.obj(in.readLine());}while(!msg.has("id")||msg.has("method")||msg.get("id").getAsInt()!=i);
    if(!msg.has("result")){if(i<2)return false;continue;}
    if(i==0){out.println("{\"method\":\"initialized\"}");continue;}
    JsonObject obj=msg.getAsJsonObject("result");
    if(i==1){
     if(!obj.has("account")||obj.get("account").isJsonNull()||!"chatgpt".equals(obj.getAsJsonObject("account").get("type").getAsString()))return false;
     if(info==null)return true;
    }else if(i==2&&obj.has("data")){
     for(JsonElement el:obj.getAsJsonArray("data")){
      JsonObject m=el.getAsJsonObject();
      if(!m.has("hidden")||!m.get("hidden").getAsBoolean())info.getAsJsonArray("models").add(m.get("model"));
     }
    }else if(i==3&&obj.has("rateLimits")&&!obj.get("rateLimits").isJsonNull()){
     JsonObject limit=obj.getAsJsonObject("rateLimits");
     if(obj.has("rateLimitsByLimitId")&&obj.get("rateLimitsByLimitId").isJsonObject()){
      JsonObject all=obj.getAsJsonObject("rateLimitsByLimitId");
      if(all.has("codex"))limit=all.getAsJsonObject("codex");
     }
     for(String name:new String[]{"primary","secondary"}){
      if(!limit.has(name)||limit.get(name).isJsonNull())continue;
      JsonObject win=limit.getAsJsonObject(name),bar=new JsonObject();
      int min=win.has("windowDurationMins")&&!win.get("windowDurationMins").isJsonNull()?win.get("windowDurationMins").getAsInt():0;
      bar.addProperty("label",min==10080?"Semana":min==0?"Cupo":min%60==0?min/60+"h":min+"m");
      bar.addProperty("value",Math.max(0,100-win.get("usedPercent").getAsDouble()));
      info.getAsJsonArray("bars").add(bar);
     }
    }
   }
   return true;
  }finally{timer.cancel();p.destroyForcibly();}
 }
 static JsonObject profile(boolean login)throws Exception{
  Path dir=Files.createTempDirectory("obra-profile");
  try{
   JsonObject info=WallStudio.obj("{\"models\":[],\"bars\":[]}");
   if(login){
    Process p=command(Arrays.asList(BIN.resolve("codex").toString(),"login"),dir).redirectOutput(new File("/dev/null")).start();
    if(!p.waitFor(180,TimeUnit.SECONDS))p.destroyForcibly();
   }
   boolean chat=false,extra=false;
   try{chat=codex(dir,info);}catch(Exception ignored){}
   try{extra=signed(dir,true);}catch(Exception ignored){}
   if(extra)for(String m:new String[]{"opus","sonnet","haiku"})info.getAsJsonArray("models").add(new JsonPrimitive(m));
   info.addProperty("connected",chat||extra);
   info.addProperty("shortText",chat?"ChatGPT conectado":extra?"Claude conectado":"Sin conectar");
   return info;
  }finally{Files.deleteIfExists(dir);}
 }
}
