package obra;

import java.util.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import net.minecraft.client.gui.*;
import static obra.Theme.*;

/** Inspector contents and shared input handling. Studio owns the only screen. */
abstract class Panel extends Widgets {
 static final int BUILD=0,PIECES=1,LAND=2,DIG=3,MATERIALS=4,ACCOUNT=5,OPTIONS=6;
 static final String[] TITLES={"Construir","Piezas","Terreno","Vaciar","Materiales","Cuenta","Ajustes"};
 static final String[][] ICONS={HAMMER,PENCIL,HILL,PICK,BLOCKS,USER,GEAR};
 final Client c;
 GuiTextField entry;
 Photo photo;
 ResourceLocation texture,sheet;
 boolean reading,project,positioning,drag,painting,paintValue,display;
 final SheetViewport lens=new SheetViewport();
 int tab,offset,page,blockPage,group=-1,tool,px,py,dx,dy,oldU,oldV;
 /** Content column. Everything on a section screen fits between these. */
 int left,inner;
 String guard="";
 long guardEnd;
 final Tools t;
 Panel(Client client){c=client;t=c.tools;tab=c.showDig?DIG:t.tab;}

 // Life cycle and input
 public void func_73866_w_(){
  w=field_146294_l;x=y=0;left=0;inner=w;
  Keyboard.enableRepeatEvents(true);
  entry=new GuiTextField(0,field_146289_q,x+left,y+80,4000,12);
  entry.func_146203_f(480);entry.func_146185_a(false);
  entry.func_146180_a(c.text);entry.func_146195_b(true);
 }
 public boolean func_73868_f(){return false;}
 public void func_73876_c(){entry.func_146178_a();}
 public void func_146281_b(){if(picking!=0)c.save();Keyboard.enableRepeatEvents(false);if(positioning)finishMove(false);release();remove();}
 void close(){field_146297_k.func_147108_a(null);}
 boolean writing(){return entry.func_146206_l()&&c.site.ring==null&&!project&&!positioning;}
 protected void func_73864_a(int mx,int my,int which){
  if(project&&sheet!=null&&lens.press(mx,my,which))return;
  if(which==1&&press(second,mx,my)||canvas(mx,my,which,true)||which!=0)return;
  mouseX=mx;mouseY=my;
  if(press(hits,mx,my)||!positioning)return;
  dx=mx-c.hud.left(field_146294_l);dy=my-c.hud.top(field_146295_m);
  drag=dx>=0&&dy>=0&&dx<HudPosition.W&&dy<HudPosition.H;
 }
 protected void func_146273_a(int mx,int my,int which,long hold){
  if(project&&sheet!=null&&which==0){lens.drag(mx,my);return;}
  if(painting)canvas(mx,my,which,false);
  if(positioning&&drag)c.hud.move(mx-dx,my-dy,field_146294_l,field_146295_m);
 }
 protected void func_146286_b(int mx,int my,int which){if(which==0)lens.release(mx,my);drag=false;painting=false;}
 protected void func_73869_a(char ch,int code){
  if(project&&sheet!=null&&lens.key(code))return;
  if(positioning){
   if(code==1)finishMove(false);
   else if(code==28)finishMove(true);
   else c.hud.move(c.hud.left(field_146294_l)+(code==203?-1:code==205?1:0),c.hud.top(field_146295_m)+(code==200?-1:code==208?1:0),field_146294_l,field_146295_m);
   return;
  }
  if(code==1){if(project)release();else close();return;}
  if(!writing()&&tab==PIECES&&t.mode==1&&t.shape==8){
   if(code==14)t.sign=t.sign.isEmpty()?"":t.sign.substring(0,t.sign.length()-1);
   else if(func_175279_e(code))t.sign=Editor.sign(t.sign+GuiScreen.func_146277_j());
   else if(code!=28)t.sign=Editor.sign(t.sign+ch);
   return;
  }
  if(!writing()){
   if(!c.busy()&&code==44&&c.site.canUndo)c.send("deshacer");
   if(!c.busy()&&code==21&&c.site.canRedo)c.send("rehacer");
   return;
  }
  if(code==28||code==156){submit();return;}
  if(func_175279_e(code)){paste(true);return;}
  if(code==200||code==208){moveLine(code==200?-1:1);return;}
  entry.func_146201_a(ch,code);c.text=entry.func_146179_b();
 }

 // Actions
 void protect(String id,String msg,Runnable action){
  if(guard.equals(id)&&guardEnd>c.now()){guard="";action.run();}
  else{guard=id;guardEnd=c.now()+4500;c.info=msg;}
 }
 void open(int section){
  colorsOpen=false;tab=t.tab=section;c.showDig=section==DIG;guard="";page=blockPage=offset=0;entry.func_146195_b(section==BUILD);
 }
 void submit(){
  if(c.busy()||reading||c.site.a==null)return;
  String prompt=entry.func_146179_b().trim();
  if(prompt.isEmpty()&&photo==null)return;
  if(prompt.isEmpty())prompt="Diseñá una construcción original inspirada en la foto, adaptada al sitio.";
  c.ask(prompt,photo==null?null:photo.png);
  remove();
 }
 void markA(){
  if(c.site.count>0||tab==DIG&&c.site.ring!=null)protect("a","Otra A empieza un proyecto nuevo. Pulsá de nuevo.",()->c.send("a"));else c.send("a");
 }
 void option(int i,int value){c.selected[i]=value;c.save();}
 void remove(){
  if(texture!=null)c.mc.func_110434_K().func_147645_c(texture);
  texture=null;photo=null;
 }
 void paste(boolean allowText){
  if(reading)return;
  reading=true;
  Client.background(()->{
   Photo image=null;String problem=null;
   try{image=Photo.paste();}catch(Exception ex){problem="No pude leer la foto. Usá PNG o JPEG y wl-paste.";}
   final Photo incoming=image;final String error=problem;
   c.mc.func_152344_a((Runnable)()->{
    reading=false;
    if(c.mc.field_71462_r!=this)return;
    entry.func_146195_b(true);
    if(incoming!=null){
     c.invalidateDraft();remove();photo=incoming;
     texture=c.mc.func_110434_K().func_110578_a("obra_foto",new DynamicTexture(photo.preview));
    }else if(allowText){
     String raw=GuiScreen.func_146277_j().replaceAll("[\\r\\n]+"," ");
     if(raw.isEmpty()){c.note(error==null?"No hay texto o foto para pegar":error);return;}
     entry.func_146191_b(raw);c.text=entry.func_146179_b();
    }else c.note(error==null?"Copiá una foto y pulsá + Foto":error);
   });
  });
 }
 void photo(int left,int top,int maxW,int maxH){
  int iw=photo.preview.getWidth(),ih=photo.preview.getHeight();
  float ratio=Math.min((float)maxW/iw,(float)maxH/ih);
  int dw=Math.max(1,Math.round(iw*ratio)),dh=Math.max(1,Math.round(ih*ratio));
  c.mc.func_110434_K().func_110577_a(texture);
  net.minecraft.client.renderer.GlStateManager.func_179131_c(1,1,1,1);
  Gui.func_152125_a(x+left+(maxW-dw)/2,y+top+(maxH-dh)/2,0,0,iw,ih,dw,dh,iw,ih);
 }

