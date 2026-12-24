package obra;

import java.io.*;
import java.util.*;
import java.util.function.Function;
import java.util.zip.*;
import static obra.Engine.*;

/** Reads .schematic and .litematic and writes .schematic. Both are public formats. Files are untrusted, so sizes are bounded. */
final class Schematic {
 static final int SIDE=512;static final long BYTES=96L<<20,VOLUME=32L<<20;
 final Map<String,String> blocks=new TreeMap<>();
 int w,h,l,skipped;

 // NBT, only what these files use
 static final class Reader {
  final DataInputStream in;long left=BYTES;
  Reader(InputStream raw)throws IOException{in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw)));}
  void use(long n)throws IOException{check(n>=0&&(left-=n)>=0,"El archivo es demasiado grande");}
  Object value(int type,int depth)throws IOException{
   check(depth<64,"Archivo inválido");use(8);
   switch(type){
    case 1:return (int)in.readByte();case 2:return (int)in.readShort();case 3:return in.readInt();case 4:return in.readLong();
    case 5:return in.readFloat();case 6:return in.readDouble();
    case 7:{int n=in.readInt();use(n);byte[] b=new byte[n];in.readFully(b);return b;}
    case 8:{String s=in.readUTF();use(s.length()*2L);return s;}
    case 9:{int of=in.readUnsignedByte(),n=in.readInt();use(n);List<Object> a=new ArrayList<>();for(int i=0;i<n;i++)a.add(value(of,depth+1));return a;}
    case 10:{Map<String,Object> m=new LinkedHashMap<>();for(int t;(t=in.readUnsignedByte())!=0;)m.put(in.readUTF(),value(t,depth+1));return m;}
    case 11:{int n=in.readInt();use(n*4L);int[] a=new int[n];for(int i=0;i<n;i++)a[i]=in.readInt();return a;}
    case 12:{int n=in.readInt();use(n*8L);long[] a=new long[n];for(int i=0;i<n;i++)a[i]=in.readLong();return a;}
    default:throw new IllegalArgumentException("Archivo inválido");
   }
  }
 }
 @SuppressWarnings("unchecked") static Map<String,Object> map(Object o){check(o instanceof Map,"Archivo inválido");return (Map<String,Object>)o;}
 static int number(Map<String,Object> m,String k){Object v=m.get(k);check(v instanceof Integer,"Falta "+k+" en el archivo");return (Integer)v;}

 /** "state" turns a palette entry of a .litematic (Name and Properties) into id:meta, or null. */
 static Schematic read(InputStream raw,Function<Map<String,Object>,String> state)throws IOException{
  Map<String,Object> root;
  try{
   Reader r=new Reader(raw);check(r.in.readUnsignedByte()==10,"Archivo inválido");r.in.readUTF();root=map(r.value(10,0));
  }catch(EOFException|ZipException ex){throw new IllegalArgumentException("El archivo está dañado o no es un .schematic");}
  Schematic s=new Schematic();
  if(root.containsKey("Regions"))s.regions(map(root.get("Regions")),state);else s.classic(root);
  check(!s.blocks.isEmpty(),"El archivo no tiene bloques que se puedan colocar");
  s.trim();return s;
 }
 void put(int x,int y,int z,String v){
  if(AIR.equals(v))return;
  if(v==null){skipped++;return;}
  check(blocks.size()<MAX,"El archivo supera los "+MAX+" bloques");blocks.put(key(x,y,z),v);
 }
 static void size(long a,long b,long c){check(a>0&&b>0&&c>0&&a<=SIDE&&b<=256&&c<=SIDE&&a*b*c<=VOLUME,"El archivo es más grande que 512 × 256 × 512");}
 void classic(Map<String,Object> root){
  int a=number(root,"Width")&0xffff,b=number(root,"Height")&0xffff,c=number(root,"Length")&0xffff;size(a,b,c);
  check(root.get("Blocks") instanceof byte[]&&root.get("Data") instanceof byte[],"Archivo inválido");
  byte[] ids=(byte[])root.get("Blocks"),data=(byte[])root.get("Data"),high=root.get("AddBlocks") instanceof byte[]?(byte[])root.get("AddBlocks"):new byte[0];
  check(ids.length>=a*b*c&&data.length>=a*b*c,"Archivo incompleto");
  for(int i=0;i<a*b*c;i++){
   int id=ids[i]&255;if(i>>1<high.length)id|=((i&1)==0?high[i>>1]&15:high[i>>1]>>4&15)<<8;
   put(i%a,i/a/c,i/a%c,fit(id,data[i]&15));
  }
 }
 void regions(Map<String,Object> all,Function<Map<String,Object>,String> state){
  for(Object o:all.values()){
   Map<String,Object> r=map(o),size=map(r.get("Size")),at=map(r.get("Position"));
   int[] n=new int[3],p=new int[3];
   for(int i=0;i<3;i++){String k="xyz".substring(i,i+1);n[i]=number(size,k);p[i]=number(at,k);if(n[i]<0){p[i]+=n[i]+1;n[i]=-n[i];}}
   size(n[0],n[1],n[2]);
   check(r.get("BlockStatePalette") instanceof List&&r.get("BlockStates") instanceof long[],"Archivo inválido");
   List<?> palette=(List<?>)r.get("BlockStatePalette");long[] packed=(long[])r.get("BlockStates");
   String[] names=new String[palette.size()];
   for(int i=0;i<names.length;i++){String v=state.apply(map(palette.get(i)));names[i]=v==null?null:fit(Editor.id(v),Editor.meta(v));}
   check(names.length>0,"Archivo inválido");
   int bits=Math.max(2,32-Integer.numberOfLeadingZeros(names.length-1));long mask=(1L<<bits)-1;
   int total=n[0]*n[1]*n[2];check(packed.length*64L>=(long)total*bits,"Archivo incompleto");
   for(int i=0;i<total;i++){
    long bit=(long)i*bits;int word=(int)(bit>>6),off=(int)(bit&63);
    long v=packed[word]>>>off;if(off+bits>64)v|=packed[word+1]<<64-off;
    int entry=(int)(v&mask);check(entry<names.length,"Archivo inválido");
    put(p[0]+i%n[0],p[1]+i/n[0]/n[2],p[2]+i/n[0]%n[2],names[entry]);
   }
  }
 }
 /** Moves the lowest corner to zero, and leaves out half beds and flowers without their soil, which the server rejects. */
 void trim(){
  Set<String> half=new HashSet<>();for(String k:blocks.keySet())if(Nature.halfDoor(blocks,k))half.add(k);
  blocks.keySet().removeAll(half);skipped+=half.size();check(!blocks.isEmpty(),"El archivo no tiene bloques que se puedan colocar");
  int[] b=Bounds.of(blocks.keySet());Map<String,String> moved=new TreeMap<>();
  for(Map.Entry<String,String> e:blocks.entrySet()){int[] p=pos(e.getKey());moved.put(key(p[0]-b[0],p[1]-b[1],p[2]-b[2]),e.getValue());}
  blocks.clear();blocks.putAll(moved);w=b[3]-b[0]+1;h=b[4]-b[1]+1;l=b[5]-b[2]+1;size(w,h,l);
 }
 static final int[] DOUBLE={98,24,5,4,45,98,112,155};
 /** The nearest block that OBRA can place and restore. Null when there is none: chests, redstone, liquids. */
 static String fit(int id,int meta){
  if(id==0)return AIR;
  if(id==18)meta=meta&3|4;else if(id==161)meta=meta&1|4;
  else if(id==17&&meta>11){meta&=3;}else if(id==162&&meta>1){int m=meta;meta=(m&1)|(m&12);if(meta>9)meta=m&1;}
  else if(id==43){if(meta>7)return "1:0";id=DOUBLE[meta];meta=0;}
  else if(id==125){id=5;meta=Math.min(5,meta);}else if(id==181){id=179;meta=0;}else if(id==204){id=201;meta=0;}
  else if(id==12){id=24;meta=0;}else if(id==13){id=4;meta=0;}
  else if(id==252){id=251;}
  else if(id==107||id>=183&&id<=187)meta&=3;
  else if(id==64||id>=193&&id<=197)meta=meta>7?meta&9:meta&3;
  String v=id+":"+meta;
  return material(v)&&!Nature.bed(v)&&!Nature.sensitive(v)?v:null;
 }

 static void write(OutputStream raw,int[][] cells)throws IOException{
  int[] lo={Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE},hi={Integer.MIN_VALUE,Integer.MIN_VALUE,Integer.MIN_VALUE};
  for(int[] c:cells)for(int i=0;i<3;i++){lo[i]=Math.min(lo[i],c[i]);hi[i]=Math.max(hi[i],c[i]);}
  int a=hi[0]-lo[0]+1,b=hi[1]-lo[1]+1,c=hi[2]-lo[2]+1;size(a,b,c);
  byte[] ids=new byte[a*b*c],data=new byte[a*b*c];
  for(int[] v:cells){int i=((v[1]-lo[1])*c+v[2]-lo[2])*a+v[0]-lo[0];ids[i]=(byte)v[3];data[i]=(byte)v[4];}
  try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(raw)))){
   out.writeByte(10);out.writeUTF("Schematic");
   int[] n={a,b,c};String[] names={"Width","Height","Length"};
   for(int i=0;i<3;i++){out.writeByte(2);out.writeUTF(names[i]);out.writeShort(n[i]);}
   out.writeByte(8);out.writeUTF("Materials");out.writeUTF("Alpha");
   out.writeByte(7);out.writeUTF("Blocks");out.writeInt(ids.length);out.write(ids);
   out.writeByte(7);out.writeUTF("Data");out.writeInt(data.length);out.write(data);
   for(String k:new String[]{"Entities","TileEntities"}){out.writeByte(9);out.writeUTF(k);out.writeByte(10);out.writeInt(0);}
   out.writeByte(0);
  }
 }
}
