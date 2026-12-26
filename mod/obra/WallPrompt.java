package obra;

/** Pick the area to survey. The language model never selects its own permissions. */
final class WallPrompt {
 static boolean words(String s,String pattern){return s.matches("(?s).*\\b(?:"+pattern+")\\b.*");}
 static boolean wall(String s){
  return words(s,"murallas?|muros?|pared(es)?|revesti\\w*|forra\\w*|walls?|fachadas?|panos?|modulos?|tramos?|almenas?|contrafuertes?|degradados?|gradientes?");
 }
 static boolean floor(String s){
  return words(s,"pisos?|suelo|pavimento|solado|baldosas?|pavimenta\\w*|adoquina\\w*|floor|fondo del (pozo|perimetro)");
 }
 static boolean level(String s){
  return words(s,"nivela[a-z]*|aplan[a-z]*|emparej[a-z]*|alis[a-z]*|terraplen[a-z]*|allana\\w*|terraform[a-z]*|planchar|(corregi[r]?|arregla[r]?|saca[r]?|quita[r]?|elimina[r]?|borra[r]?) (las )?columnas( raras| de (piedra|tierra|terreno))?");
 }
 static boolean exterior(String s){
  return words(s,"exterior|ladera[s]?|afuera|borde exterior|alrededores?|alrededor del (pozo|perimetro)|por fuera");
 }
 static boolean match(Wire.Data site,String text){
  if(site.wall||site.excavated||site.largeOnly)return true;
  String s=WallStudio.plain(text);
  boolean pit=words(s,"perimetros?|excavacion|pozos?|crater|fosos?|huecos?|perimeter|vaciado|contorno|orilla");
  return site.b!=null&&(pit||wall(s)&&s.contains("muralla"));
 }
 // The object of "sin tocar..." is not the object of the edit.
 static String subject(String text){
  return WallStudio.plain(text).replaceAll("\\b(?:sin (?:tocar|borrar|quitar|cambiar|modificar)|no (?:toques|borres|quites|cambies|modifiques)|respetando|respeta[r]?|conserva[r]?|preserva[r]?) (?:las |los |mis |la |el )?(?:pared(?:es)?|muros?|murallas?|pisos?|suelo)\\b"," ");
 }
 static boolean inside(String text){
  String s=subject(text);
  if(WallEmblem.request(text))return false;
  if(level(s))return true;
  if(words(s,"desde (el )?(piso|suelo) hasta|hasta el (piso|suelo)|de (piso|suelo) a techo|a ras del (piso|suelo)")&&wall(s)&&!combined(s))return false;
  if(floor(s))return true;
  // Read the subject before a style or location qualifier. A tower beside
  // the wall and a wall with towers have different primary work areas.
  String subject=s.split("\\b(?:estilo|con|junto a|al lado de|sin tocar|sin modificar|sin borrar|respetando|dentro de|delante de|frente a)\\b",2)[0];
  if(words(subject,"centro|medio del (pozo|perimetro)|plaza|jardin|puente|fuente|isla|estatua|camino|estacion|templo|castillo|casa|edificio|torre|obelisco|base central|plataforma|piramide|arbol|escultura|granja|catedral|farol(es)?|estanque|lago|tunel|escalera[s]?|bosque|monumento|puerta central")&&
     !words(s,"cada (pano|tramo|modulo)|integrad[ao]s? (a|en) (el muro|la pared|la muralla)"))return true;
  if(!wall(subject)&&words(s,"junto a|al lado de|delante de|frente a|sin tocar|sin modificar|al centro|en (el )?interior|dentro del"))return true;
  if(words(s,"(retira|borra|saca|quita|elimina|desarma) (los )?muros (interiores|internos|de adentro)"))return true;
  if(words(s,"(hace|disena|genera|crea|construi|arma|deco\\w*) (un |el |mi |este )?perimetro")&&!words(s,"interior|dentro|adentro|centro|medio"))return false;
  if(wall(s)||words(s,"(retira|borra|saca|quita) (la )?decoracion"))return false;
  // An installed retaining wall does not turn the entire site into a wall tool.
  return !(words(s,"decor\\w*|rode\\w*|recubri\\w*|revesti\\w*")&&words(s,"perimetro|pozo|foso|hueco|contorno")&&!words(s,"interior|dentro|adentro"));
 }
 static boolean combined(String text){
  String s=subject(text);
  return wall(s)&&words(s,"(pared(es)?|muralla[s]?|muro[s]?) y (un |el |los )?(pisos?|suelo|fondo)|y (tambi[eé]n )?(una |la |las |los |el )?(pared(es)?|muralla[s]?|muro[s]?)|tanto el (piso|suelo) como las paredes");
 }
 static boolean grade(String text){
  String s=WallStudio.plain(text);
  return level(s)&&(exterior(s)||!floor(s)&&!words(s,"interior|dentro|adentro|centro|fondo"));
 }
 static boolean air(String text){
  String s=WallStudio.plain(text);
  return words(s,"solo (en |el |sobre )?(el )?aire|unicamente (en )?(el )?aire|conserva(r)? (el terreno|todo|lo existente)|respeta(r)? (el terreno|lo existente)")||
    s.matches("(?s).*\\b(?:sin (?:reemplazar|sustituir|borrar|romper|quitar|tocar|destruir|remover|modificar|cambiar)|no (?:reempla[cz]\\w*|sustitu\\w*|borres|rompas|quites|toques|destruyas|remuevas|cambies|modifiques))(?: (?:nada|bloques|ningun bloque|lo existente|el terreno))?(?:$|[.,!].*)");
 }
 static boolean keepBuildings(String text){
  return words(WallStudio.plain(text),"(sin (tocar|borrar|quitar)|no (toques|borres|quites)|respeta[r]?|conserva[r]?|preserva[r]?) (las |los |mis |otras |otras? |la |el )?(construcciones|edificios|casas|construccion|granja[s]?|estructuras|pared(es)?|muro[s]?|muralla[s]?)");
 }
}
