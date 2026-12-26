package obra;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import com.google.gson.*;

public class Engine {
 public interface Grid {
  default boolean placed(int x,int y,int z){return false;}
  default void markEdits(WallArea area,BitSet edited){}
  default void extend(){}
  default void release(){}
  default int packed(int x,int y,int z){return WallBlocks.code(read(x,y,z));}
  default void column(int x,int z,int low,int high,int[] values){
   for(int y=low;y<=high;y++)values[y]=packed(x,y,z);
  }
  /** Many columns at once. The game reads them with every core while the server waits. */
  default void columns(int n,int[] x,int[] z,int low,int high,int[][] values){
   for(int i=0;i<n;i++)column(x[i],z[i],low,high,values[i]);
  }
  /** Data, doors and leaves need the long answer of read. */
  static boolean plain(int code){int id=code>>4;return code>=0&&id!=18&&id!=161&&id!=64&&id!=71&&(id<193||id>197);}
  String read(int x,int y,int z);
  boolean write(int x,int y,int z,int id,int meta);
  /** A registered state without data of its own, so undo can bring it back. */
  default boolean holds(int id,int meta){return true;}
 }
 static final Gson G=new Gson();
 static final String AIR="0:0";
 static class State {
  String token,world,mode="aire",prev;
  String wall; boolean wallAir; DigSpec hollow; int wallCount; int[] wallFoot;
  String[] wallPieces={};
  int dim; int[] a,b,zone,ring; float yaw,pitch;
  Map<String,String> parts=new TreeMap<>();
  Map<String,String> columns;Integer low;
  /** World blocks that joined the work. Their base is the block itself. */
  Set<String> taken=new TreeSet<>();
  Map<String,String> scan=new TreeMap<>(),base=new TreeMap<>(),design=new TreeMap<>();
 }
 static class Plan {WallRecipe recipe; String usage;boolean undo,localEdit; String summary,preview; String token; Map<String,String> parts=new TreeMap<>(),blocks;}
 static class Tx { String review; State before,after; }
 final Path dir,box;
 final Grid g;
 final int[] zone;
 final int dim;
 final String world;
 State s;
 public static void check(boolean ok,String msg){if(!ok)throw new IllegalArgumentException(msg);}
 static String uuid(){return UUID.randomUUID().toString();}
 static <T>T load(Path p,Class<T> c)throws IOException{
  return G.fromJson(new String(Files.readAllBytes(p),"UTF-8"),c);
 }
 static void save(Path p,Object v)throws IOException{
  Path tmp=Files.createTempFile(p.getParent(),"obra",".tmp");
  try(FileOutputStream f=new FileOutputStream(tmp.toFile())){
   f.write(G.toJson(v).getBytes("UTF-8"));f.getFD().sync();
  }
  Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
 }
 public Engine(Grid grid,Path root,Path exchange,int dimension,int[] bounds)throws IOException{
  g=grid;dim=dimension;zone=bounds;
  dir=Files.createDirectories(root.resolve("obra-"+dim));
  box=Files.createDirectories(exchange);
  Path id=dir.resolve("id");
  if(!Files.exists(id))save(id,uuid());
  world=load(id,String.class);
  if(Files.exists(dir.resolve("current"))){
   s=load(dir.resolve("current"),State.class);
   validate(s);WallArchive.finishCommit(this);
  }
 }
 void validate(State st){
  check(world.equals(st.world)&&dim==st.dim&&Arrays.equals(zone,st.zone),"Mundo, dimensión o zona diferente");
 }
 static String key(int x,int y,int z){return x+","+y+","+z;}
 static int[] pos(String k){return Arrays.stream(k.split(",")).mapToInt(Integer::parseInt).toArray();}
 boolean inside(int[] p){
  for(int i=0;i<3;i++)if(p[i]<zone[i]||p[i]>zone[i+3])return false;
  return p[1]>=0&&p[1]<=255;
 }
 String read(String k){
  int[] p=pos(k);check(inside(p),"Fuera de zona");
  return stable(g.read(p[0],p[1],p[2]));
 }
 static int[] bounds(State t){return bounds(t,false);}
 static int[] bounds(State t,boolean allowWide){
  if(t.ring!=null)return Bounds.of(t.scan.keySet());
  int[] zone=t.zone;
  int[] a=t.a,b=t.b==null?a:t.b;
  int[] lo=new int[3],hi=new int[3];
  int span=Math.max(Math.abs(a[0]-b[0]),Math.abs(a[2]-b[2]));
  for(int i=0;i<3;i++){
   if(i!=1)check(Math.abs(a[i]-b[i])<=511,"Máximo 512 bloques por eje horizontal");
   int margin=t.b==null?(i==1?10:16):span<=96?6:i==1?4:span<=256?5:3;
   lo[i]=Math.max(zone[i],Math.min(a[i],b[i])-margin);
   hi[i]=i==1?Math.min(255,zone[4]):Math.min(zone[i+3],Math.max(a[i],b[i])+margin);
  }
  // Include the rotated footprint for short spans around A.
  int radius=Math.max(Math.abs(a[0]-b[0]),Math.abs(a[2]-b[2]))+2;
  if(radius<=15)for(int i:new int[]{0,2}){
   lo[i]=Math.max(zone[i],Math.min(lo[i],a[i]-radius));
   hi[i]=Math.min(zone[i+3],Math.max(hi[i],a[i]+radius));
  }
  check(allowWide||(hi[0]-lo[0]+1)*(hi[2]-lo[2]+1)<=72000,"Máximo 256 × 256 para selecciones cuadradas");
  return new int[]{lo[0],lo[1],lo[2],hi[0],hi[1],hi[2]};
 }
 static boolean wide(State s){
  int[] b=bounds(s,true);return (b[3]-b[0]+1)*(b[5]-b[2]+1)>72000;
 }
 static String stable(String v){
  // Logs breaking nearby set CHECK_DECAY even on permanent leaves.
  if(v.startsWith("18:1")||v.startsWith("161:1")){
   switch(v){
    case "18:12":return "18:4";case "18:13":return "18:5";
    case "18:14":return "18:6";case "18:15":return "18:7";
    case "161:12":return "161:4";case "161:13":return "161:5";
   }
  }
  // A door that somebody opened is still the same door.
  if((v.startsWith("64:")||v.startsWith("19")&&v.length()>4)&&Nature.door(v)&&!v.endsWith("!")){int m=Editor.meta(v);return Editor.id(v)+":"+(m>7?m&9:m&3);}
  return v;
 }
 static boolean large(int[] b){return (b[3]-b[0]+1)*(b[4]-b[1]+1)*(b[5]-b[2]+1)>160000;}
 // Inclusive vertical runs. Sparse scan overrides keep revisions, undo and conflict checks exact.
 static String observed(State t,String k){
  String v=t.scan.get(k);
  if(v!=null||t.columns==null)return v;
  int[] p=pos(k);
  String col=t.columns.get(p[0]+","+p[2]);
  if(col==null||p[1]<t.low)return null;
  int start=0;
  while(start<col.length()){
   int eq=col.indexOf('=',start),end=col.indexOf(';',eq);
   if(p[1]<=Integer.parseInt(col.substring(start,eq)))return col.substring(eq+1,end);
   start=end+1;
  }
  return null;
 }
 final class Capture {
  final State target;final int[] area;final int width,count;
  int cursor,unknown;
  final int[][] many=new int[256][256];final int[] xs=new int[256],zs=new int[256];
  Capture(State state){
   target=state;area=bounds(state);width=area[3]-area[0]+1;count=width*(area[5]-area[2]+1);
   target.scan.clear();target.columns=new TreeMap<>();target.low=area[1];
  }
  boolean step(long nanos){
   long start=System.nanoTime();
   int first=cursor,end=cursor;
   do{
    if(cursor==end){
     first=cursor;end=Math.min(count,cursor+many.length);
     for(int i=first;i<end;i++){xs[i-first]=area[0]+i%width;zs[i-first]=area[2]+i/width;}
     g.columns(end-first,xs,zs,area[1],area[4],many);
    }
    int x=area[0]+cursor%width,z=area[2]+cursor/width,before=Integer.MIN_VALUE;
    int[] column=many[cursor-first];
    StringBuilder runs=new StringBuilder();String last=null;
    boolean missing=false;
    for(int y=area[1];y<=area[4];y++){
     int code=column[y];
     if(code==before)continue;
     boolean plain=Grid.plain(code);before=plain?code:Integer.MIN_VALUE;
     String state=plain?(code>>4)+":"+(code&15):stable(g.read(x,y,z));
     if("?".equals(state)||"error".equals(state))missing=true;
     if(last!=null&&!last.equals(state))runs.append(y-1).append('=').append(last).append(';');
     last=state;
    }
    if(missing)unknown++;
    target.columns.put(x+","+z,runs.append(area[4]).append('=').append(last).append(';').toString());
    cursor++;
   }while(cursor<count&&(cursor<end||System.nanoTime()-start<nanos));
   if(cursor<count)return false;
   // Populate only the design positions required by the network frames.
   for(String k:target.design.keySet()){
    String state=observed(target,k);
    if(state==null)state=read(k);
    target.scan.put(k,state);
   }
   return true;
  }
 }
 Capture capture;
 State marked(int[] point,float yaw,float pitch){
  State t=new State();t.world=world;t.dim=dim;t.zone=zone;t.a=point;t.yaw=yaw;t.pitch=pitch;t.mode="todo";
  return t;
 }
 boolean beginCapture(String op,int[] point,float yaw,float pitch){
  if("a".equals(op)&&(s==null||s.ring==null)&&!Files.exists(dir.resolve("pending"))){
   check(point!=null&&inside(point),"A fuera de zona");
   State t=marked(point,yaw,pitch);
   if(!large(bounds(t)))return false;
   g.extend();capture=new Capture(t);return true;
  }
  return beginCapture(op,point);
 }
 boolean beginCapture(String op,int[] point){
  if(s==null||s.ring!=null||!("b".equals(op)||"capturar".equals(op))||Files.exists(dir.resolve("pending")))return false;
  State t=copy(s);
  if("b".equals(op)){
   check(point!=null&&inside(point),"B fuera de zona");
   check(s.prev==null,"Hay un diseño activo. Iniciá otra selección con A");t.b=point;t.hollow=null;
  }
  if(!large(bounds(t)))return false;
  g.extend();capture=new Capture(t);return true;
 }
 void scan(State t){
  t.columns=null;t.low=null;
  if(t.ring==null&&large(bounds(t))){Capture c=new Capture(t);while(!c.step(Long.MAX_VALUE)){}return;}
  if(t.ring!=null){
   Plan shape=Ring.plan(t);t.scan.clear();
   for(String k:shape.blocks.keySet())t.scan.put(k,read(k));
   return;
  }
  int[] lo=bounds(t),hi=Arrays.copyOfRange(lo,3,6);
  t.scan.clear();
  for(int x=lo[0];x<=hi[0];x++)for(int z=lo[2];z<=hi[2];z++)for(int y=lo[1];y<=hi[1];y++)
   t.scan.put(key(x,y,z),stable(g.read(x,y,z)));
  // Pieces moved by hand can end up outside the area around A.
  for(String k:t.design.keySet())if(!t.scan.containsKey(k))t.scan.put(k,read(k));
 }
 void publish(State t)throws IOException{
  t.token=uuid();save(dir.resolve("current"),t);s=t;save(box.resolve("site.json"),t);
 }
 static State copy(State t){
  State c=new State();c.world=t.world;c.dim=t.dim;c.zone=t.zone;c.token=t.token;c.prev=t.prev;
  c.wall=t.wall;c.wallAir=t.wallAir;c.hollow=t.hollow;c.wallCount=t.wallCount;c.wallFoot=t.wallFoot;c.wallPieces=t.wallPieces;
  c.ring=t.ring==null?null:t.ring.clone();c.mode=t.mode;c.a=t.a;c.b=t.b;c.yaw=t.yaw;c.pitch=t.pitch;
  c.columns=t.columns;c.low=t.low;
  c.scan.putAll(t.scan);c.design.putAll(t.design);c.base.putAll(t.base);c.parts.putAll(t.parts);c.taken.addAll(t.taken);return c;
 }
 static final int MAX=131072;
 static final java.util.regex.Pattern EXTRA=java.util.regex.Pattern.compile(
    "(26:([0-3]|[89]|1[01])|(64|19[3-7]):[0-389]|(2|14|15|16|21|56|73|82|87|88|91|103|110|123|129|152|153|165|174):0|3:[012]|19:1|(99|100):([0-9]|10|14|15)|(107|18[3-7]|23[5-9]|24[0-9]|250):[0-3]|167:([0-3]|[89]|1[01])|170:[048]|198:[0-5]|9:0|18:[4-7]|161:[45]|31:[12]|37:0|38:[0-8]|(22|41|42|57|173|206|213|214|215):0|(24|168|179):[012]|(182|205):[08]|(202|216):[048]|162:[014589]|(53|67|108|109|114|128|134|135|136|156|163|164|180|203):[0-7]|(47|48|85|101|102|113|121|133|169|172|173|201|188|189|190|191|192|162):0|(44|95|96|159|160|251):([0-9]|1[0-5])|126:([0-5]|[89]|1[0-3])|139:[01]|155:[0-4])");
 static final java.util.regex.Pattern PART=java.util.regex.Pattern.compile("[a-z][a-z0-9_]{0,19}");
 static String blocks(int n){return n+(n==1?" bloque":" bloques");}
 static boolean material(String v){
  if(v!=null&&EXTRA.matcher(v).matches())return true;
  return v!=null&&v.matches("((1:[0-6])|(5:[0-5])|(98:[0-3])|(17:([0-9]|1[01]))|(35:([0-9]|1[0-5]))|((4|20|45|49|80|89|112):0))");
 }
 static boolean terrain(String v){
  // Allow new construction materials without making existing redstone installations replaceable.
  if(Nature.paired(v)||v.startsWith("152:")||v.startsWith("123:")||v.startsWith("73:"))return false;
  // Common terrain, ores and loose vegetation can also be displaced.
  // Keep fluids, paired states, tile entities and mechanisms on their dedicated paths.
  return !Nature.sensitive(v)&&(material(v)||v.matches("(2:0|3:[012]|12:[01]|13:0|24:[012]|31:[012]|32:0|39:0|40:0|78:[0-7]|79:0|82:0|87:0|172:0)"))||
    v.matches("(31:[12]|37:0|38:[0-8])");
 }
 static String value(State t,String k){return t.design.containsKey(k)?t.design.get(k):observed(t,k);}
 static Set<String> keys(State a,State b){
  Set<String> u=new TreeSet<>(a.design.keySet());u.addAll(b.design.keySet());return u;
 }
 boolean hasPlan(){
  if(s==null)return false;
  try{plan();return true;}
  catch(Exception invalid){return false;}
 }
 State plan()throws IOException{
  Path file=box.resolve("plan.json");
  check(Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS),"No hay propuesta. Pulsá Diseñar.");
  check(Files.size(file)<20000000,"El archivo del plano es demasiado grande");
  return validatePlan(load(file,Plan.class));
 }
 State validatePlan(Plan p)throws IOException{
  check(p!=null&&p.blocks!=null,"Falta la lista de bloques");
  check(s.token.equals(p.token),"No hay propuesta para esta captura. Pulsá Diseñar.");
  check(p.blocks.size()<=MAX,"La propuesta supera los 131072 bloques.");
  if(p.undo)return undo();
  if(s.ring!=null)check(p.blocks.isEmpty()||Ring.plan(s).blocks.equals(p.blocks),"Solo módulos de perímetro");
  check(p.parts!=null&&p.parts.size()<=p.blocks.size(),"Etiquetas inválidas");
  for(Map.Entry<String,String> e:p.parts.entrySet())
   check(p.blocks.containsKey(e.getKey())&&e.getValue()!=null&&PART.matcher(e.getValue()).matches(),"Etiqueta inválida");
  State t=copy(s);t.prev=s.token;t.design=p.blocks;t.parts=p.parts;
  for(String k:keys(s,t)){
   String old=observed(s,k);
   check(!"?".equals(old),"Esa parte del mundo no está cargada. Acercate");
   check(old!=null&&(AIR.equals(old)||terrain(old)||s.design.containsKey(k)&&material(old)),"Protegido en "+k);
   if(s.design.containsKey(k))check(s.design.get(k).equals(old),"Cambio externo "+k);
   else {
    check(AIR.equals(old)||s.mode.equals("todo"),"Ocupado "+k);
    t.base.put(k,old);
   }
   String v=t.design.getOrDefault(k,t.base.get(k));
   check((!t.design.containsKey(k)&&terrain(v))||material(v)||(AIR.equals(v)&&(!t.design.containsKey(k)||"todo".equals(s.mode)||AIR.equals(old))),"Material inválido "+k);
   if(!t.design.containsKey(k))t.base.remove(k);
   t.scan.put(k,v);
  }
  Nature.validate(t);return t;
 }
 State undo()throws IOException{
  check(s.prev!=null&&Files.exists(dir.resolve(s.prev+".json")),"No hay nada para deshacer");
  State prior=load(dir.resolve(s.prev+".json"),State.class);
  State committed=load(dir.resolve(s.prev+".after"),State.class);
  for(String k:keys(prior,committed))
   check(value(committed,k).equals(read(k)),"Cambio externo "+k);
  return prior;
 }
 boolean deferred;
 Batch batch;
 // Same state machine for Forge ticks and the headless laboratory.
 final class Batch {
  final State from,to;
  final List<String> order;
  final boolean recovery;
  Set<String> touched;
  int cursor,phase,limit;
  Redo redone;String older;boolean redoing;
  boolean paused;
  int reserved,firstWater;
  Batch(State a,State b,boolean restore)throws IOException{
   validate(a);validate(b);from=a;to=b;recovery=restore;
   order=new ArrayList<>(keys(a,b));
   Map<String,int[]> coords=new HashMap<>();
   for(String k:order)coords.put(k,pos(k));
   Nature.validate(to);
   Comparator<String> spatial=Comparator.<String>comparingInt(k->coords.get(k)[0]>>4)
     .thenComparingInt(k->coords.get(k)[2]>>4).thenComparingInt(k->coords.get(k)[1]);
   Cursor saved=restore&&Files.exists(dir.resolve("progress"))?load(dir.resolve("progress"),Cursor.class):null;
   // Old journals use the original order. Rebuild the same write set on recovery.
   Comparator<String> original=Comparator.<String>comparingInt(k->Nature.rank(value(b,k),value(a,k),saved!=null&&saved.soilFirst)).thenComparing(spatial);
   Comparator<String> target=Comparator.<String>comparingInt(k->Nature.rank(value(a,k),value(b,k),true)).thenComparing(spatial);
   order.sort(restore?original:target);
   limit=order.size();
   if(saved!=null&&b.token.equals(saved.token))limit=saved.limit;
   if(restore){
    touched=new HashSet<>(order.subList(0,limit));
    order.sort(Comparator.naturalOrder());
    order.sort(target);
   }
   firstWater=order.size();
   while(firstWater>0&&Nature.WATER.equals(value(to,order.get(firstWater-1))))firstWater--;
  }
  int percent(){return (phase*order.size()+cursor)*100/Math.max(1,3*order.size());}
  String status(){
   return (paused?"Pausa":phase==0?"Verificando":phase==1?(recovery?"Restaurando":"Colocando"):"Comprobando")
      +" "+cursor+"/"+order.size()+" · "+((phase*order.size()+cursor)*100/Math.max(1,3*order.size()))+"%";
  }
  void mark(int end)throws IOException{
   Cursor c=new Cursor();c.token=from.token;c.limit=end;c.soilFirst=true;
   save(dir.resolve("progress"),c);
  }
  /** As many groups as fit in the tick. The source blocks of water still get a pass of their own. */
  boolean work(int max,long nanos)throws IOException{
   long start=System.nanoTime(),left=nanos;
   do{
    if(step(max,left))return true;
    left=nanos-(System.nanoTime()-start);
   }while(left>0&&!paused&&!(phase==1&&cursor==firstWater&&firstWater<order.size()));
   return false;
  }
  boolean step(int max,long nanos)throws IOException{
   if(paused)return false;
   long start=System.nanoTime();
   int end=Math.min(cursor+max,order.size());
   // Place the bounded source set in a separate tick, after checking the entire shell.
   boolean filling=phase==1&&cursor==firstWater&&firstWater<order.size();
   if(phase==1&&cursor<firstWater)end=Math.min(end,firstWater);
   if(filling){
    end=order.size();
    for(int i=cursor;i<end;i++){
     String k=order.get(i),actual=read(k);
     check(actual.equals(value(from,k))&&(!recovery||touched.contains(k))||
           recovery&&actual.equals(value(to,k)),"Conflicto de agua "+k);
     Nature.checkCell(to,k,Engine.this,from,true);
    }
   }
   if(phase==1&&!recovery&&end>reserved){mark(end);reserved=end;}
   do{
    if(cursor>=order.size())break;
    String k=order.get(cursor),a=value(from,k),b=value(to,k),actual=read(k);
    if(phase==0){
     boolean validSource=actual.equals(a)&&(!recovery||touched.contains(k));
     check(validSource||(recovery&&actual.equals(b)),"Conflicto "+k);
     check(AIR.equals(b)||terrain(b)||to.design.containsKey(k)&&material(b),"Destino protegido");
    }else if(phase==1){
     if(!recovery||!actual.equals(b)){
      check(actual.equals(a)&&(!recovery||touched.contains(k)),"Cambio durante edición "+k);
      if(!a.equals(b)){
       Nature.checkCell(to,k,Engine.this,from,false);
       int[] p=pos(k);String[] m=b.split(":");
       check(g.write(p[0],p[1],p[2],Integer.parseInt(m[0]),Integer.parseInt(m[1]))&&read(k).equals(b),"Fallo "+k);
      }
     }
    }else{
     check(actual.equals(b),"Verificación fallida "+k);
     // Removing a nearby log sets CHECK_DECAY even on permanent player leaves.
     // Only correct the volatile bit on our own validated leaves, after every
     // log has been removed. Never normalize an unrelated species or user tree.
     if(to.design.containsKey(k)&&(b.startsWith("18:")||b.startsWith("161:"))){
      int[] p=pos(k);String raw=g.read(p[0],p[1],p[2]);
      check(stable(raw).equals(b),"Cambio de follaje "+k);
      if(!raw.equals(b)){
       String[] m=b.split(":");
       check(g.write(p[0],p[1],p[2],Integer.parseInt(m[0]),Integer.parseInt(m[1]))&&
          b.equals(g.read(p[0],p[1],p[2])),"Fallo de follaje "+k);
      }
     }
    }
    cursor++;
   }while(cursor<end&&(filling||System.nanoTime()-start<nanos));
   if(cursor<order.size())return false;
   if(phase==0&&!recovery){
    Tx tx=new Tx();tx.before=from;tx.after=to;
    save(dir.resolve(from.token+".json"),from);save(dir.resolve(from.token+".after"),to);
    mark(0);save(dir.resolve("pending"),tx);
   }
   if(++phase<3){cursor=0;return false;}
   if(to.columns==null){
    Map<String,String> expected=new HashMap<>(to.scan);scan(to);
    for(String k:order)if(!to.scan.containsKey(k))to.scan.put(k,read(k));
    for(String k:order)check(expected.get(k).equals(observed(to,k)),"Cambio final "+k);
   }else{
    for(String k:order){
     String actual=read(k);check(actual.equals(value(to,k)),"Cambio final "+k);
     to.scan.put(k,actual);
    }
   }
   publish(to);if(!recovery)remember(from.token);
   if(redoing){Files.deleteIfExists(redo(from.token));carry(older);}
   else if(redone!=null)save(redo(to.token),redone);
   else forget(from.token);
   Files.delete(dir.resolve("pending"));Files.deleteIfExists(dir.resolve("progress"));
   return true;
  }
 }
 static class Cursor {String token;int limit;boolean soilFirst;}
 /** What undo took away. "next" is the token of an older redo, so several can be redone in a row. */
 static class Redo {State after;String next;}
 static final int KEEP=100;
 Path redo(String token){return dir.resolve("redo-"+token);}
 boolean canRedo(){return s!=null&&Files.exists(redo(s.token));}
 static class History {List<String> tokens=new ArrayList<>();}
 /** Bounded, because a hand edit is one click and each revision is a whole file. */
 void remember(String token)throws IOException{
  Path file=dir.resolve("history");
  History h=Files.exists(file)?load(file,History.class):new History();
  h.tokens.remove(token);h.tokens.add(token);
  while(h.tokens.size()>KEEP){
   String old=h.tokens.remove(0);
   for(String ext:new String[]{".json",".after"})Files.deleteIfExists(dir.resolve(old+ext));
  }
  save(file,h);
 }
 Redo redone;String older;boolean redoing;
 /** Same blocks, new token: whatever could be redone still can. */
 void carry(String token)throws IOException{
  if(token!=null&&Files.exists(redo(token)))Files.move(redo(token),redo(s.token),StandardCopyOption.REPLACE_EXISTING);
 }
 void forget(String token)throws IOException{
  while(token!=null&&Files.exists(redo(token))){Path old=redo(token);token=load(old,Redo.class).next;Files.delete(old);}
 }
 void change(State from,State to,boolean recovery,boolean preview)throws IOException{
  // A capture only covers the area around A. Read the rest now, and take the old terrain from the work itself.
  for(String k:keys(from,to)){
   if(value(from,k)==null)from.scan.put(k,read(k));
   if(value(to,k)==null)to.scan.put(k,from.base.getOrDefault(k,value(from,k)));
  }
  if(preview){
   validate(from);validate(to);
   for(String k:keys(from,to))check(read(k).equals(value(from,k)),"Conflicto "+k);
   return;
  }
  batch=new Batch(from,to,recovery);batch.redone=redone;batch.older=older;batch.redoing=redoing;redone=null;older=null;redoing=false;
  if(!deferred)while(!batch.step(512,4000000L)){}
 }
 Plan reset(){
  check(!s.design.isEmpty(),"No hay obra activa");
  Plan p=new Plan();p.token=s.token;p.blocks=new TreeMap<>();return p;
 }
 Plan piece(String name)throws IOException{
  check(name!=null&&name.matches("[a-z][a-z0-9_]{0,19}")&&s.prev!=null,"Indicá la pieza de la última revisión");
  State prior=load(dir.resolve(s.prev+".json"),State.class);validate(prior);
  Plan p=new Plan();p.token=s.token;p.blocks=new TreeMap<>(s.design);p.parts.putAll(s.parts);
  boolean found=false;
  for(String k:keys(s,prior)){
   boolean now=name.equals(s.parts.get(k)),before=name.equals(prior.parts.get(k));
   if(!now&&!before)continue;
   check(now||!s.design.containsKey(k),"Otra pieza ocupa "+k);
   found=true;
   if(prior.design.containsKey(k)){
    p.blocks.put(k,prior.design.get(k));
    if(prior.parts.containsKey(k))p.parts.put(k,prior.parts.get(k));else p.parts.remove(k);
   }else{p.blocks.remove(k);p.parts.remove(k);}
  }
  check(found,"Pieza desconocida");return p;
 }
 public String run(String op,int[] point,float yaw,float pitch)throws IOException{
  Path pending=dir.resolve("pending");
  if(Files.exists(pending)){
   check(op.equals("recuperar"),"Operación parcial. Usá /obra recuperar");
   Tx tx=load(pending,Tx.class);change(tx.after,tx.before,true,false);return "Restaurado";
  }
  if(op.equals("a")||op.equals("b")){
   check(point!=null&&point.length==3,"Apuntá a un bloque");
   for(int i=0;i<3;i++)if(point[i]<zone[i]||point[i]>zone[i+3])
    throw new IllegalArgumentException(op.toUpperCase(Locale.ROOT)+" fuera de zona · "+"XYZ".charAt(i)+"="+point[i]+" · Permitido "+zone[i]+" a "+zone[i+3]);
  }
  if(s!=null&&s.ring!=null){
   check(!Arrays.asList("b","todo").contains(op),"El perímetro trabaja solo en aire");
   if(op.equals("a"))Ring.archive(this);
  }
  if(op.equals("a")){
   State t=marked(point,yaw,pitch);
   scan(t);if(s!=null)forget(s.token);publish(t);
  }else{
   check(s!=null,"Primero /obra a");
   State t=copy(s);
   switch(op){
    case "b":check(s.prev==null,"Hay un diseño activo. Iniciá otra selección con A");t.b=point;t.hollow=null;scan(t);publish(t);break;
    case "aire":case "todo":t.mode=op;t.wallAir=op.equals("aire");{String was=s.token;publish(t);carry(was);}break;
    case "capturar":{String was=s.token;scan(t);publish(t);carry(was);break;}
    case "ver":
     t=plan();change(s,t,false,true);
     Tx review=new Tx();review.review=uuid();review.before=s;review.after=t;save(dir.resolve("review"),review);
     int add=0,remove=0,replace=0;
     for(String k:keys(s,t)){
      String a=value(s,k),b=value(t,k);
      if(a.equals(b))continue;
      if(AIR.equals(a))add++;else if(AIR.equals(b))remove++;else replace++;
     }
     return "Agregar "+add+", retirar "+remove+", cambiar "+replace+", modo "+s.mode;
    
    case "confirmar":
     Tx approved=load(dir.resolve("review"),Tx.class);
     check(s.token.equals(approved.before.token),"Repetí /obra ver");
     change(approved.before,approved.after,false,false);break;
    case "deshacer":{
     State prior=undo();Redo r=new Redo();r.after=s;if(canRedo())r.next=s.token;
     redone=r;change(s,prior,false,false);break;
    }
    case "rehacer":{
     check(canRedo(),"No hay nada para rehacer");
     Redo r=load(redo(s.token),Redo.class);r.after.prev=s.token;
     older=r.next;redoing=true;change(s,r.after,false,false);break;
    }
    case "estado":break;
    default:throw new IllegalArgumentException("a b capturar aire todo estado ver confirmar deshacer recuperar");
   }
  }
  return "Dim "+dim+" A "+Arrays.toString(s.a)+" B "+Arrays.toString(s.b)+" "+s.mode+" bloques "+s.design.size()+" #"+s.token.substring(0,8);
 }
}
