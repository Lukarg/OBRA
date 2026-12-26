package obra;
import java.nio.file.*;
import java.io.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import java.util.*;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.network.*;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraft.command.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import static obra.Engine.check;

@Mod(modid="obra",name="Obra",version=Obra.VERSION,acceptedMinecraftVersions="[1.12.2]",acceptableRemoteVersions="*")
public class Obra {
 static final SimpleNetworkWrapper channel=NetworkRegistry.INSTANCE.newSimpleChannel("obra20");
 @SidedProxy(clientSide="obra.Client",serverSide="obra.Obra$Proxy")
 public static Proxy proxy;
 public static final String VERSION="3.2.0";
 public static class Proxy {
  public void init(){}
  public void receive(Wire.Reply msg){}
 }
 @Mod.EventHandler public void init(FMLInitializationEvent e){
  channel.registerMessage(new ServerHandler(),Wire.Request.class,0,Side.SERVER);
  channel.registerMessage(new ClientHandler(),Wire.Reply.class,1,Side.CLIENT);
  MinecraftForge.EVENT_BUS.register(this);proxy.init();ObraTrace.loaded();
 }
 @Mod.EventHandler public void start(FMLServerStartingEvent e){e.registerServerCommand(new Cmd());}
 public static class ClientHandler implements IMessageHandler<Wire.Reply,IMessage>{
  public IMessage onMessage(Wire.Reply msg,MessageContext ctx){proxy.receive(msg);return null;}
 }
 public static class ServerHandler implements IMessageHandler<Wire.Request,IMessage>{
  final Wire.Upload upload=new Wire.Upload();
  public IMessage onMessage(Wire.Request msg,MessageContext ctx){
   EntityPlayerMP player=ctx.getServerHandler().field_147369_b;
   MinecraftServer server=player.func_184102_h();
   server.func_152344_a((Runnable)()->{
    if(server.func_184103_al().func_177451_a(player.func_110124_au())!=player)return;
    Wire.Reply reply=new Wire.Reply();
    try{
     Wire.Data q=msg.data();
     check(q.id!=null&&q.id.length()==36,"Solicitud inválida");
     reply.value.id=q.id;
     if(q.total!=0){
      Properties cfg=new Properties();
      try(InputStream f=Files.newInputStream(Paths.get("obra.properties"))){cfg.load(f);}
      check(server.func_71266_T()&&player.func_184812_l_()&&allowed(cfg).contains(player.func_110124_au().toString()),"Sin autorización");
      if(!upload.complete(q))return;
     }
     process(server,player,q,reply.value);
     if(reply.value.progress)return;
    }catch(Exception ex){ObraTrace.failure("request",ex);reply.value.error=true;reply.value.message=error(ex);}
    for(Wire.Reply frame:Wire.replies(reply))channel.sendTo(frame,player);
   });
   return null;
  }
 }
 /** Mods of the last server that said hello. The connection does not keep them for the client. */
 static volatile Map<String,String> greeting=Collections.emptyMap();
 @net.minecraftforge.fml.common.network.NetworkCheckHandler
 public boolean compatible(Map<String,String> mods,Side side){
  if(side==Side.SERVER)greeting=new HashMap<>(mods);
  return !mods.containsKey("obra")||VERSION.equals(mods.get("obra"));
 }
 static Active active;
 // A natural-looking block may have been placed by a player. Remember
 // explicit interactions separately from random ticks for this world session.
 static final Map<net.minecraft.world.World,Set<BlockPos>> placed=new WeakHashMap<>();
 @SubscribeEvent public void place(net.minecraftforge.event.world.BlockEvent.EntityPlaceEvent event){
  if(event.getWorld() instanceof net.minecraft.world.WorldServer){
   placed.computeIfAbsent(event.getWorld(),k->new HashSet<>()).add(event.getPos());
  }
 }
 @SubscribeEvent public void breakBlock(net.minecraftforge.event.world.BlockEvent.BreakEvent event){
  if(event.getWorld() instanceof net.minecraft.world.WorldServer){
   placed.computeIfAbsent(event.getWorld(),k->new HashSet<>()).add(event.getPos());
  }
 }
 @Mod.EventHandler public void stop(FMLServerStoppedEvent e){if(active!=null&&active.wall!=null)active.wall.stop();active=null;WallJob.recent.clear();}
 @SubscribeEvent public void tick(TickEvent.ServerTickEvent e){
  if(e.phase!=TickEvent.Phase.END){Cores.begin();return;}
  WallJob.expire();if(active==null)return;
  Active job=active;
  Wire.Reply out=new Wire.Reply();Wire.Data r=out.value;r.id=job.id;
  if(job.server.func_184103_al().func_177451_a(job.player.func_110124_au())!=job.player){if(job.wall!=null)job.wall.stop();if(job.sweep!=null)job.sweep.close();job.engine.g.release();active=null;return;}
  try{
   job.checkAccess();
   Engine engine=job.engine;
   if(job.wall!=null){
    job.totalTicks++;
    if(job.wall.tick(r)){
     ObraTrace.finished(job.wall,r,job.started,job.totalTicks);
     active=null;
     int[] footprint=r.footprint;fill(r,engine);if(footprint!=null)r.footprint=footprint;
     for(Wire.Reply frame:Wire.replies(out))channel.sendTo(frame,job.player);
    }else if(job.ticks++%8==0)channel.sendTo(out,job.player);
    return;
   }
   if(engine.capture!=null){
    Engine.Capture cap=engine.capture;
    if(!cap.step(Cores.budget())){
     if(job.ticks++%10==0){
      r.progress=true;r.percent=100*cap.cursor/cap.count;r.message="Leyendo terreno "+r.percent+"%";
      channel.sendTo(out,job.player);
     }
     return;
    }
    engine.publish(cap.target);active=null;fill(r,engine);
    if(job.designCapture)r.site=engine.s;
    r.message=(job.mark==null?"Selección lista":job.mark)+" · Hasta Y="+cap.area[4]+(cap.unknown>0?" · "+cap.unknown+" columnas sin leer":"");
    for(Wire.Reply frame:Wire.replies(out))channel.sendTo(frame,job.player);
    return;
   }
   if(job.sweep!=null){
    Sweep pass=job.sweep;
    if(job.cancel&&!job.restore){job.restore=true;pass.stop();}
    if(pass.step(Cores.budget())){
     active=null;
     if(!job.cancel){engine.s.hollow=pass.d;engine.s.b=null;}
     engine.scan(engine.s);engine.publish(engine.s);fill(r,engine);
     r.message=(job.cancel?"Detenido · ":"Perímetro listo · ")+pass.removed+" bloques · "+pass.entities+" entidades";
    }else{
     if(job.ticks++%10!=0)return;
     r.progress=true;r.paused=pass.paused;r.percent=pass.percent();
     r.message=(pass.paused?"Pausa":pass.index==pass.parts.size()?"Iluminando":"Vaciando")+" "+r.percent+"% · "+pass.removed+" bloques";
    }
    channel.sendTo(out,job.player);return;
   }
   if(job.replay!=null){
    if(!job.replay.step(Cores.budget())){
     if(job.ticks++%10!=0)return;
     r.progress=true;r.percent=(int)(100L*job.replay.at/Math.max(1,job.replay.cells.size()));r.message=(job.replay.undo?"Deshaciendo ":"Rehaciendo ")+r.percent+"%";
     channel.sendTo(out,job.player);return;
    }
    active=null;if(engine.s!=null)fill(r,engine);else history(r,engine);
    r.message=(job.replay.undo?"Deshecho":"Rehecho")+(job.replay.kept>0?" · "+job.replay.kept+" bloques cambiados después quedaron como están":"");
    channel.sendTo(out,job.player);return;
   }
   if(job.region!=null){
    Region work=job.region;if(job.cancel)work.cancel=true;
    if(!work.step(Cores.budget())){
     if(job.ticks++%10!=0)return;
     r.progress=true;r.paused=work.paused;r.percent=work.percent();r.message="Trabajando "+r.percent+"%";
    }else{
     active=null;history(r,engine);r.count=work.placed;r.message=work.result();
     if(work.go!=null)job.player.func_70634_a(work.go[0],work.go[1],work.go[2]);
    }
    channel.sendTo(out,job.player);return;
   }
   if(job.dig!=null){
    if(tickDig(job,r))channel.sendTo(out,job.player);
    return;
   }
   if(job.cancel){
    job.cancel=false;
    if(engine.batch.phase==0){r.error=true;r.message="Cancelado sin cambios";active=null;}
    else{
     if(engine.batch.phase==1)engine.batch.mark(engine.batch.cursor);
     engine.run("recuperar",null,0,0);job.restore=true;
    }
   }
   if(active!=null){
    if(engine.batch.work(4096,Cores.budget())){
     active=null;fill(r,engine);
     r.message=job.restore?"Restaurado":job.message!=null?job.message:"Listo · "+Engine.blocks(r.count);
    }else{
     if(job.ticks++%10!=0)return;
     r.percent=engine.batch.percent();r.progress=true;r.paused=engine.batch.paused;r.message=engine.batch.status();
    }
   }
  }catch(Exception ex){
   ObraTrace.failure("tick",ex);
   if(job.wall!=null){
    if(job.wall.batch!=null)r.conflict=job.wall.batch.conflict;
    job.wall.stop();
   }
   active=null;r.error=true;r.message=error(ex);
   if(job.sweep!=null){
    job.sweep.close();fill(r,job.engine);
    r.message="Detenido · "+job.sweep.removed+" bloques retirados · "+r.message;
   }
   if(job.dig!=null&&job.dig.stage==1&&!job.dig.recover&&Files.exists(job.dig.pending)){
    job.dig.journal.through=Math.min(job.dig.n,job.dig.cursor+1);
    try{Engine.save(job.dig.pending,job.dig.journal);}catch(IOException ignored){}
   }
   if(job.dig!=null&&Files.exists(job.dig.pending)){r.digPending=true;r.message="Vaciar > Recuperar · "+r.message;}
   if(WallArchive.pending(job.engine)||Files.exists(job.engine.dir.resolve("pending"))){
    r.partial=true;r.message="Usá /obra recuperar · "+r.message;
   }
  }finally{if(active==null)job.engine.g.release();}
  channel.sendTo(out,job.player);
 }
 static boolean tickDig(Active job,Wire.Data r)throws IOException{
  Excavation d=job.dig;
  if(job.cancel){
   job.cancel=false;
   if(d.stage==0){active=null;r.error=true;r.message="Cancelado sin cambios";return true;}
   if(d.stage==1){d.journal.through=d.cursor;Engine.save(d.pending,d.journal);}
   job.restore=true;
   d=job.dig=new Excavation(job.engine,d.g,"excRecuperar",null,null,null,null);
  }
  if(!d.work(Cores.budget())){
   if(job.ticks++%10!=0)return false;
   r.progress=true;r.message=d.status();r.percent=d.percent();r.paused=d.paused;return true;
  }
  active=null;fill(r,job.engine);
  if(d.preview){
   r.digReview=d.s.id;r.digChanges=d.s.changes;r.digRock=d.s.rock;
   r.digTiles=d.s.tiles.size();r.digMobs=d.s.mobs.size();
   r.message="Se conservan "+r.digRock+" de bedrock · "+r.digTiles+" bloques con NBT";
  }else r.message=d.recover?"Excavación recuperada":d.undo?"Sector restaurado":"Sector vacío · "+d.s.changes+" bloques";
  return true;
 }
 /** Block data we cannot restore. A plain red bed carries none, any other color does. */
 static boolean foreign(net.minecraft.tileentity.TileEntity te){
  return te!=null&&!(te instanceof net.minecraft.tileentity.TileEntityBed&&((net.minecraft.tileentity.TileEntityBed)te).func_193048_a()==net.minecraft.item.EnumDyeColor.RED);
 }
 static List<String> allowed(Properties c){return Arrays.asList(c.getProperty("player","").trim().split("\\s*,\\s*"));}
 static class Active {
  WallJob wall; Sweep sweep;Brush.Replay replay;Region region;boolean designCapture;String mark;
  Excavation dig;
  final MinecraftServer server;final EntityPlayerMP player;final Engine engine;final String id;
  final WorldServer world;final Properties config;
  final long started=System.nanoTime();
  int ticks,totalTicks;boolean cancel,restore;String message;
  Active(MinecraftServer srv,EntityPlayerMP p,Engine e,String key,Properties cfg){
   server=srv;player=p;engine=e;id=key;world=p.func_71121_q();config=cfg;restore=e.batch!=null&&e.batch.recovery;
  }
  void checkAccess()throws IOException{
   Properties now=new Properties();
   try(InputStream f=Files.newInputStream(Paths.get("obra.properties"))){now.load(f);}
   check(config.equals(now)&&player.func_184812_l_()&&server.func_71266_T()&&player.func_71121_q()==world&&
      server.func_71218_a(engine.dim)==world&&player.field_71093_bK==engine.dim,"Cambió la sesión o autorización");
  }
 }
 /** Works without A too, since brushes do not need one. */
 static void history(Wire.Data r,Engine engine){
  try{
   Brush b=new Brush(engine);Engine.State s=engine.s;
   r.canUndo=s!=null&&(s.prev!=null||s.wall!=null)||b.next(true)!=null;r.canRedo=engine.canRedo()||b.next(false)!=null;
  }catch(IOException ignored){}
 }
 static void fill(Wire.Data r,Engine engine){
  Engine.State s=engine.s;r.built=Ring.completed(engine);
  r.pieces=s.wall!=null&&s.wallPieces!=null?s.wallPieces:new TreeSet<String>(s.parts.values()).stream().limit(512).toArray(String[]::new);
  r.ring=s.ring;r.area=Engine.bounds(s,true);r.footprint=s.wall!=null?s.wallFoot:Bounds.of(s.design.keySet());
  r.wallAir=s.wallAir;r.wall=s.wall!=null||s.parts.containsValue("mural_pano");r.excavated=s.b==null&&s.hollow!=null&&s.hollow.w>=8&&s.hollow.h>=8;
  r.largeOnly=Engine.wide(s);if(r.excavated)r.area=WallArea.of(s).bounds();
  r.visible=WallArchive.visible(engine);
  if(r.visible!=null)r.canReview=true;
  r.partial=WallArchive.pending(engine)||Files.exists(engine.dir.resolve("pending"));
  if(r.partial)r.canReview=false;
  r.anchor=s.token;
  Path dir=engine.dir.resolve("excavaciones");
  r.digPending=Files.exists(dir.resolve("pending"));
  try{r.canDigUndo=!Excavation.head(dir.resolve("head")).isEmpty();}catch(IOException ignored){}
  history(r,engine);
  r.a=s.a;r.b=s.b;r.mode=s.mode;r.count=s.wall==null?s.design.size():s.wallCount;r.dim=s.dim;
 }
 static String error(Exception ex){
  String m=ex instanceof IllegalArgumentException?ex.getMessage():null;
  return m==null?"No se pudo completar la operación. Revisá la configuración y la selección.":m.substring(0,Math.min(m.length(),120));
 }
 static class Cmd extends CommandBase {
  public String func_71517_b(){return "obra";}
  public String func_71518_a(ICommandSender x){return "/obra a|b|capturar|estado|aire|todo|ver|confirmar|deshacer|recuperar";}
  public int func_82362_a(){return 0;}
  public void func_184881_a(MinecraftServer server,ICommandSender sender,String[] args){
   try{
    check(sender instanceof EntityPlayerMP,"Solo jugadores");
    Wire.Data q=new Wire.Data(),r=new Wire.Data();
    q.op=args.length==1?args[0]:"estado";
    if(args.length>0&&args[0].equals("pedir"))throw new IllegalArgumentException("Instalá Obra 2.0 en Prism y abrí el panel.");
    process(server,(EntityPlayerMP)sender,q,r);
    sender.func_145747_a(new TextComponentString(r.message));
   }catch(Exception ex){sender.func_145747_a(new TextComponentString("Obra: "+error(ex)));}
  }
 }
 static void process(MinecraftServer server,EntityPlayerMP p,Wire.Data q,Wire.Data r)throws IOException{
    String op=q.op;
    boolean wand=Wand.mark(op);
    if(wand)op=op.equals("marcaA")?"a":"b";
    Properties c=new Properties();
    check(Files.isRegularFile(Paths.get("obra.properties")),"Falta obra.properties en el servidor");
    try(InputStream f=Files.newInputStream(Paths.get("obra.properties"))){c.load(f);}
    for(String key:new String[]{"world","dim","zone","player"})check(c.getProperty(key)!=null,"Falta "+key+" en obra.properties");
    check("1.12.2".equals(server.func_71249_w())&&server.func_71266_T(),"Requiere 1.12.2 online-mode");
    String who=p.func_110124_au().toString();int turn=allowed(c).indexOf(who);
    check(p.func_184812_l_()&&turn>=0,"Requiere creativo y UUID autorizado");
    int primary=Integer.parseInt(c.getProperty("dim")),d=p.field_71093_bK;
    boolean secondary=primary==0&&d==-1&&c.getProperty("zoneNether")!=null;
    check(d==primary||secondary,"Dimensión no autorizada");
    check(!secondary||Excavation.isJob(op)||Arrays.asList("estado","a","b","pausar","retomar","cancelar","wallScan","wallPlan","confirmar","ver","deshacer","recuperar","aire","todo","editar","cargar").contains(op),"Nether habilitado para Vaciar y perímetros");
    r.dim=d;
    WorldServer w=p.func_71121_q();
    check(p.field_71093_bK==d&&w==server.func_71218_a(d),"Dimensión incorrecta");
    Path root=w.func_72860_G().func_75765_b().toPath().toRealPath();
    Path authorized=Paths.get(c.getProperty("world"));
    check(Files.isDirectory(authorized)&&root.equals(authorized.toRealPath()),"Revisá world en obra.properties");
    int[] zone=Arrays.stream(c.getProperty(secondary?"zoneNether":"zone").split(",")).map(String::trim).mapToInt(Integer::parseInt).toArray();
    check(zone.length==6&&zone[1]>=0&&zone[4]<=255&&zone[0]<=zone[3]&&zone[1]<=zone[4]&&zone[2]<=zone[5],"Zona inválida");
    if(active!=null){
     check(p==active.player,"Otro jugador está usando Obra. Probá cuando termine");
     check(active.id.equals(q.id),"Ya hay una edición activa");
     if(active.wall!=null){active.wall.control(op);active.ticks=0;r.progress=true;return;}
     check(active.engine.capture==null&&active.replay==null,"Esperá un momento");
     if(active.sweep!=null&&("pausar".equals(op)||"retomar".equals(op)))active.sweep.paused="pausar".equals(op);
     else if(active.region!=null&&("pausar".equals(op)||"retomar".equals(op)))active.region.paused="pausar".equals(op);
     else if(active.dig!=null&&("pausar".equals(op)||"retomar".equals(op)))active.dig.paused="pausar".equals(op);
     else if("pausar".equals(op))active.engine.batch.paused=true;
     else if("retomar".equals(op))active.engine.batch.paused=false;
     else if("cancelar".equals(op)&&!active.restore)active.cancel=true;
     active.ticks=0;r.progress=true;return;
    }
    int[] point=null;
    
    if(!wand&&q.a!=null&&(op.equals("a")||op.equals("b"))){
     check(q.dim==d&&q.a.length==3&&q.a[1]>=0&&q.a[1]<256&&w.func_175667_e(new BlockPos(q.a[0],q.a[1],q.a[2])),"Apuntá a un bloque cargado");
     point=q.a;
    }else if(op.equals("a")||op.equals("b")||op.equals("cima")){
     Vec3d eye=p.func_174824_e(1);
     Vec3d end;
     if(wand){
      check(q.id!=null&&p.func_184614_ca().func_77973_b()==net.minecraft.init.Items.field_151053_p,"Equipá el hacha de madera en la mano principal");
      double[] v=Wand.end(d,q.dim,q.a,q.hit,eye.field_72450_a,eye.field_72448_b,eye.field_72449_c);
      check(w.func_175667_e(new BlockPos(q.a[0],q.a[1],q.a[2])),"Bloque sin cargar");
      end=new Vec3d(v[0],v[1],v[2]);
     }else end=eye.func_178787_e(p.func_70676_i(1).func_186678_a(48));
     RayTraceResult hit=w.func_72933_a(eye,end);
     check(hit!=null&&hit.field_72313_a==RayTraceResult.Type.BLOCK,"Apuntá a un bloque a menos de 48");
     BlockPos b=hit.func_178782_a();
     point=new int[]{b.func_177958_n(),b.func_177956_o(),b.func_177952_p()};
     if(wand)check(Arrays.equals(q.a,point),"La mira quedó obstruida. Repetí el clic");
    }
    // Each player keeps their own selection, proposal and undo. The first listed keeps the original folder.
    Path project=turn==0?root:root.resolve("obra-jugadores").resolve(who);
    Path exchange=Paths.get(c.getProperty("box","obra-box")).resolve(secondary?"nether":"");
    Engine engine=new Engine(new Engine.Grid(){
     public boolean placed(int x,int y,int z){
      Set<BlockPos> positions=Obra.placed.get(w);
      return positions!=null&&positions.contains(new BlockPos(x,y,z));
     }
     public void markEdits(WallArea area,BitSet edited){
      Set<BlockPos> positions=Obra.placed.get(w);
      if(positions==null)return;
      for(BlockPos pos:positions){
       int col=area.at(pos.func_177958_n(),pos.func_177952_p()),y=pos.func_177956_o();
       if(col>=0&&y>=area.lo&&y<=area.hi)edited.set((col<<8)|y);
      }
     }
     boolean extended;
     final WallScan encoder=new WallScan();
     public void column(int x,int z,int low,int high,int[] values){
      net.minecraft.world.chunk.Chunk loaded=w.func_72863_F().func_186026_b(x>>4,z>>4);
      if(loaded==null&&extended&&ensure(x,z))loaded=w.func_72863_F().func_186026_b(x>>4,z>>4);
      encoder.column(loaded,x,z,low,high,values);
     }
     public void columns(int n,int[] x,int[] z,int low,int high,int[][] values){
      // Only the server thread may load. After that, reading is safe while it waits.
      net.minecraft.world.chunk.Chunk[] all=new net.minecraft.world.chunk.Chunk[n];
      for(int i=0;i<n;i++){
       if(i>0&&x[i]>>4==x[i-1]>>4&&z[i]>>4==z[i-1]>>4){all[i]=all[i-1];continue;}
       all[i]=w.func_72863_F().func_186026_b(x[i]>>4,z[i]>>4);
       if(all[i]==null&&extended&&ensure(x[i],z[i]))all[i]=w.func_72863_F().func_186026_b(x[i]>>4,z[i]>>4);
      }
      int groups=(n+31)/32;
      Cores.each(groups,g->{for(int i=g*32;i<Math.min(n,g*32+32);i++)encoder.column(all[i],x[i],z[i],low,high,values[i]);});
     }
     final Set<Long> absent=new HashSet<>(),temporary=new HashSet<>();
     public void extend(){extended=true;}
     public void release(){
      for(long key:temporary){
       int cx=(int)(key>>32),cz=(int)key;
       if(!w.func_184164_w().func_152621_a(cx,cz)){
        net.minecraft.world.chunk.Chunk loaded=w.func_72863_F().func_186026_b(cx,cz);
        if(loaded!=null)w.func_72863_F().func_189549_a(loaded);
       }
      }
      temporary.clear();
     }
     boolean ensure(int x,int z){
      int cx=x>>4,cz=z>>4;
      long key=((long)cx<<32)|(cz&0xffffffffL);
      if(absent.contains(key))return false;
      // Load existing chunk data only. Never generate unseen land for a design.
      if(w.func_72863_F().func_186028_c(cx,cz)==null){absent.add(key);return false;}
      temporary.add(key);return true;
     }
     public int packed(int x,int y,int z){
      BlockPos b=new BlockPos(x,y,z);
      if(!w.func_175667_e(b)&&(!extended||!ensure(x,z)))return WallBlocks.UNKNOWN;
      try{
       int code=encoder.code(w.func_180495_p(b));
       return code<0||w.func_175625_s(b)!=null?WallBlocks.LOCKED:code;
      }catch(RuntimeException ex){return WallBlocks.UNKNOWN;}
     }
     public String read(int x,int y,int z){
      BlockPos b=new BlockPos(x,y,z);
      if(!w.func_175667_e(b)&&(!extended||!ensure(x,z)))return "?";
      try{
       IBlockState st=w.func_180495_p(b);Block block=st.func_177230_c();
       if(block==net.minecraft.init.Blocks.field_150350_a)return "0:0";
       int m=block.func_176201_c(st);
       return Block.func_149682_b(block)+":"+m+(foreign(w.func_175625_s(b))||block.func_176203_a(m)!=st?"!":"");
      }catch(RuntimeException ex){return "error";}
     }
     public boolean holds(int id,int m){
      Block b=Block.func_149729_e(id);if(b==net.minecraft.init.Blocks.field_150350_a)return id==0&&m==0;
      try{IBlockState st=b.func_176203_a(m);return b.func_176201_c(st)==m&&!b.func_149716_u();}catch(RuntimeException ex){return false;}
     }
     public boolean write(int x,int y,int z,int id,int m){
      return w.func_180501_a(new BlockPos(x,y,z),Block.func_149729_e(id).func_176203_a(m),2);
     }
    },project,turn==0?exchange:exchange.resolve(who),d,zone);
    if(engine.s!=null&&engine.s.columns!=null)engine.g.extend();
    try{
    ReviewContext.checkAction(engine,q);
    if("estado".equals(op)&&engine.s!=null&&(WallArchive.pending(engine)||Files.exists(engine.dir.resolve("pending")))){
     fill(r,engine);r.message="Hay una obra parcial · Usá Recuperar";return;
    }
    if(wand)Wand.protect(engine.s,q.op);
    r.digPending=Files.exists(engine.dir.resolve("excavaciones/pending"));
    check(!r.digPending||"estado".equals(op)||"excRecuperar".equals(op),"Vaciar > Recuperar primero");
    check(!WallArchive.pending(engine)||"recuperar".equals(op)||"estado".equals(op),"Obra parcial. Usá /obra recuperar");
    if("pincel".equals(op)){
     check(q.id!=null&&q.dim==d,"Cambiaste de dimensión. Volvé a tomar el pincel");
     check(!Files.exists(engine.dir.resolve("pending")),"Usá /obra recuperar");
     r.count=new Brush(engine).paint(q.message);r.message=Engine.blocks(r.count);return;
    }
    if("comando".equals(op)){
     check(q.id!=null&&q.dim==d,"Cambiaste de dimensión. Marcá de nuevo");
     check(!Files.exists(engine.dir.resolve("pending")),"Usá /obra recuperar");
     Active job=new Active(server,p,engine,q.id,c);
     job.region=new Region(engine,q.message,new double[]{p.field_70165_t,p.field_70163_u+p.func_70047_e(),p.field_70161_v,p.field_70177_z,p.field_70125_A});
     active=job;r.progress=true;return;
    }
    if(q.id!=null&&("deshacer".equals(op)||"rehacer".equals(op))&&!Files.exists(engine.dir.resolve("pending"))){
     Path stroke=new Brush(engine).next("deshacer".equals(op));
     if(stroke!=null){
      Active job=new Active(server,p,engine,q.id,c);
      job.replay=new Brush.Replay(engine,stroke,"deshacer".equals(op));active=job;r.progress=true;return;
     }
    }
    if(WallJob.handles(engine,op)){
     Active job=new Active(server,p,engine,q.id,c);
     job.wall=new WallJob(engine,q);active=job;r.progress=true;return;
    }
    if(secondary&&Arrays.asList("confirmar","ver","deshacer","recuperar","editar").contains(op))throw new IllegalArgumentException("Falta un proyecto de perímetro en el Nether");
    if(engine.s!=null&&engine.s.wall!=null)
     check(Arrays.asList("estado","a","aire","todo","capturar","cargar").contains(op),"Usá el pedido para editar el perímetro o iniciá otra selección");
    if("b".equals(op)&&engine.s!=null&&engine.s.ring==null&&engine.s.prev==null&&!Files.exists(engine.dir.resolve("pending"))){
     Engine.State selection=Engine.copy(engine.s);selection.b=point;selection.hollow=null;
     check(engine.inside(point),"B fuera de zona");
     if(WallArchive.attach(engine,selection)){
      engine.publish(selection);fill(r,engine);r.message="Perímetro recuperado · Podés editarlo";return;
     }
     if(Engine.wide(selection)){
      selection.columns=null;selection.low=null;selection.scan.clear();engine.publish(selection);
      fill(r,engine);r.message="Perímetro · Pedí un piso, paredes o piezas";return;
     }
    }
    if(engine.s!=null&&("capturar".equals(op)||"disenar".equals(op))&&(Engine.wide(engine.s)||engine.s.wall!=null)){
     check(!"disenar".equals(op),"Abrí Estudio para diseñar en el perímetro");
     fill(r,engine);r.message="El contorno se actualiza al diseñar";return;
    }
    if(Excavation.isJob(op)){
     check(q.id!=null,"Usá la pestaña Vaciar");
     Active job=new Active(server,p,engine,q.id,c);
     if("excTodo".equals(op)){
      job.sweep=new Sweep(engine,new WorldDig(w),q.dig,q.dim,q.anchor,q.digConsent);
      active=job;r.progress=true;return;
     }
     job.dig=new Excavation(engine,new WorldDig(w),op,q.dig,q.anchor,q.digReview,q.digConsent);
     job.restore=job.dig.recover;active=job;r.progress=true;return;
    }

    if(Arrays.asList("perimetro","cima","salir","tramo","cercano").contains(op)){
     check(q.id!=null&&engine.s!=null,"Marcá A en el centro del piso");
     check(!Files.exists(engine.dir.resolve("pending")),"Usá /obra recuperar");
     if(op.equals("cima")){
      r.height=point[1]-engine.s.a[1];check(r.height>=4&&r.height<=255,"Apuntá al borde superior");
      fill(r,engine);r.message="Altura medida: "+r.height;return;
     }
     if(op.equals("salir")){
      Ring.leave(engine);fill(r,engine);r.message="Tramos guardados · Centro A conservado";return;
     }
     if(op.equals("perimetro")||op.equals("cercano")){
      Ring.validate(engine.s,q.ring);
      if(op.equals("cercano"))q.ring[4]=Ring.nearest(q.ring,p.field_70165_t-engine.s.a[0],p.field_70161_v-engine.s.a[2]);
      Ring.select(engine,q.ring);fill(r,engine);
      r.message="Tramo "+(r.ring[4]+1)+"/"+Ring.count(r.ring)+" · Acercate al recuadro";return;
     }
     String problem=Ring.prepare(engine);
     if(problem!=null){fill(r,engine);r.message=problem;return;}
     op="ver";
    }
    if(engine.s!=null&&engine.s.ring!=null)check(!Arrays.asList("proponer","disenar","pieza","editar").contains(op),"Cerrá el perímetro para usar el taller");
    if("cargar".equals(op)){
     check(q.id!=null,"Usá el panel");Editor.load(engine,q.plan);
     r.count=q.plan.blocks.size();r.message=r.count+" bloques listos para colocar";return;
    }
    if("editar".equals(op)&&engine.s==null&&Editor.opening(q.message)!=null){
     int[] here=Editor.opening(q.message);check(engine.inside(here),"Fuera de la zona permitida");
     engine.g.extend();engine.run("a",here,p.field_70177_z,p.field_70125_A);
    }
    if("editar".equals(op)&&q.message!=null&&q.message.matches("guardar [a-z0-9_]{1,20}")){
     check(q.id!=null&&engine.s!=null,"Primero marcá A");
     r.ghost=Diff.FILE+Diff.pack(new Editor(engine,q.message).group(q.message.substring(8)));
     fill(r,engine);r.message=q.message.substring(8);return;
    }
    if("editar".equals(op)){
     check(q.id!=null&&engine.s!=null&&!Files.exists(engine.dir.resolve("pending")),"Revisá la selección o recuperá");
     Editor editor=new Editor(engine,q.message);
     if(Editor.instant(q.message)){r.message=editor.rename();fill(r,engine);return;}
     Engine.Plan plan=editor.plan();
     engine.validatePlan(plan);Engine.save(engine.box.resolve("plan.json"),plan);op="ver";
    }
    if("pieza".equals(op)||"restaurar".equals(op)){
     check(engine.s!=null&&!Files.exists(engine.dir.resolve("pending")),"Revisá la selección o recuperá");
     Engine.Plan plan="pieza".equals(op)?engine.piece(q.message):engine.reset();
     engine.validatePlan(plan);Engine.save(engine.box.resolve("plan.json"),plan);op="ver";
    }
    if("proponer".equals(op)){
     check(q.id!=null&&engine.s!=null&&q.plan!=null&&!q.plan.undo&&q.plan.blocks!=null&&
       !q.plan.blocks.isEmpty(),"El diseño no tiene bloques.");
     check(!Files.exists(engine.dir.resolve("pending")),"Usá /obra recuperar");
     Editor.complete(engine.s,q.plan);
     engine.validatePlan(q.plan);WallArchive.replaceDraft(engine,null);
     Engine.save(engine.box.resolve("plan.json"),q.plan);
     op="ver";
    }
    if(q.id!=null&&op.equals("confirmar")){
     Engine.Tx tx=Engine.load(engine.dir.resolve("review"),Engine.Tx.class);
     check(q.review!=null&&q.review.equals(tx.review),"Revisá de nuevo el plano");
    }
    boolean capture="disenar".equals(op);
    if(capture)op="capturar";
    if(op.equals("estado")&&engine.s==null){history(r,engine);r.message="Apuntá a un bloque y marcá A";return;}
    boolean edit=op.equals("confirmar")||op.equals("deshacer")||op.equals("rehacer")||op.equals("recuperar");
    check(!edit||q.id!=null,"Para editar usá el cliente Obra 2.0");
    if(q.id!=null&&engine.beginCapture(op,point,p.field_70177_z,p.field_70125_A)){
     active=new Active(server,p,engine,q.id,c);active.designCapture=capture;
     if(wand)active.mark=op.toUpperCase(Locale.ROOT)+" marcada en "+Arrays.toString(point);
     r.progress=true;return;
    }
    engine.deferred=edit;
    r.message=engine.run(op,point,p.field_70177_z,p.field_70125_A);
    if(wand)r.message=op.toUpperCase(Locale.ROOT)+" marcada en "+Arrays.toString(point)+("a".equals(op)?" · Clic derecho para B":" · Selección lista");
    if(engine.batch!=null){
     active=new Active(server,p,engine,q.id,c);active.message="deshacer".equals(op)?"Deshecho":"rehacer".equals(op)?"Rehecho":null;r.progress=true;return;
    }
    if(q.id!=null){

     r.canReview=op.equals("ver")||(op.equals("estado")&&engine.s.wall==null&&engine.hasPlan());
     if(capture)r.site=engine.s;
     fill(r,engine);
     if(op.equals("ver")){
      Engine.Tx tx=Engine.load(engine.dir.resolve("review"),Engine.Tx.class);
      r.review=tx.review;r.footprint=Bounds.of(tx.after.design.keySet());
      Set<String> changes=Engine.keys(tx.before,tx.after);
      changes.removeIf(k->Objects.equals(Engine.value(tx.before,k),Engine.value(tx.after,k)));
      r.changes=Bounds.of(changes);
      if(q.shape)r.ghost=Diff.encode(tx.before,tx.after);
     }
    }
    }finally{if(active==null||active.engine!=engine)engine.g.release();}
 }
}
