package obra;
import java.util.*;
import static obra.WallBlocks.*;
import static obra.Engine.check;

/** Fit a locally sampled 1.12.2 palette to a perceptual ramp, independently of architectural roles. */
final class WallPalette {
 static final Map<Integer,Integer> RGB=new TreeMap<>();
 static final Map<Integer,double[]> LAB=new TreeMap<>();
 static final Set<Integer> CUBES=new TreeSet<>(),CAPS=new TreeSet<>();
 static {
  for(Palette.Entry e:Palette.ALL){
   int c=code(e.key);if(c<0)continue;
   RGB.put(c,e.rgb);LAB.put(c,lab(e.rgb));
   if(cube(c))CUBES.add(c);
   if(cap(c))CAPS.add(c);
  }
 }
 static double linear(int channel){
  double a=(channel&255)/255.;return a<=.04045?a/12.92:Math.pow((a+.055)/1.055,2.4);
 }
 static double[] lab(int rgb){
  double r=linear(rgb>>16),g=linear(rgb>>8),b=linear(rgb);
  double l=Math.cbrt(.4122214708*r+.5363325363*g+.0514459929*b);
  double m=Math.cbrt(.2119034982*r+.6806995451*g+.1073969566*b);
  double s=Math.cbrt(.0883024619*r+.2817188376*g+.6299787005*b);
  return new double[]{.2104542553*l+.793617785*m-.0040720468*s,
   1.9779984951*l-2.428592205*m+.4505937099*s,.0259040371*l+.7827717662*m-.808675766*s};
 }
 static double[] mix(double[] a,double[] b,double t){
  return new double[]{a[0]+t*(b[0]-a[0]),a[1]+t*(b[1]-a[1]),a[2]+t*(b[2]-a[2])};
 }
 static int rgb(int v){return RGB.getOrDefault(v,0x837f74);}
 static int nearest(double[] goal,Collection<Integer> pool){
  double min=1e6;int result=-1;
  for(int v:pool){
   double[] c=LAB.get(v);double l=c[0]-goal[0],a=c[1]-goal[1],b=c[2]-goal[2];
   double d=l*l+1.5*(a*a+b*b);
   if(d<min){result=v;min=d;}
  }
  check(result>=0,"Paleta incompatible. Sumá un bloque sólido y una losa inferior o vidrio");
  return result;
 }
 static double cell(int x,int y,int z){
  int h=x*73856093^y*19349663^z*83492791;h=(h^(h>>>16))*0x45d9f3b;
  return ((h^(h>>>16))&65535)/65535.;
 }
 static double noise(int x,int y,int z,int size){
  int a=Math.floorDiv(x,size),b=Math.floorDiv(y,size),c=Math.floorDiv(z,size);
  double u=(x-a*size)/(double)size,v=(y-b*size)/(double)size,w=(z-c*size)/(double)size;
  double f=0;
  for(int k=0;k<2;k++)f+=(k==0?1-w:w)*((1-v)*((1-u)*cell(a,b,c+k)+u*cell(a+1,b,c+k))
      +v*((1-u)*cell(a,b+1,c+k)+u*cell(a+1,b+1,c+k)));
  return f;
 }
 final int[] roles=new int[6],ramp=new int[65],caps=new int[6];
 final int[] shadow=new int[6];
 final WallStyle style;
 final int scale;
 static int family(int v){
  int id=id(v);
  if(id==17||id==162)return (id<<4)|(v&3);
  if(id==155&&(v&15)>=2)return 155*16+2;
  if(id==202||id==216||id==170)return id*16;
  if(id==44||id==126||id==205||id==182)return v&~8;
  return v;
 }
 WallPalette(WallStyle s,WallRecipe r){
  style=s;scale=r.scale;
  TreeSet<Integer> wall=new TreeSet<>(CUBES),safe=new TreeSet<>(CAPS);
  TreeSet<Integer> use=new TreeSet<>();
  for(String k:r.use)use.add(family(code(k)));
  for(String k:r.ban){int v=family(code(k));wall.remove(v);safe.remove(v);use.remove(v);}
  if(r.strict){wall.retainAll(use);safe.retainAll(use);}
  TreeSet<Integer> prefer=new TreeSet<>(wall);prefer.retainAll(use);
  for(int i=0;i<6;i++){
   int v=family(code(s.colors[i]));
   check(LAB.containsKey(v),"Falta material en el catálogo local");
   roles[i]=!prefer.isEmpty()&&i<3?nearest(LAB.get(v),prefer):wall.contains(v)?v:nearest(LAB.get(v),wall);
   caps[i]=nearest(LAB.get(roles[i]),safe);
  }
  TreeSet<Integer> pool=new TreeSet<>();
  // Keep the gradient within the architectural family. No accidental luminous, transparent or active blocks.
  for(int id:new int[]{1,4,5,24,35,45,48,49,80,98,112,121,155,159,168,172,179,201,206,215,216,251})
   for(int v:wall)if(id(v)==id)pool.add(v);
  for(int v:roles)pool.add(v);
  if(!prefer.isEmpty()){pool.clear();pool.addAll(prefer);}
  double[] from=LAB.get(roles[0]),middle=LAB.get(roles[1]),to=LAB.get(roles[2]);
  if(s.gradient!=0&&from[0]>to[0]){double[] tmp=from;from=to;to=tmp;}
  if(middle[0]<from[0]||middle[0]>to[0])middle=mix(from,to,.5);
  for(int i=0;i<6;i++){
   shadow[i]=roles[i];
   if(!s.art.equals("classic")){
    double[] goal=LAB.get(roles[i]).clone();goal[0]=Math.max(0,goal[0]-.065);
    shadow[i]=nearest(goal,pool);
   }
  }
  for(int i=0;i<65;i++){
   double x=i/64.;
   double[] goal=x<.5?mix(from,middle,x*2):mix(middle,to,x*2-1);
   ramp[i]=nearest(goal,pool);
  }
 }
 int sample(int x,int y,int z,double vertical,int role,int depth,boolean cap){
  if(cap)return caps[role];
  if(role!=1){
   if(scale!=0&&shadow[role]!=roles[role]&&noise(x+style.seed,y,z,scale*5)<style.weather*.008+.10*(1-vertical))return shadow[role];
   return roles[role];
  }
  double g=style.gradient/100.0;
  double f=.5+(vertical-.5)*g;
  if(scale!=0){
   double weather=style.weather/100.;
   f+=weather*(.40*(noise(x,y,z,scale==1?6:13)-.5)+.18*(noise(x+11,y,z,3)-.5)+.13*(cell(x,y,z)-.5));
  }
  f+=.025*(depth-1);
  if(style.gradient==0&&style.weather==0)return roles[1];
  return ramp[Math.max(0,Math.min(64,(int)Math.round(64*f)))];
 }
}
