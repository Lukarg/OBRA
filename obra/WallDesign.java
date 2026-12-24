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
 int changed,added,removed,replaced,blocked,exterior,protectedColumns,upper,focus,modules;
 final int[] bounds={Integer.MAX_VALUE,256,Integer.MAX_VALUE,Integer.MIN_VALUE,-1,Integer.MIN_VALUE};
 final Set<Integer> states=new HashSet<>();
 final BitSet conflicts=new BitSet();
 final Map<WallStyle,WallPalette> palettes=new IdentityHashMap<>();
 WallDesign(WallPath path,WallRecipe r,WallMemory prior,int selected){
  p=path;a=p.a;t=p.t;request=r;out=new WallCells(a.n());
  r.validate();focus=r.focus?selected:0;
  if(r.focus)check(selected>0&&prior!=null,"Apuntá al paño que querés modificar");
  if(r.action.equals("restore")){
   check(t.previous.size>0,"Sin muralla para retirar");metrics();return;
  }
  next=new WallMemory(p);
  WallGrade g=new WallGrade(p);
  boolean full=prior==null||(!r.focus&&(r.action.equals("compose")||r.action.equals("spacing")));
  if(prior!=null){
   next.style=prior.style;next.variation=prior.variation;next.overrides.putAll(prior.overrides);
  }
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
  }else if(prior!=null&&prior.top==upper){
   t.previous.visit((i,y,v)->{if(owner(v)==0)out.put(i,y,v);});
  }else{
   g.apply(out,upper,r.airOnly);exterior=g.changed;protectedColumns=g.skipped;
  }
  compile(prior!=null&&prior.top==upper&&r.action.equals("paint"));
  validate();
  metrics();
 }
 WallPalette palette(WallStyle s){return palettes.computeIfAbsent(s,k->new WallPalette(k,request));}
 boolean attached(int i,int y,int level){
  for(int dir=0;dir<4;dir++){
   int q=a.near(i,dir);
   if(q>=0&&p.depth[q]>=0&&p.depth[q]<level&&owner(out.get(q,y))>0)return true;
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
     if(original==0)continue;
     check(original==m,"La geometría del paño cambió");
    }else{
     if((style>>4)<=layer)continue;
     if(layer>0&&!attached(i,y,layer))continue;
    }
    int old=t.base(i,y);
    check(old!=UNKNOWN,"Falta una columna de la muralla");
    if(!natural(old)||request.airOnly&&old!=0&&owner(t.previous.get(i,y))==0){
     if(layer==0&&liquid(old))throw new IllegalArgumentException("Hay líquido dentro del corte en "+x+" "+y+" "+z);
     if(layer==0){blocked++;conflicts.set(i);}
     continue;
    }
    int role=style&15;
    boolean cap=y==upper||owner(out.get(i,y+1))==0;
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
    if(owner(v)==0)continue;
    int b=value(v);count++;
    if(p.depth[i]==0)covered++;
    check(p.depth[i]>=0&&p.depth[i]<=3,"Fuera de la franja interior");
    check(y<upper&&owner(out.get(i,y+1))>0||cap(b),"Repisa sin proteger");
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
  for(int i=0;i<a.n();i++)if(p.depth[i]==0&&owner(out.get(i,p.bottom))>0){
   int k=(i<<8)|p.bottom;visited.set(k);queue[n++]=k;break;
  }
  for(int j=0;j<n;j++){
   int k=queue[j],i=k>>>8,y=k&255;
   for(int d=0;d<6;d++){
    int q=d<4?a.near(i,d):i,v=d==4?y+1:d==5?y-1:y;
    if(q<0||v<p.bottom||v>upper||owner(out.get(q,v))==0)continue;
    int key=(q<<8)|v;
    if(!visited.get(key)){visited.set(key);queue[n++]=key;}
   }
  }
  check(n==count,"Hay un grupo sin unión con el basamento");
 }
 void metrics(){
  for(int i=0;i<a.n();i++){
   if(out.cells[i]==null&&t.previous.cells[i]==null)continue;
   int x=a.x(i),z=a.z(i);
   for(int y=a.lo;y<=a.hi;y++){
    int goal=out.get(i,y),old=t.previous.get(i,y);
    if(goal==0&&old==0)continue;
    int from=t.raw(i,y),to=goal==0?t.base(i,y):value(goal);
    check(from>=0&&to>=0&&id(from)!=7&&id(to)!=7,"Bloque protegido o ausente");
    if(from==to)continue;
    if(focus>0)check(owner(goal)==focus||owner(old)==focus,"Cambio fuera del módulo");
    if(from==0)added++;else if(to==0)removed++;else replaced++;
    changed++;
    bounds[0]=Math.min(bounds[0],x);bounds[1]=Math.min(bounds[1],y);bounds[2]=Math.min(bounds[2],z);
    bounds[3]=Math.max(bounds[3],x);bounds[4]=Math.max(bounds[4],y);bounds[5]=Math.max(bounds[5],z);
   }
  }
 }
 String summary(){
  return (next==null?"Retirar":(focus>0?"Paño "+focus:modules+" paños")+" · Y"+upper)+" · +"+added+" −"+removed+" ≈"+replaced+
    (exterior>0?" · Terreno "+exterior:"")+(blocked+protectedColumns>0?" · Protegidos "+(blocked+protectedColumns):"");
 }
}
