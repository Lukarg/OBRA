package obra;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.*;

/**
 * The // commands, from themortamc's Client WorldEdit. The place is read into memory, changed there, written to the
 * brush journal and only then placed, a little per tick. One command is one undo step.
 * Blocks with data, unloaded places and pieces of the current work stay as they are, and the answer says how many.
 */
final class Region {
 static final int SPACE=2000000,CHANGES=500000;
 private static final int SAME=-2,UNKNOWN=-1,LOCKED=1<<30;
 static final class Clip {int[] cells,low,size;int[] from;}
 static final Map<Path,Clip> clips=new HashMap<>();
 /** Would fall or pop off if its support were placed later. */
 static final Set<Integer> LATE=new HashSet<>(Arrays.asList(6,26,27,28,31,32,37,38,39,40,50,51,55,59,64,65,66,69,70,71,72,75,76,77,78,81,83,92,93,94,96,104,105,106,111,115,127,131,132,141,142,143,147,148,149,150,157,167,171,175,193,194,195,196,197,198,199,200,207));
 static final Set<Integer> FALLS=new HashSet<>(Arrays.asList(12,13,145,252));
 static boolean late(int code){return LATE.contains(code>>4);}
 /** Any registered block without data of its own, and only one that stands alone. */
 static final java.util.regex.Pattern TOKEN=java.util.regex.Pattern.compile("([1-9][0-9]{0,3})%([0-9]{1,4}):([0-9]{1,2})");

 final Engine e;final String op;final String[] a;final int[] p1,p2,at;final double[] eye;
 final Random random=new Random();
 int[] lo,hi;int w,h,l;int[] was,next;BitSet mine;Clip clip;
 int cursor,placed,locked,owned,outside,loose;boolean cancel,paused;
 List<int[]> cells=new ArrayList<>();String answer;double[] go;String mask;

