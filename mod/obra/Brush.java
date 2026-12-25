package obra;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import static obra.Engine.*;

/**
 * Terrain by hand. One drag is one undo step, written to disk before the world changes.
 * Only natural ground moves: anything built, anything with data and every piece of the work act as a wall.
 */
final class Brush {
 static final String[] TOOLS={"subir","bajar","suavizar","aplanar","ruido","pintar","plantar","arboles","cambiar","lapiz","goma","derretir"};
 static final int KEEP=100,DEEP=4;
 static final Set<String> GROUND=new HashSet<>(Arrays.asList("1:0","1:1","1:3","1:5","2:0","3:0","3:1","3:2","12:0","12:1","13:0","24:0","82:0","87:0","88:0","110:0","121:0","80:0","179:0"));
 static final Set<String> SKIN=new HashSet<>(Arrays.asList("2:0","3:2","110:0"));
 static final Set<String> ORES=new HashSet<>(Arrays.asList("14:0","15:0","16:0","21:0","56:0","73:0","129:0","153:0"));
 static boolean plant(String v){
  if(!v.matches("[0-9]+:[0-9]+"))return false;int i=Editor.id(v);
  return i==6||i>=31&&i<=32||i>=37&&i<=40||i==78||i==106||i==111||i==175;
 }
 static boolean ground(String v){return GROUND.contains(v)||ORES.contains(v)||v.equals("172:0")||v.startsWith("159:")&&v.length()<7&&!v.endsWith("!");}
 static boolean open(String v){return AIR.equals(v)||v.matches("[89]:[0-9]+")||plant(v);}
 static boolean leaf(String v){return (v.startsWith("18:")||v.startsWith("161:"))&&!v.endsWith("!");}

 /** What one drag knows. Lives in memory; losing it only starts a new drag. */
 static final class Drag {
  String id,tag;Path file;int base=-1,times;
  final Map<Long,Double> height=new HashMap<>();
 }
 static final Map<Path,Drag> drags=new HashMap<>();

 final Engine e;final Path dir;final String tag;
 final List<int[]> cells=new ArrayList<>();
 final Map<String,String> now=new HashMap<>();
 Drag drag;int cx,cy,cz,radius,power;String block;
 Brush(Engine engine)throws IOException{
  e=engine;dir=e.dir.resolve("pinceles");
  // A wall uses its own revision chain. A stroke made before that wall must
  // not consume the first undo after confirming it (both used to have "-").
  tag=e.s!=null&&e.s.wall!=null?"wall:"+e.s.wall:e.s==null||e.s.prev==null?"-":e.s.prev;
 }

