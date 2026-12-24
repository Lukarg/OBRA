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
 abstract void enterRing();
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
 int[] ring={150,64,0,0,0};
 void changeSector(int step){
  int[] spec=site.ring.clone();spec[4]=Math.floorMod(spec[4]+step,Ring.count(spec));ring=spec;
  send("perimetro");
 }
 final Palette palette=new Palette();
 final String[] labels={"Calidad","Detalle","Presupuesto","Terreno","Revisión","Vista del juego","Crítica visual","Paleta","Recuadro"};
 final String[] tags={"quality","detail","budget","terrain","revision","vision","critique","style","box"};
 final String[][] choices={{"Rápida","Equilibrada","Máxima"},{"Básico","Detallado","Avanzado"},
   {"512","2048","8192","32768","65536","131072"},{"Adaptar","Nivelar","Ignorar"},{"Parcial","Completa"},{"No enviar","Automática"},{"No","Sí"},{"Auto","Bosque","Gotico","Moderno","Desierto","Marino","Oriental","Industrial","Libre"},{"Visible","Oculto"}};
 final int[] selected={1,1,1,0,0,0,0,0,0};
 Map<String,Object> options(){
  Map<String,Object> opts=new HashMap<>();
  for(int i=0;i<5;i++){
   String val=choices[i][selected[i]].toLowerCase(Locale.ROOT).replace('á','a');
   if(i==2)opts.put(tags[i],Integer.parseInt(val));else opts.put(tags[i],val);
  }
  opts.put("style",choices[7][selected[7]].toLowerCase(Locale.ROOT));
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
 boolean wallRequest;
 WallBrief wallBrief;
 Wire.Download download=new Wire.Download();
 String preview,piece;boolean fallback;String reason="";
 int percent;
 boolean paused;
 boolean editing(){return pending!=null&&(Excavation.isJob(op)||"confirmar".equals(op)||"deshacer".equals(op)||"recuperar".equals(op));}
 void control(String action){
  if(!editing())return;
  Wire.Request w=new Wire.Request();w.value.id=pending;w.value.op=action;
  Obra.channel.sendToServer(w);
 }
 boolean busy(){return pending!=null||running||wantScreen||rendering!=null;}
 String status(){return busy()?phase+" · "+Math.max(0,(now()-since)/1000)+"s":info;}
 void send(String action){send(action,null);}
 void send(String action,Engine.Plan plan){send(action,plan,null);}
 void send(String action,Engine.Plan plan,Wand click){
  if(busy())return;
  if(action.equals("confirmar")){
   checkDraft();if(review==null){note("Revisá el diseño antes de confirmar");return;}
  }
  if(action.equals("ver")||action.equals("pieza")||action.equals("restaurar"))draft=new ReviewContext(text,options());
  if(!action.equals("proponer")&&!action.equals("wallPlan"))since=now();
  Wire.Request w=new Wire.Request();Wire.Data q=w.value;
  queuedB=null;q.dim=dimension;q.anchor=site.anchor;
  if(action.equals("wallScan")){q.anchor=site.anchor;q.hit=look;q.dim=site.dim;}
  if(action.equals("wallPlan")){q.recipe=plan.recipe;plan=null;}
  if(!action.equals("estado"))clearGhost();
  if(click!=null){q.dim=click.dim;q.a=click.block;q.hit=click.hit;}
  if(Excavation.isJob(action)){
   q.dim=site.dim;q.dig=dig;q.anchor=site.anchor;q.digReview=site.digReview;q.digConsent=Excavation.consent(dig);
  }
  site.digReview=null;
  if(action.equals("perimetro")||action.equals("cercano"))q.ring=ring.clone();
  if(action.equals("pieza"))q.message=piece;
  if(!action.equals("estado")&&!action.equals("proponer"))preview=null;
  paused=false;percent=0;
  q.op=op=action;q.id=pending=Engine.uuid();q.plan=plan;q.review=review;
  if(!action.equals("estado"))review=null;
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
  if(wallRequest&&!text.trim().isEmpty()){ask(text,photo);return;}
  wallRequest=false;wallBrief=null;
  draft=new ReviewContext(text,options());resuming=true;pendingPhoto=photo;request="";analysis="";
  send("disenar");
 }
 void pauseDesign(){
  if(task==null){note("No hay diseño en curso");return;}
  phase="Pausando";task.pause();
 }
 void ask(String prompt){ask(prompt,null);}
 void ask(String prompt,String photo){
  if(site.ring!=null){note("Salí del perímetro para usar el taller");return;}
  if(busy()||prompt.trim().isEmpty())return;
  if(site.anchor==null){deferred=prompt;pendingPhoto=photo;send("estado");return;}
  if(site.partial){note("Recuperá primero la obra parcial");return;}
  analysis="";lastLocal=false;fallback=false;usage="";
  draft=new ReviewContext(prompt,options());
  wallRequest=WallPrompt.match(site,prompt);wallBrief=null;
  if(!wallRequest&&selected[3]==1&&!"todo".equals(site.mode)){note("Nivelar requiere Todo seguro");return;}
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
    if(r.error){deferred=null;if(r.partial){site.partial=true;site.canReview=false;}if("excTodo".equals(op)&&r.anchor!=null)site=r;if(r.digPending)site.digPending=true;if(site.ring!=null)ring=site.ring.clone();pendingPhoto=null;note(r.message);return;}
    if("estado".equals(op)){
     if(ReviewContext.keep(site,r,review,hasGhost()))r.footprint=site.footprint;
     else if(review!=null){clearGhost();preview=null;review=null;usage="";analysis="";}
    }else review=r.review;
    boolean entering=site.ring==null&&r.ring!=null;
    if("a".equals(op)||"marcaA".equals(op)){dig.bottom=dig.roof=false;}
    site=r;
    if("estado".equals(op)&&deferred!=null){
     String prompt=deferred,photo=pendingPhoto;deferred=pendingPhoto=null;
     if(r.anchor==null){note("Marcá A antes de pedir un diseño");return;}
     ask(prompt,photo);return;
    }
    if("estado".equals(op)&&r.partial){note("Obra interrumpida · Usá Recuperar");return;}
    if(r.ring!=null){ring=r.ring.clone();if(entering)enterRing();}
    if(r.height>0){ring[1]=r.height;save();}
    if("wallScan".equals(op)){
     if(r.brief==null||request==null){note("Falta el contorno");return;}
     wallBrief=r.brief;
     Engine.State compact=new Engine.State();compact.token=wallBrief.token;
     generate(compact,request);request=null;return;
    }
    if(r.ghost!=null&&r.review!=null){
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
         if(key.equals(review)){clearGhost();drawGhost(view);preview=png;checkDraft();}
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
     Engine.State state=r.site;r.site=null;generate(state,request);request=null;return;
    }
    if("estado".equals(op)&&review!=null)return;
    if("estado".equals(op)&&r.ring!=null)r.message="Perímetro abierto · Solo aire";
    else if(showDig&&"estado".equals(op)&&r.a!=null)r.message=r.count>0?"Marcá A para iniciar un sitio nuevo":"Elegí una forma o pintá el área a vaciar";
    else if("estado".equals(op)&&r.a!=null)r.message=r.canReview?"Propuesta disponible · Pulsá Revisar":"Selección lista · Pulsá Diseñar";
    if(r.review!=null){
     review=r.review;
     if("proponer".equals(op)||"wallPlan".equals(op))r.message=(fallback?reason+" · ":lastLocal?"Local ":"")+(now()-since)/1000+"s · "+r.message;
    }
    if("confirmar".equals(op)){text="";clearText();}
    note(r.message);
    if("marcaA".equals(op)&&queuedB!=null&&axe)send("marcaB",null,queuedB);
   }catch(Exception ex){ObraTrace.failure("reply",ex);pending=null;rendering=null;running=false;review=null;clearGhost();note("Respuesta de Obra inválida");}
  });
 }
 static void background(Runnable work){
  Thread t=new Thread(work,"Obra local");t.setDaemon(true);t.start();
 }
 static class Result {int code;String body;}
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
    Result r=job.run(Engine.G.toJson(req),event->clientThread(()->{
     if(task==job&&!job.paused)phase=event;
    }));
    Engine.Plan plan=r.code==0?Engine.G.fromJson(r.body,Engine.Plan.class):null;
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
      reason=fallback?plan.summary.replace("conexion","conexión"):"";lastLocal=plan.localEdit;plan.summary=null;plan.localEdit=false;
      if(plan.recipe!=null){
       if(!wallRequest||wallBrief==null||!wallBrief.ticket.equals(plan.recipe.ticket)){note("Cambió la selección");return;}
       send("wallPlan",plan);return;
      }
      send("proponer",plan);return;
     }
     if(r.code>=7&&r.code<=11){
      note(new String[]{"Supera el presupuesto. Aumentalo en Ajustes.","El diseño se sale de la captura.","Destino ocupado o protegido.","Nivelar requiere Todo seguro.","La pieza chocaría con otra."}[r.code-7]);return;
     }
     if(r.code==12&&r.body.trim().matches("[0-9]{1,3} [a-z_]{1,18}")){
      note("Orden inválida "+r.body.trim()+" · Retomá la etapa");return;
     }
     if(r.code==23){note("Apuntá al paño y abrí el Taller de nuevo");return;}
     if(r.code==28){note("Sin respuesta de IA para ese cambio · Se conservó la muralla");return;}
     if(r.code==27){note("El ritmo y la cota se editan en toda la muralla");return;}
     if(r.code==26){note("El espacio por paño debe ser de 7 a 48 bloques");return;}
     if(r.code==25){note("No encontré una muralla de Obra para retirar");return;}
     if(r.code==24){note("Cota inválida para esta muralla");return;}
     if(r.code==22){note("Paleta incompatible. Sumá bloques o usá Preferidos.");return;}
     if(r.code==21){note("No existe ese componente. Consultá Piezas.");return;}
     if(r.code==13){note("El modelo devolvió un plano vacío. Ajustá el pedido.");return;}
     if(r.code==14){note("Etapa sin respuesta. Usá Retomar.");return;}
     if(r.code>=16&&r.code<=20){
      note(new String[]{"No hay borrador guardado en esta marca.","Cambió el sitio. Revisá la marca y el terreno.",
         "Falta la primera foto. Pegala y pulsá Retomar.","Límite de etapas. Dividí la obra en proyectos.",
         "Ya hay un pedido en curso para esta marca."}[r.code-16]);return;
     }
     note(r.code==3?"El modelo devolvió un formato de plano inválido.":r.code==4?"Conectá ChatGPT o Claude y revisá Cuenta":
       r.code==6?"Probá un modelo con imágenes o revisá la foto":r.code==5?"Elegí un modelo disponible":"El modelo no respondió. Revisá la conexión.");
    });
   }catch(Exception ex){
    if(!job.paused)ObraTrace.failure("bridge",ex);
    clientThread(()->{if(session==connection&&task==job){running=false;task=null;note(job.paused?"Pausado. Usá Retomar.":"Revisá Python y el puente local");}});
   }
  });
 }
}
