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
import net.minecraft.world.WorldServer;
import static obra.Engine.check;
import static obra.Excavation.Snapshot;

/** Main-thread adapter. NBT never leaves the server. */
final class WorldDig implements Excavation.Access,Sweep.Access {
 final WorldServer w;
 WorldDig(WorldServer world){w=world;}
 // The automatic pass only holds the current chunk. Never unload a player's watched chunk.
 net.minecraft.world.chunk.Chunk current;
 int chunkX,chunkZ;
 boolean temporary;
 public void enter(int cx,int cz){
  if(current==null){chunkX=cx;chunkZ=cz;temporary=!w.func_72863_F().func_73149_a(cx,cz);}
  current=w.func_72964_e(cx,cz);
  check(current!=null,"No se pudo cargar el terreno");
 }
 public void leave(){
  if(current!=null&&temporary&&!w.func_184164_w().func_152621_a(chunkX,chunkZ))
   w.func_72863_F().func_189549_a(current);
  current=null;
 }
 public boolean clear(int x,int y,int z,boolean allowBedrock){
  BlockPos p=new BlockPos(x,y,z);
  int id=Block.func_149682_b(current.func_177435_g(p).func_177230_c());
  if(id==0||id==7&&!allowBedrock)return false;
  put(x,y,z,0,null);
  return true;
 }
 public int clean(int cx,int cz,int x0,int z0,int dim,DigSpec d){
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
