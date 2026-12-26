package obra;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.*;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
/**
 * Runs a script in the real client and saves screenshots. Never packaged with the mod.
 * One order per line: chat, obra, volar, mirar yaw pitch, esperar ticks, panel, clic title, cerrar, rueda steps [shift],
 * tomar brush radius strength block, forma kind width height block, apretar ticks [turn], confirmar, soltar, medir edit order, foto name, decir,
 * raton button, sello piece, camara, tecla code ticks, donde, archivos, leer, colocar file.
 * A line "#servidor host:port" joins that server instead of opening a world.
 * A first line "#normal" uses a normal world instead of a flat one.
 */
@Mod(modid="obralab",name="obralab",version="1",clientSideOnly=true)
public class ClienteLab {
 final Minecraft mc=Minecraft.func_71410_x();
 java.util.List<String> script;int line,wait,ticks;boolean started;String shot;
 @Mod.EventHandler public void init(FMLInitializationEvent e)throws Exception{
  MinecraftForge.EVENT_BUS.register(this);script=Files.readAllLines(Paths.get("guion.txt"));
 }
 Client c(){return (Client)Obra.proxy;}
 static void say(String s){System.out.println("[LAB] "+s);}
 @SubscribeEvent public void heard(net.minecraftforge.client.event.ClientChatReceivedEvent e){if(script.stream().anyMatch(o->o.startsWith("#servidor")))say("servidor dice "+e.getMessage().func_150260_c());}
 String dicho="";int apretada;
 @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
  if(e.phase!=TickEvent.Phase.END)return;
  try{
   if(!started&&mc.field_71462_r instanceof net.minecraft.client.gui.GuiMainMenu&&++ticks>20){
    started=true;for(String o:script)if(o.startsWith("#servidor ")){net.minecraftforge.fml.client.FMLClientHandler.instance().setupServerList();net.minecraftforge.fml.client.FMLClientHandler.instance().connectToServer(mc.field_71462_r,new net.minecraft.client.multiplayer.ServerData("lab",o.substring(10),false));return;}
    WorldSettings w=new WorldSettings(Long.getLong("semilla",7),GameType.CREATIVE,false,false,script.contains("#normal")?WorldType.field_77137_b:WorldType.field_77138_c);w.func_77166_b();
    mc.func_71371_a("lab","lab",w);return;
   }
   if(!started||mc.field_71439_g==null||mc.field_71441_e==null)return;
   if(ticks>0){ticks=0;wait=60;
    Files.write(Paths.get("obra.properties"),("player="+mc.field_71439_g.func_110124_au()+"\nworld="+Paths.get("saves/lab").toAbsolutePath()+"\nbox=exchange\ndim=0\nzone=-4000,0,-4000,4000,255,4000\n").getBytes("UTF-8"));}
   if(!c().info.equals(dicho)){dicho=c().info;say("aviso="+dicho);}
   if(wait-->0)return;
   if(hasta>0){hasta--;p().field_70177_z+=giro;if(hasta==0){c().painting=false;wait=6;}return;}
   if(apretada>0){net.minecraft.client.settings.KeyBinding.func_74510_a(apretada,false);apretada=0;}
   if(c().busy())return;
   if(line>=script.size()){if(line++==script.size()){say("FIN");mc.func_71400_g();}return;}
   run(script.get(line++));
  }catch(Throwable t){t.printStackTrace();say("ERROR "+t);mc.func_71400_g();}
 }
 void run(String s)throws Exception{
  if(s.isEmpty()||s.startsWith("#"))return;
  say(s);String[] a=s.split(" ",2);String v=a.length>1?a[1]:"";String[] n=v.split(" ");
  net.minecraft.client.entity.EntityPlayerSP p=mc.field_71439_g;
  switch(a[0]){
   case "chat":p.func_71165_d(v);wait=10;break;
   // Types in the real chat, so history, Tab and client commands work as they do for the player.
   case "escribir":{net.minecraft.client.gui.GuiChat g=new net.minecraft.client.gui.GuiChat();mc.func_147108_a(g);g.func_175281_b(v,true);mc.func_147108_a(null);wait=8;break;}
   case "historial":{java.util.List<String> h=mc.field_71456_v.func_146158_b().func_146238_c();say("historial "+h.size()+" · "+(h.isEmpty()?"":h.get(h.size()-1)));break;}
   case "tab":{mc.func_147108_a(new net.minecraft.client.gui.GuiChat(v));net.minecraftforge.client.ClientCommandHandler.instance.autoComplete(v);String[] r=net.minecraftforge.client.ClientCommandHandler.instance.latestAutoComplete;say("tab "+(r==null?0:r.length)+" · "+(r==null?"":String.join(" ",java.util.Arrays.copyOf(r,Math.min(6,r.length))).replaceAll("§.","")));mc.func_147108_a(null);break;}
   case "bloque":{net.minecraft.block.state.IBlockState b=mc.func_71401_C().func_71218_a(0).func_180495_p(new net.minecraft.util.math.BlockPos(Integer.parseInt(n[0]),Integer.parseInt(n[1]),Integer.parseInt(n[2])));
    String is=net.minecraft.block.Block.func_149682_b(b.func_177230_c())+":"+b.func_177230_c().func_176201_c(b);say((n.length<4||n[3].equals(is)?"":"ERROR esperaba "+n[3]+", ")+"hay "+is);break;}
   case "puntos":say("puntos "+java.util.Arrays.toString(c().p1)+" "+java.util.Arrays.toString(c().p2)+" mano "+p.func_184614_ca().func_82833_r());break;
   case "obra":net.minecraftforge.client.ForgeHooksClient.class.getName();MinecraftForge.EVENT_BUS.post(new net.minecraftforge.client.event.ClientChatEvent("/obra "+v));wait=6;break;
   case "volar":p.field_71075_bZ.field_75100_b=true;p.func_71016_p();break;
   case "mirar":p.field_70177_z=p.field_70126_B=Float.parseFloat(n[0]);p.field_70125_A=p.field_70127_C=Float.parseFloat(n[1]);wait=6;break;
   case "esperar":wait=Integer.parseInt(v);break;
   case "panel":c().open();wait=8;break;
   case "clic":{Panel q=(Panel)mc.field_71462_r;boolean ok=false;for(Widgets.Hit h:new java.util.ArrayList<>(q.hits))if(h.title.equals(v)){q.func_73864_a(h.x+h.w/2,h.y+h.h/2,0);ok=true;break;}if(!ok)say("FALTA "+v);wait=8;break;}
   case "cerrar":mc.func_147108_a(null);wait=4;break;
   case "rueda":{int k=Integer.parseInt(n[0]);for(int i=0;i<Math.abs(k);i++)c().hold.wheel(k>0?1:-1,p.field_70177_z,p.field_70125_A,n.length>1);wait=12;break;}
   case "confirmar":c().send("confirmar");if(c().hold!=null&&c().hold.piece!=null)c().hold=null;wait=20;break;
   case "tomar":c().take(Hold.brush(Integer.parseInt(n[0]),Integer.parseInt(n[1]),Integer.parseInt(n[2]),n[3]));wait=4;break;
   case "forma":c().take(Hold.shape(Integer.parseInt(n[0]),n[3],Integer.parseInt(n[1]),Integer.parseInt(n[2]),true));wait=12;break;
   case "apretar":{int[] at=c().target();c().far=at==null?12:10;c().stroke=c().now();c().painting=true;hasta=Integer.parseInt(n[0]);giro=n.length>1?Float.parseFloat(n[1]):0;break;}
   case "cartel":{Hold h=Hold.shape(8,n[1],Integer.parseInt(n[0]),1,false);h.sign=Editor.sign(n[2].replace("_"," "));c().take(h);wait=12;break;}
   case "espejo":c().hold.mirror=Integer.parseInt(v);c().hold.center=c().feet();break;
   case "vaciar":c().dig.w=Integer.parseInt(n[0]);c().dig.h=Integer.parseInt(n[1]);c().showDig=true;c().send("excTodo");break;
   case "luz":{int r=Integer.parseInt(v),bad=0,all=0,ox=(int)p.field_70165_t,oz=(int)p.field_70161_v;String first="";net.minecraft.world.World there=mc.func_71401_C().func_71218_a(0);
    for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)for(int y=1;y<100;y++){
     net.minecraft.util.math.BlockPos q=new net.minecraft.util.math.BlockPos(ox+x,y,oz+z);all++;
     for(net.minecraft.world.EnumSkyBlock k:net.minecraft.world.EnumSkyBlock.values())if(there.func_175642_b(k,q)!=mc.field_71441_e.func_175642_b(k,q)||there.func_180495_p(q)!=mc.field_71441_e.func_180495_p(q)){if(bad++<4)first+=" "+q+" "+k+" "+there.func_175642_b(k,q)+"/"+mc.field_71441_e.func_175642_b(k,q)+" "+there.func_180495_p(q)+"/"+mc.field_71441_e.func_180495_p(q);}
    }
    say((bad>all/2000?"ERROR ":"")+"luz y bloques del cliente · "+bad+" distintos de "+all+first);break;}
   case "limpio":mc.field_71474_y.field_74319_N^=true;break;
   case "camara":c().camera();wait=6;break;
   case "tecla":net.minecraft.client.settings.KeyBinding.func_74510_a(Integer.parseInt(n[0]),true);apretada=Integer.parseInt(n[0]);wait=Integer.parseInt(n[1]);break;
   case "donde":{net.minecraft.util.math.Vec3d e=c().eye();int[] t=c().target();say("jugador "+Math.round(p().field_70165_t)+" "+Math.round(p().field_70163_u)+" "+Math.round(p().field_70161_v)+" · ojo "+Math.round(e.field_72450_a)+" "+Math.round(e.field_72448_b)+" "+Math.round(e.field_72449_c)+" · mira "+java.util.Arrays.toString(t));break;}
   case "archivos":say(c().shelf().size()+" archivos");break;
   case "colocar":c().shelf();c().place(v);wait=10;break;
   case "leer":for(String f:c().shelf()){long t=System.nanoTime();try(java.io.InputStream in=Files.newInputStream(c().found.get(f))){Schematic q=Schematic.read(in,c()::resolve);say(f+" · "+q.w+"×"+q.h+"×"+q.l+" · "+q.blocks.size()+" bloques, "+q.skipped+" sin equivalente · "+(System.nanoTime()-t)/1000000+" ms");}catch(IllegalArgumentException x){say(f+" · "+x.getMessage());}}break;
   case "sello":c().take(Hold.stamp(v));wait=12;break;
   case "raton":{net.minecraftforge.client.event.MouseEvent m=new net.minecraftforge.client.event.MouseEvent();
    java.lang.reflect.Field b=m.getClass().getDeclaredField("button"),d=m.getClass().getDeclaredField("buttonstate");b.setAccessible(true);d.setAccessible(true);b.setInt(m,Integer.parseInt(v));d.setBoolean(m,true);
    MinecraftForge.EVENT_BUS.post(m);wait=20;break;}
   // A cube of another material over blocks that already exist: the preview must cover them without flickering.
   case "recubrir":{int[] q=new int[5];for(int i=0;i<5;i++)q[i]=Integer.parseInt(n[i]);int[][] cells=new int[q[3]*q[3]*q[3]][];int k=0;
    for(int i=0;i<q[3];i++)for(int j=0;j<q[3];j++)for(int l=0;l<q[3];l++)cells[k++]=new int[]{q[0]+i,q[1]+j,q[2]+l,q[4],0};c().enabled=true;c().drawShape(cells);c().review="prueba";break;}
   case "soltar":c().drop();wait=4;break;
   case "medir":{long t=System.nanoTime();c().edit(v);medida=t;break;}
   case "foto":shot=v;wait=3;break;
   case "decir":say("info="+c().info+" review="+(c().review!=null)+" shape="+(c().shape!=null)+" piezas="+java.util.Arrays.toString(c().site.pieces)+" n="+c().site.count);break;
   default:say("?? "+s);
  }
 }
 int hasta;float giro;net.minecraft.client.entity.EntityPlayerSP p(){return mc.field_71439_g;}
 long medida;
 @SubscribeEvent public void frame(TickEvent.RenderTickEvent e){
  if(medida!=0&&!c().busy()){say("tardó "+(System.nanoTime()-medida)/1000000+" ms");medida=0;}
  if(e.phase!=TickEvent.Phase.END||shot==null)return;
  try{javax.imageio.ImageIO.write(net.minecraft.util.ScreenShotHelper.func_186719_a(mc.field_71443_c,mc.field_71440_d,mc.func_147110_a()),"png",Paths.get(shot+".png").toFile());say("fps "+Minecraft.func_175610_ah());}
  catch(Exception x){x.printStackTrace();}
  shot=null;
 }
}
