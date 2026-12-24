#!/usr/bin/env bash
set -eu
source env.sh
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
# Compile the real panel logic against a headless GUI adapter.
sed '/^import net\.minecraft/d;/^import org.lwjgl/d;s/net.minecraft.client.renderer.GlStateManager/GlStateManager/g' obra/Panel.java >"$tmp/Panel.java"
cat >"$tmp/PanelTest.java" <<'JAVA'
package obra;
import java.util.*;
import java.awt.image.BufferedImage;
import java.awt.Color;
class ResourceLocation {}
class DynamicTexture{DynamicTexture(BufferedImage b){}}
class Mouse{static int delta;static int getEventDWheel(){return delta;}}
class Keyboard{static void enableRepeatEvents(boolean b){}}
class GlStateManager{static void func_179131_c(int a,int b,int c,int d){}}
class ScaledResolution{ScaledResolution(MC m){} int func_78326_a(){return Gui.width;}int func_78328_b(){return 240;}}
class Gui{
 static int width;
 static BufferedImage image;static java.awt.Graphics2D g;
 static void func_73734_a(int a,int b,int c,int d,int col){g.setColor(new Color(col,true));g.fillRect(a,b,c-a,d-b);}
 static BufferedImage texture;
 static void func_152125_a(int... p){
  if(texture!=null&&p[8]==1000&&p[9]==520)
   g.drawImage(texture,p[0],p[1],p[0]+p[6],p[1]+p[7],p[2],p[3],p[2]+p[4],p[3]+p[5],null);
 }
}
class FontRenderer{
 int func_78256_a(String s){return s.replace("§l","").length()*6;}
 String func_78269_a(String s,int w){return s.substring(0,Math.min(s.length(),w/6));}
 void func_78276_b(String s,int x,int y,int color){Gui.g.setColor(new Color(color));Gui.g.drawString(s.replace("§l",""),x,y+8);}
}
class MC{
 FontRenderer field_71466_p=new FontRenderer();Panel field_71462_r;
 void func_147108_a(Panel p){} MC func_110434_K(){return this;}
 void func_147645_c(ResourceLocation r){}void func_110577_a(ResourceLocation r){}
 ResourceLocation func_110578_a(String s,DynamicTexture t){return new ResourceLocation();}
 void func_152344_a(Runnable r){r.run();}
}
class GuiScreen{
 public void func_146274_d(){}
 int field_146294_l,field_146295_m=240;
 MC field_146297_k=new MC();FontRenderer field_146289_q=new FontRenderer();
 boolean func_175279_e(int n){return false;} static String func_146277_j(){return "";}
 static boolean func_146272_n(){return false;}
}
class GuiTextField{
 String value="";boolean focused;GuiTextField(int i,FontRenderer f,int x,int y,int w,int h){}
 String func_146179_b(){return value;} void func_146180_a(String s){value=s;}
 void func_146201_a(char ch,int code){if(focused)value+=ch;}
 void func_146195_b(boolean b){focused=b;} boolean func_146206_l(){return focused;}
 void func_146178_a(){}void func_146185_a(boolean b){}void func_146194_f(){}
 void func_146203_f(int i){}void func_146191_b(String s){}void func_146192_a(int a,int b,int c){}
}
class Photo{BufferedImage preview;String png;static Photo paste(){return null;}}
class Icons{static String draw(Palette.Entry e,int x,int y){Gui.func_73734_a(x+1,y+1,x+15,y+15,0xff000000|e.rgb);return e.key;}}
class Client{Palette palette=new Palette();boolean axe;void toggleAxe(){axe=!axe;}boolean showDig;DigSpec dig=new DigSpec();
 MC mc=new MC();Wire.Data site=new Wire.Data();HudPosition hud=new HudPosition();
 long now(){return 1;}boolean busy(){return false;}boolean editing(){return false;}
 String usage="",info="",analysis="",model="",op="",text="",review,preview,piece,last="";
 Profile account=new Profile();boolean loading,pinned,paused,running;int percent;
 static void background(Runnable r){}void note(String m){}void invalidateDraft(){}void save(){}void profile(boolean b){}void pauseDesign(){}
 void send(String action){last=action;}void resumeDesign(String s){}void control(String s){}
 void ask(String s,String photo){last=s;} String status(){return "Selección lista";}
 void changeSector(int step){ring[4]=Math.floorMod(ring[4]+step,Ring.count(ring));}
JAVA
sed -n '/ static class Bar /,/^ }/p; / int\[\] ring=/p; / final String\[\] labels=/,/ final int\[\] selected=/p' obra/Client.java obra/Workshop.java >>"$tmp/PanelTest.java"
cat >>"$tmp/PanelTest.java" <<'JAVA'
}
class PanelTest{
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void draw(Panel p,String name)throws Exception{
  Gui.image=new BufferedImage(Gui.width*3,720,BufferedImage.TYPE_INT_RGB);
  Gui.g=Gui.image.createGraphics();Gui.g.scale(3,3);Gui.g.setFont(new java.awt.Font("Monospaced",0,10));
  p.func_73863_a(0,0,0);
  for(Panel.Hit a:p.hits){
   check(a.x>=0&&a.y>=0&&a.x+a.w<=Gui.width&&a.y+a.h<=240);
   for(Panel.Hit b:p.hits)if(a!=b&&Math.max(a.x,b.x)<Math.min(a.x+a.w,b.x+b.w)&&Math.max(a.y,b.y)<Math.min(a.y+a.h,b.y+b.h))throw new AssertionError("Overlap "+name);
  }
  Gui.g.dispose();
  if(Gui.width==480)javax.imageio.ImageIO.write(Gui.image,"png",new java.io.File("build/ui-"+name+".png"));
 }
 public static void main(String[] args)throws Exception{
  for(int width:new int[]{320,480,854}){
   Gui.width=width;Client c=new Client();Panel p=new Panel(c);
   c.site.anchor="test";c.site.a=new int[]{0,5,0};c.site.area=new int[]{-16,0,-16,16,37,16};p.field_146294_l=width;p.func_73866_w_();
   for(int i=0;i<5;i++){p.tab=i;draw(p,"tab"+i);}
   p.func_73864_a(p.x+155,p.y+192,0);check(c.last.equals("excTodo"));c.last="";
   c.dig.kind=5;c.site.dim=-1;draw(p,"excavar");
   p.func_73864_a(p.x+12,p.y+55,0);p.func_146273_a(p.x+74,p.y+55,0,4);p.func_146286_b(0,0,0);check(c.dig.bits().cardinality()==63);
   p.func_73864_a(p.x+12,p.y+55,1);p.func_146286_b(0,0,1);check(c.dig.bits().cardinality()==62);
   draw(p,"pincel");p.func_73864_a(p.x+155,p.y+192,0);check(c.last.equals("excTodo"));
   c.site.dim=0;c.dig.kind=0;
   p.tab=0;p.func_73869_a('a',30);p.func_73869_a('z',44);p.func_73869_a(' ',28);check(c.last.equals("az"));
   p.settings=true;draw(p,"settings");p.paletteOpen=true;draw(p,"paleta");
   int bx=p.x+(p.w-(p.w-20)/22*22)/2+6,by=p.y+54;
   p.func_73864_a(bx,by,0);check(c.palette.use.size()==1);
   p.func_73864_a(bx,by,1);check(c.palette.use.isEmpty()&&c.palette.ban.size()==1);
   p.func_73864_a(bx+22,by,0);draw(p,"filtros");
   p.func_73869_a(' ',1);check(!p.paletteOpen&&p.settings);p.settings=false;p.project=true;draw(p,"pieces");p.project=false;
   Gui.texture=javax.imageio.ImageIO.read(new java.io.File("docs/ejemplos/industrial.png"));
   p.project=true;p.sheet=new ResourceLocation();draw(p,"plano");
   int cx=p.lens.left+p.lens.width/2,cy=p.lens.top+p.lens.height/2;
   p.func_73864_a(cx,cy,0);p.func_146286_b(cx,cy,0);check(p.lens.level==1);
   int u=p.lens.u;p.func_73864_a(cx,cy,0);p.func_146273_a(cx-32,cy,0,15);p.func_146286_b(cx-32,cy,0);
   check(p.lens.u>u&&p.lens.level==1);
   p.mouseX=cx;p.mouseY=cy;Mouse.delta=1;p.func_146274_d();check(p.lens.level==2);draw(p,"zoom");
   for(int j=0;j<15;j++){p.func_73869_a('+',13);p.func_73869_a(' ',205);}
   check(p.lens.u+p.lens.w()<=1000&&p.lens.v+p.lens.h()<=520);
   p.func_73864_a(cx,cy,1);check(p.lens.level==0&&p.lens.u==0);p.release();
   p.position();draw(p,"move");p.func_73864_a(12,14,0);p.func_146273_a(width-5,230,0,30);p.func_146286_b(0,0,0);p.finishMove(true);
   check(c.pinned&&c.hud.u==10000&&c.hud.v==10000);
   p.position();c.hud.u=0;p.func_73869_a(' ',1);check(c.hud.u==10000);
   c.site.ring=c.ring;c.site.built=new boolean[32];c.site.built[2]=true;p.tab=1;draw(p,"tramo");
   p.map=true;draw(p,"map");p.func_73864_a(p.x+171,p.y+123,0);check(c.ring[4]==8&&!p.map);
   c.review="review";draw(p,"review");
  }
  System.out.println("PASS panel simulado · 3 anchos, zoom, rueda, pestañas, teclado, mapa, arrastrar, fijar y cancelar sin botones superpuestos");
 }
}
JAVA
javac --release 8 -Xlint:-options -cp "build:$D:$F" -d "$tmp" "$tmp/"*.java
"$J" -Djava.awt.headless=true -cp "$tmp:build:$D:$F" obra.PanelTest
