package obra;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

public abstract class Wire implements IMessage {
 static class Data {
  int protocol=2;
  boolean wall,wallAir,excavated,largeOnly,partial,interior;
  String visible;
  WallBrief brief;
  WallRecipe recipe;
  String ghost;
  double[] hit;
  DigSpec dig;
  String anchor,digReview,digConsent;
  int digTiles,digMobs,digRock,digChanges;
  boolean digPending,canDigUndo;
  String id,op,review,message,mode;
  int[] a,b,area,footprint,ring,conflict,changes;int height;
  boolean[] built;boolean error,canReview,progress,paused;
  /** The client can draw a Diff in the world. */
  boolean shape,canUndo,canRedo;
  int dim,count,index,total,percent;String[] pieces;
  Engine.State site;
  Engine.Plan plan;
 }
 Data value=new Data();
 byte[] compressed;
 public static class Request extends Wire {}
 public static class Reply extends Wire {}
 static List<Request> frames(Request original){
  Data in=original.value;
  if(in.plan==null||in.plan.blocks.size()<=512)return Collections.singletonList(original);
  Engine.check(in.plan.blocks.size()<=Engine.MAX,"Plan excesivo");
  List<Request> frames=new ArrayList<>();
  Data q=null;
  for(Map.Entry<String,String> e:in.plan.blocks.entrySet()){
   if(q==null||q.plan.blocks.size()==512){
    Request frame=new Request();q=frame.value;q.id=in.id;q.op=in.op;q.dim=in.dim;q.anchor=in.anchor;q.shape=in.shape;
    q.total=(in.plan.blocks.size()+511)/512;q.index=frames.size();frames.add(frame);
    q.plan=new Engine.Plan();q.plan.token=in.plan.token;q.plan.blocks=new TreeMap<>();
   }
   q.plan.blocks.put(e.getKey(),e.getValue());
   String part=in.plan.parts.get(e.getKey());if(part!=null)q.plan.parts.put(e.getKey(),part);
  }
  return frames;
 }
 // Split large captures before compression; each slice only holds bounded map entries.
 static List<Reply> replies(Reply original){
  if(original.value.ghost!=null&&original.value.ghost.length()>180000){
   String src=original.value.ghost;
   int count=(src.length()+179999)/180000;
   List<Reply> pages=new ArrayList<>();
   for(int j=0;j<count;j++){
    Reply page=j==0?original:new Reply();
    Data d=page.value;d.id=original.value.id;d.review=original.value.review;d.total=count;d.index=j;
    d.ghost=src.substring(j*180000,Math.min(src.length(),(j+1)*180000));pages.add(page);
   }
   return pages;
  }
  Engine.State s=original.value.site;
  if(s==null)return Collections.singletonList(original);
  List<Reply> out=new ArrayList<>();
  Reply frame=null;
  if(s.columns!=null){
   for(Map.Entry<String,String> col:s.columns.entrySet()){
    if(frame==null||frame.value.site.columns.size()==600){
     frame=new Reply();out.add(frame);Data d=frame.value;d.id=original.value.id;d.index=out.size()-1;
     Engine.State t=d.site=new Engine.State();
     t.a=s.a;t.b=s.b;t.dim=s.dim;t.zone=s.zone;t.yaw=s.yaw;t.pitch=s.pitch;
     t.token=s.token;t.prev=s.prev;t.mode=s.mode;t.world=s.world;t.low=s.low;t.columns=new TreeMap<>();
     d.anchor=s.token;d.area=original.value.area;d.footprint=original.value.footprint;d.pieces=original.value.pieces;
     d.a=s.a;d.b=s.b;d.dim=s.dim;d.mode=s.mode;d.count=s.design.size();
    }
    frame.value.site.columns.put(col.getKey(),col.getValue());
   }
   frame=null;
  }
  for(Map.Entry<String,String> e:s.scan.entrySet()){
   if(frame==null||frame.value.site.scan.size()==6000){
    frame=new Reply();out.add(frame);
    Data d=frame.value;d.id=original.value.id;d.index=out.size()-1;
    Engine.State t=d.site=new Engine.State();
    t.a=s.a;t.b=s.b;t.dim=s.dim;t.zone=s.zone;t.yaw=s.yaw;t.pitch=s.pitch;
    t.token=s.token;t.prev=s.prev;t.mode=s.mode;t.world=s.world;
    d.anchor=s.token;d.canDigUndo=original.value.canDigUndo;
    d.area=original.value.area;d.footprint=original.value.footprint;d.pieces=original.value.pieces;
    d.a=s.a;d.b=s.b;d.dim=s.dim;d.mode=s.mode;d.count=s.design.size();
   }
   Engine.State t=frame.value.site;
   String k=e.getKey();t.scan.put(k,e.getValue());
   if(s.design.containsKey(k))t.design.put(k,s.design.get(k));
   if(s.parts.containsKey(k))t.parts.put(k,s.parts.get(k));
   if(s.base.containsKey(k))t.base.put(k,s.base.get(k));
  }
  for(Reply f:out)f.value.total=out.size();
  return out;
 }
 static class Download {
  Data start;int next;StringBuilder ghost;
  Data accept(Data d){
   if(d.total==0)return d;
   if(d.ghost!=null){
    if(d.index==0){start=d;next=0;ghost=new StringBuilder();}
    Engine.check(start!=null&&ghost!=null&&d.total>1&&d.total<=89&&start.total==d.total&&
      start.id.equals(d.id)&&start.review!=null&&start.review.equals(d.review)&&d.index==next++
      &&d.ghost.length()<=180000&&ghost.length()+d.ghost.length()<=WallView.MAX,"Vista incompleta");
    ghost.append(d.ghost);
    if(next<d.total)return null;
    Data result=start;result.ghost=ghost.toString();ghost=null;start=null;return result;
   }
   if(d.index==0){start=d;next=0;}
   Engine.check(start!=null&&d.total>0&&d.total<=168&&start.total==d.total&&start.id.equals(d.id)&&
    d.index==next++&&start.site.token.equals(d.site.token)&&d.site.scan.size()<=6000,"Captura incompleta");
   if(d.index>0){
    Engine.State t=start.site;
    if(d.site.columns!=null){
     Engine.check(t.columns!=null&&d.site.columns.size()<=600&&t.columns.size()+d.site.columns.size()<=72000,"Columnas inválidas");
     t.columns.putAll(d.site.columns);
    }
    t.scan.putAll(d.site.scan);t.base.putAll(d.site.base);
    t.design.putAll(d.site.design);t.parts.putAll(d.site.parts);
   }
   if(next!=d.total)return null;
   Data result=start;start=null;return result;
  }
 }
 static class Upload {
  private int next,total;
  private String id;
  private Engine.Plan combined;
  private long deadline;
  boolean complete(Data d){
   if(d.total==0)return true;
   Engine.check(("proponer".equals(d.op)||"cargar".equals(d.op))&&d.total>=2&&d.total<=256&&d.plan!=null&&!d.plan.undo&&
    d.plan.blocks!=null&&d.plan.blocks.size()<=512&&d.plan.parts!=null&&d.plan.parts.size()<=512,"Fragmento inválido");
   if(d.index==0){
    combined=new Engine.Plan();combined.blocks=new TreeMap<>();combined.token=d.plan.token;
    next=0;total=d.total;id=d.id;deadline=System.nanoTime()+45000000000L;
   }
   Engine.check(combined!=null&&System.nanoTime()<deadline&&id.equals(d.id)&&next==d.index&&
     total==d.total&&Objects.equals(combined.token,d.plan.token),"Secuencia inválida");
   combined.blocks.putAll(d.plan.blocks);combined.parts.putAll(d.plan.parts);
   if(++next!=total)return false;
   d.plan=combined;combined=null;return true;
  }
 }
 private int cap(){return this instanceof Request?30000:950000;}
 public void toBytes(ByteBuf buf){
  try{
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   try(GZIPOutputStream gz=new GZIPOutputStream(out)){
    gz.write(Engine.G.toJson(value).getBytes("UTF-8"));
   }
   Engine.check(out.size()<=cap(),"Paquete demasiado grande");
   buf.writeBytes(out.toByteArray());
  }catch(IOException e){throw new IllegalArgumentException(e);}
 }
 public void fromBytes(ByteBuf buf){
  Engine.check(buf.readableBytes()<=cap(),"Paquete inválido");
  compressed=new byte[buf.readableBytes()];buf.readBytes(compressed);
 }
 Data data()throws IOException{
  int limit=this instanceof Request?262144:24000000;
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  try(GZIPInputStream gz=new GZIPInputStream(new ByteArrayInputStream(compressed))){
   byte[] buf=new byte[8192];int n;
   while((n=gz.read(buf))!=-1){
    Engine.check(out.size()+n<=limit,"Datos excesivos");out.write(buf,0,n);
   }
  }
  return Engine.G.fromJson(out.toString("UTF-8"),Data.class);
 }
}
