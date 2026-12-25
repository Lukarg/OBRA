package obra;
import java.util.*;
/** Compact geometry is immutable across revisions, including after terrain edits. */
final class WallMemory {
 String pit;int bottom,typical;
 boolean inside;
 Integer floor;
 // Runs of former floor cuts occupied by a wall or a named piece. Keep the
 // exact mask so a later edit never introduces a cut into untouched ground.
 int[] covered={};
 BitSet cuts(int columns){
  BitSet bits=new BitSet();
  Engine.check(covered!=null&&covered.length%2==0,"Historial de piso inválido");
  for(int n=0;n<covered.length;n+=2){
   int a=covered[n],b=covered[n+1];
   Engine.check(a>=0&&a<b&&b<=columns*256,"Recorte de piso inválido");
   bits.set(a,b);
  }
  return bits;
 }
 void cuts(BitSet bits){
  int n=0;for(int i=bits.nextSetBit(0);i>=0;i=bits.nextSetBit(bits.nextClearBit(i)))n+=2;
  covered=new int[n];int k=0;
  for(int i=bits.nextSetBit(0);i>=0;i=bits.nextSetBit(bits.nextClearBit(i))){
   covered[k++]=i;covered[k++]=bits.nextClearBit(i);
  }
 }
 Map<Integer,String> pieces=new TreeMap<>();
 int top,variation; WallStyle style; Map<Integer,WallStyle> overrides=new TreeMap<>();
 WallMemory(){}
 WallMemory(WallPath p){
  pit=Base64.getEncoder().encodeToString(p.pit.toByteArray());
  bottom=p.bottom;typical=p.typical;
 }
}
