package obra;

import org.lwjgl.opengl.GL11;
import static org.lwjgl.opengl.GL11.*;

/** Client-only immediate mode for the radial selector and cached 3-D inspector. */
final class StudioCanvas {
 int mesh;
 Object source;
 int count;
 double yaw=35;
 void release(){if(mesh>0)glDeleteLists(mesh,1);mesh=0;source=null;count=0;}
 static void wheel(int cx,int cy,int active){
  glPushAttrib(GL_ALL_ATTRIB_BITS);
  try{
   glDisable(GL_TEXTURE_2D);glDisable(GL_DEPTH_TEST);glDisable(GL_CULL_FACE);
   glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
   for(int i=0;i<8;i++){
    int color=i==active?Theme.ACCENT:Theme.SIDE;
    glColor4f((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,.95f);
    glBegin(GL_TRIANGLE_STRIP);
    for(int j=0;j<=16;j++){
     double a=i*Math.PI/4+(j-8)*.047,u=Math.sin(a),v=-Math.cos(a);
     glVertex2d(cx+u*46,cy+v*46);glVertex2d(cx+u*109,cy+v*109);
    }
    glEnd();
   }
  }finally{glPopAttrib();}
 }
 // Build a bounded sample once per proposal, outside of world rendering.
 final int[][] points=new int[24576][4];
 int used;
 void add(int x,int y,int z,int id){
  if(id<=0)return;
  int index=count++;
  if(index>=points.length){
   index=(int)((((long)index*2654435761L)&0xffffffffL)*(count/4294967296.));
   if(index>=points.length)return;
  }
  used=Math.max(used,index+1);
  int[] p=points[index];p[0]=x;p[1]=y;p[2]=z;p[3]=WallPalette.rgb(id);
 }
 void compile(Client c){
  used=0;
  if(c.ghost!=null){
   WallView v=c.ghost.view;
   for(int i=0;i<v.cols.length;i++)if(v.cols[i]!=null)for(int y=v.starts[i];y<v.end(i);y++){
    int id=v.get(i,y);if(WallView.solid(id))add(v.a.x(i),y,v.a.z(i),WallView.block(id));
   }
  }else if(c.shape!=null)for(int[] p:c.shape.cells)add(p[0],p[1],p[2],p[3]*16+p[4]);
  if(used==0)return;
  int[] lo=points[0].clone(),hi=lo.clone();
  for(int i=1;i<used;i++)for(int j=0;j<3;j++){lo[j]=Math.min(lo[j],points[i][j]);hi[j]=Math.max(hi[j],points[i][j]);}
  double scale=55./Math.sqrt(Math.pow(hi[0]-lo[0]+1,2)+Math.pow(hi[1]-lo[1]+1,2)+Math.pow(hi[2]-lo[2]+1,2));
  mesh=glGenLists(1);if(mesh==0)return;
  glNewList(mesh,GL_COMPILE);
  glScaled(scale,scale,scale);glTranslated(-(lo[0]+hi[0]+1)*.5,-(lo[1]+hi[1]+1)*.5,-(lo[2]+hi[2]+1)*.5);
  glBegin(GL_QUADS);
  for(int i=0;i<used;i++){
   int[] p=points[i];
   for(int face=0;face<6;face++){
    int axis=face/2;WallGhost.color(p[3],axis==1?1:axis==0?.82f:.63f,1);
    for(int j=0;j<4;j++){
     int u=face%2,v=j==1||j==2?1:0,w=j>=2?1:0;
     glVertex3d(p[0]+(axis==0?u:axis==1?w:v),p[1]+(axis==0?v:axis==1?u:w),p[2]+(axis==0?w:axis==1?v:u));
    }
   }
  }
  glEnd();glEndList();
 }
 void model(Client c,int cx,int cy){
  Object current=c.ghost==null?c.shape:c.ghost;
  if(current!=source){release();source=current;if(current!=null)compile(c);}
  if(mesh==0)return;
  glPushAttrib(GL_ALL_ATTRIB_BITS);glPushMatrix();
  try{
   glDisable(GL_TEXTURE_2D);glDisable(GL_CULL_FACE);glDisable(GL_LIGHTING);glEnable(GL_DEPTH_TEST);glDepthMask(true);glDepthFunc(GL_LEQUAL);
   glTranslated(cx,cy,140);glScaled(1,-1,1);glRotated(26,1,0,0);glRotated(yaw,0,1,0);
   glCallList(mesh);
  }finally{glPopMatrix();glPopAttrib();}
 }
}
