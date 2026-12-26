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
 int refreshed,tolerated,settled;
 WallFoliage foliage;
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
 boolean safeTick(int j,int x,int y,int z){
  if(e.g.placed(x,y,z))return false;
  // A new water or lava boundary must still block an exterior cut.
  if(data.goal[j]==WallBlocks.packed(0,0)){
   for(int d=0;d<4;d++){
    int q=a.near(data.i(j),d);
    if(q<0)return false;
    int side=e.g.packed(a.x(q),y,a.z(q));
    if(side<0||WallBlocks.liquid(side))return false;
   }
  }
  return true;
 }
 // Snapshot changes only in the preflight. Once writes start, preserve that
 // exact snapshot for undo: cutting one log can mark dozens of later leaves.
 boolean acceptTick(int j,int x,int y,int z,int actual){
  boolean forward=!(journal.undo^recovery);
  boolean source=phase!=2&&data.naturalTick(j,forward,actual);
  boolean dest=(phase==2||recovery)&&data.naturalTick(j,!forward,actual);
  if(!(source||dest)||!safeTick(j,x,y,z))return false;
  if(phase==0&&!recovery&&!journal.undo&&data.canRefresh(j,actual)){
   if(WallBlocks.id(data.before(j))==175&&actual==0){
    int mate=data.pair(j,true);
    if(mate<0||!data.canRefresh(mate,0)||!safeTick(mate,x,data.y(mate),z)||
       e.g.packed(x,data.y(mate),z)!=0)return false;
    data.refresh(mate,0);refreshed++;
   }
   data.refresh(j,actual);data.dirty=true;refreshed++;
  }else tolerated++;
  return true;
 }
 /** As many reserved groups as fit in the tick. Stops when that phase begins. */
 boolean work(long nanos,int until)throws IOException{
  long start=System.nanoTime(),left=nanos;
  do{if(step(left))return true;left=nanos-(System.nanoTime()-start);}while(left>0&&!paused&&phase<until);
  return false;
 }
 boolean step(long nanos)throws IOException{
  if(paused)return false;
  e.g.extend();long start=System.nanoTime();
  int max=phase==1?budget:Math.max(2048,budget*4);
  int end=Math.min(limit,cursor+max);
  if(phase==1&&!recovery&&journal.through<end)persist(Math.min(limit,cursor+2048));
  for(;cursor<end;cursor++){
   int j=pos(cursor);
   // Prior revisions are in the archive for ownership, not in the write set.
   if(data.before(j)==data.after(j))continue;
   int index=data.i(j),x=a.x(index),y=data.y(j),z=a.z(index);
   int sector=((x>>4)-(a.x>>4))+a.chunksX()*((z>>4)-(a.z>>4));
   if(sector!=chunk){e.g.release();chunk=sector;}
   int actual=e.g.packed(x,y,z),old=from(j),target=to(j);
   boolean mismatch=phase==2?actual!=target:actual!=old&&(!recovery||actual!=target);
   if(mismatch&&!acceptTick(j,x,y,z,actual)){
    conflict=new int[]{x,y,z};
    throw new IllegalArgumentException("Cambio en "+x+" "+y+" "+z+" · "+status()+" · "+
     WallBlocks.state(phase==2?target:old)+" → "+(actual<0?"protegido o sin leer":WallBlocks.state(actual)));
   }
   if(phase==0&&data.source[j]==data.before(j)){
    int tree=data.before(j);
    if(WallBlocks.lumber(tree)||WallBlocks.id(tree)==18||WallBlocks.id(tree)==161){
     if(foliage==null)foliage=new WallFoliage(a);
     foliage.include(index,y,tree);
    }
   }
   // Phase 2 can settle a restored leaf or surface disturbed by later writes.
   // Never expand the reviewed write set to unchanged cells of earlier modules.
   if(phase!=0&&actual!=target&&old!=target){
    check(target>=0&&target<=4095&&target>>4!=7,"Bloque no restaurable");
    if(!recovery&&phase==1)attempted=cursor+1;
    check(e.g.write(x,y,z,target>>4,target&15),"No se pudo colocar en "+x+" "+y+" "+z);
    if(phase==2){
     check(e.g.packed(x,y,z)==target,"No se pudo estabilizar en "+x+" "+y+" "+z);
     settled++;
    }
   }
   if((cursor&15)==15&&System.nanoTime()-start>=nanos){cursor++;break;}
  }
  long spent=System.nanoTime()-start;
  if(phase==1)budget=spent>nanos?Math.max(32,budget*3/4):Math.min(2048,budget+64);
  if(cursor<limit)return false;
  if(phase==0&&data.dirty){
   Engine.save(file(e,data.h.id,".terrain"),data.delta);data.dirty=false;
  }
  if(foliage!=null){
   if(phase==0&&!recovery&&!journal.undo&&!foliage.capture(e,data,start,nanos))return false;
   if(phase==2&&(journal.undo^recovery)&&!foliage.restore(e,data.foliage,start,nanos))return false;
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
