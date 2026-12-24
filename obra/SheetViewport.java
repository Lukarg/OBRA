package obra;

/** Texture viewport in image pixels. Screen coordinates are in scaled GUI units. */
final class SheetViewport {
 static final int W=1000,H=520;
 static final int[] WIDTHS={1000,750,540,400,300,220};
 int left,top,width,height,u,v,level;
 int startX,startY,startU,startV;
 boolean held,dragged;
 void reset(){u=v=level=0;held=dragged=false;}
 int w(){return WIDTHS[level];}
 int h(){return (w()*H+W/2)/W;}
 void place(int x,int y,int pixels){
  left=x;top=y;width=pixels;height=width*H/W;
 }
 boolean inside(int x,int y){return x>=left&&x<left+width&&y>=top&&y<top+height;}
 void pan(int x,int y){
  u=Math.max(0,Math.min(W-w(),x));v=Math.max(0,Math.min(H-h(),y));
 }
 void zoom(int x,int y,int delta,boolean center){
  if(!inside(x,y))return;
  int target=Math.max(0,Math.min(WIDTHS.length-1,level+delta));
  if(target==level)return;
  double sx=(x-left)/(double)width,sy=(y-top)/(double)height;
  double pinX=u+sx*w(),pinY=v+sy*h();
  level=target;
  pan((int)Math.round(pinX-(center?.5:sx)*w()),(int)Math.round(pinY-(center?.5:sy)*h()));
  held=false;
 }
 boolean press(int x,int y,int button){
  if(!inside(x,y))return false;
  if(button==1)reset();
  else if(button==0){held=true;dragged=false;startX=x;startY=y;startU=u;startV=v;}
  return true;
 }
 void drag(int x,int y){
  if(!held||width<=0||height<=0)return;
  if(Math.abs(startX-x)+Math.abs(startY-y)>2)dragged=true;
  if(dragged)pan(startU+(startX-x)*w()/width,startV+(startY-y)*h()/height);
 }
 void release(int x,int y){
  if(!held)return;
  drag(x,y);held=false;
  if(!dragged)zoom(x,y,1,true);
 }
 boolean key(int code){
  switch(code){
   case 13:case 78:case 12:case 74:zoom(left+width/2,top+height/2,code==13||code==78?1:-1,true);return true;
   case 203:pan(u-w()/7,v);return true;
   case 205:pan(u+w()/7,v);return true;
   case 200:pan(u,v-h()/7);return true;
   case 208:pan(u,v+h()/7);return true;
   case 11:case 82:reset();return true;
   default:return false;
  }
 }
}
