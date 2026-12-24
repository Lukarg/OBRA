package obra;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.*;
public class RingTest {
 static void require(boolean ok){if(!ok)throw new AssertionError();}
 static void stress(int radius,int height,int square){
  State s=new State();s.zone=new int[]{-256,0,-256,256,255,256};s.a=new int[]{0,0,0};s.ring=new int[]{radius,height,square,0,0};
  Set<String> found=new HashSet<>();int n=Ring.count(s.ring),sum=0,peak=0;
  for(int i=0;i<n;i++){
   s.ring[4]=i;Ring.columns(s,(x,z,d,p)->{require(found.add(x+","+z));require(Math.max(Math.abs(x),Math.abs(z))>=radius/2);});
   Plan p=Ring.plan(s);peak=Math.max(peak,p.blocks.size());sum+=p.blocks.size();
   for(String k:p.blocks.keySet()){
    String v=p.blocks.get(k);require(material(v));
    if(radius==150){
     int[] pos=pos(k);
     if(!p.blocks.containsKey(key(pos[0],pos[1]+1,pos[2])))require(v.startsWith("44:")&&Integer.parseInt(v.substring(3))<8);
    }
   }
  }
  for(int x=-radius;x<radius;x++)for(int z=-radius;z<radius;z++){
   double dist=square==0?Math.hypot(x+.5,z+.5):Math.max(Math.abs(x+.5),Math.abs(z+.5));
   require(found.contains(x+","+z)==(dist<=radius&&dist>radius-3));
  }
  System.out.println("PASS "+(square==0?"círculo R"+radius:"cuadrado "+2*radius)+" alto "+height+" · "+n+" tramos · "+sum+" bloques, pico "+peak+" · sin huecos ni duplicados");
 }
 public static void main(String[] args)throws Exception{
  HudPosition h=new HudPosition();
  for(int w:new int[]{320,480,960,1920})for(int a:new int[]{0,60,120,10000}){
   h.move(a,a,w,240);require(h.left(w)>=6&&h.left(w)<=w-188&&h.top(240)>=6&&h.top(240)<=179);
   HudPosition t=new HudPosition();t.load(h.toString());require(h.left(w)==t.left(w)&&h.top(240)==t.top(240));
  }
  System.out.println("PASS HUD reubicable, límites y persistencia");
  stress(150,64,0);stress(256,128,1);stress(256,255,0);stress(256,255,1);
  Safety.Fake grid=new Safety.Fake();Path root=Files.createTempDirectory("sector");
  int[] zone={-256,0,-256,256,255,256};
  Engine e=new Engine(grid,root,root,0,zone);e.run("a",new int[]{0,4,0},0,0);
  e.run("a",new int[]{-256,4,0},0,0);e.run("b",new int[]{255,4,0},0,0);
  require(e.s.columns!=null&&"0:0".equals(Engine.observed(e.s,"255,255,0")));
  System.out.println("PASS captura lineal de 512 bloques, "+e.s.columns.size()+" columnas");
  e.run("a",new int[]{0,4,0},0,0);
  int[] cfg={150,64,0,0,0};Ring.select(e,cfg);
  String k=e.s.scan.keySet().iterator().next();
  for(String v:new String[]{"?","54:0!","55:0","1:0"}){
   grid.map.put(k,v);require(Ring.prepare(e)!=null);require(grid.writes==0);
  }
  grid.map.remove(k);
  require(Ring.prepare(e)==null);e.run("ver",null,0,0);require(grid.writes==0);
  e.run("confirmar",null,0,0);Map<String,String> first=e.s.design;
  cfg[4]=1;Ring.select(e,cfg);require(e.s.design.isEmpty());
  require(Ring.prepare(e)==null);e.run("ver",null,0,0);e.run("confirmar",null,0,0);
  Map<String,String> second=e.s.design;Ring.leave(e);require(e.s.ring==null);
  e=new Engine(grid,root,root,0,zone);cfg[4]=0;Ring.select(e,cfg);require(e.s.design.equals(first));require(Ring.completed(e)[0]&&Ring.completed(e)[1]);
  e.run("deshacer",null,0,0);
  for(String v:first.keySet())require(AIR.equals(e.read(v)));
  for(String v:second.keySet())require(second.get(v).equals(e.read(v)));
  cfg[4]=1;Ring.select(e,cfg);e.run("deshacer",null,0,0);
  require(new HashSet<>(grid.map.values()).equals(Collections.singleton(AIR)));require(!Ring.completed(e)[0]&&!Ring.completed(e)[1]);
  System.out.println("PASS radio 150 · chunks desconocidos, cofre, redstone, dos tramos, reinicio y deshacer aislado");
 }
}
