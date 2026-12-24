package obra;
import java.nio.file.*;
import java.util.*;
/** The // commands on a fake world: what each one builds, what it must not touch, and undo back to the exact start. */
class CommandsTest {
 static final Map<Long,String> world=new HashMap<>();
 static long k(int x,int y,int z){return ((long)(x+500)<<32)|((z+500)<<9)|y;}
 static Engine e;static Region last;
 static void check(boolean ok,String m){if(!ok)throw new AssertionError(m);}
 static String at(int x,int y,int z){return world.getOrDefault(k(x,y,z),"0:0");}
 static Map<Long,String> now(){Map<Long,String> m=new HashMap<>(world);m.values().removeIf("0:0"::equals);return m;}
 static int count(String v){int n=0;for(String s:world.values())if(s.equals(v))n++;return n;}
 static double[] eye={.5,66.6,.5,0,0};
 static String run(String name,String box,String from,String mask,String args)throws Exception{
  last=new Region(e,(name+" "+box+" "+from+" "+mask+" "+args).trim(),eye);while(!last.step(1000000)){}return last.result();
 }
 static String run(String name,String box,String args)throws Exception{return run(name,box,"0 65 0","-",args);}
 static void step(boolean undo)throws Exception{Path p=new Brush(e).next(undo);check(p!=null,"Nada para deshacer");Brush.Replay r=new Brush.Replay(e,p,undo);while(!r.step(1000000)){}check(r.kept==0,"Quedaron "+r.kept+" sin volver");}
 /** Runs, looks, undoes, redoes and undoes again. The world must be the same as before. */
 interface Look {void at()throws Exception;}
 static void round(String name,String box,String from,String mask,String args,Look look)throws Exception{
  Map<Long,String> start=now();run(name,box,from,mask,args);Map<Long,String> after=now();check(!start.equals(after),"//"+name+" no hizo nada: "+last.result());
  look.at();step(true);check(start.equals(now()),"Deshacer //"+name);step(false);check(after.equals(now()),"Rehacer //"+name);step(true);check(start.equals(now()),"Deshacer otra vez //"+name);
 }
 static void reject(String name,String box,String from,String mask,String args,String why)throws Exception{
  Map<Long,String> start=now();
  try{run(name,box,from,mask,args);}catch(IllegalArgumentException ex){check(start.equals(now()),"Escribió");check(ex.getMessage().contains(why),"Mensaje: "+ex.getMessage());return;}
  throw new AssertionError("Aceptó //"+name+" "+args);
 }
 static final String NONE="0 0 0 0 0 0",HERE="0 80 0",ALL="0 80 0 4 84 4";
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("region");
  Engine.Grid g=new Engine.Grid(){
   public String read(int x,int y,int z){return x==45?"?":at(x,y,z);}
   public boolean write(int x,int y,int z,int i,int m){world.put(k(x,y,z),i+":"+m);return true;}
   public boolean holds(int i,int m){return i!=54&&i<256;}
  };
  for(int x=-50;x<=50;x++)for(int z=-50;z<=50;z++)for(int y=40;y<=64;y++)world.put(k(x,y,z),y==64?"2:0":y>61?"3:0":"1:0");
  world.put(k(2,82,2),"54:2!");
  e=new Engine(g,root,root.resolve("caja"),0,new int[]{-50,0,-50,50,255,50});
  Map<Long,String> start=now();

  round("set",ALL,HERE,"-","1%98:0",()->{check(count("98:0")==124&&at(2,82,2).equals("54:2!")&&last.locked==1,"set "+last.result());});
  round("set","4 84 4 0 80 0",HERE,"-","50%98:0,50%4:0",()->{int n=count("98:0");check(n>30&&n<95&&n+count("4:0")==124,"mezcla "+n);});
  round("walls",ALL,HERE,"-","1%5:0",()->check(count("5:0")==80,"walls "+count("5:0")));
  round("faces",ALL,HERE,"-","1%5:0",()->check(count("5:0")==98,"faces "+count("5:0")));
  round("line","0 80 0 9 84 3",HERE,"-","1%5:0",()->check(count("5:0")==10&&at(0,80,0).equals("5:0")&&at(9,84,3).equals("5:0"),"line "+count("5:0")));
  // More than the 100000 the old mod could undo.
  round("set","-40 90 -40 40 110 40",HERE,"-","1%1:0",()->check(last.placed==137781,"grande "+last.placed));
  reject("set","-50 0 -50 50 255 50",HERE,"-","1%1:0","máximo");reject("set",ALL,HERE,"-","1%54:2","no se puede poner");reject("set",ALL,HERE,"-","piedra","inválido");reject("set",ALL,HERE,"-","1%64:0","no se puede poner");
  check(run("set","44 90 0 46 90 0","1%1:0").contains("1 sin cargar")&&last.placed==2,"sin cargar "+last.result());step(true);
  check(run("set","49 90 0 52 90 0","1%1:0").contains("2 sin cargar o fuera"),"zona");step(true);

