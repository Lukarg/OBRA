package obra;
import java.nio.file.*;
import java.util.*;
import static obra.Engine.*;
class SweepTest implements Sweep.Access,Grid {
 int cx,cz,calls,dim,entered;
 DigSpec d;
 BitSet seen=new BitSet();
 public String read(int x,int y,int z){return "0:0";}
 public boolean write(int x,int y,int z,int id,int meta){throw new AssertionError();}
 public void enter(int x,int z){cx=x;cz=z;}
 public void leave(){entered++;}
 public boolean clear(int x,int y,int z,boolean rock){
  if(x>>4!=cx||z>>4!=cz||y<d.start()||y>d.end(dim)||rock!=(dim==-1&&y>=123?d.roof:d.bottom))throw new AssertionError();
  if(y==d.start()){
   int i=x+160+d.w/2,j=z-292+d.h/2,k=i+j*d.w;
   if(!d.contains(i,j)||seen.get(k))throw new AssertionError();
   seen.set(k);
  }
  calls++;return true;
 }
 public int clean(int x,int z,int x0,int z0,int dim,DigSpec spec){return 0;}
 void run(int dimension,int kind,int n,boolean bottom,boolean roof)throws Exception{
  dim=dimension;d=new DigSpec();d.kind=kind;d.w=n;d.h=n;d.bottom=bottom;d.roof=roof;
  check(d.start()==(bottom?0:6),"Límite de excavación");
  if(kind==5){d.bits().set(0);d.bits().set(128*128-1);d.bits().set(8096,8200);d.commit();}
  Path root=Files.createTempDirectory("sweep");
  Engine e=new Engine(this,root,root,dim,new int[]{-1024,0,-1024,1024,255,1024});
  e.run("a",new int[]{-160,5,292},0,0);
  String token=e.s.token;
  try{new Sweep(e,this,d,dim,token,"wrong");throw new AssertionError();}catch(IllegalArgumentException expected){}
  Sweep s=new Sweep(e,this,d,dim,token,Excavation.consent(d));
  s.paused=true;check(!s.step(1)&&calls==0,"pausa");s.paused=false;
  int prev=0;
  while(!s.step(6000000)){check(prev<=s.percent()&&s.percent()<100,"avance");prev=s.percent();}
  for(int j=0;j<n;j++)for(int i=0;i<n;i++)check(seen.get(j*n+i)==d.contains(i,j),"máscara");
  check(calls==seen.cardinality()*(d.end(dim)-d.start()+1)&&s.percent()==100&&s.removed==calls,"conteo");
  try{new Sweep(e,this,d,dim,token,Excavation.consent(d));throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("PASS "+DigSpec.NAMES[kind]+" "+n+" dim "+dim+" · "+entered+" chunks · "+calls+" posiciones una sola vez");
 }
 public static void main(String[] args)throws Exception{
  for(int kind=0;kind<6;kind++)new SweepTest().run(kind%2==0?0:-1,kind,kind==0?300:512,kind==1||kind==4,kind==1||kind==5);
  new SweepTest().run(0,1,512,true,false);
 }
}
