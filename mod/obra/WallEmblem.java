package obra;

import java.util.*;
import static obra.Engine.*;

/** Recognize the actual strokes, never a block id or a fixed panel number. */
final class WallEmblem {
 static boolean request(String text){
  String s=WallPrompt.subject(text);
  return !WallPrompt.floor(s)&&!WallPrompt.words(s,"bloques?|id|pieza|altura|centro|interior")&&
    s.matches("(?s).*\\b(?:reemplaza|remplaza|cambia|sustitui|quita|borra|saca|modifica)r? (?:el |los |las? )?(?:(?:numero|letrero|simbolo|logo|cartel|emblema|inscripcion) )?[0-9]{1,6}(?![0-9:])\\b.*");
 }
 static boolean seven(int[] bar,int[] slash){
  return bar[8]>0&&slash[8]>0&&bar[0]==slash[0]&&bar[1]==slash[1]&&bar[6]==slash[6]&&bar[7]==slash[7]&&
    bar[3]==bar[5]&&bar[4]-bar[2]>=12&&slash[2]==bar[4]&&slash[3]==bar[5]&&
    slash[5]<bar[5]-6&&slash[4]>=bar[2]&&slash[4]<bar[4]-4;
 }
 static WallStyle replacement(String text,WallStyle base){
  if(base==null||!request(text)||!WallStudio.plain(text).matches("(?:reemplaza|remplaza|cambia|sustitui)r? (?:el |los )?(?:numero )?77 (?:con|por) (?:otra cosa|algo (?:distinto|diferente)|un rombo)(?: (?:de|en) la (?:pared|muralla))?[.!]*"))return null;
  WallStyle s=G.fromJson(G.toJson(base),WallStyle.class);
  boolean found=false;
  for(int i=0;i+3<s.strokes.length;i++){
   int[] a=s.strokes[i],b=s.strokes[i+1],c=s.strokes[i+2],d=s.strokes[i+3];
   if(!seven(a,b)||!seven(c,d)||a[0]!=c[0]||a[1]!=c[1]||a[6]!=c[6]||a[7]!=c[7]||
      a[3]!=c[3]||b[5]!=d[5]||c[2]<=a[4]||c[2]-a[4]>a[4]-a[2])continue;
   int left=a[2],right=c[4],top=a[3],bottom=b[5],mx=(left+right)/2,my=(top+bottom)/2;
   int[] x={mx,right,mx,left,mx},y={top,my,bottom,my,top};
   for(int k=0;k<4;k++){
    int[] row=s.strokes[i+k];
    row[2]=x[k];row[3]=y[k];row[4]=x[k+1];row[5]=y[k+1];row[8]=a[8];
   }
   found=true;i+=3;
  }
  return found?s:null;
 }
}
