package obra;

import java.util.*;
import static obra.Engine.check;
import static obra.WallBlocks.*;

/** Pure compilation of a revision. No world access and no code evaluation. */
final class WallDesign {
 final WallPath p;
 final WallArea a;
 final WallTerrain t;
 final WallCells out;
 final WallRecipe request;
 WallLayout layout;
 WallMemory next;
 int changed,added,removed,replaced,blocked,exterior,protectedColumns,upper,focus,modules,floor=-1;
 static boolean wall(int v){return owner(v)>0&&owner(v)<InteriorPlan.FLOOR;}
 final int[] bounds={Integer.MAX_VALUE,256,Integer.MAX_VALUE,Integer.MIN_VALUE,-1,Integer.MIN_VALUE};
 final Set<Integer> states=new HashSet<>();
 final BitSet conflicts=new BitSet();
 final Map<WallStyle,WallPalette> palettes=new IdentityHashMap<>();
 WallDesign(WallPath path,WallRecipe r,WallMemory prior,int selected){
  p=path;a=p.a;t=p.t;request=r;out=new WallCells(a.n());
  r.validate();focus=r.focus?selected:0;
  if(r.focus)check(selected>0&&prior!=null&&prior.style!=null,"Apuntá al paño que querés modificar");
  next=new WallMemory(p);
  WallGrade g=new WallGrade(p);
  if(prior!=null){
   next.style=prior.style;next.variation=prior.variation;next.overrides.putAll(prior.overrides);
   next.inside=prior.inside;next.pieces.putAll(prior.pieces);next.floor=prior.floor;
  }
  upper=next.top=prior==null?p.typical:prior.top;
  if(r.action.equals("restoreAll")){
   check(t.previous.size>0,"Sin obra para retirar");
   next=null;metrics();return;
  }
  if(r.action.equals("inside")){
   if(prior!=null)next.covered=prior.covered;
   t.previous.visit((i,y,v)->out.put(i,y,v));
   if(r.inside.grade&&!r.airOnly)grade(g);
   new InteriorBuild(this);metrics();return;
  }
  // Interior projects are separate from the retaining wall and its slope.
  BitSet hidden=prior==null?new BitSet():prior.cuts(a.n());
  t.previous.visit((i,y,v)->{
   if(owner(v)>=InteriorPlan.FLOOR)out.put(i,y,v);
   else if(wall(v)&&hidden.get(i<<8|y))out.put(i,y,packed(InteriorPlan.FLOOR,0));
  });
  if(r.action.equals("restore")){
   check(prior!=null&&prior.style!=null||t.previous.size>out.size,"Sin muralla para retirar");
   if(out.size==0)next=null;
   else{
    next.style=null;next.overrides.clear();next.variation=0;
    for(int k=hidden.nextSetBit(0);k>=0;k=hidden.nextSetBit(k+1))
     if(owner(out.get(k>>>8,k&255))<=InteriorPlan.FLOOR)hidden.clear(k);
    next.cuts(hidden);
   }
   metrics();return;
  }
  if(prior!=null&&prior.style==null)prior=null;
  if(r.action.equals("motif")){
   check(prior!=null,"Falta una muralla para editar");
   // Only the stroke list can change. Preserve layout, overrides, terrain,
   // interior, every occupied position and the original depth profile.
   next.style=Engine.G.fromJson(Engine.G.toJson(prior.style),WallStyle.class);
   next.style.strokes=r.style.strokes;next.covered=prior.covered;
   layout=new WallLayout(p,next.style,next.variation);modules=layout.count;
   int height=upper-p.bottom+1;
   WallPalette pal=palette(next.style);
   t.previous.visit((i,y,v)->out.put(i,y,v));
   for(int i=0;i<a.n();i++){
    if(p.depth[i]<0||p.depth[i]>3||t.previous.cells[i]==null)continue;
    int j=p.station[i],m=layout.module[j];
    if(next.overrides.containsKey(m))continue;
    WallFacade before=new WallFacade(prior.style,layout,j,height),after=new WallFacade(next.style,layout,j,height);
    for(int y=p.bottom;y<=upper;y++){
     int old=t.previous.get(i,y),h=y-p.bottom;
     if(owner(old)!=m||!wall(old))continue;
     int row=after.row(h);
     if((row&15)==(before.row(h)&15))continue;
     int block=pal.sample(a.x(i),y,a.z(i),h/(double)(height-1),row&15,p.depth[i],y==upper||!wall(t.previous.get(i,y+1)));
     out.put(i,y,packed(m,block));
    }
   }
   validate();metrics();return;
  }
  boolean full=prior==null||(!r.focus&&(r.action.equals("compose")||r.action.equals("spacing")));
  int target=prior==null?p.typical:prior.top;
  if(r.top>=0&&!r.focus)target=r.top;
  if(prior!=null&&r.top<0){
   check(target>=p.water,"El agua supera la cota de la pared");
   next.top=target;
  }else{
   next.top=g.choose(target,r.airOnly);
   check(r.top<0||next.top==r.top,"No se puede respetar la cota con este terreno y modo");
  }
  if(r.focus)check(next.top==prior.top,"La cota cambió. Revisá el proyecto completo");
  upper=next.top;
  if(r.action.equals("repeat")){
   check(prior!=null&&selected>0,"Apuntá al módulo que querés repetir");
   next.style=prior.overrides.getOrDefault(selected,prior.style);next.overrides.clear();
  }else if(r.focus){
   WallStyle was=prior.overrides.getOrDefault(selected,prior.style);
   next.overrides.put(selected,r.action.equals("paint")?was.paint(r.style):r.style);
  }else if(full){
   next.style=r.style;next.overrides.clear();
  }else if(r.action.equals("paint")){
   next.style=prior.style.paint(r.style);
   for(Integer n:prior.overrides.keySet())next.overrides.put(n,prior.overrides.get(n).paint(r.style));
  }
  layout=full?WallLayout.best(p,next.style):new WallLayout(p,next.style,next.variation);
  next.variation=layout.variant;modules=layout.count;
  check(focus>=0&&focus<=modules,"Paño inexistente");
  if(r.focus){
   t.previous.visit((i,y,v)->{if(owner(v)!=focus)out.put(i,y,v);});
  }else if(prior!=null&&prior.top==upper&&!r.action.equals("compose")){
   t.previous.visit((i,y,v)->{if(owner(v)==0)out.put(i,y,v);});
  }else{
   grade(g);
  }
  compile(prior!=null&&prior.top==upper&&r.action.equals("paint"));
  BitSet covered=new BitSet();
  t.previous.visit((i,y,v)->{
   int key=i<<8|y;
   if(wall(out.get(i,y))&&(hidden.get(key)||v==packed(InteriorPlan.FLOOR,0))||
      owner(out.get(i,y))>InteriorPlan.FLOOR&&hidden.get(key))covered.set(key);
  });
  next.cuts(covered);
  validate();
  if(r.inside!=null)new InteriorBuild(this);
  metrics();
 }
 void grade(WallGrade g){
  g.apply(out,upper,request.airOnly);exterior=g.changed;protectedColumns=g.skipped;
 }
 WallPalette palette(WallStyle s){return palettes.computeIfAbsent(s,k->new WallPalette(k,request));}
 boolean attached(int i,int y,int level){
  for(int dir=0;dir<4;dir++){
   int q=a.near(i,dir);
   if(q>=0&&p.depth[q]>=0&&p.depth[q]<level&&wall(out.get(q,y)))return true;
  }
  return false;
 }
 void compile(boolean paintOnly){
  int h=upper-p.bottom+1;
  check(h>=6&&h<=256,"Altura fuera de rango");
  int[] row=new int[h];
  for(int layer=0;layer<4;layer++)for(int i=0;i<a.n();i++){
   if(p.depth[i]!=layer)continue;
   int j=p.station[i],m=layout.module[j];
   if(focus>0&&m!=focus)continue;
   int x=a.x(i),z=a.z(i);
   WallStyle s=next.overrides.getOrDefault(m,next.style);
   WallPalette pal=palette(s);
   WallFacade f=new WallFacade(s,layout,j,h);
   for(int y=0;y<h;y++)row[y]=f.row(y);
   for(int y=upper;y>=p.bottom;y--){
    int style=row[y-p.bottom];
    if(paintOnly){
     int original=owner(t.previous.get(i,y));
     if(original==0||original>=InteriorPlan.FLOOR)continue;
     check(original==m,"La geometría del paño cambió");
    }else{
     if((style>>4)<=layer)continue;
     if(layer>0&&!attached(i,y,layer))continue;
    }
    int old=t.base(i,y);
    check(old!=UNKNOWN,"Falta una columna de la muralla");
    int overlay=out.get(i,y);
    if(owner(overlay)>=InteriorPlan.FLOOR&&overlay!=packed(InteriorPlan.FLOOR,0)||!replaceable(old)||request.keepBuildings&&!natural(old)&&!wall(t.previous.get(i,y))||
       request.airOnly&&old!=0&&!wall(t.previous.get(i,y))){
     if(layer==0){blocked++;conflicts.set(i);}
     continue;
    }
    int role=style&15;
    boolean cap=y==upper||!wall(out.get(i,y+1));
    if(layer==0&&role==WallFacade.RIB&&Math.abs(layout.u[j])<.55&&y<upper-2)role=1;
    int v=pal.sample(x,y,z,(y-p.bottom)/(double)(h-1),role,layer,cap);
    out.put(i,y,packed(m,v));
   }
  }
 }
 void validate(){
  int count=0,core=0,covered=0;
  Set<Integer> excluded=new HashSet<>(),only=new HashSet<>();
  for(String k:request.ban)excluded.add(WallPalette.family(code(k)));
  for(String k:request.use)only.add(WallPalette.family(code(k)));
  for(int i=0;i<a.n();i++){
   if(p.depth[i]==0)core++;
   if(out.cells[i]==null)continue;
   for(int y=p.bottom;y<=upper;y++){
    int v=out.get(i,y);
    if(!wall(v))continue;
    int b=value(v);count++;
    if(p.depth[i]==0)covered++;
    check(p.depth[i]>=0&&p.depth[i]<=3,"Fuera de la franja interior");
    check(y<upper&&wall(out.get(i,y+1))||cap(b)||v==t.previous.get(i,y),"Repisa sin proteger");
    if(v!=t.previous.get(i,y)){
     check(!excluded.contains(WallPalette.family(b))&&(!request.strict||only.contains(WallPalette.family(b))),"Paleta incompatible");
    }
    states.add(b);
   }
  }
  check(count>0&&covered>=core*(upper-p.bottom+1)*.95,"Demasiados obstáculos. Revisá la selección");
  check(count<=5000000&&out.size<=6000000,"Geometría excesiva para una sola revisión");
  // Face connectivity, not diagonal contact. Validate every added relief against
  // the shell at the floor. A component with no route to it is a floating detail.
  int[] queue=new int[count];BitSet visited=new BitSet();
  int n=0;
  for(int i=0;i<a.n();i++)if(p.depth[i]==0&&wall(out.get(i,p.bottom))){
   int k=(i<<8)|p.bottom;visited.set(k);queue[n++]=k;break;
  }
  for(int j=0;j<n;j++){
   int k=queue[j],i=k>>>8,y=k&255;
   for(int d=0;d<6;d++){
    int q=d<4?a.near(i,d):i,v=d==4?y+1:d==5?y-1:y;
    if(q<0||v<p.bottom||v>upper||!wall(out.get(q,v)))continue;
    int key=(q<<8)|v;
    if(!visited.get(key)){visited.set(key);queue[n++]=key;}
   }
  }
  check(n==count,"Hay un grupo sin unión con el basamento");
 }
 void metrics(){
  exterior=0;
  for(int i=0;i<a.n();i++){
   if(out.cells[i]==null&&t.previous.cells[i]==null)continue;
   int x=a.x(i),z=a.z(i);
   int end=Math.max(out.end(i),t.previous.end(i));
   for(int y=Math.min(out.first(i),t.previous.first(i));y<end;y++){
    int goal=out.get(i,y),old=t.previous.get(i,y);
    if(goal==0&&old==0)continue;
    int from=t.raw(i,y),to=goal==0?t.base(i,y):value(goal);
    check(from>=0&&to>=0&&id(from)!=7&&id(to)!=7,"Bloque protegido o ausente");
    if(from==to)continue;
    if(request.protects(from)){out.put(i,y,old);blocked++;continue;}
    if(!p.pit.get(i))exterior++;
    if(focus>0)check(owner(goal)==focus||owner(old)==focus,"Cambio fuera del módulo");
    if(from==0)added++;else if(to==0)removed++;else replaced++;
    changed++;
    bounds[0]=Math.min(bounds[0],x);bounds[1]=Math.min(bounds[1],y);bounds[2]=Math.min(bounds[2],z);
    bounds[3]=Math.max(bounds[3],x);bounds[4]=Math.max(bounds[4],y);bounds[5]=Math.max(bounds[5],z);
   }
  }
 }
 String summary(){
  String label=request.action.equals("motif")?"Emblema":request.action.equals("restoreAll")?"Retirar obra":request.action.equals("restore")?"Retirar muralla":request.action.equals("inside")?
    (request.inside.surface!=null?"Piso":request.inside.level||request.inside.grade?"Nivelación":"Interior")+" · Y"+(request.inside.grade&&!request.inside.level&&request.inside.surface==null?upper:floor):
    (focus>0?"Paño "+focus:modules+" paños")+" · Y"+upper;
  return label+" · +"+added+" −"+removed+" ≈"+replaced+
    (exterior>0?" · Terreno "+exterior:"")+(blocked+protectedColumns>0?" · Protegidos "+(blocked+protectedColumns):"");
 }
}
