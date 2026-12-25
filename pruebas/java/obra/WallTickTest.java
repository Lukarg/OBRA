package obra;

import java.nio.file.*;
import static obra.Engine.check;
import static obra.WallArchive.*;
import static obra.WallBlocks.*;
import static obra.WallTxTest.*;

/** Exercise changes between ticks, not just stale proposals. */
public final class WallTickTest {
 static final int LEAF=18*16,NEW_LEAF=161*16+1,CANE=83*16;
 static final class Terrain implements Engine.Grid {
  final World real;
  boolean manual;
  Terrain(WallTerrain t){real=new World(t);}
  public int packed(int x,int y,int z){return real.packed(x,y,z);}
  public String read(int x,int y,int z){return real.read(x,y,z);}
  public boolean write(int x,int y,int z,int b,int m){return real.write(x,y,z,b,m);}
  public boolean placed(int x,int y,int z){return manual;}
 }
 final Path root;
 final Terrain grid;
 final Head h;
 final int x,z;
 final int[] zone;
 Engine engine;
 WallTickTest()throws Exception{
  root=Files.createTempDirectory(Paths.get("build/tmp"),"natural");
  WallPath p=WallLab.synthetic(32,1,70,false);
  grid=new Terrain(p.t);
  Engine.State s=WallLab.selection(32);zone=s.zone;
  restart();s.world=engine.world;engine.publish(s);
  WallRecipe r=new WallRecipe();r.style=new WallStyle();r.top=63;
  WallDesign d=new WallDesign(p,r,null,0);
  int col=-1;
  for(int i=0;i<p.a.n();i++)if(d.out.get(i,70)==packed(0,0)&&d.out.get(i,69)==packed(0,0)){col=i;break;}
  check(col>=0,"Sin ladera de prueba");
  x=p.a.x(col);z=p.a.z(col);
  int[] ys=new int[256];
  for(int y=0;y<256;y++)ys[y]=p.t.raw(col,y);
  ys[69]=3*16;ys[70]=2*16;ys[71]=LEAF;ys[72]=NEW_LEAF;ys[73]=CANE;
  ys[74]=78*16;ys[75]=175*16+2;ys[76]=175*16+10;ys[77]=106*16+1;
  p.t.set(col,ys);
  d.out.put(col,69,packed(0,2*16)); // non-air target must survive refresh
  for(int y=71;y<=77;y++)d.out.put(col,y,packed(0,0));
  h=WallArchive.save(engine,d).h;
 }
 void restart()throws Exception{engine=new Engine(grid,root,root,0,zone);}
 WallBatch begin(boolean undo)throws Exception{return edit(engine,load(engine,h),undo);}
 int at(int y){return grid.packed(x,y,z);}
 void set(int y,int v){grid.write(x,y,z,v>>4,v&15);}
 void until(WallBatch b,int phase)throws Exception{
  while(b.phase<phase)check(!b.step(10000000L),"Terminó antes de tiempo");
 }
 void conflict(WallBatch b)throws Exception{
  try{run(b);throw new AssertionError("Aceptó un cambio ajeno");}
  catch(IllegalArgumentException ex){
   check(ex.getMessage().startsWith("Cambio en ")&&b.conflict!=null,ex.getMessage());b.checkpoint();
  }
 }
 void protectedStates()throws Exception{
  for(int v:new int[]{LEAF+1,LEAF+4,NEW_LEAF,54*16,7*16,152*16,9*16,5*16,17*16}){
   set(71,v);int saved=grid.real.writes;
   conflict(begin(false));
   check(at(71)==v&&grid.real.writes==saved&&!pending(engine),"Tocó un bloque protegido");
  }
  set(71,LEAF+8);grid.manual=true;conflict(begin(false));grid.manual=false;
  int prior=grid.packed(x+1,71,z);grid.write(x+1,71,z,9,0);
  conflict(begin(false));grid.write(x+1,71,z,prior>>4,prior&15);
  set(71,LEAF);
  check(grid.real.live.size==0,"Alteración en verificación");
 }
 void rescan(){
  WallArea a=h.area;
  int i=a.at(x,z);
  WallTerrain t=new WallTerrain(a);int[] col=new int[256];
  col[69]=48;col[70]=106*16+1;
  t.set(i,col);
  t.prior(i,69,16,32,0);t.prior(i,70,32,0,0);
  check(t.base(i,69)==16&&value(t.previous.get(i,69))==48,"Suelo perdido al releer");
  check(value(t.previous.get(i,70))==col[70],"Enredadera perdida al releer");
  t.edited.set((i<<8)|69);
  try{t.prior(i,69,16,32,0);throw new AssertionError("Cambio de otro jugador");}
  catch(IllegalArgumentException ok){check(ok.getMessage().startsWith("Cambio manual"),"Diagnóstico");}
  t.edited.clear();
  try{t.prior(i,69,16,32,1);throw new AssertionError("Paño alterado");}
  catch(IllegalArgumentException ok){check(ok.getMessage().startsWith("Cambio manual"),"Diagnóstico");}
 }
 void neighbors()throws Exception{
  // Outside the reviewed cells only the leaf flag may be restored.
  for(int side=-1;side<=1;side+=2)grid.write(x+side,71,z,18,0);
  grid.write(x,71,z+1,161,1);
  run(begin(false));restart();
  grid.write(x-1,71,z,18,8);
  grid.write(x+1,71,z,18,9); // another species
  grid.write(x,71,z+1,54,0); // another block
  run(begin(true));
  check(grid.packed(x-1,71,z)==LEAF,"No se restauró la hoja vecina");
  check(grid.packed(x+1,71,z)==LEAF+9&&grid.packed(x,71,z+1)==54*16,"Tocó otro bloque vecino");
 }
 void movingTerrain()throws Exception{
  set(69,110*16);set(73,CANE+9);set(74,0);
  WallBatch b=begin(false);
  until(b,1);
  check(b.refreshed==3,"No actualizó el estado anterior");
  // Re-read after preflight to verify that the sparse on-disk change keeps
  // both the old terrain and the requested non-air target.
  WallArchive disk=load(engine,h);
  check(disk.delta.states.size()==3,"Falta el estado durable");
  set(70,3*16);set(71,LEAF+8);set(72,0);set(73,CANE+12);set(76,175*16+8);set(77,106*16+2);
  until(b,2);check(b.tolerated==6,"Se perdieron cambios durante escritura");
  set(69,3*16);set(71,78*16);
  run(b);
  check(b.settled==2&&at(69)==2*16&&at(71)==0,"No verificó el resultado final");
  restart();
  WallBatch undo=begin(true);
  until(undo,2);
  set(71,LEAF+8);set(72,NEW_LEAF+8);set(76,175*16+11);
  run(undo);
  check(undo.settled==3&&at(71)==LEAF&&at(72)==NEW_LEAF,"Follaje incorrecto al restaurar");
  check(at(69)==110*16&&at(70)==2*16&&at(73)==CANE+9&&at(74)==0,"Deshacer perdió cambios previos");
  check(at(76)==175*16+10&&at(77)==106*16+1,"Deshacer de la vegetación");
  set(69,3*16);set(73,CANE);set(74,78*16);
  check(grid.real.live.size==0,"Otras posiciones cambiaron");
 }
 void pairedPlants()throws Exception{
  set(75,0);conflict(begin(false));
  check(at(76)==175*16+10&&!pending(engine),"Eliminó media planta");
  set(76,0);
  WallBatch b=begin(false);run(b);
  check(b.refreshed==2,"No guardó la planta completa");
  restart();run(begin(true));
  check(at(75)==0&&at(76)==0,"Reapareció una planta caída antes de pegar");
 }
 void interrupted()throws Exception{
  WallBatch b=begin(false);until(b,1);set(71,LEAF+8);set(72,54*16);
  conflict(b);
  check(at(71)==0&&at(72)==54*16&&pending(engine),"No se detuvo ante un cofre nuevo");
  restart();
  Frame f=Engine.load(engine.dir.resolve(PENDING),Frame.class);
  WallBatch back=new WallBatch(engine,load(engine,h),f,true);
  until(back,2);set(71,LEAF+8);run(back);
  check(!pending(engine)&&at(71)==LEAF&&at(72)==54*16,"Recuperación tocó el cofre");
  set(72,NEW_LEAF);check(grid.real.live.size==0,"Residuos de aplicación parcial");
 }
 public static void main(String[] args)throws Exception{
  check(!tick(LEAF+4,0)&&!tick(LEAF,LEAF+4)&&!tick(2*16,3*16+1),"Cambio destructivo");
  check(!tick(LEAF,LOCKED)&&!tick(LEAF,UNKNOWN)&&!tick(0,LEAF),"Ausente o no autorizado");
  check(tick(6*16,6*16+8)&&tick(LEAF+8,LEAF)&&tick(NEW_LEAF,NEW_LEAF+8),"Bits de crecimiento");
  WallTickTest t=new WallTickTest();t.protectedStates();t.rescan();t.movingTerrain();
  new WallTickTest().neighbors();
  new WallTickTest().pairedPlants();
  new WallTickTest().interrupted();
  System.out.println("PASS vegetación dinámica · preparación, pegado, comprobación, cofre, reinicio, recuperar y deshacer");
 }
}
