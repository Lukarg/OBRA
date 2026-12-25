package obra;

import java.util.*;
import static obra.WallBlocks.*;

/** Sparse columns. Dense vertical runs only where a design actually touches the world. */
final class WallCells {
 final int[][] cells;
 final short[] starts;
 int size;
 WallCells(int n){cells=new int[n][];starts=new short[n];}
 int first(int i){return cells[i]==null?256:starts[i];}
 int end(int i){return cells[i]==null?0:starts[i]+cells[i].length;}
 int get(int i,int y){
  int[] c=cells[i];int j=y-starts[i];
  return c==null||j<0||j>=c.length?0:c[j];
 }
 int put(int i,int y,int v){
  int[] a=cells[i];
  int start=starts[i];
  if(y<0||y>255)throw new IllegalArgumentException("Altura inválida");
  if(a==null){if(v==0)return 0;starts[i]=(short)(start=y);cells[i]=a=new int[1];}
  if(y<start||y>=start+a.length){
   if(v==0)return 0;
   // A floor needs one int per column. Grow towards either end for vertical walls.
   int lo=Math.max(0,Math.min(y,y<start?start-a.length:start));
   int hi=Math.min(256,Math.max(y+1,y<start?start+a.length:start+2*a.length));
   int[] b=new int[hi-lo];System.arraycopy(a,0,b,start-lo,a.length);
   starts[i]=(short)(start=lo);cells[i]=a=b;
  }
  int old=a[y-start];a[y-start]=v;
  if(old==0&&v!=0)size++;
  if(old!=0&&v==0)size--;
  return old;
 }
 interface Visit {void cell(int i,int y,int packed);}
 void visit(Visit action){
  for(int i=0;i<cells.length;i++){
   int[] a=cells[i];if(a!=null)for(int y=0;y<a.length;y++)if(a[y]!=0)action.cell(i,y+starts[i],a[y]);
  }
 }
}
