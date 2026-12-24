package obra;
import java.util.*;
import java.nio.file.*;
import io.netty.buffer.*;
public class WideTest {
 static void ok(boolean v){if(!v)throw new AssertionError();}
 static Wire.Data transfer(Wire frame,Wire target)throws Exception{
  ByteBuf data=Unpooled.buffer();
  try{frame.toBytes(data);target.fromBytes(data);return target.data();}finally{data.release();}
 }
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("obra-wide");
  Engine e=new Engine(new Engine.Grid(){
   public String read(int x,int y,int z){return x==0?"?":y<=59?"1:0":y==60?"3:0":"0:0";}
   public boolean write(int x,int y,int z,int id,int meta){throw new AssertionError();}
  },root,root,0,new int[]{-1000,0,-1000,1000,255,1000});
  e.run("a",new int[]{-128,60,-128},0,0);
  ok(e.beginCapture("b",new int[]{127,64,127}));
  while(!e.capture.step(4000000)){}
  e.publish(e.capture.target);
  ok(e.capture.unknown==266&&e.s.columns.size()==266*266);
  ok("0:0".equals(Engine.observed(e.s,"10,61,4"))&&"1:0".equals(Engine.observed(e.s,"10,59,4")));
  ok("0:0".equals(Engine.observed(e.s,"10,255,4"))&&Engine.observed(e.s,"10,256,4")==null&&"?".equals(Engine.observed(e.s,"0,61,4")));
  Wire.Request request=new Wire.Request();request.value.id=Engine.uuid();request.value.op="proponer";
  Engine.Plan p=request.value.plan=new Engine.Plan();p.blocks=new TreeMap<>();p.token=e.s.token;
  for(int i=0;i<Engine.MAX;i++){
   int x=(i%256)-128;if(x==0)x=128;
   String k=Engine.key(x,61+i/65536,(i/256)%256-128);
   p.blocks.put(k,"98:0");p.parts.put(k,"edificio");
  }
  Wire.Upload upload=new Wire.Upload();Wire.Data done=null;
  for(Wire.Request f:Wire.frames(request)){
   Wire.Data q=transfer(f,new Wire.Request());if(upload.complete(q))done=q;
  }
  ok(done!=null&&done.plan.blocks.size()==131072);
  Wire.Reply reply=new Wire.Reply();reply.value.site=e.validatePlan(done.plan);reply.value.id=Engine.uuid();
  Wire.Download down=new Wire.Download();Wire.Data received=null;
  List<Wire.Reply> frames=Wire.replies(reply);
  for(Wire.Reply frame:frames)received=down.accept(transfer(frame,new Wire.Reply()));
  ok(received.site.columns.equals(e.s.columns)&&received.site.design.equals(p.blocks));
  p.blocks.put("0,61,0","98:0");p.blocks.remove(p.blocks.keySet().iterator().next());p.parts.clear();
  try{e.validatePlan(p);throw new AssertionError();}catch(IllegalArgumentException expected){ok(expected.getMessage().contains("no está cargada"));}
  System.out.println("PASS cobertura 256×256 + márgenes, 131072 bloques, "+frames.size()+" paquetes y rechazo de columnas desconocidas");
  Palette palette=new Palette();
  for(Palette.Entry en:Palette.ALL)ok(Engine.material(en.key));
  palette.toggle("98:0",false);palette.toggle("53:0",true);Properties prop=new Properties();palette.save(prop);
  Palette back=new Palette();back.load(prop);ok(back.use.equals(palette.use)&&back.ban.equals(palette.ban));
  System.out.println("PASS "+Palette.ALL.size()+" materiales y persistencia");
 }
}
