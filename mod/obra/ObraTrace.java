package obra;


/** Fixed vocabulary and numbers only. Never log packets, model output, player names or paths. */
final class ObraTrace {
 private static void write(String message){System.out.println("[OBRA2] "+message);}
 static void loaded(){write("event=ready version="+Obra.VERSION+" protocol=2");}
 static void failure(String where,Throwable cause){
  int line=-1;String file="";
  for(StackTraceElement f:cause.getStackTrace())if(f.getClassName().startsWith("obra.")&&!f.getMethodName().equals("check")){line=f.getLineNumber();file=f.getFileName();break;}
  write("event=error stage="+where+" class="+cause.getClass().getSimpleName()+" line="+file+":"+line);
 }
 static void agent(int exit,int code,boolean recovered,boolean expired){
  write("event=agent exit="+exit+" code="+code+" recovered="+recovered+" timeout="+expired);
 }
 static void bridge(int code,boolean local,boolean fallback,long ms){
  write("event=bridge exit="+code+" local="+local+" fallback="+fallback+" ms="+ms);
 }
 static void finished(WallJob j,Wire.Data r,long start,int ticks){
  String stats="";
  if(r.brief!=null){
   WallBrief b=r.brief;
   stats=" columns="+b.scanned+" total="+b.total+" unknown="+b.unknown+" edges="+b.length+" panels="+b.panels;
  }else if(r.ghost!=null)stats=" view_chars="+r.ghost.length();
  else if(j.batch!=null)stats=" changes="+j.batch.data.h.changed+" reverted="+j.batch.recovery+
     " refreshed="+j.batch.refreshed+" natural="+j.batch.tolerated+" settled="+j.batch.settled+
     " leaf_flags="+(j.batch.foliage==null?0:j.batch.foliage.restored);
  write("event=wall op="+j.op+" dim="+j.e.dim+" ticks="+ticks+" ms="+((System.nanoTime()-start)/1000000L)+
    " result="+(r.error?"cancel":"ok")+stats);
 }
}
