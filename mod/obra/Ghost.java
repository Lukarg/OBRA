package obra;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import org.lwjgl.opengl.*;

/** The proposal inside the world, with the real block models. Red boxes mark what goes away. Never writes a block. */
final class Ghost implements IBlockAccess {
 static final int[][] SIDE={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
 final World world;
 final int[][] cells;
 final Map<BlockPos,IBlockState> next=new HashMap<>();
 final List<List<BlockPos>> sections;
 final int[] lists;
 final int[] box={Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MIN_VALUE,Integer.MIN_VALUE,Integer.MIN_VALUE};
 Ghost(World w,int[][] cells){
  this.cells=cells;
  world=w;Map<Long,List<BlockPos>> group=new LinkedHashMap<>();
  for(int[] c:cells){
   BlockPos p=new BlockPos(c[0],c[1],c[2]);
   next.put(p,Block.func_149729_e(c[3]).func_176203_a(c[4]));
   group.computeIfAbsent((c[0]>>4)*4000037L+(c[2]>>4)*31L*4000037L+(c[1]>>4),k->new ArrayList<>()).add(p);
   if(c[3]!=0)for(int i=0;i<3;i++){box[i]=Math.min(box[i],c[i]);box[i+3]=Math.max(box[i+3],c[i]);}
  }
  sections=new ArrayList<>(group.values());lists=new int[sections.size()];
 }
 void release(){for(int i=0;i<lists.length;i++)if(lists[i]!=0){GL11.glDeleteLists(lists[i],1);lists[i]=0;}}
 public TileEntity func_175625_s(BlockPos p){return null;}
 public int func_175626_b(BlockPos p,int least){return 15<<20|15<<4;}
 public IBlockState func_180495_p(BlockPos p){IBlockState s=next.get(p);return s==null?world.func_180495_p(p):s;}
 public boolean func_175623_d(BlockPos p){return Block.func_149682_b(func_180495_p(p).func_177230_c())==0;}
 public Biome func_180494_b(BlockPos p){return world.func_180494_b(p);}
 public int func_175627_a(BlockPos p,EnumFacing f){return 0;}
 public WorldType func_175624_G(){return world.func_175624_G();}
 /** Forge adds this one when the game loads, so the compiler does not see it in the interface. */
 public boolean isSideSolid(BlockPos p,EnumFacing side,boolean fallback){return func_180495_p(p).func_177230_c().func_149730_j(func_180495_p(p));}

 static int id(IBlockState s){return Block.func_149682_b(s.func_177230_c());}
 void mesh(Minecraft mc,List<BlockPos> cells){
  // Far from the world origin a float cannot hold the position. Everything is relative to the section.
  BlockPos o=cells.get(0);
  Tessellator t=Tessellator.func_178181_a();BufferBuilder b=t.func_178180_c();
  b.func_181668_a(GL11.GL_QUADS,DefaultVertexFormats.field_176600_a);
  b.func_178969_c(-o.func_177958_n(),-o.func_177956_o(),-o.func_177952_p());
  for(BlockPos p:cells){IBlockState s=next.get(p);if(id(s)!=0&&id(s)!=26)mc.func_175602_ab().func_175018_a(s,p,this,b);}
  t.func_78381_a();b.func_178969_c(0,0,0);
  // Beds are drawn by an entity in 1.12, and air has no model.
  GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glBegin(GL11.GL_QUADS);
  for(BlockPos p:cells){
   int kind=id(next.get(p));if(kind!=0&&kind!=26)continue;
   if(kind==0)GL11.glColor3f(1,.25f,.18f);else GL11.glColor3f(.72f,.16f,.14f);
   double e=kind==0?.004:0,top=kind==0?1+e:.56;
   for(int[] d:SIDE){
    IBlockState near=next.get(p.func_177982_a(d[0],d[1],d[2]));
    if(kind==0&&near!=null&&id(near)==0)continue;
    int x=p.func_177958_n()-o.func_177958_n(),y=p.func_177956_o()-o.func_177956_o(),z=p.func_177952_p()-o.func_177952_p();
    face(x-e,y-e,z-e,x+1+e,y+top,z+1+e,d);
   }
  }
  GL11.glEnd();GL11.glEnable(GL11.GL_TEXTURE_2D);
 }
 static void face(double x,double y,double z,double X,double Y,double Z,int[] d){
  if(d[0]!=0){double a=d[0]>0?X:x;v(a,y,z);v(a,Y,z);v(a,Y,Z);v(a,y,Z);}
  else if(d[1]!=0){double a=d[1]>0?Y:y;v(x,a,z);v(X,a,z);v(X,a,Z);v(x,a,Z);}
  else{double a=d[2]>0?Z:z;v(x,y,a);v(X,y,a);v(X,Y,a);v(x,Y,a);}
 }
 static void v(double x,double y,double z){GL11.glVertex3d(x,y,z);}
 void draw(Minecraft mc,int[] ahead){
  RenderManager camera=mc.func_175598_ae();
  // Bound before saving the state, so the game's own record of the texture stays true.
  mc.func_110434_K().func_110577_a(TextureMap.field_110575_b);
  GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);GL11.glPushMatrix();
  try{
   GL13.glActiveTexture(GL13.GL_TEXTURE1);GL11.glDisable(GL11.GL_TEXTURE_2D);
   GL13.glActiveTexture(GL13.GL_TEXTURE0);GL11.glEnable(GL11.GL_TEXTURE_2D);
   GL11.glDisable(GL11.GL_LIGHTING);GL11.glDisable(GL11.GL_CULL_FACE);GL11.glEnable(GL11.GL_DEPTH_TEST);
   GL11.glEnable(GL11.GL_ALPHA_TEST);GL11.glAlphaFunc(GL11.GL_GREATER,.1f);
   GL11.glEnable(GL11.GL_BLEND);GL14.glBlendColor(0,0,0,.72f);GL11.glBlendFunc(GL11.GL_CONSTANT_ALPHA,GL11.GL_ONE_MINUS_CONSTANT_ALPHA);
   GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);GL11.glPolygonOffset(-1,-2);
   int budget=6000;
   for(int i=0;i<lists.length;i++){
    if(lists[i]==0){
     if(budget<=0)continue;
     budget-=sections.get(i).size();
     lists[i]=GL11.glGenLists(1);GL11.glNewList(lists[i],GL11.GL_COMPILE);mesh(mc,sections.get(i));GL11.glEndList();
    }
    BlockPos o=sections.get(i).get(0);
    GL11.glPushMatrix();GL11.glTranslated(o.func_177958_n()-camera.field_78730_l,o.func_177956_o()-camera.field_78731_m,o.func_177952_p()-camera.field_78728_n);
    GL11.glCallList(lists[i]);GL11.glPopMatrix();
   }
   if(ahead!=null&&box[0]<=box[3]){GL11.glTranslated(-camera.field_78730_l,-camera.field_78731_m,-camera.field_78728_n);arrows(ahead);}
  }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
 }
 /** Red X, green Y, blue Z. The axis the wheel would use now is thick. */
 void arrows(int[] ahead){
  GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_BLEND);GL11.glDisable(GL11.GL_DEPTH_TEST);
  double[] c=new double[3];double reach=2;
  for(int i=0;i<3;i++){c[i]=(box[i]+box[i+3]+1)/2.0;reach=Math.max(reach,(box[i+3]-box[i]+1)/2.0+2);}
  for(int axis=0;axis<3;axis++)for(int s=-1;s<=1;s+=2){
   boolean on=ahead[axis]==s;
   GL11.glLineWidth(on?6:2);GL11.glBegin(GL11.GL_LINES);
   if(on)GL11.glColor3f(1,.85f,.3f);else GL11.glColor3f(axis==0?.9f:.25f,axis==1?.85f:.25f,axis==2?.95f:.25f);
   double[] tip=c.clone();tip[axis]+=s*reach;v(c[0],c[1],c[2]);v(tip[0],tip[1],tip[2]);
   for(int k=0;k<4;k++){
    double[] q=tip.clone();q[axis]-=s*.7;q[(axis+1+k%2)%3]+=k<2?.35:-.35;
    v(tip[0],tip[1],tip[2]);v(q[0],q[1],q[2]);
   }
   GL11.glEnd();
  }
 }
}