 /** NAME x1 y1 z1 x2 y2 z2 px py pz mask arguments. The eye is x y z yaw pitch, as the server sees it. */
 Region(Engine engine,String order,double[] look){
  e=engine;eye=look;
  check(order!=null&&order.length()<=600,"Comando inválido");
  String[] t=order.split(" ");check(t.length>=11,"Comando incompleto");
  op=t[0];int[] n=new int[9];
  for(int i=0;i<9;i++){check(t[i+1].matches("-?[0-9]{1,8}"),"Comando inválido");n[i]=Integer.parseInt(t[i+1]);}
  p1=Arrays.copyOfRange(n,0,3);p2=Arrays.copyOfRange(n,3,6);at=Arrays.copyOfRange(n,6,9);
  mask=t[10];check(mask.equals("-")||mask.matches("!?[0-9]{1,4}(:[0-9]{1,2})?(,[0-9]{1,4}(:[0-9]{1,2})?){0,15}"),"Máscara inválida");
  a=Arrays.copyOfRange(t,11,t.length);
  lo=new int[3];hi=new int[3];for(int i=0;i<3;i++){lo[i]=Math.min(p1[i],p2[i]);hi[i]=Math.max(p1[i],p2[i]);}
  frame();
  if(lo==null)return;
  long volume=1;for(int i=0;i<3;i++)volume*=(long)hi[i]-lo[i]+1;
  check(volume<=SPACE,"Son "+volume+" bloques de espacio, el máximo es "+SPACE+". Achicá la selección");
  w=hi[0]-lo[0]+1;h=hi[1]-lo[1]+1;l=hi[2]-lo[2]+1;was=new int[w*h*l];e.g.extend();
 }
 int number(int i,int low,int high){
  check(i<a.length&&a[i].matches("-?[0-9]{1,8}"),"Falta un número en //"+op);
  int v=Integer.parseInt(a[i]);check(v>=low&&v<=high,"Número entre "+low+" y "+high);return v;
 }
 double decimal(int i,double low,double high){
  check(i<a.length&&a[i].matches("-?[0-9]{1,4}(\\.[0-9]{1,6})?"),"Falta un número en //"+op);
  double v=Double.parseDouble(a[i]);check(v>=low&&v<=high,"Número entre "+low+" y "+high);return v;
 }
 void around(int x,int down,int up,int z){lo=new int[]{at[0]-x,at[1]-down,at[2]-z};hi=new int[]{at[0]+x,at[1]+up,at[2]+z};}
 /** What has to be read. Everything outside the frame is left alone. */
 void frame(){
  switch(op){
   case "set":case "walls":case "faces":case "overlay":case "snow":case "line":pattern(0);break;
   case "replace":tokens(0);pattern(1);break;
   case "count":tokens(0);break;
   case "hollow":number(0,1,64);if(a.length>1)pattern(1);break;
   case "smooth":number(0,1,10);if(a.length>1)number(1,1,32);break;
   case "noiseset":pattern(0);decimal(1,.001,2);decimal(2,-1,1);break;
   case "drain":case "green":case "naturalize":case "distr":case "copy":break;
   case "move":case "stack":{
    int n=number(0,1,op.equals("move")?1000:100);
    for(int i=0;i<3;i++){
     int d=number(1+i,-1,1),far=n*(op.equals("move")?1:hi[i]-lo[i]+1);
     if(d<0)lo[i]-=far;if(d>0)hi[i]+=far;
    }
    if(op.equals("move")&&a.length>4)pattern(4);break;
   }
   case "sphere":case "vsphere":{pattern(0);int r=number(1,1,50);around(r,r,r,r);break;}
   case "cyl":case "hcyl":{pattern(0);int r=number(1,1,50);around(r,0,number(2,1,256)-1,r);break;}
   case "pyramid":case "hpyramid":{pattern(0);int r=number(1,1,50);around(r-1,0,r-1,r-1);break;}
   case "torus":{pattern(0);int r=number(1,1,60),s=number(2,1,30);check(s<r,"El radio del tubo tiene que ser menor que el del anillo");number(3,0,1);around(r+s+1,s+1,s+1,r+s+1);break;}
   case "cone":{pattern(0);int r=number(1,1,50);around(r,0,number(2,1,256)-1,r);number(3,0,1);number(4,0,1);break;}
   case "polygon":{pattern(0);number(1,3,32);int r=number(2,1,50);around(r+1,0,number(3,1,256)-1,r+1);number(4,0,1);break;}
   case "rockify":case "fuzzify":{int r=number(0,1,10);decimal(1,.01,1);around(r+2,r+2,r+2,r+2);break;}
   case "paste":{
    clip=clips.get(e.dir);check(clip!=null,"No copiaste nada. Usá //copy");number(0,0,1);
    lo=new int[3];hi=new int[3];
    for(int i=0;i<3;i++){lo[i]=(number(1,0,1)==1?clip.from[i]:at[i])+clip.low[i];hi[i]=lo[i]+clip.size[i]-1;}
    break;
   }
   case "flip":case "rotate":{
    clip=clips.get(e.dir);check(clip!=null,"No copiaste nada. Usá //copy");
    if(op.equals("flip")){check(a.length==1&&a[0].matches("[xyz]"),"Usá //flip x, y o z");turn(a[0].charAt(0));}
    else{int angle=number(0,90,270);check(angle%90==0,"Sólo 90, 180 o 270");for(int i=0;i<angle/90;i++)turn('r');}
    answer=op.equals("flip")?"Copia espejada en "+a[0]:"Copia girada "+a[0]+"°";lo=null;break;
   }
   case "up":case "ceil":number(0,op.equals("up")?1:0,255);move();break;
   case "thru":case "jumpto":case "ascend":case "descend":move();break;
   default:throw new IllegalArgumentException("Comando desconocido: //"+op);
  }
  if(lo!=null){
   // Snow, grass and overlays need to see what is on top of the last row.
   if(Arrays.asList("overlay","snow","green","naturalize","smooth").contains(op))hi[1]++;
   check(e.s==null||e.s.wall==null||e.s.wallFoot==null||apart(e.s.wallFoot),"Ahí está la muralla de Obra. Se cambia con un pedido");
  }
 }
 boolean apart(int[] f){return f.length!=6||lo[0]>f[3]||hi[0]<f[0]||lo[1]>f[4]||hi[1]<f[1]||lo[2]>f[5]||hi[2]<f[2];}

