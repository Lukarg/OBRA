package obra;

import net.minecraft.client.gui.*;

/** Colors, pixel icons and primitives shared by the panel and the HUD. Graphite and blue. */
final class Theme {
 static int BG=0xff21252c,SIDE=0xff191c22,CARD=0xff303641,FIELD=0xff12151a,LINE=0xff424956,
  TEXT=0xfff5f7fb,SOFT=0xffb5becb,FAINT=0xff919ba9,ACCENT=0xff3779f7,INK=0xffffffff,
  POINT_A=0xff5aa9f0,POINT_B=0xfff07ab0,OK=0xff7cc46a,DANGER=0xffc9432f;
 static int scheme,tint;
 static int custom=-1;
 static void customize(int rgb){
  custom=rgb&0xffffff;
  float[] hsv=java.awt.Color.RGBtoHSB(rgb>>16&255,rgb>>8&255,rgb&255,null);
  boolean light=scheme==1;
  float sat=Math.min(.55f,hsv[1]*.65f);
  BG=shade(hsv[0],sat,light?.94f:.16f);SIDE=shade(hsv[0],sat,light?.88f:.11f);
  CARD=shade(hsv[0],sat,light?.81f:.24f);FIELD=shade(hsv[0],sat,light?.99f:.07f);
  LINE=shade(hsv[0],sat,light?.69f:.39f);
  ACCENT=0xff000000|custom;
  INK=(rgb>>16&255)*299+(rgb>>8&255)*587+(rgb&255)*114>145000?0xff101010:0xffffffff;
 }
 static int shade(float hue,float sat,float value){return java.awt.Color.HSBtoRGB(hue,sat,value);}
 static void apply(int mode,int color){
  custom=-1;INK=0xffffffff;
  scheme=mode==1?1:0;tint=color>=0&&color<3?color:0;
  boolean light=scheme==1;
  BG=light?0xffeff2f6:0xff21252c;SIDE=light?0xffe1e6ec:0xff191c22;
  CARD=light?0xffd3dce6:0xff303641;FIELD=light?0xffffffff:0xff12151a;
  LINE=light?0xffa4b2c1:0xff424956;TEXT=light?0xff172433:0xfff5f7fb;
  SOFT=light?0xff34465c:0xffb5becb;FAINT=light?0xff526478:0xff919ba9;
  ACCENT=tint==1?0xff157468:tint==2?0xff8349ae:light?0xff255ac0:0xff3779f7;
 }
 static final String[]
  SEARCH_ICON={".####....","#....#...","#....#...","#....#...","#....#...",".####....",".....##..","......##.",".......##"},
  FOLDER={".........","###......","#..######","#.......#","#.......#","#.......#","#.......#","#########","........."},
  HOUSE={"....#....","...###...","..#####..",".#######.","#########",".##...##.",".##.#.##.",".##.#.##.",".##.#.##."},
  HAMMER={"..#####..",".#######.",".#######.","....##...","....##...","....##...","....##...","....##...","....##..."},
  HILL={".........",".........","....##...","...####..","..######.",".########","#########","#########","#########"},
  PICK={"..#####..",".#...###.","......###",".....#.##","....#..##","...#....#","..#......",".#.......","#........"},
  BLOCKS={"####.####","#..#.####","#..#.####","####.####",".........","####.####","####.#..#","####.#..#","####.####"},
  USER={"...###...","..#####..","..#####..","...###...",".........",".#######.","#########","#########","#########"},
  GEAR={"...###...",".#.###.#.",".#######.","###...###","###...###","###...###",".#######.",".#.###.#.","...###..."},
  PENCIL={"......##.",".....####","....#.##.","...#.#.#.","..#.#.#..",".#.#.#...","##..#....","###......","##......."},
  CLOSE={"#.....#","##...##",".##.##.","..###..",".##.##.","##...##","#.....#"};
 static void rect(int x,int y,int w,int h,int color){if(w>0&&h>0)Gui.func_73734_a(x,y,x+w,y+h,color);}
 /** Flat surfaces in the inspector, toolbar and overlays. */
 static void slab(int x,int y,int w,int h,int fill){
  rect(x,y,w,h,fill);
 }
 static void well(int x,int y,int w,int h,int border){rect(x,y,w,h,border);rect(x+1,y+1,w-2,h-2,FIELD);}
 static void icon(String[] rows,int x,int y,int color){
  for(int j=0;j<rows.length;j++)for(int i=0,run=0;i<=rows[j].length();i++){
   if(i<rows[j].length()&&rows[j].charAt(i)=='#'){run++;continue;}
   if(run>0)rect(x+i-run,y+j,run,1,color);
   run=0;
  }
 }
 /** Hazard stripes. Only for what cannot be undone. */
 static void hazard(int x,int y,int w){
  rect(x,y,w,3,0xffffffff);
  for(int i=0;i<w;i+=10)for(int j=0;j<3;j++)rect(x+i+2-j,y+j,Math.min(5,w-i-2),1,DANGER);
 }
 static void bar(int x,int y,int w,int percent,int color){
  rect(x,y,w,3,FIELD);rect(x,y,w*Math.max(0,Math.min(100,percent))/100,3,color);
 }
 static void text(FontRenderer f,String s,int x,int y,int width,int color){
  if(s==null||width<=0)return;
  if(f.func_78256_a(s)>width)s=f.func_78269_a(s,width-5)+"..";
  f.func_78276_b(s,x,y,color);
 }
 static void meter(FontRenderer f,Client.Bar b,int x,int y,int w){
  int percent=(int)Math.round(b.value);
  text(f,b.label+" "+percent+"%",x,y,w,SOFT);bar(x,y+11,w,percent,percent<15?DANGER:OK);
 }
}
