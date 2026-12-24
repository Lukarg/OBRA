package obra;

import java.util.*;
import static obra.Engine.check;

/** World-facing bounds use inclusive endpoints. Within the compiler i=z*w+x, world Y unchanged. */
final class WallArea {
 int x,z,w,h,left,right,front,back,lo,hi,dim;
 static WallArea of(Engine.State s){
  check(s!=null&&s.a!=null&&s.ring==null,"Marcá el sitio en el Taller");
  WallArea a=new WallArea();
  if(s.b!=null){
   a.left=Math.min(s.a[0],s.b[0]);a.right=Math.max(s.a[0],s.b[0]);
   a.front=Math.min(s.a[2],s.b[2]);a.back=Math.max(s.a[2],s.b[2]);
  }else{
   check(s.hollow!=null,"Marcá B en la esquina opuesta del hueco");
   a.left=s.a[0]-s.hollow.w/2;a.front=s.a[2]-s.hollow.h/2;
   a.right=a.left+s.hollow.w-1;a.back=a.front+s.hollow.h-1;
  }
  int[] q=s.zone;
  check(a.right-a.left<512&&a.back-a.front<512&&a.right-a.left>=7&&a.back-a.front>=7,"Perímetro de 8 a 512 bloques por lado");
  check(a.left>=q[0]&&a.right<=q[3]&&a.front>=q[2]&&a.back<=q[5],"Selección fuera de zona");
  a.x=Math.max(q[0],a.left-16);a.z=Math.max(q[2],a.front-16);
  a.w=Math.min(q[3],a.right+16)-a.x+1;a.h=Math.min(q[5],a.back+16)-a.z+1;
  a.dim=s.dim;a.lo=Math.max(0,q[1]);a.hi=Math.min(a.dim==-1?122:255,q[4]);
  check(a.hi-a.lo>8,"Altura disponible insuficiente");
  return a;
 }
 int n(){return w*h;}
 int at(int wx,int wz){return wx<x||wx>=x+w||wz<z||wz>=z+h?-1:(wz-z)*w+wx-x;}
 int x(int i){return x+i%w;}
 int z(int i){return z+i/w;}
 boolean inside(int i){return i>=0&&x(i)>=left&&x(i)<=right&&z(i)>=front&&z(i)<=back;}
 int near(int i,int dir){
  switch(dir&3){
   case 0:return i>=w?i-w:-1;
   case 1:return i%w==w-1?-1:i+1;
   case 2:return i+w>=n()?-1:i+w;
   default:return i%w==0?-1:i-1;
  }
 }
 int[] bounds(){return new int[]{left,lo,front,right,hi,back};}
 int chunksX(){return ((x+w-1)>>4)-(x>>4)+1;}
 int chunks(){return chunksX()*(((z+h-1)>>4)-(z>>4)+1);}
 int cx(int chunk){return ((x>>4)+chunk%chunksX())<<4;}
 int cz(int chunk){return ((z>>4)+chunk/chunksX())<<4;}
 int index(int chunk,int k){return at(cx(chunk)+(k&15),cz(chunk)+(k>>4));}
 boolean same(WallArea b){return b!=null&&x==b.x&&z==b.z&&w==b.w&&h==b.h&&lo==b.lo&&hi==b.hi&&dim==b.dim&&Arrays.equals(bounds(),b.bounds());}
}