 // Materials
 int[] weights,codes;int total;
 int one(String v){
  int i=Editor.id(v),m=Editor.meta(v);if(i==8||i==10)i++;
  int code=i<<4|m;check(m<16&&!Nature.paired(i+":"+m)&&e.g.holds(i,m),"Ese bloque no se puede poner así: "+v);return code;
 }
 void pattern(int at){
  check(at<a.length||op.equals("snow"),"Falta el bloque en //"+op);
  String[] all=at<a.length?a[at].split(","):new String[]{"1%78:0"};check(all.length<=16,"Hasta 16 bloques por mezcla");
  weights=new int[all.length];codes=new int[all.length];
  for(int i=0;i<all.length;i++){
   java.util.regex.Matcher m=TOKEN.matcher(all[i]);check(m.matches(),"Bloque inválido: "+all[i]);
   weights[i]=total+=Integer.parseInt(m.group(1));codes[i]=one(m.group(2)+":"+m.group(3));
  }
 }
 int pick(){
  if(codes.length==1)return codes[0];
  int r=random.nextInt(total);for(int i=0;;i++)if(r<weights[i])return codes[i];
 }
 String[] tokens(int i){check(i<a.length&&a[i].matches("[0-9]{1,4}(:[0-9]{1,2})?(,[0-9]{1,4}(:[0-9]{1,2})?){0,15}"),"Falta el bloque en //"+op);return a[i].split(",");}
 /** "35" is wool of any color and "35:14" only the red one. */
 static boolean matches(String[] tokens,int code){
  for(String t:tokens){int c=t.indexOf(':');if(c<0?Integer.parseInt(t)==code>>4:Integer.parseInt(t.substring(0,c))==code>>4&&Integer.parseInt(t.substring(c+1))==(code&15))return true;}
  return false;
 }

 // The frame in memory
 int index(int x,int y,int z){return ((y-lo[1])*l+z-lo[2])*w+x-lo[0];}
 boolean within(int x,int y,int z){return x>=lo[0]&&x<=hi[0]&&y>=lo[1]&&y<=hi[1]&&z>=lo[2]&&z<=hi[2];}
 int fetch(int x,int y,int z){
  if(!e.inside(new int[]{x,y,z}))return UNKNOWN;
  String v=stable(e.g.read(x,y,z));int colon=v.indexOf(':');if(colon<0)return UNKNOWN;
  boolean data=v.endsWith("!");return Integer.parseInt(v.substring(0,colon))<<4|Integer.parseInt(v.substring(colon+1,v.length()-(data?1:0)))|(data?LOCKED:0);
 }
 /** Block code now, or -1 when nobody can tell. */
 int old(int x,int y,int z){int v=was[index(x,y,z)];return v<0?v:v&~LOCKED;}
 void set(int x,int y,int z,int code){if(within(x,y,z))next[index(x,y,z)]=code;}
 static String text(int code){return Brush.Replay.text(code);}
 static boolean open(int code){return code>=0&&Brush.open(text(code));}
 static boolean wet(int code){int i=code>>4;return i>7&&i<12;}

