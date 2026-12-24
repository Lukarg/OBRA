package obra;

import static obra.Engine.check;

/** A piece, a shape or a brush in hand. The wheel changes it and the server answers with the hologram. No Minecraft here. */
final class Hold {
 /** Piece being moved, or null for a new shape. */
 final String piece;
 static final String[] NAMES={"Caja","Esfera","Cúpula","Cilindro","Cono","Pirámide","Línea","Muro","Texto"};
 final int[] off=new int[3];
 int kind,w=7,h=7;boolean hollow;String block="1:0";
 static final String[] BRUSHES={"Subir","Bajar","Suavizar","Aplanar","Ruido","Pintar","Plantar","Árboles","Reemplazar","Lápiz","Goma","Derretir"};
 /** Brush.TOOLS index, or -1. For a brush, w is the radius and h the strength. */
 int brush=-1;
 static Hold brush(int tool,int radius,int power,String block){Hold b=new Hold(null);b.brush=tool;b.w=radius;b.h=power;b.block=block;return b;}
 /** Pencil and eraser work on the block itself, at a fixed distance. */
 boolean ball(){return brush>7;}
 /** Live symmetry for brushes: 1 swaps east and west, 2 north and south, 3 both. The center is where it was turned on. */
 int mirror;int[] center;
 String stroke(int[] at,long id){return "pincel "+Brush.TOOLS[brush]+" "+w+" "+h+" "+at[0]+" "+at[1]+" "+at[2]+" "+block+" "+id+(mirror>0?" "+mirror+" "+center[0]+" "+center[2]:"");}
 /** Every place a stroke reaches. The first one is the aim. */
 static java.util.List<int[]> places(int[] at,int mirror,int x,int z){
  java.util.List<int[]> all=new java.util.ArrayList<>();
  for(int i=0;i<4;i++)if((i&~mirror)==0){
   int[] p={(i&1)>0?2*x-at[0]:at[0],at[1],(i&2)>0?2*z-at[2]:at[2],i};boolean seen=false;
   for(int[] q:all)seen|=q[0]==p[0]&&q[2]==p[2];
   if(!seen)all.add(p);
  }
  return all;
 }
 private Hold(String piece){this.piece=piece;}
 static Hold move(String piece){return new Hold(piece);}
 static Hold shape(int kind,String block,int w,int h,boolean hollow){
  Hold s=new Hold(null);s.kind=kind;s.block=block;s.w=w;s.h=h;s.hollow=hollow;return s;
 }
 /** Axis the player faces, as Minecraft measures yaw and pitch. */
 static int[] toward(float yaw,float pitch){
  if(pitch>50)return new int[]{0,-1,0};
  if(pitch<-50)return new int[]{0,1,0};
  return ahead(side(yaw));
 }
 static int side(float yaw){return Math.floorMod(Math.round(yaw/90),4);}
 static int[] ahead(int side){return new int[]{new int[]{0,-1,0,1}[side],0,new int[]{1,0,-1,0}[side]};}
 /** A sign faces whoever holds it. */
 String sign="";int facing;
 static int[] cross(int[] ahead){return new int[]{-ahead[2],0,ahead[0]};}
 /** Where a line or wall starts. The next click ends it and starts another from there. */
 int[] from;
 boolean line(){return piece==null&&file==null&&brush<0&&(kind==6||kind==7);}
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
  if(piece==null&&kind==8){w=Math.max(1,Math.min(16,w+steps));return;}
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
  if(kind==8&&brush<0)return look==null||sign.isEmpty()?null:"texto "+block+" "+w+" "+facing+" "+sign+" "+look[0]+" "+look[1]+" "+look[2];
  return look==null||brush>=0?null:"forma "+Editor.SHAPES[kind]+" "+block+" "+w+" "+h+" "+(hollow?1:0)+" "+look[0]+" "+look[1]+" "+look[2];
 }
 String title(){return file!=null?file:brush>=0?BRUSHES[brush]+"  r"+w+(ball()?"":" f"+h):piece!=null?piece+"  "+off[0]+" "+off[1]+" "+off[2]:NAMES[kind]+"  "+(kind==8?"×"+w:kind==6?""+Math.min(16,w):line()?Math.min(16,w)+"×"+Math.min(64,h):w+"×"+h);}
}
