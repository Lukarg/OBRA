package obra;
import java.util.*;
import java.nio.file.*;
import static obra.WallBlocks.*;
import static obra.Engine.check;
public class WallLab {
 static Engine.State read(String name)throws Exception{return Engine.load(Paths.get("pruebas/privado",name),Engine.State.class);}
 static WallTerrain replay(Engine.State s){
  WallArea a=WallArea.of(s);WallTerrain t=new WallTerrain(a);
  for(int i=0;i<a.n();i++){
   String col=s.columns.get(a.x(i)+","+a.z(i));
   if(col==null)Arrays.fill(t.scratch,UNKNOWN);
   else{
    int l=s.low;Arrays.fill(t.scratch,UNKNOWN);
    for(String r:col.split(";")){
     int mid=r.indexOf('='),end=Integer.parseInt(r.substring(0,mid));
     Arrays.fill(t.scratch,l,end+1,code(r.substring(mid+1)));l=end+1;
    }
   }
   t.set(i,t.scratch);
  }
  if(!s.design.isEmpty()){
   // Old archives keep a pre-build survey with a separate sparse overlay.
   Map<Integer,int[]> actual=new HashMap<>();
   for(Map.Entry<String,String> e:s.design.entrySet()){
    int[] b=Engine.pos(e.getKey());int idx=a.at(b[0],b[2]);
    int[] profile=actual.computeIfAbsent(idx,k->{
     int[] ys=new int[256];
     for(int y=a.lo;y<=a.hi;y++)ys[y]=t.raw(k,y);
     return ys;
    });
    profile[b[1]]=code(e.getValue());
   }
   actual.forEach(t::set);t.legacy(s);
  }
  return t;
 }
 static Engine.State selection(int size){
  Engine.State s=new Engine.State();s.a=new int[]{-size/2,65,-size/2};s.b=new int[]{size-size/2-1,64,size-size/2-1};
  s.zone=new int[]{-1024,0,-1024,1024,255,1024};s.world="lab";s.token=Engine.uuid();return s;
 }
 static WallPath synthetic(int size,int shape,int high,boolean remembers){
  Engine.State s=selection(size);WallArea a=WallArea.of(s);
  DigSpec d=new DigSpec();d.kind=shape;d.w=size;d.h=size;
  WallTerrain t=new WallTerrain(a);
  for(int i=0;i<a.n();i++){
   boolean cut=d.contains(a.x(i)-a.left,a.z(i)-a.front);
   Arrays.fill(t.scratch,0);Arrays.fill(t.scratch,0,(cut?5:high)+1,16);
   if(cut&&i%7==0)t.scratch[6]=78*16;
   t.set(i,t.scratch);
  }
  return new WallPath(t,remembers?d:null,null);
 }
 static WallDesign compile(WallPath p){
  WallRecipe r=new WallRecipe();r.style=new WallStyle();
  long start=System.nanoTime();WallDesign d=new WallDesign(p,r,null,0);
  System.out.println(d.summary()+" | estados "+d.states.size()+" / "+(System.nanoTime()-start)/1000000+" ms");
  try{
   WallView view=WallView.decode(WallView.of(d).encode());
   javax.imageio.ImageIO.write(new WallSheet(view).image,"png",new java.io.File("build/panel-"+p.pit.cardinality()+".png"));
  }catch(Exception ex){throw new RuntimeException(ex);}
  return d;
 }
 static void inspect(WallPath p){
  int n=0;for(byte a:p.depth)if(a==0)n++;
  System.out.printf("area %d edge %d path %.1f shell %d bottom %d typical %d highest %d water %d turns %d missing %d%n",p.pit.cardinality(),p.cells.length,p.length,n,p.bottom,p.typical,p.highest,p.water,p.corners.length,p.unknown);
 }
 public static void main(String[] args)throws Exception{
  if(Files.isRegularFile(Paths.get("pruebas/privado/hueco.json"))){
   WallPath p=new WallPath(replay(read("hueco.json")),null,null);inspect(p);compile(p);
   check(p.bottom==6&&p.typical==62,"altura en sitio previo");
  }
  if(Files.isDirectory(Paths.get("pruebas/privado"))){
   try(DirectoryStream<Path> files=Files.newDirectoryStream(Paths.get("pruebas/privado"),"*.after")){
    for(Path f:files){
     Engine.State legacy=Engine.load(f,Engine.State.class);
     WallPath p=new WallPath(replay(legacy),null,null);
     WallDesign d=compile(p);int[] removed={0};
     p.t.previous.visit((i,y,v)->{if(d.out.get(i,y)==0)removed[0]++;});
     check(removed[0]>0&&p.bottom==6&&p.typical==62,"Revisión heredada");
     System.out.println("PASS migración de "+legacy.design.size()+" bloques; posiciones devueltas al terreno "+removed[0]);
    }
   }
  }
  for(int i=0;i<5;i++){WallPath p=synthetic(i==0?300:512,i,68,i==0);inspect(p);compile(p);check(p.typical==68,"cota");}
 }
}
