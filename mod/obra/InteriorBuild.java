package obra;
import java.util.*;
import static obra.Engine.check;
import static obra.WallBlocks.*;
import static obra.InteriorPlan.FLOOR;

/** Compiles interior changes against the server snapshot, never against client geometry. */
final class InteriorBuild {
 final WallDesign d;
 final WallArea a;
 final InteriorPlan plan;
 final InteriorBrief b;
 final Map<String,Integer> ids=new HashMap<>();
 final BitSet blocked=new BitSet();
 final BitSet covered;
 final boolean air;
 final int ground;
 int nextId=FLOOR+1;
 InteriorBuild(WallDesign design){
  d=design;a=d.a;plan=d.request.inside;air=d.request.airOnly;
  b=new InteriorBrief(d.p,d.next,null);covered=d.next.cuts(a.n());
  ground=b.floor+(plan.surface==null&&!plan.level?0:plan.lift);
  d.floor=ground;
  d.next.pieces.forEach((key,name)->ids.put(name,key));
  ids.put("piso",FLOOR);
  Set<String> remove=new HashSet<>(Arrays.asList(plan.remove));
  if((plan.surface!=null||plan.level)&&plan.lift!=0&&!air)remove.add("piso");
  if(!remove.isEmpty()){
   check(!air,"Solo aire no permite retirar piezas");
   if(remove.contains("piso")){d.next.floor=null;covered.clear();}
   d.out.visit((i,y,v)->{
    int n=owner(v);
    if((n==FLOOR?remove.contains("piso"):n>FLOOR&&remove.contains(d.next.pieces.get(n)))&&!d.request.protects(value(v)))release(i,y);
   });
  }
  if((plan.level||plan.surface!=null)&&!air)trim();
  if(plan.edit!=null){
   check(plan.compiled!=null,"Falta la captura de la pieza");
   plan.compiled.apply(this);
  }
  plan.draw(b,d.request,(name,index,y,v)->{
   int i=a.at(b.ax+index%b.width,b.az+index/b.width);
   check(i>=0&&d.p.interior.get(i),"Fuera del perímetro");
   put(i,y,piece(name),v);
  });
  BitSet used=new BitSet();
  d.out.visit((i,y,v)->{
   int n=owner(v);if(n<FLOOR)return;
   used.set(n);
   if(v!=d.t.previous.get(i,y))support(i,y,value(v));
  });
  d.next.inside=!used.isEmpty();
  d.next.cuts(covered);
  if(used.get(FLOOR)&&(plan.surface!=null||plan.level))d.next.floor=ground;
  d.next.pieces.keySet().removeIf(n->!used.get(n));
  d.blocked+=blocked.cardinality();
  check(d.out.size<=6000000,"Dividí el interior en proyectos más chicos");
 }
 void release(int i,int y){
  int key=i<<8|y;
  d.out.put(i,y,covered.get(key)?packed(FLOOR,0):0);
  covered.clear(key);
 }
 int piece(String name){
  return ids.computeIfAbsent(name,s->{
   while(d.next.pieces.containsKey(nextId))nextId++;
   check(nextId<32767&&d.next.pieces.size()<512,"Demasiadas piezas acumuladas");
   d.next.pieces.put(nextId,s);return nextId++;
  });
 }
 // Strip stray natural spires from the working surface. A pre-existing
 // structure above the floor is not a spire. Explicit shape cuts use put().
 void trim(){
  check(ground>=a.lo&&ground<=a.hi,"Piso fuera de altura");
  for(int i=d.p.interior.nextSetBit(0);i>=0;i=d.p.interior.nextSetBit(i+1)){
   if(plan.level&&plan.surface==null){
    int old=d.t.result(d.out,i,ground);
    if(old==0||soft(old)||liquid(old)){
     int material=a.dim==-1?87*16:16;
     if(InteriorPlan.allowed(material,d.request))put(i,ground,FLOOR,material);
    }
   }
   // The last air run often spans more than 200 levels in a large cut.
   // Include the substrate in case this proposal also removed an old piece.
   int[] runs=d.t.columns[i];int last=runs.length-1;
   int top=runs[last]>>8==0?(last==0?a.lo-1:runs[last-1]&255):a.hi;
   int limit=Math.min(b.rim,Math.max(top,d.t.original.end(i)-1));
   for(int y=ground+1;y<=limit;y++){
    int old=d.t.result(d.out,i,y);
    if(old==0)continue;
    if(d.out.get(i,y)!=0)break;
    if(!natural(old)&&!lumber(old)&&!liquid(old))break;
    if(d.request.keepBuildings&&lumber(old))break;
    put(i,y,FLOOR,0);
   }
  }
 }
 void put(int i,int y,int part,int block){
  int old=d.t.raw(i,y),overlay=d.out.get(i,y),current=overlay==0?d.t.base(i,y):value(overlay);
  if(current==block&&(overlay!=0||block==0))return;
  // An inside request is not permission to punch holes in the retaining shell.
  if(WallDesign.wall(overlay)||!replaceable(old)||air&&old!=0&&plan.compiled==null||d.request.protects(old)||
     d.request.keepBuildings&&old!=0&&(d.t.previous.get(i,y)!=0||!natural(old))) {
   blocked.set((i<<8)|y);return;
  }
  check(y>=a.lo&&y<=a.hi&&d.p.interior.get(i),"Interior fuera de zona");
  if(overlay==packed(FLOOR,0)&&part>FLOOR)covered.set(i<<8|y);
  d.out.put(i,y,packed(part,block));
  check(d.out.size<=6000000,"Demasiados bloques para una revisión");
  if(block!=0)d.states.add(block);
 }
 // Sources require a closed bottom and four closed sides, all in the drawing.
 // Flowers and grass require actual supporting soil on this same revision.
 void support(int i,int y,int v){
  if(id(v)==9){
   check(a.dim!=-1,"No se puede colocar agua en el Nether");
   for(int k=0;k<5;k++){
    int q=k==4?i:a.near(i,k);
    int cell=q<0?0:d.out.get(q,k==4?y-1:y);
    check(cell!=0&&(k!=4&&value(cell)==v||Nature.solid(state(value(cell)))),"Cerrá el fondo y los laterales del agua");
   }
  }else if(id(v)==31||id(v)==37||id(v)==38){
   int below=id(d.t.result(d.out,i,y-1));
   check(below==2||below==3,"Las plantas necesitan pasto o tierra");
  }
 }
}
