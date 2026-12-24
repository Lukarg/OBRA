package obra;

import java.io.IOException;
import java.nio.file.*;
import static obra.Engine.*;

/** One irreversible operation. Group selected columns by chunk without storing block states. */
final class Sweep {
 interface Access {
  void enter(int cx,int cz);
  void leave();
  boolean clear(int x,int y,int z,boolean allowBedrock);
  int clean(int cx,int cz,int x0,int z0,int dim,DigSpec d);
 }
 final Engine engine;
 final Access g;
 final DigSpec d;
 final int x0,z0,height;
 final int[] columns;
 int size,index,dy,removed,entities;
 boolean paused,entered;
 Sweep(Engine e,Access access,DigSpec spec,int dim,String token,String consent)throws IOException{
  check(e.s!=null&&e.dim==dim&&e.s.token.equals(token),"Cambió el sitio. Abrí Vaciar de nuevo");
  check(e.s.ring==null&&e.s.design.isEmpty(),"Marcá A en un sitio nuevo");
  check(!Files.exists(e.dir.resolve("pending"))&&!Files.exists(e.dir.resolve("excavaciones/pending")),"Recuperá la edición pendiente");
  check(spec!=null&&Excavation.consent(spec).equals(consent),"Modo de vaciado inválido");
  engine=e;g=access;d=spec;d.validate(e.s);
  x0=e.s.a[0]-d.w/2;z0=e.s.a[2]-d.h/2;height=d.end(dim)-d.start()+1;
  columns=new int[d.w*d.h];
  for(int cz=z0>>4;cz<=(z0+d.h-1)>>4;cz++)for(int cx=x0>>4;cx<=(x0+d.w-1)>>4;cx++)
   for(int z=Math.max(0,cz*16-z0);z<Math.min(d.h,cz*16+16-z0);z++)
    for(int x=Math.max(0,cx*16-x0);x<Math.min(d.w,cx*16+16-x0);x++)
     if(d.contains(x,z))columns[size++]=(z<<9)|x;
  check(size>0,"Dibujá la superficie que querés vaciar");
  // Consume the anchor before the first write, including across reconnects.
  e.publish(e.s);
 }
 int x(){return x0+(columns[index]&511);}
 int z(){return z0+(columns[index]>>9);}
 int percent(){return (int)(100L*(index*height+dy)/(size*height));}
 void release(){if(entered){entered=false;g.leave();}}
 boolean step(long nanos){
  if(paused)return false;
  long start=System.nanoTime();
  int cx=x()>>4,cz=z()>>4;
  g.enter(cx,cz);entered=true;
  int budget=65536;
  do{
   int x=x(),z=z();
   do{
    int y=d.start()+dy;
    if(g.clear(x,y,z,d.bedrock(y,engine.dim)))removed++;
    dy++;
    if(dy<height&&(--budget<=0||(dy%32==0&&System.nanoTime()-start>=nanos)))return false;
   }while(dy<height);
   dy=0;index++;
   if(index==size||x()>>4!=cx||z()>>4!=cz){
    entities+=g.clean(cx,cz,x0,z0,engine.dim,d);
    release();return index==size;
   }
  }while(System.nanoTime()-start<nanos);
  return false;
 }
}