 static String place(int dim){return dim==0?"Mundo normal":dim==-1?"Nether":dim==1?"End":"Dimensión "+dim;}
 // Construir
 String pos(int[] p){return p==null?"sin marcar":p[0]+"  "+p[1]+"  "+p[2];}
 void point(String name,int color,int at,int top,int width,int[] p,boolean live,String help,Runnable action){
  int ink=key(name,at,top,width,18,PLAIN,live,help,action);
  rect(x+at,y+top,14,18,live?color:0xff343d4c);label(name,at+5,top+5,9,live?INK:FAINT);
  label(pos(p),at+19,top+5,width-21,p==null?FAINT:ink);
 }
 String size(int i){int n=Integer.parseInt(c.choices[2][i]);return n<1024?""+n:n/1024+"k";}

 // Multiline request. The vanilla field keeps text, caret and clipboard. Only the drawing is ours.
 int first;
 List<int[]> wrap(String s,int width){
  List<int[]> out=new ArrayList<>();
  for(int start=0;;){
   int end=start,space=-1;
   while(end<s.length()&&wide(s.substring(start,end+1))<=width){if(s.charAt(end)==' ')space=end;end++;}
   if(end>=s.length()){out.add(new int[]{start,end});return out;}
   int stop=space>start?space+1:Math.max(end,start+1);
   out.add(new int[]{start,stop});start=stop;
  }
 }
 int promptWidth=200;
 int textWidth(){return Math.max(12,promptWidth-12-(photo==null?0:52));}
 int row(List<int[]> lines,int caret){int i=lines.size()-1;while(i>0&&lines.get(i)[0]>caret)i--;return i;}
 void caret(List<int[]> lines,int row,int offset){
  row=Math.max(0,Math.min(lines.size()-1,row));int[] l=lines.get(row);int at=l[0];
  int stop=row+1<lines.size()?l[1]-1:l[1];
  while(at<stop&&wide(entry.func_146179_b().substring(l[0],at+1))<=offset+2)at++;
  entry.func_146190_e(at);
 }
 void moveLine(int d){
  String s=entry.func_146179_b();List<int[]> lines=wrap(s,textWidth());
  int at=entry.func_146198_h(),row=row(lines,at);
  caret(lines,row+d,wide(s.substring(lines.get(row)[0],at)));
 }
 void prompt(int top,int height){
  promptWidth=inner;
  if(!c.text.equals(entry.func_146179_b()))entry.func_146180_a(c.text);
  boolean focus=entry.func_146206_l();
  well(x+left,y+top,inner,height,focus?ACCENT:LINE);
  String s=entry.func_146179_b();List<int[]> lines=wrap(s,textWidth());
  int rows=(height-8)/11,at=entry.func_146198_h(),other=entry.func_146186_n(),row=row(lines,at);
  first=Math.max(Math.max(0,row-rows+1),Math.min(first,Math.min(row,Math.max(0,lines.size()-rows))));
  int tx=x+left+6,ty=y+top+5;
  for(int i=0;i<rows&&i+first<lines.size();i++){
   int[] l=lines.get(i+first);int from=Math.max(l[0],Math.min(at,other)),to=Math.min(l[1],Math.max(at,other));
   if(from<to)rect(tx+wide(s.substring(l[0],from)),ty+i*11-1,wide(s.substring(from,to)),10,LINE);
   field_146289_q.func_78276_b(s.substring(l[0],l[1]),tx,ty+i*11,TEXT);
  }
  if(focus&&c.now()/500%2==0)rect(tx+wide(s.substring(lines.get(row)[0],at)),ty+(row-first)*11-1,1,10,ACCENT);
  if(s.isEmpty()){
   label(photo==null?"¿Qué querés construir?":textWidth()<220?"Sobre la foto...":"Contá qué tomar de la foto (opcional)",left+9,top+5,textWidth()-4,SOFT);
   if(photo==null&&rows>1)label(c.site.wall||c.site.excavated?"Un piso, una torre o una pared":"Escribí o pegá una foto",left+9,top+17,textWidth()-4,FAINT);
  }
  if(photo!=null)photo(left+inner-52,top+4,46,height-8);
  Hit h=area(hits,"Pedido",left,top,inner,height,()->{
   entry.func_146195_b(true);caret(wrap(entry.func_146179_b(),textWidth()),first+Math.max(0,(mouseY-ty)/11),mouseX-tx);
  });
  if(h.in(mouseX,mouseY)&&!s.isEmpty())tip="Enter diseña · Ctrl+V pega texto o foto";
 }

