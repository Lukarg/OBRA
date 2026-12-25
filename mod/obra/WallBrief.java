package obra;
import static obra.WallBlocks.*;

/** The local bridge only needs proportions, style and an optional target. */
final class WallBrief {
 String ticket,token;
 int length,bottom,top,peak,water,turns,module,panels,unknown,scanned,total;
 boolean legacy,hasCut,airOnly;
 WallStyle style,selected;
 InteriorBrief interior;
 // Bounded sample of the contour for the agent, without world coordinates.
 int[][] sectors;
 WallBrief(WallPath path,WallMemory memory,String anchor,double[] ray){
  ticket=Engine.uuid();token=anchor;
  length=(int)Math.round(path.length);bottom=path.bottom;peak=path.highest;water=path.water;
  turns=path.corners.length;top=memory==null?path.typical:memory.top;
  hasCut=path.fromShape;unknown=path.unknown;scanned=path.t.scanned;total=path.a.n();
  sectors=new int[Math.min(32,path.cells.length)][3];
  for(int j=0;j<sectors.length;j++){
   int k=j*path.cells.length/sectors.length,i=path.cells[k];
   int outside=path.a.near(i,path.faces[k]);
   sectors[j]=new int[]{path.faces[k],outside<0?-2:path.surface[outside],outside<0?-2:path.wet[outside]};
  }
  if(path.t.interior)interior=new InteriorBrief(path,memory,ray);
  if(memory==null){legacy=path.t.previous.size>0;return;}
  style=memory.style;
  if(style==null)return;
  panels=new WallLayout(path,style,memory.variation).count;
  module=aim(path,ray);
  if(module>0)selected=memory.overrides.getOrDefault(module,style);
 }
 static boolean validRay(double[] ray){
  if(ray==null||ray.length!=6)return false;
  for(double n:ray)if(!Double.isFinite(n))return false;
  double norm=Math.sqrt(ray[3]*ray[3]+ray[4]*ray[4]+ray[5]*ray[5]);
  return norm>=.9&&norm<=1.1;
 }
 static int rayColumn(WallArea area,double[] ray,int j){
  double d=j/10.;
  return area.at((int)Math.floor(ray[0]+ray[3]*d),(int)Math.floor(ray[2]+ray[5]*d));
 }
 static int aim(WallPath p,double[] ray){
  if(!validRay(ray))return 0;
  for(int j=0;j<=8192;j++){
   double d=j/10.;
   int i=rayColumn(p.a,ray,j);
   int y=(int)Math.floor(ray[1]+ray[4]*d);
   if(i<0||y<p.a.lo||y>p.a.hi)continue;
   int hit=owner(p.t.previous.get(i,y));if(hit!=0)return hit>=InteriorPlan.FLOOR?0:hit;
   int v=p.t.raw(i,y);if(v!=0&&!soft(v)&&!liquid(v))return 0;
  }
  return 0;
 }
}
