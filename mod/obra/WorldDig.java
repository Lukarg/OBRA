package obra;

import java.io.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import static obra.Engine.check;
import static obra.Excavation.Snapshot;

/** Main-thread adapter. NBT never leaves the server. */
final class WorldDig implements Excavation.Access,Sweep.Access {
 final WorldServer w;
 WorldDig(WorldServer world){w=world;}
 // Clearing whole chunks. The sections are written directly and the light is worked out once, at the end.
 static final IBlockState AIR=net.minecraft.init.Blocks.field_150350_a.func_176223_P();
 private static final java.lang.reflect.Field RAIN=hidden("field_76638_b"),LOWEST=hidden("field_82912_p");
 static java.lang.reflect.Field hidden(String name){
  try{java.lang.reflect.Field f=Chunk.class.getDeclaredField(name);f.setAccessible(true);return f;}
  catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
 }
 private final Set<Long> temporary=new HashSet<>();
 static long name(int cx,int cz){return (long)cx<<32|cz&0xffffffffL;}
 boolean watched(int cx,int cz){return w.func_184164_w().func_152621_a(cx,cz);}
 public void enter(Sweep.Part p,Sweep s){
  if(!w.func_72863_F().func_73149_a(p.cx,p.cz))temporary.add(name(p.cx,p.cz));
  Chunk chunk=w.func_72964_e(p.cx,p.cz);
  check(chunk!=null,"No se pudo cargar el terreno");p.chunk=chunk;
  for(BlockPos at:new ArrayList<>(chunk.func_177434_r().keySet())){
   int y=at.func_177956_o();
   if(y>=s.low&&y<=s.high&&p.has(at.func_177958_n(),at.func_177952_p()))w.func_175713_t(at);
  }
 }
 public int clear(Sweep.Part p,Sweep s){
  Chunk chunk=(Chunk)p.chunk;ExtendedBlockStorage[] all=chunk.func_76587_i();
  boolean sky=w.field_73011_w.func_191066_m();int removed=0;
  for(int l=s.low>>4;l<=s.high>>4;l++){
   ExtendedBlockStorage sec=all[l];if(sec==null)continue;
   for(int y=Math.max(s.low,l<<4);y<=Math.min(s.high,(l<<4)+15);y++){
    boolean rock=s.d.bedrock(y,s.engine.dim);
    for(int z=0;z<16;z++)for(int x=0;x<16;x++)if(p.has(x,z)){
     IBlockState old=sec.func_177485_a(x,y&15,z);
     if(old!=AIR){
      if(old.func_177230_c()==net.minecraft.init.Blocks.field_150357_h&&!rock)continue;
      sec.func_177484_a(x,y&15,z,AIR);removed++;
     }
     sec.func_76677_d(x,y&15,z,0);
     // In the overworld the cut always reaches the top of the world.
     if(sky)sec.func_76657_c(x,y&15,z,15);
    }
   }
  }
  int[] heights=chunk.func_177445_q(),rain;int lowest=Integer.MAX_VALUE;
  try{rain=(int[])RAIN.get(chunk);}catch(IllegalAccessException ex){throw new IllegalStateException(ex);}
  for(int z=0;z<16;z++)for(int x=0;x<16;x++){
   int i=z<<4|x;
   if(p.has(x,z)){
    int y=255;
    for(;y>=0;y--){
     ExtendedBlockStorage sec=all[y>>4];
     if(sec==null||sec.func_76663_a()){y&=~15;continue;}
     IBlockState b=sec.func_177485_a(x,y&15,z);
     if(b!=AIR&&b.func_185891_c()!=0)break;
    }
    heights[i]=y+1;rain[i]=-999;
    // The sun also falls into whatever cave was already open under the cut.
    if(sky)for(int v=y+1;v<s.low;v++)if(all[v>>4]!=null)all[v>>4].func_76657_c(x,v&15,z,15);
   }
   lowest=Math.min(lowest,heights[i]);
  }
  try{LOWEST.setInt(chunk,lowest);}catch(IllegalAccessException ex){throw new IllegalStateException(ex);}
  return removed;
 }
 public int leave(Sweep.Part p,Sweep s){
  Chunk chunk=(Chunk)p.chunk;p.chunk=null;chunk.func_76630_e();
  int gone=clean(p.cx,p.cz,s.x0,s.z0,s.engine.dim,s.d);
  if(watched(p.cx,p.cz))send(p.cx,p.cz);
  else if(temporary.contains(name(p.cx,p.cz)))w.func_72863_F().func_189549_a(chunk);
  return gone;
 }
 /** In two halves: a packet with all sixteen sections makes the client forget who stands in the chunk. */
 void send(int cx,int cz){
  net.minecraft.server.management.PlayerChunkMapEntry entry=w.func_184164_w().func_187301_b(cx,cz);
  if(entry==null||entry.func_187266_f()==null)return;
  for(int half:new int[]{0xff,0xff00})entry.func_187267_a(new net.minecraft.network.play.server.SPacketChunkData(entry.func_187266_f(),half));
 }
 public void light(Sweep.Part p,Sweep s,Sweep.Open cleared){
  // Nobody sees the others, and the game does not light them without their neighbors either.
  Chunk chunk=w.func_72863_F().func_186026_b(p.cx,p.cz);if(chunk==null)return;
  boolean sky=w.field_73011_w.func_191066_m();
  for(int z=p.cz*16;z<p.cz*16+16;z++)for(int x=p.cx*16;x<p.cx*16+16;x++)if(p.has(x,z)){
   int floor=lowest(chunk,x,z,s,sky);
   if(floor>0)edge(x,floor,z,x,floor-1,z,sky);
   // A cave right under the cut keeps its own lamps, or the light of one that is gone.
   if(floor<s.low)edge(x,s.low,z,x,s.low-1,z,false);
   if(s.high<255)edge(x,s.high,z,x,s.high+1,z,sky);
   for(int side=0;side<4;side++){
    int u=x+(side==0?1:side==1?-1:0),v=z+(side==2?1:side==3?-1:0);
    Chunk near=w.func_72863_F().func_186026_b(u>>4,v>>4);if(near==null)continue;
    int top=cleared.at(u,v)?lowest(near,u,v,s,sky)-1:Math.min(s.high,near.func_76625_h()+15);
    for(int y=floor;y<=top;y++)edge(x,y,z,u,y,v,sky);
   }
  }
  light.spread(w);
 }
 /** Where an open column stops being lit straight from the sky. */
 private static int lowest(Chunk c,int x,int z,Sweep s,boolean sky){
  return sky?Math.min(s.low,c.func_177445_q()[(z&15)<<4|x&15]):s.low;
 }
 /** Something still dark or still glowing next to a block that is gone. */
 private void edge(int x,int y,int z,int u,int v,int t,boolean sky){
  BlockPos out=new BlockPos(u,v,t);IBlockState b=w.func_180495_p(out);
  // Half a tree: natural leaves have to check again whether a trunk still holds them.
  if(b.func_177230_c() instanceof net.minecraft.block.BlockLeaves){
   int meta=b.func_177230_c().func_176201_c(b);
   if((meta&12)==0)w.func_180501_a(out,b.func_177230_c().func_176203_a(meta|8),4);
  }
  light.edge(w,x,y,z,u,v,t,sky);
 }
 private final Glow light=new Glow();
 public void finish(){
  for(long k:light.touched)if(watched((int)(k>>32),(int)k))send((int)(k>>32),(int)k);
  // Looking at a chunk takes it off the list of the ones that leave memory.
  for(long k:temporary)if(!watched((int)(k>>32),(int)k)){
   Chunk c=w.func_72863_F().func_186026_b((int)(k>>32),(int)k);if(c!=null)w.func_72863_F().func_189549_a(c);
  }
  light.touched.clear();temporary.clear();
 }
 private int clean(int cx,int cz,int x0,int z0,int dim,DigSpec d){
  List<Entity> remove=new ArrayList<>();
  for(Entity e:w.field_72996_f){
   if(e.field_70128_L||e instanceof EntityPlayer)continue;
   int x=(int)Math.floor(e.field_70165_t),y=(int)Math.floor(e.field_70163_u),z=(int)Math.floor(e.field_70161_v);
   if(x>>4==cx&&z>>4==cz&&y>=d.start()&&y<=d.end(dim)&&d.contains(x-x0,z-z0))remove.add(e);
  }
  for(Entity e:remove)w.func_72973_f(e);
  return remove.size();
 }
 public int read(int x,int y,int z){
  BlockPos p=new BlockPos(x,y,z);
  if(!w.func_175667_e(p))return -1;
  IBlockState state=w.func_180495_p(p);
  int code=Block.func_176210_f(state);
  if(code<0||code>65535||Block.func_176220_d(code)!=state)return -1;
  return code;
 }
 public String name(int id){
  Block block=Block.func_149729_e(id);
  check(block!=null&&Block.func_149682_b(block)==id,"Registro de bloques diferente");
  return Block.field_149771_c.func_177774_c(block).toString();
 }
 static String encode(NBTTagCompound tag){
  try{
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   CompressedStreamTools.func_74799_a(tag,bytes);
   return Base64.getEncoder().encodeToString(bytes.toByteArray());
  }catch(IOException err){throw new IllegalArgumentException("No se pudo respaldar el NBT");}
 }
 static NBTTagCompound decode(String data){
  try{return CompressedStreamTools.func_74796_a(new ByteArrayInputStream(Base64.getDecoder().decode(data)));}
  catch(IOException err){throw new IllegalArgumentException("Respaldo NBT ilegible");}
 }
 public String tile(int x,int y,int z){
  TileEntity te=w.func_175625_s(new BlockPos(x,y,z));
  if(te==null)return null;
  NBTTagCompound tag=te.func_189515_b(new NBTTagCompound());
  TileEntity copy=TileEntity.func_190200_a(w,tag);
  check(copy!=null&&copy.getClass()==te.getClass()&&tag.equals(copy.func_189515_b(new NBTTagCompound())),"Bloque sin restauración NBT fiable en "+x+","+y+","+z);
  return encode(tag);
 }
 public void put(int x,int y,int z,int code,String data){
  BlockPos p=new BlockPos(x,y,z);
  IBlockState dest=Block.func_176220_d(code);
  if(code==0&&w.func_175625_s(p)!=null)w.func_175713_t(p);
  check(w.func_180501_a(p,dest,18),"Fallo al excavar en "+x+","+y+","+z);
  if(data!=null){
   NBTTagCompound tag=decode(data);
   TileEntity restored=TileEntity.func_190200_a(w,tag);
   check(restored!=null,"No se puede restaurar el bloque");
   w.func_175690_a(p,restored);restored.func_70296_d();w.func_184138_a(p,dest,dest,2);
   check(tag.equals(restored.func_189515_b(new NBTTagCompound())),"Falló la verificación NBT");
  }
 }
 boolean inside(Entity entity,Snapshot s){
  return !entity.field_70128_L&&!(entity instanceof EntityPlayer)&&s.spec.inTile(s.a,s.dim,
    (int)Math.floor(entity.field_70165_t),(int)Math.floor(entity.field_70163_u),(int)Math.floor(entity.field_70161_v));
 }
 String snapshot(Entity e){
  check(!e.func_184218_aH()&&!e.func_184207_aI()&&(!(e instanceof EntityLiving)||!((EntityLiving)e).func_110167_bD()),"Entidad con pasajero o correa. Separala antes de excavar");
  NBTTagCompound tag=new NBTTagCompound();
  check(e.func_70039_c(tag),"Entidad no restaurable");
  return encode(tag);
 }
 public Map<String,String> entities(Snapshot s){
  Map<String,String> result=new TreeMap<>();
  for(Entity e:w.field_72996_f)if(inside(e,s)){
   String data=snapshot(e);
   Entity copy=EntityList.func_75615_a(decode(data),w);
   check(copy!=null&&copy.getClass()==e.getClass()&&copy.func_110124_au().equals(e.func_110124_au())&&inside(copy,s),"Entidad sin restauración fiable");
   result.put(e.func_110124_au().toString(),data);
  }
  return result;
 }
 public void remove(Map<String,String> mobs,Snapshot s){
  List<Entity> selected=new ArrayList<>();
  for(String id:mobs.keySet()){
   Entity entity=w.func_175733_a(UUID.fromString(id));
   if(entity==null)continue;
   check(inside(entity,s),"Una entidad cambió de zona. Repetí la lectura");
   check(decode(mobs.get(id)).equals(decode(snapshot(entity))),"Entidad modificada. Repetí la lectura");
   selected.add(entity);
  }
  for(Entity entity:selected)w.func_72973_f(entity);
 }
 public void restore(Map<String,String> mobs,Snapshot s){
  for(Map.Entry<String,String> entry:mobs.entrySet()){
   UUID id=UUID.fromString(entry.getKey());
   Entity existing=w.func_175733_a(id);
   if(existing!=null){
    check(inside(existing,s)&&decode(entry.getValue()).equals(decode(snapshot(existing))),"UUID ocupado al restaurar");
    continue;
   }
   Entity entity=EntityList.func_75615_a(decode(entry.getValue()),w);
   check(entity!=null&&id.equals(entity.func_110124_au())&&inside(entity,s)&&w.func_72838_d(entity),"No se pudo recuperar una entidad");
  }
 }
}
