package obra;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import static obra.Engine.*;

/** Cells are owned by a single angular interval. All ornament uses global coordinates. */
final class Ring {
 // radius (square half-side), height above A, shape, palette, zero-based sector
 static final String[] STYLES={"Abisal","Industrial","Cuarzo","Basalto"};
 static final String[][] PALETTES={
  {"168:2","168:1","168:0","155:0","95:9","169:0","44:7"},
  {"251:15","1:6","1:5","251:4","95:8","89:0","44:0"},
  {"251:7","155:0","1:4","155:2","95:3","169:0","44:7"},
  {"49:0","112:0","215:0","159:14","95:14","89:0","44:6"}};
 static int count(int[] r){return 4*(int)Math.ceil((r[2]==0?Math.PI/2:2)*r[0]/32);}
 static void validate(State s,int[] r){
  check(r!=null&&r.length==5&&r[0]>=16&&r[0]<=256&&r[1]>=4&&r[1]<=255&&r[2]>=0&&r[2]<=1&&r[3]>=0&&r[3]<4,"Medidas de perímetro inválidas");
  check(r[4]>=0&&r[4]<count(r),"Tramo inválido");
  for(int i:new int[]{0,2})check(s.a[i]-r[0]>=s.zone[i]&&s.a[i]+r[0]-1<=s.zone[i+3],"Fuera de zona. Acercá A al centro o reducí el radio");
  check(s.a[1]+r[1]<=Math.min(255,s.zone[4]),"Altura fuera de zona");
 }
 static int nearest(int[] r,double dx,double dz){
  double a=Math.atan2(dx,-dz)/(Math.PI*2);
  if(a<0)a+=1;
  return Math.min(count(r)-1,(int)(a*count(r)));
 }
 interface Column {void visit(int x,int z,int depth,int phase);}
 static void columns(State s,Column visitor){
  int[] r=s.ring;int radius=r[0],n=count(r);
  int beats=n*2;
  for(int x=-radius;x<radius;x++)for(int z=-radius;z<radius;z++){
   double a=x+.5,b=z+.5;
   double inset=radius-(r[2]==0?Math.sqrt(a*a+b*b):Math.max(Math.abs(a),Math.abs(b)));
   if(inset<0||inset>=3||nearest(r,a,b)!=r[4])continue;
   double angle=Math.atan2(a,-b)/(2*Math.PI);
   int phase=(int)Math.round(16*Math.abs(Math.IEEEremainder(angle*beats,1.0)));
   int depth=inset<1.42?0:inset<2.2?1:2;
   visitor.visit(s.a[0]+x,s.a[2]+z,depth,phase);
  }
 }
 static Plan plan(State s){
  validate(s,s.ring);
  int[] r=s.ring;int h=r[1];String[] colors=PALETTES[r[3]];
  Plan p=new Plan();p.token=s.token;p.blocks=new TreeMap<>();
  columns(s,(x,z,depth,phase)->{
   for(int j=1;j<=h;j++){
    int band=(j-1)%16;
    boolean rib=phase<=1,edge=j<=2||j>=h-1;
    boolean arch=band==13-Math.max(0,5-phase);
    boolean ledge=band==0||band==1||edge;
    if(depth==2&&!edge&&!rib)continue;
    if(depth==1&&!ledge&&!arch&&phase>2)continue;
    int material;
    if(j==h)material=6;
    else if((rib&&(band==5||band==11))||((j==2||j==h-2)&&phase>5))material=5;
    else if(depth>0&&(arch||rib||band==1))material=3;
    else if(depth>0&&!rib&&j>2&&j<h-1)material=6;
    else if(edge||phase<=2)material=0;
    else if(phase>=6&&band>=4&&band<=11)material=4;
    else if(arch||band==2||band==14)material=2;
    else material=1;
    // Different courses within the same footprint, so a palette change remains reversible.
    if(depth==0&&!edge&&phase>1){
     int stripe=(j-1)%32;
     switch(r[3]){
      case 0: // Lanterns at the tips of a repeated arch.
       if(arch&&phase>=7)material=5;
       else if(phase==3&&band>3&&band<9)material=2;
       break;
      case 1: // Hazard chevrons, inspection windows and paired horizontal conduits.
       material=band==3||band==12?0:band>=5&&band<=9&&phase>=5?4:1;
       if(stripe>=14&&stripe<=17)material=(phase+stripe)%6<3?3:0;
       if(band==10&&phase==5)material=5;
       break;
      case 2: // Light shafts framed by diamonds.
       int facet=Math.abs(band-8)+8-phase;
       material=facet==6?3:facet<6?4:1;
       if(facet<=1||band==0&&phase==4)material=5;
       break;
      default: // Dark ribs with a glowing split seam.
       int seam=Math.abs(stripe-16)/3;
       material=phase==seam+2?3:phase<seam+2?0:1;
       if(phase==seam+3&&stripe%4==0)material=5;
     }
    }
    int up=j%16;
    boolean upEdge=j+1<=2||j+1>=h-1;
    boolean above=depth==0||rib||upEdge||(depth==1&&(up<=1||up==13-Math.max(0,5-phase)||phase<=2));
    if(!above||j==h)material=6;
    String k=key(x,s.a[1]+j,z);
    p.blocks.put(k,colors[material]);
    p.parts.put(k,material==5?"luz":rib?"pilar":ledge?"cornisa":"muro");
   }
  });
  check(!p.blocks.isEmpty()&&p.blocks.size()<=MAX,"Tramo excesivo");return p;
 }
 static String prefix(State s){
  return "ring-"+s.a[0]+"_"+s.a[1]+"_"+s.a[2]+"_"+s.ring[0]+"_"+s.ring[1]+"_"+s.ring[2]+"-";
 }
 static Path file(Engine e,State s){return e.dir.resolve(prefix(s)+s.ring[4]+".json");}
 static void archive(Engine e)throws IOException{
  if(e.s!=null&&e.s.ring!=null){
   Path path=file(e,e.s);
   if(e.s.design.isEmpty()&&e.s.prev==null)Files.deleteIfExists(path);else save(path,e.s);
   Path done=e.dir.resolve(prefix(e.s)+e.s.ring[4]+".built");
   if(e.s.design.isEmpty())Files.deleteIfExists(done);else if(!Files.exists(done))save(done,true);
  }
 }
 static boolean[] completed(Engine e){
  if(e.s.ring==null)return null;
  boolean[] result=new boolean[count(e.s.ring)];
  String pre=prefix(e.s);
  for(int i=0;i<result.length;i++)result[i]=i==e.s.ring[4]?!e.s.design.isEmpty():Files.exists(e.dir.resolve(pre+i+".built"));
  return result;
 }
 static void select(Engine e,int[] spec)throws IOException{
  State old=e.s;
  check(old!=null,"Marcá A en el centro del piso");
  check(old.ring!=null||(old.prev==null&&old.design.isEmpty()),"Marcá una A nueva antes de crear el perímetro");
  validate(old,spec);
  archive(e);
  State next=new State();next.world=e.world;next.zone=e.zone;next.dim=e.dim;next.a=old.a;
  next.yaw=old.yaw;next.pitch=old.pitch;next.ring=spec.clone();
  Path file=file(e,next);
  if(Files.exists(file)){
   State saved=load(file,State.class);e.validate(saved);
   check(Arrays.equals(saved.a,next.a)&&prefix(saved).equals(prefix(next))&&saved.ring[4]==spec[4],"Tramo incorrecto");
   next=saved;next.ring=spec.clone();
  }
  next.mode="aire";
  e.scan(next);e.publish(next);
 }
 static void leave(Engine e)throws IOException{
  check(e.s!=null&&e.s.ring!=null,"Sin perímetro");
  archive(e);e.run("a",e.s.a,e.s.yaw,e.s.pitch);
 }
 static String prepare(Engine e)throws IOException{
  check(e.s!=null&&e.s.ring!=null,"Primero abrí un perímetro");
  State t=copy(e.s);e.scan(t);e.publish(t);
  Plan p=plan(t);
  for(String k:p.blocks.keySet()){
   String v=t.scan.get(k);
   if("?".equals(v)||"error".equals(v))return "Tramo sin cargar. Acercate al recuadro y volvé a leer";
   if(!AIR.equals(v)&&!t.design.containsKey(k))return "Tramo ocupado en "+k+". No se reemplazó nada";
  }
  e.validatePlan(p);save(e.box.resolve("plan.json"),p);
  return null;
 }
}