 /** pincel HERRAMIENTA radio fuerza x y z bloque trazo [simetría x z] */
 int paint(String order)throws IOException{
  String[] a=order==null?new String[0]:order.split(" ");
  check((a.length==9||a.length==12&&a[9].matches("[1-3]")&&a[10].matches("-?[0-9]{1,8}")&&a[11].matches("-?[0-9]{1,8}"))&&a[0].equals("pincel")&&a[8].matches("[0-9]{1,18}"),"Orden de pincel inválida");
  int tool=Arrays.asList(TOOLS).indexOf(a[1]);check(tool>=0,"Pincel desconocido");
  for(int i=2;i<7;i++)check(a[i].matches("-?[0-9]{1,8}"),"Orden de pincel inválida");
  radius=Integer.parseInt(a[2]);power=Integer.parseInt(a[3]);cx=Integer.parseInt(a[4]);cy=Integer.parseInt(a[5]);cz=Integer.parseInt(a[6]);block=a[7];
  check(radius>=1&&radius<=24&&power>=1&&power<=10,"Tamaño de pincel inválido");
  check(e.inside(new int[]{cx,cy,cz}),"Fuera de la zona permitida");
  // Sand and gravel would fall from the pencil, but they rest well on the ground.
  check((material(block)||tool<9&&GROUND.contains(block))&&!Nature.paired(block)&&!"9:0".equals(block),"Ese material no sirve para el pincel");
  drag=drags.get(e.dir);
  if(drag==null||!drag.id.equals(a[8])||!tag.equals(drag.tag)){drag=new Drag();drag.id=a[8];drag.tag=tag;drags.put(e.dir,drag);}
  if(a.length==9){run(tool);}
  else{
   String first=block;
   for(int[] p:Hold.places(new int[]{cx,cy,cz},Integer.parseInt(a[9]),Integer.parseInt(a[10]),Integer.parseInt(a[11]))){
    if(!e.inside(new int[]{p[0],p[1],p[2]}))continue;
    cx=p[0];cz=p[2];block=first;if((p[3]&1)>0)block=Editor.transform(block,'x');if((p[3]&2)>0)block=Editor.transform(block,'z');
    run(tool);
   }
  }
  if(cells.isEmpty())return 0;
  write();return cells.size();
 }
 void run(int tool)throws IOException{
  if(tool<5)shape(tool);else if(tool==5)cover();else if(tool==6)plant();else if(tool==7)trees();else if(tool==11)melt();else ball(tool);
 }
 String read(int x,int y,int z){
  String k=key(x,y,z),v=now.get(k);if(v==null){v=e.inside(new int[]{x,y,z})?stable(e.g.read(x,y,z)):"?";now.put(k,v);}return v;
 }
 boolean owned(int x,int y,int z){String v=e.s==null?null:e.s.design.get(key(x,y,z));return v!=null&&!AIR.equals(v);}
 void set(int x,int y,int z,String v){
  String old=read(x,y,z);if(old.equals(v))return;
  cells.add(new int[]{x,y,z,code(old),code(v)});now.put(key(x,y,z),v);
 }
 static int code(String v){return Editor.id(v)<<4|Editor.meta(v);}
 static long column(int x,int z){return (long)x<<32|z&0xffffffffL;}
 /** Top of the natural ground, or -1 where something built is in the way. */
 int surface(int x,int z){
  for(int y=Math.min(e.zone[4],cy+radius+24);y>=Math.max(Math.max(1,e.zone[1]),cy-radius-40);y--){
   String v=read(x,y,z);
   if(owned(x,y,z))return -1;
   if(open(v)||leaf(v))continue;
   return ground(v)?y:-1;
  }
  return -1;
 }
 double height(int x,int z){
  Double h=drag.height.get(column(x,z));
  if(h==null){h=(double)surface(x,z);drag.height.put(column(x,z),h);}
  return h;
 }
 /** Smooth and bounded noise, the same for the same place. */
 static double noise(double x,double z){
  int i=(int)Math.floor(x),j=(int)Math.floor(z);double u=x-i,v=z-j;u=u*u*(3-2*u);v=v*v*(3-2*v);
  return (hash(i,j)*(1-u)+hash(i+1,j)*u)*(1-v)+(hash(i,j+1)*(1-u)+hash(i+1,j+1)*u)*v;
 }
 static double hash(int x,int z){int h=x*73856093^z*19349663;h=(h^h>>>15)*0x45d9f3b;h=(h^h>>>13)*0x45d9f3b;return ((h^h>>>16)&0xffff)/32767.5-1;}
 void shape(int tool){
  if(drag.base<0){int s=surface(cx,cz);drag.base=s<0?cy:s;}
  Map<Long,Double> next=new LinkedHashMap<>();double push=power/8.0;
  for(int x=cx-radius;x<=cx+radius;x++)for(int z=cz-radius;z<=cz+radius;z++){
   double d=((x-cx)*(x-cx)+(z-cz)*(z-cz))/((radius+.5)*(radius+.5));if(d>=1)continue;
   double h=height(x,z),fall=(1-d)*(1-d);if(h<0)continue;
   if(tool==0)h+=push*fall;
   else if(tool==1)h-=push*fall;
   else if(tool==2){
    double sum=0;int n=0;
    for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++){double q=height(x+i,z+j);if(q>=0){sum+=q;n++;}}
    h+=(sum/n-h)*Math.min(1,.15+power*.085);
   }else if(tool==3)h+=(drag.base-h)*Math.min(1,.1+power*.09);
   else h+=push*fall*noise(x/Math.max(2.0,radius/2.5),z/Math.max(2.0,radius/2.5));
   next.put(column(x,z),h);
  }
  for(Map.Entry<Long,Double> c:next.entrySet()){
   int x=(int)(c.getKey()>>32),z=(int)(long)c.getKey();
   drag.height.put(c.getKey(),move(x,z,c.getValue()));
  }
 }
 /** Carries the grass or sand of the column to its new height. Returns the height that was possible. */
 double move(int x,int z,double goal){
  int from=surface(x,z);if(from<0)return -1;
  int to=(int)Math.round(Math.max(Math.max(1,e.zone[1]),Math.min(e.zone[4],goal)));
  if(to==from)return goal;
  boolean far=Math.abs(to-from)>DEEP;to=Math.max(from-DEEP,Math.min(from+DEEP,to));
  String top=read(x,from,z);
  if(ORES.contains(top))top=top.equals("153:0")?"87:0":"1:0";
  String under=SKIN.contains(top)?"3:0":top;int y=from;
  if(to>from){
   while(y<to&&open(read(x,y+1,z))&&!owned(x,y+1,z))y++;
   for(int i=from;i<y;i++)set(x,i,z,under);
  }else{
   // A cave or an exposed seam is not a retaining structure. Continue the
   // cut through empty space, but stop at water, protected blocks or a build.
   while(y>to&&!owned(x,y-1,z)){
    String below=read(x,y-1,z);
    if(!ground(below)&&!AIR.equals(below)&&!plant(below))break;
    set(x,y,z,AIR);y--;
   }
  }
  set(x,y,z,top);if(y<from&&ground(read(x,y-1,z))&&!owned(x,y-1,z))set(x,y-1,z,under);
  for(int i=y+1;i<=Math.min(255,Math.max(from,y)+2);i++)if(plant(read(x,i,z)))set(x,i,z,AIR);
  return y==to&&!far?goal:y;
 }
 void cover(){
  for(int x=cx-radius;x<=cx+radius;x++)for(int z=cz-radius;z<=cz+radius;z++){
   double d=((x-cx)*(x-cx)+(z-cz)*(z-cz))/((radius+.5)*(radius+.5));if(d>=1)continue;
   // Weaker brushes leave a loose edge, so two materials blend.
   if((hash(x*31+7,z*17+3)+1)/2>Math.min(1,(1-d)*power/3.0))continue;
   int y=surface(x,z);if(y<0)continue;
   set(x,y,z,block);if(!SKIN.contains(block)&&plant(read(x,Math.min(255,y+1),z)))set(x,y+1,z,AIR);
  }
 }
 static final String[] FLORA={"31:1","31:1","31:1","31:1","31:2","37:0","38:0","38:3","38:8"};
 void plant(){
  Random r=new Random(Long.parseLong(drag.id)*31+drag.times++);
  for(int x=cx-radius;x<=cx+radius;x++)for(int z=cz-radius;z<=cz+radius;z++){
   if((x-cx)*(x-cx)+(z-cz)*(z-cz)>radius*radius||r.nextInt(100)>=power*3)continue;
   int y=surface(x,z);
   if(y>0&&y<255&&"2:0".equals(read(x,y,z))&&AIR.equals(read(x,y+1,z)))set(x,y+1,z,Nature.PLANTS.contains(block)?block:FLORA[r.nextInt(FLORA.length)]);
  }
 }
 /** At most a few trees per pass, never closer than the strength allows. A log as material fixes the species. */
 void trees(){
  Random r=new Random(Long.parseLong(drag.id)*31+drag.times++);int apart=7-power/2;
  int fixed=block.startsWith("17:")?Editor.meta(block)&3:block.startsWith("162:")?4+(Editor.meta(block)&1):-1;
  for(int i=0;i<=power/3;i++){
   int x=cx+r.nextInt(2*radius+1)-radius,z=cz+r.nextInt(2*radius+1)-radius;
   if((x-cx)*(x-cx)+(z-cz)*(z-cz)>radius*radius)continue;
   int y=surface(x,z);if(y<1||y>220||!read(x,y,z).matches("2:0|3:[02]"))continue;
   boolean near=false;
   for(int u=-apart;u<=apart&&!near;u++)for(int v=-apart;v<=apart&&!near;v++)for(int w=-1;w<4&&!near;w++)near=read(x+u,y+1+w,z+v).matches("(17|162):[0-9]+");
   if(!near)tree(r,x,y+1,z,fixed>=0?fixed:new int[]{0,0,2}[r.nextInt(3)]);
  }
 }
 /** 0 oak, 1 spruce, 2 birch, 3 jungle, 4 acacia, 5 dark oak. */
 void tree(Random r,int x,int y,int z,int kind){
  int tall=new int[]{4,7,5,8,5,5}[kind]+r.nextInt(kind==1||kind==3?4:3);
  for(int i=0;i<=tall;i++)if(!open(read(x,y+i,z))||owned(x,y+i,z))return;
  String log=kind<4?"17:"+kind:"162:"+(kind-4),leaves=kind<4?"18:"+(kind|4):"161:"+(kind-4|4);
  for(int i=0;i<tall;i++)set(x,y+i,z,log);
  int from=kind==1?2:kind==4?tall-1:tall-3;
  for(int i=from;i<=tall+(kind==1?1:0);i++){
   int down=tall-i;double wide=kind==1?down<1?.5:(down%2==0?.35:.55)*down*.6+.9:kind==4?down==0?2:3.2:down<=0?1.2:down==1?1.9:kind==5?3:2.5;
   for(int u=-3;u<=3;u++)for(int v=-3;v<=3;v++){
    double d=Math.sqrt(u*u+v*v);if(d>wide||d>1&&d>wide-.6&&r.nextInt(4)==0)continue;
    String old=read(x+u,y+i,z+v);if(open(old)&&!old.matches("[89]:.*")&&!owned(x+u,y+i,z+v))set(x+u,y+i,z+v,leaves);
   }
  }
 }
 /** Wears away what sticks out: a block with few neighbors goes first. */
 void melt(){
  List<int[]> gone=new ArrayList<>();double limit=(radius-.5)*(radius-.5)+.1;
  for(int x=1-radius;x<radius;x++)for(int y=1-radius;y<radius;y++)for(int z=1-radius;z<radius;z++){
   if(x*x+y*y+z*z>limit)continue;
   int X=cx+x,Y=cy+y,Z=cz+z;String v=read(X,Y,Z);if(Y<1||owned(X,Y,Z)||AIR.equals(v)||!terrain(v)&&!plant(v)&&!leaf(v))continue;
   int n=0;for(int u=-1;u<2;u++)for(int w=-1;w<2;w++)for(int t=-1;t<2;t++)if((u|w|t)!=0){String q=read(X+u,Y+w,Z+t);if(!open(q))n++;}
   if(n<9+power/2)gone.add(new int[]{X,Y,Z});
  }
  for(int[] c:gone)set(c[0],c[1],c[2],AIR);
 }
 void ball(int tool){
  double limit=(radius-.5)*(radius-.5)+.1;
  for(int x=1-radius;x<radius;x++)for(int y=1-radius;y<radius;y++)for(int z=1-radius;z<radius;z++){
   if(x*x+y*y+z*z>limit)continue;
   int X=cx+x,Y=cy+y,Z=cz+z;String v=read(X,Y,Z);
   if(owned(X,Y,Z)||"?".equals(v)||Y<1)continue;
   if(tool==9){if(open(v))set(X,Y,Z,block);}
   else if(tool==10){if(!AIR.equals(v)&&(terrain(v)||plant(v)||leaf(v)))set(X,Y,Z,AIR);}
   else if(!AIR.equals(v)&&terrain(v)&&!plant(v))set(X,Y,Z,Editor.recolor(v,block));
  }
 }

 // Journal
 List<Path> files(String end)throws IOException{
  if(!Files.isDirectory(dir))return new ArrayList<>();
  try(Stream<Path> all=Files.list(dir)){
   return all.filter(p->p.getFileName().toString().endsWith(end)).sorted(Comparator.comparingLong(Brush::number)).collect(Collectors.toList());
  }
 }
 static long number(Path p){String n=p.getFileName().toString();return Long.parseLong(n.substring(0,n.indexOf('.')));}
 static final long ROOM=200000000L;
 void write()throws IOException{
  log();
  for(int[] c:cells)check(e.g.write(c[0],c[1],c[2],c[4]>>4,c[4]&15),"No se pudo cambiar "+key(c[0],c[1],c[2]));
 }
 /** On disk before the world changes. */
 void log()throws IOException{
  if(drag.file==null){
   Files.createDirectories(dir);
   for(Path p:files(".hecho"))Files.delete(p);
   List<Path> old=files(".bin");long size=20L*cells.size();
   for(int i=old.size()-1,kept=1;i>=0;i--,kept++)if(kept>=KEEP||(size+=Files.size(old.get(i)))>ROOM){for(;i>=0;i--)Files.delete(old.get(i));}
   drag.file=dir.resolve((old.isEmpty()?1:number(old.get(old.size()-1))+1)+".bin");
   try(DataOutputStream out=new DataOutputStream(Files.newOutputStream(drag.file))){out.writeUTF(tag);}
  }
  ByteArrayOutputStream raw=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(raw);
  for(int[] c:cells)for(int i=0;i<5;i++)out.writeInt(c[i]);
  Files.write(drag.file,raw.toByteArray(),StandardOpenOption.APPEND);
 }
 static String tagOf(Path p)throws IOException{try(DataInputStream in=new DataInputStream(Files.newInputStream(p))){return in.readUTF();}}
 /** The stroke that undo or redo should take before the work itself, or null. */
 Path next(boolean undo)throws IOException{
  List<Path> all=files(undo?".bin":".hecho");if(all.isEmpty())return null;
  Path p=all.get(undo?all.size()-1:0);return tagOf(p).equals(tag)?p:null;
 }
 /** Undo or redo of one stroke, spread over several ticks. */
 static final class Replay {
  final Engine e;final Path file;final boolean undo;final List<int[]> cells=new ArrayList<>();int at,kept;
  Replay(Engine engine,Path p,boolean back)throws IOException{
   e=engine;file=p;undo=back;drags.remove(e.dir);
   Map<Long,int[]> all=new LinkedHashMap<>();
   try(DataInputStream in=new DataInputStream(new BufferedInputStream(Files.newInputStream(p)))){
    in.readUTF();
    while(in.available()>=20){
     int[] c={in.readInt(),in.readInt(),in.readInt(),in.readInt(),in.readInt()};
     int[] had=all.putIfAbsent((c[0]&0x3ffffffL)<<34|(c[2]&0x3ffffffL)<<8|c[1],c);if(had!=null)had[4]=c[4];
    }
   }
   for(int[] c:all.values())if(c[3]!=c[4])cells.add(c);
   // Ground first, then what stands on it.
   cells.sort(Comparator.comparingInt((int[] c)->Region.late(c[undo?3:4])?1:0));
  }
  static String text(int code){return (code>>4)+":"+(code&15);}
  boolean step(long nanos)throws IOException{
   long start=System.nanoTime();
   while(at<cells.size()&&System.nanoTime()-start<nanos){
    int[] c=cells.get(at++);int from=c[undo?4:3],to=c[undo?3:4];
    // Somebody changed this block later. Their change stays.
    if(!stable(e.g.read(c[0],c[1],c[2])).equals(text(from))){kept++;continue;}
    e.g.write(c[0],c[1],c[2],to>>4,to&15);
   }
   if(at<cells.size())return false;
   String n=file.getFileName().toString();
   Files.move(file,file.resolveSibling(n.substring(0,n.indexOf('.'))+(undo?".hecho":".bin")),StandardCopyOption.REPLACE_EXISTING);
   return true;
  }
 }
}
