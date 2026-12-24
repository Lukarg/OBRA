package obra;

/** Relative coordinates within the space left after subtracting the widget. */
final class HudPosition {
 static final int W=182,H=55;
 int u,v;
 int left(int width){return place(u,width-W);}
 int top(int height){return place(v,height-H);}
 static int place(int t,int free){
  int pad=Math.max(0,Math.min(6,free/2));
  return pad+Math.round(Math.max(0,free-2*pad)*t/10000f);
 }
 static int fraction(int p,int free){return Math.max(0,Math.min(10000,Math.round((p-6)*10000f/Math.max(1,free-12))));}
 void move(int x,int y,int w,int h){u=fraction(x,w-W);v=fraction(y,h-H);}
 void load(String val){
  try{String[] fields=val.split(",");int a=Integer.parseInt(fields[0]),b=Integer.parseInt(fields[1]);
   if(a>=0&&a<=10000&&b>=0&&b<=10000){u=a;v=b;}
  }catch(RuntimeException ignored){}
 }
 public String toString(){return u+","+v;}
}
