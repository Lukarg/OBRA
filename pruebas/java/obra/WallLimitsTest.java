package obra;
import java.util.*;
import java.nio.file.*;
import static obra.Engine.check;
import static obra.WallBlocks.*;
public class WallLimitsTest {
 static WallRecipe recipe(){WallRecipe r=new WallRecipe();r.style=new WallStyle();return r;}
 static void fails(Runnable act){
  try{act.run();throw new AssertionError("Se admitió un estado inválido");}
  catch(IllegalArgumentException ok){}
 }
 static void full()throws Exception{
  WallPath p=WallLab.synthetic(512,1,255,false);
  WallRecipe r=recipe();r.ban=new String[]{"1:5","98:0","155:0"};
  WallDesign d=new WallDesign(p,r,null,0);
  check(d.upper==255&&d.changed>500000,"Altura truncada");
  check(!d.states.contains(16+5)&&!d.states.contains(98*16)&&!d.states.contains(155*16),"Exclusiones");
  check(d.out.cells[p.a.at(0,0)]==null,"Se invadió el centro");
  Wire.Reply packet=new Wire.Reply();packet.value.review=Engine.uuid();packet.value.id=Engine.uuid();
  String encoded=WallView.of(d).encode();packet.value.ghost=encoded;
  List<Wire.Reply> frames=Wire.replies(packet);
  Wire.Download download=new Wire.Download();Wire.Data joined=null;
  for(Wire.Reply frame:frames)joined=download.accept(WallServerLab.round(frame));
  check(joined!=null&&joined.ghost.equals(encoded)&&WallView.decode(joined.ghost).top==255,"Vista truncada");
  Wire.Reply large=new Wire.Reply();large.value.id=Engine.uuid();large.value.review=Engine.uuid();
  String combined=encoded+encoded+encoded+encoded;large.value.ghost=combined;
  List<Wire.Reply> multi=Wire.replies(large);check(multi.size()>1,"Falta test multipartes");
  fails(()->new Wire.Download().accept(multi.get(1).value));
  Wire.Download rejoin=new Wire.Download();
  for(Wire.Reply page:multi)joined=rejoin.accept(WallServerLab.round(page));
  check(joined!=null&&combined.equals(joined.ghost),"Pérdida en vista de varias partes");
  System.out.println("PASS 512² hasta Y255, "+d.changed+" cambios, "+encoded.length()+" caracteres, "+frames.size()+" paquetes");
 }
 static void nether(){
  Engine.State s=WallLab.selection(80);s.dim=-1;WallArea a=WallArea.of(s);WallTerrain t=new WallTerrain(a);
  for(int i=0;i<a.n();i++){
   Arrays.fill(t.scratch,0);Arrays.fill(t.scratch,0,5,7*16);
   Arrays.fill(t.scratch,5,a.inside(i)?6:123,87*16);
   Arrays.fill(t.scratch,123,128,7*16);
   if(a.x(i)==a.left&&a.z(i)==0){t.scratch[84]=LOCKED;t.scratch[95]=7*16;t.scratch[50]=152*16;}
   t.set(i,t.scratch);
  }
  WallPath p=new WallPath(t,null,null);WallRecipe r=recipe();
  r.strict=true;r.use=new String[]{"1:5","44:0"};
  WallDesign d=new WallDesign(p,r,null,0);
  check(d.upper==122&&d.blocked==3&&d.states.size()==2,"Protección del Nether");
  d.out.visit((i,y,v)->check(y>=6&&y<=122&&a.inside(i)&&t.raw(i,y)==0,"Piso, techo o bloque protegido"));
  r.use=new String[]{"1:5"};fails(()->new WallDesign(p,r,null,0));
  r.use=new String[]{"44:0","1:5"};r.top=123;fails(()->new WallDesign(p,r,null,0));
  System.out.println("PASS Nether Y6–122, cofre, redstone, bedrock, paleta estricta y límite de techo");
 }
 static void styles()throws Exception{
  WallPath p=WallLab.synthetic(128,0,72,true);
  HashSet<Integer> signatures=new HashSet<>();
  for(Map.Entry<String,WallStyle> entry:Engine.G.fromJson(new String(Files.readAllBytes(Paths.get("build/styles.json")),"UTF-8"),StyleMap.class).entrySet()){
   WallRecipe r=recipe();r.style=entry.getValue();r.airOnly=true;
   WallDesign d=new WallDesign(p,r,null,0);int[] hash={0};
   d.out.visit((i,y,v)->{check(p.t.raw(i,y)==0,"Solo aire");hash[0]=hash[0]*31+v;});
   check(signatures.add(hash[0]),"Perfiles duplicados");
   java.awt.image.BufferedImage sheet=new WallSheet(WallView.of(d)).image;
   for(int x=672;x<990;x++)for(int y=304;y<310;y++)if(sheet.getRGB(x,y)!=0xff232b36)throw new AssertionError("Contorno invade la leyenda");
   javax.imageio.ImageIO.write(sheet,"png",new java.io.File("build/galeria/"+entry.getKey()+".png"));
  }
  check(signatures.size()==8,"Perfiles faltantes");
  System.out.println("PASS 8 perfiles distintos, solo aire y vistas");
 }
 static class StyleMap extends TreeMap<String,WallStyle>{}
 public static void main(String[] args)throws Exception{nether();styles();full();}
}
