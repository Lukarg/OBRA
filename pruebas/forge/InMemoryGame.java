package obra;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.network.*;
import net.minecraft.server.management.*;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.*;
import net.minecraftforge.fml.common.network.internal.FMLProxyPacket;
import net.minecraftforge.fml.relauncher.Side;
import static obra.Engine.check;

/** Replace only the network transport. Both Forge codecs, request handlers and
 * the registered tick subscriber remain the ones in the installed Obra JAR. */
final class InMemoryGame extends Obra.Proxy {
 final ArrayDeque<Wire.Reply> replies=new ArrayDeque<>();
 final ForgeLab.Server server;
 final WorldServer world;
 EntityPlayerMP player;
 final FMLEmbeddedChannel client=NetworkRegistry.INSTANCE.getChannel("obra20",Side.CLIENT);
 final FMLEmbeddedChannel remote=NetworkRegistry.INSTANCE.getChannel("obra20",Side.SERVER);
 Wire.Data site=new Wire.Data();
 boolean attached=true;
 int received;
 class Loop extends ChannelOutboundHandlerAdapter {
  final FMLEmbeddedChannel peer;
  Loop(FMLEmbeddedChannel p){peer=p;}
  @Override public void write(ChannelHandlerContext ctx,Object obj,ChannelPromise result){
   try{
    FMLProxyPacket packet=(FMLProxyPacket)obj;
    check(packet.channel().equals("obra20"),"Canal incorrecto");
    received++;peer.writeInbound(packet);peer.checkException();result.setSuccess();
   }catch(Throwable t){t.printStackTrace();result.setFailure(t);}
  }
 }
 @Override public void receive(Wire.Reply msg){replies.add(msg);}
 InMemoryGame(ForgeLab.Server s,WorldServer w)throws Exception{
  server=s;world=w;
  s.func_184105_a(new PlayerList(s){
   @Override public EntityPlayerMP func_177451_a(UUID id){
    return attached&&player!=null&&player.func_110124_au().equals(id)?player:null;
   }
  });
  use(join("ObraLab"));
  client.pipeline().addAfter("fml:outbound","obra:test-to-server",new Loop(remote));
  remote.pipeline().addAfter("fml:outbound","obra:test-to-client",new Loop(client));
  Obra.proxy=this;
  authorize(player.func_110124_au().toString());
 }
 void authorize(String players)throws Exception{
  Files.write(Paths.get("obra.properties"),("player="+players+"\nworld=lab\nbox=exchange\ndim=0\nzone=0,64,0,95,127,95\n").getBytes("UTF-8"));
 }
 EntityPlayerMP join(String name){
  PlayerInteractionManager interaction=new PlayerInteractionManager(world);
  EntityPlayerMP p=new EntityPlayerMP(server,world,new GameProfile(UUID.randomUUID(),name),interaction);
  new NetHandlerPlayServer(server,new NetworkManager(EnumPacketDirection.SERVERBOUND),p);
  interaction.func_73076_a(GameType.CREATIVE);
  p.func_184611_a(EnumHand.MAIN_HAND,new ItemStack(Items.field_151053_p));
  return p;
 }
 /** Whose screen we are at from here on. */
 void use(EntityPlayerMP p){player=p;remote.attr(NetworkRegistry.NET_HANDLER).set(p.field_71135_a);}
 void twoPlayers(int[] initial,Object nbt)throws Exception{
  EntityPlayerMP first=player,second=join("Otro");
  Path mine=Paths.get("lab/obra-0/current");byte[] before=Files.readAllBytes(mine);
  use(second);site=new Wire.Data();Obra.proxy=this;
  check(send(request("estado")).error,"Entró un jugador sin permiso");
  authorize(first.func_110124_au()+", "+second.func_110124_au());
  check(run(request("estado")).anchor==null,"Se mezclaron los proyectos");
  Desktop app=new Desktop();app.click(0,48,64,48);app.ask("casa de prueba 1");app.settle();
  app.send("confirmar");
  for(int i=0;i<5000&&Obra.active==null;i++)app.step();
  check(Obra.active!=null,"No empezó la obra");
  Wire.Data q=request("estado");
  try{Obra.process(server,first,q,new Wire.Data());throw new AssertionError("Dos obras a la vez");}
  catch(IllegalArgumentException ex){check(ex.getMessage().startsWith("Otro jugador"),ex.getMessage());}
  app.settle();check(app.info.contains("Listo")&&!Arrays.equals(initial,snapshot()),"No construyó el segundo: "+app.info);
  check(Arrays.equals(before,Files.readAllBytes(mine)),"Cambió el proyecto del primero");
  check(Files.exists(Paths.get("lab/obra-jugadores/"+second.func_110124_au()+"/obra-0/current")),"Falta la carpeta del segundo");
  use(first);app=new Desktop();app.send("estado");app.settle();
  check(new String(before,"UTF-8").contains(app.site.anchor),"El primero perdió su proyecto");
  use(second);app=new Desktop();app.send("estado");app.settle();app.send("deshacer");app.settle();
  compare(initial,nbt,"Falló deshacer del segundo: "+app.info);
  use(first);
  System.out.println("PASS dos jugadores, cada uno con su proyecto y su deshacer");
 }
 Wire.Data request(String op){Wire.Data q=new Wire.Data();q.id=Engine.uuid();q.op=op;q.anchor=site.anchor;q.dim=site.dim;return q;}
 Wire.Data send(Wire.Data q)throws Exception{
  Wire.Request frame=new Wire.Request();frame.value=q;
  for(Wire.Request part:Wire.frames(frame))Obra.channel.sendToServer(part);
  Wire.Download down=new Wire.Download();
  for(int i=0;i<6000;i++){
   client.checkException();remote.checkException();
   while(!replies.isEmpty()){
    Wire.Data r=down.accept(replies.remove().data());if(r==null||r.progress)continue;
    check(q.id.equals(r.id),"ID incorrecto");
    System.out.println(q.op+" · "+i+" ticks · "+r.message);
    if(!r.error)site=r;
    return r;
   }
   if(Obra.active==null)throw new AssertionError("No llegó la respuesta de "+q.op);
   MinecraftForge.EVENT_BUS.post(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
   if(Obra.active!=null&&Obra.active.wall!=null&&Obra.active.wall.future!=null)Thread.sleep(2);
  }
  throw new AssertionError("No terminó "+q.op);
 }
 Wire.Data run(Wire.Data q)throws Exception{Wire.Data r=send(q);check(!r.error,r.message);return r;}
 void click(int button,int x,int y,int z)throws Exception{
  player.func_70080_a(x+.5,y+1,z+.5,0,90);
  Wire.Data q=request(button==0?"marcaA":"marcaB");
  q.a=new int[]{x,y,z};q.hit=new double[]{x+.5,y+1,z+.5};
  Wire.Data r=run(q);
  check(Arrays.equals(button==0?r.a:r.b,q.a),"La marca no coincide");
 }
 final BlockPos chest=new BlockPos(16,78,33);
 void set(int x,int y,int z,int id,int m){
  world.func_180501_a(new BlockPos(x,y,z),net.minecraft.block.Block.func_149729_e(id).func_176203_a(m),2);
 }
 net.minecraft.nbt.NBTTagCompound tile(){
  return world.func_175625_s(chest).func_189515_b(new net.minecraft.nbt.NBTTagCompound());
 }
 void prepare(){
  for(int x=0;x<96;x++)for(int z=0;z<96;z++){
   boolean pit=x>=16&&x<80&&z>=16&&z<80;
   int top=pit?64:x>=80&&z>=25&&z<50?96:90;
   for(int y=64;y<=top;y++)set(x,y,z,1,0);
  }
  // Removing the log marks leaves for decay before the next cell is written.
  // These are actual 1.12.2 blocks. Don't simulate the flag in the Forge test.
  for(int y=97;y<=100;y++)set(80,y,35,17,0);
  set(80,101,35,18,0);set(81,101,35,18,0);
  set(80,96,36,2,0);
  set(15,90,63,9,0);
  set(78,88,79,7,0);
  set(16,78,33,54,2);
  ((net.minecraft.tileentity.TileEntityChest)world.func_175625_s(chest)).func_70299_a(2,new ItemStack(Items.field_151053_p));
 }
 int[] snapshot(){
  int[] out=new int[96*96*64];int n=0;
  for(int x=0;x<96;x++)for(int z=0;z<96;z++)for(int y=64;y<=127;y++){
   net.minecraft.block.state.IBlockState st=world.func_180495_p(new BlockPos(x,y,z));
   net.minecraft.block.Block b=st.func_177230_c();
   out[n++]=net.minecraft.block.Block.func_149682_b(b)*16+b.func_176201_c(st);
  }
  return out;
 }
 // Same controller and process code as Prism. Replace the window and GL calls only.
 final class Desktop extends Workshop {
  final java.util.concurrent.ConcurrentLinkedQueue<Runnable> events=new java.util.concurrent.ConcurrentLinkedQueue<>();
  WallView ghost;
  Desktop(){session=this;Obra.proxy=this;}
  void clientThread(Runnable r){events.add(r);}
  Object connection(){return this;}
  void note(String s){info=s;System.out.println("Taller · "+s);}
  void profile(boolean b){}
  void save(){}
  boolean hasGhost(){return ghost!=null;}
  void clearGhost(){ghost=null;}
  void drawGhost(WallView v){ghost=v;}
  void clearText(){}
  int[][] cells;
  void drawShape(int[][] c){cells=c;}
  void take(Hold h){hold=h;}
  int[] target(){return null;}
  float yaw(){return 0;}int[] feet(){return new int[]{0,64,0};}
  void brushFailed(){}String answer(String m){return m;}
  Path files(){return Paths.get("schematics");}
  String resolve(java.util.Map<String,Object> s){return null;}
  String seen(){return null;}
  void step()throws Exception{
   client.checkException();remote.checkException();
   if(Obra.active!=null)MinecraftForge.EVENT_BUS.post(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
   Runnable r;while((r=events.poll())!=null)r.run();
   if(running||rendering!=null||Obra.active!=null&&Obra.active.wall!=null&&Obra.active.wall.future!=null)Thread.sleep(1);
  }
  void settle()throws Exception{
   for(int i=0;i<75000;i++){
    step();if(!busy()&&Obra.active==null&&events.isEmpty())return;
   }
   throw new AssertionError("Sin respuesta · "+status());
  }
  void click(int button,int x,int y,int z)throws Exception{
   player.func_70080_a(x+.5,y+1,z+.5,0,90);
   Wand action=new Wand(button,dimension,new int[]{x,y,z},new double[]{x+.5,y+1,z+.5});
   send(action.op,null,action);settle();
   check(Arrays.equals(button==0?site.a:site.b,action.block),"La marca no coincide");
  }
  void design(String prompt,double[] hit)throws Exception{
   look=hit;ask(prompt);settle();verifyView();
   check(wallBrief.water==90&&wallBrief.bottom==65&&wallBrief.top==90,"Cota inesperada");
   if(hit!=null)check(wallBrief.module>0,"Mira sin intersección");
  }
  void exportView(String name)throws Exception{
   check(ghost!=null&&preview!=null,"Falta el plano");
   Files.write(Paths.get("plano-"+name+".png"),Base64.getDecoder().decode(preview));
  }
  void verifyView(){
   check(review!=null&&site.canReview&&ghost!=null&&preview!=null,"Falta vista: "+info);
   check(ghost.top==90&&ghost.bottom==65,"Altura de vista");
   check(ghost.get(ghost.a.at(48,48),78)==0,"Se ocupó el centro");
  }
  void commit()throws Exception{
   send("confirmar");settle();
   check(info.contains("Listo")&&review==null&&text.isEmpty(),"No se confirmó: "+info);
  }
 }
 void compare(int[] expected,Object nbt,String operation){
  int[] actual=snapshot();int diff=0;
  for(int i=0;i<actual.length;i++)if(actual[i]!=expected[i]){
   int x=i/64/96,z=i/64%96,y=64+i%64;
   if(diff++<10)System.out.println("Diferencia "+x+","+y+","+z+" antes "+expected[i]/16+":"+expected[i]%16+" ahora "+actual[i]/16+":"+actual[i]%16);
  }
  check(diff==0,operation+" · estados distintos "+diff);
  check(tile().equals(nbt),operation+" · cambió el cofre");
 }
 /** Real beds: two halves with block data, placed, turned and undone like any other block. */
 void beds(Desktop app,int[] initial,Object nbt)throws Exception{
  app.send("estado");app.settle();site=app.site;Obra.proxy=this;
  String head="{\"token\":\""+site.anchor+"\",\"blocks\":{\"48,65,50\":\"26:0\"",tail="},\"parts\":{\"48,65,50\":\"cama\"";
  Path plan=Paths.get("exchange/plan.json");
  Files.write(plan,(head+tail+"}}").getBytes("UTF-8"));
  Wire.Data r=send(request("ver"));
  check(r.error&&r.message.contains("Cama incompleta")&&Arrays.equals(initial,snapshot()),"Se aceptó media cama: "+r.message);
  Files.write(plan,(head+",\"48,65,51\":\"26:8\""+tail+",\"48,65,51\":\"cama\"}}").getBytes("UTF-8"));
  r=run(request("ver"));Wire.Data q=request("confirmar");q.review=r.review;run(q);bed(48,50,0);bed(48,51,8);
  // Neighbors notified, as when somebody builds next to it.
  world.func_175685_c(new BlockPos(48,65,51),net.minecraft.init.Blocks.field_150348_b,true);bed(48,50,0);bed(48,51,8);
  int[] built=snapshot();
  Obra.proxy=app;app.send("estado");app.settle();app.ask("giralo 90 grados");app.settle();app.commit();
  check(!Arrays.equals(built,snapshot()),"No giró la cama");bed(46,48,1);bed(45,48,9);
  app.send("deshacer");app.settle();compare(built,nbt,"Falló deshacer el giro de la cama");
  app.send("deshacer");app.settle();compare(initial,nbt,"Falló deshacer la cama");
  check(world.func_175625_s(new BlockPos(48,65,50))==null,"Quedaron datos de la cama");
  System.out.println("PASS camas reales, media cama rechazada, giro y dos deshacer");
 }
 void order(Desktop app,String what,boolean moves)throws Exception{
  // In the hand nothing is written until the click. A button applies at once.
  int[] was=snapshot();app.cells=null;app.hold=Hold.move("prueba");app.edit(what);app.settle();app.hold=null;
  check(Arrays.equals(was,snapshot()),"Escribió antes de confirmar: "+what);
  check((app.review!=null&&app.cells!=null)==moves,what+" · "+app.info);
  if(moves)app.commit();
 }
 /** By hand and without AI: a shape, stairs somebody else built, both moved and undone in the real game. */
 void editor(Desktop app,Object nbt)throws Exception{
  use(player);app=new Desktop();
  for(int x=60;x<63;x++)for(int y=65;y<67;y++)set(x,y,60,y==66?53:5,y==66?2:0);
  int[] start=snapshot();app.click(0,48,64,48);
  check("todo".equals(app.site.mode),"El nuevo sitio debe permitir reemplazo");
  app.send("aire");app.settle();
  order(app,"forma cupula 98:0 9 5 1 40 64 40",true);check(app.cells.length>60,"Cúpula chica");int[] dome=snapshot();
  order(app,"repetir cupula_1 1 0 0",true);int[] twin=snapshot();app.edit("mover cupula_2 0 3 1");app.settle();check(app.review==null&&!Arrays.equals(twin,snapshot()),"El botón no aplicó: "+app.info);
  app.send("deshacer");app.settle();compare(twin,nbt,"Falló deshacer el botón: "+app.info);check(app.site.canRedo,"Sin rehacer");
  app.send("rehacer");app.settle();check(!Arrays.equals(twin,snapshot())&&!app.site.canRedo,"No rehizo: "+app.info);
  app.edit("mover cupula_1 0 -1 0");app.settle();check(app.review==null&&app.info.contains("Ocupado"),"Atravesó el piso: "+app.info);
  app.send("todo");app.settle();
  order(app,"separar 61 65 60",false);order(app,"separar 61 66 60",false);order(app,"unir seleccion_2 seleccion_1",false);
  check(Arrays.asList(app.site.pieces).contains("seleccion_1"),"Falta la pieza tomada");
  order(app,"girar seleccion_1 90",true);
  net.minecraft.block.state.IBlockState st=world.func_180495_p(new BlockPos(61,66,59));
  check(st.func_177230_c().func_176201_c(st)==1&&world.func_175623_d(new BlockPos(60,66,60)),"No giró la escalera tomada · "+st);
  for(int i=0;i<3;i++){app.send("deshacer");app.settle();}
  compare(dome,nbt,"Falló deshacer lo tomado: "+app.info);
  app.send("deshacer");app.settle();compare(start,nbt,"Falló deshacer la cúpula: "+app.info);
  for(int x=60;x<63;x++)for(int y=65;y<67;y++)set(x,y,60,0,0);
  // One drag with a brush, next to the chest and the water, taken back as a single step.
  int[] ground=snapshot();
  for(int i=0;i<12;i++){app.order="pincel subir 8 9 30 "+(65+i/3)+" 34 1:0 77";app.send("pincel");app.settle();}
  check(!Arrays.equals(ground,snapshot())&&app.site.canUndo,"No subió el terreno: "+app.info);
  app.send("deshacer");app.settle();compare(ground,nbt,"Falló deshacer el pincel: "+app.info);
  app.send("rehacer");app.settle();check(!Arrays.equals(ground,snapshot()),"No rehizo el pincel");app.send("deshacer");app.settle();compare(ground,nbt,"Falló deshacer otra vez");
  // A file bigger than one packet.
  Engine.Plan file=new Engine.Plan();file.token="archivo";file.blocks=new TreeMap<>();
  for(int i=0;i<1200;i++)file.blocks.put(i%10+","+i/100+","+i/10%10,i%3==0?"98:0":"5:1");
  app.loaded=new Schematic();app.loaded.w=10;app.loaded.h=12;app.loaded.l=10;app.loaded.blocks.putAll(file.blocks);app.loadedName="Cubo.schematic";
  app.send("cargar",file);app.settle();check(app.hold!=null&&"cubo".equals(app.hold.file),"No llegó el archivo: "+app.info);
  String place=app.hold.order(new int[]{48,64,48});app.hold=null;app.edit(place);app.settle();
  check(app.site.count>=1200,"No colocó el archivo: "+app.info);app.edit("guardar cubo_1");app.settle();
  Path saved=Paths.get("schematics/cubo_1.schematic");for(int i=0;i<200&&!Files.exists(saved);i++)Thread.sleep(20);
  try(java.io.InputStream in=Files.newInputStream(saved)){check(Schematic.read(in,m->null).blocks.equals(file.blocks),"El archivo guardado es otro");}
  app.send("deshacer");app.settle();compare(ground,nbt,"Falló deshacer el archivo: "+app.info);
  System.out.println("PASS editor a mano, holograma, bloques tomados del mundo, pincel, archivo, deshacer y rehacer");
 }
 void bed(int x,int z,int meta){
  BlockPos p=new BlockPos(x,65,z);net.minecraft.block.state.IBlockState st=world.func_180495_p(p);
  check(net.minecraft.block.Block.func_149682_b(st.func_177230_c())==26&&st.func_177230_c().func_176201_c(st)==meta
    &&world.func_175625_s(p) instanceof net.minecraft.tileentity.TileEntityBed,"Falta la cama en "+x+","+z+" · "+st);
 }
 void start()throws Exception{
  run(request("estado"));
  prepare();
  Desktop app=new Desktop();
  app.click(0,12,90,12);app.click(1,83,90,83);
  int[] beforeStroke=snapshot();
  app.order="pincel lapiz 1 10 38 65 38 98:0 190";app.send("pincel");app.settle();
  int[] initial=snapshot();Object nbt=tile();
  check(!Arrays.equals(initial,beforeStroke),"Falta el trazo anterior");
  // Cold chat after reconnect. The controller must obtain the active site on its own.
  app=new Desktop();app.design("Hacé una muralla gótica rodeando el perímetro",null);
  check(app.fallback&&app.usage.contains("0 tokens"),"Falta indicación de respaldo");
  check(Arrays.equals(initial,snapshot()),"Escritura antes de confirmar");
  app.exportView("agua");
  String id=app.review,png=app.preview;
  app.send("estado");app.settle();app.verifyView();check(app.review.equals(id),"Estado perdió la vista");
  app.text="otro pedido";app.send("confirmar");app.settle();
  check(app.review==null&&Arrays.equals(initial,snapshot()),"Se aplicó una vista anterior");
  app=new Desktop();app.send("estado");app.settle();
  check(app.site.canReview&&app.review==null,"Se confirmó sin recuperar la vista");
  app.send("ver");app.settle();app.verifyView();
  check(id.equals(app.review)&&png.equals(app.preview),"Cambió la vista tras reconectar");
  site=app.site;Obra.proxy=this;
  Wire.Data invalid=request("confirmar");invalid.review=Engine.uuid();
  check(send(invalid).error&&Arrays.equals(initial,snapshot()),"Se aceptó una revisión incorrecta");
  invalid=request("confirmar");invalid.review=id;invalid.dim=-1;
  check(send(invalid).error&&Arrays.equals(initial,snapshot()),"Se aceptó una dimensión incorrecta");
  Obra.proxy=app;app.commit();
  check(snapshot()[(80*96+36)*64+(90-64)]==32,"No se trasladó el césped");
  set(80,90,36,3,0); // grass dies between confirmation and the next prompt
  int[] built=snapshot();
  check(!Arrays.equals(initial,built)&&app.site.count>0&&tile().equals(nbt),"Obra ausente o inventario alterado");
  check(built[(80*96+35)*64+(101-64)]==0&&built[(80*96+35)*64+(100-64)]==0,"Quedó follaje en la ladera");
  app.order="pincel lapiz 1 10 39 65 38 98:0 190";app.send("pincel");app.settle();
  check(!Arrays.equals(built,snapshot()),"Falta el trazo posterior");
  app.send("deshacer");app.settle();compare(built,nbt,"Saltó el trazo posterior");
  app.send("a");app.settle();
  // Re-select the same opposite corners in reverse, as after switching projects.
  app.click(0,83,90,83);app.click(1,12,90,12);
  check(app.site.wall&&app.site.count>0,"No se volvió a adjuntar el proyecto");
  app.design("invertí el degradado",null);app.commit();
  int[] painted=snapshot();
  check(!Arrays.equals(built,painted),"No cambió la paleta");
  check(painted[(80*96+36)*64+(90-64)]==48,"Repintar alteró la ladera actualizada");
  app.design("sacá los pilares de este tramo",new double[]{48.5,72,48.5,0,0,-1});app.commit();
  check(!Arrays.equals(painted,snapshot()),"No cambió el paño");
  for(int[] expected:new int[][]{painted,built,initial}){
   app.send("deshacer");app.settle();
   compare(expected,nbt,"Estado distinto tras deshacer");
  }
  app.send("deshacer");app.settle();compare(beforeStroke,nbt,"No recuperó el trazo anterior");
  initial=beforeStroke;
  System.out.println("PASS hoja junto al tronco, césped entre pedidos, pincel antes y después de tres revisiones y deshacer");
  app.design("Hacé una muralla gótica rodeando el perímetro",null);
  String rejected=app.review;
  app.design("Hacé una muralla industrial rodeando el perímetro",null);
  check(!Files.exists(Paths.get("lab/obra-0/monumentos",rejected+".bin")),"Propuesta descartada aún en disco");
  app.send("confirmar");
  for(int j=0;j<5000;j++){
   app.step();if(Obra.active!=null&&Obra.active.wall!=null&&Obra.active.wall.batch!=null&&Obra.active.wall.batch.phase==1&&Obra.active.wall.batch.cursor>0)break;
  }
  check(!Arrays.equals(snapshot(),initial),"No se alcanzó la fase parcial");
  app.control("pausar");app.step();check(app.paused,"No se pausó");
  int[] paused=snapshot();
  for(int j=0;j<12;j++)app.step();
  check(Arrays.equals(paused,snapshot()),"Se escribió durante la pausa");
  app.control("retomar");app.step();
  attached=false;app.step();attached=true;
  check(Obra.active==null,"No se liberó la sesión");
  app=new Desktop();app.send("estado");app.settle();
  check(app.site.partial&&!app.site.canReview,"La obra parcial no aparece en el Taller");
  app.send("recuperar");app.settle();
  check(Arrays.equals(initial,snapshot())&&tile().equals(nbt)&&!app.site.partial,"Recuperación incompleta");
  System.out.println("PASS cambio de proyecto, reemplazo de borrador, pausa, desconexión y recuperación");
  app.click(0,48,64,48);
  app.ask("casa de prueba 1");app.settle();
  check(app.review!=null&&app.preview!=null&&app.lastLocal&&Arrays.equals(initial,snapshot()),"Casa sin vista o anticipada: "+app.info);
  app.commit();int[] house=snapshot();
  check(!Arrays.equals(house,initial),"Casa vacía");
  app.ask("giralo 90 grados");app.settle();
  check(app.review!=null&&app.lastLocal&&Arrays.equals(house,snapshot()),"Rotación inesperada: "+app.info);
  app.commit();
  check(!Arrays.equals(house,snapshot()),"No giró la casa");
  for(int[] expected:new int[][]{house,initial}){
   app.send("deshacer");app.settle();
   compare(expected,nbt,"Falló deshacer casa: "+app.info);
  }
  System.out.println("PASS casa, rotación de 90 grados y dos deshacer sobre el mismo suelo");
  String prompt="casa de prueba 2";
  BuildPermit grant=new BuildPermit(app,prompt);
  app.ask(prompt);app.permit=grant;app.settle();
  check(app.permit==null&&app.site.count>0&&!Arrays.equals(initial,snapshot()),"Autorización no aplicada "+app.info);
  app.send("deshacer");app.settle();compare(initial,nbt,"Fallo automático");
  app.ask(prompt);app.settle();
  check(Arrays.equals(initial,snapshot())&&app.review!=null,"Se reutilizó un permiso");
  app.click(0,48,64,48);
  System.out.println("PASS permiso por pedido sin reuso y deshacer automático");
  beds(app,initial,nbt);
  editor(app,nbt);
  twoPlayers(initial,nbt);
  System.out.println("PASS Taller + Forge · "+received+" paquetes · A/B, chat en frío, Java, vista, reconexión, tres revisiones, agua, cofre y tres deshacer");
 }
}
