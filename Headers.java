import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
// Only for offline compilation against Prism. Never ship these classes.
class Headers extends Remapper {
 Map<String,String> m=new HashMap<>();
 public String map(String n){return m.getOrDefault(n,n);}
 public String mapFieldName(String o,String n,String d){return m.getOrDefault(o+"/"+n,n);}
 public String mapMethodName(String o,String n,String d){return m.getOrDefault(o+"/"+n+d,n);}
 public static void main(String[] args)throws Exception{
  Headers h=new Headers();
  for(String l:Files.readAllLines(Paths.get("build/map"))){
   String[] a=l.split(" "); boolean method=a[0].equals("MD:");
   String v=a[method?3:2];
   h.m.put(a[1]+(method?a[2]:""),a[0].equals("CL:")?v:v.substring(v.lastIndexOf('/')+1));
  }
  for(String file:args)try(ZipFile z=new ZipFile(file)){
   for(ZipEntry e:Collections.list(z.entries())){
    if(!e.getName().endsWith(".class"))continue;
    ClassReader r=new ClassReader(z.getInputStream(e));
    ClassWriter w=new ClassWriter(0);
    r.accept(new ClassRemapper(w,h),ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG);
    Path p=Paths.get("build/api/"+h.map(r.getClassName())+".class");
    Files.createDirectories(p.getParent()); Files.write(p,w.toByteArray());
   }
  }
 }
}
