import java.nio.file.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
/** Run the shipped adapter on Prism's original 1.12.2 bytecode, offline. */
class LabAdapter extends Remapper {
 java.util.Map<String,String> names=new java.util.HashMap<>();
 public String map(String n){return names.getOrDefault(n,n);}
 public String mapFieldName(String o,String n,String d){return names.getOrDefault(o+"/"+n,map(n));}
 public String mapMethodName(String o,String n,String d){return map(n);}
 // Names that the mod looks up by reflection.
 public Object mapValue(Object v){return v instanceof String?map((String)v):super.mapValue(v);}
 public static void main(String[] args)throws Exception{
  LabAdapter h=new LabAdapter();
  for(String line:Files.readAllLines(Paths.get("build/map"))){
   String[] a=line.split(" ");
   if(a[0].equals("CL:"))h.names.put(a[2],a[1]);
   else{if(a[0].equals("FD:"))h.names.put(a[2],a[1].substring(a[1].lastIndexOf('/')+1));String key=a[a[0].equals("MD:")?3:2];h.names.put(key.substring(key.lastIndexOf('/')+1),a[1].substring(a[1].lastIndexOf('/')+1));}
  }
  for(String type:new String[]{"WorldDig","Glow","WallScan"}){
  ClassWriter out=new ClassWriter(0);
  new ClassReader(Files.readAllBytes(Paths.get("build/obra/"+type+".class"))).accept(new ClassRemapper(out,h),0);
  Files.write(Paths.get("build/labtest/obra/"+type+".class"),out.toByteArray());
  }
 }
}
