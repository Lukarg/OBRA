package obra;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import static obra.Engine.*;

/** What a proposal changes, packed for the hologram. Air means the block goes away. */
final class Diff {
 static final String MARK="V:",FILE="S:";
 static String encode(State before,State after)throws IOException{
  Map<String,String> changed=new TreeMap<>();
  for(String k:keys(before,after))if(!value(before,k).equals(value(after,k)))changed.put(k,value(after,k));
  return changed.isEmpty()?null:MARK+pack(changed);
 }
 static String pack(Map<String,String> cells)throws IOException{
  int[] b=Bounds.of(cells.keySet());
  ByteArrayOutputStream raw=new ByteArrayOutputStream();
  try(DataOutputStream out=new DataOutputStream(new DeflaterOutputStream(raw))){
   for(int i=0;i<3;i++)out.writeInt(b[i]);
   out.writeInt(cells.size());
   for(Map.Entry<String,String> cell:cells.entrySet()){
    int[] p=pos(cell.getKey());String v=cell.getValue();
    out.writeShort(p[0]-b[0]);out.writeByte(p[1]-b[1]);out.writeShort(p[2]-b[2]);
    out.writeByte(Editor.id(v));out.writeByte(Editor.meta(v));
   }
  }
  return Base64.getEncoder().encodeToString(raw.toByteArray());
 }
 /** Rows of x, y, z, id, meta. */
 static int[][] decode(String text)throws IOException{
  check(text.startsWith(MARK)||text.startsWith(FILE),"Vista inválida");
  try(DataInputStream in=new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(text.substring(MARK.length())))))){
   int x=in.readInt(),y=in.readInt(),z=in.readInt(),n=in.readInt();
   check(n>0&&n<=2*MAX,"Vista inválida");
   int[][] out=new int[n][];
   for(int i=0;i<n;i++)out[i]=new int[]{x+in.readUnsignedShort(),y+in.readUnsignedByte(),z+in.readUnsignedShort(),in.readUnsignedByte(),in.readUnsignedByte()&15};
   return out;
  }
 }
}
