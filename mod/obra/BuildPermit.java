package obra;

import java.util.Arrays;
import java.util.Objects;

/** One explicit request, one connection, one frozen selection and one write set. */
final class BuildPermit {
 final Object session;
 String anchor;
 final int dim;
 final int[] bounds,a,b;
 final boolean wall,grade;
 final String mode;
 final ReviewContext draft;
 BuildPermit(Workshop w,String text){
  session=w.session;anchor=w.site.anchor;dim=w.dimension;
  wall=WallPrompt.match(w.site,text);
  grade=wall&&!w.site.wallAir;mode=w.site.mode;
  bounds=box(w.site,wall,text);draft=new ReviewContext(text,w.options());
  a=w.site.a.clone();b=w.site.b==null?null:w.site.b.clone();
 }
 static int[] box(Wire.Data s,boolean wall){
  return box(s,wall,null);
 }
 static int[] box(Wire.Data s,boolean wall,String text){
  if(!wall)return s.area==null?null:s.area.clone();
  int[] a=s.a,b=s.b;
  if(a==null||b==null&&(!s.excavated||s.area==null))return null;
  int[] box=b==null?s.area.clone():new int[]{Math.min(a[0],b[0]),0,Math.min(a[2],b[2]),Math.max(a[0],b[0]),255,Math.max(a[2],b[2])};
  boolean inside=text!=null&&WallPrompt.inside(text);
  box[1]=s.dim==-1&&!inside?6:0;box[4]=s.dim==-1?122:255;
  if(!s.wallAir&&(!inside||WallPrompt.grade(text)||WallPrompt.combined(text))&&(text==null||!WallPrompt.air(text))){
   box[0]-=16;box[2]-=16;box[3]+=16;box[5]+=16;
  }
  return box;
 }
 boolean matches(Workshop w){
  return !w.site.partial&&!w.fallback&&session!=null&&session==w.session&&session==w.connection()&&
    dim==w.dimension&&dim==w.site.dim&&wall==w.wallRequest&&grade==(wall&&!w.site.wallAir)&&Objects.equals(mode,w.site.mode)&&
    Arrays.equals(w.site.a,a)&&Arrays.equals(w.site.b,b)&&Arrays.equals(bounds,box(w.site,wall,w.text))&&draft.matches(w.text,w.options());
 }
 boolean permits(Workshop w,int[] foot){
  if(foot==null||bounds==null||foot.length!=6||anchor==null||!anchor.equals(w.site.anchor)||!matches(w))return false;
  for(int i=0;i<3;i++)if(foot[i]<bounds[i]||foot[i+3]>bounds[i+3]||foot[i]>foot[i+3])return false;
  return true;
 }
}
