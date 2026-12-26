package obra;
import java.util.*;
import static obra.WallBlocks.*;
import static obra.Engine.check;

/** Describes a pit relative to a buildable centre. Only the local renderer gets the full mask. */
final class InteriorBrief {
 int width,length,cx,cz,floor,low,high,rim,columns;
 int[] target;
 String mask;
 int[][] spans,terrain;
 Map<String,int[]> pieces=new TreeMap<>();
 transient BitSet bits;
 transient int ax,az;
 InteriorBrief(WallPath p,WallMemory m,double[] ray){
  WallArea a=p.a;
  int x0=a.w,z0=a.h,x1=-1,z1=-1;
  for(int i=p.interior.nextSetBit(0);i>=0;i=p.interior.nextSetBit(i+1)){
   x0=Math.min(x0,i%a.w);x1=Math.max(x1,i%a.w);
   z0=Math.min(z0,i/a.w);z1=Math.max(z1,i/a.w);
   check(p.t.columns[i]!=null&&p.surface[i]!=-2,"Falta leer parte del interior. Cargá los chunks del perímetro");
  }
  width=x1-x0+1;length=z1-z0+1;
  ax=a.x+x0;az=a.z+z0;
  bits=new BitSet();int best=Integer.MAX_VALUE;
  for(int i=p.interior.nextSetBit(0);i>=0;i=p.interior.nextSetBit(i+1)){
   int x=i%a.w-x0,z=i/a.w-z0;
   bits.set(z*width+x);
   int dx=2*x-width+1,dz=2*z-length+1;
   int score=dx*dx+dz*dz+(p.depth[i]<0?0:1000000);
   if(score<=best){best=score;cx=x;cz=z;}
  }
  columns=bits.cardinality();mask=Base64.getEncoder().encodeToString(bits.toByteArray());
  low=a.lo;high=a.hi;rim=m==null?p.typical:m.top;
  floor=m!=null&&m.floor!=null?m.floor:detect(p);
  check(floor>=low&&floor<=high,"El piso está fuera de la zona habilitada");
  if(WallBrief.validRay(ray))for(int j=0;j<=8192;j++){
   int i=WallBrief.rayColumn(a,ray,j),y=(int)Math.floor(ray[1]+ray[4]*(j/10.));
   if(i<0||y<low||y>high||!p.interior.get(i))continue;
   int v=p.t.raw(i,y);
   if(v!=0&&!soft(v)){target=new int[]{a.x(i)-ax-cx,y-floor,a.z(i)-az-cz};break;}
  }
  if(m!=null&&m.inside)p.t.previous.visit((i,y,v)->{
   String name=m.pieces.get(owner(v));if(name==null||value(v)==0)return;
   int x=a.x(i)-ax-cx,z=a.z(i)-az-cz,h=y-floor;
   int[] b=pieces.computeIfAbsent(name,k->new int[]{x,h,z,x,h,z,0});
   b[0]=Math.min(b[0],x);b[1]=Math.min(b[1],h);b[2]=Math.min(b[2],z);
   b[3]=Math.max(b[3],x);b[4]=Math.max(b[4],h);b[5]=Math.max(b[5],z);b[6]++;
  });
  List<int[]> rows=new ArrayList<>(),obstacles=new ArrayList<>();
  for(int z=0;z<length;z+=Math.max(1,(length+15)/16)){
   for(int x=0;x<width;){
    if(!bits.get(z*width+x)){x++;continue;}
    int start=x;while(x<width&&bits.get(z*width+x))x++;
    if(rows.size()<64)rows.add(new int[]{z-cz,start-cx,x-1-cx});
   }
   for(int x=0;x<width;x+=Math.max(1,(width+9)/10)){
    if(!bits.get(z*width+x))continue;
    int i=a.at(ax+x,az+z);
    for(int y=high;y>=low;y--){
     int v=p.t.raw(i,y);
     if(v==0||soft(v))continue;
     if(y!=floor&&p.depth[i]<0&&obstacles.size()<64)obstacles.add(new int[]{x-cx,z-cz,y-floor,v});
     break;
    }
   }
  }
  spans=rows.toArray(new int[0][]);terrain=obstacles.toArray(new int[0][]);
 }
 // Use the modal contact surface inside the actual cut. A tower or a few
 // leftover pillars cannot pull the floor up. No dependence on mark A's Y.
 static int detect(WallPath p){
  int[] votes=new int[256];int count=0;
  int fallback=Math.max(p.a.lo,p.bottom-1),best=fallback;
  for(int i=p.interior.nextSetBit(0);i>=0;i=p.interior.nextSetBit(i+1)){
   if(p.depth[i]==0)continue;
   for(int y=p.a.hi;y>=p.a.lo;y--){
    int v=p.t.base(i,y);
    if(v==0||soft(v))continue;
    if(v>0&&!liquid(v)){
     int h=id(v)==7&&y<p.a.hi?y+1:y;
     votes[h]++;if(votes[h]>votes[best])best=h;
    }
    break;
   }
   count++;
  }
  return count>0&&votes[best]*3>=count&&best<p.a.hi?best:fallback;
 }
 int index(int x,int z){
  x+=cx;z+=cz;
  if(x<0||z<0||x>=width||z>=length)return -1;
  if(bits==null)bits=BitSet.valueOf(Base64.getDecoder().decode(mask));
  int i=x+z*width;return bits.get(i)?i:-1;
 }
 int[] box(){return new int[]{-cx,low-floor,-cz,width-1-cx,high-floor,length-1-cz};}
}
