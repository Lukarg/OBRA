package obra;

import java.util.*;
import static obra.Engine.check;

/** Integer count per run between long straight corners. Parameter follows arc length, never x % period. */
final class WallLayout {
 final int[] module;
 final double[] u,width;
 final boolean[] corner;
 int count;
 double score;
 int variant;
 WallLayout(WallPath p,WallStyle style,int variation){
  variant=variation;
  int n=p.cells.length;
  module=new int[n];u=new double[n];width=new double[n];corner=new boolean[n];
  int[] starts=p.corners.length<2?new int[]{0}:p.corners;
  for(int j=0;j<starts.length;j++){
   int from=starts[j],to=starts[(j+1)%starts.length];
   if(to<=from)to+=n;
   double length=p.distance[to%n]+(to>=n?p.length:0)-p.distance[from];
   int pieces=Math.max(1,(int)Math.round(length/style.span)+variation);
   double step=length/pieces;
   // Slightly prefer integral groups of the main accent, reserve major piers at corners.
   score+=length*(Math.pow((step-style.span)/style.span,2)+
     (pieces%style.period==0?0:0.009)+(step<6?.2:0));
   for(int k=from;k<to;k++){
    int i=k%n;
    double along=(p.distance[i]+p.distance[i+1])/2+(k>=n?p.length:0)-p.distance[from];
    int m=Math.min(pieces-1,(int)(along/step));
    module[i]=count+m+1;
    u[i]=2*(along/step-m)-1;
    width[i]=step;
    corner[i]=p.corners.length>=2&&Math.min(along,length-along)<2;
   }
   count+=pieces;
  }
  check(count>0&&count<InteriorPlan.FLOOR,"Demasiados paños");
  // Penalize sampled bays without an arch centre. No model calls for variants.
  boolean[] middle=new boolean[count+1];int[] samples=new int[count+1];
  for(int i=0;i<n;i++){samples[module[i]]++;if(Math.abs(u[i])<.25)middle[module[i]]=true;}
  for(int i=1;i<=count;i++)if(!middle[i]||samples[i]<5)score+=4;
 }
 static WallLayout best(WallPath p,WallStyle s){
  WallLayout best=new WallLayout(p,s,0);
  for(int v:new int[]{-1,1}){
   WallLayout alt=new WallLayout(p,s,v);
   if(alt.score<best.score)best=alt;
  }
  return best;
 }
}
