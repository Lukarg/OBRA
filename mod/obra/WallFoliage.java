package obra;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.check;
import static obra.WallBlocks.*;

/**
 * Cutting a log sets CHECK_DECAY in a four-block cube around it, even when
 * notifications are disabled. A leaf does the same at distance one. Keep a
 * sparse snapshot of clear flags, separate from the authorized block edits.
 * Undo can clear a bit on the same leaf, never create a leaf or remove a block.
 */
final class WallFoliage {
 static final String EXT=".leaves";
 static final class Snapshot {
  String id;
  int[] pairs; // local (column << 8 | y), recorded state
 }
 static Snapshot load(Path path,String id)throws IOException{
  if(!Files.isRegularFile(path))return null; // compatible with older revisions
  Snapshot s=Engine.load(path,Snapshot.class);
  check(s!=null&&id.equals(s.id)&&s.pairs!=null&&s.pairs.length%2==0,"Registro de hojas incompatible");
  return s;
 }
 final WallArea area;
 final BitSet nearby=new BitSet();
 int[] pairs=new int[128];
 int size,scan,restored;
 WallFoliage(WallArea area){this.area=area;}
 void include(int col,int y,int old){
  int r=lumber(old)?4:1;
  int x=area.x(col),z=area.z(col);
  int low=Math.max(area.lo,y-r),high=Math.min(area.hi,y+r);
  for(int b=z-r;b<=z+r;b++)for(int a=x-r;a<=x+r;a++){
   int i=area.at(a,b);
   if(i>=0)nearby.set((i<<8)+low,(i<<8)+high+1);
  }
 }
 boolean capture(Engine e,WallArchive data,long start,long nanos)throws IOException{
  int n=0;
  for(int k=nearby.nextSetBit(scan);k>=0;k=nearby.nextSetBit(scan)){
   int x=area.x(k>>>8),z=area.z(k>>>8),y=k&255;
   int v=e.g.packed(x,y,z);
   if((id(v)==18||id(v)==161)&&(v&8)==0&&!e.g.placed(x,y,z)){
    if(size==pairs.length)pairs=Arrays.copyOf(pairs,size*2);
    pairs[size++]=k;pairs[size++]=v;
   }
   scan=k+1;
   if((++n&63)==0&&System.nanoTime()-start>=nanos){e.g.release();return false;}
  }
  Snapshot snapshot=new Snapshot();
  snapshot.id=data.h.id;snapshot.pairs=Arrays.copyOf(pairs,size);
  Engine.save(WallArchive.file(e,snapshot.id,EXT),snapshot);
  data.foliage=snapshot;
  return true;
 }
 boolean restore(Engine e,Snapshot snapshot,long start,long nanos){
  if(snapshot==null)return true;
  int[] entries=snapshot.pairs;
  while(scan<entries.length){
   int k=entries[scan],old=entries[scan+1];
   // Rebuild the mask from the journal's prefix. A partial operation never
   // gets to correct flags around trees it could not have reached.
   if(k>=0&&nearby.get(k)&&(old&8)==0){
    int x=area.x(k>>>8),z=area.z(k>>>8),y=k&255;
    int live=e.g.packed(x,y,z);
    if(leafFlag(old,live)&&!e.g.placed(x,y,z)){
     check(e.g.write(x,y,z,id(old),old&15)&&e.g.packed(x,y,z)==old,"No se pudo restaurar el follaje");
     restored++;
    }
   }
   scan+=2;
   if((scan&63)==0&&System.nanoTime()-start>=nanos){e.g.release();return false;}
  }
  return true;
 }
}
