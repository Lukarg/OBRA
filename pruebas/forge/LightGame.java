package obra;
import java.nio.file.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.chunk.Chunk;
import static obra.Engine.check;

/** The same hole twice: one block at a time as the game does it, and by chunks. Blocks, height and light have to match. */
final class LightGame {
 static final int LEFT=2048,RIGHT=4096,REACH=80,SIDE=53,MARGIN=20;
 final WorldServer w;
 LightGame(WorldServer world){w=world;}
 void set(int x,int y,int z,int id,int meta){w.func_180501_a(new BlockPos(x,y,z),Block.func_149729_e(id).func_176203_a(meta),2);}
 void land(int o){
  for(int cx=(o-REACH)>>4;cx<=(o+REACH)>>4;cx++)for(int cz=-REACH>>4;cz<=REACH>>4;cz++)w.func_72964_e(cx,cz);
  Random r=new Random(5);
  for(int x=-34;x<=34;x++)for(int z=-34;z<=34;z++){
   int top=58+(int)(6*Math.sin(x*.17)+5*Math.cos(z*.23));
   for(int y=1;y<=top;y++)set(o+x,y,z,y==top?2:y>top-3?3:1,0);
  }
  // Caves through the wall and under the floor, pools and lamps on both sides of the edge.
  for(int i=0;i<14;i++){
   double t=i*Math.PI/7;int x=(int)(25*Math.cos(t)),z=(int)(25*Math.sin(t)),y=8+r.nextInt(38);
   for(int a=-5;a<=5;a++)for(int b=-3;b<=3;b++)for(int c=-5;c<=5;c++)if(a*a+3*b*b+c*c<=25)set(o+x+a,y+b,z+c,0,0);
   int[] glow={11,89,50,91,124,10,169};set(o+x+(i%3)-1,y-1,z+(i%2),glow[i%7],i%7==2?5:0);
  }
  for(int x=-10;x<=10;x++)for(int z=-4;z<=4;z++)for(int y=2;y<=5;y++)set(o+x,y,z,0,0);
  for(int i=0;i<60;i++)set(o+r.nextInt(60)-30,20+r.nextInt(30),r.nextInt(60)-30,new int[]{89,18,20,9,30,79}[r.nextInt(6)],0);
  set(o+3,30,3,54,2);set(o+26,70,0,17,0);for(int a=-3;a<=3;a++)for(int c=-3;c<=3;c++)set(o+26+a,71,c,18,0);
 }
 int[] sample(int o){
  int n=2*(SIDE/2+MARGIN)+1,i=0;int[] out=new int[n*n*(257)];
  for(int x=-n/2;x<=n/2;x++)for(int z=-n/2;z<=n/2;z++){
   Chunk c=w.func_72964_e((o+x)>>4,z>>4);
   out[i++]=c.func_177445_q()[(z&15)<<4|(o+x)&15]*1000+w.func_175725_q(new BlockPos(o+x,0,z)).func_177956_o();
   for(int y=0;y<256;y++){
    BlockPos p=new BlockPos(o+x,y,z);
    int state=Block.func_176210_f(w.func_180495_p(p));
    // The game marks leaves up to four blocks away. Here the ones that touch the cut, and they pass it on.
    if((state&4095)==18)state&=~(8<<12);
    out[i++]=state<<8|w.func_175642_b(EnumSkyBlock.SKY,p)<<4|w.func_175642_b(EnumSkyBlock.BLOCK,p);
   }
  }
  return out;
 }
 /** The light that a cell should have according to what it emits and the cells around it. */
 int wrong(int o){
  int bad=0,n=SIDE/2+MARGIN;
  for(int x=-n;x<=n;x++)for(int z=-n;z<=n;z++)for(int y=1;y<255;y++){
   BlockPos p=new BlockPos(o+x,y,z);net.minecraft.block.state.IBlockState s=w.func_180495_p(p);
   int through=Math.max(1,s.func_185891_c()),glow=s.func_185906_d(),max=0;
   if(s.func_185891_c()>=15&&glow>0)through=1;
   for(net.minecraft.util.EnumFacing f:net.minecraft.util.EnumFacing.values())max=Math.max(max,w.func_175642_b(EnumSkyBlock.BLOCK,p.func_177972_a(f))-through);
   if(w.func_175642_b(EnumSkyBlock.BLOCK,p)!=Math.max(glow,max)&&bad++<12)System.out.println("  mal x="+x+" z="+z+" y="+y+" id "+Block.func_176210_f(s)+" luz "+w.func_175642_b(EnumSkyBlock.BLOCK,p)+" debe "+Math.max(glow,max)+" altura "+w.func_72964_e((o+x)>>4,z>>4).func_177445_q()[(z&15)<<4|(o+x)&15]);
  }
  return bad;
 }
 Sweep sweep(int o,DigSpec d)throws Exception{
  Path root=Files.createTempDirectory(Paths.get("."),"luz");
  Engine e=new Engine(new Engine.Grid(){
   public String read(int x,int y,int z){return "0:0";}
   public boolean write(int x,int y,int z,int id,int m){throw new AssertionError();}
  },root,root,0,new int[]{-9000,0,-9000,9000,255,9000});
  e.run("a",new int[]{o,64,0},0,0);
  return new Sweep(e,new WorldDig(w),d,0,e.s.token,Excavation.consent(d));
 }
 void run(int kind,boolean bottom)throws Exception{
  DigSpec d=new DigSpec();d.kind=kind;d.w=d.h=SIDE;d.bottom=bottom;
  land(LEFT);land(RIGHT);
  int[] a=sample(LEFT),b=sample(RIGHT);check(Arrays.equals(a,b),"Los dos terrenos no eran iguales");
  long start=System.nanoTime();int removed=0;
  for(int x=0;x<SIDE;x++)for(int z=0;z<SIDE;z++)if(d.contains(x,z))for(int y=d.start();y<256;y++){
   BlockPos p=new BlockPos(LEFT-SIDE/2+x,y,z-SIDE/2);
   int id=Block.func_149682_b(w.func_180495_p(p).func_177230_c());if(id==0||id==7&&!bottom)continue;
   w.func_175713_t(p);w.func_180501_a(p,Block.func_149729_e(0).func_176203_a(0),18);removed++;
  }
  long middle=System.nanoTime();Sweep s=sweep(RIGHT,d);while(!s.step(20000000L)){}
  long end=System.nanoTime();
  check(s.removed==removed,"Conteo "+s.removed+" de "+removed);
  System.out.println("PASS vaciar "+removed+" bloques · uno por uno "+(middle-start)/1000000+" ms · por chunks "+(end-middle)/1000000+" ms");
  // The game settles the light of caves on the next ticks of each chunk.
  for(int o:new int[]{LEFT,RIGHT})for(int turn=0;turn<3;turn++)
   for(int cx=(o-48)>>4;cx<=(o+48)>>4;cx++)for(int cz=-3;cz<=3;cz++)w.func_72964_e(cx,cz).func_150804_b(false);
  a=sample(LEFT);b=sample(RIGHT);
  int n=2*(SIDE/2+MARGIN)+1,bad=0;String first="";
  for(int i=0;i<a.length;i++)if(a[i]!=b[i]){
   if(bad++<6)first+="\n  x="+(i/257/n-n/2)+" z="+(i/257%n-n/2)+" y="+(i%257-1)+" juego="+Integer.toHexString(a[i])+" chunks="+Integer.toHexString(b[i]);
  }
  check(bad==0,"Difieren "+bad+" de "+a.length+" · incoherentes juego "+wrong(LEFT)+" chunks "+wrong(RIGHT)+first);
  check(kind>1||(Block.func_176210_f(w.func_180495_p(new BlockPos(RIGHT+27,71,0)))>>12&8)!=0,"Hojas sin tronco");
  System.out.println("PASS "+DigSpec.NAMES[kind]+(bottom?" hasta el vacío":"")+" · bloques, altura, lluvia, luz del cielo y luz de bloques iguales en "+a.length+" valores");
 }
}
