package obra;
import java.util.*;
import java.nio.file.*;
import com.google.gson.*;
import static obra.WallStudio.*;
import static obra.WallBlocks.*;
import static obra.Engine.*;

/** A floor is a subset of a project, not a wall style or a fresh selection. */
public class InteriorTest {
 static void reject(Runnable run){try{run.run();throw new AssertionError("Se aceptó una orden inválida");}catch(IllegalArgumentException expected){}}
 static WallPath pit(int size,int ground,int kind,boolean marked){
  WallArea a=WallArea.of(WallLab.selection(size));WallTerrain t=new WallTerrain(a);t.interior=true;
  DigSpec dig=new DigSpec();dig.w=dig.h=size;dig.kind=kind;
  if(kind==5){
   for(int i=0;i<128;i++)for(int j=0;j<128;j++)if(i<52||i>=76||j<52||j>=76)dig.bits().set(j*128+i);
   dig.commit();
  }
  for(int i=0;i<a.n();i++){
   boolean cut=dig.contains(a.x(i)-a.left,a.z(i)-a.front);
   Arrays.fill(t.scratch,0);Arrays.fill(t.scratch,0,(cut?ground:ground+48)+1,16);
   if(a.x(i)==3&&a.z(i)==0&&cut)Arrays.fill(t.scratch,ground+1,ground+15,16);
   if(a.x(i)==4&&a.z(i)==0&&cut)t.scratch[ground]=LOCKED;
   if(a.x(i)==5&&a.z(i)==0&&cut)t.scratch[ground]=7*16;
   if(a.x(i)==6&&a.z(i)==0&&cut)t.scratch[ground]=152*16;
   if(a.x(i)==7&&a.z(i)==0&&cut)t.scratch[ground]=5*16;
   t.set(i,t.scratch);
  }
  return new WallPath(t,marked?dig:null,null);
 }
 static WallRecipe localPlan(WallPath path,String text){
  WallBrief b=new WallBrief(path,null,"test",null);WallRecipe r=new WallRecipe();
  check(local(text,b,r,72)!=null,"Pedido sin resolver "+text);r.validate();return r;
 }
 static WallDesign floor(WallPath p,String prompt){return new WallDesign(p,localPlan(p,prompt),null,0);}
 static void shoreline(){
  WallPath path=WallLab.synthetic(48,0,80,true);
  WallGrade grade=new WallGrade(path);int[] profile=new int[256];
  int pond=-1,house=-1;
  for(int i=0;i<grade.distance.length;i++)if(grade.distance[i]==4){
   if(pond<0)pond=i;else house=i;
  }
  check(pond>=0&&house!=pond,"Faltan columnas exteriores");
  Arrays.fill(profile,0,81,16);profile[80]=12*16;profile[81]=9*16;path.t.set(pond,profile);
  profile[81]=4*16;path.t.set(house,profile);
  WallCells out=new WallCells(path.a.n());grade.apply(out,60,false);
  for(int i:new int[]{pond,house})for(int y=60;y<=81;y++)
   check(out.get(i,y)==0,"Se socavó la base de la orilla o la casa");
  check(out.size>0,"No recortó la ladera libre");
  InteriorBrief b=new InteriorBrief(path,null,null);FloorPattern f=new FloorPattern(b,4);
  for(int i=0;i<b.width*b.length;i++)if(b.bits.get(i))
   check(f.role("circuit",i)==f.role("circuit",b.width*b.length-1-i),"Piso asimétrico");
 }
 static void routes(){
  check(!WallPrompt.inside("hacé un perímetro futurista")&&!WallPrompt.inside("diseñá el perímetro")&&WallPrompt.inside("una casa dentro del perímetro"),"Ruta de perímetro");
  Wire.Data s=new Wire.Data();s.excavated=true;s.a=new int[]{0,99,0};
  for(String q:new String[]{"una base central", "piso de piedra","puente junto a la pared","hacé un templo japonés","nivelá el terreno","colocá una torre al norte","pisos y paredes"}){
   check(WallPrompt.match(s,q)&&WallPrompt.inside(q),"Interior "+q);
  }
  for(String q:new String[]{"paredes estilo japonés","Revestí el perímetro con una muralla industrial","retirá la muralla","invertí el degradado","sacá los pilares de este tramo"})
   check(WallPrompt.match(s,q)&&!WallPrompt.inside(q),"Pared "+q);
  s.excavated=false;
  check(!WallPrompt.match(s,"casa de dos pisos"),"Confundió el taller con perímetro");
  check(WallPrompt.air("poné una fuente solo en el aire")&&WallPrompt.air("SOLO AIRE")&&!WallPrompt.air("un gran edificio"),"Regla de aire");
  check(WallPrompt.inside("Una torre de estilo japonés junto a la muralla")&&!WallPrompt.inside("Una muralla con torres desde el piso hasta arriba"),"Objeto frente a pared");
  check(Preserve.has(Preserve.states("sacá todo excepto 35:7"),35*16+7)&&!Preserve.has(Preserve.states("sacá todo excepto 35:7"),35*16+8),"Excepción de metadato");
  check(Preserve.has(Preserve.states("sin tocar los árboles ni el agua"),9*16+1)&&Preserve.has(Preserve.states("sin tocar los árboles ni el agua"),18*16+8),"Árbol y agua");
  check(WallPrompt.combined("el piso y las paredes")&&!WallPrompt.combined("un puente junto a las paredes"),"Combinación de pedidos");
  check(WallPrompt.inside("cambiá el piso sin tocar la muralla")&&!WallPrompt.inside("pintá la muralla sin tocar el piso"),"Confundió una excepción con el objetivo");
  check(WallPrompt.air("hacé un puente, no cambies ningún bloque")&&!WallPrompt.air("no cambies la lana"),"Interpretó una excepción como solo aire");
 }
 static void level()throws Exception{
  WallPath spire=pit(48,32,0,false);
  int idx=spire.a.at(3,0);
  int[] cells=new int[256];Arrays.fill(cells,0,36,16);Arrays.fill(cells,39,43,15*16);
  spire.t.set(idx,cells);
  WallDesign flat=floor(spire,"Nivelá el piso del perímetro");
  check(flat.removed==7&&flat.replaced==0&&flat.exterior==0&&flat.request.inside.surface==null,"Aplanar decoró el terreno o dejó una veta");
  check(floor(spire,"Aplaná el interior en Y=34").floor==34,"Cota explícita");
  check(value(floor(spire,"Piso de cuarzo para todo el perímetro").out.get(idx,32))==155*16,"El piso no respetó el material");
  WallBrief brief=new WallBrief(spire,null,"test",null);
  brief.interior.pieces.put("muro_1",new int[7]);brief.interior.pieces.put("muro_2",new int[7]);
  WallRecipe walls=new WallRecipe();
  check(WallPrompt.inside("retirá los muros interiores")&&local("retirá los muros interiores",brief,walls,3)!=null&&walls.inside.remove.length==2,"Retiro de muros");
  brief.interior.pieces.clear();
  brief.interior.pieces.put("arco",new int[7]);
  check("girar arco 90".equals(InteriorEdit.prompt("giralo 90 grados",brief.interior)),"Giro sin repetir el nombre");
  check("mover arco 0 2 0".equals(InteriorEdit.prompt("subi el arco dos bloques",brief.interior)),"Mover el arco");
  check("copiar arco 0 0 -7".equals(InteriorEdit.prompt("copia el arco 7 bloques al norte",brief.interior)),"Copia al norte");
  brief.interior.pieces.put("techo",new int[7]);
  check(InteriorEdit.prompt("giralo 90 grados",brief.interior)==null,"Giro ambiguo");
  for(String q:new String[]{"Un piso con un dragón rojo","un piso de esmeralda","un piso con un laberinto","construí una casa de dos pisos","piso y paredes de ciencia ficción","un piso con un puente elevado"})
   check(local(q,brief,new WallRecipe(),3)==null,"El atajo ignoró parte del pedido "+q);
  for(int ground:new int[]{5,32,72,145}){
   WallPath p=pit(54,ground,0,false);
   check(p.bottom==ground+1,"Lectura del piso Y"+ground);
   WallArea a=p.a;WallDesign d=floor(p,"Hacé un piso de cuarzo");
   check(d.floor==ground&&d.out.get(a.at(0,0),ground)==packed(InteriorPlan.FLOOR,155*16),"No se adaptó a Y"+ground);
   for(int y=ground+1;y<=ground+14;y++)check(value(d.out.get(a.at(3,0),y))==0,"Columna flotante");
   for(int x=4;x<=6;x++)check(d.out.get(a.at(x,0),ground)==0,"Tocó un protegido");
   check(value(d.out.get(a.at(7,0),ground))==155*16,"No reemplazó una construcción común");
   check(d.blocked==3&&d.removed==14&&d.changed==p.pit.cardinality()+11,"Recuento de piso");
   d.out.visit((i,y,v)->check(p.pit.get(i)&&y>=ground,"Fuera del pozo"));
   WallView view=WallView.decode(WallView.of(d).encode());
   check(view.interior()&&view.bottom==ground&&view.top==ground+14,"Cotas de la vista");
   WallDesign air=floor(p,"Diseñá un piso solo aire");
   check(air.floor==ground+1&&air.removed+air.replaced==0&&air.added>0,"Solo aire");
   WallDesign one=floor(p,"Hacé un piso en Y="+(ground+3));
   check(one.floor==ground+3,"Altura pedida");
   WallDesign keep=floor(p,"Hacé un piso japonés sin tocar la madera");
   check(keep.floor==ground&&keep.out.get(a.at(7,0),ground)==0&&keep.replaced>100,"Protección específica de madera");
   WallDesign tower=floor(p,"Poné un obelisco en el centro");
   check(tower.out.get(a.at(0,0),ground+1)>0&&tower.next.style==null&&tower.next.pieces.containsValue("obelisco"),"Falta el centro");
  }
  WallPath cut=pit(64,23,1,true);
  check(floor(cut,"Revestí el piso de piedra").floor==23,"Usó la altura de excavación vieja");
  WallPath ink=pit(64,5,5,true);WallDesign exact=floor(ink,"Un piso japonés");
  exact.out.visit((i,y,v)->check(ink.interior.get(i),"Dibujo fuera de la máscara"));
  check(exact.out.get(ink.a.at(0,0),5)==0&&exact.out.size+exact.blocked==ink.interior.cardinality(),"Pintó sobre la isla en la máscara libre");
  System.out.println("PASS cota modal Y5/32/72/145, recorte libre, solo aire, reemplazo, obelisco y columnas");
 }
 static void mcp()throws Exception{
  WallPath p=pit(96,26,0,false);WallBrief b=new WallBrief(p,null,"privado",null);
  Path root=Files.createTempDirectory(Paths.get("build/tmp"),"inside-mcp");
  JsonObject data=obj("{\"options\":{\"ban\":[\"35:5\"]},\"seed\":9}");data.add("wall",G.toJsonTree(b));save(root.resolve("context"),data);
  StudioMcp server=new StudioMcp(root);
  String schema=G.toJson(server.list());check(schema.contains("floor")&&schema.contains("shape")&&!schema.contains("compose"),"Herramientas");
  String info=G.toJson(server.invoke("inspect",obj("{}")));
  check(!info.contains("privado")&&!info.contains("mask")&&!info.contains("ticket")&&info.contains("bounds"),"Inspección");
  server.invoke("floor",obj("{\"pattern\":\"rings\",\"colors\":[\"1:5\",\"98:0\",\"251:7\",\"155:0\",\"168:2\",\"169:0\"]}"));
  server.invoke("shape",obj("{\"ops\":[\"line columnas 155:2 -6 1 0 -6 19 0\"],\"repeat\":[3,6,0,0]}"));
  try{server.invoke("shape",obj("{\"ops\":[\"caja otro 35:5 0 1 0 1 2 1\"]}"));throw new AssertionError("Ban");}catch(IllegalArgumentException expected){}
  check(server.recipe.inside.ops.length==3,"El lote inválido contaminó el borrador");
  try{server.invoke("stage",obj("{}"));throw new AssertionError("Vista obligatoria");}catch(IllegalArgumentException expected){}
  check(G.toJson(server.invoke("preview",obj("{}"))).contains("image/png"),"Vista");
  server.invoke("stage",obj("{}"));
  WallRecipe r=load(root.resolve("proposal"),WallRecipe.class);WallDesign d=new WallDesign(p,r,null,0);
  check(d.next.pieces.containsValue("columnas")&&d.next.floor==26&&d.modules==0,"Propiedad");
  for(int x=-6;x<=6;x+=6)check(value(d.out.get(d.a.at(x,0),45))==155*16+2,"Repetición");
  for(String op:new String[]{"line nope 1:0 -700 0 1 0 1 0","caja x 54:2 0 2 0 0 2 0","caja x 1:0 97 0 0 98 2 3","caja x 1:0 0 0 0 1 240 1","caja x 9:0 0 4 0 0 4 0","caja x 35:5 0 3 0 0 3 0"}){
   r.inside.ops=new String[]{op};reject(()->new WallDesign(p,r,null,0));
  }
  System.out.println("PASS inspección acotada, paleta, lotes, agua, repetición, vista y validación en el servidor");
 }
 static void memory(){
  WallCells cells=new WallCells(512*512);
  for(int i=0;i<cells.cells.length;i++)cells.put(i,100,43);
  check(cells.size==262144,"Tamaño");
  for(int[] c:cells.cells)check(c.length==1,"Columna demasiado grande");
  Random rng=new Random(12);int[] v=new int[256];
  for(int i=0;i<6000;i++){int y=rng.nextInt(256),block=rng.nextInt(50);if(i==0){v[100]=43;}check(cells.put(0,y,block)==v[y],"Estado previo");v[y]=block;}
  for(int i=0;i<256;i++)check(cells.get(0,i)==v[i],"Pérdida en redimensionado");
 }
 // Rebuild the next survey as it would be read from the committed archive.
 static WallPath committed(WallDesign d){
  WallTerrain t=new WallTerrain(d.a);t.interior=true;
  for(int i=0;i<d.a.n();i++){
   for(int y=0;y<256;y++)t.scratch[y]=d.t.result(d.out,i,y);
   t.set(i,t.scratch);
  }
  d.out.visit((i,y,v)->t.prior(i,y,d.t.base(i,y),value(v),owner(v)));
  return new WallPath(t,null,G.fromJson(G.toJson(d.next),WallMemory.class));
 }
 static WallDesign revise(WallDesign d,String text){
  WallPath p=committed(d);p.t.interior=WallPrompt.inside(text);
  WallBrief b=new WallBrief(p,d.next,"test",null);WallRecipe r=new WallRecipe();
  check(local(text,b,r,12)!=null,"Sin intención local "+text);
  return new WallDesign(p,r,d.next,0);
 }
 static void revisions()throws Exception{
  WallPath p=pit(64,24,0,false);int edge=p.cells[0],center=p.a.at(0,0);
  int[] cells=new int[256];Arrays.fill(cells,0,33,16);p.t.set(edge,cells);
  WallDesign floor=floor(p,"Piso de cuarzo");
  WallDesign shell=revise(floor,"Muralla gótica");
  check(shell.next.covered.length>0&&WallDesign.wall(shell.out.get(edge,30)),"La columna dejó un hueco en la pared");
  WallDesign withTower=revise(shell,"Poné un obelisco en el centro");
  check(withTower.changed>0&&withTower.out.get(edge,30)==shell.out.get(edge,30),"La torre cambió la pared");
  WallDesign repaved=revise(withTower,"Piso de obsidiana sin tocar la muralla");
  check(value(repaved.out.get(center,24))==49*16,"No respetó el pedido de obsidiana");
  check(repaved.out.get(center,25)==withTower.out.get(center,25),"El piso tapó la torre");
  WallDesign paint=revise(repaved,"Invertí el degradado");
  check(paint.out.get(center,25)==withTower.out.get(center,25)&&paint.out.get(center,24)==repaved.out.get(center,24),"Pintar borró el interior");
  WallDesign bare=revise(paint,"Retirá la muralla");
  check(bare.next.style==null&&value(bare.out.get(edge,30))==0&&bare.out.get(center,25)==withTower.out.get(center,25),"Reapareció la columna o se perdió una pieza");
  WallDesign without=revise(bare,"Retirá el obelisco");check(without.next.pieces.isEmpty()&&value(without.out.get(center,24))==49*16,"Retiro por nombre");
  check(value(without.out.get(p.a.at(3,0),25))==0,"Al retirar la pieza reapareció una punta de roca");
  WallDesign gone=revise(withTower,"Retirá toda la obra del perímetro");
  check(gone.next==null&&gone.out.size==0&&WallView.decode(WallView.of(gone).encode()).interior(),"Retirar la obra entera");
  System.out.println("PASS piso, muralla, obelisco, cambio de piso, pintura, retirar por pieza y por proyecto");
 }
 public static void main(String[] args)throws Exception{shoreline();routes();level();mcp();memory();revisions();}
}
