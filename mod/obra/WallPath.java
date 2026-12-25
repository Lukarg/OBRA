package obra;

import java.util.*;
import static obra.Engine.check;
import static obra.WallBlocks.*;

/** Ordered boundary with an inward signed band. Chunk boundaries never affect stationing. */
final class WallPath {
 final WallTerrain t;
 final WallArea a;
 final int[] surface,wet,station;
 final byte[] depth;
 final BitSet pit,interior;
 final int[] cells,faces;
 final double[] distance;
 final int bottom,typical,water,highest,low,unknown;
 final double length;
 final int[] corners;
 final boolean fromShape;
 static final int MAX_EDGES=32760;

 WallPath(WallTerrain terrain,DigSpec hollow,WallMemory memory){
  t=terrain;a=t.a;int n=a.n();surface=new int[n];wet=new int[n];
  Arrays.fill(surface,-1);Arrays.fill(wet,-1);
  int[] votes=new int[256];int lost=0;
  for(int i=0;i<n;i++){
   if(t.columns[i]==null){surface[i]=-2;continue;}
   int start=a.lo,free=-1;
   boolean floor=false;
   for(int run:t.columns[i]){
    int end=run&255,code=run>>8;
    if(code==UNKNOWN){lost++;surface[i]=-2;break;}
    // For old projects only the original voxel profile can be used.
    if(t.original.cells[i]!=null)break;
    if(earth(code))surface[i]=end;
    if(liquid(code)||id(code)==79)wet[i]=end;
    if(code==0||soft(code)){
     if(free<0&&floor)free=start;
     if(free>=0&&end-free>=9){votes[free]++;free=-1;floor=false;}
    }else{free=-1;floor=solid(code)||t.interior&&code>0&&!liquid(code)&&replaceable(code);}
    start=end+1;
   }
   if(t.original.cells[i]!=null){
    surface[i]=wet[i]=-1;int gap=0;
    for(int y=a.lo;y<=a.hi;y++){
     int v=t.base(i,y);
     if(v==UNKNOWN){surface[i]=-2;break;}
     if(earth(v))surface[i]=y;
     if(liquid(v)||id(v)==79)wet[i]=y;
     if(v==0||soft(v)){if(++gap==10&&y-10>=a.lo&&solid(t.base(i,y-10)))votes[y-9]++;}
     else gap=0;
    }
   }
  }
  unknown=lost;
  fromShape=hollow!=null;
  int best=-1;
  if(memory!=null)best=memory.bottom;
  else if(hollow!=null)best=hollow.start();
  else{
   // A man-made cut has many columns opening at exactly the same Y. Prefer
   // the lowest substantial common floor to open sky above a lake or plateau.
   int min=Math.max(32,(a.right-a.left+1)*(a.back-a.front+1)/100);
   for(int y=a.lo;y<=a.hi-9;y++)if(votes[y]>=min){
    int high=0;
    for(int i=0;i<n&&high<16;i++)if(Math.max(surface[i],wet[i])>=y+5)high++;
    if(high>=16){best=y;break;}
   }
  }
  check(best>=a.lo&&best+6<=a.hi,"No encontré un piso de perímetro. Rodeá el hueco con A y B");
  bottom=best;
  if(memory!=null)pit=BitSet.valueOf(Base64.getDecoder().decode(memory.pit));
  else{
   BitSet openings=new BitSet(n);
   for(int i=0;i<n;i++)if(a.inside(i)){
    if(hollow!=null){
     if(hollow.contains(a.x(i)-a.left,a.z(i)-a.front))openings.set(i);
    }else if(isOpen(i))openings.set(i);
   }
   pit=outer(openings,hollow!=null);
  }
  check(pit.length()<=n&&pit.cardinality()>=32,"No encontré el hueco principal");
  // The retaining contour surrounds islands. A floor or a shape must still
  // respect every cut-out the player left in a hand-drawn excavation.
  interior=(BitSet)pit.clone();
  if(hollow!=null&&hollow.kind==5)for(int c=pit.nextSetBit(0);c>=0;c=pit.nextSetBit(c+1))
   if(!hollow.contains(a.x(c)-a.left,a.z(c)-a.front))interior.clear(c);
  int start=pit.nextSetBit(0),i=start,d=0;
  int[] path=new int[MAX_EDGES],side=new int[MAX_EDGES];int count=0;
  int[] heights=new int[MAX_EDGES];int samples=0,liquidTop=-1;
  do{
   check(count<MAX_EDGES,"Contorno demasiado fragmentado");
   path[count]=i;side[count++]=d;
   int q=a.near(i,d);
   if(q>=0){
    check(surface[q]!=-2,"Falta terreno junto a la pared");
    int h=Math.max(surface[q],wet[q]);
    if(h>=bottom+5)heights[samples++]=h;
    liquidTop=Math.max(liquidTop,wet[q]);
   }
   // Follow oriented edges with the empty interior on our right.
   int f=a.near(i,d+1);
   if(f<0||!pit.get(f)){d=(d+1)&3;}
   else{
    int diag=a.near(f,d);
    if(diag>=0&&pit.get(diag)){i=diag;d=(d+3)&3;}
    else i=f;
   }
  }while(i!=start||d!=0);
  cells=Arrays.copyOf(path,count);faces=Arrays.copyOf(side,count);
  check(count>=16,"Contorno demasiado chico");
  int edges=0;
  for(int p=pit.nextSetBit(0);p>=0;p=pit.nextSetBit(p+1))
   for(int j=0;j<4;j++){int q=a.near(p,j);if(q<0||!pit.get(q))edges++;}
  check(count==edges,"Hay islas o varios huecos. Elegí un único contorno exterior");
  boolean flat=t.interior&&hollow!=null&&samples<Math.max(4,count/10);
  check(samples>=Math.max(4,count/10)||memory!=null||flat,"Falta pared exterior. Incluí la orilla con A y B");
  Arrays.sort(heights,0,samples);
  water=liquidTop;
  typical=memory==null?Math.max(flat?bottom+5:heights[samples/2],liquidTop):memory.typical;
  highest=samples>0?heights[samples-1]:typical;
  low=samples>0?heights[0]:typical;
  check(typical>=bottom+5&&typical<=a.hi,"Altura de pared fuera de la zona");
  station=new int[n];Arrays.fill(station,-1);depth=new byte[n];Arrays.fill(depth,(byte)-1);
  int[] queue=new int[n];int end=0;
  for(int j=0;j<count;j++)if(station[cells[j]]<0){
   int p=cells[j];station[p]=j;depth[p]=0;queue[end++]=p;
  }
  // Join diagonal contacts on the inside to make a sealed, face-connected shell.
  for(int j=0;j<count;j++){
   int p=cells[j],next=cells[(j+1)%count];
   if(a.x(p)==a.x(next)||a.z(p)==a.z(next))continue;
   int join=a.at(a.x(p),a.z(next));
   if(!pit.get(join))join=a.at(a.x(next),a.z(p));
   check(join>=0&&pit.get(join),"Esquina sin conexión");
   if(station[join]<0){station[join]=j;depth[join]=0;queue[end++]=join;}
  }
  for(int head=0;head<end;head++){
   int p=queue[head],layer=depth[p];
   if(layer>=3)continue;
   for(int k=0;k<4;k++){
    int q=a.near(p,k);
    if(q<0||!pit.get(q)||station[q]>=0)continue;
    // A join is already one block in from the cut. Measure the physical limit
    // against the actual rim as well, even at concave stair steps.
    if(layer==2&&!withinFour(q))continue;
    station[q]=station[p];depth[q]=(byte)(layer+1);queue[end++]=q;
   }
  }
  // A flood gives the correct inset but the first parent wins ties, skewing
  // ornament over rounded cuts. Project onto a smoothed local tangent instead.
  for(int k=0;k<n;k++)if(depth[k]>=0){
   int at=station[k],closest=at;
   double min=Double.MAX_VALUE;
   for(int offset=-5;offset<=5;offset++){
    int j=wrap(at+offset),v0=vertex(j),v1=vertex(j+1);
    double x=k%a.w+.5-(v0%(a.w+1)+v1%(a.w+1))*.5;
    double z=k/a.w+.5-(v0/(a.w+1)+v1/(a.w+1))*.5;
    int startV=vertex(j-3),endV=vertex(j+4);
    double dx=endV%(a.w+1)-startV%(a.w+1),dz=endV/(a.w+1)-startV/(a.w+1);
    double tangent=x*dx+z*dz;
    double score=.18*(x*x+z*z)+tangent*tangent/Math.max(1,dx*dx+dz*dz);
    if(score<min){min=score;closest=j;}
   }
   station[k]=closest;
  }
  distance=new double[count+1];ArrayList<Integer> turns=new ArrayList<>();
  for(int j=0;j<count;j++){
   int b=vertex(j-3),c=vertex(j+3);
   double span=Math.hypot(b%(a.w+1)-c%(a.w+1),b/(a.w+1)-c/(a.w+1))/6.0;
   distance[j+1]=distance[j]+Math.max(.35,span);
   if(faces[j]!=faces[wrap(j-1)]&&straight(j,1,5)&&straight(j-1,-1,5))turns.add(j);
  }
  length=distance[count];corners=turns.stream().mapToInt(Integer::intValue).toArray();
 }
 int wrap(int k){return Math.floorMod(k,cells.length);}
 boolean straight(int k,int step,int size){
  for(int j=1;j<size;j++)if(faces[wrap(k)]!=faces[wrap(k+j*step)])return false;
  return true;
 }
 int vertex(int k){
  int j=wrap(k),i=cells[j],side=faces[j];
  return (i/a.w+(side>=2?1:0))*(a.w+1)+i%a.w+((side==1||side==2)?1:0);
 }
 boolean withinFour(int p){
  for(int dx=-4;dx<=4;dx++)for(int dz=-4+Math.abs(dx);dz<=4-Math.abs(dx);dz++){
   int q=a.at(a.x(p)+dx,a.z(p)+dz);if(q<0||!pit.get(q))return true;
  }
  return false;
 }
 boolean isOpen(int i){
  if(surface[i]==-2)return false;
  int first=0,open=0,span=Math.min(28,a.hi-bottom+1);
  for(int j=0;j<span;j++){
   int v=t.base(i,bottom+j);
   if(v==0||soft(v)){if(j<4)first++;open++;}
  }
  return first>=3&&open*5>=span*4;
 }
 // Discard caves and isolated shafts. Flood the exterior so internal farms
 // never become additional walls.
 BitSet outer(BitSet openings,boolean exact){
  int[] q=new int[a.n()];BitSet main=new BitSet(a.n());
  int best=0,second=0;
  while(!openings.isEmpty()){
   int seed=openings.nextSetBit(0);q[0]=seed;openings.clear(seed);
   int size=spread(q,1,openings);
   if(size>best){main.clear();for(int j=0;j<size;j++)main.set(q[j]);second=best;best=size;}
   else second=Math.max(second,size);
  }
  check(!exact||second==0,"La figura tiene sectores separados. Seleccioná uno con A y B");
  check(exact||second*2<best,"Hay más de un hueco posible. Ajustá A y B");
  BitSet outside=new BitSet(a.n());int n=0;
  for(int i=0;i<a.n();i++)if(!main.get(i)){
   if(i%a.w==0||i%a.w==a.w-1||i<a.w||i>=a.n()-a.w)q[n++]=i;
   else outside.set(i);
  }
  spread(q,n,outside);main.or(outside);
  return main;
 }
 int spread(int[] q,int n,BitSet pending){
  for(int i=0;i<n;i++)for(int d=0;d<4;d++){
   int k=a.near(q[i],d);
   if(k>=0&&pending.get(k)){pending.clear(k);q[n++]=k;}
  }
  return n;
 }
}
