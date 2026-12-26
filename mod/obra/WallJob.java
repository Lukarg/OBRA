package obra;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import static obra.WallArchive.*;
import static obra.Engine.check;

/** Server controller. Workers only see immutable snapshots. Every level read/write runs in tick(). */
final class WallJob {
 static final class Survey {
  final WallPath path;
  final WallMemory memory;
  final WallBrief brief;
  final long created=System.nanoTime();
  final String world;
  Survey(Engine e,WallTerrain terrain,double[] ray)throws IOException{
   world=e.world;
   terrain.liveBasis=true;
   String prior=WallArchive.find(e);
   if(prior!=null){
    WallArchive previous=load(e,head(e,prior));
    previous.restoreBasis(terrain);
    memory=previous.h.memory;
   }else{
    Engine.State legacy=e.s;
    if(e.s.design.isEmpty()&&e.s.b!=null)legacy=legacy(e);
    terrain.legacy(legacy);memory=null;
   }
   path=new WallPath(terrain,e.s.b==null?e.s.hollow:null,memory);
   brief=new WallBrief(path,memory,e.s.token,ray);
   brief.airOnly=e.s.wallAir;
  }
  static Engine.State legacy(Engine e)throws IOException{
   // Re-identify an old wall only by its exact historical selection and owned blocks.
   List<Path> candidates=new ArrayList<>();
   try(DirectoryStream<Path> list=Files.newDirectoryStream(e.dir,"*.after")){
    for(Path file:list)candidates.add(file);
   }
   candidates.sort(Comparator.comparingLong((Path p)->p.toFile().lastModified()).reversed());
   for(Path f:candidates){
    if(Files.size(f)>64000000)continue;
    Engine.State s=Engine.load(f,Engine.State.class);
    if(s!=null&&s.parts!=null&&s.parts.containsValue("mural_pano")&&s.b!=null&&e.world.equals(s.world)
     &&s.dim==e.dim&&Arrays.equals(s.zone,e.zone)&&WallArea.of(e.s).same(WallArea.of(s)))return s;
   }
   return e.s;
  }
 }
 /** One per project folder, so two players can design at once. */
 static final Map<Path,Survey> recent=new HashMap<>();
 static void expire(){
  // The model may take 15 minutes. Leave time for sign-in and preview too.
  recent.values().removeIf(old->System.nanoTime()-old.created>TimeUnit.MINUTES.toNanos(20));
 }
 static boolean handles(Engine e,String op){
  return "wallScan".equals(op)||"wallPlan".equals(op)||
   "editar".equals(op)&&e.s!=null&&(e.s.wall!=null||e.s.hollow!=null&&e.s.design.isEmpty())||
   ("confirmar".equals(op)||"ver".equals(op))&&available(e)||
   "deshacer".equals(op)&&e.s!=null&&e.s.wall!=null||
   "recuperar".equals(op)&&pending(e);
 }
 final Engine e;
 final Wire.Data q;
 final String op;
 WallTerrain terrain;WallBatch batch;Preview reviewing;
 FutureTask<Object> future;
 String phase;
 boolean paused,cancel;
 static class Preview {
  final Head h;final String data;
  Preview(Head h,String data){this.h=h;this.data=data;}
 }
 WallJob(Engine engine,Wire.Data request)throws IOException{
  e=engine;q=request;op=q.op;
  check(e.s!=null&&e.s.ring==null,"Marcá A y B en el Taller");
  check(!Files.exists(e.dir.resolve("pending")),"Recuperá primero la obra pendiente");
  check(q.protocol==2&&q.id!=null,"Instalá Obra 2.0 en cliente y servidor");
  if(op.equals("wallScan")||op.equals("editar")){
   check(e.s.token.equals(q.anchor),"Cambió el sitio. Actualizá la selección");
   boolean manual=op.equals("editar");
   if(manual){
    check(InteriorEdit.supports(q.message)||InteriorEdit.export(q.message),"En el interior usá Formas, Archivos o una pieza con nombre");
    // A moving cursor can request several previews per second. Share the
    // immutable survey for a short burst. Confirm still re-reads each edit.
    Survey last=recent.get(e.dir);
    if(last!=null&&last.brief.interior!=null&&last.world.equals(e.world)&&last.brief.token.equals(e.s.token)&&
       System.nanoTime()-last.created<TimeUnit.SECONDS.toNanos(10)&&last.path.a.same(WallArea.of(e.s))){
     manual(last);return;
    }
   }
   recent.remove(e.dir);
   work("Localizando el borde",()->{
    WallTerrain capture=new WallTerrain(WallArea.of(e.s));
    capture.interior=q.interior||manual;
    String prior=WallArchive.find(e);
    capture.limit(prior==null?null:head(e,prior).memory,e.s.b==null?e.s.hollow:null,q.hit);
    return capture;
   });
  }else if(op.equals("wallPlan")){
   expire();final Survey survey=recent.get(e.dir);
   check(survey!=null&&q.recipe!=null&&survey.brief.ticket.equals(q.recipe.ticket)
      &&e.s.token.equals(survey.brief.token)&&e.world.equals(survey.world)&&survey.path.a.same(WallArea.of(e.s)),
      "Cambió la selección. Volvé a diseñar");
   recent.remove(e.dir);
   q.recipe.airOnly|=e.s.wallAir;
   q.recipe.validate();
   check(q.recipe.inside==null&&!"restoreAll".equals(q.recipe.action)||survey.brief.interior!=null,"Falta leer el interior del perímetro");
   if(q.recipe.inside!=null&&q.recipe.inside.edit!=null)check(InteriorEdit.named(q.recipe.inside.edit),"Usá una pieza con nombre");
   work(q.recipe.inside==null?"Componiendo y comprobando paños":"Comprobando el interior",()->preview(survey,q.recipe));
  }else if(op.equals("ver")){
   work("Recuperando vista",()->{
    Head h=review(e,null);
     reviewing=new Preview(h,Engine.load(file(e,h.id,".view"),String.class));
     return new WallBatch(e,load(e,h),new Frame(h.id,e.s.token,false),false);
   });
  }else{
   boolean undo="deshacer".equals(op),rollback="recuperar".equals(op);
   Frame f;
   if(rollback)f=Engine.load(e.dir.resolve(PENDING),Frame.class);
   else{
    check(undo||q.review!=null,"Revisá el proyecto antes de confirmar");
    String id=undo?e.s.wall:review(e,q.review).id;
    f=new Frame(id,e.s.token,undo);
   }
   work("Preparando sectores",()->new WallBatch(e,load(e,head(e,f.id)),f,rollback));
  }
 }
 void manual(Survey survey){
  if(InteriorEdit.export(q.message)){
   work("Guardando pieza",()->Diff.FILE+Diff.pack(InteriorEdit.select(survey,q.message.substring(8)).design));
   return;
  }
  WallRecipe r=new WallRecipe();r.action="inside";r.inside=new InteriorPlan();r.inside.edit=q.message;
  r.airOnly=e.s.wallAir;
  work("Preparando la pieza",()->preview(survey,r));
 }
 Preview preview(Survey survey,WallRecipe recipe)throws IOException{
  if(recipe.inside!=null&&recipe.inside.edit!=null)recipe.inside.compiled=new InteriorEdit(e,survey,recipe.inside.edit);
  WallDesign d=new WallDesign(survey.path,recipe,survey.memory,survey.brief.module);
  String str=WallView.of(d).encode();
  WallArchive record=WallArchive.save(e,d);
  Engine.save(file(e,record.h.id,".view"),str);
  return new Preview(record.h,str);
 }
 void work(String label,Callable<Object> task){
  phase=label;future=new FutureTask<>(task);
  Thread th=new Thread(future,"Obra · Sectores");th.setDaemon(true);th.start();
 }
 void stop(){
  if(future!=null)future.cancel(true);
  if(batch!=null)batch.checkpoint();
  e.g.release();
 }
 void control(String op)throws IOException{
  if(op.equals("pausar"))paused=true;
  else if(op.equals("retomar"))paused=false;
  else if(op.equals("cancelar")){
   check(!this.op.equals("recuperar"),"Recuperación en curso");paused=false;cancel=true;
  }else throw new IllegalArgumentException("Proyecto ocupado");
 }
 boolean tick(Wire.Data r)throws Exception{
  if(cancel){
   cancel=false;
   if(batch==null||batch.phase==0||!pending(e)){
    stop();r.error=true;r.message="Cancelado sin cambios";return true;
   }
   if(batch.phase==1)batch.persist(batch.cursor);
   batch=new WallBatch(e,batch.data,batch.journal,true);
  }
  if(!paused){
   if(terrain!=null&&terrain.step(e.g,Cores.budget())){
    final WallTerrain snapshot=terrain;terrain=null;
    work(snapshot.interior?"Midiendo el piso":"Siguiendo el corte de piedra",()->new Survey(e,snapshot,q.hit));
   }
   if(future!=null&&future.isDone()){
    Object result;
    try{result=future.get();}catch(ExecutionException ex){
     if(ex.getCause() instanceof IllegalArgumentException)throw (IllegalArgumentException)ex.getCause();
     throw new IOException("No se pudo leer el proyecto",ex);
    }
    future=null;
    if(result instanceof String&&InteriorEdit.export(q.message)){
     r.ghost=(String)result;r.message=q.message.substring(8);return true;
    }
    if(result instanceof Survey){
     Survey found=(Survey)result;recent.put(e.dir,found);
     if(op.equals("editar")){manual(found);r.progress=true;r.message=phase;return false;}
     r.brief=found.brief;
     r.message=r.brief.interior!=null?"Piso en Y"+r.brief.interior.floor:"Contorno de "+r.brief.length+" bloques · Y"+r.brief.top;return true;
    }
    if(result instanceof Preview){
     Preview view=(Preview)result;
     replaceDraft(e,view.h);
     r.ghost=view.data;r.review=view.h.id;r.footprint=view.h.foot;r.canReview=true;
     r.message=view.h.summary;return true;
    }
    if(result instanceof WallTerrain){terrain=(WallTerrain)result;phase="Leyendo el perímetro";}
    else batch=(WallBatch)result;
   }
   if(reviewing!=null&&batch!=null){
    check(batch.phase==0,"Revisión terminada");
    batch.work(Cores.budget(),1);
    if(batch.phase==1){
     r.ghost=reviewing.data;r.review=reviewing.h.id;r.footprint=reviewing.h.foot;r.canReview=true;
     r.message="Terreno verificado · "+reviewing.h.summary;return true;
    }
   }else if(batch!=null&&batch.work(Cores.budget(),3)){
    r.message=batch.recovery?"Operación revertida":batch.journal.undo?"Revisión deshecha":"Listo · "+batch.data.h.changed+" cambios";return true;
   }
  }
  r.progress=true;r.paused=paused;
  r.percent=batch!=null?batch.percent():terrain!=null?terrain.percent():0;
  r.message=paused?"Pausa":batch!=null?batch.status():phase+(terrain!=null?" "+r.percent+"%":"");
  return false;
 }
}
