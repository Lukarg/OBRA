package obra;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
/** Files from anywhere: formats, sizes, damage, and placing them turned in a world without A. */
class SchematicTest {
 static void check(boolean ok,String m){if(!ok)throw new AssertionError(m);}
 interface Body{void write(DataOutputStream o)throws IOException;}
 static byte[] nbt(Body b)throws IOException{ByteArrayOutputStream raw=new ByteArrayOutputStream();try(DataOutputStream o=new DataOutputStream(new GZIPOutputStream(raw))){o.writeByte(10);o.writeUTF("");b.write(o);o.writeByte(0);}return raw.toByteArray();}
 static void tag(DataOutputStream o,int t,String n)throws IOException{o.writeByte(t);o.writeUTF(n);}
 static void xyz(DataOutputStream o,String n,int x,int y,int z)throws IOException{tag(o,10,n);tag(o,3,"x");o.writeInt(x);tag(o,3,"y");o.writeInt(y);tag(o,3,"z");o.writeInt(z);o.writeByte(0);}
 static final String[] NAMES={"0:0","1:0","5:1","53:2","17:14","54:2","98:3","18:9","4:0"};
 /** Nine states need four bits; seven by seven by seven crosses long boundaries when bits do not divide 64. */
 static byte[] lite(int side,int states,int sign)throws IOException{
  return nbt(o->{
   tag(o,10,"Regions");tag(o,10,"uno");xyz(o,"Size",sign*side,side,sign*side);xyz(o,"Position",7,3,-9);
   tag(o,9,"BlockStatePalette");o.writeByte(10);o.writeInt(states);for(int i=0;i<states;i++){tag(o,8,"Name");o.writeUTF(NAMES[i%9]);o.writeByte(0);}
   int bits=Math.max(2,32-Integer.numberOfLeadingZeros(states-1)),n=side*side*side;long[] a=new long[(n*bits+63)/64];
   for(int i=0;i<n;i++){long v=i%states;int at=i*bits;a[at>>6]|=v<<(at&63);if((at&63)+bits>64)a[(at>>6)+1]|=v>>>64-(at&63);}
   tag(o,12,"BlockStates");o.writeInt(a.length);for(long v:a)o.writeLong(v);
   o.writeByte(0);o.writeByte(0);
  });
 }
 static Schematic read(byte[] b)throws IOException{return Schematic.read(new ByteArrayInputStream(b),m->String.valueOf(m.get("Name")));}
 static void reject(byte[] b,String why)throws Exception{
  try{read(b);}catch(IllegalArgumentException ex){check(ex.getMessage().contains(why),why+" / "+ex.getMessage());return;}
  throw new AssertionError("Se aceptó: "+why);
 }
 public static void main(String[] args)throws Exception{
  for(int states:new int[]{2,5,9,17,33})for(int sign:new int[]{1,-1}){
   Schematic s=read(lite(7,states,sign));
   int solid=0,lost=0;for(int i=0;i<343;i++){String v=NAMES[i%states%9];if(v.equals("54:2"))lost++;else if(!v.equals("0:0"))solid++;}
   check(s.blocks.size()==solid&&s.skipped==lost&&s.w==7&&s.h==7&&s.l==7,"litematic "+states+" "+s.blocks.size()+"/"+solid+" "+s.skipped+"/"+lost);
   check("1:0".equals(s.blocks.get("1,0,0")),"Orden");
   if(states>4)check("17:2".equals(s.blocks.get("4,0,0")),"Corteza "+s.blocks.get("4,0,0"));
  }
  int[][] cells={{10,64,-3,53,2},{11,64,-3,5,1},{12,64,-3,5,0},{10,65,-3,98,0},{10,64,-2,17,4}};
  ByteArrayOutputStream file=new ByteArrayOutputStream();Schematic.write(file,cells);
  Schematic s=read(file.toByteArray());check(s.blocks.toString().equals("{0,0,0=53:2, 0,0,1=17:4, 0,1,0=98:0, 1,0,0=5:1, 2,0,0=5:0}")&&s.w==3&&s.h==2&&s.l==2,"Ida y vuelta "+s.blocks);
  byte[] ok=file.toByteArray();
  // An open door comes closed, and half a door stays out.
  file=new ByteArrayOutputStream();Schematic.write(file,new int[][]{{0,4,0,5,0},{0,5,0,193,5},{0,6,0,193,9},{1,5,0,64,2},{1,4,0,5,0}});Schematic d=read(file.toByteArray());
  check(d.blocks.toString().equals("{0,0,0=5:0, 0,1,0=193:1, 0,2,0=193:9, 1,0,0=5:0}")&&d.skipped==1,"Puerta "+d.blocks+" "+d.skipped);
  check("64:1".equals(Engine.stable("64:5"))&&"197:9".equals(Engine.stable("197:11"))&&"19:1".equals(Engine.stable("19:1"))&&"1:0".equals(Engine.stable("1:0")),"Puerta abierta");
  reject(Arrays.copyOf(ok,ok.length/2),"dañado");reject("hola que tal".getBytes(),"dañado");
  reject(nbt(o->{tag(o,2,"Width");o.writeShort(600);tag(o,2,"Height");o.writeShort(5);tag(o,2,"Length");o.writeShort(5);}),"más grande");
  reject(nbt(o->{tag(o,7,"Blocks");o.writeInt(Integer.MAX_VALUE);}),"demasiado grande");reject(nbt(o->{tag(o,12,"BlockStates");o.writeInt(-1);}),"demasiado grande");
  reject(nbt(o->{for(int i=0;i<80;i++)tag(o,10,"a");for(int i=0;i<80;i++)o.writeByte(0);}),"inválido");
  for(int id=0;id<256;id++)for(int m=0;m<16;m++){String v=Schematic.fit(id,m);check(v==null||v.equals("0:0")||Engine.material(v),"fit "+id+":"+m+" "+v);}
  check(Workshop.slug("Casa del Lago (v2).schematic").equals("casa_del_lago")&&Workshop.slug("123.litematic").equals("archivo")&&Workshop.slug("Ñandú.schematic").equals("nandu"),"Nombre "+Workshop.slug("Casa del Lago (v2).schematic"));

  // The same folders as Litematica: subfolders here, and other instances of the launcher.
  Path box=Files.createTempDirectory("instancias");
  for(String f:new String[]{"OBRA/instance.cfg","OBRA/minecraft/schematics/casas/Una.LITEMATIC","OBRA/minecraft/schematics/dos.schematic","OBRA/minecraft/schematics/nota.txt","Otra/instance.cfg","Otra/.minecraft/schematics/granjas/tres.litematic","suelta/minecraft/schematics/no.litematic"}){
   Path at=box.resolve(f);Files.createDirectories(at.getParent());Files.write(at,new byte[0]);
  }
  Files.createSymbolicLink(box.resolve("OBRA/minecraft/schematics/vuelta"),box.resolve("OBRA/minecraft/schematics"));
  Set<String> files=new TreeSet<>(Workshop.scan(box.resolve("OBRA/minecraft/schematics")).keySet());
  check(files.toString().equals("[Otra/granjas/tres.litematic, casas/Una.LITEMATIC, dos.schematic]"),"Carpetas "+files);

  Map<String,String> world=new HashMap<>();for(int x=-40;x<=40;x++)for(int z=-40;z<=40;z++)world.put(x+",60,"+z,"2:0");
  Engine.Grid g=new Engine.Grid(){
   public String read(int x,int y,int z){return world.getOrDefault(Engine.key(x,y,z),"0:0");}
   public boolean write(int x,int y,int z,int id,int m){world.put(Engine.key(x,y,z),id+":"+m);return true;}
  };
  Path root=Files.createTempDirectory("archivo");Engine e=new Engine(g,root,root.resolve("caja"),0,new int[]{-40,0,-40,40,255,40});
  Engine.Plan p=new Engine.Plan();p.blocks=new TreeMap<>(s.blocks);Editor.load(e,p);
  for(String bad:new String[]{"0,0,0=54:0","-1,0,0=1:0","0,0,600=1:0","a=1:0"}){
   Engine.Plan q=new Engine.Plan();q.blocks=new TreeMap<>();q.blocks.put(bad.split("=")[0],bad.split("=")[1]);
   try{Editor.load(e,q);throw new AssertionError(bad);}catch(IllegalArgumentException expected){}
  }
  check(Arrays.equals(Editor.opening("pegar casa 1 5 60 5"),new int[]{5,60,5})&&Editor.opening("mover casa 5 60 5")==null,"A sola");
  e.run("a",Editor.opening("pegar casa 1 5 60 5"),0,0);
  String[] stairs={"53:2","53:1","53:3","53:0"};
  for(int turn=0;turn<4;turn++){
   p=new Editor(e,"pegar casa "+turn+" "+(turn*8-12)+" 60 5").plan();e.validatePlan(p);Engine.save(e.box.resolve("plan.json"),p);e.run("ver",null,0,0);e.run("confirmar",null,0,0);
   int[] b=null;for(Map.Entry<String,String> c:e.s.parts.entrySet())if(c.getValue().equals("casa_"+(turn+1))){int[] q=Engine.pos(c.getKey());b=b==null?q:b;}
   check(Collections.frequency(e.s.parts.values(),"casa_"+(turn+1))==5&&b[1]==61,"Pegado");
   check(e.s.design.containsValue(stairs[turn]),"Giro "+turn+" "+e.s.design.values());
  }
  // Everything a file may bring has to survive the whole trip: placed, taken away and undone.
  Map<String,String> before=new HashMap<>(world);Engine.Plan every=new Engine.Plan();every.blocks=new TreeMap<>();Set<String> seen=new TreeSet<>();
  for(int id=0;id<256;id++)for(int m=0;m<16;m++){String v=Schematic.fit(id,m);if(v!=null&&!v.equals("0:0")&&!Nature.paired(v)&&seen.add(v))every.blocks.put((seen.size()%20*2)+",0,"+(seen.size()/20*2),v);}
  Editor.load(e,every);
  p=new Editor(e,"pegar muestra 0 0 90 0").plan();e.validatePlan(p);Engine.save(e.box.resolve("plan.json"),p);e.run("ver",null,0,0);e.run("confirmar",null,0,0);
  check(Collections.frequency(e.s.parts.values(),"muestra_1")==seen.size()&&seen.size()>150,"Materiales "+seen.size());
  e.run("deshacer",null,0,0);world.values().removeIf("0:0"::equals);before.values().removeIf("0:0"::equals);check(world.equals(before),"Deshacer materiales");
  System.out.println("PASS archivos · schematic y litematic, tamaños de paleta, medidas negativas, ida y vuelta, dañados, gigantes, y colocar en los cuatro sentidos");
 }
}
