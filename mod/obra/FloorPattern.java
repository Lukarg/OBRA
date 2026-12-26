package obra;
import java.util.*;
import static obra.Engine.check;

/** Real inset distances, including concave boundaries and hand-drawn cuts. */
final class FloorPattern {
 final InteriorBrief b;
 final int[] depth;
 final int step,radius;
 FloorPattern(InteriorBrief b,int scale){
  this.b=b;
  check(b.width>0&&b.width<=512&&b.length>0&&b.length<=512,"Piso inválido");
  b.index(0,0);
  int n=b.width*b.length;
  check(b.bits!=null&&b.bits.length()<=n,"Contorno inválido");
  depth=new int[n];Arrays.fill(depth,-1);
  int[] q=new int[n];int end=0;
  for(int i=b.bits.nextSetBit(0);i>=0;i=b.bits.nextSetBit(i+1)){
   for(int d=0;d<4;d++){
    int j=near(i,d);if(j>=0&&b.bits.get(j))continue;
    depth[i]=0;q[end++]=i;break;
   }
  }
  for(int k=0;k<end;k++){
   int i=q[k];
   for(int d=0;d<4;d++){
    int j=near(i,d);if(j<0||!b.bits.get(j)||depth[j]>=0)continue;
    depth[j]=depth[i]+1;q[end++]=j;
   }
  }
  radius=Math.min(b.width,b.length)/2;
  step=scale>0?Math.max(2,scale):Math.max(4,Math.min(24,radius/5));
 }
 int near(int i,int d){
  switch(d){
   case 0:return i-b.width;
   case 1:return i%b.width==0?-1:i-1;
   case 2:return (i+1)%b.width==0?-1:i+1;
   default:return i+b.width;
  }
 }
 // Palette roles: ground, adjacent shade, structural line, trim, accent, light.
 int role(String kind,int i){
  int x=Math.abs(2*(i%b.width)-b.width+1)/2,z=Math.abs(2*(i/b.width)-b.length+1)/2;
  if(kind.equals("plain"))return 0;
  if(kind.equals("checker"))return (x/step+z/step)%2;
  int d=depth[i],lane=Math.min(x,z),r=(int)Math.round(Math.hypot(x,z)),u=Math.max(x,z);
  int band=radius<12?0:radius<36?1:3;
  if(d<=band)return 2;
  if(d==band+1)return 3;
  if(d==band+2&&radius>=18)return (x+z)%step==0?5:4;
  int a=x%step,c=z%step,k=r%step;
  switch(kind){
   case "star":
   case "rings":
    if(r<=step*2){
     if(r==step*2||r==step*2-2)return 3;
     if(r>=step*2-1)return 2;
     double angle=Math.atan2(z,x);
     double edge=step*(1.18+.49*Math.cos(8*angle));
     if(r<=Math.max(1,step/5))return 5;
     if(Math.abs(edge-r)<.78)return 3;
     return r<edge?4:1;
    }
    if(lane<=1||kind.equals("star")&&Math.abs(x-z)<=1)return k==0?5:3;
    if(k==0)return 2;
    if(k==1)return 3;
    if((int)(Math.atan2(z,x)*16/Math.PI)%2==0)return 1;
    break;
   case "circuit":
    if(r<step*2){
     int oct=u+lane/2;
     if(oct<step/3)return 5;
     if(oct==step||oct==step*2-2)return 4;
     if(oct==step+1||oct==step*2-3)return 3;
     if(lane==0)return 5;
    }
    if(lane==0)return u%step<3?5:4;
    if(lane==1||a==0||c==0)return 2;
    if((a==2&&c<=step/2)||(c==2&&a<=step/2))return a==c?5:4;
    if(lane<=3||Math.abs(a-c)<=1&&a>step/2)return 3;
    break;
   case "cloister":
    if(lane<2)return u%step==0?5:3;
    if((x+z)%step==0||Math.abs(x-z)%step==0)return a==0?5:2;
    if(Math.abs(Math.hypot(a-step*.5,c-step*.5)-step*.37)<.65)return 4;
    if(a==0||c==0)return 3;
    break;
   case "tatami":
    if(lane<2)return u%step==0?4:3;
    if(a==0||c==0)return a==c?5:2;
    if(((x/step+z/step)%2==0?a:c)==step/2)return 3;
    if((x/step+z/step)%3==0)return 1;
    break;
   default:
    if(a==0||c==0)return a==c?5:2;
    if(lane<3)return 4;
    if((x/step+z/step)%2==0)return 1;
  }
  return WallPalette.noise(x,0,z,Math.max(2,step/3))>.66?1:0;
 }
}
