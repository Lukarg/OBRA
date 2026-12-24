"""Three orthographic views with real block shapes, soft shadow and the materials' own colors. Optional Pillow."""
import base64,io
from arquitectura import AIR,parse
from texturas import DOORS
COLORS={9:0x288bdd,3:0x845637,18:0x418347,161:0x346c35,31:0x8baa46,37:0xffd83f,38:0xe06680,4:0x8c928d,5:0xc79a60,17:0x875639,20:0x93dbea,44:0xbdbfbc,45:0xb66145,
        53:0xad7947,85:0x976030,89:0xffcd72,95:0x6bc6cf,98:0x929ca5,102:0x9bcede,
        126:0xd3a571,134:0x795637,155:0xf0ece7,169:0xbef6eb}
DYES=[0xeeeeee,0xef7927,0xac40b7,0x6aace1,0xe4bd24,0x6baf28,0xe888a8,0x454748,
      0x999999,0x29797d,0x773ea8,0x354799,0x77472e,0x546229,0xac3431,0x252525]

COLORS.update({24:0xdecf98,179:0xba6422,182:0xbd6929,188:0x754c2c,191:0x4a311e,
               192:0xb76638,101:0x879294,112:0x4a202b,114:0x4a202b,164:0x533722,
               201:0xa87aa7,203:0xad83ad,205:0xc79bc4,215:0x631c17,216:0xe3d9bd,
               180:0xbf6723,156:0xe3e0da,109:0x8b8e90,162:0x534436})
def color_for(i,m):
    from texturas import colors,family
    rgb=colors().get(family(f'{i}:{m}'))
    if rgb:return int.from_bytes(bytes(rgb),'big')
    if i in (35,95,159,160,251):return DYES[m]
    if i in (5,126):return [0xbf995f,0x80603f,0xd6c688,0xac7653,0xb65d36,0x503522][m%8]
    if i==168:return [0x6ca69d,0x64b6a2,0x345853][m]
    if i==1 and m in (5,6):return 0x777b81
    if i==44:return [0xaaa9a8,0xdfd09b,0xa98a53,0x868686,0xb46450,0x929697,0x512636,0xe1ded9][m%8]
    if i==26:return 0xe8e4dc if m&8 else 0xa82a2a
    if i in DOORS:return [0xbf995f,0x80603f,0xd6c688,0xac7653,0xb65d36,0x503522][DOORS.index(i)]
    return COLORS.get(i,0xb2b6ba)

THIN={85,113,139,188,189,190,191,192}
PANES={101,102,160}
PLANTS={31,37,38}
def boxes(p,v,pts):
    """Parts of one block in 0..1 cell units, low to high."""
    from texturas import STAIRS
    i,m=v
    if i in (44,126,182,205):return [(0,.5,0,1,1,1)] if m>=8 else [(0,0,0,1,.5,1)]
    if i==26:return [(0,.2,0,1,.55,1)]
    if i in DOORS:
        f=m if m<8 else pts.get((p[0],p[1]-1,p[2]),(i,0))[1]&3
        return [((0,0,0,.2,1,1),(0,0,0,1,1,.2),(.8,0,0,1,1,1),(0,0,.8,1,1,1))[f]]
    if i in STAIRS:
        half=[(.5,0,1,1),(0,0,.5,1),(0,.5,1,1),(0,0,1,.5)][m&3]
        a,c,A,C=half
        return [(a,0,c,A,.5,C),(0,.5,0,1,1,1)] if m&4 else [(0,0,0,1,.5,1),(a,.5,c,A,1,C)]
    x,y,z=p
    if i in PANES:
        wide=(x+1,y,z) in pts or (x-1,y,z) in pts
        return [(0,0,.42,1,1,.58)] if wide else [(.42,0,0,.58,1,1)]
    if i in THIN:
        out=[(.35,0,.35,.65,1,.65)]
        if (x+1,y,z) in pts:out.append((.65,.4,.42,1,.85,.58))
        if (x,y,z+1) in pts:out.append((.42,.4,.65,.58,.85,1))
        return out
    if i in PLANTS:return [(.3,0,.3,.7,.7,.7)]
    if i==96 or i==167:return [(0,0,0,1,.2,1)]
    return [(0,0,0,1,1,1)]

