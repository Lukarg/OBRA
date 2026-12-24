package obra;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import static obra.Engine.check;
import io.netty.buffer.Unpooled;
import io.netty.buffer.ByteBuf;

/** Same server controller, real packet serialization, real bridge, offline model and real WorldServer. */
public class WallServerLab {
 static Wire.Data round(Wire p)throws Exception{
  ByteBuf buf=Unpooled.buffer();
  try{
   p.toBytes(buf);Wire w=p.getClass().newInstance();w.fromBytes(buf);
   return w.data();
  }finally{buf.release();}
 }
 static Wire.Data job(Engine e,Wire.Data q)throws Exception{
  q.id=Engine.uuid();Wire.Request request=new Wire.Request();request.value=q;
  WallJob job=new WallJob(e,round(request));long start=System.nanoTime();
  for(int k=0;k<60000;k++){
   Wire.Reply out=new Wire.Reply();out.value.id=q.id;
   if(job.tick(out.value)){
    Wire.Download d=new Wire.Download();Wire.Data result=null;
    for(Wire.Reply frame:Wire.replies(out))result=d.accept(round(frame));
    check(result!=null&&!result.error,"Propuesta rechazada");
    System.out.println(q.op+" "+result.message+" "+(System.nanoTime()-start)/1000000+"ms");
    return result;
   }
   if(job.future!=null)Thread.sleep(1);
  }
  throw new AssertionError("Tiempo agotado");
 }
 static Path home;
 static WallRecipe bridge(WallBrief brief,String text)throws Exception{
  Map<String,Object> req=new HashMap<>();
  req.put("wall",brief);req.put("prompt",text);req.put("options",Collections.singletonMap("ban",Arrays.asList("44:2","35:0")));
  ProcessBuilder pb=new ProcessBuilder("python","../puente/pedir.py");
  pb.environment().put("HOME",home.toAbsolutePath().toString());pb.redirectError(ProcessBuilder.Redirect.INHERIT);
  Process p=pb.start();
  try(OutputStream in=p.getOutputStream()){in.write(Engine.G.toJson(req).getBytes("UTF-8"));}
  try(BufferedReader out=new BufferedReader(new InputStreamReader(p.getInputStream(),"UTF-8"))){
   String line=out.readLine();check(p.waitFor()==0&&line!=null,"Puente sin respuesta");
   Engine.Plan plan=Engine.G.fromJson(line,Engine.Plan.class);check(plan.token.equals(brief.token),"Captura cruzada");
   return plan.recipe;
  }
 }
 static Wire.Data simple(Engine e,String op,String key)throws Exception{
  Wire.Data q=new Wire.Data();q.op=op;q.review=key;return job(e,q);
 }
 static Wire.Data design(Engine e,String prompt,double[] ray)throws Exception{
  Wire.Data q=new Wire.Data();q.op="wallScan";q.anchor=e.s.token;q.hit=ray;
  WallBrief brief=job(e,q).brief;
  Wire.Data proposal=new Wire.Data();proposal.op="wallPlan";proposal.recipe=bridge(brief,prompt);
  Wire.Data preview=job(e,proposal);
  check(WallView.decode(preview.ghost).top==brief.top,"Previa desfasada");
  check(simple(e,"ver",null).ghost.equals(preview.ghost),"No se recuperó la vista");
  return preview;
 }
 static int[] snapshot(Engine.Grid grid,int[] zone){
  int[] data=new int[(zone[3]-zone[0]+1)*(zone[4]-zone[1]+1)*(zone[5]-zone[2]+1)];int j=0;
  for(int x=zone[0];x<=zone[3];x++)for(int z=zone[2];z<=zone[5];z++)for(int y=zone[1];y<=zone[4];y++)
   data[j++]=grid.packed(x,y,z);
  return data;
 }
 public static void run(Engine.Grid g)throws Exception{
  home=Files.createTempDirectory(Paths.get("."),"wall-home");
  int[] zone={0,64,0,95,117,79};
  Engine e=new Engine(g,home,home,0,zone);
  Engine.State s=e.marked(new int[]{16,95,16},0,0);s.b=new int[]{79,95,63};e.publish(s);
  int[] terrain=snapshot(g,zone);
  Wire.Data preview=design(e,"Hacé una muralla monumental alrededor del perímetro",null);
  check(Arrays.equals(terrain,snapshot(g,zone)),"Se colocó antes de confirmar");
  simple(e,"confirmar",preview.review);
  int[] built=snapshot(g,zone);
  check(!Arrays.equals(terrain,built),"Sin cambios");
  preview=design(e,"Cambiá el degradado a blanco y negro",null);
  simple(e,"confirmar",preview.review);
  int[] painted=snapshot(g,zone);
  check(!Arrays.equals(painted,built),"Sin degradado");
  for(int i=0;i<built.length;i++)check((built[i]==0)==(painted[i]==0),"Pintura cambió la geometría");
  preview=design(e,"Sacá los pilares de este tramo",new double[]{49,81,41.5,0,0,-1});
  check(WallArchive.review(e,preview.review).focus>0,"Mira sin paño");
  simple(e,"confirmar",preview.review);
  simple(e,"deshacer",null);
  check(Arrays.equals(painted,snapshot(g,zone)),"Fallo undo parcial");
  simple(e,"deshacer",null);check(Arrays.equals(built,snapshot(g,zone)),"Fallo undo pintura");
  simple(e,"deshacer",null);check(Arrays.equals(terrain,snapshot(g,zone)),"Fallo undo terreno");
  check(g.read(16,74,30).endsWith("!"),"Se perdió el cofre");
  System.out.println("PASS WorldServer 1.12.2 · captura + Wire + Python + vista + confirmación + pintura + mira + tres deshacer");
 }
}