 // Perímetro
 // Vaciar
 int axis=-1;
 String number="";
 void finishNumber(boolean accept){
  if(axis<0)return;
  int k=axis;axis=-1;
  if(accept&&!number.isEmpty())resizeDig(k,Integer.parseInt(number)-(k==0?c.dig.w:c.dig.h));
 }
 boolean numberKey(char ch,int code){
  if(axis<0)return false;
  if(code==1||code==28||code==156||code==15){
   int next=1-axis;finishNumber(code!=1);
   if(code==15)startNumber(next);
  }else if(code==14&&!number.isEmpty())number=number.substring(0,number.length()-1);
  else if(ch>='0'&&ch<='9'&&number.length()<3)number+=ch;
  return true;
 }
 void startNumber(int k){axis=k;number="";guard="";entry.func_146195_b(false);}
 void dimension(int k,int at,int top,int width,boolean free){
  String title=k==0?"Ancho":"Largo";
  int v=k==0?c.dig.w:c.dig.h;
  stepper(title+" "+v,at,top,width,free,"Clic para escribir · 1 a 512 · Enter",d->{finishNumber(true);resizeDig(k,d);});
  if(!free)return;
  Hit h=area(hits,title,at+18,top,width-36,18,()->startNumber(k));
  if(axis==k){
   well(h.x,h.y,h.w,h.h,ACCENT);
   String text=title+" "+number+"_";
   label(text,at+(width-wide(text))/2,top+5,width-40,TEXT);
  }
 }
 void invalidateDig(){c.site.digReview=null;guard="";}
 void resizeDig(int axis,int delta){
  DigSpec d=c.dig;
  int v=Math.min(512,Math.max(1,(axis==0?d.w:d.h)+delta));
  if(axis==0)d.w=v;else d.h=v;
  d.tile=0;invalidateDig();
 }
 void stroke(int u,int v){
  int n=Math.max(1,Math.max(Math.abs(px-u),Math.abs(py-v)));
  for(int j=1;j<=n;j++){
   int x=px+(u-px)*j/n,y=py+(v-py)*j/n;
   DigSpec d=c.dig;
   int x0=d.w>=128?x:((2*x+1)*d.w/256*128+d.w-1)/d.w;
   int y0=d.h>=128?y:((2*y+1)*d.h/256*128+d.h-1)/d.h;
   int x1=d.w>=128?x+1:(((2*x+1)*d.w/256+1)*128+d.w-1)/d.w;
   int y1=d.h>=128?y+1:(((2*y+1)*d.h/256+1)*128+d.h-1)/d.h;
   for(int row=y0;row<y1;row++)d.bits().set(128*row+x0,128*row+x1,paintValue);
  }
  px=u;py=v;c.dig.commit();invalidateDig();
 }
 boolean canvas(int mx,int my,int which,boolean down){
  int u=mx-x-left-1,v=my-y-29;
  DigSpec d=c.dig;
  if(tab!=DIG||project||positioning||c.busy()||d.kind!=5||u<0||u>=128||v<0||v>=128||which>1)return false;
  if(down&&tool==1){
   d.flood(u,v,which==0);invalidateDig();
  }else if(tool==0){
   if(down){px=u;py=v;painting=true;paintValue=which==0;}
   if(painting)stroke(u,v);
  }
  return true;
 }
 void dig(){
  DigSpec d=c.dig;Wire.Data s=c.site;
  boolean free=!c.busy(),nether=s.dim==-1;
  int X=x+left+1,Y=y+29,at=left+138,width=inner-138;
  well(X-1,Y-1,130,130,LINE);
  for(int j=0;j<128;j++){
   int run=-1;
   for(int i=0;i<=128;i++){
    boolean in=i<128&&(d.kind==5&&d.w>=128&&d.h>=128?d.bits().get(i+128*j):d.contains((2*i+1)*d.w/256,(2*j+1)*d.h/256));
    if(in&&run<0)run=i;
    if(!in&&run>=0){rect(X+run,Y+j,i-run,1,ACCENT);run=-1;}
   }
  }
  rect(X+61,Y+64,7,1,POINT_A);rect(X+64,Y+61,1,7,POINT_A);label("N",left+62,31,9,SOFT);
  if(mouseX>=X&&mouseX<X+128&&mouseY>=Y&&mouseY<Y+128)
   tip=d.kind==5?"Izquierdo pinta · Derecho borra":"Área a vaciar · La cruz es A";
  for(int k=0;k<6;k++){
   final int kind=k;int from=width*k/6,to=width*(k+1)/6;
   int ink=key(DigSpec.NAMES[k],at+from,28,to-from-(k<5?1:0),18,k==d.kind?CHOSEN:PLAIN,free,DigSpec.NAMES[k],()->{d.kind=kind;tool=0;d.tile=0;invalidateDig();});
   int gx=x+at+from+(to-from-10)/2,gy=y+32;
   if(k==5)icon(PENCIL,gx,gy,ink);
   else{DigSpec shape=new DigSpec();shape.w=shape.h=9;shape.kind=k;
    for(int j=0;j<9;j++)for(int i=0;i<9;i++)if(shape.contains(i,j))rect(gx+i,gy+j,1,1,ink);}
  }
  dimension(0,at,49,width,free);dimension(1,at,70,width,free);
  toggle("Sacar el piso",at,93,width,d.bottom,free,"También el piso y la bedrock. Queda vacío.",()->{d.bottom=!d.bottom;invalidateDig();});
  if(nether)toggle("Sacar el techo",at,108,width,d.roof,free,"También Y 123 a 127 con bedrock",()->{d.roof=!d.roof;invalidateDig();});
  label(DigSpec.NAMES[d.kind]+" · Y "+d.start()+" a "+d.end(s.dim),at,125,width,d.bottom||d.roof?DANGER:SOFT);
  point(guard.equals("a")?"?":"A",POINT_A,at,139,width,s.a,free&&!s.digPending,"Marcar el centro con la mira · Sitio nuevo",this::markA);
  if(d.kind==5){
   choice(new String[]{"Pincel","Rellenar"},left,161,130,tool,free,"Herramienta · Clic derecho borra",i->tool=i);
   button("Limpiar",at,161,width,free,"Borrar el dibujo",()->{d.bits().clear();d.commit();invalidateDig();});
  }else{label("Borra cofres, entidades y bloques.",left,162,inner,SOFT);label("No se puede deshacer.",left,172,inner,DANGER);}
  if(c.editing()){
   bar(x+left,y+183,inner,c.percent,ACCENT);
   int half=(inner-4)/2;
   button(c.paused?"Seguir":"Pausar",left,190,half,MAIN,true,"",()->c.control(c.paused?"retomar":"pausar"));
   button("Detener",left+half+4,190,inner-half-4,!"excRecuperar".equals(c.op),"Lo ya vaciado queda vaciado",()->c.control("cancelar"));
   return;
  }
  if(s.digPending){button("Recuperar",left,190,inner,MAIN,free,"Resolver la interrupción anterior",()->c.send("excRecuperar"));return;}
  hazard(x+left,y+184,inner);
  boolean fresh=s.a!=null&&s.ring==null&&s.count==0&&s.anchor!=null;
  String title=guard.equals("dig")?"¿Seguro? Pulsá otra vez":"Vaciar "+d.w+" x "+d.h;
  button(title,left,190,inner,RISK,free&&fresh&&(d.kind!=5||!d.bits().isEmpty()),fresh?"Pide confirmar. No se puede deshacer.":"Marcá A en un sitio nuevo",
   ()->protect("dig","Se borra todo y no hay deshacer. Pulsá otra vez.",()->c.send("excTodo")));
 }

