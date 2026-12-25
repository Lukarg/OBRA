package obra;
import java.nio.file.*;
import java.util.*;
/** Hand editing on a fake world, through the same review, confirm and undo as any proposal. */
class EditorTest {
 static final Map<String,String> world=new HashMap<>();
 static Engine e;
 static void check(boolean ok,String m){if(!ok)throw new AssertionError(m);}
 static void apply(String order)throws Exception{
  if(Editor.instant(order)){Map<String,String> was=new HashMap<>(world);new Editor(e,order).rename();check(was.equals(world),"Un nombre movió bloques");return;}
  Engine.Plan p=new Editor(e,order).plan();e.validatePlan(p);Engine.save(e.box.resolve("plan.json"),p);
  e.run("ver",null,0,0);
  Engine.Tx t=Engine.load(e.dir.resolve("review"),Engine.Tx.class);
  int[][] cells=Diff.decode(Diff.encode(t.before,t.after));Map<String,String> after=new HashMap<>(world);
  for(int[] c:cells)after.put(c[0]+","+c[1]+","+c[2],c[3]+":"+c[4]);
  e.run("confirmar",null,0,0);
  after.values().removeIf("0:0"::equals);check(after.equals(solid()),"El holograma no muestra lo que se construyó: "+order);
 }
 static Map<String,String> solid(){Map<String,String> m=new HashMap<>(world);m.values().removeIf("0:0"::equals);return m;}
 static void reject(String order,String why)throws Exception{
  Map<String,String> was=solid();
  try{apply(order);}catch(IllegalArgumentException ex){check(ex.getMessage().contains(why),order+" · "+ex.getMessage());check(was.equals(solid()),"Escribió al rechazar");return;}
  throw new AssertionError("Se aceptó "+order);
 }
 static void undo()throws Exception{e.run("deshacer",null,0,0);}
 static Set<String> piece(String n){Set<String> s=new TreeSet<>();for(Map.Entry<String,String> p:e.s.parts.entrySet())if(p.getValue().equals(n))s.add(p.getKey());return s;}
 public static void main(String[] args)throws Exception{
  // Every state, compared with the bridge's own table.
  int states=0;
  for(String row:Files.readAllLines(Paths.get(args[0]))){
   String[] t=row.split(" ");
   for(int i=0;i<3;i++)check(Editor.transform(t[0],"rxz".charAt(i)).equals(t[i+1]),"Giro distinto "+row);
   String v=t[0];for(int i=0;i<4;i++)v=Editor.transform(v,'r');check(v.equals(t[0]),"Cuatro giros "+t[0]);states++;
  }
  check(states>400,"Faltan estados");
  Path root=Files.createTempDirectory("editor");
  Engine.Grid g=new Engine.Grid(){
   public String read(int x,int y,int z){return world.getOrDefault(Engine.key(x,y,z),"0:0");}
   public boolean write(int x,int y,int z,int id,int m){world.put(Engine.key(x,y,z),id+":"+m);return true;}
  };
  for(int x=-30;x<=30;x++)for(int z=-30;z<=30;z++)world.put(x+",60,"+z,"2:0");
  // Somebody built this by hand: a wall with stairs, and a chest.
  for(int x=5;x<=8;x++)for(int y=61;y<=63;y++)world.put(x+","+y+",5",y==63?"53:2":"5:0");
  world.put("9,61,5","54:2!");
  Map<String,String> original=solid();
  e=new Engine(g,root,root.resolve("caja"),0,new int[]{-30,0,-30,30,255,30});
  e.run("a",new int[]{0,60,0},0,0);

  apply("forma caja 98:0 4 3 0 0 60 0");check(piece("caja_1").size()==48&&piece("caja_1").contains("-1,61,-1")&&piece("caja_1").contains("2,63,2"),"Caja mal puesta "+piece("caja_1"));
  reject("girar caja_1 90","no modifica");reject("mover caja_1 0 0 0","hacia dónde");reject("mover nada 1 0 0","No existe");
  reject("mover caja_1 10 0 5","Protegido");reject("mover caja_1 200 0 0","zona");
  // Past the 33 blocks captured around A, and back.
  Map<String,String> near=solid();apply("mover caja_1 -26 0 0");check(piece("caja_1").contains("-27,61,-1"),"No salió del área");
  apply("mover caja_1 0 0 1");e.run("capturar",null,0,0);undo();undo();check(near.equals(solid()),"No volvió del exterior");reject("forma caja 54:0 4 3 0 0 60 0","material");
  reject("explotar caja_1","desconocida");reject("mover caja_1 1; 0 0","número");
  apply("repetir caja_1 0 0 -1 2");check(piece("caja_2").size()==48&&piece("caja_3").contains("2,63,-6"),"Copias "+e.s.parts.values());
  reject("mover caja_1 0 0 -4","Chocaría");undo();
  Map<String,String> box=solid();

  // The world joins the work only with permission, and never a chest.
  e.run("aire",null,0,0);reject("separar 5 61 5","Todo en Selección");e.run("todo",null,0,0);reject("separar 9 61 5","Apuntá");reject("separar 0 200 0","Apuntá");
  apply("separar 5 61 5");check(piece("seleccion_1").size()==8,"Tabique "+piece("seleccion_1"));
  apply("separar 6 63 5");check(piece("seleccion_2").size()==4,"Escaleras");
  apply("unir seleccion_2 seleccion_1");apply("nombrar seleccion_1 pared");check(piece("pared").size()==12,"Unir");
  reject("nombrar pared caja_1","Ya hay");reject("nombrar pared todo","reservado");
  apply("mover pared 0 0 -3");check(!solid().containsKey("5,61,5")&&"53:2".equals(world.get("5,63,2"))&&"54:2!".equals(world.get("9,61,5")),"No se movió la pared");
  apply("espejar pared z");check("53:3".equals(world.get("5,63,2")),"La escalera no se dio vuelta");
  apply("cambiar pared 53:0 67:0");check("67:3".equals(world.get("5,63,2"))&&"5:0".equals(world.get("5,61,2")),"Material");
  reject("cambiar pared 53:0 67:0","no tiene");
  Map<String,String> done=solid();
  apply("girar pared 90");apply("girar pared 90");apply("girar pared 270");apply("girar pared 270");check(done.equals(solid()),"Cuatro giros no vuelven");
  for(int i=0;i<4;i++)undo();
  apply("borrar pared");check(!solid().containsKey("5,61,2")&&!solid().containsKey("5,61,5"),"Quedó la pared");undo();
  undo();undo();undo();check(box.equals(solid()),"Deshacer no devolvió la pared");
  apply("mover pared 0 0 -3");
  // An AI answer that leaves out a taken block keeps its old place empty, and removing everything returns the house to its place.
  Engine.Plan p=new Engine.Plan();p.token=e.s.token;p.blocks=new TreeMap<>();p.parts=new TreeMap<>();Editor.complete(e.s,p);
  check(p.blocks.size()==12&&new HashSet<>(p.blocks.values()).equals(Collections.singleton("0:0")),"Volvería la pared original "+p.blocks);
  p=e.reset();e.validatePlan(p);Engine.save(e.box.resolve("plan.json"),p);e.run("ver",null,0,0);e.run("confirmar",null,0,0);
  check(original.equals(solid()),"Retirar obra no devolvió el terreno");

  // Two corners.
  e.run("a",new int[]{5,61,5},0,0);e.run("b",new int[]{8,63,5},0,0);e.run("todo",null,0,0);
  apply("tomar");check(piece("seleccion_1").size()==12,"Entre A y B");
  p=new Engine.Plan();p.token=e.s.token;p.blocks=new TreeMap<>();p.parts=new TreeMap<>();p.blocks.put("5,61,5","5:0");Editor.complete(e.s,p);
  check(p.blocks.size()==12&&"0:0".equals(p.blocks.get("6,61,5")),"El puente dejaría la pared original");
  // Shapes are symmetric and hollow ones have no inner block.
  for(int kind=0;kind<6;kind++)for(int w:new int[]{1,4,7,20})for(int x=0;x<w;x++)for(int y=0;y<w;y++)for(int z=0;z<w;z++){
   boolean on=Editor.filled(kind,w,w,x,y,z);
   check(on==Editor.filled(kind,w,w,w-1-x,y,z)&&on==Editor.filled(kind,w,w,z,y,x),"Forma torcida "+kind+" "+w);
  }
  for(int kind=0;kind<6;kind++){int n=0;for(int i=0;i<343;i++)if(Editor.filled(kind,7,7,i%7,i/7%7,i/49))n++;check(n>60,"Forma vacía "+kind);}
  // Lines and walls on uneven ground, corners shared, copies in the hand.
  for(int i=0;i<4;i++)world.remove((-20+i)+",60,20");for(int i=0;i<4;i++)world.put((-20+i)+",58,20","1:0");
  e.run("a",new int[]{0,60,0},0,0);Map<String,String> plain=solid();
  apply("linea muro 98:0 1 3 -24 60 20 -10 60 20");Set<String> wall=piece("muro_1");
  check(wall.size()==15*3+4*2&&wall.contains("-18,59,20")&&!wall.contains("-18,58,20")&&wall.contains("-10,63,20"),"Muro "+wall.size());
  apply("linea muro 98:0 1 3 -10 60 20 -10 60 10");check(piece("muro_2").size()==30,"Esquina "+piece("muro_2").size());
  apply("linea linea 5:0 1 1 0 60 10 6 66 10");check(piece("linea_1").size()==7&&piece("linea_1").contains("6,67,10"),"Línea "+piece("linea_1"));
  apply("linea linea 5:0 4 1 10 70 10 20 70 10");check(piece("linea_2").size()>100,"Línea gruesa "+piece("linea_2").size());
  apply("estampar muro_2 1 20 60 -20");Set<String> copy=piece("muro_3");int[] at=Bounds.of(copy);
  check(copy.size()==30&&at[3]-at[0]==9&&at[2]==at[5]&&at[1]==61,"Copia "+Arrays.toString(at));
  reject("linea muro 98:0 1 3 -300 60 0 600 60 0","512");reject("linea muro 54:0 1 3 0 60 0 5 60 0","material");reject("estampar nada 0 0 60 0","No existe");
  for(int i=0;i<5;i++)undo();check(plain.equals(solid()),"Deshacer líneas");
  Hold l=Hold.shape(7,"98:0",2,4,false);check(l.line()&&l.order(new int[]{1,2,3})==null,"Sin inicio");l.from=new int[]{0,60,0};
  l.wheel(1,0,0,false);l.wheel(1,0,0,true);check("linea muro 98:0 3 5 0 60 0 9 60 0".equals(l.order(new int[]{9,60,0}))&&l.order(l.from)==null,"Orden de muro "+l.order(new int[]{9,60,0}));
  // Signs read left to right for whoever places them, whichever way they look.
  check("CASA_DE_ÑANDÚ!".replace("Ú","U").equals(Editor.sign("Casa de ñandú!<>")),"Texto "+Editor.sign("Casa de ñandú!<>"));
  check(Editor.FONT.length()==Editor.LETTERS.length()*7,"Letras incompletas");
  for(int way=0;way<4;way++){
   apply("texto 98:0 2 "+way+" L 20 60 -20");Set<String> sign=piece("texto_1");int[] ahead=Hold.ahead(way),right=Hold.cross(ahead),box2=Bounds.of(sign);
   check(sign.size()==(7+4)*4&&box2[1]==61&&box2[4]==74,"Letra "+sign.size()+" "+Arrays.toString(box2));
   // The upright of an L is on the left.
   Map<Integer,Integer> n=new TreeMap<>();for(String k:sign){int[] q=Engine.pos(k);n.merge((q[0]-20)*right[0]+(q[2]+20)*right[2],1,Integer::sum);}
   check(n.values().iterator().next()==14,"Letra al revés "+way+" "+n);undo();
  }
  reject("texto 98:0 1 0 hola 40 60 40","texto");reject("texto 54:0 1 0 HOLA 40 60 40","material");reject("texto 98:0 1 0 ___ 40 60 40","texto");
  Hold w=Hold.shape(8,"98:0",1,1,false);check(w.order(new int[]{1,2,3})==null,"Texto vacío");w.sign="HOLA";w.facing=2;w.wheel(1,0,0,false);
  check("texto 98:0 2 2 HOLA 1 2 3".equals(w.order(new int[]{1,2,3}))&&!w.line(),"Orden de texto");
  Hold h=Hold.move("torre");check(h.order(null)==null,"Sin mover");
  h.wheel(2,0,0,false);h.wheel(1,90,0,false);h.wheel(-1,0,80,false);check("mover torre -1 1 2".equals(h.order(null)),"Rueda "+h.order(null));
  System.out.println("PASS editor · "+states+" estados iguales al puente, mover, girar, espejar, copiar, tomar del mundo, formas, líneas, muros, pegar, límites y deshacer");
 }
}