  // A color is not every color, and stairs keep their direction.
  for(int i=0;i<4;i++){world.put(k(10+i,70,0),"35:"+i);world.put(k(10+i,71,0),"53:"+i);}
  round("replace","10 70 0 13 71 0",HERE,"-","35:2 1%1:0",()->check(at(12,70,0).equals("1:0")&&at(11,70,0).equals("35:1"),"replace"));
  round("replace","10 70 0 13 71 0",HERE,"-","35 1%1:0",()->check(at(12,70,0).equals("1:0")&&at(10,70,0).equals("1:0"),"replace todas"));
  round("replace","10 70 0 13 71 0",HERE,"-","53 1%67:0",()->{for(int i=0;i<4;i++)check(at(10+i,71,0).equals("67:"+i),"escalera");});
  round("set","10 70 0 13 71 0",HERE,"35","1%1:0",()->check(at(10,70,0).equals("1:0")&&at(10,71,0).equals("53:0"),"máscara"));
  round("set","10 70 0 13 71 0",HERE,"!35","1%1:0",()->check(at(10,70,0).equals("35:0")&&at(10,71,0).equals("1:0"),"máscara al revés"));
  check(run("count","10 70 0 13 71 0","35").equals("= 8 35=4")&&run("count","10 70 0 13 71 0","35:1").equals("= 8 35:1=1")&&run("distr","10 70 0 13 70 0","").startsWith("= 4 35:"),"contar "+last.answer);

  // Copy, turn and paste: stairs turn with the piece and four turns come back.
  run("copy","10 70 0 13 71 0","10 70 0","-","");Region.Clip first=Region.clips.get(e.dir);
  round("paste",NONE,"20 90 20","-","0 0",()->check(at(20,90,20).equals("35:0")&&at(23,91,20).equals("53:3"),"paste"));
  round("paste",NONE,"20 90 20","-","0 1",()->{},true);
  run("rotate",NONE,"90");round("paste",NONE,"20 90 20","-","0 0",()->check(at(20,90,23).equals("35:3")&&at(20,91,20).equals(Editor.transform("53:0",'r')),"girar"));
  run("rotate",NONE,"270");check(Arrays.equals(first.cells,Region.clips.get(e.dir).cells)&&Arrays.equals(first.low,Region.clips.get(e.dir).low),"Cuatro giros");
  run("flip",NONE,"x");round("paste",NONE,"20 90 20","-","0 0",()->check(at(17,90,20).equals("35:3")&&at(20,91,20).equals("53:1"),"espejar x"));run("flip",NONE,"x");
  run("flip",NONE,"y");round("paste",NONE,"20 90 20","-","0 0",()->check(at(20,89,20).equals("53:4")&&at(20,90,20).equals("35:0"),"espejar y"));
  round("move","10 70 0 13 71 0",HERE,"-","2 1 0 0",()->check(at(10,70,0).equals("0:0")&&at(12,70,0).equals("35:0")&&at(15,70,0).equals("35:3"),"move"));
  round("stack","10 70 0 13 71 0",HERE,"-","3 0 1 0",()->check(at(10,76,0).equals("35:0")&&at(10,70,0).equals("35:0"),"stack"));
  reject("move","10 70 0 13 71 0",HERE,"-","45 1 0 0","fuera de la zona");
  world.keySet().removeAll(Arrays.asList(k(10,70,0),k(11,70,0),k(12,70,0),k(13,70,0),k(10,71,0),k(11,71,0),k(12,71,0),k(13,71,0)));
  world.remove(k(2,82,2));start=now();