 /** True when everything is in place. */
 boolean step(long nanos)throws IOException{
  long start=System.nanoTime();
  if(lo==null){if(!cells.isEmpty()){log();for(int[] c:cells)put(c);}return true;}
  if(next==null){
   int low=Math.max(0,lo[1]),high=Math.min(255,hi[1]);
   int[][] many=new int[1024][256];int[] x=new int[1024],z=new int[1024];
   while(cursor<w*l){
    if(cancel)return true;
    int n=Math.min(1024,w*l-cursor);
    for(int i=0;i<n;i++){x[i]=lo[0]+(cursor+i)%w;z[i]=lo[2]+(cursor+i)/w;}
    if(low<=high)e.g.columns(n,x,z,low,high,many);
    for(int i=0;i<n;i++)for(int y=lo[1];y<=hi[1];y++){
     boolean fast=y>=low&&y<=high&&Grid.plain(many[i][y])&&e.inside(new int[]{x[i],y,z[i]});
     was[index(x[i],y,z[i])]=fast?many[i][y]:fetch(x[i],y,z[i]);
    }
    cursor+=n;
    if(cursor<w*l&&System.nanoTime()-start>nanos)return false;
   }
   next=new int[was.length];Arrays.fill(next,SAME);work();
   if(answer!=null)return true;
   collect();was=next=null;next=new int[0];if(cells.isEmpty())return true;
   // Supports first, then what hangs from them.
   cells.sort(Comparator.comparingInt((int[] c)->late(c[4])?1:0));
   log();return false;
  }
  while(!cancel&&!paused&&placed<cells.size()&&System.nanoTime()-start<nanos){
   put(cells.get(placed++));
  }
  return cancel||placed>=cells.size();
 }
 void log()throws IOException{Brush b=new Brush(e);b.drag=new Brush.Drag();b.cells.addAll(cells);b.log();}
 void put(int[] c){check(e.g.write(c[0],c[1],c[2],c[4]>>4,c[4]&15),"No se pudo cambiar "+key(c[0],c[1],c[2]));}
 int percent(){return next==null?(int)(50L*cursor/(w*l)):50+(int)(50L*placed/Math.max(1,cells.size()));}
 String result(){
  if(answer!=null)return answer;
  StringBuilder s=new StringBuilder("//"+op+" · "+(cancel?"Detenido en "+blocks(placed)+", //undo lo deshace":placed==0?"No había nada para cambiar":blocks(placed)));
  if(owned>0)s.append(" · "+owned+" son de la obra activa. Marcá A en otro lado o usá Piezas");
  if(locked>0)s.append(" · "+locked+" con datos quedaron como estaban");
  if(loose>0)s.append(" · "+loose+" se caerían sin apoyo");
  if(outside>0)s.append(" · "+outside+" sin cargar o fuera de la zona");
  return s.toString();
 }
 void collect(){
  boolean not=mask.startsWith("!");String[] only=mask.equals("-")?null:mask.substring(not?1:0).split(",");
  mine=new BitSet();
  if(e.s!=null)for(String k:e.s.design.keySet()){int[] p=pos(k);if(within(p[0],p[1],p[2]))mine.set(index(p[0],p[1],p[2]));}
  for(int i=0;i<next.length;i++){
   int to=next[i],from=was[i];if(to==SAME)continue;
   boolean keep=true;int x=lo[0]+i%w,y=lo[1]+i/(w*l),z=lo[2]+i/w%l;
   if(from==UNKNOWN)outside++;
   else if((from&~LOCKED)==to){}
   else if(only!=null&&matches(only,from&~LOCKED)==not){}
   else if((from&LOCKED)!=0)locked++;
   else if(mine.get(i))owned++;
   else if(FALLS.contains(to>>4)&&y>0&&open(y>lo[1]?was[i-w*l]&~LOCKED:Math.max(0,fetch(x,y-1,z)&~LOCKED)))loose++;
   else keep=false;
   if(keep)continue;
   check(cells.size()<CHANGES,"Cambiaría más de "+CHANGES+" bloques. Achicá la selección");
   cells.add(new int[]{x,y,z,from,to});
   // The row above has to see what will be here.
   was[i]=to;
  }
 }

