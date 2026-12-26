package obra;

import net.minecraft.init.Bootstrap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.*;
import net.minecraft.world.storage.WorldInfo;
import net.minecraft.world.chunk.storage.AnvilSaveHandler;
import net.minecraft.server.management.PlayerList;
import net.minecraft.util.datafix.DataFixesManager;
import net.minecraft.profiler.Profiler;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.network.*;
import net.minecraftforge.fml.relauncher.Side;
import java.io.File;
import java.net.Proxy;

public final class ForgeLab {
 static class Server extends MinecraftServer {
  final Thread main=Thread.currentThread();
  public boolean func_152345_ab(){return main==Thread.currentThread();}
  Server(){super(new File("."),Proxy.NO_PROXY,DataFixesManager.func_188279_a(),null,null,null,null);}
  public boolean func_71197_b(){return true;}
  public boolean func_71225_e(){return true;}
  public GameType func_71265_f(){return GameType.CREATIVE;}
  public EnumDifficulty func_147135_j(){return EnumDifficulty.PEACEFUL;}
  public boolean func_71199_h(){return true;}
  public int func_110455_j(){return 0;}
  public boolean func_181034_q(){return true;}
  public boolean func_183002_r(){return false;}
  public boolean func_71262_S(){return false;}
  public boolean func_181035_ah(){return false;}
  public boolean func_82356_Z(){return false;}
  public String func_71206_a(GameType mode,boolean b){return "";}
 }
 public static void main(String[] args){
  boolean ok=false;
  try{run();System.out.println("PASS ForgeLab");ok=true;}
  catch(Throwable t){t.printStackTrace();}
  FMLCommonHandler.instance().exitJava(ok?0:1,false);
 }
 static void run()throws Exception{
  Bootstrap.func_151354_b();
  Server s=new Server();s.func_71229_d(true);
  FMLCommonHandler fml=FMLCommonHandler.instance();
  fml.onServerStart(s);
  fml.onServerStarted();
  if(!Loader.isModLoaded("obra"))throw new AssertionError("Falta Obra");
  System.out.println("Loaded Obra "+s.func_71249_w()+" online "+s.func_71266_T());
  for(Side side:Side.values()){
   FMLEmbeddedChannel c=NetworkRegistry.INSTANCE.getChannel("obra20",side);
   System.out.println("Canal "+side+" "+c.pipeline().names());
  }

  s.func_184105_a(new PlayerList(s){});
  WorldSettings settings=new WorldSettings(42,GameType.CREATIVE,false,false,WorldType.field_77138_c);
  int size=Integer.getInteger("obra.size",0);
  if(size>0)settings.func_82750_a("3;minecraft:bedrock,60*minecraft:stone,2*minecraft:dirt,minecraft:grass;1;");
  WorldServer w=new WorldServer(s,new AnvilSaveHandler(new File("."),"lab",true,DataFixesManager.func_188279_a()),new WorldInfo(settings,"lab"),0,new Profiler());
  s.field_71305_c=new WorldServer[]{w};w.func_175643_b();
  System.out.println("WorldServer "+w.func_72860_G().func_75765_b().getName());
  if(size==-1){
   WorldServer nether=new WorldServerMulti(s,w.func_72860_G(),-1,w,new Profiler());
   nether.func_175643_b();s.field_71305_c=new WorldServer[]{w,nether};
   new NetherGame(new InMemoryGame(s,nether)).run();return;
  }
  if(size==-2){for(int i=0;i<8;i++)new LightGame(w).run(i%5,i%3==1);return;}
  InMemoryGame game=new InMemoryGame(s,w);
  if(size>0)new LargeGame(game).run(size);
  else game.start();
 }
}
