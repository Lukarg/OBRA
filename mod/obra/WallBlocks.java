package obra;

import java.util.*;
import static obra.Engine.check;

/** Compact 1.12.2 states. Special, unread and non-roundtrippable states never reach write(). */
final class WallBlocks {
 static final int UNKNOWN=-1, LOCKED=-2;
 static int code(String s){
  if(s==null||s.equals("?")||s.equals("error"))return UNKNOWN;
  int sep=s.indexOf(':');
  if(sep<1||s.endsWith("!"))return LOCKED;
  try{
   int id=Integer.parseInt(s.substring(0,sep)),m=Integer.parseInt(s.substring(sep+1));
   if(id<0||id>255||m<0||m>15)return LOCKED;
   return id*16+m;
  }catch(NumberFormatException ex){return LOCKED;}
 }
 static String state(int c){return (c>>4)+":"+(c&15);}
 static int id(int c){return c>>4;}
 static boolean liquid(int v){int b=id(v);return b>=8&&b<=11;}
 static boolean lava(int v){int b=id(v);return b==10||b==11;}
 static boolean soft(int v){
  switch(id(v)){
   case 6:case 18:case 31:case 32:case 37:case 38:case 39:case 40:case 78:case 83:
   case 106:case 111:case 161:case 175:return true;
   default:return false;
  }
 }
 static boolean earth(int v){
  switch(id(v)){
   case 1:return (v&15)==0||(v&15)==1||(v&15)==3||(v&15)==5;
   case 2:case 3:case 12:case 13:case 14:case 15:case 16:case 21:case 56:
   case 73:case 79:case 80:case 82:case 87:case 88:case 110:case 129:case 153:
   case 172:case 174:case 213:return true;
   case 24:case 179:return (v&15)==0;
   default:return false;
  }
 }
 // Vanilla 1.12.2 dynamics. Never treat every plant or every metadata bit as equivalent.
 static boolean soil(int v){return v==2*16||v==3*16||v==110*16;}
 static boolean regrowth(int v){return id(v)==106||v==78*16||v==39*16||v==40*16;}
 static boolean leafFlag(int v,int live){
  return (id(v)==18||id(v)==161)&&(v^live)==8;
 }
 static boolean tick(int old,int live){
  if(old<0||live<0||old>4095||live>4095||old==live)return false;
  if(soil(old))return soil(live);
  switch(id(old)){
   case 18:case 161:
    // CHECK_DECAY changes immediately when a trunk or another leaf is removed.
    // Neither the species nor the permanent bit is volatile.
    return leafFlag(old,live)||live==0&&(old&4)==0;
   case 6:return (old^live)==8; // sapling stage, never a different species or a trunk
   case 83:case 106:return id(old)==id(live)||live==0; // cane age, vine attachments
   case 31:case 32:case 37:case 38:case 39:case 40:case 78:case 111:return live==0;
   default:return false;
  }
 }
 static boolean natural(int v){return v==0||soft(v)||earth(v);}
 // Only round-tripping blocks with no tile data reach this predicate.
 // Redstone mechanisms, paired blocks and bedrock aren't simple building stock.
 static boolean replaceable(int v){
  if(v<0||id(v)==7)return false;
  if(natural(v)||lumber(v)||liquid(v))return true;
  switch(id(v)){
   case 23:case 25:case 26:case 27:case 28:case 29:case 33:case 34:case 36:
   case 52:case 54:case 61:case 62:case 63:case 68:case 84:case 116:case 117:
   case 130:case 138:case 140:case 144:case 146:case 154:case 158:case 176:case 177:
   case 46:case 55:case 64:case 66:case 69:case 70:case 71:case 72:case 74:
   case 75:case 76:case 77:case 90:case 93:case 94:case 119:case 120:
   case 123:case 124:case 131:case 132:case 137:case 143:case 147:case 148:
   case 149:case 150:case 151:case 152:case 157:case 166:case 178:case 193:
   case 194:case 195:case 196:case 197:case 209:case 210:case 211:case 217:
   case 218:case 255:return false;
   default:return v<=4095&&(id(v)<219||id(v)>234);
  }
 }
 static boolean placeable(int v){
  if(!replaceable(v))return false;
  switch(id(v)){
   case 73:case 123:case 152:return false;
   default:return true;
  }
 }
 static boolean solid(int v){return earth(v)||id(v)==7;}
 static boolean lumber(int v){return id(v)==17||id(v)==162;}
 static boolean slab(int v){
  int b=id(v);return (b==44||b==126||b==182||b==205)&&(v&8)==0;
 }
 static boolean cube(int v){
  if(v<0||!Engine.material(state(v)))return false;
  switch(id(v)){
   case 1:case 4:case 5:case 17:case 20:case 22:case 24:case 35:case 41:case 42:
   case 45:case 47:case 48:case 49:case 57:case 80:case 95:case 98:case 112:case 121:
   case 133:case 155:case 159:case 162:case 168:case 170:case 172:case 173:case 179:
   case 201:case 202:case 206:case 215:case 216:case 251:return true;
   default:return false;
  }
 }
 static boolean cap(int v){return slab(v)||id(v)==20||id(v)==95;}
 static int packed(int module,int code){
  check(code>=0&&code<65535&&module>=0&&module<32767,"Estado de muralla inválido");
  return (module<<16)|(code+1);
 }
 static int value(int packed){return (packed&65535)-1;}
 static int owner(int packed){return packed>>>16;}
}
