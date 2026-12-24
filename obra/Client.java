package obra;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class Client extends Obra.Proxy {
 static class Bar {String label; double value;}
 static class Profile {
  boolean connected;
  String[] models={};
  Bar[] bars={};
  String shortText="Sin conectar",detail="";
 }
 static final Path ROOT=Paths.get(System.getProperty("user.home"),".local","share","obra2");
 static final Path PREF=Paths.get("config","obra2-client.properties");
 final Minecraft mc=Minecraft.func_71410_x();
 final KeyBinding key=new KeyBinding("Obra - Panel de construcción",24,"Obra");
 Profile account=new Profile();
 boolean showDig,axe;
 Wand queuedB;
 void toggleAxe(){
  axe=!axe;queuedB=null;enabled=true;
  note(axe?"Hacha de madera · Izquierdo A / Derecho B":"Hacha de Obra desactivada");
 }
 @SubscribeEvent(priority=net.minecraftforge.fml.common.eventhandler.EventPriority.HIGHEST)
 public void mouse(MouseEvent event){
  if(!axe||mc.field_71439_g==null)return;
  int button=event.getButton();
  if(!Wand.handles(axe,mc.field_71462_r==null&&mc.field_71415_G,
     mc.field_71439_g.func_184614_ca().func_77973_b()==net.minecraft.init.Items.field_151053_p,
     event.isButtonstate(),button))return;
  // Consume the press before vanilla updates attack/use. Allow releases to reset held keys.
  event.setCanceled(true);
  RayTraceResult hit=mc.field_71476_x;
  if(hit==null||hit.field_72313_a!=RayTraceResult.Type.BLOCK){note("Apuntá a un bloque cercano");return;}
  BlockPos p=hit.func_178782_a();
  Wand click=new Wand(button,mc.field_71439_g.field_71093_bK,
    new int[]{p.func_177958_n(),p.func_177956_o(),p.func_177952_p()},
    new double[]{hit.field_72307_f.field_72450_a,hit.field_72307_f.field_72448_b,hit.field_72307_f.field_72449_c});
  if(busy()){
   if(button==1&&pending!=null&&"marcaA".equals(op))queuedB=click;
   else note("Esperá a que termine la operación");
   return;
  }
  send(click.op,null,click);
 }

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
 final HudPosition hud=new HudPosition();
 boolean pinned=false,loading=false,running=false,enabled=false;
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
 public void init(){
  ClientRegistry.registerKeyBinding(key);MinecraftForge.EVENT_BUS.register(this);
  Properties p=new Properties();
  try(InputStream in=Files.newInputStream(PREF)){
   p.load(in);palette.load(p);model=p.getProperty("model","");
   for(int i=0;i<tags.length;i++){
    String choice=p.getProperty(tags[i]);
    int n=Arrays.asList(choices[i]).indexOf(choice);if(n>=0)selected[i]=n;
   }
   try{
    int[] a=Arrays.stream(p.getProperty("ring","").split(",")).mapToInt(Integer::parseInt).toArray();
    if(a.length==5&&a[0]>=16&&a[0]<=256&&a[1]>=4&&a[1]<=255&&a[2]>=0&&a[2]<=1&&a[3]>=0&&a[3]<4){a[4]=0;ring=a;}
   }catch(RuntimeException ignored){}
   hud.load(p.getProperty("position","0,0"));pinned=Boolean.parseBoolean(p.getProperty("hud"));
  }catch(IOException ignored){}
 }
 void save(){
  Properties p=new Properties();palette.save(p);p.setProperty("position",hud.toString());p.setProperty("ring",ring[0]+","+ring[1]+","+ring[2]+","+ring[3]+",0");p.setProperty("model",model);p.setProperty("hud",String.valueOf(pinned));
  for(int i=0;i<tags.length;i++)p.setProperty(tags[i],choices[i][selected[i]]);
  try(OutputStream out=Files.newOutputStream(PREF)){p.store(out,"Obra");}
  catch(IOException e){info="No se guardaron las preferencias";}
 }
 long now(){return System.currentTimeMillis();}
 WallGhost ghost;
 double[] look;
 String usage="";
 boolean wallRequest;
 WallBrief wallBrief;
 void clearGhost(){if(ghost!=null){ghost.release();ghost=null;}}
 void rememberLook(){
  if(mc.field_71439_g==null)return;
  net.minecraft.util.math.Vec3d pos=mc.field_71439_g.func_174824_e(1),dir=mc.field_71439_g.func_70676_i(1);
  look=new double[]{pos.field_72450_a,pos.field_72448_b,pos.field_72449_c,dir.field_72450_a,dir.field_72448_b,dir.field_72449_c};
 }
 void open(){
  rememberLook();
  enabled=true;
  mc.func_147108_a(new Panel(this));
  if(!busy())send("estado");
  if(now()-lastProfile>30000)profile(false);
 }
 @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
  if(e.phase!=TickEvent.Phase.END)return;
  Object current=mc.func_147114_u();
  if(session!=current||mc.field_71439_g!=null&&mc.field_71439_g.field_71093_bK!=dimension){
   if(mc.field_71439_g!=null)dimension=mc.field_71439_g.field_71093_bK;
   if(session!=current)axe=false;queuedB=null;
   showDig=false;dig=new DigSpec();
   if(task!=null)task.pause();task=null;resuming=false;
   clearGhost();wallRequest=false;wallBrief=null;look=null;usage="";session=current;preview=null;download=new Wire.Download();site=new Wire.Data();pending=null;running=false;enabled=false;review=null;
   request=null;pendingPhoto=null;wantScreen=false;text="";phase="";visible=0;info="Buscando selección";
  }
  if(mc.field_71439_g==null)return;
  if(pinned&&!enabled){enabled=true;profile(false);}
  if(key.func_151468_f()&&mc.field_71462_r==null)open();
  if(wantScreen&&now()>expiry){wantScreen=false;note("Vista no disponible. Activá la interfaz o desactivá Visión.");}
  if(pending!=null&&now()>expiry){pending=null;pendingPhoto=null;running=false;note("Sin respuesta. Revisá Obra 2.0 en el servidor.");}
  if(enabled&&(pinned||mc.field_71462_r instanceof Panel||running)&&now()-lastProfile>90000)profile(false);
 }
 @SubscribeEvent public void selection(RenderWorldLastEvent e){
  if(enabled&&selected[8]==0&&!wantScreen&&session==mc.func_147114_u()){Selection.draw(mc,site,showDig?dig:null);if(ghost!=null&&review!=null&&!showDig&&site.dim==dimension)ghost.draw(mc);}
 }
 @SubscribeEvent public void draw(RenderGameOverlayEvent.Post e){
  if(enabled&&e.getType()==RenderGameOverlayEvent.ElementType.ALL&&mc.field_71462_r==null&&
     (pinned||busy()||now()<visible))Panel.overlay(this);
 }
 @SubscribeEvent public void chat(ClientChatEvent e){
  String s=e.getMessage().trim();
  if(!s.equals("/obra")&&!s.startsWith("/obra "))return;
  e.setCanceled(true);enabled=true;
  String[] a=s.split("\\s+",3);
  if(a.length==1||a[1].equals("panel")){open();return;}
  if(editing()&&Arrays.asList("pausar","retomar","cancelar").contains(a[1])){control(a[1]);return;}
  if(Wand.mark(a[1])){note("Usá /obra hacha");return;}
  if(Excavation.isJob(a[1])){note("Usá la pestaña Vaciar");return;}
  switch(a[1]){
   case "hacha":toggleAxe();break;
   case "vaciar":showDig=true;open();break;
   case "pieza":if(a.length==3&&!busy()){piece=a[2];send("pieza");}else note("Usá /obra pieza nombre");break;
   case "pausar":pauseDesign();break;
   case "retomar":resumeDesign(null);break;
   case "pedir":rememberLook();if(a.length==3)ask(a[2]);else open();break;
   case "caja":selected[8]^=1;save();note(selected[8]==0?"Recuadro visible":"Recuadro oculto");if(site.a==null&&!busy())send("estado");break;
   case "hud":pinned=!pinned;save();note(pinned?"Panel fijo":"Panel automático");if(pinned)profile(false);break;
   case "cupo":profile(false);open();break;
   case "confirmar":if(review==null){note("Primero /obra ver");break;}
   default:send(a[1]);
  }
 }
 void note(String msg){
  info=msg;visible=now()+9000;
  if(mc.field_71439_g!=null&&!(mc.field_71462_r instanceof Panel))
   mc.field_71439_g.func_145747_a(new TextComponentString("§bObra §8» §f"+msg));
 }
 Wire.Download download=new Wire.Download();
 String preview,piece;boolean fallback;
 int percent;
 boolean paused;
 boolean editing(){return pending!=null&&(Excavation.isJob(op)||"confirmar".equals(op)||"deshacer".equals(op)||"recuperar".equals(op));}
 void control(String action){
  if(!editing())return;
  Wire.Request w=new Wire.Request();w.value.id=pending;w.value.op=action;
  Obra.channel.sendToServer(w);
 }
 boolean busy(){return pending!=null||running||wantScreen;}
 String status(){return busy()?phase+" · "+Math.max(0,(now()-since)/1000)+"s":info;}
 void send(String action){send(action,null);}
 void send(String action,Engine.Plan plan){send(action,plan,null);}
 void send(String action,Engine.Plan plan,Wand click){
  if(busy())return;
  if(!action.equals("proponer")&&!action.equals("wallPlan"))since=now();
  Wire.Request w=new Wire.Request();Wire.Data q=w.value;
  queuedB=null;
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
 @SubscribeEvent public void screenshot(RenderGameOverlayEvent.Pre e){
  if(!wantScreen||e.getType()!=RenderGameOverlayEvent.ElementType.ALL)return;
  wantScreen=false;
  try{
   java.awt.image.BufferedImage frame=net.minecraft.util.ScreenShotHelper.func_186719_a(
      mc.field_71443_c,mc.field_71440_d,mc.func_147110_a());
   pendingPhoto=Photo.encode(Photo.scale(frame,960)).png;
   send(wallRequest?"wallScan":"disenar");
  }catch(Exception ex){note("No se pudo capturar la vista");}
 }
 String pendingPhoto;
 String analysis="";
 boolean lastLocal;
 void resumeDesign(String photo){
  if(busy())return;
  if(wallRequest&&!text.trim().isEmpty()){ask(text,photo);return;}
  wallRequest=false;wallBrief=null;
  resuming=true;pendingPhoto=photo;request="";analysis="";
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
  analysis="";lastLocal=false;fallback=false;
  wallRequest=WallPrompt.match(site,prompt);wallBrief=null;
  if(!wallRequest&&selected[3]==1&&!"todo".equals(site.mode)){note("Nivelar requiere Todo seguro");return;}
  resuming=false;pendingPhoto=photo;request=prompt.trim();text=request;
  if(selected[5]==1&&photo==null){
   since=now();expiry=since+3500;phase="Capturando vista";wantScreen=true;
  }else send(wallRequest?"wallScan":"disenar");
 }
 public void receive(Wire.Reply msg){
  mc.func_152344_a((Runnable)()->{
   try{
    Wire.Data r=msg.data();
    if(pending==null||!pending.equals(r.id)||mc.func_147114_u()!=session)return;
    expiry=now()+45000;
    if(r.progress){phase=r.message;paused=r.paused;percent=r.percent;return;}
    r=download.accept(r);if(r==null)return;
    pending=null;
    if(r.error){if("excTodo".equals(op)&&r.anchor!=null)site=r;if(r.digPending)site.digPending=true;if(site.ring!=null)ring=site.ring.clone();pendingPhoto=null;note(r.message);return;}
    if(!"estado".equals(op)||!r.canReview||!Objects.equals(site.mode,r.mode))review=r.review;
    if("estado".equals(op)&&review!=null)r.footprint=site.footprint;
    boolean entering=site.ring==null&&r.ring!=null;
    if("a".equals(op)||"marcaA".equals(op)){dig.bottom=dig.roof=false;}
    site=r;
    if(r.ring!=null){ring=r.ring.clone();if(entering&&mc.field_71462_r instanceof Panel)((Panel)mc.field_71462_r).tab=1;}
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
     background(()->{
      try{
       WallView view=WallView.decode(encoded);
       String png=Photo.encode(new WallSheet(view).image).png;
       mc.func_152344_a((Runnable)()->{
        if(key.equals(review)&&currentSession==session){
         clearGhost();ghost=new WallGhost(view);preview=png;
        }
       });
      }catch(Exception ex){mc.func_152344_a((Runnable)()->{if(key.equals(review))note("No se pudo leer la vista. Pulsá Revisar");});}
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
     if("proponer".equals(op)||"wallPlan".equals(op))r.message=(fallback?"Sin IA · respaldo ":lastLocal?"Local ":"")+(now()-since)/1000+"s · "+r.message;
    }
    if("confirmar".equals(op)){text="";if(mc.field_71462_r instanceof Panel)((Panel)mc.field_71462_r).entry.func_146180_a("");}
    note(r.message);
    if("marcaA".equals(op)&&queuedB!=null&&axe)send("marcaB",null,queuedB);
   }catch(Exception ex){pending=null;running=false;note("Respuesta de Obra inválida");}
  });
 }
 static void background(Runnable work){
  Thread t=new Thread(work,"Obra local");t.setDaemon(true);t.start();
 }
 static class Result {int code;String body;}
 static Result local(String script,String input,int timeout,String... args)throws Exception{
  List<String> cmd=new ArrayList<>(Arrays.asList("python3",ROOT.resolve(script).toString()));
  Collections.addAll(cmd,args);
  Path tmp=Files.createTempFile("obra-local",".json");
  try{
   Process p=new ProcessBuilder(cmd).redirectOutput(tmp.toFile()).start();
   try(OutputStream out=p.getOutputStream()){out.write(input.getBytes("UTF-8"));}
   if(!p.waitFor(timeout,TimeUnit.SECONDS)){p.destroyForcibly();throw new IOException();}
   Result r=new Result();r.code=p.exitValue();
   if(Files.size(tmp)>5000000)throw new IOException();
   r.body=new String(Files.readAllBytes(tmp),"UTF-8");return r;
  }finally{Files.deleteIfExists(tmp);}
 }
 void profile(boolean login){
  if(loading)return;
  loading=true;lastProfile=now();
  background(()->{
   try{
    Result r=login?local("cupo.py","",225,"--login","--profile"):local("cupo.py","",35,"--profile");
    Profile next=Engine.G.fromJson(r.body,Profile.class);
    if(r.code!=0||next==null)throw new IOException();
    mc.func_152344_a((Runnable)()->{account=next;loading=false;lastProfile=now();});
   }catch(Exception ex){
    mc.func_152344_a((Runnable)()->{
     loading=false;account=new Profile();account.shortText="Sin lectura · reintentar";
    });
   }
  });
 }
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
    Result r=job.run(Engine.G.toJson(req),event->mc.func_152344_a((Runnable)()->{
     if(task==job&&!job.paused)phase=event;
    }));
    Engine.Plan plan=r.code==0?Engine.G.fromJson(r.body,Engine.Plan.class):null;
    mc.func_152344_a((Runnable)()->{
     if(connection!=session||connection!=mc.func_147114_u()||task!=job)return;
     running=false;task=null;
     if(job.paused||r.code==15){note("Pausado. Retomá desde la última etapa guardada.");return;}
     profile(false);
     if(plan!=null&&state.token.equals(plan.token)){
      usage=plan.usage==null?"":plan.usage;plan.usage=null;
      preview=plan.preview;plan.preview=null;
      analysis=plan.summary==null?"":plan.summary;
      fallback="Perfil de respaldo".equals(plan.summary);lastLocal=plan.localEdit;plan.summary=null;plan.localEdit=false;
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
     note(r.code==3?"Codex devolvió un formato de plano inválido.":r.code==4?"Conectá ChatGPT desde el panel":
       r.code==6?"Probá un modelo con imágenes o revisá la foto":r.code==5?"Elegí un modelo disponible":"Codex no respondió. Revisá la conexión.");
    });
   }catch(Exception ex){
    mc.func_152344_a((Runnable)()->{if(session==connection&&task==job){running=false;task=null;note(job.paused?"Pausado. Usá Retomar.":"Revisá Python y el puente local");}});
   }
  });
 }
}
