package obra;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;

/** Inclusive voxel bounds. No world reads or block changes in the render pass. */
final class Selection {
 static void draw(Minecraft mc,Wire.Data s,DigSpec dig){
  if(s.area==null||mc.field_71439_g==null||mc.field_71439_g.field_71093_bK!=s.dim)return;
  RenderManager camera=mc.func_175598_ae();
  GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
  GL11.glPushMatrix();
  try{
   GL11.glTranslated(-camera.field_78730_l,-camera.field_78731_m,-camera.field_78728_n);
   GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_LIGHTING);
   GL11.glDisable(GL11.GL_FOG);GL11.glDisable(GL11.GL_ALPHA_TEST);
   GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
   GL11.glDepthMask(false);
   for(int pass=0;pass<2;pass++){
    if(pass==0)GL11.glDisable(GL11.GL_DEPTH_TEST);else GL11.glEnable(GL11.GL_DEPTH_TEST);
    float alpha=pass==0?.19f:.96f;
    GL11.glLineWidth(1.5f);
    if(dig!=null&&s.a!=null){
     int x=s.a[0]-dig.w/2,z=s.a[2]-dig.h/2;
     outline(new int[]{x,dig.start(),z,x+dig.w-1,dig.end(s.dim),z+dig.h-1},0xffbd58,alpha,false);
     outline(Bounds.block(s.a),0x45baff,alpha,false);
     contour(s,dig,alpha);continue;
    }
    if(s.ring!=null&&s.a!=null)rim(s,alpha);
    outline(s.area,0x53ebc4,alpha,true);
    GL11.glLineWidth(2.5f);
    outline(s.footprint,0xffbd58,alpha,false);
    if(s.conflict!=null&&s.conflict.length==3){
     GL11.glLineWidth(4);outline(Bounds.block(s.conflict),0xff2424,alpha,false);
    }
    outline(Bounds.block(s.a),0x45baff,alpha,false);
    outline(Bounds.block(s.b),0xff65b0,alpha,false);
   }
  }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
 }
 // Build merged boundary segments once per change, not once per render pass.
 static DigSpec cached;
 static int width,depth,kind;
 static String ink;
 static final java.util.List<int[]> edges=new java.util.ArrayList<>();
 static void contour(Wire.Data s,DigSpec d,float alpha){
  if(cached!=d||width!=d.w||depth!=d.h||kind!=d.kind||!d.ink.equals(ink)){
   cached=d;width=d.w;depth=d.h;kind=d.kind;ink=d.ink;edges.clear();
   for(int axis=0;axis<2;axis++){
    boolean horizontal=axis==0;
    int rows=horizontal?depth:width,length=horizontal?width:depth;
    for(int i=0;i<=rows;i++){
     int from=-1;
     for(int j=0;j<=length;j++){
      boolean boundary=j<length&&(horizontal?
        d.contains(j,i)!=d.contains(j,i-1):d.contains(i,j)!=d.contains(i-1,j));
      if(boundary&&from<0)from=j;
      if(!boundary&&from>=0){
       edges.add(horizontal?new int[]{from,i,j,i}:new int[]{i,from,i,j});
       from=-1;
      }
     }
    }
   }
  }
  int x=s.a[0]-d.w/2,z=s.a[2]-d.h/2;
  double y=s.a[1]+1.02;
  GL11.glBegin(GL11.GL_LINES);
  GL11.glColor4f(.3f,.95f,.75f,alpha);
  for(int[] e:edges)line(x+e[0],y,z+e[1],x+e[2],y,z+e[3]);
  GL11.glEnd();
 }
 static void rim(Wire.Data s,float alpha){
  int[] r=s.ring;if(r.length!=5||r[0]<16||r[0]>256)return;
  int n=Ring.count(r);
  GL11.glBegin(GL11.GL_LINES);
  for(int i=0;i<n;i++){
   boolean done=s.built!=null&&s.built.length==n&&s.built[i];
   if(r[4]==i)GL11.glColor4f(1,.75f,.3f,alpha);
   else GL11.glColor4f(.3f,done?.95f:.52f,done?.72f:1f,alpha*.7f);
   double px=0,pz=0;
   for(int j=0;j<=8;j++){
    double a=2*Math.PI*(i+j/8.0)/n,u=Math.sin(a),v=-Math.cos(a);
    double radius=r[2]==0?r[0]:r[0]/Math.max(Math.abs(u),Math.abs(v));
    double x=s.a[0]+radius*u,z=s.a[2]+radius*v,y=s.a[1]+1;
    if(j>0){line(px,y,pz,x,y,z);line(px,y+r[1],pz,x,y+r[1],z);}
    else line(x,y,z,x,y+r[1],z);
    px=x;pz=z;
   }
  }
  GL11.glEnd();
 }
 /** Brush edge. On the ground it follows the relief. */
 static void ring(Minecraft mc,int[] c,int r,boolean ball){
  RenderManager camera=mc.func_175598_ae();
  GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);GL11.glPushMatrix();
  try{
   GL11.glTranslated(c[0]+.5-camera.field_78730_l,-camera.field_78731_m,c[2]+.5-camera.field_78728_n);
   GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_LIGHTING);GL11.glDisable(GL11.GL_FOG);GL11.glDisable(GL11.GL_DEPTH_TEST);
   GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
   GL11.glLineWidth(2.5f);GL11.glColor4f(1,.74f,.3f,.95f);
   for(int axis=0;axis<(ball?3:1);axis++){
    GL11.glBegin(GL11.GL_LINE_LOOP);
    for(int i=0;i<64;i++){
     double a=Math.PI*i/32,u=(r-(ball?.5:0))*Math.cos(a),v=(r-(ball?.5:0))*Math.sin(a);
     if(ball)GL11.glVertex3d(axis==1?0:u,c[1]+.5+(axis==0?0:axis==1?u:v),axis==2?0:v);
     else GL11.glVertex3d(u,floor(mc,(int)Math.floor(c[0]+.5+u),c[1],(int)Math.floor(c[2]+.5+v))+1.06,v);
    }
    GL11.glEnd();
   }
  }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
 }
 /** Where the symmetry axes stand: an upright sheet of thin lines through the center. */
 static void axes(Minecraft mc,int mirror,int[] c){
  RenderManager camera=mc.func_175598_ae();
  GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);GL11.glPushMatrix();
  try{
   GL11.glTranslated(c[0]+.5-camera.field_78730_l,c[1]-camera.field_78731_m,c[2]+.5-camera.field_78728_n);
   GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_LIGHTING);GL11.glDisable(GL11.GL_FOG);
   GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
   GL11.glLineWidth(2);GL11.glColor4f(.4f,.9f,.75f,.55f);GL11.glBegin(GL11.GL_LINES);
   for(int axis=1;axis<3;axis++)if((mirror&axis)>0)for(int i=-32;i<=32;i+=4){
    double u=axis==1?0:i,v=axis==1?i:0;GL11.glVertex3d(u,0,v);GL11.glVertex3d(u,12,v);
    if(i<32&&i%8==0)for(int h=0;h<=12;h+=4){GL11.glVertex3d(u,h,v);GL11.glVertex3d(axis==1?0:i+8,h,axis==1?i+8:0);}
   }
   GL11.glEnd();
  }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
 }
 /** The two points of the // commands and the exact box between them. */
 static void points(Minecraft mc,int[] a,int[] b,boolean box){
  if(!box)return;RenderManager camera=mc.func_175598_ae();
  GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);GL11.glPushMatrix();
  try{
   GL11.glTranslated(-camera.field_78730_l,-camera.field_78731_m,-camera.field_78728_n);
   GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_LIGHTING);GL11.glDisable(GL11.GL_FOG);
   GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
   for(int pass=0;pass<2;pass++){
    if(pass==0)GL11.glDisable(GL11.GL_DEPTH_TEST);else GL11.glEnable(GL11.GL_DEPTH_TEST);float alpha=pass==0?.25f:1;
    GL11.glLineWidth(2.5f);outline(Bounds.block(a),0x45baff,alpha,false);outline(Bounds.block(b),0xff65b0,alpha,false);
    if(a!=null&&b!=null){int[] c=new int[6];for(int i=0;i<3;i++){c[i]=Math.min(a[i],b[i]);c[i+3]=Math.max(a[i],b[i]);}outline(c,0xffe45c,alpha,false);}
   }
  }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
 }
 static int floor(Minecraft mc,int x,int y,int z){
  for(int d=0;d<=16;d++)for(int s=-1;s<=1;s+=2){
   int at=y+d*s;if(at<1||at>254)continue;
   if(solid(mc,x,at,z)&&!solid(mc,x,at+1,z))return at;
  }
  return y;
 }
 static boolean solid(Minecraft mc,int x,int y,int z){
  net.minecraft.block.material.Material m=mc.field_71441_e.func_180495_p(new net.minecraft.util.math.BlockPos(x,y,z)).func_185904_a();
  return m.func_76220_a()&&m!=net.minecraft.block.material.Material.field_151584_j&&m!=net.minecraft.block.material.Material.field_151575_d;
 }
 static void outline(int[] b,int rgb,float alpha,boolean grid){
  if(b==null||b.length!=6)return;
  double x=b[0]-.008,y=b[1]-.008,z=b[2]-.008,X=b[3]+1.008,Y=b[4]+1.008,Z=b[5]+1.008;
  float r=(rgb>>16)/255f,g=((rgb>>8)&255)/255f,bl=(rgb&255)/255f;
  GL11.glBegin(GL11.GL_LINES);
  GL11.glColor4f(r,g,bl,alpha);
  for(int i=0;i<4;i++){
   double a=(i&1)==0?x:X,c=(i&2)==0?z:Z,h=(i&1)==0?y:Y;
   line(a,y,c,a,Y,c);line(x,h,c,X,h,c);
   double u=(i&2)==0?x:X;line(u,h,z,u,h,Z);
  }
  if(grid&&X-x<=256&&Y-y<=256&&Z-z<=256){
   GL11.glColor4f(r,g,bl,alpha*.26f);
   for(double i=x+8;i<X;i+=8){line(i,y,z,i,Y,z);line(i,y,Z,i,Y,Z);}
   for(double i=z+8;i<Z;i+=8){line(x,y,i,x,Y,i);line(X,y,i,X,Y,i);}
   for(double i=y+8;i<Y;i+=8){
    line(x,i,z,X,i,z);line(x,i,Z,X,i,Z);line(x,i,z,x,i,Z);line(X,i,z,X,i,Z);
   }
  }
  GL11.glEnd();
 }
 static void line(double x,double y,double z,double X,double Y,double Z){
  GL11.glVertex3d(x,y,z);GL11.glVertex3d(X,Y,Z);
 }
}
