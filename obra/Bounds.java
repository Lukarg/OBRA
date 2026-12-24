package obra;
import java.util.*;
final class Bounds {
 static int[] of(Collection<String> keys){
  int[] box=null;
  for(String k:keys){
   int i=k.indexOf(','),j=k.indexOf(',',i+1);
   int[] p={Integer.parseInt(k.substring(0,i)),Integer.parseInt(k.substring(i+1,j)),Integer.parseInt(k.substring(j+1))};
   if(box==null)box=new int[]{p[0],p[1],p[2],p[0],p[1],p[2]};
   for(int axis=0;axis<3;axis++){
    box[axis]=Math.min(box[axis],p[axis]);box[axis+3]=Math.max(box[axis+3],p[axis]);
   }
  }
  return box;
 }
 static int[] block(int[] p){
  return p==null?null:new int[]{p[0],p[1],p[2],p[0],p[1],p[2]};
 }
 static String size(int[] b){
  return b==null?"":(1+b[3]-b[0])+"×"+(1+b[4]-b[1])+"×"+(1+b[5]-b[2]);
 }
}
