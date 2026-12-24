package obra;
import java.util.*;
import static obra.Engine.*;

/** One horizontal selection. The server re-rasterizes it from a bounded description. */
final class DigSpec {
 static final int SIDE=128,TILE=64;
 static final String[] NAMES={"Elipse","Rectángulo","Rombo","Hexágono","Triángulo","Libre"};
 int w=300,h=300,kind,tile;
 boolean bottom,roof;
 String ink="";
 transient BitSet pixels;
 int start(){return bottom?0:6;}
 int end(int dim){return dim==-1?(roof?127:122):255;}
 int nx(){return (w+TILE-1)/TILE;}
 int count(){return nx()*((h+TILE-1)/TILE);}
 int tx(){return tile%nx()*TILE;}
 int tz(){return tile/nx()*TILE;}
 boolean contains(int i,int j){
  if(i<0||j<0||i>=w||j>=h)return false;
  double u=Math.abs((2*i+1-w)/(double)w),v=(2*j+1-h)/(double)h;
  switch(kind){
   case 0:return u*u+v*v<=1;
   case 1:return true;
   case 2:return u+Math.abs(v)<=1;
   case 3:return u+Math.abs(v)*.5<=1;
   case 4:return u*2<=v+1;
   case 5:return bits().get((2*i+1)*64/w+SIDE*((2*j+1)*64/h));
   default:return false;
  }
 }
 BitSet bits(){if(pixels==null)pixels=BitSet.valueOf(Base64.getDecoder().decode(ink));return pixels;}
 void flood(int x,int z,boolean value){
  BitSet b=bits();ArrayDeque<Integer> q=new ArrayDeque<>();q.add(x+SIDE*z);
  while(!q.isEmpty()){
   int i=q.removeFirst();if(b.get(i)==value)continue;b.set(i,value);
   if(i%SIDE>0)q.add(i-1);if(i%SIDE<SIDE-1)q.add(i+1);
   if(i>=SIDE)q.add(i-SIDE);if(i<SIDE*(SIDE-1))q.add(i+SIDE);
  }
  commit();
 }
 void commit(){ink=Base64.getEncoder().encodeToString(bits().toByteArray());}
 void validate(State s){
  check(w>=1&&h>=1&&w<=512&&h<=512&&kind>=0&&kind<NAMES.length&&tile>=0&&tile<count(),"Forma inválida");
  check(ink!=null&&ink.length()<=2732&&bits().length()<=SIDE*SIDE,"Dibujo inválido");
  check(s.dim==0||s.dim==-1,"Solo superficie o Nether");
  check(!roof||s.dim==-1,"Techo solo en el Nether");
  check(start()>=s.zone[1]&&end(s.dim)<=s.zone[4],"El alto excede la zona autorizada");
  int x=s.a[0]-w/2,z=s.a[2]-h/2;
  for(int i=0;i<w;i++)for(int j=0;j<h;j++)if(contains(i,j))
   check(x+i>=s.zone[0]&&x+i<=s.zone[3]&&z+j>=s.zone[2]&&z+j<=s.zone[5],"La figura sale de la zona autorizada");
 }
 int[] bounds(int[] a,int dim){
  int x=a[0]-w/2,z=a[2]-h/2;
  return new int[]{x+tx(),start(),z+tz(),x+Math.min(w,tx()+TILE)-1,end(dim),z+Math.min(h,tz()+TILE)-1};
 }
 boolean inTile(int[] a,int dim,int x,int y,int z){
  int i=x-a[0]+w/2,j=z-a[2]+h/2;
  return y>=start()&&y<=end(dim)&&i>=tx()&&i<tx()+TILE&&j>=tz()&&j<tz()+TILE&&contains(i,j);
 }
 boolean bedrock(int y,int dim){return dim==-1&&y>=123?roof:bottom;}
 int columns(){
  int n=0;for(int x=tx();x<Math.min(w,tx()+TILE);x++)for(int z=tz();z<Math.min(h,tz()+TILE);z++)if(contains(x,z))n++;
  return n;
 }
 void next(int d){
  for(int i=0;i<count();i++){tile=Math.floorMod(tile+d,count());if(columns()>0)break;}
 }
}