 // Materiales
 void materials(){
  Palette p=c.palette;
  int half=(inner-4)/2;String[] styles=c.choices[7];int style=c.selected[7];
  java.util.function.IntConsumer turn=d->option(7,Math.floorMod(style+d,styles.length));
  String about="Auto elige según el pedido · Libre no agrega acabados";
  button("<",left,28,18,true,about,()->turn.accept(-1));button("Estilo "+styles[style],left+19,28,half-18,CHOSEN,true,about,()->turn.accept(1));
  button(">",left+half+2,28,18,true,about,()->turn.accept(1));wheel(left,28,half+20,18,turn);
  button("Textura "+new String[]{"lisa","fina","grande"}[p.scale],left+half+24,28,inner-half-24,true,"Tamaño de las manchas de material · Clic cambia",()->{p.scale=(p.scale+1)%3;c.save();});
  button("Todo",left,50,34,group==-1?CHOSEN:PLAIN,true,"Todos los bloques",()->{group=-1;blockPage=0;});
  int marks=58,sw=(inner-36-marks)/8;
  for(int j=0;j<8;j++){
   final int g=j;int at=left+36+sw*j;
   Hit h=area(hits,Palette.GROUP[g],at,50,sw-1,18,()->{group=g;blockPage=0;});
   boolean hover=h.in(mouseX,mouseY);if(hover)tip=Palette.GROUP[g];
   rect(h.x,h.y,h.w,18,group==g?ACCENT:hover?TEXT:LINE);rect(h.x+2,h.y+2,h.w-4,14,0xff000000|Palette.COLOR[j]);
  }
  button("Marcados",left+inner-marks+2,50,marks-2,group==8?CHOSEN:PLAIN,true,p.use.size()+" elegidos · "+p.ban.size()+" excluidos",()->{group=8;blockPage=0;});
  List<Palette.Entry> shown=new ArrayList<>();
  for(Palette.Entry e:Palette.ALL)if(group==-1||group==e.group||group==8&&(p.ban.contains(e.key)||p.use.contains(e.key)))shown.add(e);
  int cols=inner/22,per=cols*4,pages=Math.max(1,(shown.size()+per-1)/per),edge=(inner-cols*22+1)/2;
  blockPage=Math.min(blockPage,pages-1);
  if(shown.isEmpty())label("Todavía no elegiste ni excluiste bloques",left,110,inner,SOFT);
  for(int j=0;j<per&&j+per*blockPage<shown.size();j++){
   Palette.Entry e=shown.get(j+per*blockPage);
   int at=left+edge+j%cols*22,top=73+j/cols*22;
   Hit h=area(hits,e.key,at,top,21,21,()->{p.toggle(e.key,false);c.save();});
   area(second,e.key,at,top,21,21,()->{p.toggle(e.key,true);c.save();});
   boolean hover=h.in(mouseX,mouseY),yes=p.use.contains(e.key),no=p.ban.contains(e.key);
   int border=no?DANGER:yes?ACCENT:hover?TEXT:LINE;
   rect(h.x,h.y,21,21,border);rect(h.x+1,h.y+1,19,19,hover?LINE:CARD);
   String name=Icons.draw(e,h.x+2,h.y+2);
   if(yes||no){rect(h.x+12,h.y,9,9,border);label(no?"-":"+",at+14,top,8,no?TEXT:INK);}
   if(hover)tip=name+" · "+e.key+(yes?" · elegido":no?" · excluido":"");
  }
  wheel(left,73,inner,88,d->blockPage=Math.max(0,Math.min(pages-1,blockPage-d)));
  button("<",left,166,20,blockPage>0,"Página anterior",()->blockPage--);
  String n=(blockPage+1)+" / "+pages;label(n,left+22+(36-wide(n))/2,171,40,SOFT);
  button(">",left+60,166,20,blockPage+1<pages,"Página siguiente",()->blockPage++);
  choice(new String[]{"Preferir","Sólo estos"},left+86,166,inner-86,p.strict?1:0,true,"Sólo estos necesita un bloque para cada forma",i->{p.strict=i==1;c.save();});
  label("Clic elige · Derecho excluye",left,194,inner-66,SOFT);
  button("Limpiar",left+inner-62,189,62,!p.use.isEmpty()||!p.ban.isEmpty(),"Quitar elegidos y excluidos",()->{p.use.clear();p.ban.clear();p.strict=false;c.save();});
 }

