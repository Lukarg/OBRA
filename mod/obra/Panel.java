package obra;

import java.util.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import net.minecraft.client.gui.*;
import static obra.Theme.*;

/** The screens. Seven sections on the left, one primary action per screen, help and status at the bottom. */
class Panel extends Widgets {
 static final int BUILD=0,PIECES=1,LAND=2,DIG=3,MATERIALS=4,ACCOUNT=5,OPTIONS=6,H=228;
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
  w=Math.min(396,field_146294_l-10);x=(field_146294_l-w)/2;y=(field_146295_m-H)/2;
  left=(w<380?24:86)+10;inner=w-left-10;
  Keyboard.enableRepeatEvents(true);
  entry=new GuiTextField(0,field_146289_q,x+left,y+80,4000,12);
  entry.func_146203_f(480);entry.func_146185_a(false);
  entry.func_146180_a(c.text);entry.func_146195_b(true);
 }
 public boolean func_73868_f(){return false;}
 public void func_73876_c(){entry.func_146178_a();}
 public void func_146281_b(){Keyboard.enableRepeatEvents(false);if(positioning)finishMove(false);release();remove();}
 void close(){field_146297_k.func_147108_a(null);}
 boolean writing(){return tab==BUILD&&c.site.ring==null&&!project&&!positioning;}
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
  if(tab==PIECES&&t.mode==1&&t.shape==8){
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
  tab=t.tab=section;c.showDig=section==DIG;guard="";page=blockPage=offset=0;entry.func_146195_b(section==BUILD);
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

 // Frame
 public void func_73863_a(int mx,int my,float delta){
  clear();mouseX=mx;mouseY=my;
  if(c.now()>guardEnd)guard="";
  rect(0,0,field_146294_l,field_146295_m,0x70100e0b);
  if(positioning){arrange();return;}
  rect(x+3,y+4,w,H,0x70000000);rect(x,y,w,H,BG);
  // A new proposal opens by itself, once.
  if(tab==BUILD&&!c.busy()&&c.review!=null&&c.preview!=null&&!c.preview.equals(c.shown))project();
  if(project){plan();return;}
  int side=left-10;
  rect(x,y,side,H,SIDE);
  if(side>30){icon(HOUSE,x+10,y+9,ACCENT);label("§lOBRA",25,10,side-28,TEXT);}
  for(int i=0;i<TITLES.length;i++){
   final int section=i;int top=28+i*20;
   Hit h=area(hits,TITLES[i],0,top,side,19,()->open(section));
   boolean hover=h.in(mouseX,mouseY);
   if(i==tab){rect(h.x,h.y,side,19,BG);rect(h.x,h.y,2,19,ACCENT);}
   if(hover&&side<30)tip=TITLES[i];
   icon(ICONS[i],x+(side<30?8:10),h.y+5,i==tab?ACCENT:hover?TEXT:FAINT);
   if(side>30)label(TITLES[i],25,top+6,side-28,i==tab||hover?TEXT:SOFT);
  }
  if(side>30){
   label(c.site.a==null?"Sin sitio":place(c.site.dim),10,202,side-14,FAINT);
   if(c.site.a!=null)label(Engine.blocks(c.site.count),10,213,side-14,FAINT);
  }
  label("§l"+TITLES[tab],left,10,inner-30,TEXT);
  int color=key("Cerrar",w-24,6,16,14,PLAIN,true,"Cerrar · Esc",this::close);icon(CLOSE,x+w-20,y+9,color);
  if(tab==BUILD)build();else if(tab==PIECES)pieces();else if(tab==LAND)land();else if(tab==DIG)dig();else if(tab==MATERIALS)materials();else if(tab==ACCOUNT)account();else options();
  label(tip.isEmpty()?tab==DIG||c.busy()&&tab!=BUILD?c.status():"":tip,left,213,inner,tip.isEmpty()?TEXT:SOFT);
  if(tab==BUILD&&photo!=null&&mx>=x+w-64&&mx<x+w-14&&my>=y+76&&my<y+112){
   rect(x+left+20,y+4,224,130,ACCENT);rect(x+left+21,y+5,222,128,SIDE);photo(left+26,9,212,119);
  }
 }
 static String place(int dim){return dim==0?"Mundo normal":dim==-1?"Nether":dim==1?"End":"Dimensión "+dim;}
 /** Working state above the action row, for sections that write to the world. */
 void state(){
  label(c.status(),left,172,inner,c.review!=null?ACCENT:c.busy()?TEXT:SOFT);
  if(c.editing())bar(x+left,y+183,inner,c.percent,ACCENT);
  else if(c.busy()){
   int at=(int)(c.now()/12%(inner+40))-40;
   rect(x+left,y+183,inner,2,FIELD);rect(x+left+Math.max(0,at),y+183,Math.min(inner,at+40)-Math.max(0,at),2,ACCENT);
  }
 }
 void history(int left,int top,int width,boolean live){
  int back=width-24;
  button("Deshacer",left,top,back,live&&c.site.canUndo,"Volver a como estaba antes del último cambio · Tecla Z",()->c.send("deshacer"));
  button(">",left+back+2,top,22,live&&c.site.canRedo,"Rehacer lo que deshiciste · Tecla Y",()->c.send("rehacer"));
 }
 void actions(){
  boolean free=!c.busy(),has=c.site.a!=null;
  int b=(inner-8)/3,second=left+b+4,third=left+2*b+8,last=inner-2*b-8;
  state();
  if(c.editing()){
   button(c.paused?"Seguir":"Pausar",left,188,b,true,"Frenar o seguir la colocación",()->c.control(c.paused?"retomar":"pausar"));
   button(guard.equals("cancel")?"¿Cancelar?":"Cancelar",second,188,b,RISK,!"recuperar".equals(c.op),"Revertir lo colocado",()->protect("cancel","Pulsá otra vez para cancelar",()->c.control("cancelar")));
   return;
  }
  if(c.site.partial){
   label("Quedó a medio colocar",left,193,2*b,ACCENT);
   button("Recuperar",third,188,last,MAIN,free,"Revertir la aplicación interrumpida",()->c.send("recuperar"));
   return;
  }
  history(left,188,b,free&&has);
  if(c.review!=null&&c.preview!=null)button("Ver plano",second,188,b,free,"Abrir la vista en grande",this::project);
  else if(c.review!=null||c.site.canReview)button("Revisar",second,188,b,free,"Volver a mostrar la propuesta",()->c.send("ver"));
  else button("Retomar",second,188,b,free&&has&&!reading,"Continuar el borrador guardado",()->{c.resumeDesign(photo==null?null:photo.png);remove();});
  if(c.running)button("Pausar",third,188,last,MAIN,true,"Guardar las etapas completas",c::pauseDesign);
  else if(c.review!=null)button("Confirmar",third,188,last,MAIN,free,"Construir lo que muestra el plano",()->c.send("confirmar"));
  else button("Diseñar",third,188,last,MAIN,free&&has&&!reading&&(photo!=null||!c.text.trim().isEmpty()),has?"Pedir el diseño · Enter":"Primero marcá A",this::submit);
 }

 // Construir
 String pos(int[] p){return p==null?"sin marcar":p[0]+"  "+p[1]+"  "+p[2];}
 void point(String name,int color,int at,int top,int width,int[] p,boolean live,String help,Runnable action){
  int ink=key(name,at,top,width,18,PLAIN,live,help,action);
  rect(x+at,y+top,14,18,live?color:0xff3b3834);label(name,at+5,top+5,9,live?INK:FAINT);
  label(pos(p),at+19,top+5,width-21,p==null?FAINT:ink);
 }
 void build(){
  if(c.site.ring!=null){
   // Older versions could leave a sector open. Offer the way out, or its pending work.
   if(c.editing()||c.site.partial){actions();return;}
   label("Quedó abierta una pared por tramos.",left,60,inner,TEXT);label("Lo construido no se toca.",left,72,inner,SOFT);
   button("Cerrarla",left,90,inner,MAIN,!c.busy(),"Volver a la selección normal",()->c.send("salir"));return;
  }
  boolean free=!c.busy(),has=c.site.a!=null;
  int half=(inner-4)/2,far=left+half+4;
  point(guard.equals("a")?"?":"A",POINT_A,left,28,half,c.site.a,free,"Marcar el origen con la mira",this::markA);
  point("B",POINT_B,far,28,inner-half-4,c.site.b,free&&has,"Marcar el otro extremo · Opcional",()->c.send("b"));
  int size=inner-88;
  if(!has)label("Mirá un bloque y marcá A para empezar",left,54,inner,SOFT);
  else{
   label("Área "+Bounds.size(c.site.area),left,54,c.site.footprint==null?size:size/2,SOFT);
   if(c.site.footprint!=null)label("Plano "+Bounds.size(c.site.footprint),left+size/2,54,size/2-2,ACCENT);
   button("Releer terreno",left+inner-84,49,84,free,"Si cambiaste algo en el área",()->c.send("capturar"));
  }
  prompt(72,52);
  int third=(inner-8)/3;
  if(photo==null)button(reading?"Leyendo...":"Foto",left,128,third,!reading,"Pegar una foto de referencia · Ctrl+V",()->paste(false));
  else button("Quitar foto",left,128,third,true,"",this::remove);
  button(c.selected[7]==0?"Materiales":c.choices[7][c.selected[7]],left+third+4,128,third,free,"Materiales y estilo",()->open(MATERIALS));
  boolean wall=WallPrompt.match(c.site,c.text)||c.site.excavated;
  boolean large=!wall&&c.site.area!=null&&Engine.large(c.site.area)&&c.selected[2]<4;
  button(wall?"Muralla":large?"Ampliar":"Hasta "+size(c.selected[2]),left+2*third+8,128,inner-2*third-8,large?MAIN:PLAIN,free&&!wall,
   large?"Área grande · Subir el máximo a 128k":"Máximo de bloques del diseño · Clic cambia",()->option(2,large?5:(c.selected[2]+1)%6));
  boolean all=wall?!c.site.wallAir:"todo".equals(c.site.mode);
  label("Terreno",left,155,44,SOFT);
  choice(new String[]{"No tocar",wall?"Ajustar laderas":"Se puede cambiar"},left+46,150,inner-46,all?1:0,free&&has,
   !all?"Construye sólo donde hay aire":wall?"Hasta 16 bloques hacia afuera":"Reemplaza terreno y bloques simples. Nunca cofres",i->c.send(i==0?"aire":"todo"));
  actions();
  if(tip.isEmpty()&&c.review!=null)tip=wall?"Ámbar retiros · Rosa protegido · "+c.usage:c.analysis;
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
 int textWidth(){return inner-12-(photo==null?0:52);}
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
  if(!c.text.equals(entry.func_146179_b()))entry.func_146180_a(c.text);
  boolean focus=entry.func_146206_l();
  well(x+left,y+top,inner,height,focus?ACCENT:LINE);
  String s=entry.func_146179_b();List<int[]> lines=wrap(s,textWidth());
  int rows=(height-8)/11,at=entry.func_146198_h(),other=entry.func_146186_n(),row=row(lines,at);
  first=Math.max(Math.max(0,row-rows+1),Math.min(first,Math.min(row,Math.max(0,lines.size()-rows))));
  int tx=x+left+6,ty=y+top+5;
  for(int i=0;i<rows&&i+first<lines.size();i++){
   int[] l=lines.get(i+first);int from=Math.max(l[0],Math.min(at,other)),to=Math.min(l[1],Math.max(at,other));
   if(from<to)rect(tx+wide(s.substring(l[0],from)),ty+i*11-1,wide(s.substring(from,to)),10,0xff6b5426);
   field_146289_q.func_78276_b(s.substring(l[0],l[1]),tx,ty+i*11,TEXT);
  }
  if(focus&&c.now()/500%2==0)rect(tx+wide(s.substring(lines.get(row)[0],at)),ty+(row-first)*11-1,1,10,ACCENT);
  if(s.isEmpty()){
   label(photo==null?"¿Qué querés construir?":"Contá qué tomar de la foto (opcional)",left+9,top+5,textWidth()-4,SOFT);
   if(photo==null)label(textWidth()<235?"Ej. una torre medieval":"Ej. casa medieval de dos pisos con torre",left+9,top+17,textWidth()-4,FAINT);
  }
  if(photo!=null)photo(left+inner-52,top+4,46,height-8);
  Hit h=area(hits,"Pedido",left,top,inner,height,()->{
   entry.func_146195_b(true);caret(wrap(entry.func_146179_b(),textWidth()),first+(mouseY-y-top-5)/11,mouseX-x-left-6);
  });
  if(h.in(mouseX,mouseY)&&!s.isEmpty())tip="Enter diseña · Ctrl+V pega texto o foto";
 }

 // Perímetro
 // Vaciar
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
    if(!in&&run>=0){rect(X+run,Y+j,i-run,1,0xff8a4a34);run=-1;}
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
  stepper("Ancho "+d.w,at,49,width,free,"Este a oeste · Shift de a 16",v->resizeDig(0,v));
  stepper("Largo "+d.h,at,70,width,free,"Norte a sur · Shift de a 16",v->resizeDig(1,v));
  toggle("Sacar el piso",at,93,width,d.bottom,free,"También el piso y la bedrock. Queda vacío.",()->{d.bottom=!d.bottom;invalidateDig();});
  if(nether)toggle("Sacar el techo",at,108,width,d.roof,free,"También Y 123 a 127 con bedrock",()->{d.roof=!d.roof;invalidateDig();});
  label(DigSpec.NAMES[d.kind]+" · Y "+d.start()+" a "+d.end(s.dim),at,125,width,d.bottom||d.roof?ACCENT:SOFT);
  point(guard.equals("a")?"?":"A",POINT_A,at,139,width,s.a,free&&!s.digPending,"Marcar el centro con la mira · Sitio nuevo",this::markA);
  if(d.kind==5){
   choice(new String[]{"Pincel","Rellenar"},left,161,130,tool,free,"Herramienta · Clic derecho borra",i->tool=i);
   button("Limpiar",at,161,width,free,"Borrar el dibujo",()->{d.bits().clear();d.commit();invalidateDig();});
  }else{label("Borra cofres, entidades y bloques.",left,162,inner,SOFT);label("No se puede deshacer.",left,172,inner,ACCENT);}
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
  button("Textura "+new String[]{"lisa","fina","grande"}[p.scale],left+half+24,28,inner-half-24,p.scale>0,"Tamaño de las manchas de material · Clic cambia",()->{p.scale=(p.scale+1)%3;c.save();});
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
   rect(h.x,h.y,21,21,border);rect(h.x+1,h.y+1,19,19,hover?0xff5d5950:CARD);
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
  label("Estado en pantalla",left,56,inner,TEXT);
  choice(new String[]{"Automático","Siempre visible"},left,68,inner,c.pinned?1:0,true,"Automático aparece sólo mientras trabaja",i->{c.pinned=i==1;c.save();});
  button("Mover",left,90,(inner-4)/2,true,"Arrastralo y guardá su lugar",this::position);
  button("Cámara libre",left+(inner-4)/2+4,90,inner-(inner-4)/2-4,true,"Volá sin mover tu jugador · Tecla G",c::camera);
  toggle("Hacha de madera marca A y B",left,120,inner,c.axe,true,"Clic izquierdo A · Clic derecho B",c::toggleAxe);
  toggle("Recuadro del área en el mundo",left,137,inner,c.selected[8]==0,true,"Mostrar u ocultar la selección",()->option(8,c.selected[8]^1));
  int[] colors={0xff68e6be,0xffffc676,POINT_A,POINT_B};String[] names={"Área","Plano","A","B"};
  for(int i=0,at=left;i<4;i++){rect(x+at,y+161,6,6,colors[i]);label(names[i],at+10,160,50,SOFT);at+=24+wide(names[i]);}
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
 void header(String title,String note){
  rect(x,y,w,20,SIDE);label("§l"+title,8,6,90,TEXT);label(note,104,6,w-134,SOFT);
  int color=key("Cerrar",w-24,3,16,14,PLAIN,true,"Volver · Esc",this::release);icon(CLOSE,x+w-20,y+6,color);
 }
 void plan(){
  header("Plano",lens.level==0?"Clic o rueda para acercar":String.format(Locale.ROOT,"%.1fx · Arrastrá · Derecho vuelve",1000./lens.w()));
  c.mc.func_110434_K().func_110577_a(sheet);
  net.minecraft.client.renderer.GlStateManager.func_179131_c(1,1,1,1);
  int dw=Math.min(w-16,318);
  lens.place(x+(w-dw)/2,y+24,dw);
  wheel(lens.left-x,lens.top-y,dw,lens.height,d->lens.zoom(mouseX,mouseY,d,false));
  Gui.func_152125_a(lens.left,lens.top,lens.u,lens.v,lens.w(),lens.h(),lens.width,lens.height,1000,520);
  label(c.analysis.isEmpty()?c.status():c.analysis,8,193,w-16,TEXT);
  int b=(w-20)/2;
  button("Volver",8,206,b,true,"",this::release);
  button("Confirmar",12+b,206,w-20-b,MAIN,!c.busy()&&c.review!=null,"",()->{release();c.send("confirmar");});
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
  int b=(inner-8)/3,second=left+b+4,third=left+2*b+8,last=inner-2*b-8;
  state();
  if(c.editing()||c.site.partial){actions();return;}
  history(left,188,b,free&&has);
  button("Quitar todo",second,188,b,free&&c.site.count>0,"Muestra el plano antes de devolver el terreno",()->{if(c.site.wall){open(BUILD);c.ask("Retirá la muralla",null);}else c.send("restaurar");});
  button("Confirmar",third,188,last,MAIN,free&&c.review!=null,"Aplica lo que muestra el holograma",()->c.send("confirmar"));
 }
 void piece(boolean free){
  String[] all=c.site.pieces==null?new String[0]:c.site.pieces;
  int per=5,pages=Math.max(1,(all.length+per-1)/per),list=Math.min(104,inner*2/5),right=left+list+6,wide=inner-list-6;
  offset=Math.max(0,Math.min(pages-1,offset));
  if(all.length==0){
   label("Todavía no hay piezas.",left,60,inner,TEXT);label("Confirmá un diseño, poné una forma",left,72,inner,SOFT);label("o tomá algo que ya esté construido.",left,82,inner,SOFT);return;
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
  button("Todo",left+42,148,list-42,t.chosen.equals("todo")?CHOSEN:PLAIN,true,"Trabajar con la obra entera",()->t.chosen="todo");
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
  button("Bloques iguales",left,50,half,aim,"Los que están unidos al que mirás pasan a ser una pieza",()->pick("separar "+at));
  button("Entre A y B",left+half+4,50,inner-half-4,free&&c.site.b!=null,"Toma lo construido para poder moverlo o cambiarlo",()->pick("tomar"));
  label(look==null?"Apuntá a un bloque y volvé a abrir":"Mirás "+at,left,74,inner,SOFT);
  String[] all=c.site.pieces==null?new String[0]:c.site.pieces;boolean any=all.length>0&&(t.chosen.equals("todo")||Arrays.asList(all).contains(t.chosen));
  label("Pieza "+(any?t.chosen:"sin elegir"),left,94,inner,TEXT);
  label("Cambiar su material por",left,112,half+10,SOFT);swatch(left+half+14,107,inner-half-14);
  String seen=c.seen();
  button(seen==null?"Cambiar el que miro":"Cambiar "+seen+" por ese",left,128,inner,aim&&any&&seen!=null,"Sólo el material que estás mirando, dentro de la pieza elegida",()->edit("cambiar "+t.chosen+" "+seen+" "+material().key));
  label("Para tomar del mundo: Terreno, Se puede cambiar",left,152,inner,FAINT);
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
  state();
  if(c.editing()||c.site.partial){actions();return;}
  history(left,188,half,free);
 }
}
