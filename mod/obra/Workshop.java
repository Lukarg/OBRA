package obra;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Production client controller. Only the desktop adapter needs Minecraft's display and input APIs. */
abstract class Workshop extends Obra.Proxy {
 abstract void clientThread(Runnable r);
 abstract Object connection();
 abstract void note(String message);
 abstract void save();
 abstract void profile(boolean login);
 abstract boolean hasGhost();
 abstract void clearGhost();
 abstract void drawGhost(WallView view);
 abstract void drawShape(int[][] cells);
 abstract void clearText();
 boolean running;
 static final Path ROOT=Paths.get(System.getProperty("user.home"),".local","share","obra2");
 boolean showDig,axe;
 Wand queuedB;
 DigSpec dig=new DigSpec();
 int dimension;
 Wire.Data site=new Wire.Data();
 Object session;
 DesignTask task;
 boolean resuming;
 final Palette palette=new Palette();
 final String[] labels={"Calidad","Detalle","Máximo","Desniveles","Al editar","Ver el lugar","Revisar","Estilo","Recuadro"};
 final String[] tags={"quality","detail","budget","terrain","revision","vision","critique","style","box"};
 final String[][] choices={{"Rápida","Equilibrada","Máxima"},{"Básico","Detallado","Avanzado"},
   {"512","2048","8192","32768","65536","131072"},{"Adaptar","Nivelar","Ignorar"},{"Parcial","Completa"},{"No enviar","Automática"},{"No","Sí"},{"Auto","Bosque","Gótico","Moderno","Desierto","Marino","Oriental","Industrial","Libre"},{"Visible","Oculto"}};
 /** What the player reads. The values above go to the bridge and to the saved settings, so they never change. */
 final String[][] titles={choices[0],choices[1],choices[2],{"Rellenar","Aplanar","Nada"},{"Sólo lo pedido","Rehacer todo"},{"No","Sí"},choices[6]};
 /** Last plan the panel opened by itself. */
 String shown;
 final int[] selected={1,1,1,0,0,0,0,0,0};
 Map<String,Object> options(){
  Map<String,Object> opts=new HashMap<>();
  for(int i=0;i<5;i++){
   String val=choices[i][selected[i]].toLowerCase(Locale.ROOT).replace('á','a');
   if(i==2)opts.put(tags[i],Integer.parseInt(val));else opts.put(tags[i],val);
  }
  opts.put("style",choices[7][selected[7]].toLowerCase(Locale.ROOT).replace('ó','o'));
  opts.put("critique",selected[6]==1);palette.options(opts);return opts;
 }
 String model="",text="",info="Abrí una selección con A",phase="",pending,op,review,request;
 long since,expiry,visible,lastProfile;
 long now(){return System.currentTimeMillis();}
 ReviewContext draft;
 String rendering,deferred;
 void invalidateDraft(){
  if(review==null)return;
  clearGhost();preview=null;review=null;rendering=null;draft=null;usage="";analysis="";
  note("Pedido modificado · Volvé a diseñar");
 }
 void checkDraft(){
  if(review!=null&&draft!=null&&!draft.matches(text,options()))invalidateDraft();
 }
 double[] look;
 String usage="";
 BuildPermit permit;
 boolean wallRequest;
 WallBrief wallBrief;
 Wire.Download download=new Wire.Download();
 String preview,piece;boolean fallback;String reason="";
 int percent;
 boolean paused;
 boolean editing(){return pending!=null&&(Excavation.isJob(op)||"confirmar".equals(op)||"deshacer".equals(op)||"rehacer".equals(op)||"recuperar".equals(op)||"comando".equals(op));}
 void control(String action){
  if(!editing())return;
  Wire.Request w=new Wire.Request();w.value.id=pending;w.value.op=action;
  Obra.channel.sendToServer(w);
 }
 boolean busy(){return pending!=null||running||wantScreen||rendering!=null;}
 String status(){return busy()&&!"pincel".equals(op)?phase+" · "+Math.max(0,(now()-since)/1000)+"s":info;}
 String order;
 /** Undo or redo typed with a number. */
 int again;String againOp;
 /** A piece or shape in hand, or null. */
 Hold hold;
 final Tools tools=new Tools();
 abstract void take(Hold h);
 abstract int[] target();
 abstract float yaw();
 /** Block where the player stands, or null. */
 abstract int[] feet();
 /** One message is enough, so the drag ends there. */
 abstract void brushFailed();
 /** Puts names where the server sent block numbers. */
 abstract String answer(String message);
 /** Material under the crosshair, as id:meta. */
 abstract String seen();
 boolean far(){return false;}
 abstract java.nio.file.Path files();
 abstract String resolve(Map<String,Object> state);
 List<String> shelf=new ArrayList<>();long shelved;Map<String,Path> found=new HashMap<>();
 /** Files the player can place. Read again every few seconds while the list is open. */
 List<String> shelf(){
  if(now()-shelved>5000){
   shelved=now();found=scan(files().toAbsolutePath().normalize());
   List<String> names=new ArrayList<>(found.keySet());Collections.sort(names,String.CASE_INSENSITIVE_ORDER);shelf=names;
  }
  return shelf;
 }
 /** The folder Litematica uses, with its subfolders, and the same one in the launcher's other instances. Those are only read. */
 static Map<String,Path> scan(Path own){
  Map<String,Path> all=new HashMap<>();gather(own,"",all);
  Path game=own.getParent(),instance=game==null?null:game.getParent();
  if(instance!=null&&instance.getParent()!=null&&Files.isRegularFile(instance.resolve("instance.cfg")))
   try(DirectoryStream<Path> near=Files.newDirectoryStream(instance.getParent())){
    for(Path other:near)if(!other.equals(instance)&&Files.isRegularFile(other.resolve("instance.cfg")))
     for(String home:new String[]{"minecraft",".minecraft"})gather(other.resolve(home).resolve("schematics"),other.getFileName()+"/",all);
   }catch(IOException|DirectoryIteratorException ignored){}
  return all;
 }
 static void gather(Path root,String prefix,Map<String,Path> all){
  if(!Files.isDirectory(root))return;
  try{
   Files.walkFileTree(root,EnumSet.of(FileVisitOption.FOLLOW_LINKS),8,new SimpleFileVisitor<Path>(){
    @Override public FileVisitResult visitFile(Path p,java.nio.file.attribute.BasicFileAttributes a){
     if(a.isRegularFile()&&p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(schematic|litematic)"))all.put(prefix+root.relativize(p).toString().replace('\\','/'),p);
     return all.size()<5000?FileVisitResult.CONTINUE:FileVisitResult.TERMINATE;
    }
    @Override public FileVisitResult visitFileFailed(Path p,IOException e){return FileVisitResult.CONTINUE;}
    @Override public FileVisitResult postVisitDirectory(Path p,IOException e){return FileVisitResult.CONTINUE;}
   });
  }catch(IOException ignored){}
 }
 void place(String file){
  final Path source=found.get(file);if(busy()||source==null)return;
  running=true;since=now();phase="Leyendo el archivo";
  background(()->{
   Schematic read=null;String problem=null;
   try(InputStream in=Files.newInputStream(source)){read=Schematic.read(in,this::resolve);}
   catch(IllegalArgumentException ex){problem=ex.getMessage();}catch(Exception|OutOfMemoryError ex){problem="No se pudo leer "+file;}
   final Schematic s=read;final String error=problem;
   clientThread(()->{
    running=false;
    if(error!=null){note(error);return;}
    loaded=s;loadedName=source.getFileName().toString();Engine.Plan p=new Engine.Plan();p.token="archivo";p.blocks=s.blocks;send("cargar",p);
   });
  });
 }
 Schematic loaded;String loadedName;
 /** Last order previewed from the hand. It stays after placing, so the result is not covered by a preview of the same spot. */
 String sent;
 static String slug(String file){
  String s=java.text.Normalizer.normalize(file.replaceFirst("(?i)\\.[a-z]+$","").toLowerCase(Locale.ROOT),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+","").replaceAll("[^a-z0-9]+","_").replaceAll("^[^a-z]+|_+$","");
  return s.isEmpty()?"archivo":s.substring(0,Math.min(14,s.length())).replaceAll("_+$","");
 }
 void store(String name,String data){
  background(()->{
   String done;
   try{
    Files.createDirectories(files());Path out=files().resolve(name+".schematic");
    for(int i=2;Files.exists(out);i++)out=files().resolve(name+"_"+i+".schematic");
    Path tmp=Files.createTempFile(files(),"obra",".tmp");
    try(OutputStream o=Files.newOutputStream(tmp)){Schematic.write(o,Diff.decode(data));}
    Files.move(tmp,out);done="Guardado en schematics/"+out.getFileName();
   }catch(Exception ex){done="No se pudo guardar el archivo";}
   final String message=done;clientThread(()->{shelved=0;note(message);});
  });
 }
 boolean instantEdit;
 void edit(String what){order=what;usage="";send("editar");}
 void send(String action){send(action,null);}
 void send(String action,Engine.Plan plan){send(action,plan,null);}
 void send(String action,Engine.Plan plan,Wand click){
  if(busy())return;
  instantEdit=action.equals("editar")&&hold==null;
  if(!Arrays.asList("wallScan","wallPlan","disenar","proponer").contains(action))permit=null;
  if(action.equals("confirmar")){
   checkDraft();if(review==null){note("Revisá el diseño antes de confirmar");return;}
  }
  if(action.equals("ver")||action.equals("pieza")||action.equals("restaurar")||action.equals("editar"))draft=new ReviewContext(text,options());
  if(!action.equals("proponer")&&!action.equals("wallPlan"))since=now();
  Wire.Request w=new Wire.Request();Wire.Data q=w.value;
  queuedB=null;q.dim=dimension;q.anchor=site.anchor;
  if(action.equals("wallScan")){q.anchor=site.anchor;q.hit=look;q.dim=site.dim;q.interior=WallPrompt.inside(request);}
  if(action.equals("wallPlan")){q.recipe=plan.recipe;plan=null;}
  if(!action.equals("confirmar")&&!action.equals("estado")&&(hold==null||!action.equals("editar")))clearGhost();
  // The server only knows where the player stands, so from the camera the block travels in the request.
  if(far()&&(action.equals("a")||action.equals("b")))q.a=target();
  if(click!=null){q.dim=click.dim;q.a=click.block;q.hit=click.hit;}
  if(Excavation.isJob(action)){
   q.dim=site.dim;q.dig=dig;q.anchor=site.anchor;q.digReview=site.digReview;q.digConsent=Excavation.consent(dig);
  }
  site.digReview=null;
  q.shape=true;
  if(action.equals("pieza"))q.message=piece;else if(action.equals("editar")||action.equals("pincel")||action.equals("comando"))q.message=order;
  if(!action.equals("confirmar")&&!action.equals("estado")&&!action.equals("proponer"))preview=null;
  paused=false;percent=0;
  q.op=op=action;q.id=pending=Engine.uuid();q.plan=plan;q.review=review;
  if(!action.equals("confirmar")&&!action.equals("estado"))review=null;
  if(!action.equals("estado")&&!action.equals("proponer")&&!action.equals("ver")&&!action.equals("wallPlan"))analysis="";
  phase=action.equals("proponer")?"Validando plano":"Consultando servidor";
  expiry=now()+45000;
  try{for(Wire.Request frame:Wire.frames(w))Obra.channel.sendToServer(frame);}catch(Exception ex){pending=null;note("No se pudo enviar el pedido");}
 }
 boolean wantScreen;
 String pendingPhoto;
 String analysis="";
 boolean lastLocal;
 void resumeDesign(String photo){
  if(busy())return;
  StudioAgent.Saved last=StudioAgent.resumable(site.a,site.dim)?StudioAgent.saved:null;
  String typed=text.trim();
  boolean agent=last!=null&&(typed.isEmpty()||typed.equals(last.prompt));
  if(!agent&&!typed.isEmpty()){ask(text,photo);return;}
  // The bridge keeps its own drafts on disk.
  if(!agent&&!(selected[0]==0&&Bridge.installed())){note("No hay borrador guardado en esta marca.");return;}
  wallRequest=false;wallBrief=null;
  if(agent)text=last.prompt;
  draft=new ReviewContext(text,options());resuming=true;pendingPhoto=photo;request=agent?last.prompt:"";analysis="";
  send("disenar");
 }
 void pauseDesign(){
  permit=null;
  if(task==null){note("No hay diseño en curso");return;}
  phase="Pausando";task.pause();
 }
 void ask(String prompt){ask(prompt,null);}
 void ask(String prompt,String photo){
  permit=null;
  if(site.ring!=null){note("Cerrá la pared por tramos en Construir");return;}
  if(busy()||prompt.trim().isEmpty())return;
  if(site.anchor==null){deferred=prompt;pendingPhoto=photo;send("estado");return;}
  if(site.partial){note("Recuperá primero la obra parcial");return;}
  analysis="";lastLocal=false;fallback=false;usage="";
  draft=new ReviewContext(prompt,options());
  wallRequest=WallPrompt.match(site,prompt);wallBrief=null;
  if(!wallRequest&&selected[3]==1&&!"todo".equals(site.mode)){note("Para aplanar elegí Todo en Selección");return;}
  resuming=false;pendingPhoto=photo;request=prompt.trim();text=request;
  if(selected[5]==1&&photo==null){
   since=now();expiry=since+3500;phase="Capturando vista";wantScreen=true;
  }else send(wallRequest?"wallScan":"disenar");
 }
 public void receive(Wire.Reply msg){
  clientThread(()->{
   try{
    Wire.Data r=msg.data();
    if(pending==null||!pending.equals(r.id)||connection()!=session)return;
    expiry=now()+45000;
    if(r.progress){phase=r.message;paused=r.paused;percent=r.percent;return;}
    r=download.accept(r);if(r==null)return;
    pending=null;
    if("pincel".equals(op)){if(r.error){brushFailed();note(r.message);}else if(r.count>0){info=r.message;site.canUndo=true;site.canRedo=false;}return;}
    if("comando".equals(op)){if(r.canUndo||r.canRedo){site.canUndo=r.canUndo;site.canRedo=r.canRedo;}note(r.error?r.message:answer(r.message));return;}
    if(r.error){site.conflict=r.conflict;permit=null;again=0;deferred=null;if(!"estado".equals(op)&&(!"confirmar".equals(op)||r.partial)){
      clearGhost();review=null;preview=null;
     }if(r.partial){site.partial=true;site.canReview=false;}if("excTodo".equals(op)&&r.anchor!=null)site=r;if(r.digPending)site.digPending=true;pendingPhoto=null;note(r.message);return;}
    if("cargar".equals(op)){
     take(Hold.paste(slug(loadedName),loaded.w,loaded.h,loaded.l,loaded.blocks.size()));
     info=loaded.w+"×"+loaded.h+"×"+loaded.l+" · "+Engine.blocks(loaded.blocks.size())+(loaded.skipped>0?" · "+loaded.skipped+" afuera":"");
     loaded=null;return;
    }
    if(r.ghost!=null&&r.ghost.startsWith(Diff.FILE)){store(r.message,r.ghost);r.ghost=null;site=r;return;}
    if("estado".equals(op)){
     if(ReviewContext.keep(site,r,review,hasGhost()))r.footprint=site.footprint;
     else if(review!=null){clearGhost();preview=null;review=null;usage="";analysis="";}
    }else review=r.review;
    String previousAnchor=site.anchor;
    if("a".equals(op)||"marcaA".equals(op)){dig.bottom=dig.roof=false;}
    site=r;
    if("estado".equals(op)&&deferred!=null){
     String prompt=deferred,photo=pendingPhoto;deferred=pendingPhoto=null;
     if(r.anchor==null){note("Marcá A antes de pedir un diseño");return;}
     ask(prompt,photo);return;
    }
    if("estado".equals(op)&&r.partial){note("Obra interrumpida · Usá Recuperar");return;}
    if("wallScan".equals(op)){
     if(r.brief==null||request==null){note("Falta el contorno");return;}
     wallBrief=r.brief;
     Engine.State compact=new Engine.State();compact.token=wallBrief.token;
     generate(compact,request);request=null;return;
    }
    if("editar".equals(op)&&!instantEdit&&hold==null){clearGhost();review=null;preview=null;note("Herramienta guardada");return;}
    if(instantEdit&&"editar".equals(op)&&(r.wall||r.excavated)&&r.review!=null)r.ghost=null;
    if(r.ghost!=null&&r.review!=null&&r.ghost.startsWith(Diff.MARK)){
     int[][] cells=Diff.decode(r.ghost);drawShape(cells);r.ghost=null;
     int gone=0;for(int[] cell:cells)if(cell[3]==0)gone++;
     r.message=Engine.blocks(cells.length-gone)+(gone>0?" · deja "+gone+" vacíos":"");
     if(preview==null)analysis=r.message;
    }
    if(r.ghost!=null&&r.review!=null){
     final BuildPermit grant="wallPlan".equals(op)?permit:null;permit=null;
     final String encoded=r.ghost,key=r.review;final Object currentSession=session;
     r.ghost=null;analysis=r.message;preview=null;
     rendering=key;phase="Preparando vista previa";
     background(()->{
      try{
       WallView view=WallView.decode(encoded);
       String png=Photo.encode(new WallSheet(view).image).png;
       clientThread(()->{
        if(key.equals(rendering)&&currentSession==session){
         rendering=null;
         if(key.equals(review)){clearGhost();drawGhost(view);preview=png;checkDraft();
          if(grant!=null&&key.equals(review)&&grant.permits(this,site.footprint))send("confirmar");}
        }
       });
      }catch(Exception ex){clientThread(()->{
       if(key.equals(rendering)&&currentSession==session){
        rendering=null;review=null;preview=null;note("No se pudo leer la vista. Pulsá Revisar");
       }
      });}
     });
    }
    if("disenar".equals(op)){
     if(r.site==null||request==null){note("Falta la captura");return;}
     Engine.State state=r.site;r.site=null;
     if(permit!=null){
      if(!permit.wall&&Objects.equals(previousAnchor,permit.anchor)&&Objects.equals(state.token,r.anchor)&&permit.matches(this))permit.anchor=r.anchor;
      else permit=null;
     }
     generate(state,request);request=null;return;
    }
    if("estado".equals(op)&&review!=null)return;
    if("estado".equals(op)&&r.ring!=null)r.message="Pared por tramos abierta";
    else if(showDig&&"estado".equals(op)&&r.a!=null)r.message=r.count>0?"Marcá A para iniciar un sitio nuevo":"Elegí una forma o pintá el área a vaciar";
    else if("estado".equals(op)&&r.a!=null)r.message=r.canReview?"Propuesta disponible · Pulsá Revisar":"Selección lista · Pulsá Diseñar";
    if(r.review!=null){
     review=r.review;
     if("proponer".equals(op)||"wallPlan".equals(op))r.message=(fallback?reason+" · ":lastLocal?"Local ":"")+(now()-since)/1000+"s · "+r.message;
    }
    if("aire".equals(op)||"todo".equals(op))r.message="todo".equals(op)?"El terreno se puede cambiar":"El terreno no se toca";
    if("confirmar".equals(op)){clearGhost();preview=null;text="";clearText();}
    note(r.message);
    if("proponer".equals(op)&&permit!=null){
     BuildPermit grant=permit;permit=null;
     if(review!=null&&!grant.wall&&grant.permits(this,r.changes))send("confirmar");
    }
    // A button edits at once, since one click undoes it. In the hand, the hologram comes first.
    if("editar".equals(op)&&instantEdit&&review!=null&&hold==null)send("confirmar");
    if("marcaA".equals(op)&&queuedB!=null&&axe)send("marcaB",null,queuedB);
   }catch(Exception ex){ObraTrace.failure("reply",ex);pending=null;rendering=null;running=false;review=null;clearGhost();note("Respuesta de Obra inválida");}
  });
 }
 static void background(Runnable work){
  Thread t=new Thread(work,"Obra local");t.setDaemon(true);t.start();
 }
 static class Result {int code;boolean recovered;String body;}
 void generate(Engine.State state,String prompt){
  Object connection=session;
  running=true;phase=resuming?"Comprobando proyecto":"Preparando diseño";
  DesignTask job=new DesignTask();task=job;
  Map<String,Object> req=new HashMap<>();
  if(pendingPhoto!=null){req.put("photo",pendingPhoto);pendingPhoto=null;}
  req.put("resume",resuming);resuming=false;
  if(wallRequest&&wallBrief!=null)req.put("wall",wallBrief);
  req.put("options",options());req.put("site",state);req.put("prompt",prompt);req.put("model",model);
  background(()->{
   try{
    java.util.function.Consumer<String> report=event->clientThread(()->{
     if(task==job&&!job.paused)phase=event;
    });
    com.google.gson.JsonObject payload=Engine.G.toJsonTree(req).getAsJsonObject();
    Result r=job.run(payload,report);
    Engine.Plan plan=r.code==0?Engine.G.fromJson(r.body,Engine.Plan.class):null;
    if(plan!=null&&r.recovered)plan.summary="Respaldo · Borrador parcial, revisalo";
    ObraTrace.bridge(r.code,plan!=null&&plan.localEdit,plan!=null&&plan.summary!=null&&plan.summary.startsWith("Respaldo · "),now()-since);
    clientThread(()->{
     if(connection!=session||connection!=connection()||task!=job)return;
     running=false;task=null;
     if(job.paused||r.code==15){note("Pausado. Retomá desde la última etapa guardada.");return;}
     profile(false);
     if(plan!=null&&state.token.equals(plan.token)){
      usage=plan.usage==null?"":plan.usage;plan.usage=null;
      preview=plan.preview;plan.preview=null;
      analysis=plan.summary==null?"":plan.summary;
      fallback=plan.summary!=null&&plan.summary.startsWith("Respaldo · ");
      if(r.recovered)permit=null;
      reason=fallback?plan.summary.replace("conexion","conexión"):"";lastLocal=plan.localEdit;plan.summary=null;plan.localEdit=false;
      if(plan.recipe!=null){
       if(!wallRequest||wallBrief==null||!wallBrief.ticket.equals(plan.recipe.ticket)){note("Cambió la selección");return;}
       if("restoreAll".equals(plan.recipe.action))permit=null;
       send("wallPlan",plan);return;
      }
      send("proponer",plan);return;
     }
     if(r.code>=7&&r.code<=11){
      note(new String[]{"Supera el presupuesto. Aumentalo en Ajustes.","El diseño se sale del área.","Destino ocupado o protegido.","Para aplanar elegí Todo en Selección.","La pieza chocaría con otra."}[r.code-7]);return;
     }
     if(r.code==12&&r.body.trim().matches("[0-9]{1,3} [a-z_]{1,18}")){
      note("Orden inválida "+r.body.trim()+" · Retomá la etapa");return;
     }
     if(r.code==23){note("Apuntá al paño y abrí el Taller de nuevo");return;}
     if(r.code==29){note("No encontré cajas entre A y B. Tienen que medir 3 o más por lado");return;}
     if(r.code==30){note("Para convertir las cajas elegí Todo en Selección");return;}
     if(r.code==28){note("Sin respuesta de IA para ese cambio · Se conservó la muralla");return;}
     if(r.code==27){note("El ritmo y la cota se editan en toda la muralla");return;}
     if(r.code==26){note("El espacio por paño debe ser de 7 a 48 bloques");return;}
     if(r.code==25){note("No encontré una muralla de Obra para retirar");return;}
     if(r.code==24){note("Cota inválida para esta muralla");return;}
     if(r.code==22){note("Paleta incompatible. Sumá bloques o usá Preferidos.");return;}
     if(r.code==21){note("No existe ese componente. Consultá Piezas.");return;}
     if(r.code==13){note("El modelo devolvió un plano vacío. Ajustá el pedido.");return;}
     if(r.code>=31&&r.code<=38){
      permit=null;
      note(new String[]{"La IA superó los 15 minutos","Falló el proceso de IA · Revisá Cuenta",
        "La IA terminó sin dibujar bloques","La IA envió operaciones inválidas",
        "Lote demasiado grande para MCP","No arrancó el agente MCP",
        "La IA no usó las herramientas de OBRA","Plano demasiado grande para enviar"}[r.code-31]);return;
     }
     if(r.code>=16&&r.code<=20){
      note(new String[]{"No hay borrador guardado en esta marca.","El lugar cambió desde ese borrador. Escribí el cambio y tocá Diseñar.",
         "Falta la primera foto. Pegala y pulsá Retomar.","Límite de etapas. Dividí la obra en proyectos.",
         "Ya hay un pedido en curso para esta marca."}[r.code-16]);return;
     }
     note(r.code==3?"El modelo devolvió un formato de plano inválido.":r.code==4?"Conectá ChatGPT o Claude y revisá Cuenta":
       r.code==6?"Probá un modelo con imágenes o revisá la foto":r.code==5?"Elegí un modelo disponible":"El modelo no respondió. Revisá la conexión.");
    });
   }catch(Exception ex){
    if(!job.paused)ObraTrace.failure("bridge",ex);
    clientThread(()->{if(session==connection&&task==job){running=false;task=null;note(job.paused?"Pausado. Usá Retomar.":"Revisá la cuenta y el diseño solicitado");}});
   }
  });
 }
}
