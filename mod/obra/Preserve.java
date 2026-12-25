package obra;
import java.util.*;
import java.util.regex.*;
import static obra.WallBlocks.*;

/** Explicit exceptions belong to one prompt, not to the permanent palette. */
final class Preserve {
 static final Pattern REQUEST=Pattern.compile("\\b(?:sin (?:tocar|borrar|cambiar|reemplazar|romper|sacar|quitar|modificar|destruir)|no (?:toques|borres|cambies|reemplaces|rompas|saques|quites|modifiques|destruyas)|conserva[r]?|respeta[r]?|preserva[r]?|excepto|salvo|deja[r]? intact[oa]s?) +([^,.!;\\n]{1,100})");
 static final Pattern STATE=Pattern.compile("\\b(\\d{1,3}):(\\d{1,2})\\b");
 static final String[] WORDS={"arbol(es)?|bosque","troncos?|madera[s]?","hojas?|follaje","agua|rio[s]?","lava","liquidos?","vidrios?|cristal(es)?","piedra[s]?","tierra","pasto|cesped","hormigon|concreto","lana[s]?","cuarzo","obsidiana","minerales|menas","ladrillos de piedra","arena","grava","flores|vegetacion","terracota","prismarina","hierro","oro","glowstone|piedra luminosa","linternas? marinas?"};
 static final int[][] GROUPS={{17,18,161,162},{5,17,162},{18,161},{8,9},{10,11},{8,9,10,11},{20,95,102,160},{1},{3},{2,31},{251},{35},{155},{49},{14,15,16,21,56,73,74,129,153},{98},{12},{13},{6,31,32,37,38,39,40,83,106,111,175},{159,172},{168},{42},{41},{89},{169}};
 static int[] states(String text){
  BitSet keep=new BitSet();
  Matcher m=REQUEST.matcher(WallStudio.plain(text));
  while(m.find()){
   String part=m.group(1).split("\\b(?:pero|luego|despues|y (?:hace|pone|agrega|usa|reemplaza|disena|construi|coloca|borra))\\b",2)[0];
   Matcher state=STATE.matcher(part);
   while(state.find()){int v=code(state.group());if(v>0)keep.set(v);}
   for(int k=0;k<WORDS.length;k++)if(WallPrompt.words(part,WORDS[k]))
    for(int id:GROUPS[k])keep.set(id*16,id*16+16);
  }
  return keep.stream().toArray();
 }
 static boolean has(int[] states,int code){
  return states!=null&&states.length>0&&Arrays.binarySearch(states,code)>=0;
 }
}