 // Cuenta
 static String provider(String model){return model.matches("(opus|sonnet|haiku|fable|claude-.*)")?"Claude":"ChatGPT";}
 void account(){
  rect(x+left,y+28,inner,46,CARD);
  rect(x+left+6,y+35,5,5,c.account.connected?OK:DANGER);
  label(c.loading?"Consultando...":c.account.bars.length>0||!c.account.connected?c.account.connected?"Conectado":c.account.shortText:c.account.shortText,left+16,34,inner-98,TEXT);
  button(c.account.connected?"Actualizar":"Conectar",left+inner-76,31,72,c.account.connected?PLAIN:MAIN,!c.loading&&!c.busy(),"Sesión de ChatGPT o Claude en tu PC",()->c.profile(!c.account.connected));
  Client.Bar[] bars=c.account.bars;int half=(inner-20)/2;
  for(int i=0;i<Math.min(2,bars.length);i++)meter(field_146289_q,bars[i],x+left+6+i*(half+8),y+54,half);
  if(bars.length==0)label(c.account.detail,left+6,56,inner-12,SOFT);
  String[] names=c.account.models;int total=names.length+1,per=5,pages=(total+per-1)/per;
  page=Math.max(0,Math.min(page,pages-1));
  label("Modelo",left,82,60,TEXT);
  for(int i=0;i<per&&i+page*per<total;i++){
   int n=i+page*per;String name=n==0?"":names[n-1];boolean on=name.equals(c.model);
   int top=93+i*19,ink=key(n==0?"Automático":name,left,top,inner,18,on?CHOSEN:PLAIN,!c.busy(),"",()->{c.model=name;c.save();});
   String from=n==0?"Codex, o si no Sonnet":provider(name);
   label(n==0?"Automático":name,left+6,top+5,inner-wide(from)-20,ink);
   label(from,left+inner-wide(from)-6,top+5,wide(from)+2,on?ACCENT:SOFT);
  }
  wheel(left,93,inner,95,d->page=Math.max(0,Math.min(pages-1,page-d)));
  if(pages>1){
   button("<",left,190,20,page>0,"",()->page--);label((page+1)+" / "+pages,left+26,195,40,SOFT);button(">",left+60,190,20,page+1<pages,"",()->page++);
  }
 }

 // Ajustes
 void options(){
  choice(new String[]{"Diseño","Pantalla"},left,28,inner,display?1:0,true,"",i->display=i==1);
  if(display){screen();return;}
  String[] notes={"Cuánto piensa el modelo. Rápida gasta menos.","Cantidad de relieve y adornos","Máximo de bloques. Los planos grandes tardan más.",
    "Si el suelo es desparejo. Aplanar necesita cambiar el terreno.","Qué pasa con lo que ya está construido",
    "Manda al modelo lo que ves en el juego","Otra consulta para mirar y corregir el plano. Gasta más."};
  for(int row=0;row<7;row++){
   final int i=row;int top=50+row*20,n=c.choices[i].length;
   label(c.labels[i],left,top+5,66,SOFT);
   String[] titles=c.titles[i].clone();if(i==2)for(int j=0;j<n;j++)titles[j]=size(j);
   choice(titles,left+68,top,inner-68,c.selected[i],true,notes[i],j->option(i,j));
  }
 }
 void screen(){
  if(colorsOpen){picker();return;}
  label("Estado en pantalla",left,56,inner-80,TEXT);
  button("Colores",left+inner-76,48,76,true,"Personalizar toda la interfaz",()->colorsOpen=true);
  choice(new String[]{"Automático","Siempre visible"},left,68,inner,c.pinned?1:0,true,"Automático aparece sólo mientras trabaja",i->{c.pinned=i==1;c.save();});
  button("Mover",left,90,(inner-4)/2,true,"Arrastralo y guardá su lugar",this::position);
  button("Cámara libre",left+(inner-4)/2+4,90,inner-(inner-4)/2-4,true,"Volá sin mover tu jugador · Tecla G",c::camera);
  toggle("Hacha de madera marca A y B",left,120,inner,c.axe,true,"Clic izquierdo A · Clic derecho B",c::toggleAxe);
  toggle("Recuadro del área en el mundo",left,137,inner,c.selected[8]==0,true,"Mostrar u ocultar la selección",()->option(8,c.selected[8]^1));
  choice(new String[]{"Oscuro","Claro"},left,176,inner,Theme.scheme,true,"Tema del editor",i->{Theme.apply(i,Theme.tint);c.save();});
  choice(new String[]{"Azul","Verde","Violeta"},left,196,inner,Theme.custom<0?Theme.tint:-1,true,"Color de acento",i->{Theme.apply(Theme.scheme,i);c.save();});
  int[] colors={0xff68e6be,0xffffc676,POINT_A,POINT_B};String[] names={"Área","Plano","A","B"};
  for(int i=0,at=left;i<4;i++){rect(x+at,y+161,6,6,colors[i]);label(names[i],at+10,160,50,SOFT);at+=24+wide(names[i]);}
 }
 boolean colorsOpen;
 int picking;
 float hue;
 void pick(int mx,int my){
  int dx=Math.max(0,Math.min(inner-1,mx-x-left));
  if(picking==1)hue=dx/(float)(inner-1);
  float[] hsv=java.awt.Color.RGBtoHSB(ACCENT>>16&255,ACCENT>>8&255,ACCENT&255,null);
  float sat=picking==1?Math.max(.5f,hsv[1]):dx/(float)(inner-1);
  float value=picking==1?Math.max(.65f,hsv[2]):1-Math.max(0,Math.min(89,my-y-79))/89f;
  Theme.customize(Theme.shade(hue,sat,value));
 }
 void picker(){
  float[] hsv=java.awt.Color.RGBtoHSB(ACCENT>>16&255,ACCENT>>8&255,ACCENT&255,null);
  if(picking==0&&hsv[1]>0)hue=hsv[0];
  for(int i=0;i<inner;i+=2){
   float f=i/(float)(inner-1);
   rect(x+left+i,y+53,2,18,Theme.shade(f,1,1));
   for(int j=0;j<90;j+=2)rect(x+left+i,y+79+j,2,2,Theme.shade(hue,f,1-j/89f));
  }
  area(hits,"Tono",left,53,inner,18,()->{picking=1;pick(mouseX,mouseY);});
  area(hits,"Color",left,79,inner,90,()->{picking=2;pick(mouseX,mouseY);});
  rect(x+left+Math.round(hue*(inner-1)),y+51,2,22,INK);
  int px=x+left+Math.round(hsv[1]*(inner-1)),py=y+79+Math.round((1-hsv[2])*89);
  rect(px-3,py-3,7,7,0xffffffff);rect(px-2,py-2,5,5,0xff000000);rect(px-1,py-1,3,3,ACCENT);
  rect(x+left,y+177,20,18,ACCENT);label(String.format("#%06X",ACCENT&0xffffff),left+26,182,75,TEXT);
  button("Volver",left+inner-75,177,75,true,"",()->colorsOpen=false);
  choice(new String[]{"Oscuro","Claro"},left,197,inner,Theme.scheme,true,"Brillo de los paneles",i->{int rgb=ACCENT;Theme.apply(i,Theme.tint);Theme.customize(rgb);c.save();});
 }
 void position(){oldU=c.hud.u;oldV=c.hud.v;positioning=true;drag=false;}
 void finishMove(boolean ok){
  if(ok){c.pinned=true;c.save();}
  else{c.hud.u=oldU;c.hud.v=oldV;}
  drag=false;positioning=false;
 }
 void arrange(){
  int hx=c.hud.left(field_146294_l),hy=c.hud.top(field_146295_m);
  rect(hx-2,hy-2,HudPosition.W+4,HudPosition.H+4,ACCENT);Hud.draw(c);
  int base=(hy<field_146295_m/2?field_146295_m-46:6)-y,b=(w-24)/3;
  rect(x,y+base,w,40,BG);
  label("Arrastralo o movelo con las flechas",8,base+6,w-16,TEXT);
  button("Reiniciar",8,base+18,b,true,"",()->{c.hud.u=0;c.hud.v=0;});
  button("Cancelar",12+b,base+18,b,true,"",()->finishMove(false));
  button("Guardar",16+2*b,base+18,w-24-2*b,MAIN,true,"",()->finishMove(true));
 }

