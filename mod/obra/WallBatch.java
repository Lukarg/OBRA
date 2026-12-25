package obra;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import static obra.WallArchive.*;
import static obra.Engine.check;

/** Three passes over packed cells with a write-ahead cursor. All world calls are server-thread only. */
final class WallBatch {
 final Engine e;
 final WallArchive data;
 final WallArea a;
 final Frame journal;
 final boolean recovery;
 final int limit;
 boolean paused;
 int[] conflict;
 int phase,cursor,attempted,chunk=-1,budget=512;
 WallBatch(Engine engine,WallArchive record,Frame f,boolean rollback){
  e=engine;data=record;a=data.a;journal=f;recovery=rollback;
  check(e.s.token.equals(f.token)&&f.id.equals(data.h.id),"El sitio cambió");
  check(f.undo?data.h.id.equals(e.s.wall):data.h.token.equals(f.token),"Revisión reemplazada");
  limit=rollback?f.through:data.at.length;
  check(limit>=0&&limit<=data.at.length,"Progreso inválido");

 }
 int pos(int j){return recovery?limit-j-1:j;}
 int from(int j){return journal.undo^recovery?data.after(j):data.before(j);}
 int to(int j){return journal.undo^recovery?data.before(j):data.after(j);}
 int percent(){return (int)(100L*(phase*(long)limit+cursor)/Math.max(1,3*limit));}
 String status(){return (paused?"Pausa":phase==0?"Verificando":phase==2?"Comprobando":recovery||journal.undo?"Restaurando":"Construyendo")+" · "+percent()+"%";}
 void persist(int end)throws IOException{
  journal.through=end;Engine.save(e.dir.resolve(PENDING),journal);
 }
 void checkpoint(){
  if(!recovery&&phase==1&&pending(e)){
   try{persist(Math.max(cursor,attempted));}catch(IOException ignored){/* reserved range remains durable */}
  }
 }
 boolean step(long nanos)throws IOException{
  if(paused)return false;
  e.g.extend();long start=System.nanoTime();
  int max=phase==1?budget:Math.max(2048,budget*4);
  int end=Math.min(limit,cursor+max);
  if(phase==1&&!recovery&&journal.through<end)persist(Math.min(limit,cursor+2048));
  for(;cursor<end;cursor++){
   int j=pos(cursor),index=data.i(j),x=a.x(index),y=data.y(j),z=a.z(index);
   int sector=((x>>4)-(a.x>>4))+a.chunksX()*((z>>4)-(a.z>>4));
   if(sector!=chunk){e.g.release();chunk=sector;}
   int actual=e.g.packed(x,y,z),old=from(j),target=to(j);
   if(phase==0&&!recovery&&!journal.undo&&actual!=old&&data.canRefresh(j,actual)){
    boolean safe=!e.g.placed(x,y,z);
    for(int d=0;d<4;d++){
     int q=a.near(index,d);
     if(q<0){safe=false;break;}
     int side=e.g.packed(a.x(q),y,a.z(q));
     if(side<0||WallBlocks.liquid(side)){safe=false;break;}
    }
    if(safe){
     data.refresh(j,actual);data.dirty=true;old=actual;
    }
   }
   if(phase==2?actual!=target:actual!=old&&(!recovery||actual!=target)){
    conflict=new int[]{x,y,z};
    throw new IllegalArgumentException("Cambio en "+x+" "+y+" "+z+" · "+status()+" · "+
     WallBlocks.state(phase==2?target:old)+" → "+(actual<0?"protegido o sin leer":WallBlocks.state(actual)));
   }
   if(phase==1&&actual!=target){
    check(target>=0&&target<=4095&&target>>4!=7,"Bloque no restaurable");
    if(!recovery)attempted=cursor+1;
    check(e.g.write(x,y,z,target>>4,target&15),"No se pudo colocar en "+x+" "+y+" "+z);
   }
   if((cursor&15)==15&&System.nanoTime()-start>=nanos){cursor++;break;}
  }
  long spent=System.nanoTime()-start;
  if(phase==1)budget=spent>nanos?Math.max(32,budget*3/4):Math.min(2048,budget+64);
  if(cursor<limit)return false;
  if(phase==0&&data.dirty){
   Engine.save(file(e,data.h.id,".terrain"),data.delta);data.dirty=false;
  }
  if(++phase<3){cursor=0;return false;}
  if(!recovery){
   Engine.State next=Engine.load(file(e,data.h.id,journal.undo?".before":".after"),Engine.State.class);
   e.validate(next);
   // The current marker is the commit point; all other files can be reconstructed.
   next.token=journal.commit;
   Engine.save(e.dir.resolve("current"),next);e.s=next;
   check(finishCommit(e),"No se pudo cerrar el diario");
  }else{
   Files.deleteIfExists(e.dir.resolve(REVIEW));Files.deleteIfExists(e.dir.resolve(PENDING));
  }
  e.g.release();return true;
 }
}
