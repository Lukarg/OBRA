package obra;

import java.util.*;

/** What the player left chosen. Outlives the panel, so opening it again continues where it was. */
final class Tools {
 int tab,mode,step=1,shape,across=7,tall=7,thick=1,brush=5,radius=6,power=5,big=1;
 boolean hollow;
 /** Symmetry of the brushes and where its axes cross. */
 int mirror;int[] center;
 String sign="";
 /** Taken from the world with the middle button. Choosing in Materiales replaces it. */
 String chosen="",picked;
 Set<String> known;
}
