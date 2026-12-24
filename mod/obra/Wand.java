package obra;

import static obra.Engine.check;

/** One immutable click in world coordinates. No block edits. */
final class Wand {
 final String op;
 final int dim;
 final int[] block;
 final double[] hit;
 Wand(int button,int dimension,int[] pos,double[] intersection){
  op=button==0?"marcaA":"marcaB";dim=dimension;block=pos;hit=intersection;
 }
 static boolean handles(boolean on,boolean inGame,boolean axe,boolean down,int button){
  return on&&inGame&&axe&&down&&(button==0||button==1);
 }
 static boolean mark(String op){return "marcaA".equals(op)||"marcaB".equals(op);}
 static double[] end(int dim,int requested,int[] block,double[] hit,double... eye){
  check(dim==requested,"Cambiaste de dimensión. Volvé a marcar");
  check(block!=null&&block.length==3&&hit!=null&&hit.length==3,"Clic inválido");
  double distance=0;
  for(int i=0;i<3;i++){
   double f=hit[i]-block[i],delta=hit[i]-eye[i];
   check(f>=-0.0001&&f<=1.0001,"El clic no coincide con el bloque");
   distance+=delta*delta;
  }
  check(distance>0&&distance<=36,"Acercate al bloque y repetí el clic");
  double[] end=new double[3];
  for(int i=0;i<3;i++)end[i]=hit[i]+(hit[i]-eye[i])*.02/Math.sqrt(distance);
  return end;
 }
 static void protect(Engine.State site,String op){
  if(site==null){check("marcaA".equals(op),"Primero marcá A con clic izquierdo");return;}
  check(site.ring==null,"Salí de Perímetro antes de usar el hacha");
  check(site.wall==null&&site.prev==null&&site.design.isEmpty(),"Hay una obra activa. Usá A en el panel para iniciar otra");
 }
}
