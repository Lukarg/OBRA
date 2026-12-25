package obra;

import java.util.*;
import org.lwjgl.input.Keyboard;
import static obra.Theme.*;

/** Full viewport chooser. The old tool dialogs retain their own input handling. */
final class Studio extends Panel {
 static final int DOCK=0,SEARCH=1,WHEEL=2,DIALOG=3,AUTHORIZE=4;
 static final String[] NAMES={"Formas","Líneas","Pintar","Terreno","Piezas","Guardados","IA","Bosque"};
 final StudioCanvas canvas3d=new StudioCanvas();
 boolean turning;
 int prevX;
 public void func_146281_b(){canvas3d.release();super.func_146281_b();}
 int mode,hot=-1,slider;
 String query="";
 Runnable firstMatch;
 Studio(Client client,int view){super(client);mode=view;tab=BUILD;if(c.showDig||c.site.ring!=null){mode=DIALOG;tab=c.showDig?DIG:BUILD;}}
 void dialog(int section){
  mode=DIALOG;x=(field_146294_l-w)/2;y=(field_146295_m-H)/2;
  left=(w<380?24:86)+10;inner=w-left-10;open(section);
 }
 void select(int k){
  mode=DOCK;
  if(k==6)return;
  if(k==2||k==7){t.brush=k==2?5:7;equip();return;}
  if(k==3){dialog(LAND);return;}
  t.mode=k==4?0:k==5?3:1;
  if(k==1)t.shape=6;
  dialog(PIECES);
 }
 void equip(){
  if(c.busy()||c.site.partial){c.note("Esperá a que termine la operación");return;}
  Hold b=Hold.brush(t.brush,t.radius,t.power,material().key);
  b.mirror=t.mirror;b.center=t.center;c.take(b);
 }
 public void func_73876_c(){
  super.func_73876_c();
  if(mode==WHEEL&&!c.recent.func_151470_d()&&!down(c.recent.func_151463_i())){
   if(hot<0)close();else select(hot);
  }
 }
 static boolean down(int code){return code>0&&code<256&&Keyboard.isKeyDown(code);}
 protected void func_73869_a(char ch,int code){
  if(mode==DIALOG){
   if(code==1&&!project&&!positioning){open(BUILD);mode=DOCK;return;}
   super.func_73869_a(ch,code);return;
  }
  if(code==1){if(mode==SEARCH||mode==AUTHORIZE)mode=DOCK;else close();return;}
  if(mode==WHEEL||mode==AUTHORIZE)return;
  if(code==Keyboard.KEY_K&&func_146271_m()){mode=SEARCH;return;}
  if(mode==SEARCH){
   if(code==14&&!query.isEmpty())query=query.substring(0,query.length()-1);
   else if(code==28||code==156){
    if(firstMatch!=null)firstMatch.run();
    else if(!query.isEmpty()){c.text=query;entry.func_146180_a(query);mode=DOCK;}
   }else if(ch>=32&&ch!=127&&query.length()<120)query+=ch;
   return;
  }
  if(code==15){hide();return;}
  super.func_73869_a(ch,code);
 }
 void hide(){c.hidePanels=!c.hidePanels;c.save();}
 protected void func_73864_a(int a,int b,int k){
  if(mode==DIALOG){super.func_73864_a(a,b,k);return;}
  mouseX=a;mouseY=b;
  if(k==0)press(hits,a,b);
 }
 protected void func_146273_a(int a,int b,int k,long time){
  if(mode==DIALOG)super.func_146273_a(a,b,k,time);
  else if(turning){canvas3d.yaw+=(a-prevX)*2;prevX=a;}
  else if(slider!=0)adjust(a);
 }
 protected void func_146286_b(int a,int b,int k){turning=false;slider=0;super.func_146286_b(a,b,k);}
 void adjust(int mx){
  double f=Math.max(0,Math.min(1,(mx-field_146294_l+122)/112.));
  if(slider==1)t.radius=1+(int)Math.round(23*f);else t.power=1+(int)Math.round(9*f);
 }
 void track(int n,int at,int top,String title,int value,int max){
  label(title,at,top,82,SOFT);label(""+value,at+96,top,19,TEXT);
  rect(at,top+13,112,2,LINE);int pos=(value-1)*112/(max-1);
  rect(at,top+13,pos,2,ACCENT);rect(at+pos-2,top+11,5,6,TEXT);
  area(hits,title,at-2,top+8,116,11,()->{slider=n;adjust(mouseX);});
 }
 void dock(int sw,int sh){
  boolean free=!c.busy();
  rect(0,0,sw,19,BG);label("§lOBRA",6,6,35,TEXT);
  String[] menus={"Archivo","Editar","Selección","Ver"};
  for(int i=0;i<4;i++){final int k=i;
   button(menus[i],41+52*i+(i==3?7:0),0,i==2?58:51,true,"",()->{if(k==0)select(5);if(k==1)dialog(PIECES);if(k==2)dialog(BUILD);if(k==3)hide();});
  }
  button("<",sw-63,0,20,free&&c.site.canUndo,"Deshacer",()->c.send("deshacer"));
  button(">",sw-42,0,20,free&&c.site.canRedo,"Rehacer",()->c.send("rehacer"));
  button("x",sw-21,0,21,true,"Cerrar",this::close);
  int end=sw;
  if(sw>=410&&free&&c.site.anchor!=null&&!c.site.partial&&c.review==null&&photo==null&&!c.text.trim().isEmpty()&&
     BuildPermit.box(c.site,WallPrompt.match(c.site,c.text))!=null)
   button("Auto",sw-109,0,43,true,"Habilitar solo este pedido",()->mode=AUTHORIZE);
  if(!c.hidePanels&&sw>=410){
   end=sw-132;rect(end,19,132,sh-19,BG);rect(0,19,22,sh-19,SIDE);
   for(int i=0;i<7;i++){final int k=i;int top=22+i*21;
    int col=key(TITLES[i],1,top,20,20,i==LAND?MAIN:PLAIN,true,TITLES[i],()->dialog(k));icon(ICONS[i],7,top+5,col);
   }
   button("?",1,171,20,true,"Buscar · Ctrl + K",()->mode=SEARCH);
   int a=end+10;
   button(Hold.BRUSHES[t.brush]+"  >",a,24,112,true,"Elegir pincel",()->dialog(LAND));
   track(1,a,48,"Radio",t.radius,24);track(2,a,70,"Fuerza",t.power,10);
   button("Espejo · "+new String[]{"No","E-O","N-S","Ambos"}[t.mirror],a,92,112,true,"",()->{t.mirror=(t.mirror+1)%4;t.center=c.feet();if(t.center==null)t.mirror=0;});
   button("Paleta   +",a,114,112,true,"Preferir o excluir bloques",()->dialog(MATERIALS));
   List<Palette.Entry> entries=new ArrayList<>(Palette.ALL);
   String[] picks={"1:5","4:0","98:0","5:0","5:5","155:0","45:0","24:0","95:3","159:14","168:1","47:0"};
   List<String> first=new ArrayList<>(c.palette.use);first.addAll(Arrays.asList(picks));
   entries.sort(Comparator.comparingInt(v->first.contains(v.key)?first.indexOf(v.key):999));
   int j=0;
   for(Palette.Entry v:entries){
    if(c.palette.ban.contains(v.key))continue;
    int px=a+19*(j%6),py=136+19*(j/6);
    if(v.key.equals(material().key))rect(px-1,py-1,18,18,ACCENT);
    String name=Icons.draw(v,px,py);
    if(area(hits,name,px,py,17,17,()->t.picked=v.key).in(mouseX,mouseY))tip=name;
    if(++j==12)break;
   }
   button("Tomar pincel",a,177,112,MAIN,free,"Clic derecho en el mundo",this::equip);
   int shelfTop=201;
   if(c.review!=null&&sh>=320){
    rect(a,201,112,78,SIDE);
    canvas3d.model(c,a+56,248);
    label("Modelo · "+canvas3d.count,a+4,205,104,TEXT);
    if(area(hits,"Modelo",a,201,112,78,()->{turning=true;prevX=mouseX;}).in(mouseX,mouseY))tip="Arrastrá para girar la propuesta";
    shelfTop=283;
   }
   button("Guardados  >",a,shelfTop,112,free,"",()->select(5));
   int py=shelfTop+23;for(String file:c.shelf()){if(py+20>sh)break;button(file,a,py,112,free,file,()->c.place(file));py+=20;}
  }
  int start=end==sw?6:28;
  rect(start,sh-74,end-start-5,69,0xee1b2028);
  label(tip.isEmpty()?c.status():tip,start+4,sh-70,end-start-13,TEXT);
  int ww=(end-start-12)/3;
  point("A",POINT_A,start+3,sh-58,ww-1,c.site.a,free,"Marcar A",this::markA);
  point("B",POINT_B,start+3+ww,sh-58,ww-1,c.site.b,free&&c.site.a!=null,"Marcar B",()->c.send("b"));
  button(c.review!=null?"Revisar":"Taller",start+3+2*ww,sh-58,ww,true,"Vista y terreno",()->dialog(BUILD));
  left=start+25;inner=end-left-71;
  button(photo==null?"+":"x",start+3,sh-33,20,!reading,"Foto",()->{if(photo==null)paste(false);else remove();});
  prompt(sh-37,30);
  boolean confirm=c.review!=null;
  button(c.busy()?"Estado":confirm?"Confirmar":"Diseñar",end-68,sh-33,59,MAIN,true,"",()->{
   if(c.busy()||c.site.partial||c.site.a==null)dialog(BUILD);else if(confirm)c.send("confirmar");else submit();
  });
 }
 void consent(int sw,int sh){
  boolean wall=WallPrompt.match(c.site,c.text);int[] b=BuildPermit.box(c.site,wall);
  if(b==null){mode=DOCK;return;}
  int a=(sw-284)/2,y0=(sh-134)/2;
  rect(a,y0,284,134,BG);
  label("§lConstruir automáticamente",a+9,y0+9,264,TEXT);
  label("Solo este pedido · Dimensión "+c.site.dim,a+9,y0+25,266,SOFT);
  label("X "+b[0]+" a "+b[3]+"   Z "+b[2]+" a "+b[5],a+9,y0+39,266,TEXT);
  label("Y "+b[1]+" a "+b[4]+(wall?" · Hasta 4 bloques hacia adentro":" · Construcción"),a+9,y0+53,266,TEXT);
  label(!wall?("todo".equals(c.site.mode)?"Reemplazar terreno permitido":"Solo aire y bloques propios"):c.site.wallAir?"Solo aire y bloques propios":"Ajustar ladera natural hasta 16 bloques",a+9,y0+67,266,POINT_A);
  label("Coloca bloques reales · Z deshace el pedido",a+9,y0+83,266,SOFT);
  button("Volver",a+8,y0+107,92,true,"",()->mode=DOCK);
  button("Habilitar y construir",a+105,y0+107,171,MAIN,!c.busy(),"",()->{
   String text=c.text.trim();
   BuildPermit once=new BuildPermit(c,text);
   mode=DOCK;c.ask(text);
   if(c.wantScreen||c.pending!=null&&("wallScan".equals(c.op)||"disenar".equals(c.op)))c.permit=once;
  });
 }
 void search(int sw,int sh){
  int a=(sw-264)/2,b=(sh-190)/2;
  rect(a,b,264,190,BG);well(a+6,b+6,252,22,ACCENT);
  label(query.isEmpty()?"Buscar herramienta o diseño...":query+"_",a+12,b+13,238,TEXT);
  firstMatch=null;int top=b+33;
  List<String> all=new ArrayList<>(Arrays.asList(NAMES));all.addAll(Arrays.asList(Hold.BRUSHES));all.addAll(c.shelf());
  for(int i=0;i<all.size()&&top+18<=b+167;i++){
   String name=all.get(i);if(!name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))continue;
   final int k=i;
   Runnable action=()->{if(k<8)select(k);else if(k<20){t.brush=k-8;mode=DOCK;equip();}else c.place(name);};
   if(firstMatch==null)firstMatch=action;
   button(name,a+6,top,252,true,"",action);top+=19;
  }
  button("Pedir a la IA",a+6,b+168,252,MAIN,true,"",()->{c.text=query;entry.func_146180_a(query);mode=DOCK;});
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

   label(NAMES[i],a-size/2+7,b-4,size,TEXT);
  }
  rect(cx-28,cy-9,56,18,SIDE);label("Soltá V",cx-19,cy-4,50,TEXT);
 }
 public void func_73863_a(int mx,int my,float dt){
  if(mode==DIALOG){super.func_73863_a(mx,my,dt);return;}
  clear();mouseX=mx;mouseY=my;x=y=0;
  if(mode==AUTHORIZE)consent(field_146294_l,field_146295_m);
  else if(mode==WHEEL)wheelMenu(field_146294_l,field_146295_m);
  else if(mode==SEARCH)search(field_146294_l,field_146295_m);
  else dock(field_146294_l,field_146295_m);
 }
}
