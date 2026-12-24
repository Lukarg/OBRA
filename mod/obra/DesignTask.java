package obra;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** One cancellable local CLI job. Only the Python bridge sets stage deadlines. */
final class DesignTask {
 private volatile Process process;
 volatile boolean paused;
 void pause(){
  paused=true;
  Process p=process;
  if(p!=null)p.destroy();
 }
 Workshop.Result run(String json,Consumer<String> report)throws Exception{
  Path tmp=Files.createTempFile("obra-job",".json");
  try{
   ProcessBuilder b=new ProcessBuilder("python3",Workshop.ROOT.resolve("pedir.py").toString());
   b.environment().put("OBRA_STATUS","1");
   process=b.redirectOutput(tmp.toFile()).start();
   if(paused){process.destroy();throw new InterruptedException();}
   try(OutputStream out=process.getOutputStream()){out.write(json.getBytes("UTF-8"));}
   try(BufferedReader events=new BufferedReader(new InputStreamReader(process.getErrorStream(),"UTF-8"))){
    String line;
    while((line=events.readLine())!=null){
     if(line.startsWith("OBRA ")&&line.length()<110)report.accept(line.substring(5));
    }
   }
   Workshop.Result r=new Workshop.Result();r.code=process.waitFor();
   if(Files.size(tmp)>20000000)throw new IOException();
   r.body=new String(Files.readAllBytes(tmp),"UTF-8");return r;
  }finally{
   if(process!=null&&process.isAlive()){
    process.destroy();
    if(!process.waitFor(5,TimeUnit.SECONDS))process.destroyForcibly();
   }
   Files.deleteIfExists(tmp);
  }
 }
}
