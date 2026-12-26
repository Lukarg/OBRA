package obra;

import java.util.*;
import static obra.WallBlocks.*;
import static obra.Engine.check;

/** Blend the natural hillside outwards. Never cut into the Nether roof or remove a liquid. */
final class WallGrade {
 final WallPath p;
 final WallArea a;
 final WallTerrain t;
 final int[] distance;
 int changed,skipped;
 WallGrade(WallPath path){
  p=path;t=p.t;a=p.a;
  distance=new int[a.n()];Arrays.fill(distance,99);
  int[] q=new int[a.n()];int n=0;
  for(int i:p.cells)if(distance[i]>0){distance[i]=0;q[n++]=i;}
  for(int j=0;j<n;j++){
   int i=q[j];
   if(distance[i]==16)continue;
   for(int k=0;k<4;k++){
    int b=a.near(i,k);
    if(b<0||p.pit.get(b)||distance[b]<=distance[i]+1)continue;
    distance[b]=distance[i]+1;q[n++]=b;
   }
  }
 }
 boolean tree(int i,int y){
  int x=a.x(i),z=a.z(i);
  // Branches need not be in the trunk's column. Search a narrow canopy,
  // including branches separated by air, without treating a plank as a tree.
  for(int h=y;h<=Math.min(a.hi,y+24);h++){
   int v=t.base(i,h);
   if(h>y&&v!=0&&!lumber(v)&&!soft(v))break;
   for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
    int q=a.at(x+dx,z+dz);
    if(q<0)continue;
    int k=id(t.base(q,h));if(k==18||k==161)return true;
   }
  }
  return false;
 }
 int choose(int target,boolean onlyAir){
  check(target>=p.bottom+5&&target<=a.hi&&target>=p.water,"La cota no contiene el agua o sale de la zona");
  if(a.dim==-1)return target;
  if(onlyAir)for(int i=0;i<a.n();i++)if(distance[i]==1)target=Math.max(target,p.surface[i]);
  return target;
 }
 int[] profile(int top){
  int[] cuts=p.surface.clone();
  for(int i=0;i<a.n();i++){
   int d=distance[i];if(d<1||d>=16||cuts[i]<=top)continue;
   double v=(d-1)/15.;
   cuts[i]=top+(int)Math.round((cuts[i]-top)*v*v*(3-2*v));
  }
  // Smooth isolated spikes with the second-lowest neighbour, not a single
  // low sample over a ravine. Keep the outermost untouched ring as a seam.
  for(int pass=0;pass<3;pass++){
   int[] next=cuts.clone();
   for(int i=0;i<a.n();i++){
    if(distance[i]<1||distance[i]>=15||cuts[i]<=top)continue;
    int first=256,second=256;
    for(int k=0;k<4;k++){
     int q=a.near(i,k);if(q<0||distance[q]<1||distance[q]>16||cuts[q]<0)continue;
     int h=Math.max(top,cuts[q]);
     if(h<first){second=first;first=h;}else second=Math.min(second,h);
    }
    next[i]=Math.min(cuts[i],second+1);
   }
   cuts=next;
  }
  // Keep continuous ground beneath buildings and water, then taper the cut
  // around their footprint so a preserved pond does not become a pedestal.
  int[] support=new int[a.n()];
  Arrays.fill(support,-1);
  for(int i=0;i<a.n();i++){
   if(distance[i]<1||distance[i]>=16||p.surface[i]<=cuts[i])continue;
   for(int y=cuts[i]+1;y<=a.hi;y++){
    int v=t.base(i,y);
    if(v==0)continue;
    boolean vegetation=lumber(v)&&tree(i,y);
    if((!natural(v)&&!vegetation)||id(v)==79||!open(i,y)){
     support[i]=Math.min(y,p.surface[i]);
    }
   }
  }
  for(int i=0;i<support.length;i++)if(support[i]>=p.surface[i]&&support[i]>cuts[i])skipped++;
  for(int pass=0;pass<15;pass++){
   int[] next=support.clone();boolean moved=false;
   for(int i=0;i<a.n();i++){
    if(support[i]<=0)continue;
    for(int k=0;k<4;k++){
     int q=a.near(i,k);
     if(q<0||distance[q]<1||distance[q]>=16)continue;
     int h=Math.min(p.surface[q],support[i]-1);
     if(h>cuts[q]&&h>next[q]){next[q]=h;moved=true;}
    }
   }
   support=next;if(!moved)break;
  }
  for(int i=0;i<cuts.length;i++)cuts[i]=Math.max(cuts[i],support[i]);
  return cuts;
 }
 boolean open(int i,int y){
  for(int k=0;k<4;k++){
   int q=a.near(i,k);
   if(q<0||t.base(q,y)==UNKNOWN||liquid(t.base(q,y)))return false;
  }
  return !liquid(t.base(i,y+1));
 }
 void apply(WallCells out,int top,boolean onlyAir){
  if(onlyAir||a.dim==-1)return;
  int[] cuts=profile(top);
  for(int i=0;i<a.n();i++){
   int d=distance[i],old=p.surface[i],cut=cuts[i];if(d<1||d>=16||old<=cut||cut<top)continue;
   // A log, a pocket of air or one uneditable voxel must not leave the
   // entire stone column standing. Trim each eligible layer and keep seals.
   boolean held=false,trimmed=false,trunk=false;
   for(int y=cut+1;y<=Math.min(a.hi,old+36);y++){
    int block=t.base(i,y);
    if(block==0)continue;
    if(lumber(block)){
     if(!trunk)trunk=tree(i,y);
     if(!trunk||old==cut&&y==old+1){held=true;break;}
    }else if(!natural(block)){held=true;continue;}
    if(!open(i,y)){held=true;continue;}
    out.put(i,y,packed(0,0));changed++;trimmed=true;
   }
   if(held)skipped++;
   int skin=t.base(i,old);
   if(trimmed&&old>cut&&earth(t.base(i,cut))&&t.result(out,i,cut+1)==0&&
      (id(skin)==2||id(skin)==3||id(skin)==80)&&skin!=t.base(i,cut)){
    out.put(i,cut,packed(0,skin));changed++;
   }
  }
 }
}
