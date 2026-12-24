package obra;
import java.util.*;
import java.io.*;

final class Palette {
 static final String[] GROUP={"Neutros","Rojos","Tierra","Amarillos","Verdes","Turquesas","Azules","Violetas"};
 static final int[] COLOR={0xbfc4ca,0xc34c44,0xb1764c,0xffd66a,0x83b759,0x3cb7ae,0x477bbe,0xae69bb};
 static class Entry {
  String key;int id,meta,rgb,group;
  Entry(String line){
   String[] t=line.split("\\s+");key=t[0];String[] parts=key.split(":");
   id=Integer.parseInt(parts[0]);meta=Integer.parseInt(parts[1]);rgb=Integer.parseInt(t[1],16);group=Integer.parseInt(t[2]);
  }
 }
 static final List<Entry> ALL=new ArrayList<>();
 static {
  try(BufferedReader reader=new BufferedReader(new InputStreamReader(Palette.class.getResourceAsStream("/colores.tsv"),"UTF-8"))){
   String line;while((line=reader.readLine())!=null)ALL.add(new Entry(line));
  }catch(IOException e){throw new ExceptionInInitializerError(e);}
 }
 final Set<String> use=new LinkedHashSet<>(),ban=new LinkedHashSet<>();
 boolean strict;
 int scale=1;
 void toggle(String key,boolean exclude){
  Set<String> target=exclude?ban:use;
  (exclude?use:ban).remove(key);
  if(!target.remove(key))target.add(key);
 }
 void load(Properties p){
  List<String> yes=Arrays.asList(p.getProperty("use","").split(","));
  List<String> no=Arrays.asList(p.getProperty("ban","").split(","));
  for(Entry e:ALL)if(no.contains(e.key))ban.add(e.key);else if(yes.contains(e.key))use.add(e.key);
  strict=Boolean.parseBoolean(p.getProperty("strict"));
  scale=Math.max(0,Arrays.asList("0","1","2").indexOf(p.getProperty("scale","1")));
 }
 void save(Properties p){
  p.setProperty("use",String.join(",",use));p.setProperty("ban",String.join(",",ban));
  p.setProperty("strict",String.valueOf(strict));p.setProperty("scale",""+scale);
 }
 void options(Map<String,Object> o){
  o.put("use",new ArrayList<>(use));o.put("ban",new ArrayList<>(ban));o.put("strict",strict);o.put("scale",scale);
 }
}
