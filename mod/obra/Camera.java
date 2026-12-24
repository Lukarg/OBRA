package obra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A point of view that flies through blocks while the player stays still. It exists only here: the server never hears of it. */
final class Camera extends Entity {
 private final Minecraft mc;
 private Vec3d speed=Vec3d.field_186680_a;
 private Camera(Minecraft mc,World w){super(w);this.mc=mc;field_70145_X=true;func_70105_a(0,0);}
 protected void func_70088_a(){}
 protected void func_70037_a(NBTTagCompound tag){}
 protected void func_70014_b(NBTTagCompound tag){}
 @Override public float func_70047_e(){return 0;}

 static Camera start(Minecraft mc){
  Camera c=new Camera(mc,mc.field_71441_e);Vec3d eye=mc.field_71439_g.func_174824_e(1);
  c.func_70107_b(eye.field_72450_a,eye.field_72448_b,eye.field_72449_c);c.settle();c.turn();
  // With no input the player hovers or stands where it was.
  mc.field_71439_g.field_71158_b=new MovementInput();
  mc.func_175607_a(c);return c;
 }
 void stop(){
  if(mc.field_71439_g==null)return;
  mc.field_71439_g.field_71158_b=new MovementInputFromOptions(mc.field_71474_y);
  if(mc.func_175606_aa()==this)mc.func_175607_a(mc.field_71439_g);
 }
 /** Death, another dimension, a spectated mob or leaving the world end the flight. */
 boolean lost(){return mc.field_71439_g==null||mc.field_71441_e!=field_70170_p||mc.func_175606_aa()!=this||!mc.field_71439_g.func_70089_S();}
 private void settle(){
  field_70169_q=field_70142_S=field_70165_t;field_70167_r=field_70137_T=field_70163_u;field_70166_s=field_70136_U=field_70161_v;
 }
 /** The mouse keeps turning the player, so every tool aims the same way with or without the camera. */
 void turn(){
  field_70177_z=mc.field_71439_g.field_70177_z;field_70125_A=mc.field_71439_g.field_70125_A;
  field_70126_B=mc.field_71439_g.field_70126_B;field_70127_C=mc.field_71439_g.field_70127_C;
 }
 private static int axis(KeyBinding more,KeyBinding less){return (more.func_151470_d()?1:0)-(less.func_151470_d()?1:0);}
 void fly(){
  settle();turn();
  boolean free=mc.field_71462_r==null;
  int ahead=free?axis(mc.field_71474_y.field_74351_w,mc.field_71474_y.field_74368_y):0,side=free?axis(mc.field_71474_y.field_74370_x,mc.field_71474_y.field_74366_z):0,
    up=free?axis(mc.field_71474_y.field_74314_A,mc.field_71474_y.field_74311_E):0;
  Vec3d go=step(field_70177_z,ahead,side,up).func_186678_a(mc.field_71474_y.field_151444_V.func_151470_d()?2.4:.8);
  speed=speed.func_186678_a(.6).func_178787_e(go.func_186678_a(.4));
  // Past the loaded chunks there is nothing to see.
  double reach=mc.field_71474_y.field_151451_c*16;
  func_70107_b(near(field_70165_t+speed.field_72450_a,mc.field_71439_g.field_70165_t,reach),
    Math.max(-16,Math.min(320,field_70163_u+speed.field_72448_b)),near(field_70161_v+speed.field_72449_c,mc.field_71439_g.field_70161_v,reach));
 }
 static double near(double v,double center,double reach){return Math.max(center-reach,Math.min(center+reach,v));}
 /** Same speed in every direction, also in diagonal. Yaw 0 looks to +Z. */
 static Vec3d step(float yaw,int ahead,int side,int up){
  double a=Math.toRadians(yaw),s=Math.sin(a),c=Math.cos(a);
  return new Vec3d(side*c-ahead*s,up,ahead*c+side*s).func_72432_b();
 }
}