 // Commands
 interface Cell {void at(int x,int y,int z);}
 void each(int[] from,int[] to,Cell c){for(int y=from[1];y<=to[1];y++)for(int z=from[2];z<=to[2];z++)for(int x=from[0];x<=to[0];x++)c.at(x,y,z);}
 int[] low(){return new int[]{Math.min(p1[0],p2[0]),Math.min(p1[1],p2[1]),Math.min(p1[2],p2[2])};}
 int[] high(){return new int[]{Math.max(p1[0],p2[0]),Math.max(p1[1],p2[1]),Math.max(p1[2],p2[2])};}
 void work(){
  int[] L=low(),H=high();
  switch(op){
   case "set":each(L,H,(x,y,z)->set(x,y,z,pick()));break;
   case "walls":each(L,H,(x,y,z)->{if(x==L[0]||x==H[0]||z==L[2]||z==H[2])set(x,y,z,pick());});break;
   case "faces":each(L,H,(x,y,z)->{if(x==L[0]||x==H[0]||z==L[2]||z==H[2]||y==L[1]||y==H[1])set(x,y,z,pick());});break;
   case "replace":{String[] t=tokens(0);each(L,H,(x,y,z)->{int v=old(x,y,z);if(v>=0&&matches(t,v)){int c=pick();set(x,y,z,Brush.code(Editor.recolor(text(v),text(c))));}});break;}
   case "drain":each(L,H,(x,y,z)->{int v=old(x,y,z);if(v>=0&&wet(v))set(x,y,z,0);});break;
   case "hollow":{int t=number(0,1,64);each(L,H,(x,y,z)->{if(x>=L[0]+t&&x<=H[0]-t&&y>=L[1]+t&&y<=H[1]-t&&z>=L[2]+t&&z<=H[2]-t)set(x,y,z,codes==null?0:pick());});break;}
   case "line":line();break;
   case "green":each(L,H,(x,y,z)->{if(old(x,y,z)==(3<<4)&&(y==255||open(old(x,y+1,z))&&!wet(old(x,y+1,z))))set(x,y,z,2<<4);});break;
   case "overlay":case "snow":columns(L,H,this::cover);break;
   case "naturalize":columns(L,H,this::natural);break;
   case "smooth":smooth(L,H);break;
   case "noiseset":{double s=decimal(1,.001,2),t=decimal(2,-1,1);each(L,H,(x,y,z)->set(x,y,z,noise(x*s,y*s,z*s)>t?pick():0));break;}
   case "count":count(L,H,tokens(0));break;
   case "distr":count(L,H,null);break;
   case "copy":copy(L,H);break;
   case "move":case "stack":shift(L,H);break;
   case "paste":paste();break;
   case "rockify":case "fuzzify":weather();break;
   default:shape();
  }
 }
 interface Column {void at(int x,int z,int low,int high);}
 void columns(int[] L,int[] H,Column c){for(int z=L[2];z<=H[2];z++)for(int x=L[0];x<=H[0];x++)c.at(x,z,L[1],H[1]);}
 void cover(int x,int z,int low,int high){
  for(int y=high;y>=low;y--){
   int v=old(x,y,z);if(v<0)return;if(v==0||Brush.plant(text(v)))continue;
   if(y==255)return;int up=old(x,y+1,z);if(up<0||up!=0&&!Brush.plant(text(up)))return;
   if(op.equals("snow")){String t=text(v);if(up!=0||!Nature.solid(t)&&!Brush.ground(t)&&!Brush.leaf(t))return;}
   set(x,y+1,z,pick());return;
  }
 }
 /** Grass, three of dirt and stone below. Only natural ground, so a house on the hill keeps its walls. */
 void natural(int x,int z,int low,int high){
  int depth=0;
  for(int y=high;y>=low;y--){
   int v=old(x,y,z);if(v<0)return;if(!Brush.ground(text(v)))continue;
   boolean dry=y==255||old(x,y+1,z)>=0&&open(old(x,y+1,z))&&!wet(old(x,y+1,z));
   set(x,y,z,depth==0?dry?2<<4:3<<4:depth<4?3<<4:1<<4);depth++;
  }
 }
 void smooth(int[] L,int[] H){
  int W=H[0]-L[0]+1,D=H[2]-L[2]+1;double[] first=new double[W*D],now=first;int[] top=new int[W*D];
  double r=a.length>1?number(1,1,32)+.5:1e6,cx=(L[0]+H[0])/2.0,cz=(L[2]+H[2])/2.0;
  columns(L,H,(x,z,low,high)->{
   int i=(z-L[2])*W+x-L[0];top[i]=-1;
   for(int y=high;y>=low;y--){int v=old(x,y,z);String t=v<0?"":text(v);if(v>=0&&(Brush.open(t)||Brush.leaf(t)))continue;if(Brush.ground(t))top[i]=y;break;}
   first[i]=top[i];
  });
  for(int turn=number(0,1,10);turn>0;turn--){
   double[] then=now.clone();
   for(int z=0;z<D;z++)for(int x=0;x<W;x++){
    if(top[z*W+x]<0)continue;double sum=0;int n=0;
    for(int j=Math.max(0,z-1);j<=Math.min(D-1,z+1);j++)for(int i=Math.max(0,x-1);i<=Math.min(W-1,x+1);i++)if(top[j*W+i]>=0){sum+=now[j*W+i];n++;}
    then[z*W+x]=sum/n;
   }
   now=then;
  }
  double[] goal=now;
  columns(L,H,(x,z,low,high)->{
   int i=(z-L[2])*W+x-L[0],from=top[i];if(from<0||(x-cx)*(x-cx)+(z-cz)*(z-cz)>r*r)return;
   int to=(int)Math.round(goal[i]),skin=old(x,from,z),above=old(x,from+1,z),under=Brush.SKIN.contains(text(skin))?3<<4:skin,y=from;
   while(y<to&&open(old(x,y+1,z)))set(x,y++,z,under);
   while(y>to&&y>low&&Brush.ground(text(Math.max(0,old(x,y-1,z)))))set(x,y--,z,wet(above)?above:0);
   if(y==from)return;
   set(x,y,z,skin);
   for(int up=Math.max(y,from)+1;up<=Math.max(y,from)+2&&up<=hi[1];up++)if(Brush.plant(text(Math.max(0,old(x,up,z)))))set(x,up,z,0);
  });
 }
 void line(){
  int n=0;for(int i=0;i<3;i++)n=Math.max(n,Math.abs(p2[i]-p1[i]));
  for(int i=0;i<=n;i++){int[] p=new int[3];for(int j=0;j<3;j++)p[j]=n==0?p1[j]:(int)Math.floor(p1[j]+(p2[j]-p1[j])*(i/(double)n)+.5);set(p[0],p[1],p[2],pick());}
 }
 void count(int[] L,int[] H,String[] only){
  Map<Integer,Integer> n=new HashMap<>();int[] all=new int[2];
  each(L,H,(x,y,z)->{int v=old(x,y,z);all[0]++;if(v<0)return;if(only==null)n.merge(v,1,Integer::sum);else if(matches(only,v))all[1]++;});
  if(only!=null){answer="= "+all[0]+" "+a[0]+"="+all[1];return;}
  StringBuilder s=new StringBuilder("= "+all[0]);
  n.entrySet().stream().sorted((p,q)->q.getValue()-p.getValue()).limit(15).forEach(c->s.append(' ').append(text(c.getKey())).append('=').append(c.getValue()));
  if(n.size()>15)s.append(" +"+(n.size()-15));answer=s.toString();
 }
 void copy(int[] L,int[] H){
  Clip c=new Clip();c.from=at;c.low=new int[3];c.size=new int[3];for(int i=0;i<3;i++){c.low[i]=L[i]-at[i];c.size[i]=H[i]-L[i]+1;}
  c.cells=was.clone();int left=0;for(int i=0;i<was.length;i++)if(was[i]<0||(was[i]&LOCKED)!=0){c.cells[i]=UNKNOWN;left++;}
  clips.put(e.dir,c);answer=blocks(was.length-left)+" copiados desde donde estás parado · //paste los pega"+(left>0?" · "+left+" con datos o sin cargar no se copian":"");
 }
 void paste(){
  boolean air=number(0,0,1)==1;
  for(int i=0;i<next.length;i++)if(clip.cells[i]>=0&&(air||clip.cells[i]!=0))next[i]=clip.cells[i];
 }
 /** One quarter turn 'r', or a mirror in x, y or z, around the player. Stairs, logs and slabs turn too. */
 void turn(char how){
  Clip c=new Clip();c.from=clip.from;int[] s=clip.size,b=clip.low;
  c.size=how=='r'?new int[]{s[2],s[1],s[0]}:s.clone();c.low=b.clone();
  if(how=='r'){c.low[0]=-(b[2]+s[2]-1);c.low[2]=b[0];}else{int i=how-'x';c.low[i]=-(b[i]+s[i]-1);}
  c.cells=new int[clip.cells.length];Map<Integer,Integer> states=new HashMap<>();
  for(int i=0;i<clip.cells.length;i++){
   int x=i%s[0],z=i/s[0]%s[2],y=i/(s[0]*s[2]),v=clip.cells[i];
   int X=how=='r'?s[2]-1-z:how=='x'?s[0]-1-x:x,Z=how=='r'?x:how=='z'?s[2]-1-z:z,Y=how=='y'?s[1]-1-y:y;
   c.cells[(Y*c.size[2]+Z)*c.size[0]+X]=v<0?v:states.computeIfAbsent(v,q->how=='y'?over(q):Brush.code(Editor.transform(text(q),how)));
  }
  clip=c;clips.put(e.dir,c);
 }
 /** Upside down: stairs, slabs and trapdoors swap halves. */
 static int over(int code){int i=code>>4;return Editor.STAIRS.contains(i)?code^4:i==44||i==126||i==182||i==205||i==96||i==167?code^8:code;}
 void shift(int[] L,int[] H){
  int n=number(0,1,1000);int[] d={number(1,-1,1),number(2,-1,1),number(3,-1,1)};boolean copy=op.equals("stack");
  check(d[0]!=0||d[1]!=0||d[2]!=0,"Falta la dirección");
  if(!copy){
   // Never empty a place whose blocks have nowhere to go.
   each(L,H,(x,y,z)->check(old(x+d[0]*n,y+d[1]*n,z+d[2]*n)!=UNKNOWN,"El destino está sin cargar o fuera de la zona"));
   each(L,H,(x,y,z)->{if((was[index(x,y,z)]&LOCKED)==0)set(x,y,z,codes==null?0:pick());});
  }
  for(int i=copy?1:n;i<=n;i++){
   int[] by=new int[3];for(int j=0;j<3;j++)by[j]=d[j]*i*(copy?H[j]-L[j]+1:1);
   each(L,H,(x,y,z)->{int v=was[index(x,y,z)];if(v>=0&&(v&LOCKED)==0)set(x+by[0],y+by[1],z+by[2],v);});
  }
 }
 void shape(){
  int r=op.equals("polygon")?number(2,1,50):number(1,1,60),tall=hi[1]-lo[1]+1;double[] px=null,pz=null;
  if(op.equals("polygon")){
   int n=number(1,3,32);px=new double[n];pz=new double[n];
   for(int i=0;i<n;i++){double t=Math.toRadians(eye[3])+Math.PI*2*i/n;px[i]=r*Math.cos(t);pz[i]=r*Math.sin(t);}
  }
  final double[] X=px,Z=pz;
  each(lo,hi,(cx,cy,cz)->{
   int x=cx-at[0],y=cy-at[1],z=cz-at[2];double flat=Math.sqrt(x*x+z*z);boolean in;
   switch(op){
    case "sphere":in=x*x+y*y+z*z<=(r+.5)*(r+.5);break;
    case "vsphere":in=shell(Math.sqrt(x*x+y*y+z*z),r);break;
    case "cyl":in=flat<=r+.5;break;
    case "hcyl":in=shell(flat,r);break;
    case "pyramid":case "hpyramid":{int half=r-1-y,d=Math.max(Math.abs(x),Math.abs(z));in=op.equals("pyramid")||y==0?d<=half:d==half;break;}
    case "torus":{double d=Math.hypot(flat-r,y);int s=number(2,1,30);in=number(3,0,1)==1?shell(d,s):d<=s+.5;break;}
    case "cone":{
     boolean down=number(4,0,1)==1;double here=tall==1?r:r*(down?y/(tall-1.0):1-y/(tall-1.0));
     in=number(3,0,1)==1&&y!=(down?tall-1:0)?shell(flat,here):flat<=here+.5;break;
    }
    default:{boolean edge=edge(x,z,X,Z);in=edge||number(4,0,1)==0&&contains(x,z,X,Z);}
   }
   if(in)set(cx,cy,cz,pick());
  });
 }
 static boolean shell(double d,double r){return d<=r+.5&&d>=r-.5;}
 static boolean contains(double x,double z,double[] X,double[] Z){
  boolean in=false;
  for(int i=0,j=X.length-1;i<X.length;j=i++)if(Z[i]>z!=Z[j]>z&&x<(X[j]-X[i])*(z-Z[i])/(Z[j]-Z[i])+X[i])in=!in;
  return in;
 }
 static boolean edge(double x,double z,double[] X,double[] Z){
  for(int i=0,j=X.length-1;i<X.length;j=i++){
   double dx=X[i]-X[j],dz=Z[i]-Z[j],t=Math.max(0,Math.min(1,((x-X[j])*dx+(z-Z[j])*dz)/(dx*dx+dz*dz)));
   if(Math.hypot(x-X[j]-t*dx,z-Z[j]-t*dz)<=.6)return true;
  }
  return false;
 }
 static final int[][] SIDES={{0,-1,0},{1,0,0},{-1,0,0},{0,0,1},{0,0,-1},{0,1,0}};
 void weather(){
  int r=number(0,1,10);double amount=decimal(1,.01,1);boolean rock=op.equals("rockify");
  for(int y=-r-1;y<=r+1;y++)for(int z=-r-1;z<=r+1;z++)for(int x=-r-1;x<=r+1;x++){
   if(x*x+y*y+z*z>(r+.5)*(r+.5))continue;
   int X=at[0]+x,Y=at[1]+y,Z=at[2]+z,v=old(X,Y,Z);if(v<0)continue;
   boolean air=v==0,edge=false;int near=0;
   for(int[] d:SIDES){int q=old(X+d[0],Y+d[1],Z+d[2]);if(q<0)continue;if(q==0)edge=true;else if(near==0&&!open(q)&&!late(q)&&(was[index(X+d[0],Y+d[1],Z+d[2])]&LOCKED)==0)near=q;}
   if(!rock){if(!air&&edge&&random.nextDouble()<amount)set(X,Y,Z,0);continue;}
   double n=noise(X*amount,Y*amount,Z*amount);
   if(!air&&edge&&n<-.2)set(X,Y,Z,0);else if(air&&near!=0&&n>.35)set(X,Y,Z,near);
  }
 }
 /** Smooth noise between -1 and 1, the same for the same place. */
 static double noise(double x,double y,double z){
  int j=(int)Math.floor(y);double v=y-j;v=v*v*(3-2*v);
  return Brush.noise(x+j*37.31,z-j*91.73)*(1-v)+Brush.noise(x+(j+1)*37.31,z-(j+1)*91.73)*v;
 }

