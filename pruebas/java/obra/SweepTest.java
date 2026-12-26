package obra;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static obra.Engine.*;
class SweepTest implements Sweep.Access,Grid {
 final AtomicInteger calls=new AtomicInteger();
 final Set<Thread> hands=Collections.synchronizedSet(new HashSet<>());
 final Thread main=Thread.currentThread();
 int entered,left,lit,ends,fail=-1;
 public String read(int x,int y,int z){return "0:0";}
 public boolean write(int x,int y,int z,int id,int meta){throw new AssertionError();}
 public void enter(Sweep.Part p,Sweep s){
  if(entered++==fail)throw new IllegalArgumentException("sin terreno");
  check(p.chunk==null&&main==Thread.currentThread(),"entrada");p.chunk=new AtomicInteger();
 }
 public int clear(Sweep.Part p,Sweep s){
  hands.add(Thread.currentThread());
  check(((AtomicInteger)p.chunk).incrementAndGet()==1,"dos veces el mismo chunk");
  int n=0;for(int z=0;z<16;z++)for(int x=0;x<16;x++){
   check(p.has(x,z)==s.d.contains(p.cx*16+x-s.x0,p.cz*16+z-s.z0),"máscara");if(p.has(x,z))n+=s.high-s.low+1;
  }
  calls.addAndGet(n);return n;
 }
 public int leave(Sweep.Part p,Sweep s){
  check(main==Thread.currentThread(),"salida");p.chunk=null;left++;return 1;
 }
 public void light(Sweep.Part p,Sweep s,Sweep.Open open){
  check(s.index==s.parts.size()&&left==s.index&&main==Thread.currentThread(),"luz antes de tiempo");lit++;
  for(int z=0;z<16;z++)for(int x=0;x<16;x++)check(open.at(p.cx*16+x,p.cz*16+z)==p.has(x,z),"contorno");
 }
 public void finish(){ends++;}
 Engine e;DigSpec d;
 Sweep sweep(int dim,int kind,int n,boolean bottom,boolean roof)throws Exception{
  d=new DigSpec();d.kind=kind;d.w=n;d.h=n;d.bottom=bottom;d.roof=roof;
  check(d.start()==(bottom?0:6),"Límite de excavación");
  if(kind==5){d.bits().set(0);d.bits().set(128*128-1);d.bits().set(8096,8200);d.commit();}
  Path root=Files.createTempDirectory("sweep");
  e=new Engine(this,root,root,dim,new int[]{-1024,0,-1024,1024,255,1024});
  e.run("a",new int[]{-160,5,292},0,0);
  return new Sweep(e,this,d,dim,e.s.token,Excavation.consent(d));
 }
 void run(int dim,int kind,int n,boolean bottom,boolean roof)throws Exception{
  Sweep s=sweep(dim,kind,n,bottom,roof);
  try{new Sweep(e,this,d,dim,e.s.token,"wrong");throw new AssertionError();}catch(IllegalArgumentException expected){}
  s.paused=true;check(!s.step(1)&&calls.get()==0,"pausa");s.paused=false;
  int prev=0;
  while(!s.step(1000)){check(prev<=s.percent()&&s.percent()<100,"avance");prev=s.percent();}
  int columns=0;for(int j=0;j<n;j++)for(int i=0;i<n;i++)if(d.contains(i,j))columns++;
  check(calls.get()==columns*(d.end(dim)-d.start()+1)&&s.percent()==100&&s.removed==calls.get(),"conteo");
  check(left==s.parts.size()&&lit==left&&s.entities==left&&ends==1,"cierre");
  System.out.println("PASS "+DigSpec.NAMES[kind]+" "+n+" dim "+dim+" · "+left+" chunks · "+calls+" posiciones una sola vez · "+hands.size()+" hilos");
 }
 /** Cancel, a lost player or an error in the middle: what is open gets its light and the rest is not touched. */
 void broken()throws Exception{
  Sweep s=sweep(0,1,512,false,false);s.step(1);int open=s.index;
  check(open>0&&open<1024,"tanda");s.stop();while(!s.step(1)){}
  check(left==open&&lit==open&&ends==1&&s.removed==calls.get()&&calls.get()>0,"cancelar");
  SweepTest t=new SweepTest();Sweep q=t.sweep(0,1,512,false,false);q.step(1);t.fail=t.entered+0;open=q.index;
  try{q.step(1);throw new AssertionError();}catch(IllegalArgumentException expected){}
  q.close();check(q.parts.size()==open&&t.lit==open&&t.left==open&&t.ends==1,"error");
  System.out.println("PASS cancelar y error a mitad de camino");
 }
 public static void main(String[] args)throws Exception{
  for(int kind=0;kind<6;kind++)new SweepTest().run(kind%2==0?0:-1,kind,kind==0?300:512,kind==1||kind==4,kind==1||kind==5);
  new SweepTest().run(0,1,512,true,false);new SweepTest().broken();
 }
}
