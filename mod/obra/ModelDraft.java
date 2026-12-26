package obra;
import java.awt.image.BufferedImage;
import java.util.*;
import com.google.gson.*;
import static obra.Engine.*;

/** Mutable snapshot for building tools. Coordinates at the API are relative to A. */
final class ModelDraft {
 final State site;
 final int[] box;
 final int budget;
 final Set<String> ban=new HashSet<>(),allowed=new HashSet<>();
 final boolean strict,keepBuildings;
 final int[] preserve;
 Plan draft=new Plan();
 ModelDraft(State s,JsonObject options){
  site=s;box=bounds(site);draft.token=s.token;
  draft.parts.putAll(s.parts);draft.blocks=new TreeMap<>(s.design);
  budget=Math.max(draft.blocks.size(),Math.min(MAX,options.has("budget")?options.get("budget").getAsInt():MAX));
  strict=options.has("strict")&&options.get("strict").getAsBoolean();
  keepBuildings=options.has("keepBuildings")&&options.get("keepBuildings").getAsBoolean();
  preserve=options.has("preserve")?G.fromJson(options.get("preserve"),int[].class):new int[0];
  for(String k:new String[]{"use","ban"})if(options.has(k))for(JsonElement v:options.getAsJsonArray(k))
   (k.equals("use")?allowed:ban).add(Editor.family(v.getAsString()));
 }
 boolean valid(String state){
  if(!material(state))return false;
  String group=Editor.family(state);
  return !ban.contains(group)&&(!strict||allowed.contains(group));
 }
 boolean kept(String key,String old){
  return preserve.length!=0&&Preserve.has(preserve,WallBlocks.code(old))||keepBuildings&&old!=null&&
    (site.design.containsKey(key)&&!AIR.equals(old)||!WallBlocks.natural(WallBlocks.code(old)));
 }
 String inspect(){
  Map<String,Object> result=new LinkedHashMap<>();
  int[] b=box.clone();
  for(int k=0;k<6;k++)b[k]-=site.a[k%3];
  result.put("bounds",b);result.put("budget",budget);result.put("mode",site.mode);
  result.put("used",draft.blocks.size());result.put("pieces",new TreeSet<>(draft.parts.values()));
  result.put("prefer",allowed);result.put("ban",ban);result.put("strict",strict);
  if(site.b!=null)result.put("B",new int[]{site.b[0]-site.a[0],site.b[1]-site.a[1],site.b[2]-site.a[2]});
  int step=Math.max(1,Math.max(b[3]-b[0],b[5]-b[2])/8);
  List<String> heights=new ArrayList<>();
  for(int z=b[2];z<=b[5];z+=step)for(int x=b[0];x<=b[3];x+=step){
   for(int y=box[4];y>=box[1];y--){
    String v=observed(site,key(site.a[0]+x,y,site.a[2]+z));
    if(!AIR.equals(v)){heights.add(x+","+z+":"+(y-site.a[1])+"="+(v==null?"?":v));break;}
   }
  }
  result.put("x,z:y=block",heights);
  return G.toJson(result);
 }
 void put(Plan p,String name,int x,int y,int z,String v){
  check(x>=box[0]&&x<=box[3]&&y>=box[1]&&y<=box[4]&&z>=box[2]&&z<=box[5],"Fuera de selección");
  String k=key(x,y,z),old=observed(site,k);
  if(kept(k,old))return;
  if(old==null||!(site.design.containsKey(k)||AIR.equals(old)||"todo".equals(site.mode)&&terrain(old)))
   throw new IllegalArgumentException("Ocupado o ilegible en "+(x-site.a[0])+","+(y-site.a[1])+","+(z-site.a[2]));
  if(v.equals("-")){
   Editor.vacate(site,p.blocks,k);p.parts.remove(k);
   if(!AIR.equals(old)&&"todo".equals(site.mode)&&!AIR.equals(site.base.getOrDefault(k,old)))p.blocks.put(k,AIR);
  }else{p.blocks.put(k,v);p.parts.put(k,name);}
  check(p.blocks.size()<=budget,"Presupuesto excedido");
 }
 void batch(JsonArray ops){
  check(ops.size()>0&&ops.size()<=128,"De 1 a 128 operaciones");
  Plan p=new Plan();p.token=site.token;p.blocks=new TreeMap<>(draft.blocks);p.parts.putAll(draft.parts);
  long work=0;
  for(JsonElement el:ops){
   String[] cmd=el.getAsString().trim().split(" +");
   check(cmd.length==9,"Usá tipo pieza id:meta x y z X Y Z");
   String op=cmd[0],name=cmd[1],v=cmd[2];Editor.name(name);
   check(v.equals("-")||valid(v),"Bloque inválido o excluido");
   int[] a=new int[3],b=new int[3],n=new int[3];
   boolean line=op.equals("line"),roof=op.equals("roof"),shell=op.equals("shell");
   long volume=1;
   for(int j=0;j<3;j++){
    int lo=Integer.parseInt(cmd[3+j]),hi=Integer.parseInt(cmd[6+j]);
    check(Math.abs((long)lo)<=512&&Math.abs((long)hi)<=512&&(line||hi>=lo),"Extremos inválidos");
    a[j]=site.a[j]+lo;b[j]=site.a[j]+hi;n[j]=Math.abs(hi-lo)+1;volume*=n[j];
   }
   long cost=volume;
   if(line)cost=Math.max(n[0],Math.max(n[1],n[2]));
   if(roof)cost=(long)n[0]*n[2];
   if(shell)cost-=Math.max(0,n[0]-2)*(long)Math.max(0,n[1]-2)*Math.max(0,n[2]-2);
   check((work+=cost)<=2000000,"Dividí el lote");
   int kind=Arrays.asList(Editor.SHAPES).indexOf(op);
   check(kind>=0||line||op.equals("shell")||op.equals("roof"),"Tipo desconocido");
   if(line){
    int count=Math.max(n[0],Math.max(n[1],n[2]))-1;
    for(int j=0;j<=count;j++){
     double f=j/(double)Math.max(1,count);
     put(p,name,a[0]+(int)Math.round((b[0]-a[0])*f),a[1]+(int)Math.round((b[1]-a[1])*f),a[2]+(int)Math.round((b[2]-a[2])*f),v);
    }
    continue;
   }
   for(int x=0;x<n[0];x++)for(int z=0;z<n[2];z++){
    int first=roof?Math.min(n[1]-1,Math.min(x,n[0]-1-x)):0;
    int last=roof?first:n[1]-1;
    int stride=shell&&x>0&&x<n[0]-1&&z>0&&z<n[2]-1?Math.max(1,last):1;
    for(int y=first;y<=last;y+=stride){
     if(kind>0&&!Editor.filled(kind,n[0],n[1],n[2],x,y,z))continue;
     put(p,name,a[0]+x,a[1]+y,a[2]+z,v);
    }
   }
  }
  draft=p;
 }
 void transform(String name,String op,int[] d){
  Editor.name(name);check(d!=null&&d.length==3,"Vector de tres números");
  for(int v:d)check(v>=-512&&v<=512,"Desplazamiento inválido");
  check(Arrays.asList("move","copy","rotate","mirror").contains(op),"Acción desconocida");
  List<String> cells=new ArrayList<>();
  for(String k:draft.blocks.keySet())if(name.equals(draft.parts.get(k))&&!AIR.equals(draft.blocks.get(k)))cells.add(k);
  check(!cells.isEmpty(),"Pieza inexistente");
  int[] limits=Bounds.of(cells);Plan p=new Plan();p.token=site.token;p.blocks=new TreeMap<>(draft.blocks);p.parts.putAll(draft.parts);
  if(!op.equals("copy"))for(String k:cells){
   check(!kept(k,observed(site,k)),"La pieza contiene un material a conservar");
   Editor.vacate(site,p.blocks,k);p.parts.remove(k);
  }
  String label=name;
  if(op.equals("copy")){
   String stem=name.substring(0,Math.min(15,name.length()));
   Set<String> used=new HashSet<>(p.parts.values());int i=1;
   do{label=stem+"_"+(i++);}while(used.contains(label));Editor.name(label);
  }
  for(String k:cells){
   int[] at=pos(k);int x=at[0],y=at[1],z=at[2];String v=draft.blocks.get(k);
   if(op.equals("rotate")){
    int delta=((limits[3]-limits[0])-(limits[5]-limits[2]))/2;
    x=limits[0]+delta+limits[5]-at[2];z=limits[2]-delta+at[0]-limits[0];v=Editor.transform(v,'r');
   }
   if(op.equals("mirror")){x=limits[3]-(x-limits[0]);v=Editor.transform(v,'x');}
   x+=d[0];y+=d[1];z+=d[2];
   String target=key(x,y,z);
   check(!p.parts.containsKey(target)&&valid(v)&&!kept(target,observed(site,target)),"Pieza ocupada o material excluido");
   put(p,label,x,y,z,v);
  }
  draft=p;
 }
 void validate(){
  check(!draft.blocks.equals(site.design)&&!draft.blocks.isEmpty(),"Sin cambios");
  if(keepBuildings||preserve.length>0)for(String k:site.design.keySet())
   if(!Objects.equals(site.design.get(k),draft.blocks.get(k)))check(!kept(k,observed(site,k)),"El cambio afecta un material a conservar");
  State s=new State();s.dim=site.dim;s.design=draft.blocks;Nature.validate(s);
 }
 BufferedImage preview(){
  check(!draft.blocks.isEmpty(),"Sin bloques");
  int[] b=Bounds.of(draft.blocks.keySet());
  int w=b[3]-b[0]+1,h=b[4]-b[1]+1,l=b[5]-b[2]+1;
  int scale=Math.max(1,Math.min(10,860/(w+l+4)));
  BufferedImage image=new BufferedImage(w+l+4,l+h+4,BufferedImage.TYPE_INT_RGB);
  int[] depth=new int[image.getWidth()*image.getHeight()];Arrays.fill(depth,Integer.MIN_VALUE);
  for(Map.Entry<String,String> e:draft.blocks.entrySet()){
   if(AIR.equals(e.getValue()))continue;
   int[] pos=pos(e.getKey());int x=pos[0]-b[0],y=pos[1]-b[1],z=pos[2]-b[2];
   int color=WallPalette.rgb(WallBlocks.code(e.getValue()));
   for(int a=0;a<3;a++){
    int u=a==2?w+3+z:x+1,v=a==0?z+1:l+2+h-y,d=a==0?y:a==1?z:x;
    int idx=v*image.getWidth()+u;if(depth[idx]>d)continue;
    depth[idx]=d;
    image.setRGB(u,v,color);
   }
  }
  if(scale==1)return image;
  BufferedImage enlarged=new BufferedImage(image.getWidth()*scale,image.getHeight()*scale,BufferedImage.TYPE_INT_RGB);
  int[] pixels=((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();
  int[] result=((java.awt.image.DataBufferInt)enlarged.getRaster().getDataBuffer()).getData();
  int stride=enlarged.getWidth();
  for(int y=0;y<image.getHeight();y++){
   int start=y*scale*stride;
   for(int x=0;x<image.getWidth();x++){
    int left=start+x*scale;
    Arrays.fill(result,left,left+scale,pixels[y*image.getWidth()+x]);
   }
   for(int j=1;j<scale;j++)System.arraycopy(result,start,result,start+j*stride,stride);
  }
  return enlarged;
 }
}
