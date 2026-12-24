package obra;
import java.util.*;
/** Compact geometry is immutable across revisions, including after terrain edits. */
final class WallMemory {
 String pit;int bottom,typical;
 int top,variation; WallStyle style; Map<Integer,WallStyle> overrides=new TreeMap<>();
 WallMemory(){}
 WallMemory(WallPath p){
  pit=Base64.getEncoder().encodeToString(p.pit.toByteArray());
  bottom=p.bottom;typical=p.typical;
 }
}
