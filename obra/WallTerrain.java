package obra;

import java.util.*;
import static obra.WallBlocks.*;
import static obra.Engine.check;

/** Read on the server thread, compress on the fly. No live world references in the design pass. */
final class WallTerrain {
 final WallArea a;
 final int[][] columns;
 final int[] scratch=new int[256],buffer=new int[256];
 int chunk,k,unknown,runs,read;
 WallCells previous,original;
 WallTerrain(WallArea a){
  this.a=a;columns=new int[a.n()][];
  previous=new WallCells(a.n());original=new WallCells(a.n());
 }
 int percent(){return 100*read/a.n();}
 boolean step(Engine.Grid g,long nanos){
  long start=System.nanoTime();
  g.extend();
  do{
   int i=a.index(chunk,k);
   if(i>=0){
    g.column(a.x(i),a.z(i),a.lo,a.hi,scratch);
    set(i,scratch);read++;
   }
   if(++k==256){chunk++;k=0;g.release();}
   if(chunk==a.chunks())return true;
  }while((k&7)!=0||System.nanoTime()-start<nanos);
  return false;
 }
 void set(int i,int[] values){
  int count=0;boolean missing=false;
  for(int y=a.lo;y<=a.hi;y++){
   int v=values[y];if(v==UNKNOWN)missing=true;
   if(y==a.hi||v!=values[y+1])buffer[count++]=(v<<8)|y;
  }
  if(missing)unknown++;
  runs+=count;
  check(runs<=24000000,"Captura excesivamente fragmentada");
  columns[i]=Arrays.copyOf(buffer,count);
 }
 int raw(int i,int y){
  if(i<0||y<a.lo||y>a.hi||columns[i]==null)return UNKNOWN;
  for(int v:columns[i])if((v&255)>=y)return v>>8;
  return UNKNOWN;
 }
 int base(int i,int y){
  int v=i<0?0:original.get(i,y);
  return v==0?raw(i,y):value(v);
 }
 int result(WallCells goal,int i,int y){
  int v=i<0?0:goal.get(i,y);return v==0?base(i,y):value(v);
 }
 void prior(int i,int y,int before,int after,int owner){
  check(i>=0&&y>=a.lo&&y<=a.hi&&before>=0&&after>=0,"Historial fuera del área");
  check(raw(i,y)==after,"Cambio manual en "+a.x(i)+" "+y+" "+a.z(i));
  original.put(i,y,packed(0,before));previous.put(i,y,packed(owner,after));
 }
 void legacy(Engine.State s){
  check(s.design.isEmpty()||s.parts.containsValue("mural_pano"),"Hay otra obra en la selección. Marcá A de nuevo");
  for(Map.Entry<String,String> e:s.design.entrySet()){
   String key=e.getKey();int[] p=Engine.pos(key);
   int before=code(s.base.get(key));
   check(before>=0&&id(before)!=7,"Estado anterior desconocido o protegido");
   prior(a.at(p[0],p[2]),p[1],before,code(e.getValue()),1);
  }
 }
}
