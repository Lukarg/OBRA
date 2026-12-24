#!/usr/bin/env bash
set -eu
cd "$(dirname "$(realpath "$0")")/.."
source herramientas/env.sh
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
cat >"$temp/GL11.java" <<'JAVA'
package org.lwjgl.opengl;
import java.util.*;
public class GL11{
 public static final List<double[]> points=new ArrayList<>();
 public static void glBegin(int n){if(n!=1)throw new AssertionError();}
 public static void glColor4f(float r,float g,float b,float a){}
 public static void glVertex3d(double x,double y,double z){points.add(new double[]{x,y,z});}
 public static void glEnd(){}
}
JAVA
cat >"$temp/Caja.java" <<'JAVA'
package obra;
import static org.lwjgl.opengl.GL11.points;
import java.util.*;
class Caja{
 public static void main(String[] args){
  int[] box={-8,2,-16,0,11,0};
  Selection.outline(box,0,1,false);
  if(points.size()!=24)throw new AssertionError();
  Set<String> edges=new HashSet<>();
  for(int i=0;i<24;i+=2){
   double[] a=points.get(i),b=points.get(i+1);
   int diff=0;
   for(int j=0;j<3;j++){
    if(a[j]!=b[j])diff++;
    for(double v:new double[]{a[j],b[j]})if(v!=box[j]-.008&&v!=box[j+3]+1.008)throw new AssertionError();
   }
   if(diff!=1||!edges.add(Arrays.toString(a)+Arrays.toString(b)))throw new AssertionError();
  }
  points.clear();Selection.outline(box,0,1,true);
  if(points.size()!=44)throw new AssertionError(points.size());
  System.out.println("PASS trazado simulado de 12 aristas y cuadrícula de 8 bloques");
 }
}
JAVA
javac --release 8 -Xlint:-options -cp "build:build/api:$D" -d "$temp" "$temp/"*.java
"$J" -cp "$temp:build:build/api:$D" obra.Caja