  // Shapes: symmetric, and the edge cases that broke before.
  String s="0 100 0";
  round("sphere",NONE,s,"-","1%98:0 4",()->check(at(4,100,0).equals("98:0")&&at(0,96,0).equals("98:0")&&at(0,105,0).equals("0:0"),"sphere"));
  round("vsphere",NONE,s,"-","1%98:0 4",()->check(at(0,100,0).equals("0:0")&&at(-4,100,0).equals("98:0"),"vsphere"));
  round("cyl",NONE,s,"-","1%98:0 3 5",()->check(at(0,104,0).equals("98:0")&&at(0,105,0).equals("0:0"),"cyl"));
  round("hcyl",NONE,s,"-","1%98:0 3 5",()->check(at(0,102,0).equals("0:0")&&at(3,102,0).equals("98:0"),"hcyl"));
  round("pyramid",NONE,s,"-","1%98:0 4",()->check(count("98:0")==49+25+9+1,"pyramid "+count("98:0")));
  round("hpyramid",NONE,s,"-","1%98:0 4",()->check(at(0,101,0).equals("0:0")&&at(0,103,0).equals("98:0"),"hpyramid"));
  round("torus",NONE,s,"-","1%98:0 8 2 0",()->check(at(8,100,0).equals("98:0")&&at(0,100,0).equals("0:0"),"torus"));
  round("torus",NONE,s,"-","1%98:0 8 3 1",()->check(at(8,100,0).equals("0:0")&&at(8,103,0).equals("98:0"),"torus hueco"));
  round("cone",NONE,s,"-","1%98:0 5 1 0 0",()->check(at(5,100,0).equals("98:0"),"cono de un bloque"));
  round("cone",NONE,s,"-","1%98:0 5 8 0 1",()->check(at(5,107,0).equals("98:0")&&at(5,100,0).equals("0:0"),"cono al revés"));
  round("polygon",NONE,s,"-","1%98:0 4 6 2 0",()->{for(int i=0;i<=6;i++)check(at(i,100,0).equals(at(-i,100,0))&&at(0,100,i).equals(at(0,100,-i)),"polígono torcido");check(at(6,100,0).equals("98:0"),"polygon");});
  round("polygon",NONE,s,"-","1%98:0 6 8 2 1",()->check(at(0,100,0).equals("0:0")&&count("98:0")>40,"polígono hueco"));
  round("hollow","-3 45 -3 3 51 3",HERE,"-","1",()->check(at(0,48,0).equals("0:0")&&at(3,48,0).equals("1:0"),"hollow"));

  // Ground.
  round("overlay","-5 60 -5 5 64 5",HERE,"-","1%98:0",()->check(count("98:0")==121&&at(0,65,0).equals("98:0"),"overlay "+count("98:0")));
  world.put(k(0,65,0),"9:0");world.put(k(1,65,0),"31:1");
  round("snow","-5 60 -5 5 70 5",HERE,"-","",()->check(count("78:0")==119&&at(0,66,0).equals("0:0"),"nieve sobre agua o pasto "+count("78:0")));
  round("drain","-5 60 -5 5 70 5",HERE,"-","",()->check(at(0,65,0).equals("0:0")&&at(1,65,0).equals("31:1"),"drain"));
  world.remove(k(0,65,0));world.remove(k(1,65,0));
  run("set","-5 60 -5 5 72 5","1%1:0");world.put(k(0,72,0),"5:0");
  round("naturalize","-5 60 -5 5 75 5",HERE,"-","",()->check(at(3,72,3).equals("2:0")&&at(3,70,3).equals("3:0")&&at(3,68,3).equals("1:0")&&at(0,72,0).equals("5:0"),"naturalize"));
  int before=count("5:0");
  round("smooth","-10 55 -10 10 80 10",HERE,"-","4",()->{int a=0;for(int y=60;y<80;y++)if(!at(5,y,0).equals("0:0"))a=y;check(a<72&&a>64&&count("5:0")==before,"smooth "+a);for(int y=55;y<64;y++)check(!at(0,y,0).equals("0:0"),"hueco");});
  world.put(k(0,72,0),"1:0");step(true);check(start.equals(now()),"Cerro");
  round("green","-5 60 -5 5 64 5",HERE,"-","",()->{},true);
  world.put(k(0,64,0),"3:0");round("green","-5 60 -5 5 64 5",HERE,"-","",()->check(at(0,64,0).equals("2:0"),"green"));world.put(k(0,64,0),"2:0");
  round("noiseset","-10 90 -10 10 99 10",HERE,"-","1%1:0 0.15 0",()->{int n=0;for(int x=-10;x<=10;x++)for(int y=90;y<100;y++)for(int z=-10;z<=10;z++)if(!at(x,y,z).equals("0:0"))n++;check(n>1000&&n<3500,"ruido "+n);});
  round("rockify",NONE,"0 64 0","-","8 0.2",()->{});round("fuzzify",NONE,"0 64 0","-","4 0.4",()->{});
  // Sand only where something holds it.
  check(run("set","0 80 0 2 82 2","1%12:0").contains("27 se caerían")&&last.placed==0,"arena "+last.result());
  round("set","0 65 0 2 67 2",HERE,"-","1%12:0",()->check(count("12:0")==27,"arena apoyada"));

