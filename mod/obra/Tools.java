package obra;

import java.util.*;

/** What the player left chosen. Outlives the panel, so opening it again continues where it was. */
final class Tools {
 int tab,mode,step=1,shape,across=7,tall=7,brush,radius=6,power=5;
 boolean hollow;
 String chosen="";
 Set<String> known;
}
