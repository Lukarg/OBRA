package obra;
import io.netty.buffer.*;
import java.nio.file.*;
import java.util.*;

class WireTest {
 static Wire.Data through(Wire send,Wire recv)throws Exception{
  ByteBuf buf=Unpooled.buffer();
  try{
   send.toBytes(buf);System.out.println(send.getClass().getSimpleName()+" "+buf.readableBytes()+" bytes");
   recv.fromBytes(buf);return recv.data();
  }finally{buf.release();}
 }
 public static void main(String[] args)throws Exception{
  Path file=Paths.get(args[0]);
  Engine.State s=Engine.load(file,Engine.State.class);
  Wire.Reply reply=new Wire.Reply();reply.value.site=s;
  reply.value.id=Engine.uuid();
  Wire.Data client=through(reply,new Wire.Reply());
  if(!client.site.design.equals(s.design)||!client.site.scan.equals(s.scan)||!client.id.equals(reply.value.id))throw new AssertionError();
  Wire.Request req=new Wire.Request();req.value.plan=new Engine.Plan();
  req.value.id=Engine.uuid();req.value.op="proponer";
  req.value.plan.token=s.token;
  req.value.plan.blocks=client.site.design;
  Wire.Data back=through(req,new Wire.Request());
  if(!back.plan.blocks.equals(s.design)||!back.plan.token.equals(s.token))throw new AssertionError();
  System.out.println("PASS "+s.design.size()+" bloques / "+s.scan.size()+" celdas");
  Wire.Request max=new Wire.Request();
  max.value.op="proponer";max.value.id=Engine.uuid();max.value.plan=new Engine.Plan();max.value.plan.token=s.token;max.value.plan.blocks=new TreeMap<>();
  for(int i=0;i<65536;i++){
   String k=(29999950+i%32)+","+(i/32%32)+","+(-29999950+i/1024);
   max.value.plan.blocks.put(k,"35:"+(i%16));max.value.plan.parts.put(k,"test");
  }
  reply.value.site.design=max.value.plan.blocks;
  reply.value.site.parts=max.value.plan.parts;
  reply.value.site.scan=new TreeMap<>(max.value.plan.blocks);
  reply.value.area=new int[]{-2,0,0,5,3,2};
  reply.value.footprint=new int[]{1,1,1,3,3,2};
  Wire.Download download=new Wire.Download();
  Wire.Data full=null;
  List<Wire.Reply> chunks=Wire.replies(reply);
  try{download.accept(chunks.get(1).value);throw new AssertionError();}catch(IllegalArgumentException expected){}
  for(Wire.Reply frame:chunks)full=download.accept(through(frame,new Wire.Reply()));
  if(full==null||!full.site.parts.equals(max.value.plan.parts)||!full.site.scan.equals(max.value.plan.blocks))throw new AssertionError();
  if(!Arrays.equals(full.area,reply.value.area)||!Arrays.equals(full.footprint,reply.value.footprint))throw new AssertionError();
  System.out.println("PASS recuadros de selección y propuesta en red");
  System.out.println("PASS captura multitrama y rechazo fuera de orden");
  Wire.Upload upload=new Wire.Upload();
  List<Wire.Request> frames=Wire.frames(max);
  if(frames.size()!=128)throw new AssertionError();
  try{upload.complete(frames.get(1).value);throw new AssertionError();}catch(IllegalArgumentException expected){}
  for(int i=0;i<128;i++){
   Wire.Data d=through(frames.get(i),new Wire.Request());
   if(upload.complete(d)!=(i==127))throw new AssertionError();
   if(i==127&&(!d.plan.blocks.equals(max.value.plan.blocks)||!d.plan.parts.equals(max.value.plan.parts)))throw new AssertionError();
  }
  try{new Wire.Request().fromBytes(Unpooled.wrappedBuffer(new byte[30001]));throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("PASS 65536 y rechazo de paquete excesivo");
 }
}
