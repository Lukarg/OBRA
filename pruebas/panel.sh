#!/usr/bin/env bash
set -eu
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
# Compile the real panel logic against a headless GUI adapter.
for f in Theme Widgets Hud Panel Studio; do
 sed '/^import net\.minecraft/d;/^import org.lwjgl/d;s/net.minecraft.client.renderer.GlStateManager/GlStateManager/g' mod/obra/$f.java >"$tmp/$f.java"
done
# The real font, so widths and captures match the game.
unzip -p "$C" assets/minecraft/textures/font/ascii.png >"$tmp/ascii.png"
cat >"$tmp/PanelTest.java" <<'JAVA'
package obra;
import java.util.*;
import java.awt.image.BufferedImage;
import java.awt.Color;
class ResourceLocation {}
class DynamicTexture{DynamicTexture(BufferedImage b){}}
class Mouse{static boolean isButtonDown(int b){return false;}static int delta;static int getEventDWheel(){return delta;}}
class Keyboard{static final int KEY_K=37;static boolean isKeyDown(int code){return false;}static void enableRepeatEvents(boolean b){}}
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
 static final String CHARS="\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\0\0\0\0\0\0\0"
  +" !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\0"
  +"\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192"
  +"\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb";
 static BufferedImage font;static final Set<String> cut=new TreeSet<>(),odd=new TreeSet<>();
 static int code(char ch){return ch=='\u00b7'?250:CHARS.indexOf(ch);}
 static int width(char ch){
  if(ch==' ')return 4;
  int n=code(ch);if(n<0){odd.add(ch+" "+(int)ch);return 6;}
  for(int i=7;i>=0;i--)for(int j=0;j<8;j++)if((font.getRGB(n%16*8+i,n/16*8+j)>>>24)>0)return i+2;
  return 1;
 }
 int func_78256_a(String s){
  int t=0;boolean bold=false;
  for(int i=0;i<s.length();i++){char ch=s.charAt(i);if(ch=='\u00a7'){bold=s.charAt(++i)=='l';continue;}t+=width(ch)+(bold?1:0);}
  return t;
 }
 String func_78269_a(String s,int w){cut.add(s);int n=s.length();while(n>0&&func_78256_a(s.substring(0,n))>w)n--;return s.substring(0,n);}
 int func_78276_b(String s,int x,int y,int color){
  boolean bold=false;Gui.g.setColor(new Color(color));
  for(int i=0;i<s.length();i++){
   char ch=s.charAt(i);if(ch=='\u00a7'){bold=s.charAt(++i)=='l';continue;}
   int n=code(ch);
   if(n>=0)for(int b=0;b<(bold?2:1);b++)for(int u=0;u<8;u++)for(int v=0;v<8;v++)if((font.getRGB(n%16*8+u,n/16*8+v)>>>24)>0)Gui.g.fillRect(x+u+b,y+v,1,1);
   x+=width(ch)+(bold?1:0);
  }
  return x;
 }
}
class MC{
 FontRenderer field_71466_p=new FontRenderer();Panel field_71462_r;
 void func_147108_a(Panel p){} MC func_110434_K(){return this;}
 void func_147645_c(ResourceLocation r){}void func_110577_a(ResourceLocation r){}
 ResourceLocation func_110578_a(String s,DynamicTexture t){return new ResourceLocation();}
 void func_152344_a(Runnable r){r.run();}
}
class GuiScreen{public void func_73863_a(int mx,int my,float dt){}static boolean func_146271_m(){return false;}
 public void func_146274_d(){}
 int field_146294_l,field_146295_m=240;
 MC field_146297_k=new MC();FontRenderer field_146289_q=new FontRenderer();
 boolean func_175279_e(int n){return false;} static String func_146277_j(){return "";}
 static boolean func_146272_n(){return false;}
}
class GuiTextField{
 String value="";boolean focused;GuiTextField(int i,FontRenderer f,int x,int y,int w,int h){}
 String func_146179_b(){return value;} void func_146180_a(String s){value=s;at=s.length();}
 int at;int func_146198_h(){return Math.min(at,value.length());}int func_146186_n(){return func_146198_h();}void func_146190_e(int n){at=n;}
 void func_146201_a(char ch,int code){if(focused){value=value.substring(0,func_146198_h())+ch+value.substring(func_146198_h());at++;}}
 void func_146195_b(boolean b){focused=b;} boolean func_146206_l(){return focused;}
 void func_146178_a(){}void func_146185_a(boolean b){}void func_146194_f(){}
 void func_146203_f(int i){}void func_146191_b(String s){}void func_146192_a(int a,int b,int c){}
}
class Photo{BufferedImage preview;String png;static Photo paste(){return null;}}
class Icons{static String draw(Palette.Entry e,int x,int y){Gui.func_73734_a(x+1,y+1,x+15,y+15,0xff000000|e.rgb);return e.key;}}
class StudioCanvas{int count;double yaw;void release(){}void model(Client c,int x,int y){}static void wheel(int x,int y,int active){}}
class BuildPermit{BuildPermit(Client c,String text){} static int[] box(Wire.Data d,boolean wall,String text){return box(d,wall);} static int[] box(Wire.Data d,boolean wall){return new int[]{0,6,0,64,90,64};}}
class Client{
 boolean hidePanels,wallRequest,wantScreen;String pending;BuildPermit permit;
 void ask(String s){last=s;}
 Client recent=this,radial=this;boolean held=true;boolean func_151470_d(){return held;}int func_151463_i(){return 47;}
 final Tools tools=new Tools();Palette palette=new Palette();boolean axe;void toggleAxe(){axe=!axe;}boolean showDig;DigSpec dig=new DigSpec();
 MC mc=new MC();Wire.Data site=new Wire.Data();HudPosition hud=new HudPosition();
 long now(){return 1;}boolean busy(){return false;}boolean editing(){return false;}
 Hold hold;String order="";void take(Hold h){hold=h;}int[] target(){return new int[]{4,64,4};}List<String> shelf(){return Arrays.asList("Casa del lago.schematic","torre vieja muy larga con un nombre que no entra.litematic","c.schematic","d.schematic","e.schematic");}void place(String f){last=f;}void camera(){last="camara";}float yaw(){return 0;}int[] feet(){return new int[]{0,64,0};}String seen(){return "98:0";}
 void edit(String s){order=s;last="editar";}
 String usage="",info="",analysis="",model="",op="",text="",review,preview,piece,last="";
 Profile account=new Profile();boolean loading,pinned,paused,running;int percent;
 static void background(Runnable r){}void note(String m){}void invalidateDraft(){}void save(){}void profile(boolean b){}void pauseDesign(){}
 void send(String action){last=action;}void resumeDesign(String s){}void control(String s){}
 void ask(String s,String photo){last=s;} String status(){return "Selección lista";}
JAVA
sed -n '/ static class Bar /,/^ }/p; / final String\[\] labels=/,/ final int\[\] selected=/p' mod/obra/Client.java mod/obra/Workshop.java >>"$tmp/PanelTest.java"
cat >>"$tmp/PanelTest.java" <<'JAVA'
}
class PanelTest{
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void draw(Panel p,String name)throws Exception{
  Gui.image=new BufferedImage(Gui.width*3,720,BufferedImage.TYPE_INT_RGB);
  Gui.g=Gui.image.createGraphics();Gui.g.setColor(new Color(0x7d9a5e));Gui.g.fillRect(0,0,Gui.width*3,720);Gui.g.scale(3,3);
  p.func_73863_a(0,0,0);
  for(Panel.Hit a:p.hits){
   if(a.x<0||a.y<0||a.x+a.w>Gui.width||a.y+a.h>240)throw new AssertionError("Fuera "+name+" "+a.title);
   for(Panel.Hit b:p.hits)if(a!=b&&Math.max(a.x,b.x)<Math.min(a.x+a.w,b.x+b.w)&&Math.max(a.y,b.y)<Math.min(a.y+a.h,b.y+b.h))throw new AssertionError("Encimados "+name+" "+a.title+" / "+b.title);
  }
  Gui.g.dispose();
  if(Gui.width!=854)javax.imageio.ImageIO.write(Gui.image,"png",new java.io.File("build/ui-"+(Gui.width==320?"chico-":"")+name+".png"));
 }
 /** Find by title, as a player would. */
 static void click(Panel p,String title){
  p.func_73863_a(0,0,0);
  for(Panel.Hit h:p.hits)if(h.title.equals(title)){p.func_73864_a(h.x+h.w/2,h.y+h.h/2,0);return;}
  StringBuilder s=new StringBuilder();for(Panel.Hit h:p.hits)s.append(h.title).append(", ");
  throw new AssertionError("Falta "+title+" en "+s);
 }
 static void wheel(Panel p,int x,int y,int d){p.func_73863_a(x,y,0);Mouse.delta=d;p.func_146274_d();Mouse.delta=0;}
 public static void main(String[] args)throws Exception{
  FontRenderer.font=javax.imageio.ImageIO.read(new java.io.File(args[0]));
  for(int width:new int[]{320,480,854}){
   Gui.width=width;Client c=new Client();c.site=new Wire.Data();Studio p=new Studio(c,Studio.INSPECT);p.field_146294_l=width;p.func_73866_w_();
   Studio studio=new Studio(c,Studio.DOCK);studio.field_146294_l=width;studio.func_73866_w_();
   draw(studio,"estudio");studio.func_73869_a('a',30);check(c.text.equals("a"));
   studio.mode=Studio.SEARCH;draw(studio,"buscar");studio.mode=Studio.WHEEL;draw(studio,"radial");
   studio.func_73863_a(width/2+75,120,0);studio.func_73876_c();check(studio.hot==2&&c.hold==null);
   c.held=false;studio.func_73876_c();check(c.hold!=null&&c.hold.brush==5);c.hold=null;c.held=true;
   studio.mode=Studio.AUTHORIZE;draw(studio,"permiso");click(studio,"Volver");
   check(studio.mode==Studio.DOCK);
   c.text="";draw(p,"vacio");
   c.site.anchor="test";c.site.a=new int[]{-1204,64,-1388};c.site.area=new int[]{-16,0,-16,16,37,16};c.site.mode="aire";
   c.account.connected=true;c.account.models=new String[]{"gpt-5.5-codex","gpt-5.5-mini","opus","sonnet","haiku"};c.account.shortText="Plan activo";
   c.account.bars=new Client.Bar[]{new Client.Bar(),new Client.Bar()};c.account.bars[0].label="5 h";c.account.bars[0].value=72;c.account.bars[1].label="Semana";c.account.bars[1].value=11;
   for(String name:Panel.TITLES){click(p,name);check(Panel.TITLES[p.tab].equals(name));draw(p,name.toLowerCase());check(p.x+p.w==width&&p.y==Studio.BAR);}
   p.func_73869_a('\t',15);draw(p,"oculto");check(c.hidePanels&&p.writing());click(p,"Pedido");p.func_73869_a('a',30);check(c.text.equals("a"));
   p.func_73869_a('\t',15);check(!c.hidePanels&&!p.writing());draw(p,"visible");
   if(width>=480){click(p,"Pedido");check(p.writing());p.func_73869_a('b',48);check(c.text.length()==2);}
   click(p,"Plegar");check(p.mode==Studio.DOCK&&p.writing());c.text="";

   click(p,"Construir");for(char ch:"una torre".toCharArray())p.func_73869_a(ch,30);
   check(c.text.equals("una torre"));draw(p,"pedido");p.func_73869_a(' ',28);check(c.last.equals("una torre"));
   c.text="Hacé una casa medieval de dos pisos con torre, establo, huerta y un camino de piedra que llegue hasta la puerta. El techo de madera oscura con chimenea, ventanas chicas y faroles en la entrada para la noche.";
   draw(p,"largo");java.util.List<int[]> lines=p.wrap(c.text,p.textWidth());check(lines.size()>=2&&p.first==Math.max(0,lines.size()-4));
   int end=p.entry.func_146198_h();p.func_73869_a(' ',200);check(p.entry.func_146198_h()<end);
   StringBuilder all=new StringBuilder();for(int[] l:lines)all.append(c.text,l[0],l[1]);check(all.toString().equals(c.text));
   c.site.mode="aire";click(p,"Todo");check(c.last.equals("todo"));click(p,"Diseñar");check(c.last.equals(c.text));
   c.site.count=300;c.last="";click(p,"A");check(c.last.isEmpty());click(p,"?");check(c.last.equals("a"));c.site.count=0;

   click(p,"Vaciar");click(p,"Ancho");p.func_73869_a('4',5);p.func_73869_a('2',3);p.func_73869_a('\t',15);check(c.dig.w==42);p.func_73869_a('9',10);p.func_73869_a('\r',28);check(c.dig.h==9);c.dig.w=c.dig.h=300;c.last="";click(p,"Vaciar 300 x 300");check(c.last.isEmpty());draw(p,"confirmar");click(p,"¿Seguro? Pulsá otra vez");check(c.last.equals("excTodo"));
   click(p,"Vaciar 300 x 300");click(p,"Sacar el piso");check(c.dig.bottom);c.last="";click(p,"Vaciar 300 x 300");check(c.last.isEmpty());
   p.guard="";c.dig.bottom=false;c.site.dim=-1;click(p,"Libre");check(c.dig.kind==5);
   int X=p.x+p.left+1,Y=p.y+29;
   p.func_73864_a(X+2,Y+2,0);p.func_146273_a(X+64,Y+2,0,4);p.func_146286_b(0,0,0);check(c.dig.bits().cardinality()==63);
   p.func_73864_a(X+2,Y+2,1);p.func_146286_b(0,0,1);check(c.dig.bits().cardinality()==62);draw(p,"pincel");
   wheel(p,p.x+p.w-60,p.y+55,1);check(c.dig.w==301);c.site.dim=0;c.dig.kind=0;

   click(p,"Materiales");Palette.Entry e=Palette.ALL.get(0),f=Palette.ALL.get(1);
   click(p,e.key);check(c.palette.use.contains(e.key));
   for(Panel.Hit h:p.second)if(h.title.equals(e.key)){p.func_73864_a(h.x+3,h.y+3,1);break;}
   check(c.palette.use.isEmpty()&&c.palette.ban.contains(e.key));click(p,f.key);draw(p,"elegidos");
   wheel(p,p.x+p.w-60,p.y+90,-1);check(p.blockPage==1);click(p,"Sólo estos");check(c.palette.strict);click(p,"Limpiar");check(!c.palette.strict&&c.palette.ban.isEmpty());
   click(p,"Cuenta");click(p,"sonnet");check(c.model.equals("sonnet"));
   click(p,"Ajustes");click(p,"Rápida");check(c.selected[0]==0);click(p,"128k");check(c.selected[2]==5);click(p,"Pantalla");draw(p,"pantalla");click(p,"Claro");click(p,"Verde");check(Theme.scheme==1&&Theme.tint==1);draw(p,"claro");click(p,"Colores");click(p,"Tono");click(p,"Color");check(Theme.custom>=0);draw(p,"picker");click(p,"Volver");click(p,"Oscuro");click(p,"Azul");

   click(p,"Piezas");draw(p,"sinpiezas");c.site.pieces=new String[]{"torre","techo","casa","establo","huerta","camino","faroles","chimenea"};c.site.count=1200;draw(p,"piezas");
   click(p,"Subir");check(c.order.equals("mover torre 0 1 0"));click(p,"Der.");check(c.order.equals("mover torre -1 0 0"));
   click(p,"Lejos");check(c.order.equals("mover torre 0 0 1"));click(p,"techo");click(p,"Espejar");check(c.order.equals("espejar techo x"));
   click(p,"Copiar");check(c.order.equals("repetir techo -1 0 0"));click(p,"Todo");click(p,"Girar");check(c.order.equals("girar todo 90"));
   click(p,"casa");click(p,"Rueda");check(c.hold.piece.equals("casa"));
   click(p,"Formas");click(p,"Cúpula");click(p,"Hueca");draw(p,"formas");click(p,"Colocar con la mano");
   check(c.hold.order(c.target()).startsWith("forma cupula ")&&c.hold.order(c.target()).endsWith(" 7 7 1 4 64 4"));
   click(p,"Texto");c.last="";draw(p,"cartelvacio");for(Panel.Hit h:p.hits)check(!h.title.equals("Colocar con la mano"));for(char ch:"Ñandú z\u00a7".toCharArray())p.func_73869_a(ch,ch=='z'?44:30);
   check(p.t.sign.equals("ÑANDU_Z")&&c.last.isEmpty());p.func_73869_a('\b',14);check(p.t.sign.equals("ÑANDU_"));draw(p,"texto");click(p,"Colocar con la mano");
   check(c.hold.order(c.target()).startsWith("texto ")&&c.hold.order(c.target()).endsWith(" 1 0 ÑANDU_ 4 64 4"));p.t.sign="CARTEL_MUY_LARGO_PARA_LA_ENTRADA_AL_PUE";draw(p,"textolargo");click(p,"Caja");
   click(p,"Archivos");draw(p,"archivos");click(p,"Casa del lago.schematic");check(c.last.equals("Casa del lago.schematic"));click(p,"Guardar casa");check(c.order.equals("guardar casa"));
   click(p,"Terreno");click(p,"Suavizar");draw(p,"terreno");click(p,"Tomar el pincel");check(c.hold.stroke(c.target(),9).equals("pincel suavizar 6 5 4 64 4 "+c.hold.block+" 9"));
   click(p,"Espejo: no");click(p,"Espejo: este-oeste");draw(p,"espejo");click(p,"Tomar el pincel");check(c.hold.stroke(c.target(),9).endsWith(" 9 2 0 0"));
   click(p,"Espejo: norte-sur");click(p,"Espejo: los dos");check(p.t.mirror==0);
   c.site.canUndo=true;c.last="";click(p,"Deshacer");check(c.last.equals("deshacer"));c.last="";p.func_73869_a('z',44);check(c.last.equals("deshacer"));
   check(new Studio(c,Studio.INSPECT).tab==Panel.LAND);click(p,"Piezas");
   click(p,"Selección");draw(p,"seleccion");click(p,"Cambiar 98:0 por ese");check(c.order.startsWith("cambiar casa 98:0 "));
   click(p,"Bloques iguales");check(c.order.equals("separar 4 64 4")&&p.t.mode==0);
   c.site.pieces=new String[]{"torre","techo","casa","casa_1","establo","huerta","camino","faroles","chimenea"};draw(p,"piezas");check(p.t.chosen.equals("casa_1"));
   click(p,"Borrar");check(c.order.equals("borrar casa_1"));
   click(p,">");click(p,"faroles");click(p,"Pedir a IA");check(c.text.equals("@faroles ")&&p.tab==Panel.BUILD);
   Gui.texture=javax.imageio.ImageIO.read(new java.io.File("docs/ejemplos/industrial.png"));
   c.review="review";c.analysis="994 bloques · 13×21×13 · 38 materiales";
   // Opens by itself once. After closing it, only the button brings it back.
   java.io.ByteArrayOutputStream png=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(Gui.texture,"png",png);
   c.preview=Base64.getEncoder().encodeToString(png.toByteArray());draw(p,"plano");check(p.project);
   click(p,"Volver");draw(p,"revision");check(!p.project);click(p,"Ver plano");check(p.project);draw(p,"plano");
   int cx=p.lens.left+p.lens.width/2,cy=p.lens.top+p.lens.height/2;
   p.func_73864_a(cx,cy,0);p.func_146286_b(cx,cy,0);check(p.lens.level==1);
   int u=p.lens.u;p.func_73864_a(cx,cy,0);p.func_146273_a(cx-32,cy,0,15);p.func_146286_b(cx-32,cy,0);
   check(p.lens.u>u&&p.lens.level==1);
   wheel(p,cx,cy,1);check(p.lens.level==2);draw(p,"zoom");
   for(int j=0;j<15;j++){p.func_73869_a('+',13);p.func_73869_a(' ',205);}
   check(p.lens.u+p.lens.w()<=1000&&p.lens.v+p.lens.h()<=520);
   p.func_73864_a(cx,cy,1);check(p.lens.level==0&&p.lens.u==0);
   click(p,"Confirmar");check(c.last.equals("confirmar")&&!p.project);draw(p,"propuesta");
   p.position();draw(p,"mover");p.func_73864_a(12,14,0);p.func_146273_a(width-5,230,0,30);p.func_146286_b(0,0,0);p.finishMove(true);
   check(c.pinned&&c.hud.u==10000&&c.hud.v==10000);
   p.position();c.hud.u=0;p.func_73869_a(' ',1);check(c.hud.u==10000);
   c.review=null;c.site.ring=new int[]{150,64,0,0,0};draw(p,"tramo");click(p,"Cerrarla");check(c.last.equals("salir"));
   c.site.partial=true;click(p,"Recuperar");check(c.last.equals("recuperar"));
  }
  System.out.println("cortados "+FontRenderer.cut);if(!FontRenderer.odd.isEmpty())throw new AssertionError("Sin letra "+FontRenderer.odd);
  System.out.println("PASS panel simulado · 3 anchos, letra real, secciones, pedido largo, rueda, materiales, vaciar en dos toques, plano, piezas y HUD sin encimarse");
 }
}
JAVA
javac --release 8 -Xlint:-options -cp "build:$D:$F" -d "$tmp" "$tmp/"*.java
"$J" -Djava.awt.headless=true -cp "$tmp:build:$D:$F" obra.PanelTest "$tmp/ascii.png"