 // Plano y piezas
 void release(){
  if(sheet!=null)c.mc.func_110434_K().func_147645_c(sheet);
  sheet=null;project=false;lens.reset();
 }
 void project(){
  if(project||c.preview==null||c.review==null)return;
  c.shown=c.preview;
  try{
    byte[] png=Base64.getDecoder().decode(c.preview);
    java.awt.image.BufferedImage im=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
    sheet=c.mc.func_110434_K().func_110578_a("obra_plano",new DynamicTexture(im));project=true;
  }catch(Exception ex){c.note("Vista no disponible");}
 }
 // Piezas: change the work by hand, without AI
 void edit(String order){c.edit(order);}
 /** First block marked in Materiales, or stone. */
 Palette.Entry material(){
  for(Palette.Entry e:Palette.ALL)if(e.key.equals(t.picked))return e;
  for(Palette.Entry e:Palette.ALL)if(c.palette.use.contains(e.key))return e;
  for(Palette.Entry e:Palette.ALL)if(e.key.equals("1:0"))return e;
  return Palette.ALL.get(0);
 }
 void swatch(int left,int top,int width){
  Palette.Entry e=material();
  key("Material",left,top,width,18,PLAIN,true,"El primero elegido en Materiales · En el mundo, clic del medio",()->{t.picked=null;open(MATERIALS);});
  rect(x+left+1,y+top+1,16,16,CARD);String name=Icons.draw(e,x+left+1,y+top+1);label(name,left+21,top+5,width-24,TEXT);
 }
 void pieces(){
  boolean free=!c.busy(),has=c.site.a!=null;
  choice(new String[]{"Pieza","Formas","Selección","Archivos"},left,28,inner,t.mode,true,"",i->{t.mode=i;offset=0;});
  if(t.mode==0)piece(free);else if(t.mode==1)shapes(free);else if(t.mode==2)picking(free&&has);else files(free);
  if(t.mode==0){
   rect(x+left,y+176,inner,1,LINE);
   button("Retirar obra",left,184,inner,RISK,free&&c.site.count>0,"Revisar antes de retirar toda la obra",
    ()->{if(c.site.wall){open(BUILD);c.ask("Retirá toda la obra del perímetro",null);}else c.send("restaurar");});
  }else label(t.mode==1?"Elegí la forma y usala en el mundo.":t.mode==2?"La selección sigue la mira.":"Clic para colocar con la mano.",left,188,inner,SOFT);
 }
 void piece(boolean free){
  String[] all=c.site.pieces==null?new String[0]:c.site.pieces;
  int per=5,pages=Math.max(1,(all.length+per-1)/per),list=Math.min(104,inner/3),right=left+list+6,wide=inner-list-6;
  offset=Math.max(0,Math.min(pages-1,offset));
  if(all.length==0){
   label("Todavía no hay piezas.",left,60,inner,TEXT);
   label(c.site.wall?"Pedí una construcción en el interior":"Confirmá un diseño, poné una forma",left,72,inner,SOFT);
   label(c.site.wall?"o colocá una forma con la mano.":"o tomá algo que ya esté construido.",left,82,inner,SOFT);return;
  }
  // Whatever was just taken, copied or placed becomes the chosen piece.
  Set<String> now=new LinkedHashSet<>(Arrays.asList(all));
  if(t.known!=null)for(String n:now)if(!t.known.contains(n))t.chosen=n;
  t.known=now;
  if(!t.chosen.equals("todo")&&!Arrays.asList(all).contains(t.chosen))t.chosen=all[0];
  for(int i=0;i<per&&i+offset*per<all.length;i++){
   String n=all[i+offset*per];button(n,left,50+i*19,list,n.equals(t.chosen)?CHOSEN:PLAIN,true,"Elegir esta pieza",()->t.chosen=n);
  }
  wheel(left,50,list,95,d->offset=offset-d);
  button("<",left,148,18,offset>0,"Página anterior",()->offset--);button(">",left+20,148,18,offset+1<pages,"Página siguiente",()->offset++);
  button("Todo",left+42,148,list-42,t.chosen.equals("todo")?CHOSEN:PLAIN,true,c.site.wall?"Todas las piezas, sin piso ni muralla":"Trabajar con la obra entera",()->t.chosen="todo");
  int third=(wide-4)/3;
  stepper("Paso "+t.step,right,50,2*third+1,true,"Bloques que mueve cada botón · Shift de a 16",d->t.step=Math.max(1,Math.min(64,t.step+d)));
  button("Rueda",right+2*third+4,50,wide-2*third-4,free,"Sacala con la mano y movela con la rueda",()->c.take(Hold.move(t.chosen)));
  String[] names={"Izq.","Lejos","Subir","Der.","Cerca","Bajar"};
  for(int i=0;i<6;i++){
   final int k=i;int at=right+(third+2)*(i%3);
   button(names[i],at,71+i/3*20,i%3==2?wide-2*third-4:third,free,"Mover según hacia dónde estás mirando",()->nudge(k));
  }
  button("Girar",right,111,third,free,"Un cuarto de vuelta",()->edit("girar "+t.chosen+" 90"));
  button("Espejar",right+third+2,111,third,free,"Dar vuelta de izquierda a derecha",()->edit("espejar "+t.chosen+" "+(Hold.toward(c.yaw(),0)[0]==0?"x":"z")));
  button("Copiar",right+2*third+4,111,wide-2*third-4,free,"Una copia al lado, hacia la derecha",()->copy());
  button("Pedir a IA",right,131,third+6,free&&!t.chosen.equals("todo"),"El próximo pedido a la IA cambia sólo esta pieza",()->{open(BUILD);c.text="@"+t.chosen+" ";entry.func_146180_a(c.text);});
  button("Pegar",right+third+8,131,third-3,free,"Una copia en la mano · La rueda gira, clic derecho la deja",()->c.take(Hold.stamp(t.chosen)));
  button("Borrar",right+2*third+7,131,wide-2*third-7,free,"Se deshace con un clic",()->edit("borrar "+t.chosen));
 }
 void nudge(int k){
  int[] d=Hold.toward(c.yaw(),0),side=Hold.cross(d);int s=k<3?t.step:-t.step;
  int[] m=k%3==2?new int[]{0,1,0}:k%3==1?d:new int[]{-side[0],0,-side[2]};
  edit("mover "+t.chosen+" "+m[0]*s+" "+m[1]*s+" "+m[2]*s);
 }
 void copy(){
  int[] side=Hold.cross(Hold.toward(c.yaw(),0));edit("repetir "+t.chosen+" "+side[0]+" 0 "+side[2]);
 }
 void shapes(boolean free){
  String[] names=Hold.NAMES;int third=(inner-4)/3;
  for(int i=0;i<9;i++){final int k=i;button(names[i],left+(third+2)*(i%3),48+i/3*19,i%3==2?inner-2*third-4:third,i==t.shape?CHOSEN:PLAIN,true,"",()->t.shape=k);}
  int half=(inner-4)/2;
  boolean line=t.shape==6||t.shape==7;if(t.shape==8){sign(free,half);return;}
  stepper((line?"Grosor "+Math.min(16,t.thick):"Ancho "+t.across),left,107,half,true,"También con la rueda · Shift de a 16",d->{if(line)t.thick=Math.max(1,Math.min(16,t.thick+d));else t.across=Math.max(1,Math.min(128,t.across+d));});
  stepper("Alto "+(t.shape==1?t.across:t.tall),left+half+4,107,inner-half-4,t.shape!=1&&t.shape!=6,"También con la rueda · Shift de a 16",d->t.tall=Math.max(1,Math.min(128,t.tall+d)));
  swatch(left,128,half);if(!line)toggle("Hueca",left+half+8,131,inner-half-8,t.hollow,true,"Sólo la cáscara, de un bloque",()->t.hollow=!t.hollow);
  button(line?"Trazar con la mano":"Colocar con la mano",left,150,inner,MAIN,free,line?"Un clic derecho empieza, otro termina y sigue desde ahí":"La forma sigue a la mira · Clic derecho la coloca",
   ()->c.take(Hold.shape(t.shape,material().key,line?t.thick:t.across,t.shape==1?t.across:t.tall,t.hollow)));
 }
 void sign(boolean free,int half){
  well(x+left,y+107,inner,18,ACCENT);
  String s=t.sign.replace('_',' ');int from=0;while(wide(s.substring(from))>inner-14)from++;
  if(s.isEmpty())label("Escribí el texto",left+6,112,inner-12,SOFT);else label(s.substring(from),left+6,112,inner-10,TEXT);
  if(c.now()/500%2==0)rect(x+left+6+wide(s.substring(from)),y+111,1,10,ACCENT);
  swatch(left,128,half);stepper("Tamaño "+t.big,left+half+4,128,inner-half-4,true,"También con la rueda",d->t.big=Math.max(1,Math.min(16,t.big+d)));
  button("Colocar con la mano",left,150,inner,MAIN,free&&!s.trim().isEmpty(),"Queda de frente a vos · Clic derecho lo coloca",()->{Hold h=Hold.shape(8,material().key,t.big,1,false);h.sign=t.sign;c.take(h);});
 }
 void picking(boolean free){
  int half=(inner-4)/2;int[] look=c.target();boolean aim=free&&look!=null;
  String at=look==null?"":look[0]+" "+look[1]+" "+look[2];
  if(c.site.wall){
   label("§lPiezas del interior",left,52,inner,TEXT);
   label("Elegí el nombre en Pieza.",left,63,inner,SOFT);
  }else{
   button("Bloques iguales",left,50,half,aim,"Los que están unidos al que mirás pasan a ser una pieza",()->pick("separar "+at));
   button("Entre A y B",left+half+4,50,inner-half-4,free&&c.site.b!=null,"Toma lo construido para poder moverlo o cambiarlo",()->pick("tomar"));
  }
  label(look==null?"Apuntá a un bloque y volvé a abrir":"Mirás "+at,left,74,inner,SOFT);
  String[] all=c.site.pieces==null?new String[0]:c.site.pieces;boolean any=all.length>0&&(t.chosen.equals("todo")||Arrays.asList(all).contains(t.chosen));
  label("Pieza "+(any?t.chosen:"sin elegir"),left,94,inner,TEXT);
  label("Cambiar su material por",left,112,half+10,SOFT);swatch(left+half+14,107,inner-half-14);
  String seen=c.seen();
  button(seen==null?"Cambiar el que miro":"Cambiar "+seen+" por ese",left,128,inner,aim&&any&&seen!=null,"Sólo el material que estás mirando, dentro de la pieza elegida",()->edit("cambiar "+t.chosen+" "+seen+" "+material().key));
  label(c.site.wall?"Todo deja intactos el piso y la pared.":"Para tomar bloques elegí Todo en Selección.",left,152,inner,FAINT);
 }
 void files(boolean free){
  List<String> all=c.shelf();int per=4,pages=Math.max(1,(all.size()+per-1)/per);offset=Math.max(0,Math.min(pages-1,offset));
  if(all.isEmpty()){label("Poné archivos .schematic o .litematic",left,54,inner,TEXT);label("en la carpeta schematics del juego.",left,66,inner,SOFT);}
  for(int i=0;i<per&&i+offset*per<all.size();i++){
   String n=all.get(i+offset*per);button(n,left,50+i*20,inner,free,"Colocar "+n+" con la mano",()->c.place(n));
  }
  wheel(left,50,inner,80,d->offset=offset-d);
  button("<",left,132,18,offset>0,"Página anterior",()->offset--);button(">",left+20,132,18,offset+1<pages,"Página siguiente",()->offset++);
  label((offset+1)+" / "+pages,left+44,137,50,SOFT);
  String[] own=c.site.pieces==null?new String[0]:c.site.pieces;boolean any=own.length>0&&(t.chosen.equals("todo")||Arrays.asList(own).contains(t.chosen));
  button(any?"Guardar "+t.chosen:"Guardar",left+92,132,inner-92,free&&any,any?"Crea un archivo con la pieza elegida en Pieza":"Elegí primero algo en Pieza",()->c.edit("guardar "+t.chosen));
 }
 void pick(String order){edit(order);t.mode=0;}

