import net.minecraft.server.MinecraftServer;
import java.io.File;
class Lab extends MinecraftServer {
 Lab(){super(new File("."),java.net.Proxy.NO_PROXY,rz.a(),null,null,null,null);}
 public boolean j(){return true;} public boolean m(){return true;}
 public ams n(){return ams.c;} public tz o(){return tz.a;}
 public boolean p(){return true;} public int q(){return 0;} public boolean r(){return true;}
 public boolean s(){return false;} public boolean aa(){return false;} public boolean af(){return false;}
 public boolean ai(){return false;} public String a(ams g,boolean b){return "";}
 public static void main(String[] args)throws Exception{
 ni.c(); Lab server=new Lab();
 boolean city=args.length>0&&args[0].equals("city");
 boolean tall=args.length>0&&args[0].equals("tall");
 boolean mural=args.length>0&&args[0].equals("mural");
 boolean walls=args.length>0&&args[0].equals("walls");
 boolean big=walls||mural||tall||city||args.length>0&&args[0].equals("large");
 boolean ring=args.length>0&&args[0].equals("ring");
 boolean dig=args.length>0&&args[0].startsWith("dig");int dim=dig&&args[0].equals("digNether")?-1:0;
 boolean wand=args.length>0&&args[0].equals("wand");
 if(args.length>0&&!big&&!ring&&!dig&&!wand){
  for(String v:java.nio.file.Files.readAllLines(java.nio.file.Paths.get(args[0]))){
   String[] m=v.split(":");int id=Integer.parseInt(m[0]),meta=Integer.parseInt(m[1]);
   aow block=aow.c(id);awt state=block.a(meta);
   if(aow.a(block)!=id||block.e(state)!=meta||block.a(meta)!=state)System.out.println("INVALID "+v);
  }
  System.out.println("PASS estados");System.exit(0);
 }
 server.a(new pl(server){});
 oo w=new oo(server,new bey(new File("."),"lab",true,rz.a()),new bfd(new amx(42,ams.c,false,false,amz.c),"lab"),dim,new rl());
 server.d=new oo[]{w}; w.b();
 for(int x=0;x<=24;x++)for(int z=0;z<=16;z++){
  int h=x<=5?5:x>=15?6:4;
  for(int y=4;y<=h;y++)w.a(new et(x,y,z),aow.c(h==4?9:1).a(0),2);
 }
 obra.Engine.Grid grid=new obra.Engine.Grid(){
  public String read(int x,int y,int z){
   et b=new et(x,y,z);if(!w.e(b))return "?";
   awt st=w.o(b);return aow.a(st.u())+":"+st.u().e(st)+(w.r(b)!=null?"!":"");
  }
  public boolean write(int x,int y,int z,int id,int m){
   return w.a(new et(x,y,z),aow.c(id).a(m),2);
  }
 };
 java.nio.file.Path box=new File("obra-box").toPath();
 if(walls){
  for(int x=0;x<96;x++)for(int z=0;z<80;z++){
   int height=(x>=16&&x<=79&&z>=16&&z<=63)?64:x>70&&z<20?102:95;
   w.a(new et(x,64,z),aow.c(1).a(0),2);
   for(int y=65;y<=height;y++)w.a(new et(x,y,z),aow.c(1).a(0),2);
  }
  grid.write(16,74,30,54,2);
  Class<?> cls=Class.forName("obra.WallScan");
  java.lang.reflect.Constructor<?> init=cls.getDeclaredConstructor();init.setAccessible(true);
  Object scanner=init.newInstance();
  java.lang.reflect.Method col=cls.getDeclaredMethod("column",axw.class,int.class,int.class,int.class,int.class,int[].class);
  java.lang.reflect.Method code=cls.getDeclaredMethod("code",awt.class);
  col.setAccessible(true);code.setAccessible(true);
  obra.Engine.Grid fast=new obra.Engine.Grid(){
   public String read(int x,int y,int z){return grid.read(x,y,z);}
   public boolean write(int x,int y,int z,int id,int m){return grid.write(x,y,z,id,m);}
   public int packed(int x,int y,int z){
    try{return (Integer)code.invoke(scanner,w.o(new et(x,y,z)));}
    catch(Exception f){throw new AssertionError(f);}
   }
   public void column(int x,int z,int lo,int hi,int[] out){
    try{col.invoke(scanner,w.a(x>>4,z>>4),x,z,lo,hi,out);}
    catch(Exception f){throw new AssertionError(f);}
   }
  };
  int[] ys=new int[256];fast.column(16,30,0,255,ys);
  if(ys[64]!=16||ys[74]>=0||ys[80]!=0||fast.packed(16,74,30)>=0)throw new AssertionError("Captura de cofre");
  System.out.println("PASS WallScan SRG · Chunk real, piedra, aire y cofre protegido");
  obra.WallServerLab.run(fast);System.exit(0);
 }
 if(wand){
  grid.write(8,10,8,1,0);grid.write(10,10,8,54,2);
  obra.WandLab.run(grid,(start,end,point)->{
   bhc hit=w.a(new bhe(start[0],start[1],start[2]),new bhe(end[0],end[1],end[2]));
   return hit!=null&&new et(point[0],point[1],point[2]).equals(hit.a());
  });System.exit(0);
 }
 if(dig){
  for(int y:new int[]{0,5,6,10,122,123,127,128})grid.write(8,y,8,y==10?54:y==0||y==127?7:y==6?5:1,y==6||y==10?2:0);
  grid.write(6,9,6,1,0);((tv)w.r(new et(8,10,8))).a(0,new aip(ain.c(264),11));
  if(!w.a(new acl(w,8.5,11,8.5,new aip(ain.c(264),4))))throw new AssertionError("item");
  obra.DigLab.run(grid,w,dim);System.exit(0);
 }
 if(ring){
  for(int x=-10;x<=9;x++)for(int z=-10;z<=9;z++){
   double dist=Math.hypot(x*16+8,z*16+8);
   if(dist>134&&dist<164)w.a(new et(x*16,119,z*16),aow.c(1).a(0),2);
  }
  obra.RingLab.run(grid);System.exit(0);
 }
 if(big){
  int width=city?256:64,depth=city?256:32;
  for(int x=0;x<width;x++)for(int z=0;z<depth;z++)w.a(new et(x,64,z),aow.c(1).a(0),2);
  if(mural){
   for(int x=0;x<width;x++)for(int z=0;z<depth;z++){
    if(x<3||x>60||z<3||z>28||x<20&&z<12)
     for(int y=65;y<80+x/8;y++)grid.write(x,y,z,1,0);
   }
   grid.write(3,69,20,54,2);
  }
  obra.Engine large=new obra.Engine(grid,java.nio.file.Files.createTempDirectory("big"),box,0,new int[]{0,64,0,width-1,tall?255:96,depth-1});
  large.run("a",new int[]{0,64,0},0,0);
  large.run("b",new int[]{width-1,tall?255:64,depth-1},0,0);
  System.out.println("READY large "+server.G());
  java.util.Scanner commands=new java.util.Scanner(System.in);
  while(commands.hasNextLine()){
   String cmd=commands.nextLine();if(cmd.equals("fin"))break;
   System.out.println(large.run(cmd,null,0,0));
  }
  System.exit(0);
 }
 obra.Engine e=new obra.Engine(grid,java.nio.file.Files.createTempDirectory("test"),box,0,new int[]{0,1,0,24,20,16});
 System.out.println(server.G()+" "+e.run("a",new int[]{5,5,8},-90,30));
 System.out.println(e.run("b",new int[]{15,6,8},-90,30));
 java.util.Scanner input=new java.util.Scanner(System.in);
 String base=snapshot(grid),first=null;
 while(input.hasNextLine()){
  String cmd=input.nextLine();
  if(cmd.equals("fin"))break;
  if(cmd.equals("check1")){if(!snapshot(grid).equals(first))throw new AssertionError();System.out.println("PASS revision 1");continue;}
  if(cmd.equals("check0")){if(!snapshot(grid).equals(base))throw new AssertionError();System.out.println("PASS terrain");continue;}
  try{System.out.println(e.run(cmd,null,0,0));}catch(Exception ex){System.out.println(ex);continue;}
  if(first==null&&cmd.equals("confirmar"))first=snapshot(grid);
  System.out.println("center edge y=7..12");
  for(int i=7;i<=12;i++)System.out.println(i+" "+grid.read(10,i,9));
 }
 System.exit(0);
 }
 static String snapshot(obra.Engine.Grid g){
  StringBuilder b=new StringBuilder();
  for(int x=0;x<=24;x++)for(int z=0;z<=16;z++)for(int y=1;y<=20;y++)b.append(g.read(x,y,z)).append(";");
  return b.toString();
 }
}
