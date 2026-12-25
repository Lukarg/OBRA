package obra;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import static obra.Engine.check;
import static obra.WallBlocks.*;

/** Each accepted review is immutable. A compact binary file stores original, before,
 * proposed and owner per cell. Keys are ordered by chunk, column and elevation. */
final class WallArchive {
 static final int FORMAT=0x4f423202;
 static final String REVIEW="wall-review",PENDING="wall-pending";
 static class Head {
  String id,world,token,summary;int dim,size,count,changed,focus;
  int[] zone,foot;
  String[] banned;
  WallArea area;
  WallMemory memory;
 }
 static class Ref {String id,token; Ref(String i,String t){id=i;token=t;}}
 static class Frame {
  String id,token,commit=Engine.uuid();
  int through;
  boolean undo;
  Frame(String i,String t,boolean u){id=i;token=t;undo=u;}
 }
 static Path file(Engine e,String id,String suffix){
  check(id!=null&&id.matches("[0-9a-f-]{36}"),"Identificador de proyecto inválido");
  return e.dir.resolve("monumentos").resolve(id+suffix);
 }
 static boolean pending(Engine e){return Files.exists(e.dir.resolve(PENDING));}
 // "current" is the atomic commit point. Rebuild the two secondary indexes
 // idempotently if the server stopped between the rename and journal removal.
 static boolean finishCommit(Engine e)throws IOException{
  if(e.s==null||!pending(e))return false;
  Frame f=Engine.load(e.dir.resolve(PENDING),Frame.class);
  if(f==null||!e.s.token.equals(f.commit))return false;
  Path link=e.dir.resolve(location(e.s));
  if(e.s.wall==null||e.s.wallCount==0)Files.deleteIfExists(link);
  else Engine.save(link,new Ref(e.s.wall,e.s.token));
  Engine.save(e.box.resolve("site.json"),e.s);
  Files.deleteIfExists(e.dir.resolve(REVIEW));
  Files.deleteIfExists(e.dir.resolve(PENDING));
  return true;
 }
 static Head head(Engine e,String id)throws IOException{return head(e,id,e.s);}
 static Head head(Engine e,String id,Engine.State selection)throws IOException{
  Head h=Engine.load(file(e,id,".json"),Head.class);
  check(h!=null&&id.equals(h.id)&&e.world.equals(h.world)&&e.dim==h.dim&&Arrays.equals(e.zone,h.zone)
    &&h.area.same(WallArea.of(selection)),"Cambió el mundo, zona o perímetro");
  return h;
 }
 static Head review(Engine e,String id)throws IOException{
  Ref r=Engine.load(e.dir.resolve(REVIEW),Ref.class);
  check(r.token.equals(e.s.token)&&(id==null||r.id.equals(id)),"La propuesta venció. Diseñá de nuevo");
  Head h=head(e,r.id);check(e.s.token.equals(h.token),"La captura venció");return h;
 }
 static String visible(Engine e){
  if(e.s==null||pending(e)||!Files.isRegularFile(e.dir.resolve(REVIEW)))return null;
  try{
   Ref r=Engine.load(e.dir.resolve(REVIEW),Ref.class);
   return r.token.equals(e.s.token)?r.id:null;
  }catch(Exception ex){return null;}
 }
 static boolean available(Engine e){return visible(e)!=null;}
 final Head h;
 final int[] at,values,source,goal;
 final WallArea a;
 WallFoliage.Snapshot foliage;
 WallArchive(Head h){
  this.h=h;a=h.area;
  check(h.size>=0&&h.size<=12000000,"Archivo de sectores excesivo");
  at=new int[h.size];values=new int[h.size];source=new int[h.size];goal=new int[h.size];
 }
 int before(int j){return values[j]>>>16;}
 int after(int j){return values[j]&65535;}
 int i(int j){return at[j]>>>8;}
 int y(int j){return at[j]&255;}
 static WallArchive save(Engine e,WallDesign d)throws IOException{
  check(d.changed>0,"Esta propuesta es igual a lo instalado");
  Files.createDirectories(e.dir.resolve("monumentos"));
  Head h=new Head();h.id=Engine.uuid();h.world=e.world;h.zone=e.zone.clone();h.dim=e.dim;
  h.token=e.s.token;h.area=d.a;h.memory=d.next;h.foot=d.bounds;h.focus=d.focus;
  h.count=d.out.size;h.summary=d.summary();h.changed=d.changed;h.banned=d.request.ban;
  WallArea a=h.area;WallCells old=d.t.previous,goal=d.out;
  h.size=old.size;
  goal.visit((i,y,v)->{if(old.get(i,y)==0)h.size++;});
  WallArchive record=new WallArchive(h);
  int n=0;
  for(int chunk=0;chunk<a.chunks();chunk++)for(int k=0;k<256;k++){
   int i=a.index(chunk,k);
   if(i<0||old.cells[i]==null&&goal.cells[i]==null)continue;
   int end=Math.max(old.end(i),goal.end(i));
   for(int y=Math.min(old.first(i),goal.first(i));y<end;y++){
    int v=goal.get(i,y),prev=old.get(i,y);
    if(v==0&&prev==0)continue;
    int from=d.t.raw(i,y),to=(v==0?d.t.base(i,y):value(v));
    check(from>=0&&to>=0&&d.t.base(i,y)>=0,"Historial incompleto");
    record.at[n]=(i<<8)|y;record.values[n]=(from<<16)|to;
    record.source[n]=d.t.base(i,y);record.goal[n]=v;n++;
   }
  }
  check(n==h.size,"Recuento de sectores incorrecto");
  Engine.save(file(e,h.id,".before"),e.s);
  Engine.State next=e.marked(e.s.a,e.s.yaw,e.s.pitch);
  next.b=e.s.b;next.mode=e.s.mode;next.hollow=e.s.hollow;
  next.wallAir=e.s.wallAir;next.wall=h.id;next.wallCount=h.count;next.wallFoot=d.bounds;
  if(d.next!=null)next.wallPieces=new TreeSet<>(d.next.pieces.values()).toArray(new String[0]);
  next.token=Engine.uuid();Engine.save(file(e,h.id,".after"),next);
  Path dst=file(e,h.id,".bin");
  try(FileOutputStream stream=new FileOutputStream(dst.toFile());
      DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(stream,65536)))){
   out.writeInt(FORMAT);out.writeInt(n);
   for(int j=0;j<n;j++){
    out.writeInt(record.at[j]);out.writeInt(record.values[j]);
    out.writeShort(record.source[j]);out.writeInt(record.goal[j]);
   }
   out.close();
  }
  try(java.nio.channels.FileChannel channel=java.nio.channels.FileChannel.open(dst,StandardOpenOption.WRITE)){channel.force(true);}
  Engine.save(file(e,h.id,".json"),h);
  return record;
 }
 static WallArchive load(Engine e,Head h)throws IOException{
  WallArchive b=new WallArchive(h);
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file(e,h.id,".bin")),65536)))){
   check(in.readInt()==FORMAT&&in.readInt()==h.size,"Formato de sectores inválido");
   for(int j=0;j<h.size;j++){
    b.at[j]=in.readInt();b.values[j]=in.readInt();b.source[j]=in.readUnsignedShort();b.goal[j]=in.readInt();
    check(b.i(j)<b.a.n()&&b.y(j)>=b.a.lo&&b.y(j)<=b.a.hi&&b.before(j)<=4095&&b.after(j)<=4095&&b.source[j]<=4095,"Datos de sector inválidos");
   }
   check(in.read()==-1,"Archivo incompleto");
  }
  Path delta=file(e,h.id,".terrain");
  if(Files.exists(delta)){
   TerrainDelta patch=Engine.load(delta,TerrainDelta.class);
   check(h.id.equals(patch.id),"Corrección de otra revisión");
   for(Map.Entry<Integer,Integer> change:patch.states.entrySet()){
    int j=change.getKey(),actual=change.getValue();
    check(j>=0&&j<h.size&&b.canRefresh(j,actual),"Corrección incompatible");
    if(id(b.before(j))==175&&actual==0){
     int pair=b.pair(j,true);
     check(pair>=0&&Integer.valueOf(0).equals(patch.states.get(pair)),"Falta media planta en el registro");
    }
   }
   // Check pairs against the unmodified archive, then apply both halves.
   for(Map.Entry<Integer,Integer> change:patch.states.entrySet())b.refresh(change.getKey(),change.getValue());
  }
  b.foliage=WallFoliage.load(file(e,h.id,WallFoliage.EXT),h.id);
  return b;
 }
 // Sparse, atomically replaced before the first journal reservation. Reopening
 // a proposal, recovering and undoing must all use the same pre-write state.
 static final class TerrainDelta {
  String id;
  Map<Integer,Integer> states=new TreeMap<>();
 }
 final TerrainDelta delta=new TerrainDelta();
 boolean dirty;
 int pair(int j,boolean beforeSide){
  int state=beforeSide?before(j):after(j);
  int d=(state&8)==0?1:-1,other=j+d;
  if(other<0||other>=at.length||i(j)!=i(other)||y(j)+d!=y(other))return -1;
  int mate=beforeSide?before(other):after(other);
  return id(state)==175&&id(mate)==175&&((state^mate)&8)!=0?other:-1;
 }
 // before = source terrain or a previously installed surface. after = natural
 // grade or restored terrain. Never waive a check on an architectural block.
 boolean naturalTick(int j,boolean beforeSide,int live){
  int old=beforeSide?before(j):after(j);
  if(live<0||live>4095||old==live)return false;
  if(beforeSide){
   if(old!=source[j]&&!soil(old)&&old!=0&&!regrowth(old))return false;
  }else if(owner(goal[j])!=0)return false;
  if(old==0){
   // Re-growth only in an existing exterior cut, never a new air-only placement.
   return source[j]!=0&&owner(goal[j])==0&&regrowth(live);
  }
  if(id(old)==175){
   // The high half can lose its facing or disappear when the low half is removed.
   // Both positions must belong to the same authorized edit.
   return pair(j,beforeSide)>=0&&(live==0||(old&8)!=0&&(old^live)<4);
  }
  return tick(old,live);
 }
 boolean canRefresh(int j,int live){
  int old=before(j);
  if(goal[j]==0||source[j]!=old||live<0||live>4095)return false;
  if(old==live)return true; // a second preflight may have observed the original state
  return (old!=after(j)||delta.states.containsKey(j))&&naturalTick(j,true,live);
 }
 void refresh(int j,int live){
  delta.id=h.id;delta.states.put(j,live);values[j]=(live<<16)|after(j);source[j]=live;
 }
 void restoreBasis(WallTerrain t){
  for(int j=0;j<h.size;j++)if(goal[j]!=0)t.prior(i(j),y(j),source[j],after(j),owner(goal[j]));
 }
 static String location(Engine.State s){
  return "zona-"+s.dim+"-"+Arrays.toString(WallArea.of(s).bounds()).replaceAll("[^0-9-]+","_")+".ref";
 }
 static boolean attach(Engine e,Engine.State selection)throws IOException{
  if(selection.a==null||selection.b==null||selection.ring!=null||selection.wall!=null||!selection.design.isEmpty())return false;
  int width=Math.abs(selection.b[0]-selection.a[0])+1,length=Math.abs(selection.b[2]-selection.a[2])+1;
  if(width<8||length<8||width>512||length>512||e.zone[4]-e.zone[1]<9)return false;
  Path link=e.dir.resolve(location(selection));
  if(!Files.isRegularFile(link,LinkOption.NOFOLLOW_LINKS))return false;
  Ref ref=Engine.load(link,Ref.class);
  Head h=head(e,ref.id,selection);
  Engine.State applied=Engine.load(file(e,h.id,".after"),Engine.State.class);e.validate(applied);
  check(h.id.equals(applied.wall)&&h.count>0,"Revisión archivada no disponible");
  selection.wall=h.id;selection.wallCount=h.count;selection.wallFoot=h.foot;
  selection.wallPieces=applied.wallPieces;
  selection.wallAir=selection.wallAir||applied.wallAir;
  selection.scan.clear();selection.columns=null;selection.low=null;
  return true;
 }
 // Replaced drafts are not part of the undo chain. Only the uncommitted
 // record tied to this exact selection may be removed.
 static void replaceDraft(Engine e,Head incoming)throws IOException{
  String old=visible(e);
  if(incoming==null)Files.deleteIfExists(e.dir.resolve(REVIEW));
  else Engine.save(e.dir.resolve(REVIEW),new Ref(incoming.id,e.s.token));
  if(old==null||old.equals(e.s.wall)||incoming!=null&&old.equals(incoming.id))return;
  try{
   Head prior=head(e,old);
   if(!prior.token.equals(e.s.token)||pending(e))return;
   for(String ext:new String[]{WallFoliage.EXT,".terrain",".view",".before",".after",".bin",".json"})Files.deleteIfExists(file(e,old,ext));
  }catch(IOException|IllegalArgumentException ignored){/* keep unreadable history intact */}
 }
 static String find(Engine e)throws IOException{
  if(e.s.wall!=null)return e.s.wall;
  if(!e.s.design.isEmpty())return null;
  Path link=e.dir.resolve(location(e.s));
  if(!Files.isRegularFile(link))return null;
  Ref ref=Engine.load(link,Ref.class);
  head(e,ref.id);return ref.id;
 }
}