 // Terreno: brushes
 static final String[] ABOUT={"Levanta una loma mientras apretás","Hunde el terreno mientras apretás","Quita escalones y puntas","Lleva todo a la altura del primer clic",
  "Lomas y pozos irregulares","Cambia la capa de arriba · Con poca fuerza el borde se mezcla","Pasto y flores sobre el pasto","Un bosque mientras arrastrás · Con un tronco en Materiales, de esa madera","Cambia el material de lo que toca","Dibuja en el aire, a la misma distancia","Borra bloques simples · Nunca cofres ni tus piezas","Desgasta las puntas y los bordes"};
 void land(){
  boolean free=!c.busy()&&!c.site.partial;int third=(inner-4)/3,half=(inner-4)/2;
  for(int i=0;i<12;i++){final int k=i;button(Hold.BRUSHES[i],left+(third+2)*(i%3),28+i/3*19,i%3==2?inner-2*third-4:third,i==t.brush?CHOSEN:PLAIN,true,ABOUT[i],()->t.brush=k);}
  stepper("Radio "+t.radius,left,107,half,true,"También con la rueda",d->t.radius=Math.max(1,Math.min(24,t.radius+d)));
  stepper("Fuerza "+t.power,left+half+4,107,inner-half-4,t.brush<8||t.brush==11,"También con Shift y la rueda",d->t.power=Math.max(1,Math.min(10,t.power+d)));
  if(t.brush==5||t.brush>6&&t.brush<10)swatch(left,128,half);else label("No hace falta marcar A.",left,133,half,SOFT);
  button("Espejo: "+new String[]{"no","este-oeste","norte-sur","los dos"}[t.mirror],left+half+4,128,inner-half-4,t.mirror>0?CHOSEN:PLAIN,true,"Repite cada trazo del otro lado de donde estás parado",()->{t.mirror=(t.mirror+1)%4;t.center=c.feet();if(t.center==null)t.mirror=0;});
  button("Tomar el pincel",left,150,inner,MAIN,free,"Mantené apretado el clic derecho y arrastrá",()->{Hold b=Hold.brush(t.brush,t.radius,t.power,material().key);b.mirror=t.mirror;b.center=t.center;c.take(b);});
  rect(x+left,y+176,inner,1,LINE);
  label(t.brush==5?"Pinta la capa superior con el material elegido":ABOUT[t.brush],left,185,inner,SOFT);
  label("Clic derecho y arrastrá para usarlo",left,198,inner,FAINT);
 }
}
