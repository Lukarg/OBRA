package obra;
import java.util.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import static obra.WallView.*;

/** Software renderer, entirely offline. A plan is rendered from the very same approved voxel stream. */
final class WallSheet {
 final WallView v;
 final WallArea a;
 final BufferedImage image=new BufferedImage(1000,520,BufferedImage.TYPE_INT_RGB);
 final Graphics2D g=image.createGraphics();
 final int[] facade;
 final int[] depth;
 final int h;
 static final Color TITLE=new Color(0xc6dafe),CUT=new Color(0xf5b82e);
 WallSheet(WallView view){
  v=view;a=v.a;h=v.top-v.bottom+1;
  if(v.interior()){facade=depth=new int[0];InteriorImage.paint(v,g);g.dispose();return;}
  facade=new int[v.length*h];depth=new int[facade.length];Arrays.fill(depth,-1);
  for(int i=0;i<v.cols.length;i++)if(v.cols[i]!=null&&v.station[i]>=0){
   for(int y=v.bottom;y<=v.top;y++){
    int idx=v.station[i]*h+y-v.bottom,code=v.get(i,y);
    if(code!=0&&depth[idx]<=v.depth[i]){depth[idx]=v.depth[i];facade[idx]=code;}
   }
  }
  g.setColor(new Color(0x161b23));g.fillRect(0,0,1000,520);
  g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
  label("INTERIOR",12,22);label("CONTORNO",674,22);
  inside();map();
  label("FACHADA",12,365);label("PERFIL",674,365);
  face();profile();g.dispose();
 }
 void label(String text,int x,int y){
  g.setColor(TITLE);g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,18));g.drawString(text,x,y);
 }
 static int shade(int rgb,double f){
  return Math.min(255,(int)((rgb>>16&255)*f))<<16|Math.min(255,(int)((rgb>>8&255)*f))<<8|Math.min(255,(int)((rgb&255)*f));
 }
 static int color(int code){
  return type(code)==CONFLICT?0xef5272:type(code)==REMOVE?0xfb895e:WallPalette.rgb(block(code));
 }
 void inside(){
  int width=648,height=304;
  g.setPaint(new GradientPaint(0,32,new Color(0x5c82a1),0,296,new Color(0xe5e0c7)));
  g.fillRect(10,32,width,height);
  g.setColor(new Color(0x37444b));g.fillRect(10,290,width,46);
  double fov=width*.43;
  for(int sx=0;sx<width;sx++){
   double lateral=(sx-width*.5)/fov;
   double dx=v.dirX-lateral*v.dirZ,dz=v.dirZ+lateral*v.dirX;
   boolean[] hit=new boolean[height];
   int covered=0,last=-1;
   for(double r=1.;r<Math.min(800,Math.max(60,h*2.6))&&covered<height;r+=.28){
    int i=a.at((int)Math.floor(v.eyeX+dx*r),(int)Math.floor(v.eyeZ+dz*r));
    if(i<0)break;if(i==last)continue;
    boolean side=last>=0&&a.x(i)!=a.x(last);last=i;
    if(v.cols[i]==null)continue;
    for(int y=v.bottom;y<=v.top;y++){
     int cell=v.get(i,y);
     if(!solid(cell))continue;
     int above=v.get(i,y+1);
     double high=WallBlocks.slab(block(cell))?.5:1.;
     int line0=(int)Math.round(height*.50-(y+high-v.bottom-h*.5)*fov/r);
     int line1=(int)Math.round(height*.50-(y-v.bottom-h*.5)*fov/r);
     if(line0>=height||line1<=0)continue;
     double light=(side?.88:1.04)*(1.+.055*v.depth[i])*(1.-.13*r/(r+100));
     if(solid(above)&&v.depth[i]<2)light*=.94;
     int rgb=color(cell);
     for(int sy=Math.max(0,line0);sy<Math.min(height,line1);sy++)if(!hit[sy]){
      hit[sy]=true;covered++;
      image.setRGB(10+sx,32+sy,shade(rgb,light*(sy==line1-1&&line1-line0>=4?.83:1)));
     }
    }
   }
  }
 }
 void map(){
  g.setColor(new Color(0x232b36));g.fillRect(672,32,318,304);
  // Keep the bottom 32 px for the legend, even for a full 512-block square.
  double f=Math.min(306./a.w,260./a.h);
  for(int pass=0;pass<2;pass++)for(int i=0;i<v.cols.length;i++)if(v.cols[i]!=null){
   int y=255;while(y>=0&&v.get(i,y)==0)y--;if(y<0)continue;
   int code=v.get(i,y),t=type(code);
   boolean cut=t==REMOVE||t==TERRAIN;
   if((pass==0)!=cut)continue;
   g.setColor(t==CONFLICT?Color.RED:t==SELECTED?Color.WHITE:cut?CUT:new Color(0x7cc46a));
   int size=Math.max(2,(int)Math.ceil(f));
   g.fillRect(831+(int)((i%a.w-a.w*.5)*f),169+(int)((i/a.w-a.h*.5)*f),size,size);
  }
  g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,16));g.setColor(CUT);g.drawString("Ámbar · terreno y retiros",682,327);
 }
 int idx(int j,int y){return Math.floorMod(j,v.length)*h+y;}
 int closest(int j,int y){
  int i=idx(j,y);
  for(int k=1;k<5&&depth[i]<0;k++){
   i=idx(j-k,y);if(depth[i]<0)i=idx(j+k,y);
  }
  return i;
 }
 void face(){
  g.setColor(new Color(0x232b36));g.fillRect(10,375,648,138);
  double f=138./h;
  for(int sx=0;sx<648;sx++)for(int sy=0;sy<138;sy++){
   int j=v.center+(int)Math.floor((sx-324)/f),y=(int)(sy/f),i=closest(j,y);
   if(depth[i]<0)continue;
   int left=depth[closest(j-1,y)],up=y+1>=h?0:depth[closest(j,y+1)];
   double light=.90+.07*depth[i]-(left>depth[i]?.19:0)-(up>depth[i]?.16:0);
   image.setRGB(10+sx,512-sy,shade(color(facade[i]),light));
  }
 }
 void profile(){
  g.setColor(new Color(0x232b36));g.fillRect(672,375,318,138);
  int chosen=-1,max=-1;
  for(int i=0;i<v.cols.length;i++)if(v.cols[i]!=null&&v.depth[i]==0){
   int sum=0;
   for(int y=1;y<h;y++){
    int prev=depth[closest(v.station[i],y-1)],d=depth[closest(v.station[i],y)];
    if(prev>=0&&d>=0)sum+=Math.abs(prev-d);
   }
   if(sum>max){chosen=i;max=sum;}
  }
  g.setColor(Color.WHITE);g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,21));
  g.drawString("Y "+v.top,805,401);g.drawString("Y "+v.bottom,805,504);
  g.setColor(new Color(0xb9c5dc));g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,16));g.drawString("4 bloques máx.",805,454);
  if(chosen<0)return;
  for(int y=0;y<h;y++){
   int idx=closest(v.station[chosen],y);
   if(depth[idx]<0)continue;
   for(int level=0;level<=depth[idx];level++){
    g.setColor(new Color(shade(color(facade[idx]),1-level*.06)));
    g.fillRect(687+level*23,511-(y+1)*135/h,22,Math.max(1,(y+1)*135/h-y*135/h));
   }
  }
 }
}
