package obra;

/** Profile in local (arc length, height, inset) coordinates. No absolute x/z repeats. */
final class WallFacade {
 static final int SKIRT=0,STONE=1,LIGHT=2,RIB=3,TRIM=4,ACCENT=5;
 final WallStyle style;
 final Composition composition;
 final double u,w,edge;
 final int h,base,crown;
 final boolean major,feature;
 WallFacade(WallStyle s,WallLayout layout,int j,int height){
  composition=s.art.equals("classic")?null:new Composition(s,layout.module[j],layout.u[j],height,layout.corner[j]);
  style=s;u=Math.abs(layout.u[j]);w=layout.width[j];h=height;
  edge=(1-u)*w*.5;
  int pier=layout.module[j]-(layout.u[j]<0?1:0);
  major=layout.corner[j]||pier%s.period==0;
  feature=layout.module[j]%s.period==1;
  base=Math.max(2,Math.round(h*s.plinth/100f));crown=Math.max(2,Math.round(h*s.crown/100f));
 }
 static double rise(String arch,double a){
  a=Math.min(1,Math.max(0,a));
  switch(arch){
   case "round":return Math.sqrt(1-a*a);
   case "pointed":return 1-Math.pow(a,1.35);
   case "ogee":return 1-a+.13*Math.sin(a*2*Math.PI);
   case "steps":return Math.round((1-a)*4)/4.;
   case "lintel":return 1;
   default:return -1;
  }
 }
 // Pack the local depth (including the shell) and material role for each course.
 int row(int y){
  if(composition!=null)return composition.row(y);
  WallStyle s=style;
  int d=1,r=STONE;
  double f=y*100./Math.max(1,h-1);
  int up=h-y-1;
  if(y<base){
   d=y==0||y>=base-2?3:y<base/2?2:1;
   r=y==base-2?TRIM:y==base-1?RIB:SKIRT;
  }else if(up<crown){
   d=up==0?4:up==1?3:up==crown-1?3:2;
   r=up==0||up==crown-1?TRIM:up==1?RIB:LIGHT;
   if(up==crown-2&&((int)Math.floor(edge)%3)==0){d=3;r=RIB;}
  }
  for(int line:s.belts){
   if(y==Math.round(line*(h-1)/100f)){d=Math.max(2,d);r=TRIM;}
  }
  double inner=h-base-crown;
  if(inner>2&&y>=base&&up>=crown){
   // Rasterise the full horizontal extent of the voxel. Connecting the
   // highest and lowest samples avoids broken arches near each spring.
   double x=u*w*.5,half=Math.max(1.5,w*.39-.7);
   int apex=h-crown-2;
   int rise=(int)Math.round(Math.min(inner*.46,half*(s.arch.equals("pointed")?1.68:1.12)));
   int spring=apex-rise;
   if(!s.arch.equals("none")){
    int lower=spring+(int)Math.round(rise*rise(s.arch,(x+.8)/half));
    int higher=spring+(int)Math.round(rise*rise(s.arch,(x-.8)/half));
    boolean jamb=Math.abs(x-half)<.95&&y<=spring;
    boolean edge=x<=half+.8&&y>=lower-1&&y<=higher;
    if(jamb||edge){
     r=jamb?(x<=half?TRIM:RIB):(y==lower-1?RIB:TRIM);d=2;
     if(x<1.1&&y>=apex-2){d=3;r=ACCENT;}
    }else if((x>half||y>higher)&&y>=spring){r=RIB;}
    if(y==spring&&x>half-1.25){r=TRIM;d=3;}
   }
   double z=y-(base+inner*.52);
   double radius=Math.max(1.6,Math.min(Math.min(w*.19,inner*.16),6.0));
   if(feature)radius*=1.12;
   // A secondary order breaks up deep shafts without making another
   // full-size copy of the principal arch.
   if(inner>28&&!s.motif.equals("none")&&x<half-1.3){
    double vz=Math.abs(z);
    double bound=inner*.36-x*.57;
    if(vz>radius*1.25&&Math.abs(vz-bound)<.8){d=2;r=feature?TRIM:RIB;}
    if(feature&&vz<bound&&Math.abs(x-half*.6)<.6&&vz>radius*1.2){d=2;r=RIB;}
    if(feature&&vz<bound&&vz>radius*1.6&&x<.71){d=2;r=ACCENT;}
   }
   boolean bright=false,frame=false;
   switch(s.motif){
    case "diamond":
     double diag=x+Math.abs(z)*.61;frame=Math.abs(diag-radius)<.7;bright=diag<radius*.36;break;
    case "sun":
     double rad=Math.hypot(x,z);frame=Math.abs(rad-radius)<.7;
     bright=rad<radius*.51||rad<radius*1.4&&(x<.6||Math.abs(z)<.55);break;
    case "lancet":
     frame=Math.abs(x-radius*.55)<.55&&Math.abs(z)<inner*.28;
     bright=x<.8&&Math.abs(z)<inner*.18;break;
    case "chevron":
     frame=x<radius*1.35&&Math.abs(Math.abs(z)+x-radius*1.6)<.7;
     bright=x<radius&&Math.abs(z+x-radius*.5)<.7;break;
    case "cross":
     frame=x<.75&&Math.abs(z)<radius*1.75;bright=x<radius&&Math.abs(z-radius*.4)<.6;break;
    case "key":frame=x<.7&&z>0&&y<apex;bright=Math.hypot(x,z)<radius*.6;break;
   }
   if(frame||bright){d=Math.max(d,bright?3:2);r=bright?ACCENT:feature?TRIM:LIGHT;}
   if(feature&&frame)d=3;
  }
  for(int[] piece:s.relief)
   if(u*100>=piece[0]&&u*100<=piece[1]&&f>=piece[2]&&f<=piece[3]){
    if(piece[4]>d||piece[4]==d&&r!=TRIM&&r!=ACCENT){d=piece[4];r=piece[5];}
   }
  double foot=major?2.4:1.25;
  double width=foot;
  if(s.rib.equals("taper"))width+=Math.max(0,1.-f/65)*1.65;
  boolean pier=edge<width;
  if(s.rib.equals("twin"))pier=edge>.45&&edge<width+1;
  if(s.rib.equals("fluted"))pier=edge<width+1.3;
  if(!s.rib.equals("none")&&pier){
   d=major||y<base||up<crown?4:3;
   r=RIB;
   if(s.rib.equals("fluted")&&edge<.65){d=Math.max(2,d-1);r=STONE;}
   if(y<base/2)r=SKIRT;
   if(y==base||y==base-1||up==crown||up==crown+1||up==0){r=TRIM;d=4;}
   if(major&&edge<.65&&Math.abs(y-h*.67)<Math.max(2,h*.055)){r=ACCENT;d=4;}
  }
  return (Math.min(d,s.depth)<<4)|r;
 }
}