 // Moving the player. Reads one column, so nothing is spread over ticks.
 boolean free(int x,int y,int z){int v=fetch(x,y,z);return y>255||v==0||v>0&&(v&LOCKED)==0&&Brush.plant(text(v));}
 boolean room(int x,int y,int z){return free(x,y,z)&&free(x,y+1,z);}
 void to(int x,int y,int z,String said){go=new double[]{x+.5,y,z+.5};answer=said+" · Y="+y;}
 void move(){
  int x=(int)Math.floor(eye[0]),z=(int)Math.floor(eye[2]),y=(int)Math.floor(eye[1]-1.5);
  check(e.inside(new int[]{x,Math.max(0,Math.min(255,y)),z})||op.equals("jumpto"),"Estás fuera de la zona permitida");
  int goal=-1;lo=null;
  switch(op){
   case "up":{int n=number(0,1,255);goal=y;while(goal<y+n&&goal<254&&room(x,goal+1,z))goal++;check(goal>y,"Tenés un techo encima. Probá //ascend");glass(x,goal-1,z);to(x,goal,z,"Subiste "+(goal-y));return;}
   case "ceil":{int gap=number(0,0,255),top=y+2;while(top<256&&free(x,top,z))top++;check(top<256,"No hay techo encima");goal=Math.max(y,top-2-gap);glass(x,goal-1,z);to(x,goal,z,"Bajo el techo");return;}
   case "ascend":for(int i=y+1;i<255&&goal<0;i++)if(room(x,i,z)&&!free(x,i-1,z)&&i>y)goal=i;check(goal>0,"No hay un piso más arriba");to(x,goal,z,"Subiste al piso de arriba");return;
   case "descend":for(int i=y-1;i>0&&goal<0;i--)if(room(x,i,z)&&!free(x,i-1,z))goal=i;check(goal>0,"No hay un piso más abajo");to(x,goal,z,"Bajaste al piso de abajo");return;
   case "jumpto":goal=at[1]+1;while(goal<255&&!room(at[0],goal,at[2]))goal++;check(goal<255&&goal<at[1]+64,"No hay lugar arriba de ese bloque");to(at[0],goal,at[2],"Saltaste");return;
   default:{
    double yaw=Math.toRadians(eye[3]),pitch=Math.toRadians(eye[4]);boolean wall=false;
    for(double t=.25;t<=48;t+=.25){
     int X=(int)Math.floor(eye[0]-Math.sin(yaw)*Math.cos(pitch)*t),Y=(int)Math.floor(eye[1]-Math.sin(pitch)*t),Z=(int)Math.floor(eye[2]+Math.cos(yaw)*Math.cos(pitch)*t);
     if(!free(X,Y,Z)){wall=true;continue;}
     if(!wall)continue;
     if(room(X,Y-1,Z)){to(X,Y-1,Z,"Cruzaste la pared");return;}
     if(room(X,Y,Z)){to(X,Y,Z,"Cruzaste la pared");return;}
    }
    check(false,wall?"No hay lugar del otro lado":"No hay una pared adelante");
   }
  }
 }
 /** Something to stand on. It goes to the journal like any other block. */
 void glass(int x,int y,int z){
  if(fetch(x,y,z)!=0||e.s!=null&&e.s.design.containsKey(key(x,y,z)))return;
  cells.add(new int[]{x,y,z,0,20<<4});
 }
}
