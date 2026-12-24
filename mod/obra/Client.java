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

public final class Client extends Workshop {
 static class Bar {String label; double value;}
 static class Profile {
  boolean connected;
  String[] models={};
  Bar[] bars={};
  String shortText="Sin conectar",detail="";
 }
 static final Path PREF=Paths.get("config","obra2-client.properties");
 final Minecraft mc=Minecraft.func_71410_x();
 final KeyBinding key=new KeyBinding("Obra - Panel de construcción",24,"Obra"),again=new KeyBinding("Obra - Última herramienta",47,"Obra"),undo=new KeyBinding("Obra - Deshacer",44,"Obra"),redo=new KeyBinding("Obra - Rehacer",21,"Obra"),fly=new KeyBinding("Obra - Cámara libre",34,"Obra");
 Profile account=new Profile();
 void toggleAxe(){
  axe=!axe;queuedB=null;hold=null;enabled=true;
  note(axe?"Hacha de madera · Izquierdo A / Derecho B":"Hacha de Obra desactivada");
 }
 @SubscribeEvent(priority=net.minecraftforge.fml.common.eventhandler.EventPriority.HIGHEST)
 public void mouse(MouseEvent event){
  if(held(event))return;
  // From the camera a normal click would break or place something the player is not looking at.
  if(camera!=null){
   if(event.getButton()<0||!event.isButtonstate())return;
   event.setCanceled(true);
   if(!axe||event.getButton()>1||busy())return;
   if(event.getButton()==0&&site.count>0)note("Hay una obra activa. Usá A en el panel para iniciar otra");else send(event.getButton()==0?"a":"b");
   return;
  }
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

 final HudPosition hud=new HudPosition();
 boolean pinned=false,loading=false,enabled=false;
 public void init(){
  for(KeyBinding k:new KeyBinding[]{key,again,undo,redo,fly})ClientRegistry.registerKeyBinding(k);MinecraftForge.EVENT_BUS.register(this);
  Properties p=new Properties();
  try(InputStream in=Files.newInputStream(PREF)){
   p.load(in);palette.load(p);model=p.getProperty("model","");
   for(int i=0;i<tags.length;i++){
    String choice=p.getProperty(tags[i]);
    int n=Arrays.asList(choices[i]).indexOf(choice);if(n>=0)selected[i]=n;
   }
   hud.load(p.getProperty("position","0,0"));pinned=Boolean.parseBoolean(p.getProperty("hud"));
  }catch(IOException ignored){}
 }
 void save(){
  Properties p=new Properties();palette.save(p);p.setProperty("position",hud.toString());p.setProperty("model",model);p.setProperty("hud",String.valueOf(pinned));
  for(int i=0;i<tags.length;i++)p.setProperty(tags[i],choices[i][selected[i]]);
  try(OutputStream out=Files.newOutputStream(PREF)){p.store(out,"Obra");}
  catch(IOException e){info="No se guardaron las preferencias";}
 }
 WallGhost ghost;
 Ghost shape;
 void clearGhost(){if(ghost!=null){ghost.release();ghost=null;}if(shape!=null){shape.release();shape=null;}}
 @Override void drawShape(int[][] cells){if(shape!=null)shape.release();shape=new Ghost(mc.field_71441_e,cells);}
 long lastEdit,stroke;boolean painting;double far;
 int[] aim(){
  if(!hold.ball()||!painting)return target();
  net.minecraft.util.math.Vec3d p=eye().func_178787_e(mc.field_71439_g.func_70676_i(1).func_186678_a(far));
  return new int[]{(int)Math.floor(p.field_72450_a),(int)Math.floor(p.field_72448_b),(int)Math.floor(p.field_72449_c)};
 }
 Camera camera;
 @Override boolean far(){return camera!=null;}
 net.minecraft.util.math.Vec3d eye(){return camera!=null?new net.minecraft.util.math.Vec3d(camera.field_70165_t,camera.field_70163_u,camera.field_70161_v):mc.field_71439_g.func_174824_e(1);}
 void camera(){
  if(camera!=null){camera.stop();camera=null;note("Cámara normal");return;}
  if(mc.field_71439_g==null)return;
  if(!mc.field_71439_g.field_71075_bZ.field_75098_d){note("La cámara libre es para modo creativo");return;}
  camera=Camera.start(mc);mc.func_147108_a(null);note("Cámara libre · Tu jugador queda quieto · "+net.minecraft.client.settings.GameSettings.func_74298_c(fly.func_151463_i())+" vuelve");
 }
 @SubscribeEvent public void view(EntityViewRenderEvent.CameraSetup e){
  if(camera==null||mc.field_71439_g==null)return;
  camera.turn();if(mc.field_71474_y.field_74320_O==0){e.setYaw(mc.field_71439_g.field_70177_z+180);e.setPitch(mc.field_71439_g.field_70125_A);}
 }
 @SubscribeEvent public void hand(RenderHandEvent e){if(camera!=null)e.setCanceled(true);}
 /** Block under the crosshair, far beyond arm's reach. */
 @Override int[] target(){
  if(mc.field_71439_g==null)return null;
  net.minecraft.util.math.Vec3d eye=eye();
  RayTraceResult hit=mc.field_71441_e.func_147447_a(eye,eye.func_178787_e(mc.field_71439_g.func_70676_i(1).func_186678_a(camera==null?100:200)),false,false,true);
  if(hit==null||hit.field_72313_a!=RayTraceResult.Type.BLOCK)return null;
  BlockPos p=hit.func_178782_a();return new int[]{p.func_177958_n(),p.func_177956_o(),p.func_177952_p()};
 }
 @Override Path files(){return Paths.get("schematics");}
 @Override String resolve(Map<String,Object> state){
  net.minecraft.block.Block b=net.minecraft.block.Block.func_149684_b(String.valueOf(state.get("Name")));if(b==null)return null;
  net.minecraft.block.state.IBlockState s=b.func_176223_P();
  if(state.get("Properties") instanceof Map)for(Map.Entry<?,?> p:((Map<?,?>)state.get("Properties")).entrySet())s=with(s,String.valueOf(p.getKey()),String.valueOf(p.getValue()));
  return net.minecraft.block.Block.func_149682_b(b)+":"+b.func_176201_c(s);
 }
 private static <T extends Comparable<T>> net.minecraft.block.state.IBlockState with(net.minecraft.block.state.IBlockState s,String name,String value){
  @SuppressWarnings("unchecked") net.minecraft.block.properties.IProperty<T> p=(net.minecraft.block.properties.IProperty<T>)s.func_177230_c().func_176194_O().func_185920_a(name);
  if(p==null)return s;
  com.google.common.base.Optional<T> v=p.func_185929_b(value);return v.isPresent()?s.func_177226_a(p,v.get()):s;
 }
 String waiting;long still;
 @Override void brushFailed(){painting=false;}
 @Override int[] feet(){return mc.field_71439_g==null?null:new int[]{(int)Math.floor(mc.field_71439_g.field_70165_t),(int)Math.floor(mc.field_71439_g.field_70163_u),(int)Math.floor(mc.field_71439_g.field_70161_v)};}
 @Override float yaw(){return mc.field_71439_g==null?0:mc.field_71439_g.field_70177_z;}
 @Override String seen(){
  int[] t=target();if(t==null)return null;
  net.minecraft.block.state.IBlockState s=mc.field_71441_e.func_180495_p(new BlockPos(t[0],t[1],t[2]));
  String v=net.minecraft.block.Block.func_149682_b(s.func_177230_c())+":"+s.func_177230_c().func_176201_c(s);
  return Engine.material(v)||Brush.GROUND.contains(v)?v:null;
 }
 @Override void take(Hold h){
  if(busy())return;
  clearGhost();preview=null;review=null;hold=last=h;sent=null;painting=false;enabled=true;mc.func_147108_a(null);
  if(h.brush>=0&&site.anchor==null)send("estado");
  note(h.line()?"Derecho marca el inicio y el final · Rueda cambia el tamaño · Izquierdo corta":h.file!=null?"Rueda gira · Shift+rueda sube o baja · Derecho coloca · Izquierdo suelta":h.brush>=0?"Derecho pinta · Rueda radio · Shift+rueda fuerza · Izquierdo suelta":h.piece!=null?"Rueda mueve hacia donde mirás · Derecho confirma · Izquierdo suelta":"Rueda cambia el tamaño · Derecho coloca · Izquierdo suelta");
 }
 Hold last;
 void drop(){hold=null;painting=false;sent=null;clearGhost();review=null;note("Mano libre");}
 /** True when the hand tool used the event. */
 boolean held(MouseEvent event){
  if(hold==null||mc.field_71439_g==null||mc.field_71462_r!=null)return false;
  int button=event.getButton();
  if(event.getDwheel()!=0){hold.wheel(event.getDwheel()>0?1:-1,mc.field_71439_g.field_70177_z,mc.field_71439_g.field_70125_A,mc.field_71439_g.func_70093_af());if(hold.brush>=0){tools.radius=hold.w;tools.power=hold.h;}}
  else if(button==1&&!event.isButtonstate()){painting=false;return false;}
  else if(button==2&&event.isButtonstate()){
   String v=seen();if(v!=null&&Engine.material(v)){v=Editor.family(v);hold.block=tools.picked=v;note("Material: "+Icons.name(v));}
  }
  else if(button!=0&&button!=1||!event.isButtonstate())return false;
  else if(button==0&&hold.from!=null){hold.from=null;clearGhost();review=null;note("Línea terminada · Clic derecho empieza otra");}
  else if(hold.line()&&hold.from==null){if(button==1){hold.from=target();note(hold.from==null?"Apuntá a un bloque":"Ahora marcá dónde termina");}else drop();}
  else if(button==0)drop();
  else if(hold.brush>=0){
   // The pencil keeps the distance of the first click, or it would climb onto its own line.
   int[] at=target();far=at==null?12:eye().func_72438_d(new net.minecraft.util.math.Vec3d(at[0]+.5,at[1]+.5,at[2]+.5))-(hold.brush==9?1:0);
   stroke=now();painting=true;
  }
  else if(busy()||review==null)note("Esperá la vista previa");
  else{boolean again=hold.piece==null;send("confirmar");if(hold.line()&&sent!=null){String[] a=sent.split(" ");int n=a.length;hold.from=new int[]{Integer.parseInt(a[n-3]),Integer.parseInt(a[n-2]),Integer.parseInt(a[n-1])};}if(!again)hold=null;}
  event.setCanceled(true);return true;
 }
 void rememberLook(){
  if(mc.field_71439_g==null)return;
  net.minecraft.util.math.Vec3d pos=eye(),dir=mc.field_71439_g.func_70676_i(1);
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
  if(mc.field_71439_g==null)camera=null;
  if(session!=current||mc.field_71439_g!=null&&mc.field_71439_g.field_71093_bK!=dimension){
   if(mc.field_71439_g!=null)dimension=mc.field_71439_g.field_71093_bK;
   if(session!=current)axe=false;queuedB=null;
   showDig=false;dig=new DigSpec();
   if(task!=null)task.pause();task=null;resuming=false;
   clearGhost();hold=null;draft=null;rendering=null;deferred=null;wallRequest=false;wallBrief=null;look=null;usage="";session=current;preview=null;download=new Wire.Download();site=new Wire.Data();pending=null;running=false;enabled=false;review=null;
   request=null;pendingPhoto=null;wantScreen=false;text="";phase="";visible=0;info="Buscando selección";
  }
  if(mc.field_71439_g==null)return;
  if(review!=null&&mc.field_71462_r instanceof Panel)checkDraft();
  if(mc.field_71462_r!=null)painting=false;
  if(hold!=null&&hold.brush>=0){
   int[] at=painting&&!busy()&&now()-lastEdit>70?aim():null;
   if(at!=null){lastEdit=now();order=hold.stroke(at,stroke);send("pincel");}
  }else if(hold!=null&&mc.field_71462_r==null&&!busy()&&now()-lastEdit>250){
   hold.facing=Hold.side(mc.field_71439_g.field_70177_z);String next=hold.order(target());
   // While the aim still moves, asking would only pile up previews. A big file waits longer.
   if(!Objects.equals(next,waiting)){waiting=next;still=now();}
   if(next!=null&&!next.equals(sent)&&now()-still>(hold.count>8000?300:60)){sent=next;lastEdit=now();edit(next);}
  }
  while(fly.func_151468_f())if(mc.field_71462_r==null)camera();
  if(camera!=null){if(camera.lost()){camera.stop();camera=null;}else camera.fly();}
  if(pinned&&!enabled){enabled=true;profile(false);}
  if(key.func_151468_f()&&mc.field_71462_r==null)open();
  while(again.func_151468_f())if(mc.field_71462_r==null&&!busy()){if(hold!=null)drop();else if(last!=null)take(last.piece==null?last:Hold.move(last.piece));else note("Todavía no usaste ninguna herramienta");}
  while(undo.func_151468_f())if(mc.field_71462_r==null&&!busy()&&site.canUndo&&enabled)send("deshacer");
  while(redo.func_151468_f())if(mc.field_71462_r==null&&!busy()&&site.canRedo&&enabled)send("rehacer");
  if(wantScreen&&now()>expiry){wantScreen=false;note("Vista no disponible. Activá la interfaz o desactivá Visión.");}
  if(pending!=null&&now()>expiry){pending=null;deferred=null;pendingPhoto=null;running=false;note("Sin respuesta. Revisá Obra 2.0 en el servidor.");}
  if(enabled&&(pinned||mc.field_71462_r instanceof Panel||running)&&now()-lastProfile>90000)profile(false);
 }
 @SubscribeEvent public void selection(RenderWorldLastEvent e){
  if(enabled&&selected[8]==0&&!wantScreen&&session==mc.func_147114_u()){Selection.draw(mc,site,showDig?dig:null);if(ghost!=null&&review!=null&&!showDig&&site.dim==dimension)ghost.draw(mc);
   if(hold!=null&&hold.brush>=0){int[] at=aim();int[] m=hold.center;if(hold.mirror>0)Selection.axes(mc,hold.mirror,m);if(at!=null)for(int[] p:Hold.places(at,hold.mirror,m==null?0:m[0],m==null?0:m[2]))Selection.ring(mc,p,hold.w,hold.ball());}
   if(shape!=null&&(review!=null||hold!=null)&&!showDig&&site.dim==dimension)
    shape.draw(mc,hold==null||hold.piece==null?null:Hold.toward(mc.field_71439_g.field_70177_z,mc.field_71439_g.field_70125_A));}
 }
 @SubscribeEvent public void draw(RenderGameOverlayEvent.Post e){
  if(enabled&&e.getType()==RenderGameOverlayEvent.ElementType.ALL&&mc.field_71462_r==null&&
     (pinned||hold!=null||busy()||now()<visible))Hud.draw(this);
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
   case "camara":camera();break;
   case "vaciar":showDig=true;open();break;
   case "pieza":if(a.length==3&&!busy()){piece=a[2];send("pieza");}else note("Usá /obra pieza nombre");break;
   case "editar":if(a.length==3&&!busy())edit(a[2]);else note("Usá /obra editar mover torre 3 0 0");break;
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
  if(hold==null&&mc.field_71439_g!=null&&!(mc.field_71462_r instanceof Panel))
   mc.field_71439_g.func_145747_a(new TextComponentString("§bObra §8» §f"+msg));
 }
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

 @Override void clientThread(Runnable r){mc.func_152344_a(r);}
 @Override Object connection(){return mc.func_147114_u();}
 @Override boolean hasGhost(){return ghost!=null;}
 @Override void drawGhost(WallView view){ghost=new WallGhost(view);}
 @Override void clearText(){if(mc.field_71462_r instanceof Panel)((Panel)mc.field_71462_r).entry.func_146180_a("");}
}
