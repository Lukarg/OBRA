package obra;

import java.util.*;
import net.minecraft.client.gui.Gui;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import static obra.Theme.*;

/** One viewport for the entire editor. Tools stay docked while the world remains visible. */
final class Studio extends Panel {
 static final int DOCK=0,SEARCH=1,WHEEL=2,INSPECT=3,AUTHORIZE=4;
 static final String[] NAMES={"Formas","Líneas","Pintar","Terreno","Piezas","Guardados","IA","Bosque"};
 static final String[] HEADINGS={"Selección","Piezas y formas","Terreno","Vaciar perímetro","Paleta de bloques","Cuenta y modelo","Ajustes"};
 static final int BAR=20,RAIL=23;
 static final String[][] WHEEL_ICONS={BLOCKS,
  {"......###","......#.#",".....####","....#....","...#.....","####.....","#.#......","###......"},
  PENCIL,HILL,HOUSE,FOLDER,
  {"....#....","....#....","...#.#...","..#...#..","##.....##","..#...#..","...#.#...","....#....","....#...."},
  {"....#....","...###...","..#####..","...###...","..#####..",".#######.","....#....","....#...."}};
 final StudioCanvas canvas3d=new StudioCanvas();
 int mode,hot=-1,slider,prevX,trackX,trackW,backMode;
 boolean turning;
 String query="";
 Runnable firstMatch;
 Studio(Client client,int view){
  super(client);mode=view;
  if(mode==DOCK){tab=BUILD;if(c.showDig||c.site.ring!=null){mode=INSPECT;tab=c.showDig?DIG:BUILD;}}
 }
 public void func_73866_w_(){super.func_73866_w_();entry.func_146195_b(mode==DOCK||tab==BUILD);}
 public void func_146281_b(){canvas3d.release();super.func_146281_b();}
 void open(int section){
  finishNumber(true);if(project)release();
  if(c.hidePanels){c.hidePanels=false;c.save();}
  mode=INSPECT;super.open(section);
 }
 void home(){
  finishNumber(true);release();mode=DOCK;tab=BUILD;c.showDig=false;guard="";entry.func_146195_b(true);
 }
 void submit(){
  super.submit();
  if(c.busy()&&mode==INSPECT)home();
 }
 void select(int k){
  home();
  if(k==6)return;
  if(k==2||k==7){t.brush=k==2?5:7;equip();return;}
  if(k==3){open(LAND);return;}
  t.mode=k==4?0:k==5?3:1;
  if(k==1)t.shape=6;
  else if(k==0&&t.shape>=6)t.shape=0;
  open(PIECES);
 }
 void equip(){
  if(c.busy()||c.site.partial){c.note("Esperá a que termine la operación");return;}
  Hold b=Hold.brush(t.brush,t.radius,t.power,material().key);
  b.mirror=t.mirror;b.center=t.center;c.take(b);
 }
 public void func_73876_c(){
  super.func_73876_c();
  if(mode==WHEEL&&!c.recent.func_151470_d()&&!down(c.recent.func_151463_i())&&!down(c.radial.func_151463_i())){
   if(hot<0)close();else select(hot);
  }
 }
 static boolean down(int code){return code<0&&code>=-100?Mouse.isButtonDown(code+100):code>0&&code<256&&Keyboard.isKeyDown(code);}
 void overlay(int view){backMode=mode;mode=view;query="";firstMatch=null;}
 void hide(){c.hidePanels=!c.hidePanels;c.save();if(c.hidePanels)entry.func_146195_b(true);else if(mode==INSPECT)entry.func_146195_b(tab==BUILD);}
 protected void func_73869_a(char ch,int code){
  if(numberKey(ch,code))return;
  if(positioning){super.func_73869_a(ch,code);return;}
  if(code==1){
   if(tab==OPTIONS&&colorsOpen){colorsOpen=false;return;}
   if(mode==SEARCH||mode==AUTHORIZE)mode=backMode;
   else if(project)release();
   else if(mode==INSPECT&&!c.hidePanels)home();
   else close();
   return;
  }
  if(mode==WHEEL||mode==AUTHORIZE)return;
  if(mode==SEARCH){
   if(code==14&&!query.isEmpty())query=query.substring(0,query.length()-1);
   else if(code==28||code==156){
    if(firstMatch!=null)firstMatch.run();else if(!query.isEmpty())fromSearch();
   }else if(ch>=32&&ch!=127&&query.length()<120)query+=ch;
   return;
  }
  if(code==Keyboard.KEY_K&&func_146271_m()){overlay(SEARCH);return;}
  if(code==15){hide();return;}
  super.func_73869_a(ch,code);
 }
 protected void func_73864_a(int a,int b,int k){
  finishNumber(true);mouseX=a;mouseY=b;
  if(mode==SEARCH||mode==AUTHORIZE||mode==WHEEL){if(k==0)press(hits,a,b);return;}
  if(positioning||project){super.func_73864_a(a,b,k);return;}
  if(mode==INSPECT&&!c.hidePanels){
   if(a>=x&&b>=y&&tab!=BUILD)entry.func_146195_b(false);
   super.func_73864_a(a,b,k);return;
  }
  if(k==0)press(hits,a,b);
 }
 protected void func_146273_a(int a,int b,int k,long time){
  if(picking>0)pick(a,b);
  else if(turning){canvas3d.yaw+=(a-prevX)*2;prevX=a;}
  else if(slider!=0)adjust(a);
  else super.func_146273_a(a,b,k,time);
 }
 protected void func_146286_b(int a,int b,int k){turning=false;slider=0;if(picking!=0)c.save();picking=0;super.func_146286_b(a,b,k);}
 void adjust(int mx){
  double f=Math.max(0,Math.min(1,(mx-trackX)/(double)trackW));
  if(slider==1)t.radius=1+(int)Math.round(23*f);else t.power=1+(int)Math.round(9*f);
 }
 void track(int n,int at,int top,int width,String title,int value,int max){
  label(title,at,top,width-24,SOFT);label(""+value,at+width-17,top,18,TEXT);
  rect(at,top+13,width,2,LINE);int pos=(value-1)*width/(max-1);
  rect(at,top+13,pos,2,ACCENT);rect(at+pos-2,top+11,5,6,TEXT);
  area(hits,title,at-2,top+8,width+4,11,()->{slider=n;trackX=at;trackW=width;adjust(mouseX);});
  wheel(at,top,width,19,d->{if(n==1)t.radius=Math.max(1,Math.min(24,t.radius+d));else t.power=Math.max(1,Math.min(10,t.power+d));});
 }
 void bare(String title,String text,int at,int width,boolean live,String help,Runnable action){
  Hit hit=area(live?hits:null,title,at,0,width,BAR,action);
  boolean hover=hit.in(mouseX,mouseY);
  if(hover){tip=help;if(live)rect(at,0,width,BAR,CARD);}
  label(text,at+(width-wide(text))/2,6,width-2,live?hover?TEXT:SOFT:FAINT);
 }
 void top(int sw){
  boolean free=!c.busy();
  rect(0,0,sw,BAR,SIDE);rect(0,BAR-1,sw,1,LINE);
  label("§lOBRA",6,6,35,TEXT);
  bare("Archivo","Archivo",40,46,true,"Abrir diseños guardados",()->select(5));
  bare("Editar","Editar",86,42,true,"Piezas y formas",()->open(PIECES));
  bare("Sitio","Selección",128,59,true,"Marcas, área y reemplazo",()->open(BUILD));
  bare("Ver","Ver",187,28,true,"Ocultar o mostrar paneles · Tab",this::hide);
  if(sw>=380)bare("Buscar","Buscar",217,46,true,"Buscar · Ctrl + K",()->overlay(SEARCH));
  if(sw>=395&&free&&c.site.anchor!=null&&!c.site.partial&&c.review==null&&photo==null&&!c.text.trim().isEmpty()&&
     BuildPermit.box(c.site,WallPrompt.match(c.site,c.text))!=null)
   bare("Auto","Auto",sw-107,40,true,"Autorizar solo este pedido",()->overlay(AUTHORIZE));
  bare("Deshacer","<",sw-66,21,free&&c.site.canUndo,"Deshacer · Z",()->c.send("deshacer"));
  bare("Rehacer",">",sw-45,21,free&&c.site.canRedo,"Rehacer · Y",()->c.send("rehacer"));
  bare("Cerrar","x",sw-23,23,true,"Cerrar el editor",this::close);
 }
 void rail(int sh){
  rect(0,BAR,RAIL,sh-BAR,SIDE);rect(RAIL-1,BAR,1,sh-BAR,LINE);
  int[] order={BUILD,PIECES,LAND,DIG,MATERIALS,ACCOUNT,OPTIONS};
  for(int j=0;j<order.length;j++){
   final int k=order[j];int at=j<5?24+22*j:sh-46+(j-5)*22;
   boolean on=!project&&(mode==INSPECT?k==tab:k==LAND);
   Hit h=area(hits,TITLES[k],2,at,18,19,()->open(k));
   boolean hover=h.in(mouseX,mouseY);
   if(hover)tip=HEADINGS[k];
   if(on||hover)rect(2,at,18,19,on?ACCENT:CARD);
   icon(ICONS[k],7,at+5,on?INK:hover?TEXT:SOFT);
  }
  rect(4,136,14,1,LINE);
  Hit find=area(hits,"Buscar herramienta",2,141,18,18,()->overlay(SEARCH));
  if(find.in(mouseX,mouseY)){rect(2,141,18,18,CARD);tip="Buscar · Ctrl + K";}
  icon(SEARCH_ICON,7,146,SOFT);
  Hit files=area(hits,"Guardados",2,163,18,18,()->select(5));
  if(files.in(mouseX,mouseY)){rect(2,163,18,18,CARD);tip="Guardados";}
  icon(FOLDER,7,168,SOFT);
 }
 void mini(int at,int sh,int width){
  boolean free=!c.busy();int a=at+9,n=width-18;
  rect(at,BAR,width,sh-BAR,BG);rect(at,BAR,1,sh-BAR,LINE);
  int cap=key("Pinceles",1+at,21,width-1,20,PLAIN,true,"Elegir herramienta",()->open(LAND));
  label("§l"+Hold.BRUSHES[t.brush],a,27,n-12,cap);label(">",at+width-15,27,8,SOFT);
  track(1,a,48,n,"Radio",t.radius,24);track(2,a,70,n,"Fuerza",t.power,10);
  button("Espejo · "+new String[]{"No","E-O","N-S","Ambos"}[t.mirror],a,92,n,true,"Simetría desde tu posición",()->{t.mirror=(t.mirror+1)%4;t.center=c.feet();if(t.center==null)t.mirror=0;});
  rect(at+1,116,width-1,1,LINE);
  label("§lPaleta",a,123,n-18,TEXT);icon(SEARCH_ICON,a+n-10,122,SOFT);
  Hit choose=area(hits,"Abrir paleta",at+1,118,width-1,16,()->open(MATERIALS));
  if(choose.in(mouseX,mouseY))tip="Preferir o excluir bloques";
  List<Palette.Entry> entries=new ArrayList<>(Palette.ALL);
  String[] picks={"1:5","4:0","98:0","5:0","5:5","155:0","45:0","24:0","95:3","159:14","168:1","47:0","89:0","170:0","251:0","1:3"};
  List<String> first=new ArrayList<>(c.palette.use);first.addAll(Arrays.asList(picks));
  entries.sort(Comparator.comparingInt(v->first.contains(v.key)?first.indexOf(v.key):999));
  int j=0,cols=Math.min(8,n/18),gap=(n-cols*18)/2;
  for(Palette.Entry v:entries){
   if(c.palette.ban.contains(v.key))continue;
   int px=a+gap+18*(j%cols),py=138+18*(j/cols);
   if(v.key.equals(material().key))rect(px-1,py-1,18,18,ACCENT);
   String name=Icons.draw(v,px,py);
   if(area(hits,name,px,py,17,17,()->t.picked=v.key).in(mouseX,mouseY))tip=name;
   if(++j==2*cols)break;
  }
  button("Tomar pincel",a,179,n,PLAIN,free,"Clic derecho en el mundo",this::equip);
  int shelf=204;
  if(c.review!=null&&sh>=311){
   rect(at+1,201,width-1,80,SIDE);canvas3d.model(c,a+n/2,248);
   label("Modelo · "+canvas3d.count,a,205,n,TEXT);
   if(area(hits,"Modelo",at+1,201,width-1,80,()->{turning=true;prevX=mouseX;}).in(mouseX,mouseY))tip="Arrastrá para girar la propuesta";
   shelf=286;
  }
  rect(at+1,shelf-2,width-1,1,LINE);label("§lGuardados",a,shelf+5,n-12,TEXT);icon(FOLDER,a+n-10,shelf+4,SOFT);
  area(hits,"Archivos guardados",at+1,shelf,width-1,17,()->select(5));
  int py=shelf+19;
  for(String file:c.shelf()){
   if(py+18>sh-3)break;
   button(file,a,py,n,free,file,()->c.place(file));py+=19;
  }
 }
 void inspector(int width,int sh,boolean compact){
  w=width;x=field_146294_l-w;y=BAR;left=10;inner=w-20;
  rect(x,y,w,sh-y,BG);rect(x,y,1,sh-y,LINE);
  rect(x+1,y,w-1,22,SIDE);rect(x,y+21,w,1,LINE);
  icon(ICONS[tab],x+10,y+6,ACCENT);label("§l"+HEADINGS[tab],25,6,inner-42,TEXT);
  Hit fold=area(hits,"Plegar",w-22,1,20,19,this::home);
  boolean hover=fold.in(mouseX,mouseY);if(hover)tip="Volver a las herramientas · Esc";
  icon(CLOSE,x+w-16,y+7,hover?TEXT:FAINT);
  switch(tab){
   case BUILD:selection(compact);break;
   case PIECES:pieces();break;
   case LAND:land();break;
   case DIG:dig();break;
   case MATERIALS:materials();break;
   case ACCOUNT:account();break;
   case OPTIONS:options();break;
  }
  int bottom=sh-y;
  if(bottom>249){
   rect(x+left,y+216,inner,1,LINE);
   label(place(c.site.dim),left,224,inner/2,SOFT);
   label(Engine.blocks(c.site.count),left+inner/2,224,inner/2,FAINT);
   if(bottom>283&&tab!=ACCOUNT&&c.account.bars.length>0){
    for(int i=0;i<Math.min(2,c.account.bars.length);i++)meter(field_146289_q,c.account.bars[i],x+left+i*(inner/2+3),y+244,inner/2-4);
   }
  }
  if(bottom>=220&&(compact||!tip.isEmpty()))label(tip.isEmpty()?c.status():tip,left,bottom-11,inner,tip.isEmpty()?FAINT:SOFT);
 }
 void selection(boolean compact){
  boolean free=!c.busy(),has=c.site.a!=null;
  if(c.site.ring!=null){
   label("Quedó abierta una pared por tramos.",left,34,inner,TEXT);
   label("Lo construido se conserva.",left,48,inner,SOFT);
   if(!c.site.partial)button("Cerrarla",left,66,inner,MAIN,free,"Volver a la selección normal",()->c.send("salir"));
   if(compact&&c.site.partial)primary(left,180,inner);
   return;
  }
  int half=(inner-4)/2,far=left+half+4;
  point(guard.equals("a")?"?":"A",POINT_A,left,28,half,c.site.a,free,"Marcar el centro u origen",this::markA);
  point("B",POINT_B,far,28,inner-half-4,c.site.b,free&&has,"Marcar el extremo opuesto",()->c.send("b"));
  label(!has?"Mirá un bloque y marcá A":c.site.area==null?place(c.site.dim):"Área "+Bounds.size(c.site.area),left,55,inner-91,SOFT);
  button("Releer",left+inner-82,50,82,free&&has,"Actualizar la captura",()->c.send("capturar"));
  boolean wall=c.site.wall||c.site.excavated||WallPrompt.match(c.site,c.text);
  boolean all=wall?!c.site.wallAir:"todo".equals(c.site.mode);
  label("Reemplazar",left,78,65,SOFT);
  choice(new String[]{"Solo aire","Todo"},left+66,73,inner-66,all?1:0,free&&has,
   "Todo respeta bloques protegidos y excepciones del pedido",i->c.send(i==0?"aire":"todo"));
  if(compact){
   prompt(99,52);
   int third=(inner-8)/3;
   button(photo==null?"Foto":"Quitar foto",left,155,third,!reading,"Pegar una foto · Ctrl + V",this::photoButton);
   secondary(left+third+4,155,third);
   button("Paleta",left+2*third+8,155,inner-2*third-8,true,"Elegir bloques",()->open(MATERIALS));
   primary(left,185,inner);
  }else{
   lineLabel(wall?"Interior y paredes":"Diseño",101);
   label(wall?"El piso se mide en el hueco.":"A fija el origen. B es opcional.",left,123,inner,SOFT);
   label(wall?"El centro es el punto de partida.":"La mira señala el lugar de trabajo.",left,136,inner,SOFT);
   button("Paleta",left,155,inner,true,"Materiales y textura",()->open(MATERIALS));
   secondary(left,180,inner);
  }
 }
 void lineLabel(String s,int at){
  rect(x+left,y+at,inner,1,LINE);label("§l"+s,left,at+7,inner,TEXT);
 }
 void photoButton(){if(photo==null)paste(false);else remove();}
 void secondary(int at,int top,int width){
  boolean free=!c.busy();
  if(c.review!=null&&c.preview!=null)button("Ver plano",at,top,width,free,"Vista en grande",this::project);
  else if(c.review!=null||c.site.canReview)button("Revisar",at,top,width,free,"Abrir la última propuesta",()->c.send("ver"));
  else button("Retomar",at,top,width,free&&c.site.a!=null&&!reading,"Continuar el último diseño",()->{c.resumeDesign(photo==null?null:photo.png);remove();});
 }
 void primary(int at,int top,int width){
  if(c.site.partial){
   button("Recuperar",at,top,width,MAIN,!c.busy(),"Revertir la aplicación interrumpida",()->c.send("recuperar"));return;
  }
  if(c.editing()){
   button(c.paused?"Seguir":"Pausar",at,top,width,true,"Controlar el pegado",()->c.control(c.paused?"retomar":"pausar"));return;
  }
  if(c.running){button("Pausar",at,top,width,true,"Pausar el diseño",c::pauseDesign);return;}
  boolean confirm=c.review!=null,needA=c.site.a==null,active=confirm||needA||photo!=null||!c.text.trim().isEmpty();
  String title=c.busy()?"Leyendo":confirm?"Confirmar":needA?"Marcar A":"Diseñar";
  button(title,at,top,width,MAIN,!c.busy()&&!reading&&active,confirm?"Colocar el plano":needA?"Elegir el bloque que mirás":"Pedir el diseño · Enter",()->{
   if(confirm){release();c.send("confirmar");}else if(needA)markA();else submit();
  });
 }
 void promptBar(int start,int end,int sh){
  int width=end-start,action=64;
  int top=sh-38;
  boolean wide=width>=315,stack=width<258;
  int space=stack?width-6:width-action-32;
  if(!c.text.isEmpty()&&wide(c.text)>space-(photo==null?12:64))top-=33;
  else if(photo!=null)top-=11;
  if(stack)top-=20;
  int height=sh-top-7;
  if(c.site.a!=null||!tip.isEmpty()||c.busy()||c.review!=null||!c.info.isEmpty()){
   rect(start,top-19,width,16,(SIDE&0xffffff)|0xea000000);
   int note=width-10;
   if(c.editing()){
    note-=75;
    button(guard.equals("cancel")?"¿Detener?":"Cancelar",end-70,top-21,70,RISK,!"recuperar".equals(c.op),"Revertir lo colocado",()->protect("cancel","Pulsá otra vez para cancelar",()->c.control("cancelar")));
    bar(start,top-5,width-72,c.percent,ACCENT);
   }else if((c.site.canReview||c.review!=null)&&(mode!=INSPECT||tab!=BUILD||c.hidePanels)){
    note-=68;secondary(end-65,top-21,65);
   }
   label(tip.isEmpty()?c.status():tip,start+5,top-15,note,c.review!=null?POINT_A:SOFT);
  }
  if(wide&&mode==DOCK&&!c.hidePanels&&c.review==null&&!c.busy()&&c.site.a!=null){
   point("A",POINT_A,start,top-43,115,c.site.a,true,"Marcar A",this::markA);
   point("B",POINT_B,start+118,top-43,115,c.site.b,c.site.a!=null,"Marcar B",()->c.send("b"));
  }
  rect(start,top,width,height,BG);rect(start+1,top+1,width-2,height-2,SIDE);
  int row=stack?top+height-20:top+(height-18)/2;
  button(stack?(photo==null?"+ Foto":"Quitar foto"):photo==null?"+":"x",start+3,row,stack?68:19,!reading,"Foto · Ctrl + V",this::photoButton);
  left=start+(stack?3:25);inner=space;
  prompt(top+2,height-(stack?24:4));
  primary(end-action-3,row,action);
 }
 void plan(int sw,int sh){
  int start=RAIL+7,end=sw-7,avail=end-start;
  rect(start,BAR+6,avail,sh-BAR-12,BG);
  label("§lVista del plano",start+9,33,109,TEXT);
  label(lens.level==0?"Rueda para acercar":"Arrastrá · Derecho vuelve",start+118,33,avail-125,SOFT);
  int dw=Math.min(1000,Math.min(avail-14,(sh-97)*1000/520));
  lens.place(start+(avail-dw)/2,47+(sh-97-dw*520/1000)/2,dw);
  wheel(lens.left,lens.top,dw,lens.height,d->lens.zoom(mouseX,mouseY,d,false));
  c.mc.func_110434_K().func_110577_a(sheet);
  net.minecraft.client.renderer.GlStateManager.func_179131_c(1,1,1,1);
  Gui.func_152125_a(lens.left,lens.top,lens.u,lens.v,lens.w(),lens.h(),lens.width,lens.height,1000,520);
  label(c.analysis.isEmpty()?c.status():c.analysis,start+8,sh-45,avail-16,TEXT);
  button("Volver",start+8,sh-30,74,true,"Ver en el mundo",this::release);
  primary(end-108,sh-30,100);
 }
 void consent(int sw,int sh){
  boolean wall=WallPrompt.match(c.site,c.text),inside=wall&&WallPrompt.inside(c.text);
  int[] b=BuildPermit.box(c.site,wall,c.text);
  if(b==null){mode=backMode;return;}
  int a=(sw-288)/2,y0=(sh-134)/2;
  rect(a,y0,288,134,BG);rect(a,y0,288,2,ACCENT);
  label("§lConstruir automáticamente",a+9,y0+9,270,TEXT);
  label("Solo este pedido · "+place(c.site.dim),a+9,y0+25,270,SOFT);
  label("X "+b[0]+" a "+b[3]+"   Z "+b[2]+" a "+b[5],a+9,y0+39,270,TEXT);
  label("Y "+b[1]+" a "+b[4]+(inside?" · Interior del perímetro":wall?" · Pared de hasta 4 bloques":" · Construcción"),a+9,y0+53,270,TEXT);
  boolean air=WallPrompt.air(c.text)||(wall?c.site.wallAir:!"todo".equals(c.site.mode));
  label(air?"Solo aire":wall&&(!inside||WallPrompt.grade(c.text)||WallPrompt.combined(c.text))?"Incluye hasta 16 bloques de ladera":"Reemplazar dentro del área",a+9,y0+67,270,POINT_A);
  label("Coloca bloques reales · Z deshace el pedido",a+9,y0+83,270,SOFT);
  button("Volver",a+8,y0+107,92,true,"",()->mode=backMode);
  button("Habilitar y construir",a+105,y0+107,175,MAIN,!c.busy(),"",()->{
   String text=c.text.trim();
   BuildPermit once=new BuildPermit(c,text);
   mode=backMode;c.ask(text);
   if(c.wantScreen||c.pending!=null&&("wallScan".equals(c.op)||"disenar".equals(c.op)))c.permit=once;
  });
 }
 void fromSearch(){home();c.text=query;entry.func_146180_a(query);}
 void search(int sw,int sh){
  int a=(sw-268)/2,b=(sh-190)/2;
  rect(a,b,268,190,BG);well(a+6,b+6,256,23,ACCENT);
  icon(SEARCH_ICON,a+13,b+13,SOFT);
  label(query.isEmpty()?"Buscar o pedir a la IA":query+"_",a+30,b+14,224,TEXT);
  firstMatch=null;int top=b+35;
  List<String> all=new ArrayList<>(Arrays.asList(NAMES));all.addAll(Arrays.asList(Hold.BRUSHES));
  int sections=all.size();all.addAll(Arrays.asList(TITLES));int shelf=all.size();all.addAll(c.shelf());
  for(int i=0;i<all.size()&&top+18<=b+166;i++){
   String name=all.get(i);if(!WallStudio.plain(name).contains(WallStudio.plain(query)))continue;
   final int k=i;
   Runnable action=()->{
    if(k<NAMES.length)select(k);
    else if(k<sections){t.brush=k-NAMES.length;home();equip();}
    else if(k<shelf)open(k-sections);
    else{home();c.place(name);}
   };
   if(firstMatch==null)firstMatch=action;
   button(name,a+6,top,256,true,"",action);top+=19;
  }
  button("Pedir a la IA",a+6,b+167,256,MAIN,true,"",this::fromSearch);
 }
 void wheelMenu(int sw,int sh){
  int cx=sw/2,cy=sh/2;
  double theta=Math.atan2(mouseY-cy,mouseX-cx)+Math.PI/2;
  hot=Math.hypot(mouseX-cx,mouseY-cy)<25?-1:Math.floorMod((int)Math.round(theta*4/Math.PI),8);
  StudioCanvas.wheel(cx,cy,hot);
  for(int i=0;i<8;i++){
   double angle=i*Math.PI/4;
   int a=cx+(int)(78*Math.sin(angle)),b=cy-(int)(78*Math.cos(angle));
   int size=wide(NAMES[i])+14;

   icon(WHEEL_ICONS[i],a-4,b-11,i==hot?INK:SOFT);
   label(NAMES[i],a-size/2+7,b+2,size,i==hot?INK:TEXT);
  }
  String hint=hot<0?"Elegí":NAMES[hot];
  rect(cx-32,cy-12,64,25,SIDE);
  label(hint,cx-wide(hint)/2,cy-8,64,TEXT);
  String help=hot<0?"Apuntá":"Soltá";
  label(help,cx-wide(help)/2,cy+2,64,SOFT);
 }
 public void func_73863_a(int mx,int my,float dt){
  clear();mouseX=mx;mouseY=my;x=y=0;w=field_146294_l;
  int sw=w,sh=field_146295_m;
  if(c.now()>guardEnd)guard="";
  if(positioning){arrange();return;}
  if(mode==AUTHORIZE){consent(sw,sh);return;}
  if(mode==WHEEL){wheelMenu(sw,sh);return;}
  if(mode==SEARCH){search(sw,sh);return;}
  if(project&&(c.review==null||c.preview==null||!c.preview.equals(c.shown)))release();
  if(tab==BUILD&&!c.busy()&&c.review!=null&&c.preview!=null&&!c.preview.equals(c.shown))project();
  top(sw);
  if(!c.hidePanels||project)rail(sh);
  if(project){plan(sw,sh);return;}
  boolean full=mode==INSPECT&&!c.hidePanels;
  int width=c.hidePanels?0:full?Math.min(sw-RAIL-2,Math.max(274,Math.min(318,sw*2/5))):
    Math.max(116,Math.min(165,sw/4));
  int start=c.hidePanels?6:RAIL+6,end=sw-width-6;
  boolean compact=full&&end-start<169;
  if(!full&&!c.hidePanels)mini(sw-width,sh,width);
  if(!compact)promptBar(start,end,sh);
  if(full)inspector(compact?sw-RAIL:width,sh,compact);
 }
}
