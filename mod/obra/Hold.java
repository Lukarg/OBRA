package obra;

import static obra.Engine.check;

/** A piece, a shape or a brush in hand. The wheel changes it and the server answers with the hologram. No Minecraft here. */
final class Hold {
 /** Piece being moved, or null for a new shape. */
 final String piece;
 static final String[] NAMES={"Caja","Esfera","Cúpula","Cilindro","Cono","Pirámide","Línea","Muro"};
 final int[] off=new int[3];
 int kind,w=7,h=7;boolean hollow;String block="1:0";
 static final String[] BRUSHES={"Subir","Bajar","Suavizar","Aplanar","Ruido","Pintar","Plantar","Árboles","Reemplazar","Lápiz","Goma","Derretir"};
 /** Brush.TOOLS index, or -1. For a brush, w is the radius and h the strength. */
 int brush=-1;
 static Hold brush(int tool,int radius,int power,String block){Hold b=new Hold(null);b.brush=tool;b.w=radius;b.h=power;b.block=block;return b;}
 /** Pencil and eraser work on the block itself, at a fixed distance. */
 boolean ball(){return brush>7;}
 String stroke(int[] at,long id){return "pincel "+Brush.TOOLS[brush]+" "+w+" "+h+" "+at[0]+" "+at[1]+" "+at[2]+" "+block+" "+id;}
 private Hold(String piece){this.piece=piece;}
 static Hold move(String piece){return new Hold(piece);}
 static Hold shape(int kind,String block,int w,int h,boolean hollow){
  Hold s=new Hold(null);s.kind=kind;s.block=block;s.w=w;s.h=h;s.hollow=hollow;return s;
 }
 /** Axis the player faces, as Minecraft measures yaw and pitch. */
 static int[] toward(float yaw,float pitch){
  if(pitch>50)return new int[]{0,-1,0};
  if(pitch<-50)return new int[]{0,1,0};
  int side=Math.floorMod(Math.round(yaw/90),4);
  return new int[]{new int[]{0,-1,0,1}[side],0,new int[]{1,0,-1,0}[side]};
 }
 static int[] cross(int[] ahead){return new int[]{-ahead[2],0,ahead[0]};}
 /** Where a line or wall starts. The next click ends it and starts another from there. */
 int[] from;
 boolean line(){return piece==null&&file==null&&brush<0&&kind>5;}
 /** A copy of a piece, placed like a file. */
 boolean stamp;
 static Hold stamp(String piece){Hold p=new Hold(null);p.file=piece;p.stamp=true;return p;}
 /** A loaded file. The wheel turns it and Shift raises it. */
 String file;int turns,count,up;
 static Hold paste(String name,int w,int h,int l,int count){Hold p=new Hold(null);p.file=name;p.w=w;p.h=h;p.kind=l;p.count=count;return p;}
 void wheel(int steps,float yaw,float pitch,boolean shift){
  if(brush>=0){if(shift)h=Math.max(1,Math.min(10,h+steps));else w=Math.max(1,Math.min(24,w+steps));return;}
  if(file!=null){if(shift)up=Math.max(-64,Math.min(64,up+steps));else turns=Math.floorMod(turns+steps,4);return;}
  if(line()){if(shift||kind==6)w=Math.max(1,Math.min(16,w+steps));else h=Math.max(1,Math.min(64,h+steps));return;}
  if(shift)steps*=5;
  if(piece==null){
   if(Math.abs(pitch)>50)h=Math.max(1,Math.min(128,h+steps));else{w=Math.max(1,Math.min(128,w+steps));if(kind==1)h=w;}
   return;
  }
  int[] d=toward(yaw,pitch);
  for(int i=0;i<3;i++)off[i]=Math.max(-Editor.REACH,Math.min(Editor.REACH,off[i]+d[i]*steps));
 }
 /** Null while there is nothing to preview. */
 String order(int[] look){
  if(piece!=null)return off[0]==0&&off[1]==0&&off[2]==0?null:"mover "+piece+" "+off[0]+" "+off[1]+" "+off[2];
  if(file!=null)return look==null?null:(stamp?"estampar ":"pegar ")+file+" "+turns+" "+look[0]+" "+Math.max(0,look[1]+up)+" "+look[2];
  if(line())return look==null||from==null||java.util.Arrays.equals(look,from)?null:"linea "+(kind==6?"linea ":"muro ")+block+" "+Math.min(16,w)+" "+Math.min(64,h)+" "+from[0]+" "+from[1]+" "+from[2]+" "+look[0]+" "+look[1]+" "+look[2];
  return look==null||brush>=0?null:"forma "+Editor.SHAPES[kind]+" "+block+" "+w+" "+h+" "+(hollow?1:0)+" "+look[0]+" "+look[1]+" "+look[2];
 }
 String title(){return file!=null?file:brush>=0?BRUSHES[brush]+"  r"+w+(ball()?"":" f"+h):piece!=null?piece+"  "+off[0]+" "+off[1]+" "+off[2]:NAMES[kind]+"  "+(kind==6?""+Math.min(16,w):line()?Math.min(16,w)+"×"+Math.min(64,h):w+"×"+h);}
}
