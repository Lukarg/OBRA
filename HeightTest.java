package obra;
import java.nio.file.*;
class HeightTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("altura");
  Engine e=new Engine(new Safety.Fake(),root,root,0,new int[]{-256,0,-256,255,255,255});
  check(e.beginCapture("a",new int[]{0,0,0},31,9));
  while(!e.capture.step(4000000)){}
  e.publish(e.capture.target);
  check(e.s.yaw==31&&e.s.pitch==9&&"0:0".equals(Engine.observed(e.s,"0,255,0")));
  e.run("b",new int[]{1,255,1},0,0);
  check(Engine.bounds(e.s)[1]==0&&Engine.bounds(e.s)[4]==255);
  e.run("a",new int[]{0,255,0},0,0);
  e.run("b",new int[]{1,0,1},0,0);
  check(Engine.bounds(e.s)[1]==0&&Engine.bounds(e.s)[4]==255);
  e.run("a",new int[]{0,64,0},0,0);
  e.run("b",new int[]{1,64,1},0,0);
  check("0:0".equals(Engine.observed(e.s,"1,255,1")));
  root=Files.createTempDirectory("zona");
  e=new Engine(new Safety.Fake(),root,root,-1,new int[]{-32,5,-32,32,127,32});
  e.run("a",new int[]{0,5,0},0,0);e.run("b",new int[]{1,127,1},0,0);
  check(Engine.observed(e.s,"1,128,1")==null&&Engine.bounds(e.s)[4]==127);
  System.out.println("PASS una marca, A y B a igual altura, Y=0 a 255 en ambos sentidos y zona Nether");
 }
}
