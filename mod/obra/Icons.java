package obra;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import java.util.*;

final class Icons {
 static final Map<String,ItemStack> stacks=new HashMap<>();
 static String draw(Palette.Entry e,int x,int y){
  ItemStack stack=stacks.get(e.key);
  if(stack==null){
   Item item=e.id==9?Item.func_150899_d(326):Item.func_150898_a(Block.func_149729_e(e.id));
   stack=new ItemStack(item,1,e.id==18||e.id==161?e.meta%4:e.meta);
   stacks.put(e.key,stack);
  }
  net.minecraft.client.renderer.GlStateManager.func_179126_j();
  RenderHelper.func_74520_c();
  try{Minecraft.func_71410_x().func_175599_af().func_180450_b(stack,x,y);}
  finally{RenderHelper.func_74518_a();net.minecraft.client.renderer.GlStateManager.func_179097_i();}
  return e.id==9?"Agua":stack.func_82833_r();
 }
}