def render(plan):
    try:from PIL import Image,ImageDraw
    except ImportError:return None
    pts={parse(k):tuple(map(int,v.split(':'))) for k,v in plan['blocks'].items() if v!=AIR}
    if not pts:return None
    shapes={p:boxes(p,v,pts) for p,v in pts.items()}
    solid={p for p,b in shapes.items() if b==[(0,0,0,1,1,1)] and pts[p][0] not in (20,95)}
    small=len(pts)<=40000
    zoom=2 if small else 1
    im=Image.new('RGB',(1000*zoom,520*zoom),'#1f1e1c')
    draw=ImageDraw.Draw(im)
    tones={v:color_for(*v) for v in set(pts.values())}
    def shaded(p,angle):
        # One ray towards the light. Enough to see eaves, porches and buttresses.
        x,y,z=p
        return any((x-t*angle,y+t,z) in solid for t in range(1,7))
    def view(left,top,w,h,angle):
        left,top,w,h=(n*zoom for n in (left,top,w,h))
        def proj(x,y,z):
            if not angle:return x,z
            return (x-z)*angle,(x+z)*angle*.5-y
        coords=[proj(x+i,y+j,z+k) for x,y,z in pts for i in (0,1) for j in (0,1) for k in (0,1)] if len(pts)<3000 else [proj(x+.5,y+.5,z+.5) for x,y,z in pts]
        u,v=zip(*coords)
        scale=min((w-24*zoom)/(max(u)-min(u)+1),(h-24*zoom)/(max(v)-min(v)+1))
        ox=left+w/2-(max(u)+min(u))*scale/2
        oy=top+h/2-(max(v)+min(v))*scale/2
        draw.rectangle((left,top,left+w-1,top+h-1),'#2b2a27')
        def face(corners,rgb,shade):
            fill=tuple(min(255,int(c*shade)) for c in rgb)
            draw.polygon([(ox+a*scale,oy+b*scale) for a,b in (proj(*q) for q in corners)],fill,
                         outline=tuple(int(c*.84) for c in fill) if scale>7*zoom else None)
        def depth(p):return (p[0]+p[2])*angle+p[1]
        for p in sorted(pts,key=depth if angle else lambda p:p[1]):
            x,y,z=p
            above=(x,y+1,z) in solid;front=(x,y,z+angle) in solid;side=(x+angle,y,z) in solid
            if above and (not angle or front and side):continue
            tone=tones[pts[p]];grain=.95+((x*73^y*41^z*97)&15)/150
            rgb=[max(14,(tone>>d)&255)*grain for d in (16,8,0)]
            if not angle:
                dark=.8 if any((x-t,y+t,z) in solid for t in (1,2,3)) else 1
                for a,b,c,A,B,C in shapes[p]:
                    face([(x+a,0,z+c),(x+A,0,z+c),(x+A,0,z+C),(x+a,0,z+C)],rgb,dark*(.86+.14*B))
                continue
            dark=small and shaded(p,angle)
            for a,b,c,A,B,C in shapes[p]:
                a,A,b,B,c,C=x+a,x+A,y+b,y+B,z+c,z+C
                near=C if angle>0 else c;right=A if angle>0 else a
                if not (front and near==z+(angle>0)):face([(a,b,near),(A,b,near),(A,B,near),(a,B,near)],rgb,.8 if not dark else .66)
                if not (side and right==x+(angle>0)):face([(right,b,c),(right,b,C),(right,B,C),(right,B,c)],rgb,.6 if not dark else .52)
                if not (above and B==y+1):face([(a,B,c),(A,B,c),(A,B,C),(a,B,C)],rgb,1.08 if not dark else .74)
    view(0,0,600,520,1);view(606,0,394,257,-1);view(606,263,394,257,0)
    if zoom>1:im=im.resize((1000,520),Image.LANCZOS)
    out=io.BytesIO();im.save(out,'PNG')
    return base64.b64encode(out.getvalue()).decode()
