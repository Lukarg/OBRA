package obra;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.*;

/** One irreversible operation. Whole chunks at a time, several at once, and the light when everything is open. */
final class Sweep {
 /** What one chunk loses. Bit x of rows[z] marks a column. */
 static final class Part {
  final int cx,cz;final int[] rows=new int[16];Object chunk;int removed;
  Part(int x,int z){cx=x;cz=z;}
  boolean has(int x,int z){return (rows[z&15]>>(x&15)&1)!=0;}
 }
 interface Open {boolean at(int x,int z);}
 interface Access {
  /** Server thread. Loads the chunk and takes out what cannot be emptied from another one. */
  void enter(Part p,Sweep s);
  /** Any thread, one chunk each, while the server waits. */
  int clear(Part p,Sweep s);
  /** Server thread. Entities, players and memory. Returns the entities removed. */
  int leave(Part p,Sweep s);
  /** Server thread. Light on the walls and the floor of the hole. */
  void light(Part p,Sweep s,Open cleared);
  /** Server thread. Once, when there is no more light to spread. */
  void finish();
 }
 final Engine engine;
 final Access g;
 final DigSpec d;
 final int x0,z0,low,high;
 final List<Part> parts=new ArrayList<>();
 private final Map<Long,Integer> order=new HashMap<>();
 int index,lit,removed,entities;
 boolean paused;
 Sweep(Engine e,Access access,DigSpec spec,int dim,String token,String consent)throws IOException{
  check(e.s!=null&&e.dim==dim&&e.s.token.equals(token),"Cambió el sitio. Abrí Vaciar de nuevo");
  check(e.s.ring==null&&e.s.design.isEmpty(),"Marcá A en un sitio nuevo");
  check(!Files.exists(e.dir.resolve("pending"))&&!Files.exists(e.dir.resolve("excavaciones/pending")),"Recuperá la edición pendiente");
  check(spec!=null&&Excavation.consent(spec).equals(consent),"Modo de vaciado inválido");
  engine=e;g=access;d=spec;d.validate(e.s);
  x0=e.s.a[0]-d.w/2;z0=e.s.a[2]-d.h/2;low=d.start();high=d.end(dim);
  for(int cz=z0>>4;cz<=(z0+d.h-1)>>4;cz++)for(int cx=x0>>4;cx<=(x0+d.w-1)>>4;cx++){
   Part p=new Part(cx,cz);boolean any=false;
   for(int z=0;z<16;z++)for(int x=0;x<16;x++)if(d.contains(cx*16+x-x0,cz*16+z-z0)){p.rows[z]|=1<<x;any=true;}
   if(any){order.put(name(cx,cz),parts.size());parts.add(p);}
  }
  check(!parts.isEmpty(),"Dibujá la superficie que querés vaciar");
  // Consume the anchor before the first write, including across reconnects.
  e.publish(e.s);
 }
 private static long name(int cx,int cz){return (long)cx<<32|cz&0xffffffffL;}
 boolean cleared(int x,int z){
  Integer i=order.get(name(x>>4,z>>4));return i!=null&&i<index&&parts.get(i).has(x,z);
 }
 /** Whatever is open already gets its light. The rest stays as it was. */
 void stop(){while(parts.size()>index)parts.remove(parts.size()-1);paused=false;}
 /** The player left or something failed. Nothing already open can stay half written. */
 void close(){
  try{
   for(;index<parts.size()&&parts.get(index).chunk!=null;index++)g.leave(parts.get(index),this);
   stop();while(lit<parts.size())g.light(parts.get(lit++),this,this::cleared);
   g.finish();
  }catch(RuntimeException ex){ObraTrace.failure("sweep",ex);}
 }
 int percent(){
  // Opening is nearly all of the work.
  return parts.isEmpty()?100:(int)((95L*index+5L*lit)/parts.size());
 }
 boolean step(long nanos){
  if(paused)return false;
  long start=System.nanoTime();
  while(index<parts.size()){
   // Reading land from the disk is what varies, so it decides how many go together.
   int first=index,last=first;
   do g.enter(parts.get(last++),this);
   while(last<parts.size()&&last-first<2*Cores.COUNT&&System.nanoTime()-start<nanos/2);
   Cores.each(last-first,i->{Part p=parts.get(first+i);p.removed=g.clear(p,this);});
   for(;index<last;index++){Part p=parts.get(index);removed+=p.removed;entities+=g.leave(p,this);}
   if(System.nanoTime()-start>=nanos)return false;
  }
  while(lit<parts.size()){
   g.light(parts.get(lit++),this,this::cleared);
   if(lit<parts.size()&&System.nanoTime()-start>=nanos)return false;
  }
  g.finish();return true;
 }
}
