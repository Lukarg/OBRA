package obra;

import net.minecraft.client.gui.*;
import static obra.Theme.*;

/** What stays on screen while playing. Reads the client state, never changes it. */
final class Hud {
 static void draw(Client c){
  FontRenderer f=c.mc.field_71466_p;
  ScaledResolution res=new ScaledResolution(c.mc);
  int x=c.hud.left(res.func_78326_a()),y=c.hud.top(res.func_78328_b()),w=HudPosition.W;
  int state=c.busy()?ACCENT:c.review!=null?OK:LINE;
  rect(x,y,w,HudPosition.H,(BG&0xffffff)|0xe6000000);rect(x,y,w,16,(SIDE&0xffffff)|0xe6000000);rect(x,y,2,HudPosition.H,state);
  icon(HOUSE,x+7,y+4,ACCENT);text(f,"OBRA",x+20,y+4,32,TEXT);
  text(f,c.hold!=null?c.hold.title():c.site.ring!=null?"Tramo "+(c.site.ring[4]+1)+"/"+Ring.count(c.site.ring):c.model.isEmpty()?"Automático":c.model,x+56,y+4,w-62,SOFT);
  text(f,!c.busy()&&!c.usage.isEmpty()&&c.now()/3500%2==1?c.usage:c.status(),x+8,y+21,w-14,c.review!=null?ACCENT:TEXT);
  Client.Bar[] rows=c.account.bars;
  if(c.editing()){text(f,c.paused?"En pausa":"Colocando "+c.percent+"%",x+8,y+34,w-14,SOFT);bar(x+8,y+46,w-16,c.percent,ACCENT);}
  else if(rows.length==0)text(f,c.account.shortText,x+8,y+37,w-14,SOFT);
  else for(int i=0;i<Math.min(2,rows.length);i++)meter(f,rows[i],x+8+i*86,y+35,80);
  net.minecraft.client.renderer.GlStateManager.func_179131_c(1,1,1,1);
 }
}
