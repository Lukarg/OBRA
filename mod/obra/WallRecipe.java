package obra;

import java.util.*;
import static obra.Engine.check;

/** Closed architectural vocabulary. All dimensions are local or percentages.
 * Each custom relief is mirrored about a bay centre. No scripts, commands or absolute world coordinates. */
final class WallRecipe {
 static final int VERSION=2;
 int version=VERSION;
 String ticket;
 String action="compose"; // compose, paint, spacing, height, repeat, restore, restoreAll, inside
 WallStyle style;
 InteriorPlan inside;
 boolean keepBuildings;
 int[] preserve={};
 boolean protects(int code){return Preserve.has(preserve,code);}
 int top=-1;
 boolean airOnly,focus,strict;
 int scale=1;
 String[] use={},ban={};
 void validate(){
  check(version==VERSION,"Versión de plano incompatible");
  check(Arrays.asList("compose","paint","spacing","height","repeat","restore","restoreAll","inside","motif").contains(action),"Cambio desconocido");
  check(top>=-1&&top<=255&&scale>=0&&scale<=2,"Altura o textura inválida");
  check(!focus||(top<0&&!"restore".equals(action)&&!"height".equals(action)&&!"spacing".equals(action)&&!"repeat".equals(action)),"La altura y el ritmo son globales");
  check(use!=null&&ban!=null&&use.length<=512&&ban.length<=512,"Demasiados materiales");
  check(preserve!=null&&preserve.length<=4096,"Excepciones inválidas");
  for(int k=0;k<preserve.length;k++)check(preserve[k]>0&&preserve[k]<=4095&&(k==0||preserve[k]>preserve[k-1]),"Estado a conservar inválido");
  for(String[] list:new String[][]{use,ban})for(String v:list)
   check(v!=null&&v.matches("[0-9]{1,3}:[0-9]{1,2}")&&WallBlocks.code(v)>=0,"Paleta inválida");
  if("motif".equals(action))check(!focus&&top==-1&&inside==null,"Cambio de motivo inválido");
  if(inside!=null){
   check(!focus&&top==-1&&("inside".equals(action)||"compose".equals(action)),"Combinación de herramientas inválida");
   inside.validate();
  }
  if("inside".equals(action)){check(inside!=null,"Falta el interior");return;}
  if("restoreAll".equals(action)){check(!focus&&top==-1&&inside==null&&preserve.length==0,"Retiro inválido");return;}
  check(style!=null,"Falta el diseño");style.checkStyle();
 }
}

final class WallStyle {
 String art="classic";
 int seed;
 int[][] strokes={};
 String[] colors={"251:7","1:5","1:4","98:0","155:0","168:2"};
 int span=19,period=4,depth=4,plinth=12,crown=9,gradient=85,weather=35;
 String arch="round",rib="taper",motif="diamond";
 int[] belts={16,82};
 // [u0, u1, v0, v1, depth, role] in half-bay coordinates. Role 0..5.
 int[][] relief={{76,100,24,74,2,3},{10,42,86,90,3,4}};
 void checkStyle(){
  check(Arrays.asList("classic","orbital","cathedral","pagoda","canvas").contains(art)&&strokes!=null&&strokes.length<=64,"Composición inválida");
  for(int[] a:strokes)check(a!=null&&a.length==9&&a[0]>=1&&a[0]<=128&&a[1]>=0&&a[1]<a[0]
    &&a[2]>=-100&&a[2]<=100&&a[4]>=-100&&a[4]<=100&&a[3]>=0&&a[3]<=100&&a[5]>=0&&a[5]<=100
    &&a[6]>=1&&a[6]<=4&&a[7]>=0&&a[7]<6&&a[8]>=0&&a[8]<=50,"Trazo inválido");
  check(colors!=null&&colors.length==6,"Faltan funciones de color");
  for(String c:colors)check(c!=null&&c.matches("[0-9]{1,3}:[0-9]{1,2}")&&WallBlocks.cube(WallBlocks.code(c)),"Material no apto para muro");
  check(span>=7&&span<=48&&period>=2&&period<=12&&depth>=1&&depth<=4,"Medidas de módulo inválidas");
  check(plinth>=3&&plinth<=28&&crown>=3&&crown<=24&&Math.abs((long)gradient)<=100&&weather>=0&&weather<=100,"Proporciones inválidas");
  check(Arrays.asList("round","pointed","lintel","steps","none","ogee").contains(arch)
    &&Arrays.asList("taper","twin","fluted","solid","none").contains(rib)
    &&Arrays.asList("diamond","sun","lancet","chevron","cross","key","none").contains(motif),"Perfil desconocido");
  check(belts!=null&&belts.length<=6&&relief!=null&&relief.length<=12,"Demasiadas molduras");
  for(int h:belts)check(h>=0&&h<=100,"Friso inválido");
  for(int[] r:relief)check(r!=null&&r.length==6&&r[0]>=0&&r[0]<=r[1]&&r[1]<=100
   &&r[2]>=0&&r[2]<=r[3]&&r[3]<=100&&r[4]>=1&&r[4]<=4&&r[5]>=0&&r[5]<=5,"Relieve inválido");
 }
 WallStyle paint(WallStyle from){
  WallStyle copy=Engine.G.fromJson(Engine.G.toJson(this),WallStyle.class);
  copy.colors=from.colors;copy.gradient=from.gradient;copy.weather=from.weather;return copy;
 }
}
