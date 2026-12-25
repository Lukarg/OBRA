package obra;

import java.util.*;
import static obra.WallBlocks.*;
import static obra.Engine.check;

/** A bounded drawing in pit-local coordinates. Replayed by both the MCP preview
 * and the server compiler. Never contains absolute coordinates or raw commands. */
final class InteriorPlan {
 static final int FLOOR=30000;
 static final List<String> SURFACES=Arrays.asList("plain","tiles","rings","star","circuit","tatami","cloister","checker");
 static final List<String> TYPES=Arrays.asList("caja","shell","esfera","cupula","cilindro","cono","piramide","roof","line","aro");
 String surface;
 String edit;
 transient InteriorEdit compiled;
 String[] colors={},ops={},remove={};
 int lift,scale=0;
 boolean level,grade;
 void validate(){
  check(ops!=null&&ops.length<=512&&remove!=null&&remove.length<=256,"Demasiadas operaciones de interior");
  check(surface!=null||ops.length>0||remove.length>0||level||grade||edit!=null,"Falta una operación de interior");
  if(edit!=null)check(surface==null&&ops.length==0&&remove.length==0&&!level&&!grade&&InteriorEdit.supports(edit),"Edición de interior inválida");
  check(lift>=-255&&lift<=255&&scale>=0&&scale<=128,"Medidas de piso inválidas");
  check(colors!=null&&colors.length<=6,"Hasta seis materiales para el piso");
  if(surface!=null)check(SURFACES.contains(surface)&&colors.length>0,"Falta el patrón o la paleta del piso");
  for(String c:colors)check(floorBlock(c),"Material de piso inválido");
  for(String k:remove)Editor.name(k);
  long work=0;
  for(String s:ops){
   Op op=new Op(s);work+=op.work;
   check(work<=12000000,"Demasiado volumen para una revisión");
  }
 }
 static boolean floorBlock(String s){
  int v=code(s);
  return v>=0&&Engine.material(s)&&(cube(v)||id(v)==89||id(v)==169||id(v)==174||id(v)==2||id(v)==3||id(v)==87);
 }
 static boolean allowed(int v,WallRecipe r){
  int family=WallPalette.family(v);
  for(String b:r.ban)if(WallPalette.family(code(b))==family)return false;
  if(!r.strict)return true;
  for(String b:r.use)if(WallPalette.family(code(b))==family)return true;
  return false;
 }
 interface Plot {void set(String piece,int index,int y,int block);}
 static class Op {
  String type,name;
  int block,x,y,z,X,Y,Z;
  long work;
  Op(String s){
   check(s!=null&&s.length()<=128,"Orden de interior demasiado larga");
   String[] f=s.trim().split(" +");
   check(f.length==9&&TYPES.contains(f[0]),"Usá tipo pieza id:meta x y z X Y Z");
   type=f[0];name=f[1];Editor.name(name);check(!name.equals("piso")&&!name.equals("todo"),"Piso y todo son nombres reservados");
   String material=f[2];block="-".equals(material)?0:code(material);
   check(block==0&&"-".equals(material)||block>0&&Engine.material(material)&&!Nature.paired(material)&&placeable(block),
     "Material de interior inválido "+material);
   int[] c=new int[6];
   for(int j=0;j<6;j++){
    c[j]=Integer.parseInt(f[j+3]);check(c[j]>=-512&&c[j]<=512,"Coordenadas fuera de escala");
   }
   x=c[0];y=c[1];z=c[2];X=c[3];Y=c[4];Z=c[5];
   if(type.equals("line"))work=1+Math.max(Math.abs(X-x),Math.max(Math.abs(Y-y),Math.abs(Z-z)));
   else{
    check(X>=x&&Y>=y&&Z>=z,"Ordená los extremos de la figura");
    work=(long)(X-x+1)*(Y-y+1)*(Z-z+1);
   }
  }
  boolean paint(InteriorBrief b,Plot out){
   check(b.floor+Math.min(y,Y)>=b.low&&b.floor+Math.max(y,Y)<=b.high,"La pieza "+name+" sale de la altura disponible");
   boolean hit=false;
   if(type.equals("line")){
    for(int k=0;k<work;k++){
     double t=k/(double)Math.max(1,work-1);
     int i=b.index(x+(int)Math.round((X-x)*t),z+(int)Math.round((Z-z)*t));
     if(i>=0){out.set(name,i,b.floor+y+(int)Math.round((Y-y)*t),block);hit=true;}
    }
    return hit;
   }
   int w=X-x+1,l=Z-z+1,h=Y-y+1;
   for(int a=Math.max(x,-b.cx);a<=Math.min(X,b.width-1-b.cx);a++)for(int c=Math.max(z,-b.cz);c<=Math.min(Z,b.length-1-b.cz);c++){
    int i=b.index(a,c);if(i<0)continue;
    double u=(2.*(a-x)+1-w)/w,v=(2.*(c-z)+1-l)/l,r=u*u+v*v;
    for(int j=0;j<h;j++){
     double up=(j+.5)/h;
     switch(type){
      case "shell":if(a>x&&a<X&&c>z&&c<Z&&j>0&&j<h-1)continue;break;
      case "esfera":if(r+(up*2-1)*(up*2-1)>1)continue;break;
      case "cupula":if(r+up*up>1)continue;break;
      case "cilindro":if(r>1)continue;break;
      case "aro":if(r>1||Math.hypot(Math.abs(u)+2./w,Math.abs(v))<=1&&Math.hypot(Math.abs(u),Math.abs(v)+2./l)<=1)continue;break;
      case "cono":if(Math.sqrt(r)>1-up+1./Math.min(w,l))continue;break;
      case "piramide":if(Math.max(Math.abs(u),Math.abs(v))>1-up+1./Math.min(w,l))continue;break;
      case "roof":if(j!=Math.min(h-1,Math.min(a-x,X-a)))continue;break;
     }
     out.set(name,i,b.floor+y+j,block);hit=true;
    }
   }
   return hit;
  }
 }
 void draw(InteriorBrief b,WallRecipe r,Plot out){
  validate();
  if(surface!=null){
   int y=b.floor+lift;
   check(y>=b.low&&y<=b.high,"El piso sale de la altura disponible");
   int[] palette=new int[6];
   for(int i=0;i<6;i++){
    palette[i]=code(colors[i%colors.length]);check(allowed(palette[i],r),"Material excluido de la paleta de piso");
   }
   FloorPattern pattern=new FloorPattern(b,scale);
   for(int i=b.bits.nextSetBit(0);i>=0;i=b.bits.nextSetBit(i+1)){
    int role=pattern.role(surface,i);
    out.set("piso",i,y,palette[role]);
   }
  }
  for(String s:ops){
   Op op=new Op(s);
   check(op.block==0||allowed(op.block,r),"El material de "+op.name+" está excluido");
   check(op.paint(b,out),"La pieza "+op.name+" queda fuera del perímetro");
  }
 }
}
