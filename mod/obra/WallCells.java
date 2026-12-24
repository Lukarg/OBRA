package obra;

import java.util.*;
import static obra.WallBlocks.*;

/** Sparse columns. Dense vertical runs only where a design actually touches the world. */
final class WallCells {
 final int[][] cells;
 int size;
 WallCells(int n){cells=new int[n][];}
 int get(int i,int y){return cells[i]==null||y<0||y>=256?0:cells[i][y];}
 int put(int i,int y,int v){
  int[] a=cells[i];
  if(a==null){if(v==0)return 0;cells[i]=a=new int[256];}
  int old=a[y];a[y]=v;
  if(old==0&&v!=0)size++;
  if(old!=0&&v==0)size--;
  return old;
 }
 interface Visit {void cell(int i,int y,int packed);}
 void visit(Visit action){
  for(int i=0;i<cells.length;i++){
   int[] a=cells[i];if(a!=null)for(int y=0;y<256;y++)if(a[y]!=0)action.cell(i,y,a[y]);
  }
 }
}
