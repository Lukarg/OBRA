package obra;
import java.text.Normalizer;
import java.util.Locale;

final class WallPrompt {
 static boolean match(Wire.Data site,String text){
  if(site.wall)return true;
  String s=Normalizer.normalize(text,Normalizer.Form.NFD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT);
  boolean wall=s.matches("(?s).*\\b(murallas?|muros?|pared(es)?|revesti\\w*|forra\\w*|wall|perimeter)\\b.*");
  boolean pit=s.matches("(?s).*\\b(perimetros?|excavacion|pozos?|crater|fosos?|huecos?|perimeter|vaciado|contorno|orilla)\\b.*");
  return site.largeOnly||(site.excavated&&(wall||pit||s.contains("deco")))||
   (wall&&(pit||s.contains("muralla")&&site.b!=null))||
   (pit&&s.matches("(?s).*\\b(decor\\w*|rode\\w*|recubri\\w*|revesti\\w*)\\b.*"));
 }
}