  // Moving around: feet and head need room.
  for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)world.put(k(x,75,z),"5:0");
  Map<Long,String> roof=now();
  run("ceil",NONE,"0");check(last.go[1]==73&&at(0,72,0).equals("20:0"),"ceil "+last.go[1]);step(true);check(roof.equals(now()),"Vidrio");
  run("up",NONE,"4");check(last.go[1]==69&&at(0,68,0).equals("20:0"),"up");step(true);
  run("up",NONE,"30");check(last.go[1]==73,"up atraviesa el techo "+last.go[1]);step(true);
  run("ascend",NONE,"");check(last.go[1]==76,"ascend");eye[1]=77.6;run("descend",NONE,"");check(last.go[1]==65,"descend "+last.go[1]);eye[1]=66.6;
  for(int x=-2;x<=2;x++)for(int y=65;y<70;y++)world.put(k(x,y,5),"5:0");
  run("thru",NONE,"");check(last.go[1]==65&&last.go[2]>6,"thru "+Arrays.toString(last.go));
  run("jumpto",NONE,"0 75 0","-","");check(last.go[1]==76,"jumpto");
  for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)world.remove(k(x,75,z));for(int x=-2;x<=2;x++)for(int y=65;y<70;y++)world.remove(k(x,y,5));

  // A piece of the current work is not touched, or its own undo would stop working.
  e.run("a",new int[]{0,64,-20},0,0);Engine.Plan p=new Editor(e,"forma caja 98:0 3 3 0 0 80 -20").plan();e.validatePlan(p);Engine.save(e.box.resolve("plan.json"),p);e.run("ver",null,0,0);e.run("confirmar",null,0,0);
  Map<Long,String> built=now();
  check(run("set","-3 80 -23 3 84 -17","1%1:0").contains("27 son de la obra")&&count("98:0")==27,"obra "+last.result());step(true);check(built.equals(now()),"Deshacer junto a la obra");
  e.run("deshacer",null,0,0);check(start.equals(now()),"Deshacer la obra");
  // Stopped halfway, undo still returns to the start.
  last=new Region(e,"set 0 90 0 30 120 30 0 0 0 - 1%1:0",eye);while(last.placed==0)last.step(20000);last.cancel=true;last.step(1);check(last.placed>0&&last.placed<29791,"Cortado "+last.placed);
  Path half=new Brush(e).next(true);Brush.Replay r=new Brush.Replay(e,half,true);while(!r.step(1000000)){}check(start.equals(now()),"Deshacer lo cortado");
  while(new Brush(e).next(true)!=null)step(true);check(start.equals(now()),"Final");
  System.out.println("PASS comandos · deshacer exacto y cofres intactos");
 }
 static void round(String name,String box,String from,String mask,String args,Look look,boolean nothing)throws Exception{Map<Long,String> start=now();run(name,box,from,mask,args);check(start.equals(now())&&last.placed==0,"//"+name+" cambió algo");}
}
