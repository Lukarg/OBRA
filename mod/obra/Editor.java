package obra;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.*;

/** Hand editing without AI. Every order becomes an ordinary plan, so review, protection and undo stay the same. */
final class Editor {
 static final String[] SHAPES={"caja","esfera","cupula","cilindro","cono","piramide"};
 static final List<Integer> STAIRS=Arrays.asList(53,67,108,109,114,128,134,135,136,156,163,164,180,203);
 static final int REACH=256;
 /** Orders that only change names. They publish at once because no block moves. */
 static boolean instant(String order){return order!=null&&order.matches("(separar|tomar|unir|nombrar)( .*)?");}

 final Engine e;final State s;final String op;final String[] a;
 final Map<String,String> blocks,parts;
 final java.util.function.Function<String,String> read;
 Editor(Engine engine,String order){this(engine,engine.s,order,engine::read);}
 // A perimeter is compiled off-thread. Only the supplied frozen capture
 // may answer a read while a shape, line or piece is being edited there.
 Editor(Engine engine,State state,String order,java.util.function.Function<String,String> lookup){
  e=engine;s=state;read=lookup;
  check(s!=null,"Primero marcá A");check(s.ring==null&&s.wall==null,"La muralla se cambia con un pedido");
  check(order!=null&&order.length()<=120,"Orden inválida");
  String[] all=order.trim().split(" +");op=all[0];a=Arrays.copyOfRange(all,1,all.length);
  blocks=new TreeMap<>(s.design);parts=new TreeMap<>(s.parts);
 }
 void size(int n){check(a.length==n,"Orden incompleta: "+op);}
 int number(int i,int low,int high){
  check(i<a.length&&a[i].matches("-?[0-9]{1,8}"),"Falta un número en "+op);
  int v=Integer.parseInt(a[i]);check(v>=low&&v<=high,"Número entre "+low+" y "+high);return v;
 }
 static void name(String n){check(n!=null&&PART.matcher(n).matches(),"Nombre inválido");}
 /** Blocks of one piece. "todo" is the whole work. */
 Map<String,String> group(String piece){
  Map<String,String> out=new TreeMap<>();
  for(Map.Entry<String,String> b:s.design.entrySet())
   if(!AIR.equals(b.getValue())&&(piece.equals("todo")||piece.equals(s.parts.get(b.getKey()))))out.put(b.getKey(),b.getValue());
  check(!out.isEmpty(),"No existe esa pieza");return out;
 }
 String fresh(String base){
  base=base.replaceFirst("_[0-9]+$","");base=base.substring(0,Math.min(16,base.length()));
  Set<String> used=new HashSet<>(parts.values());
  if(s.wallPieces!=null)Collections.addAll(used,s.wallPieces);
  for(int i=1;;i++){String n=base+"_"+i;if(!used.contains(n))return n;}
 }
 /** Terrain comes back by itself. A block taken from the world has to be emptied on purpose. */
 String leave(String k){vacate(s,blocks,k);return parts.remove(k);}
 static void vacate(State s,Map<String,String> blocks,String k){
  blocks.remove(k);if(!s.taken.contains(k))return;
  check(s.mode.equals("todo"),"Para mover bloques del mundo elegí Todo en Selección");blocks.put(k,AIR);
 }
 /** The bridge does not know which blocks were taken, so its plan just leaves them out. */
 static void complete(State s,Plan p){
  for(String k:s.taken)if(s.design.containsKey(k)&&!p.blocks.containsKey(k))vacate(s,p.blocks,k);
 }
 void put(int[] p,String v,String label){
  check(e.inside(p),"Se sale de la zona permitida");
  String k=key(p[0],p[1],p[2]);
  String old=blocks.put(k,v);
  check(old==null||AIR.equals(old),"Chocaría con otra pieza en "+k);
  if(label!=null)parts.put(k,label);
 }

 /** The player's target travels in the order. The zone and every block are still checked here. */
 int[] target(int from){
  int far=30000000;
  return new int[]{number(from,-far,far),number(from+1,0,255),number(from+2,-far,far)};
 }

