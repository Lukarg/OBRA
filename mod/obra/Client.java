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
 final KeyBinding key=new KeyBinding("Obra - Panel de construcción",24,"Obra");
 Profile account=new Profile();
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

 final HudPosition hud=new HudPosition();
 boolean pinned=false,loading=false,enabled=false;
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
 WallGhost ghost;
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
   clearGhost();draft=null;rendering=null;deferred=null;wallRequest=false;wallBrief=null;look=null;usage="";session=current;preview=null;download=new Wire.Download();site=new Wire.Data();pending=null;running=false;enabled=false;review=null;
   request=null;pendingPhoto=null;wantScreen=false;text="";phase="";visible=0;info="Buscando selección";
  }
  if(mc.field_71439_g==null)return;
  if(review!=null&&mc.field_71462_r instanceof Panel)checkDraft();
  if(pinned&&!enabled){enabled=true;profile(false);}
  if(key.func_151468_f()&&mc.field_71462_r==null)open();
  if(wantScreen&&now()>expiry){wantScreen=false;note("Vista no disponible. Activá la interfaz o desactivá Visión.");}
  if(pending!=null&&now()>expiry){pending=null;deferred=null;pendingPhoto=null;running=false;note("Sin respuesta. Revisá Obra 2.0 en el servidor.");}
  if(enabled&&(pinned||mc.field_71462_r instanceof Panel||running)&&now()-lastProfile>90000)profile(false);
 }
 @SubscribeEvent public void selection(RenderWorldLastEvent e){
  if(enabled&&selected[8]==0&&!wantScreen&&session==mc.func_147114_u()){Selection.draw(mc,site,showDig?dig:null);if(ghost!=null&&review!=null&&!showDig&&site.dim==dimension)ghost.draw(mc);}
 }
 @SubscribeEvent public void draw(RenderGameOverlayEvent.Post e){
  if(enabled&&e.getType()==RenderGameOverlayEvent.ElementType.ALL&&mc.field_71462_r==null&&
     (pinned||busy()||now()<visible))Hud.draw(this);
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
 @Override void enterRing(){if(mc.field_71462_r instanceof Panel)((Panel)mc.field_71462_r).tab=Panel.RING;}
 @Override void clearText(){if(mc.field_71462_r instanceof Panel)((Panel)mc.field_71462_r).entry.func_146180_a("");}
}
