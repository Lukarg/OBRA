package obra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import org.lwjgl.opengl.GL11;
import static obra.WallView.*;

/** Client-only mesh. Compile nearby chunks incrementally, with a separate cheap outline at distance. */
final class WallGhost {
 final WallView view;
 final WallArea a;
 final int[] lists;
 int far;
 WallGhost(WallView v){view=v;a=v.a;lists=new int[a.chunks()];}
 void release(){if(far!=0)GL11.glDeleteLists(far,1);for(int list:lists)if(list!=0)GL11.glDeleteLists(list,1);}
 static void color(int rgb,float light,float alpha){
  GL11.glColor4f((rgb>>16&255)*light/255f,(rgb>>8&255)*light/255f,(rgb&255)*light/255f,alpha);
 }
 static void vert(int x,double y,int z){GL11.glVertex3d(x,y,z);}
 void outline(){
  GL11.glBegin(GL11.GL_LINES);
  for(int i=0;i<a.n();i++)if(view.cols[i]!=null){
   int x=a.x(i),z=a.z(i);
   if(view.interior()){
    color(0x67c6ff,1,.75f);
    for(int d=0;d<4;d++){
     int q=a.near(i,d);
     if(q>=0&&view.cols[q]!=null)continue;
     int dx=d==1?1:0,dz=d==2?1:0;
     vert(x+dx,view.bottom+1,z+dz);vert(x+dx+((d&1)==0?1:0),view.bottom+1,z+dz+(d&1));
    }
   }else if(view.depth[i]==0){
    color(0x63edcc,1,.75f);
    for(int d=0;d<4;d++){
     int q=a.near(i,d);
     if(q>=0&&view.cols[q]!=null&&view.depth[q]>=0)continue;
     int dx=d==1?1:0,dz=d==2?1:0;
     for(int y:new int[]{view.bottom,view.top+1}){
      vert(x+dx,y,z+dz);vert(x+dx+((d&1)==0?1:0),y,z+dz+(d&1));
     }
    }
    if(view.station[i]%8==0){vert(x,view.bottom,z);vert(x,view.top+1,z);}
   }else if(view.depth[i]<0){
    int y=255;while(y>0&&view.get(i,y)==0)y--;
    color(0xffa157,1,.6f);vert(x,y+1,z);vert(x+1,y+1,z+1);
   }
  }
  GL11.glEnd();
 }
 void mesh(int chunk){
  GL11.glBegin(GL11.GL_QUADS);
  for(int k=0;k<256;k++){
   int i=a.index(chunk,k);if(i<0||view.cols[i]==null)continue;
   int x=a.x(i),z=a.z(i);
   for(int y=view.starts[i];y<view.end(i);y++){
    int v=view.get(i,y);if(v==0)continue;
    int kind=type(v);
    boolean vacant=!solid(v);
    int rgb=kind==CONFLICT?0xf84470:kind==REMOVE?0xff7954:kind==SELECTED?0xffcf54:!view.interior()&&(kind==REPLACE||kind==TERRAIN)?0xffb461:WallPalette.rgb(block(v));
    float alpha=kind==KEEP?.15f:vacant?.29f:.71f;
    boolean slab=WallBlocks.slab(block(v));
    double hi=y+(slab?.5:1);
    for(int d=0;d<4;d++){
     int adj=view.get(a.near(i,d),y);
     if(adj!=0&&solid(adj)==!vacant&&!WallBlocks.slab(block(adj)))continue;
     color(rgb,d==0?.92f:d==1?.79f:d==2?.85f:.68f,alpha);
     int x1=x+(d==1?1:0),z1=z+(d==2?1:0),x2=x1+((d&1)==0?1:0),z2=z1+(d&1);
     vert(x1,y,z1);vert(x1,hi,z1);vert(x2,hi,z2);vert(x2,y,z2);
    }
    for(int up=0;up<2;up++){
     int adj=view.get(i,up==1?y+1:y-1);
     if(adj!=0&&solid(adj)==!vacant&&!(up==1?slab:WallBlocks.slab(block(adj))))continue;
     double plane=up==1?hi:y;
     color(rgb,up==1?1:.56f,alpha);vert(x,plane,z);vert(x+1,plane,z);vert(x+1,plane,z+1);vert(x,plane,z+1);
    }
   }
  }
  GL11.glEnd();
 }
 void draw(Minecraft mc){
  RenderManager camera=mc.func_175598_ae();
  GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);GL11.glPushMatrix();
  try{
   GL11.glTranslated(-camera.field_78730_l,-camera.field_78731_m,-camera.field_78728_n);
   GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_LIGHTING);GL11.glDisable(GL11.GL_CULL_FACE);
   GL11.glDisable(GL11.GL_FOG);GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
   GL11.glDepthMask(false);GL11.glDisable(GL11.GL_DEPTH_TEST);
   if(far==0){far=GL11.glGenLists(1);GL11.glNewList(far,GL11.GL_COMPILE);outline();GL11.glEndList();}
   GL11.glCallList(far);GL11.glEnable(GL11.GL_DEPTH_TEST);
   GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);GL11.glPolygonOffset(-1,-2);
   int budget=2;
   for(int i=0;i<lists.length;i++){
    double dx=a.cx(i)+8-camera.field_78730_l,dz=a.cz(i)+8-camera.field_78728_n;
    if(dx*dx+dz*dz>96*96){
     if(lists[i]!=0){GL11.glDeleteLists(lists[i],1);lists[i]=0;}continue;
    }
    if(lists[i]==0){
     if(budget--<=0)continue;
     lists[i]=GL11.glGenLists(1);GL11.glNewList(lists[i],GL11.GL_COMPILE);mesh(i);GL11.glEndList();
    }
    GL11.glCallList(lists[i]);
   }
  }finally{GL11.glPopMatrix();GL11.glPopAttrib();}
 }
}