 /** Orders that can open a project by themselves, with A where the player aims. */
 static int[] opening(String order){
  String[] a=order==null?new String[0]:order.trim().split(" +");
  if(a.length<4||!Arrays.asList("forma","pegar","linea","texto").contains(a[0]))return null;
  int[] p=new int[3];
  for(int i=0;i<3;i++){String v=a[a.length-3+i];check(v.matches("-?[0-9]{1,8}"),"Orden inválida");p[i]=Integer.parseInt(v);}
  return p;
 }
 static Path clip(Engine e){return e.dir.resolve("portapapeles");}
 /** A file from the player's PC. Nothing is written in the world until it is placed. */
 static void load(Engine e,Plan p)throws IOException{
  check(p!=null&&p.blocks!=null&&!p.blocks.isEmpty()&&p.blocks.size()<=MAX,"Archivo vacío o demasiado grande");
  for(Map.Entry<String,String> b:p.blocks.entrySet()){
   check(b.getKey().matches("[0-9]{1,3},[0-9]{1,3},[0-9]{1,3}")&&material(b.getValue()),"Bloque inválido en el archivo");
   for(int v:pos(b.getKey()))check(v<Schematic.SIDE,"Archivo demasiado grande");
  }
  Plan clean=new Plan();clean.blocks=p.blocks;save(clip(e),clean);
 }
 /** pegar NOMBRE giro x y z: centered on that block, standing on it. */
 void paste()throws IOException{
  size(5);name(a[0]);int turns=number(1,0,3);int[] at=target(2);
  Map<String,String> from;
  if(op.equals("estampar")){
   from=new TreeMap<>();Map<String,String> own=group(a[0]);int[] low=Bounds.of(own.keySet());
   for(Map.Entry<String,String> c:own.entrySet()){int[] p=pos(c.getKey());from.put(key(p[0]-low[0],p[1]-low[1],p[2]-low[2]),c.getValue());}
  }else{check(Files.exists(clip(e)),"Elegí un archivo primero");from=Engine.load(clip(e),Plan.class).blocks;}
  int[] b=Bounds.of(from.keySet());
  int w=b[3]+1,l=b[5]+1;boolean side=turns%2==1;int x0=at[0]-(side?l:w)/2,z0=at[2]-(side?w:l)/2;
  check(blocks.size()+from.size()<=MAX,"Supera los "+MAX+" bloques");
  String label=fresh(a[0].equals("todo")?"copia":a[0]);
  for(Map.Entry<String,String> c:from.entrySet()){
   int[] p=pos(c.getKey());String v=c.getValue();for(int i=0;i<turns;i++)v=transform(v,'r');
   int x=turns==0?p[0]:turns==1?l-1-p[2]:turns==2?w-1-p[0]:p[2],z=turns==0?p[2]:turns==1?p[0]:turns==2?l-1-p[2]:w-1-p[0];
   put(new int[]{x0+x,at[1]+1+p[1],z0+z},v,label);
  }
 }
 Plan plan()throws IOException{
  switch(op){
   case "mover":case "copiar":case "repetir":shift();break;
   case "girar":turn();break;
   case "espejar":mirror();break;
   case "borrar":size(1);for(String k:group(a[0]).keySet())leave(k);break;
   case "cambiar":swap();break;
   case "forma":shape();break;
   case "pegar":case "estampar":paste();break;
   case "linea":line();break;
   case "texto":text();break;
   default:throw new IllegalArgumentException("Orden desconocida: "+op);
  }
  check(!blocks.equals(s.design),"Ese cambio no modifica nada");
  // Only a hand edit may leave the area around A. What is there gets read now.
  for(String k:blocks.keySet())if(observed(s,k)==null)s.scan.put(k,read.apply(k));
  Plan p=new Plan();p.token=s.token;p.blocks=blocks;p.parts=parts;return p;
 }
 void shift(){
  boolean copy=!op.equals("mover");
  check(a.length==4||copy&&a.length==5,"Orden incompleta: "+op);
  int[] d={number(1,-REACH,REACH),number(2,-REACH,REACH),number(3,-REACH,REACH)};
  int times=a.length==5?number(4,1,32):1;
  check(d[0]!=0||d[1]!=0||d[2]!=0,"Elegí hacia dónde");
  Map<String,String> from=group(a[0]);
  // "repetir" counts in whole pieces, so copies end up side by side.
  if(op.equals("repetir")){int[] b=Bounds.of(from.keySet());for(int i=0;i<3;i++)d[i]*=b[i+3]-b[i]+1;}
  check(blocks.size()+(long)from.size()*(copy?times:0)<=MAX,"Supera los "+MAX+" bloques");
  Map<String,String> labels=new HashMap<>();
  if(!copy)for(String k:from.keySet())labels.put(k,leave(k));
  for(int i=1;i<=times;i++){
   String label=copy?fresh(a[0].equals("todo")?"copia":a[0]):null;
   for(Map.Entry<String,String> b:from.entrySet()){
    int[] p=pos(b.getKey());for(int j=0;j<3;j++)p[j]+=d[j]*i;
    put(p,b.getValue(),copy?label:labels.get(b.getKey()));
   }
  }
 }
 void turn(){
  size(2);int angle=number(1,90,270);check(angle%90==0,"Sólo 90, 180 o 270");
  Map<String,String> from=group(a[0]);int[] b=Bounds.of(from.keySet());
  int w=b[3]-b[0]+1,d=b[5]-b[2]+1;
  // Same center. Integer division truncates toward zero, so four turns return to the start.
  int x0=angle==180?b[0]:b[0]+(w-d)/2,z0=angle==180?b[2]:b[2]+(d-w)/2;
  move(from,p->{
   int u=p[0]-b[0],v=p[2]-b[2];
   return angle==90?new int[]{x0+d-1-v,p[1],z0+u}:angle==180?new int[]{x0+w-1-u,p[1],z0+d-1-v}:new int[]{x0+v,p[1],z0+w-1-u};
  },v->{for(int i=0;i<angle/90;i++)v=transform(v,'r');return v;});
 }
 void mirror(){
  size(2);check(a[1].equals("x")||a[1].equals("z"),"Espejar en x o en z");
  Map<String,String> from=group(a[0]);int[] b=Bounds.of(from.keySet());int axis=a[1].equals("x")?0:2;
  move(from,p->{p[axis]=b[axis]+b[axis+3]-p[axis];return p;},v->transform(v,a[1].charAt(0)));
 }
 void move(Map<String,String> from,java.util.function.UnaryOperator<int[]> where,java.util.function.UnaryOperator<String> state){
  Map<String,String> labels=new HashMap<>();
  for(String k:from.keySet())labels.put(k,leave(k));
  for(Map.Entry<String,String> b:from.entrySet())put(where.apply(pos(b.getKey())),state.apply(b.getValue()),labels.get(b.getKey()));
 }
 /** Bits of the data value that hold direction or half, not material. */
 static int facing(int id){
  return STAIRS.contains(id)?7:id==96||id==167?15:id==17||id==162||id==202||id==216?12:id==44||id==126||id==182||id==205?8:id==170?12:horizontal(id)?3:0;
 }
 /** Gates and glazed terracotta: south, west, north, east. */
 static boolean horizontal(int id){return id==107||id>=183&&id<=187||id>=235&&id<=250;}
 static int id(String v){return Integer.parseInt(v.substring(0,v.indexOf(':')));}
 static int meta(String v){return Integer.parseInt(v.substring(v.indexOf(':')+1));}
 static String family(String v){int i=id(v);return i+":"+(meta(v)&~facing(i));}
 /** New material, same direction when both blocks have one of the same kind. */
 static String recolor(String old,String next){
  int i=id(next),mask=facing(i);
  return mask!=0&&mask==facing(id(old))?i+":"+(meta(next)&~mask|meta(old)&mask):next;
 }
 void swap(){
  size(3);
  for(int i=1;i<3;i++)check(material(a[i])&&!Nature.sensitive(a[i])&&!Nature.paired(a[i]),"Ese material no se puede cambiar así");
  String from=family(a[1]);int n=0;
  for(Map.Entry<String,String> b:group(a[0]).entrySet())
   if(!Nature.sensitive(b.getValue())&&!Nature.paired(b.getValue())&&family(b.getValue()).equals(from)){blocks.put(b.getKey(),recolor(b.getValue(),a[2]));n++;}
  check(n>0,"Esa pieza no tiene ese material");
 }
 /** linea linea|muro BLOQUE grosor alto x y z x y z, from the top of one block to another. A wall reaches down to the ground. */
 void line(){
  size(10);boolean wall=a[0].equals("muro");check(wall||a[0].equals("linea"),"Línea desconocida");
  check(material(a[1])&&!Nature.sensitive(a[1])&&!Nature.paired(a[1]),"Ese material no sirve para una línea");
  int w=number(2,1,16),h=number(3,1,64);int[] from=target(4),to=target(7);
  double dx=to[0]-from[0],dy=to[1]-from[1],dz=to[2]-from[2],flat=Math.hypot(dx,dz);
  double length=wall?Math.max(Math.abs(dx),Math.abs(dz)):Math.max(Math.abs(dy),Math.max(Math.abs(dx),Math.abs(dz)));check(length<=512,"Es más larga que 512 bloques");
  int n=(int)Math.max(1,length*2);String label=fresh(a[0]);double r=w/2.0;int reach=w/2+1;
  for(int i=0;i<=n;i++){
   double t=i/(double)n,x=from[0]+dx*t,y=from[1]+1+dy*t,z=from[2]+dz*t;int X=(int)Math.round(x),Y=(int)Math.round(y),Z=(int)Math.round(z);
   for(int u=-reach;u<=reach;u++)for(int v=-reach;v<=reach;v++){
    if(wall){
     if(w==1?u!=0||v!=0:(X+u-x)*(X+u-x)+(Z+v-z)*(Z+v-z)>=r*r)continue;
     int low=Y;
     while(low>1&&Y-low<24){String under=read.apply(key(X+u,low-1,Z+v));if(!Brush.open(under)&&!Brush.leaf(under))break;low--;}
     for(int j=low;j<Y+h;j++)lay(X+u,j,Z+v,label);
    }else for(int j=-reach;j<=reach;j++)if(w==1?u==0&&v==0&&j==0:(X+u-x)*(X+u-x)+(Z+v-z)*(Z+v-z)+(Y+j-y)*(Y+j-y)<r*r)lay(X+u,Y+j,Z+v,label);
   }
  }
 }
 /** Lines meet at their corners, so what is already there stays. */
 void lay(int x,int y,int z,String label){
  String k=key(x,y,z),old=value(s,k);if(old==null)old=read.apply(k);
  if(blocks.containsKey(k)&&!AIR.equals(blocks.get(k))||!AIR.equals(old)&&!Brush.plant(old))return;
  check(blocks.size()<MAX,"Supera los "+MAX+" bloques");put(new int[]{x,y,z},a[1],label);
 }
 /** forma TIPO BLOQUE ancho alto hueca(0|1) x y z: sits on that block. */
 void shape(){
  size(8);int kind=Arrays.asList(SHAPES).indexOf(a[0]);
  check(kind>=0,"Forma desconocida");int[] look=target(5);
  check(material(a[1])&&!Nature.sensitive(a[1])&&!Nature.paired(a[1]),"Ese material no sirve para una forma");
  int w=number(2,1,128),h=number(3,1,128);boolean hollow=number(4,0,1)==1;
  String label=fresh(a[0]);int low=-(w-1)/2;
  for(int y=0;y<h;y++)for(int x=0;x<w;x++)for(int z=0;z<w;z++){
   if(!filled(kind,w,h,x,y,z))continue;
   if(hollow&&filled(kind,w,h,x-1,y,z)&&filled(kind,w,h,x+1,y,z)&&filled(kind,w,h,x,y-1,z)&&filled(kind,w,h,x,y+1,z)
      &&filled(kind,w,h,x,y,z-1)&&filled(kind,w,h,x,y,z+1))continue;
   check(blocks.size()<MAX,"Supera los "+MAX+" bloques");
   put(new int[]{look[0]+low+x,look[1]+1+y,look[2]+low+z},a[1],label);
  }
 }
 /** 5x7 letters, drawn for OBRA. Each one is seven rows of five bits in base 32. */
 static final String LETTERS="ABCDEFGHIJKLMNOPQRSTUVWXYZÑ0123456789.,!?:-+/&¿¡",
  FONT="ehhvhhhuhhuhhuehgggheuhhhhhuvgguggvvggugggehgnhhehhhvhhhe44444e72222ichikokihggggggvhrllhhhhpljhhhehhhhheuhhugggehhhliduhhukihfgge11uv444444hhhhhhehhhhha4hhhllrhhha4ahhhha4444v1248gve0hpljhehjlphe4c4444eeh1248vv2421he26aiv22vgu11he68guhhev124888ehhehheehhf12c00000cc00006484444404eh124040cc0cc0000v000044v44011248ggcik8lid4048ghe4044444";
 /** What a sign can show: capitals, no accents, underscores for spaces. */
 static String sign(String raw){
  String s=java.text.Normalizer.normalize(raw.toUpperCase(Locale.ROOT).replace("\u00d1","\u0001"),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replace("\u0001","\u00d1").replace(' ','_');
  StringBuilder out=new StringBuilder();for(char ch:s.toCharArray())if(out.length()<40&&(ch=='_'||LETTERS.indexOf(ch)>=0))out.append(ch);return out.toString();
 }
 /** texto BLOQUE tamaño hacia(0 sur|1 oeste|2 norte|3 este) TEXTO x y z: stands on that block, read by who looks that way. */
 void text(){
  size(7);check(material(a[0])&&!Nature.sensitive(a[0])&&!Nature.paired(a[0]),"Ese material no sirve para un texto");
  int size=number(1,1,16),way=number(2,0,3);int[] at=target(4);String s=a[3],label=fresh("texto");
  check(s.equals(sign(s))&&!s.replace("_","").isEmpty(),"Ese texto no se puede escribir");
  int[] right=Hold.cross(Hold.ahead(way));int left=-(s.length()*6-1)*size/2;
  for(int i=0;i<s.length();i++){
   int g=LETTERS.indexOf(s.charAt(i));if(g<0)continue;
   for(int row=0;row<7*size;row++)for(int col=0;col<5*size;col++){
    if((Character.digit(FONT.charAt(g*7+row/size),32)>>4-col/size&1)==0)continue;
    int u=left+i*6*size+col;check(blocks.size()<MAX,"Supera los "+MAX+" bloques");
    put(new int[]{at[0]+right[0]*u,at[1]+7*size-row,at[2]+right[2]*u},a[0],label);
   }
  }
 }
 static boolean filled(int kind,int w,int h,int x,int y,int z){
  return filled(kind,w,h,w,x,y,z);
 }
 static boolean filled(int kind,int w,int h,int length,int x,int y,int z){
  if(x<0||y<0||z<0||x>=w||y>=h||z>=length)return false;
  // Doubled coordinates from the center keep even widths symmetric.
  double u=(2.0*x+1-w)/w,v=(2.0*z+1-length)/length,t=(2.0*y+1-h)/h,up=(y+.5)/h;
  switch(kind){
   case 0:return true;
   case 1:return u*u+v*v+t*t<=1;
   case 2:return u*u+v*v+up*up<=1;
   case 3:return u*u+v*v<=1;
   case 4:return Math.sqrt(u*u+v*v)<=1-up+1.0/w;
   default:return Math.max(Math.abs(u),Math.abs(v))<=1-up+1.0/w;
  }
 }
 /** Same table as transform() in puente/arquitectura.py. EditorTest compares every state. */
 static String transform(String v,char how){
  int i=id(v),m=meta(v),n="rxz".indexOf(how);
  if(STAIRS.contains(i))m=m&~3|new int[][]{{2,3,1,0},{1,0,2,3},{0,1,3,2}}[n][m&3];
  else if(i==96||i==167)m=m&~3|new int[][]{{3,2,0,1},{0,1,3,2},{1,0,2,3}}[n][m&3];
  else if(i==26||horizontal(i))m=m&~3|new int[][]{{1,2,3,0},{0,3,2,1},{2,1,0,3}}[n][m&3];
  else if(Nature.door(v))m=m<8?new int[][]{{1,2,3,0},{2,1,0,3},{0,3,2,1}}[n][m]:how=='r'?m:m^1;
  else if((i==17||i==162||i==202||i==216||i==170)&&m>=4&&how=='r')m^=12;
  else if(i==155&&(m==3||m==4)&&how=='r')m=7-m;
  return i+":"+m;
 }

 // Names only
 String rename()throws IOException{
  State t=copy(s);String out;
  if(op.equals("separar")){
   size(3);int[] look=target(0);
   String start=key(look[0],look[1],look[2]);boolean own=s.design.containsKey(start);
   String kind=value(s,start);check(kind!=null&&kind.matches("[0-9]+:[0-9]+")&&!AIR.equals(kind),"Apuntá a un bloque dentro del área");
   Set<String> found=flood(start,own,family(kind));
   String label=fresh(own&&s.parts.get(start)!=null?s.parts.get(start):"seleccion");
   for(String k:found)take(t,k,label);
   out=label+" · "+found.size()+" bloques iguales y unidos";
  }else if(op.equals("tomar")){
   size(0);check(s.b!=null,"Marcá A y B para tomar lo que hay entre los dos");
   String label=fresh("seleccion");int n=0;
   int[] lo=new int[3],hi=new int[3];
   for(int i=0;i<3;i++){lo[i]=Math.min(s.a[i],s.b[i]);hi[i]=Math.max(s.a[i],s.b[i]);}
   check((long)(hi[0]-lo[0]+1)*(hi[1]-lo[1]+1)*(hi[2]-lo[2]+1)<=4L*MAX,"Elegí una caja más chica");
   for(int x=lo[0];x<=hi[0];x++)for(int y=lo[1];y<=hi[1];y++)for(int z=lo[2];z<=hi[2];z++){
    String k=key(x,y,z),v=value(s,k);
    if(v==null||AIR.equals(v)||!t.design.containsKey(k)&&!free(v))continue;
    take(t,k,label);n++;
   }
   check(n>0,"Entre A y B no hay bloques que se puedan tomar");out=label+" · "+n+" bloques";
  }else{
   size(2);name(a[1]);check(!a[1].equals("todo"),"Ese nombre está reservado");
   check(op.equals("unir")==s.parts.containsValue(a[1]),op.equals("unir")?"No existe esa pieza":"Ya hay una pieza con ese nombre");
   check(!a[0].equals(a[1]),"Elegí dos piezas distintas");
   for(String k:group(a[0]).keySet())t.parts.put(k,a[1]);
   out="Ahora es "+a[1];
  }
  check(t.design.size()<=MAX,"Supera los "+MAX+" bloques");
  Nature.validate(t);e.publish(t);return out;
 }
 static boolean free(String v){return terrain(v)&&material(v);}
 /** World blocks join the work as they are. "Retirar obra" puts them back where they were. */
 void take(State t,String k,String label){
  if(!t.design.containsKey(k)){
   String v=value(s,k);check(s.mode.equals("todo"),"Para tomar bloques del mundo elegí Todo en Selección");
   check(free(v),"Bloque protegido en "+k);t.design.put(k,v);t.base.put(k,v);t.scan.put(k,v);t.taken.add(k);
  }
  t.parts.put(k,label);
 }
 Set<String> flood(String start,boolean own,String family){
  Set<String> seen=new TreeSet<>(Collections.singleton(start));Deque<String> next=new ArrayDeque<>(seen);
  while(!next.isEmpty()){
   int[] p=pos(next.poll());
   for(int i=0;i<27;i++){
    String k=key(p[0]+i%3-1,p[1]+i/3%3-1,p[2]+i/9-1),v=s.design.containsKey(k)==own?value(s,k):null;
    if(v==null||AIR.equals(v)||!v.matches("[0-9]+:[0-9]+")||!family(v).equals(family)||!seen.add(k))continue;
    check(seen.size()<=MAX,"Hay demasiados bloques iguales unidos");next.add(k);
   }
  }
  return seen;
 }
}
