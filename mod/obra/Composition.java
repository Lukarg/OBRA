package obra;

import static obra.WallFacade.*;

/** One coordinate frame per bay. Signed U permits asymmetric equipment and
 * overlapping tiers. Layers are always filled from the intact backing wall. */
final class Composition {
 final WallStyle s;
 final double x,u;
 final int module,h,phase;
 final boolean landmark;
 Composition(WallStyle style,int m,double coord,int height,boolean corner){
  s=style;x=coord;u=Math.abs(x);module=m;h=height;
  phase=Math.floorMod(m+style.seed,style.period);
  landmark=corner||phase==0;
 }
 int row(int y){
  double v=y*100./(h-1);
  int d=1,r=STONE;
  switch(s.art){
   case "orbital":{
    // Alternating reactor wells, ribbed service ducts and continuous transit rails.
    double side=(phase%2==0?x:-x);
    double mid=landmark?54:38+phase%4*9;
    if(v<9||v>92){r=SKIRT;d=2;}
    if(landmark){
     double radius=Math.hypot(x,(v-mid)*.047);
     if(radius<.88){d=2;r=SKIRT;}
     if(Math.abs(radius-.71)<.095||radius<.23){d=4;r=radius<.23?ACCENT:LIGHT;}
     if(u<.17&&Math.abs(v-mid)>17){d=3;r=TRIM;}
    }else{
     double line=mid+Math.max(-9,Math.min(9,side*24));
     if(Math.abs(v-line)<5){d=3;r=Math.abs(v-line)<1.7?ACCENT:RIB;}
     if(side<-.45&&v>11&&v<mid-16){d=2;r=(y%4<2)?LIGHT:SKIRT;}
     if(side>.42&&side<.70&&v>mid+14&&v<90){d=3;r=TRIM;}
    }
    if(v<12||v>88){if((int)v%4<2){r=TRIM;d=3;}}
    if(!s.rib.equals("none")&&u>.89&&v>14&&v<86){r=RIB;d=3;}
    break;
   }
   case "cathedral":{
    double top=landmark?96:76+phase%3*6;
    double arch=top-29*Math.pow(u,1.25);
    if(v<14){r=SKIRT;d=v<7?4:2;}
    else if(v<arch){r=SKIRT;
     double lancet=Math.abs((u-.32)/.265);
     if(lancet<1&&v<top-26-12*lancet){r=lancet>.72?TRIM:ACCENT;d=2;}
     if(Math.abs(x)<.09&&v<top-25){d=3;r=RIB;}
     double rose=Math.hypot(x*2.35,(v-top+17)*.125);
     if(rose<1){d=3;r=rose>.7||Math.abs(x)<.07||Math.abs(v-top+17)<1.3?LIGHT:ACCENT;}
    }
    if(Math.abs(v-arch)<3){d=3;r=TRIM;}
    if(!s.rib.equals("none")&&u>.89-.22*Math.max(0,1-v/80)){d=v<58?4:3;r=RIB;}
    if(Math.abs(v-14)<1.5||v>97){d=4;r=TRIM;}
    break;
   }
   case "pagoda":{
    int tiers=landmark?3:2;
    double level=(v-13)*tiers/83.;
    double f=level-Math.floor(level);
    if(v<13){r=SKIRT;d=v<6?3:2;}
    else{
     double roof=.69+.26*Math.pow(u,3);
     if(u<.63&&f<.6){d=2;r=y%4==0||Math.abs(x*5-Math.rint(x*5))<.13?RIB:LIGHT;}
     if(!s.rib.equals("none")&&(Math.abs(u-.7)<.12||landmark&&u<.08)){d=3;r=RIB;}
     if(f<.11||f>.49&&f<.59){d=3;r=TRIM;}
     if(Math.abs(f-roof)<.12){d=4;r=f<roof-.04?ACCENT:SKIRT;}
    }
    if(v>=96){d=3;r=TRIM;}
    break;
   }
  }
  // [every,offset,x0,y0,x1,y1,depth,role,stroke] in percentages.
  // Stroke 0 fills a box. Other values give the radius of a line.
  for(int[] a:s.strokes){
   if(Math.floorMod(module-1,a[0])!=a[1])continue;
   double dx=x*100-a[2],dy=v-a[3],sx=a[4]-a[2],sy=a[5]-a[3];
   if(a[8]==0){
    if(dx*(dx-sx)>0||dy*(dy-sy)>0)continue;
   }else{
    double t=Math.max(0,Math.min(1,(dx*sx+dy*sy)/Math.max(1,sx*sx+sy*sy)));
    dx-=t*sx;dy-=t*sy;if(dx*dx+dy*dy>a[8]*a[8])continue;
   }
   d=a[6];r=a[7];
  }
  return Math.min(s.depth,d)<<4|r;
 }
}
