package obra;

import java.util.*;
import static obra.WallBlocks.*;
import static obra.Engine.check;

/** Read on the server thread, compress on the fly. No live world references in the design pass. */
final class WallTerrain {
 final WallArea a;
 final int[][] columns;
 final int[] scratch=new int[256],buffer=new int[256];
 int chunk,unknown,runs,read,scanned;
 BitSet band;
 boolean interior,liveBasis;
 final BitSet edited=new BitSet();
 // Geometry is known after a cut or a committed wall. Include every column
 // used by the shell, grading routine, adjacency checks and line of sight.
 void limit(WallMemory memory,DigSpec cut,double[] ray){
  if(memory==null&&cut==null)return;
  BitSet pit;
  if(memory!=null)pit=BitSet.valueOf(Base64.getDecoder().decode(memory.pit));
  else{
   pit=new BitSet();
   for(int i=0;i<a.n();i++)if(a.inside(i)&&cut.contains(a.x(i)-a.left,a.z(i)-a.front))pit.set(i);
  }
  check(!pit.isEmpty()&&pit.length()<=a.n(),"Contorno guardado inválido");
  band=new BitSet();
  int[] queue=new int[a.n()];int count=0;
  byte[] distance=new byte[a.n()];
  for(int i=pit.nextSetBit(0);i>=0;i=pit.nextSetBit(i+1)){
   for(int d=0;d<4;d++){
    int q=a.near(i,d);
    if(q<0||!pit.get(q)){queue[count++]=i;band.set(i);break;}
   }
  }
  for(int j=0;j<count;j++){
   int i=queue[j];
   if(distance[i]>=16)continue;
   for(int d=0;d<4;d++){
    int q=a.near(i,d);
    if(q<0||band.get(q)||pit.get(q)&&distance[i]>=4)continue;
    distance[q]=(byte)(distance[i]+1);queue[count++]=q;band.set(q);
   }
  }
  if(interior||memory!=null&&memory.inside)band.or(pit);
  if(memory!=null&&WallBrief.validRay(ray)){
   for(int j=0;j<=8192;j++){
    int i=WallBrief.rayColumn(a,ray,j);
    if(i>=0)band.set(i);
   }
  }
 }
 WallCells previous,original;
 WallTerrain(WallArea a){
  this.a=a;columns=new int[a.n()][];
  previous=new WallCells(a.n());original=new WallCells(a.n());
 }
 int percent(){return 100*read/a.n();}
 boolean step(Engine.Grid g,long nanos){
  long start=System.nanoTime();
  g.extend();
  int[][] many=new int[1024][256];int[] at=new int[1024],x=new int[1024],z=new int[1024];
  do{
   int n=0;
   for(int part=0;part<4&&chunk<a.chunks();part++,chunk++)for(int k=0;k<256;k++){
    int i=a.index(chunk,k);if(i<0)continue;
    read++;
    if(band==null||band.get(i)){at[n]=i;x[n]=a.x(i);z[n++]=a.z(i);}
   }
   g.columns(n,x,z,a.lo,a.hi,many);scanned+=n;
   for(int j=0;j<n;j++)set(at[j],many[j]);
   g.release();
   if(chunk==a.chunks()){g.markEdits(a,edited);return true;}
  }while(System.nanoTime()-start<nanos);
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
  int live=raw(i,y);
  // A later rescan must see the current skin of the existing slope. Keep its
  // original substrate for undo and leave the current growth alone on a repaint.
  if(owner==0&&before!=0&&!edited.get((i<<8)|y)&&
    (soil(after)&&soil(live)||after==0&&regrowth(live)||regrowth(after)&&tick(after,live)))after=live;
  // Ownership ends when a cell has been altered since the last commit. On a
  // new survey adopt that cell as real terrain. Recovery/confirm still compare
  // against the frozen reviewed state and never use this path.
  if(liveBasis&&live!=after&&live!=UNKNOWN)return;
  check(live==after,"Cambio manual en "+a.x(i)+" "+y+" "+a.z(i));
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
