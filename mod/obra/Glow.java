package obra;

import java.util.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.chunk.Chunk;

/**
 * Light around a finished hole. The game follows each change up to 17 blocks, which is enough for one block and not for
 * thousands at once, so this takes out every light that may have lost its lamp and lets the real ones spread again.
 */
final class Glow {
 private static final int[][] SIDE={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
 final Set<Long> touched=new HashSet<>();
 private final ArrayDeque<int[]> gone=new ArrayDeque<>();
 private final ArrayDeque<BlockPos> lamps=new ArrayDeque<>(),sun=new ArrayDeque<>();
 private WorldServer w;
 private Chunk last;
 private Chunk chunk(BlockPos p){
  int cx=p.func_177958_n()>>4,cz=p.func_177952_p()>>4;
  if(last==null||last.field_76635_g!=cx||last.field_76647_h!=cz)last=w.func_72863_F().func_186026_b(cx,cz);
  return last;
 }
 /** -1 outside the world or where nothing is loaded. */
 private int get(EnumSkyBlock kind,BlockPos p){
  if(p.func_177956_o()<0||p.func_177956_o()>255)return -1;
  Chunk c=chunk(p);return c==null?-1:c.func_177413_a(kind,p);
 }
 private void set(EnumSkyBlock kind,BlockPos p,int value){
  Chunk c=chunk(p);c.func_177431_a(kind,p,value);c.func_76630_e();
  touched.add(WorldDig.name(c.field_76635_g,c.field_76647_h));
 }
 private static int through(EnumSkyBlock kind,IBlockState s){
  int n=s.func_185891_c();return kind==EnumSkyBlock.BLOCK&&n>=15&&s.func_185906_d()>0?1:Math.max(1,n);
 }
 /** x,y,z is an open block and u,v,t the one next to it that stays. */
 void edge(WorldServer world,int x,int y,int z,int u,int v,int t,boolean sky){
  w=world;BlockPos out=new BlockPos(u,v,t);
  dark(out,get(EnumSkyBlock.BLOCK,out));
  if(sky&&get(EnumSkyBlock.SKY,out)>=0&&get(EnumSkyBlock.SKY,out)<14)sun.add(new BlockPos(x,y,z));
 }
 private void dark(BlockPos p,int level){
  if(level<=0)return;
  set(EnumSkyBlock.BLOCK,p,0);gone.add(new int[]{p.func_177958_n(),p.func_177956_o(),p.func_177952_p(),level});
  int own=chunk(p).func_177435_g(p).func_185906_d();
  if(own>0)relight.put(p,own);
 }
 private final Map<BlockPos,Integer> relight=new LinkedHashMap<>();
 void spread(WorldServer world){
  w=world;last=null;
  for(int[] c;(c=gone.poll())!=null;)for(int[] d:SIDE){
   BlockPos p=new BlockPos(c[0]+d[0],c[1]+d[1],c[2]+d[2]);int level=get(EnumSkyBlock.BLOCK,p);
   if(level>=c[3])lamps.add(p);else dark(p,level);
  }
  for(Map.Entry<BlockPos,Integer> e:relight.entrySet())if(get(EnumSkyBlock.BLOCK,e.getKey())<e.getValue()){
   set(EnumSkyBlock.BLOCK,e.getKey(),e.getValue());lamps.add(e.getKey());
  }
  relight.clear();
  grow(EnumSkyBlock.BLOCK,lamps);grow(EnumSkyBlock.SKY,sun);last=null;
 }
 private void grow(EnumSkyBlock kind,ArrayDeque<BlockPos> queue){
  for(BlockPos p;(p=queue.poll())!=null;){
   int level=get(kind,p);if(level<2)continue;
   for(int[] d:SIDE){
    BlockPos q=p.func_177982_a(d[0],d[1],d[2]);int now=get(kind,q);
    if(now<0||now>=level-1)continue;
    int next=level-through(kind,chunk(q).func_177435_g(q));
    if(next>now){set(kind,q,next);queue.add(q);}
   }
  }
 }
}
