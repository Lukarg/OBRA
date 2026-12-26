package obra;

import com.google.gson.*;
import java.util.*;
import java.text.Normalizer;
import java.awt.image.BufferedImage;
import static obra.Engine.check;

/** Identical recipes for the local designer, MCP and the server compiler. */
final class WallStudio {
 static final String[] ARTS={"orbital","cathedral","pagoda","canvas"};
 static String plain(String text){
  return Normalizer.normalize(text,Normalizer.Form.NFD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT).trim();
 }
 static String theme(String text){
  String s=plain(text);
  if(s.matches("(?s).*(ciencia ficcion|sci.fi|industrial|espacial|futurist|orbital).*"))return "orbital";
  if(s.matches("(?s).*(gotic|catedral|infernal|nether).*"))return "cathedral";
  if(s.matches("(?s).*(japon|pagoda|oriental).*"))return "pagoda";
  return null;
 }
 static WallStyle style(String name,int seed){
  WallStyle s=new WallStyle();s.seed=seed;s.art=name;
  s.period=3+Math.floorMod(seed,4);
  s.span=("pagoda".equals(name)?24:"orbital".equals(name)?30:20)+Math.floorMod(seed,9)-4;
  s.colors=("orbital".equals(name)?"251:15 251:7 155:0 1:6 168:2 251:3":
    "pagoda".equals(name)?"98:0 5:5 24:2 17:1 159:14 251:1":
    "cathedral".equals(name)?"49:0 251:15 1:4 98:0 1:6 159:14":"251:7 1:5 1:4 98:0 155:0 168:2").split(" ");
  s.checkStyle();return s;
 }
 static WallRecipe recipe(WallBrief b,JsonObject options){
  JsonObject fields=new JsonObject();
  for(String k:new String[]{"scale","strict","use","ban"})if(options.has(k))fields.add(k,options.get(k));
  WallRecipe r=Engine.G.fromJson(fields,WallRecipe.class);
  r.ticket=b.ticket;r.action="compose";r.top=-1;r.focus=false;r.airOnly=false;
  return r;
 }
 static String local(String text,WallBrief b,WallRecipe r,int seed){
  r.airOnly=b.airOnly||WallPrompt.air(text);
  r.keepBuildings=WallPrompt.keepBuildings(b.interior==null?text:WallPrompt.subject(text));
  r.preserve=Preserve.states(text);
  if(b.interior!=null&&plain(text).equals("retira toda la obra del perimetro")){
   r.action="restoreAll";return "Retirar obra";
  }
  if(b.interior!=null)return InteriorStudio.local(text,b,r,seed);
  String t=plain(text).replaceAll("[!.]+$","");
  WallStyle emblem=WallEmblem.replacement(t,b.style);
  if(emblem!=null){r.style=emblem;r.action="motif";return "Emblema";}
  if(b.selected!=null&&b.module>0&&t.matches("(saca|quita|elimina) los pilares de este (tramo|pano|modulo)")){
   r.style=Engine.G.fromJson(Engine.G.toJson(b.selected),WallStyle.class);r.focus=true;r.style.rib="none";return "Pilares retirados";
  }
  if(b.style!=null&&t.matches("(retira|borra|saca|quita) (la )?(muralla|pared|decoracion)")){
   r.action="restore";r.style=b.style;return "Retirar muralla";
  }
  if(b.style!=null&&t.matches("inverti (el )?(degradado|gradiente)")){
   r.style=Engine.G.fromJson(Engine.G.toJson(b.style),WallStyle.class);r.action="paint";
   r.style.gradient=r.style.gradient==0?-85:-r.style.gradient;return "Degradado invertido";
  }
  String art=theme(text);if(art==null)return null;
  r.style=style(art,seed);return art;
 }
 static JsonObject obj(String s){return new JsonParser().parse(s).getAsJsonObject();}
 static String encode(WallBrief b,WallRecipe r,boolean local,String usage){
  r.validate();Engine.Plan p=new Engine.Plan();p.token=b.token;p.recipe=r;p.localEdit=local;p.usage=usage;
  return Engine.G.toJson(p);
 }
 // Three complete bays. The lower strip is a depth-only view.
 static BufferedImage preview(WallStyle s,WallRecipe r,int height){
  int n=s.span*Math.min(8,s.period+1),h=Math.max(6,Math.min(height,256));
  int scale=Math.max(1,Math.min(5,900/n));
  BufferedImage img=new BufferedImage(n*scale,2*h*scale,BufferedImage.TYPE_INT_RGB);
  WallPalette palette=new WallPalette(s,r);
  for(int x=0;x<n;x++){
   Composition c=new Composition(s,x/s.span+1,2*((x%s.span)+.5)/s.span-1,h,false);
   int above=0;
   for(int y=h-1;y>=0;y--){
    int row=c.row(y),depth=row>>4;
    int code=palette.sample(x,y,0,y/(double)(h-1),row&15,depth-1,above<depth);
    int color=WallPalette.rgb(code);
    for(int i=0;i<scale;i++)for(int j=0;j<scale;j++){
     img.setRGB(x*scale+i,(h-1-y)*scale+j,color);
     img.setRGB(x*scale+i,(2*h-1-y)*scale+j,0x373737*depth);
    }
    above=depth;
   }
  }
  return img;
 }
}
