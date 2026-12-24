package obra;

import java.util.*;
import java.util.function.IntConsumer;
import org.lwjgl.input.Mouse;
import net.minecraft.client.gui.*;
import static obra.Theme.*;

/** Immediate mode controls. Coordinates are relative to the panel. Every frame registers what can be clicked. */
abstract class Widgets extends GuiScreen {
 static final int PLAIN=0,MAIN=1,RISK=2,CHOSEN=3;
 static class Hit {
  String title="";int x,y,w,h;Runnable action;IntConsumer wheel;
  boolean in(int a,int b){return a>=x&&a<x+w&&b>=y&&b<y+h;}
 }
 final List<Hit> hits=new ArrayList<>(),second=new ArrayList<>(),wheels=new ArrayList<>();
 int x,y,w,mouseX,mouseY;
 String tip="";
 void clear(){hits.clear();second.clear();wheels.clear();tip="";}
 int wide(String s){return field_146289_q.func_78256_a(s);}
 void label(String s,int left,int top,int width,int color){text(field_146289_q,s,x+left,y+top,width,color);}
 Hit area(List<Hit> list,String title,int left,int top,int width,int height,Runnable action){
  Hit h=new Hit();h.title=title;h.x=x+left;h.y=y+top;h.w=width;h.h=height;h.action=action;
  if(list!=null)list.add(h);
  return h;
 }
 void wheel(int left,int top,int width,int height,IntConsumer action){area(wheels,"",left,top,width,height,null).wheel=action;}
 /** Draws the block and returns the color for whatever goes on top. */
 int key(String title,int left,int top,int width,int height,int style,boolean live,String help,Runnable action){
  Hit h=area(live?hits:null,title,left,top,width,height,action);
  boolean hover=h.in(mouseX,mouseY);
  if(hover&&!help.isEmpty())tip=help;
  int fill=!live?0xff322f2b:style==MAIN?(hover?0xffffcf63:ACCENT):style==RISK?(hover?0xffe2614a:DANGER):style==CHOSEN?0xff5c4a22:hover?0xff5d5950:0xff48453f;
  slab(h.x,h.y,width,height,fill);if(style==CHOSEN&&live)rect(h.x,h.y+height-2,width,2,ACCENT);
  return !live?FAINT:style==MAIN?INK:style==CHOSEN?ACCENT:TEXT;
 }
 void button(String title,int left,int top,int width,int style,boolean live,String help,Runnable action){
  int color=key(title,left,top,width,18,style,live,help,action);
  label(title,left+Math.max(3,(width-wide(title))/2),top+5,width-6,color);
 }
 void button(String title,int left,int top,int width,boolean live,String help,Runnable action){button(title,left,top,width,PLAIN,live,help,action);}
 /** One row of exclusive options. */
 void choice(String[] titles,int left,int top,int width,int selected,boolean live,String help,IntConsumer pick){
  int n=titles.length;
  for(int i=0;i<n;i++){
   final int k=i;int from=width*i/n,to=width*(i+1)/n;
   button(titles[i],left+from,top,to-from-(i+1<n?1:0),i==selected?CHOSEN:PLAIN,live,help,()->pick.accept(k));
  }
 }
 /** Minus, value, plus. The wheel works too and Shift moves by 16. */
 void stepper(String value,int left,int top,int width,boolean live,String help,IntConsumer change){
  IntConsumer step=d->change.accept(d*(GuiScreen.func_146272_n()?16:1));
  well(x+left,y+top,width,18,LINE);
  if(area(null,"",left,top,width,18,null).in(mouseX,mouseY))tip=help;
  button("-",left,top,18,live,help,()->step.accept(-1));button("+",left+width-18,top,18,live,help,()->step.accept(1));
  label(value,left+Math.max(20,(width-wide(value))/2),top+5,width-40,live?TEXT:FAINT);
  if(live)wheel(left,top,width,18,step);
 }
 void toggle(String title,int left,int top,int width,boolean on,boolean live,String help,Runnable action){
  Hit h=area(live?hits:null,title,left,top,width,13,action);
  boolean hover=h.in(mouseX,mouseY);if(hover)tip=help;
  well(h.x,h.y+1,11,11,hover&&live?TEXT:LINE);
  if(on)rect(h.x+3,h.y+4,5,5,live?ACCENT:FAINT);
  label(title,left+16,top+3,width-16,!live?FAINT:on?TEXT:SOFT);
 }
 public void func_146274_d(){
  super.func_146274_d();
  int delta=Mouse.getEventDWheel();
  if(delta!=0)for(Hit h:wheels)if(h.in(mouseX,mouseY)){h.wheel.accept(delta>0?1:-1);return;}
 }
 boolean press(List<Hit> list,int mx,int my){
  for(Hit h:list)if(h.in(mx,my)){h.action.run();return true;}
  return false;
 }
}
