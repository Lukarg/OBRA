package obra;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.util.math.BlockPos;
import static obra.WallBlocks.*;

/** Server-thread-only state encoding. Avoid allocating BlockPos/string objects for 67M voxels. */
final class WallScan {
 // One for each thread, so several can read different columns while the server waits.
 private final ThreadLocal<IdentityHashMap<IBlockState,Integer>> known=ThreadLocal.withInitial(IdentityHashMap::new);
 int code(IBlockState state){return code(known.get(),state);}
 private static int code(IdentityHashMap<IBlockState,Integer> lookup,IBlockState state){
  Integer cached=lookup.get(state);if(cached!=null)return cached;
  int out=LOCKED;
  try{
   Block b=state.func_177230_c();int id=Block.func_149682_b(b),m=b.func_176201_c(state);
   if(id==0)out=0;
   else if(id>0&&id<=255&&m>=0&&m<16&&b.func_176203_a(m)==state&&!b.func_149716_u())out=id*16+m;
  }catch(RuntimeException ignored){}
  lookup.put(state,out);return out;
 }
 void column(Chunk chunk,int x,int z,int low,int high,int[] target){
  if(chunk==null){Arrays.fill(target,low,high+1,UNKNOWN);return;}
  IdentityHashMap<IBlockState,Integer> lookup=known.get();
  ExtendedBlockStorage[] sections=chunk.func_76587_i();
  Arrays.fill(target,low,high+1,0);
  for(int l=low>>4;l<=high>>4;l++){
   ExtendedBlockStorage sec=sections[l];if(sec==null)continue;
   int end=Math.min(high,(l<<4)+15);
   for(int y=Math.max(low,l<<4);y<=end;y++){
    target[y]=code(lookup,sec.func_177485_a(x&15,y&15,z&15));
   }
  }
  for(BlockPos pos:chunk.func_177434_r().keySet())
   if(pos.func_177958_n()==x&&pos.func_177952_p()==z&&pos.func_177956_o()>=low&&pos.func_177956_o()<=high)
    target[pos.func_177956_o()]=LOCKED;
 }
}
