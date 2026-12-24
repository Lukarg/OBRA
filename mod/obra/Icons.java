package obra;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import java.util.*;

final class Icons {
 static final Map<String,ItemStack> stacks=new HashMap<>();
 /** These blocks exist without an inventory icon. Draw a lookalike item, or the block texture itself. */
 static String lookalike(String key){
  switch(key){
   case "44:2":return "126:0";
   case "99:14":return "99:0";case "100:14":return "100:0";
   case "100:0":return "mushroom_block_inside";case "100:15":return "mushroom_block_skin_stem";
  }
  return key;
 }
 static String name(String key){
  Item item=Item.func_150898_a(Block.func_149729_e(Editor.id(key)));
  return item==null?key:new ItemStack(item,1,Editor.meta(key)).func_82833_r();
 }
 static String draw(Palette.Entry e,int x,int y){
  String look=lookalike(e.key);
  if(look.startsWith("mushroom")){
   Minecraft mc=Minecraft.func_71410_x();
   mc.func_110434_K().func_110577_a(TextureMap.field_110575_b);GlStateManager.func_179131_c(1,1,1,1);
   new Gui().func_175175_a(x,y,mc.func_147117_R().func_110572_b("minecraft:blocks/"+look),16,16);
   return e.key.equals("100:0")?"Poros de hongo":"Tallo de hongo";
  }
  ItemStack stack=stacks.get(e.key);
  if(stack==null){
   String[] part=look.split(":");int id=Integer.parseInt(part[0]),meta=Integer.parseInt(part[1]);
   Item item=id==9?Item.func_150899_d(326):Item.func_150898_a(Block.func_149729_e(id));
   stack=new ItemStack(item,1,id==18||id==161?meta%4:meta);
   stacks.put(e.key,stack);
  }
  GlStateManager.func_179126_j();
  RenderHelper.func_74520_c();
  try{Minecraft.func_71410_x().func_175599_af().func_180450_b(stack,x,y);}
  finally{RenderHelper.func_74518_a();GlStateManager.func_179097_i();}
  return e.id==9?"Agua":stack.func_82833_r();
 }
}
