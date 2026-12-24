package obra;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import static obra.Engine.check;
import static obra.WallBlocks.*;

/** RLE preview of the exact proposed surface, not an executable block plan. */
final class WallView {
 static final int NEW=1,KEEP=2,REPLACE=3,REMOVE=4,TERRAIN=5,SELECTED=6,CONFLICT=7;
 static final int MAGIC=0x56495332,MAX=16000000;
 final WallArea a;final int bottom,top,length;
 final short[][] cols;final int[] station,depth;
 int focus=-1;
 double eyeX,eyeZ,dirX,dirZ;int center;
 void camera(WallPath p){
  double best=-1;
  for(int j=0;j<length;j+=focus>=0?1:3){
   int i=p.cells[j];double dx=0,dz=0;
   for(int s=-7;s<=7;s++){
    int f=p.faces[p.wrap(j+s)];
    dx+=f==1?1:f==3?-1:0;dz+=f==2?1:f==0?-1:0;
   }
   double len=Math.hypot(dx,dz);if(len<1)continue;
   dx/=len;dz/=len;
   double range=Math.max(14,(top-bottom)*1.14),dist=0;
   while(dist<range){
    double n=dist+1;
    int q=a.at((int)Math.floor(a.x(i)+.5-dx*n),(int)Math.floor(a.z(i)+.5-dz*n));
    if(q<0||!p.pit.get(q))break;
    dist=n;
   }
   dist=Math.min(range,dist*.93);
   double score=dist+len*.15+(focus>=0?500.0/(1+Math.abs(j-focus)):0);
   if(dist<3||score<=best)continue;
   best=score;center=j;eyeX=a.x(i)+.5-dist*dx;eyeZ=a.z(i)+.5-dist*dz;dirX=dx;dirZ=dz;
  }
 }
 WallView(WallArea area,int base,int y,int n){
  a=area;bottom=base;top=y;length=n;
  cols=new short[a.n()][];station=new int[a.n()];depth=new int[a.n()];
 }
 static int type(int v){return v>>>12;}
 static int block(int v){return v&4095;}
 static boolean solid(int v){return v!=0&&type(v)!=REMOVE&&type(v)!=CONFLICT;}
 int get(int i,int y){return i<0||i>=cols.length||y<0||y>255||cols[i]==null?0:cols[i][y]&65535;}
 void set(int i,int y,int v){
  if(cols[i]==null)cols[i]=new short[256];
  cols[i][y]=(short)v;
 }
 static WallView of(WallDesign d){
  WallPath p=d.p;
  WallView v=new WallView(p.a,p.bottom,d.next==null?p.typical:d.upper,p.cells.length);
  for(int i=0;i<v.cols.length;i++){
   boolean conflict=d.conflicts.get(i);
   if(d.t.previous.cells[i]==null&&d.out.cells[i]==null&&!conflict)continue;
   v.station[i]=p.station[i];v.depth[i]=p.depth[i];
   for(int y=v.a.lo;y<=v.a.hi;y++){
    int target=d.out.get(i,y),prior=d.t.previous.get(i,y);
    if(target==0&&prior==0){
     if(conflict&&y>=v.bottom&&y<=v.top)v.set(i,y,(CONFLICT<<12)|16);
     continue;
    }
    int before=d.t.raw(i,y),after=target==0?d.t.base(i,y):value(target);
    int kind=after==0?REMOVE:target==0||owner(target)==0?TERRAIN:owner(target)==d.focus?SELECTED:
      before==after?KEEP:before==0?NEW:REPLACE;
    if(kind==SELECTED&&v.focus<0)v.focus=v.station[i];
    v.set(i,y,(kind<<12)|(after==0?before:after));
   }
  }
  v.camera(p);return v;
 }
 String encode()throws IOException{
  ByteArrayOutputStream buffer=new ByteArrayOutputStream();
  Deflater deflater=new Deflater(2);
  try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new DeflaterOutputStream(buffer,deflater)))){
   out.writeInt(MAGIC);out.writeInt(a.x);out.writeInt(a.z);out.writeShort(a.w);out.writeShort(a.h);
   out.writeByte(bottom);out.writeByte(top);out.writeShort(length);out.writeInt(focus);out.writeInt(center);out.writeDouble(eyeX);out.writeDouble(eyeZ);out.writeDouble(dirX);out.writeDouble(dirZ);
   for(int i=0;i<cols.length;i++)if(cols[i]!=null){
    out.writeInt(i);out.writeShort(station[i]);out.writeByte(depth[i]);
    for(int y=0;y<256;){
     int value=get(i,y),end=y;
     while(end<255&&get(i,end+1)==value)end++;
     out.writeByte(end);out.writeShort(value);y=end+1;
    }
   }
   out.writeInt(-1);
  }finally{deflater.end();}
  String data=Base64.getEncoder().encodeToString(buffer.toByteArray());
  check(data.length()<=MAX,"Vista previa excesivamente compleja");return data;
 }
 static WallView decode(String data)throws IOException{
  check(data!=null&&data.length()<=MAX,"Vista demasiado grande");
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(new InflaterInputStream(
          new ByteArrayInputStream(Base64.getDecoder().decode(data)))))){
   check(in.readInt()==MAGIC,"Formato de vista incompatible");
   WallArea a=new WallArea();
   a.x=in.readInt();a.z=in.readInt();a.w=in.readUnsignedShort();a.h=in.readUnsignedShort();
   int bottom=in.readUnsignedByte(),top=in.readUnsignedByte(),n=in.readUnsignedShort();
   check(a.w>=8&&a.h>=8&&a.w<=544&&a.h<=544&&top>=bottom&&n>=16&&n<=WallPath.MAX_EDGES,"Límites de vista inválidos");
   WallView v=new WallView(a,bottom,top,n);v.focus=in.readInt();v.center=in.readInt();v.eyeX=in.readDouble();v.eyeZ=in.readDouble();v.dirX=in.readDouble();v.dirZ=in.readDouble();
   int last=-1,used=0;
   while(true){
    int i=in.readInt();if(i==-1)break;
    check(i>last&&i<a.n()&&++used<=80000,"Columnas de vista inválidas");last=i;
    int station=in.readShort(),depth=in.readByte();
    check(station>=-1&&station<n&&depth>=-1&&depth<=3,"Tramo inválido");
    v.station[i]=station;v.depth[i]=depth;v.cols[i]=new short[256];
    for(int y=0;y<256;){
     int end=in.readUnsignedByte(),value=in.readUnsignedShort();
     check(end>=y&&type(value)<=CONFLICT,"Repetición de vista inválida");
     Arrays.fill(v.cols[i],y,end+1,(short)value);y=end+1;
    }
   }
   check(in.read()==-1,"Vista dañada");return v;
  }
 }
}
