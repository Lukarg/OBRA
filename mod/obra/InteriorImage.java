package obra;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import static obra.WallView.*;

/** Three orthographic projections of the same integer voxels as the hologram. */
final class InteriorImage {
 final int w,h,z0,z1;
 final int[][] depths=new int[3][];
 final BufferedImage[] faces=new BufferedImage[3];
 int left,back,right=-1,front=-1;
 InteriorImage(int width,int length,int lo,int hi){
  w=width;h=length;z0=lo;z1=hi;
  left=w;back=h;
  for(int k=0;k<3;k++){
   int x=k==2?h:w,y=k==0?h:hi-lo+1;
   faces[k]=new BufferedImage(x,y,BufferedImage.TYPE_INT_ARGB);
   depths[k]=new int[x*y];Arrays.fill(depths[k],Integer.MIN_VALUE);
  }
 }
 void plot(int x,int z,int y,int block){
  if(y<z0||y>z1)return;
  left=Math.min(left,x);right=Math.max(right,x);back=Math.min(back,z);front=Math.max(front,z);
  int rgb=block==0?0xe07f68:WallPalette.rgb(block),bias=block==0?-1024:0;
  for(int k=0;k<3;k++){
   int u=k==2?z:x,v=k==0?z:z1-y,d=bias+(k==0?y:k==1?z:x);
   int index=v*faces[k].getWidth()+u;
   if(depths[k][index]>d)continue;
   depths[k][index]=d;faces[k].setRGB(u,v,0xff000000|rgb);
  }
 }
 void paint(Graphics2D g){
  g.setColor(new Color(0x161b23));g.fillRect(0,0,1000,520);
  if(right<left)return;
  g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
  g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,15));
  for(int k=0;k<3;k++){
   int x=k==0?12:510,y=k==2?300:38,ww=478,hh=k==0?468:206;
   int u=k==2?back:left,v=k==0?back:0;
   int a=(k==2?front:right)-u+1,b=k==0?front-back+1:z1-z0+1;
   double f=Math.min((ww-8.)/a,(hh-8.)/b);
   int width=Math.max(2,(int)(a*f)),height=Math.max(2,(int)(b*f));
   int i=x+(ww-width)/2,j=y+(hh-height)/2;
   g.setColor(new Color(0xc6dafe));g.drawString(k==0?"PLANTA   ·   NORTE ARRIBA":k==1?"FRENTE   ·   Y "+z0+" — "+z1:"LATERAL",x,y-10);
   g.setColor(new Color(0x232b36));g.fillRect(x,y,ww,hh);
   g.drawImage(faces[k],i,j,i+width,j+height,u,v,u+a,v+b,null);
  }
 }
 static void paint(WallView v,Graphics2D g){
  InteriorImage img=new InteriorImage(v.a.w,v.a.h,v.bottom,v.top);
  for(int i=0;i<v.cols.length;i++)if(v.cols[i]!=null)for(int y=v.starts[i];y<v.end(i);y++){
   int cell=v.get(i,y);if(cell==0)continue;
   img.plot(i%v.a.w,i/v.a.w,y,solid(cell)?block(cell):0);
  }
  img.paint(g);
 }
 static BufferedImage preview(InteriorBrief b,WallRecipe recipe){
  WallCells grid=new WallCells(b.width*b.length);
  int[] bounds={256,-1};
  recipe.inside.draw(b,recipe,(name,i,y,v)->{
   grid.put(i,y,v+1);
   bounds[0]=Math.min(bounds[0],y);bounds[1]=Math.max(bounds[1],y);
   Engine.check(grid.size<=6000000,"Demasiados bloques");
  });
  if(grid.size==0)bounds[0]=bounds[1]=b.floor;
  InteriorImage img=new InteriorImage(b.width,b.length,bounds[0],bounds[1]);
  grid.visit((i,y,v)->img.plot(i%b.width,i/b.width,y,v-1));
  BufferedImage result=new BufferedImage(1000,520,BufferedImage.TYPE_INT_RGB);
  Graphics2D g=result.createGraphics();
  img.paint(g);g.dispose();return result;
 }
}
