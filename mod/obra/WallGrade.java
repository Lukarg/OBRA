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
  for(int h=y;h<=Math.min(a.hi,y+15);h++){
   int v=t.base(i,h);
   if(!lumber(v)&&id(v)!=18&&id(v)!=161)break;
   for(int d=0;d<4;d++){
    int b=a.near(i,d);
    if(b<0)continue;
    int k=id(t.base(b,h));if(k==18||k==161)return true;
   }
  }
  return false;
 }
 int choose(int target,boolean onlyAir){
  check(target>=p.bottom+5&&target<=a.hi&&target>=p.water,"La cota no contiene el agua o sale de la zona");
  if(a.dim==-1)return target;
  for(int i=0;i<a.n();i++)if(distance[i]==1&&p.surface[i]>target){
   if(onlyAir)target=Math.max(target,p.surface[i]);
   for(int y=p.surface[i];y>target;y--){
    int v=t.base(i,y);
    if(!natural(v)){target=y;break;}
   }
  }
  return target;
 }
 void apply(WallCells out,int top,boolean onlyAir){
  if(onlyAir||a.dim==-1)return;
  for(int i=0;i<a.n();i++){
   int d=distance[i];if(d<1||d>=16||p.surface[i]<=top)continue;
   double v=(d-1)/15.;
   int old=p.surface[i],cut=top+(int)Math.round((old-top)*v*v*(3-2*v));
   if(old<=cut)continue;
   if(p.wet[i]>cut){skipped++;continue;}
   int end=old;
   for(int y=old+1;y<=a.hi;y++){
    int block=t.base(i,y);if(block==0)break;
    if(soft(block)||lumber(block)&&tree(i,y))end=y;
    else{end=-1;break;}
   }
   if(end<0){skipped++;continue;}
   boolean ok=true;
   for(int y=cut+1;y<=end&&ok;y++){
    int block=t.base(i,y);
    if(!natural(block)&&!(y>old&&lumber(block)&&tree(i,y))){ok=false;break;}
    for(int k=0;k<4;k++){
     int q=a.near(i,k);
     if(q<0||t.base(q,y)==UNKNOWN||liquid(t.base(q,y))){ok=false;break;}
    }
   }
   if(!ok||!earth(t.base(i,cut))){skipped++;continue;}
   for(int y=cut+1;y<=end;y++)if(t.base(i,y)!=0){out.put(i,y,packed(0,0));changed++;}
   int skin=t.base(i,old);
   // Only replace the topsoil where its substrate is supported.
   if((id(skin)==2||id(skin)==3||id(skin)==80)&&skin!=t.base(i,cut)){
    out.put(i,cut,packed(0,skin));changed++;
   }
  }
 }
}
