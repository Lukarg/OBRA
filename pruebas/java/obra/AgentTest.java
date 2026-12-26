package obra;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.*;
/** Settings, pause, resume and the short route, with a pretend AI in a throwaway home. */
public class AgentTest {
 static final String FAKE="#!/usr/bin/env python3\n"+
 "import json,sys,time,subprocess\nfrom pathlib import Path\n"+
 "home=Path(__file__).resolve().parents[2]\n"+
 "if sys.argv[1]=='auth':print('{\"loggedIn\":true,\"authMethod\":\"claude.ai\"}');sys.exit()\n"+
 "text=sys.stdin.read();(home/'orden').write_text(' '.join(sys.argv[1:])+'\\n'+text)\n"+
 "cfg=json.loads(sys.argv[sys.argv.index('--mcp-config')+1])['mcpServers']['obra']\n"+
 "p=subprocess.Popen([cfg['command']]+cfg['args'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True)\n"+
 "def tool(name,**a):\n"+
 " print(json.dumps(dict(jsonrpc='2.0',id=1,method='tools/call',params=dict(name=name,arguments=a))),file=p.stdin,flush=True)\n"+
 " r=json.loads(p.stdout.readline())['result'];assert not r.get('isError'),r;return r['content'][0]\n"+
 "used=json.loads(tool('inspect')['text'])['used']\n"+
 "if used==0:tool('shape',ops=['caja base 98:0 0 1 0 3 3 3'])\n"+
 "if 'lento' in text and used==0:(home/'dibujado').touch();time.sleep(60)\n"+
 "tool('preview');tool('stage');p.stdin.close()\n";
 static JsonObject request(int x,String prompt,String quality,boolean resume){
  State s=new State();s.world="t";s.dim=0;s.mode="todo";s.token=uuid();s.a=new int[]{x,60,0};s.zone=new int[]{-300,0,-300,300,255,300};s.yaw=180;
  if(prompt.contains("cajas"))s.b=new int[]{x+9,66,9};
  int[] b=bounds(s);
  for(int i=b[0];i<=b[3];i++)for(int k=b[2];k<=b[5];k++)for(int j=b[1];j<=b[4];j++)s.scan.put(key(i,j,k),j<=60?"1:0":AIR);
  JsonObject r=new JsonObject();r.add("site",G.toJsonTree(s));r.addProperty("prompt",prompt);r.addProperty("model","opus");r.addProperty("resume",resume);
  r.add("options",WallStudio.obj("{\"quality\":\""+quality+"\",\"detail\":\"avanzado\",\"budget\":8192,\"terrain\":\"adaptar\",\"revision\":\"parcial\",\"style\":\"gotico\",\"critique\":true}"));
  return r;
 }
 static String order(Path home)throws Exception{return new String(Files.readAllBytes(home.resolve("orden")),"UTF-8");}
 static Plan plan(Workshop.Result r){check(r.code==0&&!r.recovered,"código "+r.code);return G.fromJson(r.body,Plan.class);}
 public static void main(String[] args)throws Exception{
  Path home=Files.createTempDirectory("agente").toRealPath();System.setProperty("user.home",home.toString());
  Path cli=home.resolve(".local/bin/claude");Files.createDirectories(cli.getParent());
  Files.write(cli,FAKE.getBytes("UTF-8"));cli.toFile().setExecutable(true);
  String[][] effort={{"rapida","low"},{"equilibrada","medium"},{"maxima","high"}};
  for(String[] q:effort){
   check(plan(new DesignTask().run(request(0,"una torre",q[0],false),e->{})).blocks.size()>40,"plano");
   String o=order(home);
   check(o.contains("--effort "+q[1])&&o.contains("Estilo gotico")&&o.contains("Detalle avanzado")&&o.contains("corregí proporciones")&&o.endsWith("Pedido: una torre"),"ajustes "+o);
  }
  check(StudioAgent.cli(home,"gpt",false,"low").contains("model_reasoning_effort=\"low\""),"Codex");
  // Pause in the middle, then go on from what was drawn.
  DesignTask job=new DesignTask();Workshop.Result[] out=new Workshop.Result[1];
  Thread t=new Thread(()->{try{out[0]=job.run(request(0,"una torre lento","maxima",false),e->{});}catch(Exception ex){ex.printStackTrace();}});t.start();
  for(int i=0;i<300&&!Files.exists(home.resolve("dibujado"));i++)Thread.sleep(50);
  job.pause();t.join(10000);
  check(out[0]!=null&&out[0].code==15&&StudioAgent.resumable(new int[]{0,60,0},0)&&!StudioAgent.resumable(new int[]{1,60,0},0),"pausa");
  int drawn=StudioAgent.saved.plan.blocks.size();
  check(new DesignTask().run(request(0,"otra cosa","maxima",true),e->{}).code==16,"otro pedido");
  check(plan(new DesignTask().run(request(0,"una torre lento","maxima",true),e->{})).blocks.size()==drawn&&drawn>40,"retomar");
  check(order(home).contains("borrador tuyo")&&StudioAgent.saved==null,"borrador");
  // The short route only answers what it knows, and only if somebody installed it.
  JsonObject keep=request(0,"una torre conservando la piedra","rapida",false);
  check(!Bridge.takes(request(0,"una torre","rapida",false)),"sin puente");
  Path py=Workshop.ROOT.resolve("pedir.py");Files.createDirectories(py.getParent());
  Files.write(py,"import sys,json\nq=json.load(sys.stdin)\nprint('OBRA Dibujando',file=sys.stderr)\nprint(json.dumps(dict(token=q['site']['token'],blocks={'0,61,0':'98:0'},parts={'0,61,0':'base'})))\n".getBytes("UTF-8"));
  String[] seen={""};
  check(plan(new DesignTask().run(request(0,"una torre","rapida",false),e->seen[0]=e)).blocks.size()==1&&seen[0].equals("Dibujando"),"ruta corta");
  check(plan(new DesignTask().run(request(0,"convertí las cajas en casas","maxima",false),e->{})).blocks.size()==1,"cajas");
  check(plan(new DesignTask().run(request(0,"una torre","equilibrada",false),e->{})).blocks.size()>40,"herramientas");
  keep.getAsJsonObject("options").addProperty("keepBuildings",true);check(!Bridge.takes(keep),"protección");
  System.out.println("PASS esfuerzo y ajustes para la IA, pausa, retomar desde lo dibujado y ruta corta");
 }
}
