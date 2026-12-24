package obra;

import java.util.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import net.minecraft.client.gui.*;

final class Panel extends GuiScreen {
 static final int BG=0xff101820,CARD=0xff1b2834,LINE=0xff344654,MINT=0xff68e6be,
  GOLD=0xffffc676,WHITE=0xffedf5fa,SOFT=0xffafc3d2,INK=0xff0f2423;
 final Client c;
 final List<Hit> hits=new ArrayList<>();
 GuiTextField entry;
 Photo photo;
 ResourceLocation texture;
 boolean reading;
 ResourceLocation sheet;
 final SheetViewport lens=new SheetViewport();
 boolean project;
 int offset;
 void release(){
  if(sheet!=null)c.mc.func_110434_K().func_147645_c(sheet);
  sheet=null;project=false;lens.reset();
 }
 void project(){
  if(project)return;
  project=true;offset=0;
  if(c.preview!=null&&c.review!=null){
   try{
    byte[] png=Base64.getDecoder().decode(c.preview);
    java.awt.image.BufferedImage im=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
    sheet=c.mc.func_110434_K().func_110578_a("obra_plano",new DynamicTexture(im));
   }catch(Exception ex){c.note("Vista no disponible");}
  }
 }
 void showProject(){
  hits.clear();tip="";
  rect(x,y,w,228,BG);rect(x,y,w,2,MINT);
  if(sheet!=null){
   label(String.format(Locale.ROOT,"PLANO  %.1f×",1000./lens.w()),10,10,81,MINT);
   label(lens.level==0?"Clic o rueda para ampliar":"Arrastrar · Derecho para volver",94,10,w-129,SOFT);
  }else label("PIEZAS  /  Revisión aplicada",10,10,w-46,MINT);
  button("X",w-29,6,20,false,true,"Cerrar",this::release);
  if(sheet!=null){
   c.mc.func_110434_K().func_110577_a(sheet);
   net.minecraft.client.renderer.GlStateManager.func_179131_c(1,1,1,1);
   int dw=Math.min(w-16,328);
   lens.place(x+(w-dw)/2,y+25,dw);
   Gui.func_152125_a(lens.left,lens.top,lens.u,lens.v,lens.w(),lens.h(),lens.width,lens.height,1000,520);
   label(c.analysis,8,199,w-16,WHITE);
   label(c.usage.isEmpty()?"Esc para volver · Materiales aproximados":c.usage+" · Esc para volver",8,213,w-16,SOFT);
   return;
  }
  String[] pieces=c.site.pieces==null?new String[0]:c.site.pieces;
  if(pieces.length==0)label("Aplicá un diseño para editar sus piezas",10,48,w-20,WHITE);
  for(int i=0;i<7&&i+offset<pieces.length;i++){
   String n=pieces[i+offset];int top=31+i*22;
   label(n,12,top+4,w-172,WHITE);
   button("Editar",w-159,top,64,true,true,"Limitar el próximo pedido a esta pieza",()->{
    release();c.text="@"+n+" ";entry.func_146180_a(c.text);entry.func_146195_b(true);
   });
   button("Revertir",w-90,top,80,false,true,"Proponer deshacer esta pieza de la última revisión",()->{
    release();c.piece=n;c.send("pieza");
   });
  }
  button("<",10,188,30,false,offset>0,"Anterior",()->offset-=7);
  label((offset/7+1)+" / "+Math.max(1,(pieces.length+6)/7),48,193,80,SOFT);
  button("Restaurar todo",w-151,188,105,false,c.site.count>0,"Proponer devolver todo el proyecto al terreno original",()->{release();if(c.site.wall)c.ask("Retirá la muralla",null);else c.send("restaurar");});
  button(">",w-40,188,30,false,offset+7<pieces.length,"Siguiente",()->offset+=7);
  label(tip.isEmpty()?"Editar agrega @pieza al inicio del pedido":tip,10,212,w-20,SOFT);
 }
 void remove(){
  if(texture!=null)c.mc.func_110434_K().func_147645_c(texture);
  texture=null;photo=null;
 }
 public void func_146281_b(){Keyboard.enableRepeatEvents(false);if(positioning)finishMove(false);release();remove();}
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
 void preview(int left,int top,int maxW,int maxH){
  int iw=photo.preview.getWidth(),ih=photo.preview.getHeight();
  float ratio=Math.min((float)maxW/iw,(float)maxH/ih);
  int dw=Math.max(1,Math.round(iw*ratio)),dh=Math.max(1,Math.round(ih*ratio));
  c.mc.func_110434_K().func_110577_a(texture);
  net.minecraft.client.renderer.GlStateManager.func_179131_c(1,1,1,1);
  Gui.func_152125_a(x+left+(maxW-dw)/2,y+top+(maxH-dh)/2,0,0,iw,ih,dw,dh,iw,ih);
 }
 int x,y,w,mouseX,mouseY;
 String tip="",guard="";
 long guardEnd;
 boolean choosing=false,settings=false;
 int page;
 static class Hit {
  int x,y,w,h;Runnable action;
  boolean in(int a,int b){return a>=x&&a<x+w&&b>=y&&b<y+h;}
 }
 Panel(Client client){c=client;if(c.showDig)tab=4;else if(c.site.ring!=null)tab=1;}
 static void rect(int x,int y,int w,int h,int color){Gui.func_73734_a(x,y,x+w,y+h,color);}
 static void label(FontRenderer f,String s,int x,int y,int width,int color){
  if(s==null)return;
  if(f.func_78256_a(s)>width)s=f.func_78269_a(s,width-7)+"..";
  f.func_78276_b(s,x,y,color);
 }
 static void logo(int x,int y){
  rect(x,y+5,4,7,MINT);rect(x+5,y,4,12,MINT);rect(x+10,y+3,4,9,WHITE);
 }
 static void meter(FontRenderer f,Client.Bar b,int x,int y,int width){
  int percent=(int)Math.round(b.value);
  int color=percent<15?GOLD:MINT;
  label(f,b.label+" "+percent+"%",x,y,width,WHITE);
  rect(x,y+11,width,3,LINE);rect(x,y+11,width*percent/100,3,color);
 }
 static void overlay(Client c){
  FontRenderer f=c.mc.field_71466_p;
  ScaledResolution res=new ScaledResolution(c.mc);
  int x=c.hud.left(res.func_78326_a()),y=c.hud.top(res.func_78328_b()),width=HudPosition.W;
  rect(x,y,width,55,0xe6101820);rect(x,y,2,55,MINT);
  logo(x+8,y+6);
  label(f,"OBRA",x+27,y+8,40,MINT);
  label(f,c.site.ring!=null?"Tramo "+(c.site.ring[4]+1)+"/"+Ring.count(c.site.ring):c.model.isEmpty()?"Automático":c.model,x+69,y+8,107,SOFT);
  label(f,!c.busy()&&!c.usage.isEmpty()&&c.now()/3500%2==1?c.usage:c.status(),x+8,y+22,width-16,c.review!=null?GOLD:WHITE);
  Client.Bar[] rows=c.account.bars;
  if(rows.length==0)label(f,c.account.shortText,x+8,y+37,165,SOFT);
  for(int i=0;i<Math.min(2,rows.length);i++)meter(f,rows[i],x+8+i*86,y+35,78);
  net.minecraft.client.renderer.GlStateManager.func_179131_c(1,1,1,1);
 }
 public void func_73866_w_(){
  w=Math.min(396,field_146294_l-10);x=(field_146294_l-w)/2;y=(field_146295_m-228)/2;
  Keyboard.enableRepeatEvents(true);
  entry=new GuiTextField(0,field_146289_q,x+65,y+151,w-80,12);
  entry.func_146203_f(480);entry.func_146185_a(false);
  entry.func_146180_a(c.text);entry.func_146195_b(true);
 }
 public boolean func_73868_f(){return false;}
 public void func_73876_c(){entry.func_146178_a();}
 void label(String s,int left,int top,int width,int color){label(field_146289_q,s,x+left,y+top,width,color);}
 void button(String title,int left,int top,int width,boolean on,boolean live,String help,Runnable action){
  Hit h=new Hit();h.x=x+left;h.y=y+top;h.w=width;h.h=17;h.action=action;
  boolean hover=h.in(mouseX,mouseY);
  if(hover)tip=help;
  if(live)hits.add(h);
  rect(h.x,h.y,width,17,!live?0xff202e39:on?(hover?0xff95f5d6:MINT):hover?0xff425769:LINE);
  int offset=Math.max(3,(width-field_146289_q.func_78256_a(title))/2);
  label(title,left+offset,top+5,width-5,!live?0xff83929e:on?INK:WHITE);
 }
 void protect(String id,String msg,Runnable action){
  if(guard.equals(id)&&guardEnd>c.now()){guard="";action.run();}
  else{guard=id;guardEnd=c.now()+4500;c.info=msg;}
 }
 String pos(int[] p){return p==null?"Sin marcar":p[0]+"  "+p[1]+"  "+p[2];}
 void close(){field_146297_k.func_147108_a(null);}
 void submit(){
  if(c.busy()||reading||c.site.a==null)return;
  String prompt=entry.func_146179_b().trim();
  if(prompt.isEmpty()&&photo==null)return;
  if(prompt.isEmpty())prompt="Diseñá una construcción original inspirada en la foto, adaptada al sitio.";
  c.ask(prompt,photo==null?null:photo.png);
  remove();
 }
 int tab;
 boolean positioning,drag;
 int dx,dy,oldU,oldV;
 void position(){
  oldU=c.hud.u;oldV=c.hud.v;positioning=true;drag=false;
 }
 void finishMove(boolean ok){
  if(ok){c.pinned=true;c.save();}
  else{c.hud.u=oldU;c.hud.v=oldV;}
  drag=false;positioning=false;
 }
 void arrange(){
  int left=c.hud.left(field_146294_l),top=c.hud.top(field_146295_m);
  rect(left-2,top-2,HudPosition.W+4,HudPosition.H+4,MINT);
  overlay(c);
  int base=top<field_146295_m/2?field_146295_m-46:6;
  rect(x,base,w,40,BG);
  label("Arrastrá el HUD o usá las flechas",10,base-y+5,w-16,MINT);
  int bw=(w-24)/3;
  button("Reiniciar",8,base-y+18,bw,false,true,"",()->{c.hud.u=0;c.hud.v=0;});
  button("Cancelar",12+bw,base-y+18,bw,false,true,"",()->finishMove(false));
  button("Fijar HUD",16+2*bw,base-y+18,bw,true,true,"",()->finishMove(true));
 }
 public void func_146274_d(){
  super.func_146274_d();
  int delta=Mouse.getEventDWheel();
  if(project&&sheet!=null&&delta!=0)lens.zoom(mouseX,mouseY,delta>0?1:-1,false);
 }
 protected void func_146273_a(int mx,int my,int which,long hold){
  if(project&&sheet!=null&&which==0){lens.drag(mx,my);return;}
  if(painting)canvas(mx,my,which,false);
  if(positioning&&drag)c.hud.move(mx-dx,my-dy,field_146294_l,field_146295_m);
 }
 protected void func_146286_b(int mx,int my,int which){if(which==0)lens.release(mx,my);drag=false;painting=false;}
 int tool,px,py;
 boolean painting,paintValue;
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
  int u=mx-x-10,v=my-y-53;
  if(tab!=4||project||settings||choosing||positioning||map||c.busy()||u<0||u>=128||v<0||v>=128||which>1)return false;
  DigSpec d=c.dig;
  if(d.kind!=5)return false;
  if(down&&tool==1){
   d.flood(u,v,which==0);invalidateDig();
  }else if(tool==0){
   if(down){px=u;py=v;painting=true;paintValue=which==0;}
   if(painting)stroke(u,v);
  }
  return true;
 }
 void digPanel(){
  DigSpec d=c.dig;Wire.Data s=c.site;
  boolean free=!c.busy(),nether=s.dim==-1;
  int l=146,r=w-l-10,b=r/2;
  int X=x+10,Y=y+53;
  rect(X-1,Y-1,130,130,LINE);rect(X,Y,128,128,CARD);
  for(int j=0;j<128;j++){
   int run=-1;
   for(int i=0;i<=128;i++){
    boolean in=i<128&&(d.kind==5&&d.w>=128&&d.h>=128?d.bits().get(i+128*j):d.contains((2*i+1)*d.w/256,(2*j+1)*d.h/256));
    if(in&&run<0)run=i;
    if(!in&&run>=0){rect(X+run,Y+j,i-run,1,0xff329e8e);run=-1;}
   }
  }
  rect(X+62,Y+64,5,1,WHITE);rect(X+64,Y+62,1,5,WHITE);
  if(mouseX>=X&&mouseX<X+128&&mouseY>=Y&&mouseY<Y+128)
   tip=d.kind==5?"Izquierdo pinta · Derecho borra · Norte arriba":"Área a vaciar · Norte arriba";
  button(DigSpec.NAMES[d.kind]+" >",l,52,r-32,false,free,"Cambiar figura · Elipse con lados iguales = círculo",()->{
   d.kind=(d.kind+1)%6;tool=0;d.tile=0;invalidateDig();});
  button("A",l+r-29,52,29,false,free&&!s.digPending,"Marcar centro con la mira · Inicia un sitio",()->{
   if(s.count>0||s.ring!=null)protect("a","Nuevo sitio. Pulsá A otra vez",()->c.send("a"));else c.send("a");});
  for(int i=0;i<2;i++){
   final int axis=i;int top=72+i*19;
   label((i==0?"X  "+d.w:"Z  "+d.h),l,top+5,r-101,WHITE);
   for(int k=0;k<4;k++){
    final int delta=new int[]{-16,-1,1,16}[k];
    button((delta>0?"+":"")+delta,l+r-100+k*25,top,23,false,free,"Tamaño en bloques · 1 a 512",()->resizeDig(axis,delta));
   }
  }
  button((nether&&r<190?"Void":"Void Perimeter"),l,111,nether?b-1:r,d.bottom,free,"Void Perimeter · Elimina también el piso y bedrock",()->{d.bottom=!d.bottom;invalidateDig();});
  if(nether)button("Quitar techo",l+b+1,111,r-b-1,d.roof,free,"Retirar también Y 123–127 con bedrock",()->{d.roof=!d.roof;invalidateDig();});
  label(s.a==null?"Marcá A en el centro":"A   X "+s.a[0]+"   Z "+s.a[2],l,135,r,WHITE);
  label("Altura   Y "+d.start()+" a "+d.end(s.dim),l,151,r,d.bottom||d.roof?GOLD:SOFT);
  label(c.busy()?c.status():"Borrado permanente",l,167,r,GOLD);
  if(d.kind==5){
   button(new String[]{"Pincel","Rellenar"}[tool],10,187,81,false,free,"Cambiar herramienta · Clic derecho para borrar",()->tool=(tool+1)%2);
   button("Limpiar",93,187,45,false,free,"Borrar el dibujo",()->{d.bits().clear();d.commit();invalidateDig();});
  }else label("N arriba  ·  + centro",10,192,128,SOFT);
  if(c.editing()){
   button(c.paused?"Seguir":"Pausa",l,187,b-1,true,true,"",()->c.control(c.paused?"retomar":"pausar"));
   button("Detener",l+b+1,187,r-b-1,false,!"excRecuperar".equals(c.op),"Se conserva lo ya excavado",()->c.control("cancelar"));
  }else if(s.digPending)button("Recuperar",l,187,r,true,free,"Resolver interrupción anterior",()->c.send("excRecuperar"));
  else{
   boolean hasSite=s.a!=null&&s.ring==null&&s.count==0&&s.anchor!=null;
   button(d.bottom?(d.roof?"Crear VOID + techo":"Crear VOID"):d.roof?"Crear sin techo":"Crear perímetro",l,187,r,true,free&&hasSite&&(d.kind!=5||!d.bits().isEmpty()),
    !hasSite?"Marcá A en un sitio nuevo":"Vaciar toda la figura, incluidos cofres y entidades",()->c.send("excTodo"));
  }
 }
 void account(){
  rect(x+9,y+55,w-18,145,CARD);
  label("SESIÓN DE IA",18,66,w-124,SOFT);
  button(c.loading?"Leyendo":c.account.connected?"Actualizar":"Conectar",w-109,60,90,true,!c.loading&&!c.busy(),"Sesión de ChatGPT o Claude en tu PC",()->c.profile(!c.account.connected));
  button(c.model.isEmpty()?"Modelo automático  >":c.model+"  >",18,86,w-36,false,!c.busy(),"Cambiar modelo",()->{page=0;choosing=true;});
  for(int i=0;i<Math.min(2,c.account.bars.length);i++)meter(field_146289_q,c.account.bars[i],x+18,y+114+i*26,w-36);
  label(c.account.bars.length==0?c.account.shortText:c.account.detail,18,171,w-36,SOFT);
 }
 void hudSettings(){
  label("PANEL EN EL JUEGO",14,66,w-28,MINT);
  rect(x+10,y+83,w-20,88,CARD);
  int b=(w-40)/2;
  button("Automático",18,92,b,!c.pinned,true,"Aparece durante la actividad",()->{c.pinned=false;c.save();});
  button("Fijo",22+b,92,b,c.pinned,true,"Siempre visible",()->{c.pinned=true;c.save();});
  button("Mover HUD",18,118,b,false,true,"Arrastrá y guardá su posición",this::position);
  button(c.axe?"Hacha activa":"Activar hacha",22+b,118,b,c.axe,true,"Hacha de madera · Izquierdo A / Derecho B",c::toggleAxe);
  button(c.selected[8]==0?"Recuadro visible":"Recuadro oculto",18,145,w-36,false,true,"Mostrar u ocultar la selección",()->{c.selected[8]^=1;c.save();});
  label("Verde  Área    /    Oro  Plano    /    Azul A    Rosa B",14,184,w-28,SOFT);
 }
 public void func_73863_a(int mx,int my,float delta){
  hits.clear();mouseX=mx;mouseY=my;tip="";
  if(c.now()>guardEnd)guard="";
  rect(0,0,field_146294_l,field_146295_m,0x70040c12);
  if(positioning){arrange();return;}
  if(map){showMap();return;}
  rect(x+2,y+3,w,228,0x85000000);rect(x,y,w,228,BG);rect(x,y,w,2,MINT);
  logo(x+10,y+8);label("§lOBRA",30,10,42,WHITE);
  label("DIM "+c.site.dim+"    /    "+(c.site.a==null?"Sin sitio":c.site.count+" bloques"),76,10,w-175,SOFT);
  button("Ajustes",w-94,5,60,false,!c.busy(),"Cambiar diseño, paleta y presupuesto",()->settings=true);
  button("X",w-30,5,21,false,true,"Cerrar",this::close);
  String[] tabs={"Taller","Perímetro","Cuenta","HUD","Vaciar"};
  for(int i=0;i<tabs.length;i++){
   final int idx=i;int tw=(w-18)/tabs.length;
   button(tabs[i],9+i*tw,29,tw-2,i==tab,true,"",()->{tab=idx;c.showDig=idx==4;guard="";entry.func_146195_b(idx==0);});
  }
  if(tab==0&&c.site.ring!=null){label("Perímetro abierto",14,84,w-28,MINT);button("Ir al perímetro",14,108,w-28,true,true,"Salir allí para cambiar de proyecto",()->tab=1);}
  else if(tab==0)workshop();else if(tab==1)perimeter();else if(tab==2)account();else if(tab==4)digPanel();else hudSettings();
  label(tip.isEmpty()?c.status():tip,11,212,w-22,tip.isEmpty()?WHITE:SOFT);
  if(project)showProject();else if(settings)settings();else if(choosing)models();
  else if(tab==0&&photo!=null&&mx>=x+10&&mx<x+40&&my>=y+145&&my<y+164){
   rect(x+7,y+5,220,138,BG);preview(11,9,212,116);
   label("Referencia para el modelo",13,130,207,MINT);
  }
 }
 void workshop(){
  boolean free=!c.busy(),has=c.site.a!=null;
  rect(x+9,y+53,w-18,47,CARD);
  for(int i=0;i<2;i++){
   final int index=i;
   button(i==0?(guard.equals("a")?"¿A?":"A"):"B",14,57+i*21,26,false,free&&(i==0||has),
    i==0?"Marcar el origen con la mira":"Marcar el extremo opcional",()->{
     if(index==0&&c.site.count>0)protect("a","Otra A inicia un proyecto. Pulsá de nuevo.",()->c.send("a"));
     else c.send(index==0?"a":"b");
    });
   label(pos(i==0?c.site.a:c.site.b),46,62+i*21,w-195,WHITE);
  }
  button("Leer",w-142,57,48,false,free&&has,"Actualizar captura",()->c.send("capturar"));
  button(c.preview!=null&&c.review!=null?"Plano":"Piezas",w-90,57,75,false,free&&has,"Vista o edición localizada",this::project);
  label(Bounds.size(c.site.area),w-141,83,64,MINT);
  label(Bounds.size(c.site.footprint),w-77,83,65,GOLD);
  label("REEMPLAZAR",11,110,80,SOFT);
  boolean wall=WallPrompt.match(c.site,c.text)||c.site.excavated;
  boolean all=wall?!c.site.wallAir:"todo".equals(c.site.mode);
  int bw=(w-96)/2;
  button("Solo aire",82,105,bw,!all,free&&has,"Preservar terreno",()->c.send("aire"));
  button(wall?"Natural +16":"Todo seguro",86+bw,105,bw,all,free&&has,wall?"Ajustar laderas hasta 16 bloques hacia afuera":"Permitir sustitución de terreno compatible",()->c.send("todo"));
  label("PEDIDO",11,132,52,SOFT);
  button("Paleta",w-78,125,68,false,free,"Elegir materiales y excluir bloques",()->{settings=true;paletteOpen=true;});
  String limit=c.choices[2][c.selected[2]];
  boolean large=c.site.area!=null&&Engine.large(c.site.area);
  if(wall)label("Sectores · "+(!all||c.text.toLowerCase().contains("solo aire")?"Solo aire":"Natural +16"),67,132,w-150,GOLD);
  else if(large&&c.selected[2]<4)
   button("Ampliar a 128k",65,125,w-147,false,free,"Conjunto grande · Hasta 131072 posiciones",()->{c.selected[2]=5;c.save();});
  else label(c.choices[7][c.selected[7]]+" / "+limit+" / "+(c.selected[5]==1?"Vista auto":"Vista off"),67,132,w-150,c.selected[5]==1?GOLD:SOFT);
  if(photo==null)button(reading?"...":"+ Foto",10,146,46,false,!reading,"Pegar foto · Ctrl+V",()->paste(false));
  else{preview(10,146,25,17);button("X",37,146,19,false,true,"Quitar foto",this::remove);}
  rect(x+60,y+145,w-70,20,0xff080f16);
  rect(x+60,y+164,w-70,1,entry.func_146206_l()?MINT:LINE);
  if(!c.text.equals(entry.func_146179_b()))entry.func_146180_a(c.text);
  entry.func_146194_f();
  if(c.text.isEmpty())label(photo==null?"  ¿Qué querés construir?":"  Instrucciones opcionales",65,151,w-80,SOFT);
  label(c.status(),11,171,w-22,c.review==null?SOFT:GOLD);
  actions(false);
  if(tip.isEmpty()&&wall)tip=c.review!=null?"Ámbar: retiros · Rosa: protegido · "+c.usage:all?"Natural hasta 16 afuera · Solo aire para limitar":"Solo aire · Sin excavar el terreno";
  if(tip.isEmpty())tip=c.review!=null&&!c.analysis.isEmpty()?c.analysis:"Enter  Diseñar     /     Ctrl+V  Pegar     /     Esc  Salir";
 }
 void actions(boolean ring){
  boolean free=!c.busy(),has=c.site.a!=null;
  int b=(w-26)/3;
  if(c.editing()){
   rect(x+9,y+183,w-18,2,LINE);rect(x+9,y+183,(w-18)*c.percent/100,2,MINT);
   button(c.paused?"Retomar":"Pausar",9,188,b,true,true,"Controlar colocación",()->c.control(c.paused?"retomar":"pausar"));
   button(guard.equals("cancel")?"¿Cancelar?":"Cancelar",13+b,188,b,false,!"recuperar".equals(c.op),"Revertir lo colocado",()->protect("cancel","Pulsá otra vez para cancelar",()->c.control("cancelar")));
   return;
  }
  if(c.site.partial){
   label("Obra parcial",9,193,2*b-8,GOLD);
   button("Recuperar",17+2*b,188,b,true,free,"Revertir la aplicación interrumpida",()->c.send("recuperar"));
   return;
  }
  button(guard.equals("undo")?"¿Deshacer?":"Deshacer",9,188,b,false,free&&has,"Volver a la revisión anterior",()->protect("undo","Pulsá otra vez para deshacer.",()->c.send("deshacer")));
  if(c.review!=null&&!ring)button(c.preview!=null?"Ver plano":"Revisar",13+b,188,b,false,free,"Consultar la propuesta",()->{if(c.preview!=null)project();else c.send("ver");});
  else if(c.site.canReview&&c.review==null)button("Revisar",13+b,188,b,false,free,"Recuperar la propuesta",()->c.send("ver"));
  else if(!ring)button("Retomar",13+b,188,b,false,free&&has&&!reading,"Continuar el borrador guardado",()->{c.resumeDesign(photo==null?null:photo.png);remove();});
  if(c.running)button("Pausar",17+2*b,188,b,true,true,"Guardar etapas completas",c::pauseDesign);
  else if(c.review!=null)button("Confirmar",17+2*b,188,b,true,free,"Aplicar el plano revisado",()->c.send("confirmar"));
  else if(!ring)button("Diseñar",17+2*b,188,b,true,free&&has&&!reading&&(photo!=null||!c.text.trim().isEmpty()),"Generar con el modelo elegido",this::submit);
 }
 boolean map;
 int completed(){
  int total=0;if(c.site.built!=null)for(boolean flag:c.site.built)if(flag)total++;
  return total;
 }
 void showMap(){
  hits.clear();tip="";
  rect(x,y,w,228,BG);rect(x,y,w,2,MINT);
  label("PERÍMETRO   /   Vista superior",10,12,w-46,MINT);
  button("X",w-30,7,20,false,true,"Volver",()->map=false);
  int[] r=c.site.ring;
  if(r==null){map=false;return;}
  int n=Ring.count(r),cx=x+98,cy=y+123;
  int focus=Ring.nearest(r,mouseX-cx,mouseY-cy);
  boolean over=Math.abs(mouseX-cx)<87&&Math.abs(mouseY-cy)<87;
  rect(x+9,y+30,178,186,CARD);
  label("N",95,34,12,WHITE);label("S",95,203,12,WHITE);
  rect(cx-3,cy,7,1,SOFT);rect(cx,cy-3,1,7,SOFT);
  for(int i=0;i<n;i++){
   boolean done=c.site.built!=null&&c.site.built[i];
   int color=over&&i==focus?WHITE:i==r[4]?GOLD:done?MINT:0xff55738a;
   for(int j=0;j<10;j++){
    double a=2*Math.PI*(i+(j+.5)/10)/n,u=Math.sin(a),v=-Math.cos(a);
    double rad=r[2]==0?73:73/Math.max(Math.abs(u),Math.abs(v));
    rect(cx+(int)Math.round(u*rad)-2,cy+(int)Math.round(v*rad)-2,5,5,color);
   }
  }
  label("AVANCE",195,46,w-200,SOFT);
  label(completed()+" / "+n+" tramos",195,62,w-201,WHITE);
  rect(x+195,y+76,w-207,3,LINE);rect(x+195,y+76,(w-207)*completed()/n,3,MINT);
  label("Aplicado",195,94,w-201,MINT);label("Activo "+(r[4]+1),195,110,w-201,GOLD);
  label("Pendiente",195,126,w-201,SOFT);
  label(over?"Ir al tramo "+(focus+1):"Elegí un tramo",195,152,w-200,WHITE);
  button("Volver",195,188,w-207,false,true,"",()->map=false);
  Hit h=new Hit();h.x=cx-87;h.y=cy-87;h.w=174;h.h=174;
  h.action=()->{map=false;c.changeSector(Ring.nearest(r,mouseX-cx,mouseY-cy)-r[4]);};hits.add(h);
 }
 void adjust(int i,int dir){
  int step=GuiScreen.func_146272_n()?16:1;
  c.ring[i]=Math.max(i==0?16:4,Math.min(i==0?256:255,c.ring[i]+dir*step));
  c.ring[4]=0;c.save();
 }
 void perimeter(){
  int[] r=c.ring;
  boolean active=c.site.ring!=null,free=!c.busy(),ready=c.site.a!=null;
  int half=(w-24)/2,rx=14+half;
  rect(x+9,y+52,w-18,42,CARD);
  label("CENTRO A   "+pos(c.site.a),15,59,w-115,WHITE);
  button("Marcar A",w-96,56,81,false,free&&!active,"Apuntá al centro del piso",()->{
   if(c.site.count>0)protect("a","Pulsá otra vez para iniciar otro proyecto",()->c.send("a"));else c.send("a");
  });
  if(active)button("Mapa "+completed()+"/"+Ring.count(r),w-96,76,81,false,free,"Elegir tramo desde arriba",()->map=true);
  label(active?"Tramo "+(r[4]+1)+"   ·   "+c.site.count+" bloques":"Solo aire   /   Centro libre",15,80,w-115,MINT);
  if(!active){
   button(r[2]==0?"Círculo":"Cuadrado",10,100,half,true,free,"Alternar entre círculo y cuatro paredes",()->{r[2]^=1;r[4]=0;c.save();});
   button(Ring.STYLES[r[3]],rx,100,half,false,free,"Cambiar los materiales de la pared",()->{r[3]=(r[3]+1)%4;c.save();});
   for(int i=0;i<2;i++){
    final int index=i;int left=i==0?10:rx;
    button("-",left,122,19,false,free,"Shift para cambiar 16",()->adjust(index,-1));
    button("+",left+half-19,122,19,false,free,"Shift para cambiar 16",()->adjust(index,1));
    String val=i==1?"Alto "+r[1]:r[2]==0?"Radio "+r[0]:"Lado "+(2*r[0]);
    label(val,left+26,127,half-49,WHITE);
   }
   label("Solo pared · "+Ring.count(r)+" tramos",11,151,half,SOFT);
   button("Medir cima",rx,146,half,false,free&&ready,"Apuntá al borde superior para medir desde A",()->c.send("cima"));
   label("Base Y "+(ready?c.site.a[1]+1:"–")+"    ·    Cima Y "+(ready?c.site.a[1]+r[1]:"–"),11,170,w-22,SOFT);
   button("Abrir desde el norte",10,188,half,true,free&&ready,"Preparar el primer tramo sin escribir",()->{r[4]=0;c.send("perimetro");});
   button("Abrir cerca mío",rx,188,half,false,free&&ready,"Empezar por el tramo más cercano",()->c.send("cercano"));
   return;
  }
  int[] area=c.site.area;
  label((r[2]==0?"R "+r[0]:"L "+2*r[0])+"   /   "+r[1]+" alto   /   "+Ring.STYLES[r[3]],11,102,w-24,WHITE);
  if(area!=null)label("Destino   X "+Math.floorDiv(area[0]+area[3],2)+"   Z "+Math.floorDiv(area[2]+area[5],2)+"   ·   Y "+area[1]+" a "+area[4],11,116,w-18,SOFT);
  int b=(w-26)/3;
  button("< Anterior",9,132,b,false,free,"Ir al tramo anterior sin editar",()->c.changeSector(-1));
  button("Cerca mío",13+b,132,b,false,free,"Seleccionar el tramo a tus pies",()->c.send("cercano"));
  button("Siguiente >",17+2*b,132,b,false,free,"Cambiar de tramo sin aplicar el actual",()->c.changeSector(1));
  button("Salir",9,155,b,false,free,"Guardar tramos y volver a la selección normal",()->c.send("salir"));
  button("Preparar tramo",13+b,155,2*b+4,c.review==null,free,"Leer, detectar obstáculos y preparar propuesta",()->c.send("tramo"));
  actions(true);
 }

 boolean paletteOpen;
 int group=-1,blockPage;
 final List<Hit> bans=new ArrayList<>();
 void paletteScreen(){
  hits.clear();bans.clear();tip="";
  Palette p=c.palette;
  rect(x,y,w,228,BG);rect(x,y,w,2,MINT);
  label("PALETA  /  "+(group==-1?"Todos":group==8?"Selección":Palette.GROUP[group]),10,10,w-132,WHITE);
  button("Elegidos "+p.use.size()+" / "+p.ban.size(),w-118,6,108,group==8,true,"Mostrar elegidos y excluidos",()->{group=8;blockPage=0;});
  button("Todo",10,29,40,group==-1,true,"Ver todos por color",()->{group=-1;blockPage=0;});
  int sw=(w-65)/8;
  for(int j=0;j<8;j++){
   final int g=j;int left=55+sw*j;
   button("",left,29,sw-3,group==g,true,Palette.GROUP[g],()->{group=g;blockPage=0;});
   rect(x+left+3,y+32,sw-9,11,0xff000000|Palette.COLOR[j]);
  }
  List<Palette.Entry> shown=new ArrayList<>();
  for(Palette.Entry e:Palette.ALL)if(group==-1||group==e.group||group==8&&(p.ban.contains(e.key)||p.use.contains(e.key)))shown.add(e);
  int cols=(w-20)/22,per=cols*5,pages=Math.max(1,(shown.size()+per-1)/per);
  blockPage=Math.min(blockPage,pages-1);
  for(int j=0;j<per&&j+per*blockPage<shown.size();j++){
   Palette.Entry e=shown.get(j+per*blockPage);
   int left=x+(w-cols*22)/2+(j%cols)*22,top=y+51+j/cols*22;
   Hit h=new Hit();h.x=left;h.y=top;h.w=21;h.h=21;
   boolean hover=h.in(mouseX,mouseY),yes=p.use.contains(e.key),no=p.ban.contains(e.key);
   int border=no?0xfffc7168:yes?MINT:hover?WHITE:LINE;
   rect(left,top,21,21,border);rect(left+1,top+1,19,19,hover?LINE:CARD);
   rect(left+1,top+18,19,2,0xff000000|e.rgb);
   String name=Icons.draw(e,left+2,top+1);
   if(yes||no){rect(left+12,top,9,9,border);label(no?"-":"+",left-x+14,top-y,8,INK);}
   if(hover)tip=name+"  "+e.key+(yes?" · Elegido":no?" · Excluido":"");
   h.action=()->{p.toggle(e.key,false);c.save();};hits.add(h);
   Hit other=new Hit();other.x=left;other.y=top;other.w=other.h=21;
   other.action=()->{p.toggle(e.key,true);c.save();};bans.add(other);
  }
  button("<",10,163,20,false,blockPage>0,"Página anterior",()->blockPage--);
  label((blockPage+1)+"/"+pages,34,168,32,WHITE);
  button(">",64,163,20,false,blockPage+1<pages,"Página siguiente",()->blockPage++);
  button(p.strict?"Solo elegidos":"Preferidos",88,163,(w-105)/2,p.strict,true,"Solo elegidos requiere un bloque compatible por forma",()->{p.strict=!p.strict;c.save();});
  button(new String[]{"Sin textura","Vetas finas","Vetas grandes"}[p.scale],91+(w-105)/2,163,(w-105)/2,p.scale>0,true,"Tamaño de las manchas de material",()->{p.scale=(p.scale+1)%3;c.save();});
  label(tip.isEmpty()?"Izq. elegir  /  Der. excluir  /  Repetir para quitar":tip,10,186,w-20,SOFT);
  button("Limpiar",10,204,62,false,true,"Quitar preferencias y exclusiones",()->{p.use.clear();p.ban.clear();p.strict=false;c.save();});
  label("+"+p.use.size()+" elegidos   -"+p.ban.size()+" excluidos",80,209,w-157,WHITE);
  button("Listo",w-70,204,60,true,true,"Volver a Ajustes",()->paletteOpen=false);
 }
 void settings(){
  if(paletteOpen){paletteScreen();return;}
  hits.clear();tip="";
  rect(x,y,w,228,BG);rect(x,y,w,2,MINT);
  label("§lOBRA    §r/    Ajustes de diseño",12,13,w-50,MINT);
  button("X",w-30,8,20,false,true,"Volver",()->settings=false);
  String[] notes={"Esfuerzo del modelo: bajo, medio o alto",
    "Densidad de texturas, relieves y ornamentos","Máximo total. Los planos grandes pueden causar pausas.",
    "Nivelar requiere Todo seguro. Ignorar no salta protecciones.",
    "Parcial conserva lo omitido. Completa rehace desde cero.",
    "Automática envía la vista del juego al modelo si no pegás foto.",
    "Envía vistas del plano al modelo en una consulta extra.",
    "Auto elige por pedido. Libre evita el acabado automático.",
    "Verde captura · Oro diseño · Azul A · Rosa B"};
  for(int row=0;row<8;row++){
   final int i=row;
   int top=30+row*20;
   label(c.labels[i],12,top+5,91,SOFT);
   if(i==7){
    button("<",103,top,22,false,true,notes[i],()->{c.selected[7]=(c.selected[7]+8)%9;c.save();});
    button("Bloques",w-104,top,68,false,true,"Elegir o excluir materiales por color",()->paletteOpen=true);
    button(c.choices[7][c.selected[7]],127,top,w-233,true,true,notes[i],()->{c.selected[7]=(c.selected[7]+1)%9;c.save();});
    button(">",w-34,top,22,false,true,notes[i],()->{c.selected[7]=(c.selected[7]+1)%9;c.save();});
    continue;
   }
   int n=c.choices[i].length,bw=(w-112)/n;
   for(int col=0;col<n;col++){
    final int j=col;
    String title=c.choices[i][j];
    if(i==2&&j>=2)title=(Integer.parseInt(title)/1024)+"k";
    button(title,103+col*bw,top,bw-2,c.selected[i]==j,true,i==2?c.choices[i][j]+" posiciones máximas":notes[i],()->{
     c.selected[i]=j;c.save();
    });
   }
  }
  label(tip.isEmpty()?"Pasá el cursor para ver la función de cada opción":tip,12,192,w-22,SOFT);
  label(c.selected[5]==0?"Vista automática desactivada":"Se enviará la vista al diseñar",12,211,w-80,c.selected[5]==0?SOFT:GOLD);
  button("Listo",w-64,205,52,true,true,"Volver al taller",()->settings=false);
 }
 void models(){
  hits.clear();rect(x,y,w,228,0xec101820);label("MODELO  /  CODEX O CLAUDE",12,12,w-48,MINT);
  button("X",w-30,8,20,false,true,"Volver",()->choosing=false);
  String[] names=c.account.models;
  int total=names.length+1;
  if(page*8>=total)page=0;
  for(int i=0;i<8&&i+page*8<total;i++){
   int n=i+page*8;String name=n==0?"":names[n-1];
   button(n==0?"Automático":name,12,32+i*20,w-24,name.equals(c.model),true,"",()->{c.model=name;c.save();choosing=false;});
  }
  button("<",12,201,26,false,page>0,"",()->page--);
  label(names.length==0?"Conectá ChatGPT o Claude":(page+1)+" / "+((total+7)/8),44,206,w-87,SOFT);
  button(">",w-38,201,26,false,(page+1)*8<total,"",()->page++);
 }
 protected void func_73864_a(int mx,int my,int which){
  if(project&&sheet!=null&&lens.press(mx,my,which))return;
  if(paletteOpen&&which==1){for(Hit h:bans)if(h.in(mx,my)){h.action.run();return;}return;}
  if(canvas(mx,my,which,true))return;
  if(which!=0)return;mouseX=mx;mouseY=my;
  for(Hit h:hits)if(h.in(mx,my)){h.action.run();return;}
  if(positioning){
   dx=mx-c.hud.left(field_146294_l);dy=my-c.hud.top(field_146295_m);
   drag=dx>=0&&dy>=0&&dx<HudPosition.W&&dy<HudPosition.H;return;
  }
  if(tab==0&&c.site.ring==null&&!project&&!choosing&&!settings){
   entry.func_146192_a(mx,my,which);
   if(mx>=x+59&&mx<x+w-10&&my>=y+147&&my<y+165)entry.func_146195_b(true);
  }
 }
 protected void func_73869_a(char ch,int code){
  if(project&&sheet!=null&&lens.key(code))return;
  if(positioning){
   if(code==1)finishMove(false);
   else if(code==28)finishMove(true);
   else c.hud.move(c.hud.left(field_146294_l)+(code==203?-1:code==205?1:0),c.hud.top(field_146295_m)+(code==200?-1:code==208?1:0),field_146294_l,field_146295_m);
   return;
  }
  if(code==1){if(paletteOpen)paletteOpen=false;else if(map)map=false;else if(project)release();else if(settings)settings=false;else if(choosing)choosing=false;else close();return;}
  if(map||tab!=0||c.site.ring!=null||project||choosing||settings)return;
  if(code==28||code==156){submit();return;}
  if(func_175279_e(code)){paste(true);return;}
  entry.func_146201_a(ch,code);c.text=entry.func_146179_b();
 }
}
