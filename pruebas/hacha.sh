#!/usr/bin/env bash
set -eo pipefail
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cat >"$tmp/MouseTest.java" <<'JAVA'
package obra;
class MouseEvent {
 int button;boolean down=true,canceled;
 MouseEvent(int n){button=n;}
 int getButton(){return button;}boolean isButtonstate(){return down;}
 void setCanceled(boolean b){canceled=b;}
}
class BlockPos{
 int func_177958_n(){return 8;}int func_177956_o(){return 10;}int func_177952_p(){return 8;}
}
class RayTraceResult{
 enum Type{BLOCK,MISS}
 Type field_72313_a=Type.BLOCK;
 BlockPos func_178782_a(){return new BlockPos();}
 RayTraceResult field_72307_f=this;
 double field_72450_a=8.5,field_72448_b=11,field_72449_c=8.5;
}
class MouseTest {
 static class Items{static Object field_151053_p=new Object();}
 boolean enabled,blocked,field_71415_G=true;
 Object field_71462_r,held=Items.field_151053_p;
 MouseTest mc=this,field_71439_g=this;
 MouseTest func_184614_ca(){return this;} Object func_77973_b(){return held;}
 RayTraceResult field_71476_x=new RayTraceResult();
 int field_71093_bK;
 String pending,op;
 Object camera;MouseTest site=this;int count;void send(String s){}
 int[] p1,p2,painted;String[] brush;String said="";int[] target(){return null;}void paintAt(int[] at){painted=at;}static String place(int[] p){return p[0]+" "+p[1]+" "+p[2];}
 Hold hold;boolean held(MouseEvent e){return false;}
 boolean busy(){return blocked;} void note(String msg){said=msg;}
 void send(String action,Object plan,Wand click){op=action;pending="sent";blocked=true;}
JAVA
sed -n '/^ boolean showDig,axe;/p;/^ Wand queuedB;/p' mod/obra/Workshop.java >>"$tmp/MouseTest.java"
sed -n '/^ void toggleAxe()/,/^ .. Commands typed/p' mod/obra/Client.java |sed '/@SubscribeEvent/d;/^ .. Commands typed/d;s/net.minecraft.init.Items/Items/g' >>"$tmp/MouseTest.java"
cat >>"$tmp/MouseTest.java" <<'JAVA'
 void check(int button,boolean down,boolean consume){
  MouseEvent m=new MouseEvent(button);m.down=down;mouse(m);
  if(m.canceled!=consume)throw new AssertionError("cancel");
 }
 public static void main(String[] args){
  MouseTest t=new MouseTest();
  t.check(0,true,false);t.toggleAxe();t.check(0,true,true);
  if(!"marcaA".equals(t.op))throw new AssertionError();
  t.check(1,true,true);
  if(t.queuedB==null||!"marcaB".equals(t.queuedB.op))throw new AssertionError();
  t.blocked=false;t.check(1,true,true);if(!"marcaB".equals(t.op))throw new AssertionError();
  if(t.p1[1]!=10||t.p2[2]!=8)throw new AssertionError("puntos");
  // With a work in progress the points move and nothing is sent.
  t.blocked=false;t.op=null;t.p1=null;t.count=5;t.check(0,true,true);if(t.p1==null||t.op!=null||!t.said.contains("sigue igual"))throw new AssertionError("obra activa");
  t.count=0;t.p2=null;t.brush=new String[1];t.check(1,true,true);if(t.painted==null||t.p2!=null||t.op!=null)throw new AssertionError("pincel");t.brush=null;
  t.check(0,false,false);t.check(2,true,false);t.field_71476_x=null;t.check(1,true,true);
  t.field_71462_r=t;t.check(0,true,false);t.field_71462_r=null;
  t.held=null;t.check(0,true,false);
  System.out.println("PASS controlador de ratón simulado, cancelación, B en espera, GUI y otras herramientas");
 }
}
JAVA
javac --release 8 -Xlint:-options -cp build -d "$tmp" "$tmp/MouseTest.java"
"$J" -cp "$tmp:build:$D" obra.MouseTest
timeout 45 bash pruebas/lab.sh wand |grep PASS
