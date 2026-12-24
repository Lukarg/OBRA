package obra;
import static obra.WallBlocks.*;

/** The local bridge only needs proportions, style and an optional target. */
final class WallBrief {
 String ticket,token;
 int length,bottom,top,peak,water,turns,module,panels,unknown;
 boolean legacy,hasCut;
 WallStyle style,selected;
 WallBrief(WallPath path,WallMemory memory,String anchor,double[] ray){
  ticket=Engine.uuid();token=anchor;
  length=(int)Math.round(path.length);bottom=path.bottom;peak=path.highest;water=path.water;
  turns=path.corners.length;top=memory==null?path.typical:memory.top;
  hasCut=path.fromShape;unknown=path.unknown;
  if(memory==null){legacy=path.t.previous.size>0;return;}
  style=memory.style;
  panels=new WallLayout(path,style,memory.variation).count;
  module=aim(path,ray);
  if(module>0)selected=memory.overrides.getOrDefault(module,style);
 }
 static int aim(WallPath p,double[] ray){
  if(ray==null||ray.length!=6)return 0;
  for(double n:ray)if(!Double.isFinite(n))return 0;
  double norm=Math.sqrt(ray[3]*ray[3]+ray[4]*ray[4]+ray[5]*ray[5]);
  if(norm<.9||norm>1.1)return 0;
  for(int j=0;j<=8192;j++){
   double d=j/10.;
   int i=p.a.at((int)Math.floor(ray[0]+ray[3]*d),(int)Math.floor(ray[2]+ray[5]*d));
   int y=(int)Math.floor(ray[1]+ray[4]*d);
   if(i<0||y<p.a.lo||y>p.a.hi)continue;
   int hit=owner(p.t.previous.get(i,y));if(hit!=0)return hit;
   int v=p.t.raw(i,y);if(v!=0&&!soft(v)&&!liquid(v))return 0;
  }
  return 0;
 }
}
