package obra;

import net.minecraft.client.gui.*;

/** Colors, pixel icons and primitives shared by the panel and the HUD. Graphite and blue. */
final class Theme {
 static final int BG=0xff21252c,SIDE=0xff191c22,CARD=0xff303641,FIELD=0xff12151a,LINE=0xff424956,
  TEXT=0xfff5f7fb,SOFT=0xffb5becb,FAINT=0xff919ba9,ACCENT=0xff3779f7,INK=0xffffffff,
  POINT_A=0xff5aa9f0,POINT_B=0xfff07ab0,OK=0xff7cc46a,DANGER=0xffc9432f;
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
  rect(x,y,w,3,INK);
  for(int i=0;i<w;i+=10)for(int j=0;j<3;j++)rect(x+i+2-j,y+j,Math.min(5,w-i-2),1,ACCENT);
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
