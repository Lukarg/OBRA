package obra;

import java.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import static obra.Engine.*;

/** Isolated excavation transaction. No client-supplied world states or NBT. */
final class Excavation {
 interface Access {
  int read(int x,int y,int z);
  String name(int id);
  String tile(int x,int y,int z);
  void put(int x,int y,int z,int code,String nbt);
  Map<String,String> entities(Snapshot s);
  void remove(Map<String,String> entities,Snapshot s);
  void restore(Map<String,String> entities,Snapshot s);
 }
 static class Snapshot {
  String world,token,id,previous,packed;
  int[] a,zone;
  int dim,changes,rock;
  DigSpec spec;
  Map<Integer,String> tiles=new HashMap<>(),names=new HashMap<>();
  Map<String,String> mobs=new HashMap<>();
 }
 static class Pending {String id;boolean undo;int through;}
 final Engine e;
 final Access g;
 final Path dir,head,pending,review;
 final Snapshot s;
 final Pending journal;
 final int[] xs,zs;
 final int n,height;
 final int[] codes;
 final boolean preview,undo,recover;
 int cursor,stage;
 boolean paused;
 static boolean isJob(String op){return Arrays.asList("excTodo","excLeer","excCavar","excVolver","excRecuperar").contains(op);}
 static String head(Path p)throws IOException{return Files.exists(p)?load(p,String.class):"";}
 static Path snap(Path dir,String id){
  check(id!=null&&id.matches("[0-9a-f-]{36}"),"Sin excavación que deshacer");
  return dir.resolve(id+".json");
 }
 Excavation(Engine engine,Access access,String op,DigSpec spec,String token,String approved,String consent)throws IOException{
  e=engine;g=access;
  dir=Files.createDirectories(e.dir.resolve("excavaciones"));head=dir.resolve("head");pending=dir.resolve("pending");review=dir.resolve("review");
  check(e.s!=null&&e.s.ring==null,"Marcá A fuera del modo perímetro");
  check(!Files.exists(e.dir.resolve("pending")),"Recuperá la obra parcial primero");
  check(isJob(op)&&!"excTodo".equals(op),"Operación desconocida");
  preview=op.equals("excLeer");recover=op.equals("excRecuperar");
  check(recover==Files.exists(pending),recover?"Sin operación parcial":"Recuperá la excavación parcial");
  journal=recover?load(pending,Pending.class):new Pending();
  undo=recover?journal.undo:op.equals("excVolver");
  if(!recover)check(e.s.token.equals(token),"Cambió el sitio. Volvé a abrir el panel");
  if(preview){
   check(spec!=null&&e.s.design.isEmpty(),"Usá una marca nueva sin obra activa");
   s=new Snapshot();s.spec=spec;s.id=uuid();s.world=e.world;s.token=token;s.zone=e.zone;s.dim=e.dim;s.a=e.s.a;s.previous=head(head);
  }else{
   String id=recover?journal.id:undo?head(head):head(review);
   s=load(snap(dir,id),Snapshot.class);
   check(id.equals(s.id)&&e.world.equals(s.world)&&e.dim==s.dim&&Arrays.equals(e.zone,s.zone),"Mundo, dimensión o zona diferentes");
   if(!undo&&!recover){
    check(s.id.equals(approved)&&s.token.equals(e.s.token)&&Arrays.equals(s.a,e.s.a)&&head(head).equals(s.previous),"Revisá de nuevo la excavación");
    check(consent(s.spec).equals(consent),"Modo de borrado distinto");
   }
   if(!recover){journal.id=id;journal.undo=undo;}
  }
  State anchor=new State();anchor.a=s.a;anchor.zone=e.zone;anchor.dim=e.dim;s.spec.validate(anchor);
  height=s.spec.end(s.dim)-s.spec.start()+1;
  int size=s.spec.columns();check(size>0,"Tramo vacío. Elegí otro");
  xs=new int[size];zs=new int[size];int k=0;
  for(int x=s.spec.tx();x<Math.min(s.spec.w,s.spec.tx()+DigSpec.TILE);x++)
   for(int z=s.spec.tz();z<Math.min(s.spec.h,s.spec.tz()+DigSpec.TILE);z++)if(s.spec.contains(x,z)){
    xs[k]=s.a[0]-s.spec.w/2+x;zs[k++]=s.a[2]-s.spec.h/2+z;
   }
  n=size*height;codes=new int[n];
  if(!preview){
   for(Map.Entry<Integer,String> name:s.names.entrySet())check(name.getValue().equals(g.name(name.getKey())),"Cambió el registro de bloques");
   try(DataInputStream in=new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(s.packed))))){
    for(int i=0;i<n;i++)codes[i]=in.readUnsignedShort();
    check(in.read()==-1,"Copia de seguridad inválida");
   }
  }
 }
 static String consent(DigSpec spec){return (spec.bottom?"VOID":"NORMAL")+(spec.roof?"+TECHO":"");}
 int percent(){return (stage*n+cursor)*100/(n*(preview?1:3));}
 String status(){return (paused?"Pausa":preview?"Leyendo":stage==0?"Verificando":stage==2?"Comprobando":restoring()?"Restaurando":"Excavando")+" "+percent()+"%";}
 boolean restoring(){return undo!=recover;}
 boolean target(int i){return codes[i]!=0&&((codes[i]&4095)!=7||s.spec.bedrock(y(i),s.dim));}
 int y(int i){return s.spec.end(s.dim)-i%height;}
 int index(int at){return restoring()?n-1-at:at;}
 boolean changed(int i){return !recover||(undo?n-1-i:i)<journal.through;}
 void visit(int i){
  int x=xs[i/height],y=y(i),z=zs[i/height];
  int now=g.read(x,y,z);
  if(now<0||now>65535)throw new IllegalArgumentException("Tramo sin cargar o estado no reversible en "+x+","+y+","+z);
  if(preview){
   codes[i]=now;
   if(now==0)return;
   if(!target(i)){s.rock++;return;}
   int id=now&4095;
   if(!s.names.containsKey(id))s.names.put(id,g.name(id));
   String tag=g.tile(x,y,z);
   if(tag!=null)s.tiles.put(i,tag);
   s.changes++;return;
  }
  if(!target(i)){
   if(!recover&&stage<2&&now!=codes[i])throw new IllegalArgumentException("Cambió el terreno en "+x+","+y+","+z);
   return;
  }
  if(!changed(i))return;
  int before=restoring()?0:codes[i],after=restoring()?codes[i]:0;
  String tag=s.tiles.get(i);
  if(stage==2){
   if(now!=after)throw new IllegalArgumentException("Cambio tras editar en "+x+","+y+","+z);return;
  }
  if(recover&&now==after){
   if(after!=0&&tag!=null)check(tag.equals(g.tile(x,y,z)),"NBT modificado durante recuperación");
   return;
  }
  if(now!=before)throw new IllegalArgumentException("Conflicto en "+x+","+y+","+z);
  if(before!=0)check(Objects.equals(tag,g.tile(x,y,z)),"Cambió un inventario en "+x+","+y+","+z);
  if(stage==1){
   check((codes[i]&4095)!=7||s.spec.bedrock(y,s.dim),"Bedrock protegida");
   g.put(x,y,z,after,after==0?null:tag);
   check(g.read(x,y,z)==after,"Error al escribir en "+x+","+y+","+z);
  }
 }
 boolean work(long nanos)throws IOException{
  long start=System.nanoTime(),left=nanos;
  do{if(step(stage==1?512:4096,left))return true;left=nanos-(System.nanoTime()-start);}while(left>0&&!paused);
  return false;
 }
 boolean step(int max,long nanos)throws IOException{
  if(paused)return false;
  int end=Math.min(n,cursor+max);
  long start=System.nanoTime();
  if(stage==1&&!recover&&journal.through<end){
   journal.through=end;save(pending,journal);
  }
  do{visit(index(cursor));cursor++;}while(cursor<end&&System.nanoTime()-start<nanos);
  if(cursor<n)return false;
  if(preview){
   s.mobs=g.entities(s);
   ByteArrayOutputStream data=new ByteArrayOutputStream();
   try(DataOutputStream out=new DataOutputStream(new GZIPOutputStream(data))){for(int code:codes)out.writeShort(code);}
   s.packed=Base64.getEncoder().encodeToString(data.toByteArray());
   String old=head(review);
   save(snap(dir,s.id),s);save(review,s.id);
   if(!old.isEmpty()&&!old.equals(head(head)))Files.deleteIfExists(snap(dir,old));
   return true;
  }
  if(stage==0){
   if(!recover){
    check(undo||s.id.equals(head(review)),"Vista vencida");
    if(!undo){s.mobs=g.entities(s);save(snap(dir,s.id),s);}
    save(pending,journal);save(review,"");
   }
   if(!restoring())g.remove(s.mobs,s);
  }
  if(stage<2){stage++;cursor=0;return false;}
  if(restoring())g.restore(s.mobs,s);
  save(head,restoring()?s.previous:s.id);
  e.scan(e.s);e.publish(e.s);
  Files.delete(pending);return true;
 }
}
