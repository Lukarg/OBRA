package obra;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;

/** Every block offered in Materiales must have a real icon. Asks the vanilla item registry, without a window. */
class IconosTest {
 static final Map<String,String> names=new HashMap<>();
 static Class<?> type(String n)throws Exception{return Class.forName(names.get("net/minecraft/"+n).replace('/','.'));}
 static Field field(Class<?> owner,Class<?> type)throws Exception{
  for(Field f:owner.getDeclaredFields())if(type.isAssignableFrom(f.getType())&&!Modifier.isStatic(f.getModifiers())){f.setAccessible(true);return f;}
  throw new AssertionError(owner+" "+type);
 }
 static Method method(Class<?> owner,String srg,Class<?>... args)throws Exception{
  Method m=owner.getDeclaredMethod(names.get(srg),args);m.setAccessible(true);return m;
 }
 public static void main(String[] args){
  java.io.PrintStream out=System.out;int code=1;
  try{run(args[0],out);code=0;}catch(Throwable t){t.printStackTrace(out);}
  out.flush();System.exit(code);
 }
 static void run(String map,java.io.PrintStream out)throws Exception{
  for(String line:Files.readAllLines(Paths.get(map))){
   String[] t=line.split(" ");
   if(t[0].equals("CL:"))names.put(t[2],t[1]);
   if(t[0].equals("MD:"))names.put(t[3].substring(t[3].lastIndexOf('/')+1),t[1].substring(t[1].lastIndexOf('/')+1));
  }
  method(type("init/Bootstrap"),"func_151354_b").invoke(null);
  Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);sun.misc.Unsafe raw=(sun.misc.Unsafe)f.get(null);
  Class<?> managers=type("client/renderer/block/model/ModelManager"),renders=type("client/renderer/RenderItem"),meshers=type("client/renderer/ItemModelMesher");
  Object manager=raw.allocateInstance(managers);
  field(managers,type("util/registry/IRegistry")).set(manager,type("util/registry/RegistrySimple").getConstructor().newInstance());
  Object mesher=meshers.getConstructor(managers).newInstance(manager),render=raw.allocateInstance(renders);
  field(renders,meshers).set(render,mesher);method(renders,"func_175041_b").invoke(render);
  Map<?,?> icons=null;
  for(Field g:meshers.getDeclaredFields())if(Map.class.isAssignableFrom(g.getType())){
   g.setAccessible(true);Map<?,?> m=(Map<?,?>)g.get(mesher);
   if(m.values().stream().anyMatch(v->v!=null&&v.toString().contains("#")))icons=m;
  }
  Class<?> blocks=type("block/Block"),items=type("item/Item");
  Method block=method(blocks,"func_149729_e",int.class),item=method(items,"func_150898_a",blocks),index=method(meshers,"func_178081_c",items,int.class);
  List<String> bad=new ArrayList<>();
  for(Palette.Entry e:Palette.ALL){
   String look=Icons.lookalike(e.key),path;
   if(look.equals("9:0"))continue; // Water shows its bucket.
   if(look.contains(":")){
    int id=Integer.parseInt(look.split(":")[0]),meta=Integer.parseInt(look.split(":")[1]);
    Object icon=icons.get(index.invoke(mesher,item.invoke(null,block.invoke(null,id)),id==18||id==161?meta%4:meta));
    path=icon==null?"":"models/item/"+icon.toString().split("#")[0].replace("minecraft:","")+".json";
   }else path="textures/blocks/"+look+".png";
   if(path.isEmpty()||IconosTest.class.getResource("/assets/minecraft/"+path)==null)bad.add(e.key);
  }
  if(!bad.isEmpty())throw new AssertionError("Sin ícono "+bad);
  out.println("PASS "+Palette.ALL.size()+" materiales con ícono");
 }
}
