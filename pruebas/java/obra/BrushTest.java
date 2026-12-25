package obra;
import java.nio.file.*;
import java.util.*;
/** Terrain brushes on a fake hillside with a house, a chest and a piece of the work on it. */
class BrushTest {
 static final Map<Long,String> world=new HashMap<>();
 static long k(int x,int y,int z){return ((long)(x+500)<<32)|((z+500)<<9)|y;}
 static Engine e;static int id;
 static void check(boolean ok,String m){if(!ok)throw new AssertionError(m);}
 static int hold(String tool,int r,int p,int x,int z,String block,int times)throws Exception{
  id++;int n=0;for(int i=0;i<times;i++)n+=new Brush(e).paint("pincel "+tool+" "+r+" "+p+" "+x+" "+top(x,z)+" "+z+" "+block+" "+id);return n;
 }
 static int top(int x,int z){for(int y=255;y>0;y--)if(Brush.ground(world.getOrDefault(k(x,y,z),"0:0")))return y;return 0;}
 static Map<Long,String> now(){Map<Long,String> m=new HashMap<>(world);m.values().removeIf("0:0"::equals);return m;}
 static void step(boolean undo)throws Exception{Path p=new Brush(e).next(undo);check(p!=null,"Sin trazo");Brush.Replay r=new Brush.Replay(e,p,undo);while(!r.step(1000000)){}}
 static double rough(){double s=0;for(int x=-8;x<8;x++)for(int z=20;z<36;z++)s+=Math.abs(top(x,z)-top(x+1,z));return s;}
 static void reject(String order)throws Exception{Map<Long,String> was=now();try{new Brush(e).paint(order);}catch(IllegalArgumentException ex){check(was.equals(now()),"Escribió");return;}throw new AssertionError(order);}
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("pincel");
  Engine.Grid g=new Engine.Grid(){
   public String read(int x,int y,int z){return world.getOrDefault(k(x,y,z),"0:0");}
   public boolean write(int x,int y,int z,int i,int m){world.put(k(x,y,z),i+":"+m);return true;}
  };
  for(int x=-60;x<=60;x++)for(int z=-60;z<=60;z++){int h=60+(int)Math.round(2*Math.sin(x*.7)+2*Math.cos(z*.9));for(int y=40;y<=h;y++)world.put(k(x,y,z),y==h?"2:0":y>h-3?"3:0":"1:0");if((x+z)%9==0)world.put(k(x,h+1,z),"31:1");}
  for(int x=3;x<6;x++)for(int y=top(x,0)+1;y<68;y++)world.put(k(x,y,0),"5:0");
  world.put(k(-4,top(-4,0)+1,0),"54:2!");
  Map<Long,String> start=now();
  e=new Engine(g,root,root.resolve("caja"),0,new int[]{-50,0,-50,50,255,50});
  int was=top(0,8);
  check(hold("subir",10,8,0,0,"1:0",12)>300&&top(0,3)>62,"No subió");
  for(int x=3;x<6;x++)check("5:0".equals(world.get(k(x,67,0))),"Tocó la casa");
  boolean chest=false;for(Map.Entry<Long,String> c:now().entrySet())chest|=c.getValue().equals("54:2!");check(chest,"Tocó el cofre");
  for(int x=-9;x<9;x++)for(int z=1;z<9;z++){int y=top(x,z);check("2:0".equals(world.get(k(x,y,z)))&&!Brush.plant(world.getOrDefault(k(x,y+2,z),"0:0")),"Loma sin pasto");for(int i=41;i<y;i++)check(!"0:0".equals(world.getOrDefault(k(x,i,z),"0:0")),"Hueco");}
  Map<Long,String> hill=now();
  hold("bajar",8,10,0,20,"1:0",10);check(top(0,20)<58,"No bajó");
  step(true);check(hill.equals(now()),"Deshacer un trazo");step(true);check(start.equals(now()),"Deshacer el otro");
  step(false);check(hill.equals(now()),"Rehacer");step(true);
  double before=rough();hold("suavizar",12,6,0,28,"1:0",8);check(rough()<before/2,"No suavizó "+before+" "+rough());
  hold("aplanar",10,10,0,28,"1:0",30);Set<Integer> flat=new TreeSet<>();for(int x=-4;x<5;x++)for(int z=24;z<33;z++)flat.add(top(x,z));check(flat.size()==1,"No aplanó "+flat);
  check(new Brush(e).next(false)==null,"Un trazo nuevo conserva lo que se podía rehacer");
  hold("pintar",4,10,0,28,"12:0",1);check("12:0".equals(world.get(k(0,top(0,28),28))),"No pintó");
  check(hold("plantar",10,10,-25,-25,"1:0",3)>10,"No plantó");check(hold("ruido",12,10,25,-25,"1:0",10)>50,"Sin ruido");
  id++;new Brush(e).paint("pincel lapiz 3 5 0 90 0 98:0 "+id);check("98:0".equals(world.get(k(0,92,0)))&&!world.containsKey(k(2,92,2)),"Lápiz");
  id++;new Brush(e).paint("pincel goma 3 5 0 90 0 98:0 "+id);check("0:0".equals(world.get(k(0,92,0))),"Goma");
  id++;new Brush(e).paint("pincel goma 9 5 4 64 0 98:0 "+id);chest=false;for(String v:now().values())chest|=v.equals("54:2!");check(chest,"La goma borró un cofre");
  Map<Long,String> wood=now();hold("arboles",12,9,-25,20,"1:0",30);int logs=0,leaves=0;
  for(Map.Entry<Long,String> c:now().entrySet())if(!c.getValue().equals(wood.get(c.getKey()))){String v=c.getValue();if(v.startsWith("17:"))logs++;else if(v.startsWith("18:"))leaves++;else check(false,"El bosque cambió "+v);}
  check(logs>20&&leaves>logs*3,"Bosque "+logs+" "+leaves);wood=now();
  id++;new Brush(e).paint("pincel cambiar 4 5 30 45 0 98:0 "+id);check("98:0".equals(world.get(k(30,45,0))),"No reemplazó");check(now().size()==wood.size(),"Reemplazar agregó o quitó");
  id++;int sharp=now().size();new Brush(e).paint("pincel lapiz 1 5 -40 90 -40 98:0 "+id);id++;new Brush(e).paint("pincel derretir 4 5 -40 90 -40 98:0 "+id);check(now().size()==sharp,"No derritió");
  for(int kind=0;kind<6;kind++){id++;sharp=now().size();for(int i=0;i<8;i++)new Brush(e).paint("pincel arboles 9 9 "+(-40+kind*16)+" 62 40 "+(kind<4?"17:"+kind:"162:"+(kind-4))+" "+id);check(now().size()>sharp+20,"Especie "+kind);}
  // Symmetry: one stroke, up to four places, stairs turned as in a mirror, one undo.
  Map<Long,String> even=now();id++;new Brush(e).paint("pincel lapiz 1 5 -47 90 -45 53:0 "+id+" 3 -40 -40");
  check("53:0".equals(world.get(k(-47,90,-45)))&&"53:1".equals(world.get(k(-33,90,-45)))&&"53:0".equals(world.get(k(-47,90,-35)))&&"53:1".equals(world.get(k(-33,90,-35))),"Espejo");
  check(Hold.places(new int[]{5,0,9},3,5,0).size()==2&&Hold.places(new int[]{5,0,9},0,0,0).size()==1,"Lugares repetidos");
  step(true);Map<Long,String> back=now();back.values().removeIf("0:0"::equals);even.values().removeIf("0:0"::equals);check(back.equals(even),"Deshacer el espejo");
  Hold b=Hold.brush(9,1,5,"53:0");b.mirror=2;b.center=new int[]{1,2,3};check("pincel lapiz 1 5 7 8 9 53:0 4 2 1 3".equals(b.stroke(new int[]{7,8,9},4)),"Orden con espejo");
  reject("pincel lapiz 1 5 0 90 0 98:0 9 4 0 0");reject("pincel lapiz 1 5 0 90 0 98:0 9 1");
  reject("pincel subir 25 5 0 60 0 1:0 9");reject("pincel subir 5 5 90 60 0 1:0 9");reject("pincel pintar 5 5 0 60 0 54:0 9");reject("pincel nada 5 5 0 60 0 1:0 9");
  while(new Brush(e).next(true)!=null)step(true);check(start.equals(now()),"Deshacer todo");
  // A hollow column with a vein used to stay suspended after flattening.
  int level=top(0,28);
  for(int y=level+1;y<=level+12;y++)world.put(k(1,y,28),y==level+9?"15:0":y>=level+4&&y<=level+7?"0:0":"1:0");
  world.put(k(-1,level+5,28),"54:2!");world.put(k(-1,level+6,28),"1:0");
  Map<Long,String> spires=now();hold("aplanar",3,10,0,28,"1:0",4);
  check(top(1,28)==level&&"54:2!".equals(world.get(k(-1,level+5,28))),"Columna sobre una cueva o cofre");
  step(true);check(spires.equals(now()),"Deshacer el recorte no restauró la veta o la cueva");
  world.clear();world.putAll(start);
  // Strokes made before a revision wait until that revision is undone.
  hold("subir",5,5,-20,0,"1:0",4);e.run("a",new int[]{0,top(0,-20),-20},0,0);
  Engine.Plan p=new Editor(e,"forma caja 98:0 3 3 0 0 80 -20").plan();e.validatePlan(p);Engine.save(e.box.resolve("plan.json"),p);e.run("ver",null,0,0);e.run("confirmar",null,0,0);
  check(new Brush(e).next(true)==null,"Saltearía la obra");Map<Long,String> built=now();
  id++;new Brush(e).paint("pincel goma 8 5 0 82 -20 98:0 "+id);check(built.equals(now()),"La goma tocó una pieza");
  hold("subir",6,9,20,-20,"1:0",5);step(true);check(built.equals(now()),"Trazo posterior");
  e.run("deshacer",null,0,0);check(e.canRedo(),"Sin rehacer");check(new Brush(e).next(true)!=null,"No sigue con el trazo anterior");
  Map<Long,String> undone=now();e.run("rehacer",null,0,0);check(built.equals(now()),"Rehacer la obra");e.run("deshacer",null,0,0);check(undone.equals(now()),"Deshacer otra vez");
  // Several redos in a row.
  e.run("rehacer",null,0,0);
  for(int i=0;i<3;i++){p=new Editor(e,"mover caja_1 0 4 0").plan();e.validatePlan(p);Engine.save(e.box.resolve("plan.json"),p);e.run("ver",null,0,0);e.run("confirmar",null,0,0);}
  Map<Long,String> last=now();for(int i=0;i<4;i++)e.run("deshacer",null,0,0);check(undone.equals(now()),"Cuatro deshacer");
  for(int i=0;i<4;i++)e.run("rehacer",null,0,0);check(last.equals(now())&&!e.canRedo(),"Cuatro rehacer");
  long t=System.nanoTime();int n=hold("subir",24,10,0,-20,"1:0",10);
  System.out.println("PASS pinceles · subir, bajar, suavizar, aplanar, ruido, pintar, plantar, árboles, reemplazar, lápiz, goma, derretir, deshacer y rehacer en cadena · radio 24: "+n+" bloques, "+(System.nanoTime()-t)/10000000+" ms por pasada");
 }
}
